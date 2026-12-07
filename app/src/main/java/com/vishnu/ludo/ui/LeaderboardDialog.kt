package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.online.Leaderboard

/** This week's top players: a podium for the first three, then the list, and the player's own place. */
@Composable
fun LeaderboardDialog(board: Leaderboard, myUid: String?, onClose: () -> Unit) {
    var entries by remember { mutableStateOf<List<Leaderboard.Entry>?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        entries = board.top()
        failed = entries == null
    }
    GameDialog(tr("WEEKLY LEADERBOARD"), onClose) {
        val left = Leaderboard.msUntilReset() / 1000
        Text(tr("Top 3 win coins every Monday"), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
        Text("Resets in %dd %02dh %02dm".format(left / 86400, (left % 86400) / 3600, (left % 3600) / 60), color = Palette.gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        val list = entries
        when {
            failed -> Text("Couldn't load the leaderboard. Check your internet.", color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
            list == null -> CircularProgressIndicator(color = Palette.gold)
            list.isEmpty() -> Text("No winners yet this week.\nWin online or at a coin table to get on the board!", color = Color.White, textAlign = TextAlign.Center)
            else -> {
                Podium(list.take(3))
                Spacer(Modifier.height(10.dp))
                list.drop(3).take(30).forEachIndexed { i, e -> Row(e, i + 4, e.uid == myUid) }
                val mine = list.indexOfFirst { it.uid == myUid }
                if (mine < 0) {
                    Text("Win online or at a coin table to join the board", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                } else if (mine >= 33) {
                    Spacer(Modifier.height(6.dp))
                    Row(list[mine], mine + 1, true)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("🥇", "🥈", "🥉").zip(Leaderboard.PRIZES).forEach { (m, p) ->
                Text("$m ${formatCoins(p)}", color = Palette.gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun Podium(top: List<Leaderboard.Entry>) {
    // Second, first, third, like a real podium.
    val order = listOfNotNull(top.getOrNull(1)?.let { it to 2 }, top.getOrNull(0)?.let { it to 1 }, top.getOrNull(2)?.let { it to 3 })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        order.forEach { (e, place) ->
            val rise = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(place * 120L)
                rise.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
            }
            val h = when (place) { 1 -> 86.dp; 2 -> 64.dp; else -> 50.dp }
            val tone = when (place) { 1 -> Palette.gold; 2 -> Color(0xFFD8DEE9); else -> Color(0xFFE0975A) }
            Column(Modifier.width(96.dp).graphicsLayer { translationY = (1 - rise.value) * 140f; alpha = rise.value.coerceIn(0f, 1f) }, horizontalAlignment = Alignment.CenterHorizontally) {
                if (place == 1) Text("👑", fontSize = 22.sp)
                AvatarImage(e.avatar, if (place == 1) 58.dp else 48.dp)
                Text(e.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${e.wins} wins", color = Palette.gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(h)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .background(Brush.verticalGradient(listOf(tone, tone.copy(alpha = 0.45f)))),
                    contentAlignment = Alignment.TopCenter,
                ) { Text("$place", color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 26.sp, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
    }
}

@Composable
private fun Row(e: Leaderboard.Entry, place: Int, me: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (me) Palette.gold.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.07f))
            .border(if (me) 1.5.dp else 0.dp, if (me) Palette.gold else Color.Transparent, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$place", color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Black, fontSize = 14.sp, modifier = Modifier.width(30.dp))
        AvatarImage(e.avatar, 32.dp)
        Spacer(Modifier.width(8.dp))
        Text(if (me) "${e.name} (you)" else e.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text("${e.wins} 🏆", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 14.sp)
    }
}
