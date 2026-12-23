package com.minhtrong67.wallie

import android.app.WallpaperManager
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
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
    val haptic = LocalHapticFeedback.current
    val haze = rememberHazeState()
    // Vừa xoá ảnh cuối danh sách thì pager.currentPage tạm vượt phạm vi: KHÔNG thoát sớm (pager không được dựng thì không bao giờ tự co lại → màn hình trống, kẹt),
    // mà dùng tạm ảnh cuối để pager dựng và tự chỉnh về trang hợp lệ.
    val w = list.getOrNull(pager.currentPage) ?: list.lastOrNull() ?: return
    val isFav = w.id in favs
    // Nạp trước ảnh kế tiếp, nhưng chỉ khi người dùng đã dừng ở trang này ~1,2 giây (vuốt nhanh sẽ huỷ) → không giành băng thông với ảnh đang xem.
    // Thumbnail của ảnh kế bên đã có sẵn trong cache từ lưới nên vuốt qua vẫn thấy ngay.
    LaunchedEffect(pager.currentPage) {
        delay(1200)
        list.getOrNull(pager.currentPage + 1)?.let { SingletonImageLoader.get(ctx).enqueue(ImageRequest.Builder(ctx).data(it.url).build()) }
    }
    val isAdmin = me?.isAdmin == true
    val canManage = isAdmin
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialInt = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    // Không còn toast: xong việc thì rung nhẹ xác nhận (vòng xoay hiện trong lúc xử lý)
    fun run(block: suspend () -> Unit) = scope.launch {
        busy = true; applyMenu = false
        runCatching { block() }.onSuccess { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        busy = false
    }

    CompositionLocalProvider(LocalHazeState provides haze) { Box(Modifier.fillMaxSize().background(Color.Black)) {
        // beyondViewportPageCount = 0: chỉ trang đang xem tải ảnh gốc (trước đây 3 ảnh gốc ~MB tải cùng lúc trên một host)
        HorizontalPager(pager, Modifier.fillMaxSize().then(if (LocalFrosted.current) Modifier.hazeSource(haze) else Modifier), beyondViewportPageCount = 0) { i ->
            ProgressivePic(list[i].url, list[i].thumbUrl, list[i].title, Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { showUi = !showUi })
        }
        AnimatedVisibility(showUi, Modifier.align(Alignment.TopCenter), enter = fadeIn(fx) + slideInVertically(spatialInt) { -it / 2 }, exit = fadeOut(fx) + slideOutVertically(spatialInt) { -it / 2 }) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton({ vm.closeDetail() }) { Icon(AppIcons.ArrowBack, s.close) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton({ Img.share(ctx, w) }) { Icon(AppIcons.Share, s.share) }
                    FilledTonalIconToggleButton(isFav, { haptic.performHapticFeedback(HapticFeedbackType.LongPress); vm.toggleFav(w.id) }) { Icon(if (isFav) AppIcons.Favorite else AppIcons.FavoriteBorder, if (isFav) s.unfavorite else s.favorite) }
                }
            }
        }
        AnimatedVisibility(showUi, Modifier.align(Alignment.BottomCenter), enter = fadeIn(fx) + slideInVertically(spatialInt) { it / 2 }, exit = fadeOut(fx) + slideOutVertically(spatialInt) { it / 2 }) {
            val panelShape = RoundedCornerShape(32.dp)
            val panelBase = MaterialTheme.colorScheme.surfaceContainerHigh
            // Kính mờ chỉ ở đây: bảng thao tác nổi trên ảnh (blur ảnh phía sau, tint đậm hơn để chữ luôn dễ đọc)
            Surface(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp).frosted(panelShape, panelBase, tintAlpha = .72f),
                shape = panelShape, color = frostedFill(panelBase.copy(alpha = 0.95f)),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text(w.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            "${cats.label(w, s.vi)} • ${s.by} ${w.uploaderName}" + if (w.width > 0) " • ${w.width}×${w.height}" else "",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            Button({ applyMenu = true }, Modifier.fillMaxWidth().height(56.dp), enabled = !busy) { Icon(AppIcons.Wallpaper, null); Spacer(Modifier.width(8.dp)); Text(s.setWallpaper) }
                            DropdownMenu(applyMenu, { applyMenu = false }, shape = RoundedCornerShape(24.dp)) {
                                DropdownMenuItem({ Text(s.homeScreen) }, { run { Img.setWallpaper(ctx, w.url, WallpaperManager.FLAG_SYSTEM) } }, leadingIcon = { Icon(AppIcons.Home, null) })
                                DropdownMenuItem({ Text(s.lockScreen) }, { run { Img.setWallpaper(ctx, w.url, WallpaperManager.FLAG_LOCK) } }, leadingIcon = { Icon(AppIcons.Lock, null) })
                                DropdownMenuItem({ Text(s.both) }, { run { Img.setWallpaper(ctx, w.url, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK) } }, leadingIcon = { Icon(AppIcons.PhoneAndroid, null) })
                            }
                        }
                        FilledTonalIconButton({ run { Img.saveToGallery(ctx, w.url) } }, Modifier.size(56.dp), enabled = !busy) { Icon(AppIcons.Download, s.download) }
                        if (canManage) Box {
                            FilledTonalIconButton({ moreMenu = true }, Modifier.size(56.dp)) { Icon(AppIcons.MoreVert, s.more) }
                            DropdownMenu(moreMenu, { moreMenu = false }, shape = RoundedCornerShape(20.dp)) {
                                DropdownMenuItem({ Text(s.edit) }, { moreMenu = false; vm.openEditor(w) }, leadingIcon = { Icon(AppIcons.Edit, null) })
                                DropdownMenuItem({ Text(s.delete, color = MaterialTheme.colorScheme.error) }, { moreMenu = false; confirmDelete = true }, leadingIcon = { Icon(AppIcons.Delete, null, tint = MaterialTheme.colorScheme.error) })
                            }
                        }
                    }
                }
            }
        }
        if (busy) Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(enabled = false) {}, Alignment.Center) { ContainedLoadingIndicator(Modifier.size(72.dp)) }
    } }
    if (confirmDelete) ConfirmDialog(s.deleteTitle, "${w.title}\n${s.deleteBody}", s.delete, { confirmDelete = false; vm.delete(w.id) }, { confirmDelete = false }, destructive = true, icon = AppIcons.Delete)
}
