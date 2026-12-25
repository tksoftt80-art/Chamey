package app.chamey.android.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File

data class VideoMeta(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val byteSize: Long,
    val mimeType: String,
)

object VideoProbe {
    fun fromFile(file: File, mimeType: String = "video/mp4"): VideoMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            VideoMeta(
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0,
                byteSize = file.length(),
                mimeType = mimeType,
            )
        } finally {
            retriever.release()
        }
    }

    fun copyUri(context: Context, uri: Uri, destination: File): File {
        context.contentResolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Unable to read selected video")
        return destination
    }
}
