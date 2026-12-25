package app.chamey.android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.chamey.android.ui.theme.ChameyPalette
import app.chamey.android.ui.theme.ChameyTypography

@Composable
fun ChameyLogo(modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Chamey",
            style = ChameyTypography.logo.merge(
                TextStyle(brush = Brush.linearGradient(listOf(ChameyPalette.Green, ChameyPalette.Violet))),
            ),
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun ChameyWordmark(modifier: Modifier = Modifier) {
    ChameyLogo(modifier)
}
