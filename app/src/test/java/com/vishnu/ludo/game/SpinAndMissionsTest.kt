package com.vishnu.ludo.game

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.vishnu.ludo.ui.EconomyStore
import com.vishnu.ludo.ui.MatchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SpinAndMissionsTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private var day = 20_000L
    private fun store() = EconomyStore(ctx) { day }

    // ---------------------------------------------------------------- Lucky Spin

    @Test fun spinOddsFollowTheWeights() {
        val r = Random(42)
        val hits = IntArray(LuckySpin.PRIZES.size)
        repeat(100_000) { hits[LuckySpin.pick(r)]++ }
        val total = LuckySpin.PRIZES.sumOf { it.weight }
        LuckySpin.PRIZES.forEachIndexed { i, p ->
            val expected = 100_000.0 * p.weight / total
            assertTrue("slice $i: ${hits[i]} vs $expected", kotlin.math.abs(hits[i] - expected) < expected * 0.15 + 50)
        }
        // Keeps the economy sane: about one small daily reward per spin on average.
        assertTrue(LuckySpin.expectedCoins in 80.0..150.0)
    }

    @Test fun oneFreeSpinADayPlusThreeVideoSpins() {
        val e = store()
        val before = e.coins
        val first = e.spin(free = true, random = Random(1))!!
        assertEquals(before + LuckySpin.PRIZES[first].coins, e.coins)
        assertNull("second free spin the same day", e.spin(free = true))
        repeat(LuckySpin.AD_SPINS_PER_DAY) { assertTrue(e.spin(free = false) != null) }
        assertNull("no more video spins today", e.spin(free = false))
        assertFalse(e.spinState().any)

        day++
        assertTrue(e.spinState().freeAvailable)
        assertEquals(LuckySpin.AD_SPINS_PER_DAY, e.spinState().adSpinsLeft)
    }

    @Test fun clockMovedBackDoesNotGiveAnotherFreeSpin() {
        val e = store()
        e.spin(free = true)
        day--
        assertFalse(e.spinState().freeAvailable)
    }

    // ---------------------------------------------------------------- Missions

    @Test fun threeDifferentMissionsEveryDayAndTheSameOnEveryPhone() {
        for (d in 19_000L until 19_400L) {
            val m = Missions.forDay(d)
            assertEquals(Missions.PER_DAY, m.size)
            assertEquals(m.size, m.map { it.kind }.toSet().size)
            val easy = setOf(Missions.Kind.PLAY, Missions.Kind.PAWNS_HOME, Missions.Kind.LUCKY_SPIN, Missions.Kind.ROLL_SIXES, Missions.Kind.PLAY_QUICK)
            assertTrue("an easy mission every day", m.any { it.kind in easy })
            assertEquals(m, Missions.forDay(d))
        }
        // Not the same three every day.
        assertTrue((19_000L until 19_030L).map { Missions.forDay(it) }.toSet().size > 10)
    }

    private fun match(rank: Int = 1, players: Int = 4, captures: Int = 3, pawns: Int = 4, quick: Boolean = false, online: Boolean = false, sixes: Int = 3, lost: Int = 0) =
        MatchResult(rank, players, captures, pawns, if (quick) Ruleset.QUICK else Ruleset.CLASSIC, online, sixes, lost)

    @Test fun matchesCompleteMissionsAndPayOnce() {
        val e = store()
        // Over many days, a busy session finishes every mission: wins in both modes, a spin and a purchase.
        for (d in 0 until 30) {
            day = 30_000L + d
            val e2 = store()
            e2.clearAll()
            e2.add(5_000)
            repeat(6) { e2.recordMatch(match(quick = it % 2 == 0, online = true)) }
            e2.spin(free = true)
            e2.buyPawn(com.vishnu.ludo.ui.Cosmetics.pawns[1 + d % 5])
            assertTrue("day $day: ${e2.missions().filter { !it.done }}", e2.missions().all { it.done })
        }
        day = 20_000L
        repeat(6) { e.recordMatch(match(quick = it % 2 == 0, online = true)) }
        e.spin(free = true)
        e.add(5_000)
        e.buyFrame(com.vishnu.ludo.ui.Cosmetics.frames[1])
        val list = e.missions()
        assertTrue(list.all { it.done })
        val before = e.coins
        list.indices.forEach { assertEquals(list[it].mission.reward, e.claimMission(it)) }
        assertEquals(0, e.claimMission(0))
        assertEquals(before + list.sumOf { it.mission.reward }, e.coins)
        assertTrue(e.chestReady())
        assertEquals(Missions.CHEST_REWARD, e.claimChest())
        assertEquals(0, e.claimChest())
        assertEquals(0, e.missionsToCollect())
    }

    @Test fun missionsResetNextDay() {
        val e = store()
        e.recordMatch(match())
        assertTrue(e.missions().any { it.progress > 0 })
        day++
        assertTrue(e.missions().all { it.progress == 0 && !it.claimed })
    }

    @Test fun aLossResetsTheWinStreakMission() {
        val e = store()
        // Find a day that has the streak mission.
        day = (20_000L..21_000L).first { d -> Missions.forDay(d).any { it.kind == Missions.Kind.WIN_STREAK } }
        val i = e.missions().indexOfFirst { it.mission.kind == Missions.Kind.WIN_STREAK }
        e.recordMatch(match())
        assertEquals(1, e.missions()[i].progress)
        e.recordMatch(match(rank = 2))
        assertEquals(0, e.missions()[i].progress)
    }

    @Test fun flawlessWinNeedsNoPawnsLost() {
        val m = Missions.Mission(Missions.Kind.FLAWLESS_WIN, 1, 200)
        assertEquals(1, Missions.progressFor(m, Missions.MatchFacts(1, 4, 0, 4, quick = false, online = false, pawnsLost = 0)))
        assertEquals(0, Missions.progressFor(m, Missions.MatchFacts(1, 4, 0, 4, quick = false, online = false, pawnsLost = 1)))
    }

    @Test fun boughtPawnsAndFramesAreSavedAndEquipped() {
        val e = store()
        e.add(10_000)
        val gem = com.vishnu.ludo.ui.Cosmetics.pawnById("gem")
        val crown = com.vishnu.ludo.ui.Cosmetics.frameById("royal")
        assertTrue(e.buyPawn(gem)); assertTrue(e.buyFrame(crown))
        assertEquals("gem", e.pawnId); assertEquals("royal", e.frameId)
        val b = store(); b.clearAll(); b.restore(e.snapshot())
        assertEquals("gem", b.pawnId); assertEquals("royal", b.frameId)
        assertTrue("gem" in b.ownedPawns)
        // Can't afford: nothing changes.
        val poor = store(); poor.clearAll()
        assertFalse(poor.buyFrame(com.vishnu.ludo.ui.Cosmetics.frameById("diamond")))
        assertEquals("none", poor.frameId)
    }

    @Test fun lossesStillCountForPlayMissions() {
        val m = Missions.Mission(Missions.Kind.PLAY, 2, 60)
        assertEquals(1, Missions.progressFor(m, rank = 4, players = 4, captures = 0, pawnsHome = 0, quick = false, online = false))
        val win = Missions.Mission(Missions.Kind.WIN, 1, 100)
        assertEquals(0, Missions.progressFor(win, rank = 2, players = 4, captures = 0, pawnsHome = 0, quick = false, online = false))
        val online = Missions.Mission(Missions.Kind.PLAY_ONLINE, 1, 120)
        assertEquals(1, Missions.progressFor(online, rank = 3, players = 3, captures = 0, pawnsHome = 0, quick = false, online = true))
    }

    @Test fun spinsAndMissionsSurviveTheCloudSave() {
        val a = store()
        a.spin(free = true)
        a.recordMatch(match())
        val saved = a.snapshot()
        val b = EconomyStore(ApplicationProvider.getApplicationContext()) { day }
        b.clearAll()
        b.restore(saved)
        assertFalse(b.spinState().freeAvailable)
        assertEquals(a.missions(), b.missions())
        // Saves from before v1.6 have none of these keys: everything is simply available.
        val c = store()
        c.restore(mapOf("coins" to 10))
        assertTrue(c.spinState().freeAvailable)
        assertTrue(c.missions().all { it.progress == 0 })
    }

    @Test fun freeChestRefillsEveryFourHours() {
        val e = store(); e.clearAll()
        val t0 = 1_000_000_000L
        assertTrue(e.freeChestReady(t0))
        val coins = e.openFreeChest(now = t0)
        assertTrue(coins in 60..150)
        assertEquals(0, e.openFreeChest(now = t0 + 60_000))
        assertTrue("a video opens it early", e.openFreeChest(skipWait = true, now = t0 + 60_000) > 0)
        assertFalse(e.freeChestReady(t0 + 60_000 + Rewards.FREE_CHEST_MS - 1))
        assertTrue(e.freeChestReady(t0 + 60_000 + Rewards.FREE_CHEST_MS))
    }

    @Test fun trialItemsLastOneMatch() {
        val e = store(); e.clearAll()
        e.startTrial("dice", "galaxy")
        assertEquals("galaxy", e.dice.id)
        assertEquals("classic", e.diceId)
        e.recordMatch(match())
        assertEquals("classic", e.dice.id)
    }

    @Test fun trialsOfDifferentKindsWorkTogetherAndSurviveARestart() {
        val e = store(); e.clearAll()
        e.startTrial("dice", "galaxy")
        e.startTrial("board", "neon")
        e.startTrial("dice", "lava") // replaces the earlier dice trial
        val again = store()
        assertEquals("lava", again.dice.id)
        assertEquals("neon", again.board.id)
        assertTrue(again.isTrying("board", "neon"))
        // Leaving the shop without playing keeps them; finishing a match uses them all up.
        again.recordMatch(match())
        assertEquals("classic", again.dice.id)
        assertEquals("royal", again.board.id)
        assertTrue(store().trials.isEmpty())
    }

    @Test fun quittingTheTrialMatchUsesItUp() {
        val e = store(); e.clearAll()
        e.startTrial("pawn", "crown")
        e.endTrialMatch() // no match started yet: nothing happens
        assertEquals("crown", e.pawn.id)
        e.beginTrialMatch()
        assertEquals("crown", e.pawn.id)
        e.endTrialMatch() // quit half way
        assertEquals("pin", e.pawn.id)
    }

    @Test fun appClosedDuringTheTrialMatchUsesItUp() {
        val e = store(); e.clearAll()
        e.startTrial("frame", "neon")
        e.beginTrialMatch()
        assertEquals("none", store().frame.id)
    }

    @Test fun choosingYourOwnItemStopsTheTrial() {
        val e = store(); e.clearAll()
        e.startTrial("dice", "galaxy")
        e.equipDice(com.vishnu.ludo.ui.Cosmetics.diceById("classic"))
        assertEquals("classic", e.dice.id)
    }

    // ---------------------------------------------------------------- Season pass

    @Test fun goldPassUnlocksTheGoldTrackAndMoreXp() {
        val e = store(); e.clearAll()
        e.addSeasonXp(Season.XP_PER_LEVEL * 2)
        assertEquals(2, e.seasonLevel())
        assertNull("gold track is locked", e.claimSeason(1, gold = true))
        assertEquals(2, e.seasonToCollect())
        e.add(10_000)
        val before = e.coins
        assertTrue(e.buyGoldPassWithCoins())
        assertEquals(before - Season.GOLD_PASS_COINS, e.coins)
        assertFalse("only once a season", e.buyGoldPassWithCoins())
        assertEquals("gold rewards of reached levels are ready", 4, e.seasonToCollect())
        assertEquals("item:dice", e.claimSeason(1, gold = true))
        assertTrue("goldpass" in e.ownedDice)
        // +50% XP with the pass.
        val xp = e.seasonXp
        e.addSeasonXp(100)
        assertEquals(xp + 150, e.seasonXp)
        e.claimAllSeason()
        assertEquals(0, e.seasonToCollect())
    }

    @Test fun goldPassIsForOneSeason() {
        val e = store(); e.clearAll()
        day = 20_787L
        assertTrue(e.unlockGoldPass())
        assertTrue(e.hasGoldPass())
        day += Season.DAYS
        assertFalse(e.hasGoldPass())
        assertEquals(0, e.seasonLevel())
    }

    @Test fun seasonVideosAreLimited() {
        val e = store(); e.clearAll()
        repeat(Season.VIDEO_XP_PER_DAY) { assertEquals(Season.VIDEO_XP, e.claimSeasonVideo()) }
        assertEquals(0, e.claimSeasonVideo())
        day += 1
        assertEquals(Season.VIDEO_XP, e.claimSeasonVideo())
    }

    @Test fun seasonDatesAndValue() {
        assertEquals(java.time.LocalDate.of(2026, 11, 30), Season.startDate(1))
        assertEquals(java.time.LocalDate.of(2026, 12, 27), Season.endDate(1))
        assertEquals(java.time.LocalDate.of(2026, 12, 28), Season.startDate(2))
        assertTrue("the pass is worth far more than it costs", Season.goldValue > Season.GOLD_PASS_COINS * 3)
        assertTrue(Season.name(1).isNotBlank() && Season.name(1) != Season.name(2))
    }

    @Test fun tableEntryNeedsTheCoins() {
        val e = store(); e.clearAll()
        val have = e.coins
        assertFalse(e.spend(have + 1))
        assertEquals(have, e.coins)
        assertTrue(e.spend(100))
        assertEquals(have - 100, e.coins)
    }
}
