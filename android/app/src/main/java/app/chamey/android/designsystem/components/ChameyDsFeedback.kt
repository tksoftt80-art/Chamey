package app.chamey.android.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.chamey.android.designsystem.accessibility.LocalChameyReducedMotion
import app.chamey.android.designsystem.icons.ChameyIcons
import app.chamey.android.designsystem.motion.ChameyMotion
import app.chamey.android.designsystem.theme.ChameyDs

@Composable
fun ChameyDsBottomSheet(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = ChameyDs.colors
    val reduced = LocalChameyReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = if (reduced) fadeIn(ChameyMotion.tweenSpec(ChameyMotion.instantMs, true)) else fadeIn() + slideInVertically { it / 6 },
        exit = if (reduced) fadeOut(ChameyMotion.tweenSpec(ChameyMotion.instantMs, true)) else fadeOut() + slideOutVertically { it / 6 },
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = ChameyDs.shape.sheet, topEnd = ChameyDs.shape.sheet))
                .background(colors.overlay)
                .padding(ChameyDs.space.xl),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(32.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.borderStrong),
            )
            Row(
                Modifier.fillMaxWidth().padding(top = ChameyDs.space.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = ChameyDs.type.h2, color = colors.textPrimary, modifier = Modifier.weight(1f))
                ChameyDsIconButton(ChameyIcons.Close, "Close", onDismiss)
            }
            content()
        }
    }
}

@Composable
fun ChameyDsDialog(
    visible: Boolean,
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    if (!visible) return
    val colors = ChameyDs.colors
    Box(
        Modifier
            .fillMaxWidth()
            .background(colors.scrim)
            .padding(ChameyDs.space.xl),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(ChameyDs.shape.lg))
                .background(colors.overlay)
                .padding(ChameyDs.space.xl),
            verticalArrangement = Arrangement.spacedBy(ChameyDs.space.md),
        ) {
            Text(title, style = ChameyDs.type.h2, color = colors.textPrimary)
            Text(body, style = ChameyDs.type.body, color = colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(ChameyDs.space.sm), modifier = Modifier.fillMaxWidth()) {
                ChameyDsButton(dismissLabel, onDismiss, Modifier.weight(1f), ChameyButtonVariant.Ghost)
                ChameyDsButton(
                    confirmLabel,
                    onConfirm,
                    Modifier.weight(1f),
                    if (destructive) ChameyButtonVariant.Destructive else ChameyButtonVariant.Primary,
                )
            }
        }
    }
}

@Composable
fun ChameyDsToast(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = ChameyDs.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ChameyDs.shape.md))
            .background(colors.surfaceRaised)
            .border(ChameyDs.size.hairline, colors.borderSubtle, RoundedCornerShape(ChameyDs.shape.md))
            .padding(horizontal = ChameyDs.space.lg, vertical = ChameyDs.space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, style = ChameyDs.type.callout, color = colors.textPrimary, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            ChameyDsButton(actionLabel, onAction, variant = ChameyButtonVariant.Ghost)
        }
    }
}

@Composable
fun ChameyDsSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    ChameyDsToast(message, modifier, actionLabel, onAction)
}

@Composable
fun ChameyDsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ChameyDs.colors
    val press = rememberChameyPressState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .chameyPressable(enabled, press) { onCheckedChange(!checked) }
            .padding(vertical = ChameyDs.space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = ChameyDs.type.body, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (checked) colors.actionPrimary else colors.borderStrong)
                .padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.surface),
            )
        }
    }
}

@Composable
fun ChameyDsSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ChameyDs.colors
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = ChameyDs.type.callout, color = colors.textPrimary, modifier = Modifier.weight(1f))
            Text("${(value * 100).toInt()}", style = ChameyDs.type.caption.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary)
        }
        androidx.compose.material3.Slider(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = colors.actionPrimary,
                activeTrackColor = colors.actionPrimary,
                inactiveTrackColor = colors.borderSubtle,
            ),
        )
    }
}

@Composable
fun ChameySkeleton(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    val colors = ChameyDs.colors
    val reduced = LocalChameyReducedMotion.current
    val alpha = if (!animated || reduced) ChameyDs.opacity.skeleton else ChameyDs.opacity.skeleton + 0.06f
    Box(
        modifier
            .clip(RoundedCornerShape(ChameyDs.shape.sm))
            .background(colors.textPrimary.copy(alpha = alpha)),
    )
}

@Composable
fun ChameyDsEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = ChameyDs.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(ChameyDs.space.xl),
        verticalArrangement = Arrangement.spacedBy(ChameyDs.space.sm),
    ) {
        Text(title, style = ChameyDs.type.h2, color = colors.textPrimary)
        Text(body, style = ChameyDs.type.body, color = colors.textSecondary)
        if (actionLabel != null && onAction != null) {
            ChameyDsButton(actionLabel, onAction, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ChameyDsErrorState(
    title: String,
    body: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ChameyDs.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(ChameyDs.space.xl),
        verticalArrangement = Arrangement.spacedBy(ChameyDs.space.sm),
    ) {
        Text(title, style = ChameyDs.type.h2, color = colors.actionDanger)
        Text(body, style = ChameyDs.type.body, color = colors.textSecondary)
        ChameyDsButton(retryLabel, onRetry, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
    }
}

@Composable
fun ChameyDsLoadingState(label: String, modifier: Modifier = Modifier) {
    val colors = ChameyDs.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(ChameyDs.space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ChameyDs.space.md),
    ) {
        CircularProgressIndicator(color = colors.actionPrimary, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
        Text(label, style = ChameyDs.type.callout, color = colors.textSecondary)
    }
}

@Composable
fun ChameyDsProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    kind: ChameyProgressKind = ChameyProgressKind.Linear,
    steps: Int = 3,
    currentStep: Int = 1,
) {
    val colors = ChameyDs.colors
    when (kind) {
        ChameyProgressKind.Linear -> Box(
            modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.borderSubtle),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(4.dp)
                    .background(colors.actionPrimary),
            )
        }
        ChameyProgressKind.Circular -> CircularProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = modifier.size(28.dp),
            color = colors.actionPrimary,
            strokeWidth = 2.dp,
            trackColor = colors.borderSubtle,
        )
        ChameyProgressKind.Stepped -> Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(steps) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (index < currentStep) colors.actionPrimary else colors.borderSubtle),
                )
            }
        }
    }
}

@Composable
fun ChameyDsBadge(
    text: String,
    kind: ChameyBadgeKind,
    modifier: Modifier = Modifier,
) {
    val colors = ChameyDs.colors
    val background = when (kind) {
        ChameyBadgeKind.Status -> colors.surfaceRaised
        ChameyBadgeKind.Count -> colors.actionPrimary
        ChameyBadgeKind.Verified -> colors.actionSecondary
        ChameyBadgeKind.Live -> colors.actionDanger
    }
    val content = when (kind) {
        ChameyBadgeKind.Status -> colors.textPrimary
        ChameyBadgeKind.Count, ChameyBadgeKind.Verified, ChameyBadgeKind.Live -> colors.textOnVideo
    }
    Text(
        text = if (kind == ChameyBadgeKind.Live) "LIVE" else text,
        style = ChameyDs.type.micro,
        color = content,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun ChameyDsAvatar(
    initials: String,
    size: ChameyAvatarSize,
    modifier: Modifier = Modifier,
    live: Boolean = false,
    online: Boolean = false,
) {
    val colors = ChameyDs.colors
    val dim = when (size) {
        ChameyAvatarSize.Xs -> ChameyDs.size.avatarXs
        ChameyAvatarSize.Sm -> ChameyDs.size.avatarSm
        ChameyAvatarSize.Md -> ChameyDs.size.avatarMd
        ChameyAvatarSize.Lg -> ChameyDs.size.avatarLg
        ChameyAvatarSize.Xl -> ChameyDs.size.avatarXl
    }
    Box(modifier.size(dim), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(dim)
                .clip(CircleShape)
                .background(colors.surfaceRaised)
                .then(
                    if (live) Modifier.border(2.dp, colors.actionDanger, CircleShape)
                    else if (online) Modifier.border(2.dp, colors.success, CircleShape)
                    else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials.take(2).uppercase(), style = ChameyDs.type.callout, color = colors.textPrimary)
        }
    }
}
