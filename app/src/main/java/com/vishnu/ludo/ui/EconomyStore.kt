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
    var ownedPawns by mutableStateOf(setOf("pin"))
        private set
    var ownedFrames by mutableStateOf(setOf("none"))
        private set
    var pawnId by mutableStateOf("pin")
        private set
    var frameId by mutableStateOf("none")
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

    // ---------------------------------------------------------------- VIP

    /** VIP subscription active (from Play Billing; not saved, Play is asked on every launch). */
    var vipActive by mutableStateOf(false)
        private set

    fun setVip(active: Boolean) { vipActive = active }

    /** VIP's daily coins, once a day while the subscription is active. Returns the coins paid. */
    fun claimVipDaily(coins: Int): Int {
        if (!vipActive) return 0
        val day = today()
        if (prefs.getLong("vipDay", -1L) == day) return 0
        prefs.edit().putLong("vipDay", day).apply()
        add(coins)
        return coins
    }

    // ---------------------------------------------------------------- Achievements

    /** Tiers collected per achievement id. */
    var achievementsClaimed by mutableStateOf<Map<String, Int>>(emptyMap())
        private set

    /** Collects the next tier of [a] if it has been reached. Returns the coins paid. */
    fun claimAchievement(a: com.vishnu.ludo.game.Achievements.Achievement, value: Int): Int {
        val done = achievementsClaimed[a.id] ?: 0
        if (com.vishnu.ludo.game.Achievements.tiersReached(a, value) <= done) return 0
        val coins = com.vishnu.ludo.game.Achievements.reward(done)
        achievementsClaimed = achievementsClaimed + (a.id to done + 1)
        prefs.edit().putString("achievements", achievementsClaimed.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()
        add(coins)
        return coins
    }

    // ---------------------------------------------------------------- Season pass

    var seasonId by mutableStateOf(0)
        private set
    var seasonXp by mutableStateOf(0)
        private set
    /** Levels whose FREE reward was collected this season. */
    var seasonFree by mutableStateOf<Set<Int>>(emptySet())
        private set
    /** Levels whose GOLD reward was collected this season. */
    var seasonBonus by mutableStateOf<Set<Int>>(emptySet())
        private set
    /** The season whose Gold Pass this player bought (0 = none). */
    var seasonGold by mutableStateOf(0)
        private set
    private var seasonVideoDay = -1L
    private var seasonVideoUsed = 0

    private fun rollSeason() {
        val current = com.vishnu.ludo.game.Season.index(today())
        if (seasonId == current) return
        seasonId = current
        seasonXp = 0
        seasonFree = emptySet()
        seasonBonus = emptySet()
        saveSeason()
    }

    private fun saveSeason() {
        prefs.edit()
            .putInt("seasonId", seasonId).putInt("seasonXp", seasonXp)
            .putString("seasonFree", seasonFree.joinToString(",")).putString("seasonGoldClaimed", seasonBonus.joinToString(","))
            .putInt("seasonGold", seasonGold)
            .putLong("seasonVideoDay", seasonVideoDay).putInt("seasonVideoUsed", seasonVideoUsed)
            .apply()
    }

    /** True when this season's Gold Pass is unlocked. */
    fun hasGoldPass(): Boolean { rollSeason(); return seasonGold == seasonId }

    /** Unlocks the current season's gold track (after a Play purchase). Returns false if it already was. */
    fun unlockGoldPass(): Boolean {
        rollSeason()
        if (seasonGold == seasonId) return false
        seasonGold = seasonId
        saveSeason()
        onChanged?.invoke()
        return true
    }

    /** Buys this season's Gold Pass with coins. Returns false (changing nothing) if owned or too few coins. */
    fun buyGoldPassWithCoins(): Boolean {
        if (hasGoldPass() || coins < com.vishnu.ludo.game.Season.GOLD_PASS_COINS) return false
        coins -= com.vishnu.ludo.game.Season.GOLD_PASS_COINS
        prefs.edit().putInt("coins", coins).apply()
        return unlockGoldPass()
    }

    /** Adds season XP for a match ([xp] is the match XP; Gold Pass holders get a bonus on top). */
    fun addSeasonXp(xp: Int) {
        rollSeason()
        seasonXp += com.vishnu.ludo.game.Season.earned(xp, seasonGold == seasonId)
        saveSeason()
        onChanged?.invoke()
    }

    /** Season XP videos left today. */
    fun seasonVideosLeft(): Int =
        com.vishnu.ludo.game.Season.VIDEO_XP_PER_DAY - if (seasonVideoDay == today()) seasonVideoUsed else 0

    /** A season XP video was watched. Returns the XP given (0 when today's videos are used up). */
    fun claimSeasonVideo(): Int {
        if (seasonVideosLeft() <= 0) return 0
        rollSeason()
        val day = today()
        seasonVideoUsed = if (seasonVideoDay == day) seasonVideoUsed + 1 else 1
        seasonVideoDay = day
        seasonXp += com.vishnu.ludo.game.Season.VIDEO_XP
        saveSeason()
        onChanged?.invoke()
        return com.vishnu.ludo.game.Season.VIDEO_XP
    }

    fun seasonLevel(): Int { rollSeason(); return com.vishnu.ludo.game.Season.level(seasonXp) }

    /** Rewards reached but not collected (free, plus gold for pass holders), for the home badge. */
    fun seasonToCollect(): Int {
        val l = seasonLevel()
        return (1..l).count { it !in seasonFree } + if (hasGoldPass()) (1..l).count { it !in seasonBonus } else 0
    }

    /**
     * Collects a season level's reward ([gold] = the Gold Pass track). Returns a short description of what was
     * given, or null if it can't be collected. A free spin is handed back as "spin" for the caller to open.
     */
    fun claimSeason(level: Int, gold: Boolean): String? {
        if (level < 1 || level > seasonLevel()) return null
        if (gold && !hasGoldPass()) return null
        if ((if (gold) seasonBonus else seasonFree).contains(level)) return null
        if (gold) seasonBonus = seasonBonus + level else seasonFree = seasonFree + level
        saveSeason()
        val reward = if (gold) com.vishnu.ludo.game.Season.gold(level) else com.vishnu.ludo.game.Season.free(level)
        return when (reward) {
            is com.vishnu.ludo.game.Season.Reward.Coins -> { add(reward.amount); "+${formatCoins(reward.amount)} coins" }
            is com.vishnu.ludo.game.Season.Reward.FreeSpin -> {
                // An extra spin: undo today's free-spin use so the wheel can be spun again.
                spinFreeDay = -1L
                saveExtras()
                onChanged?.invoke()
                "spin"
            }
            is com.vishnu.ludo.game.Season.Reward.Item -> if (grantItem(reward.kind, reward.id)) "item:${reward.kind}" else { add(reward.fallbackCoins); "+${formatCoins(reward.fallbackCoins)} coins" }
        }
    }

    /** Collects every reward that is ready (both tracks). Returns the coins paid and whether a spin/item came too. */
    fun claimAllSeason(): List<String> {
        val l = seasonLevel()
        val out = mutableListOf<String>()
        for (lv in 1..l) {
            claimSeason(lv, gold = false)?.let { out += it }
            if (hasGoldPass()) claimSeason(lv, gold = true)?.let { out += it }
        }
        return out
    }

    /** Gives an exclusive item. Returns false if it was already owned. */
    fun grantItem(kind: String, id: String): Boolean {
        val edit = prefs.edit()
        val fresh = when (kind) {
            "dice" -> (id !in ownedDice).also { ownedDice = ownedDice + id; edit.putStringSet("ownedDice", ownedDice) }
            "board" -> (id !in ownedBoards).also { ownedBoards = ownedBoards + id; edit.putStringSet("ownedBoards", ownedBoards) }
            "frame" -> (id !in ownedFrames).also { ownedFrames = ownedFrames + id; edit.putStringSet("ownedFrames", ownedFrames) }
            else -> false
        }
        edit.apply()
        onChanged?.invoke()
        return fresh
    }

    /** The last weekly leaderboard whose prize was paid (so it is paid once). */
    var lastPrizeWeek by mutableStateOf("")
        private set

    /** Pays a weekly leaderboard prize once per week. */
    fun payWeeklyPrize(week: String, coins: Int): Boolean {
        if (week == lastPrizeWeek || coins <= 0) return false
        lastPrizeWeek = week
        prefs.edit().putString("lastPrizeWeek", week).apply()
        add(coins)
        return true
    }

    /** Friends who joined through this player's invites and have already been paid for. */
    var referralsPaid by mutableStateOf(0)
        private set

    /** Pays for friends who joined through invites since last time. Returns the coins paid. */
    fun payReferrals(total: Int, reward: Int, cap: Int): Int {
        val fresh = total.coerceAtMost(cap) - referralsPaid
        if (fresh <= 0) return 0
        referralsPaid += fresh
        prefs.edit().putInt("referralsPaid", referralsPaid).apply()
        add(fresh * reward)
        return fresh * reward
    }

    /** When the free chest can next be opened (epoch ms; 0 = now). */
    var freeChestAt by mutableStateOf(0L)
        private set

    /**
     * Items unlocked for ONE match by watching a video in the shop: kind ("dice", "board", "pawn", "frame") to id.
     * One per kind, so a player can try a dice and a board together. Saved, so leaving the app doesn't lose them.
     * They are worn in the next match and taken back when that match ends (finished or quit).
     */
    var trials by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /** True while a match that wears the trial items is being played. */
    private var trialsInMatch = false

    fun isTrying(kind: String, id: String): Boolean = trials[kind] == id

    /** A video was watched: wear [id] for the next match. Replaces an earlier trial of the same kind. */
    fun startTrial(kind: String, id: String) {
        trials = trials + (kind to id)
        saveTrials()
    }

    /** A match has started: the trial items are now being used up. */
    fun beginTrialMatch() {
        if (trials.isEmpty() || trialsInMatch) return
        trialsInMatch = true
        saveTrials()
    }

    /** The match the trial items were worn in is over (finished, quit or the app was closed during it). */
    fun endTrialMatch() {
        if (!trialsInMatch) return
        endTrial()
    }

    private fun endTrial() {
        trialsInMatch = false
        if (trials.isEmpty()) return
        trials = emptyMap()
        saveTrials()
    }

    /** The player picked one of their own items of [kind]: stop wearing the trial one (unless a match is using it). */
    private fun dropTrial(kind: String) {
        if (trialsInMatch || kind !in trials) return
        trials = trials - kind
        saveTrials()
    }

    private fun saveTrials() {
        prefs.edit()
            .putString("trials", trials.entries.joinToString(",") { "${it.key}:${it.value}" })
            .putBoolean("trialsInMatch", trialsInMatch)
            .apply()
    }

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
        ownedPawns = prefs.getStringSet("ownedPawns", null)?.toSet() ?: setOf("pin")
        ownedFrames = prefs.getStringSet("ownedFrames", null)?.toSet() ?: setOf("none")
        pawnId = prefs.getString("pawn", "pin")!!
        frameId = prefs.getString("frame", "none")!!
        lastClaimDay = prefs.getLong("lastClaimDay", -1L)
        lastIndex = prefs.getInt("lastIndex", 0)
        spinFreeDay = prefs.getLong("spinFreeDay", -1L)
        spinAdDay = prefs.getLong("spinAdDay", -1L)
        spinAdUsed = prefs.getInt("spinAdUsed", 0)
        missionDay = if (prefs.getInt("missionSet", 1) == Missions.SET_VERSION) prefs.getLong("missionDay", -1L) else -1L
        missionProgress = ints(prefs.getString("missionProgress", null))
        missionClaimed = ints(prefs.getString("missionClaimed", null)).map { it != 0 }.toBooleanArray()
        chestClaimed = prefs.getBoolean("chestClaimed", false)
        freeChestAt = prefs.getLong("freeChestAt", 0L)
        referralsPaid = prefs.getInt("referralsPaid", 0)
        lastPrizeWeek = prefs.getString("lastPrizeWeek", "")!!
        achievementsClaimed = parseClaims(prefs.getString("achievements", null))
        seasonId = prefs.getInt("seasonId", 0)
        seasonXp = prefs.getInt("seasonXp", 0)
        seasonFree = parseInts(prefs.getString("seasonFree", null))
        seasonBonus = parseInts(prefs.getString("seasonGoldClaimed", null))
        seasonGold = prefs.getInt("seasonGold", 0)
        seasonVideoDay = prefs.getLong("seasonVideoDay", -1L)
        seasonVideoUsed = prefs.getInt("seasonVideoUsed", 0)
        trials = prefs.getString("trials", null).orEmpty().split(',').mapNotNull { e -> e.split(':').takeIf { it.size == 2 }?.let { (k, v) -> k to v } }.toMap()
        // The app closed in the middle of a trial match: that match used them up.
        if (prefs.getBoolean("trialsInMatch", false)) { trialsInMatch = true; endTrial() }
    }

    private fun parseClaims(raw: String?): Map<String, Int> =
        raw.orEmpty().split(',').mapNotNull { e -> e.split(':').takeIf { it.size == 2 }?.let { (k, v) -> v.toIntOrNull()?.let { k to it } } }.toMap()

    private fun parseInts(raw: String?): Set<Int> = raw.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()

    // ---------------------------------------------------------------- Free chest

    fun freeChestReady(now: Long = System.currentTimeMillis()): Boolean = now >= freeChestAt

    /** Opens the free chest (with [skipWait], even before it has refilled: a video was watched). Returns the coins. */
    fun openFreeChest(skipWait: Boolean = false, now: Long = System.currentTimeMillis(), random: kotlin.random.Random = kotlin.random.Random.Default): Int {
        if (!skipWait && !freeChestReady(now)) return 0
        val coins = com.vishnu.ludo.game.Rewards.freeChestCoins(random)
        freeChestAt = now + com.vishnu.ludo.game.Rewards.FREE_CHEST_MS
        prefs.edit().putLong("freeChestAt", freeChestAt).apply()
        add(coins)
        return coins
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
            .putInt("missionSet", Missions.SET_VERSION)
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
        bump(Missions.Kind.LUCKY_SPIN, 1)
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
        endTrial()
        val facts = Missions.MatchFacts(
            rank = result.rank, players = result.players, captures = result.captures, pawnsHome = result.pawnsHome,
            quick = result.ruleset == com.vishnu.ludo.game.Ruleset.QUICK, online = result.online,
            sixes = result.sixes, pawnsLost = result.pawnsLost,
        )
        val list = missions()
        var completed = 0
        list.forEachIndexed { i, st ->
            if (st.done) return@forEachIndexed
            if (st.mission.kind == Missions.Kind.WIN_STREAK && !facts.won) {
                missionProgress[i] = 0
                return@forEachIndexed
            }
            val add = Missions.progressFor(st.mission, facts)
            if (add > 0) {
                missionProgress[i] = (missionProgress[i] + add).coerceAtMost(st.mission.target)
                if (missionProgress[i] >= st.mission.target) completed++
            }
        }
        saveExtras()
        onChanged?.invoke()
        return completed
    }

    /** Moves today's missions of [kind] forward (for actions that are not matches). */
    private fun bump(kind: Missions.Kind, amount: Int) {
        missions().forEachIndexed { i, st ->
            if (st.mission.kind == kind && !st.done) missionProgress[i] = (missionProgress[i] + amount).coerceAtMost(st.mission.target)
        }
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

    // What is worn: a trial item for one match, otherwise the equipped one.
    val dice: DiceSkin get() = Cosmetics.diceById(trials["dice"] ?: diceId)
    val board: BoardTheme get() = Cosmetics.boardById(trials["board"] ?: boardId)
    val pawn: PawnStyle get() = Cosmetics.pawnById(trials["pawn"] ?: pawnId)
    val frame: AvatarFrame get() = Cosmetics.frameById(trials["frame"] ?: frameId.takeIf { ownsFrame(it) } ?: "none")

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
        ownedPawns = setOf("pin")
        ownedFrames = setOf("none")
        pawnId = "pin"
        frameId = "none"
        lastClaimDay = -1L
        lastIndex = 0
        spinFreeDay = -1L
        spinAdDay = -1L
        spinAdUsed = 0
        missionDay = -1L
        missionProgress = IntArray(Missions.PER_DAY)
        missionClaimed = BooleanArray(Missions.PER_DAY)
        chestClaimed = false
        freeChestAt = 0L
        referralsPaid = 0
        lastPrizeWeek = ""
        achievementsClaimed = emptyMap()
        seasonId = 0; seasonXp = 0; seasonFree = emptySet(); seasonBonus = emptySet(); seasonGold = 0
        seasonVideoDay = -1L; seasonVideoUsed = 0
        trials = emptyMap(); trialsInMatch = false; saveTrials()
        dailyVersion++
        extrasVersion++
    }

    /** Takes [amount] coins (a table entry fee). Returns false, changing nothing, when the wallet is too small. */
    fun spend(amount: Int): Boolean {
        if (amount <= 0) return true
        if (coins < amount) return false
        coins -= amount
        prefs.edit().putInt("coins", coins).apply()
        onChanged?.invoke()
        return true
    }

    /** A finished pass & play match: counts for "play" missions. */
    fun recordPassAndPlay() {
        endTrial()
        bump(Missions.Kind.PLAY, 1)
        saveExtras()
        onChanged?.invoke()
    }

    fun add(amount: Int) {
        if (amount <= 0) return
        coins += amount
        prefs.edit().putInt("coins", coins).apply()
        onChanged?.invoke()
    }

    fun buyDice(skin: DiceSkin): Boolean {
        if (skin.id in ownedDice) return true
        if (skin.price < 0 || coins < skin.price) return false
        coins -= skin.price
        ownedDice = ownedDice + skin.id
        prefs.edit().putInt("coins", coins).putStringSet("ownedDice", ownedDice).apply()
        boughtSomething()
        equipDice(skin)
        return true
    }

    fun buyBoard(theme: BoardTheme): Boolean {
        if (theme.id in ownedBoards) return true
        if (theme.price < 0 || coins < theme.price) return false
        coins -= theme.price
        ownedBoards = ownedBoards + theme.id
        prefs.edit().putInt("coins", coins).putStringSet("ownedBoards", ownedBoards).apply()
        boughtSomething()
        equipBoard(theme)
        return true
    }

    fun buyPawn(style: PawnStyle): Boolean {
        if (style.id in ownedPawns) return true
        if (style.price < 0 || coins < style.price) return false
        coins -= style.price
        ownedPawns = ownedPawns + style.id
        prefs.edit().putInt("coins", coins).putStringSet("ownedPawns", ownedPawns).apply()
        boughtSomething()
        equipPawn(style)
        return true
    }

    fun buyFrame(frame: AvatarFrame): Boolean {
        if (frame.id in ownedFrames) return true
        if (frame.price < 0 || coins < frame.price) return false
        coins -= frame.price
        ownedFrames = ownedFrames + frame.id
        prefs.edit().putInt("coins", coins).putStringSet("ownedFrames", ownedFrames).apply()
        boughtSomething()
        equipFrame(frame)
        return true
    }

    fun equipPawn(style: PawnStyle) {
        if (style.id !in ownedPawns) return
        pawnId = style.id
        dropTrial("pawn")
        prefs.edit().putString("pawn", style.id).apply()
        onChanged?.invoke()
    }

    fun ownsFrame(id: String): Boolean = id in ownedFrames || (id == "vip" && vipActive)

    fun equipFrame(frame: AvatarFrame) {
        if (!ownsFrame(frame.id)) return
        frameId = frame.id
        dropTrial("frame")
        prefs.edit().putString("frame", frame.id).apply()
        onChanged?.invoke()
    }

    private fun boughtSomething() {
        bump(Missions.Kind.SHOP_BUY, 1)
        saveExtras()
        onChanged?.invoke()
    }

    fun equipDice(skin: DiceSkin) {
        if (skin.id !in ownedDice) return
        diceId = skin.id
        dropTrial("dice")
        prefs.edit().putString("dice", skin.id).apply()
        onChanged?.invoke()
    }

    fun equipBoard(theme: BoardTheme) {
        if (theme.id !in ownedBoards) return
        boardId = theme.id
        dropTrial("board")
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
        "ownedPawns" to ownedPawns.sorted(),
        "ownedFrames" to ownedFrames.sorted(),
        "pawn" to pawnId,
        "frame" to frameId,
        "missionSet" to Missions.SET_VERSION,
        "lastClaimDay" to lastClaimDay,
        "lastIndex" to lastIndex,
        "spinFreeDay" to spinFreeDay,
        "spinAdDay" to spinAdDay,
        "spinAdUsed" to spinAdUsed,
        "missionDay" to missionDay,
        "missionProgress" to missionProgress.toList(),
        "missionClaimed" to missionClaimed.map { if (it) 1 else 0 },
        "chestClaimed" to chestClaimed,
        "freeChestAt" to freeChestAt,
        "referralsPaid" to referralsPaid,
        "lastPrizeWeek" to lastPrizeWeek,
        "achievements" to achievementsClaimed.entries.joinToString(",") { "${it.key}:${it.value}" },
        "seasonId" to seasonId,
        "seasonXp" to seasonXp,
        "seasonFree" to seasonFree.sorted().joinToString(","),
        "seasonGoldClaimed" to seasonBonus.sorted().joinToString(","),
        "seasonGold" to seasonGold,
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
        ownedPawns = ids("ownedPawns", "pin")
        ownedFrames = ids("ownedFrames", "none")
        pawnId = (m["pawn"] as? String)?.takeIf { it in ownedPawns } ?: "pin"
        frameId = (m["frame"] as? String)?.takeIf { it in ownedFrames } ?: "none"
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
        missionDay = if ((m["missionSet"] as? Number)?.toInt() == Missions.SET_VERSION) long("missionDay") else -1L
        missionProgress = intList("missionProgress")
        missionClaimed = intList("missionClaimed").map { it != 0 }.toBooleanArray()
        chestClaimed = m["chestClaimed"] as? Boolean ?: false
        freeChestAt = (m["freeChestAt"] as? Number)?.toLong() ?: 0L
        referralsPaid = (m["referralsPaid"] as? Number)?.toInt() ?: 0
        lastPrizeWeek = m["lastPrizeWeek"] as? String ?: ""
        achievementsClaimed = parseClaims(m["achievements"] as? String)
        seasonId = (m["seasonId"] as? Number)?.toInt() ?: 0
        seasonXp = (m["seasonXp"] as? Number)?.toInt() ?: 0
        seasonFree = parseInts(m["seasonFree"] as? String)
        seasonBonus = parseInts(m["seasonGoldClaimed"] as? String)
        // Never lose a bought Gold Pass to an older cloud copy.
        seasonGold = maxOf(seasonGold, (m["seasonGold"] as? Number)?.toInt() ?: 0)
        prefs.edit().putString("achievements", m["achievements"] as? String ?: "").apply()
        saveSeason()
        prefs.edit().putLong("freeChestAt", freeChestAt).putInt("referralsPaid", referralsPaid).putString("lastPrizeWeek", lastPrizeWeek).apply()
        saveExtras()
        prefs.edit()
            .putBoolean("welcomed", true)
            .putInt("coins", coins)
            .putStringSet("ownedDice", ownedDice)
            .putStringSet("ownedBoards", ownedBoards)
            .putString("dice", diceId)
            .putString("board", boardId)
            .putStringSet("ownedPawns", ownedPawns)
            .putStringSet("ownedFrames", ownedFrames)
            .putString("pawn", pawnId)
            .putString("frame", frameId)
            .putLong("lastClaimDay", lastClaimDay)
            .putInt("lastIndex", lastIndex)
            .apply()
        dailyVersion++
    }
}
