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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer

private val PIPS = mapOf(
    1 to listOf(1 to 1),
    2 to listOf(0 to 0, 2 to 2),
    3 to listOf(0 to 0, 1 to 1, 2 to 2),
    4 to listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2),
    5 to listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2),
    6 to listOf(0 to 0, 0 to 1, 0 to 2, 2 to 0, 2 to 1, 2 to 2),
)

/** A 3D-looking dice. While [rolling] it tumbles; [face] is the number shown. */
@Composable
fun Dice(face: Int, rolling: Boolean, modifier: Modifier = Modifier, dimmed: Boolean = false) {
    val spin = rememberInfiniteTransition(label = "spin")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(320, easing = LinearEasing), RepeatMode.Restart), label = "angle")
    val bob by spin.animateFloat(0.88f, 1.08f, infiniteRepeatable(tween(160), RepeatMode.Reverse), label = "bob")

    Canvas(
        modifier.graphicsLayer {
            rotationZ = if (rolling) angle else 0f
            scaleX = if (rolling) bob else 1f
            scaleY = if (rolling) bob else 1f
            alpha = if (dimmed) 0.35f else 1f
        }
    ) {
        val w = size.minDimension
        val corner = CornerRadius(w * 0.2f)
        // Depth: darker slab offset below the face.
        drawRoundRect(Color(0xFFB8B3CC), topLeft = Offset(0f, w * 0.07f), size = Size(w, w * 0.93f), cornerRadius = corner)
        drawRoundRect(
            Brush.linearGradient(listOf(Color.White, Color(0xFFEDEAF7)), start = Offset.Zero, end = Offset(w, w)),
            size = Size(w, w * 0.93f),
            cornerRadius = corner,
        )
        drawRoundRect(Color(0x22000000), size = Size(w, w * 0.93f), cornerRadius = corner, style = Stroke(w * 0.025f))

        val pad = w * 0.24f
        val step = (w - pad * 2) / 2
        val pipR = w * 0.085f
        val pipColor = if (face == 1) Palette.red.base else Palette.ink
        PIPS[face.coerceIn(1, 6)]!!.forEach { (cx, cy) ->
            val c = Offset(pad + cx * step, (pad + cy * step) * 0.93f + w * 0.01f)
            drawCircle(
                Brush.radialGradient(listOf(pipColor.copy(alpha = 0.75f), pipColor), center = c - Offset(pipR * 0.3f, pipR * 0.3f), radius = pipR * 1.3f),
                radius = if (face == 1) pipR * 1.5f else pipR,
                center = c,
            )
        }
    }
}
