package app.chamey.android.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.chamey.android.designsystem.components.ChameyAvatarSize
import app.chamey.android.designsystem.components.ChameyBadgeKind
import app.chamey.android.designsystem.components.ChameyBarChart
import app.chamey.android.designsystem.components.ChameyButtonVariant
import app.chamey.android.designsystem.components.ChameyCaptionBlock
import app.chamey.android.designsystem.components.ChameyChip
import app.chamey.android.designsystem.components.ChameyCreateActionButton
import app.chamey.android.designsystem.components.ChameyDeltaBadge
import app.chamey.android.designsystem.components.ChameyDsAvatar
import app.chamey.android.designsystem.components.ChameyDsBadge
import app.chamey.android.designsystem.components.ChameyDsBottomBar
import app.chamey.android.designsystem.components.ChameyDsBottomSheet
import app.chamey.android.designsystem.components.ChameyDsButton
import app.chamey.android.designsystem.components.ChameyDsDialog
import app.chamey.android.designsystem.components.ChameyDsEmptyState
import app.chamey.android.designsystem.components.ChameyDsErrorState
import app.chamey.android.designsystem.components.ChameyDsIconButton
import app.chamey.android.designsystem.components.ChameyDsLoadingState
import app.chamey.android.designsystem.components.ChameyDsProgress
import app.chamey.android.designsystem.components.ChameyDsSearchBar
import app.chamey.android.designsystem.components.ChameyDsSlider
import app.chamey.android.designsystem.components.ChameyDsSnackbar
import app.chamey.android.designsystem.components.ChameyDsSwitch
import app.chamey.android.designsystem.components.ChameyDsTab
import app.chamey.android.designsystem.components.ChameyDsTextField
import app.chamey.android.designsystem.components.ChameyDsToast
import app.chamey.android.designsystem.components.ChameyDsTopBar
import app.chamey.android.designsystem.components.ChameyDurationChip
import app.chamey.android.designsystem.components.ChameyFollowButton
import app.chamey.android.designsystem.components.ChameyMetricTile
import app.chamey.android.designsystem.components.ChameyMultilineField
import app.chamey.android.designsystem.components.ChameyPasswordField
import app.chamey.android.designsystem.components.ChameyPlaybackScrubber
import app.chamey.android.designsystem.components.ChameyProgressKind
import app.chamey.android.designsystem.components.ChameySkeleton
import app.chamey.android.designsystem.components.ChameySparkline
import app.chamey.android.designsystem.components.ChameyVideoActionRail
import app.chamey.android.designsystem.components.ChameyVideoChrome
import app.chamey.android.designsystem.icons.ChameyIcons
import app.chamey.android.designsystem.theme.ChameyDs
import app.chamey.android.designsystem.theme.ChameyDsTheme
import app.chamey.android.designsystem.theme.ChameyThemeMode

enum class CatalogSection {
    Palette,
    Buttons,
    Navigation,
    Media,
}

@Composable
fun DesignSystemCatalogScreen(
    onBack: () -> Unit,
    initialSection: CatalogSection = CatalogSection.Palette,
    initialMode: ChameyThemeMode = ChameyThemeMode.DarkOled,
) {
    var mode by remember { mutableStateOf(initialMode) }
    var reduced by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf(initialSection) }
    ChameyDsTheme(themeMode = mode, reducedMotionOverride = reduced) {
        val colors = ChameyDs.colors
        Column(
            Modifier
                .fillMaxSize()
                .background(colors.canvas),
        ) {
            ChameyDsTopBar(title = "Design System 2.0", onBack = onBack)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ChameyDs.space.screen, vertical = ChameyDs.space.md),
                verticalArrangement = Arrangement.spacedBy(ChameyDs.space.md),
            ) {
                Text("Chamey Nocturne", style = ChameyDs.type.display, color = colors.textPrimary)
                Text(
                    "Internal catalog. Debug builds only.",
                    style = ChameyDs.type.callout,
                    color = colors.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ChameyChip("Dark OLED", mode == ChameyThemeMode.DarkOled, { mode = ChameyThemeMode.DarkOled })
                    ChameyChip("Light", mode == ChameyThemeMode.Light, { mode = ChameyThemeMode.Light })
                    ChameyChip("System", mode == ChameyThemeMode.System, { mode = ChameyThemeMode.System })
                    ChameyChip("Reduced motion", reduced, { reduced = !reduced })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    CatalogSection.entries.forEach { item ->
                        ChameyChip(item.name, section == item, { section = item })
                    }
                }
                when (section) {
                    CatalogSection.Palette -> PaletteSection()
                    CatalogSection.Buttons -> ButtonsSection()
                    CatalogSection.Navigation -> NavigationSection()
                    CatalogSection.Media -> MediaSection()
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun CatalogShot(
    section: CatalogSection,
    mode: ChameyThemeMode,
) {
    DesignSystemCatalogScreen(onBack = {}, initialSection = section, initialMode = mode)
}

@Composable
private fun PaletteSection() {
    val colors = ChameyDs.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Palette", style = ChameyDs.type.h1, color = colors.textPrimary)
        Swatch("Canvas", colors.canvas, colors.textPrimary)
        Swatch("Surface", colors.surface, colors.textPrimary)
        Swatch("Raised", colors.surfaceRaised, colors.textPrimary)
        Swatch("Primary", colors.actionPrimary, colors.textInverse)
        Swatch("Secondary", colors.actionSecondary, colors.textInverse)
        Swatch("Danger", colors.actionDanger, colors.textOnVideo)
        Text("Typography", style = ChameyDs.type.h1, color = colors.textPrimary)
        Text("Display Fraunces", style = ChameyDs.type.display, color = colors.textPrimary)
        Text("Title 28", style = ChameyDs.type.title, color = colors.textPrimary)
        Text("Body 16 — readable product copy.", style = ChameyDs.type.body, color = colors.textPrimary)
        Text("Caption meta", style = ChameyDs.type.caption, color = colors.textSecondary)
        Text("12,480", style = ChameyDs.type.stat, color = colors.textPrimary)
        Text("Icons", style = ChameyDs.type.h1, color = colors.textPrimary)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChameyIcons.all.forEach { (name, icon) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, contentDescription = name, tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                    Text(name, style = ChameyDs.type.micro, color = colors.textMuted)
                }
            }
        }
    }
}

@Composable
private fun Swatch(label: String, color: androidx.compose.ui.graphics.Color, text: androidx.compose.ui.graphics.Color) {
    val colors = ChameyDs.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(color, RoundedCornerShape(10.dp))
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = ChameyDs.type.callout, color = text)
    }
}

@Composable
private fun ButtonsSection() {
    val colors = ChameyDs.colors
    var text by remember { mutableStateOf("Chamey") }
    var password by remember { mutableStateOf("secret-pass") }
    var bio by remember { mutableStateOf("Night videos.") }
    var search by remember { mutableStateOf("") }
    var on by remember { mutableStateOf(true) }
    var slider by remember { mutableStateOf(0.42f) }
    var following by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Buttons", style = ChameyDs.type.h1, color = colors.textPrimary)
        ChameyDsButton("Primary", {}, Modifier.fillMaxWidth())
        ChameyDsButton("Secondary", {}, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
        ChameyDsButton("Tonal", {}, Modifier.fillMaxWidth(), ChameyButtonVariant.Tonal)
        ChameyDsButton("Ghost", {}, Modifier.fillMaxWidth(), ChameyButtonVariant.Ghost)
        ChameyDsButton("Destructive", {}, Modifier.fillMaxWidth(), ChameyButtonVariant.Destructive)
        ChameyDsButton("Disabled", {}, Modifier.fillMaxWidth(), enabled = false)
        ChameyDsButton("Loading", {}, Modifier.fillMaxWidth(), loading = true)
        ChameyDsButton("Error", {}, Modifier.fillMaxWidth(), error = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChameyDsIconButton(ChameyIcons.Settings, "Settings", {})
            ChameyCreateActionButton("Create", {})
            ChameyChip("For You", true, {})
            ChameyChip("Following", false, {})
            ChameyFollowButton(following, { following = !following })
        }
        Text("Inputs", style = ChameyDs.type.h1, color = colors.textPrimary)
        ChameyDsTextField(text, { text = it }, "Display name", helper = "Shown on your profile")
        ChameyDsTextField("bad", {}, "Email", error = "Enter a valid email.")
        ChameyPasswordField(password, { password = it }, "Password")
        ChameyMultilineField(bio, { bio = it }, "Bio", maxChars = 80)
        ChameyDsSearchBar(search, { search = it }, "Search")
        ChameyDsSwitch(on, { on = it }, "Haptics")
        ChameyDsSlider(slider, { slider = it }, "Volume")
    }
}

@Composable
private fun NavigationSection() {
    val colors = ChameyDs.colors
    var sheet by remember { mutableStateOf(true) }
    var dialog by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Navigation", style = ChameyDs.type.h1, color = colors.textPrimary)
        ChameyDsTopBar("Profile", onBack = {}, actions = {
            ChameyDsIconButton(ChameyIcons.Bell, "Notifications", {})
        })
        ChameyDsBottomBar(
            selected = ChameyDsTab.Home,
            labels = mapOf(
                ChameyDsTab.Home to "Home",
                ChameyDsTab.Discover to "Discover",
                ChameyDsTab.Create to "Create",
                ChameyDsTab.Messages to "Inbox",
                ChameyDsTab.Profile to "Profile",
            ),
            onSelect = {},
        )
        ChameyDsToast("Clip saved to drafts.", actionLabel = "Undo", onAction = {})
        ChameyDsSnackbar("You're offline. Actions will retry.")
        ChameyDsButton("Show dialog", { dialog = true }, Modifier.fillMaxWidth(), ChameyButtonVariant.Secondary)
        ChameyDsBottomSheet(sheet, "Comments", { sheet = false }) {
            Text("Sheet content uses overlay surface and a 32×4 handle.", color = colors.textSecondary, style = ChameyDs.type.body)
        }
        ChameyDsDialog(
            visible = dialog,
            title = "Delete draft?",
            body = "This cannot be undone.",
            confirmLabel = "Delete",
            dismissLabel = "Keep",
            onConfirm = { dialog = false },
            onDismiss = { dialog = false },
            destructive = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChameyDsBadge("Ready", ChameyBadgeKind.Status)
            ChameyDsBadge("3", ChameyBadgeKind.Count)
            ChameyDsBadge("Verified", ChameyBadgeKind.Verified)
            ChameyDsBadge("Live", ChameyBadgeKind.Live)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChameyDsAvatar("CH", ChameyAvatarSize.Xs)
            ChameyDsAvatar("CH", ChameyAvatarSize.Sm, online = true)
            ChameyDsAvatar("CH", ChameyAvatarSize.Md, live = true)
            ChameyDsAvatar("CH", ChameyAvatarSize.Lg)
        }
    }
}

@Composable
private fun MediaSection() {
    val colors = ChameyDs.colors
    var liked by remember { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Video & Studio", style = ChameyDs.type.h1, color = colors.textPrimary)
        Text(
            "Studio tiles render caller-supplied values only. No sample analytics are treated as live data.",
            style = ChameyDs.type.caption,
            color = colors.textMuted,
        )
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(280.dp)) {
            ChameyVideoChrome(
                video = { androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(colors.surfaceRaised)) },
                rail = {
                    ChameyVideoActionRail(
                        liked = liked,
                        likeCount = "128",
                        commentCount = "14",
                        onLike = { liked = !liked },
                        onComment = {},
                        onShare = {},
                        onSound = {},
                    )
                },
                caption = {
                    ChameyCaptionBlock("chamey", "A quiet night clip.", "Original sound")
                    Spacer(Modifier.height(8.dp))
                    ChameyPlaybackScrubber(0.42f)
                    Spacer(Modifier.height(8.dp))
                    ChameyDurationChip("0:18", "Ready")
                },
            )
        }
        ChameyMetricTile("Views", "12,480", delta = "+4.2%", positive = true)
        ChameyDeltaBadge("-1.1%", positive = false)
        ChameySparkline(listOf(2f, 3f, 2.4f, 4.2f, 3.8f, 5.1f, 4.6f))
        ChameyBarChart(listOf(3f, 5f, 4f, 7f, 6f, 8f))
        Text("States", style = ChameyDs.type.h1, color = colors.textPrimary)
        ChameySkeleton(Modifier.fillMaxWidth().height(16.dp))
        ChameySkeleton(Modifier.fillMaxWidth(0.7f).height(16.dp))
        ChameyDsLoadingState("Loading")
        ChameyDsEmptyState("No clips yet", "Record or import a real clip.", actionLabel = "Create", onAction = {})
        ChameyDsErrorState("Could not load", "Check the connection and retry.", "Retry", {})
        ChameyDsProgress(0.62f, kind = ChameyProgressKind.Linear)
        ChameyDsProgress(0.62f, kind = ChameyProgressKind.Circular)
        ChameyDsProgress(0.62f, kind = ChameyProgressKind.Stepped, steps = 4, currentStep = 2)
    }
}
