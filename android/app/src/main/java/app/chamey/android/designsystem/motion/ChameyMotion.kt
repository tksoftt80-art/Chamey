package app.chamey.android.designsystem.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color

object ChameyMotion {
    const val instantMs = 80
    const val fastMs = 160
    const val baseMs = 240
    const val screenMs = 280
    const val slowMs = 400

    val standardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val emphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val decelerateEasing = CubicBezierEasing(0f, 0f, 0f, 1f)

    fun durationMs(requested: Int, reducedMotion: Boolean): Int {
        if (!reducedMotion) return requested
        return if (requested <= instantMs) requested else instantMs
    }

    fun <T> tweenSpec(durationMs: Int, reducedMotion: Boolean): FiniteAnimationSpec<T> {
        return tween(durationMillis = durationMs(durationMs, reducedMotion), easing = standardEasing)
    }

    fun colorSpec(durationMs: Int): FiniteAnimationSpec<Color> {
        return tween(durationMillis = durationMs, easing = standardEasing)
    }

    fun pressScale(reducedMotion: Boolean): Float = if (reducedMotion) 1f else 0.97f

    fun likeSpring(reducedMotion: Boolean) = if (reducedMotion) {
        spring<Float>(stiffness = Spring.StiffnessHigh)
    } else {
        spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)
    }

    fun sheetSpec(reducedMotion: Boolean) = tweenSpec<Float>(baseMs, reducedMotion)
}

enum class ChameyMotionKind {
    Screen,
    Navigation,
    ButtonPress,
    Sheet,
    Like,
    Follow,
    Theme,
    ContentLoad,
    Success,
    Error,
}
