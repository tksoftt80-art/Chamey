package app.chamey.android.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.chamey.android.designsystem.icons.ChameyIcons
import app.chamey.android.designsystem.theme.ChameyDs

@Composable
fun ChameyDsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    helper: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxChars: Int? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = ChameyDs.colors
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(ChameyDs.shape.input)
    val border = when {
        error != null -> colors.actionDanger
        focused -> colors.focusRing
        else -> colors.borderSubtle
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Text(label, style = ChameyDs.type.caption, color = colors.textSecondary)
        Row(
            modifier = Modifier
                .padding(top = ChameyDs.space.xs)
                .fillMaxWidth()
                .heightIn(min = if (singleLine) ChameyDs.size.inputHeight else 96.dp)
                .background(colors.input, shape)
                .border(if (focused || error != null) ChameyDs.size.focusRing else ChameyDs.size.hairline, border, shape)
                .padding(horizontal = ChameyDs.space.md, vertical = ChameyDs.space.sm),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, style = ChameyDs.type.body, color = colors.textMuted)
                }
                BasicTextField(
                    value = value,
                    onValueChange = { next ->
                        if (maxChars == null || next.length <= maxChars) onValueChange(next)
                    },
                    enabled = enabled,
                    singleLine = singleLine,
                    textStyle = ChameyDs.type.body.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.actionPrimary),
                    visualTransformation = if (password && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }
            if (password && onTogglePassword != null) {
                ChameyDsIconButton(
                    icon = if (passwordVisible) ChameyIcons.EyeOff else ChameyIcons.Eye,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    onClick = onTogglePassword,
                    modifier = Modifier.size(40.dp),
                )
            }
            trailing?.invoke()
        }
        Row(Modifier.fillMaxWidth().padding(top = ChameyDs.space.xs)) {
            val message = error ?: helper
            if (message != null) {
                Text(
                    message,
                    style = ChameyDs.type.caption,
                    color = if (error != null) colors.actionDanger else colors.textMuted,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Box(Modifier.weight(1f))
            }
            if (maxChars != null) {
                Text("${value.length}/$maxChars", style = ChameyDs.type.caption, color = colors.textMuted)
            }
        }
    }
}

@Composable
fun ChameyPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
) {
    var visible by remember { mutableStateOf(false) }
    ChameyDsTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        error = error,
        enabled = enabled,
        password = true,
        passwordVisible = visible,
        onTogglePassword = { visible = !visible },
    )
}

@Composable
fun ChameyMultilineField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    maxChars: Int = 150,
    error: String? = null,
    helper: String? = null,
) {
    ChameyDsTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        singleLine = false,
        maxChars = maxChars,
        error = error,
        helper = helper,
    )
}

@Composable
fun ChameyDsSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ChameyDs.colors
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(ChameyDs.size.inputHeight)
            .background(colors.input, shape)
            .border(
                if (focused) ChameyDs.size.focusRing else ChameyDs.size.hairline,
                if (focused) colors.focusRing else colors.borderSubtle,
                shape,
            )
            .padding(horizontal = ChameyDs.space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ChameyIcons.Search, contentDescription = placeholder, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f).padding(start = ChameyDs.space.sm)) {
            if (value.isEmpty()) {
                Text(placeholder, style = ChameyDs.type.body, color = colors.textMuted)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = ChameyDs.type.body.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.actionPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        if (value.isNotEmpty()) {
            ChameyDsIconButton(
                icon = ChameyIcons.Close,
                contentDescription = "Clear search",
                onClick = { onValueChange("") },
            )
        }
    }
}
