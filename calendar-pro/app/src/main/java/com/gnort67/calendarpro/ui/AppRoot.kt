package com.gnort67.calendarpro.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.gnort67.calendarpro.MainViewModel
import com.gnort67.calendarpro.R
import com.gnort67.calendarpro.core.Holiday
import com.gnort67.calendarpro.core.PersonalEvent
import com.gnort67.calendarpro.data.AppSettings
import com.gnort67.calendarpro.data.HolidayCatalog
import com.gnort67.calendarpro.notify.Reminders
import com.gnort67.calendarpro.ui.components.FrostedDialogWindow
import com.gnort67.calendarpro.ui.components.LocalShowDock
import com.gnort67.calendarpro.ui.components.GlassSource
import com.gnort67.calendarpro.ui.components.frostedGlass
import com.gnort67.calendarpro.ui.components.glassSource
import com.gnort67.calendarpro.ui.components.rememberGlassSource
import com.gnort67.calendarpro.ui.components.AppIcon
import com.gnort67.calendarpro.ui.components.isLandscape
import com.gnort67.calendarpro.ui.components.sheetInsets
import com.gnort67.calendarpro.ui.components.pressable
import com.gnort67.calendarpro.ui.screens.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private class Tab(val title: Int, val label: Int, val icon: String)

private val TABS = listOf(
    Tab(R.string.nav_home, R.string.nav_home, "home"),
    Tab(R.string.nav_calendar_full, R.string.nav_calendar, "calendar_month"),
    Tab(R.string.nav_van_nien_full, R.string.nav_van_nien, "auto_stories"),
    Tab(R.string.nav_countdown_full, R.string.nav_countdown, "hourglass_top")
)

private class EditorState(val event: PersonalEvent?)

@Composable
private fun rememberToday(): State<LocalDate> {
    val s = remember { mutableStateOf(LocalDate.now()) }
    @Suppress("DEPRECATION")
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) { s.value = LocalDate.now(); delay(30_000) }
        }
    }
    return s
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: MainViewModel, s: AppSettings, catalog: HolidayCatalog) {
    val events by vm.events.collectAsState()
    // Ngôn ngữ đang hiển thị (đã gồm cả chế độ "theo hệ thống"): tiếng Việt nếu locale là vi, còn lại tiếng Anh.
    val lang = if (LocalConfiguration.current.locales[0].language == "vi") "vi" else "en"
    val today by rememberToday()
    val pager = rememberPagerState(pageCount = { TABS.size })
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Holiday?>(null) }
    var daySheet by remember { mutableStateOf<LocalDate?>(null) }
    var editor by remember { mutableStateOf<EditorState?>(null) }
    var deleting by remember { mutableStateOf<PersonalEvent?>(null) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    val refreshed = stringResource(R.string.home_refresh_success)

    // Áp dụng ngôn ngữ cho toàn app (Android 13+ dùng LocaleManager, bản cũ dùng AppCompat).
    LaunchedEffect(s.language) {
        val want = if (s.language == "system") "" else s.language
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != want) {
            AppCompatDelegate.setApplicationLocales(
                if (want.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(want)
            )
        }
    }

    LaunchedEffect(s.notifyEnabled, s.notifyHour, s.notifyMinute) {
        if (s.notifyEnabled && Reminders.canNotify(ctx)) Reminders.schedule(ctx, s.notifyHour, s.notifyMinute) else Reminders.cancel(ctx)
    }

    fun message(text: String) {
        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(text, duration = SnackbarDuration.Short) }
    }
    fun goTab(i: Int) {
        showSettings = false
        scope.launch { pager.animateScrollToPage(i, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) }
    }

    // Back: đóng Cài đặt (có hiệu ứng thu nhỏ theo cử chỉ back dự đoán), hoặc về tab Trang chủ.
    PredictiveBackHandler(enabled = showSettings && !drawer.isOpen) { progress ->
        try {
            progress.collect { e: BackEventCompat -> backProgress = e.progress }
            showSettings = false
            backProgress = 0f
        } catch (c: CancellationException) {
            backProgress = 0f
        }
    }
    BackHandler(enabled = !showSettings && pager.currentPage != 0 && !drawer.isOpen) { goTab(0) }

    val landscape = isLandscape()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Dọc: chừa chỗ cho thanh điều hướng nổi. Ngang: thanh điều hướng nằm bên trái nên chỉ chừa lề dưới.
    val bottomInset = if (landscape) navBottom + 8.dp else navBottom + 16.dp + 76.dp
    val glass = rememberGlassSource()

    // Ẩn thanh điều hướng dưới khi cuộn xuống, hiện lại khi cuộn lên (tuỳ chọn trong Cài đặt).
    val hideOnScroll = s.hideBarOnScroll
    var barShown by remember { mutableStateOf(true) }
    val scrollConnection = remember(hideOnScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (hideOnScroll) {
                    if (available.y < -6f) barShown = false else if (available.y > 6f) barShown = true
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(pager.currentPage, showSettings, hideOnScroll) { barShown = true }
    val barHidden by animateFloatAsState(
        if (hideOnScroll && !barShown) 1f else 0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), label = "bar-hide"
    )
    val testSent = stringResource(R.string.settings_notif_sent)
    val testDenied = stringResource(R.string.settings_notif_denied)

    CompositionLocalProvider(LocalShowDock provides { barShown = true }) {
    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = (pager.currentPage == 0 && !showSettings) || drawer.isOpen,
        drawerContent = {
            val drawerShape = RoundedCornerShape(topEnd = 36.dp, bottomEnd = 36.dp)
            val drawerGlass = drawer.targetValue == DrawerValue.Open || drawer.isAnimationRunning
            ModalDrawerSheet(
                modifier = if (drawerGlass) Modifier.frostedGlass(glass, drawerShape, cs.surfaceContainerLow.copy(alpha = 0.88f), blurRadius = 16.dp) else Modifier,
                drawerShape = drawerShape,
                drawerContainerColor = if (drawerGlass) Color.Transparent else cs.surfaceContainerLow,
                drawerTonalElevation = 0.dp,
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                    Row(Modifier.padding(start = 16.dp, top = 24.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.ic_app_logo), null, Modifier.size(56.dp))
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                            Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                    TABS.forEachIndexed { i, t ->
                        NavigationDrawerItem(
                            label = { Text(stringResource(t.title)) },
                            selected = !showSettings && pager.currentPage == i,
                            icon = { AppIcon(t.icon, filled = !showSettings && pager.currentPage == i) },
                            onClick = { scope.launch { drawer.close() }; goTab(i) },
                            shape = CircleShape
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_settings)) }, selected = showSettings,
                        icon = { AppIcon("settings", filled = showSettings) },
                        onClick = { scope.launch { drawer.close() }; showSettings = true }, shape = CircleShape
                    )
                }
            }
        }
    ) {
        Box(
            Modifier.fillMaxSize().background(cs.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
        ) {
            Row(Modifier.fillMaxSize()) {
                if (landscape) {
                    SideRail(
                        selected = if (showSettings) -1 else pager.currentPage,
                        onSelect = { if (it != pager.currentPage || showSettings) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); goTab(it) } }
                    )
                }
        Column(Modifier.fillMaxHeight().weight(1f).nestedScroll(scrollConnection).glassSource(glass)) {
                    Header(
                        title = stringResource(if (showSettings) R.string.nav_settings else TABS[pager.currentPage].title),
                        themeMode = s.themeMode, settingsOpen = showSettings,
                        onMenu = { scope.launch { drawer.open() } },
                        onTheme = {
                            val next = when (s.themeMode) { "light" -> "dark"; "dark" -> "system"; else -> "light" }
                            vm.update { it.copy(themeMode = next) }
                        },
                        onSettings = { showSettings = !showSettings }
                    )
                    Box(Modifier.weight(1f)) {
                        HorizontalPager(pager, Modifier.fillMaxSize(), key = { it }) { page ->
                            when (page) {
                                0 -> HomeScreen(catalog, events, lang, today, bottomInset, { daySheet = it }, { detail = it }, { goTab(3) }, { message(refreshed) })
                                1 -> CalendarScreen(catalog, events, lang, today, bottomInset) { daySheet = it }
                                2 -> VanNienScreen(catalog, events, lang, today, bottomInset, { detail = it }, ::message)
                                else -> CountdownScreen(
                                    catalog, events, lang, today, bottomInset, { detail = it },
                                    { editor = EditorState(null) }, { editor = EditorState(it) }, { deleting = it }
                                )
                            }
                        }
                        // Cài đặt trượt vào từ phải; khi back dự đoán sẽ thu nhỏ và dịch theo cử chỉ.
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showSettings,
                            enter = slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 3 } + fadeIn(),
                            exit = slideOutHorizontally { it / 3 } + fadeOut()
                        ) {
                            Box(
                                Modifier.fillMaxSize().background(cs.surface).graphicsLayer {
                                    val sc = 1f - 0.12f * backProgress
                                    scaleX = sc; scaleY = sc; translationX = backProgress * 48.dp.toPx(); alpha = 1f - 0.2f * backProgress
                                }
                            ) {
                                SettingsScreen(
                                    s, lang, catalog, { block -> vm.update(block) }, { vm.resetSettings() }, bottomInset, ::message,
                                    onTestNotify = {
                                        if (Reminders.show(ctx, s, catalog, events, test = true)) message(testSent) else message(testDenied)
                                    }
                                )
                            }
                        }
                    }
                }
    
                }

            if (!landscape) {
                BottomBar(
                    glass = glass,
                    selected = if (showSettings) -1 else pager.currentPage,
                    onSelect = { if (it != pager.currentPage || showSettings) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); goTab(it) } },
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .graphicsLayer { translationY = barHidden * (size.height + 96.dp.toPx()); alpha = 1f - barHidden }
                        .padding(start = 16.dp, end = 16.dp, bottom = navBottom + 12.dp)
                )
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset + 4.dp, start = 16.dp, end = 16.dp)) { data ->
                Snackbar(data, shape = RoundedCornerShape(20.dp), containerColor = cs.inverseSurface, contentColor = cs.inverseOnSurface)
            }
        }
    }

    }

    // ---- Sheets & dialogs ----
    daySheet?.let { d ->
        val info = remember(d, events, lang) { buildDayInfo(d, catalog, events, lang) }
        val pinned = rememberPinnedSheet()
        val close: () -> Unit = { scope.launch { pinned.close { daySheet = null } } }
        ModalBottomSheet(
            onDismissRequest = { daySheet = null }, sheetState = pinned.state,
            containerColor = cs.surfaceContainerLow, shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
            contentWindowInsets = { sheetInsets }
        ) {
            FrostedDialogWindow()
            Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
                SheetCloseBar(close)
                DayDetailContent(
                    info, catalog, lang, { h -> daySheet = null; detail = h },
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)
                )
            }
        }
    }
    detail?.let { h ->
        HolidayDetailSheet(
            h, catalog, events, lang, onDismiss = { detail = null },
            onEdit = { detail = null; editor = EditorState(it) }, onDelete = { deleting = it },
            onMessage = { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
        )
    }
    editor?.let { e ->
        val limit = stringResource(R.string.events_limit)
        val saved = stringResource(R.string.events_saved)
        // onSave trả về thông báo lỗi (hiện ngay trong sheet) hoặc null nếu lưu thành công.
        EventFormSheet(e.event, onDismiss = { editor = null }, onSave = { ev ->
            if (vm.saveEvent(ev)) { editor = null; message(saved); null } else limit
        })
    }
    deleting?.let { ev ->
        val done = stringResource(R.string.events_deleted)
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.events_delete_title)) },
            text = { FrostedDialogWindow(); Text(stringResource(R.string.events_delete_body, ev.name)) },
            confirmButton = {
                TextButton(onClick = { vm.deleteEvent(ev.id); deleting = null; detail = null; message(done) }) {
                    Text(stringResource(R.string.holiday_detail_remove), color = cs.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
}

@Composable
private fun Header(
    title: String, themeMode: String, settingsOpen: Boolean,
    onMenu: () -> Unit, onTheme: () -> Unit, onSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Tip(stringResource(R.string.tip_menu)) {
            Box(Modifier.size(48.dp).pressable(CircleShape, onClick = onMenu), contentAlignment = Alignment.Center) {
                AppIcon("menu", tint = cs.onSurface)
            }
        }
        AnimatedContent(
            title, Modifier.weight(1f).padding(horizontal = 14.dp), label = "title",
            transitionSpec = { (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut()) }
        ) { t -> Text(t, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1) }
        Tip(stringResource(R.string.tip_theme)) {
            Box(Modifier.size(48.dp).pressable(CircleShape, onClick = onTheme), contentAlignment = Alignment.Center) {
                AppIcon(when (themeMode) { "light" -> "light_mode"; "dark" -> "dark_mode"; else -> "brightness_auto" }, tint = cs.onSurface)
            }
        }
        Spacer(Modifier.width(6.dp))
        Tip(stringResource(R.string.tip_settings)) {
            Box(Modifier.size(48.dp).pressable(CircleShape, onClick = onSettings), contentAlignment = Alignment.Center) {
                AppIcon("settings", tint = cs.onSurface)
            }
        }
    }
}

/** Thanh điều hướng nổi dạng viên thuốc với chỉ báo lò xo. */
@Composable
private fun BottomBar(glass: GlassSource, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(36.dp)
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .frostedGlass(glass, shape, cs.surfaceContainerHigh.copy(alpha = 0.84f), blurRadius = 24.dp)
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.4f), shape)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TABS.forEachIndexed { i, t ->
                val on = i == selected
                val ind by animateColorAsState(if (on) cs.primaryContainer else cs.primaryContainer.copy(alpha = 0f), spring(stiffness = Spring.StiffnessMedium), label = "ind")
                Column(
                    Modifier.weight(1f).pressable(RoundedCornerShape(24.dp)) { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.width(64.dp).height(32.dp).clip(CircleShape).background(ind), contentAlignment = Alignment.Center) {
                        AppIcon(t.icon, filled = on, tint = if (on) cs.onPrimaryContainer else cs.onSurfaceVariant)
                    }
                    Text(
                        stringResource(t.label), style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (on) cs.onSurface else cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/** Thanh điều hướng dọc bên trái khi xoay ngang. */
@Composable
private fun SideRail(selected: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    NavigationRail(
        modifier = Modifier.fillMaxHeight().padding(start = 8.dp, top = 8.dp, bottom = 8.dp).clip(RoundedCornerShape(32.dp)),
        containerColor = cs.surfaceContainerHigh,
        windowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
    ) {
        Spacer(Modifier.weight(1f))
        TABS.forEachIndexed { i, t ->
            NavigationRailItem(
                selected = i == selected, onClick = { onSelect(i) },
                icon = { AppIcon(t.icon, filled = i == selected) },
                label = { Text(stringResource(t.label), maxLines = 1) },
                alwaysShowLabel = true
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

/** Tooltip M3: nhấn giữ để hiện; vị trí tự điều chỉnh khi gần mép màn hình. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Tip(text: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(text) } },
        state = rememberTooltipState()
    ) { content() }
}
