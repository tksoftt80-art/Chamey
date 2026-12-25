package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.chamey.android.R
import app.chamey.android.ui.components.ChameyEmptyState
import app.chamey.android.ui.components.ChameyLoadingState
import app.chamey.android.ui.components.ChameyLogo
import app.chamey.android.ui.theme.ChameyThemeTokens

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
    val logoDescription = stringResource(R.string.cd_logo)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasImmersive)
            .statusBarsPadding()
            .padding(ChameyThemeTokens.spacing.screen),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ChameyLogo(modifier = Modifier.semantics { contentDescription = logoDescription })
        Spacer(Modifier.height(ChameyThemeTokens.spacing.s3))
        when (state) {
            SplashUiState.Loading -> ChameyLoadingState(stringResource(R.string.splash_loading))
            SplashUiState.Offline -> StatusBlock(stringResource(R.string.splash_offline_title), stringResource(R.string.splash_offline_body), onRetry)
            SplashUiState.Error -> StatusBlock(stringResource(R.string.splash_error_title), stringResource(R.string.splash_error_body), onRetry)
            SplashUiState.Unconfigured -> StatusBlock(stringResource(R.string.splash_unconfigured_title), stringResource(R.string.splash_unconfigured_body), onRetry)
            SplashUiState.Maintenance -> StatusBlock(stringResource(R.string.splash_maintenance_title), stringResource(R.string.splash_maintenance_body), onRetry)
            SplashUiState.ForceUpdate -> StatusBlock(stringResource(R.string.splash_update_title), stringResource(R.string.splash_update_body), onRetry)
        }
    }
}

@Composable
private fun StatusBlock(title: String, body: String, onRetry: () -> Unit) {
    ChameyEmptyState(title = title, body = body, actionLabel = stringResource(R.string.splash_retry), onAction = onRetry)
}
