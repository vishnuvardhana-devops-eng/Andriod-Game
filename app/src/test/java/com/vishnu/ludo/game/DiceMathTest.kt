package com.vishnu.ludo.game

import com.vishnu.ludo.ui.DiceMath
import org.junit.Assert.assertEquals
import org.junit.Test

class DiceMathTest {
    @Test fun eachValueFacesTheViewer() {
        for (f in DiceMath.FACES) {
            val (ax, ay) = DiceMath.baseAngles(f.value)
            val n = DiceMath.rotY(DiceMath.rotX(f.n, ax), ay)
            assertEquals("face ${f.value}", 1f, n.z, 1e-4f)
        }
    }

    @Test fun oppositeFacesSumToSeven() {
        for (f in DiceMath.FACES) {
            val opp = DiceMath.FACES.first { (it.n dot f.n) < -0.9f }
            assertEquals(7, f.value + opp.value)
        }
    }

    @Test fun pipCountsMatch() {
        for (v in 1..6) assertEquals(v, DiceMath.pips(v).size)
    }
}
