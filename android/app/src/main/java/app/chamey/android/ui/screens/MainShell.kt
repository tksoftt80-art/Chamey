package app.chamey.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chamey.android.R
import app.chamey.android.data.SessionUser
import app.chamey.android.data.VideoItem
import app.chamey.android.ui.components.ChameyBottomBar
import app.chamey.android.ui.components.ChameyEmptyState
import app.chamey.android.ui.components.ChameyTab
import app.chamey.android.ui.theme.ChameyThemeTokens

@Composable
fun MainShell(
    user: SessionUser,
    token: String,
    localeTag: String,
    uploadEnabled: Boolean,
    loggingOut: Boolean,
    onCreate: () -> Unit,
    onDrafts: () -> Unit,
    onFavorites: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    var tab by remember { mutableStateOf(ChameyTab.Profile) }
    val labels = mapOf(
        ChameyTab.Home to stringResource(R.string.tab_home),
        ChameyTab.Discover to stringResource(R.string.tab_discover),
        ChameyTab.Create to stringResource(R.string.tab_create),
        ChameyTab.Messages to stringResource(R.string.tab_messages),
        ChameyTab.Profile to stringResource(R.string.tab_profile),
    )
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        Column(Modifier.weight(1f).statusBarsPadding()) {
            when (tab) {
                ChameyTab.Home -> StageGate(
                    title = stringResource(R.string.tab_home),
                    body = stringResource(R.string.stage_feed_body),
                    onCreate = onCreate,
                    onProfile = { tab = ChameyTab.Profile },
                )
                ChameyTab.Discover -> StageGate(
                    title = stringResource(R.string.tab_discover),
                    body = stringResource(R.string.stage_discover_body),
                    onCreate = onCreate,
                    onProfile = { tab = ChameyTab.Profile },
                )
                ChameyTab.Create -> StageGate(
                    title = stringResource(R.string.tab_create),
                    body = stringResource(R.string.stage_create_body),
                    onCreate = onCreate,
                    onProfile = { tab = ChameyTab.Profile },
                )
                ChameyTab.Messages -> StageGate(
                    title = stringResource(R.string.tab_messages),
                    body = stringResource(R.string.stage_messages_body),
                    onCreate = onCreate,
                    onProfile = { tab = ChameyTab.Profile },
                )
                ChameyTab.Profile -> ProfileHomeScreen(
                    user = user,
                    token = token,
                    localeTag = localeTag,
                    uploadEnabled = uploadEnabled,
                    loggingOut = loggingOut,
                    onCreate = onCreate,
                    onDrafts = onDrafts,
                    onFavorites = onFavorites,
                    onOpenVideo = onOpenVideo,
                    onSettings = onSettings,
                    onLogout = onLogout,
                )
            }
        }
        ChameyBottomBar(selected = tab, labels = labels) { next ->
            if (next == ChameyTab.Create) onCreate() else tab = next
        }
    }
}

@Composable
private fun StageGate(title: String, body: String, onCreate: () -> Unit, onProfile: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(ChameyThemeTokens.spacing.screen)) {
        ChameyEmptyState(
            title = title,
            body = body,
            actionLabel = stringResource(R.string.create_open),
            onAction = onCreate,
        )
        androidx.compose.foundation.layout.Spacer(Modifier.padding(top = ChameyThemeTokens.spacing.s2))
        app.chamey.android.ui.components.ChameyButton(
            label = stringResource(R.string.tab_profile),
            onClick = onProfile,
            variant = app.chamey.android.ui.components.ChameyButtonVariant.Secondary,
            modifier = Modifier.padding(top = ChameyThemeTokens.spacing.s2),
        )
    }
}
