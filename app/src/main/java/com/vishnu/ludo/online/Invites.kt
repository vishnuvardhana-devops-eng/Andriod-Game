package com.vishnu.ludo.online

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Invites: a Play Store link carrying who invited and (optionally) a room code. A friend who installs from it
 * lands straight in that room, and both players get coins: the new player at once, the inviter the next time
 * they open the app (through `referrals/{inviter}/{newPlayer}` in the database).
 */
class Invites(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("invites", Context.MODE_PRIVATE)

    /** Room code from the invite this phone was installed from, until it's used. */
    var pendingRoom: String? = prefs.getString("room", null)
        private set

    fun consumeRoom(): String? = pendingRoom.also { pendingRoom = null; prefs.edit().remove("room").apply() }

    /** Reads the Play install referrer once per install (it is only there for installs from a link). */
    suspend fun readInstallReferrer() {
        if (prefs.getBoolean("checked", false)) return
        val raw = withTimeoutOrNull(5_000) { referrerString() }
        prefs.edit().putBoolean("checked", raw != null).apply()
        val params = parse(raw ?: return)
        if (params["utm_source"] != "invite") return
        prefs.edit()
            .putString("ref", params["ref"]?.takeIf { it.length in 6..128 })
            .putString("room", params["room"]?.takeIf { it.length == 6 && it.all(Char::isDigit) })
            .apply()
        pendingRoom = prefs.getString("room", null)
    }

    private suspend fun referrerString(): String? = suspendCancellableCoroutine { cont ->
        val client = InstallReferrerClient.newBuilder(appContext).build()
        runCatching {
            client.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(code: Int) {
                    val value = if (code == InstallReferrerClient.InstallReferrerResponse.OK) runCatching { client.installReferrer.installReferrer }.getOrNull() else ""
                    runCatching { client.endConnection() }
                    if (cont.isActive) cont.resume(value)
                }
                override fun onInstallReferrerServiceDisconnected() { if (cont.isActive) cont.resume(null) }
            })
        }.onFailure { if (cont.isActive) cont.resume(null) }
    }

    /**
     * Credits the player who invited this one (once). Returns true when this call made the credit, so the new
     * player can get their welcome bonus.
     */
    suspend fun creditInviter(myUid: String): Boolean {
        val ref = prefs.getString("ref", null) ?: return false
        if (ref == myUid) { prefs.edit().remove("ref").apply(); return false }
        val ok = runCatching {
            FirebaseDatabase.getInstance().getReference("referrals").child(ref).child(myUid).setValue(ServerValue.TIMESTAMP).await()
        }.isSuccess
        // Success, or refused because it was already recorded: either way it's done.
        prefs.edit().remove("ref").apply()
        return ok
    }

    /** How many players have joined through this player's invites. */
    suspend fun countReferrals(myUid: String): Int? = withTimeoutOrNull(8_000) {
        runCatching { FirebaseDatabase.getInstance().getReference("referrals").child(myUid).get().await().childrenCount.toInt() }.getOrNull()
    }

    companion object {
        const val FRIEND_BONUS = 300
        const val INVITER_REWARD = 500
        const val MAX_PAID_REFERRALS = 50

        fun parse(referrer: String): Map<String, String> =
            referrer.split('&').mapNotNull { part ->
                val i = part.indexOf('=')
                if (i <= 0) null else Uri.decode(part.substring(0, i)) to Uri.decode(part.substring(i + 1))
            }.toMap()

        fun link(packageName: String, inviter: String?, room: String?): String {
            val referrer = buildString {
                append("utm_source=invite&utm_medium=share")
                if (inviter != null) append("&ref=").append(inviter)
                if (room != null) append("&room=").append(room)
            }
            return "https://play.google.com/store/apps/details?id=$packageName&referrer=" + Uri.encode(referrer)
        }

        /** Opens WhatsApp with [text] when installed, otherwise the share sheet. */
        fun share(context: Context, text: String) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
                val wa = Intent(send).setPackage(pkg)
                if (runCatching { context.startActivity(wa) }.isSuccess) return
            }
            context.startActivity(Intent.createChooser(send, "Invite friends").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        fun inviteText(context: Context, inviter: String?, room: String?): String {
            val link = link(context.packageName, inviter, room)
            return if (room != null) "Let's play Ludo Masti! 🎲 Join my room with code $room\n$link"
            else "Play Ludo Masti with me! 🎲 Get 300 free coins when you join:\n$link"
        }
    }
}
