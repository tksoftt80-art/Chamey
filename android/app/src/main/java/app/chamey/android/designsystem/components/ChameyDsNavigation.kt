package app.chamey.android.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.chamey.android.designsystem.accessibility.chameyHeading
import app.chamey.android.designsystem.icons.ChameyIcons
import app.chamey.android.designsystem.theme.ChameyDs

enum class ChameyDsTab { Home, Discover, Create, Messages, Profile }

@Composable
fun ChameyDsBottomBar(
    selected: ChameyDsTab,
    labels: Map<ChameyDsTab, String>,
    onSelect: (ChameyDsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ChameyDs.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .padding(horizontal = ChameyDs.space.sm, vertical = ChameyDs.space.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DsTabItem(ChameyIcons.Home, labels[ChameyDsTab.Home].orEmpty(), selected == ChameyDsTab.Home) { onSelect(ChameyDsTab.Home) }
        DsTabItem(ChameyIcons.Discover, labels[ChameyDsTab.Discover].orEmpty(), selected == ChameyDsTab.Discover) { onSelect(ChameyDsTab.Discover) }
        ChameyCreateActionButton(labels[ChameyDsTab.Create].orEmpty(), { onSelect(ChameyDsTab.Create) })
        DsTabItem(ChameyIcons.Messages, labels[ChameyDsTab.Messages].orEmpty(), selected == ChameyDsTab.Messages) { onSelect(ChameyDsTab.Messages) }
        DsTabItem(ChameyIcons.Profile, labels[ChameyDsTab.Profile].orEmpty(), selected == ChameyDsTab.Profile) { onSelect(ChameyDsTab.Profile) }
    }
}

@Composable
private fun DsTabItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = ChameyDs.colors
    val press = rememberChameyPressState()
    Column(
        modifier = Modifier
            .height(52.dp)
            .chameyPressable(true, press, onClick = onClick)
            .padding(horizontal = ChameyDs.space.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) colors.actionPrimary else colors.textSecondary,
            modifier = Modifier.size(if (selected) 24.dp else 22.dp),
        )
        Text(label, style = ChameyDs.type.micro, color = if (selected) colors.actionPrimary else colors.textSecondary)
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(width = if (selected) 12.dp else 0.dp, height = 2.dp)
                .background(colors.actionPrimary),
        )
    }
}

@Composable
fun ChameyDsTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    val colors = ChameyDs.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .statusBarsPadding()
            .height(ChameyDs.size.topBar)
            .padding(horizontal = ChameyDs.space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            ChameyDsIconButton(ChameyIcons.ChevronLeft, "Back", onBack)
        }
        Text(
            title,
            style = ChameyDs.type.h2,
            color = colors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = ChameyDs.space.sm)
                .chameyHeading(),
        )
        actions()
    }
}
