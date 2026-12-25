package app.chamey.android.data

import app.chamey.android.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

data class UploadInit(
    val uploadId: String,
    val videoId: String,
    val partSizeBytes: Int,
    val partCount: Int,
)

data class UploadedPart(val partNumber: Int, val etag: String, val byteSize: Int)

data class RemainingPart(val partNumber: Int, val url: String)

data class VideoItem(
    val id: String,
    val status: String,
    val caption: String,
    val durationMs: Int,
    val hlsUrl: String?,
    val dashUrl: String?,
    val coverUrl: String?,
    val soundId: String?,
    val soundTitle: String?,
    val soundAuthor: String?,
    val soundReuseAllowed: Boolean,
    val captionsVttUrl: String?,
    val captionCues: List<CaptionCue>,
    val failureCode: String?,
)

data class CaptionCue(val startMs: Int, val endMs: Int, val body: String)

data class SoundItem(
    val id: String,
    val title: String,
    val durationMs: Int,
    val usageCount: Int,
    val reuseAllowed: Boolean,
    val reuseBlockedReason: String?,
    val previewUrl: String?,
    val authorUsername: String?,
    val favorited: Boolean,
)

class MediaApi(
    private val baseUrl: String = BuildConfig.CHAMEY_API_BASE_URL,
    private val client: OkHttpClient = defaultClient(),
    private val localeTag: String,
    private val appVersion: String = BuildConfig.VERSION_NAME,
) {
    fun initUpload(
        token: String,
        filename: String,
        mimeType: String,
        byteSize: Long,
        durationMs: Long,
        source: String,
        width: Int?,
        height: Int?,
    ): UploadInit {
        val payload = JSONObject()
            .put("filename", filename)
            .put("mimeType", mimeType)
            .put("byteSize", byteSize)
            .put("durationMs", durationMs)
            .put("source", source)
        if (width != null) payload.put("width", width)
        if (height != null) payload.put("height", height)
        val data = request("POST", "/uploads/init", payload, token).getJSONObject("data")
        return UploadInit(
            uploadId = data.getString("uploadId"),
            videoId = data.getString("videoId"),
            partSizeBytes = data.optInt("partSizeBytes", MediaPartSize),
            partCount = data.optInt("partCount", 1),
        )
    }

    fun listParts(token: String, uploadId: String): Pair<List<UploadedPart>, List<RemainingPart>> {
        val data = request("GET", "/uploads/$uploadId/parts", bearer = token).getJSONObject("data")
        val uploaded = mutableListOf<UploadedPart>()
        val remaining = mutableListOf<RemainingPart>()
        val uploadedJson = data.optJSONArray("uploaded") ?: JSONArray()
        val remainingJson = data.optJSONArray("remaining") ?: JSONArray()
        for (i in 0 until uploadedJson.length()) {
            val item = uploadedJson.getJSONObject(i)
            uploaded += UploadedPart(item.getInt("partNumber"), item.getString("etag"), item.optInt("byteSize"))
        }
        for (i in 0 until remainingJson.length()) {
            val item = remainingJson.getJSONObject(i)
            remaining += RemainingPart(item.getInt("partNumber"), item.getString("url"))
        }
        return uploaded to remaining
    }

    fun putPart(url: String, file: File, offset: Long, length: Int): String {
        val body = object : okhttp3.RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength() = length.toLong()
            override fun writeTo(sink: okio.BufferedSink) {
                file.inputStream().use { input ->
                    input.skip(offset)
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var remaining = length
                    while (remaining > 0) {
                        val read = input.read(buffer, 0, minOf(buffer.size, remaining))
                        if (read <= 0) break
                        sink.write(buffer, 0, read)
                        remaining -= read
                    }
                }
            }
        }
        val response = try {
            client.newCall(Request.Builder().url(url).put(body).build()).execute()
        } catch (_: IOException) {
            throw ApiFailure.Offline
        }
        response.use {
            if (!it.isSuccessful) {
                throw ApiFailure.Http(it.code, "UPLOAD_PART", it.message)
            }
            return it.header("ETag")?.replace("\"", "") ?: throw ApiFailure.InvalidPayload("Missing ETag")
        }
    }

    fun completeUpload(token: String, uploadId: String, payload: JSONObject): JSONObject =
        request("POST", "/uploads/$uploadId/complete", payload, token).getJSONObject("data")

    fun abortUpload(token: String, uploadId: String) {
        request("POST", "/uploads/$uploadId/abort", JSONObject(), token)
    }

    fun myVideos(token: String): Pair<List<VideoItem>, List<JSONObject>> {
        val json = request("GET", "/me/videos", bearer = token)
        val videos = parseVideos(json.optJSONArray("data") ?: JSONArray())
        val notifications = mutableListOf<JSONObject>()
        val notes = json.optJSONArray("notifications") ?: JSONArray()
        for (i in 0 until notes.length()) {
            notifications += notes.getJSONObject(i)
        }
        return videos to notifications
    }

    fun video(token: String, videoId: String): VideoItem =
        parseVideo(request("GET", "/videos/$videoId", bearer = token).getJSONObject("data"))

    fun patchCaptions(token: String, videoId: String, locale: String, cues: List<CaptionCue>): VideoItem {
        val array = JSONArray()
        cues.forEach { cue ->
            array.put(JSONObject().put("startMs", cue.startMs).put("endMs", cue.endMs).put("body", cue.body))
        }
        val data = request(
            "PATCH",
            "/videos/$videoId/captions",
            JSONObject().put("locale", locale).put("cues", array),
            token,
        ).getJSONObject("data")
        return parseVideo(data)
    }

    fun downloadUrl(token: String, videoId: String): String =
        request("GET", "/videos/$videoId/download", bearer = token).getJSONObject("data").getString("url")

    fun sound(token: String, soundId: String): SoundItem =
        parseSound(request("GET", "/sounds/$soundId", bearer = token).getJSONObject("data"))

    fun soundVideos(token: String, soundId: String): List<VideoItem> =
        parseVideos(request("GET", "/sounds/$soundId/videos", bearer = token).optJSONArray("data") ?: JSONArray())

    fun favorite(token: String, soundId: String, favorite: Boolean): SoundItem {
        val method = if (favorite) "POST" else "DELETE"
        return parseSound(request(method, "/sounds/$soundId/favorite", JSONObject(), token).getJSONObject("data"))
    }

    fun favorites(token: String): List<SoundItem> {
        val data = request("GET", "/me/sounds/favorites", bearer = token).optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) add(parseSound(data.getJSONObject(i)))
        }
    }

    private fun parseVideos(array: JSONArray): List<VideoItem> = buildList {
        for (i in 0 until array.length()) add(parseVideo(array.getJSONObject(i)))
    }

    private fun parseVideo(data: JSONObject): VideoItem {
        val playback = data.optJSONObject("playback")
        val sound = data.optJSONObject("sound")
        val captions = data.optJSONObject("captions")
        val cues = mutableListOf<CaptionCue>()
        val cueJson = captions?.optJSONArray("cues") ?: JSONArray()
        for (i in 0 until cueJson.length()) {
            val cue = cueJson.getJSONObject(i)
            cues += CaptionCue(cue.optInt("startMs"), cue.optInt("endMs"), cue.optString("body"))
        }
        return VideoItem(
            id = data.getString("id"),
            status = data.optString("status"),
            caption = data.optString("caption"),
            durationMs = data.optInt("durationMs"),
            hlsUrl = playback?.optString("hlsUrl")?.takeIf { it.isNotBlank() && it != "null" },
            dashUrl = playback?.optString("dashUrl")?.takeIf { it.isNotBlank() && it != "null" },
            coverUrl = playback?.optString("coverUrl")?.takeIf { it.isNotBlank() && it != "null" },
            soundId = sound?.optString("id")?.takeIf { it.isNotBlank() },
            soundTitle = sound?.optString("title"),
            soundAuthor = sound?.optString("authorUsername"),
            soundReuseAllowed = sound?.optBoolean("reuseAllowed") ?: false,
            captionsVttUrl = captions?.optString("vttUrl")?.takeIf { it.isNotBlank() && it != "null" },
            captionCues = cues,
            failureCode = data.optString("failureCode").takeIf { it.isNotBlank() && it != "null" },
        )
    }

    private fun parseSound(data: JSONObject): SoundItem {
        val author = data.optJSONObject("author")
        val viewer = data.optJSONObject("viewer")
        return SoundItem(
            id = data.getString("id"),
            title = data.optString("title"),
            durationMs = data.optInt("durationMs"),
            usageCount = data.optInt("usageCount"),
            reuseAllowed = data.optBoolean("reuseAllowed"),
            reuseBlockedReason = data.optString("reuseBlockedReason").takeIf { it.isNotBlank() && it != "null" },
            previewUrl = data.optString("previewUrl").takeIf { it.isNotBlank() && it != "null" },
            authorUsername = author?.optString("username"),
            favorited = viewer?.optBoolean("favorited") ?: false,
        )
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        bearer: String? = null,
    ): JSONObject {
        val root = normalizedBaseUrl()
        val builder = Request.Builder()
            .url(root + path.removePrefix("/"))
            .header("Accept", "application/json")
            .header("Accept-Language", localeTag)
            .header("X-Request-Id", UUID.randomUUID().toString())
            .header("X-App-Version", appVersion)
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        val payload = (body ?: JSONObject()).toString().toRequestBody(JSON)
        when (method) {
            "POST" -> builder.post(payload)
            "PATCH" -> builder.patch(payload)
            "DELETE" -> builder.delete(payload)
            else -> builder.get()
        }
        val response = try {
            client.newCall(builder.build()).execute()
        } catch (_: IOException) {
            throw ApiFailure.Offline
        }
        response.use {
            val raw = it.body?.string().orEmpty()
            if (!it.isSuccessful) {
                val error = runCatching { JSONObject(raw).getJSONObject("error") }.getOrNull()
                throw ApiFailure.Http(it.code, error?.optString("code"), error?.optString("message"))
            }
            return if (raw.isBlank()) JSONObject() else JSONObject(raw)
        }
    }

    private fun normalizedBaseUrl(): String {
        val trimmed = baseUrl.trim()
        if (trimmed.isEmpty()) throw ApiFailure.Unconfigured
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private const val MediaPartSize = 8_388_608
        private const val DEFAULT_BUFFER_SIZE = 64 * 1024

        fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(120, TimeUnit.SECONDS)
                .build()
    }
}
