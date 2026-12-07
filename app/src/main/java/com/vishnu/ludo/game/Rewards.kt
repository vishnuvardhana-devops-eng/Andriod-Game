package com.vishnu.ludo.game

/**
 * Coin economy rules. Pure Kotlin so it is unit-tested and could move to a server later.
 */
object Rewards {

    const val WELCOME_BONUS = 500

    /** The free chest refills this often. */
    const val FREE_CHEST_MS = 4 * 60 * 60 * 1000L

    /** Coins in a free chest. */
    fun freeChestCoins(random: kotlin.random.Random = kotlin.random.Random.Default): Int = 60 + random.nextInt(0, 10) * 10

    /** 7-day login calendar. Day 7 is the big chest; after it the cycle starts again. */
    val DAILY: List<Int> = listOf(50, 75, 100, 150, 200, 300, 500)

    data class MatchCoins(val placement: Int, val captures: Int, val pawns: Int) {
        val total: Int get() = placement + captures + pawns
    }

    /** Coins for one finished vs-computer match. */
    fun forMatch(rank: Int, players: Int, captures: Int, pawnsHome: Int, ruleset: Ruleset): MatchCoins {
        val winBase = if (ruleset == Ruleset.QUICK) 80 else 150
        // Bigger tables pay more for a win.
        val tableBonus = (players - 2) * 25
        val placement = when (rank) {
            1 -> winBase + tableBonus
            2 -> if (players > 2) 40 else 0
            3 -> if (players > 3) 15 else 0
            else -> 0
        }
        return MatchCoins(placement = placement, captures = captures * 10, pawns = pawnsHome * 5)
    }

    /** State of the daily calendar on a given day. */
    data class DailyState(
        /** Whether a reward can be claimed today. */
        val available: Boolean,
        /** Which calendar day (0..6) today's reward is, or the last claimed one if not available. */
        val dayIndex: Int,
    ) {
        val coins: Int get() = DAILY[dayIndex]
    }

    /**
     * @param lastClaimDay epoch day of the last claim, or -1 if never claimed.
     * @param lastIndex calendar index claimed on [lastClaimDay].
     * @param today current epoch day.
     */
    fun daily(lastClaimDay: Long, lastIndex: Int, today: Long): DailyState = when {
        lastClaimDay < 0 -> DailyState(true, 0)
        today == lastClaimDay -> DailyState(false, lastIndex)
        today == lastClaimDay + 1 -> DailyState(true, (lastIndex + 1) % DAILY.size)
        today < lastClaimDay -> DailyState(false, lastIndex) // clock moved backwards: don't pay twice
        else -> DailyState(true, 0) // missed a day: streak resets
    }
}
