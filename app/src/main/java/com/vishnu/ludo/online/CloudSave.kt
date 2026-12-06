package com.vishnu.ludo.online

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.vishnu.ludo.ui.EconomyStore
import com.vishnu.ludo.ui.ProfileStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * Keeps the player's progress (name, avatar, statistics, coins, owned dice and boards, daily-reward streak)
 * with their sign-in account, so it comes back after signing out, reinstalling or switching phones.
 *
 * Saves live in the Realtime Database at `users/<uid>/save` (only that user can read or write them, see
 * database.rules.json). A copy per account is also kept on the phone, so progress survives even while offline.
 * When the phone and the cloud disagree, the most recently changed copy wins.
 */
class CloudSave(
    context: Context,
    private val profile: ProfileStore,
    private val economy: EconomyStore,
    private val remote: Remote? = FirebaseRemote.create(),
) {
    /** Where saves live online. [read] fails (instead of returning null) when the cloud couldn't be reached. */
    interface Remote {
        suspend fun read(uid: String): Result<Map<*, *>?>
        suspend fun write(uid: String, save: Map<String, Any>): Boolean
        suspend fun delete(uid: String): Boolean
    }

    /** The Realtime Database at `users/<uid>/save`. */
    class FirebaseRemote(private val db: FirebaseDatabase) : Remote {
        private fun ref(uid: String) = db.getReference("users").child(uid).child("save")
        override suspend fun read(uid: String): Result<Map<*, *>?> =
            withTimeoutOrNull(10_000) { runCatching { ref(uid).get().await().value as? Map<*, *> } }
                ?: Result.failure(IllegalStateException("timed out"))
        override suspend fun write(uid: String, save: Map<String, Any>): Boolean = withTimeoutOrNull(15_000) {
            runCatching { ref(uid).setValue(save + ("savedAt" to ServerValue.TIMESTAMP)).await() }.isSuccess
        } ?: false
        override suspend fun delete(uid: String): Boolean =
            runCatching { db.getReference("users").child(uid).removeValue().await() }.isSuccess

        companion object {
            fun create(): Remote? = runCatching { FirebaseRemote(FirebaseDatabase.getInstance()) }.getOrNull()
        }
    }

    enum class Status { OFF, SYNCING, SYNCED, OFFLINE }

    private val prefs = context.getSharedPreferences("cloudsave", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var uid: String? = null
    private var pushJob: Job? = null

    var status by mutableStateOf(Status.OFF)
        private set

    /** True while a sign-in is bringing back saved progress. */
    var restoring by mutableStateOf(false)
        private set

    init {
        profile.onChanged = ::changed
        economy.onChanged = ::changed
    }

    /** When the local data last changed (0 = untouched new-player defaults). */
    private var localUpdatedAt: Long
        get() = prefs.getLong("localUpdatedAt", 0L)
        set(v) = prefs.edit().putLong("localUpdatedAt", v).apply()

    /** The account the data currently on the phone belongs to (null = nobody yet, e.g. data from before cloud saves). */
    private var owner: String?
        get() = prefs.getString("owner", null)
        set(v) = prefs.edit().putString("owner", v).apply()

    private fun current(): Map<String, Any> = mapOf(
        "profile" to profile.snapshot(),
        "economy" to economy.snapshot(),
        "updatedAt" to localUpdatedAt,
    )

    private fun apply(save: Map<*, *>) {
        (save["profile"] as? Map<*, *>)?.let(profile::restore)
        (save["economy"] as? Map<*, *>)?.let(economy::restore)
        localUpdatedAt = (save["updatedAt"] as? Number)?.toLong() ?: 0L
    }

    private fun updatedAt(save: Map<*, *>?): Long = (save?.get("updatedAt") as? Number)?.toLong() ?: -1L

    /** Signed in as [newUid]: bring back that account's progress (or adopt what is on the phone for a new one). */
    suspend fun attach(newUid: String) {
        if (uid == newUid) return
        uid = newUid
        status = Status.SYNCING
        restoring = true
        try { restore(newUid) } finally { restoring = false }
    }

    /**
     * True while this account's cloud save couldn't be read and the phone has no copy of it either (a new phone or
     * a reinstall while offline). Until the cloud answers, nothing is uploaded, so a fresh player can never overwrite
     * the account's real progress.
     */
    private var unverified = false
    private var retryJob: Job? = null

    private suspend fun restore(newUid: String) {
        val read = remote?.read(newUid)
        val reachable = read?.isSuccess == true
        val cloud: Map<*, *>? = read?.getOrNull()
        val cachedAny = readCache(newUid)
        // A copy made while the account's real save had not been read yet never beats the cloud save.
        val cachedUnverified = cachedAny?.get("unverified") == true
        val cached = if (cachedUnverified && cloud != null) null else cachedAny
        // Data on the phone that no account owns yet (made before cloud saves existed, or as a new player) is
        // adopted by the first account that signs in.
        val local = if (owner == null || owner == newUid) current() else null
        val best = listOfNotNull(cloud, cached, local).maxByOrNull(::updatedAt)
        if (best != null && best !== local) apply(best)
        owner = newUid
        // We don't know what the account has yet: keep playing locally, check again shortly.
        unverified = remote != null && !reachable && (cached == null || cachedUnverified)
        writeCache(newUid)
        when {
            remote == null -> status = Status.OFFLINE
            unverified -> {
                status = Status.OFFLINE
                retryVerify(newUid)
            }
            !reachable -> { status = Status.OFFLINE; retryLater(newUid) }
            cloud == null || updatedAt(cloud) < localUpdatedAt -> push(now = true)
            else -> status = Status.SYNCED
        }
    }

    /** Keeps trying to read the account's save; when it arrives it replaces what was played meanwhile. */
    private fun retryVerify(u: String) {
        retryJob?.cancel()
        retryJob = scope.launch {
            var wait = 5_000L
            while (uid == u && unverified) {
                delay(wait)
                wait = (wait * 2).coerceAtMost(60_000L)
                val read = remote?.read(u) ?: return@launch
                if (uid != u) return@launch
                if (read.isFailure) continue
                unverified = false
                val cloud = read.getOrNull()
                if (cloud != null) {
                    apply(cloud)
                    writeCache(u)
                    status = Status.SYNCED
                } else {
                    push(now = true)
                }
            }
        }
    }

    /** The cloud was unreachable but this phone had the account's copy: upload it once the network is back. */
    private fun retryLater(u: String) {
        retryJob?.cancel()
        retryJob = scope.launch {
            var wait = 10_000L
            while (uid == u && status != Status.SYNCED) {
                delay(wait)
                wait = (wait * 2).coerceAtMost(120_000L)
                if (uid != u) return@launch
                val read = remote?.read(u) ?: return@launch
                val cloud = read.getOrNull()
                if (read.isFailure) continue
                if (cloud != null && updatedAt(cloud) > localUpdatedAt) {
                    apply(cloud); writeCache(u); status = Status.SYNCED
                } else {
                    status = Status.SYNCING
                    status = if (upload(u)) Status.SYNCED else Status.OFFLINE
                }
            }
        }
    }

    /**
     * Signing out: keep this account's copy, upload it (waiting a few seconds so it is sent while still signed in,
     * which the database rules require), then reset the phone to a fresh player for whoever signs in next.
     */
    suspend fun detach() {
        val u = uid ?: return
        pushJob?.cancel()
        retryJob?.cancel()
        writeCache(u)
        if (!unverified) withTimeoutOrNull(6_000) { upload(u) }
        uid = null
        owner = null
        unverified = false
        profile.clearAll()
        economy.clearAll()
        localUpdatedAt = 0L
        status = Status.OFF
    }

    /** Account deleted: remove the saved progress everywhere. */
    suspend fun deleteEverything(u: String): Boolean {
        pushJob?.cancel()
        retryJob?.cancel()
        prefs.edit().remove("cache_$u").apply()
        val ok = remote?.delete(u) ?: true
        uid = null
        owner = null
        unverified = false
        localUpdatedAt = 0L
        status = Status.OFF
        return ok
    }

    /** Account deletion was cancelled after the cloud copy had been removed: put it back. */
    fun restoreAfterFailedDelete(u: String) {
        uid = u
        owner = u
        localUpdatedAt = System.currentTimeMillis()
        writeCache(u)
        push(now = true)
    }

    private fun changed() {
        localUpdatedAt = System.currentTimeMillis()
        val u = uid ?: return
        writeCache(u)
        if (!unverified) push(now = false)
    }

    private fun push(now: Boolean) {
        val u = uid ?: return
        if (unverified) return
        pushJob?.cancel()
        pushJob = scope.launch {
            if (!now) delay(1500)
            status = Status.SYNCING
            status = if (upload(u)) Status.SYNCED else Status.OFFLINE
        }
    }

    private suspend fun upload(u: String): Boolean = remote?.write(u, current()) ?: false

    private fun writeCache(u: String) {
        val save = if (unverified) current() + ("unverified" to true) else current()
        prefs.edit().putString("cache_$u", toJson(save).toString()).apply()
    }

    private fun readCache(u: String): Map<*, *>? =
        prefs.getString("cache_$u", null)?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() }

    private fun toJson(v: Any?): Any = when (v) {
        is Map<*, *> -> JSONObject().also { o -> v.forEach { (k, x) -> o.put(k.toString(), toJson(x)) } }
        is Collection<*> -> JSONArray().also { a -> v.forEach { a.put(toJson(it)) } }
        null -> JSONObject.NULL
        else -> v
    }

    private fun fromJson(o: JSONObject): Map<String, Any?> = o.keys().asSequence().associateWith { k -> unwrap(o.get(k)) }

    private fun unwrap(v: Any?): Any? = when (v) {
        is JSONObject -> fromJson(v)
        is JSONArray -> (0 until v.length()).map { unwrap(v.get(it)) }
        JSONObject.NULL -> null
        else -> v
    }
}
