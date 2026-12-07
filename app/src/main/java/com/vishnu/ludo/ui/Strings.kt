package com.vishnu.ludo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** The language the UI is shown in ("en" or "hi"). */
val LocalLanguage = staticCompositionLocalOf { "en" }

/**
 * Translates an English UI text into the chosen language. Texts without a translation stay in English,
 * so a missing entry never breaks a screen. "{0}" in a text is replaced by [args].
 */
@Composable
@ReadOnlyComposable
fun tr(en: String, vararg args: Any): String = Strings.translate(LocalLanguage.current, en, *args)

object Strings {
    val LANGUAGES = listOf("en" to "English", "hi" to "हिन्दी")

    fun translate(lang: String, en: String, vararg args: Any): String {
        var text = if (lang == "hi") HI[en] ?: en else en
        args.forEachIndexed { i, a -> text = text.replace("{$i}", a.toString()) }
        return text
    }

    /** Hindi. Short game words players already use (Ludo, Shop, Online) stay in English where that reads better. */
    val HI: Map<String, String> = mapOf(
        // Settings
        "SETTINGS" to "सेटिंग्स",
        "Sound" to "आवाज़",
        "Vibration" to "कंपन",
        "Reminders" to "रिमाइंडर",
        "Graphics" to "ग्राफ़िक्स",
        "Auto" to "ऑटो",
        "High" to "हाई",
        "Smooth" to "स्मूथ",
        "Language" to "भाषा",
        "Fewer effects for a smoother game on this phone." to "इस फ़ोन पर स्मूथ गेम के लिए कम इफ़ेक्ट।",
        "Full effects and animations." to "पूरे इफ़ेक्ट और एनिमेशन।",
        // Home
        "PLAY WITH FRIENDS" to "दोस्तों के साथ खेलें",
        "Create a room · invite with a code" to "रूम बनाएं · कोड से बुलाएं",
        "VS COMPUTER" to "कंप्यूटर से",
        "PASS & PLAY" to "पास और खेलें",
        "2–4 on one phone" to "एक फ़ोन पर 2–4",
        "SHOP" to "दुकान",
        "PROFILE" to "प्रोफ़ाइल",
        "DAILY" to "रोज़ाना",
        "SPIN" to "स्पिन",
        "MISSIONS" to "मिशन",
        "CHEST" to "संदूक",
        "LEADERS" to "लीडर",
        "PASS" to "पास",
        "Made in India" to "भारत में बना",
        // Setup / tables
        "Players" to "खिलाड़ी",
        "Your colour" to "आपका रंग",
        "Rules" to "नियम",
        "Classic" to "क्लासिक",
        "Quick" to "क्विक",
        "START" to "शुरू करें",
        "Table" to "टेबल",
        "Entry" to "एंट्री",
        "Win" to "जीत",
        "Free" to "मुफ़्त",
        "Practice" to "अभ्यास",
        "Unlocks at level {0}" to "लेवल {0} पर खुलेगा",
        "Not enough coins" to "सिक्के कम हैं",
        // Missions / spin / chest
        "DAILY MISSIONS" to "रोज़ के मिशन",
        "New missions in" to "नए मिशन",
        "CLAIM" to "लें",
        "DONE" to "पूरा",
        "BONUS CHEST" to "बोनस संदूक",
        "OPEN" to "खोलें",
        "LUCKY SPIN" to "लकी स्पिन",
        "SPIN FREE" to "मुफ़्त स्पिन",
        "Good luck!" to "शुभकामनाएं!",
        "Your free spin is ready!" to "आपका मुफ़्त स्पिन तैयार है!",
        "Free spin used today" to "आज का मुफ़्त स्पिन हो गया",
        "Next free spin in" to "अगला मुफ़्त स्पिन",
        "WATCH VIDEO" to "वीडियो देखें",
        "FREE CHEST" to "मुफ़्त संदूक",
        "Opens in" to "खुलेगा",
        "Ready to open!" to "खोलने के लिए तैयार!",
        "OPEN NOW" to "अभी खोलें",
        "x2 WITH VIDEO" to "वीडियो से x2",
        // Game
        "Your turn · tap the dice" to "आपकी बारी · पासा दबाएं",
        "TAP" to "दबाएं",
        "YOU WIN!" to "आप जीते!",
        "PLAY AGAIN" to "फिर खेलें",
        "HOME" to "होम",
        "Level up!" to "लेवल अप!",
        "LEVEL" to "लेवल",
        // Profile & shop
        "MY PROFILE" to "मेरी प्रोफ़ाइल",
        "EDIT AVATAR" to "अवतार बदलें",
        "Dice" to "पासे",
        "Boards" to "बोर्ड",
        "Pawns" to "गोटियां",
        "Frames" to "फ़्रेम",
        "EQUIPPED" to "लगा हुआ",
        "USE" to "लगाएं",
        "Need {0} more" to "{0} और चाहिए",
        "TRY FREE" to "मुफ़्त आज़माएं",
        // Leaderboard / season / achievements
        "WEEKLY LEADERBOARD" to "साप्ताहिक लीडरबोर्ड",
        "Top 3 win coins every Monday" to "हर सोमवार टॉप 3 को सिक्के",
        "SEASON PASS" to "सीज़न पास",
        "ACHIEVEMENTS" to "उपलब्धियां",
        "Invite friends" to "दोस्तों को बुलाएं",
        "Saving your progress…" to "आपकी प्रगति सेव हो रही है…",
    )
}
