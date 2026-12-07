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
    companion object {
        /** A quick-match pointer older than this is a room whose host has gone. */
        const val SLOT_TTL_MS = 25_000L
        /**
         * After this long in quick match, computer players take the empty seats so nobody waits forever:
         * alone, one bot joins for a 1-vs-1 game; with other people already there, bots fill the rest.
         */
        const val BOT_FILL_MS = 30_000L

        /** Names and looks of the computer players (the same characters as in solo play). */
        val BOT_LOOKS = listOf("Aarav" to "bot:aarav", "Diya" to "bot:diya", "Kabir" to "bot:kabir")

        /** How many bots a waiting quick-match room needs: one when alone, otherwise enough to fill it. */
        fun botsNeeded(room: Room): Int = when {
            room.status != RoomStatus.LOBBY || room.isFull -> 0
            // Alone: one bot for a 1-vs-1 (a rematch keeps the bot that is already there).
            room.humans.size <= 1 -> if (room.hasBots) 0 else 1
            else -> room.maxPlayers - room.members.size
        }
    }

    /**
     * The host of a quick-match room that has waited [BOT_FILL_MS]: adds bots (see [botsNeeded]) and starts.
     * One transaction, so a player joining at the same moment either gets in first or finds the room full.
     */
    suspend fun fillWithBotsAndStart(code: String, uid: String): Room? = backend.transact(code) { room ->
        if (room == null || room.host != uid || room.status != RoomStatus.LOBBY) return@transact null
        val need = botsNeeded(room)
        val now = backend.now()
        val free = BOT_LOOKS.filter { (_, look) -> room.members.values.none { it.avatar == look } }
        val bots = (0 until need).map { i ->
            val (name, look) = free.getOrElse(i) { BOT_LOOKS[i % BOT_LOOKS.size] }
            val id = Member.BOT_PREFIX + OnlineReferee.newCode() + i
            id to Member(id, "$name (Bot)", look, joinedAt = now + i + 1)
        }
        OnlineReferee.start(room.copy(members = room.members + bots), now)
    }


    suspend fun create(me: Member, ruleset: Ruleset, maxPlayers: Int, isPublic: Boolean = false): Room {
        repeat(8) {
            val code = OnlineReferee.newCode()
            val now = backend.now()
            val created = backend.transact(code) { existing ->
                if (existing != null) null
                else Room(code, me.uid, RoomStatus.LOBBY, ruleset, maxPlayers.coerceIn(2, 4), mapOf(me.uid to me.copy(joinedAt = now)), createdAt = now, isPublic = isPublic)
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

    /** Quick-match key for a mode, e.g. "CLASSIC_4". */
    fun matchKey(ruleset: Ruleset, players: Int) = "${ruleset.name}_${players.coerceIn(2, 4).let { if (it == 3) 4 else it }}"

    /**
     * Quick match: joins the public room that is filling up for this mode, or opens one and waits as its host.
     * Every step is a transaction, so two players searching at the same moment end up in the same room.
     */
    suspend fun quickMatch(me: Member, ruleset: Ruleset, players: Int): Room {
        val key = matchKey(ruleset, players)
        val size = if (players >= 3) 4 else 2
        repeat(6) {
            val now = backend.now()
            // A fresh pointer: try to join that room.
            val open = backend.transactSlot(key) { it }?.takeIf { now - it.at < SLOT_TTL_MS }
            if (open != null) {
                when (val r = join(open.code, me)) {
                    is JoinResult.Joined -> {
                        // Room now full: clear the pointer so the next player opens a new room.
                        if (r.room.isFull) backend.transactSlot(key) { s -> if (s?.code == open.code) null else s }
                        return r.room
                    }
                    else -> backend.transactSlot(key) { s -> if (s?.code == open.code) null else s }
                }
            } else {
                // Nobody waiting: open a room and point the slot at it, unless someone beat us to it.
                val mine = create(me, ruleset, size, isPublic = true)
                var won = false
                backend.transactSlot(key) { s ->
                    if (s != null && backend.now() - s.at < SLOT_TTL_MS && s.code != mine.code) { won = false; s }
                    else { won = true; MatchSlot(mine.code, backend.now()) }
                }
                if (won) return mine
                // Lost the race: drop our room and join theirs on the next pass.
                leave(mine.code, me.uid)
            }
        }
        error("Could not find a match")
    }

    /** The host of a waiting public room keeps its pointer fresh (and clears it once the room is full). */
    suspend fun heartbeat(room: Room) {
        if (!room.isPublic || room.status != RoomStatus.LOBBY) return
        val key = matchKey(room.ruleset, room.maxPlayers)
        backend.transactSlot(key) { s ->
            when {
                room.isFull -> if (s?.code == room.code) null else s
                s == null || s.code == room.code || backend.now() - s.at >= SLOT_TTL_MS -> MatchSlot(room.code, backend.now())
                else -> s
            }
        }
    }

    /** Takes a public room off the quick-match pointer (when it starts or its host gives up). */
    suspend fun unlist(room: Room) {
        if (!room.isPublic) return
        backend.transactSlot(matchKey(room.ruleset, room.maxPlayers)) { s -> if (s?.code == room.code) null else s }
    }

    /** Leaving the lobby removes you; leaving a running game just marks you offline (the table plays for you). */
    suspend fun leave(code: String, uid: String) {
        val after = backend.transact(code) { room ->
            when {
                room == null || uid !in room.members -> null
                room.status == RoomStatus.LOBBY -> {
                    val rest = (room.members - uid).takeIf { r -> r.values.any { !it.isBot } }.orEmpty()
                    // The last person out closes the room (the database rules require at least one member record).
                    if (rest.isEmpty()) room.copy(status = RoomStatus.FINISHED, members = room.members + (uid to room.members.getValue(uid).copy(online = false)))
                    else room.copy(members = rest, host = if (room.host == uid) rest.values.filter { !it.isBot }.minBy { it.joinedAt }.uid else room.host)
                }
                else -> room.copy(members = room.members + (uid to room.members.getValue(uid).copy(online = false)))
            }
        }
        // The last player to leave deletes the room, so old rooms do not fill up the database.
        if (after != null && after.members.values.none { it.online && !it.isBot }) {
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
                val here = room.members.filterValues { it.online }.takeIf { h -> h.values.any { !it.isBot } }.orEmpty().ifEmpty { room.members.filterKeys { it == uid } }
                room.copy(
                    status = RoomStatus.LOBBY,
                    game = null,
                    members = here,
                    host = if (room.host in here) room.host else uid,
                )
            }
        }
    }

    /** Plays one step of a bot's turn, only if the game is still at [seq] (so two phones never both play it). */
    suspend fun botStep(code: String, seq: Int): Room? =
        backend.transact(code) { it?.takeIf { r -> r.game?.seq == seq }?.let { r -> OnlineReferee.botStep(r, backend.now()) } }

    suspend fun autoPlayIfStale(code: String): Room? =
        backend.transact(code) { it?.let { r -> OnlineReferee.autoPlay(r, backend.now()) } }
}
