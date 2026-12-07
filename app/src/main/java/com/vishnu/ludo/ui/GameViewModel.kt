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
import com.vishnu.ludo.game.Ruleset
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

enum class EffectKind { CAPTURE, HOME, OPEN }

/** A short particle burst drawn on the board at grid position ([x], [y]). */
data class BoardEffect(val id: Long, val kind: EffectKind, val x: Float, val y: Float, val color: PlayerColor)

/** Big pop-up text such as "SIX!" or "CAPTURED!". */
data class Banner(val id: Long, val text: String, val color: PlayerColor)

/** Seconds a human gets to act before the game plays for them. */
const val TURN_SECONDS = 20

class GameViewModel : ViewModel(), GameController {

    override var state by mutableStateOf<GameState?>(null)
        private set
    var mode by mutableStateOf(GameMode.VS_COMPUTER)
        private set

    override val headline: String get() = if (mode == GameMode.VS_COMPUTER) "VS COMPUTER" else "PASS & PLAY"
    override val turnSeconds: Int get() = TURN_SECONDS
    override val playAgainLabel: String get() = if (table.entry > 0) "PLAY AGAIN · ${formatCoins(table.entry)} 🪙" else "PLAY AGAIN"

    override fun canRoll(color: PlayerColor): Boolean {
        val s = state ?: return false
        return s.phase == Phase.ROLL && !rolling && !s.currentPlayer.isBot && s.currentPlayer.color == color
    }

    /** True while the dice is tumbling. */
    override var rolling by mutableStateOf(false)
        private set

    /** Face currently shown on the dice (changes rapidly while rolling). */
    override var diceFace by mutableIntStateOf(6)
        private set

    /** The token that is mid-hop, so the UI can lift it above others. */
    override var movingToken by mutableStateOf<Token?>(null)
        private set

    override var effects by mutableStateOf<List<BoardEffect>>(emptyList())
        private set
    override var banner by mutableStateOf<Banner?>(null)
        private set

    /** Changes every time a player must act, so the UI can restart the turn timer ring. */
    override var turnSerial by mutableIntStateOf(0)
        private set

    /** Clockwise quarter turns applied to the board so the local player sits bottom-left, like Ludo King. */
    override var viewTurns by mutableIntStateOf(0)
        private set

    private var nextId = 0L

    private fun effect(kind: EffectKind, at: Pair<Float, Float>, color: PlayerColor) {
        effects = (effects + BoardEffect(nextId++, kind, at.first, at.second, color)).takeLast(6)
    }

    private fun showBanner(text: String, color: PlayerColor) {
        banner = Banner(nextId++, text, color)
    }

    /** Called by the UI when the turn timer runs out: plays the obvious move for the player. */
    override fun autoPlay(serial: Int) {
        val s = state ?: return
        if (serial != turnSerial || s.currentPlayer.isBot) return
        when (s.phase) {
            Phase.ROLL -> onDiceTapped(s.currentPlayer.color)
            Phase.MOVE -> {
                val d = s.dice ?: return
                onTokenTapped(BotBrain.choose(s, d, LudoEngine.movableTokens(s, d)))
            }
            else -> Unit
        }
    }

    private val _fx = MutableSharedFlow<Fx>(extraBufferCapacity = 16)
    val fx: SharedFlow<Fx> = _fx

    private var gameJob: Job = SupervisorJob(viewModelScope.coroutineContext[Job])
    private val random = Random.Default

    private data class Setup(val mode: GameMode, val players: List<Player>, val ruleset: Ruleset, val table: com.vishnu.ludo.game.Tables.Table)
    private var lastSetup: Setup? = null

    /** The coin table of the current vs-computer match (Practice when free). */
    var table by mutableStateOf(com.vishnu.ludo.game.Tables.ALL.first())
        private set

    /** Pays a table's entry fee; returns false when the player can't afford it. Set by the activity. */
    var payEntry: ((Int) -> Boolean)? = null

    /** Called when "play again" at a coin table can't be paid for (the game closes; the activity offers coins). */
    var onCantAfford: ((Int) -> Unit)? = null

    /** Called when a pass & play match ends (the phone's owner gets a small reward). */
    var onPassAndPlayFinished: (() -> Unit)? = null

    /** Called once when a vs-computer match ends, so the profile can record it. */
    var onMatchFinished: ((MatchResult) -> Unit)? = null

    /** Result of the last finished vs-computer match (drives the coin reward on the winner screen). */
    override var lastResult by mutableStateOf<MatchResult?>(null)
        private set

    /** Captures made by the local player in the current match. */
    private var myCaptures = 0
    /** Sixes the local player rolled, and how many of their pawns were captured. */
    private var mySixes = 0
    private var myLost = 0

    /** Starts a match. At a coin table the entry is paid first; returns false (and starts nothing) if it can't be. */
    fun start(
        mode: GameMode,
        players: List<Player>,
        ruleset: Ruleset = Ruleset.CLASSIC,
        table: com.vishnu.ludo.game.Tables.Table = com.vishnu.ludo.game.Tables.ALL.first(),
    ): Boolean {
        val t = if (mode == GameMode.VS_COMPUTER) table else com.vishnu.ludo.game.Tables.ALL.first()
        if (t.entry > 0 && payEntry?.invoke(t.entry) == false) return false
        gameJob.cancel()
        gameJob = SupervisorJob(viewModelScope.coroutineContext[Job])
        this.mode = mode
        this.table = t
        lastSetup = Setup(mode, players, ruleset, t)
        myCaptures = 0
        mySixes = 0
        myLost = 0
        reactions = emptyMap()
        lastResult = null
        val first = players.indexOfFirst { !it.isBot }.coerceAtLeast(0)
        viewTurns = com.vishnu.ludo.game.BoardGeometry.turnsToBottomLeft(players[first].color)
        val s = LudoEngine.newGame(players, ruleset)
        state = s.copy(currentIndex = first, message = turnText(players[first]))
        rolling = false
        movingToken = null
        diceFace = 6
        effects = emptyList()
        banner = null
        turnSerial++
        scheduleBot()
        return true
    }

    override fun restart() {
        val setup = lastSetup ?: return
        if (!start(setup.mode, setup.players, setup.ruleset, setup.table)) {
            quit()
            onCantAfford?.invoke(setup.table.entry)
        }
    }

    override fun quit() {
        gameJob.cancel()
        state = null
    }

    /** Tokens the current human player may move right now (drives the highlight). */
    override fun movableNow(): List<Token> {
        val s = state ?: return emptyList()
        if (s.phase != Phase.MOVE) return emptyList()
        val d = s.dice ?: return emptyList()
        return LudoEngine.movableTokens(s, d)
    }

    override fun onDiceTapped(color: PlayerColor) {
        val s = state ?: return
        if (s.phase != Phase.ROLL || rolling || s.currentPlayer.isBot || s.currentPlayer.color != color) return
        rolling = true
        launch { roll() }
    }

    override fun onTokenTapped(token: Token) {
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
        if (dice == 6 && mode == GameMode.VS_COMPUTER && !s.currentPlayer.isBot) mySixes++

        if (sixes == 3) {
            state = s.copy(phase = Phase.ANIMATING, message = "Three 6s! $name loses the turn")
            showBanner("3 SIXES!", s.currentPlayer.color)
            delay(1100)
            passTurn()
            return
        }
        if (dice == 6) {
            _fx.tryEmit(Fx.SIX)
            showBanner("SIX!", s.currentPlayer.color)
        }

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
                move(s, BotBrain.choose(s, dice, options, skill = table.botSkill, random = random))
            }
            else -> {
                state = s.copy(phase = Phase.MOVE, message = "Rolled $dice · tap a token")
                turnSerial++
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
            effect(EffectKind.OPEN, com.vishnu.ludo.game.BoardGeometry.tokenCenter(token.copy(progress = 0)), token.color)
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

        if (outcome.captured.isNotEmpty()) {
            if (mode == GameMode.VS_COMPUTER && !before.currentPlayer.isBot) myCaptures += outcome.captured.size
            if (mode == GameMode.VS_COMPUTER) myLost += outcome.captured.count { c -> before.players.any { p -> p.color == c.color && !p.isBot } }
            _fx.tryEmit(Fx.CAPTURE)
            outcome.captured.forEach { effect(EffectKind.CAPTURE, com.vishnu.ludo.game.BoardGeometry.tokenCenter(it), it.color) }
            showBanner("CAPTURED!", color)
            // Computer players have a little personality: gloating or sulking now and then.
            if (before.currentPlayer.isBot && random.nextFloat() < 0.6f) botReact(color, listOf("e:😎", "e:🤣", "e:🔥", "p:8"))
            outcome.captured.map { it.color }.distinct().forEach { victim ->
                if (before.player(victim)?.isBot == true && random.nextFloat() < 0.5f) botReact(victim, listOf("e:😭", "e:😡", "e:😱", "p:5"))
            }
        }
        if (outcome.reachedHome) {
            _fx.tryEmit(Fx.HOME)
            effect(EffectKind.HOME, com.vishnu.ludo.game.BoardGeometry.FINISH_SPOT.getValue(color), color)
            showBanner("HOME!", color)
        }

        if (s.hasFinished(color) && color !in s.winners) {
            s = s.copy(winners = s.winners + color)
            _fx.tryEmit(Fx.WIN)
        }

        val stillPlaying = s.players.filter { it.color !in s.winners }
        val humansLeft = stillPlaying.count { !it.isBot }
        val gameOver = stillPlaying.size <= 1 ||
            (mode == GameMode.VS_COMPUTER && humansLeft == 0)
        if (gameOver) {
            val final = s.copy(
                winners = s.winners + stillPlaying.map { it.color },
                phase = Phase.GAME_OVER,
            )
            val champ = final.player(final.winners.first())!!
            state = final.copy(message = if (isYou(champ)) "You win!" else "${champ.name} wins!")
            reportResult(final)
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
            turnSerial++
            scheduleBot()
        } else {
            state = s
            if (outcome.captured.isNotEmpty()) delay(200)
            passTurn()
        }
    }

    // ---- Reactions ----
    override var reactions by mutableStateOf<Map<PlayerColor, Reaction>>(emptyMap())
        private set
    private var reactionId = 0L
    private var lastOwnReactionAt = 0L

    override val canReact: Boolean get() = state != null

    override fun react(key: String) {
        val s = state ?: return
        if (!Reactions.isValid(key)) return
        val now = System.currentTimeMillis()
        if (now - lastOwnReactionAt < Reactions.COOLDOWN_MS) return
        lastOwnReactionAt = now
        // Vs computer: the human player; pass & play: whoever's turn it is.
        val color = if (mode == GameMode.VS_COMPUTER) s.players.firstOrNull { !it.isBot }?.color else s.currentPlayer.color
        if (color != null) reactions = reactions + (color to Reaction(reactionId++, key))
        // Sometimes a computer player answers back.
        if (mode == GameMode.VS_COMPUTER && random.nextFloat() < 0.35f) {
            s.players.filter { it.isBot }.randomOrNull(random)?.let { botReact(it.color, listOf("e:😂", "e:😎", "p:0", "p:4", "e:🙏")) }
        }
    }

    private fun botReact(color: PlayerColor, keys: List<String>) {
        val key = keys.random(random)
        viewModelScope.launch(gameJob) {
            delay(500L + random.nextLong(900))
            reactions = reactions + (color to Reaction(reactionId++, key))
        }
    }

    /** In a vs-computer match the only human is the person holding the phone. */
    override fun isYou(p: Player): Boolean = mode == GameMode.VS_COMPUTER && !p.isBot

    private fun reportResult(final: GameState) {
        if (mode == GameMode.PASS_AND_PLAY) { onPassAndPlayFinished?.invoke(); return }
        if (mode != GameMode.VS_COMPUTER) return
        val me = final.players.firstOrNull { !it.isBot } ?: return
        val result = MatchResult(
            rank = final.winners.indexOf(me.color) + 1,
            players = final.players.size,
            captures = myCaptures,
            sixes = mySixes,
            pawnsLost = myLost,
            pawnsHome = final.homeCount(me.color),
            ruleset = final.ruleset,
            entry = table.entry,
        )
        lastResult = result
        onMatchFinished?.invoke(result)
    }

    private fun turnText(p: Player): String = when {
        p.isBot -> "${p.name} is thinking…"
        isYou(p) -> "Your turn · tap the dice"
        else -> "${p.name}'s turn · tap the dice"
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
            message = turnText(p),
        )
        _fx.tryEmit(Fx.TURN)
        turnSerial++
        scheduleBot()
    }
}
