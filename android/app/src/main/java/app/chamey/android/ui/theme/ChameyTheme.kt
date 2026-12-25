package app.chamey.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.chamey.android.R
import app.chamey.android.ThemeMode

object ChameyPalette {
    val DarkBackground = Color(0xFF0B1411)
    val DarkSurface = Color(0xFF14211C)
    val DarkInput = Color(0xFF1A2A23)
    val Green = Color(0xFF3DDC97)
    val Violet = Color(0xFF6C63E0)
    val DarkText = Color(0xFFF4FBF7)
    val DarkSecondary = Color(0xFFA8BDB3)
    val Error = Color(0xFFFF6B6B)
    val LightBackground = Color(0xFFF4F8F5)
    val LightSurface = Color(0xFFFFFFFF)
    val LightInput = Color(0xFFE7F0EA)
    val LightText = Color(0xFF10211B)
    val LightSecondary = Color(0xFF3F5A4E)
    val LightGreen = Color(0xFF178560)
    val LightViolet = Color(0xFF4F46C8)
    val LightError = Color(0xFFC4473A)
    val BorderDark = Color(0xFF2A4A3E)
    val BorderLight = Color(0xFFC9D9D0)
}

data class ChameyColors(
    val canvas: Color,
    val canvasImmersive: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val input: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textInverse: Color,
    val actionPrimary: Color,
    val actionPrimaryPressed: Color,
    val actionSecondary: Color,
    val actionDanger: Color,
    val isDark: Boolean,
)

data class ChameySpacing(
    val s1: Dp = 8.dp,
    val s2: Dp = 16.dp,
    val s3: Dp = 24.dp,
    val s4: Dp = 32.dp,
    val s5: Dp = 40.dp,
    val s6: Dp = 48.dp,
    val s8: Dp = 32.dp,
    val s10: Dp = 40.dp,
    val s12: Dp = 48.dp,
    val screen: Dp = 20.dp,
)

data class ChameyRadius(
    val sm: Dp = 14.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 28.dp,
    val input: Dp = 14.dp,
    val button: Dp = 16.dp,
    val card: Dp = 20.dp,
)

val LocalChameyColors = staticCompositionLocalOf { darkColors() }
val LocalChameySpacing = staticCompositionLocalOf { ChameySpacing() }
val LocalChameyRadius = staticCompositionLocalOf { ChameyRadius() }

val ChameyFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

val ChameyLogoFamily = FontFamily(
    Font(R.font.fraunces_variable, FontWeight.SemiBold),
)

object ChameyTypography {
    val title = TextStyle(fontFamily = ChameyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.sp)
    val subtitle = TextStyle(fontFamily = ChameyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp)
    val body = TextStyle(fontFamily = ChameyFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp)
    val small = TextStyle(fontFamily = ChameyFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)
    val logo = TextStyle(fontFamily = ChameyLogoFamily, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, lineHeight = 44.sp)
    val h1 = title
    val h2 = subtitle
    val bodyStrong = body.copy(fontWeight = FontWeight.SemiBold)
    val callout = small
    val caption = small
    val display = logo
}

val ChameyBrandGradient = Brush.linearGradient(listOf(ChameyPalette.Green, ChameyPalette.Violet))

fun darkColors() = ChameyColors(
    canvas = ChameyPalette.DarkBackground,
    canvasImmersive = ChameyPalette.DarkBackground,
    surface = ChameyPalette.DarkSurface,
    surfaceRaised = ChameyPalette.DarkInput,
    input = ChameyPalette.DarkInput,
    borderSubtle = ChameyPalette.BorderDark,
    textPrimary = ChameyPalette.DarkText,
    textSecondary = ChameyPalette.DarkSecondary,
    textMuted = ChameyPalette.DarkSecondary,
    textInverse = ChameyPalette.DarkBackground,
    actionPrimary = ChameyPalette.Green,
    actionPrimaryPressed = Color(0xFF1FA97A),
    actionSecondary = ChameyPalette.Violet,
    actionDanger = ChameyPalette.Error,
    isDark = true,
)

fun lightColors() = ChameyColors(
    canvas = ChameyPalette.LightBackground,
    canvasImmersive = ChameyPalette.DarkBackground,
    surface = ChameyPalette.LightSurface,
    surfaceRaised = ChameyPalette.LightInput,
    input = ChameyPalette.LightInput,
    borderSubtle = ChameyPalette.BorderLight,
    textPrimary = ChameyPalette.LightText,
    textSecondary = ChameyPalette.LightSecondary,
    textMuted = ChameyPalette.LightSecondary,
    textInverse = Color.White,
    actionPrimary = ChameyPalette.LightGreen,
    actionPrimaryPressed = Color(0xFF116348),
    actionSecondary = ChameyPalette.LightViolet,
    actionDanger = ChameyPalette.LightError,
    isDark = false,
)

@Composable
fun ChameyTheme(
    themeMode: ThemeMode = ThemeMode.Dark,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val colors = if (darkTheme) darkColors() else lightColors()
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.actionPrimary,
            onPrimary = colors.textInverse,
            background = colors.canvas,
            surface = colors.surface,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary,
            error = colors.actionDanger,
        )
    } else {
        lightColorScheme(
            primary = colors.actionPrimary,
            onPrimary = colors.textInverse,
            background = colors.canvas,
            surface = colors.surface,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary,
            error = colors.actionDanger,
        )
    }
    CompositionLocalProvider(
        LocalChameyColors provides colors,
        LocalChameySpacing provides ChameySpacing(),
        LocalChameyRadius provides ChameyRadius(),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

object ChameyThemeTokens {
    val colors: ChameyColors
        @Composable get() = LocalChameyColors.current
    val spacing: ChameySpacing
        @Composable get() = LocalChameySpacing.current
    val radius: ChameyRadius
        @Composable get() = LocalChameyRadius.current
}
