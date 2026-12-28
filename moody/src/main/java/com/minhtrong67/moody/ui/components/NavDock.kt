package com.minhtrong67.moody.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Brings a hidden dock back (used by the scroll-to-top button, whose animated scroll sends no gesture events). */
val LocalRevealDock = staticCompositionLocalOf<() -> Unit> { {} }

/** How far (px) floating buttons should move down while the dock is hidden. Read it in layout only. */
val LocalDockShift = compositionLocalOf<() -> Float> { { 0f } }

class DockItem(val label: String, val icon: ImageVector, val activeIcon: ImageVector)

/**
 * Floating pill navigation dock: every destination shows its icon above its label,
 * the selected one sits in a tinted, outlined pill.
 * [modifier] is applied to the dock itself (after its size), e.g. for [frostedDock].
 */
@Composable
fun NavDock(items: List<DockItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = cs.surfaceContainer.copy(alpha = glassAlpha()),
        border = BorderStroke(1.dp, cs.outlineVariant),
        // 94dp per destination (less on narrow screens); grows in height with large system fonts.
        modifier = Modifier.widthIn(max = 94.dp * items.size + 12.dp).fillMaxWidth().heightIn(min = 64.dp).then(modifier),
    ) {
        Row(Modifier.padding(6.dp).selectableGroup()) {
            items.forEachIndexed { i, item ->
                val sel = i == selected
                val bg by animateColorAsState(if (sel) cs.primary.copy(alpha = 0.18f) else Color.Transparent, label = "dockBg")
                val outline by animateColorAsState(if (sel) cs.primary.copy(alpha = 0.55f) else Color.Transparent, label = "dockOutline")
                val fg by animateColorAsState(if (sel) cs.primary else cs.onSurfaceVariant, label = "dockFg")
                Column(
                    Modifier.weight(1f).heightIn(min = 52.dp).clip(CircleShape).background(bg)
                        .border(1.dp, outline, CircleShape)
                        .selectable(selected = sel, role = Role.Tab, onClick = { onSelect(i) })
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(if (sel) item.activeIcon else item.icon, null, Modifier.requiredSize(24.dp), tint = fg)
                    Text(
                        item.label, Modifier.padding(top = 2.dp), color = fg, style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
