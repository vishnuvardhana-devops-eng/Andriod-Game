package com.vishnu.ludo.game

/**
 * Snakes & Ladders rules. Squares 1..100 (0 = not on the board yet). Roll and move; a ladder's foot climbs
 * to its top, a snake's head slides to its tail. You need the exact number to land on 100 (otherwise you stay).
 * A six rolls again. The first to 100 wins; the others are ranked by how far they got.
 */
object SnakesLadders {
    const val GOAL = 100

    /** Ladder foot to top. */
    val LADDERS: Map<Int, Int> = mapOf(4 to 25, 13 to 46, 33 to 49, 42 to 63, 50 to 69, 62 to 81, 74 to 92)

    /** Snake head to tail. */
    val SNAKES: Map<Int, Int> = mapOf(27 to 5, 40 to 3, 43 to 18, 54 to 31, 66 to 45, 76 to 58, 89 to 53, 99 to 41)

    data class State(
        val players: List<Player>,
        val positions: List<Int>,
        val current: Int = 0,
        val dice: Int? = null,
        val winner: Int? = null,
        val sixesInRow: Int = 0,
    ) {
        val over: Boolean get() = winner != null
        val currentPlayer: Player get() = players[current]

        /** Player indices best first: the winner, then by position. */
        fun ranking(): List<Int> = players.indices.sortedWith(compareByDescending<Int> { it == winner }.thenByDescending { positions[it] })
    }

    fun newGame(players: List<Player>): State = State(players, List(players.size) { 0 })

    /** What one roll does: the squares walked, where a snake or ladder took the pawn, and the new state. */
    data class Move(val path: List<Int>, val jumpTo: Int?, val state: State, val extraTurn: Boolean)

    fun roll(s: State, dice: Int): Move {
        require(dice in 1..6 && !s.over)
        val from = s.positions[s.current]
        val target = from + dice
        val path = if (target > GOAL) emptyList() else (from + 1..target).toList()
        val landed = if (target > GOAL) from else target
        val jump = LADDERS[landed] ?: SNAKES[landed]
        val end = jump ?: landed
        val positions = s.positions.toMutableList().also { it[s.current] = end }
        val won = end == GOAL
        val sixes = if (dice == 6) s.sixesInRow + 1 else 0
        // Three sixes in a row ends the turn, like Ludo.
        val again = dice == 6 && sixes < 3 && !won
        val next = when {
            won -> s.current
            again -> s.current
            else -> (s.current + 1) % s.players.size
        }
        return Move(
            path = path,
            jumpTo = jump,
            state = s.copy(positions = positions, current = next, dice = dice, winner = if (won) s.current else null, sixesInRow = if (again) sixes else 0),
            extraTurn = again,
        )
    }

    /** Grid cell (column, row from the top) of [square], in the zig-zag numbering of a real board. */
    fun cell(square: Int): Pair<Int, Int> {
        val i = (square.coerceIn(1, GOAL)) - 1
        val rowFromBottom = i / 10
        val inRow = i % 10
        val col = if (rowFromBottom % 2 == 0) inRow else 9 - inRow
        return col to (9 - rowFromBottom)
    }
}
