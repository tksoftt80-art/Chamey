package app.chamey.android.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.chamey.android.designsystem.accessibility.chameyButtonSemantics
import app.chamey.android.designsystem.accessibility.chameyMinTouchTarget
import app.chamey.android.designsystem.icons.ChameyIcons
import app.chamey.android.designsystem.theme.ChameyDs

@Composable
fun ChameyDsButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ChameyButtonVariant = ChameyButtonVariant.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    error: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    val colors = ChameyDs.colors
    val press = rememberChameyPressState()
    val interactive = enabled && !loading
    val shape = RoundedCornerShape(ChameyDs.shape.button)
    val background = when (variant) {
        ChameyButtonVariant.Primary -> if (press.pressed) colors.actionPrimaryPressed else colors.actionPrimary
        ChameyButtonVariant.Secondary -> Color.Transparent
        ChameyButtonVariant.Tonal -> colors.surfaceRaised
        ChameyButtonVariant.Ghost -> Color.Transparent
        ChameyButtonVariant.Destructive -> colors.actionDanger
    }
    val content = when (variant) {
        ChameyButtonVariant.Primary -> colors.textInverse
        ChameyButtonVariant.Secondary -> colors.textPrimary
        ChameyButtonVariant.Tonal -> colors.textPrimary
        ChameyButtonVariant.Ghost -> colors.actionPrimary
        ChameyButtonVariant.Destructive -> colors.textOnVideo
    }
    val borderColor = when {
        error -> colors.actionDanger
        press.focused -> colors.focusRing
        variant == ChameyButtonVariant.Secondary -> colors.borderSubtle
        else -> Color.Transparent
    }
    Row(
        modifier = modifier
            .chameyMinTouchTarget()
            .height(ChameyDs.size.buttonHeight)
            .clip(shape)
            .background(background)
            .border(if (borderColor == Color.Transparent) 0.dp else ChameyDs.size.hairline, borderColor, shape)
            .chameyPressable(interactive, press, onClick = onClick)
            .chameyButtonSemantics(label, enabled, loading)
            .padding(horizontal = ChameyDs.space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = content,
                strokeWidth = 2.dp,
            )
        }
        if (leadingIcon != null && !loading) {
            Icon(leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        }
        Text(
            text = label,
            style = ChameyDs.type.callout,
            color = content,
            modifier = if (loading || leadingIcon != null) Modifier.padding(start = ChameyDs.space.sm) else Modifier,
        )
    }
}

@Composable
fun ChameyDsIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
) {
    val colors = ChameyDs.colors
    val press = rememberChameyPressState()
    val tint = when {
        selected -> colors.actionPrimary
        else -> colors.textPrimary
    }
    Box(
        modifier = modifier
            .size(ChameyDs.size.touchMin)
            .clip(RoundedCornerShape(ChameyDs.shape.sm))
            .then(if (press.focused) Modifier.border(ChameyDs.size.focusRing, colors.focusRing, RoundedCornerShape(ChameyDs.shape.sm)) else Modifier)
            .chameyPressable(enabled, press, onClick = onClick)
            .chameyButtonSemantics(contentDescription, enabled, false),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(ChameyDs.size.iconLg))
    }
}

@Composable
fun ChameyCreateActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ChameyDs.colors
    val press = rememberChameyPressState()
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (press.pressed) colors.actionPrimaryPressed else colors.actionPrimary)
            .chameyPressable(enabled, press, onClick = onClick)
            .chameyButtonSemantics(label, enabled, false),
        contentAlignment = Alignment.Center,
    ) {
        Icon(ChameyIcons.Create, contentDescription = label, tint = colors.textInverse, modifier = Modifier.size(24.dp))
    }
}

@Composable
fun ChameyChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ChameyDs.colors
    val press = rememberChameyPressState()
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .chameyMinTouchTarget()
            .clip(shape)
            .background(if (selected) colors.actionPrimary.copy(alpha = 0.16f) else colors.surfaceRaised)
            .border(
                ChameyDs.size.hairline,
                if (selected || press.focused) colors.actionPrimary else colors.borderSubtle,
                shape,
            )
            .chameyPressable(enabled, press, onClick = onClick)
            .padding(horizontal = ChameyDs.space.md, vertical = ChameyDs.space.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = ChameyDs.type.caption, color = if (selected) colors.actionPrimary else colors.textPrimary)
    }
}
