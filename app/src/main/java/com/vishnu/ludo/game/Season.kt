package com.vishnu.ludo.game

/**
 * The free season pass: 4-week seasons, 30 levels earned with match XP. Every level has a free reward; a
 * bonus reward next to it opens with a short video. Levels 10, 20 and 30 give season-only items.
 */
object Season {
    const val DAYS = 28
    const val LEVELS = 30
    const val XP_PER_LEVEL = 150

    /** Season 1 started on Monday 2026-11-30. */
    private const val START_DAY = 20_787L

    fun index(epochDay: Long): Int = ((epochDay - START_DAY).coerceAtLeast(0) / DAYS).toInt() + 1
    fun daysLeft(epochDay: Long): Int = (DAYS - ((epochDay - START_DAY).coerceAtLeast(0) % DAYS)).toInt()

    fun level(xp: Int): Int = (xp / XP_PER_LEVEL).coerceAtMost(LEVELS)
    fun progress(xp: Int): Float = if (level(xp) >= LEVELS) 1f else (xp % XP_PER_LEVEL).toFloat() / XP_PER_LEVEL

    sealed interface Reward {
        data class Coins(val amount: Int) : Reward
        /** A season-only item (kind: dice, frame or board). If already owned, [fallbackCoins] are paid instead. */
        data class Item(val kind: String, val id: String, val fallbackCoins: Int) : Reward
        data object FreeSpin : Reward
    }

    fun free(level: Int): Reward = when (level) {
        10 -> Reward.Item("dice", "season", 2_000)
        20 -> Reward.Item("frame", "season", 3_000)
        30 -> Reward.Item("board", "season", 5_000)
        5, 15, 25 -> Reward.FreeSpin
        else -> Reward.Coins(50 + level * 10)
    }

    fun bonus(level: Int): Reward = Reward.Coins(if (level % 5 == 0) 300 + level * 10 else 60 + level * 8)
}
