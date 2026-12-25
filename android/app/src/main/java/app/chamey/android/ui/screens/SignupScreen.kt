package app.chamey.android.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.chamey.android.R
import app.chamey.android.auth.AuthFieldErrors
import app.chamey.android.auth.AuthValidators
import app.chamey.android.auth.IsoCountries
import app.chamey.android.auth.SignupSteps
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.ChameyApi
import app.chamey.android.data.RemoteConfig
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.components.ChameySearchField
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
    var step by remember { mutableIntStateOf(1) }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var country by remember { mutableStateOf(if (localeTag.startsWith("ro")) "RO" else "RO") }
    var birthDate by remember { mutableStateOf("") }
    var terms by remember { mutableStateOf(false) }
    var privacy by remember { mutableStateOf(false) }
    var marketing by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var banner by remember { mutableStateOf<String?>(null) }
    var countryOpen by remember { mutableStateOf(false) }
    var countryQuery by remember { mutableStateOf("") }

    fun clear(field: String) {
        fieldErrors = fieldErrors - field
        banner = null
    }
    fun fieldMessage(field: String): String? =
        fieldErrors[field]?.let { AuthFieldErrors.message(context, field, it, config.minAppAge) }

    val passwordIssues = AuthValidators.passwordIssues(password)

    AuthScaffold(title = stringResource(R.string.signup_title), onBack = onBack) {
        Text(stringResource(R.string.signup_step, step), style = ChameyTypography.small, color = colors.textSecondary)
        LinearProgressIndicator(
            progress = { step / 3f },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = colors.actionPrimary,
            trackColor = colors.surface,
        )
        AnimatedContent(targetState = step, label = "signup-step") { current ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (current) {
                    1 -> {
                        ChameyTextField(firstName, { firstName = it; clear("firstName") }, stringResource(R.string.signup_first_name), error = fieldMessage("firstName"))
                        ChameyTextField(lastName, { lastName = it; clear("lastName") }, stringResource(R.string.signup_last_name), error = fieldMessage("lastName"))
                        ChameyTextField(username, { username = it; clear("username") }, stringResource(R.string.signup_username), error = fieldMessage("username"))
                        ChameyTextField(email, { email = it; clear("email") }, stringResource(R.string.signup_email), keyboardType = KeyboardType.Email, error = fieldMessage("email"))
                    }
                    2 -> {
                        ChameyTextField(password, { password = it; clear("password") }, stringResource(R.string.signup_password), password = true, passwordVisible = showPassword, onTogglePassword = { showPassword = !showPassword }, error = fieldMessage("password"))
                        ChameyTextField(confirm, { confirm = it; clear("confirm") }, stringResource(R.string.signup_password_confirm), password = true, passwordVisible = showPassword, onTogglePassword = { showPassword = !showPassword }, error = fieldMessage("confirm"))
                        PasswordCheck(stringResource(R.string.signup_check_length), password.length >= 10)
                        PasswordCheck(stringResource(R.string.signup_check_lower), password.any { it.isLowerCase() })
                        PasswordCheck(stringResource(R.string.signup_check_digit), password.any { it.isDigit() })
                        PasswordCheck(stringResource(R.string.signup_check_spaces), password.isNotEmpty() && password == password.trim())
                    }
                    else -> {
                        val selected = IsoCountries.all.firstOrNull { it.code == country }
                        ChameyButton(
                            label = selected?.let { IsoCountries.label(it, localeTag) } ?: stringResource(R.string.signup_country),
                            onClick = { countryOpen = true },
                            variant = ChameyButtonVariant.Secondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        fieldMessage("country")?.let { Text(it, color = colors.actionDanger, style = ChameyTypography.small) }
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
                        fieldMessage("birthDate")?.let { Text(it, color = colors.actionDanger, style = ChameyTypography.small) }
                        Text(stringResource(R.string.signup_age_hint, config.minAppAge), style = ChameyTypography.small, color = colors.textMuted)
                        ConsentRow(terms, { terms = it; clear("terms") }, stringResource(R.string.signup_accept_terms), onOpenTerms)
                        fieldMessage("terms")?.let { Text(it, color = colors.actionDanger, style = ChameyTypography.small) }
                        ConsentRow(privacy, { privacy = it; clear("privacy") }, stringResource(R.string.signup_accept_privacy), onOpenPrivacy)
                        fieldMessage("privacy")?.let { Text(it, color = colors.actionDanger, style = ChameyTypography.small) }
                        ConsentRow(marketing, { marketing = it }, stringResource(R.string.signup_marketing), null)
                    }
                }
            }
        }
        if (banner != null) Text(banner!!, color = colors.actionDanger, style = ChameyTypography.small)
        if (step > 1) {
            ChameyButton(stringResource(R.string.signup_prev), { step -= 1 }, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
        }
        ChameyButton(
            label = when {
                submitting -> stringResource(R.string.auth_submitting)
                step < 3 -> stringResource(R.string.signup_next)
                else -> stringResource(R.string.signup_submit)
            },
            onClick = {
                val local = SignupSteps.validateStep(step, firstName, lastName, username, email, password, confirm, country, birthDate, terms, privacy, config.minAppAge)
                fieldErrors = local
                banner = null
                if (local.isNotEmpty() || submitting) return@ChameyButton
                if (step < 3) {
                    step += 1
                    return@ChameyButton
                }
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
                                val firstField = fieldErrors.keys.firstOrNull()
                                if (firstField != null) step = SignupSteps.stepForField(firstField)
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

    if (countryOpen) {
        AlertDialog(
            onDismissRequest = { countryOpen = false },
            title = { Text(stringResource(R.string.signup_country)) },
            text = {
                Column {
                    ChameySearchField(countryQuery, { countryQuery = it }, stringResource(R.string.settings_search))
                    LazyColumn(Modifier.height(280.dp)) {
                        items(IsoCountries.search(countryQuery, localeTag)) { item ->
                            Text(
                                IsoCountries.label(item, localeTag),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    country = item.code
                                    countryOpen = false
                                    clear("country")
                                }.padding(12.dp),
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { countryOpen = false }) { Text(stringResource(R.string.action_back)) }
            },
        )
    }
}

@Composable
private fun PasswordCheck(label: String, ok: Boolean) {
    val colors = ChameyThemeTokens.colors
    Text(label, color = if (ok) colors.actionPrimary else colors.textMuted, style = ChameyTypography.small)
}

@Composable
private fun ConsentRow(checked: Boolean, onChecked: (Boolean) -> Unit, label: String, onOpen: (() -> Unit)?) {
    val colors = ChameyThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(label, color = colors.textSecondary, style = ChameyTypography.small, modifier = Modifier.weight(1f).padding(end = 8.dp))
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
    errors.putAll(SignupSteps.validateStep(1, firstName, lastName, username, email, password, confirm, country, birthDate, terms, privacy, minAge))
    errors.putAll(SignupSteps.validateStep(2, firstName, lastName, username, email, password, confirm, country, birthDate, terms, privacy, minAge))
    errors.putAll(SignupSteps.validateStep(3, firstName, lastName, username, email, password, confirm, country, birthDate, terms, privacy, minAge))
    return errors
}

fun mapAuthError(context: android.content.Context, error: Throwable): String {
    return AuthFieldErrors.banner(context, error)
        ?: (error as? ApiFailure.Http)?.errorMessage?.takeIf { it.isNotBlank() }
        ?: context.getString(R.string.error_generic)
}
