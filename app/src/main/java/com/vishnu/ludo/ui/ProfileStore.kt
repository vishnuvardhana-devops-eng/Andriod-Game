package com.vishnu.ludo.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vishnu.ludo.game.Ruleset

val AVATARS = listOf("😎", "🦁", "🐯", "🦊", "🐼", "🐵", "🦄", "🐸", "🐲", "👑", "🤠", "🐨")

data class Stats(
    val played: Int = 0,
    val wins: Int = 0,
    val captures: Int = 0,
    val pawnsHome: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val quickWins: Int = 0,
) {
    val winRate: Float get() = if (played == 0) 0f else wins.toFloat() / played
}

/** Result of one finished match against the computer, from the local player's point of view. */
data class MatchResult(
    val rank: Int,
    val players: Int,
    val captures: Int,
    val pawnsHome: Int,
    val ruleset: Ruleset,
) {
    val won: Boolean get() = rank == 1
    val coins: com.vishnu.ludo.game.Rewards.MatchCoins
        get() = com.vishnu.ludo.game.Rewards.forMatch(rank, players, captures, pawnsHome, ruleset)
}

/**
 * The local player's profile: name, avatar and lifetime stats, persisted in SharedPreferences.
 * Exposed as Compose state so screens update as soon as something changes.
 */
class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)

    var name by mutableStateOf(prefs.getString("name", null) ?: "Player")
        private set
    var avatar by mutableStateOf(prefs.getString("avatar", null) ?: AVATARS.first())
        private set
    var stats by mutableStateOf(loadStats())
        private set

    fun updateName(value: String) {
        val clean = value.trim().take(MAX_NAME).ifBlank { "Player" }
        name = clean
        prefs.edit().putString("name", clean).apply()
    }

    fun updateAvatar(value: String) {
        avatar = value
        prefs.edit().putString("avatar", value).apply()
    }

    fun record(result: MatchResult) {
        val s = stats
        val streak = if (result.won) s.streak + 1 else 0
        save(
            s.copy(
                played = s.played + 1,
                wins = s.wins + if (result.won) 1 else 0,
                captures = s.captures + result.captures,
                pawnsHome = s.pawnsHome + result.pawnsHome,
                streak = streak,
                bestStreak = maxOf(s.bestStreak, streak),
                quickWins = s.quickWins + if (result.won && result.ruleset == Ruleset.QUICK) 1 else 0,
            )
        )
    }

    fun resetStats() = save(Stats())

    /** Wipes name, avatar and stats (used when the account is deleted). */
    fun clearAll() {
        prefs.edit().clear().apply()
        name = "Player"
        avatar = AVATARS.first()
        stats = Stats()
    }

    private fun save(s: Stats) {
        stats = s
        prefs.edit()
            .putInt("played", s.played)
            .putInt("wins", s.wins)
            .putInt("captures", s.captures)
            .putInt("pawnsHome", s.pawnsHome)
            .putInt("streak", s.streak)
            .putInt("bestStreak", s.bestStreak)
            .putInt("quickWins", s.quickWins)
            .apply()
    }

    private fun loadStats() = Stats(
        played = prefs.getInt("played", 0),
        wins = prefs.getInt("wins", 0),
        captures = prefs.getInt("captures", 0),
        pawnsHome = prefs.getInt("pawnsHome", 0),
        streak = prefs.getInt("streak", 0),
        bestStreak = prefs.getInt("bestStreak", 0),
        quickWins = prefs.getInt("quickWins", 0),
    )

    companion object {
        const val MAX_NAME = 12
    }
}
