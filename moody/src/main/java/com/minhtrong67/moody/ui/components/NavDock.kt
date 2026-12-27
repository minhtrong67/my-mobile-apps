package com.minhtrong67.moody.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
 * Floating pill navigation dock: icons only, the selected destination widens into a pill with its label.
 * Icons use requiredSize, so a long label is ellipsized and never squeezes the icon.
 * [modifier] is applied to the pill itself (after its size), e.g. for [frostedDock].
 */
@Composable
fun NavDock(items: List<DockItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = cs.surfaceContainer.copy(alpha = glassAlpha()),
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().height(60.dp).then(modifier),
    ) {
        Row(Modifier.padding(6.dp).selectableGroup()) {
            items.forEachIndexed { i, item ->
                val sel = i == selected
                val weight by animateFloatAsState(if (sel) 2.3f else 1f, spring(0.8f, Spring.StiffnessMediumLow), label = "dockWeight")
                val bg by animateColorAsState(if (sel) cs.secondaryContainer else Color.Transparent, label = "dockBg")
                val fg by animateColorAsState(if (sel) cs.onSecondaryContainer else cs.onSurfaceVariant, label = "dockFg")
                Row(
                    Modifier.weight(weight).fillMaxHeight().clip(CircleShape).background(bg)
                        .selectable(selected = sel, role = Role.Tab, onClick = { onSelect(i) })
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (sel) item.activeIcon else item.icon, if (sel) null else item.label, Modifier.requiredSize(24.dp), tint = fg)
                    AnimatedVisibility(sel) {
                        Text(
                            item.label, Modifier.padding(start = 8.dp), color = fg, style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
