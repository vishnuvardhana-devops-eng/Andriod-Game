package com.vishnu.ludo.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat

/** A minted 3D gold coin with a rim and an embossed star. [spin] in 0..1 flips it around its vertical axis. */
@Composable
fun Coin(size: Dp, modifier: Modifier = Modifier, spin: Float = 0f) {
    Canvas(modifier.size(size).graphicsLayer { rotationY = spin * 360f; cameraDistance = 12f * density }) {
        val r = this.size.minDimension / 2
        val c = Offset(r, r)
        drawCircle(Color(0xFF8A5A00), radius = r, center = c + Offset(0f, r * 0.08f))
        drawCircle(Brush.linearGradient(listOf(Color(0xFFFFF0A0), Color(0xFFFFC83D), Color(0xFFD4890A)), start = Offset.Zero, end = Offset(2 * r, 2 * r)), radius = r * 0.96f, center = c)
        drawCircle(Brush.linearGradient(listOf(Color(0xFFD4890A), Color(0xFFFFE27A)), start = Offset.Zero, end = Offset(2 * r, 2 * r)), radius = r * 0.72f, center = c)
        drawCircle(Color(0x66FFFFFF), radius = r * 0.72f, center = c, style = Stroke(r * 0.06f))
        drawPath(starPath(c + Offset(0f, r * 0.04f), r * 0.45f, r * 0.2f), Color(0xFFB36F00))
        drawPath(starPath(c, r * 0.45f, r * 0.2f), Brush.linearGradient(listOf(Color(0xFFFFFBE0), Color(0xFFFFD45E)), start = c - Offset(r, r), end = c + Offset(r, r)))
        drawOval(Color.White.copy(alpha = 0.55f), topLeft = Offset(r * 0.35f, r * 0.2f), size = Size(r * 0.5f, r * 0.22f))
    }
}

fun formatCoins(n: Int): String = NumberFormat.getIntegerInstance().format(n)

/** Coin balance pill with an animated count and a gently spinning coin. */
@Composable
fun CoinPill(coins: Int, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val shown by animateIntAsState(coins, tween(900), label = "coins")
    val spin by rememberInfiniteTransition(label = "coinSpin").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3200), RepeatMode.Restart), label = "s",
    )
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.verticalGradient(listOf(Color(0xFF3A2A8C), Color(0xFF221866))))
            .border(1.5.dp, Palette.gold.copy(alpha = 0.6f), RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Coin(26.dp, spin = if (spin < 0.25f) spin * 4f else 0f)
        Spacer(Modifier.width(6.dp))
        Text(formatCoins(shown), color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
        Spacer(Modifier.width(6.dp))
        if (onClick != null) {
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(Color(0xFF6BE08F), Color(0xFF1EA84B)))),
                contentAlignment = Alignment.Center,
            ) { Text("+", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp) }
        }
    }
}
