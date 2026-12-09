package com.minhtrong67.wallie

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

private sealed interface CatDialog {
    data object New : CatDialog
    data class NewSub(val parent: String) : CatDialog
    data class Edit(val cat: Cat) : CatDialog
}

/** Màn hình admin: duyệt ảnh · quản lý toàn bộ ảnh · quản lý danh mục (3 góc nhìn ngang hàng → Tabs). */
@Composable
fun ManageScreen(vm: AppViewModel) {
    val s = LocalS.current
    val pending by vm.pending.collectAsStateWithLifecycle()
    val all by vm.allWalls.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var rejectTarget by remember { mutableStateOf<Wallpaper?>(null) }
    var deleteTarget by remember { mutableStateOf<Wallpaper?>(null) }
    var catDialog by remember { mutableStateOf<CatDialog?>(null) }
    var catDelete by remember { mutableStateOf<Cat?>(null) }
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(statusTopInset()))
            PageHeader(s.manage, "${s.pendingTab}: ${pending.size} • ${s.count(all.size)}", Modifier.padding(horizontal = 16.dp))
            PrimaryTabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                listOf(s.pendingTab + if (pending.isNotEmpty()) " (${pending.size})" else "", s.allTab, s.catsTab).forEachIndexed { i, label ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label, maxLines = 1) })
                }
            }
            AnimatedContent(tab, transitionSpec = { fadeIn(fx) togetherWith fadeOut(fx) }, label = "manage") { t ->
                when (t) {
                    0 -> PendingList(pending, vm) { rejectTarget = it }
                    1 -> AllList(all, cats, vm, { rejectTarget = it }, { deleteTarget = it })
                    else -> CatList(cats, all, { catDialog = CatDialog.Edit(it) }, { catDelete = it }, { catDialog = CatDialog.New }, { catDialog = CatDialog.NewSub(it.id) })
                }
            }
        }
    }

    rejectTarget?.let { w -> RejectDialog(w, { rejectTarget = null }) { note -> vm.reject(w, note); rejectTarget = null } }
    deleteTarget?.let { w ->
        ConfirmDialog(s.deleteTitle, "${w.title}\n${s.deleteBody}", s.delete, { vm.delete(w.id); deleteTarget = null }, { deleteTarget = null }, destructive = true, icon = Icons.Rounded.Delete)
    }
    catDialog?.let { d ->
        val existing = (d as? CatDialog.Edit)?.cat
        val preset = (d as? CatDialog.NewSub)?.parent.orEmpty()
        CategoryDialog(existing, preset, cats, { catDialog = null }) { vi, en, parent -> vm.saveCategory(existing, vi, en, parent); catDialog = null }
    }
    catDelete?.let { c ->
        val kids = cats.childrenOf(c.id)
        val n = all.count { it.category == c.id || it.subCategory == c.id || it.subCategory in kids.map { k -> k.id } }
        ConfirmDialog(s.deleteCatTitle, "${c.name(s.vi)}\n${s.deleteCatBody(n)}" + if (kids.isNotEmpty()) "\n${s.deleteCatNote}" else "", s.delete,
            { vm.deleteCategory(c.id); catDelete = null }, { catDelete = null }, destructive = true, icon = Icons.Rounded.Delete)
    }
}

@Composable
private fun PendingList(list: List<Wallpaper>, vm: AppViewModel, onReject: (Wallpaper) -> Unit) {
    val s = LocalS.current
    val cats by vm.cats.collectAsStateWithLifecycle()
    if (list.isEmpty()) { Empty(Icons.Rounded.TaskAlt, s.emptyReview, modifier = Modifier.padding(top = 48.dp)); return }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 2 } }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, listBottomPadding()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(s.reviewHint2, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            itemsIndexed(list, key = { _, w -> w.id }) { i, w ->
                SwipeRow(onRight = { vm.approve(w) }, onLeft = { onReject(w) }, rightIcon = Icons.Rounded.Check, leftIcon = Icons.Rounded.Close,
                    modifier = Modifier.animateItem().enterAnim(i), shape = RoundedCornerShape(28.dp)) {
                    Panel(Modifier.fillMaxWidth(), RoundedCornerShape(28.dp)) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            WallImage(w.thumbUrl, w.url, w.title, Modifier.width(96.dp).aspectRatio(9f / 18f).clip(RoundedCornerShape(20.dp)).clickable { vm.open(list, i) })
                            Column(Modifier.weight(1f).height(192.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(w.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("${s.by} ${w.uploaderName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(cats.label(w, s.vi) + " • ${w.width}×${w.height}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button({ vm.approve(w) }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(s.approve) }
                                    FilledTonalButton({ onReject(w) }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Close, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(s.reject) }
                                }
                            }
                        }
                    }
                }
            }
        }
        FabStack { ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } } }
    }
}

@Composable
private fun AllList(all: List<Wallpaper>, cats: List<Cat>, vm: AppViewModel, onReject: (Wallpaper) -> Unit, onDelete: (Wallpaper) -> Unit) {
    val s = LocalS.current
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    val list = remember(all, status) { all.filter { status == null || it.status == status } }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 4 } }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listBottomPadding()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(status == null, { status = null }, { Text(s.all) }) }
                        items(listOf(Status.PENDING, Status.APPROVED, Status.REJECTED)) { st -> FilterChip(status == st, { status = if (status == st) null else st }, { Text(s.statusName(st)) }) }
                    }
                    Text(s.catsHint, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (list.isEmpty()) item { Empty(Icons.Rounded.Wallpaper, s.emptyExplore, modifier = Modifier.padding(top = 32.dp)) }
            itemsIndexed(list, key = { _, w -> w.id }) { i, w ->
                var menu by remember { mutableStateOf(false) }
                SwipeRow(onRight = { vm.openEditor(w) }, onLeft = { onDelete(w) }, rightIcon = Icons.Rounded.Edit, leftIcon = Icons.Rounded.Delete, modifier = Modifier.animateItem(), shape = RoundedCornerShape(20.dp)) {
                    Panel(Modifier.fillMaxWidth().clickable { vm.open(list, i) }, RoundedCornerShape(20.dp)) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { WallImage(w.thumbUrl, w.url, null, Modifier.size(44.dp, 78.dp).clip(RoundedCornerShape(12.dp))) },
                            headlineContent = { Text(w.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = { Text("${w.uploaderName} • ${cats.label(w, s.vi)}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(w.status)
                                    Box {
                                        IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, s.more) }
                                        DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp)) {
                                            if (w.status != Status.APPROVED) DropdownMenuItem({ Text(s.approve) }, { menu = false; vm.approve(w) }, leadingIcon = { Icon(Icons.Rounded.Check, null) })
                                            if (w.status != Status.REJECTED) DropdownMenuItem({ Text(s.reject) }, { menu = false; onReject(w) }, leadingIcon = { Icon(Icons.Rounded.Close, null) })
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
        FabStack { ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } } }
    }
}

@Composable
private fun CatList(cats: List<Cat>, all: List<Wallpaper>, onEdit: (Cat) -> Unit, onDelete: (Cat) -> Unit, onAdd: () -> Unit, onAddSub: (Cat) -> Unit) {
    val s = LocalS.current
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 6 } }
    val roots = remember(cats) { cats.roots() }
    val expanded = remember { mutableStateListOf<String>() }          // accordion: các danh mục cha đang mở
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listBottomPadding()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(s.catsHint, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant) }
            items(roots, key = { it.id }) { r ->
                val kids = cats.childrenOf(r.id)
                val open = r.id in expanded
                val arrow by animateFloatAsState(if (open) 180f else 0f, tween(180, easing = FastOutSlowInEasing), label = "accordion")
                val n = all.count { it.category == r.id }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwipeRow(onRight = { onEdit(r) }, onLeft = if (r.id == OTHER_ID) null else ({ onDelete(r) }), rightIcon = Icons.Rounded.Edit, leftIcon = Icons.Rounded.Delete, shape = RoundedCornerShape(20.dp)) {
                        Panel(Modifier.fillMaxWidth().clickable { if (open) expanded.remove(r.id) else expanded.add(r.id) }, RoundedCornerShape(20.dp)) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                leadingContent = { Box(Modifier.size(44.dp).clip(ScallopShape(9, .08f)).background(catColor(r.id)), Alignment.Center) { Icon(catIcon(r.id), null, tint = Color.White) } },
                                headlineContent = { Text(r.name(s.vi)) },
                                supportingContent = {
                                    Text(listOfNotNull(if (s.vi) r.en.takeIf { it.isNotBlank() } else r.vi.takeIf { it.isNotBlank() }, s.catWalls(n), if (kids.isNotEmpty()) s.subCount(kids.size) else null).joinToString(" • "))
                                },
                                trailingContent = { Icon(Icons.Rounded.ExpandMore, if (open) s.collapse else s.expand, Modifier.graphicsLayer { rotationZ = arrow }) },
                            )
                        }
                    }
                    AnimatedVisibility(open, enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(150)), exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(90))) {
                        Column(Modifier.padding(start = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            kids.forEach { k ->
                                key(k.id) {
                                    val kn = all.count { it.subCategory == k.id }
                                    SwipeRow(onRight = { onEdit(k) }, onLeft = { onDelete(k) }, rightIcon = Icons.Rounded.Edit, leftIcon = Icons.Rounded.Delete, shape = RoundedCornerShape(18.dp)) {
                                        Panel(Modifier.fillMaxWidth(), RoundedCornerShape(18.dp)) {
                                            ListItem(
                                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                                leadingContent = { Icon(Icons.Rounded.SubdirectoryArrowRight, null, tint = cs.primary) },
                                                headlineContent = { Text(k.name(s.vi)) },
                                                supportingContent = { Text(listOfNotNull(if (s.vi) k.en.takeIf { it.isNotBlank() } else k.vi.takeIf { it.isNotBlank() }, s.catWalls(kn)).joinToString(" • ")) },
                                            )
                                        }
                                    }
                                }
                            }
                            if (r.id != OTHER_ID) FilledTonalButton({ onAddSub(r) }) { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(s.addSub) }
                        }
                    }
                }
            }
        }
        FabStack {
            ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } }
            AppExtendedFab(onAdd, true, Icons.Rounded.Add, s.addCategory)
        }
    }
}

@Composable
private fun CategoryDialog(existing: Cat?, presetParent: String, cats: List<Cat>, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    val s = LocalS.current
    var vi by remember { mutableStateOf(existing?.vi.orEmpty()) }
    var en by remember { mutableStateOf(existing?.en.orEmpty()) }
    var parent by remember { mutableStateOf(existing?.parent ?: presetParent) }
    var error by remember { mutableStateOf(false) }
    // chỉ 2 cấp: danh mục đã có con hoặc là "Khác" thì không thể làm con
    val canHaveParent = existing == null || (cats.childrenOf(existing.id).isEmpty() && existing.id != OTHER_ID)
    val parents = cats.roots().filter { it.id != existing?.id && it.id != OTHER_ID }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing != null) s.editCategory else if (presetParent.isNotBlank()) s.addSub else s.addCategory) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
                GlassTextField(vi, { vi = it.take(30); error = false }, label = { Text(s.catNameVi) }, singleLine = true, isError = error, modifier = Modifier.fillMaxWidth())
                GlassTextField(en, { en = it.take(30); error = false }, label = { Text(s.catNameEn) }, singleLine = true, isError = error,
                    supportingText = { if (error) Text(s.catNeedName) }, modifier = Modifier.fillMaxWidth())
                if (canHaveParent && parents.isNotEmpty()) ComboBox(
                    s.parentCat, listOf(ComboOption("", s.parentNone, Icons.Rounded.Remove)) + parents.map { ComboOption(it.id, it.name(s.vi), catIcon(it.id)) },
                    parent, { parent = it }, Modifier.fillMaxWidth(), leadingIcon = Icons.Rounded.AccountTree,
                )
            }
        },
        confirmButton = { TextButton({ if (vi.isBlank() && en.isBlank()) error = true else onSave(vi, en, parent) }) { Text(s.save) } },
        dismissButton = { TextButton(onDismiss) { Text(s.cancel) } },
    )
}

@Composable
private fun RejectDialog(w: Wallpaper, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val s = LocalS.current
    var note by remember { mutableStateOf("") }
    AppDialog(
        onDismissRequest = onDismiss, icon = { Icon(Icons.Rounded.Close, null) },
        title = { Text(s.rejectTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(w.title, style = MaterialTheme.typography.bodyMedium)
                GlassTextField(note, { note = it }, label = { Text(s.rejectReasonHint) }, supportingText = { Text(s.rejectReasonSupport) }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4)
            }
        },
        confirmButton = { TextButton({ onConfirm(note) }) { Text(s.reject, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onDismiss) { Text(s.cancel) } },
    )
}
