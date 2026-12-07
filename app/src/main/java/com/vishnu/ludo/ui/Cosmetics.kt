package com.vishnu.ludo.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Decoration printed on a dice's faces. */
enum class DicePattern { NONE, MARBLE, STRIPES, STARS, FLAMES, RAINBOW, SEAM, SPARKLE }

/** What the dice is made of: changes the shading. */
enum class DiceMaterial { SOLID, METAL, GLASS, WOOD }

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
    val material: DiceMaterial = DiceMaterial.SOLID,
)

/** The board's artwork style: what the track squares and the yards' inner courts look like. */
enum class BoardArt { CLASSIC, WOOD, STADIUM, NEON, CANDY, RANGOLI, OCEAN, MARBLE, STARRY, PALACE }

/** A purchasable board look: art style, frame, table background and glow. */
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
    val art: BoardArt = BoardArt.CLASSIC,
    /** Grid lines. */
    val line: Color = Color(0xFF3A3360),
    /** Second colour used by the art (grain, veins, stars, petals…). */
    val accent: Color = Color.White,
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
        DiceSkin("gold", "Royal Gold", 800, Color(0xFFFFF4C2), Color(0xFFE0A82E), Color(0xFF5A3A00), Color(0xFF8A1010), Color(0xFF8A5A00), material = DiceMaterial.METAL),
        DiceSkin("silver", "Silver Chrome", 1000, Color(0xFFFFFFFF), Color(0xFFAAB4C4), Color(0xFF1E2A3A), Color(0xFF1C6FB5), Color(0xFF5E6878), material = DiceMaterial.METAL),
        DiceSkin("ruby", "Ruby Gem", 1200, Color(0xFFFF8A96), Color(0xFFB3122A), Color(0xFFFFFFFF), Color(0xFFFFE27A), Color(0xFF6E0614), glow = true, material = DiceMaterial.GLASS),
        DiceSkin("ocean", "Sapphire Gem", 1200, Color(0xFF8FD3FF), Color(0xFF1250B8), Color(0xFFFFFFFF), Color(0xFFFFE27A), Color(0xFF0B2F78), glow = true, material = DiceMaterial.GLASS),
        DiceSkin("emerald", "Emerald Gem", 1500, Color(0xFF9CF5C4), Color(0xFF0E8A45), Color(0xFFFFFFFF), Color(0xFFFFE27A), Color(0xFF054A24), glow = true, material = DiceMaterial.GLASS),
        DiceSkin("candy", "Candy Heart", 1500, Color(0xFFFFE3F0), Color(0xFFFF8CC0), Color(0xFFE0115F), Color(0xFFE0115F), Color(0xFFB0306A), pipShape = PipShape.HEART),
        DiceSkin("tiger", "Teak Wood", 1500, Color(0xFFE8B77A), Color(0xFFA86A35), Color(0xFF3A1A04), Color(0xFF8A1010), Color(0xFF5E3414), accent = Color(0xFF7A4A1E), material = DiceMaterial.WOOD),
        DiceSkin("cricket", "Cricket Ball", 2000, Color(0xFFE2453F), Color(0xFF8E1510), Color(0xFFFFF6E0), Color(0xFFFFF6E0), Color(0xFF5A0A06), DicePattern.SEAM, accent = Color(0xFFFFF6E0)),
        DiceSkin("neon", "Neon Night", 2000, Color(0xFF3A3A55), Color(0xFF111122), Color(0xFF39FF88), Color(0xFFFF3DCB), Color(0xFF39FF88), glow = true),
        DiceSkin("ice", "Ice Crystal", 2500, Color(0xFFF2FBFF), Color(0xFF9ED8F5), Color(0xFF1C6FB5), Color(0xFF1C6FB5), Color(0xFF6FAED6), DicePattern.SPARKLE, PipShape.DIAMOND, accent = Color(0xFFFFFFFF), material = DiceMaterial.GLASS),
        DiceSkin("onyx", "Black Onyx", 3000, Color(0xFF4A4A58), Color(0xFF0E0E14), Color(0xFFFFD84A), Color(0xFFFFD84A), Color(0xFF000000), glow = true, material = DiceMaterial.METAL),
        DiceSkin("galaxy", "Galaxy", 3000, Color(0xFFA78BFF), Color(0xFF2A0F6B), Color(0xFFFFE27A), Color(0xFF7CF7FF), Color(0xFF150640), DicePattern.STARS, glow = true, accent = Color(0xFFFFFFFF), material = DiceMaterial.GLASS),
        DiceSkin("lava", "Lava", 3500, Color(0xFF4A2A22), Color(0xFF140805), Color(0xFFFFA22B), Color(0xFFFFE27A), Color(0xFFFF5A1F), DicePattern.FLAMES, glow = true, accent = Color(0xFFFF5A1F)),
        DiceSkin("rainbow", "Rainbow", 4000, Color(0xFFFFFFFF), Color(0xFFEDE6FF), Color(0xFF1E1846), Color(0xFFE8292F), Color(0xFFB8B0D6), DicePattern.RAINBOW, material = DiceMaterial.GLASS),
        // Starter bundle only.
        DiceSkin("lucky", "Lucky Charm", -1, Color(0xFFFFF4C2), Color(0xFFFFB627), Color(0xFFB3122A), Color(0xFF0E8A45), Color(0xFF9A5A00), DicePattern.SPARKLE, PipShape.HEART, accent = Color(0xFFFFFFFF), material = DiceMaterial.METAL),
        // Season pass only (price -1: not sold).
        DiceSkin("season", "Season Champion", -1, Color(0xFFB98CFF), Color(0xFF4A1A9C), Color(0xFFFFE27A), Color(0xFFFFE27A), Color(0xFF2A0C66), DicePattern.SPARKLE, PipShape.STAR, glow = true, accent = Color(0xFFFFE9A3), material = DiceMaterial.GLASS),
        // Season Gold Pass only.
        DiceSkin("goldpass", "Gold Pass", -1, Color(0xFFFFF6D0), Color(0xFFE5A50A), Color(0xFF3A1270), Color(0xFFB3122A), Color(0xFF7A4A00), DicePattern.SPARKLE, PipShape.STAR, glow = true, accent = Color(0xFFFFFFFF), material = DiceMaterial.METAL),
        DiceSkin("star", "Superstar", 5000, Color(0xFF3B2A8C), Color(0xFF120A3A), Color(0xFFFFD84A), Color(0xFFFFD84A), Color(0xFFFFC83D), DicePattern.SPARKLE, PipShape.STAR, glow = true, accent = Color(0xFFFFE9A3), material = DiceMaterial.METAL),
    )

    val boards: List<BoardTheme> = listOf(
        BoardTheme(
            "royal", "Royal Classic", 0,
            listOf(Color(0xFFFFE9A3), Color(0xFFFFC83D), Color(0xFFD4890A), Color(0xFFFFC83D), Color(0xFFFFE9A3)),
            Color(0xFF7A4A00), Color(0xFF2B1E7A), Color(0xFF0E0A33), Color(0xFF7A5CFF), Color.White,
        ),
        BoardTheme(
            "wood", "Teak Wood", 1000,
            listOf(Color(0xFF8A5226), Color(0xFF5E3414), Color(0xFF3E1F08), Color(0xFF5E3414), Color(0xFF8A5226)),
            Color(0xFF2A1404), Color(0xFF4A2C17), Color(0xFF160B04), Color(0xFFFF9A3D), Color(0xFFF2D2A6),
            art = BoardArt.WOOD, line = Color(0xFF6E4320), accent = Color(0xFFC98E55),
        ),
        BoardTheme(
            "emerald", "Cricket Stadium", 1500,
            listOf(Color(0xFF3FBF5F), Color(0xFF1E8A3A), Color(0xFF0E5A22), Color(0xFF1E8A3A), Color(0xFF3FBF5F)),
            Color(0xFF07361A), Color(0xFF0F4A26), Color(0xFF031408), Color(0xFF7CFF9E), Color(0xFFF7FFF4),
            art = BoardArt.STADIUM, line = Color(0xFF2E7D45), accent = Color(0xFF4CAF50),
        ),
        BoardTheme(
            "neon", "Neon Arcade", 1500,
            listOf(Color(0xFF2A1060), Color(0xFF14063A), Color(0xFF08021E), Color(0xFF14063A), Color(0xFF2A1060)),
            Color(0xFF00E5FF), Color(0xFF0B1238), Color(0xFF02030C), Color(0xFF00E5FF), Color(0xFF17123A),
            art = BoardArt.NEON, line = Color(0xFF00E5FF), accent = Color(0xFFFF3DCB),
        ),
        BoardTheme(
            "rose", "Candy Land", 2000,
            listOf(Color(0xFFFFD6E8), Color(0xFFFF8CC0), Color(0xFFE04A92), Color(0xFFFF8CC0), Color(0xFFFFD6E8)),
            Color(0xFF9C1F5C), Color(0xFF5A1A4A), Color(0xFF1E0618), Color(0xFFFF8CC0), Color(0xFFFFF4FA),
            art = BoardArt.CANDY, line = Color(0xFFE88AB8), accent = Color(0xFFFFFFFF),
        ),
        BoardTheme(
            "rangoli", "Rangoli Festival", 2000,
            listOf(Color(0xFFFFB347), Color(0xFFFF6F00), Color(0xFFC2185B), Color(0xFFFF6F00), Color(0xFFFFB347)),
            Color(0xFF7A0E3A), Color(0xFF5A1036), Color(0xFF1A030F), Color(0xFFFFB347), Color(0xFFFFF6E5),
            art = BoardArt.RANGOLI, line = Color(0xFFD08A3C), accent = Color(0xFFFFFFFF),
        ),
        BoardTheme(
            "ocean", "Ocean Breeze", 2500,
            listOf(Color(0xFF7FE7F2), Color(0xFF1FB2C9), Color(0xFF0A6E85), Color(0xFF1FB2C9), Color(0xFF7FE7F2)),
            Color(0xFF053E4D), Color(0xFF0A3E5C), Color(0xFF02121C), Color(0xFF5CE1FF), Color(0xFFFFF5DC),
            art = BoardArt.OCEAN, line = Color(0xFF7AB8C4), accent = Color(0xFFFFFFFF),
        ),
        BoardTheme(
            "diamond", "Marble Palace", 2500,
            listOf(Color(0xFFFFF4C2), Color(0xFFE5B53A), Color(0xFFA6760C), Color(0xFFE5B53A), Color(0xFFFFF4C2)),
            Color(0xFF6A4A00), Color(0xFF26385C), Color(0xFF0A1020), Color(0xFFFFE08A), Color(0xFFF7F5F2),
            art = BoardArt.MARBLE, line = Color(0xFFC9A54A), accent = Color(0xFF9AA0AE),
        ),
        BoardTheme(
            "midnight", "Starry Night", 3500,
            listOf(Color(0xFF3A3A8C), Color(0xFF1C1C5C), Color(0xFF0A0A2E), Color(0xFF1C1C5C), Color(0xFF3A3A8C)),
            Color(0xFFFFD84A), Color(0xFF120A30), Color(0xFF02010A), Color(0xFFB98CFF), Color(0xFF1A1A48),
            art = BoardArt.STARRY, line = Color(0xFF4A4A9A), accent = Color(0xFFFFE9A3),
        ),
        // Season pass only.
        BoardTheme(
            "season", "Champion Arena", -1,
            listOf(Color(0xFFFFF1B8), Color(0xFFFFC83D), Color(0xFF9B4DFF), Color(0xFFFFC83D), Color(0xFFFFF1B8)),
            Color(0xFF3A1270), Color(0xFF2A0F5C), Color(0xFF0A0320), Color(0xFFFFC83D), Color(0xFFFFFDF5),
            art = BoardArt.PALACE, line = Color(0xFF9B6BFF), accent = Color(0xFFFFC83D),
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
