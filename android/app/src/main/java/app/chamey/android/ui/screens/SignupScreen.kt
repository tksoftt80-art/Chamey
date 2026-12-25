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
import app.chamey.android.auth.AuthValidators
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.ChameyApi
import app.chamey.android.data.RemoteConfig
import app.chamey.android.ui.components.ChameyButton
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
    var error by remember { mutableStateOf<String?>(null) }

    val passwordIssues = AuthValidators.passwordIssues(password)
    val passwordHint = when {
        password.isEmpty() -> stringResource(R.string.signup_password_rules)
        passwordIssues.isEmpty() -> stringResource(R.string.signup_password_ok)
        else -> stringResource(R.string.signup_password_rules)
    }

    AuthScaffold(title = stringResource(R.string.signup_title), onBack = onBack) {
        ChameyFieldPair(
            firstName, { firstName = it }, stringResource(R.string.signup_first_name),
            lastName, { lastName = it }, stringResource(R.string.signup_last_name),
        )
        app.chamey.android.ui.components.ChameyTextField(username, { username = it }, stringResource(R.string.signup_username))
        app.chamey.android.ui.components.ChameyTextField(email, { email = it }, stringResource(R.string.signup_email), keyboardType = KeyboardType.Email)
        app.chamey.android.ui.components.ChameyTextField(
            password, { password = it }, stringResource(R.string.signup_password),
            password = true, passwordVisible = showPassword,
        )
        app.chamey.android.ui.components.ChameyTextField(
            confirm, { confirm = it }, stringResource(R.string.signup_password_confirm),
            password = true, passwordVisible = showPassword,
        )
        TextButton(onClick = { showPassword = !showPassword }) {
            Text(
                if (showPassword) stringResource(R.string.signup_hide_password) else stringResource(R.string.signup_show_password),
                color = colors.actionPrimary,
            )
        }
        Text(passwordHint, style = ChameyTypography.caption, color = if (passwordIssues.isEmpty() && password.isNotEmpty()) colors.actionPrimary else colors.textMuted)
        app.chamey.android.ui.components.ChameyTextField(country, { country = it.uppercase().take(2) }, stringResource(R.string.signup_country))
        ChameyButton(
            label = if (birthDate.isBlank()) stringResource(R.string.signup_birth_date) else birthDate,
            onClick = {
                val cal = Calendar.getInstance()
                DatePickerDialog(
                    context,
                    { _, y, m, d -> birthDate = LocalDate.of(y, m + 1, d).toString() },
                    cal.get(Calendar.YEAR) - 18,
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH),
                ).show()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.signup_age_hint, config.minAppAge), style = ChameyTypography.caption, color = colors.textMuted)
        ConsentRow(terms, { terms = it }, stringResource(R.string.signup_accept_terms), onOpenTerms)
        ConsentRow(privacy, { privacy = it }, stringResource(R.string.signup_accept_privacy), onOpenPrivacy)
        ConsentRow(marketing, { marketing = it }, stringResource(R.string.signup_marketing), null)
        if (error != null) {
            Text(error!!, color = colors.actionDanger, style = ChameyTypography.callout)
        }
        ChameyButton(
            label = if (submitting) stringResource(R.string.auth_submitting) else stringResource(R.string.signup_submit),
            onClick = {
                error = validateSignupLocal(context, firstName, lastName, username, email, password, confirm, country, birthDate, terms, privacy, config.minAppAge)
                if (error != null || submitting) return@ChameyButton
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
                        onFailure = { failure -> error = mapAuthError(context, failure) },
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
private fun ChameyFieldPair(
    left: String, onLeft: (String) -> Unit, leftLabel: String,
    right: String, onRight: (String) -> Unit, rightLabel: String,
) {
    app.chamey.android.ui.components.ChameyTextField(left, onLeft, leftLabel)
    app.chamey.android.ui.components.ChameyTextField(right, onRight, rightLabel)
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

private fun validateSignupLocal(
    context: android.content.Context,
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
): String? {
    if (!AuthValidators.isName(firstName) || !AuthValidators.isName(lastName)) return context.getString(R.string.error_name)
    if (!AuthValidators.isUsername(username)) return context.getString(R.string.error_username)
    if (!AuthValidators.isEmail(email)) return context.getString(R.string.error_email)
    if (AuthValidators.passwordIssues(password).isNotEmpty()) return context.getString(R.string.signup_password_rules)
    if (password != confirm) return context.getString(R.string.error_password_mismatch)
    if (country.trim().length != 2) return context.getString(R.string.error_country)
    if (!AuthValidators.isOldEnough(birthDate, minAge)) return context.getString(R.string.error_age, minAge)
    if (!terms || !privacy) return context.getString(R.string.error_consent)
    return null
}

fun mapAuthError(context: android.content.Context, error: Throwable): String {
    return when (error) {
        is ApiFailure.Offline -> context.getString(R.string.error_offline)
        is ApiFailure.Unconfigured -> context.getString(R.string.splash_unconfigured_title)
        is ApiFailure.Http -> error.errorMessage?.takeIf { it.isNotBlank() } ?: context.getString(R.string.error_generic)
        else -> context.getString(R.string.error_generic)
    }
}
