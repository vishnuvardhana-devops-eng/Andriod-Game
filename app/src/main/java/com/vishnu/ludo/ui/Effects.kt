package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Drifter(val x: Float, val y: Float, val s: Float, val rot: Float, val speed: Float, val isDice: Boolean)

/** Deep purple backdrop with a soft spotlight, sun rays and drifting dice / pawn silhouettes. */
@Composable
fun AnimatedBackground(modifier: Modifier = Modifier) {
    val low = LocalLowGraphics.current
    val theme = LocalBoardTheme.current
    val shapes = remember {
        val r = Random(3)
        List(if (low) 0 else 16) { Drifter(r.nextFloat(), r.nextFloat(), 18f + r.nextFloat() * 30f, r.nextFloat() * 360f, 0.4f + r.nextFloat(), r.nextBoolean()) }
    }
    // The clock is only read while drawing, so it redraws without recomposing; in low mode there is no clock at all.
    val clock = if (low) null else rememberInfiniteTransition(label = "bg").animateFloat(
        0f, 1f, infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart), label = "t",
    )
    androidx.compose.foundation.layout.Spacer(
        modifier.drawWithCache {
            // Everything that only depends on the size is built once.
            val bg = Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom))
            val c = Offset(size.width / 2, size.height * 0.45f)
            val rays = androidx.compose.ui.graphics.Path().apply {
                val n = 16
                val len = size.height
                for (i in 0 until n) {
                    val a0 = 2 * PI * i / n
                    val a1 = a0 + PI / n
                    moveTo(c.x, c.y)
                    lineTo(c.x + (cos(a0) * len).toFloat(), c.y + (sin(a0) * len).toFloat())
                    lineTo(c.x + (cos(a1) * len).toFloat(), c.y + (sin(a1) * len).toFloat())
                    close()
                }
            }
            val glow = Brush.radialGradient(listOf(theme.glow.copy(alpha = 0.33f), Color.Transparent), center = c, radius = size.width * 0.9f)
            val rayColor = Color.White.copy(alpha = 0.025f)
            val diceColor = Color.White.copy(alpha = 0.06f)
            val dotColor = Color.White.copy(alpha = 0.05f)
            onDrawBehind {
                val t = clock?.value ?: 0f
                drawRect(bg)
                rotate(t * 360f, pivot = c) { drawPath(rays, rayColor) }
                drawCircle(glow, radius = size.width * 0.9f, center = c)
                shapes.forEach { (x, y, s, rot, speed, isDice) ->
                    val py = ((y - t * speed) % 1f + 1f) % 1f * (size.height + 2 * s) - s
                    val px = x * size.width + sin((t * speed + y) * 2 * PI).toFloat() * 20f
                    rotate(rot + t * 360f * speed, pivot = Offset(px, py)) {
                        if (isDice) drawRoundRect(diceColor, topLeft = Offset(px - s / 2, py - s / 2), size = Size(s, s), cornerRadius = CornerRadius(s * 0.22f))
                        else drawCircle(dotColor, radius = s * 0.45f, center = Offset(px, py))
                    }
                }
            }
        },
    )
}

/** Particle burst + shock ring for captures, pawns coming home and pawns opening. */
@Composable
fun BurstLayer(effects: List<BoardEffect>, frameCells: Float, gridCells: Int, modifier: Modifier = Modifier) {
    Box(modifier) {
        effects.forEach { e ->
            key(e.id) { Burst(e, frameCells, gridCells) }
        }
    }
}

@Composable
private fun Burst(e: BoardEffect, frameCells: Float, gridCells: Int) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(if (e.kind == EffectKind.OPEN) 500 else 900, easing = FastOutSlowInEasing)) }
    val parts = remember {
        val rnd = Random(e.id)
        List(18) { floatArrayOf(rnd.nextFloat() * 2 * PI.toFloat(), 0.6f + rnd.nextFloat() * 0.8f, rnd.nextFloat()) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val v = p.value
        if (v < 1f) {
            val u = size.width / (gridCells + frameCells * 2)
            val c = Offset((frameCells + e.x) * u, (frameCells + e.y) * u)
            val tone = Palette.of(e.color)
            val power = when (e.kind) {
                EffectKind.CAPTURE -> 2.2f
                EffectKind.HOME -> 2.6f
                EffectKind.OPEN -> 1.2f
            }
            drawCircle(
                color = Color.White.copy(alpha = (1 - v) * 0.9f),
                radius = u * (0.3f + v * power),
                center = c,
                style = Stroke(width = u * 0.18f * (1 - v)),
            )
            if (e.kind == EffectKind.CAPTURE && v < 0.55f) {
                // Two blades slash across each other, then flash out.
                val k = (v / 0.55f)
                val swing = (1 - k) * 50f
                val len = u * 1.3f
                val alpha = (1f - k).coerceIn(0f, 1f)
                for (dir in listOf(-1f, 1f)) {
                    rotate(dir * (45f + swing), pivot = c) {
                        drawLine(Color.White.copy(alpha = alpha), c - Offset(0f, len), c + Offset(0f, len * 0.5f), strokeWidth = u * 0.16f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(Palette.gold.copy(alpha = alpha), c + Offset(-u * 0.3f, len * 0.45f), c + Offset(u * 0.3f, len * 0.45f), strokeWidth = u * 0.14f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = alpha), Color.Transparent), center = c, radius = u * 1.2f), radius = u * 1.2f, center = c)
            }
            if (e.kind != EffectKind.OPEN) {
                for (part in parts) {
                    val a = part[0]
                    val d = u * power * part[1] * v
                    val col = if (part[2] > 0.5f) Palette.gold else tone.light
                    val pos = c + Offset(cos(a) * d, sin(a) * d + v * v * u * 0.8f)
                    if (e.kind == EffectKind.HOME) {
                        drawPath(starPath(pos, u * 0.22f * (1 - v)), col.copy(alpha = 1 - v))
                    } else {
                        drawCircle(col.copy(alpha = 1 - v), radius = u * 0.14f * (1 - v * 0.6f), center = pos)
                    }
                }
            }
        }
    }
}

/** "SIX!" / "CAPTURED!" style pop-up that zooms in, holds, then fades. */
@Composable
fun BannerPop(banner: Banner?, modifier: Modifier = Modifier) {
    if (banner != null) {
        key(banner.id) { BannerText(banner, modifier) }
    }
}

@Composable
private fun BannerText(banner: Banner, modifier: Modifier) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        a.animateTo(1f, tween(1100, easing = LinearEasing))
    }
    val v = a.value
    val scale = when {
        v < 0.15f -> v / 0.15f * 1.35f
        v < 0.27f -> 1.35f - (v - 0.15f) / 0.12f * 0.35f
        else -> 1f
    }
    val alpha = if (v < 0.75f) 1f else ((1f - v) / 0.25f).coerceAtLeast(0f)
    val tone = Palette.of(banner.color)
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(
            banner.text,
            modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha; rotationZ = -6f },
            style = TextStyle(
                brush = Brush.verticalGradient(listOf(Color.White, Palette.gold)),
                fontSize = 54.sp,
                fontWeight = FontWeight.Black,
                shadow = Shadow(tone.dark, Offset(0f, 10f), 6f),
            ),
        )
    }
}

/** A glossy light sweep that runs across a button every couple of seconds. */
fun Modifier.shine(): Modifier = composed {
    val t by rememberInfiniteTransition(label = "shine").animateFloat(
        -0.5f, 2.5f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "x",
    )
    drawWithContent {
        drawContent()
        val x = t * size.width
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                start = Offset(x - size.height, 0f),
                end = Offset(x, size.height),
            ),
        )
    }
}

/** Full-screen dim with a spinner and a message, blocking taps while something finishes. */
@Composable
fun BusyOverlay(message: String) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
            ) {},
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.CircularProgressIndicator(color = Palette.gold)
            androidx.compose.foundation.layout.Spacer(Modifier.height(14.dp))
            Text(message, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
