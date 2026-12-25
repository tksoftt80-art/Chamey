package app.chamey.android.auth

data class SignupFormState(
    val step: Int = 1,
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirm: String = "",
    val country: String = "RO",
    val birthDate: String = "",
    val terms: Boolean = false,
    val privacy: Boolean = false,
    val marketing: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
) {
    fun editEmail(next: String): SignupFormState = copy(email = next, fieldErrors = fieldErrors - "email")

    fun goNext(minAge: Int): SignupFormState {
        val errors = SignupSteps.validateStep(
            step, firstName, lastName, username, email, password, confirm, country, birthDate, terms, privacy, minAge,
        )
        return if (errors.isNotEmpty()) copy(fieldErrors = errors) else copy(step = (step + 1).coerceAtMost(3), fieldErrors = emptyMap())
    }

    fun goBack(): SignupFormState = copy(step = (step - 1).coerceAtLeast(1))
}
