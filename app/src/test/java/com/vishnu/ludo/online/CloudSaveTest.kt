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
    private val cloud = CloudSave(ctx, profile, economy, db = null)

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
}
