package app.chamey.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.chamey.android.ui.theme.ChameyBrandGradient
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

enum class ChameyButtonVariant { Primary, Secondary, Ghost, Gradient }

@Composable
fun ChameyButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ChameyButtonVariant = ChameyButtonVariant.Primary,
) {
    val colors = ChameyThemeTokens.colors
    val shape = RoundedCornerShape(ChameyThemeTokens.radius.button)
    val sized = modifier
        .height(52.dp)
        .defaultMinSize(minHeight = 48.dp)

    when (variant) {
        ChameyButtonVariant.Primary -> Button(
            onClick = onClick,
            modifier = sized,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.actionPrimary,
                contentColor = colors.textInverse,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Text(text = label, style = ChameyTypography.small)
        }
        ChameyButtonVariant.Secondary -> OutlinedButton(
            onClick = onClick,
            modifier = sized,
            shape = shape,
            border = BorderStroke(1.dp, colors.borderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
        ) {
            Text(text = label, style = ChameyTypography.small)
        }
        ChameyButtonVariant.Ghost -> TextButton(
            onClick = onClick,
            modifier = sized,
            shape = shape,
        ) {
            Text(text = label, style = ChameyTypography.small, color = colors.actionPrimary)
        }
        ChameyButtonVariant.Gradient -> Box(
            modifier = sized
                .clip(shape)
                .background(ChameyBrandGradient)
                .clickable(onClick = onClick)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = label, style = ChameyTypography.small, color = colors.textInverse)
        }
    }
}
