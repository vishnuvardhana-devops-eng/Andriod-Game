package com.vishnu.ludo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.Ruleset
import com.vishnu.ludo.game.SnakesLadders
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Drives a Snakes & Ladders match (vs computer or pass & play) with step-by-step animation. */
class SnakesViewModel : ViewModel() {
    var state by mutableStateOf<SnakesLadders.State?>(null)
        private set
    var mode by mutableStateOf(GameMode.VS_COMPUTER)
        private set
    /** Squares currently shown for each player (lag behind [state] while pawns walk). */
    var shown by mutableStateOf<List<Int>>(emptyList())
        private set
    var rolling by mutableStateOf(false)
        private set
    var diceFace by mutableIntStateOf(6)
        private set
    /** Who is sliding down a snake or climbing a ladder right now (for the long glide). */
    var jumping by mutableStateOf<Int?>(null)
        private set
    var message by mutableStateOf("")
        private set
    var banner by mutableStateOf<Banner?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var lastResult by mutableStateOf<MatchResult?>(null)
        private set
    /** Changes every turn (restarts the turn timer). */
    var turnSerial by mutableIntStateOf(0)
        private set

    var onMatchFinished: ((MatchResult) -> Unit)? = null
    var onPassAndPlayFinished: (() -> Unit)? = null

    private val _fx = MutableSharedFlow<Fx>(extraBufferCapacity = 16)
    val fx: SharedFlow<Fx> = _fx
    private var job: Job? = null
    private var bannerId = 0L
    private var lastPlayers: List<Player> = emptyList()
    private var sixes = 0

    fun start(mode: GameMode, players: List<Player>) {
        job?.cancel()
        this.mode = mode
        lastPlayers = players
        val s = SnakesLadders.newGame(players)
        state = s
        shown = s.positions
        lastResult = null
        sixes = 0
        message = turnText(s)
        turnSerial++
        maybeBot()
    }

    fun restart() = start(mode, lastPlayers)

    fun quit() {
        job?.cancel()
        state = null
    }

    fun isYou(p: Player) = !p.isBot && (mode == GameMode.VS_COMPUTER)

    fun canRoll(index: Int): Boolean {
        val s = state ?: return false
        return !busy && !s.over && s.current == index && !s.players[index].isBot
    }

    fun onDiceTapped(index: Int) {
        if (canRoll(index)) roll()
    }

    private fun turnText(s: SnakesLadders.State): String {
        val p = s.currentPlayer
        return when {
            p.isBot -> "${p.name} is thinking…"
            mode == GameMode.VS_COMPUTER -> "Your turn · tap the dice"
            else -> "${p.name}'s turn · tap the dice"
        }
    }

    private fun maybeBot() {
        val s = state ?: return
        if (s.over || !s.currentPlayer.isBot) return
        job = viewModelScope.launch {
            delay(700)
            roll()
        }
    }

    private fun roll() {
        val s = state ?: return
        busy = true
        job = viewModelScope.launch {
            rolling = true
            _fx.tryEmit(Fx.DICE)
            repeat(9) { diceFace = Random.nextInt(1, 7); delay(55L + it * 8) }
            val dice = Random.nextInt(1, 7)
            diceFace = dice
            rolling = false
            val who = s.current
            val name = s.currentPlayer.name
            if (dice == 6) { _fx.tryEmit(Fx.SIX); showBanner("SIX!", who); if (isYou(s.currentPlayer)) sixes++ }
            delay(250)
            val m = SnakesLadders.roll(s, dice)
            message = if (m.path.isEmpty() && s.positions[who] + dice > SnakesLadders.GOAL) "$name needs exactly ${SnakesLadders.GOAL - s.positions[who]}" else "$name rolled $dice"
            // Walk square by square.
            for (sq in m.path) {
                shown = shown.toMutableList().also { it[who] = sq }
                _fx.tryEmit(Fx.STEP)
                delay(170)
            }
            m.jumpTo?.let { to ->
                val up = to > (m.path.lastOrNull() ?: 0)
                showBanner(if (up) "LADDER!" else "SNAKE!", who)
                _fx.tryEmit(if (up) Fx.OPEN else Fx.CAPTURE)
                delay(200)
                jumping = who
                shown = shown.toMutableList().also { it[who] = to }
                delay(JUMP_MS + 100L)
                jumping = null
            }
            state = m.state
            shown = m.state.positions
            if (m.state.over) {
                _fx.tryEmit(Fx.WIN)
                message = if (isYou(m.state.players[who])) "You win!" else "$name wins!"
                report(m.state)
                busy = false
                return@launch
            }
            if (m.extraTurn) message = "Six! $name rolls again" else message = turnText(m.state)
            busy = false
            turnSerial++
            maybeBot()
        }
    }

    private fun report(s: SnakesLadders.State) {
        if (mode == GameMode.PASS_AND_PLAY) { onPassAndPlayFinished?.invoke(); return }
        val me = s.players.indexOfFirst { !it.isBot }
        if (me < 0) return
        val result = MatchResult(
            rank = s.ranking().indexOf(me) + 1,
            players = s.players.size,
            captures = 0,
            pawnsHome = 0,
            ruleset = Ruleset.QUICK,
            sixes = sixes,
        )
        lastResult = result
        onMatchFinished?.invoke(result)
    }

    private fun showBanner(text: String, who: Int) {
        val s = state ?: return
        banner = Banner(bannerId++, text, s.players[who].color)
    }

    companion object {
        const val JUMP_MS = 750
    }
}
