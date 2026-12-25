package app.chamey.android.designsystem.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

class ChameyHaptics(private val haptic: HapticFeedback) {
    fun tick() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun confirm() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun reject() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

@Composable
fun rememberChameyHaptics(): ChameyHaptics {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) { ChameyHaptics(haptic) }
}
