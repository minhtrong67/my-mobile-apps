package com.dev.cachecleaner.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dev.cachecleaner.R
import com.dev.cachecleaner.auto.AutoCleaner
import com.dev.cachecleaner.auto.AutoProgress

private const val SUGGEST_MIN_BYTES = 50L * 1024 * 1024
private const val SUGGEST_MAX_APPS = 15
private const val LARGE_CACHE_BYTES = 100L * 1024 * 1024

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onOpenAppSettings: (String) -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenOwnAppInfo: () -> Unit,
    vm: MainViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val auto by AutoCleaner.progress.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onResume() }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbarHost = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val showScrollTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }

    val visible = remember(state.apps, state.filter) {
        state.apps.filter { state.filter.matches(it) }
    }
    val selectedApps = remember(state.apps, state.selected) {
        state.apps.filter { it.packageName in state.selected }
    }
    val selectedBytes = selectedApps.sumOf { it.cacheBytes }
    val totalBytes = visible.sumOf { it.cacheBytes }

    state.messageRes?.let { res ->
        val text = stringResource(res)
        LaunchedEffect(res) {
            snackbarHost.showSnackbar(text)
            vm.consumeMessage()
        }
    }

    if (state.showSetup) {
        SetupDialog(
            a11yEnabled = state.a11yEnabled,
            overlayGranted = state.overlayGranted,
            secureGranted = state.secureGranted,
            adbCommand = AutoCleaner.adbGrantCommand(context),
            onOpenAccessibility = onOpenAccessibilitySettings,
            onOpenOverlay = onOpenOverlaySettings,
            onOpenOwnAppInfo = onOpenOwnAppInfo,
            onManual = { vm.startManualFromSetup()?.let(onOpenAppSettings) },
            onDismiss = vm::dismissSetup,
        )
    }

    state.result?.let { result ->
        ResultDialog(result = result, onRetry = vm::retryFailed, onDismiss = vm::dismissResult)
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                subtitle = {
                    if (state.phase == Phase.Ready) {
                        Text(stringResource(R.string.subtitle_apps, visible.size))
                    }
                },
                actions = {
                    if (state.phase != Phase.NeedsPermission) {
                        IconButton(onClick = { vm.refresh() }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.refresh),
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            val showClean = state.phase == Phase.Ready && selectedApps.isNotEmpty() &&
                state.guided == null && auto == null
            val showTop = state.phase == Phase.Ready && showScrollTop
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedVisibility(
                    visible = showTop,
                    enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = scaleOut(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            scope.launch {
                                listState.animateScrollToItem(0)
                                scrollBehavior.state.heightOffset = 0f
                            }
                        },
                    ) {
                        Icon(ArrowUpIcon, contentDescription = stringResource(R.string.scroll_top))
                    }
                }
                AnimatedVisibility(
                    visible = showClean,
                    enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = scaleOut(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
                ) {
                    ExtendedFloatingActionButton(
                        onClick = vm::onCleanClicked,
                        icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                        text = {
                            Text(
                                stringResource(
                                    if (state.autoReady) R.string.fab_auto else R.string.fab_clean,
                                    selectedApps.size,
                                    formatSize(context, selectedBytes),
                                )
                            )
                        },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
    ) { padding ->
        when (state.phase) {
            Phase.Checking, Phase.Scanning -> ScanningContent(padding)
            Phase.NeedsPermission -> PermissionContent(padding, onOpenUsageSettings, onOpenOwnAppInfo)
            Phase.Ready -> ResultsContent(
                padding = padding,
                state = state,
                listState = listState,
                showWarn = state.a11yEnabled && !state.secureGranted && auto == null,
                onWarnHelp = vm::showSetup,
                visible = visible,
                totalBytes = totalBytes,
                onFilter = vm::setFilter,
                onToggle = { pkg ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.toggle(pkg)
                },
                onSelectAll = { vm.selectAll(visible.map { it.packageName }) },
                onDeselectAll = { vm.deselect(visible.map { it.packageName }) },
                onOpenAppSettings = onOpenAppSettings,
                onSkipGuided = vm::skipGuided,
                onStopGuided = vm::stopGuided,
                auto = auto,
                onStopAuto = vm::stopAuto,
                onSuggest = { pkgs ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.setSelection(pkgs)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScanningContent(padding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            LoadingIndicator(modifier = Modifier.size(96.dp))
            Text(
                text = stringResource(R.string.scanning),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionContent(
    padding: PaddingValues,
    onOpenUsageSettings: () -> Unit,
    onOpenOwnAppInfo: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CookieBadge(size = 128.dp, containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.perm_title),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.perm_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onOpenUsageSettings,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .height(ButtonDefaults.LargeContainerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.LargeContainerHeight),
        ) {
            Text(
                text = stringResource(R.string.perm_button),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.LargeContainerHeight),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.perm_restricted_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onOpenOwnAppInfo) {
            Text(stringResource(R.string.perm_open_app_info))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ResultsContent(
    padding: PaddingValues,
    state: HomeUiState,
    listState: LazyListState,
    showWarn: Boolean,
    onWarnHelp: () -> Unit,
    visible: List<com.dev.cachecleaner.data.AppCacheInfo>,
    totalBytes: Long,
    onFilter: (AppFilter) -> Unit,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onSkipGuided: () -> Unit,
    onStopGuided: () -> Unit,
    auto: AutoProgress?,
    onStopAuto: () -> Unit,
    onSuggest: (Collection<String>) -> Unit,
) {
    val allSelected = visible.isNotEmpty() && visible.all { it.packageName in state.selected }
    // Gợi ý: các app có cache từ 50 MB trở lên (tối đa 15 app, đã xếp giảm dần theo dung lượng).
    val suggested = remember(visible) {
        visible.filter { it.cacheBytes >= SUGGEST_MIN_BYTES }.take(SUGGEST_MAX_APPS)
    }
    val suggestedBytes = suggested.sumOf { it.cacheBytes }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 120.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (showWarn) {
            item(key = "warn") {
                WarnCard(onHelp = onWarnHelp)
                Spacer(Modifier.height(12.dp))
            }
        }

        item(key = "hero") {
            HeroCard(totalBytes = totalBytes)
            Spacer(Modifier.height(16.dp))
        }

        item(key = "filters") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppFilter.entries.forEach { filter ->
                    ToggleButton(
                        checked = state.filter == filter,
                        onCheckedChange = { onFilter(filter) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(filter.labelRes))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        val autoPackage = auto?.let { it.queue.getOrNull(it.index) }
        if (auto != null && autoPackage != null) {
            item(key = "auto") {
                AutoCard(
                    index = auto.index,
                    total = auto.queue.size,
                    appLabel = auto.labels.getOrNull(auto.index) ?: autoPackage,
                    onStop = onStopAuto,
                )
                Spacer(Modifier.height(8.dp))
            }
        } else if (suggested.isNotEmpty() && state.guided == null) {
            item(key = "suggest") {
                SuggestCard(
                    count = suggested.size,
                    totalBytes = suggestedBytes,
                    onSelect = { onSuggest(suggested.map { it.packageName }) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        val guided = state.guided
        val guidedPackage = guided?.current
        if (guided != null && guidedPackage != null) {
            item(key = "guided") {
                val label = state.apps.firstOrNull { it.packageName == guidedPackage }?.label ?: guidedPackage
                GuidedCard(
                    index = guided.index,
                    total = guided.queue.size,
                    appLabel = label,
                    onOpen = { onOpenAppSettings(guidedPackage) },
                    onSkip = onSkipGuided,
                    onStop = onStopGuided,
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        if (visible.isEmpty()) {
            item(key = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.empty_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                    Text(
                        text = stringResource(R.string.empty_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            item(key = "select-all") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = if (allSelected) onDeselectAll else onSelectAll) {
                        Text(
                            stringResource(
                                if (allSelected) R.string.deselect_all else R.string.select_all
                            )
                        )
                    }
                }
            }
            itemsIndexed(visible, key = { _, app -> app.packageName }) { index, app ->
                AppRow(
                    app = app,
                    selected = app.packageName in state.selected,
                    shape = segmentShape(index, visible.size),
                    onToggle = { onToggle(app.packageName) },
                    onInfo = { onOpenAppSettings(app.packageName) },
                    modifier = Modifier.animateItem(),
                    isLarge = app.cacheBytes >= LARGE_CACHE_BYTES,
                )
            }
        }
    }
}
