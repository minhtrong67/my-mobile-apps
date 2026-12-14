@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gnort67.wallpaperswitcher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

// ───────────── Time ─────────────
/** Wall-clock tick (every 30 s) so time-dependent UI stays current; idle when [active] is false. */
@Composable
internal fun rememberNow(active: Boolean = true): Long {
    val now by produceState(System.currentTimeMillis(), active) {
        if (active) while (true) { delay(30_000); value = System.currentTimeMillis() }
    }
    return now
}

/** Effective mode: system theme, or the user's custom clock times. */
@Composable
internal fun rememberIsDark(p: Prefs): Boolean {
    val sys = isSystemInDarkTheme()
    val tick = rememberNow(p.modeSource == 1)
    return if (p.modeSource == 1) {
        remember(tick, p.lightFrom, p.darkFrom) {
            WallpaperApplier.isDarkAt(p.lightFrom, p.darkFrom, WallpaperApplier.minutesNow())
        }
    } else sys
}

internal fun fmtTime(ctx: Context, minutes: Int): String {
    val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, minutes / 60); set(Calendar.MINUTE, minutes % 60) }
    return android.text.format.DateFormat.getTimeFormat(ctx).format(c.time)
}

// ───────────── Previews (cached; the old image stays visible while a new one loads) ─────────────
private object PreviewCache {
    private val cache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bmp: Bitmap) { cache.put(key, bmp) }
}

/** Small, memory-cheap preview: power-of-two subsampling + RGB_565. */
internal fun decodePreview(f: File, target: Int): Bitmap? {
    if (!f.exists()) return null
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, o)
    var s = 1
    while (o.outWidth / (s * 2) >= target) s *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = s; inPreferredConfig = Bitmap.Config.RGB_565 }
    return BitmapFactory.decodeFile(f.path, opts)
}

@Composable
internal fun rememberPreview(file: File, version: Int, target: Int = 480): ImageBitmap? {
    val key = "${file.path}|${file.lastModified()}|${file.length()}|$target"
    var bmp by remember(file.path) { mutableStateOf(PreviewCache.get(key)) }
    LaunchedEffect(key, version) {
        bmp = PreviewCache.get(key)
            ?: withContext(Dispatchers.IO) { decodePreview(file, target) }?.also { PreviewCache.put(key, it) }
    }
    return remember(bmp) { bmp?.asImageBitmap() }
}

// ───────────── Layout blocks ─────────────
@Composable
internal fun Group(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title), Modifier.padding(start = 20.dp),
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            content = content
        )
    }
}

@Composable
internal fun GroupDivider() =
    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
internal fun SettingRow(
    title: String, desc: String?, modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (desc != null) Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

@Composable
internal fun ShapeIcon(icon: ImageVector, shape: Shape, container: Color, content: Color, size: Dp = 48.dp) {
    Box(Modifier.size(size).clip(shape).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = content)
    }
}

// ───────────── Controls ─────────────
@Composable
private fun rememberToggle(onChange: (Boolean) -> Unit): (Boolean) -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(onChange) {
        { v: Boolean ->
            haptic.performHapticFeedback(if (v) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onChange(v)
        }
    }
}

@Composable
internal fun AppSwitch(checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val toggle = rememberToggle(onChange)
    Switch(
        checked = checked, onCheckedChange = toggle, enabled = enabled,
        thumbContent = if (checked) {
            { Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
        } else null
    )
}

@Composable
internal fun SwitchItem(title: Int, desc: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val toggle = rememberToggle(onChange)
    SettingRow(
        title = stringResource(title), desc = desc,
        modifier = Modifier.clickable(enabled = enabled) { toggle(!checked) },
        trailing = { AppSwitch(checked, enabled, onChange) }
    )
}

@Composable
internal fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, label ->
            SegmentedButton(
                selected == i, { onSelect(i) },
                SegmentedButtonDefaults.itemShape(i, options.size)
            ) { Text(label, maxLines = 1) }
        }
    }
}

/** Plain tooltip with the platform position provider (keeps the tooltip inside the screen edges). */
@Composable
internal fun WithTooltip(text: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(text) } },
        state = rememberTooltipState(),
        content = content
    )
}

/** Expressive dialog: large rounded surface, frosted glass over the window when available. */
@Composable
internal fun ExpressiveDialog(
    title: String, onDismiss: () -> Unit, confirmText: String, onConfirm: () -> Unit,
    confirmEnabled: Boolean = true, content: @Composable ColumnScope.() -> Unit
) {
    val glass = rememberDialogGlass()
    BasicAlertDialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        DialogBlurEffect(glass)
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            Surface(
                Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (glass) 0.86f else 1f)
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    content()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.cancel)) }
                        TextButton(onClick = onConfirm, enabled = confirmEnabled, shapes = ButtonDefaults.shapes()) { Text(confirmText) }
                    }
                }
            }
        }
    }
}

// ───────────── Intents ─────────────
internal fun openAppInfo(ctx: Context) {
    ctx.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
    )
}

internal fun openUrl(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
