package com.minhtrong67.streaklogger.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.minhtrong67.streaklogger.ui.components.GlassEdge
import com.minhtrong67.streaklogger.ui.components.LocalBottomBarHeight
import com.minhtrong67.streaklogger.ui.components.backdropSource
import com.minhtrong67.streaklogger.ui.components.frostedGlass
import com.minhtrong67.streaklogger.ui.components.rememberBackdropState
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.data.AppSettings
import com.minhtrong67.streaklogger.data.SessionUser
import com.minhtrong67.streaklogger.data.connectivityFlow
import com.minhtrong67.streaklogger.ui.components.BrandMark
import com.minhtrong67.streaklogger.ui.components.LIcon
import com.minhtrong67.streaklogger.ui.screens.JournalScreen
import com.minhtrong67.streaklogger.ui.screens.LoginScreen
import com.minhtrong67.streaklogger.ui.screens.SettingsScreen
import com.minhtrong67.streaklogger.ui.screens.StatsScreen
import com.minhtrong67.streaklogger.ui.screens.TimeStreakScreen
import com.minhtrong67.streaklogger.ui.theme.StreakTheme

/** Cổng vào: chờ xác định phiên → đăng nhập hoặc vào ứng dụng chính, chuyển cảnh bằng mờ dần. */
@Composable
fun AppRoot(settings: AppSettings) {
    val session: SessionViewModel = viewModel(factory = AppViewModelFactory)
    val auth by session.authState.collectAsStateWithLifecycle()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        AnimatedContent(
            targetState = auth,
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "root",
        ) { state ->
            when (state) {
                AuthState.Loading -> BootScreen()
                AuthState.SignedOut -> LoginScreen(session)
                is AuthState.SignedIn -> MainShell(state.user, settings, session)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BootScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            BrandMark(size = 96.dp)
            LoadingIndicator()
        }
    }
}

private enum class Tab(val short: Int, val icon: Int) {
    STREAK(R.string.nav_short_time_streaks, R.drawable.ic_hourglass),
    JOURNAL(R.string.nav_short_streak_posts, R.drawable.ic_notebook_text),
    STATS(R.string.nav_short_statistics, R.drawable.ic_chart_column),
    SETTINGS(R.string.nav_short_settings, R.drawable.ic_settings),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainShell(user: SessionUser, settings: AppSettings, session: SessionViewModel) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val cs = MaterialTheme.colorScheme
    val data: DataViewModel = viewModel(factory = AppViewModelFactory)
    val settingsVm: SettingsViewModel = viewModel(factory = AppViewModelFactory)
    // Vuốt ngang để chuyển màn hình; bấm thanh điều hướng cũng cuộn mượt tới trang tương ứng.
    val pagerState = rememberPagerState(initialPage = 0) { Tab.entries.size }
    val scope = rememberCoroutineScope()
    val tabIndex = pagerState.currentPage
    val journalState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    var lastKind by remember { mutableStateOf(MessageKind.INFO) }
    val online by remember { context.connectivityFlow() }.collectAsStateWithLifecycle(initialValue = true)
    val backdrop = rememberBackdropState()
    var bottomBarPx by remember { mutableIntStateOf(0) }

    // Thông báo ngắn hiện ở đầu màn hình, dưới thanh tiêu đề (không che nút nổi hay thanh điều hướng).
    // Thông báo mới thay ngay thông báo cũ; lỗi và cảnh báo hiện lâu hơn một chút.
    LaunchedEffect(data) {
        data.messages.collect { msg ->
            lastKind = msg.kind
            snackbar.currentSnackbarData?.dismiss()
            val text = context.getString(msg.res, *msg.args.toTypedArray())
            val millis = if (msg.kind == MessageKind.ERROR || msg.kind == MessageKind.WARNING) 3500L else 2200L
            launch {
                val timer = launch { delay(millis); snackbar.currentSnackbarData?.dismiss() }
                snackbar.showSnackbar(text, duration = SnackbarDuration.Indefinite)
                timer.cancel()
            }
        }
    }
    BackHandler(enabled = tabIndex != 0) { scope.launch { pagerState.animateScrollToPage(0) } }

    Box(Modifier.fillMaxSize().background(cs.surface)) {
        // Nội dung kéo dài xuống dưới thanh điều hướng để thanh có thể làm mờ nó; mỗi màn hình tự chừa chỗ qua LocalBottomBarHeight.
        CompositionLocalProvider(LocalBottomBarHeight provides with(density) { bottomBarPx.toDp() }) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().backdropSource(backdrop),
                key = { it },
            ) { index ->
                when (Tab.entries[index]) {
                    Tab.STREAK -> TimeStreakScreen(data)
                    Tab.JOURNAL -> JournalScreen(data, journalState)
                    Tab.STATS -> StatsScreen(data)
                    Tab.SETTINGS -> SettingsScreen(user, settings, settingsVm, data, onSignOut = { session.signOut(context) })
                }
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).onSizeChanged { bottomBarPx = it.height }) {
            // Banner ngoại tuyến: dữ liệu vẫn xem và ghi được, sẽ tự đồng bộ khi có mạng lại.
            AnimatedVisibility(!online, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Surface(Modifier.fillMaxWidth(), color = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LIcon(R.drawable.ic_wifi_off, size = 18.dp)
                        Text(stringResource(R.string.common_offline), style = MaterialTheme.typography.labelLarge, maxLines = 2)
                    }
                }
            }
            ShortNavigationBar(
                modifier = Modifier.frostedGlass(
                    backdrop, tint = cs.surfaceContainer.copy(alpha = 0.78f), solid = cs.surfaceContainer,
                    edge = GlassEdge.TOP, edgeColor = cs.outlineVariant.copy(alpha = 0.5f),
                ),
                containerColor = Color.Transparent,
            ) {
                Tab.entries.forEachIndexed { i, t ->
                    ShortNavigationBarItem(
                        selected = tabIndex == i, onClick = { scope.launch { pagerState.animateScrollToPage(i) } },
                        icon = { LIcon(t.icon) }, label = { Text(stringResource(t.short), maxLines = 1) },
                    )
                }
            }
        }

        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp, start = 16.dp, end = 16.dp),
        ) { d ->
            val s = StreakTheme.semantic
            val (bg, fg) = when (lastKind) {
                MessageKind.SUCCESS -> s.successContainer to s.onSuccessContainer
                MessageKind.ERROR -> cs.errorContainer to cs.onErrorContainer
                MessageKind.WARNING -> s.warningContainer to s.onWarningContainer
                MessageKind.INFO -> cs.inverseSurface to cs.inverseOnSurface
            }
            Snackbar(d, shape = MaterialTheme.shapes.large, containerColor = bg, contentColor = fg)
        }
    }
}
