package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LabBlue
import com.example.ui.theme.LabCobalt
import com.example.ui.theme.LabIndigo
import com.example.ui.theme.LabViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tam ekran arka planı için mor-mavi tonlarında laboratuvar koordinat ızgarası,
 * kalibrasyon artıları ve moleküler altıgen motifler çizer.
 */
fun Modifier.labGridBackground(isDark: Boolean): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height

    val purpleGlow = if (isDark) LabViolet.copy(alpha = 0.14f) else LabViolet.copy(alpha = 0.09f)
    val blueGlow = if (isDark) LabBlue.copy(alpha = 0.11f) else LabCobalt.copy(alpha = 0.07f)

    // Sağ üst mor ve sol alt mavi laboratuvar ışıması
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(purpleGlow, Color.Transparent),
            center = Offset(w * 0.9f, h * 0.1f),
            radius = maxOf(w, h) * 0.55f
        ),
        center = Offset(w * 0.9f, h * 0.1f),
        radius = maxOf(w, h) * 0.55f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(blueGlow, Color.Transparent),
            center = Offset(w * 0.1f, h * 0.85f),
            radius = maxOf(w, h) * 0.55f
        ),
        center = Offset(w * 0.1f, h * 0.85f),
        radius = maxOf(w, h) * 0.55f
    )

    // Hassas laboratuvar ızgarası
    val step = 32.dp.toPx()
    val gridAlpha = if (isDark) 0.065f else 0.055f
    val gridColor = LabIndigo.copy(alpha = gridAlpha)
    val strokeW = 0.8.dp.toPx()

    var x = 0f
    var colIdx = 0
    while (x <= w) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = strokeW)
        x += step
        colIdx++
    }
    var y = 0f
    while (y <= h) {
        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = strokeW)
        y += step
    }

    // Kalibrasyon (+) işaretleri her 3x3 düğümde
    val crossColor = (if (isDark) LabBlue else LabViolet).copy(alpha = if (isDark) 0.18f else 0.14f)
    val arm = 3.5.dp.toPx()
    val majorStep = step * 3f
    var mx = majorStep
    while (mx < w) {
        var my = majorStep
        while (my < h) {
            drawLine(crossColor, Offset(mx - arm, my), Offset(mx + arm, my), strokeWidth = 1.dp.toPx())
            drawLine(crossColor, Offset(mx, my - arm), Offset(mx, my + arm), strokeWidth = 1.dp.toPx())
            my += majorStep
        }
        mx += majorStep
    }

    // Üst sağ köşede zarif moleküler altıgen desen
    val hexRadius = 26.dp.toPx()
    val hexStroke = (if (isDark) LabViolet else LabCobalt).copy(alpha = if (isDark) 0.10f else 0.08f)
    val centers = listOf(
        Offset(w - 36.dp.toPx(), 54.dp.toPx()),
        Offset(w - 78.dp.toPx(), 78.dp.toPx()),
        Offset(w - 36.dp.toPx(), 102.dp.toPx())
    )
    centers.forEach { center ->
        val path = Path()
        for (i in 0 until 6) {
            val angle = PI / 3.0 * i + PI / 6.0
            val px = center.x + (hexRadius * cos(angle)).toFloat()
            val py = center.y + (hexRadius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, color = hexStroke, style = Stroke(width = 1.1.dp.toPx()))
    }
}

/**
 * Öne çıkan kartlar için laboratuvar mikro cetvel çizgileri ve moleküler bağ deseni.
 */
fun Modifier.labCardPattern(
    primaryAccent: Color = LabViolet,
    secondaryAccent: Color = LabBlue
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height

    // Hafif mor-mavi çapraz aura
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                primaryAccent.copy(alpha = 0.12f),
                secondaryAccent.copy(alpha = 0.07f),
                Color.Transparent
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    // Sağ tarafta laboratuvar moleküler halkalar + bağlantı çizgileri
    val c1 = Offset(w * 0.88f, h * 0.28f)
    val c2 = Offset(w * 0.78f, h * 0.54f)
    val c3 = Offset(w * 0.92f, h * 0.76f)
    val lineColor = secondaryAccent.copy(alpha = 0.14f)
    val nodeStroke = primaryAccent.copy(alpha = 0.18f)

    drawLine(lineColor, c1, c2, strokeWidth = 1.2.dp.toPx())
    drawLine(lineColor, c2, c3, strokeWidth = 1.2.dp.toPx())
    drawCircle(nodeStroke, radius = 14.dp.toPx(), center = c1, style = Stroke(1.dp.toPx()))
    drawCircle(nodeStroke, radius = 9.dp.toPx(), center = c2, style = Stroke(1.dp.toPx()))
    drawCircle(secondaryAccent.copy(alpha = 0.16f), radius = 12.dp.toPx(), center = c3, style = Stroke(1.dp.toPx()))
    drawCircle(primaryAccent.copy(alpha = 0.24f), radius = 3.dp.toPx(), center = c1)
    drawCircle(secondaryAccent.copy(alpha = 0.24f), radius = 3.dp.toPx(), center = c2)

    // Alt kenarda hassas laboratuvar ölçek çizgileri (tick marks)
    val tickStep = 10.dp.toPx()
    var tx = 16.dp.toPx()
    var idx = 0
    while (tx < w - 16.dp.toPx()) {
        val tickH = if (idx % 4 == 0) 6.dp.toPx() else 3.dp.toPx()
        drawLine(
            color = primaryAccent.copy(alpha = if (idx % 4 == 0) 0.20f else 0.10f),
            start = Offset(tx, h),
            end = Offset(tx, h - tickH),
            strokeWidth = 1.dp.toPx()
        )
        tx += tickStep
        idx++
    }
}

@Composable
fun LabSectionBadge(
    text: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor
        )
    }
}
