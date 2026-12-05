package com.vishnu.ludo.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
        dailyVersion++
    }

    fun add(amount: Int) {
        if (amount <= 0) return
        coins += amount
        prefs.edit().putInt("coins", coins).apply()
    }

    fun buyDice(skin: DiceSkin): Boolean {
        if (skin.id in ownedDice) return true
        if (coins < skin.price) return false
        coins -= skin.price
        ownedDice = ownedDice + skin.id
        prefs.edit().putInt("coins", coins).putStringSet("ownedDice", ownedDice).apply()
        equipDice(skin)
        return true
    }

    fun buyBoard(theme: BoardTheme): Boolean {
        if (theme.id in ownedBoards) return true
        if (coins < theme.price) return false
        coins -= theme.price
        ownedBoards = ownedBoards + theme.id
        prefs.edit().putInt("coins", coins).putStringSet("ownedBoards", ownedBoards).apply()
        equipBoard(theme)
        return true
    }

    fun equipDice(skin: DiceSkin) {
        if (skin.id !in ownedDice) return
        diceId = skin.id
        prefs.edit().putString("dice", skin.id).apply()
    }

    fun equipBoard(theme: BoardTheme) {
        if (theme.id !in ownedBoards) return
        boardId = theme.id
        prefs.edit().putString("board", theme.id).apply()
    }
}
