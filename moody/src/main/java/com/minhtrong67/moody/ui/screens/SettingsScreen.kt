@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.minhtrong67.moody.ui.screens

import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.semantics.Role
import com.minhtrong67.moody.notify.ReminderKind
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.minhtrong67.moody.BuildConfig
import com.minhtrong67.moody.R
import com.minhtrong67.moody.data.ActivityDef
import com.minhtrong67.moody.data.AppUser
import com.minhtrong67.moody.data.Entry
import com.minhtrong67.moody.data.local.START_PAGES
import com.minhtrong67.moody.data.local.Settings
import com.minhtrong67.moody.notify.Notifications
import com.minhtrong67.moody.notify.ReminderScheduler
import com.minhtrong67.moody.transfer.DataTransfer
import com.minhtrong67.moody.transfer.DataTransfer.Dataset
import com.minhtrong67.moody.ui.LocalActivities
import com.minhtrong67.moody.ui.LocalActivityContext
import com.minhtrong67.moody.ui.LocalMoods
import com.minhtrong67.moody.ui.LocalToaster
import com.minhtrong67.moody.ui.MainViewModel
import com.minhtrong67.moody.ui.components.ActionButton
import com.minhtrong67.moody.ui.components.DropdownField
import com.minhtrong67.moody.ui.components.DynamicPreview
import com.minhtrong67.moody.ui.components.AccordionEnter
import com.minhtrong67.moody.ui.components.AccordionExit
import com.minhtrong67.moody.ui.components.FrostSupported
import com.minhtrong67.moody.ui.components.GroupTitle
import com.minhtrong67.moody.ui.components.LocalContentInsets
import com.minhtrong67.moody.ui.components.LogoutDialog
import com.minhtrong67.moody.ui.components.ValueMenu
import com.minhtrong67.moody.ui.components.MoodyCard
import com.minhtrong67.moody.ui.components.PalettePreview
import com.minhtrong67.moody.ui.components.ScrollToTopButton
import com.minhtrong67.moody.ui.components.SegmentedTabs
import com.minhtrong67.moody.ui.components.StaggerIn
import com.minhtrong67.moody.ui.components.TimePickerDialog
import com.minhtrong67.moody.ui.components.UserAvatar
import com.minhtrong67.moody.ui.theme.LocalIsDark
import com.minhtrong67.moody.ui.theme.Palettes
import com.minhtrong67.moody.util.todayISO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class ExportJob(val fileName: String, val bytes: ByteArray)

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    settings: Settings,
    user: AppUser?,
    entries: List<Entry>?,
    onOpenActivities: () -> Unit,
    onOpenMoods: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val activityCtx = LocalActivityContext.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    val moods = LocalMoods.current
    val activities = LocalActivities.current
    val cs = MaterialTheme.colorScheme
    val dark = LocalIsDark.current

    var colorsOpen by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var timeFor by remember { mutableStateOf<String?>(null) }   // "daily" | "weekly" | "monthly"
    var helpOpen by rememberSaveable { mutableStateOf(false) }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    val ins = LocalContentInsets.current
    val locale = com.minhtrong67.moody.ui.LocalLocale.current
    val weekdayOptions = remember(locale) {
        (1..7).map { it.toString() to java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.FULL, locale).replaceFirstChar { c -> c.titlecase(locale) } }
    }
    val monthDayOptions = remember(locale) { (1..28).map { it.toString() to ctx.getString(R.string.settings_dayOfMonth, it) } }
    // ---------------- reminders: permission state (refreshed whenever we come back from system settings) ----------------
    var notifOk by remember { mutableStateOf(Notifications.canPost(ctx)) }
    var exactOk by remember { mutableStateOf(ReminderScheduler.canScheduleExact(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notifOk = Notifications.canPost(ctx)
        exactOk = ReminderScheduler.canScheduleExact(ctx)
        vm.rescheduleReminders()
    }
    var afterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    val deniedMsg = stringResource(R.string.settings_notifDenied)
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifOk = Notifications.canPost(ctx)
        if (granted) afterPermission?.invoke() else toaster.show(deniedMsg)
        afterPermission = null
    }
    fun withNotifPermission(then: () -> Unit) {
        val needs = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs) { afterPermission = then; permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) } else then()
    }
    fun launchSystem(intent: Intent) { runCatching { activityCtx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    // ---------------- export (Storage Access Framework) ----------------
    var job by remember { mutableStateOf<ExportJob?>(null) }
    fun writeJob(uri: Uri?) {
        val j = job; job = null
        if (uri == null || j == null) return
        scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(j.bytes) } ?: error("no stream") }.isSuccess
            }
            busy = false
            toaster.show(if (ok) ctx.getString(R.string.settings_exported, j.fileName) else ctx.getString(R.string.settings_exportFailed))
        }
    }
    val saveJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { writeJob(it) }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { writeJob(it) }
    val saveZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { writeJob(it) }

    fun rowsFor(ds: Dataset) = when (ds) {
        Dataset.Entries -> DataTransfer.entriesToRows(entries ?: emptyList(), activities.associateBy { it.id })
        Dataset.Activities -> DataTransfer.activitiesToRows(activities)
        Dataset.Moods -> DataTransfer.moodsToRows(moods)
    }

    fun exportAll(format: String) {
        val all = Dataset.entries.associateWith { rowsFor(it) }
        if (format == "json") {
            val name = "moody-all-${todayISO()}.json"
            job = ExportJob(name, DataTransfer.buildAllJson(all)); saveJson.launch(name)
        } else {
            val name = "moody-all-${todayISO()}.zip"
            job = ExportJob(name, DataTransfer.buildAllZip(all)); saveZip.launch(name)
        }
    }

    // ---------------- import ----------------

    fun displayName(uri: Uri): String =
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: "import"

    fun handleImport(uri: Uri) {
        busy = true
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw DataTransfer.ImportException("read")
                    DataTransfer.parseImport(displayName(uri), bytes)
                }
            }
            val err = parsed.exceptionOrNull()
            if (err != null) {
                val code = (err as? DataTransfer.ImportException)?.code ?: "read"
                toaster.show(ctx.getString(when (code) {
                    "format" -> R.string.settings_importErr_format
                    "size" -> R.string.settings_importErr_size
                    "invalid" -> R.string.settings_importErr_invalid
                    else -> R.string.settings_importErr_read
                }))
                return@launch
            }
            val data = parsed.getOrThrow()
            var added = 0; var updated = 0; var skipped = 0
            try {
                // activities -> moods -> entries (entries reference activities, so they go last)
                var known: List<ActivityDef> = activities
                data[Dataset.Activities]?.let { raw ->
                    val n = DataTransfer.normalizeActivities(raw)
                    skipped += n.skipped
                    if (n.items.isNotEmpty()) {
                        val (a, u) = vm.importActivities(n.items)
                        added += a; updated += u
                        val base = known
                        known = base + n.items.filter { i -> i.id != null && base.none { it.id == i.id } }
                            .map { ActivityDef(it.id!!, it.emoji, it.label, true) }
                    }
                }
                data[Dataset.Moods]?.let { raw ->
                    val n = DataTransfer.normalizeMoods(raw)
                    skipped += n.skipped
                    if (n.items.isNotEmpty()) updated += vm.importMoods(n.items)
                }
                data[Dataset.Entries]?.let { raw ->
                    val n = DataTransfer.normalizeEntries(raw, moods, known)
                    skipped += n.skipped
                    if (n.items.isNotEmpty()) { val (a, u) = vm.importEntries(n.items); added += a; updated += u }
                }
            } catch (e: Exception) {
                toaster.show(ctx.getString(R.string.settings_importErr_write)); return@launch
            }
            toaster.show(
                if (added + updated == 0) ctx.getString(R.string.settings_importNothing)
                else ctx.getString(R.string.settings_importDone, added, updated, skipped)
            )
        }.invokeOnCompletion { busy = false }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) handleImport(uri) }
    fun pickImport() { picker.launch(arrayOf("*/*")) }

    fun sendTest(kind: ReminderKind) = withNotifPermission {
        toaster.show(ctx.getString(if (vm.sendTestNotification(settings.language, kind)) R.string.settings_testSent else R.string.settings_notifDenied))
    }

    // ---------------- UI ----------------
    timeFor?.let { which ->
        val cur = when (which) { "weekly" -> settings.weeklyTime; "monthly" -> settings.monthlyTime; else -> settings.dailyTime }
        val fallback = if (which == "daily") 20 else 9
        val (h, m) = cur.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: fallback) to (it.getOrNull(1)?.toIntOrNull() ?: 0) }
        TimePickerDialog(h, m, onConfirm = { hh, mm ->
            val v = "%02d:%02d".format(hh, mm)
            when (which) { "weekly" -> vm.setWeeklyTime(v); "monthly" -> vm.setMonthlyTime(v); else -> vm.setDailyTime(v) }
            timeFor = null
        }, onDismiss = { timeFor = null })
    }

    if (confirmLogout) LogoutDialog(onConfirm = { confirmLogout = false; vm.logout() }, onDismiss = { confirmLogout = false })

    val scroll = rememberScrollState()
    val showTop by remember { derivedStateOf { scroll.value > 500 } }
    val anyReminder = settings.dailyEnabled || settings.weeklyEnabled || settings.monthlyEnabled
    val needsAttention = anyReminder && (!notifOk || (Build.VERSION.SDK_INT >= 31 && !exactOk))
    val dynamicOk = Build.VERSION.SDK_INT >= 31

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(top = ins.calculateTopPadding(), bottom = ins.calculateBottomPadding()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))

            // ---------- Account ----------
            MoodyCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (user != null) UserAvatar(user, 48.dp) else Icon(Icons.Rounded.AccountCircle, null, Modifier.size(48.dp), tint = cs.primary)
                    Column(Modifier.weight(1f)) {
                        if (user != null) {
                            Text(user.displayName ?: "", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(user.email ?: "", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else {
                            Text(stringResource(R.string.settings_account), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.settings_guestMode), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { confirmLogout = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, Modifier.size(18.dp), tint = cs.error)
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.common_logout), color = cs.error)
                    }
                }
                if (user == null && vm.firebaseReady) {
                    Spacer(Modifier.height(12.dp))
                    ActionButton(stringResource(R.string.settings_signIn), Icons.Rounded.AccountCircle, { vm.signInWithGoogle(activityCtx) }, modifier = Modifier.fillMaxWidth())
                }
            }

            // ---------- Appearance ----------
            Section(stringResource(R.string.settings_appearance)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SegmentedTabs(
                        listOf("light" to stringResource(R.string.theme_lightShort), "dark" to stringResource(R.string.theme_darkShort), "system" to stringResource(R.string.theme_systemShort)),
                        settings.themeMode, { vm.setThemeMode(it) },
                        icons = mapOf("light" to Icons.Rounded.LightMode, "dark" to Icons.Rounded.DarkMode, "system" to Icons.Rounded.DesktopWindows),
                    )
                }
                Divider()
                val dyn = dynamicOk && settings.dynamicColor
                if (dynamicOk) {
                    SwitchItem(
                        title = stringResource(R.string.settings_themeDynamic),
                        subtitle = stringResource(R.string.settings_themeDynamicHint),
                        checked = settings.dynamicColor,
                        leading = { Icon(Icons.Rounded.AutoAwesome, null, tint = cs.primary) },
                    ) { vm.setDynamicColor(it) }
                    Divider()
                }
                SettingItem(
                    title = stringResource(R.string.settings_themeColor),
                    subtitle = if (dyn) null else colorName(ctx, settings.themeColor),
                    leading = {
                        if (dyn) DynamicPreview(dark, 32.dp) else PalettePreview(Palettes.byId(settings.themeColor), dark, 32.dp)
                    },
                    onClick = if (dyn) null else ({ colorsOpen = !colorsOpen }),
                    trailing = {
                        val rot by animateFloatAsState(if (colorsOpen && !dyn) 180f else 0f, label = "chev")
                        Icon(Icons.Rounded.ExpandMore, null, Modifier.rotate(rot), tint = if (dyn) cs.outlineVariant else cs.onSurfaceVariant)
                    },
                )
                AnimatedVisibility(colorsOpen && !dyn, enter = AccordionEnter, exit = AccordionExit) {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Palettes.all.forEach { p ->
                                Swatch(selected = p.id == settings.themeColor, onClick = { vm.setThemeColor(p.id) }) { PalettePreview(p, dark, 40.dp) }
                            }
                        }
                    }
                }
                Divider()
                SwitchItem(
                    title = stringResource(R.string.settings_systemFont),
                    subtitle = stringResource(R.string.settings_systemFontHint),
                    checked = settings.systemFont,
                    leading = { Icon(Icons.Rounded.TextFields, null, tint = cs.primary) },
                ) { vm.setSystemFont(it) }
                Divider()
                if (FrostSupported) {
                    SwitchItem(
                        title = stringResource(R.string.settings_frost),
                        subtitle = stringResource(R.string.settings_frostHint),
                        checked = settings.frost,
                        leading = { Icon(Icons.Rounded.BlurOn, null, tint = cs.primary) },
                    ) { vm.setFrost(it) }
                    Divider()
                }
                SettingItem(
                    title = stringResource(R.string.settings_language),
                    leading = { Icon(Icons.Rounded.Language, null, tint = cs.primary) },
                    trailing = {
                        ValueMenu(
                            listOf("auto" to stringResource(R.string.settings_langAuto), "vi" to "Tiếng Việt", "en" to "English"),
                            settings.language, { vm.setLanguage(it) },
                        )
                    },
                )
            }

            // ---------- General ----------
            Section(stringResource(R.string.settings_general)) {
                SettingItem(
                    title = stringResource(R.string.settings_startPage),
                    subtitle = stringResource(R.string.settings_startPageText),
                    leading = { Icon(Icons.Rounded.Home, null, tint = cs.primary) },
                    trailing = { ValueMenu(START_PAGES.map { it to stringResource(startPageLabel(it)) }, settings.startPage, { vm.setStartPage(it) }) },
                )
                Divider()
                SettingItem(title = stringResource(R.string.nav_activities), leading = { Icon(Icons.Rounded.Checklist, null, tint = cs.primary) }, onClick = onOpenActivities,
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = cs.onSurfaceVariant) })
                Divider()
                SettingItem(title = stringResource(R.string.nav_moods), leading = { Icon(Icons.Rounded.EmojiEmotions, null, tint = cs.primary) }, onClick = onOpenMoods,
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = cs.onSurfaceVariant) })
                Divider()
                SwitchItem(
                    title = stringResource(R.string.settings_hideDock),
                    subtitle = stringResource(R.string.settings_hideDockHint),
                    checked = settings.hideDockOnScroll,
                    leading = { Icon(Icons.Rounded.SwipeVertical, null, tint = cs.primary) },
                ) { vm.setHideDockOnScroll(it) }
            }

            // ---------- Reminders ----------
            Accordion(
                title = stringResource(R.string.settings_reminders),
                icon = Icons.Rounded.Notifications,
                open = settings.remindersOpen,
                onToggle = { vm.setRemindersOpen(!settings.remindersOpen) },
                warning = if (needsAttention) stringResource(if (!notifOk) R.string.settings_notifBlocked else R.string.settings_exactAlarmHint) else null,
            ) {
                SwitchItem(stringResource(R.string.settings_remindDaily), settings.dailyEnabled, subtitle = stringResource(R.string.settings_remindDailyHint)) { on ->
                    if (on) withNotifPermission { vm.setDailyEnabled(true) } else vm.setDailyEnabled(false)
                }
                ReminderOptions(settings.dailyEnabled, settings.dailyTime, onTime = { timeFor = "daily" }, onTest = { sendTest(ReminderKind.Daily) })
                Divider()
                SwitchItem(stringResource(R.string.settings_remindWeekly), settings.weeklyEnabled) { on ->
                    if (on) withNotifPermission { vm.setWeeklyEnabled(true) } else vm.setWeeklyEnabled(false)
                }
                ReminderOptions(settings.weeklyEnabled, settings.weeklyTime, onTime = { timeFor = "weekly" }, onTest = { sendTest(ReminderKind.Weekly) }) {
                    ValueMenu(weekdayOptions, settings.weeklyDay.toString(), { vm.setWeeklyDay(it.toInt()) })
                }
                Divider()
                SwitchItem(stringResource(R.string.settings_remindMonthly), settings.monthlyEnabled) { on ->
                    if (on) withNotifPermission { vm.setMonthlyEnabled(true) } else vm.setMonthlyEnabled(false)
                }
                ReminderOptions(settings.monthlyEnabled, settings.monthlyTime, onTime = { timeFor = "monthly" }, onTest = { sendTest(ReminderKind.Monthly) }) {
                    ValueMenu(monthDayOptions, settings.monthlyDay.toString(), { vm.setMonthlyDay(it.toInt()) })
                }
                Divider()
                SettingItem(
                    title = stringResource(R.string.settings_troubleshoot),
                    subtitle = if (needsAttention) stringResource(if (!notifOk) R.string.settings_notifBlocked else R.string.settings_exactAlarmHint) else null,
                    subtitleColor = if (needsAttention) cs.error else null,
                    leading = { Icon(Icons.Rounded.Notifications, null, tint = if (needsAttention) cs.error else cs.primary) },
                    onClick = { helpOpen = !helpOpen },
                    trailing = {
                        val rot by animateFloatAsState(if (helpOpen || needsAttention) 180f else 0f, label = "chevHelp")
                        Icon(Icons.Rounded.ExpandMore, null, Modifier.rotate(rot), tint = cs.onSurfaceVariant)
                    },
                )
                AnimatedVisibility(helpOpen || needsAttention, enter = AccordionEnter, exit = AccordionExit) {
                    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!notifOk) {
                            ActionButton(
                                stringResource(R.string.settings_notifOpenSettings), Icons.Rounded.Notifications,
                                { launchSystem(Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName)) },
                                tonal = true, modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (Build.VERSION.SDK_INT >= 31) {
                            if (exactOk) {
                                Text(stringResource(R.string.settings_exactAlarmOk), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            } else {
                                Text(stringResource(R.string.settings_exactAlarmHint), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                ActionButton(
                                    stringResource(R.string.settings_exactAlarm), Icons.Rounded.Check,
                                    { launchSystem(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) },
                                    tonal = true, modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Text(stringResource(R.string.settings_batteryHint), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        ActionButton(
                            stringResource(R.string.settings_batteryBtn), Icons.Rounded.Notifications,
                            { launchSystem(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
                            tonal = true, modifier = Modifier.fillMaxWidth(),
                        )
                        ActionButton(
                            stringResource(R.string.settings_remindTestAlarm), Icons.Rounded.Notifications,
                            { withNotifPermission { vm.scheduleTestAlarm(); toaster.show(ctx.getString(R.string.settings_testScheduled)) } },
                            tonal = true, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // ---------- Data ----------
            Accordion(
                title = stringResource(R.string.settings_data),
                icon = Icons.Rounded.Storage,
                open = settings.dataOpen,
                onToggle = { vm.setDataOpen(!settings.dataOpen) },
            ) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.settings_dataSummary, entries?.size ?: 0, activities.size, moods.size),
                        style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val start = RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                        val end = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 26.dp, bottomEnd = 26.dp)
                        listOf(Triple("json", R.string.settings_exportJson, start), Triple("csv", R.string.settings_exportCsv, end)).forEach { (format, label, shape) ->
                            FilledTonalButton(onClick = { exportAll(format) }, enabled = !busy, shape = shape, modifier = Modifier.weight(1f).height(52.dp)) {
                                Icon(Icons.Rounded.FileUpload, null, Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    OutlinedButton(onClick = { pickImport() }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Icon(Icons.Rounded.FileDownload, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.settings_importData))
                    }
                    Text(stringResource(R.string.settings_importHint), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    AnimatedVisibility(busy) { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth()) }
                }
            }

            // ---------- About ----------
            Section(stringResource(R.string.settings_about)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Image(painterResource(R.mipmap.ic_logo), null, Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                            Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        }
                    }
                    Text(stringResource(R.string.settings_aboutText), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
                Divider()
                AboutRow(Icons.Rounded.Person, stringResource(R.string.settings_author), "minhtrong67")
                Divider()
                AboutRow(Icons.Rounded.AutoAwesome, stringResource(R.string.settings_aiSupport), "Claude Sonnet 5.5")
            }
            Spacer(Modifier.height(24.dp))
        }
        ScrollToTopButton(showTop, { scope.launch { scroll.animateScrollTo(0) } }, Modifier.align(Alignment.BottomEnd).padding(bottom = ins.calculateBottomPadding()).padding(16.dp))
    }
}

/** Titled group: one card whose rows are separated by hairlines (consistent M3 list style). */
@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        GroupTitle(title)
        MoodyCard(Modifier.fillMaxWidth(), contentPadding = 0.dp, content = content)
    }
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

@Composable
private fun SettingItem(
    title: String,
    subtitle: String? = null,
    subtitleColor: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (leading != null) Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { leading() }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subtitleColor ?: MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun SwitchItem(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onSubtitleClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    onChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (leading != null) Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { leading() }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                if (onSubtitleClick != null) {
                    Text(
                        subtitle, style = MaterialTheme.typography.labelLarge, color = cs.primary,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSubtitleClick).padding(vertical = 2.dp),
                    )
                } else {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Swatch(selected: Boolean, onClick: () -> Unit, preview: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(52.dp).clip(CircleShape).then(if (selected) Modifier.border(3.dp, cs.primary, CircleShape) else Modifier)
            .clickable(onClick = onClick).padding(5.dp),
        contentAlignment = Alignment.Center,
    ) {
        preview()
        if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

private fun startPageLabel(key: String): Int = when (key) {
    "history" -> R.string.nav_history
    "stats" -> R.string.nav_stats
    "checkin" -> R.string.nav_newCheckin
    "activities" -> R.string.nav_activities
    "moods" -> R.string.nav_moods
    "settings" -> R.string.nav_settings
    else -> R.string.nav_today
}

private fun colorName(ctx: Context, id: String): String {
    val res = ctx.resources.getIdentifier("themeColor_" + id.replace('-', '_'), "string", ctx.packageName)
    return if (res != 0) ctx.getString(res) else id
}

/** Card whose header opens / closes it. The open state is stored in DataStore, so it survives app restarts. */
@Composable
private fun Accordion(
    title: String,
    icon: ImageVector,
    open: Boolean,
    onToggle: () -> Unit,
    warning: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    MoodyCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(22.dp), tint = cs.onPrimaryContainer)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (warning != null) Text(warning, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
            val rot by animateFloatAsState(if (open) 180f else 0f, label = "accordion")
            Icon(Icons.Rounded.ExpandMore, null, Modifier.rotate(rot), tint = cs.onSurfaceVariant)
        }
        AnimatedVisibility(open, enter = AccordionEnter, exit = AccordionExit) { Column(content = content) }
    }
}

/** Time + "send test" buttons under a reminder switch, with an optional day picker above them. */
@Composable
private fun ReminderOptions(
    visible: Boolean,
    time: String,
    onTime: () -> Unit,
    onTest: () -> Unit,
    dayPicker: (@Composable () -> Unit)? = null,
) {
    AnimatedVisibility(visible, enter = AccordionEnter, exit = AccordionExit) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (dayPicker != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_day), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    dayPicker()
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onTime, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Rounded.Schedule, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(time)
                }
                ActionButton(stringResource(R.string.settings_remindTest), Icons.Rounded.NotificationsActive, onTest, tonal = true, modifier = Modifier.weight(1f).height(48.dp))
            }
        }
    }
}

@Composable
private fun AboutRow(icon: ImageVector, label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { Icon(icon, null, tint = cs.primary) }
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
