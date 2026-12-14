package com.expenser.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expenser.app.ui.theme.LocalIncomeColors
import kotlinx.coroutines.delay

enum class ToastKind { SUCCESS, ERROR, INFO, WARNING }

data class ToastData(val text: String, val kind: ToastKind, val id: Long = System.nanoTime())

/** Picks a variant from a string resource name, e.g. "tx_added" -> success, "import_error" -> error. */
fun toastKindFor(entryName: String): ToastKind {
    val n = entryName.lowercase()
    return when {
        listOf("error", "denied", "failed", "invalid", "insufficient").any { n.contains(it) } -> ToastKind.ERROR
        listOf("empty", "skipped", "in_use", "same_wallet", "no_match", "keep_one").any { n.contains(it) } -> ToastKind.WARNING
        listOf("added", "updated", "deleted", "saved", "exported", "imported", "copied", "success", "_on", "created", "changed", "done").any { n.contains(it) } -> ToastKind.SUCCESS
        else -> ToastKind.INFO
    }
}

/** How long a toast stays: long enough to read (about 20 characters per second), never under 2 s or over 4.5 s. */
private fun toastMillis(t: ToastData): Long {
    val base = 1600L + t.text.length * 45L
    val bonus = if (t.kind == ToastKind.ERROR || t.kind == ToastKind.WARNING) 700L else 0L
    return (base + bonus).coerceIn(2200L, 4500L)
}

/**
 * Compact toast pinned under the status bar. Colours come from the theme (readable in light, dark and Material You),
 * the text is limited to two lines, and a tap dismisses it early.
 */
@Composable
fun BoxScope.AppToastHost(data: ToastData?, onDone: (Long) -> Unit) {
    var shown by remember { mutableStateOf<ToastData?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(data?.id) {
        if (data != null) {
            shown = data; visible = true
            delay(toastMillis(data))
            visible = false
            delay(300)
            onDone(data.id)
        }
    }
    AnimatedVisibility(
        visible && shown != null,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(180)),
    ) {
        val t = shown ?: return@AnimatedVisibility
        val cs = MaterialTheme.colorScheme
        val income = LocalIncomeColors.current
        val (bg, fg, icon) = when (t.kind) {
            ToastKind.SUCCESS -> Triple(income.container, income.onContainer, Icons.Rounded.CheckCircle)
            ToastKind.ERROR -> Triple(cs.errorContainer, cs.onErrorContainer, Icons.Rounded.ErrorOutline)
            ToastKind.WARNING -> Triple(cs.tertiaryContainer, cs.onTertiaryContainer, Icons.Rounded.WarningAmber)
            ToastKind.INFO -> Triple(cs.inverseSurface, cs.inverseOnSurface, Icons.Rounded.Info)
        }
        Surface(
            shape = RoundedCornerShape(20.dp), color = bg, contentColor = fg, shadowElevation = 6.dp,
            modifier = Modifier.widthIn(max = 420.dp).clickable { visible = false },
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(t.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            }
        }
    }
}
