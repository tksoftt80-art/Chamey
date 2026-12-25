package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chamey.android.R
import app.chamey.android.data.SessionUser
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

@Composable
fun HomeScreen(
    user: SessionUser,
    loggingOut: Boolean,
    onLogout: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    val spacing = ChameyThemeTokens.spacing
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(spacing.s6),
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
    ) {
        Text(stringResource(R.string.home_title), style = ChameyTypography.h1, color = colors.textPrimary)
        Text(
            text = stringResource(R.string.home_hello, "${user.firstName} ${user.lastName}".trim()),
            style = ChameyTypography.h2,
            color = colors.textPrimary,
        )
        Text(user.email, style = ChameyTypography.body, color = colors.textSecondary)
        Text(
            text = if (user.emailVerified) stringResource(R.string.home_verified) else stringResource(R.string.home_unverified),
            style = ChameyTypography.callout,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(spacing.s4))
        Text(stringResource(R.string.home_later_stages), style = ChameyTypography.body, color = colors.textMuted)
        Spacer(Modifier.height(spacing.s6))
        ChameyButton(
            label = if (loggingOut) stringResource(R.string.auth_submitting) else stringResource(R.string.home_logout),
            onClick = onLogout,
            variant = ChameyButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
