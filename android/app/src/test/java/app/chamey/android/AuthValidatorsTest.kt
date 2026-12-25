package app.chamey.android

import app.chamey.android.auth.AuthValidators
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AuthValidatorsTest {
    @Test
    fun rejectsUnderSixteen() {
        assertFalse(AuthValidators.isOldEnough("2011-12-26", 16, LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun acceptsSixteenthBirthday() {
        assertTrue(AuthValidators.isOldEnough("2010-12-25", 16, LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun passwordRequiresCognitoRules() {
        assertTrue(AuthValidators.passwordIssues("short1").isNotEmpty())
        assertTrue(AuthValidators.passwordIssues("ParolaLunga1").isEmpty())
    }
}
