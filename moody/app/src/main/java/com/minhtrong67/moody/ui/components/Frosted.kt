package com.minhtrong67.moody.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.roundToInt

/**
 * Frosted glass (translucent blur) as used by Material 3 Expressive on Android 12+:
 *  - app bars: the page scrolls UNDER the bars and a blurred copy of it is drawn behind them ([frostedSource] + [frostedBar]);
 *  - dialogs: the platform blurs the whole window behind the dialog ([DialogFrost]).
 * Android 11 and older have no render-effect blur: bars simply get a (nearly) opaque tint, so nothing ever looks broken.
 */
val FrostSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Tint alpha for glass surfaces: see-through where blur works, almost solid where it does not. */
val GlassAlpha: Float get() = if (FrostSupported) 0.72f else 0.96f

/** Space the page must keep free under the (overlapping) top and bottom bars. */
val LocalContentInsets = compositionLocalOf { PaddingValues(0.dp) }

@Stable
class FrostedState internal constructor(
    internal val content: GraphicsLayer,
    internal val topBlur: GraphicsLayer,
    internal val bottomBlur: GraphicsLayer,
) {
    internal var sourceCoords by mutableStateOf<LayoutCoordinates?>(null)
    internal var topCoords by mutableStateOf<LayoutCoordinates?>(null)
    internal var bottomCoords by mutableStateOf<LayoutCoordinates?>(null)
}

@Composable
fun rememberFrostedState(): FrostedState {
    val content = rememberGraphicsLayer()
    val top = rememberGraphicsLayer()
    val bottom = rememberGraphicsLayer()
    return remember(content, top, bottom) { FrostedState(content, top, bottom) }
}

/** Marks the page that scrolls behind the bars. It is drawn normally, then re-drawn blurred under each registered bar. */
fun Modifier.frostedSource(state: FrostedState, radius: Dp = 28.dp): Modifier =
    this.onGloballyPositioned { state.sourceCoords = it }
        .drawWithContent {
            state.content.record { this@drawWithContent.drawContent() }
            drawLayer(state.content)
            if (FrostSupported) {
                val src = state.sourceCoords
                val px = radius.toPx()
                if (src != null) {
                    state.topCoords?.takeIf { it.isAttached }?.let { drawBlurred(state.content, state.topBlur, src.localBoundingBoxOf(it, false), px) }
                    state.bottomCoords?.takeIf { it.isAttached }?.let { drawBlurred(state.content, state.bottomBlur, src.localBoundingBoxOf(it, false), px) }
                }
            }
        }

private fun DrawScope.drawBlurred(content: GraphicsLayer, blur: GraphicsLayer, rect: Rect, radius: Float) {
    val w = rect.width.roundToInt()
    val h = rect.height.roundToInt()
    if (w <= 0 || h <= 0) return
    blur.clip = true
    blur.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
    blur.record(this, layoutDirection, IntSize(w, h)) {
        translate(-rect.left, -rect.top) { drawLayer(content) }
    }
    translate(rect.left, rect.top) { drawLayer(blur) }
}

/** Registers a bar (top or bottom) so the page behind it gets blurred. Give the bar a translucent container (see [GlassAlpha]). */
fun Modifier.frostedBar(state: FrostedState, top: Boolean): Modifier =
    this.onGloballyPositioned { if (top) state.topCoords = it else state.bottomCoords = it }

/** Inside a dialog: ask the system to blur everything behind the dialog window (Android 12+, when the device allows it). */
@Composable
fun DialogFrost(radius: Dp = 24.dp) {
    val view = LocalView.current
    val px = with(LocalDensity.current) { radius.roundToPx() }
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.also { it.blurBehindRadius = px }
        }
    }
}
