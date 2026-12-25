package app.chamey.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.chamey.android.BuildConfig
import app.chamey.android.R
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.AuthSession
import app.chamey.android.data.ChameyApi
import app.chamey.android.data.RemoteConfig
import app.chamey.android.data.SessionStore
import app.chamey.android.data.SessionTokens
import app.chamey.android.data.SessionUser
import app.chamey.android.data.compareSemver
import app.chamey.android.ui.screens.ForgotPasswordScreen
import app.chamey.android.ui.screens.GateScreen
import app.chamey.android.ui.screens.HomeScreen
import app.chamey.android.ui.screens.LegalScreen
import app.chamey.android.ui.screens.LoginScreen
import app.chamey.android.ui.screens.ResetPasswordScreen
import app.chamey.android.ui.screens.SignupScreen
import app.chamey.android.ui.screens.SplashScreen
import app.chamey.android.ui.screens.SplashUiState
import app.chamey.android.ui.screens.VerifyEmailScreen
import app.chamey.android.ui.screens.WelcomeScreen
import app.chamey.android.ui.theme.ChameyThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed class Destination {
    data object Splash : Destination()
    data class Welcome(val config: RemoteConfig) : Destination()
    data class AccountsGate(val config: RemoteConfig) : Destination()
    data class GuestGate(val config: RemoteConfig) : Destination()
    data class Legal(val config: RemoteConfig, val kind: String, val back: Destination) : Destination()
    data class Signup(val config: RemoteConfig) : Destination()
    data class Verify(val config: RemoteConfig, val email: String) : Destination()
    data class Login(val config: RemoteConfig, val message: String? = null) : Destination()
    data class Forgot(val config: RemoteConfig) : Destination()
    data class Reset(val config: RemoteConfig, val email: String) : Destination()
    data class Home(val config: RemoteConfig, val user: SessionUser) : Destination()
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
    var loggingOut by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val sessionStore = remember { SessionStore(context) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reloadToken, localeTag) {
        splashState = SplashUiState.Loading
        destination = Destination.Splash
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val api = ChameyApi(localeTag = localeTag)
                api.health()
                val config = api.config()
                val restored = restoreSession(api, sessionStore)
                config to restored
            }
        }
        result.fold(
            onSuccess = { (config, user) ->
                splashState = when {
                    config.maintenance -> SplashUiState.Maintenance
                    compareSemver(BuildConfig.VERSION_NAME, config.minAppVersion) < 0 -> SplashUiState.ForceUpdate
                    else -> {
                        destination = if (user != null) Destination.Home(config, user) else Destination.Welcome(config)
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
                onCreateAccount = {
                    destination = if (current.config.accountsEnabled) Destination.Signup(current.config) else Destination.AccountsGate(current.config)
                },
                onSignIn = {
                    destination = if (current.config.accountsEnabled) Destination.Login(current.config) else Destination.AccountsGate(current.config)
                },
                onGuest = { destination = Destination.GuestGate(current.config) },
                onLegal = { destination = Destination.Legal(current.config, "terms", current) },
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
            is Destination.Legal -> LegalScreen(
                title = context.getString(if (current.kind == "privacy") R.string.welcome_privacy else R.string.welcome_terms),
                version = if (current.kind == "privacy") current.config.privacyVersion else current.config.termsVersion,
                body = context.getString(if (current.kind == "privacy") R.string.legal_privacy_summary else R.string.legal_terms_summary),
                onBack = { destination = current.back },
            )
            is Destination.Signup -> SignupScreen(
                localeTag = localeTag,
                config = current.config,
                onBack = { destination = Destination.Welcome(current.config) },
                onSignedUp = { email -> destination = Destination.Verify(current.config, email) },
                onOpenTerms = { destination = Destination.Legal(current.config, "terms", current) },
                onOpenPrivacy = { destination = Destination.Legal(current.config, "privacy", current) },
                onGoLogin = { destination = Destination.Login(current.config) },
            )
            is Destination.Verify -> VerifyEmailScreen(
                localeTag = localeTag,
                email = current.email,
                onBack = { destination = Destination.Welcome(current.config) },
                onVerified = { destination = Destination.Login(current.config, context.getString(R.string.verify_success)) },
            )
            is Destination.Login -> LoginScreen(
                localeTag = localeTag,
                infoMessage = current.message,
                onBack = { destination = Destination.Welcome(current.config) },
                onLoggedIn = { session ->
                    persistSession(sessionStore, session)
                    destination = Destination.Home(current.config, session.user)
                },
                onForgot = { destination = Destination.Forgot(current.config) },
                onSignup = { destination = Destination.Signup(current.config) },
                onNeedVerify = { email ->
                    if (email.contains("@")) {
                        destination = Destination.Verify(current.config, email)
                    }
                },
            )
            is Destination.Forgot -> ForgotPasswordScreen(
                localeTag = localeTag,
                onBack = { destination = Destination.Login(current.config) },
                onCodeSent = { email -> destination = Destination.Reset(current.config, email) },
            )
            is Destination.Reset -> ResetPasswordScreen(
                localeTag = localeTag,
                email = current.email,
                onBack = { destination = Destination.Forgot(current.config) },
                onReset = { destination = Destination.Login(current.config, context.getString(R.string.reset_success)) },
            )
            is Destination.Home -> HomeScreen(
                user = current.user,
                loggingOut = loggingOut,
                onLogout = {
                    loggingOut = true
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            val tokens = sessionStore.tokens()
                            if (tokens != null) {
                                runCatching { ChameyApi(localeTag = localeTag).logout(tokens.accessToken) }
                            }
                            sessionStore.clear()
                        }
                        loggingOut = false
                        destination = Destination.Welcome(current.config)
                    }
                },
            )
        }
    }
}

private fun persistSession(store: SessionStore, session: AuthSession) {
    store.save(
        SessionTokens(
            accessToken = session.accessToken,
            idToken = session.idToken,
            refreshToken = session.refreshToken,
            expiresAtEpochMs = System.currentTimeMillis() + session.expiresIn * 1000L,
        ),
        session.user,
    )
}

private fun restoreSession(api: ChameyApi, store: SessionStore): SessionUser? {
    val tokens = store.tokens() ?: return null
    return try {
        val user = api.me(tokens.idToken)
        store.save(tokens, user)
        user
    } catch (error: ApiFailure.Http) {
        if (error.status != 401) {
            return store.user()
        }
        return try {
            val refreshed = api.refresh(tokens.refreshToken)
            val next = SessionTokens(
                accessToken = refreshed.accessToken,
                idToken = refreshed.idToken,
                refreshToken = refreshed.refreshToken,
                expiresAtEpochMs = System.currentTimeMillis() + refreshed.expiresIn * 1000L,
            )
            val user = api.me(next.idToken)
            store.save(next, user)
            user
        } catch (_: Exception) {
            store.clear()
            null
        }
    } catch (_: Exception) {
        store.user()
    }
}
