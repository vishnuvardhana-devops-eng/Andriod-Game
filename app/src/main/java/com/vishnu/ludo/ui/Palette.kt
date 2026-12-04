package com.vishnu.ludo.ui

import androidx.compose.ui.graphics.Color
import com.vishnu.ludo.game.PlayerColor

/** Base, light and dark tones for each seat, used for gradients and shading. */
data class Tone(val base: Color, val light: Color, val dark: Color)

object Palette {
    val red = Tone(Color(0xFFE8292F), Color(0xFFFF7A7D), Color(0xFF9E1217))
    val green = Tone(Color(0xFF1EA84B), Color(0xFF6BE08F), Color(0xFF0D6B2C))
    val yellow = Tone(Color(0xFFFFC414), Color(0xFFFFE680), Color(0xFFC08400))
    val blue = Tone(Color(0xFF1C7FE3), Color(0xFF74BAFF), Color(0xFF0C4E9A))

    val bgTop = Color(0xFF2B1E7A)
    val bgBottom = Color(0xFF0E0A33)
    val gold = Color(0xFFFFC83D)
    val goldDark = Color(0xFFD4890A)
    val boardLine = Color(0xFFB9B4C9)
    val boardFrame = Color(0xFF241A5C)
    val ink = Color(0xFF1E1846)

    fun of(c: PlayerColor): Tone = when (c) {
        PlayerColor.RED -> red
        PlayerColor.GREEN -> green
        PlayerColor.YELLOW -> yellow
        PlayerColor.BLUE -> blue
    }
}
