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
import app.chamey.android.auth.AuthValidators
import app.chamey.android.data.ChameyApi
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyTextField
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ForgotPasswordScreen(
    localeTag: String,
    onBack: () -> Unit,
    onCodeSent: (String) -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AuthScaffold(title = stringResource(R.string.forgot_title), onBack = onBack) {
        Text(stringResource(R.string.forgot_body), style = ChameyTypography.body, color = colors.textSecondary)
        ChameyTextField(email, { email = it }, stringResource(R.string.signup_email), keyboardType = KeyboardType.Email)
        if (error != null) Text(error!!, color = colors.actionDanger)
        ChameyButton(
            label = if (submitting) stringResource(R.string.auth_submitting) else stringResource(R.string.forgot_submit),
            onClick = {
                if (!AuthValidators.isEmail(email)) {
                    error = context.getString(R.string.error_email)
                    return@ChameyButton
                }
                submitting = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { ChameyApi(localeTag = localeTag).forgotPassword(email.trim()) }
                    }
                    submitting = false
                    result.fold(
                        onSuccess = { onCodeSent(email.trim()) },
                        onFailure = { error = mapAuthError(context, it) },
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
