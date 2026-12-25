package app.chamey.android.auth

import app.chamey.android.data.ApiFailure

data class AuthErrorUi(
    val fieldErrors: Map<String, String> = emptyMap(),
    val showBanner: Boolean = false,
    val jumpStep: Int? = null,
)

object AuthErrorPresentation {
    fun fromFailure(failure: Throwable): AuthErrorUi {
        if (failure is ApiFailure.Http && failure.details.isNotEmpty()) {
            val fields = AuthFieldErrors.fromDetails(failure.details)
            val first = fields.keys.firstOrNull()
            return AuthErrorUi(
                fieldErrors = fields,
                showBanner = fields.isEmpty(),
                jumpStep = first?.let { SignupSteps.stepForField(it) },
            )
        }
        return AuthErrorUi(showBanner = true)
    }
}
