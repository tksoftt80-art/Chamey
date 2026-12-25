package app.chamey.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.chamey.android.BuildConfig
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.ChameyApi
import app.chamey.android.data.RemoteConfig
import app.chamey.android.data.compareSemver
import app.chamey.android.ui.screens.GateScreen
import app.chamey.android.ui.screens.SplashScreen
import app.chamey.android.ui.screens.SplashUiState
import app.chamey.android.ui.screens.WelcomeScreen
import app.chamey.android.ui.theme.ChameyThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import app.chamey.android.R

private sealed class Destination {
    data object Splash : Destination()
    data class Welcome(val config: RemoteConfig) : Destination()
    data class AccountsGate(val config: RemoteConfig) : Destination()
    data class GuestGate(val config: RemoteConfig) : Destination()
    data class Legal(val config: RemoteConfig) : Destination()
}

@Composable
fun ChameyRoot(
    localeTag: String,
    onLocaleChange: (String) -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    var destination by remember { mutableStateOf<Destination>(Destination.Splash) }
    var splashState by remember { mutableStateOf<SplashUiState>(SplashUiState.Loading) }
    var reloadToken by remember { mutableStateOf(0) }
    val context = LocalContext.current

    LaunchedEffect(reloadToken, localeTag) {
        splashState = SplashUiState.Loading
        destination = Destination.Splash
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val api = ChameyApi(localeTag = localeTag)
                api.health()
                api.config()
            }
        }
        result.fold(
            onSuccess = { config ->
                splashState = when {
                    config.maintenance -> SplashUiState.Maintenance
                    compareSemver(BuildConfig.VERSION_NAME, config.minAppVersion) < 0 -> SplashUiState.ForceUpdate
                    else -> {
                        destination = Destination.Welcome(config)
                        SplashUiState.Loading
                    }
                }
            },
            onFailure = { error ->
                splashState = when (error) {
                    is ApiFailure.Unconfigured -> SplashUiState.Unconfigured
                    is ApiFailure.Offline -> SplashUiState.Offline
                    else -> SplashUiState.Error
                }
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        when (val current = destination) {
            Destination.Splash -> SplashScreen(
                state = splashState,
                onRetry = { reloadToken += 1 },
            )
            is Destination.Welcome -> WelcomeScreen(
                localeTag = localeTag,
                onLocaleChange = onLocaleChange,
                onCreateAccount = { destination = Destination.AccountsGate(current.config) },
                onSignIn = { destination = Destination.AccountsGate(current.config) },
                onGuest = { destination = Destination.GuestGate(current.config) },
                onLegal = { destination = Destination.Legal(current.config) },
            )
            is Destination.AccountsGate -> GateScreen(
                title = context.getString(R.string.gate_accounts_title),
                body = context.getString(R.string.gate_accounts_body),
                onBack = { destination = Destination.Welcome(current.config) },
            )
            is Destination.GuestGate -> GateScreen(
                title = context.getString(R.string.gate_guest_title),
                body = context.getString(R.string.gate_guest_body),
                onBack = { destination = Destination.Welcome(current.config) },
            )
            is Destination.Legal -> GateScreen(
                title = context.getString(R.string.legal_unpublished_title),
                body = context.getString(R.string.legal_unpublished_body),
                onBack = { destination = Destination.Welcome(current.config) },
            )
        }
    }
}
