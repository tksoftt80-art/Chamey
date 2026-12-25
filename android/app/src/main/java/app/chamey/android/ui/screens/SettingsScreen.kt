package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.chamey.android.BuildConfig
import app.chamey.android.R
import app.chamey.android.ThemeMode
import app.chamey.android.data.SessionUser
import app.chamey.android.ui.components.ChameyButton
import app.chamey.android.ui.components.ChameyButtonVariant
import app.chamey.android.ui.components.ChameySearchField
import app.chamey.android.ui.components.ChameySettingsCardGroup
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

@Composable
fun SettingsScreen(
    user: SessionUser,
    localeTag: String,
    themeMode: ThemeMode,
    loggingOut: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onLocaleChange: (String) -> Unit,
    onLegal: (String) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onOpenCatalog: (() -> Unit)? = null,
) {
    val colors = ChameyThemeTokens.colors
    var query by remember { mutableStateOf("") }
    val needle = query.trim().lowercase()
    fun visible(vararg labels: String) = needle.isEmpty() || labels.any { it.lowercase().contains(needle) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(ChameyThemeTokens.spacing.screen),
        verticalArrangement = Arrangement.spacedBy(ChameyThemeTokens.spacing.s2),
    ) {
        Text(stringResource(R.string.settings_title), style = ChameyTypography.title, color = colors.textPrimary)
        ChameySearchField(query, { query = it }, stringResource(R.string.settings_search))
        if (visible(stringResource(R.string.settings_account), user.email, user.username)) {
            ChameySettingsCardGroup(stringResource(R.string.settings_account)) {
                Text("@${user.username}", style = ChameyTypography.body, color = colors.textPrimary)
                Text(user.email, style = ChameyTypography.small, color = colors.textSecondary)
            }
        }
        if (visible(stringResource(R.string.settings_appearance), "dark", "light", "system", "întunecat", "luminos")) {
            ChameySettingsCardGroup(stringResource(R.string.settings_appearance)) {
                ThemeRow(stringResource(R.string.settings_theme_dark), themeMode == ThemeMode.Dark) { onThemeChange(ThemeMode.Dark) }
                ThemeRow(stringResource(R.string.settings_theme_light), themeMode == ThemeMode.Light) { onThemeChange(ThemeMode.Light) }
                ThemeRow(stringResource(R.string.settings_theme_system), themeMode == ThemeMode.System) { onThemeChange(ThemeMode.System) }
            }
        }
        if (visible(stringResource(R.string.welcome_language), "english", "română", "romana")) {
            ChameySettingsCardGroup(stringResource(R.string.welcome_language)) {
                ThemeRow(stringResource(R.string.welcome_language_en), localeTag == "en") { onLocaleChange("en") }
                ThemeRow(stringResource(R.string.welcome_language_ro), localeTag == "ro") { onLocaleChange("ro") }
            }
        }
        if (visible(stringResource(R.string.welcome_terms), stringResource(R.string.welcome_privacy))) {
            ChameySettingsCardGroup(stringResource(R.string.settings_legal)) {
                Text(stringResource(R.string.welcome_terms), color = colors.actionPrimary, modifier = Modifier.clickable { onLegal("terms") }.padding(vertical = 8.dp))
                Text(stringResource(R.string.welcome_privacy), color = colors.actionPrimary, modifier = Modifier.clickable { onLegal("privacy") }.padding(vertical = 8.dp))
            }
        }
        ChameyButton(
            label = if (loggingOut) stringResource(R.string.auth_submitting) else stringResource(R.string.home_logout),
            onClick = onLogout,
            variant = ChameyButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
        ChameyButton(stringResource(R.string.action_back), onBack, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
        if (BuildConfig.DEBUG && onOpenCatalog != null) {
            Text(
                text = stringResource(R.string.debug_design_catalog),
                style = ChameyTypography.small,
                color = colors.textMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCatalog)
                    .padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun ThemeRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = ChameyThemeTokens.colors
    Text(
        text = label,
        style = ChameyTypography.body,
        color = if (selected) colors.actionPrimary else colors.textPrimary,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
    )
}
