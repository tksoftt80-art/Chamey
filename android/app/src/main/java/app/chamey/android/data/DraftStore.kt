package app.chamey.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class LocalDraft(
    val id: String,
    val filePath: String,
    val source: String,
    val durationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val caption: String,
    val allowSoundReuse: Boolean,
    val originalVolume: Int,
    val soundVolume: Int,
    val soundId: String?,
    val coverTimeMs: Long,
    val updatedAt: Long,
)

data class PendingUpload(
    val draftId: String,
    val uploadId: String,
    val videoId: String,
    val filePath: String,
    val partSizeBytes: Int,
    val caption: String,
    val allowSoundReuse: Boolean,
    val originalVolume: Int,
    val soundVolume: Int,
    val soundId: String?,
)

class DraftStore(context: Context) {
    private val prefs = context.getSharedPreferences("chamey_drafts", Context.MODE_PRIVATE)
    private val mediaDir = File(context.filesDir, "media").apply { mkdirs() }

    fun mediaDirectory(): File = mediaDir

    fun listDrafts(): List<LocalDraft> {
        val raw = prefs.getString(KEY_DRAFTS, "[]") ?: "[]"
        val array = JSONArray(raw)
        return buildList {
            for (i in 0 until array.length()) add(decodeDraft(array.getJSONObject(i)))
        }.sortedByDescending { it.updatedAt }
    }

    fun getDraft(id: String): LocalDraft? = listDrafts().firstOrNull { it.id == id }

    fun saveDraft(draft: LocalDraft) {
        val next = listDrafts().filterNot { it.id == draft.id } + draft
        persistDrafts(next)
    }

    fun deleteDraft(id: String) {
        val draft = getDraft(id)
        persistDrafts(listDrafts().filterNot { it.id == id })
        draft?.filePath?.let { File(it).delete() }
    }

    fun newDraftFile(extension: String = "mp4"): File =
        File(mediaDir, "${UUID.randomUUID()}.$extension")

    fun savePendingUpload(upload: PendingUpload) {
        prefs.edit().putString(KEY_UPLOAD, encodeUpload(upload).toString()).apply()
    }

    fun pendingUpload(): PendingUpload? {
        val raw = prefs.getString(KEY_UPLOAD, null) ?: return null
        return decodeUpload(JSONObject(raw))
    }

    fun clearPendingUpload() {
        prefs.edit().remove(KEY_UPLOAD).apply()
    }

    private fun persistDrafts(drafts: List<LocalDraft>) {
        val array = JSONArray()
        drafts.forEach { array.put(encodeDraft(it)) }
        prefs.edit().putString(KEY_DRAFTS, array.toString()).apply()
    }

    private fun encodeDraft(draft: LocalDraft) = JSONObject()
        .put("id", draft.id)
        .put("filePath", draft.filePath)
        .put("source", draft.source)
        .put("durationMs", draft.durationMs)
        .put("trimStartMs", draft.trimStartMs)
        .put("trimEndMs", draft.trimEndMs)
        .put("caption", draft.caption)
        .put("allowSoundReuse", draft.allowSoundReuse)
        .put("originalVolume", draft.originalVolume)
        .put("soundVolume", draft.soundVolume)
        .put("soundId", draft.soundId)
        .put("coverTimeMs", draft.coverTimeMs)
        .put("updatedAt", draft.updatedAt)

    private fun decodeDraft(json: JSONObject) = LocalDraft(
        id = json.getString("id"),
        filePath = json.getString("filePath"),
        source = json.optString("source", "import"),
        durationMs = json.optLong("durationMs"),
        trimStartMs = json.optLong("trimStartMs"),
        trimEndMs = json.optLong("trimEndMs"),
        caption = json.optString("caption"),
        allowSoundReuse = json.optBoolean("allowSoundReuse", true),
        originalVolume = json.optInt("originalVolume", 100),
        soundVolume = json.optInt("soundVolume", 100),
        soundId = json.optString("soundId").takeIf { it.isNotBlank() && it != "null" },
        coverTimeMs = json.optLong("coverTimeMs"),
        updatedAt = json.optLong("updatedAt"),
    )

    private fun encodeUpload(upload: PendingUpload) = JSONObject()
        .put("draftId", upload.draftId)
        .put("uploadId", upload.uploadId)
        .put("videoId", upload.videoId)
        .put("filePath", upload.filePath)
        .put("partSizeBytes", upload.partSizeBytes)
        .put("caption", upload.caption)
        .put("allowSoundReuse", upload.allowSoundReuse)
        .put("originalVolume", upload.originalVolume)
        .put("soundVolume", upload.soundVolume)
        .put("soundId", upload.soundId)

    private fun decodeUpload(json: JSONObject) = PendingUpload(
        draftId = json.getString("draftId"),
        uploadId = json.getString("uploadId"),
        videoId = json.getString("videoId"),
        filePath = json.getString("filePath"),
        partSizeBytes = json.optInt("partSizeBytes", 8_388_608),
        caption = json.optString("caption"),
        allowSoundReuse = json.optBoolean("allowSoundReuse", true),
        originalVolume = json.optInt("originalVolume", 100),
        soundVolume = json.optInt("soundVolume", 100),
        soundId = json.optString("soundId").takeIf { it.isNotBlank() && it != "null" },
    )

    companion object {
        private const val KEY_DRAFTS = "drafts"
        private const val KEY_UPLOAD = "pending_upload"
    }
}
