package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * The game dice, in the style of the big Ludo games: a chunky, almost face-on cube with deep glossy pips.
 * When [rolling] it hops, tumbles and spins with motion trails while the faces flicker; when it stops it lands
 * on [face] with a squash-and-bounce and a shock ring. Colours and patterns come from the equipped [DiceSkin].
 */
@Composable
fun LudoDice(
    face: Int,
    rolling: Boolean,
    modifier: Modifier = Modifier,
    skin: DiceSkin = LocalDiceSkin.current,
    dimmed: Boolean = false,
) {
    val spin = remember { Animatable(0f) }
    val tumble = remember { Animatable(0f) }
    val squash = remember { Animatable(1f) }
    val ring = remember { Animatable(1f) }
    var wasRolling by remember { mutableStateOf(false) }

    LaunchedEffect(rolling) {
        if (rolling) {
            wasRolling = true
            coroutineScope {
                launch { while (isActive) spin.animateTo(spin.value + 360f, tween(320, easing = LinearEasing)) }
                launch { while (isActive) tumble.animateTo(tumble.value + 1f, tween(260, easing = LinearEasing)) }
            }
        } else if (wasRolling) {
            wasRolling = false
            // Settle forwards onto the nearest square angle, then thud.
            val target = 90f * ceil(spin.value / 90f) + 90f
            coroutineScope {
                launch { spin.animateTo(target, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)) }
                launch { tumble.animateTo(ceil(tumble.value), tween(160)) }
                launch {
                    squash.snapTo(0.72f)
                    squash.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    ring.snapTo(0f)
                    ring.animateTo(1f, tween(480))
                }
            }
        }
    }

    Canvas(modifier) {
        val d = size.minDimension * 0.74f
        val c = Offset(size.width / 2, size.height / 2)
        val phase = tumble.value % 1f
        val hop = if (rolling) abs(sin(phase * PI)).toFloat() else 0f
        val alpha = if (dimmed) 0.35f else 1f

        // Landing shock ring.
        if (ring.value < 1f) {
            drawCircle(
                Color.White.copy(alpha = 0.55f * (1 - ring.value)),
                radius = d * (0.55f + 0.45f * ring.value),
                center = c,
                style = Stroke(d * 0.06f * (1 - ring.value)),
            )
        }
        // Shadow on the table: smaller while the dice is up in the air.
        val sh = 1f - hop * 0.35f
        drawOval(
            Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.4f * alpha), Color.Transparent), center = Offset(c.x, c.y + d * 0.55f), radius = d * 0.6f * sh),
            topLeft = Offset(c.x - d * 0.6f * sh, c.y + d * 0.42f),
            size = Size(d * 1.2f * sh, d * 0.26f),
        )

        val lift = -hop * d * 0.22f
        // Tumbling: squeeze one axis as if the cube were turning over.
        val turn = if (rolling) cos(phase * 2 * PI).toFloat() else 1f
        val sx = if (rolling) 0.82f + 0.18f * abs(turn) else squash.value.let { 2f - it }.coerceAtMost(1.2f)
        val sy = if (rolling) 1.08f - 0.1f * abs(turn) else squash.value
        val grow = if (rolling) 1.12f else 1f

        // Motion trails.
        if (rolling) {
            for ((k, a) in listOf(28f to 0.16f, 56f to 0.07f)) {
                translate(0f, lift) {
                    rotate(spin.value - k, pivot = c) {
                        scale(grow * sx, grow * sy, pivot = c) { drawDiceBody(c, d, face, skin, alpha * a, flat = true) }
                    }
                }
            }
        }
        translate(0f, lift + (1 - sy) * d * 0.5f) {
            rotate(spin.value, pivot = c) {
                scale(grow * sx, grow * sy, pivot = c) { drawDiceBody(c, d, face, skin, alpha, flat = false) }
            }
        }
    }
}

/** Draws one dice of side [d] centred on [c]. [flat] skips the details (used for motion trails). */
fun DrawScope.drawDiceBody(c: Offset, d: Float, face: Int, skin: DiceSkin, alpha: Float = 1f, flat: Boolean = false) {
    val tl = Offset(c.x - d / 2, c.y - d / 2)
    val r = CornerRadius(d * 0.22f)
    val depth = d * 0.09f
    // Thick lower side, so it reads as a chunky cube.
    drawRoundRect(lerp(skin.edge, Color.Black, 0.25f).copy(alpha = alpha), topLeft = tl + Offset(0f, depth), size = Size(d, d), cornerRadius = r)
    drawRoundRect(
        Brush.verticalGradient(listOf(skin.faceDark, lerp(skin.faceDark, skin.edge, 0.5f)), startY = tl.y + d * 0.5f, endY = tl.y + d + depth),
        topLeft = tl + Offset(0f, depth * 0.55f), size = Size(d, d), cornerRadius = r, alpha = alpha,
    )
    // Top face.
    drawRoundRect(
        Brush.linearGradient(listOf(skin.faceLight, lerp(skin.faceLight, skin.faceDark, 0.55f)), start = tl, end = tl + Offset(d * 0.4f, d)),
        topLeft = tl, size = Size(d, d), cornerRadius = r, alpha = alpha,
    )
    if (flat) return

    val inset = d * 0.06f
    val innerTl = tl + Offset(inset, inset)
    val innerSize = Size(d - 2 * inset, d - 2 * inset)
    val inner = Path().apply { addRoundRect(RoundRect(innerTl.x, innerTl.y, innerTl.x + innerSize.width, innerTl.y + innerSize.height, CornerRadius(d * 0.17f))) }
    // Soft bevel: a lighter inner panel.
    drawPath(inner, Brush.verticalGradient(listOf(lerp(skin.faceLight, Color.White, 0.25f), skin.faceLight, lerp(skin.faceLight, skin.faceDark, 0.35f)), startY = innerTl.y, endY = innerTl.y + innerSize.height), alpha = alpha)
    clipPath(inner) {
        drawMaterial(skin, innerTl, innerSize.width, alpha)
        drawPattern(skin, innerTl, innerSize.width, alpha)
    }
    drawPath(inner, skin.edge.copy(alpha = 0.35f * alpha), style = Stroke(d * 0.015f))
    // Gloss.
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = (if (skin.glow) 0.22f else 0.45f) * alpha), Color.White.copy(alpha = 0f)), startY = tl.y, endY = tl.y + d * 0.4f),
        topLeft = tl + Offset(d * 0.1f, d * 0.04f), size = Size(d * 0.8f, d * 0.3f), cornerRadius = CornerRadius(d * 0.15f),
    )
    // Pips.
    val step = innerSize.width * 0.27f
    val pc = Offset(c.x, c.y)
    for ((u, v) in pipGrid(face)) {
        val p = pc + Offset(u * step, v * step)
        val big = face == 1
        val color = if (big) skin.pipOne else skin.pip
        drawPip(p, d * if (big) 0.13f else 0.082f, color, skin, alpha)
    }
    // Outline.
    drawRoundRect(skin.edge.copy(alpha = 0.5f * alpha), topLeft = tl, size = Size(d, d), cornerRadius = r, style = Stroke(d * 0.02f))
}

/** Pip centres in grid units (-1..1), y down. */
private fun pipGrid(face: Int): List<Pair<Float, Float>> = when (face) {
    1 -> listOf(0f to 0f)
    2 -> listOf(-1f to -1f, 1f to 1f)
    3 -> listOf(-1f to -1f, 0f to 0f, 1f to 1f)
    4 -> listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)
    5 -> listOf(-1f to -1f, 1f to -1f, 0f to 0f, -1f to 1f, 1f to 1f)
    else -> listOf(-1f to -1f, -1f to 0f, -1f to 1f, 1f to -1f, 1f to 0f, 1f to 1f)
}

/** A recessed, glossy pip in the skin's shape. */
private fun DrawScope.drawPip(p: Offset, r: Float, color: Color, skin: DiceSkin, alpha: Float) {
    if (skin.glow) drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.6f * alpha), Color.Transparent), center = p, radius = r * 2.2f), radius = r * 2.2f, center = p)
    when (skin.pipShape) {
        PipShape.DOT -> {
            // Inner shadow rim at the top, then the pip, then a reflection low on the right.
            drawCircle(Color.Black.copy(alpha = 0.3f * alpha), radius = r * 1.08f, center = p + Offset(0f, -r * 0.08f))
            drawCircle(Brush.radialGradient(listOf(lerp(color, Color.White, 0.25f), color, lerp(color, Color.Black, 0.35f)), center = p + Offset(r * 0.25f, r * 0.3f), radius = r * 1.3f), radius = r, center = p, alpha = alpha)
            drawCircle(Color.White.copy(alpha = 0.5f * alpha), radius = r * 0.28f, center = p + Offset(-r * 0.32f, -r * 0.35f))
        }
        else -> {
            val path = shapePath(skin.pipShape, p, r * 1.25f)
            translate(0f, r * 0.12f) { drawPath(path, Color.Black.copy(alpha = 0.3f * alpha)) }
            drawPath(path, Brush.radialGradient(listOf(lerp(color, Color.White, 0.3f), color, lerp(color, Color.Black, 0.3f)), center = p - Offset(r * 0.3f, r * 0.3f), radius = r * 1.6f), alpha = alpha)
            drawCircle(Color.White.copy(alpha = 0.55f * alpha), radius = r * 0.22f, center = p + Offset(-r * 0.3f, -r * 0.3f))
        }
    }
}

fun shapePath(shape: PipShape, c: Offset, r: Float): Path = when (shape) {
    PipShape.STAR -> starPath(c, r, r * 0.45f)
    PipShape.DIAMOND -> Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r * 0.75f, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r * 0.75f, c.y); close() }
    PipShape.HEART -> heartPath(c, r)
    PipShape.DOT -> Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
}

fun heartPath(c: Offset, r: Float): Path = Path().apply {
    moveTo(c.x, c.y + r * 0.85f)
    cubicTo(c.x - r * 1.3f, c.y - r * 0.1f, c.x - r * 0.75f, c.y - r * 1.15f, c.x, c.y - r * 0.45f)
    cubicTo(c.x + r * 0.75f, c.y - r * 1.15f, c.x + r * 1.3f, c.y - r * 0.1f, c.x, c.y + r * 0.85f)
    close()
}

/** Shading for the dice's material, inside the face. */
private fun DrawScope.drawMaterial(skin: DiceSkin, tl: Offset, w: Float, alpha: Float) {
    when (skin.material) {
        DiceMaterial.SOLID -> {}
        DiceMaterial.METAL -> {
            // Polished: hard light and dark bands across the face.
            drawRect(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.55f * alpha), Color.Transparent, Color.Black.copy(alpha = 0.22f * alpha), Color.White.copy(alpha = 0.35f * alpha), Color.Transparent),
                    start = tl, end = tl + Offset(w, w),
                ),
                topLeft = tl, size = Size(w, w),
            )
            drawLine(Color.White.copy(alpha = 0.6f * alpha), tl + Offset(w * 0.05f, w * 0.55f), tl + Offset(w * 0.55f, w * 0.05f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
        }
        DiceMaterial.GLASS -> {
            // See-through gem: deep centre glow, bright rim, a sharp reflection.
            drawRect(Brush.radialGradient(listOf(skin.faceLight.copy(alpha = 0.9f * alpha), skin.faceDark.copy(alpha = 0.2f * alpha), Color.Black.copy(alpha = 0.25f * alpha)), center = tl + Offset(w * 0.5f, w * 0.55f), radius = w * 0.75f), topLeft = tl, size = Size(w, w))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, skin.faceLight.copy(alpha = 0.35f * alpha)), startY = tl.y + w * 0.6f, endY = tl.y + w), topLeft = tl, size = Size(w, w))
            drawOval(Color.White.copy(alpha = 0.5f * alpha), topLeft = tl + Offset(w * 0.12f, w * 0.08f), size = Size(w * 0.32f, w * 0.14f))
        }
        DiceMaterial.WOOD -> {
            for (k in 0 until 7) {
                val y = tl.y + w * (k + 0.5f) / 7f
                val path = Path().apply { moveTo(tl.x - w * 0.05f, y); cubicTo(tl.x + w * 0.3f, y - w * 0.05f, tl.x + w * 0.7f, y + w * 0.06f, tl.x + w * 1.05f, y) }
                drawPath(path, skin.accent.copy(alpha = 0.35f * alpha), style = Stroke(w * (if (k % 2 == 0) 0.02f else 0.012f)))
            }
            drawOval(skin.accent.copy(alpha = 0.25f * alpha), topLeft = tl + Offset(w * 0.65f, w * 0.62f), size = Size(w * 0.18f, w * 0.1f), style = Stroke(w * 0.015f))
        }
    }
}

private fun DrawScope.drawPattern(skin: DiceSkin, tl: Offset, w: Float, alpha: Float) {
    val a = skin.accent
    when (skin.pattern) {
        DicePattern.NONE -> {}
        DicePattern.MARBLE -> for (i in 0 until 4) {
            val y = tl.y + w * (0.15f + i * 0.24f)
            val path = Path().apply {
                moveTo(tl.x - w * 0.1f, y)
                cubicTo(tl.x + w * 0.3f, y - w * 0.18f, tl.x + w * 0.6f, y + w * 0.2f, tl.x + w * 1.1f, y - w * 0.05f)
            }
            drawPath(path, a.copy(alpha = 0.28f * alpha), style = Stroke(w * 0.035f, cap = StrokeCap.Round))
        }
        DicePattern.STRIPES -> {
            var x = tl.x - w
            while (x < tl.x + w) {
                drawLine(a.copy(alpha = 0.22f * alpha), Offset(x, tl.y + w), Offset(x + w, tl.y), strokeWidth = w * 0.09f)
                x += w * 0.24f
            }
        }
        DicePattern.STARS -> {
            val spots = listOf(0.12f to 0.2f, 0.78f to 0.12f, 0.88f to 0.55f, 0.18f to 0.82f, 0.55f to 0.9f, 0.4f to 0.35f, 0.65f to 0.62f, 0.3f to 0.55f)
            spots.forEachIndexed { i, (x, y) -> drawCircle(a.copy(alpha = (0.35f + (i % 3) * 0.2f) * alpha), radius = w * (0.012f + (i % 3) * 0.008f), center = Offset(tl.x + x * w, tl.y + y * w)) }
            drawCircle(Brush.radialGradient(listOf(Color(0x66FF6FD8), Color.Transparent), center = Offset(tl.x + w * 0.75f, tl.y + w * 0.3f), radius = w * 0.5f), radius = w * 0.5f, center = Offset(tl.x + w * 0.75f, tl.y + w * 0.3f))
        }
        DicePattern.FLAMES -> for (i in 0 until 5) {
            val x = tl.x + w * (0.05f + i * 0.23f)
            val path = Path().apply {
                moveTo(x, tl.y + w)
                quadraticTo(x - w * 0.08f, tl.y + w * 0.7f, x + w * 0.06f, tl.y + w * (0.45f + (i % 2) * 0.12f))
                quadraticTo(x + w * 0.02f, tl.y + w * 0.75f, x + w * 0.12f, tl.y + w)
                close()
            }
            drawPath(path, a.copy(alpha = 0.42f * alpha))
        }
        DicePattern.RAINBOW -> {
            val colors = listOf(Palette.red.base, Color(0xFFFF8A1F), Palette.yellow.base, Palette.green.base, Palette.blue.base, Color(0xFF9B4DFF))
            colors.forEachIndexed { i, col ->
                drawRect(col.copy(alpha = 0.3f * alpha), topLeft = Offset(tl.x, tl.y + i * w / 6f), size = Size(w, w / 6f))
            }
        }
        DicePattern.SEAM -> for (dy in listOf(-0.05f, 0.05f)) {
            val y = tl.y + w * (0.5f + dy)
            val path = Path().apply { moveTo(tl.x, y + w * 0.08f); quadraticTo(tl.x + w / 2, y - w * 0.1f, tl.x + w, y + w * 0.08f) }
            drawPath(path, a.copy(alpha = 0.6f * alpha), style = Stroke(w * 0.018f))
            for (k in 1 until 10) {
                val t = k / 10f
                val px = tl.x + w * t
                val py = y + w * 0.08f - 4 * t * (1 - t) * w * 0.09f
                drawLine(a.copy(alpha = 0.55f * alpha), Offset(px - w * 0.012f, py - w * 0.02f), Offset(px + w * 0.012f, py + w * 0.02f), strokeWidth = w * 0.012f)
            }
        }
        DicePattern.SPARKLE -> listOf(0.16f to 0.16f, 0.84f to 0.24f, 0.22f to 0.8f, 0.8f to 0.84f).forEachIndexed { i, (x, y) ->
            val p = Offset(tl.x + x * w, tl.y + y * w)
            val rr = w * (0.045f + (i % 2) * 0.02f)
            val sp = Path().apply {
                moveTo(p.x, p.y - rr); quadraticTo(p.x, p.y, p.x + rr, p.y); quadraticTo(p.x, p.y, p.x, p.y + rr)
                quadraticTo(p.x, p.y, p.x - rr, p.y); quadraticTo(p.x, p.y, p.x, p.y - rr); close()
            }
            drawPath(sp, a.copy(alpha = 0.75f * alpha))
        }
    }
}
