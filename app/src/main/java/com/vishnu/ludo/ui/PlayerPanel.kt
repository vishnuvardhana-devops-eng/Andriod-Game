package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Player

/**
 * Avatar + dice box for one seat. Mirrors itself on the right-hand side of the screen.
 * The dice only appears (and pulses) for the player whose turn it is.
 */
@Composable
fun PlayerPanel(
    player: Player,
    isTurn: Boolean,
    rank: Int?,
    diceFace: Int,
    rolling: Boolean,
    canRoll: Boolean,
    finishedTokens: Int,
    pawnsToWin: Int,
    mirrored: Boolean,
    onRoll: () -> Unit,
    turnSerial: Int = 0,
    onTimeout: () -> Unit = {},
    turnSeconds: Int = TURN_SECONDS,
    /** The local player's bought avatar frame (null for everyone else). */
    frame: AvatarFrame? = null,
) {
    val framed = frame != null && frame.kind != FrameKind.NONE
    // Turn timer: a ring that drains around the avatar. Runs out -> the game plays for you.
    val timer = remember { Animatable(1f) }
    LaunchedEffect(turnSerial, isTurn) {
        timer.snapTo(1f)
        if (isTurn) {
            timer.animateTo(0f, tween(turnSeconds * 1000, easing = LinearEasing))
            if (!player.isBot) onTimeout()
        }
    }
    val tone = Palette.of(player.color)
    val pulse by rememberInfiniteTransition(label = "panel").animateFloat(
        1f, 1.1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "p",
    )

    val avatar: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                if (isTurn) {
                    val left = timer.value
                    val ringColor = lerp(Palette.red.base, Palette.green.light, left.coerceIn(0f, 1f))
                    Canvas(Modifier.size(if (framed) 80.dp else 66.dp)) {
                        drawCircle(Color.Black.copy(alpha = 0.35f), style = Stroke(5.dp.toPx()))
                        drawArc(
                            ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * left,
                            useCenter = false,
                            style = Stroke(5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
                val face: @Composable () -> Unit = {
                    PlayerAvatar(
                        player,
                        if (framed) 52.dp else 56.dp,
                        Modifier.border(if (isTurn && !framed) 3.dp else 0.dp, Palette.gold, CircleShape),
                        thinking = isTurn && player.isBot && !rolling,
                        happy = rank == 1 || (isTurn && diceFace == 6 && !rolling),
                    )
                }
                if (framed) Framed(frame!!, 52.dp) { face() } else face()
                if (rank != null) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Palette.gold),
                        contentAlignment = Alignment.Center,
                    ) { Text("$rank", color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 12.sp) }
                }
            }
            Text(
                player.name,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(76.dp).padding(top = 2.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text("🏠 $finishedTokens/$pawnsToWin", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
        }
    }

    // Squash-and-stretch "thud" when the dice lands.
    val land = remember { Animatable(1f) }
    var wasRolling by remember { mutableStateOf(false) }
    LaunchedEffect(rolling) {
        if (wasRolling && !rolling) {
            land.snapTo(1.12f)
            land.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
        }
        wasRolling = rolling
    }

    val diceBox: @Composable () -> Unit = {
        Box(
            Modifier
                .scale(if (canRoll && !rolling) pulse else land.value)
                .then(
                    if (isTurn) Modifier.shadow(14.dp, RoundedCornerShape(16.dp), ambientColor = tone.base, spotColor = tone.light)
                    else Modifier
                )
                .size(68.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isTurn) Brush.verticalGradient(listOf(tone.light, tone.dark))
                    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f)))
                )
                .border(
                    if (isTurn && diceFace == 6 && !rolling) 4.dp else 2.dp,
                    if (isTurn) Palette.gold else Color.White.copy(alpha = 0.15f),
                    RoundedCornerShape(16.dp),
                )
                .clickable(
                    enabled = canRoll,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onRoll,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isTurn) LudoDice(face = diceFace, rolling = rolling, modifier = Modifier.size(70.dp))
        }
    }

    val bounce by rememberInfiniteTransition(label = "hint").animateFloat(
        0f, 1f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "b",
    )
    val diceWithHint: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            diceBox()
            Text(
                tr("TAP"),
                color = Palette.gold.copy(alpha = if (canRoll && !rolling) 1f else 0f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 4.dp).graphicsLayer { translationY = -bounce * 6f },
            )
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (mirrored) { diceWithHint(); avatar() } else { avatar(); diceWithHint() }
    }
}
