package com.vishnu.ludo.ui

import com.vishnu.ludo.game.GameState
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Token

/** Everything the game screen needs. Implemented by the local game and by online rooms. */
interface GameController {
    val state: GameState?
    val headline: String
    val rolling: Boolean
    val diceFace: Int
    val movingToken: Token?
    val effects: List<BoardEffect>
    val banner: Banner?
    val turnSerial: Int
    val viewTurns: Int
    val lastResult: MatchResult?
    val turnSeconds: Int
    val playAgainLabel: String

    /** Tokens the person holding this phone may move right now. */
    fun movableNow(): List<Token>

    /** Whether the person holding this phone may roll for [color] right now. */
    fun canRoll(color: PlayerColor): Boolean

    fun onDiceTapped(color: PlayerColor)
    fun onTokenTapped(token: Token)
    fun autoPlay(serial: Int)
    fun isYou(p: Player): Boolean
    fun restart()
    fun quit()

    /** The latest reaction of each player (emoji or quick-chat phrase). */
    val reactions: Map<com.vishnu.ludo.game.PlayerColor, Reaction> get() = emptyMap()

    /** Whether the person holding this phone can send reactions here. */
    val canReact: Boolean get() = false

    /** Sends a reaction ([Reactions] key) as the person holding this phone. */
    fun react(key: String) {}
}
