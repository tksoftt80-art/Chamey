package app.chamey.android.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import app.chamey.android.designsystem.accessibility.LocalChameyReducedMotion
import app.chamey.android.designsystem.motion.ChameyMotion
import app.chamey.android.designsystem.theme.ChameyDs

data class ChameyPressState(
    val pressed: Boolean,
    val focused: Boolean,
    val interactionSource: MutableInteractionSource,
)

@Composable
fun rememberChameyPressState(): ChameyPressState {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    return ChameyPressState(pressed, focused, source)
}

@Composable
fun Modifier.chameyPressable(
    enabled: Boolean,
    state: ChameyPressState,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier {
    val reduced = LocalChameyReducedMotion.current
    val opacity = ChameyDs.opacity
    val scale by animateFloatAsState(
        targetValue = if (state.pressed && enabled) ChameyMotion.pressScale(reduced) else 1f,
        animationSpec = ChameyMotion.tweenSpec(ChameyMotion.instantMs, reduced),
        label = "chamey-press-scale",
    )
    val alpha by animateFloatAsState(
        targetValue = when {
            !enabled -> opacity.disabled
            state.pressed -> opacity.pressed
            else -> 1f
        },
        animationSpec = ChameyMotion.tweenSpec(ChameyMotion.instantMs, reduced),
        label = "chamey-press-alpha",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .alpha(alpha)
        .clickable(
            enabled = enabled,
            interactionSource = state.interactionSource,
            indication = null,
            role = role,
            onClick = onClick,
        )
}
