package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
fun AuthScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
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
        content()
        Spacer(Modifier.height(spacing.s2))
        ChameyButton(
            label = stringResource(R.string.action_back),
            onClick = onBack,
            variant = ChameyButtonVariant.Ghost,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
