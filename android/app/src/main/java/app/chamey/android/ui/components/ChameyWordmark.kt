package app.chamey.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import app.chamey.android.ui.theme.ChameyPalette
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

@Composable
fun ChameyWordmark(modifier: Modifier = Modifier) {
    val colors = ChameyThemeTokens.colors
    androidx.compose.foundation.layout.Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(ChameyPalette.Jade500, ChameyPalette.Iris500),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "C", style = ChameyTypography.display, color = colors.textInverse)
        }
        androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
        Text(text = "Chamey", style = ChameyTypography.display, color = colors.textPrimary)
    }
}
