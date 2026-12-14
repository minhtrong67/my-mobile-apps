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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.roundToInt

/**
 * Frosted glass (translucent blur) as used by Material 3 Expressive on Android 12+:
 *  - app bars and the side menu: the page is drawn blurred behind them ([frostedSource] + [frostedBar] / [frostedPanel]);
 *  - dialogs and sheets: the platform blurs the whole window behind them ([DialogFrost]).
 * The user can switch it off in Settings (then every surface is solid). Android 11 and older have no render-effect blur:
 * surfaces are solid there too, so nothing ever looks broken.
 */
val FrostSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** The Settings switch, provided by the theme. */
val LocalFrost = staticCompositionLocalOf { true }

/** True when frosted glass is wanted AND supported. */
@Composable
fun frostOn(): Boolean = LocalFrost.current && FrostSupported

/** Tint alpha of glass surfaces: see-through when frosted, solid otherwise. */
@Composable
fun glassAlpha(): Float = if (frostOn()) 0.72f else 1f

/** Space the page must keep free under the (overlapping) top and bottom bars. */
val LocalContentInsets = compositionLocalOf { PaddingValues(0.dp) }

@Stable
class FrostedState internal constructor(
    internal val content: GraphicsLayer,
    internal val topBlur: GraphicsLayer,
    internal val bottomBlur: GraphicsLayer,
    internal val drawerBlur: GraphicsLayer,
) {
    internal var sourceCoords by mutableStateOf<LayoutCoordinates?>(null)
    internal var topCoords by mutableStateOf<LayoutCoordinates?>(null)
    internal var bottomCoords by mutableStateOf<LayoutCoordinates?>(null)
    internal var drawerRect by mutableStateOf<Rect?>(null)   // moves while the drawer opens, so it is a plain value
}

@Composable
fun rememberFrostedState(): FrostedState {
    val content = rememberGraphicsLayer()
    val top = rememberGraphicsLayer()
    val bottom = rememberGraphicsLayer()
    val drawer = rememberGraphicsLayer()
    return remember(content, top, bottom, drawer) { FrostedState(content, top, bottom, drawer) }
}

/** Marks the page that scrolls behind the bars. It is drawn normally, then re-drawn blurred under each registered surface. */
fun Modifier.frostedSource(state: FrostedState, enabled: Boolean, radius: Dp = 28.dp): Modifier =
    this.onGloballyPositioned { state.sourceCoords = it }
        .drawWithContent {
            state.content.record { this@drawWithContent.drawContent() }
            drawLayer(state.content)
            val src = state.sourceCoords
            if (enabled && FrostSupported && src != null && src.isAttached) {
                val px = radius.toPx()
                state.topCoords?.takeIf { it.isAttached }?.let { drawBlurred(state.content, state.topBlur, src.localBoundingBoxOf(it, false), px) }
                state.bottomCoords?.takeIf { it.isAttached }?.let { drawBlurred(state.content, state.bottomBlur, src.localBoundingBoxOf(it, false), px) }
                state.drawerRect?.let { r ->
                    val o = src.positionInRoot()
                    val local = Rect(r.left - o.x, r.top - o.y, r.right - o.x, r.bottom - o.y)
                    val visible = local.intersect(Rect(0f, 0f, size.width, size.height))
                    if (visible.width > 1f && visible.height > 1f) drawBlurred(state.content, state.drawerBlur, visible, px, endCorner = 28.dp.toPx())
                }
            }
        }

private fun DrawScope.drawBlurred(content: GraphicsLayer, blur: GraphicsLayer, rect: Rect, radius: Float, endCorner: Float = 0f) {
    val w = rect.width.roundToInt()
    val h = rect.height.roundToInt()
    if (w <= 0 || h <= 0) return
    blur.clip = true
    blur.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
    blur.record(this, layoutDirection, IntSize(w, h)) {
        translate(-rect.left, -rect.top) { drawLayer(content) }
    }
    if (endCorner > 0f) {
        val path = Path().apply {
            addRoundRect(RoundRect(rect, CornerRadius.Zero, CornerRadius(endCorner), CornerRadius(endCorner), CornerRadius.Zero))
        }
        clipPath(path) { translate(rect.left, rect.top) { drawLayer(blur) } }
    } else {
        translate(rect.left, rect.top) { drawLayer(blur) }
    }
}

/** Registers a bar (top or bottom) so the page behind it gets blurred. Give the bar a translucent container (see [glassAlpha]). */
fun Modifier.frostedBar(state: FrostedState, top: Boolean): Modifier =
    this.onGloballyPositioned { if (top) state.topCoords = it else state.bottomCoords = it }

/** Registers the side menu sheet (rounded on its end side) so the page behind it gets blurred while it slides in. */
fun Modifier.frostedPanel(state: FrostedState): Modifier =
    this.onGloballyPositioned { state.drawerRect = it.boundsInRoot() }

/** Inside a dialog / sheet: ask the system to blur everything behind its window (Android 12+, when the device allows it). */
@Composable
fun DialogFrost(radius: Dp = 20.dp) {
    val view = LocalView.current
    val px = with(LocalDensity.current) { radius.roundToPx() }
    val on = frostOn()
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            if (on) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.also { it.blurBehindRadius = px }
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            }
        }
    }
}
