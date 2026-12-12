package com.gnort67.calendarpro.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Hiệu ứng "kính mờ" (frosted glass) kiểu Android 17: lớp bán trong suốt, làm mờ nội dung nằm sau và phủ màu theo
 * chủ đề (Material You). Chỉ dùng cho phần "chrome" nổi (thanh điều hướng), không dùng cho nội dung.
 *
 * Cách làm: nội dung nằm dưới được ghi vào một [GraphicsLayer] (nguồn); phần tử kính vẽ lại đúng vùng đó
 * qua một layer thứ hai có RenderEffect làm mờ. Từ Android 12 (API 31) mới có blur; thấp hơn sẽ dùng nền đặc.
 */
@Stable
class GlassSource(internal val layer: GraphicsLayer) {
    internal var rootOffset by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberGlassSource(): GlassSource {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassSource(layer) }
}

/** Đánh dấu vùng nội dung làm "nguồn" cho các phần tử kính nằm phía trên nó. */
fun Modifier.glassSource(source: GlassSource): Modifier =
    this
        .onGloballyPositioned { source.rootOffset = it.positionInRoot() }
        .drawWithContent {
            source.layer.record { this@drawWithContent.drawContent() }
            drawLayer(source.layer)
        }

/**
 * Phần tử kính. [tint] là màu phủ (nên có alpha ~0.7); với API < 31 sẽ được vẽ đặc (alpha = 1) để vẫn dễ đọc.
 */
@Composable
fun Modifier.frostedGlass(
    source: GlassSource,
    shape: Shape,
    tint: Color,
    blurRadius: Dp = 28.dp
): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this.clip(shape).background(tint.copy(alpha = 1f))
    val glass = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { blurRadius.toPx() }
    SideEffect { glass.renderEffect = BlurEffect(radius, radius, TileMode.Clamp) }
    var myOffset by remember { mutableStateOf(Offset.Zero) }
    return this
        .clip(shape)
        .onGloballyPositioned { myOffset = it.positionInRoot() }
        .drawWithContent {
            glass.record {
                translate(source.rootOffset.x - myOffset.x, source.rootOffset.y - myOffset.y) {
                    drawLayer(source.layer)
                }
            }
            drawLayer(glass)
            drawRect(tint)
            drawContent()
        }
}

/**
 * Làm mờ nền phía sau cửa sổ dialog / bottom sheet bằng blur của hệ thống (Android 12+).
 * Tự bỏ qua khi hệ thống tắt blur (tiết kiệm pin, thiết bị yếu) — lúc đó chỉ còn lớp scrim thường.
 * Đặt bên trong nội dung của ModalBottomSheet / Dialog.
 */
@Composable
fun FrostedDialogWindow(radius: Dp = 22.dp) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    val wm = view.context.getSystemService(WindowManager::class.java) ?: return
    val px = with(LocalDensity.current) { radius.roundToPx() }
    SideEffect {
        if (wm.isCrossWindowBlurEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            val lp = window.attributes
            lp.blurBehindRadius = px
            window.attributes = lp
        }
    }
}
