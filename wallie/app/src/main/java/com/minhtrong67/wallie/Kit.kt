package com.minhtrong67.wallie

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable fun statusTopInset(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
@Composable fun navBottomInset(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
/** Khoảng trống cuối danh sách để không bị thanh điều hướng nổi che. */
@Composable fun listBottomPadding(): Dp = navBottomInset() + 112.dp

/** Tiêu đề trang gọn: ngay dưới status bar, không còn khoảng trống thừa như LargeTopAppBar. */
@Composable
fun PageHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, end = 0.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        actions()
    }
}

/** Xuất hiện lần lượt cho các phần tử đầu danh sách (mờ → rõ, phóng nhẹ). Phần tử cuộn vào sau đó hiện ngay, không nhấp nháy. */
@Composable
fun Modifier.enterAnim(index: Int): Modifier {
    if (index >= 8) return this
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(index * 30L); shown = true }
    val p by animateFloatAsState(if (shown) 1f else 0f, tween(320, easing = FastOutSlowInEasing), label = "enter")
    return this.graphicsLayer { alpha = p; scaleX = .94f + .06f * p; scaleY = scaleX }
}

@Composable
fun rememberPressScale(src: MutableInteractionSource, pressed: Float = 0.96f): State<Float> {
    val isPressed by src.collectIsPressedAsState()
    return animateFloatAsState(if (isPressed) pressed else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "press")
}

@Composable
fun Empty(icon: ImageVector, title: String, body: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.size(96.dp).clip(MaterialShapes.Cookie6Sided.toShape()).background(MaterialTheme.colorScheme.secondaryContainer), Alignment.Center) {
            Icon(icon, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun Loading(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(320.dp), Alignment.Center) { LoadingIndicator(Modifier.size(64.dp)) }

/** Nhãn trạng thái: có chữ + màu (không chỉ dùng màu để truyền đạt). */
@Composable
fun StatusPill(status: String) {
    val s = LocalS.current
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (status) {
        Status.PENDING -> cs.tertiaryContainer to cs.onTertiaryContainer
        Status.REJECTED -> cs.errorContainer to cs.onErrorContainer
        else -> cs.primaryContainer to cs.onPrimaryContainer
    }
    Surface(color = bg, contentColor = fg, shape = CircleShape) {
        Text(s.statusName(status), Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit, destructive: Boolean = false, icon: ImageVector? = null) {
    AppDialog(
        onDismissRequest = onDismiss,
        icon = icon?.let { { Icon(it, null) } },
        title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = if (destructive) MaterialTheme.colorScheme.error else Color.Unspecified) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(LocalS.current.cancel) } },
    )
}

data class NavItem(val icon: ImageVector, val label: String, val badge: Int = 0)

/**
 * Thanh điều hướng nổi kiểu M3 Expressive (custom): viên thuốc nổi, mục đang chọn mở rộng ra nhãn bằng lò xo.
 * Dùng token: surfaceContainerHigh / secondaryContainer / onSecondaryContainer; vùng chạm 48dp; role = Tab.
 */
@Composable
fun FloatingNavBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val spatialInt = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
    val fxFloat = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val glass = LocalGlass.current != null
    Surface(
        modifier.glassPanel(CircleShape, cs.surfaceContainerHigh.copy(alpha = .55f)), shape = CircleShape,
        color = if (glass) Color.Transparent else cs.surfaceContainerHigh, tonalElevation = if (glass) 0.dp else 3.dp, shadowElevation = 8.dp,
    ) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            items.forEachIndexed { i, it ->
                val sel = i == selected
                val bg by animateColorAsState(if (sel) cs.secondaryContainer else Color.Transparent, fx, label = "bg")
                val fg by animateColorAsState(if (sel) cs.onSecondaryContainer else cs.onSurfaceVariant, fx, label = "fg")
                val src = remember { MutableInteractionSource() }
                val sc by rememberPressScale(src, 0.92f)
                Row(
                    Modifier.graphicsLayer { scaleX = sc; scaleY = sc }.height(48.dp).clip(CircleShape).background(bg)
                        .selectable(selected = sel, interactionSource = src, indication = LocalIndication.current, role = Role.Tab) { onSelect(i) }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (it.badge > 0) BadgedBox(badge = { Badge { Text("${it.badge}") } }) { Icon(it.icon, if (sel) null else it.label, tint = fg) }
                    else Icon(it.icon, if (sel) null else it.label, tint = fg)
                    AnimatedVisibility(sel, enter = fadeIn(fxFloat) + expandHorizontally(spatialInt), exit = fadeOut(fxFloat) + shrinkHorizontally(spatialInt)) {
                        Text(it.label, Modifier.padding(start = 8.dp), color = fg, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** True khi thanh điều hướng đang hiện (dùng để FAB tự nhích xuống khi dock ẩn). */
val LocalNavVisible = compositionLocalOf { true }
/** Trang này có đang là trang hiện tại của pager không. */
val LocalPageActive = compositionLocalOf { true }

@Composable
fun fabBottom(): Dp {
    val vis = LocalNavVisible.current
    val inset = navBottomInset()
    val v by animateDpAsState(if (vis) 88.dp else 20.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "fabBottom")
    return inset + v
}

/** Cột nút nổi góc phải dưới (đẩy lên khi dock hiện, nhích xuống khi dock ẩn). */
@Composable
fun BoxScope.FabStack(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = fabBottom()), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

/** Nút "lên đầu trang" nhỏ, xuất hiện bằng lò xo khi đã cuộn xuống. */
@Composable
fun ScrollTopButton(visible: Boolean, onClick: () -> Unit) {
    val s = LocalS.current
    AnimatedVisibility(visible, enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), 0.4f) + fadeIn(), exit = scaleOut(targetScale = 0.4f) + fadeOut()) {
        val glass = LocalGlass.current != null
        SmallFloatingActionButton(
            onClick, containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (glass) .85f else 1f), contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = if (glass) Modifier.border(glassBorder()!!, RoundedCornerShape(12.dp)) else Modifier,
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, s.scrollTop)
        }
    }
}

/**
 * Hàng vuốt ngang: vuốt phải = hành động 1 (sửa/duyệt), vuốt trái = hành động 2 (xóa/từ chối).
 * Hành động chạy rồi hàng tự trượt về chỗ cũ (xóa vẫn có hộp thoại xác nhận ở nơi gọi).
 */
@Composable
fun SwipeRow(
    onRight: (() -> Unit)?, onLeft: (() -> Unit)?, rightIcon: ImageVector, leftIcon: ImageVector,
    modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp),
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val state = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
        when (v) {
            SwipeToDismissBoxValue.StartToEnd -> { onRight?.invoke(); false }
            SwipeToDismissBoxValue.EndToStart -> { onLeft?.invoke(); false }
            else -> false
        }
    })
    SwipeToDismissBox(
        state = state, modifier = modifier,
        enableDismissFromStartToEnd = onRight != null, enableDismissFromEndToStart = onLeft != null,
        backgroundContent = {
            val dir = state.dismissDirection
            val right = dir == SwipeToDismissBoxValue.StartToEnd
            val active = dir != SwipeToDismissBoxValue.Settled
            val bg by animateColorAsState(
                when { !active -> Color.Transparent; right -> cs.primaryContainer; else -> cs.errorContainer }, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "swipeBg")
            val sc by animateFloatAsState(if (state.targetValue != SwipeToDismissBoxValue.Settled) 1.25f else 0.9f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "swipeIcon")
            Box(Modifier.fillMaxSize().clip(shape).background(bg).padding(horizontal = 24.dp), if (right) Alignment.CenterStart else Alignment.CenterEnd) {
                if (active) Icon(if (right) rightIcon else leftIcon, null, Modifier.graphicsLayer { scaleX = sc; scaleY = sc }, tint = if (right) cs.onPrimaryContainer else cs.onErrorContainer)
            }
        },
    ) { content() }
}

/** Ảnh nền hai lớp: thumbnail hiện ngay, ảnh đầy đủ mờ dần chồng lên → cảm giác tải tức thì. */
@Composable
fun ProgressivePic(url: String, thumb: String, title: String?, modifier: Modifier = Modifier, scale: androidx.compose.ui.layout.ContentScale = androidx.compose.ui.layout.ContentScale.Crop) {
    Box(modifier) {
        if (thumb.isNotEmpty() && thumb != url) AsyncImage(thumb, null, Modifier.fillMaxSize(), contentScale = scale)
        AsyncImage(url, title, Modifier.fillMaxSize(), contentScale = scale)
    }
}

/** Xem ảnh phóng to: chụm để zoom, kéo để di chuyển, chạm đúp để phóng/thu. */
@Composable
fun ZoomDialog(model: Any?, onDismiss: () -> Unit) {
    val s = LocalS.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var scale by remember { mutableFloatStateOf(1f) }
        var off by remember { mutableStateOf(Offset.Zero) }
        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .pointerInput(Unit) { detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(1f, 5f); off = if (scale <= 1f) Offset.Zero else off + pan } }
                .pointerInput(Unit) { detectTapGestures(onDoubleTap = { if (scale > 1f) { scale = 1f; off = Offset.Zero } else scale = 2.5f }) },
        ) {
            AsyncImage(model, null, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = off.x; translationY = off.y }, contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            FilledTonalIconButton(onDismiss, Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(12.dp)) { Icon(Icons.Rounded.Close, s.close) }
        }
    }
}

/** Tim "nổ" nhỏ khi bấm yêu thích. */
@Composable
fun HeartBurst(trigger: Int, color: Color, modifier: Modifier = Modifier) {
    val p = remember { Animatable(1f) }
    LaunchedEffect(trigger) { if (trigger > 0) { p.snapTo(0f); p.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) } }
    Canvas(modifier) {
        if (p.value < 1f) repeat(8) { i ->
            val ang = i * 2f * PI.toFloat() / 8f
            val d = size.minDimension * (.30f + .75f * p.value)
            drawCircle(color.copy(alpha = 1f - p.value), 4.dp.toPx() * (1f - .6f * p.value), center + Offset(cos(ang) * d, sin(ang) * d))
        }
    }
}

// ───────── hình khối M3E tự vẽ (không phụ thuộc phiên bản MaterialShapes) ─────────
/** Bánh quy / hoa nhiều cánh: r = R·(1 + amp·cos(n·θ)). amp lớn → dạng sao tròn (burst). */
class ScallopShape(private val n: Int, private val amp: Float, private val rotationDeg: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f; val cy = size.height / 2f
        val r0 = minOf(cx, cy) / (1f + amp)
        val path = Path()
        val steps = 160
        for (i in 0..steps) {
            val th = i * 2f * PI.toFloat() / steps
            val r = r0 * (1f + amp * cos(n * th))
            val a = th + rotationDeg * PI.toFloat() / 180f
            val x = cx + r * sin(a); val y = cy - r * cos(a)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Đa giác bo tròn (n cạnh). round 0 = góc nhọn, 1 = hình tròn. */
class PolyShape(private val n: Int, private val round: Float = .6f, private val rotationDeg: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f; val cy = size.height / 2f
        val r0 = minOf(cx, cy)
        val path = Path()
        val steps = 180
        val sector = 2f * PI.toFloat() / n
        for (i in 0..steps) {
            val th = i * 2f * PI.toFloat() / steps
            val local = (th % sector) - sector / 2f
            val poly = r0 * cos(sector / 2f) / cos(local)
            val r = r0 * round + poly * (1f - round)
            val a = th + rotationDeg * PI.toFloat() / 180f
            val x = cx + r * sin(a); val y = cy - r * cos(a)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

// ───────── danh mục: biểu tượng & màu riêng ─────────
fun catIcon(id: String): ImageVector = when {
    id.startsWith("nature") -> Icons.Rounded.Park
    id.startsWith("space") -> Icons.Rounded.Stars
    id.startsWith("city") -> Icons.Rounded.LocationCity
    id.startsWith("animals") -> Icons.Rounded.Pets
    id.startsWith("abs") || id == "abstract" -> Icons.Rounded.Palette
    id.startsWith("min") -> Icons.Rounded.Circle
    id.startsWith("anime") -> Icons.Rounded.Face
    id.startsWith("art") -> Icons.Rounded.Brush
    id.startsWith("travel") -> Icons.Rounded.Flight
    id.startsWith("food") -> Icons.Rounded.Restaurant
    id.startsWith("cars") -> Icons.Rounded.DirectionsCar
    else -> Icons.Rounded.Label
}

private val CAT_COLORS = listOf(0xFF2E7D32, 0xFF283593, 0xFF00695C, 0xFFC2185B, 0xFFEF6C00, 0xFF6A1B9A, 0xFF0277BD, 0xFFD84315, 0xFF4E342E, 0xFF558B2F, 0xFF00838F, 0xFFAD1457)
private val CAT_COLOR_BY_ID = mapOf("nature" to 0, "space" to 1, "city" to 6, "animals" to 4, "abstract" to 5, "minimal" to 2, "anime" to 3, "art" to 11, "travel" to 10, "food" to 7, "cars" to 8)
/** Mỗi danh mục một màu nhận diện riêng (danh mục tự tạo lấy theo mã băm). */
fun catColor(id: String): Color = Color(CAT_COLORS[CAT_COLOR_BY_ID[id] ?: (kotlin.math.abs(id.hashCode()) % CAT_COLORS.size)])

// ───────── tải ảnh có khung chờ + tự quay về ảnh gốc khi thumbnail lỗi ─────────
/** Một animation shimmer dùng chung cho mọi khung chờ ảnh (tránh hàng chục animation chạy song song). */
val LocalShimmer = compositionLocalOf<State<Float>?> { null }

@Composable
fun ProvideShimmer(content: @Composable () -> Unit) {
    val x = rememberInfiniteTransition(label = "shimmer").animateFloat(-400f, 1200f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "x")
    CompositionLocalProvider(LocalShimmer provides x, content = content)
}

@Composable
fun Shimmer(modifier: Modifier = Modifier) {
    val st = LocalShimmer.current
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val hi = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier.drawBehind {
        val x = st?.value ?: 0f
        drawRect(Brush.linearGradient(listOf(base, hi, base), start = Offset(x, 0f), end = Offset(x + 400f, 400f)))
    })
}

@Composable
fun WallImage(thumb: String, full: String, title: String?, modifier: Modifier = Modifier, scale: androidx.compose.ui.layout.ContentScale = androidx.compose.ui.layout.ContentScale.Crop) {
    var src by remember(thumb, full) { mutableStateOf(thumb.ifEmpty { full }) }
    var loading by remember(src) { mutableStateOf(true) }
    var failed by remember(src) { mutableStateOf(false) }
    Box(modifier) {
        if (loading) Shimmer(Modifier.fillMaxSize())
        AsyncImage(
            src, title, Modifier.fillMaxSize(), contentScale = scale,
            onSuccess = { loading = false },
            onError = { if (full.isNotEmpty() && src != full) src = full else { loading = false; failed = true } },
        )
        if (failed) Icon(Icons.Rounded.BrokenImage, null, Modifier.align(Alignment.Center).size(28.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ───────── combobox (ô chọn dạng danh sách thả xuống) ─────────
class ComboOption(val key: String, val text: String, val icon: ImageVector? = null)

@Composable
fun ComboBox(
    label: String, options: List<ComboOption>, selectedKey: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, placeholder: String = "", supporting: String? = null, leadingIcon: ImageVector? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var width by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val rot by animateFloatAsState(if (expanded) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "comboArrow")
    val cur = options.firstOrNull { it.key == selectedKey }
    Box(modifier.onSizeChanged { width = with(density) { it.width.toDp() } }) {
        GlassTextField(
            value = cur?.text ?: placeholder, onValueChange = {}, readOnly = true, enabled = enabled, singleLine = true,
            modifier = Modifier.fillMaxWidth(), label = { Text(label) }, shape = RoundedCornerShape(16.dp),
            leadingIcon = (cur?.icon ?: leadingIcon)?.let { ic -> { Icon(ic, null) } },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null, Modifier.graphicsLayer { rotationZ = rot }) },
            supportingText = supporting?.let { sp -> { Text(sp) } },
        )
        if (enabled) Box(Modifier.matchParentSize().padding(bottom = if (supporting != null) 22.dp else 0.dp).clip(RoundedCornerShape(16.dp)).clickable { expanded = true })
        DropdownMenu(expanded, { expanded = false }, Modifier.width(width).heightIn(max = 340.dp), shape = RoundedCornerShape(20.dp)) {
            options.forEach { o ->
                DropdownMenuItem(
                    text = { Text(o.text) }, onClick = { onSelect(o.key); expanded = false },
                    leadingIcon = o.icon?.let { ic -> { Icon(ic, null) } },
                    trailingIcon = if (o.key == selectedKey) ({ Icon(Icons.Rounded.Check, null) }) else null,
                )
            }
        }
    }
}

// ───────── thành phần dùng chung, tự thích ứng với kiểu kính ─────────
/** Hộp thoại M3: cách mép màn hình 28dp, đệm trong 24dp, nút căn phải; viền sáng khi ở kiểu kính. */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit, confirmButton: @Composable () -> Unit, dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null, title: @Composable (() -> Unit)? = null, text: @Composable (() -> Unit)? = null,
) {
    val glass = LocalGlass.current != null
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    BasicAlertDialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.padding(horizontal = 28.dp).widthIn(max = 440.dp).fillMaxWidth().then(if (glass) Modifier.border(glassBorder()!!, shape) else Modifier),
            shape = shape, color = cs.surfaceContainerHigh, tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp)) {
                if (icon != null) Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp)) {
                    CompositionLocalProvider(LocalContentColor provides cs.secondary) { icon() }
                }
                if (title != null) Box(Modifier.fillMaxWidth().padding(bottom = 16.dp), if (icon != null) Alignment.Center else Alignment.CenterStart) {
                    ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
                }
                if (text != null) Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    CompositionLocalProvider(LocalContentColor provides cs.onSurfaceVariant) { ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() } }
                }
                Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    dismissButton?.invoke(); confirmButton()
                }
            }
        }
    }
}

/** Thông báo (toast): bo tròn, kính khi cần. */
@Composable
fun AppSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    val glass = LocalGlass.current != null
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    SnackbarHost(state, modifier) { data ->
        Snackbar(
            data, Modifier.padding(horizontal = 12.dp).then(if (glass) Modifier.border(glassBorder()!!, shape) else Modifier), shape = shape,
            containerColor = if (glass) cs.surfaceContainerHigh else cs.inverseSurface, contentColor = if (glass) cs.onSurface else cs.inverseOnSurface, actionColor = cs.primary,
        )
    }
}

/** Nút nổi mở rộng: kính (primary trong suốt + viền sáng) hoặc tonal thường. */
@Composable
fun AppExtendedFab(onClick: () -> Unit, expanded: Boolean, icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    val glass = LocalGlass.current != null
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    ExtendedFloatingActionButton(
        onClick = onClick, expanded = expanded, icon = { Icon(icon, null) }, text = { Text(text) }, shape = shape,
        containerColor = if (glass) cs.primary.copy(alpha = .82f) else cs.primaryContainer, contentColor = if (glass) cs.onPrimary else cs.onPrimaryContainer,
        modifier = modifier.then(if (glass) Modifier.border(glassBorder()!!, shape) else Modifier),
    )
}

/** Ô nhập viền: nền hơi sáng khi ở kiểu kính. */
@Composable
fun GlassTextField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, readOnly: Boolean = false,
    label: @Composable (() -> Unit)? = null, placeholder: @Composable (() -> Unit)? = null, leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null, supportingText: @Composable (() -> Unit)? = null, isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false, minLines: Int = 1, maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE, shape: Shape = RoundedCornerShape(16.dp),
) {
    val fill = if (LocalGlass.current != null) Color.White.copy(alpha = .10f) else Color.Transparent
    OutlinedTextField(
        value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled, readOnly = readOnly, label = label, placeholder = placeholder,
        leadingIcon = leadingIcon, trailingIcon = trailingIcon, supportingText = supportingText, isError = isError, keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions, singleLine = singleLine, minLines = minLines, maxLines = maxLines, shape = shape,
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = fill, unfocusedContainerColor = fill, errorContainerColor = fill, disabledContainerColor = fill),
    )
}

/** Nền cho màn hình phủ toàn bộ (đăng ảnh, ảnh của tôi): ở kiểu kính vẽ lại nền động để không lộ màn hình phía sau. */
@Composable
fun OverlaySurface(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        AppBackground()
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
    }
}

/** Kiểm tra tiêu đề: trả về thông báo lỗi hoặc null nếu hợp lệ. */
fun validateTitle(s: S, raw: String): String? {
    val t = raw.trim().replace(Regex("\\s+"), " ")
    return when { t.isEmpty() -> s.titleRequired; t.length < 3 -> s.titleTooShort; t.length > 60 -> s.titleTooLong; else -> null }
}
