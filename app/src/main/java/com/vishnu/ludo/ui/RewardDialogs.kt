package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Levels

/** The purple-and-gold card every reward dialog uses, popping in over a dim backdrop. */
@Composable
fun GameDialog(
    title: String,
    onClose: (() -> Unit)?,
    celebrate: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f * appear.value.coerceIn(0f, 1f)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        if (celebrate) Confetti(Modifier.fillMaxSize())
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .graphicsLayer { scaleX = appear.value; scaleY = appear.value }
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF5B3BD6), Color(0xFF2A1C7A), Color(0xFF1A1250))))
                .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth()) {
                Text(
                    title,
                    style = TextStyle(
                        brush = Brush.verticalGradient(listOf(Color(0xFFFFF6D0), Palette.gold, Palette.goldDark)),
                        fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp,
                        shadow = Shadow(Color(0xAA1A0A40), Offset(0f, 4f), 2f),
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 36.dp),
                )
                if (onClose != null) Box(Modifier.align(Alignment.TopEnd)) { CloseButton(onClose) }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

/** Green "watch a video" button with a sub-line. */
@Composable
fun VideoButton(label: String, sub: String?, onClick: () -> Unit) {
    PressableButton(
        onClick = onClick,
        depth = Color(0xFF054A24),
        face = Brush.verticalGradient(listOf(Color(0xFF6BE08F), Color(0xFF0E8A45))),
        height = 58.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameIconView(GameIcon.VIDEO, 22.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                if (sub != null) Text(sub, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }
    }
}

/** Level-up celebration: a spinning sunburst behind the new level badge, and the coins it pays. */
@Composable
fun LevelUpDialog(level: Int, coins: Int, onClose: () -> Unit) {
    val rank = Levels.rankFor(level)
    val spin by rememberInfiniteTransition(label = "lvl").animateFloat(0f, 360f, infiniteRepeatable(tween(8000), RepeatMode.Restart), label = "s")
    val pop = remember { Animatable(0.2f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)) }
    GameDialog(tr("Level up!").uppercase(), onClose, celebrate = true) {
        Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                rotate(spin) {
                    for (i in 0 until 14) rotate(i * 360f / 14) {
                        drawRect(
                            Brush.verticalGradient(listOf(Palette.gold.copy(alpha = 0.5f), Color.Transparent)),
                            topLeft = Offset(size.width / 2 - 7.dp.toPx(), 0f),
                            size = androidx.compose.ui.geometry.Size(14.dp.toPx(), size.height / 2),
                        )
                    }
                }
            }
            LevelBadge(level, 110.dp, Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
        }
        Text("${rank.emoji} ${rank.title}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Coin(32.dp)
            Spacer(Modifier.width(8.dp))
            Text("+${formatCoins(coins)}", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 28.sp)
        }
        val unlocked = com.vishnu.ludo.game.Tables.ALL.firstOrNull { it.unlockLevel == level }
        if (unlocked != null) {
            Spacer(Modifier.height(6.dp))
            Text("🔓 ${unlocked.name} table unlocked!", color = Color(0xFF8BF0A9), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Spacer(Modifier.height(14.dp))
        GoldButton("AWESOME!", onClose)
    }
}

/** Hexagon badge with the level number, coloured by rank. */
@Composable
fun LevelBadge(level: Int, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val rank = Levels.rankFor(level)
    val (light, dark) = when (rank) {
        Levels.Rank.BRONZE -> Color(0xFFF0B27A) to Color(0xFF8A4A16)
        Levels.Rank.SILVER -> Color(0xFFF2F4F8) to Color(0xFF7D8696)
        Levels.Rank.GOLD -> Color(0xFFFFF1A8) to Color(0xFFC98A00)
        Levels.Rank.PLATINUM -> Color(0xFFBFFBFF) to Color(0xFF2C8FA6)
        Levels.Rank.DIAMOND -> Color(0xFFD9C8FF) to Color(0xFF5B2FD6)
        Levels.Rank.LEGEND -> Color(0xFFFF9AA8) to Color(0xFFB3122A)
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            val c = Offset(this.size.width / 2, this.size.height / 2)
            fun hex(radius: Float) = androidx.compose.ui.graphics.Path().apply {
                for (i in 0 until 6) {
                    val a = Math.toRadians(60.0 * i - 90)
                    val p = c + Offset((Math.cos(a) * radius).toFloat(), (Math.sin(a) * radius).toFloat())
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(hex(r), Color.Black.copy(alpha = 0.3f))
            drawPath(hex(r * 0.96f), Brush.linearGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark), start = c - Offset(r, r), end = c + Offset(r, r)))
            drawPath(hex(r * 0.8f), Brush.radialGradient(listOf(light, dark), center = c - Offset(r * 0.2f, r * 0.3f), radius = r))
            drawPath(hex(r * 0.8f), Color.White.copy(alpha = 0.15f), style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.04f))
        }
        Text(
            "$level",
            style = TextStyle(
                color = Color.White, fontWeight = FontWeight.Black, fontSize = (size.value * 0.36f).sp,
                shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 4f), 3f),
            ),
        )
    }
}

/**
 * Not enough coins for a table: offer coins for a video, or a cheaper table.
 * [onWatch] is null when no video can be shown right now.
 */
@Composable
fun CoinRescueDialog(need: Int, have: Int, rescueCoins: Int, onWatch: (() -> Unit)?, onShop: () -> Unit, onClose: () -> Unit) {
    GameDialog(tr("Not enough coins").uppercase(), onClose) {
        Text("🪙", fontSize = 56.sp)
        Text(
            "This table needs ${formatCoins(need)} coins.\nYou have ${formatCoins(have)}.",
            color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(14.dp))
        if (onWatch != null) {
            VideoButton("GET ${formatCoins(rescueCoins)} COINS", "Watch a short video", onWatch)
            Spacer(Modifier.height(10.dp))
        }
        Text(
            "Or play a cheaper table · earn coins from missions, the Lucky Spin and the free chest",
            color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Open the Shop",
            color = Palette.gold, fontWeight = FontWeight.Black,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onShop).padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/**
 * The free chest: opens every 4 hours. When it's ready it opens for free (or doubled with a video);
 * while it refills a video opens it straight away. [onWatchAd] is null when no video can be shown.
 */
@Composable
fun FreeChestDialog(
    economy: EconomyStore,
    onClose: () -> Unit,
    onFx: (Fx) -> Unit = {},
    onWatchAd: ((onGranted: () -> Unit) -> Unit)?,
) {
    var now by androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(1000); now = System.currentTimeMillis() } }
    var paid by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var doubled by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val ready = economy.freeChestReady(now)
    val bounce by rememberInfiniteTransition(label = "fc").animateFloat(-1f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b")
    val shake = ready && paid == 0 && !LocalLowGraphics.current
    GameDialog(tr("FREE CHEST"), onClose, celebrate = paid > 0) {
        Chest(
            open = paid > 0,
            size = 130.dp,
            modifier = Modifier.graphicsLayer { if (shake) { rotationZ = bounce * 5f; translationY = -kotlin.math.abs(bounce) * 8f } },
        )
        Spacer(Modifier.height(8.dp))
        when {
            paid > 0 -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Coin(32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("+${formatCoins(paid)}", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 30.sp)
                }
                Spacer(Modifier.height(12.dp))
                if (!doubled && onWatchAd != null) {
                    VideoButton(tr("x2 WITH VIDEO"), "+${formatCoins(paid)} more") {
                        onWatchAd { economy.add(paid); doubled = true; onFx(Fx.WIN) }
                    }
                    Spacer(Modifier.height(8.dp))
                } else if (doubled) {
                    Text("Doubled! +${formatCoins(paid)} extra", color = Color(0xFF8BF0A9), fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                }
                GoldButton("OK", onClose)
            }
            ready -> {
                Text(tr("Ready to open!"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(12.dp))
                GoldButton(tr("OPEN")) {
                    paid = economy.openFreeChest()
                    if (paid > 0) onFx(Fx.HOME)
                }
            }
            else -> {
                val left = (economy.freeChestAt - now).coerceAtLeast(0) / 1000
                Text(
                    tr("Opens in") + " %dh %02dm %02ds".format(left / 3600, (left % 3600) / 60, left % 60),
                    color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 16.sp,
                )
                Spacer(Modifier.height(12.dp))
                if (onWatchAd != null) {
                    VideoButton(tr("OPEN NOW"), "Watch a short video") {
                        onWatchAd { paid = economy.openFreeChest(skipWait = true); onFx(Fx.HOME) }
                    }
                } else {
                    GoldButton("OK", onClose)
                }
            }
        }
    }
}
