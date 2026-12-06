package com.vishnu.ludo.online

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.vishnu.ludo.game.Ruleset
import com.vishnu.ludo.ui.EconomyStore
import com.vishnu.ludo.ui.MatchResult
import com.vishnu.ludo.ui.ProfileStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Progress follows the account: kept on sign-out, restored on sign-in, separate for each account. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CloudSaveTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val profile = ProfileStore(ctx)
    private val economy = EconomyStore(ctx)
    private val cloud = CloudSave(ctx, profile, economy, remote = null)

    private fun win() = profile.record(MatchResult(rank = 1, players = 4, captures = 2, pawnsHome = 4, ruleset = Ruleset.CLASSIC))

    @Test fun statsComeBackAfterSigningOutAndIn() = runBlocking {
        cloud.attach("alice")
        win(); win()
        economy.add(300)
        val coins = economy.coins
        cloud.detach()
        assertEquals("signed out: fresh player", 0, profile.stats.played)

        cloud.attach("alice")
        assertEquals(2, profile.stats.played)
        assertEquals(2, profile.stats.wins)
        assertEquals(2, profile.stats.bestStreak)
        assertEquals(coins, economy.coins)
    }

    @Test fun eachAccountKeepsItsOwnProgress() = runBlocking {
        cloud.attach("alice")
        win()
        cloud.detach()
        cloud.attach("bob")
        assertEquals("bob starts fresh", 0, profile.stats.played)
        win(); win(); win()
        cloud.detach()
        cloud.attach("alice")
        assertEquals(1, profile.stats.played)
        cloud.detach()
        cloud.attach("bob")
        assertEquals(3, profile.stats.played)
    }

    @Test fun progressFromBeforeSignInIsAdoptedByTheFirstAccount() = runBlocking {
        win()
        profile.updateName("Vishnu")
        cloud.attach("alice")
        assertEquals(1, profile.stats.played)
        assertEquals("Vishnu", profile.name)
    }

    @Test fun renamedPlayerKeepsTheNewNameAfterSigningOutAndIn() = runBlocking {
        cloud.attach("alice")
        profile.updateName("Vishnu")
        profile.updateName("Vardhan")
        cloud.detach()
        cloud.attach("alice")
        assertEquals("Vardhan", profile.name)
    }

    /** A fake cloud that can be switched off. */
    private class FakeRemote : CloudSave.Remote {
        val saves = mutableMapOf<String, Map<String, Any>>()
        var online = true
        override suspend fun read(uid: String): Result<Map<*, *>?> =
            if (online) Result.success(saves[uid]) else Result.failure(java.io.IOException("offline"))
        override suspend fun write(uid: String, save: Map<String, Any>): Boolean { if (online) saves[uid] = save; return online }
        override suspend fun delete(uid: String): Boolean { saves.remove(uid); return online }
    }

    @Test fun newPhoneOfflineNeverOverwritesTheAccountSave() = runBlocking {
        val remote = FakeRemote()
        // Phone 1: real progress uploaded.
        val c1 = CloudSave(ctx, profile, economy, remote)
        c1.attach("alice")
        win(); win(); win()
        profile.updateName("Vishnu")
        c1.detach()
        val saved = remote.saves["alice"]!!
        // Phone 2 (fresh install), cloud unreachable at sign-in: plays one match while offline.
        ctx.getSharedPreferences("cloudsave", Context.MODE_PRIVATE).edit().clear().commit()
        profile.clearAll(); economy.clearAll()
        remote.online = false
        val c2 = CloudSave(ctx, profile, economy, remote)
        c2.attach("alice")
        win()
        assertEquals("the account save is untouched", saved, remote.saves["alice"])
        c2.detach()
        assertEquals("still untouched after signing out offline", saved, remote.saves["alice"])
        // Back online: the real progress comes back.
        remote.online = true
        c2.attach("alice")
        assertEquals(3, profile.stats.played)
        assertEquals("Vishnu", profile.name)
    }
}
