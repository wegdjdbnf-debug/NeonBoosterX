package com.neonbooster.x.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.neonbooster.x.core.Status
import com.neonbooster.x.ui.theme.LocalNeon
import com.neonbooster.x.ui.theme.TextMuted
import com.neonbooster.x.ui.theme.statusColor
import kotlin.math.cos
import kotlin.math.sin

/** Busur 270° dengan glow berlapis. progress = null → hanya trek kosong (data tidak tersedia). */
@Composable
fun ArcGauge(
    progress: Float?,
    modifier: Modifier = Modifier,
    color: Color = LocalNeon.current.palette.primary,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val env = LocalNeon.current
    val target = (progress ?: 0f).coerceIn(0f, 1f)
    val anim by animateFloatAsState(
        target,
        if (env.animate) tween(900, easing = FastOutSlowInEasing) else snap(),
        label = "gauge"
    )
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.11f
            val topLeft = Offset(stroke, stroke)
            val arcSize = Size(size.width - stroke * 2, size.height - stroke * 2)
            drawArc(
                Color.White.copy(alpha = 0.08f), 135f, 270f, false, topLeft, arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            if (progress != null) {
                val sweep = 270f * anim
                drawArc(color.copy(alpha = 0.10f), 135f, sweep, false, topLeft, arcSize, style = Stroke(stroke * 2.2f, cap = StrokeCap.Round))
                drawArc(color.copy(alpha = 0.18f), 135f, sweep, false, topLeft, arcSize, style = Stroke(stroke * 1.5f, cap = StrokeCap.Round))
                drawArc(color, 135f, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

/** Grafik garis berbasis waktu (sumbu X = urutan sampel). Label kiri/kanan = waktu awal/akhir. */
@Composable
fun LineChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = LocalNeon.current.palette.primary,
    minY: Float = 0f,
    maxY: Float = 100f,
    startLabel: String = "",
    endLabel: String = ""
) {
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val w = size.width
            val h = size.height
            for (i in 0..3) {
                val y = h * i / 3f
                drawLine(Color.White.copy(alpha = 0.07f), Offset(0f, y), Offset(w, y), 1.dp.toPx())
            }
            if (values.size >= 2) {
                val range = (maxY - minY).coerceAtLeast(0.0001f)
                fun px(i: Int): Float = w * i / (values.size - 1)
                fun py(i: Int): Float = h - ((values[i] - minY) / range).coerceIn(0f, 1f) * h
                val line = Path().apply {
                    moveTo(px(0), py(0))
                    for (i in 1 until values.size) lineTo(px(i), py(i))
                }
                val fill = Path().apply {
                    moveTo(px(0), h)
                    for (i in values.indices) lineTo(px(i), py(i))
                    lineTo(px(values.lastIndex), h)
                    close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), Color.Transparent)))
                drawPath(line, color.copy(alpha = 0.10f), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(line, color.copy(alpha = 0.20f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(color, 4.dp.toPx(), Offset(px(values.lastIndex), py(values.lastIndex)))
            }
        }
        if (startLabel.isNotEmpty() || endLabel.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(startLabel, color = TextMuted, style = MaterialTheme.typography.labelMedium)
                Text(endLabel, color = TextMuted, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/**
 * Radar pemindaian. Titik (blip) hanya muncul untuk langkah yang SUDAH selesai diperiksa
 * dan warnanya mengikuti status nyata hasil pembacaan.
 */
@Composable
fun RadarScan(running: Boolean, blips: List<Status>, modifier: Modifier = Modifier) {
    val env = LocalNeon.current
    val sweep by rememberLoop(running && env.animate, 0f, 360f, 2200)
    val c = env.palette.secondary
    Canvas(modifier.aspectRatio(1f)) {
        val r = size.minDimension / 2f
        val ctr = center
        for (i in 1..4) {
            drawCircle(c.copy(alpha = 0.22f), radius = r * i / 4f, center = ctr, style = Stroke(1.dp.toPx()))
        }
        drawLine(c.copy(alpha = 0.18f), Offset(ctr.x - r, ctr.y), Offset(ctr.x + r, ctr.y), 1.dp.toPx())
        drawLine(c.copy(alpha = 0.18f), Offset(ctr.x, ctr.y - r), Offset(ctr.x, ctr.y + r), 1.dp.toPx())
        rotate(sweep, ctr) {
            drawCircle(
                Brush.sweepGradient(
                    0f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1f to c.copy(alpha = 0.55f),
                    center = ctr
                ),
                radius = r,
                center = ctr
            )
        }
        blips.forEachIndexed { i, st ->
            val ang = Math.toRadians((i * 137.5) % 360.0)
            val rad = r * (0.32f + 0.55f * (((i * 37) % 100) / 100f))
            val col = statusColor(st)
            val p = Offset(ctr.x + (rad * cos(ang)).toFloat(), ctr.y + (rad * sin(ang)).toFloat())
            drawCircle(col.copy(alpha = 0.25f), 9.dp.toPx(), p)
            drawCircle(col, 4.dp.toPx(), p)
        }
    }
}
