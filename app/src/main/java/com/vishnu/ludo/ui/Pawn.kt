package com.vishnu.ludo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Draws a glossy map-pin style pawn. [base] is where the tip touches the board; [u] is one cell in px.
 * [lift] raises the pawn (for hops/bounces) while the shadow stays on the board.
 */
fun DrawScope.drawPawn(base: Offset, u: Float, tone: Tone, scale: Float = 1f, lift: Float = 0f) {
    val s = u * scale
    val r = 0.30f * s
    val tip = Offset(base.x, base.y - lift)
    val head = Offset(base.x, tip.y - 0.58f * s)

    // Soft shadow on the board, smaller when lifted.
    val shadowW = 0.50f * s * (1f - (lift / u).coerceIn(0f, 0.5f))
    drawOval(
        color = Color.Black.copy(alpha = 0.32f),
        topLeft = Offset(base.x - shadowW / 2, base.y - 0.07f * s),
        size = Size(shadowW, 0.16f * s),
    )

    // Pedestal disc the pin stands on, like a real board-game piece.
    val discW = 0.56f * s
    val discH = 0.2f * s
    drawOval(tone.dark, topLeft = Offset(tip.x - discW / 2, tip.y - discH / 2 + 0.04f * s), size = Size(discW, discH))
    drawOval(
        Brush.linearGradient(listOf(tone.light, tone.base), start = Offset(tip.x - discW / 2, tip.y), end = Offset(tip.x + discW / 2, tip.y)),
        topLeft = Offset(tip.x - discW / 2, tip.y - discH / 2),
        size = Size(discW, discH),
    )
    drawOval(Color.White.copy(alpha = 0.6f), topLeft = Offset(tip.x - discW / 2, tip.y - discH / 2), size = Size(discW, discH), style = Stroke(0.025f * s))

    val body = Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(tip.x - r * 0.35f, tip.y - (tip.y - head.y) * 0.45f, head.x - r, head.y + r * 0.75f, head.x - r, head.y)
        arcTo(Rect(head, r), 180f, 180f, false)
        cubicTo(head.x + r, head.y + r * 0.75f, tip.x + r * 0.35f, tip.y - (tip.y - head.y) * 0.45f, tip.x, tip.y)
        close()
    }

    // White rim, then the coloured glossy body.
    drawPath(body, Color.White, style = Stroke(width = 0.11f * s))
    drawPath(body, tone.dark, style = Stroke(width = 0.035f * s))
    drawPath(
        body,
        Brush.radialGradient(
            colors = listOf(tone.light, tone.base, tone.dark),
            center = Offset(head.x - r * 0.35f, head.y - r * 0.35f),
            radius = r * 2.4f,
        ),
    )

    // White face disc with a coloured centre, like a classic Ludo pawn.
    drawCircle(Color.White, radius = r * 0.62f, center = head)
    drawCircle(
        Brush.radialGradient(listOf(tone.light, tone.base), center = head - Offset(r * 0.12f, r * 0.12f), radius = r * 0.45f),
        radius = r * 0.36f,
        center = head,
    )

    // Specular highlight.
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(head.x - r * 0.78f, head.y - r * 0.85f),
        size = Size(r * 0.55f, r * 0.32f),
    )
}

/** Five-pointed star path centred on [c]. */
fun starPath(c: Offset, outer: Float, inner: Float = outer * 0.45f): Path = Path().apply {
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) outer else inner
        val a = Math.toRadians(-90.0 + i * 36.0)
        val p = Offset(c.x + rad * kotlin.math.cos(a).toFloat(), c.y + rad * kotlin.math.sin(a).toFloat())
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}
