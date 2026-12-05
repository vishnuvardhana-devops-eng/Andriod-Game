package com.vishnu.ludo.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AvatarLookTest {
    @Test fun encodeDecodeRoundTrip() {
        val r = Random(42)
        repeat(200) {
            val look = AvatarLook.random(r)
            assertEquals(look, AvatarLook.decode(look.encode()))
        }
    }

    @Test fun codeFitsInARoom() {
        val max = AvatarLook(5, 8, 7, 4, 4, 9, 7, 7).encode()
        assertTrue(max.length <= 40)
    }

    @Test fun emojiIsNotALook() {
        assertFalse(AvatarLook.isLook("😎"))
        assertNull(AvatarLook.decode("😎"))
    }

    @Test fun badCodesWrapInsteadOfCrashing() {
        val look = AvatarLook.decode("me:99.-3.x")!!
        assertTrue(look.skin in 0 until AvatarPart.SKIN.count)
        assertTrue(look.hair in 0 until AvatarPart.HAIR.count)
        assertEquals(0, look.hairColor)
    }
}
