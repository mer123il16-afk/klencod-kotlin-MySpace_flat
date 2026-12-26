package com.myspace.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionTest {
    private fun Session.play(n: Int) = repeat(n) { tick() }

    @Test fun countsDrainOnlyWhilePlaying() {
        val s = Session()
        s.sample(80, 30.0, false)
        s.play(600)
        s.sample(75, 39.5, false)
        s.pause()
        s.sample(60, 33.0, false)
        assertEquals(5, s.used)
        assertEquals(39.5, s.maxTemp, 0.0)
        assertEquals(120, s.remaining(60))
    }

    @Test fun noEstimateWhenChargingOrTooShort() {
        val s = Session()
        s.sample(80, 30.0, false)
        s.play(100)
        s.sample(70, 30.0, false)
        assertNull(s.remaining(70))
        s.play(600)
        s.sample(71, 30.0, true)
        assertNull(s.remaining(71))
    }
}
