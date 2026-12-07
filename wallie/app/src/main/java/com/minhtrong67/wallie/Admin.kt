package com.minhtrong67.wallie

import androidx.compose.animation.AnimatedContent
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
                    else -> CatList(cats, all, { catDialog = CatDialog.Edit(it) }, { catDelete = it }, { catDialog = CatDialog.New })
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
        CategoryDialog(existing, cats, { catDialog = null }) { vi, en, parent -> vm.saveCategory(existing, vi, en, parent); catDialog = null }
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
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = panelColor()), border = glassBorder()) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            AsyncImage(w.thumbUrl.ifEmpty { w.url }, w.title, Modifier.width(96.dp).aspectRatio(9f / 18f).clip(RoundedCornerShape(20.dp)).clickable { vm.open(list, i) }, contentScale = ContentScale.Crop)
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
                    Surface(Modifier.fillMaxWidth().clickable { vm.open(list, i) }, shape = RoundedCornerShape(20.dp), color = panelColor(), border = glassBorder()) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { AsyncImage(w.thumbUrl.ifEmpty { w.url }, null, Modifier.size(44.dp, 78.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop) },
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
private fun CatList(cats: List<Cat>, all: List<Wallpaper>, onEdit: (Cat) -> Unit, onDelete: (Cat) -> Unit, onAdd: () -> Unit) {
    val s = LocalS.current
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 6 } }
    val rows = remember(cats) { cats.roots().flatMap { r -> listOf(r) + cats.childrenOf(r.id) } }   // cha rồi con
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listBottomPadding()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(s.catsHint, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            itemsIndexed(rows, key = { _, c -> c.id }) { i, c ->
                val isSub = c.parent.isNotBlank()
                val n = all.count { if (isSub) it.subCategory == c.id else it.category == c.id }
                SwipeRow(onRight = { onEdit(c) }, onLeft = if (c.id == OTHER_ID) null else ({ onDelete(c) }), rightIcon = Icons.Rounded.Edit, leftIcon = Icons.Rounded.Delete,
                    modifier = Modifier.animateItem().padding(start = if (isSub) 28.dp else 0.dp), shape = RoundedCornerShape(20.dp)) {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = panelColor(), border = glassBorder()) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = {
                                Box(Modifier.size(44.dp).clip(if (isSub) RoundedCornerShape(14.dp) else MaterialShapes.Cookie6Sided.toShape()).background(MaterialTheme.colorScheme.secondaryContainer), Alignment.Center) {
                                    Icon(if (isSub) Icons.Rounded.SubdirectoryArrowRight else Icons.Rounded.Label, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            },
                            headlineContent = { Text(c.name(s.vi)) },
                            supportingContent = {
                                val kids = cats.childrenOf(c.id).size
                                Text(listOfNotNull(if (s.vi) c.en.takeIf { it.isNotBlank() } else c.vi.takeIf { it.isNotBlank() }, s.catWalls(n), if (kids > 0) s.subCount(kids) else null).joinToString(" • "))
                            },
                            trailingContent = { IconButton({ onEdit(c) }) { Icon(Icons.Rounded.Edit, s.edit) } },
                        )
                    }
                }
            }
        }
        FabStack {
            ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } }
            ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text(s.addCategory) }, shape = RoundedCornerShape(20.dp))
        }
    }
}

@Composable
private fun CategoryDialog(existing: Cat?, cats: List<Cat>, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    val s = LocalS.current
    var vi by remember { mutableStateOf(existing?.vi.orEmpty()) }
    var en by remember { mutableStateOf(existing?.en.orEmpty()) }
    var parent by remember { mutableStateOf(existing?.parent.orEmpty()) }
    var error by remember { mutableStateOf(false) }
    // chỉ 2 cấp: danh mục đã có con hoặc là "Khác" thì không thể làm con
    val canHaveParent = existing == null || (cats.childrenOf(existing.id).isEmpty() && existing.id != OTHER_ID)
    val parents = cats.roots().filter { it.id != existing?.id && it.id != OTHER_ID }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) s.addCategory else s.editCategory) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(vi, { vi = it; error = false }, label = { Text(s.catNameVi) }, singleLine = true, isError = error, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(en, { en = it; error = false }, label = { Text(s.catNameEn) }, singleLine = true, isError = error,
                    supportingText = { if (error) Text(s.catNeedName) }, modifier = Modifier.fillMaxWidth())
                if (canHaveParent && parents.isNotEmpty()) {
                    Text(s.parentCat, style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(parent.isBlank(), { parent = "" }, { Text(s.parentNone) }) }
                        items(parents, key = { it.id }) { p -> FilterChip(parent == p.id, { parent = p.id }, { Text(p.name(s.vi)) }) }
                    }
                }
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
    AlertDialog(
        onDismissRequest = onDismiss, icon = { Icon(Icons.Rounded.Close, null) },
        title = { Text(s.rejectTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(w.title, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(note, { note = it }, label = { Text(s.rejectReasonHint) }, supportingText = { Text(s.rejectReasonSupport) }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4)
            }
        },
        confirmButton = { TextButton({ onConfirm(note) }) { Text(s.reject, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onDismiss) { Text(s.cancel) } },
    )
}
