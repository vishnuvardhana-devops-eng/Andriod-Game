package com.vishnu.ludo.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Decoration printed on a dice's faces. */
enum class DicePattern { NONE, MARBLE, STRIPES, STARS, FLAMES, RAINBOW, SEAM, SPARKLE }

/** Shape of the pips. */
enum class PipShape { DOT, HEART, STAR, DIAMOND }

/** A purchasable dice look. */
data class DiceSkin(
    val id: String,
    val name: String,
    val price: Int,
    val faceLight: Color,
    val faceDark: Color,
    val pip: Color,
    val pipOne: Color,
    val edge: Color,
    val pattern: DicePattern = DicePattern.NONE,
    val pipShape: PipShape = PipShape.DOT,
    /** Pips glow (for dark dice). */
    val glow: Boolean = false,
    /** Extra colour for patterns. */
    val accent: Color = pipOne,
)

/** A purchasable board look: frame, table background and glow. */
data class BoardTheme(
    val id: String,
    val name: String,
    val price: Int,
    val frame: List<Color>,
    val frameEdge: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val glow: Color,
    val cell: Color,
)

/** How pawns are drawn. The player's colour always stays, only the shape changes. */
enum class PawnShape { PIN, DISC, CROWN, GEM, STAR, HEART }

data class PawnStyle(val id: String, val name: String, val price: Int, val shape: PawnShape)

/** Decoration around the player's own avatar (home, profile and in-game). */
enum class FrameKind { NONE, GOLD, LAUREL, NEON, FLAME, ROYAL, DIAMOND, RAINBOW, SEASON, VIP }

data class AvatarFrame(val id: String, val name: String, val price: Int, val kind: FrameKind)

object Cosmetics {
    val dice: List<DiceSkin> = listOf(
        DiceSkin("classic", "Classic", 0, Color(0xFFFFFFFF), Color(0xFFE4DEF2), Color(0xFF1E1846), Color(0xFFE8292F), Color(0xFFB8B0D6)),
        DiceSkin("gold", "Royal Gold", 800, Color(0xFFFFF1A8), Color(0xFFE0A82E), Color(0xFF5A3A00), Color(0xFF8A1010), Color(0xFF9A6A00), DicePattern.SPARKLE),
        DiceSkin("ruby", "Ruby", 1200, Color(0xFFFF8A96), Color(0xFFB3122A), Color(0xFFFFFFFF), Color(0xFFFFE27A), Color(0xFF6E0614), DicePattern.MARBLE, accent = Color(0xFFFFC2CA)),
        DiceSkin("ocean", "Ocean", 1200, Color(0xFF8FE0FF), Color(0xFF1769C4), Color(0xFFFFFFFF), Color(0xFFFFE27A), Color(0xFF0B3C78), DicePattern.STRIPES, accent = Color(0xFFBDEFFF)),
        DiceSkin("candy", "Candy Heart", 1500, Color(0xFFFFD1E8), Color(0xFFFF6FB0), Color(0xFFE0115F), Color(0xFFE0115F), Color(0xFFB0306A), DicePattern.STRIPES, PipShape.HEART, accent = Color(0xFFFFFFFF)),
        DiceSkin("emerald", "Emerald", 1500, Color(0xFF9CF5C4), Color(0xFF0E8A45), Color(0xFFFFFFFF), Color(0xFFFFE27A), Color(0xFF054A24), DicePattern.MARBLE, PipShape.DIAMOND, accent = Color(0xFFD5FFE8)),
        DiceSkin("neon", "Neon Night", 2000, Color(0xFF3A3A55), Color(0xFF111122), Color(0xFF39FF88), Color(0xFFFF3DCB), Color(0xFF39FF88), glow = true),
        DiceSkin("cricket", "Cricket Ball", 2000, Color(0xFFE2453F), Color(0xFF8E1510), Color(0xFFFFF6E0), Color(0xFFFFF6E0), Color(0xFF5A0A06), DicePattern.SEAM, accent = Color(0xFFFFF6E0)),
        DiceSkin("ice", "Ice Crystal", 2500, Color(0xFFF2FBFF), Color(0xFF9ED8F5), Color(0xFF1C6FB5), Color(0xFF1C6FB5), Color(0xFF6FAED6), DicePattern.SPARKLE, PipShape.DIAMOND, accent = Color(0xFFFFFFFF)),
        DiceSkin("tiger", "Tiger", 2500, Color(0xFFFFC266), Color(0xFFE07A10), Color(0xFF241000), Color(0xFF241000), Color(0xFF8A4200), DicePattern.FLAMES, accent = Color(0xFF3A1A00)),
        DiceSkin("galaxy", "Galaxy", 3000, Color(0xFFA78BFF), Color(0xFF2A0F6B), Color(0xFFFFE27A), Color(0xFF7CF7FF), Color(0xFF150640), DicePattern.STARS, glow = true, accent = Color(0xFFFFFFFF)),
        DiceSkin("lava", "Lava", 3500, Color(0xFF4A2A22), Color(0xFF140805), Color(0xFFFFA22B), Color(0xFFFFE27A), Color(0xFFFF5A1F), DicePattern.FLAMES, glow = true, accent = Color(0xFFFF5A1F)),
        DiceSkin("rainbow", "Rainbow", 4000, Color(0xFFFFFFFF), Color(0xFFEDE6FF), Color(0xFF1E1846), Color(0xFFE8292F), Color(0xFFB8B0D6), DicePattern.RAINBOW),
        // Season pass only (price -1: not sold).
        DiceSkin("season", "Season Champion", -1, Color(0xFFB98CFF), Color(0xFF4A1A9C), Color(0xFFFFE27A), Color(0xFFFFE27A), Color(0xFF2A0C66), DicePattern.SPARKLE, PipShape.STAR, glow = true, accent = Color(0xFFFFE9A3)),
        DiceSkin("star", "Superstar", 5000, Color(0xFF3B2A8C), Color(0xFF120A3A), Color(0xFFFFD84A), Color(0xFFFFD84A), Color(0xFFFFC83D), DicePattern.SPARKLE, PipShape.STAR, glow = true, accent = Color(0xFFFFE9A3)),
    )

    val boards: List<BoardTheme> = listOf(
        BoardTheme(
            "royal", "Royal Gold", 0,
            listOf(Color(0xFFFFE9A3), Color(0xFFFFC83D), Color(0xFFD4890A), Color(0xFFFFC83D), Color(0xFFFFE9A3)),
            Color(0xFF7A4A00), Color(0xFF2B1E7A), Color(0xFF0E0A33), Color(0xFF7A5CFF), Color.White,
        ),
        BoardTheme(
            "wood", "Teak Wood", 1000,
            listOf(Color(0xFFE8BE86), Color(0xFFB0753A), Color(0xFF7A4A1E), Color(0xFFB0753A), Color(0xFFE8BE86)),
            Color(0xFF4A2A0E), Color(0xFF4A2C17), Color(0xFF160B04), Color(0xFFFF9A3D), Color(0xFFFFF8EC),
        ),
        BoardTheme(
            "emerald", "Emerald", 1500,
            listOf(Color(0xFFB4FAD4), Color(0xFF2BC07E), Color(0xFF0B5E3A), Color(0xFF2BC07E), Color(0xFFB4FAD4)),
            Color(0xFF063A23), Color(0xFF0F4A36), Color(0xFF031410), Color(0xFF2BFFAA), Color(0xFFF4FFF9),
        ),
        BoardTheme(
            "neon", "Cyber Neon", 1500,
            listOf(Color(0xFF7CF7FF), Color(0xFF1A9DFF), Color(0xFF7B2FF7), Color(0xFF1A9DFF), Color(0xFF7CF7FF)),
            Color(0xFF14064A), Color(0xFF0B1238), Color(0xFF02030C), Color(0xFF00E5FF), Color(0xFFF2F7FF),
        ),
        BoardTheme(
            "rose", "Rose Garden", 2000,
            listOf(Color(0xFFFFD6E4), Color(0xFFFF7EA8), Color(0xFFB3245A), Color(0xFFFF7EA8), Color(0xFFFFD6E4)),
            Color(0xFF5E0F2E), Color(0xFF4A1230), Color(0xFF16040D), Color(0xFFFF6FA5), Color(0xFFFFF7FA),
        ),
        BoardTheme(
            "diamond", "Diamond", 2500,
            listOf(Color(0xFFFFFFFF), Color(0xFFCFE3FF), Color(0xFF7E9CC9), Color(0xFFCFE3FF), Color(0xFFFFFFFF)),
            Color(0xFF3B557F), Color(0xFF26385C), Color(0xFF0A1020), Color(0xFF9CC8FF), Color.White,
        ),
        // Season pass only.
        BoardTheme(
            "season", "Champion Arena", -1,
            listOf(Color(0xFFFFF1B8), Color(0xFFFFC83D), Color(0xFF9B4DFF), Color(0xFFFFC83D), Color(0xFFFFF1B8)),
            Color(0xFF3A1270), Color(0xFF2A0F5C), Color(0xFF0A0320), Color(0xFFFFC83D), Color(0xFFFFFDF5),
        ),
        BoardTheme(
            "midnight", "Midnight Palace", 3500,
            listOf(Color(0xFFE9D7FF), Color(0xFF9B6BFF), Color(0xFF3A1A8C), Color(0xFFFFC83D), Color(0xFFE9D7FF)),
            Color(0xFF1A0A40), Color(0xFF120A30), Color(0xFF02010A), Color(0xFFB98CFF), Color(0xFFF8F4FF),
        ),
    )

    val pawns: List<PawnStyle> = listOf(
        PawnStyle("pin", "Classic Pin", 0, PawnShape.PIN),
        PawnStyle("disc", "Coin Token", 600, PawnShape.DISC),
        PawnStyle("heart", "Sweetheart", 1200, PawnShape.HEART),
        PawnStyle("crown", "King's Crown", 1800, PawnShape.CROWN),
        PawnStyle("gem", "Crystal Gem", 2500, PawnShape.GEM),
        PawnStyle("star", "Superstar", 3000, PawnShape.STAR),
    )

    val frames: List<AvatarFrame> = listOf(
        AvatarFrame("none", "No Frame", 0, FrameKind.NONE),
        AvatarFrame("gold", "Gold Ring", 500, FrameKind.GOLD),
        AvatarFrame("laurel", "Champion Laurel", 1200, FrameKind.LAUREL),
        AvatarFrame("neon", "Neon Pulse", 1800, FrameKind.NEON),
        AvatarFrame("flame", "On Fire", 2500, FrameKind.FLAME),
        AvatarFrame("royal", "Royal Crown", 3000, FrameKind.ROYAL),
        AvatarFrame("rainbow", "Rainbow Halo", 3500, FrameKind.RAINBOW),
        AvatarFrame("diamond", "Diamond Elite", 5000, FrameKind.DIAMOND),
        AvatarFrame("season", "Season Laurel", -1, FrameKind.SEASON),
        AvatarFrame("vip", "VIP Crown", -1, FrameKind.VIP),
    )

    /** Items that can't be bought: season pass rewards and the VIP frame. */
    fun exclusive(price: Int): Boolean = price < 0

    fun diceById(id: String) = dice.firstOrNull { it.id == id } ?: dice.first()
    fun boardById(id: String) = boards.firstOrNull { it.id == id } ?: boards.first()
    fun pawnById(id: String) = pawns.firstOrNull { it.id == id } ?: pawns.first()
    fun frameById(id: String) = frames.firstOrNull { it.id == id } ?: frames.first()
}

val LocalDiceSkin = staticCompositionLocalOf { Cosmetics.dice.first() }
val LocalBoardTheme = staticCompositionLocalOf { Cosmetics.boards.first() }
val LocalPawnStyle = staticCompositionLocalOf { Cosmetics.pawns.first() }
val LocalAvatarFrame = staticCompositionLocalOf { Cosmetics.frames.first() }
