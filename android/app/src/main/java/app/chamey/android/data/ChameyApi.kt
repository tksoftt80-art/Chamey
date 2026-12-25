package app.chamey.android.data

import app.chamey.android.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed class ApiFailure : Exception() {
    data object Unconfigured : ApiFailure()
    data object Offline : ApiFailure()
    data class Http(
        val status: Int,
        val code: String?,
        val errorMessage: String?,
        val details: List<Pair<String, String>> = emptyList(),
    ) : ApiFailure()
    data class InvalidPayload(override val message: String) : ApiFailure()
}

data class AuthSession(
    val accessToken: String,
    val idToken: String,
    val refreshToken: String,
    val expiresIn: Int,
    val user: SessionUser,
)

class ChameyApi(
    private val baseUrl: String = BuildConfig.CHAMEY_API_BASE_URL,
    private val client: OkHttpClient = defaultClient(),
    private val localeTag: String,
    private val appVersion: String = BuildConfig.VERSION_NAME,
) {
    fun health(): JSONObject = request("GET", "/health")

    fun config(): RemoteConfig {
        val data = request("GET", "/config").getJSONObject("data")
        return parseConfig(data)
    }

    fun signup(payload: JSONObject): JSONObject = request("POST", "/auth/signup", payload).getJSONObject("data")

    fun verifyEmail(email: String, code: String): JSONObject =
        request("POST", "/auth/verify-email", JSONObject().put("email", email).put("code", code)).getJSONObject("data")

    fun resendVerification(email: String): JSONObject =
        request("POST", "/auth/resend-verification", JSONObject().put("email", email)).getJSONObject("data")

    fun login(login: String, password: String): AuthSession {
        val data = request(
            "POST",
            "/auth/login",
            JSONObject().put("login", login).put("password", password),
        ).getJSONObject("data")
        return parseSession(data)
    }

    fun refresh(refreshToken: String): AuthSession {
        val data = request(
            "POST",
            "/auth/refresh",
            JSONObject().put("refreshToken", refreshToken),
        ).getJSONObject("data")
        val user = SessionUser("", "", "", "", "", true, "")
        return AuthSession(
            accessToken = data.getString("accessToken"),
            idToken = data.getString("idToken"),
            refreshToken = data.optString("refreshToken", refreshToken),
            expiresIn = data.optInt("expiresIn", 3600),
            user = user,
        )
    }

    fun logout(accessToken: String) {
        request("POST", "/auth/logout", JSONObject(), accessToken)
    }

    fun forgotPassword(email: String) {
        request("POST", "/auth/forgot-password", JSONObject().put("email", email))
    }

    fun resetPassword(email: String, code: String, newPassword: String) {
        request(
            "POST",
            "/auth/reset-password",
            JSONObject().put("email", email).put("code", code).put("newPassword", newPassword),
        )
    }

    fun me(idToken: String): SessionUser {
        val data = request("GET", "/me", bearer = idToken).getJSONObject("data")
        return SessionUser(
            id = data.getString("id"),
            email = data.optString("email"),
            username = data.optString("username"),
            firstName = data.optString("firstName"),
            lastName = data.optString("lastName"),
            emailVerified = data.optBoolean("emailVerified"),
            ageBand = data.optString("ageBand"),
        )
    }

    private fun parseSession(data: JSONObject): AuthSession {
        val userJson = data.getJSONObject("user")
        return AuthSession(
            accessToken = data.getString("accessToken"),
            idToken = data.getString("idToken"),
            refreshToken = data.getString("refreshToken"),
            expiresIn = data.optInt("expiresIn", 3600),
            user = SessionUser(
                id = userJson.getString("id"),
                email = userJson.optString("email"),
                username = userJson.optString("username"),
                firstName = userJson.optString("firstName"),
                lastName = userJson.optString("lastName"),
                emailVerified = userJson.optBoolean("emailVerified", true),
                ageBand = userJson.optString("ageBand"),
            ),
        )
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        bearer: String? = null,
    ): JSONObject {
        val root = normalizedBaseUrl()
        val requestId = UUID.randomUUID().toString()
        val builder = Request.Builder()
            .url(root + path.removePrefix("/"))
            .header("Accept", "application/json")
            .header("Accept-Language", localeTag)
            .header("X-Request-Id", requestId)
            .header("X-App-Version", appVersion)
        if (!bearer.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $bearer")
        }
        if (method == "POST") {
            val payload = (body ?: JSONObject()).toString()
            builder.post(payload.toRequestBody(JSON))
        } else {
            builder.get()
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
                val details = mutableListOf<Pair<String, String>>()
                val detailsJson = error?.optJSONArray("details")
                if (detailsJson != null) {
                    for (i in 0 until detailsJson.length()) {
                        val item = detailsJson.optJSONObject(i) ?: continue
                        details += item.optString("field") to item.optString("issue")
                    }
                }
                throw ApiFailure.Http(
                    status = it.code,
                    code = error?.optString("code"),
                    errorMessage = error?.optString("message"),
                    details = details,
                )
            }
            if (raw.isBlank()) {
                return JSONObject()
            }
            return try {
                JSONObject(raw)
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
        private val JSON = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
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
            val legal = data.optJSONObject("legal")
            val auth = data.optJSONObject("auth")
            return RemoteConfig(
                minAppVersion = data.getString("minAppVersion"),
                applicationId = applicationId,
                locales = locales,
                fallbackLocale = localesJson.optString("fallback", "en"),
                maintenance = flags.optBoolean("maintenance", false),
                accountsEnabled = flags.optBoolean("accounts", false),
                feedEnabled = flags.optBoolean("feed", false),
                uploadEnabled = flags.optBoolean("upload", false),
                termsVersion = legal?.optString("termsVersion").orEmpty().ifBlank { "2026-12-01" },
                privacyVersion = legal?.optString("privacyVersion").orEmpty().ifBlank { "2026-12-01" },
                minAppAge = auth?.optInt("minAppAge", 16) ?: 16,
                passwordMinLength = auth?.optInt("passwordMinLength", 10) ?: 10,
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
