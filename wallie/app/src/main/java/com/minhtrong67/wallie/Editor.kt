package com.minhtrong67.wallie

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay

private const val MAX_TITLE = 60

/**
 * Toàn màn hình để bàn phím không che ô nhập: vùng nội dung cuộn + imePadding, nút hành động luôn nằm trên bàn phím.
 * Danh mục / danh mục con chọn bằng combobox.
 */
@Composable
fun EditorScreen(vm: AppViewModel, target: EditorTarget) {
    val s = LocalS.current
    val cs = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val me by vm.me.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    val st by vm.upload.collectAsStateWithLifecycle()
    val edit = target.edit
    val isAdmin = me?.isAdmin == true
    val ctx = LocalContext.current
    var orig by remember(target) { mutableStateOf<Uri?>(null) }     // ảnh gốc vừa chọn từ thư viện
    var uri by remember(target) { mutableStateOf<Uri?>(null) }      // ảnh đã cắt đúng tỉ lệ (file trong cache) – cái này mới được đăng
    var cropping by remember(target) { mutableStateOf(false) }
    var previewRatio by remember(target) { mutableFloatStateOf(2f) }
    var title by remember(target) { mutableStateOf(edit?.title.orEmpty()) }
    var cat by remember(target) { mutableStateOf(edit?.category ?: OTHER_ID) }
    var sub by remember(target) { mutableStateOf(edit?.subCategory.orEmpty()) }
    var zoom by remember { mutableStateOf(false) }
    var titleError by remember(target) { mutableStateOf(false) }
    val roots = remember(cats) { cats.roots() }
    val kids = remember(cats, cat) { cats.childrenOf(cat) }
    // Chọn ảnh xong là mở màn hình cắt luôn: ảnh đăng lên luôn đúng tỉ lệ điện thoại
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) { orig = it; cropping = true; vm.resetUpload() } }
    val busy = st is UploadState.Busy
    val done = st is UploadState.Done
    val hasImage = uri != null || edit != null
    fun pickImage() = pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    LaunchedEffect(st) {
        if (st is UploadState.Done) { vm.toast((st as UploadState.Done).msg); delay(600); vm.closeEditor() }
    }

    Box(Modifier.fillMaxSize()) {
    OverlaySurface {
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ vm.closeEditor() }, enabled = !busy) { Icon(AppIcons.Close, s.close) }
                Text(if (edit == null) s.uploadTitle else s.editTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                // ── Ảnh ──
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.width(110.dp).aspectRatio(if (uri != null) 1f / previewRatio else 9f / 18f).clip(RoundedCornerShape(24.dp)).background(cs.surfaceContainerHigh)
                            .clickable(enabled = !busy) { if (hasImage) zoom = true else pickImage() },
                        Alignment.Center,
                    ) {
                        when {
                            uri != null -> AsyncImage(uri, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            edit != null -> WallImage(edit.thumbUrl, edit.url, edit.title, Modifier.fillMaxSize())
                            else -> Icon(AppIcons.AddPhotoAlternate, null, Modifier.size(36.dp), tint = cs.primary)
                        }
                        if (hasImage) Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).size(30.dp).clip(CircleShape).background(cs.scrim.copy(alpha = .5f)), Alignment.Center) {
                            Icon(AppIcons.ZoomIn, s.zoomHint, Modifier.size(18.dp), tint = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (edit == null) {
                            FilledTonalButton(::pickImage, enabled = !busy) {
                                Icon(AppIcons.PhotoLibrary, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(if (uri == null) s.pickImage else s.changeImage)
                            }
                            if (orig != null && uri != null) OutlinedButton({ cropping = true }, enabled = !busy) {
                                Icon(AppIcons.Crop, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(s.cropAgain)
                            }
                            Text("${s.ratioRule}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        } else Text(s.imageLocked, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        if (hasImage) Text(s.zoomHint, style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }

                // ── Thông tin ──
                Panel(Modifier.fillMaxWidth(), RoundedCornerShape(28.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(s.infoSection, style = MaterialTheme.typography.titleSmall, color = cs.primary)
                        AppTextField(
                            title, { v -> titleError = false; val clean = v.replace('\n', ' '); if (clean.length > MAX_TITLE) { title = clean.take(MAX_TITLE); vm.toast(s.titleTooLong) } else title = clean }, Modifier.fillMaxWidth(), isError = titleError, label = { Text(s.titleHint) },
                            leadingIcon = { Icon(AppIcons.Title, null) }, singleLine = true, enabled = !busy, shape = RoundedCornerShape(16.dp),
                            supportingText = { Row(Modifier.fillMaxWidth()) { Text(s.titleSupport, Modifier.weight(1f)); Text("${title.length}/$MAX_TITLE") } },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                        )
                        ComboBox(
                            s.category, roots.map { ComboOption(it.id, it.name(s.vi), catIcon(it.id)) }, cat, { cat = it; sub = "" },
                            Modifier.fillMaxWidth(), enabled = !busy,
                        )
                        ComboBox(
                            s.subCategory, listOf(ComboOption("", s.noSub, AppIcons.Remove)) + kids.map { ComboOption(it.id, it.name(s.vi), AppIcons.SubdirectoryArrowRight) },
                            if (kids.isEmpty()) null else sub, { sub = it }, Modifier.fillMaxWidth(), enabled = !busy && kids.isNotEmpty(),
                            placeholder = if (kids.isEmpty()) s.noSubAvailable else s.noSub, leadingIcon = AppIcons.SubdirectoryArrowRight,
                        )
                    }
                }

                // ── Trạng thái xuất bản ──
                if (edit == null) Surface(shape = RoundedCornerShape(20.dp), color = cs.primaryContainer) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Public, null, tint = cs.onPrimaryContainer)
                        Text(s.publishNowHint, style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                    }
                }
                (st as? UploadState.Error)?.let {
                    Surface(shape = RoundedCornerShape(20.dp), color = cs.errorContainer) {
                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(AppIcons.ErrorOutline, null, tint = cs.onErrorContainer); Text(it.msg, color = cs.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            // Thanh hành động cố định – luôn nằm trên bàn phím
            Surface(tonalElevation = 2.dp, color = cs.surfaceContainer) {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), Alignment.Center) {
                    if (busy) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LoadingIndicator(Modifier.size(40.dp)); Text(s.uploading)
                    } else Button(
                        onClick = {
                            focus.clearFocus()
                            val err = validateTitle(s, title)
                            when {
                                edit == null && uri == null -> vm.toast(s.noImageSelected)
                                err != null -> { titleError = true; vm.toast(err) }
                                edit == null -> vm.submit(uri!!, title, cat, sub)
                                else -> vm.saveEdit(edit, title, cat, sub)
                            }
                        },
                        enabled = !done, modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Text(if (edit == null) s.submit else s.save)
                    }
                }
            }
        }
    }
    if (zoom) ZoomDialog(uri ?: edit?.url, { zoom = false })
    orig?.takeIf { cropping }?.let { src ->
        CropScreen(
            src,
            onCancel = { cropping = false; if (uri == null) orig = null },     // huỷ lần cắt đầu tiên → coi như chưa chọn ảnh
            onDone = { out ->
                uri = out; cropping = false; vm.resetUpload()
                Img.size(ctx, out)?.let { (w, h) -> previewRatio = h.toFloat() / w }
            },
        )
    }
    }
}
