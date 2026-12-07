package com.minhtrong67.wallie

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

/** "Ảnh của tôi" (mở từ Cài đặt → Hồ sơ): vuốt phải để sửa, vuốt trái để xóa. */
@Composable
fun MyUploadsScreen(vm: AppViewModel) {
    val s = LocalS.current
    val mine by vm.mine.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<Wallpaper?>(null) }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 3 } }
    val expanded by remember { derivedStateOf { state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset < 40 } }
    val list = remember(mine, status) { mine?.filter { status == null || it.status == status } }

    CompositionLocalProvider(LocalNavVisible provides false) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ vm.closeMyUploads() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.close) }
                    PageHeader(s.myUploads, mine?.size?.let { s.count(it) }, Modifier.weight(1f))
                }
                LazyRow(Modifier.padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                    item { FilterChip(status == null, { status = null }, { Text(s.all) }) }
                    items(listOf(Status.PENDING, Status.APPROVED, Status.REJECTED)) { st -> FilterChip(status == st, { status = if (status == st) null else st }, { Text(s.statusName(st)) }) }
                }
                Text(s.catsHint, Modifier.padding(horizontal = 20.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when {
                    list == null -> Loading()
                    list.isEmpty() -> Empty(Icons.Rounded.CloudUpload, s.emptyMine, s.emptyMineHint, Modifier.padding(top = 32.dp))
                    else -> LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = navBottomInset() + 112.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(list, key = { _, w -> w.id }) { i, w ->
                            SwipeRow(onRight = { vm.openEditor(w) }, onLeft = { deleteTarget = w }, rightIcon = Icons.Rounded.Edit, leftIcon = Icons.Rounded.Delete,
                                modifier = Modifier.animateItem().enterAnim(i), shape = RoundedCornerShape(24.dp)) {
                                Surface(Modifier.fillMaxWidth().clickable { vm.open(list, i) }, shape = RoundedCornerShape(24.dp), color = panelColor(), border = glassBorder()) {
                                    Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        AsyncImage(w.thumbUrl.ifEmpty { w.url }, w.title, Modifier.size(60.dp, 108.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(w.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(cats.label(w, s.vi), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            StatusPill(w.status)
                                            if (w.status == Status.REJECTED && w.note.isNotBlank())
                                                Text("${s.rejectedNote}: ${w.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FabStack {
                ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } }
                ExtendedFloatingActionButton(onClick = { vm.openEditor(null) }, expanded = expanded, icon = { Icon(Icons.Rounded.AddPhotoAlternate, null) }, text = { Text(s.upload) }, shape = RoundedCornerShape(20.dp))
            }
        }
    } }
    deleteTarget?.let { w ->
        ConfirmDialog(s.deleteTitle, "${w.title}\n${s.deleteBody}", s.delete, { vm.delete(w.id); deleteTarget = null }, { deleteTarget = null }, destructive = true, icon = Icons.Rounded.Delete)
    }
}
