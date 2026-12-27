package com.expenser.app.ui

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.navigation.NavBackStackEntry
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Size
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.expenser.app.R
import com.expenser.app.reminder.ReminderScheduler
import com.expenser.app.data.TxType
import com.expenser.app.ui.components.*
import androidx.compose.ui.graphics.Color
import com.expenser.app.ui.theme.BarInsets
import com.expenser.app.ui.theme.LocalBarInsets
import com.expenser.app.ui.theme.blurSupported
import com.expenser.app.ui.theme.frosted
import com.expenser.app.ui.theme.glassSource
import com.expenser.app.ui.theme.rememberGlassState
import com.expenser.app.ui.screens.*
import kotlinx.coroutines.launch

const val ROUTE_TABS = "tabs"
const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_TRANSACTIONS = "transactions"
const val ROUTE_STATS = "statistics"
const val ROUTE_WALLETS = "wallets"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_CATEGORIES = "categories"
const val ROUTE_CAFE = "cafe"
const val ROUTE_CAFE_SHOPS = "cafe_shops"
const val ROUTE_CAFE_DRINKS = "cafe_drinks"

private data class Dest(val route: String, val label: Int, val icon: ImageVector)

// Same order as the web sidebar.
private val DRAWER = listOf(
    Dest(ROUTE_DASHBOARD, R.string.nav_dashboard, Icons.Rounded.SpaceDashboard),
    Dest(ROUTE_TRANSACTIONS, R.string.nav_transactions, Icons.AutoMirrored.Rounded.ReceiptLong),
    Dest(ROUTE_CATEGORIES, R.string.nav_categories, Icons.Rounded.Category),
    Dest(ROUTE_CAFE, R.string.nav_cafe, Icons.Rounded.LocalCafe),
    Dest(ROUTE_CAFE_SHOPS, R.string.nav_cafe_shops, Icons.Rounded.Storefront),
    Dest(ROUTE_CAFE_DRINKS, R.string.nav_cafe_drinks, Icons.Rounded.Coffee),
    Dest(ROUTE_STATS, R.string.nav_statistics, Icons.Rounded.BarChart),
    Dest(ROUTE_WALLETS, R.string.nav_wallets, Icons.Rounded.AccountBalanceWallet),
    Dest(ROUTE_SETTINGS, R.string.nav_settings, Icons.Rounded.Settings),
)
private val BOTTOM = listOf(ROUTE_DASHBOARD, ROUTE_TRANSACTIONS, ROUTE_STATS, ROUTE_CAFE, ROUTE_SETTINGS).map { r -> DRAWER.first { it.route == r } }

@Composable
fun AppRoot(vm: MainViewModel, launchAdd: String?, onLaunchAddHandled: () -> Unit) {
    val configured = vm.configured
    val user by vm.user.collectAsStateWithLifecycle()
    when {
        !configured -> SetupScreen()
        user == null -> LoginScreen(vm)
        else -> MainShell(vm, launchAdd, onLaunchAddHandled)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainShell(vm: MainViewModel, launchAdd: String?, onLaunchAddHandled: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val navRoute = backStack?.destination?.route ?: ROUTE_TABS
    // The four bottom tabs live in one pager so a slow swipe drags the next screen into view.
    val pager = rememberPagerState(pageCount = { BOTTOM.size })
    // The tab being navigated to is highlighted at once, not every page passed on the way.
    var pendingTab by remember { mutableStateOf<Int?>(null) }
    val route = if (navRoute == ROUTE_TABS) BOTTOM[pendingTab ?: pager.targetPage].route else navRoute
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    var form by remember { mutableStateOf<TxFormRequest?>(null) }
    val categories by vm.categories.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val user by vm.user.collectAsStateWithLifecycle()
    val cafeId = cafeCategoryId(categories)
    val shops by vm.shops.collectAsStateWithLifecycle()
    val drinks by vm.drinks.collectAsStateWithLifecycle()
    // Warm the image cache in the background so photos are already there when a cafe screen opens.
    LaunchedEffect(shops, drinks) {
        val loader = context.imageLoader
        (shops.map { it.imageUrl } + drinks.map { it.imageUrl }).filter { it.isNotBlank() }.distinct().forEach { u ->
            loader.enqueue(ImageRequest.Builder(context).data(u).size(Size(48, 48)).build())
        }
    }

    var toast by remember { mutableStateOf<ToastData?>(null) }
    LaunchedEffect(Unit) {
        vm.messages.collect { m ->
            val text = m.text ?: context.getString(m.res, *m.args.toTypedArray())
            val kind = m.kind ?: runCatching { toastKindFor(context.resources.getResourceEntryName(m.res)) }.getOrDefault(ToastKind.INFO)
            toast = ToastData(text, kind)
        }
    }
    LaunchedEffect(launchAdd) {
        if (launchAdd == ReminderScheduler.EXTRA_REPORT) {
            if (navRoute != ROUTE_TABS) nav.popBackStack(ROUTE_TABS, false)
            pager.scrollToPage(BOTTOM.indexOfFirst { it.route == ROUTE_STATS })
            onLaunchAddHandled()
        } else if (launchAdd != null) { form = TxFormRequest(initialType = if (launchAdd == TxType.INCOME) TxType.INCOME else TxType.EXPENSE); onLaunchAddHandled() }
    }
    BackHandler(drawer.isOpen) { scope.launch { drawer.close() } }
    BackHandler(!drawer.isOpen && navRoute == ROUTE_TABS && pager.currentPage != 0) { scope.launch { pager.animateScrollToPage(0, animationSpec = tween(360, easing = FastOutSlowInEasing)) } }

    fun go(r: String) {
        scope.launch { drawer.close() }
        if (r == route) return
        val tab = BOTTOM.indexOfFirst { it.route == r }
        if (tab >= 0) {
            if (navRoute != ROUTE_TABS) { nav.popBackStack(ROUTE_TABS, false); scope.launch { pager.scrollToPage(tab) } }
            else scope.launch {
                pendingTab = tab
                try {
                    // Far jumps start next to the target so the screens in between are never built.
                    if (kotlin.math.abs(tab - pager.currentPage) > 1) pager.scrollToPage(if (tab > pager.currentPage) tab - 1 else tab + 1)
                    pager.animateScrollToPage(tab, animationSpec = tween(320, easing = FastOutSlowInEasing))
                } finally { if (pendingTab == tab) pendingTab = null }
            }
        } else nav.navigate(r) { popUpTo(ROUTE_TABS); launchSingleTop = true }
    }

    // Overscrolling to the right on the first tab (Overview) pulls the sidebar open.
    val drawerPull = remember(pager, drawer) {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && pager.currentPage == 0 && available.x > 0f) pulled += available.x
                return Offset.Zero
            }
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val open = pulled > 90f || available.x > 1500f
                pulled = 0f
                if (open && pager.currentPage == 0) drawer.open()
                return Velocity.Zero
            }
        }
    }

    var confirmSignOut by remember { mutableStateOf(false) }
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val title = DRAWER.firstOrNull { it.route == route }?.label ?: R.string.app_name
    val showFab = route == ROUTE_TRANSACTIONS

    // Frosted glass: bars and drawer blur the content behind them (phones in landscape keep solid bars).
    val glass = settings.glass && !landscape
    val glassState = rememberGlassState()
    val glassTint = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (blurSupported) 0.8f else 0.95f)
    val glassBar = if (glass) Modifier.frosted(glassState, glassTint) else Modifier

    var dockVisible by remember { mutableStateOf(true) }
    LaunchedEffect(route, settings.hideDockOnScroll) { dockVisible = true }
    val dockScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < -4f) dockVisible = false else if (consumed.y > 4f || available.y > 0f) dockVisible = true
                return Offset.Zero
            }
        }
    }
    val formHost = remember { FormHostState() }
    CompositionLocalProvider(LocalFormHost provides formHost) {
    Box(Modifier.fillMaxSize()) {
    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = drawer.isOpen || navRoute != ROUTE_TABS,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(minOf(280.dp, (LocalConfiguration.current.screenWidthDp * 0.72f).dp)).then(if (settings.glass) Modifier.frosted(glassState, MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (blurSupported) 0.9f else 0.97f), radius = 40.dp) else Modifier),
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                drawerContainerColor = if (settings.glass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.fillMaxHeight().statusBarsPadding()) {
                    Row(Modifier.padding(start = 24.dp, top = 24.dp, bottom = 16.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.Image(painterResource(R.drawable.ic_logo), null, Modifier.size(44.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        DRAWER.forEach { d ->
                            NavigationDrawerItem(
                                label = { Text(stringResource(d.label)) }, icon = { Icon(d.icon, null) },
                                selected = route == d.route, onClick = { go(d.route) },
                                shape = CircleShape,
                            )
                        }
                    }
                    Row(Modifier.padding(16.dp).navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            val photo = user?.photoUrl
                            if (photo != null) AsyncImage(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else Text((user?.name?.firstOrNull() ?: user?.email?.firstOrNull() ?: '?').uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(user?.name?.ifBlank { null } ?: stringResource(R.string.settings_no_name), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        AppTooltip(stringResource(R.string.common_logout)) { IconButton(onClick = { confirmSignOut = true }) { Icon(Icons.AutoMirrored.Rounded.Logout, stringResource(R.string.common_logout), tint = MaterialTheme.colorScheme.error) } }
                    }
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    modifier = glassBar,
                    title = { Text(stringResource(title), fontWeight = FontWeight.Medium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    navigationIcon = { AppTooltip(stringResource(R.string.nav_menu)) { IconButton(onClick = { scope.launch { drawer.open() } }) { Icon(Icons.Rounded.Menu, stringResource(R.string.nav_menu)) } } },
                    actions = {
                        val (icon, next) = when (settings.themeMode) {
                            "light" -> Icons.Rounded.LightMode to "dark"
                            "dark" -> Icons.Rounded.DarkMode to "system"
                            else -> Icons.Rounded.BrightnessAuto to "light"
                        }
                        AppTooltip(stringResource(R.string.topbar_theme)) {
                            IconButton(onClick = { vm.setThemeMode(next) }) { Icon(icon, stringResource(R.string.topbar_theme)) }
                        }
                    },
                    colors = if (glass) TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent)
                    else TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface, scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
                )
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) { padding ->
            val navInset = padding.calculateBottomPadding()
            val bars = BarInsets(if (glass) padding.calculateTopPadding() else 0.dp, navInset + if (landscape) 0.dp else DockSpace)
            Box(Modifier.padding(top = if (glass) 0.dp else padding.calculateTopPadding()).fillMaxSize()) {
            CompositionLocalProvider(LocalBarInsets provides bars, LocalDockReveal provides { dockVisible = true }) {
            Row(Modifier.fillMaxSize()) {
            if (landscape) NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Spacer(Modifier.weight(1f))
                BOTTOM.forEach { t ->
                    NavigationRailItem(selected = route == t.route, onClick = { go(t.route) }, icon = { Icon(t.icon, null) }, label = { Text(stringResource(t.label)) })
                }
                Spacer(Modifier.weight(1f))
            }
            Box(Modifier.weight(1f).fillMaxSize().glassSource(glassState, glass).then(if (settings.hideDockOnScroll) Modifier.nestedScroll(dockScroll) else Modifier)) {
                NavHost(
                    nav, startDestination = ROUTE_TABS,
                    enterTransition = { fadeIn(tween(300, easing = FastOutSlowInEasing)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.96f) },
                    exitTransition = { fadeOut(tween(200)) },
                    popEnterTransition = { fadeIn(tween(300, easing = FastOutSlowInEasing)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.96f) },
                    popExitTransition = { fadeOut(tween(200)) },
                ) {
                    composable(ROUTE_TABS) {
                        HorizontalPager(pager, Modifier.fillMaxSize().nestedScroll(drawerPull).pointerInput(pager, drawer) {
                            // Swipe left-to-right anywhere on the Overview tab -> open the sidebar.
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                if (pager.currentPage != 0 || drawer.isOpen) return@awaitEachGesture
                                var dx = 0f; var dy = 0f; var decided = false; var horizontal = false
                                val slop = viewConfiguration.touchSlop
                                val trigger = 56.dp.toPx()
                                while (true) {
                                    val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) break
                                    val d = ch.positionChange(); dx += d.x; dy += d.y
                                    if (!decided && (kotlin.math.abs(dx) > slop || kotlin.math.abs(dy) > slop)) { decided = true; horizontal = dx > 0f && dx > kotlin.math.abs(dy) * 1.3f }
                                    if (decided && !horizontal) break
                                    if (horizontal && dx > trigger) { scope.launch { drawer.open() }; break }
                                }
                            }
                        }, key = { BOTTOM[it].route }) { page ->
                            when (BOTTOM[page].route) {
                                ROUTE_DASHBOARD -> DashboardScreen(vm, onAdd = { form = TxFormRequest() }, onEdit = { form = TxFormRequest(editing = it) }, onViewAll = { go(ROUTE_TRANSACTIONS) })
                                ROUTE_TRANSACTIONS -> TransactionsScreen(vm, onEdit = { form = TxFormRequest(editing = it) })
                                ROUTE_STATS -> StatisticsScreen(vm, onEdit = { form = TxFormRequest(editing = it) })
                                ROUTE_CAFE -> CafeScreen(vm, onEdit = { form = TxFormRequest(editing = it) })
                                else -> SettingsScreen(vm)
                            }
                        }
                    }
                    composable(ROUTE_WALLETS) { WalletsScreen(vm) }
                    composable(ROUTE_CATEGORIES) { CategoriesScreen(vm) }
                    composable(ROUTE_CAFE_SHOPS) { CafeShopsScreen(vm) }
                    composable(ROUTE_CAFE_DRINKS) { CafeDrinksScreen(vm) }
                }
            }
            }
            }
            if (!landscape) AnimatedVisibility(
                dockVisible || !settings.hideDockOnScroll,
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = navInset + 12.dp),
                enter = slideInVertically { it * 2 } + fadeIn(), exit = slideOutVertically { it * 2 } + fadeOut(),
            ) {
                FloatingDock(
                    items = BOTTOM.map { DockItem(it.route, stringResource(it.label), it.icon) }, selected = route, onSelect = { go(it) },
                    modifier = if (glass) Modifier.clip(CircleShape).then(glassBar) else Modifier, glass = glass,
                )
            }
            AnimatedVisibility(
                showFab, modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = bars.bottom).padding(16.dp),
                enter = scaleIn(tween(220, delayMillis = 120), initialScale = 0.6f) + fadeIn(tween(200, delayMillis = 120)),
                exit = scaleOut(tween(140), targetScale = 0.6f) + fadeOut(tween(100)),
            ) {
                ScreenFab(onClick = { form = TxFormRequest(initialCategoryId = if (route == ROUTE_CAFE) cafeId else null) })
            }
            }
        }
    }

    FormHost(formHost)
    if (confirmSignOut) ConfirmDialog(
        stringResource(R.string.settings_logout_confirm), stringResource(R.string.common_logout),
        onConfirm = { confirmSignOut = false; vm.signOut(context) }, onDismiss = { confirmSignOut = false },
        icon = Icons.AutoMirrored.Rounded.Logout,
    )
    Box(Modifier.fillMaxSize()) { AppToastHost(toast) { id -> if (toast?.id == id) toast = null } }
    }

    form?.let { TransactionFormDialog(it, vm, onDismiss = { form = null }) }
    }
}

