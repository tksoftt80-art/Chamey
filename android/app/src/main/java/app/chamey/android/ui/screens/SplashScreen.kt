package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.chamey.android.R
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyWordmark
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

sealed class SplashUiState {
    data object Loading : SplashUiState()
    data object Offline : SplashUiState()
    data object Error : SplashUiState()
    data object Unconfigured : SplashUiState()
    data object Maintenance : SplashUiState()
    data object ForceUpdate : SplashUiState()
}

@Composable
fun SplashScreen(
    state: SplashUiState,
    onRetry: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val spacing = ChameyThemeTokens.spacing
    val logoDescription = stringResource(R.string.cd_logo)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasImmersive)
            .padding(spacing.s6),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ChameyWordmark(modifier = Modifier.semantics { contentDescription = logoDescription })
        Spacer(Modifier.height(spacing.s6))
        when (state) {
            SplashUiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = colors.actionPrimary,
                    strokeWidth = 3.dp,
                )
                Spacer(Modifier.height(spacing.s4))
                Text(
                    text = stringResource(R.string.splash_loading),
                    style = ChameyTypography.callout,
                    color = colors.textSecondary,
                )
            }
            SplashUiState.Offline -> StatusBlock(
                title = stringResource(R.string.splash_offline_title),
                body = stringResource(R.string.splash_offline_body),
                onRetry = onRetry,
            )
            SplashUiState.Error -> StatusBlock(
                title = stringResource(R.string.splash_error_title),
                body = stringResource(R.string.splash_error_body),
                onRetry = onRetry,
            )
            SplashUiState.Unconfigured -> StatusBlock(
                title = stringResource(R.string.splash_unconfigured_title),
                body = stringResource(R.string.splash_unconfigured_body),
                onRetry = onRetry,
            )
            SplashUiState.Maintenance -> StatusBlock(
                title = stringResource(R.string.splash_maintenance_title),
                body = stringResource(R.string.splash_maintenance_body),
                onRetry = onRetry,
            )
            SplashUiState.ForceUpdate -> StatusBlock(
                title = stringResource(R.string.splash_update_title),
                body = stringResource(R.string.splash_update_body),
                onRetry = onRetry,
            )
        }
    }
}

@Composable
private fun StatusBlock(
    title: String,
    body: String,
    onRetry: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val spacing = ChameyThemeTokens.spacing
    Text(text = title, style = ChameyTypography.h2, color = colors.textPrimary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(spacing.s3))
    Text(text = body, style = ChameyTypography.body, color = colors.textSecondary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(spacing.s6))
    ChameyButton(label = stringResource(R.string.splash_retry), onClick = onRetry)
}
