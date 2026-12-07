package com.vishnu.ludo.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TablesAndLevelsTest {
    @Test fun winnerTakesThePot() {
        assertEquals(400, Tables.payout(100, 4, 1))
        assertEquals(0, Tables.payout(100, 4, 2))
        assertEquals(1_000, Tables.byId("silver").pot(2))
    }

    @Test fun tablesGetHarderAndUnlockLater() {
        Tables.ALL.zipWithNext().forEach { (a, b) ->
            assertTrue(b.entry > a.entry)
            assertTrue(b.unlockLevel >= a.unlockLevel)
            assertTrue(b.botSkill >= a.botSkill)
        }
    }

    @Test fun levelsFollowTheXpCurve() {
        assertEquals(1, Levels.levelFor(0))
        assertEquals(1, Levels.levelFor(99))
        assertEquals(2, Levels.levelFor(100))
        assertEquals(3, Levels.levelFor(100 + 160))
        for (l in 1..60) assertEquals(l, Levels.levelFor(Levels.xpAtStart(l)))
        assertEquals(0f, Levels.progress(Levels.xpAtStart(5)), 0.001f)
        assertEquals(Levels.MAX_LEVEL, Levels.levelFor(Int.MAX_VALUE / 2))
    }

    @Test fun winningAndHighStakesGiveMoreXp() {
        val lose = Levels.xpForMatch(false, 4, 4, 0, 0)
        val win = Levels.xpForMatch(true, 1, 4, 0, 0)
        val bigWin = Levels.xpForMatch(true, 1, 4, 0, 0, entry = 10_000)
        assertTrue(lose in 1 until win)
        assertTrue(bigWin > win)
    }

    @Test fun ranks() {
        assertEquals(Levels.Rank.BRONZE, Levels.rankFor(1))
        assertEquals(Levels.Rank.GOLD, Levels.rankFor(12))
        assertEquals(Levels.Rank.LEGEND, Levels.rankFor(80))
    }

    @Test fun lowSkillBotsSometimesMisplay() {
        val players = listOf(Player(PlayerColor.RED, "a", isBot = true), Player(PlayerColor.BLUE, "b", isBot = true))
        val s = LudoEngine.newGame(players, Ruleset.CLASSIC)
        // At full skill the choice is always the scored best.
        val opts = s.tokens.filter { it.color == PlayerColor.RED }
        val best = BotBrain.choose(s, 6, opts)
        repeat(50) { assertEquals(best.score(s), BotBrain.choose(s, 6, opts, skill = 1f).score(s)) }
    }

    private fun Token.score(s: GameState) = BotBrain.score(s, this, 6)
}
