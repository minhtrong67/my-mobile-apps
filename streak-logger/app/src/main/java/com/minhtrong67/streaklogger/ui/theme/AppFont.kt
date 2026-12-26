package com.minhtrong67.streaklogger.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.minhtrong67.streaklogger.R

/** Roboto Flex: phông chuẩn của Material 3 Expressive (bản gọn: Latin + tiếng Việt, 4 độ đậm). */
val RobotoFlex = FontFamily(
    Font(R.font.roboto_flex_regular, FontWeight.Normal),
    Font(R.font.roboto_flex_medium, FontWeight.Medium),
    Font(R.font.roboto_flex_semibold, FontWeight.SemiBold),
    Font(R.font.roboto_flex_bold, FontWeight.Bold),
)

/** `useSystemFont` = true dùng phông hệ thống; ngược lại dùng Roboto Flex của M3E. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun typographyFor(useSystemFont: Boolean): Typography {
    val base = Typography()
    if (useSystemFont) return base
    fun TextStyle.flex() = copy(fontFamily = RobotoFlex)
    return base.copy(
        displayLarge = base.displayLarge.flex(), displayMedium = base.displayMedium.flex(), displaySmall = base.displaySmall.flex(),
        headlineLarge = base.headlineLarge.flex(), headlineMedium = base.headlineMedium.flex(), headlineSmall = base.headlineSmall.flex(),
        titleLarge = base.titleLarge.flex(), titleMedium = base.titleMedium.flex(), titleSmall = base.titleSmall.flex(),
        bodyLarge = base.bodyLarge.flex(), bodyMedium = base.bodyMedium.flex(), bodySmall = base.bodySmall.flex(),
        labelLarge = base.labelLarge.flex(), labelMedium = base.labelMedium.flex(), labelSmall = base.labelSmall.flex(),
        displayLargeEmphasized = base.displayLargeEmphasized.flex(), displayMediumEmphasized = base.displayMediumEmphasized.flex(),
        displaySmallEmphasized = base.displaySmallEmphasized.flex(),
        headlineLargeEmphasized = base.headlineLargeEmphasized.flex(), headlineMediumEmphasized = base.headlineMediumEmphasized.flex(),
        headlineSmallEmphasized = base.headlineSmallEmphasized.flex(),
        titleLargeEmphasized = base.titleLargeEmphasized.flex(), titleMediumEmphasized = base.titleMediumEmphasized.flex(),
        titleSmallEmphasized = base.titleSmallEmphasized.flex(),
        bodyLargeEmphasized = base.bodyLargeEmphasized.flex(), bodyMediumEmphasized = base.bodyMediumEmphasized.flex(),
        bodySmallEmphasized = base.bodySmallEmphasized.flex(),
        labelLargeEmphasized = base.labelLargeEmphasized.flex(), labelMediumEmphasized = base.labelMediumEmphasized.flex(),
        labelSmallEmphasized = base.labelSmallEmphasized.flex(),
    )
}
