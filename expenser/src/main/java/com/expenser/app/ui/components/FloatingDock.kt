package com.expenser.app.ui.components

import androidx.compose.animation.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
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
val DockSpace = 88.dp

/** Lets a scroll-to-top button bring a hidden dock back. */
val LocalDockReveal = compositionLocalOf<() -> Unit> { {} }

data class DockItem(val route: String, val label: String, val icon: ImageVector)

/**
 * M3 Expressive floating pill: every tab shows its icon above its label, all tabs are equally wide and one
 * outlined indicator slides to the selected tab.
 */
@Composable
fun FloatingDock(items: List<DockItem>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, glass: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val index = items.indexOfFirst { it.route == selected }
    Surface(
        modifier.widthIn(max = 360.dp).fillMaxWidth(), shape = CircleShape,
        color = if (glass) Color.Transparent else colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = if (glass) 0.dp else 6.dp,
    ) {
        BoxWithConstraints(Modifier.height(64.dp).padding(6.dp)) {
            val itemWidth = maxWidth / items.size
            // Screens outside the tabs have no selection, so the indicator is hidden there.
            if (index >= 0) {
                val x by animateDpAsState(itemWidth * index, spring(dampingRatio = 0.85f, stiffness = 380f), label = "dockIndicator")
                Box(
                    Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(itemWidth).fillMaxHeight()
                        .clip(CircleShape).background(colors.secondaryContainer.copy(alpha = 0.7f))
                        .border(1.dp, colors.primary.copy(alpha = 0.55f), CircleShape),
                )
            }
            Row(Modifier.fillMaxSize().selectableGroup()) {
                items.forEach { item ->
                    val on = item.route == selected
                    val tint by animateColorAsState(if (on) colors.onSecondaryContainer else colors.onSurfaceVariant, tween(220), label = "dockTint")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape).selectable(on, role = Role.Tab) { onSelect(item.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(item.icon, null, Modifier.requiredSize(22.dp), tint = tint)
                        Text(
                            item.label, Modifier.padding(start = 2.dp, top = 2.dp, end = 2.dp), color = tint,
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp, letterSpacing = 0.sp),
                            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
