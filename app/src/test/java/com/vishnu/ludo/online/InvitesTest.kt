package com.vishnu.ludo.online

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InvitesTest {
    @Test fun inviteLinkCarriesInviterAndRoom() {
        val link = Invites.link("com.vishnu.ludo", "uid123abc", "482913")
        val referrer = Uri.parse(link).getQueryParameter("referrer")!!
        val p = Invites.parse(referrer)
        assertEquals("invite", p["utm_source"])
        assertEquals("uid123abc", p["ref"])
        assertEquals("482913", p["room"])
        assertEquals("com.vishnu.ludo", Uri.parse(link).getQueryParameter("id"))
    }

    @Test fun parseIgnoresJunk() {
        assertEquals(mapOf("a" to "1"), Invites.parse("a=1&&=x&b"))
    }

    @Test fun referralsArePaidOncePerFriendUpToTheCap() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val e = com.vishnu.ludo.ui.EconomyStore(ctx)
        val start = e.coins
        assertEquals(1_000, e.payReferrals(2, 500, 50))
        assertEquals(0, e.payReferrals(2, 500, 50))
        assertEquals(500, e.payReferrals(3, 500, 50))
        assertEquals(start + 1_500, e.coins)
        e.payReferrals(500, 500, 50)
        assertEquals(50, e.referralsPaid)
    }
}
