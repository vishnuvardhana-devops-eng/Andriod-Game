package com.vishnu.ludo.online

import com.vishnu.ludo.game.Phase
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Ruleset

/**
 * Converts rooms to and from the plain maps the Realtime Database stores. Decoding is defensive:
 * numbers arrive as Long, and missing fields fall back to safe defaults.
 */
object RoomCodec {

    fun encode(room: Room): Map<String, Any?> = mapOf(
        "code" to room.code,
        "host" to room.host,
        "status" to room.status.name,
        "ruleset" to room.ruleset.name,
        "maxPlayers" to room.maxPlayers,
        "createdAt" to room.createdAt,
        "members" to room.members.mapValues { (_, m) -> encodeMember(m) },
        "game" to room.game?.let { encodeGame(it) },
        "public" to room.isPublic,
    )

    fun encodeMember(m: Member): Map<String, Any?> = mapOf(
        "uid" to m.uid, "name" to m.name, "avatar" to m.avatar, "joinedAt" to m.joinedAt, "online" to m.online,
    )

    fun encodeGame(g: OnlineGame): Map<String, Any?> = mapOf(
        "seats" to g.seats.mapKeys { it.key.name },
        "tokens" to g.tokens.joinToString(","),
        "current" to g.current.name,
        "dice" to g.dice,
        "phase" to g.phase.name,
        "sixes" to g.sixes,
        "winners" to g.winners.joinToString(",") { it.name },
        "ruleset" to g.ruleset.name,
        "seq" to g.seq,
        "turnStartedAt" to g.turnStartedAt,
        "last" to g.last?.let {
            mapOf(
                "type" to it.type.name, "color" to it.color?.name, "dice" to it.dice,
                "tokenId" to it.tokenId, "from" to it.from, "auto" to it.auto,
            )
        },
    )

    @Suppress("UNCHECKED_CAST")
    fun decode(raw: Any?): Room? {
        val m = raw as? Map<String, Any?> ?: return null
        val code = m["code"] as? String ?: return null
        val host = m["host"] as? String ?: return null
        val members = (m["members"] as? Map<String, Any?>).orEmpty().mapNotNull { (uid, v) ->
            decodeMember(uid, v)?.let { uid to it }
        }.toMap()
        return Room(
            code = code,
            host = host,
            status = enumOr(m["status"], RoomStatus.LOBBY),
            ruleset = enumOr(m["ruleset"], Ruleset.CLASSIC),
            maxPlayers = int(m["maxPlayers"], 4).coerceIn(2, 4),
            members = members,
            game = decodeGame(m["game"]),
            createdAt = long(m["createdAt"]),
            isPublic = m["public"] == true,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun decodeMember(uid: String, raw: Any?): Member? {
        val m = raw as? Map<String, Any?> ?: return null
        return Member(
            uid = uid,
            name = (m["name"] as? String)?.take(16) ?: "Player",
            avatar = (m["avatar"] as? String)?.take(40) ?: "😎",
            joinedAt = long(m["joinedAt"]),
            online = m["online"] as? Boolean ?: true,
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeGame(raw: Any?): OnlineGame? {
        val m = raw as? Map<String, Any?> ?: return null
        val seats = (m["seats"] as? Map<String, Any?>).orEmpty().mapNotNull { (k, v) ->
            val c = runCatching { PlayerColor.valueOf(k) }.getOrNull()
            val uid = v as? String
            if (c != null && uid != null) c to uid else null
        }.toMap()
        if (seats.size < 2) return null
        val tokens = (m["tokens"] as? String)?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: return null
        if (tokens.size != 16) return null
        val lastRaw = m["last"] as? Map<String, Any?>
        return OnlineGame(
            seats = seats,
            tokens = tokens,
            current = enumOr(m["current"], seats.keys.first()),
            dice = int(m["dice"], 0),
            phase = enumOr(m["phase"], Phase.ROLL),
            sixes = int(m["sixes"], 0),
            winners = (m["winners"] as? String).orEmpty().split(",").filter { it.isNotBlank() }.mapNotNull { runCatching { PlayerColor.valueOf(it) }.getOrNull() },
            ruleset = enumOr(m["ruleset"], Ruleset.CLASSIC),
            seq = int(m["seq"], 0),
            turnStartedAt = long(m["turnStartedAt"]),
            last = lastRaw?.let {
                LastAction(
                    type = enumOr(it["type"], ActionType.START),
                    color = (it["color"] as? String)?.let { c -> runCatching { PlayerColor.valueOf(c) }.getOrNull() },
                    dice = int(it["dice"], 0),
                    tokenId = int(it["tokenId"], -1),
                    from = int(it["from"], 0),
                    auto = it["auto"] as? Boolean ?: false,
                )
            },
        )
    }

    private fun long(v: Any?): Long = (v as? Number)?.toLong() ?: 0L
    private fun int(v: Any?, d: Int): Int = (v as? Number)?.toInt() ?: d
    private inline fun <reified E : Enum<E>> enumOr(v: Any?, d: E): E =
        (v as? String)?.let { s -> enumValues<E>().firstOrNull { it.name == s } } ?: d
}
