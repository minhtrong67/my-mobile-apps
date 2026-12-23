@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gnort67.wallpaperswitcher

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Date

@Composable
internal fun HomeScreen(
    p: Prefs, version: Int, onAuto: (Boolean) -> Unit, onApply: (Boolean) -> Unit,
    onPick: (Boolean) -> Unit, onClear: (Boolean) -> Unit, onTarget: (Int) -> Unit,
    onFix: () -> Unit, onDismissHint: () -> Unit, onOpenSets: () -> Unit
) {
    val ctx = LocalContext.current
    val dark = rememberIsDark(p)
    val lightFile = WallpaperApplier.file(ctx, p.activeId, false)
    val darkFile = WallpaperApplier.file(ctx, p.activeId, true)
    val lightImg = rememberPreview(lightFile, version)
    val darkImg = rememberPreview(darkFile, version)
    val ready = remember(version, p.activeId) { lightFile.exists() && darkFile.exists() }
    val time = remember(p.lastAppliedAt) { DateFormat.getTimeFormat(ctx).format(Date(p.lastAppliedAt)) }
    val mode = stringResource(R.string.status_now, stringResource(if (dark) R.string.mode_dark else R.string.mode_light))
    val status = when {
        !p.autoSwitch -> null
        !ThemeWatcherService.running -> stringResource(R.string.service_stopped)
        p.lastAppliedAt > 0L -> stringResource(R.string.service_active_at, time)
        else -> stringResource(R.string.service_active)
    }

    Card(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ShapeIcon(
                if (dark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                MaterialShapes.Cookie9Sided.toShape(),
                MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, 56.dp
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.auto_switch), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.auto_switch_desc), style = MaterialTheme.typography.bodyMedium)
                Text(
                    listOfNotNull(mode, status).joinToString(" · "),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary
                )
            }
            AppSwitch(p.autoSwitch, onChange = onAuto)
        }
    }
    if (p.autoSwitch && p.killedHint) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.killed_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.killed_text), style = MaterialTheme.typography.bodyMedium)
                Row {
                    TextButton(onClick = onFix, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.open_app_info)) }
                    TextButton(onClick = onDismissHint, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.dismiss)) }
                }
            }
        }
    }
    if (!ready) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        ) {
            Row(
                Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Image, null)
                Text(stringResource(R.string.home_hint), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    AssistChip(
        onClick = onOpenSets,
        label = { Text(p.activeSet.label(), maxLines = 1) },
        leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp)) }
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WallpaperCard(Modifier.weight(1f), false, !dark, lightImg, 0f, onPick, onApply, onClear)
        WallpaperCard(Modifier.weight(1f), true, dark, darkImg, p.dim, onPick, onApply, onClear)
    }
    Text(stringResource(R.string.apply_to), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    Segmented(
        listOf(R.string.target_both, R.string.target_home, R.string.target_lock).map { stringResource(it) },
        p.target, onTarget
    )
}

@Composable
private fun WallpaperCard(
    modifier: Modifier, dark: Boolean, active: Boolean, bmp: ImageBitmap?, dim: Float,
    onPick: (Boolean) -> Unit, onApply: (Boolean) -> Unit, onClear: (Boolean) -> Unit
) {
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(
        if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = motion.defaultEffectsSpec(), label = "card"
    )
    Card(modifier, shape = RoundedCornerShape(32.dp), colors = CardDefaults.cardColors(containerColor = container)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(if (dark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, null)
                Text(
                    stringResource(if (dark) R.string.dark_wallpaper else R.string.light_wallpaper),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
            }
            Box(
                Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(bmp, animationSpec = motion.defaultEffectsSpec(), label = "preview") { b ->
                    if (b != null) Box(Modifier.fillMaxSize()) {
                        Image(
                            b, stringResource(if (dark) R.string.cd_preview_dark else R.string.cd_preview_light),
                            Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                        )
                        if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
                        Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                            WithTooltip(stringResource(R.string.remove_image)) {
                                Box(
                                    Modifier.size(32.dp).clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f)).clickable { onClear(dark) },
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Rounded.Close, stringResource(R.string.remove_image), Modifier.size(18.dp), tint = Color.White) }
                            }
                        }
                    } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Image, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            FilledTonalButton(
                onClick = { onPick(dark) }, modifier = Modifier.fillMaxWidth(), shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) { Text(stringResource(if (bmp == null) R.string.choose else R.string.change), maxLines = 1) }
            OutlinedButton(
                onClick = { onApply(dark) }, modifier = Modifier.fillMaxWidth(), enabled = bmp != null,
                shapes = ButtonDefaults.shapes(), contentPadding = PaddingValues(horizontal = 8.dp)
            ) { Text(stringResource(R.string.apply_now), maxLines = 1) }
        }
    }
}
