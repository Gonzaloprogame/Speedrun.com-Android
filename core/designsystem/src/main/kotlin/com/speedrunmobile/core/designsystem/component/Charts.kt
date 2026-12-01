package com.speedrunmobile.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Minimal line chart drawn with Canvas (no third-party chart library). Lower values are better in
 * speedrunning, so the Y axis is not inverted: a descending line means improvement.
 * [description] is exposed to accessibility services as a textual summary of the data.
 */
@Composable
fun LineChart(
    values: List<Float>,
    description: String,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    highlight: List<Float> = emptyList(),
    highlightColor: Color = MaterialTheme.colorScheme.secondary,
) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        if (values.isEmpty()) return@Canvas
        val all = values + highlight
        val min = all.min()
        val max = all.max()
        val range = (max - min).takeIf { it > 0f } ?: 1f
        val padY = size.height * 0.08f
        fun y(v: Float) = padY + (size.height - 2 * padY) * (1f - (v - min) / range)
        fun x(i: Int, n: Int) = if (n <= 1) size.width / 2 else size.width * i / (n - 1)
        repeat(4) { g ->
            val gy = size.height * g / 3f
            drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }
        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(x(i, values.size), y(v)) else path.lineTo(x(i, values.size), y(v)) }
        val fill = Path().apply {
            addPath(path)
            lineTo(x(values.lastIndex, values.size), size.height)
            lineTo(x(0, values.size), size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)))
        drawPath(path, lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        values.forEachIndexed { i, v -> drawCircle(lineColor, 3.5.dp.toPx(), Offset(x(i, values.size), y(v))) }
        if (highlight.size == values.size) {
            highlight.forEachIndexed { i, v -> drawCircle(highlightColor, 3.dp.toPx(), Offset(x(i, values.size), y(v))) }
        }
    }
}

/** Horizontal bars, e.g. per-segment time save potential. Values are normalized to the max. */
@Composable
fun BarChart(
    values: List<Float>,
    description: String,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.secondary,
    height: Dp = 140.dp,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        if (values.isEmpty()) return@Canvas
        val max = values.max().takeIf { it > 0f } ?: 1f
        val gap = 6.dp.toPx()
        val barWidth = (size.width - gap * (values.size - 1)) / values.size
        values.forEachIndexed { i, v ->
            val left = i * (barWidth + gap)
            drawRoundRect(track, Offset(left, 0f), Size(barWidth, size.height), CornerRadius(6f))
            val h = size.height * (v / max)
            drawRoundRect(barColor, Offset(left, size.height - h), Size(barWidth, h), CornerRadius(6f))
        }
    }
}
