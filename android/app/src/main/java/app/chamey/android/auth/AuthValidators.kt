package app.chamey.android.auth

import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeParseException

object AuthValidators {
    const val MIN_APP_AGE = 16
    const val PASSWORD_MIN_LENGTH = 10

    fun isEmail(value: String): Boolean {
        val email = value.trim()
        return email.contains("@") && email.contains(".") && email.length in 5..254
    }

    fun isUsername(value: String): Boolean {
        val username = value.trim().lowercase()
        return username.matches(Regex("^[a-z0-9](?:[a-z0-9._]{1,22}[a-z0-9])$")) &&
            !username.contains("..") &&
            !username.contains("__")
    }

    fun isName(value: String): Boolean {
        val name = value.trim()
        return name.length in 1..50
    }

    fun passwordIssues(password: String): List<String> {
        val issues = mutableListOf<String>()
        if (password.length < PASSWORD_MIN_LENGTH) issues += "too_short"
        if (!password.any { it.isLowerCase() }) issues += "missing_lowercase"
        if (!password.any { it.isDigit() }) issues += "missing_digit"
        return issues
    }

    fun ageYears(isoDate: String, today: LocalDate = LocalDate.now()): Int? {
        return try {
            val birth = LocalDate.parse(isoDate)
            if (birth.isAfter(today)) return null
            Period.between(birth, today).years
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun isOldEnough(isoDate: String, minAge: Int = MIN_APP_AGE, today: LocalDate = LocalDate.now()): Boolean {
        val age = ageYears(isoDate, today) ?: return false
        return age in minAge..119
    }
}
