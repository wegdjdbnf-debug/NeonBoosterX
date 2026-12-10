@file:Suppress("DEPRECATION")

package com.neonbooster.x.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.neonbooster.x.ui.theme.LocalNeon
import com.neonbooster.x.ui.theme.TextPrimary
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private fun hexPath(c: Offset, r: Float): Path = Path().apply {
    for (k in 0..5) {
        val a = Math.toRadians((60 * k - 90).toDouble())
        val x = c.x + r * cos(a).toFloat()
        val y = c.y + r * sin(a).toFloat()
        if (k == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun boltPath(c: Offset, s: Float): Path = Path().apply {
    val pts = listOf(0.10f to -0.50f, -0.30f to 0.08f, -0.04f to 0.08f, -0.14f to 0.50f, 0.30f to -0.12f, 0.04f to -0.12f)
    pts.forEachIndexed { i, (x, y) ->
        val px = c.x + x * s
        val py = c.y + y * s
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}

/** Logo neon "3D": heksagon dengan ekstrusi berlapis + rotasi sumbu-Y sungguhan (graphicsLayer) + pulse. */
@Composable
fun NeonLogo(modifier: Modifier = Modifier, spin: Boolean = false, pulse: Boolean = true) {
    val env = LocalNeon.current
    val p = env.palette
    val rotation by rememberLoop(spin && env.animate, -28f, 28f, 2600, reverse = true, easing = FastOutSlowInEasing)
    val glow by rememberLoop(pulse && env.animate, 0.55f, 1f, 1100, reverse = true)
    Canvas(
        modifier.graphicsLayer {
            rotationY = rotation
            cameraDistance = 14f * density
        }
    ) {
        val c = center
        val r = size.minDimension * 0.42f
        val hex = hexPath(c, r)
        val depth = size.minDimension * 0.05f
        for (i in 8 downTo 1) {
            translate(left = i * depth / 8f, top = i * depth / 8f) {
                drawPath(hex, p.tertiary.copy(alpha = 0.10f + 0.04f * (8 - i)))
            }
        }
        drawPath(hex, Color(0xFF0A0A18))
        val stroke = size.minDimension * 0.035f
        drawPath(hex, p.secondary.copy(alpha = 0.10f * glow), style = Stroke(stroke * 3.4f, join = StrokeJoin.Round))
        drawPath(hex, p.secondary.copy(alpha = 0.18f * glow), style = Stroke(stroke * 2.2f, join = StrokeJoin.Round))
        drawPath(
            hex,
            Brush.linearGradient(listOf(p.secondary, p.primary), Offset.Zero, Offset(size.width, size.height)),
            style = Stroke(stroke, join = StrokeJoin.Round)
        )
        val bolt = boltPath(c, r * 1.25f)
        drawPath(bolt, p.primary.copy(alpha = 0.30f * glow), style = Stroke(stroke * 3f, join = StrokeJoin.Round, cap = StrokeCap.Round))
        drawPath(bolt, Brush.verticalGradient(listOf(p.secondary, p.primary), startY = c.y - r * 0.6f, endY = c.y + r * 0.6f))
    }
}

private class Particle(val x: Float, val y: Float, val speed: Float, val radius: Float, val colorIdx: Int, val phase: Float)

/** Partikel neon. animate=false → titik statis (tanpa frame berulang). */
@Composable
fun ParticleField(modifier: Modifier, count: Int, animate: Boolean) {
    val env = LocalNeon.current
    val particles = remember(count) {
        List(count) {
            Particle(
                Random.nextFloat(), Random.nextFloat(),
                0.012f + Random.nextFloat() * 0.03f,
                1f + Random.nextFloat() * 2.2f,
                Random.nextInt(3),
                Random.nextFloat() * 6.28f
            )
        }
    }
    var tick by remember { mutableLongStateOf(0L) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    if (animate) {
        LaunchedEffect(lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var last = 0L
                while (true) {
                    withFrameNanos { now ->
                        if (last != 0L) tick += now - last
                        last = now
                    }
                }
            }
        }
    }
    val colors = listOf(env.palette.primary, env.palette.secondary, env.palette.tertiary)
    Canvas(modifier) {
        val time = tick / 1_000_000_000f
        particles.forEach { q ->
            val y = (((q.y - time * q.speed) % 1f) + 1f) % 1f
            val x = q.x + sin(time * 0.5f + q.phase) * 0.012f
            drawCircle(colors[q.colorIdx].copy(alpha = 0.35f), q.radius.dp.toPx(), Offset(x * size.width, y * size.height))
        }
    }
}

@Composable
fun NeonBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val env = LocalNeon.current
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(env.palette.bgTop, env.palette.bgBottom, env.palette.bgTop)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val a = Offset(size.width * 0.85f, size.height * 0.08f)
            val b = Offset(size.width * 0.10f, size.height * 0.95f)
            drawCircle(
                Brush.radialGradient(listOf(env.palette.primary.copy(alpha = 0.22f), Color.Transparent), a, size.width * 0.7f),
                radius = size.width * 0.7f, center = a
            )
            drawCircle(
                Brush.radialGradient(listOf(env.palette.secondary.copy(alpha = 0.14f), Color.Transparent), b, size.width * 0.8f),
                radius = size.width * 0.8f, center = b
            )
        }
        if (!env.lowPower) ParticleField(Modifier.fillMaxSize(), count = 34, animate = env.animate)
        content()
    }
}

val AvatarIcons: List<ImageVector> = listOf(
    Icons.Rounded.SportsEsports, Icons.Rounded.FlashOn, Icons.Rounded.Star, Icons.Rounded.Security,
    Icons.Rounded.Memory, Icons.Rounded.Speed, Icons.Rounded.EmojiEvents, Icons.Rounded.Language
)

/** Avatar gaming (ikon + cincin neon). ringProgress = kemajuan XP menuju level berikutnya. */
@Composable
fun GamerAvatar(index: Int, size: Dp, modifier: Modifier = Modifier, ringProgress: Float? = null) {
    val p = LocalNeon.current.palette
    val icon = AvatarIcons[Math.floorMod(index, AvatarIcons.size)]
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.08f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val tl = Offset(stroke / 2, stroke / 2)
            drawCircle(
                Brush.radialGradient(listOf(p.primary.copy(alpha = 0.35f), Color(0xFF0A0A14))),
                radius = this.size.minDimension / 2f - stroke
            )
            drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, tl, arcSize, style = Stroke(stroke))
            drawArc(
                Brush.sweepGradient(listOf(p.secondary, p.primary, p.secondary)),
                -90f, 360f * (ringProgress ?: 1f), false, tl, arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Icon(icon, null, Modifier.size(size * 0.46f), tint = Color.White)
    }
}

/** Pemuatan bergaya hologram: garis pindai, pita cahaya bergerak, teks berkedip. */
@Composable
fun HologramLoader(label: String, modifier: Modifier = Modifier) {
    val env = LocalNeon.current
    val scan by rememberLoop(env.animate, 0f, 1f, 1600)
    val flicker by rememberLoop(env.animate, 0.7f, 1f, 260, reverse = true)
    val c = env.palette.secondary
    Box(modifier.clip(RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val gap = 4.dp.toPx()
            var y = 0f
            while (y < size.height) {
                drawLine(c.copy(alpha = 0.07f), Offset(0f, y), Offset(size.width, y), 1f)
                y += gap
            }
            val bandY = size.height * scan
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, c.copy(alpha = 0.28f), Color.Transparent),
                    startY = bandY - 40.dp.toPx(),
                    endY = bandY + 40.dp.toPx()
                )
            )
        }
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            NeonLogo(Modifier.size(72.dp), spin = true)
            Spacer(Modifier.height(12.dp))
            Text(
                label,
                color = c.copy(alpha = flicker),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 3.sp, shadow = Shadow(c, Offset.Zero, 14f))
            )
        }
    }
}

data class UiFps(val fps: Float?, val jankPercent: Float?)

/**
 * FPS UI NYATA milik aplikasi ini (selisih waktu antar-frame dari Choreographer via withFrameNanos).
 * Ini BUKAN FPS game lain — Android tidak mengizinkan aplikasi biasa mengukurnya.
 */
@Composable
fun rememberUiFps(enabled: Boolean, refreshHz: Float?, maxMs: Long = Long.MAX_VALUE): State<UiFps> {
    val state = remember { mutableStateOf(UiFps(null, null)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val hz by rememberUpdatedState(refreshHz ?: 60f)
    LaunchedEffect(enabled, lifecycle) {
        if (!enabled) {
            state.value = UiFps(null, null)
            return@LaunchedEffect
        }
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var windowStart = 0L
            var last = 0L
            var frames = 0
            var jank = 0
            var begin = 0L
            var done = false
            while (!done) {
                withFrameNanos { now ->
                    val expected = 1_000_000_000.0 / hz
                    if (begin == 0L) begin = now
                    if ((now - begin) / 1_000_000L >= maxMs) done = true
                    if (windowStart == 0L) windowStart = now
                    if (last != 0L) {
                        frames++
                        if (now - last > expected * 1.5) jank++
                    }
                    last = now
                    val elapsed = now - windowStart
                    if (elapsed >= 1_000_000_000L && frames > 0) {
                        state.value = UiFps(frames * 1_000_000_000f / elapsed, jank * 100f / frames)
                        windowStart = now
                        frames = 0
                        jank = 0
                    }
                }
            }
        }
    }
    return state
}
