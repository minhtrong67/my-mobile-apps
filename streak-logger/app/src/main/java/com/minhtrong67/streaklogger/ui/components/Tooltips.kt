package com.minhtrong67.streaklogger.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Vị trí tooltip luôn nằm gọn trong màn hình: căn giữa nút, ưu tiên phía trên (hoặc phía dưới nếu hết chỗ),
 * bị kẹp theo lề ngang và tránh thanh trạng thái / thanh điều hướng, nên không bị cắt ở các góc.
 */
private class SafeTooltipPositionProvider(
    private val gap: Int, private val margin: Int, private val topInset: Int, private val bottomInset: Int,
) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val x = (anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2).coerceIn(margin, maxX)
        val minY = topInset + margin
        val maxY = (windowSize.height - bottomInset - popupContentSize.height - margin).coerceAtLeast(minY)
        val above = anchorBounds.top - popupContentSize.height - gap
        val below = anchorBounds.bottom + gap
        val y = (if (above >= minY) above else below).coerceIn(minY, maxY)
        return IntOffset(x, y)
    }
}

/** Gắn tooltip chữ (chạm giữ để xem) cho nút chỉ có icon. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tip(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val topInset = WindowInsets.statusBars.getTop(density)
    val bottomInset = WindowInsets.navigationBars.getBottom(density)
    val provider = remember(density, topInset, bottomInset) {
        with(density) { SafeTooltipPositionProvider(4.dp.roundToPx(), 12.dp.roundToPx(), topInset, bottomInset) }
    }
    TooltipBox(
        positionProvider = provider,
        tooltip = { PlainTooltip { Text(text) } },
        state = rememberTooltipState(),
        modifier = modifier,
        content = content,
    )
}
