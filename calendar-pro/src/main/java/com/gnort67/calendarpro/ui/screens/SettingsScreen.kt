package com.gnort67.calendarpro.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.gnort67.calendarpro.R
import kotlinx.coroutines.launch
import com.gnort67.calendarpro.core.HolidayLogic
import com.gnort67.calendarpro.data.AppSettings
import com.gnort67.calendarpro.data.HolidayCatalog
import com.gnort67.calendarpro.notify.Reminders
import com.gnort67.calendarpro.ui.components.*
import com.gnort67.calendarpro.ui.shapes.ExpressiveShapes
import com.gnort67.calendarpro.ui.theme.*

@Composable
fun SettingsScreen(
    s: AppSettings, lang: String, catalog: HolidayCatalog,
    onChange: ((AppSettings) -> AppSettings) -> Unit, onReset: () -> Unit,
    bottomInset: Dp, onMessage: (String) -> Unit, onTestNotify: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val landscape = isLandscape()
    var confirmReset by remember { mutableStateOf(false) }
    val resetDone = stringResource(R.string.settings_reset_done)

    // Thứ tự: giao diện (chế độ → màu → cỡ chữ → tuỳ chọn) → ngôn ngữ → thông báo → đặt lại → giới thiệu.
    val appearance: @Composable ColumnScope.() -> Unit = {
        ModeCard(s, onChange)
        ColorAccordion(s, lang, onChange, onMessage)
        SizeCard(s, onChange)
        TogglesCard(s, onChange)
    }
    val general: @Composable ColumnScope.() -> Unit = {
        LanguageCard(s, onChange)
        NotifCard(s, lang, catalog, onChange, onMessage, onTestNotify)
    }
    val footer: @Composable ColumnScope.() -> Unit = {
        FilledTonalButton(
            onClick = { confirmReset = true }, Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer)
        ) {
            AppIcon("restart_alt", size = 22.dp); Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.settings_reset_btn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        AboutCard()
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (landscape) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = bottomInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) { appearance() }
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = bottomInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) { general(); footer() }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = bottomInset + 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) { appearance(); general(); footer() }
        }
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
        text = { FrostedDialogWindow(); Text(stringResource(R.string.settings_reset_confirm_msg)) },
        confirmButton = { TextButton(onClick = { confirmReset = false; onReset(); onMessage(resetDone) }) { Text(stringResource(R.string.common_confirm)) } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.common_cancel)) } }
    )
}

// ---------------------------------------------------------------- Thành phần chung

@Composable
private fun SectionCard(title: Int, subtitle: Int, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

/** Thẻ đóng/mở (accordion): hàng tiêu đề + tóm tắt giá trị hiện tại; nội dung trượt ra khi mở. */
@Composable
private fun Accordion(
    title: Int, summary: String, expanded: Boolean, onToggle: () -> Unit,
    leading: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit
) {
    val rot by animateFloatAsState(if (expanded) 180f else 0f, spring(dampingRatio = 0.75f), label = "chevron")
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            Row(
                Modifier.fillMaxWidth().pressable(RoundedCornerShape(32.dp), onClick = onToggle).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leading()
                Column(Modifier.weight(1f)) {
                    Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                    AppIcon("expand_more", Modifier.rotate(rot), size = 22.dp)
                }
            }
            AnimatedVisibility(
                expanded, enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        GlassSwitch(checked, onToggle)
    }
}

// ---------------------------------------------------------------- Giao diện, ngôn ngữ, font, cỡ chữ

@Composable
private fun ModeCard(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    SectionCard(R.string.settings_theme_mode_title, R.string.settings_theme_mode_subtitle) {
        SegmentedControl(
            listOf(
                SegOption(stringResource(R.string.settings_light), "light_mode"),
                SegOption(stringResource(R.string.settings_dark), "dark_mode"),
                SegOption(stringResource(R.string.settings_system), "devices")
            ),
            when (s.themeMode) { "light" -> 0; "dark" -> 1; else -> 2 },
            { i -> onChange { it.copy(themeMode = listOf("light", "dark", "system")[i]) } },
            container = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun LanguageCard(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    val ids = listOf("vi", "en", "system")
    SectionCard(R.string.settings_language_title, R.string.settings_language_subtitle) {
        SegmentedControl(
            listOf(SegOption("Tiếng Việt"), SegOption("English"), SegOption(stringResource(R.string.settings_system))),
            ids.indexOf(s.language).coerceAtLeast(0),
            { i -> onChange { it.copy(language = ids[i]) } },
            container = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun TogglesCard(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ToggleRow(
                stringResource(R.string.settings_font_system_title), stringResource(R.string.settings_font_system_sub),
                s.useSystemFont
            ) { on -> onChange { it.copy(useSystemFont = on) } }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            if (DYNAMIC_COLOR_SUPPORTED) { // blur chỉ có từ Android 12
                ToggleRow(
                    stringResource(R.string.settings_glass_title), stringResource(R.string.settings_glass_sub),
                    s.frostedGlass
                ) { on -> onChange { it.copy(frostedGlass = on) } }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
            ToggleRow(
                stringResource(R.string.settings_hide_bar_title), stringResource(R.string.settings_hide_bar_sub),
                s.hideBarOnScroll
            ) { on -> onChange { it.copy(hideBarOnScroll = on) } }
        }
    }
}

@Composable
private fun SizeCard(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ids = listOf("nho", "vua", "lon")
    SectionCard(R.string.settings_font_size_title, R.string.settings_font_size_subtitle) {
        SegmentedControl(
            listOf(
                SegOption(stringResource(R.string.settings_size_small)), SegOption(stringResource(R.string.settings_size_medium)),
                SegOption(stringResource(R.string.settings_size_large))
            ),
            ids.indexOf(s.fontSize).coerceAtLeast(0), { i -> onChange { it.copy(fontSize = ids[i]) } },
            container = cs.surfaceContainerHighest.copy(alpha = 0.6f)
        )
        Text(
            "${stringResource(R.string.settings_font_size_preview)} ${stringResource(R.string.settings_font_size_preview_note)}",
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cs.surfaceContainerHighest).padding(16.dp),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

// ---------------------------------------------------------------- Màu chủ đề (accordion)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorAccordion(s: AppSettings, lang: String, onChange: ((AppSettings) -> AppSettings) -> Unit, onMessage: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val vi = lang == "vi"
    val dark = LocalIsDark.current
    var open by rememberSaveable { mutableStateOf(false) }
    val dynamicOn = s.dynamicColor && DYNAMIC_COLOR_SUPPORTED
    val daily = dailyPalette()
    val current = if (s.dailyRotation) daily else paletteOf(s.colorId)
    val selectedId = when { dynamicOn -> ""; else -> current.id }
    val changedTpl = stringResource(R.string.settings_color_changed, "%s")
    val dot = Color((if (dark) current.dark else current.light)[PALETTE_ROLES.indexOf("primary")].toInt())
    val summary = if (dynamicOn) stringResource(R.string.settings_material_you_title) else if (vi) current.labelVi else current.label

    Accordion(
        R.string.settings_color_title, summary, open, { open = !open },
        leading = {
            Box(
                Modifier.padding(end = 14.dp).size(44.dp).clip(if (dynamicOn) ExpressiveShapes.Cookie else CircleShape)
                    .background(if (dynamicOn) cs.primary else dot)
            )
        }
    ) {
        if (DYNAMIC_COLOR_SUPPORTED) {
            ToggleRow(
                stringResource(R.string.settings_material_you_title), stringResource(R.string.settings_material_you_subtitle),
                s.dynamicColor
            ) { on -> onChange { it.copy(dynamicColor = on, dailyRotation = if (on) false else it.dailyRotation) } }
        }
        FlowRow(
            Modifier.fillMaxWidth().alpha(if (dynamicOn) 0.4f else 1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PALETTES.forEach { p ->
                val sel = p.id == selectedId
                val arr = if (dark) p.dark else p.light
                val fill = Color(arr[PALETTE_ROLES.indexOf("primary")].toInt())
                val onFill = Color(arr[PALETTE_ROLES.indexOf("on-primary")].toInt())
                val scale by animateFloatAsState(if (sel) 1.1f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "sw")
                val shape = if (sel) ExpressiveShapes.Cookie else CircleShape
                Column(Modifier.width(68.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(52.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(shape).background(fill)
                            .pressable(shape) { onChange { it.copy(colorId = p.id, dynamicColor = false, dailyRotation = false) } },
                        contentAlignment = Alignment.Center
                    ) { if (sel) AppIcon("check", tint = onFill, size = 24.dp) }
                    Text(
                        if (vi) p.labelVi else p.label, Modifier.padding(top = 4.dp), maxLines = 1,
                        style = MaterialTheme.typography.labelSmall, color = if (sel) cs.onSurface else cs.onSurfaceVariant,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        ToggleRow(
            stringResource(R.string.settings_daily_rotation_title),
            if (s.dailyRotation) stringResource(R.string.settings_daily_rotation_on, if (vi) daily.labelVi else daily.label)
            else stringResource(R.string.settings_daily_rotation_off),
            s.dailyRotation
        ) { on -> onChange { it.copy(dailyRotation = on, dynamicColor = if (on) false else it.dynamicColor) } }
        FilledTonalButton(
            onClick = {
                val p = PALETTES.filter { it.id != selectedId }.random()
                onChange { it.copy(colorId = p.id, dynamicColor = false, dailyRotation = false) }
                onMessage(changedTpl.replace("%s", if (vi) p.labelVi else p.label))
            },
            Modifier.fillMaxWidth().height(52.dp)
        ) { AppIcon("shuffle", size = 20.dp); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.settings_random_color_now)) }
    }
}

// ---------------------------------------------------------------- Thông báo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotifCard(
    s: AppSettings, lang: String, catalog: HolidayCatalog,
    onChange: ((AppSettings) -> AppSettings) -> Unit, onMessage: (String) -> Unit, onTest: () -> Unit
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var timeDialog by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    val denied = stringResource(R.string.settings_notif_denied)
    val timeText = "%02d:%02d".format(s.notifyHour, s.notifyMinute)

    fun openSystemSettings() {
        ctx.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) onChange { it.copy(notifyEnabled = true) } else onMessage(denied)
    }
    fun enable() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        when {
            needsPermission -> launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            !Reminders.canNotify(ctx) -> { onMessage(denied); openSystemSettings() }
            else -> onChange { it.copy(notifyEnabled = true) }
        }
    }
    val blocked = s.notifyEnabled && !Reminders.canNotify(ctx)

    SectionCard(R.string.settings_notif_title, R.string.settings_notif_subtitle) {
        ToggleRow(
            stringResource(R.string.settings_notif_enable),
            if (s.notifyEnabled) stringResource(R.string.settings_notif_on_at, timeText) else stringResource(R.string.settings_notif_off),
            s.notifyEnabled
        ) { on -> if (on) enable() else onChange { it.copy(notifyEnabled = false) } }

        AnimatedVisibility(
            s.notifyEnabled, enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    Modifier.fillMaxWidth().pressable(RoundedCornerShape(22.dp)) { timeDialog = true }
                        .background(cs.surfaceContainerHighest).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon("schedule", tint = cs.onSurfaceVariant)
                    Text(stringResource(R.string.settings_notif_time), Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(timeText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = cs.primary)
                }
                ToggleRow(stringResource(R.string.settings_notif_daily), stringResource(R.string.settings_notif_daily_sub), s.notifyDaily) { on -> onChange { it.copy(notifyDaily = on) } }
                ToggleRow(stringResource(R.string.settings_notif_chay), stringResource(R.string.settings_notif_chay_sub), s.notifyChay) { on -> onChange { it.copy(notifyChay = on) } }
                ToggleRow(stringResource(R.string.settings_notif_mine), stringResource(R.string.settings_notif_mine_sub), s.notifyMine) { on -> onChange { it.copy(notifyMine = on) } }
                Row(
                    Modifier.fillMaxWidth().pressable(RoundedCornerShape(22.dp)) { picker = true }
                        .background(cs.surfaceContainerHighest).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_notif_holidays), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (s.notifyHolidays.isEmpty()) stringResource(R.string.settings_notif_holidays_none)
                            else stringResource(R.string.settings_notif_holidays_count, s.notifyHolidays.size),
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
                        )
                    }
                    AppIcon("chevron_right", tint = cs.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onTest, Modifier.fillMaxWidth().height(52.dp)) {
                    AppIcon("notifications", size = 20.dp); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.settings_notif_test))
                }
                if (blocked) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(denied, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = cs.error)
                        TextButton(onClick = { openSystemSettings() }) { Text(stringResource(R.string.settings_notif_open)) }
                    }
                }
            }
        }
    }

    if (timeDialog) {
        val state = rememberTimePickerState(s.notifyHour, s.notifyMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { timeDialog = false },
            title = { Text(stringResource(R.string.settings_notif_time)) },
            text = {
                FrostedDialogWindow()
                Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                    TimePicker(state, layoutType = if (isLandscape()) TimePickerLayoutType.Horizontal else TimePickerLayoutType.Vertical)
                }
            },
            confirmButton = {
                TextButton(onClick = { onChange { it.copy(notifyHour = state.hour, notifyMinute = state.minute) }; timeDialog = false }) { Text(stringResource(R.string.common_confirm)) }
            },
            dismissButton = { TextButton(onClick = { timeDialog = false }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
    if (picker) HolidayPickerSheet(catalog, lang, s.notifyHolidays, { ids -> onChange { it.copy(notifyHolidays = ids) } }) { picker = false }
}

/** Chọn các ngày lễ có sẵn trong app để được nhắc; nhóm theo loại, chọn/bỏ chọn nhanh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HolidayPickerSheet(catalog: HolidayCatalog, lang: String, selected: Set<String>, onSelected: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val groups = remember(catalog) {
        HolidayLogic.CATEGORIES.filter { it != "ca-nhan" }.map { c -> c to catalog.holidays.filter { it.category == c } }.filter { it.second.isNotEmpty() }
    }
    val all = remember(catalog) { catalog.holidays.map { it.id }.toSet() }
    val lunarWord = stringResource(R.string.notif_lunar_suffix)
    val pinned = rememberPinnedSheet()
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { pinned.close(onDismiss) } }
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = pinned.state,
        containerColor = cs.surfaceContainerLow, shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        contentWindowInsets = { sheetInsets }
    ) {
        FrostedDialogWindow()
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.settings_notif_pick_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onSelected(all) }) { Text(stringResource(R.string.settings_notif_select_all)) }
                OutlinedButton(onClick = { onSelected(emptySet()) }) { Text(stringResource(R.string.settings_notif_clear)) }
            }
            LazyColumn(Modifier.weight(1f, fill = false)) {
                groups.forEach { (cat, list) ->
                    item(key = "h-$cat") {
                        Text(categoryLabel(cat), Modifier.padding(top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.primary)
                    }
                    items(list, key = { it.id }) { h ->
                        val on = h.id in selected
                        val date = when (h.type) {
                            "solar" -> "${h.day}/${h.month}"
                            "lunar" -> "${h.day}/${h.month} $lunarWord"
                            else -> ""
                        }
                        Row(
                            Modifier.fillMaxWidth().pressable(RoundedCornerShape(16.dp)) { onSelected(if (on) selected - h.id else selected + h.id) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = on, onCheckedChange = null)
                            Text(catalog.name(h, lang), Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.bodyLarge)
                            if (date.isNotEmpty()) Text(date, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            Button(onClick = close, Modifier.fillMaxWidth().padding(vertical = 16.dp).height(52.dp), shape = CircleShape) {
                Text(stringResource(R.string.common_confirm))
            }
        }
    }
}

// ---------------------------------------------------------------- Giới thiệu

@Composable
private fun AboutCard() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = cs.primaryContainer, contentColor = cs.onPrimaryContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_app_logo), null, Modifier.size(60.dp))
                Column(Modifier.padding(start = 14.dp)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(stringResource(R.string.about_intro), style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider(color = cs.onPrimaryContainer.copy(alpha = 0.2f))
            AboutLine(stringResource(R.string.about_author), "minhtrong67", link = true) {
                try {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/minhtrong67")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: ActivityNotFoundException) { /* không có trình duyệt */ }
            }
            AboutLine(stringResource(R.string.about_ai), "Claude Sonnet 5.5")
        }
    }
}

@Composable
private fun AboutLine(label: String, value: String, link: Boolean = false, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.pressable(RoundedCornerShape(12.dp), onClick = onClick) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (link) MaterialTheme.colorScheme.primary else Color.Unspecified)
    }
}
