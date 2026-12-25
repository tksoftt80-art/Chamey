package app.chamey.android.upload

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import app.chamey.android.R
import app.chamey.android.data.DraftStore
import app.chamey.android.data.MediaApi
import app.chamey.android.data.SessionStore
import org.json.JSONObject
import java.io.File

class UploadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val store = DraftStore(applicationContext)
        val pending = store.pendingUpload() ?: return Result.success()
        val tokens = SessionStore(applicationContext).tokens() ?: return Result.retry()
        val locale = applicationContext.resources.configuration.locales[0]?.language ?: "en"
        val api = MediaApi(localeTag = locale)
        setForeground(foreground("Uploading"))
        return try {
            val file = File(pending.filePath)
            if (!file.exists()) {
                store.clearPendingUpload()
                return Result.failure()
            }
            val (uploaded, remaining) = api.listParts(tokens.idToken, pending.uploadId)
            val uploadedNumbers = uploaded.map { it.partNumber }.toSet()
            remaining.filterNot { uploadedNumbers.contains(it.partNumber) }.forEach { part ->
                val offset = (part.partNumber - 1L) * pending.partSizeBytes
                val length = minOf(pending.partSizeBytes.toLong(), file.length() - offset).toInt()
                api.putPart(part.url, file, offset, length)
            }
            api.completeUpload(
                tokens.idToken,
                pending.uploadId,
                JSONObject()
                    .put("caption", pending.caption)
                    .put("allowSoundReuse", pending.allowSoundReuse)
                    .put("originalVolume", pending.originalVolume)
                    .put("soundVolume", pending.soundVolume)
                    .put("soundId", pending.soundId),
            )
            store.clearPendingUpload()
            ProcessingPollWorker.enqueue(applicationContext, pending.videoId)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun foreground(text: String): ForegroundInfo {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Chamey uploads", NotificationManager.IMPORTANCE_LOW),
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL)
            .setContentTitle(applicationContext.getString(R.string.app_name))
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setOngoing(true)
            .build()
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(42, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(42, notification)
        }
    }

    companion object {
        const val CHANNEL = "chamey_uploads"
        const val UNIQUE = "chamey-upload"
    }
}
