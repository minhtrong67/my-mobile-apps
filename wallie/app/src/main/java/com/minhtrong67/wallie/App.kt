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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class Dest { Explore, Favorites, Categories, Manage, Settings }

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
    val myUploads by vm.myUploads.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    // Toast mới thay toast cũ ngay (không xếp hàng chờ), tự tắt sau ~4 giây
    LaunchedEffect(Unit) { vm.messages.collect { msg -> snack.currentSnackbarData?.dismiss(); launch { snack.showSnackbar(msg) } } }

    // Xin quyền thông báo (Android 13+) sau khi đăng nhập
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(me) { if (me != null && Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }

    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val spatialOffset = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(targetState = if (!ready) 0 else if (me == null) 1 else 2, transitionSpec = {
            (fadeIn(fade) + scaleIn(spatial, 0.96f)) togetherWith fadeOut(fade)
        }, label = "root") { st ->
            when (st) {
                0 -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator(Modifier.size(72.dp)) }
                1 -> LoginScreen(vm)
                else -> MainScreen(vm, prefs)
            }
        }

        // Ảnh của tôi (mở từ Cài đặt → Hồ sơ): trượt từ phải sang
        AnimatedVisibility(myUploads, enter = fadeIn(fade) + slideInHorizontally(spatialOffset) { it / 4 }, exit = fadeOut(fade) + slideOutHorizontally(spatialOffset) { it / 4 }) { MyUploadsScreen(vm) }
        BackHandler(enabled = myUploads) { vm.closeMyUploads() }

        // Chi tiết ảnh: phóng to + mờ dần
        var lastDetail by remember { mutableStateOf<DetailState?>(null) }
        if (detail != null) lastDetail = detail
        AnimatedVisibility(visible = detail != null, enter = fadeIn(fade) + scaleIn(spatial, 0.9f), exit = fadeOut(fade) + scaleOut(spatial, 0.9f)) {
            lastDetail?.let { d -> DetailScreen(vm, d) }
        }
        BackHandler(enabled = detail != null) { vm.closeDetail() }

        // Đăng / sửa ảnh: trượt từ dưới lên
        var lastEditor by remember { mutableStateOf<EditorTarget?>(null) }
        if (editor != null) lastEditor = editor
        AnimatedVisibility(visible = editor != null, enter = fadeIn(fade) + slideInVertically(spatialOffset) { it / 6 }, exit = fadeOut(fade) + slideOutVertically(spatialOffset) { it / 6 }) {
            lastEditor?.let { e -> EditorScreen(vm, e) }
        }
        BackHandler(enabled = editor != null) { vm.closeEditor() }

        AppSnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (detail == null && editor == null && !myUploads && me != null) 88.dp else 8.dp))
    }
}

@Composable
private fun MainScreen(vm: AppViewModel, prefs: Prefs) {
    val s = LocalS.current
    val me by vm.me.collectAsStateWithLifecycle()
    val pending by vm.pending.collectAsStateWithLifecycle()
    val isAdmin = me?.isAdmin == true
    val dests = remember(isAdmin) { Dest.entries.filter { it != Dest.Manage || isAdmin } }
    val pager = rememberPagerState { dests.size }
    val scope = rememberCoroutineScope()
    BackHandler(enabled = pager.currentPage != 0) { scope.launch { pager.animateScrollToPage(0) } }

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
            Dest.Explore -> NavItem(Icons.Rounded.Explore, s.explore)
            Dest.Favorites -> NavItem(Icons.Rounded.Favorite, s.favorites)
            Dest.Categories -> NavItem(Icons.Rounded.Category, s.categories)
            Dest.Manage -> NavItem(Icons.Rounded.AdminPanelSettings, s.manage, pending.size)
            Dest.Settings -> NavItem(Icons.Rounded.Settings, s.settings)
        }
    }
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialOffset = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    val haze = rememberHazeState()   // nguồn làm mờ cho thanh điều hướng nổi (lớp kính duy nhất ở màn hình chính)
    CompositionLocalProvider(LocalNavVisible provides showNav, LocalHazeState provides haze) {
        Box(Modifier.fillMaxSize()) {
            // Vuốt ngang để chuyển màn hình; dock đồng bộ với trang đang xem
            HorizontalPager(pager, Modifier.fillMaxSize().nestedScroll(connection).hazeSource(haze), beyondViewportPageCount = 1, key = { dests[it] }) { i ->
                CompositionLocalProvider(LocalPageActive provides (pager.currentPage == i)) {
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        val o = abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                        alpha = 1f - 0.5f * o; scaleX = 1f - 0.06f * o; scaleY = scaleX
                    }) {
                        when (dests[i]) {
                            Dest.Explore -> ExploreScreen(vm)
                            Dest.Favorites -> FavoritesScreen(vm)
                            Dest.Categories -> CategoriesScreen(vm)
                            Dest.Manage -> ManageScreen(vm)
                            Dest.Settings -> SettingsScreen(vm)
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
