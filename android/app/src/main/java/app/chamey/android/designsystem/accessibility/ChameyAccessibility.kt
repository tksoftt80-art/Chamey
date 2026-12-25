package app.chamey.android.designsystem.accessibility

import android.provider.Settings
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

val LocalChameyReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberChameyReducedMotion(override: Boolean? = null): Boolean {
    if (override != null) return override
    val context = LocalContext.current
    return remember(context) {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        scale == 0f
    }
}

fun Modifier.chameyMinTouchTarget(): Modifier = defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)

fun Modifier.chameyHeading(): Modifier = semantics { heading() }

fun Modifier.chameyButtonSemantics(
    label: String,
    enabled: Boolean,
    loading: Boolean,
): Modifier = semantics {
    role = Role.Button
    contentDescription = label
    stateDescription = when {
        loading -> "Loading"
        !enabled -> "Disabled"
        else -> "Enabled"
    }
}

fun Modifier.chameyState(description: String): Modifier = semantics {
    stateDescription = description
}
