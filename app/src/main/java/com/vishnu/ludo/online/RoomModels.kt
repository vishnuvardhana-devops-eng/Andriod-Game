package com.vishnu.ludo.online

import com.vishnu.ludo.game.Phase
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Ruleset

enum class RoomStatus { LOBBY, PLAYING, FINISHED }

data class Member(
    val uid: String,
    val name: String,
    val avatar: String,
    val joinedAt: Long,
    val online: Boolean = true,
) {
    /** A computer player added by quick match when nobody else turned up. */
    val isBot: Boolean get() = uid.startsWith(BOT_PREFIX)

    companion object {
        const val BOT_PREFIX = "bot_"
    }
}

enum class ActionType { START, ROLL, MOVE }

/** What happened last, so every phone can replay the same animation. */
data class LastAction(
    val type: ActionType,
    val color: PlayerColor? = null,
    val dice: Int = 0,
    val tokenId: Int = -1,
    val from: Int = 0,
    /** True when the server-side timeout played this for an absent player. */
    val auto: Boolean = false,
)

/**
 * The shared game, stored in the room. Every write bumps [seq]; clients replay [last] on change.
 * Tokens are indexed `color.ordinal * 4 + id`.
 */
data class OnlineGame(
    val seats: Map<PlayerColor, String>,
    val tokens: List<Int>,
    val current: PlayerColor,
    val dice: Int = 0,
    val phase: Phase = Phase.ROLL,
    val sixes: Int = 0,
    val winners: List<PlayerColor> = emptyList(),
    val ruleset: Ruleset = Ruleset.CLASSIC,
    val seq: Int = 0,
    val last: LastAction? = null,
    val turnStartedAt: Long = 0,
) {
    val seatOrder: List<PlayerColor> get() = PlayerColor.entries.filter { it in seats }
    fun uidOf(color: PlayerColor): String? = seats[color]
    fun colorOf(uid: String): PlayerColor? = seats.entries.firstOrNull { it.value == uid }?.key
}

data class Room(
    val code: String,
    val host: String,
    val status: RoomStatus,
    val ruleset: Ruleset,
    val maxPlayers: Int,
    val members: Map<String, Member>,
    val game: OnlineGame? = null,
    val createdAt: Long = 0,
    /** Made by quick match: open to any player, started automatically. */
    val isPublic: Boolean = false,
) {
    /** Members in the order they joined (host first). */
    val ordered: List<Member> get() = members.values.sortedWith(compareBy<Member> { it.uid != host }.thenBy { it.joinedAt })
    val isFull: Boolean get() = members.size >= maxPlayers
    val humans: List<Member> get() = members.values.filter { !it.isBot }
    val hasBots: Boolean get() = members.values.any { it.isBot }
}
