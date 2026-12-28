package com.gnort67.wallpaperswitcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Floating pill dock: the selected destination gets its own outlined pill around icon and label. */
@Composable
internal fun FloatingDock(
    tabs: List<Pair<ImageVector, Int>>, selected: Int, glass: Modifier, color: Color, onSelect: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(CircleShape).then(glass)
                .background(color).border(1.dp, scheme.outlineVariant, CircleShape)
                .padding(6.dp).selectableGroup()
        ) {
            tabs.forEachIndexed { i, (icon, label) ->
                val on = i == selected
                val tint = if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant
                Column(
                    Modifier.weight(1f).clip(CircleShape)
                        .background(if (on) scheme.primaryContainer else Color.Transparent)
                        .border(1.dp, if (on) scheme.primary.copy(alpha = 0.6f) else Color.Transparent, CircleShape)
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) })
                        .heightIn(min = 60.dp).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Icon(icon, null, tint = tint)
                    Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
                }
            }
        }
    }
}

/** Cycles the app theme: system (0) → light (1) → dark (2). */
@Composable
internal fun ThemeToggle(mode: Int, onChange: (Int) -> Unit) {
    val (icon, label) = when (mode) {
        1 -> Icons.Rounded.LightMode to R.string.theme_light
        2 -> Icons.Rounded.DarkMode to R.string.theme_dark
        else -> Icons.Rounded.BrightnessAuto to R.string.theme_system
    }
    FilledTonalIconButton(onClick = { onChange((mode + 1) % 3) }, modifier = Modifier.padding(end = 8.dp)) {
        Icon(icon, "${stringResource(R.string.theme_mode)}: ${stringResource(label)}")
    }
}
