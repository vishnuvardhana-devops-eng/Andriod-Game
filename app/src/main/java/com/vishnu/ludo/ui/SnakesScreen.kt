package com.vishnu.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.SnakesLadders
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun SnakesScreen(vm: SnakesViewModel, soundOn: Boolean, onToggleSound: () -> Unit) {
    val state = vm.state ?: return
    var confirmQuit by remember { mutableStateOf(false) }
    BackHandler { if (state.over) vm.quit() else confirmQuit = true }

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon("✕") { confirmQuit = true }
                Spacer(Modifier.weight(1f))
                Text("🐍 SNAKES & LADDERS", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                RoundIcon(if (soundOn) "🔊" else "🔇", onToggleSound)
            }
            Spacer(Modifier.weight(1f))
            Seats(vm, state, listOf(0, 1))
            Spacer(Modifier.height(8.dp))
            SnakesBoard(vm, state, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Seats(vm, state, listOf(2, 3))
            Spacer(Modifier.height(10.dp))
            Text(
                Strings.message(LocalLanguage.current, vm.message),
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f)).padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Spacer(Modifier.weight(1f))
        }
        BannerPop(vm.banner, Modifier.fillMaxSize())
        if (state.over) SnakesWin(vm, state)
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
private fun Seats(vm: SnakesViewModel, state: SnakesLadders.State, indices: List<Int>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        indices.forEachIndexed { k, i ->
            val p = state.players.getOrNull(i)
            if (p == null) {
                Spacer(Modifier.size(width = 130.dp, height = 80.dp))
            } else {
                val isTurn = state.current == i && !state.over
                PlayerPanel(
                    player = p,
                    isTurn = isTurn,
                    rank = if (state.over) state.ranking().indexOf(i) + 1 else null,
                    diceFace = vm.diceFace,
                    rolling = vm.rolling && isTurn,
                    canRoll = vm.canRoll(i),
                    finishedTokens = vm.shown.getOrElse(i) { 0 },
                    pawnsToWin = SnakesLadders.GOAL,
                    mirrored = k == 1,
                    onRoll = { vm.onDiceTapped(i) },
                    turnSerial = vm.turnSerial,
                    onTimeout = { vm.onDiceTapped(i) },
                    frame = if (vm.isYou(p)) LocalAvatarFrame.current else null,
                )
            }
        }
    }
}

private val CELL_TONES = listOf(Palette.red, Palette.green, Palette.yellow, Palette.blue)
private val SNAKE_COLORS = listOf(
    Color(0xFF2BC07E) to Color(0xFF0B5E3A), Color(0xFF9B4DFF) to Color(0xFF4A1A9C),
    Color(0xFFFF6B3D) to Color(0xFF9C2A06), Color(0xFF1A9DFF) to Color(0xFF0B3C78),
)

/** Centre of [square] in board pixels. */
private fun centre(square: Int, cell: Float): Offset {
    val (c, r) = SnakesLadders.cell(square)
    return Offset((c + 0.5f) * cell, (r + 0.5f) * cell)
}

@Composable
private fun SnakesBoard(vm: SnakesViewModel, state: SnakesLadders.State, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val theme = LocalBoardTheme.current
    val pawnShape = LocalPawnStyle.current.shape
    // Pawn positions in cell units, animated: quick steps, long glides on snakes and ladders.
    val positions = state.players.indices.map { i ->
        val sq = vm.shown.getOrElse(i) { 0 }
        // Off the board: waiting just below square 1.
        val (c, r) = if (sq == 0) (0.3f + i * 0.22f) to 9.55f else SnakesLadders.cell(sq).let { (c, r) -> c + 0.5f to r + 0.5f }
        val pos by animateOffsetAsState(
            Offset(c, r),
            if (vm.jumping == i) tween(SnakesViewModel.JUMP_MS, easing = FastOutSlowInEasing) else tween(150),
            label = "sl$i",
        )
        pos
    }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(theme.frame))
            .padding(6.dp)
            .clip(RoundedCornerShape(12.dp))
            .drawWithCache {
                val cell = size.width / 10f
                val style = TextStyle(color = Color.Black.copy(alpha = 0.45f), fontSize = (cell / density * 0.26f).sp, fontWeight = FontWeight.Black)
                val labels = (1..100).map { it to measurer.measure("$it", style) }
                onDrawBehind {
                    // Checkered, coloured squares.
                    for (sq in 1..100) {
                        val (c, r) = SnakesLadders.cell(sq)
                        val tone = CELL_TONES[(c + r) % 4]
                        val tl = Offset(c * cell, r * cell)
                        drawRect(if ((c + r) % 2 == 0) lerp(tone.light, Color.White, 0.55f) else lerp(tone.base, Color.White, 0.35f), topLeft = tl, size = Size(cell, cell))
                    }
                    labels.forEach { (sq, layout) ->
                        val (c, r) = SnakesLadders.cell(sq)
                        drawText(layout, topLeft = Offset(c * cell + cell * 0.08f, r * cell + cell * 0.04f))
                    }
                    // Start and finish markers.
                    drawStar(centre(100, cell), cell * 0.32f)
                    SnakesLadders.LADDERS.forEach { (a, b) -> drawLadder(centre(a, cell), centre(b, cell), cell) }
                    SnakesLadders.SNAKES.entries.forEachIndexed { i, (head, tail) -> drawSnake(centre(head, cell), centre(tail, cell), cell, SNAKE_COLORS[i % SNAKE_COLORS.size], i) }
                }
            },
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val cell = size.width / 10f
            // Players sharing a square stand side by side.
            state.players.indices.sortedBy { positions[it].y }.forEach { i ->
                val p = positions[i]
                val same = state.players.indices.filter { vm.shown.getOrElse(it) { 0 } == vm.shown.getOrElse(i) { 0 } }
                val k = same.indexOf(i)
                val dx = if (same.size > 1) (k - (same.size - 1) / 2f) * 0.28f else 0f
                val base = Offset((p.x + dx) * cell, (p.y + 0.3f) * cell)
                val lift = if (vm.jumping == i) cell * 0.35f else 0f
                drawPawn(base, cell, Palette.of(state.players[i].color), scale = if (same.size > 1) 0.8f else 0.95f, lift = lift, shape = pawnShape)
            }
        }
    }
}

private fun DrawScope.drawStar(c: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Palette.gold.copy(alpha = 0.6f), Color.Transparent), center = c, radius = r * 2), radius = r * 2, center = c)
    drawPath(starPath(c, r), Palette.gold)
}

/** Two wooden rails with rungs, from [a] up to [b]. */
private fun DrawScope.drawLadder(a: Offset, b: Offset, cell: Float) {
    val len = hypot(b.x - a.x, b.y - a.y)
    val nx = -(b.y - a.y) / len * cell * 0.2f
    val ny = (b.x - a.x) / len * cell * 0.2f
    val wood = Color(0xFFB0753A)
    val dark = Color(0xFF6E3F14)
    for (side in listOf(-1f, 1f)) {
        val o = Offset(nx * side, ny * side)
        drawLine(Color.Black.copy(alpha = 0.25f), a + o + Offset(3f, 4f), b + o + Offset(3f, 4f), strokeWidth = cell * 0.1f, cap = StrokeCap.Round)
        drawLine(dark, a + o, b + o, strokeWidth = cell * 0.1f, cap = StrokeCap.Round)
        drawLine(wood, a + o, b + o, strokeWidth = cell * 0.06f, cap = StrokeCap.Round)
    }
    val rungs = (len / (cell * 0.42f)).toInt().coerceAtLeast(2)
    for (k in 1 until rungs) {
        val t = k / rungs.toFloat()
        val p = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        drawLine(dark, p - Offset(nx, ny), p + Offset(nx, ny), strokeWidth = cell * 0.08f, cap = StrokeCap.Round)
        drawLine(Color(0xFFE8BE86), p - Offset(nx, ny), p + Offset(nx, ny), strokeWidth = cell * 0.045f, cap = StrokeCap.Round)
    }
}

/** A wavy snake from its [head] down to its [tail], with spots, eyes and a tongue. */
private fun DrawScope.drawSnake(head: Offset, tail: Offset, cell: Float, colors: Pair<Color, Color>, seed: Int) {
    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val len = hypot(dx, dy)
    val nx = -dy / len
    val ny = dx / len
    val wave = cell * 0.9f * if (seed % 2 == 0) 1f else -1f
    val c1 = Offset(head.x + dx * 0.33f + nx * wave, head.y + dy * 0.33f + ny * wave)
    val c2 = Offset(head.x + dx * 0.66f - nx * wave, head.y + dy * 0.66f - ny * wave)
    val body = Path().apply { moveTo(head.x, head.y); cubicTo(c1.x, c1.y, c2.x, c2.y, tail.x, tail.y) }
    drawPath(body, Color.Black.copy(alpha = 0.25f), style = Stroke(cell * 0.36f, cap = StrokeCap.Round))
    drawPath(body, colors.second, style = Stroke(cell * 0.32f, cap = StrokeCap.Round))
    drawPath(body, colors.first, style = Stroke(cell * 0.22f, cap = StrokeCap.Round))
    // Spots along the body (sampled from the curve).
    for (k in 1 until 10) {
        val t = k / 10f
        val u = 1 - t
        val p = Offset(
            u * u * u * head.x + 3 * u * u * t * c1.x + 3 * u * t * t * c2.x + t * t * t * tail.x,
            u * u * u * head.y + 3 * u * u * t * c1.y + 3 * u * t * t * c2.y + t * t * t * tail.y,
        )
        drawCircle(colors.second.copy(alpha = 0.7f), radius = cell * 0.06f * (1 - t * 0.4f), center = p)
    }
    // Head pointing back along the body.
    val angle = atan2(c1.y - head.y, c1.x - head.x)
    val back = Offset(kotlin.math.cos(angle), kotlin.math.sin(angle))
    val side = Offset(-back.y, back.x)
    drawOval(colors.second, topLeft = head - Offset(cell * 0.26f, cell * 0.22f), size = Size(cell * 0.52f, cell * 0.44f))
    drawOval(colors.first, topLeft = head - Offset(cell * 0.22f, cell * 0.18f), size = Size(cell * 0.44f, cell * 0.36f))
    for (s in listOf(-1f, 1f)) {
        val eye = head + side * (s * cell * 0.1f) - back * (cell * 0.02f)
        drawCircle(Color.White, radius = cell * 0.065f, center = eye)
        drawCircle(Color.Black, radius = cell * 0.035f, center = eye)
    }
    val tongueStart = head - back * (cell * 0.2f)
    val tongueEnd = head - back * (cell * 0.36f)
    drawLine(Color(0xFFE8292F), tongueStart, tongueEnd, strokeWidth = cell * 0.03f, cap = StrokeCap.Round)
    drawLine(Color(0xFFE8292F), tongueEnd, tongueEnd - back * (cell * 0.06f) + side * (cell * 0.05f), strokeWidth = cell * 0.025f)
    drawLine(Color(0xFFE8292F), tongueEnd, tongueEnd - back * (cell * 0.06f) - side * (cell * 0.05f), strokeWidth = cell * 0.025f)
}

private operator fun Offset.times(f: Float) = Offset(x * f, y * f)

/** Result card for Snakes & Ladders. */
@Composable
private fun SnakesWin(vm: SnakesViewModel, state: SnakesLadders.State) {
    val winner = state.players[state.winner ?: 0]
    val youWon = vm.isYou(winner)
    val youPlayed = state.players.any { vm.isYou(it) }
    Box(Modifier.fillMaxSize()) {
        if (youWon || !youPlayed) Fireworks(Modifier.fillMaxSize())
        GameDialog(if (youWon) tr("YOU WIN!") else "${winner.name} wins!", onClose = null, celebrate = youWon || !youPlayed) {
            Trophy(Modifier.size(90.dp), silver = youPlayed && !youWon)
            Spacer(Modifier.height(8.dp))
            state.ranking().forEachIndexed { place, i ->
                val p = state.players[i]
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf("🥇", "🥈", "🥉", "4️⃣")[place], fontSize = 18.sp)
                    Spacer(Modifier.size(8.dp))
                    PlayerAvatar(p, 30.dp)
                    Spacer(Modifier.size(8.dp))
                    Text(p.name + if (vm.isYou(p)) " (you)" else "", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${state.positions[i]}", color = Palette.gold, fontWeight = FontWeight.Black)
                }
            }
            vm.lastResult?.let { r ->
                if (r.coins.total > 0) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Coin(26.dp)
                        Spacer(Modifier.size(6.dp))
                        Text("+${formatCoins(r.coins.total)}  ·  +${r.xp} XP", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GoldButton(tr("PLAY AGAIN"), vm::restart)
            Spacer(Modifier.height(8.dp))
            Text(
                "🏠 " + tr("HOME"), color = Color.White, fontWeight = FontWeight.Black,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = vm::quit).padding(horizontal = 24.dp, vertical = 10.dp),
            )
        }
    }
}
