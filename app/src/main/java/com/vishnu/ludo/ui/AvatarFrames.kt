package com.vishnu.ludo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** How much bigger than the avatar the framed box is. */
const val FRAME_SCALE = 1.34f

/**
 * Puts [frame] around an avatar of [avatarSize]. The box is [FRAME_SCALE] times the avatar so decorations
 * (crowns, flames, leaves) have room; with no frame it is just the avatar.
 */
@Composable
fun Framed(frame: AvatarFrame, avatarSize: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (frame.kind == FrameKind.NONE) {
        Box(modifier, contentAlignment = Alignment.Center) { content() }
        return
    }
    Box(modifier.size(avatarSize * FRAME_SCALE), contentAlignment = Alignment.Center) {
        content()
        FrameArt(frame.kind, Modifier.size(avatarSize * FRAME_SCALE))
    }
}

/** The frame drawing alone (also used as the shop preview). */
@Composable
fun FrameArt(kind: FrameKind, modifier: Modifier) {
    if (LocalLowGraphics.current) { StaticFrameArt(kind, modifier); return }
    val t by rememberInfiniteTransition(label = "frame").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart), label = "t",
    )
    FrameCanvas(kind, modifier) { t }
}

@Composable
private fun StaticFrameArt(kind: FrameKind, modifier: Modifier) = FrameCanvas(kind, modifier) { 0.1f }

@Composable
private fun FrameCanvas(kind: FrameKind, modifier: Modifier, time: () -> Float) {
    Canvas(modifier) {
        val t = time()
        val c = Offset(size.width / 2, size.height / 2)
        val R = size.minDimension / 2 / FRAME_SCALE // avatar radius
        when (kind) {
            FrameKind.NONE -> {}
            FrameKind.GOLD -> {
                goldRing(c, R)
                for (i in 0 until 8) {
                    val a = i * PI / 4
                    stud(c + polar(a, R * 1.1f), R * 0.09f, Palette.gold)
                }
            }
            FrameKind.LAUREL -> {
                goldRing(c, R, width = 0.1f)
                for (side in listOf(-1f, 1f)) {
                    for (k in 0 until 7) {
                        // From the bottom up the sides.
                        val a = PI / 2 + side * (0.35 + k * 0.32)
                        val p = c + polar(a, R * 1.2f)
                        val dir = (a + side * PI / 2).toFloat()
                        leaf(p, R * 0.2f, Math.toDegrees(dir.toDouble()).toFloat() + 90f)
                    }
                }
                ribbon(c + Offset(0f, R * 1.16f), R)
            }
            FrameKind.NEON -> {
                val pulse = 0.6f + 0.4f * sin(t * 2 * PI).toFloat()
                val cyan = Color(0xFF00E5FF)
                val pink = Color(0xFFFF3DCB)
                drawCircle(Brush.radialGradient(listOf(Color.Transparent, cyan.copy(alpha = 0.35f * pulse), Color.Transparent), center = c, radius = R * 1.32f), radius = R * 1.32f, center = c)
                drawCircle(cyan.copy(alpha = 0.9f), radius = R * 1.08f, center = c, style = Stroke(R * 0.08f))
                drawCircle(Color.White.copy(alpha = 0.8f * pulse), radius = R * 1.08f, center = c, style = Stroke(R * 0.025f))
                rotate(t * 360f, pivot = c) {
                    drawArc(pink, -20f, 70f, false, topLeft = c - Offset(R * 1.2f, R * 1.2f), size = Size(R * 2.4f, R * 2.4f), style = Stroke(R * 0.06f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawArc(pink, 160f, 70f, false, topLeft = c - Offset(R * 1.2f, R * 1.2f), size = Size(R * 2.4f, R * 2.4f), style = Stroke(R * 0.06f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
            }
            FrameKind.FLAME -> {
                for (i in 0 until 14) {
                    val a = i * 2 * PI / 14
                    val flick = 0.75f + 0.35f * sin((t * 6 + i * 0.7f) * PI).toFloat()
                    flame(c, R, a, R * 0.34f * flick, if (i % 2 == 0) Color(0xFFFF5A1F) else Color(0xFFFFA22B))
                }
                drawCircle(Brush.sweepGradient(listOf(Color(0xFFFF5A1F), Color(0xFFFFE27A), Color(0xFFFF5A1F)), center = c), radius = R * 1.06f, center = c, style = Stroke(R * 0.12f))
            }
            FrameKind.ROYAL -> {
                drawCircle(Brush.sweepGradient(listOf(Color(0xFF6A2BD1), Color(0xFFB57BFF), Color(0xFF6A2BD1)), center = c), radius = R * 1.08f, center = c, style = Stroke(R * 0.16f))
                drawCircle(Palette.gold, radius = R * 1.17f, center = c, style = Stroke(R * 0.035f))
                drawCircle(Palette.gold, radius = R * 0.99f, center = c, style = Stroke(R * 0.035f))
                for (i in 0 until 6) stud(c + polar(PI / 2 + (i - 2.5) * 0.3, R * 1.08f), R * 0.06f, Color.White)
                crown(Offset(c.x, c.y - R * 1.12f), R * 0.62f)
            }
            FrameKind.RAINBOW -> {
                rotate(t * 360f, pivot = c) {
                    val cols = listOf(Palette.red.base, Color(0xFFFF8A1F), Palette.yellow.base, Palette.green.base, Palette.blue.base, Color(0xFF9B4DFF), Palette.red.base)
                    drawCircle(Brush.sweepGradient(cols, center = c), radius = R * 1.09f, center = c, style = Stroke(R * 0.16f))
                }
                drawCircle(Color.White.copy(alpha = 0.7f), radius = R * 1.09f, center = c, style = Stroke(R * 0.03f))
            }
            FrameKind.SEASON -> {
                drawCircle(Brush.sweepGradient(listOf(Color(0xFF9B4DFF), Palette.gold, Color(0xFF9B4DFF)), center = c), radius = R * 1.08f, center = c, style = Stroke(R * 0.14f))
                for (side in listOf(-1f, 1f)) {
                    for (k in 0 until 6) {
                        val a = PI / 2 + side * (0.4 + k * 0.36)
                        val p = c + polar(a, R * 1.22f)
                        leaf(p, R * 0.18f, Math.toDegrees((a + side * PI / 2)).toFloat() + 90f)
                    }
                }
                val tw = (sin(t * 2 * PI).toFloat() + 1) / 2
                twinkle(c + Offset(0f, -R * 1.25f), R * (0.18f + 0.06f * tw), Palette.gold)
                ribbon(c + Offset(0f, R * 1.16f), R)
            }
            FrameKind.VIP -> {
                drawCircle(Brush.sweepGradient(listOf(Palette.gold, Color(0xFF2A0C66), Palette.gold, Color(0xFF2A0C66), Palette.gold), center = c), radius = R * 1.08f, center = c, style = Stroke(R * 0.18f))
                drawCircle(Color.White.copy(alpha = 0.6f), radius = R * 1.18f, center = c, style = Stroke(R * 0.025f))
                for (i in 0 until 4) gem(c + polar(i * PI / 2 + PI / 4, R * 1.08f), R * 0.11f)
                crown(Offset(c.x, c.y - R * 1.1f), R * 0.7f)
                // Gold "VIP" plate at the bottom.
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark)), topLeft = Offset(c.x - R * 0.42f, c.y + R * 1.0f), size = Size(R * 0.84f, R * 0.3f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(R * 0.1f))
                for (k in 0 until 3) drawCircle(Color(0xFF2A0C66), radius = R * 0.05f, center = Offset(c.x + (k - 1) * R * 0.22f, c.y + R * 1.15f))
            }
            FrameKind.DIAMOND -> {
                drawCircle(Brush.sweepGradient(listOf(Color(0xFFFFFFFF), Color(0xFF9CC8FF), Color(0xFFE6F2FF), Color(0xFF7E9CC9), Color(0xFFFFFFFF)), center = c), radius = R * 1.08f, center = c, style = Stroke(R * 0.17f))
                for (i in 0 until 10) {
                    val p = c + polar(i * 2 * PI / 10 - PI / 2, R * 1.08f)
                    gem(p, R * 0.12f)
                }
                // Twinkles running round.
                for (k in 0 until 3) {
                    val a = (t + k / 3f) * 2 * PI
                    val tw = (sin((t * 3 + k) * 2 * PI).toFloat() + 1) / 2
                    twinkle(c + polar(a, R * 1.3f), R * (0.08f + 0.08f * tw), Color.White.copy(alpha = 0.5f + 0.5f * tw))
                }
            }
        }
    }
}

private fun polar(a: Double, r: Float) = Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())

private fun DrawScope.goldRing(c: Offset, r: Float, width: Float = 0.16f) {
    drawCircle(Color(0xFF7A4A00), radius = r * 1.08f, center = c + Offset(0f, r * 0.04f), style = Stroke(r * width))
    drawCircle(Brush.linearGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark, Palette.gold), start = c - Offset(r, r), end = c + Offset(r, r)), radius = r * 1.08f, center = c, style = Stroke(r * width))
    drawCircle(Color.White.copy(alpha = 0.5f), radius = r * (1.08f - width / 4), center = c, style = Stroke(r * 0.02f))
}

private fun DrawScope.stud(p: Offset, r: Float, color: Color) {
    drawCircle(Color.Black.copy(alpha = 0.3f), radius = r, center = p + Offset(0f, r * 0.25f))
    drawCircle(Brush.radialGradient(listOf(Color.White, color), center = p - Offset(r * 0.3f, r * 0.3f), radius = r * 1.3f), radius = r, center = p)
}

private fun DrawScope.leaf(p: Offset, len: Float, deg: Float) {
    rotate(deg, pivot = p) {
        val path = Path().apply {
            moveTo(p.x, p.y - len)
            quadraticTo(p.x + len * 0.55f, p.y, p.x, p.y + len)
            quadraticTo(p.x - len * 0.55f, p.y, p.x, p.y - len)
            close()
        }
        drawPath(path, Brush.linearGradient(listOf(Color(0xFF8BF0A9), Color(0xFF1EA84B), Color(0xFF0D6B2C)), start = Offset(p.x - len, p.y), end = Offset(p.x + len, p.y)))
        drawLine(Color(0xFF0D6B2C), Offset(p.x, p.y - len * 0.8f), Offset(p.x, p.y + len * 0.8f), strokeWidth = len * 0.08f)
    }
}

private fun DrawScope.ribbon(p: Offset, r: Float) {
    val w = r * 0.9f
    val h = r * 0.26f
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFF4D6D), Color(0xFFC8102E)), startY = p.y - h / 2, endY = p.y + h / 2), topLeft = Offset(p.x - w / 2, p.y - h / 2), size = Size(w, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.3f))
    drawPath(starPath(p, h * 0.42f), Palette.gold)
}

private fun DrawScope.flame(c: Offset, r: Float, a: Double, len: Float, color: Color) {
    val base = c + polar(a, r * 1.02f)
    val tip = c + polar(a, r * 1.02f + len)
    val side = polar(a + PI / 2, len * 0.32f)
    val path = Path().apply {
        moveTo(base.x - side.x, base.y - side.y)
        quadraticTo(base.x + (tip.x - base.x) * 0.6f - side.x, base.y + (tip.y - base.y) * 0.6f - side.y, tip.x, tip.y)
        quadraticTo(base.x + (tip.x - base.x) * 0.6f + side.x, base.y + (tip.y - base.y) * 0.6f + side.y, base.x + side.x, base.y + side.y)
        close()
    }
    drawPath(path, Brush.linearGradient(listOf(Color(0xFFFFF1A0), color), start = base, end = tip))
}

private fun DrawScope.crown(bottomCentre: Offset, w: Float) {
    val h = w * 0.6f
    val b = bottomCentre.y
    val top = b - h
    val x = bottomCentre.x
    val path = Path().apply {
        moveTo(x - w / 2, b)
        lineTo(x - w / 2, top + h * 0.3f)
        lineTo(x - w / 4, top + h * 0.6f)
        lineTo(x, top)
        lineTo(x + w / 4, top + h * 0.6f)
        lineTo(x + w / 2, top + h * 0.3f)
        lineTo(x + w / 2, b)
        close()
    }
    drawPath(path, Color(0xFF7A4A00), style = Stroke(w * 0.06f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark), startY = top, endY = b))
    drawCircle(Palette.red.base, radius = w * 0.07f, center = Offset(x, b - h * 0.28f))
    drawCircle(Palette.blue.light, radius = w * 0.05f, center = Offset(x - w * 0.28f, b - h * 0.25f))
    drawCircle(Palette.green.light, radius = w * 0.05f, center = Offset(x + w * 0.28f, b - h * 0.25f))
    for (px in listOf(x - w / 2, x, x + w / 2)) drawCircle(Color.White, radius = w * 0.05f, center = Offset(px, if (px == x) top else top + h * 0.3f))
}

private fun DrawScope.gem(p: Offset, r: Float) {
    val path = Path().apply { moveTo(p.x, p.y - r); lineTo(p.x + r * 0.8f, p.y); lineTo(p.x, p.y + r); lineTo(p.x - r * 0.8f, p.y); close() }
    drawPath(path, Brush.linearGradient(listOf(Color.White, Color(0xFF7CF7FF), Color(0xFF1C7FE3)), start = p - Offset(r, r), end = p + Offset(r, r)))
    drawPath(path, Color.White.copy(alpha = 0.8f), style = Stroke(r * 0.15f))
}

private fun DrawScope.twinkle(p: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(p.x, p.y - r); quadraticTo(p.x, p.y, p.x + r, p.y); quadraticTo(p.x, p.y, p.x, p.y + r)
        quadraticTo(p.x, p.y, p.x - r, p.y); quadraticTo(p.x, p.y, p.x, p.y - r); close()
    }
    drawPath(path, color)
}
