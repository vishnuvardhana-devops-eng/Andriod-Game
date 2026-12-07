package com.vishnu.ludo.game

/**
 * Experience and levels. Every match earns XP (more for winning, capturing and bringing pawns home);
 * levels unlock coin tables and pay a reward. Pure Kotlin so it is unit-tested.
 */
object Levels {

    /** XP needed to go from [level] to the next one. */
    fun xpToNext(level: Int): Int = 100 + (level - 1) * 60

    /** Total XP at which [level] starts (level 1 starts at 0). */
    fun xpAtStart(level: Int): Int = (1 until level).sumOf { xpToNext(it) }

    fun levelFor(xp: Int): Int {
        var level = 1
        var need = xpToNext(1)
        var left = xp
        while (left >= need && level < MAX_LEVEL) {
            left -= need
            level++
            need = xpToNext(level)
        }
        return level
    }

    /** 0..1 progress through the current level. */
    fun progress(xp: Int): Float {
        val l = levelFor(xp)
        if (l >= MAX_LEVEL) return 1f
        return (xp - xpAtStart(l)).toFloat() / xpToNext(l)
    }

    const val MAX_LEVEL = 100

    /** XP for one finished match. Coin tables give a bonus that grows with the stake. */
    fun xpForMatch(won: Boolean, rank: Int, players: Int, captures: Int, pawnsHome: Int, entry: Int = 0): Int {
        val base = 20 + if (won) 30 else if (rank == 2 && players > 2) 12 else 0
        val stake = when {
            entry >= 50_000 -> 40
            entry >= 10_000 -> 30
            entry >= 2_500 -> 20
            entry >= 500 -> 10
            entry > 0 -> 5
            else -> 0
        }
        return base + captures * 5 + pawnsHome * 3 + stake
    }

    /** Coins for reaching [level]. */
    fun levelUpCoins(level: Int): Int = 100 + level * 50

    /** Rank shown on the profile and next to the player's avatar. */
    enum class Rank(val title: String, val emoji: String, val from: Int) {
        BRONZE("Bronze", "🥉", 1),
        SILVER("Silver", "🥈", 5),
        GOLD("Gold", "🥇", 10),
        PLATINUM("Platinum", "💠", 20),
        DIAMOND("Diamond", "💎", 30),
        LEGEND("Legend", "👑", 50),
    }

    fun rankFor(level: Int): Rank = Rank.entries.last { level >= it.from }
}
