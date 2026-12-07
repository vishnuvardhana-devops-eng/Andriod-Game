package com.vishnu.ludo.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

/** A reaction shown over a player's panel for a few seconds. [key] is "e:<emoji>" or "p:<phrase index>". */
data class Reaction(val id: Long, val key: String)

/** Emojis and quick-chat phrases. Phrases are sent as numbers and shown in each reader's own language. */
object Reactions {
    val EMOJIS = listOf("😂", "😎", "🔥", "👏", "😭", "😡", "🙏", "😴", "❤️", "🤣", "😱", "🥳")
    val PHRASES = listOf(
        "Well played!", "Hurry up!", "Nice move", "Oops!", "Good luck", "Not again!",
        "Thank you", "Wow!", "Revenge time 😈", "One more game?",
    )

    /** Seconds a reaction stays up. */
    const val SHOW_MS = 3_200L

    /** Minimum gap between two reactions from the same player. */
    const val COOLDOWN_MS = 1_500L

    fun isValid(key: String): Boolean = when {
        key.startsWith("e:") -> key.removePrefix("e:") in EMOJIS
        key.startsWith("p:") -> key.removePrefix("p:").toIntOrNull() in PHRASES.indices
        else -> false
    }
}

/** The pop-up over a player's panel: a big bouncing emoji, or a speech bubble with a phrase. */
@androidx.compose.runtime.Composable
fun ReactionBubble(r: Reaction, below: Boolean, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val pop = androidx.compose.runtime.remember(r.id) { androidx.compose.animation.core.Animatable(0f) }
    var visible by androidx.compose.runtime.remember(r.id) { androidx.compose.runtime.mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(r.id) {
        pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium))
        kotlinx.coroutines.delay(Reactions.SHOW_MS)
        pop.animateTo(0f, androidx.compose.animation.core.tween(220))
        visible = false
    }
    if (!visible) return
    val float by androidx.compose.animation.core.rememberInfiniteTransition(label = "rx").animateFloat(
        -1f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(500), androidx.compose.animation.core.RepeatMode.Reverse), label = "f",
    )
    val emoji = r.key.startsWith("e:")
    androidx.compose.foundation.layout.Box(
        modifier
            .androidx_zTop()
            .graphicsLayerCompat(pop.value, if (emoji) float * 4f else 0f),
    ) {
        if (emoji) {
            androidx.compose.material3.Text(r.key.removePrefix("e:"), fontSize = 40.sp)
        } else {
            val text = tr(Reactions.PHRASES[r.key.removePrefix("p:").toInt()])
            androidx.compose.material3.Text(
                text,
                color = Palette.ink,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                fontSize = 14.sp,
                maxLines = 1,
                modifier = androidx.compose.ui.Modifier
                    .androidx_shadowed()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

private fun androidx.compose.ui.Modifier.androidx_zTop() = this.then(androidx.compose.ui.Modifier.zIndex(5f))

private fun androidx.compose.ui.Modifier.graphicsLayerCompat(scale: Float, rot: Float) =
    this.graphicsLayer { scaleX = scale; scaleY = scale; alpha = scale.coerceIn(0f, 1f); rotationZ = rot; translationY = rot * 1.5f }

private fun androidx.compose.ui.Modifier.androidx_shadowed() = this
    .shadow(6.dp, RoundedCornerShape(16.dp))
    .clip(RoundedCornerShape(16.dp))
    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF1ECFF))))
    .border(2.dp, Palette.gold, RoundedCornerShape(16.dp))

/** Grid of emojis and quick-chat phrases that slides up from the bottom of the game screen. */
@androidx.compose.runtime.Composable
fun ReactionPicker(onPick: (String) -> Unit, onClose: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier
            .fillMaxSize()
            .clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = androidx.compose.ui.Alignment.BottomCenter,
    ) {
        androidx.compose.foundation.layout.Column(
            androidx.compose.ui.Modifier
                .safeDrawingPadding()
                .padding(12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF5B3BD6), Color(0xFF2A1C7A))))
                .border(2.dp, Palette.gold.copy(alpha = 0.8f), RoundedCornerShape(26.dp))
                .clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}
                .padding(12.dp),
        ) {
            Reactions.EMOJIS.chunked(6).forEach { row ->
                androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                    row.forEach { e ->
                        androidx.compose.foundation.layout.Box(
                            androidx.compose.ui.Modifier.size(48.dp).clip(CircleShape).clickable { onPick("e:$e") },
                            contentAlignment = androidx.compose.ui.Alignment.Center,
                        ) { androidx.compose.material3.Text(e, fontSize = 28.sp) }
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(6.dp))
            Reactions.PHRASES.withIndex().chunked(2).forEach { row ->
                androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                    row.forEach { (i, p) ->
                        androidx.compose.material3.Text(
                            tr(p),
                            color = Color.White,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            modifier = androidx.compose.ui.Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { onPick("p:$i") }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }
    }
}
