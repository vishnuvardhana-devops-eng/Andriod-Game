package com.vishnu.ludo.game

import java.time.LocalDate

/**
 * The season pass. Each season lasts 4 weeks and has 30 levels, earned with season XP from every match.
 *
 *  - FREE track: everyone collects a reward at every level (coins, spins, and season items at 10 and 30).
 *  - GOLD track: unlocked by buying that season's Gold Pass (Google Play, or coins). Bigger rewards at every
 *    level, two Gold-only items, and +50% season XP. Bought after reaching levels? Their gold rewards are
 *    waiting to be collected straight away.
 *
 * At the end of a season, progress resets and a new themed season begins; season items stay owned for good.
 */
object Season {
    const val DAYS = 28
    const val LEVELS = 30
    const val XP_PER_LEVEL = 150

    /** Gold Pass price in coins (for players who'd rather not pay money). */
    const val GOLD_PASS_COINS = 6_000

    /** Gold Pass holders earn this much more season XP (percent). */
    const val GOLD_XP_BONUS_PERCENT = 50

    /** Season XP for watching a short video, a few times a day. */
    const val VIDEO_XP = 50
    const val VIDEO_XP_PER_DAY = 3

    /** Season 1 started on Monday 2026-11-30. */
    private const val START_DAY = 20_787L

    private val NAMES = listOf(
        "Royal Winter", "Rangoli Rush", "Holi Colours", "Summer Champions",
        "Monsoon Masti", "Cricket Fever", "Festival of Lights", "Golden Kings",
    )

    fun index(epochDay: Long): Int = ((epochDay - START_DAY).coerceAtLeast(0) / DAYS).toInt() + 1
    fun daysLeft(epochDay: Long): Int = (DAYS - ((epochDay - START_DAY).coerceAtLeast(0) % DAYS)).toInt()

    /** Theme name of season [index] (1-based). */
    fun name(index: Int): String = NAMES[(index - 1).mod(NAMES.size)]

    /** First and last calendar day of season [index]. */
    fun startDate(index: Int): LocalDate = LocalDate.ofEpochDay(START_DAY + (index - 1).toLong() * DAYS)
    fun endDate(index: Int): LocalDate = startDate(index).plusDays(DAYS - 1L)

    fun level(xp: Int): Int = (xp / XP_PER_LEVEL).coerceAtMost(LEVELS)
    fun progress(xp: Int): Float = if (level(xp) >= LEVELS) 1f else (xp % XP_PER_LEVEL).toFloat() / XP_PER_LEVEL

    /** Season XP actually earned for [xp] match XP. */
    fun earned(xp: Int, gold: Boolean): Int = if (gold) xp + xp * GOLD_XP_BONUS_PERCENT / 100 else xp

    sealed interface Reward {
        data class Coins(val amount: Int) : Reward
        /** A season-only item (kind: dice, frame or board). If already owned, [fallbackCoins] are paid instead. */
        data class Item(val kind: String, val id: String, val fallbackCoins: Int) : Reward
        data object FreeSpin : Reward
    }

    fun free(level: Int): Reward = when (level) {
        10 -> Reward.Item("dice", "season", 2_000)
        30 -> Reward.Item("frame", "season", 3_000)
        5, 15, 25 -> Reward.FreeSpin
        20 -> Reward.Coins(600)
        else -> Reward.Coins(40 + level * 5)
    }

    fun gold(level: Int): Reward = when (level) {
        1 -> Reward.Item("dice", "goldpass", 2_000)
        20 -> Reward.Item("board", "season", 5_000)
        30 -> Reward.Coins(3_000)
        10 -> Reward.Coins(1_000)
        5, 15, 25 -> Reward.Coins(500)
        else -> Reward.Coins(100 + level * 15)
    }

    /** Coins on the gold track (items counted at their coin value): what the pass is worth. */
    val goldValue: Int by lazy {
        (1..LEVELS).sumOf { l ->
            when (val r = gold(l)) {
                is Reward.Coins -> r.amount
                is Reward.Item -> r.fallbackCoins
                Reward.FreeSpin -> 100
            }
        }
    }
}
