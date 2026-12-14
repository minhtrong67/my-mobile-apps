package com.expenser.app.ui.theme

import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Frosted glass (translucent blur), the look Android 17 uses for its own overlays.
 *
 * - Bars and the drawer: the screen content is recorded into a [GraphicsLayer] ([glassSource]); each bar draws a blurred copy
 *   of the part of that layer behind it ([frosted]), plus a translucent tint so text stays easy to read.
 * - Dialogs and sheets: the window blurs whatever is behind it ([GlassWindowEffect]) when the system allows it.
 * Real blur needs Android 12+ (RenderEffect). Older phones get a more opaque tint instead. Off by default.
 */
val LocalGlassEnabled = staticCompositionLocalOf { false }

/** True when the device can really blur (Android 12+). */
val blurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Height of the glass bars the content scrolls under (0 when glass is off). */
@Immutable
data class BarInsets(val top: Dp = 0.dp, val bottom: Dp = 0.dp)

val LocalBarInsets = compositionLocalOf { BarInsets() }

/** Adds the bar heights to a list's content padding, so the first and last items are never hidden under a glass bar. */
@Composable
fun PaddingValues.withBars(top: Boolean = true, bottom: Boolean = true): PaddingValues {
    val bars = LocalBarInsets.current
    val extraTop = if (top) bars.top else 0.dp
    val extraBottom = if (bottom) bars.bottom else 0.dp
    if (extraTop == 0.dp && extraBottom == 0.dp) return this
    val dir = LocalLayoutDirection.current
    return PaddingValues(calculateStartPadding(dir), calculateTopPadding() + extraTop, calculateEndPadding(dir), calculateBottomPadding() + extraBottom)
}

class GlassState internal constructor(internal val layer: GraphicsLayer) {
    internal var origin: Offset = Offset.Zero
}

@Composable
fun rememberGlassState(): GlassState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassState(layer) }
}

/** Marks the content that glass surfaces blur. It is drawn normally; a copy is kept in [state] for the bars. */
fun Modifier.glassSource(state: GlassState, enabled: Boolean): Modifier =
    if (!enabled || !blurSupported) this
    else this
        .onGloballyPositioned { state.origin = it.positionInRoot() }
        .drawWithContent {
            state.layer.record { this@drawWithContent.drawContent() }
            drawLayer(state.layer)
        }

/** Draws a blurred copy of the source content behind this element, then [tint] on top. */
fun Modifier.frosted(state: GlassState, tint: Color, radius: Dp = 24.dp): Modifier = composed {
    val blurLayer = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    val radiusPx = with(LocalDensity.current) { radius.toPx() }
    this
        .onGloballyPositioned { position = it.positionInRoot() }
        .drawBehind {
            if (blurSupported) {
                blurLayer.clip = true
                blurLayer.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
                blurLayer.record {
                    translate(state.origin.x - position.x, state.origin.y - position.y) { drawLayer(state.layer) }
                }
                drawLayer(blurLayer)
            }
            drawRect(tint)
        }
}

/**
 * Put inside a dialog or bottom sheet: with glass on, the window blurs what is behind it and dims it less.
 * Does nothing when glass is off, below Android 12, outside a dialog window, or when the system turned window blur off
 * (battery saver, "reduce blur" style settings).
 */
@Composable
fun GlassWindowEffect(radiusPx: Int = 48, dim: Float = 0.2f) {
    if (!LocalGlassEnabled.current || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val view = LocalView.current
    SideEffect {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@SideEffect
        val window = (view as? DialogWindowProvider)?.window ?: (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        val wm = view.context.getSystemService(WindowManager::class.java) ?: return@SideEffect
        if (!wm.isCrossWindowBlurEnabled) return@SideEffect
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        val attrs = window.attributes
        attrs.blurBehindRadius = radiusPx
        window.attributes = attrs
        window.setDimAmount(dim)
    }
}
