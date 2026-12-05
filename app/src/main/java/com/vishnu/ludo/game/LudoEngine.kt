package com.vishnu.ludo.game

/**
 * Pure, side-effect free Ludo rules. Everything here is unit-tested and has no Android dependency,
 * so it can later be reused on a server for online play.
 *
 * Rules implemented (classic Indian Ludo):
 *  - A 6 is needed to bring a token out of the yard onto its start square.
 *  - Rolling a 6, capturing a token, or bringing a token home grants another roll.
 *  - Three 6s in a row forfeits the turn.
 *  - Landing on an opponent on a non-safe square sends it back to its yard.
 *  - Start squares and star squares are safe.
 *  - The exact number is needed to reach home.
 */
object LudoEngine {

    /** Safe squares in global track coordinates: the four start squares and the four stars. */
    val SAFE_SQUARES: Set<Int> = PlayerColor.entries.flatMap { listOf(it.startIndex, (it.startIndex + 8) % TRACK_SIZE) }.toSet()

    fun newGame(players: List<Player>, ruleset: Ruleset = Ruleset.CLASSIC): GameState {
        require(players.size in 2..4) { "Ludo needs 2 to 4 players" }
        val start = if (ruleset.startUnlocked) 0 else YARD
        val tokens = players.flatMap { p -> (0 until TOKENS_PER_PLAYER).map { Token(p.color, it, start) } }
        return GameState(
            players = players,
            tokens = tokens,
            message = "${players[0].name}'s turn",
            ruleset = ruleset,
        )
    }

    /** Global square index (0..51) of a token on the main track, or null if it is not on it. */
    fun globalIndex(color: PlayerColor, progress: Int): Int? =
        if (progress in 0..LAST_TRACK) (color.startIndex + progress) % TRACK_SIZE else null

    fun isSafe(globalIndex: Int): Boolean = globalIndex in SAFE_SQUARES

    fun canMove(token: Token, dice: Int): Boolean = when {
        token.isFinished -> false
        token.inYard -> dice == 6
        else -> token.progress + dice <= FINISH
    }

    fun destination(token: Token, dice: Int): Int = if (token.inYard) 0 else token.progress + dice

    fun movableTokens(state: GameState, dice: Int): List<Token> =
        state.tokensOf(state.currentPlayer.color).filter { canMove(it, dice) }

    data class MoveOutcome(
        val state: GameState,
        val captured: List<Token>,
        val reachedHome: Boolean,
    )

    fun applyMove(state: GameState, token: Token, dice: Int): MoveOutcome {
        require(canMove(token, dice)) { "Illegal move" }
        val dest = destination(token, dice)
        var tokens = state.tokens.map { if (it.sameAs(token)) it.copy(progress = dest) else it }

        val captured = mutableListOf<Token>()
        val landing = globalIndex(token.color, dest)
        if (landing != null && !isSafe(landing)) {
            tokens = tokens.map { other ->
                if (other.color != token.color && globalIndex(other.color, other.progress) == landing) {
                    captured += other
                    other.copy(progress = YARD)
                } else other
            }
        }
        return MoveOutcome(state.copy(tokens = tokens), captured, dest == FINISH)
    }

    /** Next seat that is still playing. */
    fun nextPlayerIndex(state: GameState): Int {
        val n = state.players.size
        var i = state.currentIndex
        repeat(n) {
            i = (i + 1) % n
            if (state.players[i].color !in state.winners) return i
        }
        return state.currentIndex
    }

    /** How many squares opponent [attacker] is behind [targetGlobal] on its own route, or null if it can't reach it. */
    fun distanceBehind(attacker: Token, targetGlobal: Int): Int? {
        val from = globalIndex(attacker.color, attacker.progress) ?: return null
        val dist = (targetGlobal - from + TRACK_SIZE) % TRACK_SIZE
        if (dist == 0) return null
        // The attacker must still be on the main track when it gets there (not turned into its home path).
        return if (attacker.progress + dist <= LAST_TRACK) dist else null
    }
}
