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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.lazy.staggeredgrid.*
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
    val haptic = LocalHapticFeedback.current
    Box(
        modifier.fillMaxWidth().enterAnim(index).graphicsLayer { scaleX = press; scaleY = press }
            .aspectRatio(9f / 18f).clip(RoundedCornerShape(28.dp)).background(cs.surfaceContainerHigh)
            .clickable(interactionSource = src, indication = LocalIndication.current, onClick = onClick)
    ) {
        WallImage(w.thumbUrl, w.url, w.title, Modifier.fillMaxSize())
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
                    checked = fav, onCheckedChange = { if (!fav) burst++; haptic.performHapticFeedback(HapticFeedbackType.LongPress); onFav() },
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
private fun FilterSheet(
    cats: List<Cat>, cat: String?, sub: String?, sort: Int, resultCount: Int,
    onCat: (String?) -> Unit, onSub: (String?) -> Unit, onSort: (Int) -> Unit, onReset: () -> Unit, onDismiss: () -> Unit,
) {
    val s = LocalS.current
    val roots = remember(cats) { cats.roots() }
    val kids = remember(cats, cat) { if (cat == null) emptyList() else cats.childrenOf(cat) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.filters, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onReset) { Text(s.reset) }
            }
            Text(s.sort, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(s.sortNewest, s.sortOldest, s.sortAz).forEachIndexed { i, label ->
                    SegmentedButton(sort == i, { onSort(i) }, SegmentedButtonDefaults.itemShape(i, 3), label = { Text(label, maxLines = 1) })
                }
            }
            Text(s.category, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(cat == null, { onCat(null) }, { Text(s.all) })
                roots.forEach { c -> FilterChip(cat == c.id, { onCat(if (cat == c.id) null else c.id) }, { Text(c.name(s.vi)) }, leadingIcon = { Icon(catIcon(c.id), null, Modifier.size(18.dp)) }) }
            }
            AnimatedVisibility(kids.isNotEmpty(), enter = fadeIn() + scaleIn(initialScale = 0.92f), exit = fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.subCategory, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(sub == null, { onSub(null) }, { Text(s.all) })
                        kids.forEach { c -> FilterChip(sub == c.id, { onSub(if (sub == c.id) null else c.id) }, { Text(c.name(s.vi)) }) }
                    }
                }
            }
            Button(onDismiss, Modifier.fillMaxWidth().height(52.dp)) { Text(s.showResults(resultCount)) }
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
    var sheet by remember { mutableStateOf(false) }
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
    val activeCount = (if (cat != null) 1 else 0) + (if (sub != null) 1 else 0) + (if (sort != 0) 1 else 0)
    Box(Modifier.fillMaxSize()) {
        WallGrid(list, favs, false, vm, state, header = {
            Column(Modifier.padding(bottom = 12.dp)) {
                PageHeader(s.explore, list?.size?.let { s.count(it) }) {
                    IconButton({ sheet = true }) {
                        BadgedBox(badge = { if (activeCount > 0) Badge { Text("$activeCount") } }) { Icon(Icons.Rounded.Tune, s.filters) }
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
            AppExtendedFab({ vm.openEditor(null) }, expanded, Icons.Rounded.AddPhotoAlternate, s.upload)
        }
    }
    if (sheet) FilterSheet(cats, cat, sub, sort, list?.size ?: 0, { cat = it; sub = null }, { sub = it }, { sort = it }, { cat = null; sub = null; sort = 0 }, { sheet = false })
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

/** Danh mục là một mục trong dock: ô ảnh bìa so le, mỗi danh mục một màu riêng → mở ra để lọc theo danh mục con. */
@Composable
fun CategoriesScreen(vm: AppViewModel) {
    val s = LocalS.current
    val cats by vm.cats.collectAsStateWithLifecycle()
    val all by vm.approved.collectAsStateWithLifecycle()
    val favs by vm.favIds.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    var cq by rememberSaveable { mutableStateOf("") }
    val active = LocalPageActive.current
    BackHandler(enabled = open != null && active) { open = null; sub = null }
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val root = open?.let { cats.byId(it) }

    AnimatedContent(root?.id, transitionSpec = { (fadeIn(fx) + scaleIn(spatial, 0.94f)) togetherWith fadeOut(fx) }, label = "cats") { id ->
        val c = id?.let { cats.byId(it) }
        if (c == null) {
            val q = cq.trim()
            fun Cat.hit() = vi.contains(q, true) || en.contains(q, true)
            val roots = remember(cats, q) { cats.roots().filter { r -> q.isEmpty() || r.hit() || cats.childrenOf(r.id).any { it.hit() } } }
            val covers = remember(all, roots) { roots.associate { r -> r.id to all?.firstOrNull { it.category == r.id } } }
            val state = rememberLazyStaggeredGridState()
            LazyVerticalStaggeredGrid(
                StaggeredGridCells.Fixed(2), Modifier.fillMaxSize(), state,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTopInset(), bottom = listBottomPadding()),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalItemSpacing = 12.dp,
            ) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Column(Modifier.padding(bottom = 4.dp)) {
                        PageHeader(s.categories, s.count(all?.size ?: 0))
                        TextField(
                            cq, { cq = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape, placeholder = { Text(s.searchCats) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            trailingIcon = { AnimatedVisibility(cq.isNotEmpty()) { IconButton({ cq = "" }) { Icon(Icons.Rounded.Close, s.clearSearch) } } },
                            colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent),
                        )
                    }
                }
                if (roots.isEmpty()) item(span = StaggeredGridItemSpan.FullLine) { Empty(Icons.Rounded.Search, s.emptyCatSearch, modifier = Modifier.padding(top = 24.dp)) }
                itemsIndexed(roots, key = { _, r -> r.id }) { i, r ->
                    val n = all?.count { it.category == r.id } ?: 0
                    val kids = cats.childrenOf(r.id)
                    val color = catColor(r.id)
                    val shown = if (q.isEmpty()) kids else kids.filter { it.hit() }.ifEmpty { kids }
                    val cover = covers[r.id]
                    val ratio = listOf(0.82f, 1.12f, 0.95f)[(i * 2 + i / 3) % 3]
                    val src = remember { MutableInteractionSource() }
                    val press by rememberPressScale(src)
                    Box(
                        Modifier.animateItem().enterAnim(i).graphicsLayer { scaleX = press; scaleY = press }.fillMaxWidth().aspectRatio(ratio)
                            .clip(RoundedCornerShape(if (i % 2 == 0) 32.dp else 24.dp)).background(color)
                            .clickable(interactionSource = src, indication = LocalIndication.current) { open = r.id; sub = null },
                    ) {
                        if (cover != null) WallImage(cover.thumbUrl, cover.url, null, Modifier.fillMaxSize())
                        else Icon(catIcon(r.id), null, Modifier.align(Alignment.Center).size(88.dp), tint = Color.White.copy(alpha = .22f))
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(color.copy(alpha = .10f), color.copy(alpha = .30f), color.copy(alpha = .92f)))))
                        Box(Modifier.padding(12.dp).size(44.dp).clip(ScallopShape(9, .08f)).background(Color.White.copy(alpha = .92f)), Alignment.Center) { Icon(catIcon(r.id), null, tint = color) }
                        Column(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(r.name(s.vi), style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.tileInfo(n, kids.size), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (kids.isNotEmpty()) Text(shown.take(3).joinToString(" · ") { it.name(s.vi) } + if (shown.size > 3) " …" else "", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = .72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
