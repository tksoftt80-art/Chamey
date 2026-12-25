package app.chamey.android.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import app.chamey.android.R
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.CaptionCue
import app.chamey.android.data.MediaApi
import app.chamey.android.data.SoundItem
import app.chamey.android.data.VideoItem
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.components.ChameyTextField
import app.chamey.android.ui.components.ChameyVideoOverlayLayout
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PlayerScreen(
    token: String,
    localeTag: String,
    videoId: String,
    isOwner: Boolean,
    onSound: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = ChameyThemeTokens.colors
    val scope = rememberCoroutineScope()
    var video by remember { mutableStateOf<VideoItem?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var clean by remember { mutableStateOf(false) }
    var captionsOn by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(1f) }
    var editing by remember { mutableStateOf(false) }
    var cueDraft by remember { mutableStateOf("") }
    var actionError by remember { mutableStateOf<String?>(null) }
    val player = remember { ExoPlayer.Builder(context).build().apply { playWhenReady = true } }

    LaunchedEffect(videoId, token) {
        val result = withContext(Dispatchers.IO) {
            runCatching { MediaApi(localeTag = localeTag).video(token, videoId) }
        }
        result.fold(
            onSuccess = {
                video = it
                cueDraft = it.captionCues.joinToString("\n") { cue -> cue.body }
                val url = it.hlsUrl ?: it.dashUrl
                if (!url.isNullOrBlank()) {
                    player.setMediaItem(MediaItem.fromUri(url))
                    player.prepare()
                }
            },
            onFailure = { error = if (it is ApiFailure.Offline) "offline" else "error" },
        )
    }
    LaunchedEffect(speed) { player.playbackParameters = PlaybackParameters(speed) }
    DisposableEffect(Unit) { onDispose { player.release() } }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.canvasImmersive)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { if (player.isPlaying) player.pause() else player.play() },
                    onLongPress = { clean = !clean },
                )
            },
    ) {
        when {
            error == "offline" -> Text(stringResource(R.string.error_offline), color = colors.textPrimary, modifier = Modifier.align(Alignment.Center))
            error != null -> Text(stringResource(R.string.error_generic), color = colors.textPrimary, modifier = Modifier.align(Alignment.Center))
            video == null -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = colors.actionPrimary)
            video?.status != "ready" -> Text(statusText(video!!.status), color = colors.textPrimary, modifier = Modifier.align(Alignment.Center))
            else -> ChameyVideoOverlayLayout(
                video = {
                    AndroidView(
                        factory = { PlayerView(it).apply { this.player = player; useController = false } },
                        modifier = Modifier.fillMaxSize(),
                    )
                },
                rail = {
                    listOf(0.5f, 1f, 1.5f, 2f).forEach { value ->
                        Text(
                            "${value}x",
                            color = if (speed == value) colors.actionPrimary else colors.textPrimary,
                            modifier = Modifier.clickable { speed = value }.padding(ChameyThemeTokens.spacing.s1),
                        )
                    }
                },
                footer = {
                    Text(video!!.caption, color = colors.textPrimary, style = ChameyTypography.body)
                },
            )
        }
        if (!clean && video != null) {
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(colors.canvas.copy(alpha = 0.55f))
                    .padding(ChameyThemeTokens.spacing.s4)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s2),
            ) {
                Text(video!!.caption, color = colors.textPrimary, style = ChameyTypography.body)
                if (captionsOn) {
                    video!!.captionCues.take(3).forEach { Text(it.body, color = colors.textPrimary) }
                }
                video!!.soundId?.let { soundId ->
                    Text(
                        text = stringResource(R.string.sound_pill, video!!.soundTitle ?: "", video!!.soundAuthor ?: ""),
                        color = colors.actionPrimary,
                        modifier = Modifier.clickable { onSound(soundId) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s2)) {
                    listOf(0.5f, 1f, 1.5f, 2f).forEach { value ->
                        Text(
                            "${value}x",
                            color = if (speed == value) colors.actionPrimary else colors.textSecondary,
                            modifier = Modifier.clickable { speed = value }.padding(ChameyThemeTokens.spacing.s2),
                        )
                    }
                }
                Text(stringResource(R.string.clean_frame_hint), color = colors.textMuted, style = ChameyTypography.caption)
                ChameyButton(
                    if (captionsOn) stringResource(R.string.captions_hide) else stringResource(R.string.captions_show),
                    { captionsOn = !captionsOn },
                    Modifier.fillMaxWidth(),
                    ChameyButtonVariant.Secondary,
                )
                if (isOwner) {
                    ChameyButton(stringResource(R.string.captions_edit), { editing = !editing }, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
                }
                if (editing) {
                    ChameyTextField(cueDraft, { cueDraft = it }, stringResource(R.string.captions_edit), singleLine = false)
                    ChameyButton(stringResource(R.string.captions_save), {
                        scope.launch {
                            val cues = cueDraft.lines().filter { it.isNotBlank() }.mapIndexed { index, line ->
                                CaptionCue(index * 1500, index * 1500 + 1400, line)
                            }
                            val updated = withContext(Dispatchers.IO) {
                                runCatching {
                                    MediaApi(localeTag = localeTag).patchCaptions(token, videoId, localeTag.take(2), cues)
                                }.getOrNull()
                            }
                            if (updated != null) {
                                video = updated
                                editing = false
                            } else {
                                actionError = "error"
                            }
                        }
                    }, Modifier.fillMaxWidth())
                }
                ChameyButton(stringResource(R.string.download_signed), {
                    scope.launch {
                        val url = withContext(Dispatchers.IO) {
                            runCatching { MediaApi(localeTag = localeTag).downloadUrl(token, videoId) }.getOrNull()
                        }
                        if (!url.isNullOrBlank()) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } else {
                            actionError = "error"
                        }
                    }
                }, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
                actionError?.let { Text(stringResource(R.string.error_generic), color = colors.actionDanger) }
                ChameyButton(stringResource(R.string.action_back), onBack, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
            }
        }
    }
}

@Composable
fun SoundScreen(
    token: String,
    localeTag: String,
    soundId: String,
    onUse: (SoundItem) -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onBack: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val scope = rememberCoroutineScope()
    var sound by remember { mutableStateOf<SoundItem?>(null) }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    fun reload() {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val api = MediaApi(localeTag = localeTag)
                    api.sound(token, soundId) to api.soundVideos(token, soundId)
                }
            }
            result.fold(
                onSuccess = {
                    sound = it.first
                    videos = it.second
                    error = null
                },
                onFailure = { error = if (it is ApiFailure.Offline) "offline" else "error" },
            )
        }
    }
    LaunchedEffect(soundId, token) { reload() }
    Column(
        Modifier.fillMaxSize().background(colors.canvas).padding(ChameyThemeTokens.spacing.s4),
        verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s3),
    ) {
        when {
            error == "offline" -> Text(stringResource(R.string.error_offline), color = colors.textSecondary)
            error != null -> Text(stringResource(R.string.error_generic), color = colors.textSecondary)
            sound == null -> CircularProgressIndicator(color = colors.actionPrimary)
            else -> {
                Text(sound!!.title, style = ChameyTypography.h1, color = colors.textPrimary)
                Text(sound!!.authorUsername ?: "", color = colors.textSecondary)
                Text(stringResource(R.string.sound_usage, sound!!.usageCount), color = colors.textMuted)
                ChameyButton(
                    if (sound!!.favorited) stringResource(R.string.sound_unfavorite) else stringResource(R.string.sound_favorite),
                    {
                        scope.launch {
                            val updated = withContext(Dispatchers.IO) {
                                runCatching {
                                    MediaApi(localeTag = localeTag).favorite(token, soundId, !sound!!.favorited)
                                }.getOrNull()
                            }
                            if (updated != null) sound = updated
                        }
                    },
                    Modifier.fillMaxWidth(),
                    ChameyButtonVariant.Secondary,
                )
                if (sound!!.reuseAllowed) {
                    ChameyButton(stringResource(R.string.sound_use), { onUse(sound!!) }, Modifier.fillMaxWidth())
                } else {
                    Text(stringResource(R.string.sound_reuse_blocked), color = colors.actionDanger)
                }
                if (videos.isEmpty()) {
                    Text(stringResource(R.string.sound_empty_videos), color = colors.textSecondary)
                } else {
                    videos.forEach { video ->
                        Text(
                            video.caption.ifBlank { video.id },
                            color = colors.textPrimary,
                            modifier = Modifier.clickable { onOpenVideo(video) },
                        )
                    }
                }
            }
        }
        ChameyButton(stringResource(R.string.action_back), onBack, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
    }
}

@Composable
fun FavoritesScreen(
    token: String,
    localeTag: String,
    onOpen: (SoundItem) -> Unit,
    onBack: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    var items by remember { mutableStateOf<List<SoundItem>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(token) {
        val result = withContext(Dispatchers.IO) {
            runCatching { MediaApi(localeTag = localeTag).favorites(token) }
        }
        result.fold(
            onSuccess = { items = it },
            onFailure = { error = if (it is ApiFailure.Offline) "offline" else "error" },
        )
    }
    Column(
        Modifier.fillMaxSize().background(colors.canvas).padding(ChameyThemeTokens.spacing.s4),
        verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s3),
    ) {
        Text(stringResource(R.string.sound_favorites), style = ChameyTypography.h1, color = colors.textPrimary)
        when {
            error == "offline" -> Text(stringResource(R.string.error_offline), color = colors.textSecondary)
            error != null -> Text(stringResource(R.string.error_generic), color = colors.textSecondary)
            items == null -> CircularProgressIndicator(color = colors.actionPrimary)
            items!!.isEmpty() -> Text(stringResource(R.string.sound_favorites_empty), color = colors.textSecondary)
            else -> items!!.forEach { sound ->
                Text(sound.title, color = colors.textPrimary, modifier = Modifier.clickable { onOpen(sound) })
            }
        }
        ChameyButton(stringResource(R.string.action_back), onBack, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
    }
}

@Composable
private fun statusText(status: String): String = stringResource(
    when (status) {
        "uploading" -> R.string.status_uploading
        "processing" -> R.string.status_processing
        "blocked" -> R.string.status_blocked
        "ready" -> R.string.status_ready
        else -> R.string.status_failed
    },
)
