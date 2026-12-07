package com.vishnu.ludo.online

import com.vishnu.ludo.game.Ruleset

sealed interface JoinResult {
    data class Joined(val room: Room) : JoinResult
    data object NotFound : JoinResult
    data object Full : JoinResult
    data object AlreadyStarted : JoinResult
}

/** Room lifecycle on top of any [RoomBackend]. */
class RoomService(val backend: RoomBackend) {

    suspend fun create(me: Member, ruleset: Ruleset, maxPlayers: Int): Room {
        repeat(8) {
            val code = OnlineReferee.newCode()
            val now = backend.now()
            val created = backend.transact(code) { existing ->
                if (existing != null) null
                else Room(code, me.uid, RoomStatus.LOBBY, ruleset, maxPlayers.coerceIn(2, 4), mapOf(me.uid to me.copy(joinedAt = now)), createdAt = now)
            }
            if (created != null) return created
        }
        error("Could not allocate a room code")
    }

    suspend fun join(code: String, me: Member): JoinResult {
        var result: JoinResult = JoinResult.NotFound
        backend.transact(code) { room ->
            when {
                room == null -> { result = JoinResult.NotFound; null }
                me.uid in room.members -> {
                    val back = room.copy(members = room.members + (me.uid to room.members.getValue(me.uid).copy(online = true, name = me.name, avatar = me.avatar)))
                    result = JoinResult.Joined(back); back
                }
                room.status != RoomStatus.LOBBY -> { result = JoinResult.AlreadyStarted; null }
                room.isFull -> { result = JoinResult.Full; null }
                else -> {
                    val joined = room.copy(members = room.members + (me.uid to me.copy(joinedAt = backend.now())))
                    result = JoinResult.Joined(joined); joined
                }
            }
        }
        return result
    }

    /** Leaving the lobby removes you; leaving a running game just marks you offline (the table plays for you). */
    suspend fun leave(code: String, uid: String) {
        val after = backend.transact(code) { room ->
            when {
                room == null || uid !in room.members -> null
                room.status == RoomStatus.LOBBY -> {
                    val rest = room.members - uid
                    // The last person out closes the room (the database rules require at least one member record).
                    if (rest.isEmpty()) room.copy(status = RoomStatus.FINISHED, members = room.members + (uid to room.members.getValue(uid).copy(online = false)))
                    else room.copy(members = rest, host = if (room.host == uid) rest.values.minBy { it.joinedAt }.uid else room.host)
                }
                else -> room.copy(members = room.members + (uid to room.members.getValue(uid).copy(online = false)))
            }
        }
        // The last player to leave deletes the room, so old rooms do not fill up the database.
        if (after != null && after.members.values.none { it.online }) {
            backend.remove(code)
        }
    }

    suspend fun start(code: String, uid: String): Room? = backend.transact(code) { room ->
        if (room == null || room.host != uid) null else OnlineReferee.start(room, backend.now())
    }

    suspend fun roll(code: String, uid: String, dice: Int): Room? =
        backend.transact(code) { it?.let { r -> OnlineReferee.roll(r, uid, dice, backend.now()) } }

    suspend fun move(code: String, uid: String, tokenId: Int): Room? =
        backend.transact(code) { it?.let { r -> OnlineReferee.move(r, uid, tokenId, backend.now()) } }

    /**
     * After a finished game: back to the lobby with the players who are still here, so the same friends can
     * play again. The first player to ask does it; asking again later changes nothing.
     */
    suspend fun rematch(code: String, uid: String): Room? = backend.transact(code) { room ->
        when {
            room == null || uid !in room.members -> null
            room.status == RoomStatus.LOBBY -> room
            room.status != RoomStatus.FINISHED -> null
            else -> {
                val here = room.members.filterValues { it.online }.ifEmpty { room.members.filterKeys { it == uid } }
                room.copy(
                    status = RoomStatus.LOBBY,
                    game = null,
                    members = here,
                    host = if (room.host in here) room.host else uid,
                )
            }
        }
    }

    suspend fun autoPlayIfStale(code: String): Room? =
        backend.transact(code) { it?.let { r -> OnlineReferee.autoPlay(r, backend.now()) } }
}
