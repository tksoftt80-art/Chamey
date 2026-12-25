package app.chamey.android

import app.chamey.android.auth.AuthErrorPresentation
import app.chamey.android.auth.AuthFieldErrors
import app.chamey.android.auth.AuthValidators
import app.chamey.android.auth.SignupFormState
import app.chamey.android.auth.SignupSteps
import app.chamey.android.data.ApiFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailValidationTest {
    @Test
    fun acceptsCommonValidAddresses() {
        listOf(
            "user@gmail.com",
            "user123@gmail.com",
            "user.name@outlook.com",
            "user+test@gmail.com",
            "user@company.co.uk",
            "  user@gmail.com  ",
        ).forEach { email ->
            assertTrue(email, AuthValidators.isEmail(email))
            assertNull(AuthValidators.emailIssue(email))
        }
        assertEquals("user@gmail.com", AuthValidators.normalizeEmail("  user@gmail.com  "))
    }

    @Test
    fun rejectsMissingAtDomainTldAndEmpty() {
        assertEquals("invalid", AuthValidators.emailIssue("usergmail.com"))
        assertEquals("invalid", AuthValidators.emailIssue("user@"))
        assertEquals("invalid", AuthValidators.emailIssue("user@domain"))
        assertEquals("required", AuthValidators.emailIssue(""))
        assertEquals("required", AuthValidators.emailIssue("   "))
    }

    @Test
    fun distinguishesEmptyInvalidAndTakenEmailIssues() {
        val empty = SignupSteps.validateStep(1, "Ana", "Pop", "ana.pop", "", "ParolaLunga1", "ParolaLunga1", "RO", "1998-04-12", true, true, 16)
        assertEquals("required", empty["email"])
        val invalid = SignupSteps.validateStep(1, "Ana", "Pop", "ana.pop", "usergmail.com", "ParolaLunga1", "ParolaLunga1", "RO", "1998-04-12", true, true, 16)
        assertEquals("invalid", invalid["email"])
        val taken = AuthFieldErrors.fromDetails(listOf("email" to "taken"))
        assertEquals("taken", taken["email"])
    }

    @Test
    fun correctingAnInvalidEmailClearsTheFieldError() {
        val invalid = SignupFormState(email = "usergmail.com").goNext(16)
        assertEquals("invalid", invalid.fieldErrors["email"])
        val corrected = invalid.editEmail("user@gmail.com")
        assertFalse(corrected.fieldErrors.containsKey("email"))
        assertNull(AuthValidators.emailIssue(corrected.email))
    }

    @Test
    fun emailTakenShowsOnlyTheFieldError() {
        val presented = AuthErrorPresentation.fromFailure(
            ApiFailure.Http(
                status = 409,
                code = "CONFLICT",
                errorMessage = "An account with this email already exists.",
                details = listOf("email" to "taken"),
            ),
        )
        assertEquals("taken", presented.fieldErrors["email"])
        assertFalse(presented.showBanner)
        assertEquals(1, presented.jumpStep)
    }

    @Test
    fun offlineAndServerErrorsStayOnTheBanner() {
        val offline = AuthErrorPresentation.fromFailure(ApiFailure.Offline)
        assertTrue(offline.fieldErrors.isEmpty())
        assertTrue(offline.showBanner)
        val server = AuthErrorPresentation.fromFailure(
            ApiFailure.Http(status = 500, code = "INTERNAL", errorMessage = "Something went wrong.", details = emptyList()),
        )
        assertTrue(server.fieldErrors.isEmpty())
        assertTrue(server.showBanner)
        val unavailable = AuthErrorPresentation.fromFailure(
            ApiFailure.Http(status = 503, code = "UNAVAILABLE", errorMessage = "Unavailable", details = emptyList()),
        )
        assertTrue(unavailable.showBanner)
    }

    @Test
    fun stepNavigationPreservesEnteredSignupData() {
        val filled = SignupFormState(
            firstName = "Ana",
            lastName = "Pop",
            username = "ana.pop",
            email = "user@gmail.com",
            password = "ParolaLunga1",
            confirm = "ParolaLunga1",
            country = "RO",
            birthDate = "1998-04-12",
            terms = true,
            privacy = true,
        )
        val step2 = filled.goNext(16)
        assertEquals(2, step2.step)
        val step3 = step2.goNext(16)
        assertEquals(3, step3.step)
        val backTo2 = step3.goBack()
        val backTo1 = backTo2.goBack()
        assertEquals("Ana", backTo1.firstName)
        assertEquals("Pop", backTo1.lastName)
        assertEquals("ana.pop", backTo1.username)
        assertEquals("user@gmail.com", backTo1.email)
        assertEquals("ParolaLunga1", backTo1.password)
        assertEquals("1998-04-12", backTo1.birthDate)
        assertTrue(backTo1.terms)
        assertTrue(backTo1.privacy)
    }
}
