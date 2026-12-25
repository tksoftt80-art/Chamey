package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.chamey.android.R
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.components.ChameyWordmark
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

@Composable
fun WelcomeScreen(
    localeTag: String,
    onLocaleChange: (String) -> Unit,
    onCreateAccount: () -> Unit,
    onSignIn: () -> Unit,
    onGuest: () -> Unit,
    onLegal: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val spacing = ChameyThemeTokens.spacing
    val logoDescription = stringResource(R.string.cd_logo)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .verticalScroll(rememberScrollState())
            .padding(spacing.s6),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(spacing.s12))
            ChameyWordmark(modifier = Modifier.semantics { contentDescription = logoDescription })
            Spacer(Modifier.height(spacing.s4))
            Text(
                text = stringResource(R.string.welcome_slogan),
                style = ChameyTypography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(spacing.s8))
            Text(
                text = stringResource(R.string.welcome_language),
                style = ChameyTypography.caption,
                color = colors.textMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.s2)) {
                TextButton(onClick = { onLocaleChange("en") }) {
                    Text(
                        text = stringResource(R.string.welcome_language_en),
                        color = if (localeTag == "en") colors.actionPrimary else colors.textSecondary,
                    )
                }
                TextButton(onClick = { onLocaleChange("ro") }) {
                    Text(
                        text = stringResource(R.string.welcome_language_ro),
                        color = if (localeTag == "ro") colors.actionPrimary else colors.textSecondary,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.s3), modifier = Modifier.fillMaxWidth()) {
            ChameyButton(
                label = stringResource(R.string.welcome_create_account),
                onClick = onCreateAccount,
                modifier = Modifier.fillMaxWidth(),
            )
            ChameyButton(
                label = stringResource(R.string.welcome_sign_in),
                onClick = onSignIn,
                variant = ChameyButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
            ChameyButton(
                label = stringResource(R.string.welcome_guest),
                onClick = onGuest,
                variant = ChameyButtonVariant.Ghost,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                TextButton(onClick = onLegal) { Text(stringResource(R.string.welcome_terms), color = colors.textSecondary) }
                TextButton(onClick = onLegal) { Text(stringResource(R.string.welcome_privacy), color = colors.textSecondary) }
                TextButton(onClick = onLegal) { Text(stringResource(R.string.welcome_cookies), color = colors.textSecondary) }
            }
        }
    }
}
