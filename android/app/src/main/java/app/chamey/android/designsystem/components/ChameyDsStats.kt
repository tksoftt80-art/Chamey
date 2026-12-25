package app.chamey.android.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.chamey.android.designsystem.theme.ChameyDs

/**
 * Pure UI for future Chamey Studio. Values are caller-supplied; this component
 * never loads or invents analytics.
 */
@Composable
fun ChameyMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    delta: String? = null,
    positive: Boolean? = null,
) {
    val colors = ChameyDs.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(ChameyDs.shape.md))
            .padding(ChameyDs.space.lg),
        verticalArrangement = Arrangement.spacedBy(ChameyDs.space.xs),
    ) {
        Text(label, style = ChameyDs.type.caption, color = colors.textSecondary)
        Text(value, style = ChameyDs.type.stat, color = colors.textPrimary)
        if (delta != null) {
            ChameyDeltaBadge(delta, positive ?: true)
        }
    }
}

@Composable
fun ChameyDeltaBadge(
    delta: String,
    positive: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ChameyDs.colors
    Text(
        text = delta,
        style = ChameyDs.type.micro,
        color = if (positive) colors.success else colors.actionDanger,
        modifier = modifier,
    )
}

@Composable
fun ChameySparkline(
    points: List<Float>,
    modifier: Modifier = Modifier,
) {
    val colors = ChameyDs.colors
    Canvas(modifier.fillMaxWidth().height(56.dp)) {
        if (points.size < 2) return@Canvas
        val max = (points.maxOrNull() ?: 1f).coerceAtLeast(0.01f)
        val min = points.minOrNull() ?: 0f
        val span = (max - min).coerceAtLeast(0.01f)
        val path = Path()
        points.forEachIndexed { index, value ->
            val x = size.width * index / (points.lastIndex)
            val y = size.height - ((value - min) / span) * size.height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, colors.actionPrimary, style = Stroke(width = 3f, cap = StrokeCap.Round))
        val last = points.last()
        val lastX = size.width
        val lastY = size.height - ((last - min) / span) * size.height
        drawCircle(colors.actionPrimary, radius = 4f, center = Offset(lastX, lastY))
    }
}

@Composable
fun ChameyBarChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
) {
    val colors = ChameyDs.colors
    val max = (values.maxOrNull() ?: 1f).coerceAtLeast(0.01f)
    Row(
        modifier = modifier.fillMaxWidth().height(72.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEach { value ->
            androidx.compose.foundation.layout.Box(
                Modifier
                    .weight(1f)
                    .height((72 * (value / max)).dp.coerceAtLeast(4.dp))
                    .background(colors.actionPrimary.copy(alpha = 0.84f), RoundedCornerShape(4.dp)),
            )
        }
    }
}
