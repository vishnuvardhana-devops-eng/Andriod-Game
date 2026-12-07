package com.vishnu.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.BoardGeometry
import com.vishnu.ludo.game.GameState
import com.vishnu.ludo.game.Phase
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Ruleset
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.zIndex

@Composable
fun GameScreen(
    vm: GameController,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    /** Offers "watch a video to double your coins" on the winner screen; null hides the offer. */
    onDoubleCoins: ((MatchResult, onGranted: () -> Unit) -> Unit)? = null,
) {
    val state = vm.state ?: return
    var confirmQuit by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    BackHandler { if (state.phase == Phase.GAME_OVER) vm.quit() else confirmQuit = true }

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon("✕") { confirmQuit = true }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        tr(vm.headline),
                        color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 2.sp,
                    )
                    Text(
                        (if (state.ruleset == Ruleset.QUICK) "⚡ " else "👑 ") + state.ruleset.title.uppercase() + " · " + state.ruleset.tagline,
                        color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.weight(1f))
                RoundIcon(if (soundOn) "🔊" else "🔇", onToggleSound)
            }
            Spacer(Modifier.weight(1f))
            SeatRow(vm, state, BoardGeometry.colorAtCorner(0, vm.viewTurns), BoardGeometry.colorAtCorner(1, vm.viewTurns), top = true)
            Spacer(Modifier.height(10.dp))
            LudoBoard(
                state = state,
                movable = vm.movableNow(),
                movingToken = vm.movingToken,
                onTokenTap = vm::onTokenTapped,
                modifier = Modifier.fillMaxWidth(),
                effects = vm.effects,
                turns = vm.viewTurns,
            )
            Spacer(Modifier.height(10.dp))
            SeatRow(vm, state, BoardGeometry.colorAtCorner(3, vm.viewTurns), BoardGeometry.colorAtCorner(2, vm.viewTurns), top = false)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(state)
                if (vm.canReact && state.phase != Phase.GAME_OVER) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)))
                            .clickable { picker = !picker },
                        contentAlignment = Alignment.Center,
                    ) { Text("😊", fontSize = 22.sp) }
                }
            }
            Spacer(Modifier.weight(1f))
        }

        BannerPop(vm.banner, Modifier.fillMaxSize())

        if (picker && state.phase != Phase.GAME_OVER) {
            ReactionPicker(onPick = { vm.react(it); picker = false }, onClose = { picker = false })
        }

        if (state.phase == Phase.GAME_OVER) {
            WinnerOverlay(state, isYou = vm::isYou, result = vm.lastResult, playAgainLabel = vm.playAgainLabel, onPlayAgain = vm::restart, onHome = vm::quit, onDoubleCoins = onDoubleCoins)
        }
    }

    if (confirmQuit) {
        AlertDialog(
            onDismissRequest = { confirmQuit = false },
            title = { Text("Leave game?") },
            text = { Text("Your progress in this match will be lost.") },
            confirmButton = { TextButton(onClick = { confirmQuit = false; vm.quit() }) { Text("Leave") } },
            dismissButton = { TextButton(onClick = { confirmQuit = false }) { Text("Keep playing") } },
        )
    }
}

@Composable
private fun SeatRow(vm: GameController, state: GameState, left: PlayerColor, right: PlayerColor, top: Boolean) {
    Row(Modifier.fillMaxWidth().zIndex(if (top) 2f else 1f), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Seat(vm, state, left, mirrored = false, top = top)
        Seat(vm, state, right, mirrored = true, top = top)
    }
}

@Composable
private fun Seat(vm: GameController, state: GameState, color: PlayerColor, mirrored: Boolean, top: Boolean) {
    val player = state.player(color)
    if (player == null) {
        Spacer(Modifier.size(width = 130.dp, height = 80.dp))
        return
    }
    val isTurn = state.currentPlayer.color == color && state.phase != Phase.GAME_OVER
    val rank = state.winners.indexOf(color).takeIf { it >= 0 }?.plus(1)
    Box {
    PlayerPanel(
        player = player,
        isTurn = isTurn,
        rank = rank,
        diceFace = vm.diceFace,
        rolling = vm.rolling && isTurn,
        canRoll = vm.canRoll(color),
        finishedTokens = state.homeCount(color),
        pawnsToWin = state.ruleset.pawnsToWin,
        mirrored = mirrored,
        onRoll = { vm.onDiceTapped(color) },
        turnSerial = vm.turnSerial,
        onTimeout = { vm.autoPlay(vm.turnSerial) },
        turnSeconds = vm.turnSeconds,
        frame = if (vm.isYou(player)) LocalAvatarFrame.current else null,
    )
    vm.reactions[color]?.let { r ->
        // Top players' bubbles hang down over the board, bottom players' rise up over it.
        ReactionBubble(
            r,
            below = top,
            modifier = Modifier
                .align(if (mirrored) (if (top) Alignment.BottomEnd else Alignment.TopEnd) else (if (top) Alignment.BottomStart else Alignment.TopStart))
                .offset(y = if (top) 46.dp else (-46).dp),
        )
    }
    }
}

@Composable
private fun StatusPill(state: GameState) {
    val tone = Palette.of(state.currentPlayer.color)
    AnimatedContent(
        targetState = state.message,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "status",
    ) { msg ->
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(tone.base))
            Spacer(Modifier.width(8.dp))
            Text(Strings.message(LocalLanguage.current, msg), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun RoundIcon(symbol: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, color = Color.White, fontSize = 18.sp) }
}

@Composable
private fun WinnerOverlay(
    state: GameState,
    isYou: (Player) -> Boolean,
    result: MatchResult?,
    playAgainLabel: String,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
    onDoubleCoins: ((MatchResult, onGranted: () -> Unit) -> Unit)? = null,
) {
    var doubled by remember(result) { mutableStateOf(false) }
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
    val spin by rememberInfiniteTransition(label = "rays").animateFloat(
        0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "r",
    )
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "b",
    )
    val champ = state.player(state.winners.first())
    val youWon = champ != null && isYou(champ)
    val youPlayed = state.players.any { isYou(it) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f * appear.value.coerceIn(0f, 1f)))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        if (youWon || !youPlayed) {
            Fireworks(Modifier.fillMaxSize())
            Confetti(Modifier.fillMaxSize())
        }
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(26.dp)
                .graphicsLayer { scaleX = appear.value; scaleY = appear.value; alpha = appear.value.coerceIn(0f, 1f) }
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF5B3BD6), Color(0xFF2A1C7A), Color(0xFF1A1250))))
                .border(2.dp, Palette.gold.copy(alpha = 0.6f), RoundedCornerShape(30.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    rotate(spin) {
                        for (i in 0 until 12) {
                            rotate(i * 30f) {
                                drawRect(
                                    Brush.verticalGradient(listOf(Palette.gold.copy(alpha = 0.55f), Color.Transparent)),
                                    topLeft = androidx.compose.ui.geometry.Offset(size.width / 2 - 6.dp.toPx(), 0f),
                                    size = androidx.compose.ui.geometry.Size(12.dp.toPx(), size.height / 2),
                                )
                            }
                        }
                    }
                    drawCircle(Brush.radialGradient(listOf(Palette.gold.copy(alpha = 0.5f), Color.Transparent)), radius = size.minDimension / 2.4f)
                }
                Trophy(
                    Modifier.size(96.dp).graphicsLayer { translationY = bob * 6.dp.toPx(); rotationZ = bob * 4f },
                    silver = youPlayed && !youWon,
                )
            }
            Text(
                when {
                    youWon -> tr("YOU WIN!")
                    youPlayed -> "${champ?.name} wins"
                    else -> "${champ?.name} wins!"
                },
                style = androidx.compose.ui.text.TextStyle(
                    brush = Brush.verticalGradient(listOf(Color.White, Palette.gold)),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                ),
            )
            if (youPlayed) {
                Text(
                    if (youWon) "Brilliant game! Stats saved to your profile." else "So close! Your result was saved to your profile.",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
            val medals = listOf("🥇", "🥈", "🥉", "4️⃣")
            state.winners.mapNotNull { c -> state.player(c)?.let { c to it } }.forEachIndexed { i, (c, p) ->
                val row = remember(c) { Animatable(0f) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(300L + i * 120L)
                    row.animateTo(1f, spring(dampingRatio = 0.6f))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationX = (1 - row.value) * 300f; alpha = row.value.coerceIn(0f, 1f) }
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (i == 0) Palette.gold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(medals[i], fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    PlayerAvatar(p, 34.dp, happy = i == 0)
                    Spacer(Modifier.width(10.dp))
                    Text(if (isYou(p)) "${p.name} (you)" else p.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("🏠 ${state.homeCount(c)}", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                }
            }
            if (result != null && (result.coins.total > 0 || result.entry > 0)) {
                Spacer(Modifier.height(10.dp))
                RewardStrip(result)
                if (onDoubleCoins != null && result.entry == 0 && result.coins.total > 0) {
                    Spacer(Modifier.height(10.dp))
                    if (doubled) {
                        Text("Coins doubled! +${result.coins.total} extra", color = Palette.gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    } else {
                        PressableButton(
                            onClick = { onDoubleCoins(result) { doubled = true } },
                            depth = Color(0xFF054A24),
                            face = Brush.verticalGradient(listOf(Color(0xFF6BE08F), Color(0xFF0E8A45))),
                            height = 52.dp,
                        ) {
                            Text("▶  WATCH VIDEO · DOUBLE COINS", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            GoldButton(tr(playAgainLabel), onPlayAgain)
            Spacer(Modifier.height(10.dp))
            PressableButton(
                onClick = onHome,
                depth = Color(0xFF14104A),
                face = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f))),
                height = 50.dp,
            ) { Text("🏠  HOME", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp) }
        }
    }
}

/** Coins earned this match, counting up, with a breakdown. */
@Composable
private fun RewardStrip(result: MatchResult) {
    val c = result.coins
    val count = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(700)
        count.animateTo(c.total.toFloat(), tween(1200))
    }
    val spin by rememberInfiniteTransition(label = "rewardCoin").animateFloat(0f, 1f, infiniteRepeatable(tween(1500)), label = "s")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(Color(0x33FFC83D), Color(0x11FFC83D))))
            .border(1.dp, Palette.gold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Coin(34.dp, spin = spin)
            Spacer(Modifier.width(8.dp))
            Text("+${formatCoins(count.value.toInt())}", color = Palette.gold, fontSize = 28.sp, fontWeight = FontWeight.Black)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (result.entry > 0) Text(if (result.won) "Table pot +${formatCoins(c.placement)}" else "Entry ${formatCoins(result.entry)} lost", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
            else if (c.placement > 0) Text("Placement +${c.placement}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
            if (c.captures > 0) Text("Captures +${c.captures}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
            if (c.pawns > 0) Text("Pawns +${c.pawns}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
            Text("+${result.xp} XP", color = Color(0xFF8BF0A9), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
