package com.vishnu.ludo.online

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.vishnu.ludo.game.Phase
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Ruleset
import com.vishnu.ludo.online.FirebaseRoomBackend
import com.vishnu.ludo.online.JoinResult
import com.vishnu.ludo.online.Member
import com.vishnu.ludo.online.Room
import com.vishnu.ludo.online.RoomService
import com.vishnu.ludo.online.RoomStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** Two players talk to the local Firebase emulator through the real Android SDK and our backend. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@LooperMode(LooperMode.Mode.PAUSED)
class FirebaseEmulatorTest {

    private fun app(name: String): FirebaseApp {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val opts = FirebaseOptions.Builder()
            .setApiKey("fake-api-key")
            .setApplicationId("1:123:android:abc")
            .setProjectId("demo-ludo")
            .setDatabaseUrl("http://127.0.0.1:9000?ns=demo-ludo-default-rtdb")
            .build()
        val app = FirebaseApp.initializeApp(ctx, opts, name)
        FirebaseAuth.getInstance(app).useEmulator("127.0.0.1", 9099)
        FirebaseDatabase.getInstance(app).useEmulator("127.0.0.1", 9000)
        return app
    }

    /** Runs [block] off the main thread while pumping the main looper for Firebase callbacks. */
    private fun <T> pump(timeoutMs: Long = 20000, block: suspend () -> T): T {
        val job = CoroutineScope(Dispatchers.IO).async { block() }
        val end = System.currentTimeMillis() + timeoutMs
        while (!job.isCompleted) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
            check(System.currentTimeMillis() < end) { "timed out" }
        }
        @Suppress("OPT_IN_USAGE")
        return job.getCompleted()
    }

    private fun <T> Task<T>.waitDone(): T {
        val end = System.currentTimeMillis() + 20000
        while (!isComplete) {
            shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(5)
            check(System.currentTimeMillis() < end) { "task timed out" }
        }
        if (!isSuccessful) throw exception!!
        return result
    }

    @Test fun twoPlayersPlayThroughTheEmulator() {
        val a = app("alice"); val b = app("bob")
        val ua = FirebaseAuth.getInstance(a).signInAnonymously().waitDone().user!!.uid
        val ub = FirebaseAuth.getInstance(b).signInAnonymously().waitDone().user!!.uid
        val sa = RoomService(FirebaseRoomBackend(FirebaseDatabase.getInstance(a)))
        val sb = RoomService(FirebaseRoomBackend(FirebaseDatabase.getInstance(b)))

        val room = pump { sa.create(Member(ua, "Alice", "🦁", 0), Ruleset.CLASSIC, 2) }
        println("room ${room.code}")
        val joined = pump { sb.join(room.code, Member(ub, "Bob", "🐯", 0)) }
        assertTrue("bob joins: $joined", joined is JoinResult.Joined)

        // Bob watches the room live.
        val seen = pump { sb.backend.observe(room.code).first { it?.members?.size == 2 } }
        assertEquals(2, seen!!.members.size)

        assertNull("bob is not host", pump { sb.start(room.code, ub) })
        val started = pump { sa.start(room.code, ua) }!!
        assertEquals(RoomStatus.PLAYING, started.status)
        assertEquals(ua, started.game!!.seats[PlayerColor.RED])

        assertNull("not bob's turn", pump { sb.roll(room.code, ub, 6) })
        val rolled = pump { sa.roll(room.code, ua, 6) }!!
        assertEquals(Phase.MOVE, rolled.game!!.phase)
        val moved = pump { sa.move(room.code, ua, 0) }!!
        assertEquals(0, moved.game!!.tokens[0])

        // Bob sees exactly what Alice wrote.
        val bobView: Room? = pump { sb.backend.observe(room.code).first { it?.game?.seq == moved.game!!.seq } }
        assertNotNull(bobView)
        assertEquals(moved.game, bobView!!.game)

        // Presence write works under the security rules.
        pump { sb.backend.trackPresence(room.code, ub) }
        pump { sb.leave(room.code, ub) }
        val after = pump { sa.backend.observe(room.code).first { it?.members?.get(ub)?.online == false } }
        assertEquals(false, after!!.members[ub]!!.online)
    }
}
