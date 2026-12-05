package com.vishnu.ludo.ui

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

/**
 * A player-made avatar: one choice per part. Stored as a short code ("me:2.1.0.0.0.0.3.5") in the same
 * `avatar` string that used to hold an emoji, so it saves locally and travels through online rooms unchanged.
 */
data class AvatarLook(
    val skin: Int = 1,
    val hair: Int = 1,
    val hairColor: Int = 0,
    val eyes: Int = 0,
    val mouth: Int = 0,
    val extra: Int = 0,
    val shirt: Int = 0,
    val bg: Int = 0,
) {
    fun encode(): String = PREFIX + listOf(skin, hair, hairColor, eyes, mouth, extra, shirt, bg).joinToString(".")

    fun with(part: AvatarPart, index: Int): AvatarLook = when (part) {
        AvatarPart.SKIN -> copy(skin = index)
        AvatarPart.HAIR -> copy(hair = index)
        AvatarPart.HAIR_COLOR -> copy(hairColor = index)
        AvatarPart.EYES -> copy(eyes = index)
        AvatarPart.MOUTH -> copy(mouth = index)
        AvatarPart.EXTRA -> copy(extra = index)
        AvatarPart.SHIRT -> copy(shirt = index)
        AvatarPart.BACKGROUND -> copy(bg = index)
    }

    fun get(part: AvatarPart): Int = when (part) {
        AvatarPart.SKIN -> skin
        AvatarPart.HAIR -> hair
        AvatarPart.HAIR_COLOR -> hairColor
        AvatarPart.EYES -> eyes
        AvatarPart.MOUTH -> mouth
        AvatarPart.EXTRA -> extra
        AvatarPart.SHIRT -> shirt
        AvatarPart.BACKGROUND -> bg
    }

    companion object {
        const val PREFIX = "me:"

        fun isLook(avatar: String?): Boolean = avatar?.startsWith(PREFIX) == true

        /** Reads a code back. Unknown or out-of-range numbers wrap safely, so a bad code never crashes. */
        fun decode(avatar: String?): AvatarLook? {
            if (avatar == null || !isLook(avatar)) return null
            val n = avatar.removePrefix(PREFIX).split('.').map { it.toIntOrNull() ?: 0 }
            fun at(i: Int, part: AvatarPart) = n.getOrElse(i) { 0 }.mod(part.count)
            return AvatarLook(
                skin = at(0, AvatarPart.SKIN),
                hair = at(1, AvatarPart.HAIR),
                hairColor = at(2, AvatarPart.HAIR_COLOR),
                eyes = at(3, AvatarPart.EYES),
                mouth = at(4, AvatarPart.MOUTH),
                extra = at(5, AvatarPart.EXTRA),
                shirt = at(6, AvatarPart.SHIRT),
                bg = at(7, AvatarPart.BACKGROUND),
            )
        }

        fun random(r: Random = Random.Default): AvatarLook = AvatarLook(
            skin = r.nextInt(AvatarPart.SKIN.count),
            hair = r.nextInt(AvatarPart.HAIR.count),
            hairColor = r.nextInt(AvatarPart.HAIR_COLOR.count - 2), // mostly natural colours
            eyes = r.nextInt(AvatarPart.EYES.count),
            mouth = r.nextInt(AvatarPart.MOUTH.count),
            extra = if (r.nextFloat() < 0.4f) 0 else r.nextInt(AvatarPart.EXTRA.count),
            shirt = r.nextInt(AvatarPart.SHIRT.count),
            bg = r.nextInt(AvatarPart.BACKGROUND.count),
        )
    }
}

/** The parts a player can change, in the order the maker shows them. */
enum class AvatarPart(val title: String, val icon: String, val labels: List<String>, val isColour: Boolean) {
    SKIN("Skin", "✋", List(AvatarPalette.skins.size) { "" }, true),
    HAIR("Hair", "💇", listOf("Short", "Side swept", "Spiky", "Long", "Bun", "Curly", "Buzz", "Ponytail", "Mohawk"), false),
    HAIR_COLOR("Hair colour", "🎨", List(AvatarPalette.hair.size) { "" }, true),
    EYES("Eyes", "👀", listOf("Round", "Happy", "Wink", "Sleepy", "Starry"), false),
    MOUTH("Mouth", "👄", listOf("Smile", "Big grin", "Wow", "Smirk", "Cheeky"), false),
    EXTRA("Extras", "🕶️", listOf("None", "Glasses", "Shades", "Beard", "Moustache", "Bindi", "Earrings", "Headphones", "Cap", "Crown"), false),
    SHIRT("Shirt", "👕", List(AvatarPalette.shirts.size) { "" }, true),
    BACKGROUND("Background", "🖼️", List(AvatarPalette.backgrounds.size) { "" }, true);

    val count: Int get() = labels.size
}

object AvatarPalette {
    /** Light and shadow tone for each skin choice. */
    val skins = listOf(
        Color(0xFFFFE0C4) to Color(0xFFD9A784),
        Color(0xFFF2C29B) to Color(0xFFC98E62),
        Color(0xFFE9B48C) to Color(0xFFB97A50),
        Color(0xFFD9A07A) to Color(0xFFA06B45),
        Color(0xFFB57A50) to Color(0xFF7E4E2E),
        Color(0xFF8D5A3B) to Color(0xFF5C3820),
    )
    val hair = listOf(
        Color(0xFF1A0F0C), Color(0xFF3A2A22), Color(0xFF6B3E1F), Color(0xFFA0442A),
        Color(0xFFE2B659), Color(0xFF9A9AA3), Color(0xFF2F6BFF), Color(0xFFFF4F9A),
    )
    val shirts = listOf(
        Color(0xFF2F3A56), Color(0xFFE0457B), Color(0xFF1F7A6B), Color(0xFFF2A516),
        Color(0xFF7B2FF7), Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFFF5F5F5),
    )
    val backgrounds = listOf(
        Color(0xFF7B2FF7) to Color(0xFFFF4F9A),
        Color(0xFF00B4DB) to Color(0xFF0083B0),
        Color(0xFF11998E) to Color(0xFF38EF7D),
        Color(0xFFFF8008) to Color(0xFFFFC837),
        Color(0xFFE53935) to Color(0xFFFF7A59),
        Color(0xFF232526) to Color(0xFF5B5F66),
        Color(0xFF8E2DE2) to Color(0xFF4A00E0),
        Color(0xFFF7797D) to Color(0xFFFBD786),
    )

    fun swatch(part: AvatarPart, index: Int): Color = when (part) {
        AvatarPart.SKIN -> skins[index].first
        AvatarPart.HAIR_COLOR -> hair[index]
        AvatarPart.SHIRT -> shirts[index]
        AvatarPart.BACKGROUND -> backgrounds[index].first
        else -> Color.Gray
    }
}
