package com.vishnu.ludo.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

class LudoEngineTest {

    private val players = listOf(
        Player(PlayerColor.RED, "You", isBot = false),
        Player(PlayerColor.GREEN, "Bot", isBot = true),
    )

    private fun stateWith(vararg tokens: Token): GameState {
        val base = LudoEngine.newGame(players)
        return base.copy(tokens = base.tokens.map { t -> tokens.firstOrNull { it.sameAs(t) } ?: t })
    }

    @Test fun needsSixToLeaveYard() {
        val t = Token(PlayerColor.RED, 0)
        for (d in 1..5) assertFalse(LudoEngine.canMove(t, d))
        assertTrue(LudoEngine.canMove(t, 6))
        assertEquals(0, LudoEngine.destination(t, 6))
    }

    @Test fun exactRollNeededToFinish() {
        val t = Token(PlayerColor.RED, 0, 53)
        assertTrue(LudoEngine.canMove(t, 3))
        assertFalse(LudoEngine.canMove(t, 4))
        val out = LudoEngine.applyMove(stateWith(t), t, 3)
        assertTrue(out.reachedHome)
    }

    @Test fun captureSendsOpponentHome() {
        // Green progress 2 = global 15. Red needs progress 15 to land there.
        val green = Token(PlayerColor.GREEN, 0, 2)
        val red = Token(PlayerColor.RED, 0, 12)
        val out = LudoEngine.applyMove(stateWith(green, red), red, 3)
        assertEquals(1, out.captured.size)
        assertTrue(out.state.tokens.first { it.sameAs(green) }.inYard)
    }

    @Test fun noCaptureOnSafeSquare() {
        // Green start square (global 13) is safe.
        val green = Token(PlayerColor.GREEN, 0, 0)
        val red = Token(PlayerColor.RED, 0, 10)
        val out = LudoEngine.applyMove(stateWith(green, red), red, 3)
        assertTrue(out.captured.isEmpty())
        assertEquals(0, out.state.tokens.first { it.sameAs(green) }.progress)
    }

    @Test fun eachColourEntersHomePathNextToItsTrackEnd() {
        for (c in PlayerColor.entries) {
            val last = BoardGeometry.TRACK[LudoEngine.globalIndex(c, LAST_TRACK)!!]
            val firstHome = BoardGeometry.HOME_PATH.getValue(c).first()
            assertEquals(1, abs(last.col - firstHome.col) + abs(last.row - firstHome.row))
        }
    }

    @Test fun trackIsContinuousAndUnique() {
        val t = BoardGeometry.TRACK
        assertEquals(TRACK_SIZE, t.size)
        assertEquals(TRACK_SIZE, t.toSet().size)
        for (i in t.indices) {
            val a = t[i]; val b = t[(i + 1) % t.size]
            assertEquals("step $i", 1, max(abs(a.col - b.col), abs(a.row - b.row)))
        }
    }

    @Test fun startSquaresMatchBoard() {
        assertEquals(BoardGeometry.Cell(1, 6), BoardGeometry.TRACK[PlayerColor.RED.startIndex])
        assertEquals(BoardGeometry.Cell(8, 1), BoardGeometry.TRACK[PlayerColor.GREEN.startIndex])
        assertEquals(BoardGeometry.Cell(13, 8), BoardGeometry.TRACK[PlayerColor.YELLOW.startIndex])
        assertEquals(BoardGeometry.Cell(6, 13), BoardGeometry.TRACK[PlayerColor.BLUE.startIndex])
    }

    @Test fun botPrefersCapture() {
        val green = Token(PlayerColor.GREEN, 0, 2)
        val red0 = Token(PlayerColor.RED, 0, 12)
        val red1 = Token(PlayerColor.RED, 1, 30)
        val s = stateWith(green, red0, red1)
        assertEquals(red0, BotBrain.choose(s, 3, listOf(red0, red1)))
    }

    @Test fun quickModeStartsUnlockedAndNeedsTwoHome() {
        val s = LudoEngine.newGame(players, Ruleset.QUICK)
        assertTrue(s.tokens.all { it.progress == 0 })
        assertTrue(LudoEngine.movableTokens(s, 3).isNotEmpty())
        val twoHome = s.copy(tokens = s.tokens.map { if (it.color == PlayerColor.RED && it.id < 2) it.copy(progress = FINISH) else it })
        assertTrue(twoHome.hasFinished(PlayerColor.RED))
        assertFalse(twoHome.copy(ruleset = Ruleset.CLASSIC).hasFinished(PlayerColor.RED))
    }

    @Test fun botSimulatedQuickGameFinishes() = simulate(Ruleset.QUICK)

    @Test fun botSimulatedGameFinishes() = simulate(Ruleset.CLASSIC)

    private fun simulate(ruleset: Ruleset) {
        val bots = PlayerColor.entries.map { Player(it, it.displayName, isBot = true) }
        var s = LudoEngine.newGame(bots, ruleset)
        val rnd = kotlin.random.Random(42)
        var turns = 0
        while (s.winners.size < 3 && turns < 20000) {
            turns++
            val dice = rnd.nextInt(1, 7)
            val options = LudoEngine.movableTokens(s, dice)
            if (options.isEmpty()) { s = s.copy(currentIndex = LudoEngine.nextPlayerIndex(s)); continue }
            val out = LudoEngine.applyMove(s, BotBrain.choose(s, dice, options), dice)
            s = out.state
            val c = s.currentPlayer.color
            if (s.hasFinished(c) && c !in s.winners) s = s.copy(winners = s.winners + c)
            if (!(dice == 6 || out.captured.isNotEmpty() || out.reachedHome) || c in s.winners) {
                s = s.copy(currentIndex = LudoEngine.nextPlayerIndex(s))
            }
        }
        assertEquals(3, s.winners.size)
    }

    @Test fun everyColourCanBeRotatedToBottomLeft() {
        for (c in PlayerColor.entries) {
            val turns = BoardGeometry.turnsToBottomLeft(c)
            assertEquals(c, BoardGeometry.colorAtCorner(3, turns))
            // The yard's centre must land in the bottom-left quadrant after rotation.
            val o = BoardGeometry.YARD_ORIGIN.getValue(c)
            val (x, y) = BoardGeometry.rotate(o.col + 3f, o.row + 3f, turns)
            assertEquals(3f, x, 0.001f)
            assertEquals(12f, y, 0.001f)
        }
    }
}
