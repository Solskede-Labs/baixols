package br.com.solskedelabs.baixols.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.solskedelabs.baixols.core.common.AppLanguage
import br.com.solskedelabs.baixols.core.common.ThemeMode

object BaiXolsPalette {
    val BrandPrimary = Color(0xFF805600)
    val BrandPressed = Color(0xFF654200)
    val BrandGold = Color(0xFFF4B41A)
    val SolarAccent = Color(0xFFF4B41A)
    val SolarSoft = Color(0xFFFFE7A6)

    val LightBackground = Color(0xFFF8F6F0)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFF0EDE5)
    val LightOutline = Color(0xFFD7D3C9)
    val LightText = Color(0xFF151922)
    val LightTextMuted = Color(0xFF5D626C)

    val DarkBackground = Color(0xFF0B0E14)
    val DarkSurface = Color(0xFF131720)
    val DarkSurfaceVariant = Color(0xFF1D232E)
    val DarkOutline = Color(0xFF343D4C)
    val DarkText = Color(0xFFF1F0EB)
    val DarkTextMuted = Color(0xFFAAB1BD)

    val ErrorLight = Color(0xFFB91C1C)
    val ErrorDark = Color(0xFFFCA5A5)
}

object BaiXolsSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val minTouchTarget = 48.dp
}

private val LightColors = lightColorScheme(
    primary = BaiXolsPalette.BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE4A0),
    onPrimaryContainer = Color(0xFF352400),
    secondary = BaiXolsPalette.SolarAccent,
    onSecondary = Color(0xFF261900),
    secondaryContainer = BaiXolsPalette.SolarSoft,
    onSecondaryContainer = Color(0xFF3A2800),
    background = BaiXolsPalette.LightBackground,
    onBackground = BaiXolsPalette.LightText,
    surface = BaiXolsPalette.LightSurface,
    onSurface = BaiXolsPalette.LightText,
    surfaceVariant = BaiXolsPalette.LightSurfaceVariant,
    onSurfaceVariant = BaiXolsPalette.LightTextMuted,
    outline = Color(0xFF7A776D),
    outlineVariant = BaiXolsPalette.LightOutline,
    surfaceContainer = Color(0xFFF0EDE5),
    surfaceContainerHigh = Color(0xFFE8E4DA),
    error = BaiXolsPalette.ErrorLight,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = BaiXolsPalette.BrandGold,
    onPrimary = Color(0xFF241A00),
    primaryContainer = Color(0xFF44320A),
    onPrimaryContainer = Color(0xFFFFE4A0),
    secondary = Color(0xFFE2C981),
    onSecondary = Color(0xFF2B1F00),
    secondaryContainer = Color(0xFF38301C),
    onSecondaryContainer = Color(0xFFFFE7A6),
    background = BaiXolsPalette.DarkBackground,
    onBackground = BaiXolsPalette.DarkText,
    surface = BaiXolsPalette.DarkSurface,
    onSurface = BaiXolsPalette.DarkText,
    surfaceVariant = BaiXolsPalette.DarkSurfaceVariant,
    onSurfaceVariant = BaiXolsPalette.DarkTextMuted,
    outline = Color(0xFF87909E),
    outlineVariant = BaiXolsPalette.DarkOutline,
    surfaceContainer = Color(0xFF131720),
    surfaceContainerHigh = Color(0xFF1D232E),
    error = BaiXolsPalette.ErrorDark,
    onError = Color(0xFF450A0A),
)

val BaiXolsTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.2).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

val LocalBaiXolsStrings = staticCompositionLocalOf { ptBrStrings() }

@Composable
fun BaiXolsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.PT_BR,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val strings = when (language) {
        AppLanguage.PT_BR -> ptBrStrings()
        AppLanguage.EN_US -> enUsStrings()
    }

    CompositionLocalProvider(LocalBaiXolsStrings provides strings) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColors else LightColors,
            typography = BaiXolsTypography,
            shapes = androidx.compose.material3.Shapes(
                small = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
            ),
            content = content,
        )
    }
}
