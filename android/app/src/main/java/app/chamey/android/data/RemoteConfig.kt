package app.chamey.android.data

data class RemoteConfig(
    val minAppVersion: String,
    val applicationId: String,
    val locales: List<String>,
    val fallbackLocale: String,
    val maintenance: Boolean,
    val accountsEnabled: Boolean,
    val feedEnabled: Boolean,
)

class ConfigParseException(message: String) : Exception(message)
