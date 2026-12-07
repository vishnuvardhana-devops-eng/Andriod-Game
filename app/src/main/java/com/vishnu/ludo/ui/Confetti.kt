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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.random.Random

private class Piece(val x: Float, val speed: Float, val offset: Float, val sway: Float, val tone: Int, val size: Float, val spin: Float)

@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val lowGraphics = LocalLowGraphics.current
    val pieces = remember {
        val r = Random(11)
        List(if (lowGraphics) 36 else 90) { Piece(r.nextFloat(), 0.6f + r.nextFloat(), r.nextFloat(), r.nextFloat() * 6f, r.nextInt(5), 6f + r.nextFloat() * 8f, r.nextFloat() * 720f) }
    }
    val t by rememberInfiniteTransition(label = "confetti")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart), label = "t")
    val colors = listOf(Palette.red.base, Palette.green.base, Palette.yellow.base, Palette.blue.base, Palette.gold)
    Canvas(modifier) {
        pieces.forEach { p ->
            val y = ((t * p.speed + p.offset) % 1f) * (size.height + 40f) - 20f
            val x = p.x * size.width + sin((t * p.sway + p.offset) * 6.28f) * 24f
            rotate(p.spin * t, pivot = Offset(x, y)) {
                drawRect(colors[p.tone], topLeft = Offset(x, y), size = Size(p.size, p.size * 0.55f))
            }
        }
    }
}
