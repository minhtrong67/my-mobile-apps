@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gnort67.wallpaperswitcher

import android.Manifest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.lerp
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun AppRoot(p: Prefs) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    val snack = remember { SnackbarHostState() }
    val pager = rememberPagerState { 4 }
    val glassState = rememberGlassState()
    val glass = p.glass && GlassSupported
    // One scroll state per page so the scroll-to-top button can drive the visible one.
    val columns = List(4) { rememberScrollState() }
    val setsList = rememberLazyListState()
    var scrolledDown by remember { mutableStateOf(false) }
    val dockScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < -4f) scrolledDown = true else if (consumed.y > 4f) scrolledDown = false
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(pager.targetPage) { scrolledDown = false }
    val dockHidden by animateFloatAsState(
        if (p.hideDock && scrolledDown) 1f else 0f, motion.defaultSpatialSpec(), label = "dock"
    )
    val canScrollTop by remember {
        derivedStateOf {
            if (pager.targetPage == 1) setsList.firstVisibleItemIndex > 0 || setsList.firstVisibleItemScrollOffset > 200
            else columns[pager.targetPage].value > 200
        }
    }
    fun scrollTop() {
        scrolledDown = false
        scope.launch {
            if (pager.currentPage == 1) setsList.animateScrollToItem(0) else columns[pager.currentPage].animateScrollTo(0)
        }
    }
    var version by remember { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<Triple<String, Boolean, Int>?>(null) }
    var crop by remember { mutableStateOf<CropJob?>(null) }

    /** Short, single-line message; replaces any message still showing. */
    fun say(id: Int) {
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            snack.showSnackbar(message = ctx.getString(id), duration = SnackbarDuration.Short)
        }
    }
    /** Re-evaluates the wallpaper in the background service after any relevant change. */
    fun refresh() {
        if (p.autoSwitch) { p.lastApplied = -1; ThemeWatcherService.start(ctx) }
    }
    fun applyNow(dark: Boolean) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { WallpaperApplier.apply(ctx, dark) }
            if (ok) p.markApplied(WallpaperApplier.stateKey(ctx, dark)) else say(R.string.msg_failed)
        }
    }
    fun goTo(page: Int) { scope.launch { pager.animateScrollToPage(page) } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val t = pending
        if (uri != null && t != null) crop = CropJob(uri, t.first, t.second, t.third)
    }
    fun pick(dark: Boolean, slot: Int) {
        pending = Triple(p.activeId, dark, slot)
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    fun clear(dark: Boolean, slot: Int) {
        WallpaperApplier.file(ctx, p.activeId, dark, slot).delete()
        version++
        refresh()
    }
    fun select(id: String) {
        p.selectSet(id)
        version++
        if (p.autoSwitch) refresh() else applyNow(WallpaperApplier.isDarkNow(ctx))
    }
    fun create(name: String) {
        p.selectSet(p.addSet(name))
        version++
        goTo(0)
    }
    fun delete(id: String) {
        val wasActive = p.activeId == id
        WallpaperApplier.deleteSet(ctx, id)
        p.removeSet(id)
        version++
        if (wasActive) refresh()
    }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun setAuto(on: Boolean) {
        p.updateAuto(on)
        if (on) {
            if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
            ThemeWatcherService.start(ctx)
        } else {
            ThemeWatcherService.stop(ctx)
            p.serviceMarker = false
            p.updateKilledHint(false)
        }
    }

    val barAlpha = if (glass) 0.78f else 1f
    val topColor = MaterialTheme.colorScheme.surface.copy(alpha = barAlpha)
    val navColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = barAlpha)
    val tabs = listOf(
        Icons.Rounded.Home to R.string.nav_home,
        Icons.Rounded.PhotoLibrary to R.string.nav_sets,
        Icons.Rounded.Schedule to R.string.nav_schedule,
        Icons.Rounded.Settings to R.string.nav_settings
    )

    AnimatedContent(
        targetState = crop,
        contentKey = { it != null },
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.92f)) togetherWith
                fadeOut(motion.fastEffectsSpec())
        },
        label = "crop"
    ) { job ->
        if (job != null) {
            CropScreen(
                job,
                onFinish = { ok ->
                    crop = null
                    if (ok) { version++; refresh() } else say(R.string.msg_failed)
                },
                onCancel = { crop = null }
            )
        } else {
            BackHandler(enabled = pager.currentPage != 0) { goTo(0) }
            Scaffold(
                modifier = Modifier.nestedScroll(dockScroll),
                topBar = {
                    TopAppBar(
                        modifier = Modifier.glassBar(glassState, glass),
                        navigationIcon = { Box(Modifier.padding(start = 12.dp, end = 8.dp)) { AppLogo(36.dp) } },
                        title = { Text(stringResource(tabs[pager.targetPage].second), fontWeight = FontWeight.Bold) },
                        actions = { ThemeToggle(p.themeMode, p::updateTheme) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = topColor, scrolledContainerColor = topColor)
                    )
                },
                snackbarHost = { SnackbarHost(snack) },
                bottomBar = {
                    // Slides off screen without changing its measured height, so page padding stays put.
                    Box(Modifier.layout { measurable, constraints ->
                        val dock = measurable.measure(constraints)
                        layout(dock.width, dock.height) { dock.place(0, (dock.height * dockHidden).roundToInt()) }
                    }) {
                        FloatingDock(tabs, pager.targetPage, Modifier.glassBar(glassState, glass), navColor) { goTo(it) }
                    }
                }
            ) { pad ->
                // Pages scroll under the translucent bars; the padding keeps the first/last item clear of them.
                val top = pad.calculateTopPadding()
                val bottom = pad.calculateBottomPadding()
                Box(Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize().glassSource(glassState, glass),
                    beyondViewportPageCount = 3
                ) { page ->
                    if (page == 1) {
                        SetsScreen(
                            p, version, PaddingValues(top = top, bottom = bottom),
                            { select(it) }, { create(it) }, { id, n -> p.renameSet(id, n) }, { delete(it) }, setsList
                        )
                    } else Column(
                        Modifier.fillMaxSize().verticalScroll(columns[page])
                            .padding(top = top, bottom = bottom).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (page) {
                            0 -> HomeScreen(
                                p, version, { setAuto(it) }, { applyNow(it) }, { pick(it, 0) }, { clear(it, 0) },
                                { p.updateTarget(it); refresh() },
                                { p.updateKilledHint(false); openAppInfo(ctx) }, { p.updateKilledHint(false) },
                                { goTo(1) }
                            )
                            2 -> ScheduleScreen(
                                p, version,
                                { p.updateModeSource(if (it) 1 else 0); refresh() },
                                { p.updateLightFrom(it); refresh() },
                                { p.updateDarkFrom(it); refresh() },
                                { p.updateSchedule(it); refresh() },
                                { d, s -> pick(d, s) }, { d, s -> clear(d, s) }
                            )
                            else -> SettingsScreen(p) { p.updateDim(it); refresh() }
                        }
                    }
                }
                // Sits above the dock (follows it down when hidden) and above the "new set" button.
                val rest = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                AnimatedVisibility(
                    canScrollTop,
                    Modifier.align(Alignment.BottomEnd).padding(
                        end = 16.dp,
                        bottom = lerp(bottom, rest, dockHidden.coerceIn(0f, 1f)) + if (pager.targetPage == 1) 88.dp else 8.dp
                    ),
                    enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()
                ) {
                    SmallFloatingActionButton(onClick = { scrollTop() }) {
                        Icon(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.scroll_top))
                    }
                }
                }
            }
        }
    }
}
