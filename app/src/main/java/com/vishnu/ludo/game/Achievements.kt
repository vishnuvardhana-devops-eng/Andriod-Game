package com.vishnu.ludo.game

/**
 * Lifetime achievements with tiers (bronze, silver, gold…). Each tier pays coins once.
 * Progress comes from the player's lifetime stats, passed in as [Stat] values.
 */
object Achievements {

    enum class Stat { WINS, PLAYED, CAPTURES, PAWNS_HOME, ONLINE_WINS, SIXES, FLAWLESS, BEST_STREAK, LEVEL, BIGGEST_POT, QUICK_WINS }

    data class Achievement(val id: String, val title: String, val emoji: String, val stat: Stat, val tiers: List<Int>, val describe: String)

    val ALL: List<Achievement> = listOf(
        Achievement("wins", "Champion", "🏆", Stat.WINS, listOf(1, 10, 50, 200, 500), "Win {0} matches"),
        Achievement("played", "Regular", "🎲", Stat.PLAYED, listOf(5, 25, 100, 500, 1000), "Play {0} matches"),
        Achievement("captures", "Hunter", "⚔️", Stat.CAPTURES, listOf(10, 50, 250, 1000), "Capture {0} pawns"),
        Achievement("home", "Homecoming", "🏠", Stat.PAWNS_HOME, listOf(20, 100, 500, 2000), "Bring {0} pawns home"),
        Achievement("online", "Social Star", "🌐", Stat.ONLINE_WINS, listOf(1, 10, 50, 200), "Win {0} online matches"),
        Achievement("sixes", "Lucky Sixes", "🎯", Stat.SIXES, listOf(25, 100, 500, 2000), "Roll {0} sixes"),
        Achievement("flawless", "Untouchable", "🛡️", Stat.FLAWLESS, listOf(1, 5, 25, 100), "Win {0} matches without losing a pawn"),
        Achievement("streak", "On Fire", "🔥", Stat.BEST_STREAK, listOf(3, 5, 10, 20), "Win {0} in a row"),
        Achievement("level", "Veteran", "⭐", Stat.LEVEL, listOf(5, 10, 20, 30, 50), "Reach level {0}"),
        Achievement("pot", "High Roller", "💎", Stat.BIGGEST_POT, listOf(1_000, 10_000, 100_000), "Win a {0}-coin pot"),
        Achievement("quick", "Speedster", "⚡", Stat.QUICK_WINS, listOf(5, 25, 100), "Win {0} Quick matches"),
    )

    /** Coins for reaching tier [tier] (0-based). */
    fun reward(tier: Int): Int = listOf(100, 300, 700, 1_500, 3_000).getOrElse(tier) { 3_000 }

    /** How many tiers [value] has reached. */
    fun tiersReached(a: Achievement, value: Int): Int = a.tiers.count { value >= it }

    /** Tiers reached but not yet collected, over all achievements. */
    fun claimable(values: Map<Stat, Int>, claimed: Map<String, Int>): Int =
        ALL.sumOf { a -> (tiersReached(a, values[a.stat] ?: 0) - (claimed[a.id] ?: 0)).coerceAtLeast(0) }
}
