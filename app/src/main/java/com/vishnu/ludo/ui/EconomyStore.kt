package com.vishnu.ludo.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vishnu.ludo.game.LuckySpin
import com.vishnu.ludo.game.Missions
import com.vishnu.ludo.game.Rewards
import java.time.LocalDate

/**
 * Wallet, owned cosmetics and the daily-reward calendar, persisted in SharedPreferences.
 */
class EconomyStore(context: Context, private val today: () -> Long = { LocalDate.now().toEpochDay() }) {
    private val prefs = context.getSharedPreferences("economy", Context.MODE_PRIVATE)

    var coins by mutableIntStateOf(0)
        private set
    var ownedDice by mutableStateOf(setOf("classic"))
        private set
    var ownedBoards by mutableStateOf(setOf("royal"))
        private set
    var diceId by mutableStateOf("classic")
        private set
    var boardId by mutableStateOf("royal")
        private set

    private var lastClaimDay = -1L
    private var lastIndex = 0

    // Lucky Spin: the day of the last free spin, and the video spins used on spinAdDay.
    private var spinFreeDay = -1L
    private var spinAdDay = -1L
    private var spinAdUsed = 0

    // Daily missions: progress and claims for missionDay's three missions.
    private var missionDay = -1L
    private var missionProgress = IntArray(Missions.PER_DAY)
    private var missionClaimed = BooleanArray(Missions.PER_DAY)
    private var chestClaimed = false

    /** Bumps whenever the spin or mission state changes, so the UI re-reads it. */
    var extrasVersion by mutableIntStateOf(0)
        private set

    /** Called after any change, so the cloud save can upload it. */
    var onChanged: (() -> Unit)? = null

    /** Bumps whenever the daily state may have changed, so the UI re-reads it. */
    var dailyVersion by mutableIntStateOf(0)
        private set

    init {
        if (!prefs.getBoolean("welcomed", false)) {
            prefs.edit().putBoolean("welcomed", true).putInt("coins", Rewards.WELCOME_BONUS).apply()
        }
        coins = prefs.getInt("coins", 0)
        ownedDice = prefs.getStringSet("ownedDice", null)?.toSet() ?: setOf("classic")
        ownedBoards = prefs.getStringSet("ownedBoards", null)?.toSet() ?: setOf("royal")
        diceId = prefs.getString("dice", "classic")!!
        boardId = prefs.getString("board", "royal")!!
        lastClaimDay = prefs.getLong("lastClaimDay", -1L)
        lastIndex = prefs.getInt("lastIndex", 0)
        spinFreeDay = prefs.getLong("spinFreeDay", -1L)
        spinAdDay = prefs.getLong("spinAdDay", -1L)
        spinAdUsed = prefs.getInt("spinAdUsed", 0)
        missionDay = prefs.getLong("missionDay", -1L)
        missionProgress = ints(prefs.getString("missionProgress", null))
        missionClaimed = ints(prefs.getString("missionClaimed", null)).map { it != 0 }.toBooleanArray()
        chestClaimed = prefs.getBoolean("chestClaimed", false)
    }

    private fun ints(csv: String?): IntArray {
        val parts = csv?.split(',')?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()
        return IntArray(Missions.PER_DAY) { parts.getOrNull(it) ?: 0 }
    }

    private fun saveExtras() {
        prefs.edit()
            .putLong("spinFreeDay", spinFreeDay)
            .putLong("spinAdDay", spinAdDay)
            .putInt("spinAdUsed", spinAdUsed)
            .putLong("missionDay", missionDay)
            .putString("missionProgress", missionProgress.joinToString(","))
            .putString("missionClaimed", missionClaimed.joinToString(",") { if (it) "1" else "0" })
            .putBoolean("chestClaimed", chestClaimed)
            .apply()
        extrasVersion++
    }

    // ---------------------------------------------------------------- Lucky Spin

    fun spinState(): LuckySpin.State = LuckySpin.state(spinFreeDay, spinAdDay, spinAdUsed, today())

    /**
     * Uses today's free spin (or, with [free] = false, one of today's video spins), pays the prize straight away
     * and returns the slice the wheel lands on, or null when no spin of that kind is left.
     */
    fun spin(free: Boolean, random: kotlin.random.Random = kotlin.random.Random.Default): Int? {
        val st = spinState()
        val day = today()
        if (free) {
            if (!st.freeAvailable) return null
            spinFreeDay = day
        } else {
            if (st.adSpinsLeft <= 0) return null
            spinAdUsed = if (spinAdDay == day) spinAdUsed + 1 else 1
            spinAdDay = day
        }
        val index = LuckySpin.pick(random)
        saveExtras()
        add(LuckySpin.PRIZES[index].coins)
        return index
    }

    // ---------------------------------------------------------------- Daily missions

    data class MissionStatus(val mission: Missions.Mission, val progress: Int, val claimed: Boolean) {
        val done: Boolean get() = progress >= mission.target
        val claimable: Boolean get() = done && !claimed
    }

    private fun rollMissionsOver() {
        val day = today()
        if (missionDay == day) return
        missionDay = day
        missionProgress = IntArray(Missions.PER_DAY)
        missionClaimed = BooleanArray(Missions.PER_DAY)
        chestClaimed = false
        saveExtras()
    }

    fun missions(): List<MissionStatus> {
        rollMissionsOver()
        return Missions.forDay(missionDay).mapIndexed { i, m -> MissionStatus(m, missionProgress[i].coerceAtMost(m.target), missionClaimed[i]) }
    }

    /** Missions finished but not yet collected, plus the chest when it is ready. For the home-page badge. */
    fun missionsToCollect(): Int {
        val list = missions()
        return list.count { it.claimable } + if (chestReady(list)) 1 else 0
    }

    private fun chestReady(list: List<MissionStatus>) = !chestClaimed && list.all { it.claimed }

    fun chestReady(): Boolean = chestReady(missions())
    fun chestClaimed(): Boolean { rollMissionsOver(); return chestClaimed }

    /** Moves today's missions forward after a finished match. Returns how many missions this match completed. */
    fun recordMatch(result: MatchResult): Int {
        val list = missions()
        var completed = 0
        list.forEachIndexed { i, st ->
            if (st.done) return@forEachIndexed
            val add = Missions.progressFor(
                st.mission, result.rank, result.players, result.captures, result.pawnsHome,
                quick = result.ruleset == com.vishnu.ludo.game.Ruleset.QUICK, online = result.online,
            )
            if (add > 0) {
                missionProgress[i] = (missionProgress[i] + add).coerceAtMost(st.mission.target)
                if (missionProgress[i] >= st.mission.target) completed++
            }
        }
        saveExtras()
        onChanged?.invoke()
        return completed
    }

    /** Collects a finished mission's coins. Returns the coins paid (0 if not ready). */
    fun claimMission(index: Int): Int {
        val st = missions().getOrNull(index) ?: return 0
        if (!st.claimable) return 0
        missionClaimed[index] = true
        saveExtras()
        add(st.mission.reward)
        return st.mission.reward
    }

    /** Opens the bonus chest once all of today's missions are collected. */
    fun claimChest(): Int {
        if (!chestReady()) return 0
        chestClaimed = true
        saveExtras()
        add(Missions.CHEST_REWARD)
        return Missions.CHEST_REWARD
    }

    val dice: DiceSkin get() = Cosmetics.diceById(diceId)
    val board: BoardTheme get() = Cosmetics.boardById(boardId)

    fun daily(): Rewards.DailyState = Rewards.daily(lastClaimDay, lastIndex, today())

    /** Claims today's reward if available and returns the coins paid (0 if already claimed). */
    fun claimDaily(): Int {
        val d = daily()
        if (!d.available) return 0
        lastClaimDay = today()
        lastIndex = d.dayIndex
        prefs.edit().putLong("lastClaimDay", lastClaimDay).putInt("lastIndex", lastIndex).apply()
        add(d.coins)
        dailyVersion++
        onChanged?.invoke()
        return d.coins
    }

    /** Back to a brand-new player's wallet (used when the account is deleted). */
    fun clearAll() {
        prefs.edit().clear().putBoolean("welcomed", true).putInt("coins", Rewards.WELCOME_BONUS).apply()
        coins = Rewards.WELCOME_BONUS
        ownedDice = setOf("classic")
        ownedBoards = setOf("royal")
        diceId = "classic"
        boardId = "royal"
        lastClaimDay = -1L
        lastIndex = 0
        spinFreeDay = -1L
        spinAdDay = -1L
        spinAdUsed = 0
        missionDay = -1L
        missionProgress = IntArray(Missions.PER_DAY)
        missionClaimed = BooleanArray(Missions.PER_DAY)
        chestClaimed = false
        dailyVersion++
        extrasVersion++
    }

    fun add(amount: Int) {
        if (amount <= 0) return
        coins += amount
        prefs.edit().putInt("coins", coins).apply()
        onChanged?.invoke()
    }

    fun buyDice(skin: DiceSkin): Boolean {
        if (skin.id in ownedDice) return true
        if (coins < skin.price) return false
        coins -= skin.price
        ownedDice = ownedDice + skin.id
        prefs.edit().putInt("coins", coins).putStringSet("ownedDice", ownedDice).apply()
        onChanged?.invoke()
        equipDice(skin)
        return true
    }

    fun buyBoard(theme: BoardTheme): Boolean {
        if (theme.id in ownedBoards) return true
        if (coins < theme.price) return false
        coins -= theme.price
        ownedBoards = ownedBoards + theme.id
        prefs.edit().putInt("coins", coins).putStringSet("ownedBoards", ownedBoards).apply()
        onChanged?.invoke()
        equipBoard(theme)
        return true
    }

    fun equipDice(skin: DiceSkin) {
        if (skin.id !in ownedDice) return
        diceId = skin.id
        prefs.edit().putString("dice", skin.id).apply()
        onChanged?.invoke()
    }

    fun equipBoard(theme: BoardTheme) {
        if (theme.id !in ownedBoards) return
        boardId = theme.id
        prefs.edit().putString("board", theme.id).apply()
        onChanged?.invoke()
    }

    /** Everything worth keeping across phones, for the cloud save. */
    fun snapshot(): Map<String, Any> = mapOf(
        "coins" to coins,
        "ownedDice" to ownedDice.sorted(),
        "ownedBoards" to ownedBoards.sorted(),
        "dice" to diceId,
        "board" to boardId,
        "lastClaimDay" to lastClaimDay,
        "lastIndex" to lastIndex,
        "spinFreeDay" to spinFreeDay,
        "spinAdDay" to spinAdDay,
        "spinAdUsed" to spinAdUsed,
        "missionDay" to missionDay,
        "missionProgress" to missionProgress.toList(),
        "missionClaimed" to missionClaimed.map { if (it) 1 else 0 },
        "chestClaimed" to chestClaimed,
    )

    /** Replaces the local wallet with a saved one (without triggering [onChanged]). */
    fun restore(m: Map<*, *>) {
        fun ids(k: String, default: String): Set<String> =
            ((m[k] as? Collection<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()) + default
        coins = (m["coins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: Rewards.WELCOME_BONUS
        ownedDice = ids("ownedDice", "classic")
        ownedBoards = ids("ownedBoards", "royal")
        diceId = (m["dice"] as? String)?.takeIf { it in ownedDice } ?: "classic"
        boardId = (m["board"] as? String)?.takeIf { it in ownedBoards } ?: "royal"
        lastClaimDay = (m["lastClaimDay"] as? Number)?.toLong() ?: -1L
        lastIndex = (m["lastIndex"] as? Number)?.toInt() ?: 0
        fun long(k: String) = (m[k] as? Number)?.toLong() ?: -1L
        fun intList(k: String): IntArray {
            val l = (m[k] as? List<*>)?.map { (it as? Number)?.toInt() ?: 0 } ?: emptyList()
            return IntArray(Missions.PER_DAY) { l.getOrNull(it) ?: 0 }
        }
        spinFreeDay = long("spinFreeDay")
        spinAdDay = long("spinAdDay")
        spinAdUsed = (m["spinAdUsed"] as? Number)?.toInt() ?: 0
        missionDay = long("missionDay")
        missionProgress = intList("missionProgress")
        missionClaimed = intList("missionClaimed").map { it != 0 }.toBooleanArray()
        chestClaimed = m["chestClaimed"] as? Boolean ?: false
        saveExtras()
        prefs.edit()
            .putBoolean("welcomed", true)
            .putInt("coins", coins)
            .putStringSet("ownedDice", ownedDice)
            .putStringSet("ownedBoards", ownedBoards)
            .putString("dice", diceId)
            .putString("board", boardId)
            .putLong("lastClaimDay", lastClaimDay)
            .putInt("lastIndex", lastIndex)
            .apply()
        dailyVersion++
    }
}
