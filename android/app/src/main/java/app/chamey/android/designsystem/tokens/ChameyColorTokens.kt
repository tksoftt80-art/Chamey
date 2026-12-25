package app.chamey.android.designsystem.tokens

/**
 * ARGB hex values for Chamey Nocturne. Kept as Long so JVM unit tests can
 * verify WCAG contrast without constructing Compose [androidx.compose.ui.graphics.Color].
 */
object ChameyHex {
    const val OledCanvas = 0xFF000000
    const val Graphite50 = 0xFF0C0C0E
    const val Graphite100 = 0xFF141416
    const val Graphite150 = 0xFF161618
    const val Graphite200 = 0xFF1E1E22
    const val Graphite300 = 0xFF2C2C32
    const val Graphite400 = 0xFF4A4A52
    const val PorcelainCanvas = 0xFFF6F3EE
    const val PorcelainSurface = 0xFFFFFCF8
    const val PorcelainRaised = 0xFFEFEAE3
    const val PorcelainBorder = 0xFFD9D1C6
    const val PorcelainBorderStrong = 0xFFB7AFA4
    const val Ink = 0xFF161412
    const val InkSoft = 0xFF1A1208
    const val TextWarm = 0xFFF5F2EC
    const val TextWarmSecondary = 0xFFB8B3AA
    const val TextWarmMuted = 0xFF8A857C
    const val TextInkSecondary = 0xFF5C564E
    const val TextInkMuted = 0xFF6B645C
    const val Saffron400 = 0xFFF0B45A
    const val Saffron500 = 0xFFD4923A
    const val Saffron700 = 0xFF8F5410
    const val Saffron800 = 0xFF6F400C
    const val Lagoon400 = 0xFF5EC8D8
    const val Lagoon700 = 0xFF1F7A88
    const val Rose400 = 0xFFE85A6B
    const val Rose700 = 0xFFC73A52
    const val SuccessDark = 0xFF3CB87A
    const val SuccessLight = 0xFF1F7A54
    const val WarningDark = 0xFFE0B04A
    const val WarningLight = 0xFF8A5A08
    const val White = 0xFFFFFFFF
    const val Scrim = 0xCC000000
}

data class ChameySemanticColors(
    val canvas: Long,
    val canvasImmersive: Long,
    val surface: Long,
    val surfaceRaised: Long,
    val input: Long,
    val overlay: Long,
    val borderSubtle: Long,
    val borderStrong: Long,
    val textPrimary: Long,
    val textSecondary: Long,
    val textMuted: Long,
    val textInverse: Long,
    val textOnVideo: Long,
    val actionPrimary: Long,
    val actionPrimaryPressed: Long,
    val actionSecondary: Long,
    val actionDanger: Long,
    val success: Long,
    val warning: Long,
    val focusRing: Long,
    val scrim: Long,
    val isDark: Boolean,
)

object ChameyColorTokens {
    val darkOled = ChameySemanticColors(
        canvas = ChameyHex.OledCanvas,
        canvasImmersive = ChameyHex.OledCanvas,
        surface = ChameyHex.Graphite50,
        surfaceRaised = ChameyHex.Graphite150,
        input = ChameyHex.Graphite100,
        overlay = ChameyHex.Graphite200,
        borderSubtle = ChameyHex.Graphite300,
        borderStrong = ChameyHex.Graphite400,
        textPrimary = ChameyHex.TextWarm,
        textSecondary = ChameyHex.TextWarmSecondary,
        textMuted = ChameyHex.TextWarmMuted,
        textInverse = ChameyHex.InkSoft,
        textOnVideo = ChameyHex.White,
        actionPrimary = ChameyHex.Saffron400,
        actionPrimaryPressed = ChameyHex.Saffron500,
        actionSecondary = ChameyHex.Lagoon400,
        actionDanger = ChameyHex.Rose400,
        success = ChameyHex.SuccessDark,
        warning = ChameyHex.WarningDark,
        focusRing = ChameyHex.Saffron400,
        scrim = ChameyHex.Scrim,
        isDark = true,
    )

    val light = ChameySemanticColors(
        canvas = ChameyHex.PorcelainCanvas,
        canvasImmersive = ChameyHex.OledCanvas,
        surface = ChameyHex.PorcelainSurface,
        surfaceRaised = ChameyHex.PorcelainRaised,
        input = ChameyHex.PorcelainRaised,
        overlay = ChameyHex.PorcelainSurface,
        borderSubtle = ChameyHex.PorcelainBorder,
        borderStrong = ChameyHex.PorcelainBorderStrong,
        textPrimary = ChameyHex.Ink,
        textSecondary = ChameyHex.TextInkSecondary,
        textMuted = ChameyHex.TextInkMuted,
        textInverse = ChameyHex.PorcelainSurface,
        textOnVideo = ChameyHex.White,
        actionPrimary = ChameyHex.Saffron700,
        actionPrimaryPressed = ChameyHex.Saffron800,
        actionSecondary = ChameyHex.Lagoon700,
        actionDanger = ChameyHex.Rose700,
        success = ChameyHex.SuccessLight,
        warning = ChameyHex.WarningLight,
        focusRing = ChameyHex.Saffron700,
        scrim = ChameyHex.Scrim,
        isDark = false,
    )

    fun resolve(dark: Boolean): ChameySemanticColors = if (dark) darkOled else light
}
