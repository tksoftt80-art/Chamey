package app.chamey.android.auth

import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeParseException

object AuthValidators {
    const val MIN_APP_AGE = 16
    const val PASSWORD_MIN_LENGTH = 10
    const val PASSWORD_MAX_LENGTH = 256

    private val EMAIL_RE = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val USERNAME_RE = Regex("^[a-z0-9](?:[a-z0-9._]{1,22}[a-z0-9])$")
    private val NAME_RE = Regex("^[\\p{L}][\\p{L}\\s'.-]{0,49}$")
    private val COUNTRY_RE = Regex("^[A-Z]{2}$")

    fun isEmail(value: String): Boolean {
        val email = value.trim().lowercase()
        return email.length in 5..254 && EMAIL_RE.matches(email)
    }

    fun isUsername(value: String): Boolean {
        val username = value.trim().lowercase()
        return USERNAME_RE.matches(username) &&
            !username.contains("..") &&
            !username.contains("__")
    }

    fun isName(value: String): Boolean {
        val name = value.trim().replace(Regex("\\s+"), " ")
        return NAME_RE.matches(name)
    }

    fun isCountry(value: String): Boolean = COUNTRY_RE.matches(value.trim().uppercase())

    fun passwordIssues(password: String): List<String> {
        val issues = mutableListOf<String>()
        if (password.length < PASSWORD_MIN_LENGTH) issues += "too_short"
        if (password.length > PASSWORD_MAX_LENGTH) issues += "too_long"
        if (password != password.trim()) issues += "whitespace"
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
