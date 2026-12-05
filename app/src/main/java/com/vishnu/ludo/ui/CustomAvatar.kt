package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Any avatar in a round frame: a player-made character on its chosen background, or (for older
 * profiles and Pass & Play seats) an emoji on the purple gradient.
 */
@Composable
fun AvatarImage(avatar: String, size: Dp, modifier: Modifier = Modifier, animated: Boolean = true, happy: Boolean = false) {
    val look = AvatarLook.decode(avatar)
    val bg = if (look != null) AvatarPalette.backgrounds[look.bg] else Color(0xFF7B2FF7) to Color(0xFFFF4F9A)
    Box(
        modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(bg.first, bg.second))),
        contentAlignment = Alignment.Center,
    ) {
        if (look != null) {
            LookFace(look, Modifier.fillMaxSize(), animated = animated, happy = happy)
        } else {
            Text(avatar, fontSize = (size.value * 0.52f).sp)
        }
    }
}

/** A player-made character that blinks and glances around (or holds still when [animated] is false). */
@Composable
fun LookFace(look: AvatarLook, modifier: Modifier, animated: Boolean = true, happy: Boolean = false) {
    if (animated) LiveFace(look, modifier, happy) else Canvas(modifier) { drawLook(look, 1f, 0f, 0f, happy) }
}

@Composable
private fun LiveFace(look: AvatarLook, modifier: Modifier, happy: Boolean) {
    val blink = remember { Animatable(1f) }
    val lookX = remember { Animatable(0f) }
    val lookY = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val r = Random(look.hashCode())
        while (true) {
            delay(2000L + r.nextLong(2600))
            blink.animateTo(0.08f, tween(70))
            blink.animateTo(1f, tween(110))
        }
    }
    LaunchedEffect(Unit) {
        val r = Random(look.hashCode() * 7 + 1)
        while (true) {
            lookX.animateTo(r.nextFloat() * 1.6f - 0.8f, tween(350))
            lookY.animateTo(r.nextFloat() * 0.8f - 0.3f, tween(350))
            delay(1400L + r.nextLong(1800))
        }
    }
    Canvas(modifier) { drawLook(look, blink.value, lookX.value, lookY.value, happy) }
}

/** Draws [look] filling a square canvas. Coordinates are fractions of the width. */
fun DrawScope.drawLook(look: AvatarLook, blink: Float, lookX: Float, lookY: Float, happy: Boolean) {
    val w = size.width
    fun o(x: Float, y: Float) = Offset(x * w, y * w)
    fun sz(x: Float, y: Float) = Size(x * w, y * w)
    val (skinLight, skinDark) = AvatarPalette.skins[look.skin]
    val hair = AvatarPalette.hair[look.hairColor]
    val shirt = AvatarPalette.shirts[look.shirt]
    val skin = Brush.radialGradient(listOf(skinLight, skinDark), center = o(0.44f, 0.38f), radius = w * 0.36f)
    val hairShine = Color.White.copy(alpha = 0.18f)
    val extra = AvatarPart.EXTRA.labels[look.extra]
    val style = AvatarPart.HAIR.labels[look.hair]

    // Hair that falls behind the head.
    when (style) {
        "Long" -> drawRoundRect(hair, topLeft = o(0.22f, 0.24f), size = sz(0.56f, 0.62f), cornerRadius = CornerRadius(w * 0.26f))
        "Ponytail" -> drawOval(hair, topLeft = o(0.66f, 0.3f), size = sz(0.16f, 0.34f))
        "Curly" -> for (i in 0 until 7) {
            val a = Math.toRadians(150.0 + i * 40.0)
            drawCircle(hair, radius = 0.085f * w, center = o(0.5f + 0.25f * kotlin.math.cos(a).toFloat(), 0.4f + 0.22f * kotlin.math.sin(a).toFloat()))
        }
    }

    // Body and shirt.
    drawOval(
        Brush.verticalGradient(listOf(shirt, lerp(shirt, Color.Black, 0.35f)), startY = w * 0.72f, endY = w),
        topLeft = o(0.06f, 0.74f), size = sz(0.88f, 0.6f),
    )
    drawRect(skinDark, topLeft = o(0.43f, 0.6f), size = sz(0.14f, 0.18f))
    val collar = Path().apply { moveTo(0.4f * w, 0.76f * w); lineTo(0.5f * w, 0.88f * w); lineTo(0.6f * w, 0.76f * w); close() }
    drawPath(collar, skinDark)

    // Ears and head.
    drawCircle(skinDark, radius = 0.055f * w, center = o(0.275f, 0.47f))
    drawCircle(skinDark, radius = 0.055f * w, center = o(0.725f, 0.47f))
    drawOval(skin, topLeft = o(0.28f, 0.2f), size = sz(0.44f, 0.5f))

    // Beard sits on the jaw, under the mouth.
    if (extra == "Beard") {
        clipRect(top = 0.5f * w) { drawOval(hair, topLeft = o(0.28f, 0.2f), size = sz(0.44f, 0.52f)) }
        drawOval(skinLight, topLeft = o(0.42f, 0.53f), size = sz(0.16f, 0.09f))
    }

    // Hair on top of the head.
    when (style) {
        "Buzz" -> clipRect(bottom = 0.33f * w) { drawOval(hair.copy(alpha = 0.6f), topLeft = o(0.28f, 0.19f), size = sz(0.44f, 0.4f)) }
        "Mohawk" -> {
            clipRect(bottom = 0.33f * w) { drawOval(hair.copy(alpha = 0.35f), topLeft = o(0.28f, 0.19f), size = sz(0.44f, 0.4f)) }
            drawRoundRect(hair, topLeft = o(0.45f, 0.07f), size = sz(0.1f, 0.24f), cornerRadius = CornerRadius(w * 0.05f))
        }
        else -> clipRect(bottom = 0.36f * w) { drawOval(hair, topLeft = o(0.26f, 0.15f), size = sz(0.48f, 0.42f)) }
    }
    when (style) {
        "Short" -> drawLine(hair, o(0.32f, 0.33f), o(0.68f, 0.33f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
        "Side swept" -> {
            val fringe = Path().apply {
                moveTo(0.27f * w, 0.36f * w)
                quadraticTo(0.42f * w, 0.24f * w, 0.66f * w, 0.36f * w)
                quadraticTo(0.6f * w, 0.25f * w, 0.5f * w, 0.22f * w)
                close()
            }
            drawPath(fringe, hair)
        }
        "Spiky" -> for (i in 0 until 5) {
            val x = 0.3f + i * 0.1f
            val spike = Path().apply {
                moveTo((x - 0.06f) * w, 0.24f * w); lineTo(x * w, 0.08f * w); lineTo((x + 0.06f) * w, 0.24f * w); close()
            }
            drawPath(spike, hair)
        }
        "Long" -> drawLine(lerp(hair, Color.White, 0.25f), o(0.5f, 0.17f), o(0.5f, 0.28f), strokeWidth = w * 0.015f)
        "Bun" -> drawCircle(hair, radius = 0.09f * w, center = o(0.5f, 0.13f))
        "Curly" -> for (i in 0 until 5) drawCircle(hair, radius = 0.06f * w, center = o(0.32f + i * 0.09f, 0.22f + if (i % 2 == 0) 0.02f else 0f))
        "Ponytail" -> drawCircle(lerp(hair, Color.White, 0.3f), radius = 0.025f * w, center = o(0.71f, 0.33f))
    }
    if (style != "Buzz" && style != "Mohawk") {
        drawArc(hairShine, 200f, 70f, false, topLeft = o(0.32f, 0.19f), size = sz(0.36f, 0.3f), style = Stroke(w * 0.025f, cap = StrokeCap.Round))
    }

    // Eyebrows.
    val browY = if (happy) 0.395f else 0.405f
    drawLine(hair, o(0.37f, browY), o(0.45f, browY - 0.01f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
    drawLine(hair, o(0.55f, browY - 0.01f), o(0.63f, browY), strokeWidth = w * 0.022f, cap = StrokeCap.Round)

    // Eyes.
    val pupil = Color(0xFF2A1A12)
    val eyeStyle = AvatarPart.EYES.labels[look.eyes]
    for ((i, ex) in listOf(0.41f, 0.59f).withIndex()) {
        val closedArc = eyeStyle == "Happy" || (eyeStyle == "Wink" && i == 1)
        if (closedArc) {
            drawArc(pupil, 200f, 140f, false, topLeft = o(ex - 0.04f, 0.44f), size = sz(0.08f, 0.06f), style = Stroke(w * 0.018f, cap = StrokeCap.Round))
            continue
        }
        val big = eyeStyle == "Starry"
        val eh = (if (big) 0.075f else 0.06f) * blink
        val ewid = if (big) 0.095f else 0.08f
        drawOval(Color.White, topLeft = o(ex - ewid / 2, 0.46f - eh / 2), size = sz(ewid, eh))
        if (blink > 0.3f) {
            val c = o(ex + lookX * 0.014f, 0.46f + lookY * 0.012f)
            drawCircle(if (big) Color(0xFF4A2A8A) else pupil, radius = (if (big) 0.032f else 0.024f) * w, center = c)
            drawCircle(Color.White, radius = 0.009f * w, center = Offset(c.x - 0.009f * w, c.y - 0.008f * w))
            if (big) drawCircle(Color.White, radius = 0.005f * w, center = Offset(c.x + 0.01f * w, c.y + 0.009f * w))
        }
        if (eyeStyle == "Sleepy") {
            clipRect(bottom = 0.465f * w) { drawOval(skinDark, topLeft = o(ex - 0.045f, 0.425f), size = sz(0.09f, 0.075f)) }
            drawLine(pupil, o(ex - 0.042f, 0.462f), o(ex + 0.042f, 0.462f), strokeWidth = w * 0.01f, cap = StrokeCap.Round)
        }
    }

    // Glasses or shades over the eyes.
    if (extra == "Glasses") {
        val frame = Color(0xFF1C1C24)
        for (ex in listOf(0.41f, 0.59f)) {
            drawRoundRect(frame, topLeft = o(ex - 0.065f, 0.42f), size = sz(0.13f, 0.09f), cornerRadius = CornerRadius(w * 0.03f), style = Stroke(w * 0.016f))
        }
        drawLine(frame, o(0.475f, 0.455f), o(0.525f, 0.455f), strokeWidth = w * 0.014f)
    }
    if (extra == "Shades") {
        for (ex in listOf(0.41f, 0.59f)) {
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF2B2B38), Color(0xFF0E0E14)), startY = 0.42f * w, endY = 0.51f * w),
                topLeft = o(ex - 0.07f, 0.42f), size = sz(0.14f, 0.09f), cornerRadius = CornerRadius(w * 0.035f),
            )
            drawLine(Color.White.copy(alpha = 0.35f), o(ex - 0.045f, 0.44f), o(ex - 0.01f, 0.44f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
        }
        drawLine(Color(0xFF0E0E14), o(0.47f, 0.45f), o(0.53f, 0.45f), strokeWidth = w * 0.016f)
    }

    // Nose and cheeks.
    drawArc(skinDark, 20f, 140f, false, topLeft = o(0.475f, 0.48f), size = sz(0.05f, 0.05f), style = Stroke(w * 0.014f, cap = StrokeCap.Round))
    drawCircle(Color(0x33FF4F6A), radius = 0.04f * w, center = o(0.36f, 0.54f))
    drawCircle(Color(0x33FF4F6A), radius = 0.04f * w, center = o(0.64f, 0.54f))

    // Mouth. A winner always grins.
    val lip = Color(0xFF8A2030)
    when (if (happy) "Big grin" else AvatarPart.MOUTH.labels[look.mouth]) {
        "Smile" -> drawArc(lip, 20f, 140f, false, topLeft = o(0.44f, 0.53f), size = sz(0.12f, 0.07f), style = Stroke(w * 0.018f, cap = StrokeCap.Round))
        "Big grin" -> {
            drawArc(lip, 0f, 180f, true, topLeft = o(0.43f, 0.55f), size = sz(0.14f, 0.09f))
            drawArc(Color.White, 0f, 180f, true, topLeft = o(0.447f, 0.553f), size = sz(0.106f, 0.035f))
        }
        "Wow" -> {
            drawOval(lip, topLeft = o(0.47f, 0.56f), size = sz(0.06f, 0.07f))
            drawOval(Color(0xFFE05570), topLeft = o(0.482f, 0.6f), size = sz(0.036f, 0.025f))
        }
        "Smirk" -> {
            val p = Path().apply { moveTo(0.45f * w, 0.585f * w); quadraticTo(0.52f * w, 0.6f * w, 0.57f * w, 0.56f * w) }
            drawPath(p, lip, style = Stroke(w * 0.018f, cap = StrokeCap.Round))
        }
        "Cheeky" -> {
            drawArc(lip, 0f, 180f, true, topLeft = o(0.44f, 0.55f), size = sz(0.12f, 0.07f))
            drawOval(Color(0xFFFF6F8A), topLeft = o(0.475f, 0.585f), size = sz(0.05f, 0.06f))
        }
    }

    // Other accessories.
    when (extra) {
        "Moustache" -> {
            val m = Path().apply {
                moveTo(0.5f * w, 0.535f * w)
                quadraticTo(0.43f * w, 0.51f * w, 0.4f * w, 0.55f * w)
                quadraticTo(0.45f * w, 0.545f * w, 0.5f * w, 0.55f * w)
                quadraticTo(0.55f * w, 0.545f * w, 0.6f * w, 0.55f * w)
                quadraticTo(0.57f * w, 0.51f * w, 0.5f * w, 0.535f * w)
                close()
            }
            drawPath(m, hair)
        }
        "Bindi" -> drawCircle(Color(0xFFE8292F), radius = 0.016f * w, center = o(0.5f, 0.375f))
        "Earrings" -> for (x in listOf(0.275f, 0.725f)) drawCircle(Color(0xFFFFC83D), radius = 0.02f * w, center = o(x, 0.535f))
        "Headphones" -> {
            val band = Color(0xFF22252E)
            drawArc(band, 180f, 180f, false, topLeft = o(0.24f, 0.13f), size = sz(0.52f, 0.62f), style = Stroke(w * 0.045f, cap = StrokeCap.Round))
            for (x in listOf(0.235f, 0.765f)) {
                drawRoundRect(band, topLeft = o(x - 0.05f, 0.4f), size = sz(0.1f, 0.16f), cornerRadius = CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFF39D0FF), topLeft = o(x - 0.03f, 0.43f), size = sz(0.06f, 0.1f), cornerRadius = CornerRadius(w * 0.03f))
            }
        }
        "Cap" -> {
            val capColour = lerp(shirt, Color.Black, 0.1f)
            clipRect(bottom = 0.33f * w) { drawOval(capColour, topLeft = o(0.25f, 0.12f), size = sz(0.5f, 0.42f)) }
            drawRoundRect(lerp(capColour, Color.Black, 0.25f), topLeft = o(0.44f, 0.3f), size = sz(0.36f, 0.06f), cornerRadius = CornerRadius(w * 0.03f))
            drawCircle(lerp(capColour, Color.White, 0.3f), radius = 0.018f * w, center = o(0.5f, 0.13f))
        }
        "Crown" -> {
            val gold = Brush.verticalGradient(listOf(Color(0xFFFFE58A), Color(0xFFE0A100)), startY = 0.05f * w, endY = 0.24f * w)
            val crown = Path().apply {
                moveTo(0.33f * w, 0.24f * w); lineTo(0.31f * w, 0.09f * w); lineTo(0.41f * w, 0.16f * w)
                lineTo(0.5f * w, 0.05f * w); lineTo(0.59f * w, 0.16f * w); lineTo(0.69f * w, 0.09f * w)
                lineTo(0.67f * w, 0.24f * w); close()
            }
            drawPath(crown, gold)
            drawCircle(Color(0xFFE8292F), radius = 0.02f * w, center = o(0.5f, 0.19f))
        }
    }
}
