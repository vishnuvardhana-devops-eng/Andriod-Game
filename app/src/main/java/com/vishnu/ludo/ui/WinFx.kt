package com.vishnu.ludo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** A shining 3D cup: gold for the winner, silver for the others. */
@Composable
fun Trophy(modifier: Modifier, silver: Boolean = false) {
    val shine by rememberInfiniteTransition(label = "trophy").animateFloat(
        -0.6f, 1.6f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "s",
    )
    val light = if (silver) Color(0xFFFFFFFF) else Color(0xFFFFF4B8)
    val mid = if (silver) Color(0xFFC9D1DE) else Palette.gold
    val dark = if (silver) Color(0xFF6E7787) else Color(0xFFA86A00)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val metal = Brush.linearGradient(listOf(dark, mid, light, mid, dark), start = Offset(w * 0.2f, 0f), end = Offset(w * 0.8f, 0f))
        // Handles.
        for (dir in listOf(-1f, 1f)) {
            val cx = w / 2 + dir * w * 0.31f
            drawArc(dark, if (dir < 0) 90f else -90f, 180f, false, topLeft = Offset(cx - w * 0.13f, h * 0.12f), size = Size(w * 0.26f, h * 0.3f), style = Stroke(w * 0.06f))
            drawArc(mid, if (dir < 0) 90f else -90f, 180f, false, topLeft = Offset(cx - w * 0.13f, h * 0.11f), size = Size(w * 0.26f, h * 0.3f), style = Stroke(w * 0.04f))
        }
        // Cup.
        val cup = Path().apply {
            moveTo(w * 0.2f, h * 0.08f)
            lineTo(w * 0.8f, h * 0.08f)
            cubicTo(w * 0.8f, h * 0.42f, w * 0.66f, h * 0.55f, w * 0.56f, h * 0.58f)
            lineTo(w * 0.44f, h * 0.58f)
            cubicTo(w * 0.34f, h * 0.55f, w * 0.2f, h * 0.42f, w * 0.2f, h * 0.08f)
            close()
        }
        drawPath(cup, metal)
        drawOval(Brush.verticalGradient(listOf(dark, mid)), topLeft = Offset(w * 0.2f, h * 0.04f), size = Size(w * 0.6f, h * 0.08f))
        // Stem and base.
        drawRect(metal, topLeft = Offset(w * 0.45f, h * 0.58f), size = Size(w * 0.1f, h * 0.14f))
        drawRoundRect(metal, topLeft = Offset(w * 0.3f, h * 0.72f), size = Size(w * 0.4f, h * 0.07f), cornerRadius = CornerRadius(w * 0.02f))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF5A2E8C), Color(0xFF2A1060))), topLeft = Offset(w * 0.24f, h * 0.79f), size = Size(w * 0.52f, h * 0.15f), cornerRadius = CornerRadius(w * 0.03f))
        drawRoundRect(mid, topLeft = Offset(w * 0.36f, h * 0.83f), size = Size(w * 0.28f, h * 0.06f), cornerRadius = CornerRadius(w * 0.01f))
        // Star on the cup.
        drawPath(starPath(Offset(w / 2, h * 0.27f), w * 0.09f), Color.White.copy(alpha = 0.9f))
        // Moving glint.
        val gx = shine * w
        drawLine(Color.White.copy(alpha = 0.55f), Offset(gx - w * 0.08f, h * 0.5f), Offset(gx + w * 0.08f, h * 0.1f), strokeWidth = w * 0.05f)
    }
}

/** Fireworks behind the win screen: rockets bursting into coloured sparks, on a loop. */
@Composable
fun Fireworks(modifier: Modifier) {
    if (LocalLowGraphics.current) return
    val t by rememberInfiniteTransition(label = "fw").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart), label = "t",
    )
    val shells = remember {
        val r = Random(42)
        List(6) { floatArrayOf(0.12f + r.nextFloat() * 0.76f, 0.1f + r.nextFloat() * 0.35f, it / 6f, r.nextInt(5).toFloat()) }
    }
    val colors = listOf(Palette.red.light, Palette.green.light, Palette.yellow.light, Palette.blue.light, Palette.gold)
    Canvas(modifier) {
        for (shell in shells) {
            val (x, y, offset, ci) = shell.toList()
            val local = ((t - offset) % 1f + 1f) % 1f
            val color = colors[ci.toInt()]
            val c = Offset(x * size.width, y * size.height)
            if (local < 0.25f) {
                // The rocket climbing.
                val k = local / 0.25f
                val p = Offset(c.x, size.height - (size.height - c.y) * k)
                drawCircle(Color.White.copy(alpha = 0.9f), radius = 4f, center = p)
                drawLine(color.copy(alpha = 0.4f), p, p + Offset(0f, 40f), strokeWidth = 3f)
            } else if (local < 0.85f) {
                val k = (local - 0.25f) / 0.6f
                val r = size.minDimension * 0.18f * (1 - (1 - k) * (1 - k))
                val alpha = (1f - k).coerceIn(0f, 1f)
                for (i in 0 until 16) {
                    val a = i * 2 * PI / 16
                    val p = c + Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat() + k * k * 30f)
                    drawCircle(color.copy(alpha = alpha), radius = 5f * (1 - k * 0.5f), center = p)
                    drawCircle(Color.White.copy(alpha = alpha * 0.7f), radius = 2f, center = p)
                }
            }
        }
    }
}
