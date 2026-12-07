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
        "PLAY ONLINE" to "ऑनलाइन खेलें",
        "Real players or your friends" to "असली खिलाड़ी या आपके दोस्त",
        "FAMILY MODE" to "फ़ैमिली मोड",
        "PLAY SOLO" to "अकेले खेलें",
        "Beat Aarav, Diya & Kabir" to "आरव, दिया और कबीर को हराएं",
        "2–4 players, one phone" to "2–4 खिलाड़ी, एक फ़ोन",
        "Create a room · invite with a code" to "रूम बनाएं · कोड से बुलाएं",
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
        "How to play" to "कैसे खेलें",
        "🎲 Roll a 6 to bring a pawn out of your yard (in Quick mode pawns start out)." to "🎲 गोटी बाहर लाने के लिए 6 चाहिए (क्विक मोड में गोटियां पहले से बाहर)।",
        "👣 Move pawns round the board by the number rolled, then up your coloured path to the centre." to "👣 जितना आए उतना चलें, फिर अपने रंग के रास्ते से बीच तक।",
        "⚔️ Land on a rival's pawn to send it back to their yard — and roll again." to "⚔️ विरोधी की गोटी पर पहुँचें तो वह वापस जाएगी — और आपको फिर मौका।",
        "⭐ Star squares are safe: nobody can be captured there." to "⭐ तारे वाले खाने सुरक्षित हैं: वहाँ कोई नहीं कटता।",
        "6️⃣ A six, a capture or a pawn reaching home gives another roll. Three sixes in a row lose the turn." to "6️⃣ छक्का, गोटी काटने या घर पहुँचने पर फिर मौका। लगातार तीन छक्के पर बारी जाती है।",
        "🏆 Classic: get all 4 pawns home first. Quick: the first 2 home wins." to "🏆 क्लासिक: पहले चारों गोटियां घर। क्विक: पहले 2 घर पहुँचाने वाला जीते।",
        "⏱️ Take too long and the game plays your move for you." to "⏱️ देर करने पर खेल आपकी चाल खुद चल देगा।",
        "GET COINS" to "सिक्के पाएं",
        "FREE COINS" to "मुफ़्त सिक्के",
        "COIN PACKS" to "सिक्कों के पैक",
        "QUICK MATCH" to "क्विक मैच",
        "Saving your progress…" to "आपकी प्रगति सेव हो रही है…",
        "Game mode" to "खेल का तरीका",
        "Back to home" to "होम पर वापस",
        "All 4 pawns home · needs a 6 to unlock" to "चारों गोटियां घर · खोलने के लिए 6 चाहिए",
        "Pawns start unlocked · first 2 home wins" to "गोटियां खुली · पहले 2 घर पहुँचाए वो जीते",
        "PLAY AGAIN" to "फिर खेलें",
        "REMATCH" to "दोबारा मैच",
        "DAILY REWARD" to "रोज़ का इनाम",
        "Come back every day · Day 7 is the big chest!" to "रोज़ आएं · 7वें दिन बड़ा संदूक!",
        "Today's reward is collected.\nSee you tomorrow!" to "आज का इनाम मिल गया।\nकल मिलते हैं!",
        "DAY {0}" to "दिन {0}",
        "Win up to 1,000 coins every day" to "रोज़ 1,000 सिक्के तक जीतें",
        "WATCH VIDEO · SPIN AGAIN" to "वीडियो देखें · फिर स्पिन करें",
        "Free spin in" to "मुफ़्त स्पिन",
        "✓ Trying it next match" to "✓ अगले मैच में आज़माएं",
        "Get the Gold Pass to collect gold rewards" to "गोल्ड इनाम लेने के लिए गोल्ड पास लें",
        "COLLECTED" to "मिल गया",
        "COLLECT" to "लें",
        "Season item" to "सीज़न आइटम",
        "Play +20" to "खेलें +20",
        "Win +50" to "जीत +50",
        "Capture +5" to "काटें +5",
        "Home +3" to "घर +3",
        "to the next level" to "अगले लेवल तक",
        "IN USE · 1 MATCH" to "इस्तेमाल में · 1 मैच",
        "Buy to keep it forever" to "हमेशा के लिए खरीदें",
        "{0} unlocked!" to "{0} अनलॉक!",
        "It's yours for your next match. Buy it to keep it forever." to "अगले मैच के लिए आपका। हमेशा रखने के लिए खरीदें।",
        "STATISTICS" to "आंकड़े",
        "{0} played · {1} wins" to "{0} खेले · {1} जीत",
        "Solo & online matches" to "अकेले और ऑनलाइन मैच",
        "Starting in {0}s" to "{0} सेकंड में शुरू",
        "Adding a bot…" to "बॉट जुड़ रहा है…",
        "If no one joins, a bot will play with you." to "कोई नहीं आया तो एक बॉट आपके साथ खेलेगा।",
        "If the table isn't full, bots will take the empty seats." to "टेबल भरी नहीं तो खाली जगहों पर बॉट खेलेंगे।",
        "SEASON" to "सीज़न",
        "GOLD PASS" to "गोल्ड पास",
        "FREE" to "मुफ़्त",
        "ends in {0} days" to "{0} दिन बाकी",
        "Level {0} / {1}" to "लेवल {0} / {1}",
        "every match gives XP, wins give more" to "हर मैच से XP, जीत पर ज़्यादा",
        "+{0} XP · {1} left today" to "+{0} XP · आज {1} बाकी",
        "COLLECT ALL ({0})" to "सब लें ({0})",
        "{0} rewards collected!" to "{0} इनाम मिले!",
        "GOLD PASS ACTIVE" to "गोल्ड पास चालू",
        "Gold rewards unlocked · +{0}% season XP" to "गोल्ड इनाम खुले · +{0}% सीज़न XP",
        "30 gold rewards worth {0}+ coins, the Gold Pass dice, Champion Arena board and +{1}% season XP" to "{0}+ सिक्कों के 30 गोल्ड इनाम, गोल्ड पास पासा, चैंपियन एरीना बोर्ड और +{1}% सीज़न XP",
        "BUY · {0}" to "खरीदें · {0}",
        "Unlock the Gold Pass?" to "गोल्ड पास खोलें?",
        "{0} coins for this season's Gold Pass. Gold rewards for the levels you've reached are ready at once." to "इस सीज़न के गोल्ड पास के लिए {0} सिक्के। पहुँचे हुए लेवल के गोल्ड इनाम तुरंत मिलेंगे।",
        "Gold Pass unlocked!" to "गोल्ड पास खुल गया!",
        "Unlock" to "खोलें",
        "Cancel" to "रद्द करें",
        "Season items are yours to keep. A new season with new rewards starts when this one ends." to "सीज़न आइटम हमेशा आपके। यह सीज़न खत्म होते ही नए इनाम के साथ नया सीज़न।",
        "💬  INVITE ON WHATSAPP" to "💬  WhatsApp पर बुलाएं",
        "Each friend who joins with your link gets 300 coins, and you get 500." to "आपके लिंक से जुड़ने वाले हर दोस्त को 300 सिक्के, और आपको 500।",
        "Chest opened!" to "संदूक खुल गया!",
        // Mission hints
        "Any mode counts" to "कोई भी मोड चलेगा",
        "Solo or online" to "अकेले या ऑनलाइन",
        "Knock rivals back to base" to "विरोधियों को वापस भेजें",
        "Every pawn that reaches home" to "घर पहुँचने वाली हर गोटी",
        "Choose ⚡ Quick in the setup" to "सेटअप में ⚡ क्विक चुनें",
        "Pick 4 players" to "4 खिलाड़ी चुनें",
        "Create or join a room" to "रूम बनाएं या जुड़ें",
        "Podium finishes in 3–4 player games" to "3–4 खिलाड़ियों के खेल में टॉप 2",
        "Sixes you roll in any match" to "किसी भी मैच में आपके छक्के",
        "None of your pawns captured" to "आपकी कोई गोटी न कटे",
        "Hunt them down in one game" to "एक ही खेल में काटें",
        "Choose 👑 Classic in the setup" to "सेटअप में 👑 क्लासिक चुनें",
        "Short games, fast coins" to "छोटे खेल, जल्दी सिक्के",
        "A loss starts the count again" to "हारने पर गिनती फिर से",
        "Free spin on the home screen" to "होम पर मुफ़्त स्पिन",
        "Dice, boards, pawns or frames" to "पासे, बोर्ड, गोटियां या फ़्रेम",
        // Reactions
        "Well played!" to "बहुत बढ़िया!",
        "Hurry up!" to "जल्दी करो!",
        "Nice move" to "अच्छी चाल",
        "Oops!" to "उफ़!",
        "Good luck" to "शुभकामनाएं",
        "Not again!" to "फिर से नहीं!",
        "Thank you" to "धन्यवाद",
        "Wow!" to "वाह!",
        "Revenge time 😈" to "बदला लूंगा 😈",
        "One more game?" to "एक और खेल?",
        // Tables
        "Bronze" to "ब्रॉन्ज़",
        "Silver" to "सिल्वर",
        "Gold" to "गोल्ड",
        "Diamond" to "डायमंड",
        "Royal" to "रॉयल",
    )

    /** Translates the game's status line ("Rolled 4 · tap a token", "Aarav is thinking…", …). */
    fun message(lang: String, msg: String): String {
        if (lang != "hi") return msg
        HI[msg]?.let { return it }
        for ((pattern, template) in HI_MESSAGES) {
            val m = pattern.matchEntire(msg) ?: continue
            var out = template
            m.groupValues.drop(1).forEachIndexed { i, g -> out = out.replace("{$i}", g) }
            return out
        }
        return msg
    }

    private val HI_MESSAGES: List<Pair<Regex, String>> = listOf(
        Regex("(.+)'s turn · tap the dice") to "{0} की बारी · पासा दबाएं",
        Regex("(.+) is thinking…") to "{0} सोच रहा है…",
        Regex("Three 6s! (.+) loses the turn") to "तीन छक्के! {0} की बारी गई",
        Regex("(.+) rolled (\\d) · no moves") to "{0} ने {1} फेंका · कोई चाल नहीं",
        Regex("(.+) rolled (\\d)") to "{0} ने {1} फेंका",
        Regex("Rolled (\\d) · tap a token") to "{0} आया · गोटी दबाएं",
        Regex("You win!") to "आप जीते!",
        Regex("(.+) wins!") to "{0} जीता!",
        Regex("Captured! (.+) rolls again") to "कट गई! {0} फिर फेंकेगा",
        Regex("Token home! (.+) rolls again") to "गोटी घर पहुँची! {0} फिर फेंकेगा",
        Regex("Six! (.+) rolls again") to "छक्का! {0} फिर फेंकेगा",
    )

    /** A mission's title in [lang]. */
    fun missionTitle(lang: String, m: com.vishnu.ludo.game.Missions.Mission): String {
        if (lang != "hi") return m.title
        val n = m.target
        return when (m.kind) {
            com.vishnu.ludo.game.Missions.Kind.PLAY -> "$n मैच खेलें"
            com.vishnu.ludo.game.Missions.Kind.WIN -> if (n == 1) "एक मैच जीतें" else "$n मैच जीतें"
            com.vishnu.ludo.game.Missions.Kind.CAPTURE -> "$n गोटियां काटें"
            com.vishnu.ludo.game.Missions.Kind.PAWNS_HOME -> "$n गोटियां घर पहुँचाएं"
            com.vishnu.ludo.game.Missions.Kind.WIN_QUICK -> "एक क्विक मैच जीतें"
            com.vishnu.ludo.game.Missions.Kind.WIN_BIG_TABLE -> "4 खिलाड़ियों का मैच जीतें"
            com.vishnu.ludo.game.Missions.Kind.PLAY_ONLINE -> "दोस्तों के साथ एक मैच खेलें"
            com.vishnu.ludo.game.Missions.Kind.TOP_TWO -> "$n बार पहले या दूसरे आएं"
            com.vishnu.ludo.game.Missions.Kind.ROLL_SIXES -> "$n छक्के फेंकें"
            com.vishnu.ludo.game.Missions.Kind.FLAWLESS_WIN -> "बिना गोटी कटे जीतें"
            com.vishnu.ludo.game.Missions.Kind.BIG_CAPTURE -> "एक मैच में $n गोटियां काटें"
            com.vishnu.ludo.game.Missions.Kind.WIN_CLASSIC -> "एक क्लासिक मैच जीतें"
            com.vishnu.ludo.game.Missions.Kind.PLAY_QUICK -> "$n क्विक मैच खेलें"
            com.vishnu.ludo.game.Missions.Kind.WIN_STREAK -> "लगातार $n मैच जीतें"
            com.vishnu.ludo.game.Missions.Kind.LUCKY_SPIN -> "लकी व्हील घुमाएं"
            com.vishnu.ludo.game.Missions.Kind.SHOP_BUY -> "दुकान से कुछ खरीदें"
        }
    }
}
