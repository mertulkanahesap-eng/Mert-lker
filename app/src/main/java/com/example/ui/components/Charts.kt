package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralPink
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LabBlue
import com.example.ui.theme.LabCobalt
import com.example.ui.theme.LabIndigo
import com.example.ui.theme.LabViolet
import com.example.ui.theme.WarmOrange
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WeeklyGoalRing(
    completed: Int,
    goal: Int,
    modifier: Modifier = Modifier
) {
    val targetFraction = (completed.toFloat() / goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 700),
        label = "goal_ring"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.size(84.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val strokeWidth = 8.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                startAngle = -90f,
                sweepAngle = 360f * animatedFraction,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$completed/$goal",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Hedef",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val MUSCLE_CHART_COLORS = listOf(
    LabViolet,
    LabBlue,
    LabIndigo,
    LabCobalt,
    CoralPink,
    EmeraldMint,
    WarmOrange,
    AmberGold
)

@Composable
fun MuscleDonutChart(
    items: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val total = items.sumOf { it.second }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface

    if (total <= 0) {
        Box(modifier = modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            Text("Henüz kas grubu verisi yok", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(modifier = Modifier.size(144.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                var startAngle = -90f
                val stroke = 24.dp.toPx()
                items.forEachIndexed { idx, (_, count) ->
                    if (count > 0) {
                        val sweep = (count.toFloat() / total.toFloat()) * 360f
                        drawArc(
                            color = MUSCLE_CHART_COLORS[idx % MUSCLE_CHART_COLORS.size],
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = textColor)
                Text("Set", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEachIndexed { idx, (label, count) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MUSCLE_CHART_COLORS[idx % MUSCLE_CHART_COLORS.size])
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MuscleRadarChart(
    items: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val maxVal = (items.maxOfOrNull { it.second } ?: 1).coerceAtLeast(4).toFloat()
    val gridColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.fillMaxWidth().height(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(22.dp)) {
            val count = items.size
            if (count < 3) return@Canvas
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = minOf(cx, cy) * 0.78f

            // Concentric rings
            for (ring in 1..4) {
                val r = radius * (ring / 4f)
                val ringPath = Path()
                for (i in 0 until count) {
                    val angle = -PI / 2.0 + (2.0 * PI * i / count)
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                }
                ringPath.close()
                drawPath(ringPath, color = gridColor.copy(alpha = 0.6f), style = Stroke(width = 1.dp.toPx()))
            }

            // Spokes & Labels
            val paint = android.graphics.Paint().apply {
                color = labelColor
                textSize = 10.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
            for (i in 0 until count) {
                val angle = -PI / 2.0 + (2.0 * PI * i / count)
                val endX = cx + (radius * cos(angle)).toFloat()
                val endY = cy + (radius * sin(angle)).toFloat()
                drawLine(gridColor.copy(alpha = 0.6f), Offset(cx, cy), Offset(endX, endY), strokeWidth = 1.dp.toPx())

                val lblR = radius + 16.dp.toPx()
                val lx = cx + (lblR * cos(angle)).toFloat()
                val ly = cy + (lblR * sin(angle)).toFloat() + 4.dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(items[i].first, lx, ly, paint)
            }

            // Data polygon
            val dataPath = Path()
            val pts = mutableListOf<Offset>()
            items.forEachIndexed { i, (_, value) ->
                val norm = (value.toFloat() / maxVal).coerceIn(0.08f, 1f)
                val angle = -PI / 2.0 + (2.0 * PI * i / count)
                val px = cx + (radius * norm * cos(angle)).toFloat()
                val py = cy + (radius * norm * sin(angle)).toFloat()
                pts.add(Offset(px, py))
                if (i == 0) dataPath.moveTo(px, py) else dataPath.lineTo(px, py)
            }
            dataPath.close()
            drawPath(dataPath, color = primaryColor.copy(alpha = 0.25f))
            drawPath(dataPath, color = primaryColor, style = Stroke(width = 2.5.dp.toPx()))
            pts.forEach { drawCircle(primaryColor, radius = 4.dp.toPx(), center = it) }
        }
    }
}

data class LineChartPoint(
    val label: String,
    val value: Double
)

@Composable
fun MetricLineChart(
    points: List<LineChartPoint>,
    lineColor: Color,
    unitSuffix: String = "",
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
            Text("Bu metrik için henüz veri yok", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(175.dp)
            .padding(top = 12.dp, bottom = 22.dp, start = 40.dp, end = 12.dp)
    ) {
        val w = size.width
        val h = size.height
        val minVal = points.minOf { it.value }
        val maxVal = points.maxOf { it.value }
        val range = (maxVal - minVal).takeIf { it > 0.001 } ?: (maxVal.coerceAtLeast(10.0) * 0.2)
        val low = (minVal - range * 0.15).coerceAtLeast(0.0)
        val high = maxVal + range * 0.15
        val span = (high - low).coerceAtLeast(1.0)

        val paint = android.graphics.Paint().apply {
            color = labelColor
            textSize = 10.sp.toPx()
            isAntiAlias = true
        }

        // Horizontal grid & Y labels
        for (i in 0..3) {
            val frac = i / 3f
            val y = h - frac * h
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            val yVal = low + frac * span
            val txt = if (yVal >= 100) yVal.roundToInt().toString() else String.format(java.util.Locale.US, "%.1f", yVal)
            paint.textAlign = android.graphics.Paint.Align.RIGHT
            drawContext.canvas.nativeCanvas.drawText(txt, -8.dp.toPx(), y + 4.dp.toPx(), paint)
        }

        val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1).toFloat()) * w
            val y = h - (((pt.value - low) / span).toFloat() * h)
            Offset(x, y)
        }

        if (coords.size > 1) {
            val fillPath = Path().apply {
                moveTo(coords.first().x, h)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, h)
                close()
            }
            drawPath(
                fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.0f)),
                    startY = 0f,
                    endY = h
                )
            )

            val strokePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val cur = coords[i]
                    val midX = (prev.x + cur.x) / 2f
                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                }
            }
            drawPath(strokePath, color = lineColor, style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round))
        }

        // Data dots & X labels (show sparse labels so they don't overlap)
        val step = (points.size / 4).coerceAtLeast(1)
        paint.textAlign = android.graphics.Paint.Align.CENTER
        coords.forEachIndexed { idx, pt ->
            drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
            if (idx == 0 || idx == points.lastIndex || idx % step == 0) {
                drawContext.canvas.nativeCanvas.drawText(points[idx].label, pt.x, h + 16.dp.toPx(), paint)
            }
        }
    }
}
