package app.chamey.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.chamey.android.R

object ChameyPalette {
    val Ink950 = Color(0xFF07110E)
    val Ink900 = Color(0xFF0C1814)
    val Ink800 = Color(0xFF13241E)
    val Ink700 = Color(0xFF1C332B)
    val Ink600 = Color(0xFF2A4A3E)
    val Mist50 = Color(0xFFF3F7F4)
    val Mist100 = Color(0xFFE7EEE9)
    val Mist200 = Color(0xFFD5E0D9)
    val Jade400 = Color(0xFF3DDC97)
    val Jade500 = Color(0xFF1FA97A)
    val Jade600 = Color(0xFF178560)
    val Jade700 = Color(0xFF116348)
    val Amber400 = Color(0xFFF0B429)
    val Iris400 = Color(0xFF8B7CFF)
    val Iris500 = Color(0xFF6B5CE7)
    val Coral500 = Color(0xFFE25B4C)
    val TextPrimaryDark = Color(0xFFF4FBF7)
    val TextSecondaryDark = Color(0xFFB7C9C0)
    val TextMutedDark = Color(0xFF7E948A)
    val TextPrimaryLight = Color(0xFF10211B)
    val TextSecondaryLight = Color(0xFF4A6358)
}

data class ChameyColors(
    val canvas: Color,
    val canvasImmersive: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textInverse: Color,
    val actionPrimary: Color,
    val actionPrimaryPressed: Color,
    val actionDanger: Color,
)

data class ChameySpacing(
    val s1: Dp = 4.dp,
    val s2: Dp = 8.dp,
    val s3: Dp = 12.dp,
    val s4: Dp = 16.dp,
    val s5: Dp = 20.dp,
    val s6: Dp = 24.dp,
    val s8: Dp = 32.dp,
    val s10: Dp = 40.dp,
    val s12: Dp = 48.dp,
)

data class ChameyRadius(
    val sm: Dp = 10.dp,
    val md: Dp = 14.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 28.dp,
)

val LocalChameyColors = staticCompositionLocalOf {
    darkColors()
}
val LocalChameySpacing = staticCompositionLocalOf { ChameySpacing() }
val LocalChameyRadius = staticCompositionLocalOf { ChameyRadius() }

private val Jakarta = FontFamily(
    Font(R.font.plus_jakarta_sans_variable, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_variable, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_variable, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_variable, FontWeight.Bold),
)

private val Fraunces = FontFamily(
    Font(R.font.fraunces_variable, FontWeight.SemiBold),
)

object ChameyTypography {
    val display = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 40.sp)
    val h1 = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp)
    val h2 = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp)
    val body = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp)
    val bodyStrong = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp)
    val callout = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp)
    val caption = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
}

fun darkColors() = ChameyColors(
    canvas = ChameyPalette.Ink900,
    canvasImmersive = ChameyPalette.Ink950,
    surface = ChameyPalette.Ink800,
    surfaceRaised = ChameyPalette.Ink700,
    borderSubtle = ChameyPalette.Ink600,
    textPrimary = ChameyPalette.TextPrimaryDark,
    textSecondary = ChameyPalette.TextSecondaryDark,
    textMuted = ChameyPalette.TextMutedDark,
    textInverse = ChameyPalette.Ink950,
    actionPrimary = ChameyPalette.Jade400,
    actionPrimaryPressed = ChameyPalette.Jade500,
    actionDanger = ChameyPalette.Coral500,
)

fun lightColors() = ChameyColors(
    canvas = ChameyPalette.Mist50,
    canvasImmersive = ChameyPalette.Ink950,
    surface = Color.White,
    surfaceRaised = ChameyPalette.Mist100,
    borderSubtle = ChameyPalette.Mist200,
    textPrimary = ChameyPalette.TextPrimaryLight,
    textSecondary = ChameyPalette.TextSecondaryLight,
    textMuted = Color(0xFF7A9186),
    textInverse = Color.White,
    actionPrimary = ChameyPalette.Jade600,
    actionPrimaryPressed = ChameyPalette.Jade700,
    actionDanger = Color(0xFFC4473A),
)

@Composable
fun ChameyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme || !isSystemInDarkTheme()) darkColors() else lightColors()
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
        MaterialTheme(
            colorScheme = scheme,
            content = content,
        )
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
