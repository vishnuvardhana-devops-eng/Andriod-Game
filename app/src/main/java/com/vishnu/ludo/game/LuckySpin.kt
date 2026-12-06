package com.vishnu.ludo.game

import kotlin.random.Random

/**
 * Lucky Spin: one free spin every day, plus up to [AD_SPINS_PER_DAY] more for watching a video.
 * Pure Kotlin, so the odds are unit-tested.
 */
object LuckySpin {

    /** A slice of the wheel. [weight] is its relative chance of being hit. */
    data class Prize(val coins: Int, val weight: Int, val jackpot: Boolean = false)

    /** Slices clockwise from the top. Big prizes sit between small ones so the wheel looks balanced. */
    val PRIZES: List<Prize> = listOf(
        Prize(50, 22),
        Prize(250, 6),
        Prize(75, 20),
        Prize(1000, 1, jackpot = true),
        Prize(100, 18),
        Prize(500, 3),
        Prize(40, 20),
        Prize(150, 10),
    )

    const val AD_SPINS_PER_DAY = 3

    /** Picks a slice index with the slices' weights. */
    fun pick(random: Random = Random.Default): Int {
        var roll = random.nextInt(PRIZES.sumOf { it.weight })
        PRIZES.forEachIndexed { i, p ->
            if (roll < p.weight) return i
            roll -= p.weight
        }
        return 0
    }

    /** Average coins per spin, for balancing the economy. */
    val expectedCoins: Double
        get() = PRIZES.sumOf { it.coins.toDouble() * it.weight } / PRIZES.sumOf { it.weight }

    /** Spin allowance for [today], given the day of the last free spin and the ad spins used on [adDay]. */
    data class State(val freeAvailable: Boolean, val adSpinsLeft: Int) {
        val any: Boolean get() = freeAvailable || adSpinsLeft > 0
    }

    fun state(freeDay: Long, adDay: Long, adUsed: Int, today: Long): State = State(
        // A clock moved backwards never hands out a second free spin for the same day.
        freeAvailable = freeDay < 0 || today > freeDay,
        adSpinsLeft = if (adDay == today) (AD_SPINS_PER_DAY - adUsed).coerceAtLeast(0) else AD_SPINS_PER_DAY,
    )
}
