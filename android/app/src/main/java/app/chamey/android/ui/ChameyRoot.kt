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
import app.chamey.android.data.DraftStore
import app.chamey.android.data.LocalDraft
import app.chamey.android.data.MediaApi
import app.chamey.android.data.PendingUpload
import app.chamey.android.data.SessionUser
import app.chamey.android.data.SoundItem
import app.chamey.android.data.VideoItem
import app.chamey.android.data.compareSemver
import app.chamey.android.media.MediaLimits
import app.chamey.android.media.VideoProbe
import app.chamey.android.ui.screens.CameraScreen
import app.chamey.android.ui.screens.CreateEntryScreen
import app.chamey.android.ui.screens.DraftsScreen
import app.chamey.android.ui.screens.EditorScreen
import app.chamey.android.ui.screens.FavoritesScreen
import app.chamey.android.ui.screens.ForgotPasswordScreen
import app.chamey.android.ui.screens.GateScreen
import app.chamey.android.ui.screens.LegalScreen
import app.chamey.android.ui.screens.LoginScreen
import app.chamey.android.ui.screens.MainShell
import app.chamey.android.ui.screens.PlayerScreen
import app.chamey.android.ui.screens.SettingsScreen
import app.chamey.android.ThemeMode
import app.chamey.android.ui.screens.ResetPasswordScreen
import app.chamey.android.ui.screens.SignupScreen
import app.chamey.android.ui.screens.SoundScreen
import app.chamey.android.ui.screens.SplashScreen
import app.chamey.android.ui.screens.SplashUiState
import app.chamey.android.ui.screens.UploadProgressScreen
import app.chamey.android.ui.screens.VerifyEmailScreen
import app.chamey.android.ui.screens.WelcomeScreen
import app.chamey.android.designsystem.catalog.DesignSystemCatalogScreen
import app.chamey.android.upload.UploadWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.io.File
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
    data class Create(val config: RemoteConfig, val user: SessionUser, val soundId: String? = null) : Destination()
    data class Camera(val config: RemoteConfig, val user: SessionUser, val soundId: String? = null) : Destination()
    data class Editor(val config: RemoteConfig, val user: SessionUser, val draft: LocalDraft) : Destination()
    data class Drafts(val config: RemoteConfig, val user: SessionUser) : Destination()
    data class Uploading(val config: RemoteConfig, val user: SessionUser, val message: String) : Destination()
    data class Player(val config: RemoteConfig, val user: SessionUser, val video: VideoItem) : Destination()
    data class Sound(val config: RemoteConfig, val user: SessionUser, val soundId: String) : Destination()
    data class Favorites(val config: RemoteConfig, val user: SessionUser) : Destination()
    data class Settings(val config: RemoteConfig, val user: SessionUser) : Destination()
    data class Catalog(val config: RemoteConfig, val user: SessionUser) : Destination()
}

@Composable
fun ChameyRoot(
    localeTag: String,
    themeMode: ThemeMode,
    onLocaleChange: (String) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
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
            is Destination.Home -> MainShell(
                user = current.user,
                token = sessionStore.tokens()?.idToken.orEmpty(),
                localeTag = localeTag,
                uploadEnabled = current.config.uploadEnabled,
                loggingOut = loggingOut,
                onCreate = { destination = Destination.Create(current.config, current.user) },
                onDrafts = { destination = Destination.Drafts(current.config, current.user) },
                onFavorites = { destination = Destination.Favorites(current.config, current.user) },
                onOpenVideo = { video -> destination = Destination.Player(current.config, current.user, video) },
                onSettings = { destination = Destination.Settings(current.config, current.user) },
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
            is Destination.Create -> CreateEntryScreen(
                onCamera = { destination = Destination.Camera(current.config, current.user, current.soundId) },
                onImported = { draft ->
                    DraftStore(context).saveDraft(draft)
                    destination = Destination.Editor(current.config, current.user, draft)
                },
                onDrafts = { destination = Destination.Drafts(current.config, current.user) },
                onBack = { destination = Destination.Home(current.config, current.user) },
            )
            is Destination.Camera -> CameraScreen(
                preselectedSoundId = current.soundId,
                onCaptured = { draft ->
                    DraftStore(context).saveDraft(draft)
                    destination = Destination.Editor(current.config, current.user, draft)
                },
                onBack = { destination = Destination.Create(current.config, current.user, current.soundId) },
            )
            is Destination.Editor -> EditorScreen(
                draft = current.draft,
                onSave = { draft ->
                    DraftStore(context).saveDraft(draft)
                    destination = Destination.Drafts(current.config, current.user)
                },
                onPublish = { draft ->
                    DraftStore(context).saveDraft(draft)
                    destination = Destination.Uploading(current.config, current.user, context.getString(R.string.upload_starting))
                    scope.launch {
                        val message = withContext(Dispatchers.IO) {
                            runCatching {
                                startUpload(context, localeTag, sessionStore, draft)
                            }.exceptionOrNull()?.let { error ->
                                if (error is ApiFailure.Offline) context.getString(R.string.error_offline)
                                else error.message ?: context.getString(R.string.error_generic)
                            } ?: context.getString(R.string.upload_background)
                        }
                        destination = Destination.Uploading(current.config, current.user, message)
                    }
                },
                onBack = { destination = Destination.Home(current.config, current.user) },
            )
            is Destination.Drafts -> DraftsScreen(
                drafts = DraftStore(context).listDrafts(),
                onOpen = { destination = Destination.Editor(current.config, current.user, it) },
                onDelete = {
                    DraftStore(context).deleteDraft(it.id)
                    destination = Destination.Drafts(current.config, current.user)
                },
                onBack = { destination = Destination.Home(current.config, current.user) },
            )
            is Destination.Uploading -> UploadProgressScreen(
                message = current.message,
                onLeave = { destination = Destination.Home(current.config, current.user) },
            )
            is Destination.Player -> PlayerScreen(
                token = sessionStore.tokens()?.idToken.orEmpty(),
                localeTag = localeTag,
                videoId = current.video.id,
                isOwner = true,
                onSound = { soundId -> destination = Destination.Sound(current.config, current.user, soundId) },
                onBack = { destination = Destination.Home(current.config, current.user) },
            )
            is Destination.Sound -> SoundScreen(
                token = sessionStore.tokens()?.idToken.orEmpty(),
                localeTag = localeTag,
                soundId = current.soundId,
                onUse = { sound: SoundItem -> destination = Destination.Create(current.config, current.user, sound.id) },
                onOpenVideo = { video -> destination = Destination.Player(current.config, current.user, video) },
                onBack = { destination = Destination.Home(current.config, current.user) },
            )
            is Destination.Favorites -> FavoritesScreen(
                token = sessionStore.tokens()?.idToken.orEmpty(),
                localeTag = localeTag,
                onOpen = { sound -> destination = Destination.Sound(current.config, current.user, sound.id) },
                onBack = { destination = Destination.Home(current.config, current.user) },
            )
            is Destination.Settings -> SettingsScreen(
                user = current.user,
                localeTag = localeTag,
                themeMode = themeMode,
                loggingOut = loggingOut,
                onThemeChange = onThemeChange,
                onLocaleChange = onLocaleChange,
                onLegal = { kind -> destination = Destination.Legal(current.config, kind, current) },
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
                onBack = { destination = Destination.Home(current.config, current.user) },
                onOpenCatalog = if (BuildConfig.DEBUG) {
                    { destination = Destination.Catalog(current.config, current.user) }
                } else {
                    null
                },
            )
            is Destination.Catalog -> {
                if (BuildConfig.DEBUG) {
                    DesignSystemCatalogScreen(
                        onBack = { destination = Destination.Settings(current.config, current.user) },
                    )
                } else {
                    MainShell(
                        user = current.user,
                        token = sessionStore.tokens()?.idToken.orEmpty(),
                        localeTag = localeTag,
                        uploadEnabled = current.config.uploadEnabled,
                        loggingOut = loggingOut,
                        onCreate = { destination = Destination.Create(current.config, current.user) },
                        onDrafts = { destination = Destination.Drafts(current.config, current.user) },
                        onFavorites = { destination = Destination.Favorites(current.config, current.user) },
                        onOpenVideo = { video -> destination = Destination.Player(current.config, current.user, video) },
                        onSettings = { destination = Destination.Settings(current.config, current.user) },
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
    }
}

private fun startUpload(
    context: android.content.Context,
    localeTag: String,
    sessionStore: SessionStore,
    draft: LocalDraft,
): String {
    val token = sessionStore.tokens()?.idToken ?: error("unauthenticated")
    val file = File(draft.filePath)
    val meta = VideoProbe.fromFile(file)
    val duration = (draft.trimEndMs - draft.trimStartMs).coerceAtLeast(1L)
    if (draft.source == "in_app") {
        MediaLimits.cameraViolation(duration)?.let { error(it) }
    } else {
        MediaLimits.importViolation(duration, meta.byteSize)?.let { error(it) }
    }
    val api = MediaApi(localeTag = localeTag)
    val init = api.initUpload(
        token = token,
        filename = file.name,
        mimeType = "video/mp4",
        byteSize = file.length(),
        durationMs = duration,
        source = draft.source,
        width = meta.width.takeIf { it > 0 },
        height = meta.height.takeIf { it > 0 },
    )
    DraftStore(context).savePendingUpload(
        PendingUpload(
            draftId = draft.id,
            uploadId = init.uploadId,
            videoId = init.videoId,
            filePath = draft.filePath,
            partSizeBytes = init.partSizeBytes,
            caption = draft.caption,
            allowSoundReuse = draft.allowSoundReuse,
            originalVolume = draft.originalVolume,
            soundVolume = draft.soundVolume,
            soundId = draft.soundId,
        ),
    )
    WorkManager.getInstance(context).enqueueUniqueWork(
        UploadWorker.UNIQUE,
        ExistingWorkPolicy.REPLACE,
        OneTimeWorkRequestBuilder<UploadWorker>().build(),
    )
    return init.videoId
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
