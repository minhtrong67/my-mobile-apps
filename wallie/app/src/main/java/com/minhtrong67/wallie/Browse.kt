package com.minhtrong67.wallie

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

/** Thẻ hình nền 9:18: bo góc lớn, nhấn nảy bằng lò xo, tim nổ khi yêu thích. */
@Composable
fun WallCard(w: Wallpaper, fav: Boolean?, showStatus: Boolean, index: Int, onClick: () -> Unit, onFav: () -> Unit = {}, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val s = LocalS.current
    val src = remember { MutableInteractionSource() }
    val press by rememberPressScale(src)
    var burst by remember { mutableIntStateOf(0) }
    Box(
        modifier.fillMaxWidth().enterAnim(index).graphicsLayer { scaleX = press; scaleY = press }
            .aspectRatio(9f / 18f).clip(RoundedCornerShape(28.dp)).background(cs.surfaceContainerHigh)
            .clickable(interactionSource = src, indication = LocalIndication.current, onClick = onClick)
    ) {
        AsyncImage(w.thumbUrl.ifEmpty { w.url }, w.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000))))
                .padding(start = 14.dp, end = 54.dp, top = 28.dp, bottom = 14.dp)
        ) { Text(w.title, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        if (showStatus) Box(Modifier.padding(10.dp)) { StatusPill(w.status) }
        if (fav != null) {
            val sc by animateFloatAsState(if (fav) 1.12f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "fav")
            Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).size(44.dp)) {
                HeartBurst(burst, cs.primary, Modifier.fillMaxSize())
                FilledIconToggleButton(
                    checked = fav, onCheckedChange = { if (!fav) burst++; onFav() },
                    modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = sc; scaleY = sc },
                    colors = IconButtonDefaults.filledIconToggleButtonColors(containerColor = Color(0x66000000), contentColor = Color.White, checkedContainerColor = cs.primary, checkedContentColor = cs.onPrimary),
                ) { Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) s.unfavorite else s.favorite, Modifier.size(22.dp)) }
            }
        }
    }
}

/** items == null → đang tải. header cuộn cùng nội dung (không chiếm chỗ cố định). */
@Composable
fun WallGrid(
    items: List<Wallpaper>?, favIds: Set<String>?, showStatus: Boolean, vm: AppViewModel,
    state: LazyGridState = rememberLazyGridState(), header: @Composable () -> Unit, empty: @Composable () -> Unit,
) {
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.fillMaxSize(), state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTopInset(), bottom = listBottomPadding()),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }) { header() }
        when {
            items == null -> item(span = { GridItemSpan(2) }) { Loading() }
            items.isEmpty() -> item(span = { GridItemSpan(2) }) { Box(Modifier.fillMaxWidth().height(320.dp), Alignment.Center) { empty() } }
            else -> itemsIndexed(items, key = { _, w -> w.id }) { i, w ->
                WallCard(w, favIds?.let { w.id in it }, showStatus, i, { vm.open(items, i) }, { vm.toggleFav(w.id) }, Modifier.animateItem())
            }
        }
    }
}

/** Chip danh mục gốc; nếu đang chọn một gốc có danh mục con thì hiện thêm hàng chip con. */
@Composable
fun CategoryChips(cats: List<Cat>, cat: String?, sub: String?, onCat: (String?) -> Unit, onSub: (String?) -> Unit, modifier: Modifier = Modifier) {
    val s = LocalS.current
    val roots = remember(cats) { cats.roots() }
    val kids = remember(cats, cat) { if (cat == null) emptyList() else cats.childrenOf(cat) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(cat == null, { onCat(null) }, { Text(s.all) }) }
            items(roots, key = { it.id }) { c -> FilterChip(cat == c.id, { onCat(if (cat == c.id) null else c.id) }, { Text(c.name(s.vi)) }) }
        }
        AnimatedVisibility(kids.isNotEmpty(), enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(sub == null, { onSub(null) }, { Text(s.all) }, leadingIcon = { Icon(Icons.Rounded.SubdirectoryArrowRight, null, Modifier.size(18.dp)) }) }
                items(kids, key = { it.id }) { c -> FilterChip(sub == c.id, { onSub(if (sub == c.id) null else c.id) }, { Text(c.name(s.vi)) }) }
            }
        }
    }
}

@Composable
fun ExploreScreen(vm: AppViewModel) {
    val s = LocalS.current
    val all by vm.approved.collectAsStateWithLifecycle()
    val favs by vm.favIds.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    var q by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    val state = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val expanded by remember { derivedStateOf { state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset < 40 } }
    val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 3 } }
    LaunchedEffect(cats) {
        if (cat != null && cats.byId(cat!!) == null) { cat = null; sub = null }
        if (sub != null && cats.byId(sub!!) == null) sub = null
    }
    val list = remember(all, q, cat, sub, sort) {
        all?.filter { (cat == null || it.category == cat) && (sub == null || it.subCategory == sub) && (q.isBlank() || it.title.contains(q.trim(), true)) }?.let {
            when (sort) { 1 -> it.reversed(); 2 -> it.sortedBy { w -> w.title.lowercase() }; else -> it }
        }
    }
    Box(Modifier.fillMaxSize()) {
        WallGrid(list, favs, false, vm, state, header = {
            Column(Modifier.padding(bottom = 12.dp)) {
                PageHeader(s.explore, list?.size?.let { s.count(it) }) {
                    Box {
                        IconButton({ menu = true }) { Icon(Icons.Rounded.FilterList, s.sort) }
                        DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp)) {
                            listOf(s.sortNewest, s.sortOldest, s.sortAz).forEachIndexed { i, label ->
                                DropdownMenuItem({ Text(label) }, { sort = i; menu = false },
                                    leadingIcon = { if (sort == i) Icon(Icons.Rounded.Check, null) else Spacer(Modifier.size(24.dp)) })
                            }
                        }
                    }
                }
                TextField(
                    q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape, placeholder = { Text(s.search) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = { AnimatedVisibility(q.isNotEmpty()) { IconButton({ q = "" }) { Icon(Icons.Rounded.Close, s.clearSearch) } } },
                    colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent),
                )
                CategoryChips(cats, cat, sub, { cat = it; sub = null }, { sub = it }, Modifier.padding(top = 12.dp))
            }
        }) { Empty(Icons.Rounded.Wallpaper, if (q.isNotBlank() || cat != null) s.emptySearch else s.emptyExplore) }
        FabStack {
            ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } }
            ExtendedFloatingActionButton(
                onClick = { vm.openEditor(null) }, expanded = expanded,
                icon = { Icon(Icons.Rounded.AddPhotoAlternate, null) }, text = { Text(s.upload) }, shape = RoundedCornerShape(20.dp),
            )
        }
    }
}

@Composable
fun FavoritesScreen(vm: AppViewModel) {
    val s = LocalS.current
    val all by vm.approved.collectAsStateWithLifecycle()
    val favs by vm.favIds.collectAsStateWithLifecycle()
    val list = remember(all, favs) { all?.filter { it.id in favs } }
    val state = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 3 } }
    Box(Modifier.fillMaxSize()) {
        WallGrid(list, favs, false, vm, state, header = { PageHeader(s.favorites, list?.size?.let { s.count(it) }) }) {
            Empty(Icons.Rounded.FavoriteBorder, s.emptyFav, s.emptyFavHint)
        }
        FabStack { ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } } }
    }
}

private fun catIcon(id: String): ImageVector = when (id) {
    "nature" -> Icons.Rounded.Park; "abstract" -> Icons.Rounded.Palette; "minimal" -> Icons.Rounded.Circle; "anime" -> Icons.Rounded.Face
    "city" -> Icons.Rounded.LocationCity; "space" -> Icons.Rounded.Stars; "animals" -> Icons.Rounded.Pets; else -> Icons.Rounded.Label
}

/** Danh mục là một mục trong dock: lưới ô lớn → mở danh mục để lọc theo danh mục con. */
@Composable
fun CategoriesScreen(vm: AppViewModel) {
    val s = LocalS.current
    val cats by vm.cats.collectAsStateWithLifecycle()
    val all by vm.approved.collectAsStateWithLifecycle()
    val favs by vm.favIds.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    val active = LocalPageActive.current
    BackHandler(enabled = open != null && active) { open = null; sub = null }
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val root = open?.let { cats.byId(it) }

    AnimatedContent(root?.id, transitionSpec = { (fadeIn(fx) + scaleIn(spatial, 0.94f)) togetherWith fadeOut(fx) }, label = "cats") { id ->
        val c = id?.let { cats.byId(it) }
        if (c == null) {
            val roots = cats.roots()
            LazyVerticalGrid(
                GridCells.Fixed(2), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTopInset(), bottom = listBottomPadding()),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(2) }) { PageHeader(s.categories, s.count(all?.size ?: 0)) }
                itemsIndexed(roots, key = { _, r -> r.id }) { i, r ->
                    val n = all?.count { it.category == r.id } ?: 0
                    val kids = cats.childrenOf(r.id).size
                    val (bg, fg) = when (i % 3) {
                        0 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                        1 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                    }
                    val shape = listOf(MaterialShapes.Cookie6Sided, MaterialShapes.Cookie9Sided, MaterialShapes.Cookie12Sided, MaterialShapes.Cookie7Sided)[i % 4]
                    val src = remember { MutableInteractionSource() }
                    val press by rememberPressScale(src)
                    Column(
                        Modifier.animateItem().enterAnim(i).graphicsLayer { scaleX = press; scaleY = press }.fillMaxWidth().aspectRatio(1f)
                            .clip(RoundedCornerShape(if (i % 2 == 0) 36.dp else 24.dp)).background(bg)
                            .clickable(interactionSource = src, indication = LocalIndication.current) { open = r.id; sub = null }.padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(Modifier.size(52.dp).clip(shape.toShape()).background(fg.copy(alpha = .14f)), Alignment.Center) { Icon(catIcon(r.id), null, tint = fg) }
                        Column {
                            Text(r.name(s.vi), style = MaterialTheme.typography.titleLarge, color = fg, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (kids > 0) "${s.count(n)} · ${s.subCount(kids)}" else s.count(n), style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = .8f))
                        }
                    }
                }
            }
        } else {
            val kids = remember(cats, c.id) { cats.childrenOf(c.id) }
            val list = remember(all, c.id, sub) { all?.filter { it.category == c.id && (sub == null || it.subCategory == sub) } }
            val state = rememberLazyGridState()
            val scope = rememberCoroutineScope()
            val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 3 } }
            Box(Modifier.fillMaxSize()) {
                WallGrid(list, favs, false, vm, state, header = {
                    Column(Modifier.padding(bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton({ open = null; sub = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.backToCats) }
                            PageHeader(c.name(s.vi), list?.size?.let { s.count(it) }, Modifier.weight(1f))
                        }
                        if (kids.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { FilterChip(sub == null, { sub = null }, { Text(s.all) }) }
                            items(kids, key = { it.id }) { k -> FilterChip(sub == k.id, { sub = if (sub == k.id) null else k.id }, { Text(k.name(s.vi)) }) }
                        }
                    }
                }) { Empty(catIcon(c.id), s.emptyCat) }
                FabStack { ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } } }
            }
        }
    }
}
