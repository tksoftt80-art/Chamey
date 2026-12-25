package app.chamey.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

@Composable
fun ChameyLoadingState(label: String, modifier: Modifier = Modifier) {
    val colors = ChameyThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator(color = colors.actionPrimary)
        Text(label, style = ChameyTypography.body, color = colors.textSecondary)
    }
}

@Composable
fun ChameyEmptyState(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = ChameyThemeTokens.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = ChameyTypography.subtitle, color = colors.textPrimary)
        Text(body, style = ChameyTypography.body, color = colors.textSecondary)
        if (actionLabel != null && onAction != null) {
            ChameyButton(actionLabel, onAction, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ChameyErrorState(message: String, retryLabel: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    ChameyEmptyState(title = message, body = message, actionLabel = retryLabel, onAction = onRetry, modifier = modifier)
}

@Composable
fun ChameyOfflineBanner(message: String, modifier: Modifier = Modifier) {
    val colors = ChameyThemeTokens.colors
    Text(
        text = message,
        style = ChameyTypography.small,
        color = colors.textInverse,
        modifier = modifier
            .fillMaxWidth()
            .background(colors.actionDanger, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
