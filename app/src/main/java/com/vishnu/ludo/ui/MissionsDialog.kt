package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Missions

private fun Missions.Kind.emoji(): String = when (this) {
    Missions.Kind.PLAY -> "🎲"
    Missions.Kind.WIN -> "🏆"
    Missions.Kind.CAPTURE -> "⚔️"
    Missions.Kind.PAWNS_HOME -> "🏠"
    Missions.Kind.WIN_QUICK -> "⚡"
    Missions.Kind.WIN_BIG_TABLE -> "👑"
    Missions.Kind.PLAY_ONLINE -> "🌐"
    Missions.Kind.TOP_TWO -> "🥈"
    Missions.Kind.ROLL_SIXES -> "🎯"
    Missions.Kind.FLAWLESS_WIN -> "🛡️"
    Missions.Kind.BIG_CAPTURE -> "💥"
    Missions.Kind.WIN_CLASSIC -> "🏅"
    Missions.Kind.PLAY_QUICK -> "⏱️"
    Missions.Kind.WIN_STREAK -> "🔥"
    Missions.Kind.LUCKY_SPIN -> "🎡"
    Missions.Kind.SHOP_BUY -> "🛍️"
}

private fun Missions.Kind.jewel(): Jewel = when (this) {
    Missions.Kind.PLAY, Missions.Kind.PAWNS_HOME -> Jewel.SAPPHIRE
    Missions.Kind.WIN, Missions.Kind.WIN_BIG_TABLE -> Jewel.AMBER
    Missions.Kind.CAPTURE -> Jewel.RUBY
    Missions.Kind.WIN_QUICK, Missions.Kind.TOP_TWO -> Jewel.AMETHYST
    Missions.Kind.PLAY_ONLINE, Missions.Kind.LUCKY_SPIN -> Jewel.EMERALD
    Missions.Kind.ROLL_SIXES, Missions.Kind.PLAY_QUICK -> Jewel.SAPPHIRE
    Missions.Kind.FLAWLESS_WIN, Missions.Kind.WIN_CLASSIC -> Jewel.AMBER
    Missions.Kind.BIG_CAPTURE, Missions.Kind.WIN_STREAK -> Jewel.RUBY
    Missions.Kind.SHOP_BUY -> Jewel.AMETHYST
}

/** Today's three missions with progress bars, coin rewards and the bonus chest for finishing all of them. */
@Composable
fun MissionsDialog(economy: EconomyStore, onClose: () -> Unit, onFx: (Fx) -> Unit = {}, onWatchAd: ((onGranted: () -> Unit) -> Unit)? = null) {
    val list = remember(economy.extrasVersion) { economy.missions() }
    val chestReady = remember(economy.extrasVersion) { economy.chestReady() }
    val chestOpened = remember(economy.extrasVersion) { economy.chestClaimed() }
    var lastPaid by remember { mutableIntStateOf(0) }
    var doubledFor by remember { mutableIntStateOf(-1) }
    var celebrate by remember { mutableIntStateOf(0) }
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f * appear.value.coerceIn(0f, 1f)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        if (celebrate > 0) androidx.compose.runtime.key(celebrate) { Confetti(Modifier.fillMaxSize()) }
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
                .graphicsLayer { scaleX = appear.value; scaleY = appear.value }
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF5B3BD6), Color(0xFF2A1C7A), Color(0xFF1A1250))))
                .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        tr("DAILY MISSIONS"),
                        style = TextStyle(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFF6D0), Palette.gold, Palette.goldDark)),
                            fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp,
                            shadow = Shadow(Color(0xAA1A0A40), Offset(0f, 4f), 2f),
                        ),
                    )
                    NextResetText(tr("New missions in"))
                }
                Box(Modifier.align(Alignment.TopEnd)) { CloseButton(onClose) }
            }
            Spacer(Modifier.height(14.dp))
            list.forEachIndexed { i, st ->
                MissionCard(st) {
                    val paid = economy.claimMission(i)
                    if (paid > 0) { lastPaid = paid; celebrate++; onFx(Fx.HOME) }
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(4.dp))
            ChestPanel(
                done = list.count { it.claimed },
                total = list.size,
                ready = chestReady,
                opened = chestOpened,
            ) {
                val paid = economy.claimChest()
                if (paid > 0) { lastPaid = paid; celebrate++; onFx(Fx.WIN) }
            }
            if (lastPaid > 0) {
                Spacer(Modifier.height(10.dp))
                androidx.compose.runtime.key(celebrate) { PaidBanner(lastPaid) }
                // Offer to double the reward just collected, once per claim.
                if (onWatchAd != null && doubledFor != celebrate) {
                    Spacer(Modifier.height(8.dp))
                    val claim = celebrate
                    val amount = lastPaid
                    VideoButton(tr("x2 WITH VIDEO"), "+${formatCoins(amount)} more") {
                        onWatchAd { economy.add(amount); doubledFor = claim; onFx(Fx.WIN) }
                    }
                } else if (doubledFor == celebrate) {
                    Text("Doubled!", color = Color(0xFF8BF0A9), fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun MissionCard(st: EconomyStore.MissionStatus, onClaim: () -> Unit) {
    val m = st.mission
    val jewel = m.kind.jewel()
    val fraction by animateFloatAsState(st.progress.toFloat() / m.target, tween(900), label = "bar")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (st.claimable) Brush.horizontalGradient(listOf(Palette.gold.copy(alpha = 0.32f), Palette.gold.copy(alpha = 0.12f)))
                else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.06f)))
            )
            .border(1.5.dp, if (st.claimable) Palette.gold else Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark)))
                .padding(4.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(jewel.light, jewel.deep))),
            contentAlignment = Alignment.Center,
        ) { Text(m.kind.emoji(), fontSize = 22.sp) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            FitText(Strings.missionTitle(LocalLanguage.current, m), style = TextStyle(color = Color.White, fontWeight = FontWeight.Black), maxSize = 15.sp, minSize = 11.sp)
            Text(tr(m.hint), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(Brush.verticalGradient(if (st.done) listOf(Color(0xFF8BF0A9), Color(0xFF1EA84B)) else listOf(jewel.light, jewel.deep)))
                        .shine(),
                )
                Text("${st.progress}/${m.target}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black,
                    style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1.5f), 2f)))
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.width(78.dp), contentAlignment = Alignment.Center) {
            when {
                st.claimed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF1EA84B)), contentAlignment = Alignment.Center) {
                        Text("✓", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                    Text(tr("DONE"), color = Color(0xFF8BF0A9), fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                st.claimable -> {
                    val pulse by rememberInfiniteTransition(label = "claim").animateFloat(
                        1f, 1.08f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "p",
                    )
                    Box(Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse }) {
                        SmallButton(tr("CLAIM"), m.reward, onClaim)
                    }
                }
                else -> Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Coin(18.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(formatCoins(m.reward), color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SmallButton(label: String, coins: Int, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF8A5A00))
            .padding(bottom = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Coin(12.dp)
            Spacer(Modifier.width(3.dp))
            Text(formatCoins(coins), color = Palette.ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ChestPanel(done: Int, total: Int, ready: Boolean, opened: Boolean, onOpen: () -> Unit) {
    val bounce by rememberInfiniteTransition(label = "chest").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF3A1E6E), Color(0xFF241252))))
            .border(1.5.dp, Palette.gold.copy(alpha = if (ready) 1f else 0.4f), RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Chest(
            open = opened,
            size = 64.dp,
            modifier = Modifier.graphicsLayer {
                if (ready) { rotationZ = bounce * 6f; translationY = -kotlin.math.abs(bounce) * 6f }
            },
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (opened) tr("Chest opened!") else tr("BONUS CHEST"), color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 16.sp)
            Text(
                if (opened) "Come back tomorrow for new missions" else "Collect all $total missions to open it",
                color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until total) {
                    Box(
                        Modifier.size(width = 26.dp, height = 8.dp).clip(RoundedCornerShape(50))
                            .background(if (i < done) Palette.gold else Color.White.copy(alpha = 0.18f)),
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        if (ready) SmallButton(tr("OPEN"), Missions.CHEST_REWARD, onOpen)
        else if (!opened) Row(verticalAlignment = Alignment.CenterVertically) {
            Coin(18.dp)
            Spacer(Modifier.width(4.dp))
            Text(formatCoins(Missions.CHEST_REWARD), color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
    }
}

/** A drawn treasure chest: wooden body, gold bands and lock; [open] lifts the lid to show the coins. */
@Composable
fun Chest(open: Boolean, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val wood = Brush.verticalGradient(listOf(Color(0xFFB86B2B), Color(0xFF7A3E12)))
        val gold = Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark))
        // Glow.
        drawCircle(Brush.radialGradient(listOf(Palette.gold.copy(alpha = 0.45f), Color.Transparent)), radius = w * 0.5f, center = Offset(w / 2, w * 0.55f))
        // Body.
        drawRoundRect(Color.Black.copy(alpha = 0.3f), topLeft = Offset(w * 0.1f, w * 0.48f), size = Size(w * 0.8f, w * 0.44f), cornerRadius = CornerRadius(w * 0.06f))
        drawRoundRect(wood, topLeft = Offset(w * 0.1f, w * 0.44f), size = Size(w * 0.8f, w * 0.44f), cornerRadius = CornerRadius(w * 0.06f))
        if (open) {
            // Coins spilling over the rim, lid tipped back.
            for ((dx, dy) in listOf(0.3f to 0.42f, 0.45f to 0.38f, 0.6f to 0.41f, 0.38f to 0.46f, 0.53f to 0.45f, 0.68f to 0.46f)) {
                drawCircle(Color(0xFF8A5A00), radius = w * 0.075f, center = Offset(w * dx, w * dy + w * 0.01f))
                drawCircle(gold, radius = w * 0.07f, center = Offset(w * dx, w * dy))
            }
            drawRoundRect(wood, topLeft = Offset(w * 0.12f, w * 0.1f), size = Size(w * 0.76f, w * 0.22f), cornerRadius = CornerRadius(w * 0.08f))
            drawRect(gold, topLeft = Offset(w * 0.12f, w * 0.27f), size = Size(w * 0.76f, w * 0.05f))
        } else {
            // Domed lid.
            drawRoundRect(wood, topLeft = Offset(w * 0.1f, w * 0.18f), size = Size(w * 0.8f, w * 0.32f), cornerRadius = CornerRadius(w * 0.16f, w * 0.14f))
            drawRect(gold, topLeft = Offset(w * 0.1f, w * 0.44f), size = Size(w * 0.8f, w * 0.06f))
        }
        // Bands and the lock.
        drawRect(gold, topLeft = Offset(w * 0.22f, w * 0.44f), size = Size(w * 0.07f, w * 0.44f))
        drawRect(gold, topLeft = Offset(w * 0.71f, w * 0.44f), size = Size(w * 0.07f, w * 0.44f))
        drawRoundRect(gold, topLeft = Offset(w * 0.42f, w * 0.46f), size = Size(w * 0.16f, w * 0.18f), cornerRadius = CornerRadius(w * 0.03f))
        drawCircle(Color(0xFF5A2E00), radius = w * 0.025f, center = Offset(w * 0.5f, w * 0.54f))
        // Sparkle.
        drawCircle(Color.White.copy(alpha = 0.7f), radius = w * 0.03f, center = Offset(w * 0.22f, w * 0.26f))
    }
}

@Composable
private fun PaidBanner(amount: Int) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow)) }
    Row(
        Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Coin(30.dp)
        Spacer(Modifier.width(6.dp))
        Text("+${formatCoins(amount)}", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 26.sp)
    }
}
