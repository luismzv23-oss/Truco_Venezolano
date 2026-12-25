package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WinRateDonutChart(
    winRatePercent: Int,
    primaryColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(120.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val strokeWidth = 14.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            val sweep = (winRatePercent.coerceIn(0, 100) / 100f) * 360f
            drawArc(
                color = primaryColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$winRatePercent%",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Victorias",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PointsTrendLineChart(
    values: List<Float>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    if (values.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth().height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Juega o registra partidas para ver tu evolución.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val safeValues = if (values.size == 1) listOf(values[0], values[0]) else values
    val maxVal = maxOf(safeValues.maxOrNull() ?: 24f, 12f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        val w = size.width
        val h = size.height
        // Horizontal guides
        for (step in 0..3) {
            val y = h * (step / 3f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val dx = w / (safeValues.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()

        safeValues.forEachIndexed { idx, value ->
            val x = idx * dx
            val normalized = (value / maxVal).coerceIn(0f, 1f)
            val y = h - (normalized * (h - 14.dp.toPx())) - 7.dp.toPx()
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (idx - 1) * dx
                val prevNorm = (safeValues[idx - 1] / maxVal).coerceIn(0f, 1f)
                val prevY = h - (prevNorm * (h - 14.dp.toPx())) - 7.dp.toPx()
                val ctrlX = (prevX + x) / 2f
                linePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        safeValues.forEachIndexed { idx, value ->
            val x = idx * dx
            val normalized = (value / maxVal).coerceIn(0f, 1f)
            val y = h - (normalized * (h - 14.dp.toPx())) - 7.dp.toPx()
            drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(x, y))
            drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
fun CategoryBarChart(
    trucoPoints: Int,
    envidoPoints: Int,
    florPoints: Int,
    trucoColor: Color,
    envidoColor: Color,
    florColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(trucoPoints, envidoPoints, florPoints, 1).toFloat()
    val bars = listOf(
        Triple("Truco", trucoPoints, trucoColor),
        Triple("Envido", envidoPoints, envidoColor),
        Triple("Flor", florPoints, florColor)
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEach { (label, value, color) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = value.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    val ratio = (value.toFloat() / maxVal).coerceIn(0.06f, 1f)
                    Canvas(
                        modifier = Modifier
                            .width(44.dp)
                            .height((105f * ratio).dp)
                    ) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
