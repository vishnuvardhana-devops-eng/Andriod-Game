package com.vishnu.ludo.online

import com.vishnu.ludo.game.BotBrain
import com.vishnu.ludo.game.GameState
import com.vishnu.ludo.game.LudoEngine
import com.vishnu.ludo.game.Phase
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.TOKENS_PER_PLAYER
import com.vishnu.ludo.game.Token
import com.vishnu.ludo.game.YARD
import kotlin.random.Random

/**
 * Online turn rules. Pure functions: every change goes through a database transaction that runs one of
 * these on the latest room, so all phones agree on the result. Returns null for an illegal action.
 */
object OnlineReferee {

    /** A player has this long to act before the table plays the move for them. */
    const val TURN_TIMEOUT_MS = 30_000L

    /** A bot's turn is played by the host's phone; if that phone is gone, any phone plays it after this long. */
    const val BOT_FALLBACK_MS = 8_000L

    /** Seats for 2, 3 and 4 players: two players sit in opposite corners, like the classic board. */
    fun seatColors(count: Int): List<PlayerColor> = when (count) {
        2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
        3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
        else -> PlayerColor.entries
    }

    fun start(room: Room, now: Long): Room? {
        if (room.status != RoomStatus.LOBBY || room.members.size < 2) return null
        val members = room.ordered.take(4)
        val colors = seatColors(members.size)
        val seats = colors.zip(members).associate { (c, m) -> c to m.uid }
        val start = if (room.ruleset.startUnlocked) 0 else YARD
        val game = OnlineGame(
            seats = seats,
            tokens = List(PlayerColor.entries.size * TOKENS_PER_PLAYER) { start },
            current = colors.first(),
            ruleset = room.ruleset,
            seq = 1,
            last = LastAction(ActionType.START),
            turnStartedAt = now,
        )
        return room.copy(status = RoomStatus.PLAYING, game = game)
    }

    /** View an online game as a local [GameState] so the shared engine and UI can use it. */
    fun toState(g: OnlineGame, members: Map<String, Member>): GameState {
        val order = g.seatOrder
        val players = order.map { c ->
            val m = members[g.seats.getValue(c)]
            Player(c, m?.name ?: "Player", isBot = m?.isBot == true, avatar = m?.avatar ?: "😎")
        }
        val tokens = order.flatMap { c -> (0 until TOKENS_PER_PLAYER).map { id -> Token(c, id, g.tokens[c.ordinal * TOKENS_PER_PLAYER + id]) } }
        return GameState(
            players = players,
            tokens = tokens,
            currentIndex = order.indexOf(g.current).coerceAtLeast(0),
            dice = g.dice.takeIf { it > 0 },
            phase = g.phase,
            consecutiveSixes = g.sixes,
            winners = g.winners,
            ruleset = g.ruleset,
        )
    }

    private fun fromState(g: OnlineGame, s: GameState): OnlineGame {
        val tokens = g.tokens.toMutableList()
        s.tokens.forEach { t -> tokens[t.color.ordinal * TOKENS_PER_PLAYER + t.id] = t.progress }
        return g.copy(tokens = tokens, winners = s.winners)
    }

    fun roll(room: Room, uid: String, dice: Int, now: Long, auto: Boolean = false): Room? {
        val g = room.game ?: return null
        if (room.status != RoomStatus.PLAYING || g.phase != Phase.ROLL || dice !in 1..6) return null
        if (!auto && g.uidOf(g.current) != uid) return null
        val sixes = if (dice == 6) g.sixes + 1 else 0
        val last = LastAction(ActionType.ROLL, g.current, dice, auto = auto)
        val state = toState(g, room.members)
        val options = LudoEngine.movableTokens(state, dice)
        val next = when {
            sixes == 3 || options.isEmpty() -> passTurn(g.copy(dice = dice, sixes = 0), now)
            else -> g.copy(dice = dice, sixes = sixes, phase = Phase.MOVE)
        }
        return room.copy(game = next.copy(seq = g.seq + 1, last = last))
    }

    fun move(room: Room, uid: String, tokenId: Int, now: Long, auto: Boolean = false): Room? {
        val g = room.game ?: return null
        if (room.status != RoomStatus.PLAYING || g.phase != Phase.MOVE) return null
        if (!auto && g.uidOf(g.current) != uid) return null
        val state = toState(g, room.members)
        val token = state.tokens.firstOrNull { it.color == g.current && it.id == tokenId } ?: return null
        if (!LudoEngine.canMove(token, g.dice)) return null

        val outcome = LudoEngine.applyMove(state, token, g.dice)
        var s = outcome.state
        if (s.hasFinished(g.current) && g.current !in s.winners) s = s.copy(winners = s.winners + g.current)
        var next = fromState(g, s)
        val last = LastAction(ActionType.MOVE, g.current, g.dice, tokenId, token.progress, auto)

        val stillPlaying = g.seatOrder.filter { it !in next.winners }
        if (stillPlaying.size <= 1) {
            next = next.copy(winners = next.winners + stillPlaying, phase = Phase.GAME_OVER)
            return room.copy(status = RoomStatus.FINISHED, game = next.copy(seq = g.seq + 1, last = last))
        }
        val bonus = (g.dice == 6 || outcome.captured.isNotEmpty() || outcome.reachedHome) && g.current !in next.winners
        next = if (bonus) next.copy(phase = Phase.ROLL, turnStartedAt = now) else passTurn(next.copy(sixes = 0), now)
        return room.copy(game = next.copy(seq = g.seq + 1, last = last))
    }

    private fun passTurn(g: OnlineGame, now: Long): OnlineGame {
        val order = g.seatOrder
        var i = order.indexOf(g.current)
        repeat(order.size) {
            i = (i + 1) % order.size
            if (order[i] !in g.winners) return g.copy(current = order[i], phase = Phase.ROLL, sixes = 0, turnStartedAt = now)
        }
        return g
    }

    /** Whether the current turn has run out (or its player has left/disconnected and a grace period passed). */
    fun isStale(room: Room, now: Long): Boolean {
        val g = room.game ?: return false
        if (room.status != RoomStatus.PLAYING) return false
        val member = g.uidOf(g.current)?.let { room.members[it] }
        val limit = when {
            member?.isBot == true -> BOT_FALLBACK_MS
            member == null || !member.online -> TURN_TIMEOUT_MS / 3
            else -> TURN_TIMEOUT_MS
        }
        return now - g.turnStartedAt >= limit
    }

    /** Plays the current turn for an absent player: roll, then the bot's best move. */
    fun autoPlay(room: Room, now: Long, random: Random = Random.Default): Room? {
        if (!isStale(room, now)) return null
        val g = room.game ?: return null
        return when (g.phase) {
            Phase.ROLL -> {
                val rolled = roll(room, "", random.nextInt(1, 7), now, auto = true) ?: return null
                val rg = rolled.game!!
                if (rg.phase == Phase.MOVE) bestMove(rolled, now) ?: rolled else rolled
            }
            Phase.MOVE -> bestMove(room, now)
            else -> null
        }
    }

    /**
     * One step of a bot's turn, played by a phone in the room: roll when it is the bot's turn to roll, or make
     * the bot's best move after its roll. Null when it is not a bot's turn (or someone else already played it).
     */
    fun botStep(room: Room, now: Long, random: Random = Random.Default): Room? {
        val g = room.game ?: return null
        if (room.status != RoomStatus.PLAYING) return null
        val botUid = g.uidOf(g.current)?.takeIf { room.members[it]?.isBot == true } ?: return null
        return when (g.phase) {
            Phase.ROLL -> roll(room, botUid, random.nextInt(1, 7), now)
            Phase.MOVE -> {
                val state = toState(g, room.members)
                val options = LudoEngine.movableTokens(state, g.dice)
                if (options.isEmpty()) null else move(room, botUid, BotBrain.choose(state, g.dice, options).id, now)
            }
            else -> null
        }
    }

    private fun bestMove(room: Room, now: Long): Room? {
        val g = room.game ?: return null
        val state = toState(g, room.members)
        val options = LudoEngine.movableTokens(state, g.dice)
        if (options.isEmpty()) return null
        val pick = BotBrain.choose(state, g.dice, options)
        return move(room, "", pick.id, now, auto = true)
    }

    /** True when the only sensible choice is obvious, so the client can play it without asking. */
    fun singleChoice(room: Room): Int? {
        val g = room.game ?: return null
        if (g.phase != Phase.MOVE) return null
        val opts = LudoEngine.movableTokens(toState(g, room.members), g.dice)
        return if (opts.map { it.progress }.distinct().size == 1) opts.first().id else null
    }

    fun newCode(random: Random = Random.Default): String = (100000 + random.nextInt(900000)).toString()
}
