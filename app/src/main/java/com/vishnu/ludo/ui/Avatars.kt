package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Player
import kotlinx.coroutines.delay
import kotlin.random.Random

/** The computer opponents. Each has a distinct, hand-drawn look. */
enum class Persona(
    val key: String,
    val displayName: String,
    val skinLight: Color,
    val skinDark: Color,
    val hair: Color,
    val shirt: Color,
) {
    AARAV("bot:aarav", "Aarav", Color(0xFFF2C29B), Color(0xFFC98E62), Color(0xFF2B1B14), Color(0xFF2F3A56)),
    DIYA("bot:diya", "Diya", Color(0xFFE9B48C), Color(0xFFB97A50), Color(0xFF1A0F0C), Color(0xFFE0457B)),
    KABIR("bot:kabir", "Kabir", Color(0xFFD9A07A), Color(0xFFA06B45), Color(0xFF3A2A22), Color(0xFF1F7A6B));

    companion object {
        fun of(key: String): Persona? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Avatar for any player: an animated illustrated character for bots, or the chosen emoji for people.
 * Rendered as a glossy 3D "bubble" in the seat colour.
 */
@Composable
fun PlayerAvatar(
    player: Player,
    size: Dp,
    modifier: Modifier = Modifier,
    thinking: Boolean = false,
    happy: Boolean = false,
) {
    val tone = Palette.of(player.color)
    val persona = Persona.of(player.avatar)
    val breathe by rememberInfiniteTransition(label = "breathe").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(tone.light, tone.base, tone.dark))),
            contentAlignment = Alignment.Center,
        ) {
            val look = AvatarLook.decode(player.avatar)
            if (persona != null) {
                BotFace(persona, thinking, happy, Modifier.fillMaxSize().graphicsLayer { translationY = breathe * size.toPx() * 0.015f })
            } else if (look != null) {
                LookFace(look, Modifier.fillMaxSize().graphicsLayer { translationY = breathe * size.toPx() * 0.015f }, happy = happy)
            } else {
                Text(player.avatar, fontSize = (size.value * 0.5f).sp, modifier = Modifier.graphicsLayer { scaleX = 1f + breathe * 0.04f; scaleY = 1f + breathe * 0.04f })
            }
            // Glass highlight + rim for a 3D bubble feel.
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(this.size.width * 0.32f, this.size.height * 0.22f),
                        radius = this.size.width * 0.45f,
                    ),
                )
                drawCircle(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.35f))),
                    style = Stroke(this.size.width * 0.045f),
                )
            }
        }
        if (thinking) ThinkingBubble(Modifier.align(Alignment.TopEnd).offset(x = size * 0.18f, y = -size * 0.12f))
    }
}

@Composable
private fun ThinkingBubble(modifier: Modifier) {
    val t by rememberInfiniteTransition(label = "dots").animateFloat(
        0f, 3f, infiniteRepeatable(tween(900, easing = androidx.compose.animation.core.LinearEasing)), label = "t",
    )
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        for (i in 0 until 3) {
            val phase = ((t - i).mod(3f))
            val lift = if (phase < 1f) kotlin.math.sin(phase * Math.PI).toFloat() else 0f
            Box(
                Modifier
                    .padding(horizontal = 1.5.dp)
                    .size(5.dp)
                    .graphicsLayer { translationY = -lift * 4.dp.toPx() }
                    .clip(CircleShape)
                    .background(Palette.ink.copy(alpha = 0.55f + lift * 0.45f)),
            )
        }
    }
}

/** Hand-drawn character with blinking eyes and wandering gaze. */
@Composable
private fun BotFace(p: Persona, thinking: Boolean, happy: Boolean, modifier: Modifier) {
    val blink = remember { Animatable(1f) }
    val lookX = remember { Animatable(0f) }
    val lookY = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val r = Random(p.ordinal * 31 + 7)
        while (true) {
            delay(1800L + r.nextLong(2600))
            blink.animateTo(0.08f, tween(70))
            blink.animateTo(1f, tween(110))
        }
    }
    LaunchedEffect(thinking) {
        val r = Random(p.ordinal * 17 + 3)
        if (thinking) {
            lookX.animateTo(0.8f, tween(250)); lookY.animateTo(-0.8f, tween(250))
        } else {
            while (true) {
                lookX.animateTo(r.nextFloat() * 1.6f - 0.8f, tween(350))
                lookY.animateTo(r.nextFloat() * 0.8f - 0.3f, tween(350))
                delay(1200L + r.nextLong(1800))
            }
        }
    }
    Canvas(modifier) {
        drawCharacter(p, blink.value, lookX.value, lookY.value, happy)
    }
}

private fun DrawScope.drawCharacter(p: Persona, blink: Float, lookX: Float, lookY: Float, happy: Boolean) {
    val w = size.width
    fun o(x: Float, y: Float) = Offset(x * w, y * w)
    fun sz(x: Float, y: Float) = Size(x * w, y * w)
    val skin = Brush.radialGradient(listOf(p.skinLight, p.skinDark), center = o(0.44f, 0.38f), radius = w * 0.36f)
    val hair = p.hair
    val hairShine = Color.White.copy(alpha = 0.18f)

    // Long hair behind the head.
    if (p == Persona.DIYA) {
        drawRoundRect(hair, topLeft = o(0.22f, 0.24f), size = sz(0.56f, 0.62f), cornerRadius = CornerRadius(w * 0.26f))
    }

    // Body and shirt.
    drawOval(
        Brush.verticalGradient(listOf(p.shirt.copy(alpha = 1f), lerpColor(p.shirt, Color.Black, 0.35f)), startY = w * 0.72f, endY = w),
        topLeft = o(0.06f, 0.74f), size = sz(0.88f, 0.6f),
    )
    // Neck + collar.
    drawRect(p.skinDark, topLeft = o(0.43f, 0.6f), size = sz(0.14f, 0.18f))
    val collar = Path().apply { moveTo(0.4f * w, 0.76f * w); lineTo(0.5f * w, 0.88f * w); lineTo(0.6f * w, 0.76f * w); close() }
    drawPath(collar, p.skinDark)

    // Ears.
    drawCircle(p.skinDark, radius = 0.055f * w, center = o(0.275f, 0.47f))
    drawCircle(p.skinDark, radius = 0.055f * w, center = o(0.725f, 0.47f))

    // Head.
    drawOval(skin, topLeft = o(0.28f, 0.2f), size = sz(0.44f, 0.5f))

    // Beard sits on the jaw, under the mouth.
    if (p == Persona.KABIR) {
        clipRect(top = 0.5f * w) {
            drawOval(hair, topLeft = o(0.28f, 0.2f), size = sz(0.44f, 0.52f))
        }
        drawOval(p.skinLight, topLeft = o(0.42f, 0.53f), size = sz(0.16f, 0.09f))
    }

    // Hair cap.
    clipRect(bottom = 0.36f * w) {
        drawOval(hair, topLeft = o(0.26f, 0.15f), size = sz(0.48f, 0.42f))
    }
    when (p) {
        Persona.AARAV -> {
            // Side-swept fringe.
            val fringe = Path().apply {
                moveTo(0.27f * w, 0.36f * w)
                quadraticTo(0.42f * w, 0.24f * w, 0.66f * w, 0.36f * w)
                quadraticTo(0.6f * w, 0.25f * w, 0.5f * w, 0.22f * w)
                close()
            }
            drawPath(fringe, hair)
        }
        Persona.DIYA -> {
            // Middle parting.
            drawLine(lerpColor(hair, Color.White, 0.25f), o(0.5f, 0.17f), o(0.5f, 0.28f), strokeWidth = w * 0.015f)
        }
        Persona.KABIR -> Unit
    }
    drawArc(hairShine, 200f, 70f, false, topLeft = o(0.32f, 0.19f), size = sz(0.36f, 0.3f), style = Stroke(w * 0.025f, cap = StrokeCap.Round))

    // Eyebrows.
    val browY = if (happy) 0.395f else 0.405f
    drawLine(hair, o(0.37f, browY), o(0.45f, browY - 0.01f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
    drawLine(hair, o(0.55f, browY - 0.01f), o(0.63f, browY), strokeWidth = w * 0.022f, cap = StrokeCap.Round)

    // Eyes with blink and gaze.
    for (ex in listOf(0.41f, 0.59f)) {
        val eh = 0.06f * blink
        drawOval(Color.White, topLeft = o(ex - 0.04f, 0.46f - eh / 2), size = sz(0.08f, eh))
        if (blink > 0.3f) {
            drawCircle(Color(0xFF2A1A12), radius = 0.024f * w, center = o(ex + lookX * 0.014f, 0.46f + lookY * 0.012f))
            drawCircle(Color.White, radius = 0.008f * w, center = o(ex + lookX * 0.014f - 0.008f, 0.452f + lookY * 0.012f))
        }
    }

    // Glasses.
    if (p == Persona.KABIR) {
        val frame = Color(0xFF1C1C24)
        for (ex in listOf(0.41f, 0.59f)) {
            drawRoundRect(frame, topLeft = o(ex - 0.065f, 0.42f), size = sz(0.13f, 0.09f), cornerRadius = CornerRadius(w * 0.03f), style = Stroke(w * 0.016f))
        }
        drawLine(frame, o(0.475f, 0.455f), o(0.525f, 0.455f), strokeWidth = w * 0.014f)
    }

    // Nose.
    drawArc(p.skinDark, 20f, 140f, false, topLeft = o(0.475f, 0.48f), size = sz(0.05f, 0.05f), style = Stroke(w * 0.014f, cap = StrokeCap.Round))

    // Cheeks.
    drawCircle(Color(0x33FF4F6A), radius = 0.04f * w, center = o(0.36f, 0.54f))
    drawCircle(Color(0x33FF4F6A), radius = 0.04f * w, center = o(0.64f, 0.54f))

    // Mouth.
    if (happy) {
        drawArc(Color(0xFF8A2030), 0f, 180f, true, topLeft = o(0.44f, 0.55f), size = sz(0.12f, 0.08f))
        drawArc(Color.White, 0f, 180f, true, topLeft = o(0.455f, 0.553f), size = sz(0.09f, 0.03f))
    } else {
        drawArc(Color(0xFF8A2030), 20f, 140f, false, topLeft = o(0.44f, 0.53f), size = sz(0.12f, 0.07f), style = Stroke(w * 0.018f, cap = StrokeCap.Round))
    }

    // Accessories.
    when (p) {
        Persona.AARAV -> {
            val band = Color(0xFF22252E)
            drawArc(band, 180f, 180f, false, topLeft = o(0.24f, 0.13f), size = sz(0.52f, 0.62f), style = Stroke(w * 0.045f, cap = StrokeCap.Round))
            for (x in listOf(0.235f, 0.765f)) {
                drawRoundRect(band, topLeft = o(x - 0.05f, 0.4f), size = sz(0.1f, 0.16f), cornerRadius = CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFF39D0FF), topLeft = o(x - 0.03f, 0.43f), size = sz(0.06f, 0.1f), cornerRadius = CornerRadius(w * 0.03f))
            }
        }
        Persona.DIYA -> {
            drawCircle(Color(0xFFE8292F), radius = 0.014f * w, center = o(0.5f, 0.375f))
            for (x in listOf(0.275f, 0.725f)) {
                drawCircle(Color(0xFFFFC83D), radius = 0.018f * w, center = o(x, 0.53f))
            }
        }
        Persona.KABIR -> Unit
    }
}

private fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)
