package com.vishnu.ludo.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** A purchasable dice look. Colours drive the 3D dice shader. */
data class DiceSkin(
    val id: String,
    val name: String,
    val price: Int,
    val faceLight: Color,
    val faceDark: Color,
    val pip: Color,
    val pipOne: Color,
    val edge: Color,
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

object Cosmetics {
    val dice: List<DiceSkin> = listOf(
        DiceSkin("classic", "Classic", 0, Color(0xFFFFFFFF), Color(0xFFDCD5F0), Color(0xFF1E1846), Color(0xFFE8292F), Color(0xFF9C92C4)),
        DiceSkin("gold", "Royal Gold", 800, Color(0xFFFFF1A8), Color(0xFFE0A82E), Color(0xFF5A3A00), Color(0xFF8A1010), Color(0xFF9A6A00)),
        DiceSkin("ruby", "Ruby", 1200, Color(0xFFFF8A96), Color(0xFFB3122A), Color(0xFFFFFFFF), Color(0xFFFFE27A), Color(0xFF6E0614)),
        DiceSkin("ocean", "Ocean", 1200, Color(0xFF8FE0FF), Color(0xFF1769C4), Color(0xFFFFFFFF), Color(0xFFFFE27A), Color(0xFF0B3C78)),
        DiceSkin("neon", "Neon Night", 2000, Color(0xFF3A3A55), Color(0xFF111122), Color(0xFF39FF88), Color(0xFFFF3DCB), Color(0xFF39FF88)),
        DiceSkin("galaxy", "Galaxy", 3000, Color(0xFFA78BFF), Color(0xFF2A0F6B), Color(0xFFFFE27A), Color(0xFF7CF7FF), Color(0xFF150640)),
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
            "diamond", "Diamond", 2500,
            listOf(Color(0xFFFFFFFF), Color(0xFFCFE3FF), Color(0xFF7E9CC9), Color(0xFFCFE3FF), Color(0xFFFFFFFF)),
            Color(0xFF3B557F), Color(0xFF26385C), Color(0xFF0A1020), Color(0xFF9CC8FF), Color.White,
        ),
    )

    fun diceById(id: String) = dice.firstOrNull { it.id == id } ?: dice.first()
    fun boardById(id: String) = boards.firstOrNull { it.id == id } ?: boards.first()
}

val LocalDiceSkin = staticCompositionLocalOf { Cosmetics.dice.first() }
val LocalBoardTheme = staticCompositionLocalOf { Cosmetics.boards.first() }
