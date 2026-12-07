package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Rewards

/**
 * 7-day login calendar. Claiming pays coins and advances the streak; missing a day resets it.
 */
@Composable
fun DailyRewardDialog(economy: EconomyStore, onClose: () -> Unit) {
    val state = remember(economy.dailyVersion) { economy.daily() }
    var claimed by remember { mutableIntStateOf(0) }
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f * appear.value.coerceIn(0f, 1f)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (claimed > 0 || !state.available) onClose() },
        contentAlignment = Alignment.Center,
    ) {
        if (claimed > 0) Confetti(Modifier.fillMaxSize())
        Column(
            Modifier
                .padding(22.dp)
                .graphicsLayer { scaleX = appear.value; scaleY = appear.value }
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF5B3BD6), Color(0xFF2A1C7A))))
                .border(2.dp, Palette.gold.copy(alpha = 0.6f), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(tr("DAILY REWARD"), color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 22.sp, letterSpacing = 2.sp)
            Text(tr("Come back every day · Day 7 is the big chest!"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))

            val today = state.dayIndex
            val rows = listOf(0..3, 4..6)
            rows.forEach { range ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    for (i in range) {
                        val done = i < today || (i == today && (!state.available || claimed > 0))
                        DayTile(i, Rewards.DAILY[i], isToday = i == today && state.available && claimed == 0, done = done, big = i == 6, modifier = Modifier.weight(if (i == 6) 2.1f else 1f))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            when {
                claimed > 0 -> {
                    ClaimedBanner(claimed)
                    Spacer(Modifier.height(12.dp))
                    GoldButton("AWESOME!", onClose)
                }
                state.available -> GoldButton("CLAIM ${formatCoins(state.coins)}") { claimed = economy.claimDaily() }
                else -> {
                    Text(tr("Today's reward is collected.\nSee you tomorrow!"), color = Color.White, textAlign = TextAlign.Center, fontSize = 15.sp)
                    Spacer(Modifier.height(12.dp))
                    GoldButton("OK", onClose)
                }
            }
        }
    }
}

@Composable
private fun DayTile(index: Int, coins: Int, isToday: Boolean, done: Boolean, big: Boolean, modifier: Modifier) {
    val pulse by rememberInfiniteTransition(label = "today").animateFloat(
        1f, 1.07f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p",
    )
    Column(
        modifier
            .graphicsLayer { val k = if (isToday) pulse else 1f; scaleX = k; scaleY = k }
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    isToday -> Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold))
                    done -> Brush.verticalGradient(listOf(Color(0xFF2BC07E), Color(0xFF0D6B2C)))
                    else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f)))
                }
            )
            .border(if (isToday) 2.dp else 0.dp, Color.White, RoundedCornerShape(16.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(tr("DAY {0}", index + 1), fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (isToday) Palette.ink else Color.White.copy(alpha = 0.8f))
        Box(Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            if (big) Text("🎁", fontSize = 30.sp) else Coin(if (isToday) 28.dp else 24.dp)
            if (done) Text("✓", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        Text(formatCoins(coins), fontSize = 12.sp, fontWeight = FontWeight.Black, color = if (isToday) Palette.ink else Color.White)
    }
}

@Composable
private fun ClaimedBanner(amount: Int) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow)) }
    val spin by rememberInfiniteTransition(label = "claimSpin").animateFloat(0f, 1f, infiniteRepeatable(tween(1400)), label = "s")
    Row(
        Modifier.fillMaxWidth().graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Coin(40.dp, spin = spin)
        Spacer(Modifier.padding(4.dp))
        Text("+${formatCoins(amount)}", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 34.sp)
    }
}
