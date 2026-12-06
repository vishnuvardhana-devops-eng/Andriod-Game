package com.vishnu.ludo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale

/**
 * Draws a glossy map-pin style pawn. [base] is where the tip touches the board; [u] is one cell in px.
 * [lift] raises the pawn (for hops/bounces) while the shadow stays on the board.
 */
fun DrawScope.drawPawn(base: Offset, u: Float, tone: Tone, scale: Float = 1f, lift: Float = 0f, shape: PawnShape = PawnShape.PIN) {
    when (shape) {
        PawnShape.PIN, PawnShape.CROWN -> drawPinPawn(base, u, tone, scale, lift, crown = shape == PawnShape.CROWN)
        PawnShape.DISC -> drawDiscPawn(base, u, tone, scale, lift)
        PawnShape.GEM, PawnShape.STAR, PawnShape.HEART -> drawFigurePawn(base, u, tone, scale, lift, shape)
    }
}

private fun DrawScope.pawnShadow(base: Offset, s: Float, u: Float, lift: Float) {
    val shadowW = 0.50f * s * (1f - (lift / u).coerceIn(0f, 0.5f))
    drawOval(
        color = Color.Black.copy(alpha = 0.32f),
        topLeft = Offset(base.x - shadowW / 2, base.y - 0.07f * s),
        size = Size(shadowW, 0.16f * s),
    )
}

/** Small round stand the figure pawns sit on. */
private fun DrawScope.pedestal(tip: Offset, s: Float, tone: Tone) {
    val discW = 0.56f * s
    val discH = 0.2f * s
    drawOval(tone.dark, topLeft = Offset(tip.x - discW / 2, tip.y - discH / 2 + 0.04f * s), size = Size(discW, discH))
    drawOval(
        Brush.linearGradient(listOf(tone.light, tone.base), start = Offset(tip.x - discW / 2, tip.y), end = Offset(tip.x + discW / 2, tip.y)),
        topLeft = Offset(tip.x - discW / 2, tip.y - discH / 2),
        size = Size(discW, discH),
    )
    drawOval(Color.White.copy(alpha = 0.6f), topLeft = Offset(tip.x - discW / 2, tip.y - discH / 2), size = Size(discW, discH), style = Stroke(0.025f * s))
}

/** A thick coin token, like the flat pieces of a wooden Ludo set. */
private fun DrawScope.drawDiscPawn(base: Offset, u: Float, tone: Tone, scale: Float, lift: Float) {
    val s = u * scale
    pawnShadow(base, s, u, lift)
    val w = 0.7f * s
    val h = 0.32f * s
    val thick = 0.16f * s
    val top = Offset(base.x, base.y - lift - thick - 0.02f * s)
    // Side.
    drawRect(tone.dark, topLeft = Offset(top.x - w / 2, top.y), size = Size(w, thick))
    drawOval(tone.dark, topLeft = Offset(top.x - w / 2, top.y + thick - h / 2), size = Size(w, h))
    // Ridges on the side.
    for (k in 0 until 7) {
        val x = top.x - w / 2 + w * (k + 0.5f) / 7f
        drawLine(Color.Black.copy(alpha = 0.18f), Offset(x, top.y + h * 0.3f), Offset(x, top.y + thick + h * 0.25f), strokeWidth = 0.02f * s)
    }
    // Top face.
    drawOval(Color.White, topLeft = Offset(top.x - w / 2, top.y - h / 2), size = Size(w, h))
    drawOval(
        Brush.radialGradient(listOf(tone.light, tone.base, tone.dark), center = top - Offset(w * 0.15f, h * 0.2f), radius = w * 0.6f),
        topLeft = Offset(top.x - w * 0.44f, top.y - h * 0.44f), size = Size(w * 0.88f, h * 0.88f),
    )
    drawOval(Color.White.copy(alpha = 0.7f), topLeft = Offset(top.x - w * 0.3f, top.y - h * 0.3f), size = Size(w * 0.6f, h * 0.6f), style = Stroke(0.03f * s))
    // Embossed star, squashed to the coin's perspective.
    scale(1f, h / w, pivot = top) { drawPath(starPath(top, w * 0.18f), Color.White.copy(alpha = 0.85f)) }
    drawOval(Color.White.copy(alpha = 0.5f), topLeft = Offset(top.x - w * 0.36f, top.y - h * 0.4f), size = Size(w * 0.3f, h * 0.22f))
}

/** Gem, star or heart figure on a stand. */
private fun DrawScope.drawFigurePawn(base: Offset, u: Float, tone: Tone, scale: Float, lift: Float, shape: PawnShape) {
    val s = u * scale
    pawnShadow(base, s, u, lift)
    val tip = Offset(base.x, base.y - lift)
    pedestal(tip, s, tone)
    // Short neck.
    drawRect(Brush.horizontalGradient(listOf(tone.light, tone.dark), startX = tip.x - 0.06f * s, endX = tip.x + 0.06f * s), topLeft = Offset(tip.x - 0.06f * s, tip.y - 0.26f * s), size = Size(0.12f * s, 0.26f * s))
    val c = Offset(tip.x, tip.y - 0.55f * s)
    val r = 0.34f * s
    when (shape) {
        PawnShape.GEM -> {
            // Brilliant cut: crown facets on top, pavilion below.
            val l = Offset(c.x - r, c.y - r * 0.15f); val rr = Offset(c.x + r, c.y - r * 0.15f)
            val tl = Offset(c.x - r * 0.55f, c.y - r * 0.6f); val tr = Offset(c.x + r * 0.55f, c.y - r * 0.6f)
            val bottom = Offset(c.x, c.y + r * 0.95f)
            val outline = Path().apply { moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(rr.x, rr.y); lineTo(bottom.x, bottom.y); lineTo(l.x, l.y); close() }
            drawPath(outline, Color.White, style = Stroke(0.1f * s, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            drawPath(outline, Brush.linearGradient(listOf(tone.light, tone.base, tone.dark), start = tl, end = bottom))
            val table = Path().apply { moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(rr.x, rr.y); lineTo(l.x, l.y); close() }
            drawPath(table, Color.White.copy(alpha = 0.35f))
            val facet = Path().apply { moveTo(l.x, l.y); lineTo(c.x - r * 0.3f, c.y - r * 0.15f); lineTo(bottom.x, bottom.y); close() }
            drawPath(facet, Color.White.copy(alpha = 0.25f))
            val facet2 = Path().apply { moveTo(rr.x, rr.y); lineTo(c.x + r * 0.3f, c.y - r * 0.15f); lineTo(bottom.x, bottom.y); close() }
            drawPath(facet2, Color.Black.copy(alpha = 0.18f))
            drawLine(Color.White.copy(alpha = 0.6f), l, rr, strokeWidth = 0.02f * s)
            drawPath(starPath(Offset(c.x - r * 0.3f, c.y - r * 0.38f), r * 0.16f, r * 0.05f), Color.White)
        }
        PawnShape.STAR -> {
            val p = starPath(c, r * 1.12f, r * 0.5f)
            drawPath(p, Color.White, style = Stroke(0.1f * s, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            drawPath(p, Brush.radialGradient(listOf(tone.light, tone.base, tone.dark), center = c - Offset(r * 0.3f, r * 0.4f), radius = r * 1.6f))
            drawPath(starPath(c, r * 0.5f, r * 0.24f), Color.White.copy(alpha = 0.55f))
        }
        else -> {
            val p = heartPath(c, r * 0.95f)
            drawPath(p, Color.White, style = Stroke(0.1f * s, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            drawPath(p, Brush.radialGradient(listOf(tone.light, tone.base, tone.dark), center = c - Offset(r * 0.3f, r * 0.4f), radius = r * 1.6f))
        }
    }
    drawOval(Color.White.copy(alpha = 0.55f), topLeft = Offset(c.x - r * 0.62f, c.y - r * 0.72f), size = Size(r * 0.45f, r * 0.26f))
}

private fun DrawScope.drawPinPawn(base: Offset, u: Float, tone: Tone, scale: Float, lift: Float, crown: Boolean) {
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
    if (crown) {
        // A small gold crown resting on the head.
        val w = r * 1.5f
        val bottom = head.y - r * 0.75f
        val top = bottom - r * 0.75f
        val crownPath = Path().apply {
            moveTo(head.x - w / 2, bottom)
            lineTo(head.x - w / 2, top + r * 0.25f)
            lineTo(head.x - w / 4, top + r * 0.45f)
            lineTo(head.x, top)
            lineTo(head.x + w / 4, top + r * 0.45f)
            lineTo(head.x + w / 2, top + r * 0.25f)
            lineTo(head.x + w / 2, bottom)
            close()
        }
        drawPath(crownPath, Color(0xFF8A5A00), style = Stroke(0.05f * s, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawPath(crownPath, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark), startY = top, endY = bottom))
        drawCircle(Palette.red.base, radius = r * 0.1f, center = Offset(head.x, bottom - r * 0.2f))
        drawCircle(Color.White, radius = r * 0.07f, center = Offset(head.x, top))
    }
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
