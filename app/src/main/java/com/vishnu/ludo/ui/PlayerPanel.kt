package com.vishnu.ludo.ui

import androidx.compose.animation.core.RepeatMode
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
    mirrored: Boolean,
    onRoll: () -> Unit,
) {
    val tone = Palette.of(player.color)
    val pulse by rememberInfiniteTransition(label = "panel").animateFloat(
        1f, 1.1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "p",
    )

    val avatar: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(tone.light, tone.base, tone.dark)))
                        .border(3.dp, if (isTurn) Palette.gold else Color.White.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (player.isBot) "🤖" else "😎", fontSize = 26.sp)
                }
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
            Text("🏠 $finishedTokens/4", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
        }
    }

    val diceBox: @Composable () -> Unit = {
        Box(
            Modifier
                .scale(if (canRoll && !rolling) pulse else 1f)
                .size(62.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isTurn) Brush.verticalGradient(listOf(tone.light, tone.dark))
                    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f)))
                )
                .border(2.dp, if (isTurn) Palette.gold else Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                .clickable(
                    enabled = canRoll,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onRoll,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isTurn) Dice(face = diceFace, rolling = rolling, modifier = Modifier.size(42.dp))
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (mirrored) { diceBox(); avatar() } else { avatar(); diceBox() }
    }
}
