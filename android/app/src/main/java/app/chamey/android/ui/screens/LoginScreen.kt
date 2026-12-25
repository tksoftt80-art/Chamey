package app.chamey.android.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chamey.android.R
import app.chamey.android.auth.AuthFieldErrors
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.AuthSession
import app.chamey.android.data.ChameyApi
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyTextField
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LoginScreen(
    localeTag: String,
    infoMessage: String?,
    onBack: () -> Unit,
    onLoggedIn: (AuthSession) -> Unit,
    onForgot: () -> Unit,
    onSignup: () -> Unit,
    onNeedVerify: (String) -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var banner by remember { mutableStateOf<String?>(null) }

    AuthScaffold(title = stringResource(R.string.login_title), onBack = onBack) {
        if (!infoMessage.isNullOrBlank()) {
            Text(infoMessage, color = colors.actionPrimary, style = ChameyTypography.callout)
        }
        ChameyTextField(
            login,
            {
                login = it
                fieldErrors = fieldErrors - "login"
                banner = null
            },
            stringResource(R.string.login_identifier),
            error = fieldErrors["login"]?.let { AuthFieldErrors.message(context, "login", it) },
        )
        ChameyTextField(
            password,
            {
                password = it
                fieldErrors = fieldErrors - "password"
                banner = null
            },
            stringResource(R.string.login_password),
            password = true,
            passwordVisible = showPassword,
            onTogglePassword = { showPassword = !showPassword },
            error = fieldErrors["password"]?.let { AuthFieldErrors.message(context, "password", it) },
        )
        TextButton(onClick = { showPassword = !showPassword }) {
            Text(
                if (showPassword) stringResource(R.string.signup_hide_password) else stringResource(R.string.signup_show_password),
                color = colors.actionPrimary,
            )
        }
        if (banner != null) Text(banner!!, color = colors.actionDanger, style = ChameyTypography.callout)
        ChameyButton(
            label = if (submitting) stringResource(R.string.auth_submitting) else stringResource(R.string.login_submit),
            onClick = {
                val local = buildMap {
                    if (login.isBlank()) put("login", "required")
                    if (password.isBlank()) put("password", "required")
                }
                fieldErrors = local
                banner = null
                if (local.isNotEmpty()) return@ChameyButton
                submitting = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { ChameyApi(localeTag = localeTag).login(login.trim(), password) }
                    }
                    submitting = false
                    result.fold(
                        onSuccess = onLoggedIn,
                        onFailure = { failure ->
                            if (failure is ApiFailure.Http && failure.code == "EMAIL_NOT_VERIFIED") {
                                val email = failure.details.firstOrNull { it.first == "email" }?.second
                                    ?: login.trim().takeIf { it.contains("@") }
                                if (email != null) onNeedVerify(email) else banner = mapAuthError(context, failure)
                            } else if (failure is ApiFailure.Http && failure.details.isNotEmpty()) {
                                fieldErrors = AuthFieldErrors.fromDetails(failure.details)
                                banner = failure.errorMessage
                            } else if (failure is ApiFailure.Http && failure.code == "UNAUTHENTICATED") {
                                fieldErrors = mapOf("password" to "invalid")
                                banner = failure.errorMessage ?: context.getString(R.string.error_generic)
                            } else {
                                banner = AuthFieldErrors.banner(context, failure) ?: mapAuthError(context, failure)
                            }
                        },
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onForgot) { Text(stringResource(R.string.login_forgot), color = colors.actionPrimary) }
        TextButton(onClick = onSignup) { Text(stringResource(R.string.login_create), color = colors.actionPrimary) }
    }
}
