@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gnort67.wallpaperswitcher

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun WallSet.label(): String = name.ifBlank { stringResource(R.string.default_set) }

private sealed interface SetDialog {
    data object New : SetDialog
    class Rename(val set: WallSet) : SetDialog
    class Delete(val set: WallSet) : SetDialog
}

@Composable
fun SetsScreen(
    p: Prefs, version: Int, contentPadding: PaddingValues,
    onSelect: (String) -> Unit, onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit, onDelete: (String) -> Unit,
    listState: LazyListState
) {
    var dialog by remember { mutableStateOf<SetDialog?>(null) }
    val haptic = LocalHapticFeedback.current
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(p.sets, key = { it.id }) { s ->
                SetCard(
                    s, s.id == p.activeId, version, p.sets.size > 1,
                    onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(s.id) },
                    onRename = { dialog = SetDialog.Rename(s) },
                    onDelete = { dialog = SetDialog.Delete(s) }
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = { dialog = SetDialog.New },
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text(stringResource(R.string.new_set)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                .padding(bottom = contentPadding.calculateBottomPadding())
        )
    }
    when (val d = dialog) {
        null -> {}
        is SetDialog.New -> NameDialog(R.string.new_set, "", R.string.create, { dialog = null }) {
            onCreate(it); dialog = null
        }
        is SetDialog.Rename -> NameDialog(R.string.rename, d.set.name, R.string.save, { dialog = null }) {
            onRename(d.set.id, it); dialog = null
        }
        is SetDialog.Delete -> ExpressiveDialog(
            title = stringResource(R.string.delete_set_title),
            onDismiss = { dialog = null },
            confirmText = stringResource(R.string.delete),
            onConfirm = { onDelete(d.set.id); dialog = null }
        ) { Text(stringResource(R.string.delete_set_text), style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun NameDialog(title: Int, initial: String, confirm: Int, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    ExpressiveDialog(
        title = stringResource(title), onDismiss = onDismiss,
        confirmText = stringResource(confirm), onConfirm = { onOk(text) }, confirmEnabled = text.isNotBlank()
    ) {
        OutlinedTextField(
            value = text, onValueChange = { if (it.length <= 24) text = it }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.set_name)) }
        )
    }
}

@Composable
private fun SetCard(
    set: WallSet, active: Boolean, version: Int, canDelete: Boolean,
    onClick: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit
) {
    val ctx = LocalContext.current
    val light = rememberPreview(WallpaperApplier.file(ctx, set.id, false), version, 240)
    val dark = rememberPreview(WallpaperApplier.file(ctx, set.id, true), version, 240)
    val container by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "set"
    )
    var menu by remember { mutableStateOf(false) }
    Card(
        onClick = onClick, shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(
            Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { MiniThumb(light); MiniThumb(dark) }
            Column(Modifier.weight(1f)) {
                Text(
                    set.label(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                val (text, color) = when {
                    active -> R.string.set_in_use to MaterialTheme.colorScheme.primary
                    light == null || dark == null -> R.string.set_incomplete to MaterialTheme.colorScheme.error
                    else -> R.string.set_tap to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(stringResource(text), style = MaterialTheme.typography.labelMedium, color = color)
            }
            Box {
                WithTooltip(stringResource(R.string.more_options)) {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more_options)) }
                }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.rename)) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menu = false; onRename() }
                    )
                    if (canDelete) DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete)) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                        onClick = { menu = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniThumb(bmp: ImageBitmap?) {
    Box(
        Modifier.width(48.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Rounded.Image, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
