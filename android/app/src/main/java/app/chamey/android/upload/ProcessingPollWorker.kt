package app.chamey.android.upload

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.chamey.android.R
import app.chamey.android.data.MediaApi
import app.chamey.android.data.SessionStore

class ProcessingPollWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val videoId = inputData.getString(KEY_VIDEO) ?: return Result.failure()
        val tokens = SessionStore(applicationContext).tokens() ?: return Result.retry()
        val locale = applicationContext.resources.configuration.locales[0]?.language ?: "en"
        return try {
            val video = MediaApi(localeTag = locale).video(tokens.idToken, videoId)
            when (video.status) {
                "ready", "failed", "blocked" -> {
                    notifyDone(video.status)
                    Result.success()
                }
                else -> Result.retry()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun notifyDone(status: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Chamey processing", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val text = when (status) {
            "ready" -> applicationContext.getString(R.string.processing_ready)
            "blocked" -> applicationContext.getString(R.string.processing_blocked)
            else -> applicationContext.getString(R.string.processing_failed)
        }
        manager.notify(
            43,
            NotificationCompat.Builder(applicationContext, CHANNEL)
                .setContentTitle(applicationContext.getString(R.string.app_name))
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        private const val KEY_VIDEO = "videoId"
        private const val CHANNEL = "chamey_processing"

        fun enqueue(context: Context, videoId: String) {
            val request = OneTimeWorkRequestBuilder<ProcessingPollWorker>()
                .setInputData(workDataOf(KEY_VIDEO to videoId))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "chamey-processing-$videoId",
                ExistingWorkPolicy.KEEP,
                request,
            )
        }
    }
}
