package com.eama.english.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Indigo40,
    onPrimary = Neutral99,
    primaryContainer = Indigo80,
    onPrimaryContainer = IndigoDark,
    secondary = Amber40,
    onSecondary = Neutral99,
    secondaryContainer = Amber80,
    onSecondaryContainer = Neutral20,
    tertiary = Teal40,
    onTertiary = Neutral99,
    error = Red40,
    background = Neutral99,
    onBackground = Neutral20,
    surface = Neutral99,
    onSurface = Neutral20,
    surfaceVariant = Neutral95,
    onSurfaceVariant = Neutral30,
    outline = Neutral90,
)

private val DarkColors = darkColorScheme(
    primary = Indigo80,
    onPrimary = IndigoDark,
    primaryContainer = IndigoDark,
    onPrimaryContainer = Indigo80,
    secondary = Amber80,
    onSecondary = Neutral20,
    // 暗色下容器必须降彩度：沿用 Amber40 会让压在底上的字只剩 1.98:1，
    // 等于看不见。详见 AmberDark 的注释。
    secondaryContainer = AmberDark,
    onSecondaryContainer = AmberOnDark,
    tertiary = Teal80,
    onTertiary = Neutral20,
    error = Red80,
    background = Neutral10,
    onBackground = Neutral95,
    surface = Neutral10,
    onSurface = Neutral95,
    surfaceVariant = Neutral20,
    onSurfaceVariant = Neutral90,
    outline = Neutral30,
)

/** 英文正文用等宽偏衬线感，辨识度高；中文沿用系统字体。 */
val EnglishFamily = FontFamily.Serif

private val EamaTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
)

/** 英文例句专用的排版样式。 */
val EnglishSentence = TextStyle(
    fontFamily = EnglishFamily,
    fontSize = 19.sp,
    lineHeight = 30.sp,
)

val EnglishCompact = TextStyle(
    fontFamily = EnglishFamily,
    fontSize = 15.sp,
    lineHeight = 22.sp,
)

@Composable
fun EamaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = EamaTypography,
        content = content,
    )
}