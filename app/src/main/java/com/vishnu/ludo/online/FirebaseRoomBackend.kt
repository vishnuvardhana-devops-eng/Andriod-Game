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
        runCatching { rooms.child(code).removeValue().await() }
    }

    suspend fun stopPresence(code: String, uid: String) {
        runCatching { rooms.child(code).child("members").child(uid).child("online").onDisconnect().cancel().await() }
    }
}
