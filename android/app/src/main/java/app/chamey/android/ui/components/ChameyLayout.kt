package app.chamey.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.chamey.android.ui.theme.ChameyBrandGradient
import app.chamey.android.ui.theme.ChameyThemeTokens
import app.chamey.android.ui.theme.ChameyTypography

enum class ChameyTab { Home, Discover, Create, Messages, Profile }

@Composable
fun ChameyBottomBar(
    selected: ChameyTab,
    labels: Map<ChameyTab, String>,
    onSelect: (ChameyTab) -> Unit,
) {
    val colors = ChameyThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TabItem(Icons.Rounded.Home, labels[ChameyTab.Home].orEmpty(), selected == ChameyTab.Home) { onSelect(ChameyTab.Home) }
        TabItem(Icons.Rounded.Explore, labels[ChameyTab.Discover].orEmpty(), selected == ChameyTab.Discover) { onSelect(ChameyTab.Discover) }
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(ChameyBrandGradient)
                .clickable { onSelect(ChameyTab.Create) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = labels[ChameyTab.Create], tint = colors.textInverse)
        }
        TabItem(Icons.Rounded.Mail, labels[ChameyTab.Messages].orEmpty(), selected == ChameyTab.Messages) { onSelect(ChameyTab.Messages) }
        TabItem(Icons.Rounded.Person, labels[ChameyTab.Profile].orEmpty(), selected == ChameyTab.Profile) { onSelect(ChameyTab.Profile) }
    }
}

@Composable
private fun TabItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = ChameyThemeTokens.colors
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .height(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) colors.actionPrimary else colors.textSecondary)
        Text(label, style = ChameyTypography.small, color = if (selected) colors.actionPrimary else colors.textSecondary)
    }
}

@Composable
fun ChameySearchField(value: String, onValueChange: (String) -> Unit, label: String) {
    val colors = ChameyThemeTokens.colors
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = label, tint = colors.textSecondary) },
        placeholder = { Text(label, style = ChameyTypography.body, color = colors.textMuted) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.input,
            unfocusedContainerColor = colors.input,
            focusedBorderColor = colors.actionPrimary,
            unfocusedBorderColor = colors.borderSubtle,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
        ),
    )
}

@Composable
fun ChameySettingsCardGroup(title: String, content: @Composable () -> Unit) {
    val colors = ChameyThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = ChameyTypography.subtitle, color = colors.textPrimary)
        content()
    }
}

@Composable
fun ChameyStudioMetricCard(label: String, value: String) {
    val colors = ChameyThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Text(label, style = ChameyTypography.small, color = colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        Text(value, style = ChameyTypography.title, color = colors.textPrimary)
    }
}

@Composable
fun ChameyWalletBalanceCard(label: String, value: String) {
    val colors = ChameyThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Text(label, style = ChameyTypography.small, color = colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        Text(value, style = ChameyTypography.title, color = colors.actionSecondary)
    }
}

@Composable
fun ChameyVideoOverlayLayout(
    video: @Composable () -> Unit,
    rail: @Composable () -> Unit,
    footer: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        video()
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { rail() }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
        ) { footer() }
    }
}
