package app.chamey.android

import app.chamey.android.auth.AuthFieldErrors
import app.chamey.android.auth.AuthValidators
import app.chamey.android.ui.screens.validateSignupFields
import org.junit.Assert.assertEquals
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
        assertTrue(AuthValidators.passwordIssues(" ParolaLunga1").contains("whitespace"))
        assertTrue(AuthValidators.passwordIssues("ParolaLunga1 ").contains("whitespace"))
        assertTrue(AuthValidators.passwordIssues("a".repeat(257) + "1").contains("too_long"))
    }

    @Test
    fun acceptsOwnerSignupPayload() {
        val errors = validateSignupFields(
            firstName = "Tudor",
            lastName = "Soft",
            username = "tksoft80",
            email = "tksoft80@gmail.com",
            password = "ParolaLunga1",
            confirm = "ParolaLunga1",
            country = "RO",
            birthDate = "2002-12-25",
            terms = true,
            privacy = true,
            minAge = 16,
        )
        assertTrue(errors.isEmpty())
        assertTrue(AuthValidators.isEmail("tksoft80@gmail.com"))
        assertTrue(AuthValidators.isName("Tudor"))
    }

    @Test
    fun rejectsInvalidSignupFields() {
        val errors = validateSignupFields(
            firstName = "Tudor1",
            lastName = "Soft@",
            username = "A",
            email = "not-an-email",
            password = " ParolaLunga1",
            confirm = "other",
            country = "ROM",
            birthDate = "2015-01-01",
            terms = false,
            privacy = false,
            minAge = 16,
        )
        assertEquals("invalid", errors["firstName"])
        assertEquals("invalid", errors["lastName"])
        assertEquals("invalid", errors["username"])
        assertEquals("invalid", errors["email"])
        assertEquals("whitespace", errors["password"])
        assertEquals("mismatch", errors["confirm"])
        assertEquals("invalid", errors["country"])
        assertEquals("invalid", errors["birthDate"])
        assertEquals("required", errors["terms"])
        assertEquals("required", errors["privacy"])
    }

    @Test
    fun mapsServerDetailsToSignupLoginAndResetFields() {
        val signup = AuthFieldErrors.fromDetails(
            listOf("password" to "policy", "email" to "taken", "declaredCountry" to "invalid"),
        )
        assertEquals("policy", signup["password"])
        assertEquals("taken", signup["email"])
        assertEquals("invalid", signup["country"])

        val login = AuthFieldErrors.fromDetails(listOf("login" to "required", "password" to "required"))
        assertEquals("required", login["login"])
        assertEquals("required", login["password"])

        val reset = AuthFieldErrors.fromDetails(listOf("code" to "invalid", "newPassword" to "whitespace"))
        assertEquals("invalid", reset["code"])
        assertEquals("whitespace", reset["password"])
    }

    @Test
    fun mapsSignupFieldsToSteps() {
        assertEquals(1, app.chamey.android.auth.SignupSteps.stepForField("email"))
        assertEquals(2, app.chamey.android.auth.SignupSteps.stepForField("password"))
        assertEquals(3, app.chamey.android.auth.SignupSteps.stepForField("declaredCountry"))
        val step1 = app.chamey.android.auth.SignupSteps.validateStep(
            1, "Tudor1", "Soft", "tksoft80", "tksoft80@gmail.com", "ParolaLunga1", "ParolaLunga1", "RO", "2002-12-25", true, true, 16,
        )
        assertEquals("invalid", step1["firstName"])
    }
}
