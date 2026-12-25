package app.chamey.android.data

import app.chamey.android.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed class ApiFailure : Exception() {
    data object Unconfigured : ApiFailure()
    data object Offline : ApiFailure()
    data class Http(val status: Int, val code: String?) : ApiFailure()
    data class InvalidPayload(override val message: String) : ApiFailure()
}

class ChameyApi(
    private val baseUrl: String = BuildConfig.CHAMEY_API_BASE_URL,
    private val client: OkHttpClient = defaultClient(),
    private val localeTag: String,
    private val appVersion: String = BuildConfig.VERSION_NAME,
) {
    fun health(): JSONObject = getJson("/health")

    fun config(): RemoteConfig {
        val data = getJson("/config").getJSONObject("data")
        return parseConfig(data)
    }

    private fun getJson(path: String): JSONObject {
        val root = normalizedBaseUrl()
        val requestId = UUID.randomUUID().toString()
        val request = Request.Builder()
            .url(root + path.removePrefix("/"))
            .header("Accept", "application/json")
            .header("Accept-Language", localeTag)
            .header("X-Request-Id", requestId)
            .header("X-App-Version", appVersion)
            .get()
            .build()

        val response = try {
            client.newCall(request).execute()
        } catch (_: IOException) {
            throw ApiFailure.Offline
        }

        response.use {
            val body = it.body?.string().orEmpty()
            if (!it.isSuccessful) {
                val code = runCatching { JSONObject(body).getJSONObject("error").optString("code") }.getOrNull()
                throw ApiFailure.Http(it.code, code)
            }
            return try {
                JSONObject(body)
            } catch (_: Exception) {
                throw ApiFailure.InvalidPayload("Response is not JSON")
            }
        }
    }

    private fun normalizedBaseUrl(): String {
        val trimmed = baseUrl.trim()
        if (trimmed.isEmpty()) {
            throw ApiFailure.Unconfigured
        }
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    companion object {
        fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()

        fun parseConfig(data: JSONObject): RemoteConfig {
            val applicationId = data.optString("applicationId")
            if (applicationId != "app.chamey.android") {
                throw ApiFailure.InvalidPayload("Unexpected applicationId")
            }
            val localesJson = data.getJSONObject("locales")
            val enabled = localesJson.getJSONArray("enabled")
            val locales = buildList {
                for (i in 0 until enabled.length()) {
                    add(enabled.getString(i))
                }
            }
            val flags = data.getJSONObject("featureFlags")
            return RemoteConfig(
                minAppVersion = data.getString("minAppVersion"),
                applicationId = applicationId,
                locales = locales,
                fallbackLocale = localesJson.optString("fallback", "en"),
                maintenance = flags.optBoolean("maintenance", false),
                accountsEnabled = flags.optBoolean("accounts", false),
                feedEnabled = flags.optBoolean("feed", false),
            )
        }
    }
}

fun compareSemver(left: String, right: String): Int {
    val a = left.split(".").map { it.toIntOrNull() ?: 0 }
    val b = right.split(".").map { it.toIntOrNull() ?: 0 }
    val size = maxOf(a.size, b.size)
    for (i in 0 until size) {
        val delta = (a.getOrElse(i) { 0 }) - (b.getOrElse(i) { 0 })
        if (delta != 0) {
            return delta
        }
    }
    return 0
}
