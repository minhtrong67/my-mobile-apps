package com.expenser.app.ui.components

import androidx.compose.animation.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Room that content keeps free at the bottom for the floating dock. */
val DockSpace = 88.dp

/** Lets a scroll-to-top button bring a hidden dock back. */
val LocalDockReveal = compositionLocalOf<() -> Unit> { {} }

data class DockItem(val route: String, val label: String, val icon: ImageVector)

/**
 * M3 Expressive floating pill. The selected tab is as wide as its icon and label; the other tabs share the
 * remaining width equally. Icons use requiredSize, so a narrow screen or a long label never shrinks them.
 */
@Composable
fun FloatingDock(items: List<DockItem>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, glass: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.widthIn(max = 420.dp).fillMaxWidth(), shape = CircleShape,
        color = if (glass) Color.Transparent else colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = if (glass) 0.dp else 6.dp,
    ) {
        Row(Modifier.height(64.dp).padding(6.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            items.forEach { item ->
                val on = item.route == selected
                Row(
                    (if (on) Modifier else Modifier.weight(1f))
                        .fillMaxHeight().clip(CircleShape)
                        .background(if (on) colors.secondaryContainer else Color.Transparent)
                        .selectable(on, role = Role.Tab) { onSelect(item.route) }
                        .animateContentSize(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow))
                        .padding(horizontal = if (on) 16.dp else 0.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tint = if (on) colors.onSecondaryContainer else colors.onSurfaceVariant
                    Icon(item.icon, if (on) null else item.label, Modifier.requiredSize(26.dp), tint = tint)
                    if (on) Text(
                        item.label, Modifier.padding(start = 8.dp).widthIn(max = 104.dp), color = tint,
                        style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
