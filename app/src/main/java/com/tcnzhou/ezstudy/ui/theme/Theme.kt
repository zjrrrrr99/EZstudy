package com.tcnzhou.ezstudy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 主题：固定品牌色 + 固定语义色，**不使用动态取色**（D-19）。
 * 想改配色只改 Color.kt，别在页面里写 Color(0x...)。
 */

private val LightColors = lightColorScheme(
    primary = Indigo700,
    onPrimary = Color.White,
    primaryContainer = Indigo100,
    onPrimaryContainer = Indigo900,
    secondary = Slate600,
    onSecondary = Color.White,
    secondaryContainer = Indigo50,
    onSecondaryContainer = Indigo900,
    tertiary = Plum600,
    onTertiary = Color.White,
    background = PaperDim,
    onBackground = Ink900,
    surface = Paper,
    onSurface = Ink900,
    surfaceVariant = SurfaceTintLight,
    onSurfaceVariant = Ink700,
    outline = LineLight,
    outlineVariant = LineSoftLight,
    error = Red600,
    onError = Color.White,
    errorContainer = Red50,
    onErrorContainer = Red950,
)

private val DarkColors = darkColorScheme(
    primary = Indigo200,
    onPrimary = Indigo900,
    primaryContainer = Indigo800,
    onPrimaryContainer = Indigo100,
    secondary = Slate200,
    onSecondary = Slate900,
    secondaryContainer = Night700,
    onSecondaryContainer = Indigo100,
    tertiary = Plum200,
    onTertiary = Plum900,
    background = Night900,
    onBackground = Ink100,
    surface = Night800,
    onSurface = Ink100,
    surfaceVariant = Night700,
    onSurfaceVariant = Ink300,
    outline = LineDark,
    outlineVariant = LineSoftDark,
    error = Red200,
    onError = Red950,
    errorContainer = Red950,
    onErrorContainer = Red50,
)

private val EzMaterialTypography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.2.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
)

@Composable
fun EZstudyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalEzTypography provides EzTypographyDefaults,
        LocalEzSemantic provides if (darkTheme) DarkSemanticColors else LightSemanticColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = EzMaterialTypography,
            content = content,
        )
    }
}
