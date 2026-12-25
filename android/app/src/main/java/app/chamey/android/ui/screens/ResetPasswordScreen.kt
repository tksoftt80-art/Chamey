package app.chamey.android.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import app.chamey.android.R
import app.chamey.android.auth.AuthFieldErrors
import app.chamey.android.auth.AuthValidators
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.ChameyApi
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyTextField
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ResetPasswordScreen(
    localeTag: String,
    email: String,
    onBack: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var banner by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }

    AuthScaffold(title = stringResource(R.string.reset_title), onBack = onBack) {
        Text(stringResource(R.string.reset_body, email), style = ChameyTypography.body, color = colors.textSecondary)
        ChameyTextField(
            code,
            {
                code = it.filter(Char::isDigit).take(6)
                fieldErrors = fieldErrors - "code"
                banner = null
            },
            stringResource(R.string.verify_code),
            keyboardType = KeyboardType.Number,
            error = fieldErrors["code"]?.let { AuthFieldErrors.message(context, "code", it) },
        )
        ChameyTextField(
            password,
            {
                password = it
                fieldErrors = fieldErrors - "password"
                banner = null
            },
            stringResource(R.string.reset_password),
            password = true,
            passwordVisible = showPassword,
            onTogglePassword = { showPassword = !showPassword },
            error = fieldErrors["password"]?.let { AuthFieldErrors.message(context, "password", it) },
        )
        ChameyTextField(
            confirm,
            {
                confirm = it
                fieldErrors = fieldErrors - "confirm"
                banner = null
            },
            stringResource(R.string.signup_password_confirm),
            password = true,
            passwordVisible = showPassword,
            onTogglePassword = { showPassword = !showPassword },
            error = fieldErrors["confirm"]?.let { AuthFieldErrors.message(context, "confirm", it) },
        )
        Text(stringResource(R.string.signup_password_rules), style = ChameyTypography.caption, color = colors.textMuted)
        if (banner != null) Text(banner!!, color = colors.actionDanger)
        ChameyButton(
            label = if (submitting) stringResource(R.string.auth_submitting) else stringResource(R.string.reset_submit),
            onClick = {
                val local = buildMap {
                    if (code.length != 6) put("code", "invalid")
                    if (AuthValidators.passwordIssues(password).isNotEmpty()) put("password", "policy")
                    if (password != confirm) put("confirm", "mismatch")
                }
                fieldErrors = local
                banner = null
                if (local.isNotEmpty()) return@ChameyButton
                submitting = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { ChameyApi(localeTag = localeTag).resetPassword(email, code, password) }
                    }
                    submitting = false
                    result.fold(
                        onSuccess = { onReset() },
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
    }
}
