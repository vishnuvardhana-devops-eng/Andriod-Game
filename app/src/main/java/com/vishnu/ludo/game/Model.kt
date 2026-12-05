package com.vishnu.ludo.game

/** Progress value for a token still sitting in its home yard. */
const val YARD = -1

/** Last progress index on the shared 52-square main track (relative to the token's own start). */
const val LAST_TRACK = 50

/** Progress value of a token that has reached the centre. 51..55 are the coloured home path. */
const val FINISH = 56

const val TRACK_SIZE = 52
const val TOKENS_PER_PLAYER = 4

/** Seats are listed clockwise, which is also the turn order. */
enum class PlayerColor(val displayName: String, val startIndex: Int) {
    RED("Red", 0),
    GREEN("Green", 13),
    YELLOW("Yellow", 26),
    BLUE("Blue", 39),
}

data class Player(
    val color: PlayerColor,
    val name: String,
    val isBot: Boolean,
    /** Emoji avatar shown in the player panel. */
    val avatar: String = if (isBot) "bot:aarav" else "😎",
)

data class Token(
    val color: PlayerColor,
    val id: Int,
    val progress: Int = YARD,
) {
    val inYard: Boolean get() = progress == YARD
    val isFinished: Boolean get() = progress == FINISH
    val onMainTrack: Boolean get() = progress in 0..LAST_TRACK
    val inHomePath: Boolean get() = progress in (LAST_TRACK + 1) until FINISH

    fun sameAs(other: Token) = color == other.color && id == other.id
}

enum class Phase { ROLL, MOVE, ANIMATING, GAME_OVER }

/**
 * CLASSIC: everyone starts in the yard and must bring all 4 pawns home.
 * QUICK:   every pawn starts unlocked on its start square, and the first to bring 2 pawns home wins.
 */
enum class Ruleset(val title: String, val tagline: String, val pawnsToWin: Int, val startUnlocked: Boolean) {
    CLASSIC("Classic", "All 4 pawns home · needs a 6 to unlock", 4, false),
    QUICK("Quick", "Pawns start unlocked · first 2 home wins", 2, true),
}

data class GameState(
    val players: List<Player>,
    val tokens: List<Token>,
    val currentIndex: Int = 0,
    val dice: Int? = null,
    val phase: Phase = Phase.ROLL,
    val consecutiveSixes: Int = 0,
    val winners: List<PlayerColor> = emptyList(),
    val message: String = "",
    val ruleset: Ruleset = Ruleset.CLASSIC,
) {
    val currentPlayer: Player get() = players[currentIndex]

    fun tokensOf(color: PlayerColor): List<Token> = tokens.filter { it.color == color }

    fun homeCount(color: PlayerColor): Int = tokensOf(color).count { it.isFinished }

    /** True once [color] has brought home as many pawns as the ruleset needs. */
    fun hasFinished(color: PlayerColor): Boolean = homeCount(color) >= ruleset.pawnsToWin

    fun player(color: PlayerColor): Player? = players.firstOrNull { it.color == color }
}
