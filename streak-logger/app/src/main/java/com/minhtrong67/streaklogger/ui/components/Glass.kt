package com.minhtrong67.streaklogger.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Hiệu ứng kính mờ (frosted glass) kiểu Android 17: lớp bán trong suốt có làm mờ nội dung phía sau, nhẹ và dễ đọc.
 * Compose không có sẵn "mờ nền phía sau", nên nội dung cuộn được ghi vào một GraphicsLayer ([backdropSource]),
 * thanh phía trên vẽ lại đúng vùng đó đã làm mờ ([frostedGlass]). Android 12+ có làm mờ thật;
 * bản thấp hơn dùng nền đặc nên chữ luôn rõ.
 */
val LocalBottomBarHeight = compositionLocalOf { 0.dp }

class BackdropState internal constructor(internal val layer: GraphicsLayer) {
    internal var sourceCoords by mutableStateOf<LayoutCoordinates?>(null)
}

@Composable
fun rememberBackdropState(): BackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { BackdropState(layer) }
}

/** Đánh dấu vùng nội dung làm nguồn cho hiệu ứng kính mờ. */
fun Modifier.backdropSource(state: BackdropState): Modifier = this
    .onGloballyPositioned { state.sourceCoords = it }
    .drawWithContent {
        state.layer.record { this@drawWithContent.drawContent() }
        drawLayer(state.layer)
    }

enum class GlassEdge { NONE, TOP }

val BlurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Vẽ nền kính mờ cho một thanh nằm đè lên vùng [backdrop].
 * [tint] phủ lên phần đã làm mờ; [solid] là nền đặc dùng khi thiết bị không hỗ trợ làm mờ.
 */
@Composable
fun Modifier.frostedGlass(
    backdrop: BackdropState,
    tint: Color,
    solid: Color,
    blur: Dp = 24.dp,
    edge: GlassEdge = GlassEdge.NONE,
    edgeColor: Color = Color.Transparent,
): Modifier {
    if (!BlurSupported) return this.drawBehind { drawRect(solid) }
    val blurLayer = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { blur.toPx() }
    remember(blurLayer, radius) {
        blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
        blurLayer.clip = true
    }
    var barCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    return this
        .onGloballyPositioned { barCoords = it }
        .drawBehind {
            val src = backdrop.sourceCoords
            val bar = barCoords
            val w = size.width.toInt()
            val h = size.height.toInt()
            if (src == null || bar == null || !src.isAttached || !bar.isAttached || w <= 0 || h <= 0) {
                drawRect(solid)
                return@drawBehind
            }
            // Vị trí thanh so với vùng nguồn, luôn đúng kể cả khi trang đang được vuốt ngang.
            val delta: Offset = src.localPositionOf(bar, Offset.Zero)
            blurLayer.record {
                translate(left = -delta.x, top = -delta.y) { drawLayer(backdrop.layer) }
            }
            drawLayer(blurLayer)
            drawRect(tint)
            if (edge == GlassEdge.TOP) drawRect(edgeColor, size = Size(size.width, 1.dp.toPx()))
        }
}

/**
 * Làm mờ nền phía sau hộp thoại/sheet bằng làm mờ cửa sổ của hệ thống (Android 12+). Gọi trong nội dung của Dialog.
 * Nếu hệ thống tắt hiệu ứng mờ (ví dụ chế độ tiết kiệm pin) thì chỉ còn lớp tối như bình thường.
 */
@Composable
fun DialogBlurBehind(radius: Dp = 20.dp) {
    val view = LocalView.current
    val px = with(LocalDensity.current) { radius.roundToPx() }
    SideEffect {
        if (!BlurSupported) return@SideEffect
        val window = ((view.parent as? DialogWindowProvider) ?: (view as? DialogWindowProvider))?.window ?: return@SideEffect
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.also { it.blurBehindRadius = px }
        window.setDimAmount(0.32f)
    }
}
