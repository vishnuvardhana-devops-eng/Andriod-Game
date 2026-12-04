package com.vishnu.ludo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vishnu.ludo.game.BotBrain
import com.vishnu.ludo.game.GameState
import com.vishnu.ludo.game.LudoEngine
import com.vishnu.ludo.game.Phase
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Token
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** One-shot effects the UI turns into sound and vibration. */
enum class Fx { DICE, STEP, OPEN, CAPTURE, HOME, SIX, WIN, TURN }

enum class GameMode { VS_COMPUTER, PASS_AND_PLAY }

class GameViewModel : ViewModel() {

    var state by mutableStateOf<GameState?>(null)
        private set
    var mode by mutableStateOf(GameMode.VS_COMPUTER)
        private set

    /** True while the dice is tumbling. */
    var rolling by mutableStateOf(false)
        private set

    /** Face currently shown on the dice (changes rapidly while rolling). */
    var diceFace by mutableIntStateOf(6)
        private set

    /** The token that is mid-hop, so the UI can lift it above others. */
    var movingToken by mutableStateOf<Token?>(null)
        private set

    private val _fx = MutableSharedFlow<Fx>(extraBufferCapacity = 16)
    val fx: SharedFlow<Fx> = _fx

    private var gameJob: Job = SupervisorJob(viewModelScope.coroutineContext[Job])
    private val random = Random.Default

    var lastSetup: Pair<GameMode, List<Player>>? = null
        private set

    fun start(mode: GameMode, players: List<Player>) {
        gameJob.cancel()
        gameJob = SupervisorJob(viewModelScope.coroutineContext[Job])
        this.mode = mode
        lastSetup = mode to players
        val first = players.indexOfFirst { !it.isBot }.coerceAtLeast(0)
        val s = LudoEngine.newGame(players)
        state = s.copy(currentIndex = first, message = "${players[first].name}'s turn")
        rolling = false
        movingToken = null
        diceFace = 6
        scheduleBot()
    }

    fun restart() {
        lastSetup?.let { (m, p) -> start(m, p) }
    }

    fun quit() {
        gameJob.cancel()
        state = null
    }

    /** Tokens the current human player may move right now (drives the highlight). */
    fun movableNow(): List<Token> {
        val s = state ?: return emptyList()
        if (s.phase != Phase.MOVE) return emptyList()
        val d = s.dice ?: return emptyList()
        return LudoEngine.movableTokens(s, d)
    }

    fun onDiceTapped(color: PlayerColor) {
        val s = state ?: return
        if (s.phase != Phase.ROLL || rolling || s.currentPlayer.isBot || s.currentPlayer.color != color) return
        rolling = true
        launch { roll() }
    }

    fun onTokenTapped(token: Token) {
        val s = state ?: return
        val d = s.dice ?: return
        if (s.phase != Phase.MOVE || s.currentPlayer.isBot || token.color != s.currentPlayer.color) return
        if (!LudoEngine.canMove(token, d)) return
        state = s.copy(phase = Phase.ANIMATING)
        launch { move(s, token) }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch(gameJob) { block() }
    }

    private fun scheduleBot() {
        val s = state ?: return
        if (s.phase == Phase.ROLL && s.currentPlayer.isBot) {
            rolling = true
            launch {
                delay(650)
                roll()
            }
        }
    }

    private suspend fun roll() {
        rolling = true
        _fx.tryEmit(Fx.DICE)
        repeat(9) {
            diceFace = random.nextInt(1, 7)
            delay(55L + it * 6)
        }
        val dice = random.nextInt(1, 7)
        diceFace = dice
        rolling = false

        var s = state ?: return
        val name = s.currentPlayer.name
        val sixes = if (dice == 6) s.consecutiveSixes + 1 else 0
        s = s.copy(dice = dice, consecutiveSixes = sixes)

        if (sixes == 3) {
            state = s.copy(phase = Phase.ANIMATING, message = "Three 6s! $name loses the turn")
            delay(1100)
            passTurn()
            return
        }
        if (dice == 6) _fx.tryEmit(Fx.SIX)

        val options = LudoEngine.movableTokens(s, dice)
        when {
            options.isEmpty() -> {
                state = s.copy(phase = Phase.ANIMATING, message = "$name rolled $dice · no moves")
                delay(900)
                passTurn()
            }
            // Only one real choice (one token, or all candidates on the same square): play it for them.
            options.map { it.progress }.distinct().size == 1 -> {
                state = s.copy(phase = Phase.ANIMATING, message = "$name rolled $dice")
                delay(380)
                move(s, options.first())
            }
            s.currentPlayer.isBot -> {
                state = s.copy(phase = Phase.ANIMATING, message = "$name rolled $dice")
                delay(450)
                move(s, BotBrain.choose(s, dice, options))
            }
            else -> {
                state = s.copy(phase = Phase.MOVE, message = "Rolled $dice · tap a token")
            }
        }
    }

    /** Hops the token square by square, then applies the rules. [before] is the state the roll was made in. */
    private suspend fun move(before: GameState, token: Token) {
        val dice = before.dice ?: return
        val dest = LudoEngine.destination(token, dice)
        val working = before.copy(phase = Phase.ANIMATING)

        if (token.inYard) {
            showProgress(working, token, 0)
            _fx.tryEmit(Fx.OPEN)
            delay(260)
        } else {
            var p = token.progress
            while (p < dest) {
                p++
                showProgress(working, token, p)
                _fx.tryEmit(Fx.STEP)
                delay(150)
            }
        }
        movingToken = null

        val outcome = LudoEngine.applyMove(working, token, dice)
        var s = outcome.state
        val color = token.color
        val name = before.currentPlayer.name

        if (outcome.captured.isNotEmpty()) _fx.tryEmit(Fx.CAPTURE)
        if (outcome.reachedHome) _fx.tryEmit(Fx.HOME)

        if (s.hasFinished(color) && color !in s.winners) {
            s = s.copy(winners = s.winners + color)
            _fx.tryEmit(Fx.WIN)
        }

        val stillPlaying = s.players.filter { it.color !in s.winners }
        val humansLeft = stillPlaying.count { !it.isBot }
        val gameOver = stillPlaying.size <= 1 ||
            (mode == GameMode.VS_COMPUTER && humansLeft == 0)
        if (gameOver) {
            state = s.copy(
                winners = s.winners + stillPlaying.map { it.color },
                phase = Phase.GAME_OVER,
                message = s.player(s.winners.first())?.name.let { if (it == "You") "You win!" else "$it wins!" },
            )
            return
        }

        val bonus = dice == 6 || outcome.captured.isNotEmpty() || outcome.reachedHome
        if (bonus && color !in s.winners) {
            val why = when {
                outcome.captured.isNotEmpty() -> "Captured! $name rolls again"
                outcome.reachedHome -> "Token home! $name rolls again"
                else -> "Six! $name rolls again"
            }
            state = s.copy(phase = Phase.ROLL, message = why)
            scheduleBot()
        } else {
            state = s
            if (outcome.captured.isNotEmpty()) delay(200)
            passTurn()
        }
    }

    private fun showProgress(base: GameState, token: Token, progress: Int) {
        val moved = token.copy(progress = progress)
        movingToken = moved
        state = base.copy(tokens = base.tokens.map { if (it.sameAs(token)) moved else it })
    }

    private fun passTurn() {
        val s = state ?: return
        val next = LudoEngine.nextPlayerIndex(s)
        val p = s.players[next]
        state = s.copy(
            currentIndex = next,
            phase = Phase.ROLL,
            consecutiveSixes = 0,
            dice = null,
            message = if (p.isBot) "${p.name} is thinking…" else "${p.name}'s turn · tap the dice",
        )
        _fx.tryEmit(Fx.TURN)
        scheduleBot()
    }
}
