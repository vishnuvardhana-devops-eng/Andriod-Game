package com.vishnu.ludo.online

import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.IsoFields

/**
 * Weekly leaderboard at `leaderboard/{week}/{uid}` (week like "2026-W50", UTC, Monday to Sunday).
 * Counts wins online and at coin tables (not practice). The database rules only accept one extra win at a
 * time and at most one a minute, so the board can't simply be written to. The top 3 of each week get coins
 * the next time they open the app.
 */
class Leaderboard(private val db: FirebaseDatabase? = runCatching { FirebaseDatabase.getInstance() }.getOrNull()) {

    data class Entry(val uid: String, val name: String, val avatar: String, val wins: Int)

    suspend fun recordWin(uid: String, name: String, avatar: String): Boolean {
        val ref = db?.getReference("leaderboard")?.child(weekKey())?.child(uid) ?: return false
        return withTimeoutOrNull(10_000) {
            runCatching {
                val now = (ref.child("wins").get().await().value as? Number)?.toInt() ?: 0
                ref.setValue(mapOf("name" to name.take(16), "avatar" to avatar.take(200), "wins" to now + 1, "at" to ServerValue.TIMESTAMP)).await()
            }.isSuccess
        } ?: false
    }

    /** The best [n] players of [week], most wins first. */
    suspend fun top(week: String = weekKey(), n: Int = 50): List<Entry>? {
        val ref = db?.getReference("leaderboard")?.child(week) ?: return null
        return withTimeoutOrNull(10_000) {
            runCatching {
                ref.orderByChild("wins").limitToLast(n).get().await().children.mapNotNull { c ->
                    Entry(
                        uid = c.key ?: return@mapNotNull null,
                        name = c.child("name").value as? String ?: "Player",
                        avatar = c.child("avatar").value as? String ?: "😎",
                        wins = (c.child("wins").value as? Number)?.toInt() ?: 0,
                    )
                }.sortedByDescending { it.wins }
            }.getOrNull()
        }
    }

    companion object {
        /** Coins for 1st, 2nd and 3rd place. */
        val PRIZES = listOf(5_000, 3_000, 2_000)

        fun weekKey(date: LocalDate = LocalDate.now(ZoneOffset.UTC)): String =
            "%d-W%02d".format(date.get(IsoFields.WEEK_BASED_YEAR), date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))

        fun lastWeekKey(date: LocalDate = LocalDate.now(ZoneOffset.UTC)): String = weekKey(date.minusWeeks(1))

        /** Milliseconds until the current week ends (Monday 00:00 UTC). */
        fun msUntilReset(now: java.time.ZonedDateTime = java.time.ZonedDateTime.now(ZoneOffset.UTC)): Long {
            val nextMonday = now.toLocalDate().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)).atStartOfDay(ZoneOffset.UTC)
            return java.time.Duration.between(now, nextMonday).toMillis()
        }
    }
}
