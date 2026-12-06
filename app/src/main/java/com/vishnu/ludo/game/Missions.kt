package com.vishnu.ludo.game

import kotlin.random.Random

/**
 * Daily missions: every day three missions are drawn from [POOL] (the same three for everybody on that date).
 * Finished matches move them forward; each finished mission pays coins, and finishing all three opens a bonus chest.
 * Pure Kotlin, so it is unit-tested.
 */
object Missions {

    enum class Kind { PLAY, WIN, CAPTURE, PAWNS_HOME, WIN_QUICK, WIN_BIG_TABLE, PLAY_ONLINE, TOP_TWO }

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
            }
    }

    val POOL: List<Mission> = listOf(
        Mission(Kind.PLAY, 2, 60),
        Mission(Kind.PLAY, 3, 90),
        Mission(Kind.WIN, 1, 100),
        Mission(Kind.WIN, 2, 180),
        Mission(Kind.CAPTURE, 3, 80),
        Mission(Kind.CAPTURE, 6, 140),
        Mission(Kind.PAWNS_HOME, 6, 70),
        Mission(Kind.PAWNS_HOME, 10, 110),
        Mission(Kind.WIN_QUICK, 1, 90),
        Mission(Kind.WIN_BIG_TABLE, 1, 150),
        Mission(Kind.PLAY_ONLINE, 1, 120),
        Mission(Kind.TOP_TWO, 2, 100),
    )

    const val PER_DAY = 3
    const val CHEST_REWARD = 250

    /** Today's missions: [PER_DAY] of different kinds, the same for a given day on every phone. */
    fun forDay(day: Long): List<Mission> {
        val r = Random(day * 7919 + 17)
        val picked = mutableListOf<Mission>()
        for (m in POOL.shuffled(r)) {
            if (picked.none { it.kind == m.kind }) picked += m
            if (picked.size == PER_DAY) break
        }
        // Always keep one easy mission so a short session can still finish something.
        if (picked.none { it.kind == Kind.PLAY || it.kind == Kind.PAWNS_HOME }) {
            picked[PER_DAY - 1] = POOL.first { it.kind == Kind.PLAY }
        }
        return picked
    }

    /** What one finished match adds to a mission. */
    fun progressFor(m: Mission, rank: Int, players: Int, captures: Int, pawnsHome: Int, quick: Boolean, online: Boolean): Int {
        val won = rank == 1
        return when (m.kind) {
            Kind.PLAY -> 1
            Kind.WIN -> if (won) 1 else 0
            Kind.CAPTURE -> captures
            Kind.PAWNS_HOME -> pawnsHome
            Kind.WIN_QUICK -> if (won && quick) 1 else 0
            Kind.WIN_BIG_TABLE -> if (won && players >= 4) 1 else 0
            Kind.PLAY_ONLINE -> if (online) 1 else 0
            Kind.TOP_TWO -> if (rank in 1..2 && players >= 3) 1 else 0
        }
    }
}
