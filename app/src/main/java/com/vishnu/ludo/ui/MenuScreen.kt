package com.vishnu.ludo.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.PlayerColor

private val BOT_NAMES = listOf("Aarav", "Diya", "Kabir")

@Composable
fun MenuScreen(soundOn: Boolean, onToggleSound: () -> Unit, onStart: (GameMode, List<Player>) -> Unit) {
    var mode by remember { mutableStateOf<GameMode?>(null) }
    var count by remember { mutableIntStateOf(4) }
    var myColor by remember { mutableStateOf(PlayerColor.RED) }

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                RoundIcon(if (soundOn) "🔊" else "🔇", onToggleSound)
            }
            Spacer(Modifier.weight(0.6f))
            Logo()
            Spacer(Modifier.weight(1f))

            val m = mode
            if (m == null) {
                MenuButton("PLAY VS COMPUTER", "🤖", Palette.green) { mode = GameMode.VS_COMPUTER; count = 4 }
                Spacer(Modifier.height(16.dp))
                MenuButton("PASS & PLAY", "👥", Palette.blue) { mode = GameMode.PASS_AND_PLAY; count = 4 }
            } else {
                Setup(
                    mode = m,
                    count = count,
                    onCount = { count = it },
                    myColor = myColor,
                    onColor = { myColor = it },
                    onBack = { mode = null },
                    onStart = { onStart(m, buildPlayers(m, count, myColor)) },
                )
            }
            Spacer(Modifier.weight(1f))
            Text("v0.2 · Made in India 🇮🇳", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
        }
    }
}

/** Seats in clockwise order. Two-player games use opposite corners, like the classic board. */
fun buildPlayers(mode: GameMode, count: Int, myColor: PlayerColor): List<Player> {
    val all = PlayerColor.entries
    val seats: List<PlayerColor> = if (mode == GameMode.VS_COMPUTER) {
        val i = all.indexOf(myColor)
        when (count) {
            2 -> listOf(myColor, all[(i + 2) % 4])
            3 -> listOf(myColor, all[(i + 1) % 4], all[(i + 2) % 4])
            else -> all
        }
    } else {
        when (count) {
            2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
            3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
            else -> all
        }
    }
    var bot = 0
    var human = 0
    return all.filter { it in seats }.map { c ->
        if (mode == GameMode.VS_COMPUTER) {
            if (c == myColor) Player(c, "You", isBot = false) else Player(c, BOT_NAMES[bot++], isBot = true)
        } else {
            Player(c, "Player ${++human}", isBot = false)
        }
    }
}

@Composable
private fun Logo() {
    val wobble by rememberInfiniteTransition(label = "logo").animateFloat(-6f, 6f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "w")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LogoArt(wobble)
        Spacer(Modifier.height(24.dp))
        Row {
            val letters = listOf("L" to Palette.red, "U" to Palette.green, "D" to Palette.yellow, "O" to Palette.blue)
            letters.forEachIndexed { i, (ch, tone) ->
                Text(
                    ch,
                    modifier = Modifier.rotate(if (i % 2 == 0) wobble * 0.5f else -wobble * 0.5f),
                    style = TextStyle(
                        color = tone.base,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(tone.dark, Offset(0f, 8f), 0f),
                    ),
                )
            }
        }
        Text(
            "MASTI",
            style = TextStyle(
                color = Palette.gold,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 10.sp,
                shadow = Shadow(Palette.goldDark, Offset(0f, 5f), 0f),
            ),
        )
    }
}

/** Hero art: a big tilted dice surrounded by the four coloured pawns. */
@Composable
private fun LogoArt(wobble: Float) {
    val float by rememberInfiniteTransition(label = "float").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "f",
    )
    Box(Modifier.size(260.dp, 150.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.size(260.dp, 150.dp)) {
            val u = size.height / 3.2f
            val tones = listOf(Palette.red, Palette.green, Palette.yellow, Palette.blue)
            val xs = listOf(0.06f, 0.24f, 0.76f, 0.94f)
            tones.forEachIndexed { i, tone ->
                val bob = (if (i % 2 == 0) float else 1 - float) * u * 0.25f
                drawPawn(
                    Offset(size.width * xs[i], size.height * (if (i == 1 || i == 2) 0.7f else 0.92f)),
                    u, tone, scale = if (i == 1 || i == 2) 1.0f else 1.25f, lift = bob,
                )
            }
        }
        Dice(
            face = 6,
            rolling = false,
            modifier = Modifier
                .size(84.dp)
                .rotate(-14f + wobble)
                .padding(bottom = (float * 10).dp),
        )
    }
}

@Composable
private fun MenuButton(label: String, icon: String, tone: Tone, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(tone.dark)
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(tone.light, tone.base)))
            .shine()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 26.sp)
            Spacer(Modifier.size(12.dp))
            Text(label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
    }
}

@Composable
fun GoldButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.goldDark)
            .padding(bottom = 5.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)))
            .shine()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Palette.ink, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp) }
}

@Composable
private fun Setup(
    mode: GameMode,
    count: Int,
    onCount: (Int) -> Unit,
    myColor: PlayerColor,
    onColor: (PlayerColor) -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (mode == GameMode.VS_COMPUTER) "VS COMPUTER" else "PASS & PLAY",
            color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(16.dp))
        Text("Players", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (n in 2..4) {
                val selected = n == count
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) Palette.gold else Color.White.copy(alpha = 0.1f))
                        .clickable { onCount(n) },
                    contentAlignment = Alignment.Center,
                ) { Text("$n", color = if (selected) Palette.ink else Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black) }
            }
        }
        if (mode == GameMode.VS_COMPUTER) {
            Spacer(Modifier.height(18.dp))
            Text("Your colour", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (c in PlayerColor.entries) {
                    val tone = Palette.of(c)
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(tone.light, tone.base, tone.dark)))
                            .border(if (c == myColor) 4.dp else 0.dp, Color.White, CircleShape)
                            .clickable { onColor(c) },
                        contentAlignment = Alignment.Center,
                    ) { if (c == myColor) Text("✓", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black) }
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        GoldButton("START", onStart)
        Spacer(Modifier.height(6.dp))
        Text(
            "Back",
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}
