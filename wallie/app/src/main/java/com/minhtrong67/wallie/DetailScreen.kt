package com.minhtrong67.wallie

import android.app.WallpaperManager
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(vm: AppViewModel, d: DetailState) {
    val s = LocalS.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me by vm.me.collectAsStateWithLifecycle()
    val favs by vm.favIds.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    val list = d.list
    val pager = rememberPagerState(initialPage = d.index.coerceIn(0, (list.size - 1).coerceAtLeast(0))) { list.size }
    var showUi by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var applyMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var rejecting by remember { mutableStateOf(false) }
    var rejectNote by remember { mutableStateOf("") }
    val snack = remember { SnackbarHostState() }
    val w = list.getOrNull(pager.currentPage) ?: return
    val isFav = w.id in favs
    // Nạp trước ảnh kế tiếp / trước đó để vuốt qua là thấy ngay
    LaunchedEffect(pager.currentPage) {
        listOf(pager.currentPage - 1, pager.currentPage + 1).mapNotNull { list.getOrNull(it) }.forEach {
            SingletonImageLoader.get(ctx).enqueue(ImageRequest.Builder(ctx).data(it.url).build())
        }
    }
    val isAdmin = me?.isAdmin == true
    val canManage = isAdmin || w.uploaderId == me?.uid
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialInt = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    fun run(block: suspend () -> Unit, ok: String) = scope.launch {
        busy = true; applyMenu = false
        runCatching { block() }.onSuccess { snack.showSnackbar(ok) }.onFailure { snack.showSnackbar(s.failed) }
        busy = false
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { i ->
            ProgressivePic(list[i].url, list[i].thumbUrl, list[i].title, Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { showUi = !showUi })
        }
        AnimatedVisibility(showUi, Modifier.align(Alignment.TopCenter), enter = fadeIn(fx) + slideInVertically(spatialInt) { -it / 2 }, exit = fadeOut(fx) + slideOutVertically(spatialInt) { -it / 2 }) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton({ vm.closeDetail() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.close) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (w.status != Status.APPROVED) StatusPill(w.status)
                    FilledTonalIconButton({ Img.share(ctx, w) }) { Icon(Icons.Rounded.Share, s.share) }
                    FilledTonalIconToggleButton(isFav, { vm.toggleFav(w.id) }) { Icon(if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (isFav) s.unfavorite else s.favorite) }
                }
            }
        }
        AnimatedVisibility(showUi, Modifier.align(Alignment.BottomCenter), enter = fadeIn(fx) + slideInVertically(spatialInt) { it / 2 }, exit = fadeOut(fx) + slideOutVertically(spatialInt) { it / 2 }) {
            val glass = LocalGlass.current != null
            val panelShape = RoundedCornerShape(32.dp)
            Surface(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp).glassPanel(panelShape, MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .62f)),
                shape = panelShape, color = if (glass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text(w.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            "${cats.label(w, s.vi)} • ${s.by} ${w.uploaderName}" + if (w.width > 0) " • ${w.width}×${w.height}" else "",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (w.status == Status.REJECTED && w.note.isNotBlank() && canManage)
                            Text("${s.rejectedNote}: ${w.note}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
                    }
                    if (isAdmin && w.status == Status.PENDING) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button({ vm.approve(w) }, Modifier.weight(1f)) { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(s.approve) }
                        FilledTonalButton({ rejecting = true }, Modifier.weight(1f)) { Icon(Icons.Rounded.Close, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(s.reject) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            Button({ applyMenu = true }, Modifier.fillMaxWidth().height(56.dp), enabled = !busy) { Icon(Icons.Rounded.Wallpaper, null); Spacer(Modifier.width(8.dp)); Text(s.setWallpaper) }
                            DropdownMenu(applyMenu, { applyMenu = false }, shape = RoundedCornerShape(24.dp)) {
                                DropdownMenuItem({ Text(s.homeScreen) }, { run({ Img.setWallpaper(ctx, w.url, WallpaperManager.FLAG_SYSTEM) }, s.applied) }, leadingIcon = { Icon(Icons.Rounded.Home, null) })
                                DropdownMenuItem({ Text(s.lockScreen) }, { run({ Img.setWallpaper(ctx, w.url, WallpaperManager.FLAG_LOCK) }, s.applied) }, leadingIcon = { Icon(Icons.Rounded.Lock, null) })
                                DropdownMenuItem({ Text(s.both) }, { run({ Img.setWallpaper(ctx, w.url, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK) }, s.applied) }, leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null) })
                            }
                        }
                        FilledTonalIconButton({ run({ Img.saveToGallery(ctx, w.url) }, s.saved) }, Modifier.size(56.dp), enabled = !busy) { Icon(Icons.Rounded.Download, s.download) }
                        if (canManage) Box {
                            FilledTonalIconButton({ moreMenu = true }, Modifier.size(56.dp)) { Icon(Icons.Rounded.MoreVert, s.more) }
                            DropdownMenu(moreMenu, { moreMenu = false }, shape = RoundedCornerShape(20.dp)) {
                                DropdownMenuItem({ Text(s.edit) }, { moreMenu = false; vm.openEditor(w) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                                if (isAdmin && w.status == Status.APPROVED) DropdownMenuItem({ Text(s.reject) }, { moreMenu = false; rejecting = true }, leadingIcon = { Icon(Icons.Rounded.Close, null) })
                                DropdownMenuItem({ Text(s.delete, color = MaterialTheme.colorScheme.error) }, { moreMenu = false; confirmDelete = true }, leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) })
                            }
                        }
                    }
                }
            }
        }
        if (busy) Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(enabled = false) {}, Alignment.Center) { ContainedLoadingIndicator(Modifier.size(72.dp)) }
        AppSnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 220.dp))
    }
    if (confirmDelete) ConfirmDialog(s.deleteTitle, "${w.title}\n${s.deleteBody}", s.delete, { confirmDelete = false; vm.delete(w.id) }, { confirmDelete = false }, destructive = true, icon = Icons.Rounded.Delete)
    if (rejecting) AppDialog(
        onDismissRequest = { rejecting = false; rejectNote = "" }, icon = { Icon(Icons.Rounded.Close, null) }, title = { Text(s.rejectTitle) },
        text = { GlassTextField(rejectNote, { rejectNote = it }, label = { Text(s.rejectReasonHint) }, supportingText = { Text(s.rejectReasonSupport) }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton({ vm.reject(w, rejectNote); rejecting = false; rejectNote = "" }) { Text(s.reject, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ rejecting = false; rejectNote = "" }) { Text(s.cancel) } },
    )
}
