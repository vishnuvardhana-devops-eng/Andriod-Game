package com.vishnu.ludo.game

import kotlin.random.Random

/**
 * Daily missions: every day [PER_DAY] missions are drawn from [POOL] (the same ones for everybody on that date).
 * Finished matches (and a few other actions, like spinning the wheel) move them forward; each finished mission
 * pays coins, and finishing all of them opens a bonus chest. Pure Kotlin, so it is unit-tested.
 */
object Missions {

    /** Bump when the pool or [PER_DAY] changes, so a half-done day from an older version starts clean. */
    const val SET_VERSION = 2

    enum class Kind {
        PLAY, WIN, CAPTURE, PAWNS_HOME, WIN_QUICK, WIN_BIG_TABLE, PLAY_ONLINE, TOP_TWO,
        ROLL_SIXES, FLAWLESS_WIN, BIG_CAPTURE, WIN_CLASSIC, PLAY_QUICK, WIN_STREAK, LUCKY_SPIN, SHOP_BUY,
    }

    data class Mission(val kind: Kind, val target: Int, val reward: Int) {
        val title: String
            get() = when (kind) {
                Kind.PLAY -> "Play $target matches"
                Kind.WIN -> if (target == 1) "Win a match" else "Win $target matches"
                Kind.CAPTURE -> "Capture $target pawns"
                Kind.PAWNS_HOME -> "Bring $target pawns home"
                Kind.WIN_QUICK -> "Win a Quick match"
                Kind.WIN_BIG_TABLE -> "Win a 4-player match"
                Kind.PLAY_ONLINE -> "Play a match with friends"
                Kind.TOP_TWO -> "Finish 1st or 2nd $target times"
                Kind.ROLL_SIXES -> "Roll $target sixes"
                Kind.FLAWLESS_WIN -> "Win without losing a pawn"
                Kind.BIG_CAPTURE -> "$target captures in one match"
                Kind.WIN_CLASSIC -> "Win a Classic match"
                Kind.PLAY_QUICK -> "Play $target Quick matches"
                Kind.WIN_STREAK -> "Win $target matches in a row"
                Kind.LUCKY_SPIN -> "Spin the Lucky Wheel"
                Kind.SHOP_BUY -> "Buy something in the Shop"
            }
        val hint: String
            get() = when (kind) {
                Kind.PLAY -> "Any mode counts"
                Kind.WIN -> "Vs computer or online"
                Kind.CAPTURE -> "Knock rivals back to base"
                Kind.PAWNS_HOME -> "Every pawn that reaches home"
                Kind.WIN_QUICK -> "Choose ⚡ Quick in the setup"
                Kind.WIN_BIG_TABLE -> "Pick 4 players"
                Kind.PLAY_ONLINE -> "Create or join a room"
                Kind.TOP_TWO -> "Podium finishes in 3–4 player games"
                Kind.ROLL_SIXES -> "Sixes you roll in any match"
                Kind.FLAWLESS_WIN -> "None of your pawns captured"
                Kind.BIG_CAPTURE -> "Hunt them down in one game"
                Kind.WIN_CLASSIC -> "Choose 👑 Classic in the setup"
                Kind.PLAY_QUICK -> "Short games, fast coins"
                Kind.WIN_STREAK -> "A loss starts the count again"
                Kind.LUCKY_SPIN -> "Free spin on the home screen"
                Kind.SHOP_BUY -> "Dice, boards, pawns or frames"
            }
    }

    val POOL: List<Mission> = listOf(
        Mission(Kind.PLAY, 2, 60),
        Mission(Kind.PLAY, 4, 120),
        Mission(Kind.WIN, 1, 100),
        Mission(Kind.WIN, 3, 240),
        Mission(Kind.CAPTURE, 3, 80),
        Mission(Kind.CAPTURE, 8, 180),
        Mission(Kind.PAWNS_HOME, 6, 70),
        Mission(Kind.PAWNS_HOME, 12, 140),
        Mission(Kind.WIN_QUICK, 1, 90),
        Mission(Kind.WIN_BIG_TABLE, 1, 150),
        Mission(Kind.PLAY_ONLINE, 1, 120),
        Mission(Kind.TOP_TWO, 2, 100),
        Mission(Kind.ROLL_SIXES, 6, 80),
        Mission(Kind.ROLL_SIXES, 12, 150),
        Mission(Kind.FLAWLESS_WIN, 1, 200),
        Mission(Kind.BIG_CAPTURE, 3, 160),
        Mission(Kind.WIN_CLASSIC, 1, 130),
        Mission(Kind.PLAY_QUICK, 2, 70),
        Mission(Kind.WIN_STREAK, 2, 220),
        Mission(Kind.LUCKY_SPIN, 1, 40),
        Mission(Kind.SHOP_BUY, 1, 100),
    )

    const val PER_DAY = 4
    const val CHEST_REWARD = 300

    /** Kinds that a single short session can always finish. */
    private val EASY = setOf(Kind.PLAY, Kind.PAWNS_HOME, Kind.LUCKY_SPIN, Kind.ROLL_SIXES, Kind.PLAY_QUICK)

    /** Today's missions: [PER_DAY] of different kinds, the same for a given day on every phone. */
    fun forDay(day: Long): List<Mission> {
        val r = Random(day * 7919 + 17)
        val picked = mutableListOf<Mission>()
        for (m in POOL.shuffled(r)) {
            if (picked.none { it.kind == m.kind }) picked += m
            if (picked.size == PER_DAY) break
        }
        // Always keep one easy mission so a short session can still finish something.
        if (picked.none { it.kind in EASY }) {
            picked[PER_DAY - 1] = POOL.first { it.kind == Kind.PLAY }
        }
        return picked
    }

    /** What one finished match did, from the player's point of view. */
    data class MatchFacts(
        val rank: Int,
        val players: Int,
        val captures: Int,
        val pawnsHome: Int,
        val quick: Boolean,
        val online: Boolean,
        val sixes: Int = 0,
        /** How many of the player's pawns were captured. */
        val pawnsLost: Int = 0,
    ) {
        val won: Boolean get() = rank == 1
    }

    /** What one finished match adds to a mission (WIN_STREAK is handled by the caller, it can also reset). */
    fun progressFor(m: Mission, f: MatchFacts): Int = when (m.kind) {
        Kind.PLAY -> 1
        Kind.WIN -> if (f.won) 1 else 0
        Kind.CAPTURE -> f.captures
        Kind.PAWNS_HOME -> f.pawnsHome
        Kind.WIN_QUICK -> if (f.won && f.quick) 1 else 0
        Kind.WIN_BIG_TABLE -> if (f.won && f.players >= 4) 1 else 0
        Kind.PLAY_ONLINE -> if (f.online) 1 else 0
        Kind.TOP_TWO -> if (f.rank in 1..2 && f.players >= 3) 1 else 0
        Kind.ROLL_SIXES -> f.sixes
        Kind.FLAWLESS_WIN -> if (f.won && f.pawnsLost == 0) 1 else 0
        Kind.BIG_CAPTURE -> if (f.captures >= m.target) m.target else 0
        Kind.WIN_CLASSIC -> if (f.won && !f.quick) 1 else 0
        Kind.PLAY_QUICK -> if (f.quick) 1 else 0
        Kind.WIN_STREAK -> if (f.won) 1 else 0
        Kind.LUCKY_SPIN, Kind.SHOP_BUY -> 0
    }

    /** Old signature, kept for the tests. */
    fun progressFor(m: Mission, rank: Int, players: Int, captures: Int, pawnsHome: Int, quick: Boolean, online: Boolean): Int =
        progressFor(m, MatchFacts(rank, players, captures, pawnsHome, quick, online))
}
