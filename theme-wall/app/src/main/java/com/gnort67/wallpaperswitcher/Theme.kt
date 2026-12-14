@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gnort67.wallpaperswitcher

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density

private fun family(res: Int) = FontFamily(
    Font(res, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(res, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(res, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(res, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

// Bundled variable fonts (SIL OFL), Latin + Vietnamese subsets. Loaded lazily, only when selected.
private val RobotoFlex by lazy { family(R.font.roboto_flex) }
private val GoogleSansFlex by lazy { family(R.font.google_sans_flex) }
private val Inter by lazy { family(R.font.inter) }
private val Roboto by lazy { family(R.font.roboto) }

/** Font ids: 0 Roboto Flex (default, the Material 3 Expressive typeface), 1 Google Sans Flex, 2 Inter, 3 Roboto, 4 system. */
internal fun appFontFamily(font: Int): FontFamily? = when (font) {
    0 -> RobotoFlex
    1 -> GoogleSansFlex
    2 -> Inter
    3 -> Roboto
    else -> null // device system font
}

private fun Typography.withFamily(f: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f), headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f), bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f)
)

private fun appTypography(font: Int): Typography =
    appFontFamily(font)?.let { Typography().withFamily(it) } ?: Typography()

@Composable
fun AppTheme(p: Prefs, content: @Composable () -> Unit) {
    val dark = when (p.themeMode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val ctx = LocalContext.current
    val scheme = when {
        p.dynamicColor && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        else -> AppPalettes[p.palette.coerceIn(AppPalettes.indices)].let { if (dark) it.dark else it.light }
    }
    (ctx as? ComponentActivity)?.let { a ->
        LaunchedEffect(dark) {
            val st = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            a.enableEdgeToEdge(st, st)
        }
    }
    val typography = remember(p.font) { appTypography(p.font) }
    val base = LocalDensity.current
    val scale = when (p.fontSize) { 0 -> 0.9f; 2 -> 1.15f; else -> 1f }
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), typography = typography) {
        CompositionLocalProvider(LocalDensity provides Density(base.density, base.fontScale * scale)) {
            content()
        }
    }
}
