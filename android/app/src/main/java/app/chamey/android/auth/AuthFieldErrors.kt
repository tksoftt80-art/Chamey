package app.chamey.android.auth

import android.content.Context
import app.chamey.android.R
import app.chamey.android.data.ApiFailure

object AuthFieldErrors {
    fun fromDetails(details: List<Pair<String, String>>): Map<String, String> {
        val mapped = linkedMapOf<String, String>()
        for ((field, issue) in details) {
            val normalized = when (field) {
                "termsAccepted", "acceptedTermsVersion" -> "terms"
                "privacyAccepted", "acceptedPrivacyVersion" -> "privacy"
                "declaredCountry" -> "country"
                "newPassword" -> "password"
                else -> field
            }
            if (normalized.isNotBlank() && !mapped.containsKey(normalized)) {
                mapped[normalized] = issue.ifBlank { "invalid" }
            }
        }
        return mapped
    }

    fun message(context: Context, field: String, issue: String, minAge: Int = AuthValidators.MIN_APP_AGE): String {
        return when (field) {
            "firstName", "lastName" -> context.getString(R.string.error_name)
            "username" -> if (issue == "taken") context.getString(R.string.error_username_taken) else context.getString(R.string.error_username)
            "email" -> when (issue) {
                "required" -> context.getString(R.string.error_email_required)
                "taken" -> context.getString(R.string.error_email_taken)
                else -> context.getString(R.string.error_email)
            }
            "password", "newPassword" -> context.getString(R.string.signup_password_rules)
            "confirm" -> context.getString(R.string.error_password_mismatch)
            "country", "declaredCountry" -> context.getString(R.string.error_country)
            "birthDate" -> context.getString(R.string.error_age, minAge)
            "terms", "termsAccepted" -> context.getString(R.string.error_consent)
            "privacy", "privacyAccepted" -> context.getString(R.string.error_consent)
            "login" -> context.getString(R.string.error_required)
            "code" -> context.getString(R.string.verify_code_invalid)
            else -> context.getString(R.string.error_generic)
        }
    }

    fun banner(context: Context, error: Throwable): String? {
        return when (error) {
            is ApiFailure.Offline -> context.getString(R.string.error_offline)
            is ApiFailure.Unconfigured -> context.getString(R.string.splash_unconfigured_title)
            is ApiFailure.Http -> when {
                error.details.isNotEmpty() -> null
                error.code == "EMAIL_NOT_VERIFIED" -> context.getString(R.string.error_email_not_verified)
                error.status >= 500 || error.code == "INTERNAL" || error.code == "UNAVAILABLE" ->
                    context.getString(R.string.error_unavailable)
                else -> error.errorMessage?.takeIf { it.isNotBlank() } ?: context.getString(R.string.error_generic)
            }
            else -> context.getString(R.string.error_generic)
        }
    }
}
