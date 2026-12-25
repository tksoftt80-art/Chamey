package app.chamey.android.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import app.chamey.android.R
import app.chamey.android.auth.AuthFieldErrors
import app.chamey.android.auth.AuthValidators
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.ChameyApi
import app.chamey.android.data.RemoteConfig
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyTextField
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate
import java.util.Calendar

@Composable
fun SignupScreen(
    localeTag: String,
    config: RemoteConfig,
    onBack: () -> Unit,
    onSignedUp: (String) -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onGoLogin: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var country by remember { mutableStateOf(if (localeTag == "ro") "RO" else "") }
    var birthDate by remember { mutableStateOf("") }
    var terms by remember { mutableStateOf(false) }
    var privacy by remember { mutableStateOf(false) }
    var marketing by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var banner by remember { mutableStateOf<String?>(null) }

    fun clear(field: String) {
        if (fieldErrors.containsKey(field)) {
            fieldErrors = fieldErrors - field
        }
        banner = null
    }

    fun fieldMessage(field: String): String? =
        fieldErrors[field]?.let { AuthFieldErrors.message(context, field, it, config.minAppAge) }

    val passwordIssues = AuthValidators.passwordIssues(password)
    val passwordHint = when {
        password.isEmpty() -> stringResource(R.string.signup_password_rules)
        passwordIssues.isEmpty() -> stringResource(R.string.signup_password_ok)
        else -> stringResource(R.string.signup_password_rules)
    }

    AuthScaffold(title = stringResource(R.string.signup_title), onBack = onBack) {
        ChameyTextField(firstName, { firstName = it; clear("firstName") }, stringResource(R.string.signup_first_name), error = fieldMessage("firstName"))
        ChameyTextField(lastName, { lastName = it; clear("lastName") }, stringResource(R.string.signup_last_name), error = fieldMessage("lastName"))
        ChameyTextField(username, { username = it; clear("username") }, stringResource(R.string.signup_username), error = fieldMessage("username"))
        ChameyTextField(email, { email = it; clear("email") }, stringResource(R.string.signup_email), keyboardType = KeyboardType.Email, error = fieldMessage("email"))
        ChameyTextField(
            password, { password = it; clear("password") }, stringResource(R.string.signup_password),
            password = true, passwordVisible = showPassword, error = fieldMessage("password"),
        )
        ChameyTextField(
            confirm, { confirm = it; clear("confirm") }, stringResource(R.string.signup_password_confirm),
            password = true, passwordVisible = showPassword, error = fieldMessage("confirm"),
        )
        TextButton(onClick = { showPassword = !showPassword }) {
            Text(
                if (showPassword) stringResource(R.string.signup_hide_password) else stringResource(R.string.signup_show_password),
                color = colors.actionPrimary,
            )
        }
        Text(passwordHint, style = ChameyTypography.caption, color = if (passwordIssues.isEmpty() && password.isNotEmpty()) colors.actionPrimary else colors.textMuted)
        ChameyTextField(country, { country = it.uppercase().take(2); clear("country") }, stringResource(R.string.signup_country), error = fieldMessage("country"))
        ChameyButton(
            label = if (birthDate.isBlank()) stringResource(R.string.signup_birth_date) else birthDate,
            onClick = {
                val cal = Calendar.getInstance()
                DatePickerDialog(
                    context,
                    { _, y, m, d ->
                        birthDate = LocalDate.of(y, m + 1, d).toString()
                        clear("birthDate")
                    },
                    cal.get(Calendar.YEAR) - 18,
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH),
                ).show()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        fieldMessage("birthDate")?.let { Text(it, color = colors.actionDanger, style = ChameyTypography.caption) }
        Text(stringResource(R.string.signup_age_hint, config.minAppAge), style = ChameyTypography.caption, color = colors.textMuted)
        ConsentRow(terms, { terms = it; clear("terms") }, stringResource(R.string.signup_accept_terms), onOpenTerms)
        fieldMessage("terms")?.let { Text(it, color = colors.actionDanger, style = ChameyTypography.caption) }
        ConsentRow(privacy, { privacy = it; clear("privacy") }, stringResource(R.string.signup_accept_privacy), onOpenPrivacy)
        fieldMessage("privacy")?.let { Text(it, color = colors.actionDanger, style = ChameyTypography.caption) }
        ConsentRow(marketing, { marketing = it }, stringResource(R.string.signup_marketing), null)
        if (banner != null) {
            Text(banner!!, color = colors.actionDanger, style = ChameyTypography.callout)
        }
        ChameyButton(
            label = if (submitting) stringResource(R.string.auth_submitting) else stringResource(R.string.signup_submit),
            onClick = {
                val local = validateSignupFields(
                    firstName, lastName, username, email, password, confirm, country, birthDate, terms, privacy, config.minAppAge,
                )
                fieldErrors = local
                banner = null
                if (local.isNotEmpty() || submitting) return@ChameyButton
                submitting = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            ChameyApi(localeTag = localeTag).signup(
                                JSONObject()
                                    .put("email", email.trim())
                                    .put("password", password)
                                    .put("firstName", firstName.trim())
                                    .put("lastName", lastName.trim())
                                    .put("username", username.trim())
                                    .put("birthDate", birthDate)
                                    .put("dateOfBirth", birthDate)
                                    .put("declaredCountry", country.trim().uppercase())
                                    .put("locale", localeTag)
                                    .put("acceptedTermsVersion", config.termsVersion)
                                    .put("acceptedPrivacyVersion", config.privacyVersion)
                                    .put("termsAccepted", true)
                                    .put("privacyAccepted", true)
                                    .put("marketingOptIn", marketing),
                            )
                        }
                    }
                    submitting = false
                    result.fold(
                        onSuccess = { onSignedUp(email.trim()) },
                        onFailure = { failure ->
                            if (failure is ApiFailure.Http && failure.details.isNotEmpty()) {
                                fieldErrors = AuthFieldErrors.fromDetails(failure.details)
                                banner = failure.errorMessage
                            } else {
                                banner = AuthFieldErrors.banner(context, failure) ?: mapAuthError(context, failure)
                            }
                        },
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onGoLogin) {
            Text(stringResource(R.string.signup_have_account), color = colors.actionPrimary)
        }
    }
}

@Composable
private fun ConsentRow(checked: Boolean, onChecked: (Boolean) -> Unit, label: String, onOpen: (() -> Unit)?) {
    val colors = ChameyThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(label, color = colors.textSecondary, style = ChameyTypography.callout, modifier = Modifier.weight(1f).padding(end = ChameyThemeTokens.spacing.s2))
        if (onOpen != null) {
            TextButton(onClick = onOpen) { Text(stringResource(R.string.legal_read), color = colors.actionPrimary) }
        }
    }
}

fun validateSignupFields(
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
    if (!AuthValidators.isName(firstName)) errors["firstName"] = "invalid"
    if (!AuthValidators.isName(lastName)) errors["lastName"] = "invalid"
    if (!AuthValidators.isUsername(username)) errors["username"] = "invalid"
    if (!AuthValidators.isEmail(email)) errors["email"] = "invalid"
    val passwordIssues = AuthValidators.passwordIssues(password)
    if (passwordIssues.isNotEmpty()) errors["password"] = passwordIssues.first()
    if (password != confirm) errors["confirm"] = "mismatch"
    if (!AuthValidators.isCountry(country)) errors["country"] = "invalid"
    if (!AuthValidators.isOldEnough(birthDate, minAge)) errors["birthDate"] = "invalid"
    if (!terms) errors["terms"] = "required"
    if (!privacy) errors["privacy"] = "required"
    return errors
}

fun mapAuthError(context: android.content.Context, error: Throwable): String {
    return AuthFieldErrors.banner(context, error)
        ?: (error as? ApiFailure.Http)?.errorMessage?.takeIf { it.isNotBlank() }
        ?: context.getString(R.string.error_generic)
}
