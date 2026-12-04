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
import com.vishnu.ludo.game.PlayerColor

@Composable
fun GameScreen(vm: GameViewModel, soundOn: Boolean, onToggleSound: () -> Unit) {
    val state = vm.state ?: return
    var confirmQuit by remember { mutableStateOf(false) }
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
                Text(
                    if (vm.mode == GameMode.VS_COMPUTER) "VS COMPUTER" else "PASS & PLAY",
                    color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 2.sp,
                )
                Spacer(Modifier.weight(1f))
                RoundIcon(if (soundOn) "🔊" else "🔇", onToggleSound)
            }
            Spacer(Modifier.weight(1f))
            SeatRow(vm, state, BoardGeometry.colorAtCorner(0, vm.viewTurns), BoardGeometry.colorAtCorner(1, vm.viewTurns))
            Spacer(Modifier.height(10.dp))
            LudoBoard(
                state = state,
                movable = vm.movableNow().filter { !state.currentPlayer.isBot },
                movingToken = vm.movingToken,
                onTokenTap = vm::onTokenTapped,
                modifier = Modifier.fillMaxWidth(),
                effects = vm.effects,
                turns = vm.viewTurns,
            )
            Spacer(Modifier.height(10.dp))
            SeatRow(vm, state, BoardGeometry.colorAtCorner(3, vm.viewTurns), BoardGeometry.colorAtCorner(2, vm.viewTurns))
            Spacer(Modifier.height(12.dp))
            StatusPill(state)
            Spacer(Modifier.weight(1f))
        }

        BannerPop(vm.banner, Modifier.fillMaxSize())

        if (state.phase == Phase.GAME_OVER) {
            WinnerOverlay(state, onPlayAgain = vm::restart, onHome = vm::quit)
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
private fun SeatRow(vm: GameViewModel, state: GameState, left: PlayerColor, right: PlayerColor) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Seat(vm, state, left, mirrored = false)
        Seat(vm, state, right, mirrored = true)
    }
}

@Composable
private fun Seat(vm: GameViewModel, state: GameState, color: PlayerColor, mirrored: Boolean) {
    val player = state.player(color)
    if (player == null) {
        Spacer(Modifier.size(width = 130.dp, height = 80.dp))
        return
    }
    val isTurn = state.currentPlayer.color == color && state.phase != Phase.GAME_OVER
    val rank = state.winners.indexOf(color).takeIf { it >= 0 }?.plus(1)
    PlayerPanel(
        player = player,
        isTurn = isTurn,
        rank = rank,
        diceFace = vm.diceFace,
        rolling = vm.rolling && isTurn,
        canRoll = isTurn && state.phase == Phase.ROLL && !player.isBot && !vm.rolling,
        finishedTokens = state.tokensOf(color).count { it.isFinished },
        mirrored = mirrored,
        onRoll = { vm.onDiceTapped(color) },
        turnSerial = vm.turnSerial,
        onTimeout = { vm.autoPlay(vm.turnSerial) },
    )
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
            Text(msg, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
private fun WinnerOverlay(state: GameState, onPlayAgain: () -> Unit, onHome: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)).clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Confetti(Modifier.fillMaxSize())
        Column(
            Modifier
                .padding(28.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF4A35B8), Color(0xFF221866))))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🏆", fontSize = 64.sp)
            val champ = state.player(state.winners.first())
            Text(if (champ?.isBot == false && champ.name == "You") "You win!" else "${champ?.name} wins!", color = Palette.gold, fontSize = 28.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(16.dp))
            val medals = listOf("🥇", "🥈", "🥉", "4th")
            state.winners.forEachIndexed { i, c ->
                val p = state.player(c) ?: return@forEachIndexed
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(medals[i], fontSize = 20.sp, color = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(14.dp).clip(CircleShape).background(Palette.of(c).base))
                    Spacer(Modifier.width(10.dp))
                    Text(p.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(20.dp))
            GoldButton("PLAY AGAIN", onPlayAgain)
            Spacer(Modifier.height(10.dp))
            Text(
                "Home",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 16.sp,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onHome).padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    }
}
