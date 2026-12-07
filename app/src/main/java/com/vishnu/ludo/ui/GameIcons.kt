package com.vishnu.ludo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/** Hand-drawn icon set for the menus, so the UI doesn't depend on how each phone renders emoji. */
enum class GameIcon { GLOBE, ROBOT, PAWNS, BAG, TROPHY, SOUND_ON, SOUND_OFF, GIFT, PLAY, BACK, WHEEL, TARGET, VIDEO, GEAR }

@Composable
fun GameIconView(icon: GameIcon, size: Dp, tint: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        // Soft drop shadow, then the icon.
        translateBy(0f, this.size.width * 0.04f) { drawIcon(icon, Color.Black.copy(alpha = 0.28f)) }
        drawIcon(icon, tint)
    }
}

private inline fun DrawScope.translateBy(x: Float, y: Float, block: DrawScope.() -> Unit) {
    drawContext.transform.translate(x, y)
    block()
    drawContext.transform.translate(-x, -y)
}

private fun DrawScope.drawIcon(icon: GameIcon, c: Color) {
    val w = size.width
    fun o(x: Float, y: Float) = Offset(x * w, y * w)
    fun sz(x: Float, y: Float) = Size(x * w, y * w)
    val line = Stroke(w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (icon) {
        GameIcon.GLOBE -> {
            drawCircle(c, radius = 0.4f * w, center = o(0.5f, 0.5f), style = line)
            drawOval(c, topLeft = o(0.32f, 0.1f), size = sz(0.36f, 0.8f), style = line)
            drawLine(c, o(0.12f, 0.5f), o(0.88f, 0.5f), strokeWidth = line.width, cap = StrokeCap.Round)
            drawLine(c, o(0.5f, 0.1f), o(0.5f, 0.9f), strokeWidth = line.width, cap = StrokeCap.Round)
        }
        GameIcon.ROBOT -> {
            drawLine(c, o(0.5f, 0.1f), o(0.5f, 0.24f), strokeWidth = line.width, cap = StrokeCap.Round)
            drawCircle(c, radius = 0.06f * w, center = o(0.5f, 0.1f))
            drawRoundRect(c, topLeft = o(0.16f, 0.26f), size = sz(0.68f, 0.56f), cornerRadius = CornerRadius(0.16f * w))
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = 0.085f * w, center = o(0.36f, 0.5f))
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = 0.085f * w, center = o(0.64f, 0.5f))
            drawRoundRect(Color.Black.copy(alpha = 0.45f), topLeft = o(0.36f, 0.66f), size = sz(0.28f, 0.06f), cornerRadius = CornerRadius(0.03f * w))
            drawRoundRect(c, topLeft = o(0.06f, 0.44f), size = sz(0.08f, 0.2f), cornerRadius = CornerRadius(0.04f * w))
            drawRoundRect(c, topLeft = o(0.86f, 0.44f), size = sz(0.08f, 0.2f), cornerRadius = CornerRadius(0.04f * w))
        }
        GameIcon.PAWNS -> {
            fun pawn(cx: Float, s: Float, col: Color) {
                drawCircle(col, radius = 0.12f * w * s, center = o(cx, 0.88f - 0.62f * s))
                val body = Path().apply {
                    moveTo((cx - 0.08f * s) * w, (0.88f - 0.5f * s) * w)
                    lineTo((cx + 0.08f * s) * w, (0.88f - 0.5f * s) * w)
                    lineTo((cx + 0.2f * s) * w, 0.84f * w)
                    lineTo((cx - 0.2f * s) * w, 0.84f * w)
                    close()
                }
                drawPath(body, col)
                drawRoundRect(col, topLeft = o(cx - 0.24f * s, 0.82f), size = sz(0.48f * s, 0.08f), cornerRadius = CornerRadius(0.04f * w))
            }
            pawn(0.34f, 0.85f, c.copy(alpha = 0.75f))
            pawn(0.62f, 1f, c)
        }
        GameIcon.BAG -> {
            drawArc(c, 180f, 180f, false, topLeft = o(0.32f, 0.1f), size = sz(0.36f, 0.36f), style = line)
            val bag = Path().apply {
                moveTo(0.16f * w, 0.3f * w); lineTo(0.84f * w, 0.3f * w); lineTo(0.9f * w, 0.9f * w); lineTo(0.1f * w, 0.9f * w); close()
            }
            drawPath(bag, c)
            drawCircle(Color.Black.copy(alpha = 0.35f), radius = 0.04f * w, center = o(0.36f, 0.44f))
            drawCircle(Color.Black.copy(alpha = 0.35f), radius = 0.04f * w, center = o(0.64f, 0.44f))
        }
        GameIcon.TROPHY -> {
            val cup = Path().apply {
                moveTo(0.24f * w, 0.1f * w); lineTo(0.76f * w, 0.1f * w)
                lineTo(0.72f * w, 0.4f * w)
                quadraticTo(0.66f * w, 0.6f * w, 0.5f * w, 0.62f * w)
                quadraticTo(0.34f * w, 0.6f * w, 0.28f * w, 0.4f * w)
                close()
            }
            drawPath(cup, c)
            drawArc(c, 90f, 180f, false, topLeft = o(0.08f, 0.16f), size = sz(0.24f, 0.26f), style = line)
            drawArc(c, 270f, 180f, false, topLeft = o(0.68f, 0.16f), size = sz(0.24f, 0.26f), style = line)
            drawRect(c, topLeft = o(0.45f, 0.6f), size = sz(0.1f, 0.16f))
            drawRoundRect(c, topLeft = o(0.28f, 0.76f), size = sz(0.44f, 0.12f), cornerRadius = CornerRadius(0.04f * w))
        }
        GameIcon.SOUND_ON, GameIcon.SOUND_OFF -> {
            val spk = Path().apply {
                moveTo(0.1f * w, 0.38f * w); lineTo(0.28f * w, 0.38f * w); lineTo(0.5f * w, 0.16f * w)
                lineTo(0.5f * w, 0.84f * w); lineTo(0.28f * w, 0.62f * w); lineTo(0.1f * w, 0.62f * w); close()
            }
            drawPath(spk, c)
            if (icon == GameIcon.SOUND_ON) {
                drawArc(c, -45f, 90f, false, topLeft = o(0.46f, 0.3f), size = sz(0.24f, 0.4f), style = line)
                drawArc(c, -50f, 100f, false, topLeft = o(0.44f, 0.14f), size = sz(0.44f, 0.72f), style = line)
            } else {
                drawLine(c, o(0.62f, 0.36f), o(0.88f, 0.64f), strokeWidth = line.width, cap = StrokeCap.Round)
                drawLine(c, o(0.88f, 0.36f), o(0.62f, 0.64f), strokeWidth = line.width, cap = StrokeCap.Round)
            }
        }
        GameIcon.GIFT -> {
            drawRoundRect(c, topLeft = o(0.14f, 0.44f), size = sz(0.72f, 0.46f), cornerRadius = CornerRadius(0.05f * w))
            drawRoundRect(c, topLeft = o(0.08f, 0.3f), size = sz(0.84f, 0.16f), cornerRadius = CornerRadius(0.04f * w))
            drawRect(Color.Black.copy(alpha = 0.3f), topLeft = o(0.45f, 0.3f), size = sz(0.1f, 0.6f))
            drawOval(c, topLeft = o(0.24f, 0.1f), size = sz(0.26f, 0.2f), style = line)
            drawOval(c, topLeft = o(0.5f, 0.1f), size = sz(0.26f, 0.2f), style = line)
        }
        GameIcon.PLAY -> {
            val tri = Path().apply { moveTo(0.28f * w, 0.14f * w); lineTo(0.86f * w, 0.5f * w); lineTo(0.28f * w, 0.86f * w); close() }
            drawPath(tri, c)
        }
        GameIcon.WHEEL -> {
            drawCircle(c, radius = 0.4f * w, center = o(0.5f, 0.52f), style = line)
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val end = o(0.5f + 0.36f * kotlin.math.cos(a).toFloat(), 0.52f + 0.36f * kotlin.math.sin(a).toFloat())
                drawLine(c, o(0.5f, 0.52f), end, strokeWidth = line.width * 0.6f, cap = StrokeCap.Round)
            }
            drawCircle(c, radius = 0.1f * w, center = o(0.5f, 0.52f))
            val pin = Path().apply { moveTo(0.4f * w, 0.02f * w); lineTo(0.6f * w, 0.02f * w); lineTo(0.5f * w, 0.2f * w); close() }
            drawPath(pin, c)
        }
        GameIcon.TARGET -> {
            drawCircle(c, radius = 0.4f * w, center = o(0.46f, 0.54f), style = line)
            drawCircle(c, radius = 0.22f * w, center = o(0.46f, 0.54f), style = line)
            drawCircle(c, radius = 0.07f * w, center = o(0.46f, 0.54f))
            drawLine(c, o(0.46f, 0.54f), o(0.84f, 0.16f), strokeWidth = line.width, cap = StrokeCap.Round)
            drawLine(c, o(0.84f, 0.16f), o(0.84f, 0.04f), strokeWidth = line.width, cap = StrokeCap.Round)
            drawLine(c, o(0.84f, 0.16f), o(0.96f, 0.16f), strokeWidth = line.width, cap = StrokeCap.Round)
        }
        GameIcon.VIDEO -> {
            drawRoundRect(c, topLeft = o(0.06f, 0.24f), size = sz(0.62f, 0.52f), cornerRadius = CornerRadius(0.1f * w))
            val lens = Path().apply { moveTo(0.7f * w, 0.42f * w); lineTo(0.94f * w, 0.28f * w); lineTo(0.94f * w, 0.72f * w); lineTo(0.7f * w, 0.58f * w); close() }
            drawPath(lens, c)
            val tri = Path().apply { moveTo(0.28f * w, 0.36f * w); lineTo(0.5f * w, 0.5f * w); lineTo(0.28f * w, 0.64f * w); close() }
            drawPath(tri, Color.Black.copy(alpha = 0.4f))
        }
        GameIcon.GEAR -> {
            val center = o(0.5f, 0.5f)
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val p = o(0.5f + 0.36f * kotlin.math.cos(a).toFloat(), 0.5f + 0.36f * kotlin.math.sin(a).toFloat())
                drawCircle(c, radius = 0.11f * w, center = p)
            }
            drawCircle(c, radius = 0.32f * w, center = center)
            drawCircle(Color.Black.copy(alpha = 0.45f), radius = 0.13f * w, center = center)
        }
        GameIcon.BACK -> {
            drawLine(c, o(0.78f, 0.5f), o(0.24f, 0.5f), strokeWidth = line.width, cap = StrokeCap.Round)
            drawLine(c, o(0.46f, 0.26f), o(0.22f, 0.5f), strokeWidth = line.width, cap = StrokeCap.Round)
            drawLine(c, o(0.46f, 0.74f), o(0.22f, 0.5f), strokeWidth = line.width, cap = StrokeCap.Round)
        }
    }
}
