package com.vishnu.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ShopTab(val label: String) { DICE("🎲 Dice"), BOARDS("🏁 Boards"), PAWNS("♟ Pawns"), FRAMES("🖼 Frames") }

@Composable
fun ShopScreen(
    economy: EconomyStore,
    onBack: () -> Unit,
    onFx: (Fx) -> Unit = {},
    avatar: String = AVATARS.first(),
    onWatchAd: ((onGranted: () -> Unit) -> Unit)? = null,
    /** Coin packs Play offers: product id, coins, price, tag. Empty hides the strip. */
    packs: List<StorePack> = emptyList(),
    onBuyPack: (String) -> Unit = {},
    vipPrice: String? = null,
    onBuyVip: () -> Unit = {},
    onOpenCoins: (() -> Unit)? = null,
) {
    var trialNote by remember { mutableStateOf<String?>(null) }
    fun tryer(kind: String, id: String, name: String): (() -> Unit)? = onWatchAd?.let { w ->
        { w { economy.startTrial(kind, id); onFx(Fx.HOME); trialNote = name } }
    }
    BackHandler(onBack = onBack)
    var tab by rememberSaveable { mutableStateOf(ShopTab.DICE) }
    var celebrate by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon("←", onBack)
                Spacer(Modifier.weight(1f))
                Text(tr("SHOP"), color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 20.sp, letterSpacing = 3.sp)
                Spacer(Modifier.weight(1f))
                CoinPill(economy.coins, onClick = onOpenCoins)
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.3f)).padding(4.dp),
            ) {
                ShopTab.entries.forEach { t ->
                    val sel = t == tab
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) Brush.verticalGradient(listOf(Color(0xFF9B6BFF), Color(0xFF6A35E8))) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                            .clickable { tab = t }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(t.label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Earn coins from matches, missions, the Lucky Spin and daily rewards.",
                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally { it * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir } + fadeOut())
                },
                label = "tab",
                modifier = Modifier.weight(1f),
            ) { t ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    val onBought = { celebrate++; onFx(Fx.HOME) }
                    if (packs.isNotEmpty() || vipPrice != null || economy.vipActive) {
                        StoreStrip(packs, onBuyPack, vipPrice, economy.vipActive, onBuyVip)
                        Spacer(Modifier.height(12.dp))
                    }
                    when (t) {
                        ShopTab.DICE -> Cosmetics.dice.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                                row.forEach { skin ->
                                    ItemCard(
                                        name = skin.name,
                                        price = skin.price,
                                        owned = skin.id in economy.ownedDice,
                                        equipped = skin.id == economy.diceId && "dice" !in economy.trials,
                                        coins = economy.coins,
                                        onBuy = { if (economy.buyDice(skin)) onBought() },
                                        onEquip = { economy.equipDice(skin) },
                                        onTry = tryer("dice", skin.id, skin.name),
                                        trying = economy.isTrying("dice", skin.id),
                                        modifier = Modifier.weight(1f),
                                    ) { showcase -> DicePreview(skin, showcase) }
                                }
                            }
                        }
                        ShopTab.BOARDS -> Cosmetics.boards.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                                row.forEach { theme ->
                                    ItemCard(
                                        name = theme.name,
                                        price = theme.price,
                                        owned = theme.id in economy.ownedBoards,
                                        equipped = theme.id == economy.boardId && "board" !in economy.trials,
                                        coins = economy.coins,
                                        onBuy = { if (economy.buyBoard(theme)) onBought() },
                                        onEquip = { economy.equipBoard(theme) },
                                        onTry = tryer("board", theme.id, theme.name),
                                        trying = economy.isTrying("board", theme.id),
                                        modifier = Modifier.weight(1f),
                                    ) { _ -> BoardPreview(theme) }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        ShopTab.PAWNS -> Cosmetics.pawns.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                                row.forEach { style ->
                                    ItemCard(
                                        name = style.name,
                                        price = style.price,
                                        owned = style.id in economy.ownedPawns,
                                        equipped = style.id == economy.pawnId && "pawn" !in economy.trials,
                                        coins = economy.coins,
                                        onBuy = { if (economy.buyPawn(style)) onBought() },
                                        onEquip = { economy.equipPawn(style) },
                                        onTry = tryer("pawn", style.id, style.name),
                                        trying = economy.isTrying("pawn", style.id),
                                        modifier = Modifier.weight(1f),
                                    ) { showcase -> PawnPreview(style, showcase) }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        ShopTab.FRAMES -> Cosmetics.frames.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                                row.forEach { frame ->
                                    ItemCard(
                                        name = frame.name,
                                        price = frame.price,
                                        owned = economy.ownsFrame(frame.id),
                                        equipped = frame.id == economy.frameId && "frame" !in economy.trials,
                                        coins = economy.coins,
                                        onBuy = { if (economy.buyFrame(frame)) onBought() },
                                        onEquip = { economy.equipFrame(frame) },
                                        onTry = tryer("frame", frame.id, frame.name),
                                        trying = economy.isTrying("frame", frame.id),
                                        modifier = Modifier.weight(1f),
                                    ) { _ -> Framed(frame, 62.dp) { AvatarImage(avatar, 62.dp) } }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        if (celebrate > 0) {
            androidx.compose.runtime.key(celebrate) { PurchaseBurst() }
        }
        trialNote?.let { name ->
            LaunchedEffect(name) { delay(3200); trialNote = null }
            TrialToast(name, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(20.dp))
        }
    }
}

/** "Unlocked for your next match" note after a trial video. */
@Composable
private fun TrialToast(name: String, modifier: Modifier) {
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f)) }
    Row(
        modifier
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2BC07E), Color(0xFF0D6B2C))))
            .border(2.dp, Color(0xFF8BF0A9), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🎟", fontSize = 26.sp)
        Spacer(Modifier.size(10.dp))
        Column {
            Text(tr("{0} unlocked!", name), color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
            Text(tr("It's yours for your next match. Buy it to keep it forever."), color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun PurchaseBurst() {
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(2200); visible = false }
    if (visible) {
        Confetti(Modifier.fillMaxSize())
        BannerPop(Banner(1, "UNLOCKED!", com.vishnu.ludo.game.PlayerColor.YELLOW), Modifier.fillMaxSize())
    }
}

@Composable
private fun DicePreview(skin: DiceSkin, showcase: Int) {
    var rolling by remember { mutableStateOf(false) }
    var face by remember { mutableIntStateOf(5) }
    LaunchedEffect(showcase) {
        if (showcase > 0) {
            rolling = true
            delay(650)
            face = (1..6).random()
            rolling = false
        }
    }
    LudoDice(face = face, rolling = rolling, skin = skin, modifier = Modifier.size(92.dp))
}

/** Two pawns of the style, hopping when the card is tapped. */
@Composable
private fun PawnPreview(style: PawnStyle, showcase: Int) {
    val hop = remember { Animatable(0f) }
    LaunchedEffect(showcase) {
        if (showcase > 0) {
            hop.snapTo(0f)
            hop.animateTo(1f, tween(520))
        }
    }
    Canvas(Modifier.size(width = 120.dp, height = 96.dp)) {
        val u = size.height / 1.45f
        val lift = kotlin.math.sin(hop.value * Math.PI).toFloat() * u * 0.4f
        drawOval(Color.White.copy(alpha = 0.08f), topLeft = Offset(size.width * 0.05f, size.height * 0.78f), size = Size(size.width * 0.9f, size.height * 0.2f))
        drawPawn(Offset(size.width * 0.3f, size.height * 0.9f), u, Palette.red, lift = lift, shape = style.shape)
        drawPawn(Offset(size.width * 0.7f, size.height * 0.9f), u, Palette.blue, lift = lift * 0.6f, shape = style.shape)
    }
}

@Composable
private fun BoardPreview(theme: BoardTheme) {
    // The real board artwork, scaled down.
    Canvas(Modifier.size(104.dp)) {
        val u = size.width / (com.vishnu.ludo.game.BoardGeometry.GRID + 1.2f)
        drawBoard(u, Offset(0.6f * u, 0.6f * u), 0, theme)
    }
}

@Composable
private fun ItemCard(
    name: String,
    price: Int,
    owned: Boolean,
    equipped: Boolean,
    coins: Int,
    onBuy: () -> Unit,
    onEquip: () -> Unit,
    modifier: Modifier = Modifier,
    /** Watch a video to wear this for the next match (null: not offered). */
    onTry: (() -> Unit)? = null,
    trying: Boolean = false,
    preview: @Composable (showcase: Int) -> Unit,
) {
    // Season-pass and VIP items can't be bought: show where they come from instead.
    if (price < 0 && !owned) {
        Column(
            modifier
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0x33B98CFF), Color.White.copy(alpha = 0.05f))))
                .border(2.dp, Color(0xFFB98CFF).copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.25f), contentAlignment = Alignment.Center) { preview(0) }
            Text(name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    name.startsWith("VIP") -> "👑 VIP only"
                    name == "Lucky Charm" -> "🎁 Starter bundle"
                    name == "Gold Pass" || name == "Champion Arena" -> "🏆 " + tr("GOLD PASS")
                    else -> "🏆 " + tr("SEASON PASS")
                },
                color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.3f)).padding(vertical = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        return
    }
    var showcase by remember { mutableIntStateOf(0) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val glow by animateFloatAsState(if (equipped || trying) 1f else 0f, spring(stiffness = Spring.StiffnessLow), label = "glow")
    val affordable = coins >= price

    Column(
        modifier
            .graphicsLayer { translationX = shake.value }
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f))))
            .border(2.dp, (if (trying && !owned) Color(0xFF8BF0A9) else Palette.gold).copy(alpha = 0.25f + glow * 0.75f), RoundedCornerShape(22.dp))
            .clickable { showcase++ }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.25f), contentAlignment = Alignment.Center) { preview(showcase) }
        Text(name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        if (trying && !owned) {
            // Unlocked by a video: worn in the next match, then it goes back to the shop.
            Text(
                "🎟 " + tr("IN USE · 1 MATCH"),
                color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp, maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(listOf(Color(0xFF2BC07E), Color(0xFF0D6B2C))))
                    .padding(vertical = 8.dp),
            )
            Spacer(Modifier.height(6.dp))
        }
        val (label, bg, enabledAction) = when {
            equipped -> Triple(tr("EQUIPPED"), Brush.verticalGradient(listOf(Color(0xFF2BC07E), Color(0xFF0D6B2C))), null)
            owned -> Triple(tr("USE"), Brush.verticalGradient(listOf(Color(0xFF9B6BFF), Color(0xFF6A35E8))), onEquip)
            affordable -> Triple("", Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)), onBuy)
            else -> Triple("", Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.1f))), null)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(bg)
                .clickable {
                    if (enabledAction != null) enabledAction()
                    else if (!owned && !affordable) scope.launch {
                        for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(45))
                    }
                }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (owned) {
                Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
            } else {
                Coin(18.dp)
                Spacer(Modifier.size(5.dp))
                Text(
                    formatCoins(price),
                    color = if (affordable) Palette.ink else Color.White.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                )
            }
        }
        if (!owned && !affordable && !trying) {
            Text(tr("Need {0} more", formatCoins(price - coins)), color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
        }
        if (!owned) {
            if (trying) {
                Text(tr("Buy to keep it forever"), color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
            } else if (onTry != null) {
                Row(
                    Modifier
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0E8A45).copy(alpha = 0.85f))
                        .clickable(onClick = onTry)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GameIconView(GameIcon.VIDEO, 12.dp)
                    Spacer(Modifier.size(5.dp))
                    Text(tr("TRY FREE"), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

data class StorePack(val id: String, val coins: Int, val price: String, val tag: String?)

/** VIP card and coin packs from Play, above the cosmetic items. */
@Composable
private fun StoreStrip(packs: List<StorePack>, onBuyPack: (String) -> Unit, vipPrice: String?, vipActive: Boolean, onBuyVip: () -> Unit) {
    if (vipActive || vipPrice != null) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF2A0C66), Color(0xFF6A2BD1), Color(0xFF2A0C66))))
                .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(22.dp))
                .shine()
                .clickable(enabled = !vipActive, onClick = onBuyVip)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Framed(Cosmetics.frameById("vip"), 44.dp) { Text("👑", fontSize = 30.sp) }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (vipActive) "YOU'RE VIP" else "BECOME VIP", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text("No ads · +${com.vishnu.ludo.billing.Billing.VIP_DAILY_COINS} coins every day · VIP Crown frame", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
            if (!vipActive && vipPrice != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(vipPrice, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("/ month", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    if (packs.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            packs.forEach { p ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF3A2A8C), Color(0xFF1E1650))))
                        .border(1.5.dp, if (p.tag != null) Palette.gold else Color.White.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                        .clickable { onBuyPack(p.id) }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(p.tag ?: " ", color = Palette.gold, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    // More coins, bigger pile.
                    Box(contentAlignment = Alignment.Center) {
                        val n = when { p.coins >= 50_000 -> 3; p.coins >= 15_000 -> 2; else -> 1 }
                        for (i in 0 until n) Box(Modifier.padding(start = (i * 10).dp, top = (i * 4).dp)) { Coin(28.dp) }
                    }
                    Text(formatCoins(p.coins), color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        p.price,
                        color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold))).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
