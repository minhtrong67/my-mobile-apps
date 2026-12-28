package com.minhtrong67.wallie

import android.Manifest
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.CompositingStrategy
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class Dest { Explore, Favorites, Categories, Settings }

@Composable
fun App(vm: AppViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val s = remember(prefs.lang) { S(prefs.lang == "vi" || (prefs.lang == "system" && Locale.getDefault().language == "vi")) }
    // Cỡ chữ: nhân thêm hệ số vào fontScale của hệ thống (chỉ ảnh hưởng đơn vị sp)
    val density = LocalDensity.current
    val k = when (prefs.fontSize) { 0 -> .9f; 2 -> 1.15f; else -> 1f }
    // Biểu tượng thanh trạng thái / điều hướng luôn tương phản với giao diện đang chọn (kể cả khi khác hệ thống)
    val activity = LocalContext.current as ComponentActivity
    val dark = isDark(prefs)
    DisposableEffect(dark) {
        val bars = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        activity.enableEdgeToEdge(bars, bars)
        onDispose { }
    }
    CompositionLocalProvider(LocalS provides s, LocalDensity provides Density(density.density, density.fontScale * k)) {
        WallTheme(prefs) {
            ProvideShimmer {
                Box(Modifier.fillMaxSize()) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Root(vm, prefs) }
                    if (prefs.seasonFx) SeasonFx(resolveSeason(prefs.season), dark)   // hạt theo mùa, không chặn cảm ứng
                }
            }
        }
    }
}

@Composable
private fun Root(vm: AppViewModel, prefs: Prefs) {
    val ready by vm.ready.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val detail by vm.detail.collectAsStateWithLifecycle()
    val editor by vm.editor.collectAsStateWithLifecycle()

    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    var manageOpen by rememberSaveable { mutableStateOf(false) }   // màn Quản lý, mở từ Cài đặt (chỉ admin)
    val showManage = manageOpen && me?.isAdmin == true
    val spatialOffset = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    // Màn hình chờ: giờ chỉ là nền trống, vòng quay chỉ hiện nếu chờ quá ~0,4s (đa số lần vào app là tức thì → không nháy một vòng quay rồi biến mất).
    // Chuyển cảnh chỉ mờ dần (không còn lò xo phóng to cả màn hình) → nhẹ hơn hẳn, nhất là bản debug.
    var spinner by remember { mutableStateOf(false) }
    LaunchedEffect(ready) { if (!ready) { delay(400); spinner = true } }
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(targetState = if (!ready) 0 else if (me == null) 1 else 2, transitionSpec = {
            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
        }, label = "root") { st ->
            when (st) {
                0 -> Box(Modifier.fillMaxSize(), Alignment.Center) { if (spinner) LoadingIndicator(Modifier.size(72.dp)) }
                1 -> LoginScreen(vm)
                else -> MainScreen(vm, prefs, overlayOpen = showManage || detail != null || editor != null) { manageOpen = true }
            }
        }

        // Quản lý: nằm dưới lớp chi tiết ảnh / đăng ảnh để hai màn đó mở đè lên được
        AnimatedVisibility(visible = showManage, enter = fadeIn(fade) + slideInVertically(spatialOffset) { it / 6 }, exit = fadeOut(fade) + slideOutVertically(spatialOffset) { it / 6 }) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                CompositionLocalProvider(LocalNavVisible provides false) { ManageScreen(vm) { manageOpen = false } }
            }
        }
        BackHandler(enabled = showManage) { manageOpen = false }

        // Chi tiết ảnh: phóng to + mờ dần
        var lastDetail by remember { mutableStateOf<DetailState?>(null) }
        if (detail != null) lastDetail = detail
        AnimatedVisibility(visible = detail != null, enter = fadeIn(fade) + scaleIn(spatial, 0.9f), exit = fadeOut(fade) + scaleOut(spatial, 0.9f)) {
            // key(nonce): mỗi lần mở ảnh là một màn hình chi tiết mới (pager mới, đúng trang được chạm) – không dùng lại pager cũ
            lastDetail?.let { d -> key(d.nonce) { DetailScreen(vm, d) } }
        }
        BackHandler(enabled = detail != null) { vm.closeDetail() }

        // Đăng / sửa ảnh: trượt từ dưới lên
        var lastEditor by remember { mutableStateOf<EditorTarget?>(null) }
        if (editor != null) lastEditor = editor
        AnimatedVisibility(visible = editor != null, enter = fadeIn(fade) + slideInVertically(spatialOffset) { it / 6 }, exit = fadeOut(fade) + slideOutVertically(spatialOffset) { it / 6 }) {
            lastEditor?.let { e -> EditorScreen(vm, e) }
        }
        BackHandler(enabled = editor != null) { vm.closeEditor() }

    }
}

@Composable
private fun MainScreen(vm: AppViewModel, prefs: Prefs, overlayOpen: Boolean, onManage: () -> Unit) {
    val s = LocalS.current
    val dests = Dest.entries
    val pager = rememberPagerState { dests.size }
    val scope = rememberCoroutineScope()
    BackHandler(enabled = pager.currentPage != 0 && !overlayOpen) { scope.launch { pager.animateScrollToPage(0) } }

    // Ẩn dock khi cuộn xuống, hiện lại khi cuộn lên (tắt/bật trong Cài đặt)
    var navVisible by remember { mutableStateOf(true) }
    val showNav = navVisible || !prefs.hideNav
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -10f) navVisible = false else if (available.y > 10f) navVisible = true
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(pager.currentPage) { navVisible = true }

    val items = dests.map {
        when (it) {
            Dest.Explore -> NavItem(AppIcons.Explore, s.explore)
            Dest.Favorites -> NavItem(AppIcons.Favorite, s.favorites)
            Dest.Categories -> NavItem(AppIcons.Category, s.categories)
            Dest.Settings -> NavItem(AppIcons.Settings, s.settings)
        }
    }
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialOffset = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    val haze = rememberHazeState()   // nguồn làm mờ cho thanh điều hướng nổi (lớp kính duy nhất ở màn hình chính)
    // Các trang bên cạnh (Yêu thích, Danh mục…) chỉ dựng sẵn sau khi trang đầu đã hiện xong: lúc mở app chỉ dựng đúng một trang → khung hình đầu nhẹ hơn nhiều
    var warm by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(1200); warm = true }
    val revealNav = remember { { navVisible = true } }
    CompositionLocalProvider(LocalNavVisible provides showNav, LocalHazeState provides haze, LocalRevealNav provides revealNav) {
        Box(Modifier.fillMaxSize()) {
            // Vuốt ngang để chuyển màn hình; dock đồng bộ với trang đang xem
            // hazeSource chỉ gắn khi bật kính mờ: nếu không, nó ghi lại toàn bộ nội dung vào một layer ở mỗi khung hình mà không để làm gì
            HorizontalPager(pager, Modifier.fillMaxSize().nestedScroll(connection).then(if (prefs.frosted) Modifier.hazeSource(haze) else Modifier), beyondViewportPageCount = if (warm) 1 else 0, key = { dests[it] }) { i ->
                CompositionLocalProvider(LocalPageActive provides (pager.currentPage == i)) {
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        compositingStrategy = CompositingStrategy.ModulateAlpha   // alpha < 1 không còn buộc vẽ cả trang vào buffer riêng mỗi khung hình khi vuốt
                        val o = abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                        alpha = 1f - 0.5f * o; scaleX = 1f - 0.06f * o; scaleY = scaleX
                    }) {
                        when (dests[i]) {
                            Dest.Explore -> ExploreScreen(vm)
                            Dest.Favorites -> FavoritesScreen(vm)
                            Dest.Categories -> CategoriesScreen(vm)
                            Dest.Settings -> SettingsScreen(vm, onManage)
                        }
                    }
                }
            }
            AnimatedVisibility(
                showNav, Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(fade) + slideInVertically(spatialOffset) { it }, exit = fadeOut(fade) + slideOutVertically(spatialOffset) { it },
            ) {
                FloatingNavBar(items, pager.currentPage, { scope.launch { pager.animateScrollToPage(it) } }, Modifier.navigationBarsPadding().padding(bottom = 12.dp))
            }
        }
    }
}
