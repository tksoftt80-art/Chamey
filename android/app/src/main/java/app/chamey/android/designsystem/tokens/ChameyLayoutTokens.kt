package app.chamey.android.designsystem.tokens

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class ChameySpaceTokens(
    val none: Dp = 0.dp,
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val xxxl: Dp = 32.dp,
    val huge: Dp = 40.dp,
    val massive: Dp = 48.dp,
    val giant: Dp = 64.dp,
    val screen: Dp = 20.dp,
)

data class ChameyShapeTokens(
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 28.dp,
    val input: Dp = 12.dp,
    val button: Dp = 14.dp,
    val sheet: Dp = 28.dp,
)

data class ChameySizeTokens(
    val touchMin: Dp = 48.dp,
    val buttonHeight: Dp = 48.dp,
    val buttonHeightCompact: Dp = 40.dp,
    val inputHeight: Dp = 48.dp,
    val iconSm: Dp = 16.dp,
    val iconMd: Dp = 20.dp,
    val iconLg: Dp = 24.dp,
    val iconXl: Dp = 28.dp,
    val avatarXs: Dp = 24.dp,
    val avatarSm: Dp = 32.dp,
    val avatarMd: Dp = 44.dp,
    val avatarLg: Dp = 64.dp,
    val avatarXl: Dp = 88.dp,
    val bottomBar: Dp = 64.dp,
    val topBar: Dp = 56.dp,
    val hairline: Dp = 1.dp,
    val focusRing: Dp = 2.dp,
)

data class ChameyOpacityTokens(
    val disabled: Float = 0.38f,
    val pressed: Float = 0.86f,
    val muted: Float = 0.72f,
    val scrim: Float = 0.80f,
    val skeleton: Float = 0.12f,
    val iconFill: Float = 0.28f,
    val overlay: Float = 0.56f,
)

data class ChameyElevationTokens(
    val none: Dp = 0.dp,
    val low: Dp = 1.dp,
    val mid: Dp = 4.dp,
    val high: Dp = 8.dp,
)

object ChameyLayoutTokens {
    val space = ChameySpaceTokens()
    val shape = ChameyShapeTokens()
    val size = ChameySizeTokens()
    val opacity = ChameyOpacityTokens()
    val elevation = ChameyElevationTokens()
}
