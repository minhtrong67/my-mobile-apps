package com.minhtrong67.wifivault.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Bật hiệu ứng kính mờ (theo cài đặt) */
val LocalGlass = compositionLocalOf { false }
/** Khoảng trống cuối danh sách để nội dung không bị dock che */
val LocalDockSpace = compositionLocalOf { 0.dp }
/** Độ nâng của nút nổi; hạ xuống khi dock ẩn */
val LocalFabLift = compositionLocalOf { 0.dp }

/** Cho dock hiện lại (cuộn bằng code không phát sự kiện nestedScroll nên phải gọi trực tiếp) */
val LocalShowDock = compositionLocalOf<() -> Unit> { {} }

/** Kính mờ thật cần RenderEffect (Android 12+); máy cũ hơn giữ nền đặc */
val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Ghi lại nội dung phía sau để dock làm mờ */
fun Modifier.glassSource(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

class DockItem(val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

@Composable
fun FloatingDock(items: List<DockItem>, selected: Int, onSelect: (Int) -> Unit, backdrop: GraphicsLayer, modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    val glass = LocalGlass.current && canBlur
    val blur = rememberGraphicsLayer()
    var pos by remember { mutableStateOf(Offset.Zero) }
    Surface(
        modifier.widthIn(max = 420.dp).fillMaxWidth()
            .onGloballyPositioned { pos = it.positionInRoot() }
            .clip(CircleShape)
            .drawBehind {
                if (glass) {
                    blur.renderEffect = BlurEffect(24.dp.toPx(), 24.dp.toPx(), TileMode.Clamp)
                    blur.record { translate(-pos.x, -pos.y) { drawLayer(backdrop) } }
                    drawLayer(blur)
                }
            },
        shape = CircleShape,
        color = s.surfaceContainer.copy(alpha = if (glass) 0.68f else 1f),
        border = BorderStroke(1.dp, s.outlineVariant),
    ) {
        Row(Modifier.padding(6.dp).height(60.dp)) {
            items.forEachIndexed { i, item ->
                val on = i == selected
                val bg by animateColorAsState(if (on) s.primaryContainer.copy(alpha = 0.75f) else Color.Transparent, label = "dockBg")
                val line by animateColorAsState(if (on) s.primary.copy(alpha = 0.7f) else Color.Transparent, label = "dockLine")
                val fg = if (on) s.onPrimaryContainer else s.onSurfaceVariant
                Surface(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).selectable(on, role = Role.Tab) { onSelect(i) },
                    shape = CircleShape, color = bg, contentColor = fg, border = BorderStroke(1.dp, line),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(if (on) item.selectedIcon else item.icon, null)
                        Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
