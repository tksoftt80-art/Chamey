package app.chamey.android.auth

import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeParseException
import java.util.Locale

object AuthValidators {
    const val MIN_APP_AGE = 16
    const val PASSWORD_MIN_LENGTH = 10
    const val PASSWORD_MAX_LENGTH = 256

    private val USERNAME_RE = Regex("^[a-z0-9](?:[a-z0-9._]{1,22}[a-z0-9])$")
    private val NAME_RE = Regex("^[\\p{L}][\\p{L}\\s'.-]{0,49}$")
    private val COUNTRY_RE = Regex("^[A-Z]{2}$")
    private val LOCAL_PART_RE = Regex("^[a-z0-9!#\$%&'*+/=?^_`{|}~-]+(?:\\.[a-z0-9!#\$%&'*+/=?^_`{|}~-]+)*$")
    private val DOMAIN_LABEL_RE = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")
    private val TLD_RE = Regex("^(?:[a-z]{2,}|xn--[a-z0-9-]{2,})$")

    fun normalizeEmail(value: String): String {
        return value.trim { it.isWhitespace() || it == '\u00A0' || it == '\u200B' || it == '\uFEFF' }
            .lowercase(Locale.ROOT)
    }

    fun emailIssue(value: String): String? {
        val email = normalizeEmail(value)
        if (email.isEmpty()) return "required"
        return if (isNormalizedEmail(email)) null else "invalid"
    }

    fun isEmail(value: String): Boolean = emailIssue(value) == null

    private fun isNormalizedEmail(email: String): Boolean {
        if (email.length !in 5..254) return false
        if (email.any { it.isWhitespace() || it == '\u00A0' || it == '\u200B' || it == '\uFEFF' }) return false
        val at = email.indexOf('@')
        if (at <= 0 || at != email.lastIndexOf('@') || at == email.lastIndex) return false
        val local = email.substring(0, at)
        val domain = email.substring(at + 1)
        if (!LOCAL_PART_RE.matches(local) || local.startsWith('.') || local.endsWith('.') || local.contains("..")) {
            return false
        }
        if (domain.startsWith('.') || domain.endsWith('.') || domain.contains("..") || !domain.contains('.')) {
            return false
        }
        val labels = domain.split('.')
        if (labels.any { !DOMAIN_LABEL_RE.matches(it) }) return false
        return TLD_RE.matches(labels.last())
    }

    fun isUsername(value: String): Boolean {
        val username = value.trim().lowercase(Locale.ROOT)
        return USERNAME_RE.matches(username) &&
            !username.contains("..") &&
            !username.contains("__")
    }

    fun isName(value: String): Boolean {
        val name = value.trim().replace(Regex("\\s+"), " ")
        return NAME_RE.matches(name)
    }

    fun isCountry(value: String): Boolean = COUNTRY_RE.matches(value.trim().uppercase(Locale.ROOT))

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
