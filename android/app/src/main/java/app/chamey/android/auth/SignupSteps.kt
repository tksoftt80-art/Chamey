package app.chamey.android.auth

object SignupSteps {
    fun stepForField(field: String): Int = when (field) {
        "firstName", "lastName", "username", "email" -> 1
        "password", "confirm", "newPassword" -> 2
        else -> 3
    }

    fun validateStep(
        step: Int,
        firstName: String,
        lastName: String,
        username: String,
        email: String,
        password: String,
        confirm: String,
        country: String,
        birthDate: String,
        terms: Boolean,
        privacy: Boolean,
        minAge: Int,
    ): Map<String, String> {
        val errors = linkedMapOf<String, String>()
        if (step == 1) {
            if (!AuthValidators.isName(firstName)) errors["firstName"] = "invalid"
            if (!AuthValidators.isName(lastName)) errors["lastName"] = "invalid"
            if (!AuthValidators.isUsername(username)) errors["username"] = "invalid"
            if (!AuthValidators.isEmail(email)) errors["email"] = "invalid"
        }
        if (step == 2) {
            val passwordIssues = AuthValidators.passwordIssues(password)
            if (passwordIssues.isNotEmpty()) errors["password"] = passwordIssues.first()
            if (password != confirm) errors["confirm"] = "mismatch"
        }
        if (step == 3) {
            if (!AuthValidators.isCountry(country)) errors["country"] = "invalid"
            if (!AuthValidators.isOldEnough(birthDate, minAge)) errors["birthDate"] = "invalid"
            if (!terms) errors["terms"] = "required"
            if (!privacy) errors["privacy"] = "required"
        }
        return errors
    }
}
