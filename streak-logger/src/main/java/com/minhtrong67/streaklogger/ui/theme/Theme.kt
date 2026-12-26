package com.minhtrong67.streaklogger.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.minhtrong67.streaklogger.data.AppSettings
import com.minhtrong67.streaklogger.data.ThemeMode

/** Màu ngữ nghĩa (thành công, cảnh báo, thông tin), . */
@Immutable
class SemanticColors(
    val success: Color, val onSuccess: Color, val successContainer: Color, val onSuccessContainer: Color,
    val warning: Color, val onWarning: Color, val warningContainer: Color, val onWarningContainer: Color,
    val info: Color, val onInfo: Color, val infoContainer: Color, val onInfoContainer: Color,
)

private val FallbackSemantic = SemanticColors(
    Color(0xFF006D43), Color.White, Color(0xFF87F9B9), Color(0xFF002111),
    Color(0xFF914C00), Color.White, Color(0xFFFFDCC3), Color(0xFF2F1500),
    Color(0xFF1A5EAF), Color.White, Color(0xFFD6E3FF), Color(0xFF001B3D),
)

private val DarkSemantic = SemanticColors(
    Color(0xFF6ADC9E), Color(0xFF003920), Color(0xFF005231), Color(0xFF87F9B9),
    Color(0xFFFFB77F), Color(0xFF4E2600), Color(0xFF6E3900), Color(0xFFFFDCC3),
    Color(0xFFA9C7FF), Color(0xFF003063), Color(0xFF00468C), Color(0xFFD6E3FF),
)

val LocalSemanticColors = staticCompositionLocalOf { FallbackSemantic }

object StreakTheme {
    val semantic: SemanticColors
        @Composable @ReadOnlyComposable get() = LocalSemanticColors.current
}

/** Bo góc lớn đặc trưng Material 3 Expressive: thẻ 24dp, hộp thoại và sheet 28dp. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StreakLoggerTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val useDynamic = settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Mặc định: bảng màu tím chuẩn của Material 3 (baseline #6750A4).
    val colorScheme = when {
        useDynamic && dark -> dynamicDarkColorScheme(context)
        useDynamic -> dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    val typography = remember(settings.useSystemFont) { typographyFor(settings.useSystemFont) }
    val semantic = if (dark) DarkSemantic else FallbackSemantic

    // Đồng bộ màu biểu tượng thanh trạng thái/điều hướng với chế độ sáng/tối ĐANG CHỌN trong app (không chỉ theo hệ thống).
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides semantic) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = AppShapes,
            typography = typography,
            content = content,
        )
    }
}
