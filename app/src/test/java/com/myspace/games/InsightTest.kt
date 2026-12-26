package com.myspace.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightTest {
    @Test fun predictsHeat() {
        val h = Heat()
        h.add(0, 36.0)
        h.add(100, 37.0)
        assertNull(h.minutesTo())
        h.add(240, 38.0)
        assertEquals(8, h.minutesTo())
    }

    @Test fun judgesNetwork() {
        fun verdict(vararg v: Int?) = Net().apply { v.forEach { add(it) } }.verdict()
        assertNull(verdict(50, 50))
        assertEquals("مستقر", verdict(50, 52, 49, 51, 50, 50))
        assertEquals("متذبذب", verdict(40, 140, 40, 140, 40, 140))
        assertEquals("متقطع", verdict(50, null, 50, null, 50, 50))
        assertEquals("بطيء", verdict(200, 201, 200, 201, 200, 200))
    }

    @Test fun checksReadiness() {
        assertTrue(Ready.check(80, false, 33.0, 60, 20.0).isEmpty())
        assertEquals(4, Ready.check(10, false, 40.0, 90, 1.0).size)
        assertTrue(Ready.check(10, true, 33.0, 60, 20.0).isEmpty())
    }
}
