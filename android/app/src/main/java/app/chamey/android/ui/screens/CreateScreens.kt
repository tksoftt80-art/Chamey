package app.chamey.android.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.chamey.android.R
import app.chamey.android.data.DraftStore
import app.chamey.android.data.LocalDraft
import app.chamey.android.media.MediaLimits
import app.chamey.android.media.VideoProbe
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.components.ChameyTextField
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun CreateEntryScreen(
    onCamera: () -> Unit,
    onImported: (LocalDraft) -> Unit,
    onDrafts: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = ChameyThemeTokens.colors
    val spacing = ChameyThemeTokens.spacing
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val store = DraftStore(context)
            val file = store.newDraftFile()
            VideoProbe.copyUri(context, uri, file)
            val mime = context.contentResolver.getType(uri) ?: "video/mp4"
            val meta = VideoProbe.fromFile(file, mime)
            val violation = MediaLimits.importViolation(meta.durationMs, meta.byteSize)
            if (violation != null) {
                file.delete()
                error = violation
            } else {
                onImported(
                    LocalDraft(
                        id = UUID.randomUUID().toString(),
                        filePath = file.absolutePath,
                        source = "import",
                        durationMs = meta.durationMs,
                        trimStartMs = 0,
                        trimEndMs = meta.durationMs,
                        caption = "",
                        allowSoundReuse = true,
                        originalVolume = 100,
                        soundVolume = 100,
                        soundId = null,
                        coverTimeMs = 0,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }
        }.onFailure { error = "invalid" }
    }

    Column(
        Modifier.fillMaxSize().background(colors.canvas).padding(spacing.s6),
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
    ) {
        Text(stringResource(R.string.create_title), style = ChameyTypography.h1, color = colors.textPrimary)
        ChameyButton(stringResource(R.string.create_camera), onCamera, Modifier.fillMaxWidth())
        ChameyButton(stringResource(R.string.create_import), { picker.launch("video/*") }, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
        ChameyButton(stringResource(R.string.drafts_title), onDrafts, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
        error?.let {
            Text(
                text = when (it) {
                    "import_max_1_hour" -> stringResource(R.string.limit_import_duration)
                    "import_max_8_gb" -> stringResource(R.string.limit_import_size)
                    else -> stringResource(R.string.error_generic)
                },
                color = colors.actionDanger,
            )
        }
        ChameyButton(stringResource(R.string.action_back), onBack, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
    }
}

@Composable
fun CameraScreen(
    preselectedSoundId: String?,
    onCaptured: (LocalDraft) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = ChameyThemeTokens.colors
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        granted = result.values.all { it }
    }
    LaunchedEffect(Unit) {
        if (!granted) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    var recording by remember { mutableStateOf<Recording?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var error by remember { mutableStateOf<String?>(null) }
    val outputFile = remember { DraftStore(context).newDraftFile() }

    LaunchedEffect(recording) {
        elapsed = 0
        while (recording != null) {
            delay(250)
            elapsed += 250
            if (elapsed >= MediaLimits.IN_APP_MAX_DURATION_MS) {
                recording?.stop()
            }
        }
    }

    Column(Modifier.fillMaxSize().background(colors.canvasImmersive)) {
        if (!granted) {
            Column(Modifier.padding(ChameyThemeTokens.spacing.s6), verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s3)) {
                Text(stringResource(R.string.camera_permission), color = colors.textPrimary)
                ChameyButton(stringResource(R.string.splash_retry), {
                    permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                }, Modifier.fillMaxWidth())
                ChameyButton(stringResource(R.string.action_back), onBack, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
            }
            return
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PreviewView(ctx).also { previewView ->
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            val provider = providerFuture.get()
                            val preview = androidx.camera.core.Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
                            val capture = VideoCapture.withOutput(recorder)
                            videoCapture = capture
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                        }, ContextCompat.getMainExecutor(ctx))
                    }
                },
            )
            Text(
                text = formatMs(elapsed) + " / 08:00",
                color = colors.textPrimary,
                modifier = Modifier.align(Alignment.TopCenter).padding(ChameyThemeTokens.spacing.s4),
            )
        }
        error?.let { Text(it, color = colors.actionDanger, modifier = Modifier.padding(ChameyThemeTokens.spacing.s3)) }
        Row(
            Modifier.fillMaxWidth().padding(ChameyThemeTokens.spacing.s4),
            horizontalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s2),
        ) {
            ChameyButton(
                label = if (recording == null) stringResource(R.string.camera_record) else stringResource(R.string.camera_stop),
                onClick = {
                    val capture = videoCapture ?: return@ChameyButton
                    val current = recording
                    if (current != null) {
                        current.stop()
                    } else {
                        val pending = capture.output
                            .prepareRecording(context, FileOutputOptions.Builder(outputFile).build())
                            .withAudioEnabled()
                            .start(ContextCompat.getMainExecutor(context)) { event ->
                                if (event is VideoRecordEvent.Finalize) {
                                    recording = null
                                    if (event.hasError()) {
                                        error = context.getString(R.string.error_generic)
                                    } else {
                                        val meta = VideoProbe.fromFile(outputFile)
                                        val duration = meta.durationMs.coerceAtMost(MediaLimits.IN_APP_MAX_DURATION_MS)
                                        onCaptured(
                                            LocalDraft(
                                                id = UUID.randomUUID().toString(),
                                                filePath = outputFile.absolutePath,
                                                source = "in_app",
                                                durationMs = duration,
                                                trimStartMs = 0,
                                                trimEndMs = duration,
                                                caption = "",
                                                allowSoundReuse = true,
                                                originalVolume = if (preselectedSoundId == null) 100 else 0,
                                                soundVolume = 100,
                                                soundId = preselectedSoundId,
                                                coverTimeMs = 0,
                                                updatedAt = System.currentTimeMillis(),
                                            ),
                                        )
                                    }
                                }
                            }
                        recording = pending
                    }
                },
                modifier = Modifier.weight(1f),
            )
            ChameyButton(stringResource(R.string.action_back), onBack, Modifier.weight(1f), ChameyButtonVariant.Secondary)
        }
    }

    DisposableEffect(Unit) {
        onDispose { recording?.stop() }
    }
}

@Composable
fun EditorScreen(
    draft: LocalDraft,
    onSave: (LocalDraft) -> Unit,
    onPublish: (LocalDraft) -> Unit,
    onBack: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val spacing = ChameyThemeTokens.spacing
    var caption by remember { mutableStateOf(draft.caption) }
    var trimStart by remember { mutableStateOf(draft.trimStartMs.toFloat()) }
    var trimEnd by remember { mutableStateOf(draft.trimEndMs.toFloat().coerceAtLeast(1f)) }
    var cover by remember { mutableStateOf(draft.coverTimeMs.toFloat()) }
    var originalVolume by remember { mutableStateOf(draft.originalVolume.toFloat()) }
    var soundVolume by remember { mutableStateOf(draft.soundVolume.toFloat()) }
    var allowReuse by remember { mutableStateOf(draft.allowSoundReuse) }
    val duration = draft.durationMs.toFloat().coerceAtLeast(1f)

    fun current() = draft.copy(
        caption = caption,
        trimStartMs = trimStart.toLong(),
        trimEndMs = trimEnd.toLong().coerceAtLeast(trimStart.toLong() + 500),
        coverTimeMs = cover.toLong(),
        originalVolume = originalVolume.toInt(),
        soundVolume = soundVolume.toInt(),
        allowSoundReuse = allowReuse,
        updatedAt = System.currentTimeMillis(),
    )

    Column(
        Modifier.fillMaxSize().background(colors.canvas).padding(spacing.s4),
        verticalArrangement = Arrangement.spacedBy(spacing.s2),
    ) {
        Text(stringResource(R.string.editor_title), style = ChameyTypography.h1, color = colors.textPrimary)
        Text(stringResource(R.string.editor_trim), color = colors.textSecondary)
        Slider(value = trimStart, onValueChange = { trimStart = it.coerceAtMost(trimEnd - 500f) }, valueRange = 0f..duration)
        Slider(value = trimEnd, onValueChange = { trimEnd = it.coerceAtLeast(trimStart + 500f) }, valueRange = 0f..duration)
        Text(stringResource(R.string.editor_cover), color = colors.textSecondary)
        Slider(value = cover, onValueChange = { cover = it }, valueRange = 0f..duration)
        ChameyTextField(caption, { caption = it.take(2200) }, stringResource(R.string.editor_caption), singleLine = false)
        Text(stringResource(R.string.editor_original_volume, originalVolume.toInt()), color = colors.textSecondary)
        Slider(value = originalVolume, onValueChange = { originalVolume = it }, valueRange = 0f..100f)
        Text(stringResource(R.string.editor_sound_volume, soundVolume.toInt()), color = colors.textSecondary)
        Slider(value = soundVolume, onValueChange = { soundVolume = it }, valueRange = 0f..100f)
        if (!draft.soundId.isNullOrBlank()) {
            Text(stringResource(R.string.editor_sound_selected, draft.soundId), color = colors.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.editor_allow_reuse), color = colors.textPrimary, modifier = Modifier.weight(1f))
            Switch(checked = allowReuse, onCheckedChange = { allowReuse = it })
        }
        Spacer(Modifier.height(spacing.s2))
        ChameyButton(stringResource(R.string.editor_save_draft), { onSave(current()) }, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
        ChameyButton(stringResource(R.string.editor_publish), { onPublish(current()) }, Modifier.fillMaxWidth())
        ChameyButton(stringResource(R.string.action_back), onBack, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
    }
}

@Composable
fun DraftsScreen(
    drafts: List<LocalDraft>,
    onOpen: (LocalDraft) -> Unit,
    onDelete: (LocalDraft) -> Unit,
    onBack: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    Column(
        Modifier.fillMaxSize().background(colors.canvas).padding(ChameyThemeTokens.spacing.s4),
        verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s3),
    ) {
        Text(stringResource(R.string.drafts_title), style = ChameyTypography.h1, color = colors.textPrimary)
        if (drafts.isEmpty()) {
            Text(stringResource(R.string.drafts_empty), color = colors.textSecondary)
        } else {
            drafts.forEach { draft ->
                Column(Modifier.fillMaxWidth().background(colors.surface).padding(ChameyThemeTokens.spacing.s3)) {
                    Text(draft.caption.ifBlank { draft.source }, color = colors.textPrimary)
                    Text(formatMs(draft.durationMs), color = colors.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s2)) {
                        ChameyButton(stringResource(R.string.drafts_resume), { onOpen(draft) }, Modifier.weight(1f))
                        ChameyButton(stringResource(R.string.drafts_delete), { onDelete(draft) }, Modifier.weight(1f), ChameyButtonVariant.Secondary)
                    }
                }
            }
        }
        ChameyButton(stringResource(R.string.action_back), onBack, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
    }
}

@Composable
fun UploadProgressScreen(
    message: String,
    onLeave: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    Column(
        Modifier.fillMaxSize().background(colors.canvas).padding(ChameyThemeTokens.spacing.s6),
        verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s3),
    ) {
        Text(stringResource(R.string.upload_title), style = ChameyTypography.h1, color = colors.textPrimary)
        Text(message, color = colors.textSecondary)
        Text(stringResource(R.string.upload_can_leave), color = colors.textMuted)
        ChameyButton(stringResource(R.string.upload_leave), onLeave, Modifier.fillMaxWidth())
    }
}

private fun formatMs(ms: Long): String {
    val total = (ms / 1000).toInt()
    return "%02d:%02d".format(total / 60, total % 60)
}
