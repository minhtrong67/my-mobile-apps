@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gnort67.wallpaperswitcher

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val REPO_URL = "https://github.com/minhtrong67/my-kotlin-apps"
private const val PROFILE_URL = "https://github.com/minhtrong67"
private const val MAX_DIM = 0.6f

@Composable
internal fun SettingsScreen(p: Prefs, onDim: (Float) -> Unit) {
    val ctx = LocalContext.current
    val dynamicOk = Build.VERSION.SDK_INT >= 31
    val needs12 = stringResource(R.string.requires_android12)

    Group(R.string.settings_appearance) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.theme_mode), style = MaterialTheme.typography.titleMedium)
            Segmented(
                listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark).map { stringResource(it) },
                p.themeMode, p::updateTheme
            )
        }
        GroupDivider()
        SwitchItem(
            R.string.material_you, if (dynamicOk) stringResource(R.string.material_you_desc) else needs12,
            p.dynamicColor && dynamicOk, dynamicOk, p::updateDynamic
        )
        GroupDivider()
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.theme_color), style = MaterialTheme.typography.titleMedium)
            val dynamicOn = p.dynamicColor && dynamicOk
            AppPalettes.chunked(5).forEachIndexed { row, items ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items.forEachIndexed { i, pal ->
                        val index = row * 5 + i
                        Swatch(
                            Modifier.weight(1f), pal.seed, !dynamicOn && p.palette == index, stringResource(pal.nameRes)
                        ) { p.updatePalette(index); if (p.dynamicColor) p.updateDynamic(false) }
                    }
                }
            }
        }
        GroupDivider()
        SwitchItem(
            R.string.glass, if (GlassSupported) stringResource(R.string.glass_desc) else needs12,
            p.glass && GlassSupported, GlassSupported, p::updateGlass
        )
    }

    Group(R.string.text_section) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.font_size), style = MaterialTheme.typography.titleMedium)
            Segmented(
                listOf(R.string.size_small, R.string.size_medium, R.string.size_large).map { stringResource(it) },
                p.fontSize, p::updateFontSize
            )
        }
        GroupDivider()
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.font), style = MaterialTheme.typography.titleMedium)
            Segmented(
                listOf(R.string.font_material, R.string.font_system).map { stringResource(it) },
                p.fontMode, p::updateFontMode
            )
        }
    }

    Group(R.string.language) {
        Box(Modifier.padding(20.dp)) {
            Segmented(
                listOf(R.string.lang_system, R.string.lang_en, R.string.lang_vi).map { stringResource(it) },
                p.language, p::updateLanguage
            )
        }
    }

    Group(R.string.wallpaper_section) {
        val slider = remember { SliderState(value = p.dim / MAX_DIM, steps = 11) }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.dim_label), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.dim_value, (slider.value * MAX_DIM * 100).roundToInt()),
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(state = slider, onValueChange = {}, onValueChangeFinished = { onDim(slider.value * MAX_DIM) })
            Text(
                stringResource(R.string.dim_desc), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Group(R.string.background) {
        SwitchItem(R.string.start_on_boot, stringResource(R.string.start_on_boot_desc), p.startOnBoot, true, p::updateBoot)
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.keep_alive), desc = stringResource(R.string.keep_alive_desc),
            modifier = Modifier.clickable { openAppInfo(ctx) },
            trailing = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        )
    }

    AboutGroup()
}

@Composable
private fun AboutGroup() {
    val ctx = LocalContext.current
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty() }
    Group(R.string.about) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppLogo()
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.about_version, version), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                stringResource(R.string.about_intro), style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        GroupDivider()
        LinkRow(Icons.Rounded.Code, R.string.source_code, R.string.source_code_desc, REPO_URL)
        GroupDivider()
        LinkRow(Icons.Rounded.Person, R.string.author, R.string.author_desc, PROFILE_URL)
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.ai_support), desc = stringResource(R.string.ai_support_desc),
            leading = {
                ShapeIcon(
                    Icons.Rounded.AutoAwesome, CircleShape,
                    MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        )
    }
}

/** The launcher icon, drawn from the same vectors (background colour + foreground glyph). */
@Composable
private fun AppLogo() {
    Box(
        Modifier.size(88.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF6155F5)),
        contentAlignment = Alignment.Center
    ) {
        Image(painterResource(R.drawable.ic_launcher_fg), null, Modifier.fillMaxSize().scale(1.5f))
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: Int, desc: Int, url: String) {
    val ctx = LocalContext.current
    SettingRow(
        title = stringResource(title), desc = stringResource(desc),
        modifier = Modifier.clickable { openUrl(ctx, url) },
        leading = {
            ShapeIcon(icon, CircleShape, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        },
        trailing = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    )
}

/** Colour swatch: circle when idle, a cookie shape with a check when selected (shape morph cue). */
@Composable
private fun Swatch(modifier: Modifier, color: Color, selected: Boolean, name: String, onClick: () -> Unit) {
    Box(
        modifier.aspectRatio(1f)
            .clip(if (selected) MaterialShapes.Cookie9Sided.toShape() else CircleShape)
            .background(color).clickable(onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        if (selected) Icon(Icons.Rounded.Check, null, tint = if (color.luminance() > 0.5f) Color.Black else Color.White)
    }
}
