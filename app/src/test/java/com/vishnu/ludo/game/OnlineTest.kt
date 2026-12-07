package com.vishnu.ludo.game

import com.vishnu.ludo.online.InMemoryRoomBackend
import com.vishnu.ludo.online.JoinResult
import com.vishnu.ludo.online.Member
import com.vishnu.ludo.online.OnlineReferee
import com.vishnu.ludo.online.RoomCodec
import com.vishnu.ludo.online.RoomService
import com.vishnu.ludo.online.RoomStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OnlineTest {
    private var clock = 1_000_000L
    private val backend = InMemoryRoomBackend { clock }
    private val service = RoomService(backend)
    private val alice = Member("alice", "Alice", "🦁", 0)
    private val bob = Member("bob", "Bob", "🐯", 0)
    private val cara = Member("cara", "Cara", "🦊", 0)

    @Test fun createJoinStartAssignsOppositeSeatsForTwo() = runBlocking {
        val room = service.create(alice, Ruleset.CLASSIC, 2)
        assertTrue(service.join(room.code, bob) is JoinResult.Joined)
        assertEquals(JoinResult.Full, service.join(room.code, cara))
        assertNull("only host may start", service.start(room.code, "bob"))
        val started = service.start(room.code, "alice")!!
        assertEquals(RoomStatus.PLAYING, started.status)
        assertEquals("alice", started.game!!.seats[PlayerColor.RED])
        assertEquals("bob", started.game!!.seats[PlayerColor.YELLOW])
        assertEquals(JoinResult.AlreadyStarted, service.join(room.code, cara))
    }

    @Test fun onlyCurrentPlayerMayAct() = runBlocking {
        val code = startTwo()
        assertNull(service.roll(code, "bob", 6))
        val r = service.roll(code, "alice", 6)!!
        assertEquals(com.vishnu.ludo.game.Phase.MOVE, r.game!!.phase)
        assertNull(service.move(code, "bob", 0))
        val m = service.move(code, "alice", 0)!!
        assertEquals(0, m.game!!.tokens[0])
        assertEquals("six gives another roll", PlayerColor.RED, m.game!!.current)
    }

    @Test fun noMovePassesTurn() = runBlocking {
        val code = startTwo()
        val r = service.roll(code, "alice", 3)!!
        assertEquals(PlayerColor.YELLOW, r.game!!.current)
        assertEquals(3, r.game!!.last!!.dice)
    }

    @Test fun staleTurnIsAutoPlayed() = runBlocking {
        val code = startTwo()
        assertNull(service.autoPlayIfStale(code))
        clock += OnlineReferee.TURN_TIMEOUT_MS + 1
        val r = service.autoPlayIfStale(code)
        assertNotNull(r)
        assertTrue(r!!.game!!.last!!.auto)
    }

    @Test fun codecRoundTrip() = runBlocking {
        val code = startTwo()
        service.roll(code, "alice", 6); service.move(code, "alice", 2)
        var room: com.vishnu.ludo.online.Room? = null
        backend.transact(code) { room = it; null }
        val back = RoomCodec.decode(RoomCodec.encode(room!!))
        assertEquals(room, back)
    }

    @Test fun fullOnlineGameFinishesWithAutoPlay() = runBlocking {
        val room = service.create(alice, Ruleset.QUICK, 3)
        service.join(room.code, bob); service.join(room.code, cara)
        service.start(room.code, "alice")
        val rnd = Random(5)
        var steps = 0
        while (steps++ < 5000) {
            clock += OnlineReferee.TURN_TIMEOUT_MS + 1
            val r = service.autoPlayIfStale(room.code) ?: break
            if (r.status == RoomStatus.FINISHED) break
            rnd.nextInt()
        }
        var final: com.vishnu.ludo.online.Room? = null
        backend.transact(room.code) { final = it; null }
        assertEquals(RoomStatus.FINISHED, final!!.status)
        assertEquals(3, final!!.game!!.winners.size)
    }

    @Test fun lastPlayerLeavingDeletesTheRoom() = runBlocking {
        val code = startTwo()
        service.leave(code, "alice")
        assertTrue("room stays while someone is still playing", backend.observe(code).first() != null)
        service.leave(code, "bob")
        assertNull("room is deleted once everyone has left", backend.observe(code).first())
    }

    @Test fun rematchSendsEveryoneStillHereBackToTheLobby() = runBlocking {
        val room = service.create(alice, Ruleset.QUICK, 3)
        service.join(room.code, bob); service.join(room.code, cara)
        service.start(room.code, "alice")
        assertNull("no rematch while the game is running", service.rematch(room.code, "bob"))
        // Cara left during the game; play it out.
        service.leave(room.code, "cara")
        var steps = 0
        while (steps++ < 5000) {
            clock += OnlineReferee.TURN_TIMEOUT_MS + 1
            val r = service.autoPlayIfStale(room.code) ?: break
            if (r.status == RoomStatus.FINISHED) break
        }
        val again = service.rematch(room.code, "bob")!!
        assertEquals(RoomStatus.LOBBY, again.status)
        assertNull(again.game)
        assertEquals(setOf("alice", "bob"), again.members.keys)
        assertNotNull("host can start the rematch", service.start(room.code, "alice"))
        assertNull("outsiders can't trigger it", service.rematch(room.code, "eve"))
    }

    @Test fun reactionsReachTheRoom() = runBlocking {
        val code = startTwo()
        backend.sendReaction(code, "bob", "e:😂")
        assertEquals("e:😂", backend.observeReactions(code).first()["bob"]?.first)
        assertTrue(com.vishnu.ludo.ui.Reactions.isValid("p:3"))
        assertTrue(!com.vishnu.ludo.ui.Reactions.isValid("p:99") && !com.vishnu.ludo.ui.Reactions.isValid("hello"))
    }

    private suspend fun startTwo(): String {
        val room = service.create(alice, Ruleset.CLASSIC, 2)
        service.join(room.code, bob)
        service.start(room.code, "alice")
        return room.code
    }
}
