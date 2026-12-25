package app.chamey.android.designsystem.components

enum class ChameyControlVisualState {
    Normal,
    Pressed,
    Focused,
    Disabled,
    Loading,
    Error,
}

data class ChameyControlState(
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val error: Boolean = false,
    val focused: Boolean = false,
    val pressed: Boolean = false,
) {
    val visual: ChameyControlVisualState
        get() = when {
            !enabled -> ChameyControlVisualState.Disabled
            loading -> ChameyControlVisualState.Loading
            error -> ChameyControlVisualState.Error
            pressed -> ChameyControlVisualState.Pressed
            focused -> ChameyControlVisualState.Focused
            else -> ChameyControlVisualState.Normal
        }

    val interactive: Boolean get() = enabled && !loading
}

enum class ChameyButtonVariant { Primary, Secondary, Tonal, Ghost, Destructive }

enum class ChameyBadgeKind { Status, Count, Verified, Live }

enum class ChameyAvatarSize { Xs, Sm, Md, Lg, Xl }

enum class ChameyProgressKind { Linear, Circular, Stepped }
