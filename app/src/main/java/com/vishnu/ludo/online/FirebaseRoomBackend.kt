package com.vishnu.ludo.online

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Rooms in the Firebase Realtime Database under `rooms/{code}`. Every change is a transaction, so two
 * phones acting at once can never corrupt a game; the loser simply re-runs on the fresh data.
 */
class FirebaseRoomBackend(private val db: FirebaseDatabase = FirebaseDatabase.getInstance()) : RoomBackend {

    private val rooms = db.getReference("rooms")

    @Volatile private var serverOffset = 0L

    init {
        db.getReference(".info/serverTimeOffset").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) { serverOffset = (s.value as? Number)?.toLong() ?: 0L }
            override fun onCancelled(e: DatabaseError) = Unit
        })
    }

    override fun now(): Long = System.currentTimeMillis() + serverOffset

    override fun observe(code: String): Flow<Room?> = callbackFlow {
        val ref = rooms.child(code)
        ref.keepSynced(true)
        val listener = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) { trySend(RoomCodec.decode(s.value)) }
            override fun onCancelled(e: DatabaseError) { close(e.toException()) }
        }
        ref.addValueEventListener(listener)
        awaitClose {
            ref.removeEventListener(listener)
            ref.keepSynced(false)
        }
    }

    override suspend fun transact(code: String, change: (Room?) -> Room?): Room? {
        val ref = rooms.child(code)
        // A transaction's first pass runs on the local cache. If that is empty we would abort (e.g. "room not
        // found") without ever asking the server, so hold a live listener on the room until the server's
        // value has arrived and for the duration of the transaction.
        val synced = CompletableDeferred<Unit>()
        val listener = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) { synced.complete(Unit) }
            override fun onCancelled(e: DatabaseError) { synced.complete(Unit) }
        }
        ref.addValueEventListener(listener)
        try {
            withTimeoutOrNull(8000) { synced.await() }
            return runTransaction(ref, change)
        } finally {
            ref.removeEventListener(listener)
        }
    }

    private suspend fun runTransaction(ref: com.google.firebase.database.DatabaseReference, change: (Room?) -> Room?): Room? {
        return suspendCancellableCoroutine { cont ->
            ref.runTransaction(object : Transaction.Handler {
                override fun doTransaction(current: MutableData): Transaction.Result {
                    val next = change(RoomCodec.decode(current.value)) ?: return Transaction.abort()
                    current.value = RoomCodec.encode(next)
                    return Transaction.success(current)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    when {
                        error != null -> cont.resumeWithException(error.toException())
                        committed -> cont.resume(RoomCodec.decode(snapshot?.value))
                        else -> cont.resume(null)
                    }
                }
            })
        }
    }

    override suspend fun trackPresence(code: String, uid: String) {
        val online = rooms.child(code).child("members").child(uid).child("online")
        online.onDisconnect().setValue(false).await()
        online.setValue(true).await()
    }

    override suspend fun remove(code: String) {
        // Reactions first: the rules only let room members delete them, and membership goes with the room.
        runCatching { reactionsRef.child(code).removeValue().await() }
        runCatching { rooms.child(code).removeValue().await() }
    }

    override suspend fun transactSlot(key: String, change: (MatchSlot?) -> MatchSlot?): MatchSlot? {
        val ref = db.getReference("matchmaking").child(key)
        // Like rooms: make sure the server's value is here before the transaction's first pass.
        runCatching { withTimeoutOrNull(5000) { ref.get().await() } }
        return suspendCancellableCoroutine { cont ->
            ref.runTransaction(object : Transaction.Handler {
                override fun doTransaction(current: MutableData): Transaction.Result {
                    @Suppress("UNCHECKED_CAST")
                    val m = current.value as? Map<String, Any?>
                    val slot = m?.let { v -> (v["code"] as? String)?.let { c -> MatchSlot(c, (v["at"] as? Number)?.toLong() ?: 0L) } }
                    val next = change(slot)
                    current.value = next?.let { mapOf("code" to it.code, "at" to it.at) }
                    return Transaction.success(current)
                }
                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    if (error != null) { cont.resumeWithException(error.toException()); return }
                    @Suppress("UNCHECKED_CAST")
                    val v = snapshot?.value as? Map<String, Any?>
                    cont.resume(v?.let { (it["code"] as? String)?.let { c -> MatchSlot(c, (it["at"] as? Number)?.toLong() ?: 0L) } })
                }
            })
        }
    }

    /** `reactions/{code}/{uid} = {k, at}`: one live reaction per player, kept apart from the game transactions. */
    private val reactionsRef = db.getReference("reactions")

    override fun observeReactions(code: String): Flow<Map<String, Pair<String, Long>>> = callbackFlow {
        val ref = reactionsRef.child(code)
        val listener = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val out = mutableMapOf<String, Pair<String, Long>>()
                for (child in s.children) {
                    val k = child.child("k").value as? String ?: continue
                    val at = (child.child("at").value as? Number)?.toLong() ?: continue
                    out[child.key ?: continue] = k to at
                }
                trySend(out)
            }
            override fun onCancelled(e: DatabaseError) { close() }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override suspend fun sendReaction(code: String, uid: String, key: String) {
        reactionsRef.child(code).child(uid).setValue(mapOf("k" to key, "at" to com.google.firebase.database.ServerValue.TIMESTAMP)).await()
    }

    suspend fun stopPresence(code: String, uid: String) {
        runCatching { rooms.child(code).child("members").child(uid).child("online").onDisconnect().cancel().await() }
    }
}
