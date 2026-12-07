package com.vishnu.ludo.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SnakesLaddersTest {
    private val two = listOf(Player(PlayerColor.RED, "A", false), Player(PlayerColor.BLUE, "B", true))

    @Test fun boardIsConsistent() {
        SnakesLadders.LADDERS.forEach { (a, b) -> assertTrue(b > a) }
        SnakesLadders.SNAKES.forEach { (a, b) -> assertTrue(b < a) }
        assertTrue((SnakesLadders.LADDERS.keys + SnakesLadders.LADDERS.values).intersect(SnakesLadders.SNAKES.keys).isEmpty())
        assertEquals(0 to 9, SnakesLadders.cell(1))
        assertEquals(9 to 9, SnakesLadders.cell(10))
        assertEquals(9 to 8, SnakesLadders.cell(11))
        assertEquals(0 to 0, SnakesLadders.cell(100))
    }

    @Test fun laddersClimbAndSnakesSlide() {
        var s = SnakesLadders.newGame(two)
        val m = SnakesLadders.roll(s, 4)
        assertEquals(25, m.state.positions[0])
        assertEquals(25, m.jumpTo)
        s = m.state.copy(positions = listOf(25, 0), current = 0)
        assertEquals(5, SnakesLadders.roll(s, 2).state.positions[0])
    }

    @Test fun needsExactRollToFinish() {
        val s = SnakesLadders.newGame(two).copy(positions = listOf(97, 0))
        val over = SnakesLadders.roll(s, 5)
        assertEquals(97, over.state.positions[0])
        assertNull(over.state.winner)
        val win = SnakesLadders.roll(s, 3)
        assertEquals(0, win.state.winner)
        assertEquals(listOf(0, 1), win.state.ranking())
    }

    @Test fun sixRollsAgainButNotForever() {
        var s = SnakesLadders.newGame(two)
        repeat(2) { s = SnakesLadders.roll(s, 6).also { assertTrue(it.extraTurn) }.state }
        val third = SnakesLadders.roll(s, 6)
        assertTrue(!third.extraTurn)
        assertEquals(1, third.state.current)
    }

    @Test fun gamesAlwaysEnd() {
        val r = Random(3)
        repeat(200) {
            var s = SnakesLadders.newGame(two + Player(PlayerColor.GREEN, "C", true))
            var n = 0
            while (!s.over && n++ < 5000) s = SnakesLadders.roll(s, r.nextInt(1, 7)).state
            assertTrue(s.over)
        }
    }
}
