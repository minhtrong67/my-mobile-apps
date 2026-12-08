package com.minhtrong67.wallie

import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin

/** Kiểu kính (Liquid / Frosted). null = giao diện Material thường. */
data class Glass(val kind: Int, val dark: Boolean)
val LocalGlass = staticCompositionLocalOf<Glass?> { null }

// ───────── màu: sinh ColorScheme M3 từ 3 màu hạt giống ─────────
private fun Color.hsl(): FloatArray { val o = FloatArray(3); ColorUtils.colorToHSL(toArgb(), o); return o }
private fun tone(h: FloatArray, l: Float, sat: Float = minOf(h[1], .78f)) = Color(ColorUtils.HSLToColor(floatArrayOf(h[0], sat.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

fun schemeFrom(p: Color, s: Color, t: Color, dark: Boolean): ColorScheme {
    val ph = p.hsl(); val sh = s.hsl(); val th = t.hsl()
    val ns = 0.28f
    return if (!dark) lightColorScheme(
        primary = tone(ph, .40f), onPrimary = Color.White, primaryContainer = tone(ph, .90f), onPrimaryContainer = tone(ph, .12f),
        secondary = tone(sh, .42f, sh[1] * .7f), onSecondary = Color.White, secondaryContainer = tone(sh, .90f, sh[1] * .8f), onSecondaryContainer = tone(sh, .12f),
        tertiary = tone(th, .42f), onTertiary = Color.White, tertiaryContainer = tone(th, .90f), onTertiaryContainer = tone(th, .12f),
        background = tone(ph, .98f, ns), onBackground = tone(ph, .10f, .2f), surface = tone(ph, .98f, ns), onSurface = tone(ph, .10f, .2f),
        surfaceVariant = tone(ph, .90f, .25f), onSurfaceVariant = tone(ph, .30f, .15f), surfaceTint = tone(ph, .40f),
        surfaceContainerLowest = Color.White, surfaceContainerLow = tone(ph, .96f, ns), surfaceContainer = tone(ph, .94f, ns),
        surfaceContainerHigh = tone(ph, .92f, ns), surfaceContainerHighest = tone(ph, .90f, ns),
        outline = tone(ph, .50f, .10f), outlineVariant = tone(ph, .80f, .20f), inversePrimary = tone(ph, .80f),
        inverseSurface = tone(ph, .20f, .15f), inverseOnSurface = tone(ph, .95f, .2f),
    ) else darkColorScheme(
        primary = tone(ph, .80f), onPrimary = tone(ph, .20f), primaryContainer = tone(ph, .30f), onPrimaryContainer = tone(ph, .90f),
        secondary = tone(sh, .80f, sh[1] * .7f), onSecondary = tone(sh, .20f), secondaryContainer = tone(sh, .30f, sh[1] * .7f), onSecondaryContainer = tone(sh, .90f),
        tertiary = tone(th, .80f), onTertiary = tone(th, .20f), tertiaryContainer = tone(th, .30f), onTertiaryContainer = tone(th, .90f),
        background = tone(ph, .07f, .20f), onBackground = tone(ph, .90f, .15f), surface = tone(ph, .07f, .20f), onSurface = tone(ph, .90f, .15f),
        surfaceVariant = tone(ph, .26f, .12f), onSurfaceVariant = tone(ph, .80f, .15f), surfaceTint = tone(ph, .80f),
        surfaceContainerLowest = tone(ph, .05f, .20f), surfaceContainerLow = tone(ph, .10f, .20f), surfaceContainer = tone(ph, .12f, .20f),
        surfaceContainerHigh = tone(ph, .16f, .20f), surfaceContainerHighest = tone(ph, .20f, .20f),
        outline = tone(ph, .60f, .10f), outlineVariant = tone(ph, .30f, .12f), inversePrimary = tone(ph, .40f),
        inverseSurface = tone(ph, .90f, .15f), inverseOnSurface = tone(ph, .20f, .15f),
    )
}

private fun c(hex: Long) = Color(0xFF000000 or hex)
fun hueShift(color: Color, d: Float): Color { val h = color.hsl(); h[0] = (h[0] + d + 360f) % 360f; return Color(ColorUtils.HSLToColor(h)) }

/** 12 màu chủ đề M3 (Material Theme Builder). Tertiary = hue +60° như bảng màu M3. */
val ACCENT_NAMES = listOf("Violet", "Indigo", "Blue", "Cyan", "Teal", "Green", "Lime", "Yellow", "Orange", "Red", "Pink", "Magenta")
val ACCENTS: List<Triple<Color, Color, Color>> = listOf(0x6750A4L, 0x4355B9L, 0x0061A4L, 0x006874L, 0x006A60L, 0x386A20L, 0x5B6300L, 0x6D5E00L, 0x8B5000L, 0xBA1A1AL, 0x984061L, 0x8E4585L)
    .map { hex -> val p = c(hex); Triple(p, p, hueShift(p, 60f)) }
/** Theo mùa: 2 Xuân · 3 Hạ · 4 Thu · 5 Đông. */
val SEASONS = mapOf(
    2 to Triple(c(0xD81B60), c(0x558B2F), c(0xF9A825)),
    3 to Triple(c(0xFB8C00), c(0x00ACC1), c(0xFF5252)),
    4 to Triple(c(0xBF360C), c(0x8D6E63), c(0xF9A825)),
    5 to Triple(c(0x0288D1), c(0x546E7A), c(0x5C6BC0)),
)
fun accentScheme(i: Int, dark: Boolean) = ACCENTS[i.coerceIn(0, ACCENTS.lastIndex)].let { schemeFrom(it.first, it.second, it.third, dark) }
fun seasonScheme(season: Int, dark: Boolean) = SEASONS.getValue(season).let { schemeFrom(it.first, it.second, it.third, dark) }
fun accentPreview(i: Int, dark: Boolean) = accentScheme(i, dark).primary

fun resolveSeason(pref: Int): Int = when (pref) {
    0 -> 0
    1 -> when (Calendar.getInstance().get(Calendar.MONTH) + 1) { 3, 4, 5 -> 2; 6, 7, 8 -> 3; 9, 10, 11 -> 4; else -> 5 }
    else -> pref
}

/** Bề mặt trong suốt cho kiểu kính. surfaceContainer/High giữ gần đặc để menu & hộp thoại vẫn dễ đọc. */
private fun ColorScheme.glass(kind: Int): ColorScheme {
    val liquid = kind == 2
    fun a(c: Color, v: Float) = c.copy(alpha = v)
    return copy(
        background = Color.Transparent, surface = a(surface, if (liquid) .45f else .70f),
        surfaceContainerLowest = a(surfaceContainerLowest, if (liquid) .30f else .55f),
        surfaceContainerLow = a(surfaceContainerLow, if (liquid) .42f else .66f),
        surfaceContainer = a(surfaceContainer, .94f), surfaceContainerHigh = a(surfaceContainerHigh, .94f),
        surfaceContainerHighest = a(surfaceContainerHighest, if (liquid) .55f else .75f),
    )
}

/** Màu nền của "tấm kính" khi không ở chế độ kính. */
@Composable fun panelColor(): Color = MaterialTheme.colorScheme.surfaceContainer

@Composable
fun glassBorder(): BorderStroke? {
    val g = LocalGlass.current ?: return null
    return if (g.kind == 2) BorderStroke(1.3.dp, Brush.linearGradient(listOf(Color.White.copy(if (g.dark) .55f else .95f), Color.White.copy(.04f), Color.White.copy(if (g.dark) .30f else .65f))))
    else BorderStroke(1.dp, Color.White.copy(if (g.dark) .20f else .70f))
}

/** Tấm kính: nền gradient trắng trong suốt (sáng ở góc trên trái) + viền phản chiếu. Ngoài chế độ kính thì không làm gì. */
@Composable
fun Modifier.glassPanel(shape: Shape): Modifier {
    val g = LocalGlass.current ?: return this
    val liquid = g.kind == 2
    val a1 = if (g.dark) (if (liquid) .22f else .14f) else (if (liquid) .55f else .66f)
    val a2 = if (g.dark) (if (liquid) .05f else .07f) else (if (liquid) .18f else .42f)
    val border = glassBorder()
    return this.clip(shape).background(Brush.linearGradient(listOf(Color.White.copy(alpha = a1), Color.White.copy(alpha = a2))))
        .then(if (border != null) Modifier.border(border, shape) else Modifier)
}

/** Khung nội dung dùng chung: kính khi bật kiểu kính, thẻ Material thường khi không. */
@Composable
fun Panel(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(28.dp), content: @Composable () -> Unit) {
    val glass = LocalGlass.current != null
    Surface(modifier.glassPanel(shape), shape = shape, color = if (glass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer, content = content)
}

// ───────── chữ: Roboto Flex (font M3E, đã rút gọn ~100KB) hoặc font hệ thống ─────────
private val robotoFlex = FontFamily(listOf(300, 400, 500, 600, 700).map { w ->
    Font(R.font.roboto_flex, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
})

private fun Typography.withFamily(f: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f), displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f), headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f), titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f), bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f), labelSmall = labelSmall.copy(fontFamily = f),
)

@Composable
fun isDark(p: Prefs) = when (p.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }

@Composable
fun WallTheme(p: Prefs, content: @Composable () -> Unit) {
    val dark = isDark(p)
    val ctx = LocalContext.current
    val season = resolveSeason(p.season)
    var scheme = remember(p.style, p.accent, season, dark) {
        when {
            season != 0 -> seasonScheme(season, dark)
            p.style == 0 && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            else -> accentScheme(p.accent, dark)
        }
    }
    if (p.style >= 2) scheme = remember(scheme, p.style) { scheme.glass(p.style) }
    else if (dark && p.amoled) scheme = scheme.copy(background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0B0B0B), surfaceContainer = Color(0xFF121212), surfaceContainerHigh = Color(0xFF1A1A1A), surfaceContainerHighest = Color(0xFF222222))
    val typo = remember(p.systemFont) { if (p.systemFont) Typography() else Typography().withFamily(robotoFlex) }
    CompositionLocalProvider(LocalGlass provides if (p.style >= 2) Glass(p.style, dark) else null) {
        MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), typography = typo, content = content)
    }
}

// ───────── nền động cho kiểu kính ─────────
@Composable
fun AppBackground(modifier: Modifier = Modifier) {
    val g = LocalGlass.current ?: return
    val cs = MaterialTheme.colorScheme
    val liquid = g.kind == 2
    val t by rememberInfiniteTransition(label = "bg").animateFloat(0f, 1f, infiniteRepeatable(tween(if (liquid) 20000 else 46000, easing = LinearEasing)), label = "t")
    val base = if (g.dark) Color(0xFF07070D) else Color(0xFFF1EEFA)
    val k = if (liquid) 1f else .6f
    Canvas(modifier.fillMaxSize().blur(if (liquid) 30.dp else 54.dp)) {
        drawRect(base)
        fun blob(color: Color, cx: Float, cy: Float, r: Float, phase: Float, alpha: Float) {
            val ang = (t + phase) * 2f * PI.toFloat()
            val c = Offset(size.width * (cx + .14f * sin(ang)), size.height * (cy + .09f * sin(ang * 2f + phase)))
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha * k), Color.Transparent), c, r), r, c)
        }
        val big = size.maxDimension
        blob(cs.primary, .12f, .16f, big * .58f, 0f, if (g.dark) .75f else .65f)
        blob(cs.tertiary, .92f, .40f, big * .52f, .33f, if (g.dark) .65f else .60f)
        blob(cs.secondary, .28f, .88f, big * .58f, .66f, if (g.dark) .65f else .55f)
        if (liquid) { blob(cs.primaryContainer, .78f, .06f, big * .34f, .5f, .75f); blob(cs.tertiaryContainer, .1f, .55f, big * .30f, .2f, .6f) }
    }
    if (liquid) Canvas(modifier.fillMaxSize()) {   // bong bóng kính nét (không bị blur)
        val specs = listOf(Triple(.22f, .20f, 46f), Triple(.80f, .30f, 70f), Triple(.58f, .62f, 38f), Triple(.18f, .78f, 58f), Triple(.86f, .86f, 34f))
        specs.forEachIndexed { i, (x, y, r) ->
            val ang = (t * (1 + i % 2) + i * .2f) * 2f * PI.toFloat()
            val c = Offset(size.width * x + sin(ang) * 22f, size.height * y + sin(ang * 1.3f) * 30f)
            val rr = r * density
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .02f), Color.White.copy(alpha = if (g.dark) .16f else .38f)), c, rr), rr, c)
            drawCircle(Color.White.copy(alpha = if (g.dark) .35f else .75f), rr, c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f * density))
            drawCircle(Color.White.copy(alpha = .75f), rr * .13f, Offset(c.x - rr * .42f, c.y - rr * .45f))   // điểm sáng phản chiếu
        }
    }
}

// ───────── hiệu ứng hạt theo mùa ─────────
private data class P(val x: Float, val speed: Int, val size: Float, val phase: Float, val sway: Int, val hue: Int)

@Composable
fun SeasonFx(season: Int, dark: Boolean, modifier: Modifier = Modifier) {
    if (season == 0) return
    val t by rememberInfiniteTransition(label = "fx").animateFloat(0f, 1f, infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "t")
    val parts = remember(season) { List(24) { i -> P(((i * 37) % 100) / 100f, 1 + i % 3, 3f + (i * 7) % 6, ((i * 53) % 100) / 100f, 1 + i % 2, i % 3) } }
    Canvas(modifier.fillMaxSize()) {
        for (p in parts) {
            val prog = (t * p.speed + p.phase) % 1f
            val up = season == 3
            val y = (if (up) 1f - prog else prog) * (size.height + 40f) - 20f
            val x = p.x * size.width + sin((t * p.sway + p.phase) * 2f * PI.toFloat()) * 36f
            val r = p.size * density
            val fade = (1f - kotlin.math.abs(prog - .5f) * 1.2f).coerceIn(.25f, 1f)
            when (season) {
                5 -> drawCircle((if (dark) Color.White else Color(0xFF7FB8E6)).copy(alpha = .85f * fade), r * .7f, Offset(x, y))
                2 -> rotate(prog * 360f * p.sway, Offset(x, y)) { drawOval(Color(0xFFFF8FB8).copy(alpha = .75f * fade), Offset(x - r, y - r * .6f), Size(r * 2f, r * 1.2f)) }
                4 -> rotate(prog * 540f * p.sway, Offset(x, y)) {
                    val col = listOf(Color(0xFFE65100), Color(0xFFBF360C), Color(0xFFF9A825))[p.hue]
                    drawOval(col.copy(alpha = .8f * fade), Offset(x - r, y - r * .55f), Size(r * 2.2f, r * 1.1f))
                }
                else -> drawCircle(Color(0xFFFFD54F).copy(alpha = .55f * fade), r * .8f, Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f * density))
            }
        }
    }
}
