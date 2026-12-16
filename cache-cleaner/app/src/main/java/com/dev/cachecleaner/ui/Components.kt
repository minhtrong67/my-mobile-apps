package com.dev.cachecleaner.ui

import android.content.Context
import android.text.format.Formatter
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.dev.cachecleaner.R
import com.dev.cachecleaner.data.AppCacheInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun formatSize(context: Context, bytes: Long): String =
    Formatter.formatShortFileSize(context, bytes.coerceAtLeast(0L))

/** Hình bánh quy 9 cánh đặc trưng của Material 3 Expressive. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookieBadge(
    size: Dp,
    containerColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(MaterialShapes.Cookie9Sided.toShape())
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HeroCard(totalBytes: Long, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val animated by animateFloatAsState(
        targetValue = totalBytes.toFloat(),
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "totalBytes",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            CookieBadge(size = 84.dp, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.hero_label),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                )
                Text(
                    text = formatSize(context, animated.toLong()),
                    style = MaterialTheme.typography.displaySmallEmphasized,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.hero_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Bo góc kiểu danh sách phân đoạn: đầu/cuối bo lớn, giữa bo nhỏ. */
fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val big = CornerSize(24.dp)
    val small = CornerSize(6.dp)
    val first = index == 0
    val last = index == count - 1
    return RoundedCornerShape(
        topStart = if (first) big else small,
        topEnd = if (first) big else small,
        bottomStart = if (last) big else small,
        bottomEnd = if (last) big else small,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppRow(
    app: AppCacheInfo,
    selected: Boolean,
    shape: RoundedCornerShape,
    onToggle: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false,
) {
    val context = LocalContext.current
    val container by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "rowColor",
    )
    Surface(
        onClick = onToggle,
        shape = shape,
        color = container,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AppIcon(packageName = app.packageName, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatSize(context, app.cacheBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isLarge) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.badge_large),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
            Checkbox(checked = selected, onCheckedChange = null)
            FilledTonalIconButton(
                onClick = onInfo,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = stringResource(R.string.app_info),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GuidedCard(
    index: Int,
    total: Int,
    appLabel: String,
    onOpen: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = index.toFloat() / total.coerceAtLeast(1),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "guidedProgress",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.guided_title, index + 1, total),
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
            Text(text = appLabel, style = MaterialTheme.typography.bodyLarge)
            LinearWavyProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.guided_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = onOpen,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.guided_open))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onSkip) { Text(stringResource(R.string.guided_skip)) }
                TextButton(onClick = onStop) { Text(stringResource(R.string.guided_stop)) }
            }
        }
    }
}

/** Gợi ý chọn nhanh các app đang giữ nhiều cache nhất. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SuggestCard(
    count: Int,
    totalBytes: Long,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.suggest_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                Text(
                    text = stringResource(R.string.suggest_body, count, formatSize(context, totalBytes)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(onClick = onSelect, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.suggest_action))
            }
        }
    }
}

/** Thẻ hiển thị tiến độ khi dịch vụ trợ năng đang tự động dọn. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AutoCard(
    index: Int,
    total: Int,
    appLabel: String,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = index.toFloat() / total.coerceAtLeast(1),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "autoProgress",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.auto_title, index + 1, total),
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
            Text(text = appLabel, style = MaterialTheme.typography.bodyLarge)
            LinearWavyProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.auto_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onStop) { Text(stringResource(R.string.auto_stop)) }
        }
    }
}

/** Hướng dẫn bật trợ năng + quyền hiển thị trên ứng dụng khác. */
@Composable
fun SetupDialog(
    a11yEnabled: Boolean,
    overlayGranted: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenOwnAppInfo: () -> Unit,
    onManual: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.setup_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.setup_body))
                if (!a11yEnabled) {
                    FilledTonalButton(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.setup_accessibility))
                    }
                    TextButton(onClick = onOpenOwnAppInfo, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.setup_restricted))
                    }
                }
                if (!overlayGranted) {
                    FilledTonalButton(onClick = onOpenOverlay, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.setup_overlay))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onManual) { Text(stringResource(R.string.setup_manual)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.setup_close)) } },
    )
}

private object IconCache {
    private val cache = LruCache<String, ImageBitmap>(200)
    fun get(key: String): ImageBitmap? = cache.get(key)
    fun put(key: String, value: ImageBitmap) {
        cache.put(key, value)
    }
}

@Composable
fun AppIcon(packageName: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState(initialValue = IconCache.get(packageName), packageName) {
        if (value == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    context.packageManager.getApplicationIcon(packageName)
                        .toBitmap(128, 128)
                        .asImageBitmap()
                }.getOrNull()
            }
            if (loaded != null) {
                IconCache.put(packageName, loaded)
                value = loaded
            }
        }
    }
    val image = bitmap
    if (image != null) {
        Image(bitmap = image, contentDescription = null, modifier = modifier.size(size))
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}
