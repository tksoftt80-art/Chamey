package app.chamey.android.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import app.chamey.android.data.ApiFailure
import app.chamey.android.data.ChameyApi
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.components.ChameyTextField
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun VerifyEmailScreen(
    localeTag: String,
    email: String,
    onBack: () -> Unit,
    onVerified: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var codeError by remember { mutableStateOf<String?>(null) }
    var cooldown by remember { mutableIntStateOf(0) }

    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1000)
            cooldown -= 1
        }
    }

    AuthScaffold(title = stringResource(R.string.verify_title), onBack = onBack) {
        Text(stringResource(R.string.verify_body, maskEmail(email)), style = ChameyTypography.body, color = colors.textSecondary)
        ChameyTextField(
            code,
            {
                code = it.filter(Char::isDigit).take(6)
                codeError = null
                error = null
            },
            stringResource(R.string.verify_code),
            keyboardType = KeyboardType.Number,
            error = codeError,
        )
        if (error != null) Text(error!!, color = colors.actionDanger, style = ChameyTypography.callout)
        ChameyButton(
            label = if (submitting) stringResource(R.string.auth_submitting) else stringResource(R.string.verify_submit),
            onClick = {
                if (code.length != 6) {
                    codeError = context.getString(R.string.verify_code_invalid)
                    error = null
                    return@ChameyButton
                }
                submitting = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { ChameyApi(localeTag = localeTag).verifyEmail(email, code) }
                    }
                    submitting = false
                    result.fold(
                        onSuccess = { onVerified() },
                        onFailure = { failure ->
                            if (failure is ApiFailure.Http && failure.details.any { it.first == "code" }) {
                                codeError = AuthFieldErrors.message(context, "code", "invalid")
                                error = null
                            } else {
                                error = AuthFieldErrors.banner(context, failure) ?: mapAuthError(context, failure)
                            }
                        },
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        ChameyButton(
            label = if (cooldown > 0) stringResource(R.string.verify_resend_wait, cooldown) else stringResource(R.string.verify_resend),
            onClick = {
                if (cooldown > 0) return@ChameyButton
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { ChameyApi(localeTag = localeTag).resendVerification(email) }
                    }
                    result.fold(
                        onSuccess = { cooldown = 60 },
                        onFailure = { error = AuthFieldErrors.banner(context, it) ?: mapAuthError(context, it) },
                    )
                }
            },
            variant = ChameyButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun maskEmail(email: String): String {
    val parts = email.split("@")
    if (parts.size != 2) return email
    val name = parts[0]
    val visible = name.take(1)
    return "$visible***@${parts[1]}"
}
