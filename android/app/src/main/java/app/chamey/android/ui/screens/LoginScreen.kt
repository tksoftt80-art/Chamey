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
    var error by remember { mutableStateOf<String?>(null) }

    AuthScaffold(title = stringResource(R.string.login_title), onBack = onBack) {
        if (!infoMessage.isNullOrBlank()) {
            Text(infoMessage, color = colors.actionPrimary, style = ChameyTypography.callout)
        }
        ChameyTextField(login, { login = it }, stringResource(R.string.login_identifier))
        ChameyTextField(password, { password = it }, stringResource(R.string.login_password), password = true, passwordVisible = showPassword)
        TextButton(onClick = { showPassword = !showPassword }) {
            Text(
                if (showPassword) stringResource(R.string.signup_hide_password) else stringResource(R.string.signup_show_password),
                color = colors.actionPrimary,
            )
        }
        if (error != null) Text(error!!, color = colors.actionDanger, style = ChameyTypography.callout)
        ChameyButton(
            label = if (submitting) stringResource(R.string.auth_submitting) else stringResource(R.string.login_submit),
            onClick = {
                if (login.isBlank() || password.isBlank()) {
                    error = context.getString(R.string.error_required)
                    return@ChameyButton
                }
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
                                if (email != null) onNeedVerify(email) else error = mapAuthError(context, failure)
                            } else {
                                error = mapAuthError(context, failure)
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
