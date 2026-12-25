package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chamey.android.R
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

@Composable
fun LegalScreen(
    title: String,
    version: String,
    body: String,
    onBack: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val spacing = ChameyThemeTokens.spacing
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .verticalScroll(rememberScrollState())
            .padding(spacing.s6),
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
    ) {
        Text(text = title, style = ChameyTypography.h1, color = colors.textPrimary)
        Text(
            text = stringResource(R.string.legal_version, version),
            style = ChameyTypography.caption,
            color = colors.textMuted,
        )
        Text(text = body, style = ChameyTypography.body, color = colors.textSecondary)
        Spacer(Modifier.height(spacing.s4))
        ChameyButton(
            label = stringResource(R.string.action_back),
            onClick = onBack,
            variant = ChameyButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
