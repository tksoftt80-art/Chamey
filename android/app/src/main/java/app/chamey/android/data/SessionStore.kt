package app.chamey.android.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONObject

data class SessionTokens(
    val accessToken: String,
    val idToken: String,
    val refreshToken: String,
    val expiresAtEpochMs: Long,
)

data class SessionUser(
    val id: String,
    val email: String,
    val username: String,
    val firstName: String,
    val lastName: String,
    val emailVerified: Boolean,
    val ageBand: String,
)

class SessionStore(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "chamey_session",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun save(tokens: SessionTokens, user: SessionUser?) {
        prefs.edit()
            .putString(KEY_ACCESS, tokens.accessToken)
            .putString(KEY_ID, tokens.idToken)
            .putString(KEY_REFRESH, tokens.refreshToken)
            .putLong(KEY_EXPIRES, tokens.expiresAtEpochMs)
            .putString(KEY_USER, user?.let { encodeUser(it) })
            .apply()
    }

    fun tokens(): SessionTokens? {
        val access = prefs.getString(KEY_ACCESS, null) ?: return null
        val id = prefs.getString(KEY_ID, null) ?: return null
        val refresh = prefs.getString(KEY_REFRESH, null) ?: return null
        return SessionTokens(access, id, refresh, prefs.getLong(KEY_EXPIRES, 0L))
    }

    fun user(): SessionUser? {
        val raw = prefs.getString(KEY_USER, null) ?: return null
        return runCatching { decodeUser(JSONObject(raw)) }.getOrNull()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun encodeUser(user: SessionUser): String =
        JSONObject()
            .put("id", user.id)
            .put("email", user.email)
            .put("username", user.username)
            .put("firstName", user.firstName)
            .put("lastName", user.lastName)
            .put("emailVerified", user.emailVerified)
            .put("ageBand", user.ageBand)
            .toString()

    private fun decodeUser(json: JSONObject): SessionUser =
        SessionUser(
            id = json.getString("id"),
            email = json.optString("email"),
            username = json.optString("username"),
            firstName = json.optString("firstName"),
            lastName = json.optString("lastName"),
            emailVerified = json.optBoolean("emailVerified"),
            ageBand = json.optString("ageBand"),
        )

    companion object {
        private const val KEY_ACCESS = "access"
        private const val KEY_ID = "id"
        private const val KEY_REFRESH = "refresh"
        private const val KEY_EXPIRES = "expires"
        private const val KEY_USER = "user"
    }
}
