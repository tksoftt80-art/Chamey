package app.chamey.android.designsystem.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import app.chamey.android.designsystem.accessibility.LocalChameyReducedMotion
import app.chamey.android.designsystem.accessibility.rememberChameyReducedMotion
import app.chamey.android.designsystem.motion.ChameyMotion
import app.chamey.android.designsystem.tokens.ChameyColorTokens
import app.chamey.android.designsystem.tokens.ChameyElevationTokens
import app.chamey.android.designsystem.tokens.ChameyLayoutTokens
import app.chamey.android.designsystem.tokens.ChameyOpacityTokens
import app.chamey.android.designsystem.tokens.ChameySemanticColors
import app.chamey.android.designsystem.tokens.ChameyShapeTokens
import app.chamey.android.designsystem.tokens.ChameySizeTokens
import app.chamey.android.designsystem.tokens.ChameySpaceTokens
import app.chamey.android.designsystem.tokens.ChameyTypeScale
import app.chamey.android.designsystem.tokens.ChameyTypeTokens

@Immutable
data class ChameyDsColors(
    val canvas: Color,
    val canvasImmersive: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val input: Color,
    val overlay: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textInverse: Color,
    val textOnVideo: Color,
    val actionPrimary: Color,
    val actionPrimaryPressed: Color,
    val actionSecondary: Color,
    val actionDanger: Color,
    val success: Color,
    val warning: Color,
    val focusRing: Color,
    val scrim: Color,
    val isDark: Boolean,
)

fun ChameySemanticColors.toCompose(): ChameyDsColors = ChameyDsColors(
    canvas = Color(canvas),
    canvasImmersive = Color(canvasImmersive),
    surface = Color(surface),
    surfaceRaised = Color(surfaceRaised),
    input = Color(input),
    overlay = Color(overlay),
    borderSubtle = Color(borderSubtle),
    borderStrong = Color(borderStrong),
    textPrimary = Color(textPrimary),
    textSecondary = Color(textSecondary),
    textMuted = Color(textMuted),
    textInverse = Color(textInverse),
    textOnVideo = Color(textOnVideo),
    actionPrimary = Color(actionPrimary),
    actionPrimaryPressed = Color(actionPrimaryPressed),
    actionSecondary = Color(actionSecondary),
    actionDanger = Color(actionDanger),
    success = Color(success),
    warning = Color(warning),
    focusRing = Color(focusRing),
    scrim = Color(scrim),
    isDark = isDark,
)

val LocalChameyDsColors = staticCompositionLocalOf { ChameyColorTokens.darkOled.toCompose() }
val LocalChameySpace = staticCompositionLocalOf { ChameyLayoutTokens.space }
val LocalChameyShape = staticCompositionLocalOf { ChameyLayoutTokens.shape }
val LocalChameySize = staticCompositionLocalOf { ChameyLayoutTokens.size }
val LocalChameyOpacity = staticCompositionLocalOf { ChameyLayoutTokens.opacity }
val LocalChameyElevation = staticCompositionLocalOf { ChameyLayoutTokens.elevation }
val LocalChameyType = staticCompositionLocalOf { ChameyTypeTokens.scale }

@Composable
fun ChameyDsTheme(
    themeMode: ChameyThemeMode = ChameyThemeMode.DarkOled,
    reducedMotionOverride: Boolean? = null,
    animateTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = ChameyThemeResolution.isDark(themeMode, isSystemInDarkTheme())
    val target = ChameyColorTokens.resolve(dark).toCompose()
    val reduced = rememberChameyReducedMotion(reducedMotionOverride)
    val duration = ChameyMotion.durationMs(ChameyMotion.baseMs, reduced)
    val colors = if (animateTheme && duration > 0) {
        target.animated(duration)
    } else {
        target
    }
    val scheme = if (colors.isDark) {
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
        LocalChameyDsColors provides colors,
        LocalChameySpace provides ChameyLayoutTokens.space,
        LocalChameyShape provides ChameyLayoutTokens.shape,
        LocalChameySize provides ChameyLayoutTokens.size,
        LocalChameyOpacity provides ChameyLayoutTokens.opacity,
        LocalChameyElevation provides ChameyLayoutTokens.elevation,
        LocalChameyType provides ChameyTypeTokens.scale,
        LocalChameyReducedMotion provides reduced,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
private fun ChameyDsColors.animated(durationMs: Int): ChameyDsColors {
    val spec = ChameyMotion.colorSpec(durationMs)
    @Composable
    fun c(color: Color) = animateColorAsState(color, spec, label = "chamey-theme").value
    return copy(
        canvas = c(canvas),
        canvasImmersive = c(canvasImmersive),
        surface = c(surface),
        surfaceRaised = c(surfaceRaised),
        input = c(input),
        overlay = c(overlay),
        borderSubtle = c(borderSubtle),
        borderStrong = c(borderStrong),
        textPrimary = c(textPrimary),
        textSecondary = c(textSecondary),
        textMuted = c(textMuted),
        textInverse = c(textInverse),
        textOnVideo = c(textOnVideo),
        actionPrimary = c(actionPrimary),
        actionPrimaryPressed = c(actionPrimaryPressed),
        actionSecondary = c(actionSecondary),
        actionDanger = c(actionDanger),
        success = c(success),
        warning = c(warning),
        focusRing = c(focusRing),
        scrim = c(scrim),
    )
}

object ChameyDs {
    val colors: ChameyDsColors
        @Composable get() = LocalChameyDsColors.current
    val space: ChameySpaceTokens
        @Composable get() = LocalChameySpace.current
    val shape: ChameyShapeTokens
        @Composable get() = LocalChameyShape.current
    val size: ChameySizeTokens
        @Composable get() = LocalChameySize.current
    val opacity: ChameyOpacityTokens
        @Composable get() = LocalChameyOpacity.current
    val elevation: ChameyElevationTokens
        @Composable get() = LocalChameyElevation.current
    val type: ChameyTypeScale
        @Composable get() = LocalChameyType.current
}
