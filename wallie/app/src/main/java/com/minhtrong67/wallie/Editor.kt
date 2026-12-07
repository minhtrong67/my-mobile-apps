package com.minhtrong67.wallie

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay

/**
 * Toàn màn hình (thay cho bottom sheet cũ) để bàn phím không che ô nhập:
 * vùng nội dung cuộn + imePadding, nút hành động nằm trên bàn phím.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(vm: AppViewModel, target: EditorTarget) {
    val s = LocalS.current
    val me by vm.me.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    val st by vm.upload.collectAsStateWithLifecycle()
    val edit = target.edit
    val isAdmin = me?.isAdmin == true
    var uri by remember(target) { mutableStateOf<Uri?>(null) }
    var title by remember(target) { mutableStateOf(edit?.title.orEmpty()) }
    var cat by remember(target) { mutableStateOf(edit?.category ?: OTHER_ID) }
    var sub by remember(target) { mutableStateOf(edit?.subCategory.orEmpty()) }
    var zoom by remember { mutableStateOf(false) }
    val roots = remember(cats) { cats.roots() }
    val kids = remember(cats, cat) { cats.childrenOf(cat) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) { uri = it; vm.resetUpload() } }
    val busy = st is UploadState.Busy
    val done = st is UploadState.Done

    LaunchedEffect(st) {
        if (st is UploadState.Done) { vm.toast((st as UploadState.Done).msg); delay(600); vm.closeEditor() }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().imePadding()) {
            TopAppBar(
                title = { Text(if (edit == null) s.uploadTitle else s.editTitle) },
                navigationIcon = { IconButton({ vm.closeEditor() }, enabled = !busy) { Icon(Icons.Rounded.Close, s.close) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // Xem trước 9:18 (nhỏ gọn để ô nhập vẫn thấy khi bật bàn phím)
                Box(
                    Modifier.height(200.dp).aspectRatio(9f / 18f).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable(enabled = !busy) {
                            if (uri != null || edit != null) zoom = true else pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    Alignment.Center,
                ) {
                    when {
                        uri != null -> AsyncImage(uri, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        edit != null -> AsyncImage(edit.thumbUrl.ifEmpty { edit.url }, edit.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(s.pickImage, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (uri != null || edit != null) Text(s.zoomHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (edit == null && uri != null && !busy) TextButton({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(s.changeImage) }
                if (edit != null) Text(s.imageLocked, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                OutlinedTextField(
                    title, { title = it }, Modifier.fillMaxWidth(), label = { Text(s.titleHint) }, supportingText = { Text(s.titleSupport) },
                    singleLine = true, enabled = !busy, shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.category, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        roots.forEach { c -> FilterChip(cat == c.id, { if (!busy) { cat = c.id; sub = "" } }, { Text(c.name(s.vi)) }) }
                    }
                }
                if (kids.isNotEmpty()) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.subCategory, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(sub.isBlank(), { if (!busy) sub = "" }, { Text(s.noSub) })
                        kids.forEach { c -> FilterChip(sub == c.id, { if (!busy) sub = if (sub == c.id) "" else c.id }, { Text(c.name(s.vi)) }) }
                    }
                }
                if (edit == null) Text(if (isAdmin) s.publishNowHint else s.reviewHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (edit != null && edit.status == Status.REJECTED && edit.note.isNotBlank() && !isAdmin)
                    Text("${s.rejectedNote}: ${edit.note}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                (st as? UploadState.Error)?.let { Text(it.msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                Spacer(Modifier.height(8.dp))
            }
            // Thanh hành động cố định – luôn nằm trên bàn phím
            Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surfaceContainer) {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), Alignment.Center) {
                    if (busy) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LoadingIndicator(Modifier.size(40.dp)); Text(s.uploading)
                    } else Button(
                        onClick = {
                            if (edit == null) uri?.let { vm.submit(it, title, cat, sub) } else vm.saveEdit(edit, title, cat, sub)
                        },
                        enabled = !done && (edit != null || uri != null), modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Text(when {
                            edit == null -> if (isAdmin) s.submit else s.sendForReview
                            edit.status == Status.REJECTED && !isAdmin -> s.resubmit
                            else -> s.save
                        })
                    }
                }
            }
        }
    }
    if (zoom) ZoomDialog(uri ?: edit?.url, { zoom = false })
}
