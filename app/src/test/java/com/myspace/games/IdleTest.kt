package com.myspace.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleTest {
    @Test fun slowsDownOutsideGame() {
        assertEquals(1_000L, Idle.tickDelay(false))
        assertEquals(5_000L, Idle.tickDelay(true))
    }

    @Test fun stopsAfterFiveMinutesAway() {
        assertFalse(Idle.shouldStop(true, 299_999L))
        assertTrue(Idle.shouldStop(true, 300_000L))
        assertFalse(Idle.shouldStop(false, 900_000L))
    }
}
