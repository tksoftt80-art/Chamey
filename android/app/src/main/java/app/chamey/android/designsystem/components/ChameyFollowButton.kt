package app.chamey.android.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.chamey.android.designsystem.accessibility.LocalChameyReducedMotion
import app.chamey.android.designsystem.motion.ChameyMotion
import app.chamey.android.designsystem.motion.rememberChameyHaptics
import app.chamey.android.designsystem.theme.ChameyDs

@Composable
fun ChameyFollowButton(
    following: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    followLabel: String = "Follow",
    followingLabel: String = "Following",
) {
    val haptics = rememberChameyHaptics()
    val reduced = LocalChameyReducedMotion.current
    val colors = ChameyDs.colors
    animateColorAsState(
        targetValue = if (following) colors.surfaceRaised else colors.actionPrimary,
        animationSpec = ChameyMotion.tweenSpec(ChameyMotion.fastMs, reduced),
        label = "follow-color",
    )
    ChameyDsButton(
        label = if (following) followingLabel else followLabel,
        onClick = {
            haptics.confirm()
            onToggle()
        },
        modifier = modifier,
        variant = if (following) ChameyButtonVariant.Tonal else ChameyButtonVariant.Primary,
    )
}
