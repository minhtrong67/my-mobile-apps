@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.minhtrong67.wifivault.ui.components.*
import android.graphics.Color as AColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.rememberLazyListState
import com.minhtrong67.wifivault.ui.screens.BrandSplash
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.wifivault.AppViewModel
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.AppSettings
import com.minhtrong67.wifivault.data.AuthState
import com.minhtrong67.wifivault.ui.screens.CategoriesScreen
import com.minhtrong67.wifivault.ui.screens.HomeScreen
import com.minhtrong67.wifivault.ui.screens.LoginScreen
import com.minhtrong67.wifivault.ui.screens.SettingsScreen
import com.minhtrong67.wifivault.ui.screens.StatsScreen
import com.minhtrong67.wifivault.ui.screens.WifiScreen
import com.minhtrong67.wifivault.ui.theme.WifiVaultTheme
import com.minhtrong67.wifivault.ui.theme.resolveDarkTheme

@Composable
fun WifiVaultApp(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val s = settings ?: return // splash hệ thống vẫn che trong lúc đọc cài đặt
    WifiVaultTheme(s) {
        SystemBarsEffect(resolveDarkTheme(s.themeMode))
        val auth by vm.authState.collectAsStateWithLifecycle()
        var lastUser by remember { mutableStateOf<AuthState.SignedIn?>(null) }
        (auth as? AuthState.SignedIn)?.let { lastUser = it }

        val phase = when {
            auth is AuthState.Loading -> 0
            auth is AuthState.SignedOut -> 1
            else -> 2
        }

        CompositionLocalProvider(LocalGlass provides s.glass) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AnimatedContent(
                targetState = phase,
                transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
                label = "auth",
            ) { p ->
                when (p) {
                    0 -> BrandSplash()
                    1 -> LoginScreen(events = vm.events, onSignIn = { vm.signIn(it) })
                    else -> lastUser?.let { MainScaffold(vm, it, s) }
                }
            }
        }
        }
    }
}

/** Thanh trạng thái + thanh điều hướng trong suốt (edge-to-edge), biểu tượng đổi màu theo giao diện */
@Composable
private fun SystemBarsEffect(dark: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(dark) {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AColor.TRANSPARENT, AColor.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(AColor.argb(0xE6, 0xFF, 0xFF, 0xFF), AColor.argb(0x80, 0x1B, 0x1B, 0x1B)) { dark },
        )
        onDispose { }
    }
}

private class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector, val selectedIcon: ImageVector)

private val Tabs = listOf(
    Tab("home", R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    Tab("wifi", R.string.nav_wifi, Icons.Outlined.Wifi, Icons.Filled.Wifi),
    Tab("categories", R.string.nav_categories, Icons.Outlined.Sell, Icons.Filled.Sell),
    Tab("settings", R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings),
)

@Composable
private fun MainScaffold(vm: AppViewModel, user: AuthState.SignedIn, settings: AppSettings) {
    val vault by vm.vault.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Chỉ lấy trang khởi động một lần: đổi cài đặt "Trang khởi động" không được đẩy người dùng ra khỏi màn Cài đặt
    val startPage = remember { Tabs.indexOfFirst { it.route == settings.startPage.route }.coerceAtLeast(0) }
    val pager = rememberPagerState(initialPage = startPage) { Tabs.size }
    // Trạng thái cuộn của từng tab nằm ở đây nên vẫn được giữ khi trang bị giải phóng (không phải dựng cả 5 trang lúc mở app)
    val wifiList = rememberLazyListState()
    val catList = rememberLazyListState()
    val statsList = rememberLazyListState()
    val settingsList = rememberLazyListState()
    fun go(page: Int) { scope.launch { pager.animateScrollToPage(page) } }

    LaunchedEffect(Unit) {
        vm.events.collect { m ->
            launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
            }
        }
    }

    var showStats by rememberSaveable { mutableStateOf(false) }
    BackHandler(showStats) { showStats = false }

    var scrolledDown by remember { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage, settings.hideDock) { scrolledDown = false }
    val dockScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < -6f) scrolledDown = true else if (consumed.y > 6f || available.y > 0f) scrolledDown = false
                return Offset.Zero
            }
        }
    }
    val hidden by animateFloatAsState(if (settings.hideDock && scrolledDown) 1f else 0f, label = "dockHide")
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockSpace = navInset + 84.dp
    val backdrop = rememberGraphicsLayer()
    val background = MaterialTheme.colorScheme.background

    CompositionLocalProvider(
        LocalShowDock provides { scrolledDown = false },
        LocalDockSpace provides dockSpace,
        LocalFabLift provides lerp(dockSpace, navInset, hidden.coerceIn(0f, 1f)),
    ) {
    Box(Modifier.fillMaxSize()) {
        val source = if (settings.glass && canBlur) Modifier.glassSource(backdrop) else Modifier
        Box(Modifier.fillMaxSize().then(source).background(background).nestedScroll(dockScroll)) {
        // Vuốt ngang để chuyển màn hình; chỉ dựng trang hiện tại + trang kế bên (nhẹ hơn nhiều lúc khởi động)
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 0,
            key = { Tabs[it].route },
        ) { page ->
            when (Tabs[page].route) {
                "home" -> HomeScreen(
                    user = user, vault = vault,
                    onSeeAll = { go(1) },
                    onOpenWifi = { name -> vm.updateFilters { it.copy(query = name, category = "") }; go(1) },
                )
                "wifi" -> WifiScreen(vm, vault, filters, wifiList)
                "categories" -> CategoriesScreen(vm, vault, catList)
                else -> SettingsScreen(vm, user, settings, vault, settingsList, onOpenStats = { showStats = true })
            }
        }
        }
        if (!showStats) FloatingDock(
            Tabs.map { DockItem(stringResource(it.label), it.icon, it.selectedIcon) },
            pager.currentPage, { go(it) }, backdrop,
            Modifier.align(Alignment.BottomCenter)
                .offset { IntOffset(0, (hidden * dockSpace.toPx()).toInt()) }
                .navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        )
        if (showStats) Surface(Modifier.fillMaxSize(), color = background) {
            CompositionLocalProvider(LocalDockSpace provides navInset, LocalFabLift provides navInset) {
                StatsScreen(vm, vault, statsList, onBack = { showStats = false })
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = if (showStats) navInset else dockSpace))
    }
    }
}
