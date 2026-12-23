@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.minhtrong67.moody.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Typography
import androidx.compose.ui.unit.dp
import com.minhtrong67.moody.R
import com.minhtrong67.moody.ui.components.LocalFrost

val LocalIsDark = compositionLocalOf { false }

/** Role order matches the generated [Palettes] arrays. */
private fun scheme(a: LongArray): ColorScheme {
    fun c(i: Int) = Color(a[i])
    return lightColorScheme(
        primary = c(0), onPrimary = c(1), primaryContainer = c(2), onPrimaryContainer = c(3),
        secondary = c(4), onSecondary = c(5), secondaryContainer = c(6), onSecondaryContainer = c(7),
        tertiary = c(8), onTertiary = c(9), tertiaryContainer = c(10), onTertiaryContainer = c(11),
        error = c(12), onError = c(13), errorContainer = c(14), onErrorContainer = c(15),
        background = c(16), onBackground = c(23),
        surface = c(16), onSurface = c(23),
        surfaceVariant = c(22), onSurfaceVariant = c(24),
        surfaceTint = c(0),
        outline = c(25), outlineVariant = c(26),
        inverseSurface = c(27), inverseOnSurface = c(28), inversePrimary = c(29),
        surfaceDim = c(17), surfaceBright = c(16),
        surfaceContainerLowest = c(18), surfaceContainerLow = c(19), surfaceContainer = c(20),
        surfaceContainerHigh = c(21), surfaceContainerHighest = c(22),
    )
}

/** Material 3 shape scale used by the web app (xs 4 · sm 8 · md 12 · lg 16 · xl 28). */
private val MoodyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Bundled variable fonts (weight axis only, Latin + Vietnamese subset, ≈ 90–160 KB each). */
private fun variableFamily(res: Int) = FontFamily(
    listOf(300, 400, 500, 600, 700, 800).map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    }
)

/** key -> family; "system" (or an unknown key) = the phone's own font. */
private fun familyFor(key: String): FontFamily? = when (key) {
    "roboto_flex" -> variableFamily(R.font.roboto_flex)
    "google_sans_flex" -> variableFamily(R.font.google_sans_flex)
    "inter" -> variableFamily(R.font.inter)
    "roboto" -> variableFamily(R.font.roboto)
    else -> null
}

private fun typographyFor(ff: FontFamily?): Typography {
    val d = Typography()
    if (ff == null) return d
    fun TextStyle.f() = copy(fontFamily = ff)
    return Typography(
        displayLarge = d.displayLarge.f(), displayMedium = d.displayMedium.f(), displaySmall = d.displaySmall.f(),
        headlineLarge = d.headlineLarge.f(), headlineMedium = d.headlineMedium.f(), headlineSmall = d.headlineSmall.f(),
        titleLarge = d.titleLarge.f(), titleMedium = d.titleMedium.f(), titleSmall = d.titleSmall.f(),
        bodyLarge = d.bodyLarge.f(), bodyMedium = d.bodyMedium.f(), bodySmall = d.bodySmall.f(),
        labelLarge = d.labelLarge.f(), labelMedium = d.labelMedium.f(), labelSmall = d.labelSmall.f(),
    )
}

@Composable
fun resolveDark(themeMode: String): Boolean = when (themeMode) {
    "light" -> false
    "dark" -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun MoodyTheme(
    themeMode: String,
    themeColor: String,
    dynamicColor: Boolean,
    fontScale: Float,
    fontFamily: String,
    frost: Boolean,
    content: @Composable () -> Unit,
) {
    val dark = resolveDark(themeMode)
    // Remembered so a recomposition of the root never rebuilds the scheme / typography (they are static
    // composition locals: a new instance would force the whole UI tree to recompose).
    val ctx = LocalContext.current
    val colors = remember(dark, themeColor, dynamicColor) {
        if (dynamicColor && Build.VERSION.SDK_INT >= 31) {
            // Material You: colors extracted from the wallpaper by the system
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        } else {
            Palettes.byId(themeColor).let { scheme(if (dark) it.dark else it.light) }
        }
    }
    val d = LocalDensity.current
    val density = remember(d.density, d.fontScale, fontScale) { Density(d.density, d.fontScale * fontScale) }
    CompositionLocalProvider(
        LocalIsDark provides dark,
        LocalDensity provides density,
        LocalFrost provides frost,
    ) {
        val typography = remember(fontFamily) { typographyFor(familyFor(fontFamily)) }
        MaterialTheme(colorScheme = colors, shapes = MoodyShapes, typography = typography, content = content)
    }
}
