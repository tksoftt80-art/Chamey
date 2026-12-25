package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ChameyThemeTokens.spacing.screen, vertical = ChameyThemeTokens.spacing.s2),
        verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s2),
    ) {
        Text(text = title, style = ChameyTypography.title, color = colors.textPrimary)
        content()
        Spacer(Modifier.height(ChameyThemeTokens.spacing.s1))
        ChameyButton(
            label = stringResource(R.string.action_back),
            onClick = onBack,
            variant = ChameyButtonVariant.Ghost,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
