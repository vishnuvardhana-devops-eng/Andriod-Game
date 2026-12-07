package com.vishnu.ludo.ui

import com.vishnu.ludo.Reminders
import com.vishnu.ludo.game.Missions
import com.vishnu.ludo.online.Leaderboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StringsAndRemindersTest {
    @Test fun hindiFallsBackToEnglish() {
        assertEquals("सेटिंग्स", Strings.translate("hi", "SETTINGS"))
        assertEquals("Something new", Strings.translate("hi", "Something new"))
        assertEquals("SETTINGS", Strings.translate("en", "SETTINGS"))
        assertEquals("लेवल 6 पर खुलेगा", Strings.translate("hi", "Unlocks at level {0}", 6))
    }

    @Test fun gameMessagesAreTranslated() {
        assertEquals("Aarav ने 6 फेंका", Strings.message("hi", "Aarav rolled 6"))
        assertEquals("छक्का! Diya फिर फेंकेगा", Strings.message("hi", "Six! Diya rolls again"))
        assertEquals("4 आया · गोटी दबाएं", Strings.message("hi", "Rolled 4 · tap a token"))
        assertEquals("Aarav rolled 6", Strings.message("en", "Aarav rolled 6"))
    }

    @Test fun everyMissionHasAHindiTitleAndHint() {
        Missions.POOL.forEach { m ->
            assertTrue(Strings.missionTitle("hi", m) != m.title)
            assertTrue("hint for ${m.kind}", Strings.HI.containsKey(m.hint))
        }
    }

    @Test fun everyReactionPhraseIsTranslated() {
        Reactions.PHRASES.forEach { assertTrue(it, Strings.HI.containsKey(it)) }
    }

    @Test fun remindersRespectQuietHoursAndTheDailyLimit() {
        fun pick(hour: Int = 12, sent: Int = 0, since: Long = 300, already: Set<String> = emptySet()) =
            Reminders.pick(hour, sent, since, already, spinReady = true, chestReady = true, missionsToCollect = 0, dailyReady = false)
        assertEquals("spin", pick()?.first)
        assertNull("not at night", pick(hour = 23))
        assertNull("not early morning", pick(hour = 7))
        assertNull("not right after playing", pick(since = 20))
        assertNull("at most two a day", pick(sent = 2))
        assertEquals("chest", pick(already = setOf("spin"))?.first)
    }

    @Test fun weeksRollOverOnMonday() {
        assertEquals("2026-W50", Leaderboard.weekKey(LocalDate.of(2026, 12, 7)))
        assertEquals("2026-W49", Leaderboard.weekKey(LocalDate.of(2026, 12, 6)))
        assertEquals("2026-W49", Leaderboard.lastWeekKey(LocalDate.of(2026, 12, 7)))
        assertEquals("2026-W53", Leaderboard.weekKey(LocalDate.of(2027, 1, 1)))
    }
}
