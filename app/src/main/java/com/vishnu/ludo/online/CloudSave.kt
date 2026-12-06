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
    private val db: FirebaseDatabase? = runCatching { FirebaseDatabase.getInstance() }.getOrNull(),
) {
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

    private suspend fun restore(newUid: String) {
        val ref = db?.getReference("users")?.child(newUid)?.child("save")
        val cloud: Map<*, *>? = ref?.let {
            withTimeoutOrNull(10_000) { runCatching { it.get().await().value as? Map<*, *> }.getOrNull() }
        }
        val reachable = ref != null && cloudReachable
        val cached = readCache(newUid)
        // Data on the phone that no account owns yet (made before cloud saves existed, or as a new player) is
        // adopted by the first account that signs in.
        val local = if (owner == null || owner == newUid) current() else null
        val best = listOfNotNull(cloud, cached, local).maxByOrNull(::updatedAt)
        if (best != null && best !== local) apply(best)
        owner = newUid
        writeCache(newUid)
        if (cloud == null || updatedAt(cloud) < localUpdatedAt) push(now = true) else status = if (reachable) Status.SYNCED else Status.OFFLINE
    }

    /** Signing out: keep this account's copy, then reset the phone to a fresh player for whoever signs in next. */
    fun detach() {
        val u = uid ?: return
        writeCache(u)
        pushNow(u)
        uid = null
        owner = null
        profile.clearAll()
        economy.clearAll()
        localUpdatedAt = 0L
        status = Status.OFF
    }

    /** Account deleted: remove the saved progress everywhere. */
    suspend fun deleteEverything(u: String): Boolean {
        pushJob?.cancel()
        prefs.edit().remove("cache_$u").apply()
        val ok = db?.let { runCatching { it.getReference("users").child(u).removeValue().await() }.isSuccess } ?: true
        uid = null
        owner = null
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
        push(now = false)
    }

    private fun push(now: Boolean) {
        val u = uid ?: return
        pushJob?.cancel()
        pushJob = scope.launch {
            if (!now) delay(1500)
            status = Status.SYNCING
            status = if (upload(u)) Status.SYNCED else Status.OFFLINE
        }
    }

    /** Fire-and-forget upload used on sign-out (the database queues it while offline). */
    private fun pushNow(u: String) {
        pushJob?.cancel()
        db?.getReference("users")?.child(u)?.child("save")?.setValue(current() + ("savedAt" to ServerValue.TIMESTAMP))
    }

    private var cloudReachable = true

    private suspend fun upload(u: String): Boolean {
        val ref = db?.getReference("users")?.child(u)?.child("save") ?: return false
        val ok = withTimeoutOrNull(15_000) {
            runCatching { ref.setValue(current() + ("savedAt" to ServerValue.TIMESTAMP)).await() }.isSuccess
        } ?: false
        cloudReachable = ok
        return ok
    }

    private fun writeCache(u: String) {
        prefs.edit().putString("cache_$u", toJson(current()).toString()).apply()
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
