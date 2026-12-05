package com.vishnu.ludo.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsTest {

    @Test fun winningPaysMostAndBiggerTablesPayMore() {
        val win2 = Rewards.forMatch(1, 2, 0, 4, Ruleset.CLASSIC).total
        val win4 = Rewards.forMatch(1, 4, 0, 4, Ruleset.CLASSIC).total
        val second4 = Rewards.forMatch(2, 4, 0, 2, Ruleset.CLASSIC).total
        assertTrue(win4 > win2)
        assertTrue(win2 > second4)
    }

    @Test fun capturesAndPawnsAddUp() {
        val c = Rewards.forMatch(4, 4, captures = 3, pawnsHome = 2, ruleset = Ruleset.CLASSIC)
        assertEquals(0, c.placement)
        assertEquals(30 + 10, c.total)
    }

    @Test fun quickWinPaysLessThanClassic() {
        assertTrue(Rewards.forMatch(1, 4, 0, 2, Ruleset.QUICK).placement < Rewards.forMatch(1, 4, 0, 4, Ruleset.CLASSIC).placement)
    }

    @Test fun dailyFirstEverClaim() {
        val s = Rewards.daily(-1, 0, 20000)
        assertTrue(s.available); assertEquals(0, s.dayIndex)
    }

    @Test fun dailyStreakContinuesAndWraps() {
        assertEquals(1, Rewards.daily(100, 0, 101).dayIndex)
        assertEquals(0, Rewards.daily(100, 6, 101).dayIndex)
        assertTrue(Rewards.daily(100, 3, 101).available)
    }

    @Test fun dailyOncePerDayAndResetsAfterGap() {
        assertFalse(Rewards.daily(100, 2, 100).available)
        val gap = Rewards.daily(100, 4, 103)
        assertTrue(gap.available); assertEquals(0, gap.dayIndex)
        assertFalse(Rewards.daily(100, 4, 99).available)
    }
}
