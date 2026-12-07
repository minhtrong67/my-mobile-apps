package com.minhtrong67.wallie

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = panelColor(), border = glassBorder()) {
            Column(Modifier.padding(vertical = 8.dp, horizontal = 4.dp), content = content)
        }
    }
}

@Composable
private fun SwitchRow(title: String, sub: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) }, supportingContent = sub?.let { { Text(it) } },
        trailingContent = { Switch(checked, onChange, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(enabled) { onChange(!checked) },
    )
}

@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        options.forEachIndexed { i, (v, label) ->
            SegmentedButton(selected == v, { onSelect(v) }, SegmentedButtonDefaults.itemShape(i, options.size), label = { Text(label, maxLines = 1) })
        }
    }
}

@Composable
private fun InfoRow(k: String, v: String) {
    ListItem(headlineContent = { Text(k) }, trailingContent = { Text(v, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
}

/** Ô chọn kiểu giao diện: chọn → viền + nền đổi màu bằng hiệu ứng. */
@Composable
private fun StyleCard(title: String, hint: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) cs.primaryContainer else cs.surfaceContainerHighest, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "styleBg")
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val press by rememberPressScale(src)
    Surface(
        onClick = onClick, interactionSource = src, modifier = modifier.graphicsLayerScale(press), shape = RoundedCornerShape(22.dp), color = bg,
        border = if (selected) BorderStroke(2.dp, cs.primary) else null,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(if (selected) Icons.Rounded.CheckCircle else icon, null, tint = if (selected) cs.primary else cs.onSurfaceVariant)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(hint, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 2)
        }
    }
}
private fun Modifier.graphicsLayerScale(v: Float) = this.then(Modifier.graphicsLayer { scaleX = v; scaleY = v })

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s = LocalS.current
    val ctx = LocalContext.current
    val p by vm.prefs.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val mine by vm.mine.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val dark = isDark(p)
    val seasonOn = resolveSeason(p.season) != 0
    var confirmSignOut by remember { mutableStateOf(false) }
    var editProfile by remember { mutableStateOf(false) }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { state.firstVisibleItemIndex > 3 } }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(), state,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTopInset(), bottom = listBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { PageHeader(s.settings) }

            // ───── Hồ sơ ─────
            item {
                me?.let { u ->
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = cs.primaryContainer, contentColor = cs.onPrimaryContainer, border = glassBorder()) {
                        Column {
                            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Box(Modifier.size(72.dp).clip(MaterialShapes.Cookie12Sided.toShape()).background(cs.primary), Alignment.Center) {
                                    if (u.photo != null) AsyncImage(u.photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    else Text(u.name.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = cs.onPrimary)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(u.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                    Text(u.email, style = MaterialTheme.typography.bodyMedium)
                                    Surface(Modifier.padding(top = 6.dp), shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary) {
                                        Text(if (u.isAdmin) s.roleAdmin else s.roleUser, Modifier.padding(horizontal = 12.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                FilledTonalIconButton({ editProfile = true }) { Icon(Icons.Rounded.Edit, s.editProfile) }
                            }
                            HorizontalDivider(color = cs.onPrimaryContainer.copy(alpha = .12f))
                            ListItem(
                                headlineContent = { Text(s.myUploads) }, supportingContent = { Text(s.myUploadsSub) },
                                leadingContent = { Icon(Icons.Rounded.Collections, null) },
                                trailingContent = { Text(mine?.size?.toString() ?: "…", style = MaterialTheme.typography.titleMedium) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent, headlineColor = cs.onPrimaryContainer, supportingColor = cs.onPrimaryContainer.copy(alpha = .8f), leadingIconColor = cs.onPrimaryContainer, trailingIconColor = cs.onPrimaryContainer),
                                modifier = Modifier.clickable { vm.openMyUploads() },
                            )
                        }
                    }
                }
            }

            // ───── Giao diện ─────
            item {
                Section(s.appearance) {
                    Text(s.theme, Modifier.padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.labelLarge)
                    Segmented(listOf(0 to s.system, 1 to s.light, 2 to s.dark), p.theme) { vm.setPref(K.THEME, it) }
                    Text(s.styleTitle, Modifier.padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.labelLarge)
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StyleCard(s.styleYou, s.styleHintYou, Icons.Rounded.Palette, p.style == 0, Modifier.weight(1f)) { vm.setPref(K.STYLE, 0) }
                            StyleCard(s.styleExpressive, s.styleHintExpressive, Icons.Rounded.AutoAwesome, p.style == 1, Modifier.weight(1f)) { vm.setPref(K.STYLE, 1) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StyleCard(s.styleLiquid, s.styleHintLiquid, Icons.Rounded.WaterDrop, p.style == 2, Modifier.weight(1f)) { vm.setPref(K.STYLE, 2) }
                            StyleCard(s.styleFrosted, s.styleHintFrosted, Icons.Rounded.BlurOn, p.style == 3, Modifier.weight(1f)) { vm.setPref(K.STYLE, 3) }
                        }
                    }
                    if (!seasonOn && (p.style != 0 || Build.VERSION.SDK_INT < 31)) {
                        Text(s.accent, Modifier.padding(start = 16.dp, top = 4.dp), style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            repeat(ACCENTS.size) { i ->
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape).background(accentPreview(i, dark))
                                        .then(if (p.accent == i) Modifier.border(3.dp, cs.onSurface, CircleShape) else Modifier)
                                        .clickable { vm.setPref(K.ACCENT, i) },
                                    Alignment.Center,
                                ) { if (p.accent == i) Icon(Icons.Rounded.Check, null, tint = Color.White) }
                            }
                        }
                    }
                    if (p.style < 2) SwitchRow(s.amoled, null, p.amoled) { vm.setPref(K.AMOLED, it) }
                }
            }
            item {
                Section(s.season) {
                    FlowRow(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to s.seasonOff, 1 to s.seasonAuto, 2 to s.spring, 3 to s.summer, 4 to s.autumn, 5 to s.winter).forEach { (v, label) ->
                            FilterChip(p.season == v, { vm.setPref(K.SEASON, v) }, { Text(label) })
                        }
                    }
                    if (seasonOn) Text(s.seasonOverrides, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    SwitchRow(s.seasonFx, s.seasonFxSub, p.seasonFx, enabled = seasonOn) { vm.setPref(K.SEASON_FX, it) }
                }
            }
            item { Section(if (s.vi) "Phông chữ" else "Typography") { SwitchRow(s.systemFont, s.systemFontSub, p.systemFont) { vm.setPref(K.SYSTEM_FONT, it) } } }
            item {
                Section(s.behavior) {
                    SwitchRow(s.hideNav, s.hideNavSub, p.hideNav) { vm.setPref(K.HIDE_NAV, it) }
                    SwitchRow(s.notifications, s.notifSub, p.notif) { vm.setPref(K.NOTIF, it) }
                }
            }
            item { Section(s.language) { Segmented(listOf("system" to s.system, "vi" to "Tiếng Việt", "en" to "English"), p.lang) { vm.setPref(K.LANG, it) } } }
            item {
                Section(s.storage) {
                    ListItem(
                        headlineContent = { Text(s.clearCache) }, supportingContent = { Text(s.clearCacheSub) },
                        leadingContent = { Icon(Icons.Rounded.CleaningServices, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable {
                            val loader = SingletonImageLoader.get(ctx)
                            loader.memoryCache?.clear(); loader.diskCache?.clear()
                            vm.toast(s.cacheCleared)
                        },
                    )
                }
            }
            item {
                Section(s.about) {
                    InfoRow(s.author, "minhtrong67")
                    InfoRow(s.aiCredit, "Claude Sonnet 5.5")
                    InfoRow(s.version, BuildConfig.VERSION_NAME)
                    InfoRow(s.mode, if (me?.demo == true) "Demo" else "Firebase")
                }
            }
            item {
                FilledTonalButton(
                    { confirmSignOut = true }, Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = cs.errorContainer, contentColor = cs.onErrorContainer),
                ) { Icon(Icons.AutoMirrored.Rounded.Logout, null); Spacer(Modifier.width(8.dp)); Text(s.signOut) }
            }
        }
        FabStack { ScrollTopButton(showTop) { scope.launch { state.animateScrollToItem(0) } } }
    }

    if (confirmSignOut) ConfirmDialog(s.signOutTitle, s.signOutBody, s.signOut, { confirmSignOut = false; vm.signOut() }, { confirmSignOut = false }, destructive = true, icon = Icons.AutoMirrored.Rounded.Logout)
    if (editProfile) me?.let { u -> EditProfileDialog(u, vm) { editProfile = false } }
}

/** Sửa hồ sơ: tên hiển thị + ảnh đại diện (tải lên ImgBB, đã nén 512px). */
@Composable
private fun EditProfileDialog(u: UserProfile, vm: AppViewModel, onDismiss: () -> Unit) {
    val s = LocalS.current
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(u.name) }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) photo = it }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(s.editProfile) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(96.dp).clip(MaterialShapes.Cookie12Sided.toShape()).background(cs.primaryContainer)
                    .clickable(enabled = !busy) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Alignment.Center) {
                    val model: Any? = photo ?: u.photo
                    if (model != null) AsyncImage(model, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Text(name.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = cs.onPrimaryContainer)
                }
                TextButton({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !busy) { Text(s.changePhoto) }
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(s.displayName) }, singleLine = true, enabled = !busy, isError = name.isBlank(),
                    supportingText = { if (name.isBlank()) Text(s.nameRequired) })
                if (busy) LoadingIndicator(Modifier.size(40.dp))
            }
        },
        confirmButton = { TextButton({ busy = true; vm.updateProfile(name, photo) { onDismiss() }.invokeOnCompletion { busy = false } }, enabled = !busy && name.isNotBlank()) { Text(s.save) } },
        dismissButton = { TextButton(onDismiss, enabled = !busy) { Text(s.cancel) } },
    )
}
