package app.chamey.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

enum class ChameyButtonVariant { Primary, Secondary, Ghost }

@Composable
fun ChameyButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ChameyButtonVariant = ChameyButtonVariant.Primary,
) {
    val colors = ChameyThemeTokens.colors
    val radius = ChameyThemeTokens.radius
    val shape = RoundedCornerShape(radius.md)
    val sized = modifier
        .height(48.dp)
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
            Text(text = label, style = ChameyTypography.callout)
        }
        ChameyButtonVariant.Secondary -> OutlinedButton(
            onClick = onClick,
            modifier = sized,
            shape = shape,
            border = BorderStroke(1.dp, colors.borderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
        ) {
            Text(text = label, style = ChameyTypography.callout)
        }
        ChameyButtonVariant.Ghost -> TextButton(
            onClick = onClick,
            modifier = sized,
            shape = shape,
        ) {
            Text(text = label, style = ChameyTypography.callout, color = colors.actionPrimary)
        }
    }
}
