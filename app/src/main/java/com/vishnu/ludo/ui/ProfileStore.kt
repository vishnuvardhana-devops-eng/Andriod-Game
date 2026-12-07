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
    val xp: Int = 0,
    val onlineWins: Int = 0,
    val sixes: Int = 0,
    val flawlessWins: Int = 0,
    /** Biggest coin-table pot won. */
    val biggestPot: Int = 0,
) {
    val level: Int get() = com.vishnu.ludo.game.Levels.levelFor(xp)
    val winRate: Float get() = if (played == 0) 0f else wins.toFloat() / played
}

/** Result of one finished match against the computer, from the local player's point of view. */
data class MatchResult(
    val rank: Int,
    val players: Int,
    val captures: Int,
    val pawnsHome: Int,
    val ruleset: Ruleset,
    /** Played online with friends (counts for the "play with friends" mission). */
    val online: Boolean = false,
    /** Sixes the player rolled. */
    val sixes: Int = 0,
    /** How many of the player's pawns were captured. */
    val pawnsLost: Int = 0,
    /** Coin-table entry fee paid by every player (0 = practice, which pays the normal match rewards). */
    val entry: Int = 0,
    /** Computer players filled empty seats in this online match (such wins don't count on the leaderboard). */
    val withBots: Boolean = false,
) {
    val won: Boolean get() = rank == 1
    val coins: com.vishnu.ludo.game.Rewards.MatchCoins
        get() = if (entry > 0) com.vishnu.ludo.game.Rewards.MatchCoins(com.vishnu.ludo.game.Tables.payout(entry, players, rank), 0, 0)
        else com.vishnu.ludo.game.Rewards.forMatch(rank, players, captures, pawnsHome, ruleset)
    val xp: Int get() = com.vishnu.ludo.game.Levels.xpForMatch(won, rank, players, captures, pawnsHome, entry)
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

    /** Called after any change, so the cloud save can upload it. */
    var onChanged: (() -> Unit)? = null

    fun updateName(value: String) {
        val clean = value.trim().take(MAX_NAME).ifBlank { "Player" }
        name = clean
        prefs.edit().putString("name", clean).apply()
        onChanged?.invoke()
    }

    fun updateAvatar(value: String) {
        avatar = value
        prefs.edit().putString("avatar", value).apply()
        onChanged?.invoke()
    }

    /** The player's level (from XP). */
    val level: Int get() = stats.level

    /** Adds XP outside a recorded match (pass & play, season rewards). Returns how many levels were gained. */
    fun addXp(amount: Int): Int {
        val before = stats.level
        save(stats.copy(xp = stats.xp + amount))
        return stats.level - before
    }

    /** Records a finished match. Returns how many levels it gained. */
    fun record(result: MatchResult): Int {
        val s = stats
        val before = s.level
        val streak = if (result.won) s.streak + 1 else 0
        save(
            s.copy(
                xp = s.xp + result.xp,
                onlineWins = s.onlineWins + if (result.won && result.online) 1 else 0,
                sixes = s.sixes + result.sixes,
                flawlessWins = s.flawlessWins + if (result.won && result.pawnsLost == 0) 1 else 0,
                biggestPot = if (result.won && result.entry > 0) maxOf(s.biggestPot, result.coins.total) else s.biggestPot,
                played = s.played + 1,
                wins = s.wins + if (result.won) 1 else 0,
                captures = s.captures + result.captures,
                pawnsHome = s.pawnsHome + result.pawnsHome,
                streak = streak,
                bestStreak = maxOf(s.bestStreak, streak),
                quickWins = s.quickWins + if (result.won && result.ruleset == Ruleset.QUICK) 1 else 0,
            )
        )
        return stats.level - before
    }

    /** Clears the match statistics but keeps XP and level. */
    fun resetStats() = save(Stats(xp = stats.xp))

    /** Wipes name, avatar and stats (used when the account is deleted). */
    fun clearAll() {
        prefs.edit().clear().apply()
        name = "Player"
        avatar = AVATARS.first()
        stats = Stats()
    }

    /** Everything worth keeping across phones, for the cloud save. */
    fun snapshot(): Map<String, Any> = mapOf(
        "name" to name,
        "avatar" to avatar,
        "played" to stats.played,
        "wins" to stats.wins,
        "captures" to stats.captures,
        "pawnsHome" to stats.pawnsHome,
        "streak" to stats.streak,
        "bestStreak" to stats.bestStreak,
        "quickWins" to stats.quickWins,
        "xp" to stats.xp,
        "onlineWins" to stats.onlineWins,
        "sixes" to stats.sixes,
        "flawlessWins" to stats.flawlessWins,
        "biggestPot" to stats.biggestPot,
    )

    /** Replaces the local profile with a saved one (without triggering [onChanged]). */
    fun restore(m: Map<*, *>) {
        fun int(k: String) = (m[k] as? Number)?.toInt() ?: 0
        name = (m["name"] as? String)?.takeIf { it.isNotBlank() }?.take(MAX_NAME) ?: "Player"
        avatar = (m["avatar"] as? String)?.takeIf { it.isNotBlank() } ?: AVATARS.first()
        prefs.edit().putString("name", name).putString("avatar", avatar).apply()
        save(
            Stats(
                played = int("played"), wins = int("wins"), captures = int("captures"), pawnsHome = int("pawnsHome"),
                streak = int("streak"), bestStreak = int("bestStreak"), quickWins = int("quickWins"),
                xp = int("xp"), onlineWins = int("onlineWins"), sixes = int("sixes"), flawlessWins = int("flawlessWins"),
                biggestPot = int("biggestPot"),
            ),
            notify = false,
        )
    }

    private fun save(s: Stats, notify: Boolean = true) {
        stats = s
        prefs.edit()
            .putInt("played", s.played)
            .putInt("wins", s.wins)
            .putInt("captures", s.captures)
            .putInt("pawnsHome", s.pawnsHome)
            .putInt("streak", s.streak)
            .putInt("bestStreak", s.bestStreak)
            .putInt("quickWins", s.quickWins)
            .putInt("xp", s.xp)
            .putInt("onlineWins", s.onlineWins)
            .putInt("sixes", s.sixes)
            .putInt("flawlessWins", s.flawlessWins)
            .putInt("biggestPot", s.biggestPot)
            .apply()
        if (notify) onChanged?.invoke()
    }

    private fun loadStats() = Stats(
        played = prefs.getInt("played", 0),
        wins = prefs.getInt("wins", 0),
        captures = prefs.getInt("captures", 0),
        pawnsHome = prefs.getInt("pawnsHome", 0),
        streak = prefs.getInt("streak", 0),
        bestStreak = prefs.getInt("bestStreak", 0),
        quickWins = prefs.getInt("quickWins", 0),
        xp = prefs.getInt("xp", 0),
        onlineWins = prefs.getInt("onlineWins", 0),
        sixes = prefs.getInt("sixes", 0),
        flawlessWins = prefs.getInt("flawlessWins", 0),
        biggestPot = prefs.getInt("biggestPot", 0),
    )

    companion object {
        const val MAX_NAME = 12
    }
}
