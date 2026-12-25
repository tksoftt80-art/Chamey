package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import app.chamey.android.ui.components.ChameyLogo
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
    val logoDescription = stringResource(R.string.cd_logo)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ChameyThemeTokens.spacing.screen, vertical = ChameyThemeTokens.spacing.s2),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(ChameyThemeTokens.spacing.s4))
            ChameyLogo(modifier = Modifier.semantics { contentDescription = logoDescription })
            Spacer(Modifier.height(ChameyThemeTokens.spacing.s2))
            Text(
                text = stringResource(R.string.welcome_slogan),
                style = ChameyTypography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(ChameyThemeTokens.spacing.s3))
            Text(stringResource(R.string.welcome_language), style = ChameyTypography.small, color = colors.textMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s1)) {
                TextButton(onClick = { onLocaleChange("en") }) {
                    Text(stringResource(R.string.welcome_language_en), color = if (localeTag == "en") colors.actionPrimary else colors.textSecondary)
                }
                TextButton(onClick = { onLocaleChange("ro") }) {
                    Text(stringResource(R.string.welcome_language_ro), color = if (localeTag == "ro") colors.actionPrimary else colors.textSecondary)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s2), modifier = Modifier.fillMaxWidth()) {
            ChameyButton(stringResource(R.string.welcome_create_account), onCreateAccount, Modifier.fillMaxWidth())
            ChameyButton(stringResource(R.string.welcome_sign_in), onSignIn, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
            ChameyButton(stringResource(R.string.welcome_guest), onGuest, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onLegal) { Text(stringResource(R.string.welcome_terms), color = colors.textSecondary) }
                TextButton(onClick = onLegal) { Text(stringResource(R.string.welcome_privacy), color = colors.textSecondary) }
            }
        }
    }
}
