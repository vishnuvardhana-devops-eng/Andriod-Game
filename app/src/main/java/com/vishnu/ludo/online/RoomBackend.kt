package com.vishnu.ludo.online

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Quick match: the public room currently filling up for one mode, and when its host last confirmed it. */
data class MatchSlot(val code: String, val at: Long)

/** Where rooms live. The app uses Firebase; tests use [InMemoryRoomBackend]. */
interface RoomBackend {
    /** Server-aligned clock in milliseconds. */
    fun now(): Long

    /** Live updates for one room; emits null if it disappears. */
    fun observe(code: String): Flow<Room?>

    /**
     * Atomically reads the room at [code], applies [change] and writes the result.
     * [change] gets null if the room does not exist and returns null to abort.
     * Returns the committed room, or null if aborted.
     */
    suspend fun transact(code: String, change: (Room?) -> Room?): Room?

    /** Marks [uid] online now and offline automatically if the connection drops. */
    suspend fun trackPresence(code: String, uid: String) {}

    /** Deletes a room that nobody needs any more. */
    suspend fun remove(code: String) {}

    /**
     * Atomically reads and changes the quick-match pointer for [key] (which room is filling up for that mode).
     * [change] returns the new value (null clears it). Returns the value after the change.
     */
    suspend fun transactSlot(key: String, change: (MatchSlot?) -> MatchSlot?): MatchSlot? = null

    /** Live reactions in a room: uid to (reaction key, time sent). */
    fun observeReactions(code: String): Flow<Map<String, Pair<String, Long>>> = kotlinx.coroutines.flow.emptyFlow()

    /** Shows a reaction (emoji or quick-chat phrase) from [uid] to everyone in the room. */
    suspend fun sendReaction(code: String, uid: String, key: String) {}
}

/** Thread-safe in-memory backend used by unit tests (and handy for local demos). */
class InMemoryRoomBackend(private val clock: () -> Long = { System.currentTimeMillis() }) : RoomBackend {
    private val rooms = MutableStateFlow<Map<String, Room>>(emptyMap())
    override fun now() = clock()
    override fun observe(code: String): Flow<Room?> = rooms.map { it[code] }
    override suspend fun remove(code: String) { rooms.value = rooms.value - code }

    private val slots = mutableMapOf<String, MatchSlot>()
    override suspend fun transactSlot(key: String, change: (MatchSlot?) -> MatchSlot?): MatchSlot? = synchronized(this) {
        val next = change(slots[key])
        if (next == null) slots.remove(key) else slots[key] = next
        next
    }

    private val reactions = MutableStateFlow<Map<String, Map<String, Pair<String, Long>>>>(emptyMap())
    override fun observeReactions(code: String): Flow<Map<String, Pair<String, Long>>> = reactions.map { it[code].orEmpty() }
    override suspend fun sendReaction(code: String, uid: String, key: String) {
        val room = reactions.value[code].orEmpty() + (uid to (key to clock()))
        reactions.value = reactions.value + (code to room)
    }
    override suspend fun transact(code: String, change: (Room?) -> Room?): Room? = synchronized(this) {
        val next = change(rooms.value[code]) ?: return null
        rooms.value = rooms.value + (code to next)
        next
    }
}
