package com.vishnu.ludo.online

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vishnu.ludo.game.BoardGeometry
import com.vishnu.ludo.game.FINISH
import com.vishnu.ludo.game.GameState
import com.vishnu.ludo.game.LudoEngine
import com.vishnu.ludo.game.Phase
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Ruleset
import com.vishnu.ludo.game.TOKENS_PER_PLAYER
import com.vishnu.ludo.game.Token
import com.vishnu.ludo.game.YARD
import com.vishnu.ludo.ui.Banner
import com.vishnu.ludo.ui.BoardEffect
import com.vishnu.ludo.ui.EffectKind
import com.vishnu.ludo.ui.Fx
import com.vishnu.ludo.ui.GameController
import com.vishnu.ludo.ui.MatchResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Drives one online room: lobby state, and the game screen via [GameController].
 *
 * The database is the source of truth. Every phone (including the one that acted) replays each change
 * from [OnlineGame.last], so all players see the same dice rolls and pawn hops in the same order.
 */
class OnlineViewModel : ViewModel(), GameController {
    companion object {
        /** How long a bot "thinks" before rolling, and before moving after its roll. */
        const val BOT_ROLL_MS = 900L
        const val BOT_MOVE_MS = 650L
    }

    private var service: RoomService? = null
    private var uid: String = ""

    var room by mutableStateOf<Room?>(null)
        private set
    var lobbyError by mutableStateOf<String?>(null)
    var working by mutableStateOf(false)
        private set

    /** Called once when an online match ends, so profile stats and coins can be updated. */
    var onMatchFinished: ((MatchResult) -> Unit)? = null

    private val _fx = MutableSharedFlow<Fx>(extraBufferCapacity = 16)
    val fx: SharedFlow<Fx> = _fx

    // ---- GameController state ----
    override var state by mutableStateOf<GameState?>(null); private set
    override var rolling by mutableStateOf(false); private set
    override var diceFace by mutableIntStateOf(6); private set
    override var movingToken by mutableStateOf<Token?>(null); private set
    override var effects by mutableStateOf<List<BoardEffect>>(emptyList()); private set
    override var banner by mutableStateOf<Banner?>(null); private set
    override var turnSerial by mutableIntStateOf(0); private set
    override var viewTurns by mutableIntStateOf(0); private set
    override var lastResult by mutableStateOf<MatchResult?>(null); private set
    override val turnSeconds: Int get() = (OnlineReferee.TURN_TIMEOUT_MS / 1000).toInt()
    override val playAgainLabel: String get() = "REMATCH"
    override val headline: String get() = "ONLINE · ROOM ${room?.code.orEmpty()}"

    override var reactions by mutableStateOf<Map<PlayerColor, com.vishnu.ludo.ui.Reaction>>(emptyMap()); private set
    override val canReact: Boolean get() = room?.game != null && myColor != null
    private var lastOwnReactionAt = 0L
    private var reactionsJob: Job? = null

    private var observeJob: Job? = null
    private var watchdogJob: Job? = null
    private var botJob: Job? = null
    private var replayJob: Job? = null
    private var updates = Channel<Room>(Channel.UNLIMITED)
    private var shownSeq = -1
    private var reported = false
    /** The local player's sixes, captures and lost pawns in the current match (from the animated updates). */
    private var mySixes = 0
    private var myCaptures = 0
    private var myLost = 0
    private var nextId = 0L
    private var myRollPending = false

    val myColor: PlayerColor? get() = room?.game?.colorOf(uid)
    val myUid: String? get() = uid.ifEmpty { null }

    /** A room code from an invite link, joined as soon as the online screen opens. */
    var pendingCode by mutableStateOf<String?>(null)
    val isHost: Boolean get() = room?.host == uid

    fun attach(service: RoomService, uid: String) {
        this.service = service
        this.uid = uid
    }

    // ---------------- Lobby ----------------

    fun create(me: Member, ruleset: Ruleset, maxPlayers: Int) = lobbyCall {
        val r = service!!.create(me.copy(uid = uid), ruleset, maxPlayers)
        enter(r.code)
    }

    /** When this phone started looking for a quick match (0 = not searching). */
    var searchStartedAt by mutableStateOf(0L)
        private set
    private var lastQuick: Triple<Member, Ruleset, Int>? = null
    private var matchJob: Job? = null

    /** Quick match: play with whoever is looking for the same game right now. */
    fun quickMatch(me: Member, ruleset: Ruleset, players: Int) = lobbyCall {
        lastQuick = Triple(me, ruleset, players)
        val r = service!!.quickMatch(me.copy(uid = uid), ruleset, players)
        searchStartedAt = System.currentTimeMillis()
        enter(r.code)
    }

    /** Runs while waiting in a quick-match room: the host keeps it listed and starts it when it fills up. */
    private fun runMatchmaking() {
        matchJob?.cancel()
        val svc = service ?: return
        matchJob = viewModelScope.launch {
            var hostGoneSince = 0L
            while (isActive) {
                delay(2000)
                val r = room ?: break
                if (!r.isPublic || r.status != RoomStatus.LOBBY) break
                val now = svc.backend.now()
                if (r.host == uid) {
                    if (r.isFull) {
                        runCatching { svc.unlist(r); svc.start(r.code, uid) }
                    } else if (now - r.createdAt >= RoomService.BOT_FILL_MS) {
                        // Nobody (or not enough people) came: computer players take the empty seats.
                        runCatching { svc.unlist(r); svc.fillWithBotsAndStart(r.code, uid) }
                    } else {
                        runCatching { svc.heartbeat(r) }
                    }
                } else {
                    // The host vanished (app closed): look for another table.
                    val hostOnline = r.members[r.host]?.online == true
                    if (!hostOnline) {
                        if (hostGoneSince == 0L) hostGoneSince = now
                        if (now - hostGoneSince > 8_000) { requeue(); break }
                    } else hostGoneSince = 0L
                }
            }
        }
    }

    private fun requeue() {
        val q = lastQuick ?: return
        leaveRoom()
        quickMatch(q.first, q.second, q.third)
    }

    /** Stop searching (leaves the waiting room). */
    fun cancelSearch() {
        searchStartedAt = 0L
        leaveRoom()
    }

    fun join(code: String, me: Member) = lobbyCall {
        when (val res = service!!.join(code.trim(), me.copy(uid = uid))) {
            is JoinResult.Joined -> enter(res.room.code)
            JoinResult.NotFound -> lobbyError = "No room with code $code. Check the code and try again."
            JoinResult.Full -> lobbyError = "That room is already full."
            JoinResult.AlreadyStarted -> lobbyError = "That game has already started."
        }
    }

    fun startGame() = lobbyCall {
        val code = room?.code ?: return@lobbyCall
        if (service!!.start(code, uid) == null) lobbyError = "Need at least 2 players to start."
    }

    /** Leave the room (lobby: removes you; running game: the table plays your turns). */
    fun leaveRoom() {
        val leaving = room
        if (leaving != null && leaving.isPublic && leaving.status == RoomStatus.LOBBY && leaving.host == uid && leaving.members.size == 1) {
            viewModelScope.launch { runCatching { service?.unlist(leaving) } }
        }
        val code = room?.code
        stopObserving()
        room = null
        state = null
        if (code != null) viewModelScope.launch {
            runCatching {
                (service?.backend as? FirebaseRoomBackend)?.stopPresence(code, uid)
                service?.leave(code, uid)
            }
        }
    }

    private fun lobbyCall(block: suspend () -> Unit) {
        if (working) return
        working = true
        lobbyError = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                lobbyError = if ("permission" in e.message.orEmpty().lowercase()) "Not allowed. Please sign in again."
                else "Connection problem. Check your internet and try again."
            } finally {
                working = false
            }
        }
    }

    private fun enter(code: String) {
        stopObserving()
        shownSeq = -1
        reported = false
        mySixes = 0; myCaptures = 0; myLost = 0
        lastResult = null
        effects = emptyList()
        banner = null
        state = null
        updates = Channel(Channel.UNLIMITED)
        val svc = service ?: return
        viewModelScope.launch { runCatching { svc.backend.trackPresence(code, uid) } }
        observeJob = viewModelScope.launch {
            svc.backend.observe(code).collect { r ->
                if (r == null) { lobbyError = "The room was closed."; room = null; state = null; return@collect }
                // A rematch put the room back in the lobby: drop the finished game.
                if (r.game == null && state != null) resetForRematch()
                room = r
                if (r.game != null) updates.trySend(r)
            }
        }
        replayJob = viewModelScope.launch { for (r in updates) replay(r) }
        runMatchmaking()
        reactions = emptyMap()
        reactionsJob = viewModelScope.launch {
            runCatching {
                svc.backend.observeReactions(code).collect { all ->
                    val g = room?.game ?: return@collect
                    val now = svc.backend.now()
                    reactions = all.mapNotNull { (who, v) ->
                        val (key, at) = v
                        val color = g.colorOf(who) ?: return@mapNotNull null
                        // Old ones (from before we arrived) are not replayed.
                        if (now - at > com.vishnu.ludo.ui.Reactions.SHOW_MS || !com.vishnu.ludo.ui.Reactions.isValid(key)) null
                        else color to com.vishnu.ludo.ui.Reaction(at, key)
                    }.toMap()
                }
            }
        }
        botJob = viewModelScope.launch {
            // The host's phone plays the bots' turns, at a human pace, once everyone has seen the last action.
            var seenSeq = -1
            var seenAt = 0L
            while (isActive) {
                delay(250)
                val r = room ?: continue
                val g = r.game ?: continue
                if (r.status != RoomStatus.PLAYING || !r.hasBots) continue
                val driver = r.host == uid || r.members[r.host]?.online != true && r.humans.filter { it.online }.minByOrNull { it.uid }?.uid == uid
                if (!driver) continue
                val botTurn = r.members[g.uidOf(g.current) ?: ""]?.isBot == true
                if (!botTurn || g.seq != shownSeq || rolling || movingToken != null) { seenSeq = -1; continue }
                val now = System.currentTimeMillis()
                if (seenSeq != g.seq) { seenSeq = g.seq; seenAt = now; continue }
                val think = if (g.phase == Phase.ROLL) BOT_ROLL_MS else BOT_MOVE_MS
                if (now - seenAt >= think) {
                    seenSeq = -1
                    runCatching { svc.botStep(r.code, g.seq) }
                }
            }
        }
        watchdogJob = viewModelScope.launch {
            while (isActive) {
                delay(3000)
                val r = room ?: continue
                if (r.status == RoomStatus.PLAYING && OnlineReferee.isStale(r, svc.backend.now())) {
                    runCatching { svc.autoPlayIfStale(r.code) }
                }
            }
        }
    }

    private fun stopObserving() {
        observeJob?.cancel(); replayJob?.cancel(); watchdogJob?.cancel(); botJob?.cancel(); reactionsJob?.cancel(); matchJob?.cancel()
        updates.close()
    }

    override fun onCleared() {
        stopObserving()
    }

    // ---------------- Replay ----------------

    private suspend fun replay(r: Room) {
        val g = r.game ?: return
        if (g.seq <= shownSeq) return
        myColor?.let { viewTurns = BoardGeometry.turnsToBottomLeft(it) }
        val target = OnlineReferee.toState(g, r.members)
        val before = state

        val last = g.last
        // A coalesced update (e.g. an auto-play that rolled and moved in one go) can still be animated
        // if the moved pawn is where we last showed it.
        val canAnimateGap = last?.type == ActionType.MOVE && last.color != null &&
            before?.tokens?.firstOrNull { it.color == last.color && it.id == last.tokenId }?.progress == last.from
        if (before == null || shownSeq < 0 || (g.seq != shownSeq + 1 && !canAnimateGap)) {
            // First frame, or we missed several updates: jump straight to the latest state.
            show(r, target)
        } else {
            when (g.last?.type) {
                ActionType.ROLL -> animateRoll(r, g, target)
                ActionType.MOVE -> animateMove(r, g, before, target)
                else -> show(r, target)
            }
        }
        shownSeq = g.seq
        afterUpdate(r)
    }

    private suspend fun animateRoll(r: Room, g: OnlineGame, target: GameState) {
        val last = g.last!!
        if (!rolling) { rolling = true; _fx.tryEmit(Fx.DICE) }
        repeat(if (myRollPending) 4 else 8) { diceFace = Random.nextInt(1, 7); delay(55) }
        myRollPending = false
        diceFace = last.dice
        rolling = false
        val name = target.player(last.color ?: g.current)?.name ?: "Player"
        if (last.dice == 6) { _fx.tryEmit(Fx.SIX); banner = Banner(nextId++, "SIX!", last.color ?: g.current) }
        if (last.dice == 6 && last.color == myColor) mySixes++
        if (g.current != last.color) {
            // The roll ended the turn (no moves, or three sixes): hold the dice briefly so everyone sees it.
            state = state?.copy(dice = last.dice, message = "$name rolled ${last.dice} · no moves")
            delay(900)
        }
        show(r, target)
    }

    private suspend fun animateMove(r: Room, g: OnlineGame, before: GameState, target: GameState) {
        val last = g.last!!
        val color = last.color ?: return show(r, target)
        val token = before.tokens.firstOrNull { it.color == color && it.id == last.tokenId } ?: return show(r, target)
        val dest = g.tokens[color.ordinal * TOKENS_PER_PLAYER + last.tokenId].let { if (it == YARD) token.progress else it }
        diceFace = last.dice
        var working = before.copy(dice = last.dice, phase = Phase.ANIMATING)
        if (token.inYard) {
            working = step(working, token, 0)
            _fx.tryEmit(Fx.OPEN)
            effect(EffectKind.OPEN, BoardGeometry.tokenCenter(token.copy(progress = 0)), color)
            delay(260)
        } else {
            var p = token.progress
            while (p < dest) {
                p++
                working = step(working, token, p)
                _fx.tryEmit(Fx.STEP)
                delay(150)
            }
        }
        movingToken = null

        // Captures: opponents that were on the board before and are back in the yard now.
        val captured = before.tokens.filter { t ->
            t.color != color && t.progress >= 0 && target.tokens.firstOrNull { it.sameAs(t) }?.inYard == true
        }
        if (captured.isNotEmpty()) {
            if (color == myColor) myCaptures += captured.size
            myLost += captured.count { it.color == myColor }
            _fx.tryEmit(Fx.CAPTURE)
            captured.forEach { effect(EffectKind.CAPTURE, BoardGeometry.tokenCenter(it), it.color) }
            banner = Banner(nextId++, "CAPTURED!", color)
        }
        if (dest == FINISH) {
            _fx.tryEmit(Fx.HOME)
            effect(EffectKind.HOME, BoardGeometry.FINISH_SPOT.getValue(color), color)
            banner = Banner(nextId++, "HOME!", color)
        }
        if (color in g.winners && color !in before.winners) _fx.tryEmit(Fx.WIN)
        show(r, target)
    }

    private fun step(base: GameState, token: Token, progress: Int): GameState {
        val moved = token.copy(progress = progress)
        movingToken = moved
        val s = base.copy(tokens = base.tokens.map { if (it.sameAs(token)) moved else it })
        state = s
        return s
    }

    private fun show(r: Room, target: GameState) {
        val g = r.game!!
        val prev = state
        state = target.copy(message = message(r, target))
        if (prev == null || prev.currentPlayer.color != target.currentPlayer.color || prev.phase != target.phase) {
            turnSerial++
            if (prev != null && prev.currentPlayer.color != target.currentPlayer.color) _fx.tryEmit(Fx.TURN)
        }
        if (g.phase != Phase.ROLL) diceFace = g.dice.coerceIn(1, 6)
    }

    private fun message(r: Room, s: GameState): String {
        val g = r.game!!
        if (g.phase == Phase.GAME_OVER) {
            val champ = s.player(g.winners.first())
            return if (champ?.color == myColor) "You win!" else "${champ?.name} wins!"
        }
        val p = s.currentPlayer
        val mine = p.color == myColor
        val offline = r.members[g.uidOf(p.color)]?.online == false
        return when {
            g.phase == Phase.MOVE && mine -> "Rolled ${g.dice} · tap a token"
            g.phase == Phase.MOVE -> "${p.name} rolled ${g.dice}"
            mine -> "Your turn · tap the dice"
            offline -> "${p.name} is offline · auto-playing soon"
            else -> "${p.name}'s turn"
        }
    }

    private fun afterUpdate(r: Room) {
        val g = r.game ?: return
        if (g.phase == Phase.GAME_OVER && !reported) {
            reported = true
            val me = myColor ?: return
            val result = MatchResult(
                rank = g.winners.indexOf(me) + 1,
                players = g.seats.size,
                captures = myCaptures,
                pawnsHome = (0 until TOKENS_PER_PLAYER).count { g.tokens[me.ordinal * TOKENS_PER_PLAYER + it] == FINISH },
                ruleset = g.ruleset,
                online = true,
                withBots = r.hasBots,
                sixes = mySixes,
                pawnsLost = myLost,
            )
            lastResult = result
            onMatchFinished?.invoke(result)
            return
        }
        // Only one sensible move? Play it for the local player.
        if (g.current == myColor && g.phase == Phase.MOVE) {
            OnlineReferee.singleChoice(r)?.let { id ->
                viewModelScope.launch { delay(350); runCatching { service?.move(r.code, uid, id) } }
            }
        }
    }

    private fun effect(kind: EffectKind, at: Pair<Float, Float>, color: PlayerColor) {
        effects = (effects + BoardEffect(nextId++, kind, at.first, at.second, color)).takeLast(6)
    }

    // ---------------- GameController actions ----------------

    override fun movableNow(): List<Token> {
        val s = state ?: return emptyList()
        val r = room ?: return emptyList()
        val g = r.game ?: return emptyList()
        if (g.phase != Phase.MOVE || g.current != myColor || s.phase != Phase.MOVE || g.seq != shownSeq) return emptyList()
        return LudoEngine.movableTokens(s, g.dice)
    }

    override fun canRoll(color: PlayerColor): Boolean {
        val g = room?.game ?: return false
        return color == myColor && g.current == color && g.phase == Phase.ROLL && !rolling && g.seq == shownSeq
    }

    override fun onDiceTapped(color: PlayerColor) {
        if (!canRoll(color)) return
        val code = room?.code ?: return
        rolling = true
        myRollPending = true
        _fx.tryEmit(Fx.DICE)
        viewModelScope.launch {
            val ok = runCatching { service?.roll(code, uid, Random.nextInt(1, 7)) }.getOrNull()
            if (ok == null) { rolling = false; myRollPending = false }
        }
    }

    override fun onTokenTapped(token: Token) {
        if (movableNow().none { it.sameAs(token) }) return
        val code = room?.code ?: return
        state = state?.copy(phase = Phase.ANIMATING)
        viewModelScope.launch { runCatching { service?.move(code, uid, token.id) } }
    }

    override fun autoPlay(serial: Int) {
        val code = room?.code ?: return
        viewModelScope.launch { runCatching { service?.autoPlayIfStale(code) } }
    }

    override fun isYou(p: Player): Boolean = p.color == myColor

    override fun react(key: String) {
        val code = room?.code ?: return
        if (!canReact || !com.vishnu.ludo.ui.Reactions.isValid(key)) return
        val now = System.currentTimeMillis()
        if (now - lastOwnReactionAt < com.vishnu.ludo.ui.Reactions.COOLDOWN_MS) return
        lastOwnReactionAt = now
        // Show it at once; the database echo replaces it with the same key.
        myColor?.let { reactions = reactions + (it to com.vishnu.ludo.ui.Reaction(now, key)) }
        viewModelScope.launch { runCatching { service?.backend?.sendReaction(code, uid, key) } }
    }

    private fun resetForRematch() {
        runMatchmaking()
        state = null
        shownSeq = -1
        reported = false
        mySixes = 0; myCaptures = 0; myLost = 0
        lastResult = null
        effects = emptyList()
        banner = null
        reactions = emptyMap()
        rolling = false
        movingToken = null
    }

    /** Rematch: the room goes back to its lobby with everyone still here; the host starts again. */
    override fun restart() {
        val code = room?.code ?: return
        viewModelScope.launch {
            val r = runCatching { service?.rematch(code, uid) }.getOrNull()
            if (r == null) leaveRoom() else resetForRematch()
        }
    }

    override fun quit() = leaveRoom()
}
