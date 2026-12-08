package com.minhtrong67.wallie

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
        Panel(Modifier.fillMaxWidth(), RoundedCornerShape(28.dp)) {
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

/** Bản xem trước thu nhỏ của từng kiểu giao diện, vẽ bằng chính bảng màu của kiểu đó. */
@Composable
private fun StylePreview(kind: Int, sc: ColorScheme, dark: Boolean, modifier: Modifier) {
    val white = Color.White
    Box(modifier) {
        when (kind) {
            0 -> {   // Material You: các khối tonal theo màu hệ thống
                Box(Modifier.fillMaxSize().background(sc.background))
                Box(Modifier.align(Alignment.TopStart).padding(8.dp).width(54.dp).height(20.dp).clip(CircleShape).background(sc.primary))
                Box(Modifier.align(Alignment.CenterStart).padding(start = 8.dp, top = 8.dp).fillMaxWidth(.62f).height(32.dp).clip(RoundedCornerShape(10.dp)).background(sc.primaryContainer))
                Box(Modifier.align(Alignment.BottomStart).padding(8.dp).fillMaxWidth(.4f).height(14.dp).clip(CircleShape).background(sc.secondaryContainer))
                Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).size(26.dp).clip(RoundedCornerShape(9.dp)).background(sc.tertiaryContainer))
            }
            1 -> {   // Expressive: hình khối cookie / burst đậm màu
                Box(Modifier.fillMaxSize().background(sc.primaryContainer))
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(62.dp).clip(ScallopShape(8, .22f)).background(sc.primary))
                Box(Modifier.align(Alignment.TopStart).padding(8.dp).size(30.dp).clip(ScallopShape(9, .08f)).background(sc.tertiary))
                Box(Modifier.align(Alignment.BottomStart).padding(8.dp).width(70.dp).height(20.dp).clip(CircleShape).background(sc.secondary))
            }
            else -> {   // kính: nền màu trôi + tấm kính trong suốt có viền sáng
                val liquid = kind == 2
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(if (dark) Color(0xFF0B0B14) else Color(0xFFF1EEFA))
                    val k = if (liquid) 1f else .6f
                    fun blob(c: Color, x: Float, y: Float, r: Float) = drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .85f * k), Color.Transparent), Offset(size.width * x, size.height * y), r), r, Offset(size.width * x, size.height * y))
                    blob(sc.primary, .15f, .2f, size.maxDimension * .6f); blob(sc.tertiary, .9f, .8f, size.maxDimension * .55f); blob(sc.secondary, .7f, .1f, size.maxDimension * .4f)
                }
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier.align(Alignment.Center).fillMaxWidth(.78f).height(46.dp).clip(shape)
                        .background(Brush.linearGradient(listOf(white.copy(alpha = if (liquid) (if (dark) .26f else .55f) else (if (dark) .16f else .66f)), white.copy(alpha = if (liquid) .08f else (if (dark) .08f else .40f)))))
                        .border(if (liquid) 1.3.dp else 1.dp, Brush.linearGradient(listOf(white.copy(alpha = if (dark) .6f else .95f), white.copy(alpha = .05f), white.copy(alpha = .4f))), shape)
                ) {
                    Box(Modifier.align(Alignment.CenterStart).padding(start = 10.dp).width(44.dp).height(8.dp).clip(CircleShape).background(white.copy(alpha = .75f)))
                }
                if (liquid) {
                    Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp).clip(CircleShape).background(white.copy(alpha = .22f)).border(1.dp, white.copy(alpha = .7f), CircleShape))
                    Box(Modifier.align(Alignment.BottomStart).padding(10.dp).size(14.dp).clip(CircleShape).background(white.copy(alpha = .22f)).border(1.dp, white.copy(alpha = .7f), CircleShape))
                }
            }
        }
    }
}

/** Ô chọn kiểu giao diện: chiều cao cố định → 4 ô luôn đều nhau; có xem trước. */
@Composable
private fun StyleCard(kind: Int, title: String, hint: String, selected: Boolean, dark: Boolean, accent: Int, modifier: Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val preview = remember(kind, dark, accent) {
        if (kind == 0 && Build.VERSION.SDK_INT >= 31) (if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)) else accentScheme(accent, dark)
    }
    val bg by animateColorAsState(if (selected) cs.primaryContainer else cs.surfaceContainerHighest, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "styleBg")
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val press by rememberPressScale(src)
    Surface(
        onClick = onClick, interactionSource = src, modifier = modifier.height(172.dp).graphicsLayerScale(press), shape = RoundedCornerShape(22.dp), color = bg,
        border = if (selected) BorderStroke(2.dp, cs.primary) else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = .5f)),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StylePreview(kind, preview, dark, Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(14.dp)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (selected) Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp), tint = cs.primary)
            }
            Text(hint, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, minLines = 2, maxLines = 2)
        }
    }
}
private fun Modifier.graphicsLayerScale(v: Float) = this.then(Modifier.graphicsLayer { scaleX = v; scaleY = v })

/** Ô chọn mùa: nền chuyển sắc theo màu mùa + hạt rơi tĩnh + biểu tượng → nhìn là biết mùa nào. */
@Composable
private fun SeasonTile(season: Int, label: String, selected: Boolean, dark: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val sc = remember(season, dark) { if (season in 2..5) seasonScheme(season, dark) else null }
    val icon = when (season) { 2 -> Icons.Rounded.LocalFlorist; 3 -> Icons.Rounded.WbSunny; 4 -> Icons.Rounded.Eco; 5 -> Icons.Rounded.AcUnit; 1 -> Icons.Rounded.Schedule; else -> Icons.Rounded.Block }
    val fg = sc?.onPrimaryContainer ?: cs.onSurfaceVariant
    Surface(
        onClick = onClick, modifier = modifier.height(96.dp), shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerHighest,
        border = if (selected) BorderStroke(2.dp, cs.primary) else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = .5f)),
    ) {
        Box(Modifier.fillMaxSize().then(if (sc != null) Modifier.background(Brush.linearGradient(listOf(sc.primaryContainer, sc.tertiaryContainer))) else Modifier)) {
            if (sc != null) Canvas(Modifier.fillMaxSize()) {
                val dots = listOf(.18f to .22f, .42f to .5f, .7f to .18f, .86f to .62f, .3f to .8f, .6f to .74f)
                dots.forEachIndexed { i, (x, y) ->
                    val c = Offset(size.width * x, size.height * y); val r = (3f + i % 3) * density
                    when (season) {
                        2 -> drawOval(Color(0xFFFF8FB8).copy(alpha = .85f), Offset(c.x - r, c.y - r * .6f), androidx.compose.ui.geometry.Size(r * 2f, r * 1.2f))
                        3 -> drawCircle(Color(0xFFFFB300).copy(alpha = .7f), r * .9f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2f * density))
                        4 -> drawOval(listOf(Color(0xFFE65100), Color(0xFFBF360C), Color(0xFFF9A825))[i % 3].copy(alpha = .85f), Offset(c.x - r, c.y - r * .55f), androidx.compose.ui.geometry.Size(r * 2.2f, r * 1.1f))
                        else -> drawCircle(Color.White.copy(alpha = .9f), r * .7f, c)
                    }
                }
            }
            Icon(icon, null, Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp), tint = fg)
            Text(label, Modifier.align(Alignment.BottomStart).padding(10.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = fg)
            if (selected) Icon(Icons.Rounded.CheckCircle, null, Modifier.align(Alignment.TopStart).padding(8.dp).size(20.dp), tint = if (sc != null) sc.primary else cs.primary)
        }
    }
}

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
    var confirmSeed by remember { mutableStateOf(false) }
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
                            StyleCard(0, s.styleYou, s.styleHintYou, p.style == 0, dark, p.accent, Modifier.weight(1f)) { vm.setPref(K.STYLE, 0) }
                            StyleCard(1, s.styleExpressive, s.styleHintExpressive, p.style == 1, dark, p.accent, Modifier.weight(1f)) { vm.setPref(K.STYLE, 1) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StyleCard(2, s.styleLiquid, s.styleHintLiquid, p.style == 2, dark, p.accent, Modifier.weight(1f)) { vm.setPref(K.STYLE, 2) }
                            StyleCard(3, s.styleFrosted, s.styleHintFrosted, p.style == 3, dark, p.accent, Modifier.weight(1f)) { vm.setPref(K.STYLE, 3) }
                        }
                    }
                    if (!seasonOn && (p.style != 0 || Build.VERSION.SDK_INT < 31)) {
                        Row(Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(s.accentName, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Text(ACCENT_NAMES[p.accent.coerceIn(0, ACCENT_NAMES.lastIndex)], style = MaterialTheme.typography.labelLarge, color = cs.primary)
                        }
                        FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            repeat(ACCENTS.size) { i ->
                                Box(
                                    Modifier.size(42.dp).clip(CircleShape).background(accentPreview(i, dark))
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
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(listOf(0 to s.seasonOff, 1 to s.seasonAuto, 2 to s.spring), listOf(3 to s.summer, 4 to s.autumn, 5 to s.winter)).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { (v, label) -> SeasonTile(v, label, p.season == v, dark, Modifier.weight(1f)) { vm.setPref(K.SEASON, v) } }
                            }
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
            if (me?.isAdmin == true && me?.demo != true) item {
                Section(s.manage) {
                    ListItem(
                        headlineContent = { Text(s.seedTitle) }, supportingContent = { Text(s.seedSub) },
                        leadingContent = { Icon(Icons.Rounded.CloudDownload, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { confirmSeed = true },
                    )
                }
            }
            item {
                Section(s.about) {
                    InfoRow(s.author, "minhtrong67")
                    InfoRow(s.aiCredit, "Claude Sonnet 5.5")
                    InfoRow(s.photosBy, "Unsplash")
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
    if (confirmSeed) ConfirmDialog(s.seedTitle, s.seedBody, s.save, { confirmSeed = false; vm.seedSample() }, { confirmSeed = false }, icon = Icons.Rounded.CloudDownload)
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
