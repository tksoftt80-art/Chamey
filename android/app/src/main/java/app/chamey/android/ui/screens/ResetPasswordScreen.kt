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
    var error by remember { mutableStateOf<String?>(null) }

    AuthScaffold(title = stringResource(R.string.reset_title), onBack = onBack) {
        Text(stringResource(R.string.reset_body, email), style = ChameyTypography.body, color = colors.textSecondary)
        ChameyTextField(code, { code = it.filter(Char::isDigit).take(6) }, stringResource(R.string.verify_code), keyboardType = KeyboardType.Number)
        ChameyTextField(password, { password = it }, stringResource(R.string.reset_password), password = true)
        ChameyTextField(confirm, { confirm = it }, stringResource(R.string.signup_password_confirm), password = true)
        Text(stringResource(R.string.signup_password_rules), style = ChameyTypography.caption, color = colors.textMuted)
        if (error != null) Text(error!!, color = colors.actionDanger)
        ChameyButton(
            label = if (submitting) stringResource(R.string.auth_submitting) else stringResource(R.string.reset_submit),
            onClick = {
                when {
                    code.length != 6 -> error = context.getString(R.string.verify_code_invalid)
                    AuthValidators.passwordIssues(password).isNotEmpty() -> error = context.getString(R.string.signup_password_rules)
                    password != confirm -> error = context.getString(R.string.error_password_mismatch)
                    else -> {
                        submitting = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching { ChameyApi(localeTag = localeTag).resetPassword(email, code, password) }
                            }
                            submitting = false
                            result.fold(onSuccess = { onReset() }, onFailure = { error = mapAuthError(context, it) })
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
