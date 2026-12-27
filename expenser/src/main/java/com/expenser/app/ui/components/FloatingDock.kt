package com.expenser.app.ui.components

import androidx.compose.animation.*
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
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
val DockSpace = 80.dp

/** Lets a scroll-to-top button bring a hidden dock back. */
val LocalDockReveal = compositionLocalOf<() -> Unit> { {} }

data class DockItem(val route: String, val label: String, val icon: ImageVector)

/**
 * M3 Expressive floating pill. Every tab width is animated with the same tween, so the widths always add up
 * to the dock width and the pill glides without jumps, however far apart the two tabs are.
 */
@Composable
fun FloatingDock(items: List<DockItem>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, glass: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val motion = tween<Dp>(DockMillis, easing = FastOutSlowInEasing)
    Surface(
        modifier.widthIn(max = 340.dp).fillMaxWidth(), shape = CircleShape,
        color = if (glass) Color.Transparent else colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = if (glass) 0.dp else 6.dp,
    ) {
        BoxWithConstraints(Modifier.height(56.dp).padding(5.dp)) {
            val hasSelection = items.any { it.route == selected }
            val wide = 132.dp
            val narrow = if (hasSelection) (maxWidth - wide) / (items.size - 1) else maxWidth / items.size
            Row(Modifier.fillMaxSize().selectableGroup()) {
                items.forEach { item ->
                    val on = item.route == selected
                    val width by animateDpAsState(if (on) wide else narrow, motion, label = "dockWidth")
                    val container by animateColorAsState(
                        if (on) colors.secondaryContainer else colors.secondaryContainer.copy(alpha = 0f), tween(DockMillis), label = "dockFill",
                    )
                    val tint by animateColorAsState(if (on) colors.onSecondaryContainer else colors.onSurfaceVariant, tween(DockMillis), label = "dockTint")
                    Row(
                        Modifier.width(width).fillMaxHeight().clip(CircleShape).background(container)
                            .selectable(on, role = Role.Tab) { onSelect(item.route) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(item.icon, if (on) null else item.label, Modifier.requiredSize(24.dp), tint = tint)
                        AnimatedVisibility(
                            on,
                            enter = expandHorizontally(tween(DockMillis, easing = FastOutSlowInEasing)) + fadeIn(tween(DockMillis)),
                            exit = shrinkHorizontally(tween(DockMillis, easing = FastOutSlowInEasing)) + fadeOut(tween(DockMillis / 2)),
                        ) {
                            Text(
                                item.label, Modifier.padding(start = 6.dp).widthIn(max = 86.dp), color = tint,
                                style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val DockMillis = 300
