package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.chamey.android.R
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.MediaApi
import app.chamey.android.data.SessionUser
import app.chamey.android.data.VideoItem
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProfileHomeScreen(
    user: SessionUser,
    token: String,
    localeTag: String,
    uploadEnabled: Boolean,
    loggingOut: Boolean,
    onCreate: () -> Unit,
    onDrafts: () -> Unit,
    onFavorites: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val spacing = ChameyThemeTokens.spacing
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload, token) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) {
            runCatching { MediaApi(localeTag = localeTag).myVideos(token).first }
        }
        result.fold(
            onSuccess = {
                videos = it
                loading = false
            },
            onFailure = {
                loading = false
                error = if (it is ApiFailure.Offline) "offline" else "error"
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(spacing.s4),
    ) {
        Text(stringResource(R.string.home_title), style = ChameyTypography.title, color = colors.textPrimary)
        Text("@${user.username}", style = ChameyTypography.body, color = colors.textSecondary)
        Text(
            stringResource(R.string.profile_stats, videos.size),
            style = ChameyTypography.small,
            color = colors.textSecondary,
        )
        ChameyButton(stringResource(R.string.settings_title), onSettings, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
        Spacer(Modifier.height(spacing.s3))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.s2), modifier = Modifier.fillMaxWidth()) {
            ChameyButton(
                label = stringResource(R.string.create_open),
                onClick = onCreate,
                modifier = Modifier.weight(1f),
            )
            ChameyButton(
                label = stringResource(R.string.drafts_title),
                onClick = onDrafts,
                variant = ChameyButtonVariant.Secondary,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(spacing.s2))
        ChameyButton(
            label = stringResource(R.string.sound_favorites),
            onClick = onFavorites,
            variant = ChameyButtonVariant.Ghost,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!uploadEnabled) {
            Text(stringResource(R.string.upload_disabled), color = colors.textMuted, style = ChameyTypography.callout)
        }
        Spacer(Modifier.height(spacing.s3))
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.actionPrimary)
            }
            error == "offline" -> StateMessage(stringResource(R.string.error_offline), onRetry = { reload += 1 })
            error != null -> StateMessage(stringResource(R.string.error_generic), onRetry = { reload += 1 })
            videos.isEmpty() -> StateMessage(stringResource(R.string.profile_empty), onRetry = onCreate)
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(videos, key = { it.id }) { video ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(9f / 16f)
                            .background(colors.surface)
                            .clickable { onOpenVideo(video) },
                    ) {
                        if (!video.coverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = video.coverUrl,
                                contentDescription = video.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(
                            text = statusLabel(video.status),
                            color = colors.textPrimary,
                            style = ChameyTypography.caption,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .background(colors.canvas.copy(alpha = 0.7f))
                                .padding(4.dp),
                        )
                    }
                }
            }
        }
        ChameyButton(
            label = if (loggingOut) stringResource(R.string.auth_submitting) else stringResource(R.string.home_logout),
            onClick = onLogout,
            variant = ChameyButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StateMessage(text: String, onRetry: () -> Unit) {
    val colors = ChameyThemeTokens.colors
    Column(Modifier.fillMaxWidth().padding(ChameyThemeTokens.spacing.s4), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text, color = colors.textSecondary, style = ChameyTypography.body)
        ChameyButton(label = stringResource(R.string.splash_retry), onClick = onRetry, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun statusLabel(status: String): String = stringResource(
    when (status) {
        "uploading" -> R.string.status_uploading
        "processing" -> R.string.status_processing
        "ready" -> R.string.status_ready
        "blocked" -> R.string.status_blocked
        else -> R.string.status_failed
    },
)
