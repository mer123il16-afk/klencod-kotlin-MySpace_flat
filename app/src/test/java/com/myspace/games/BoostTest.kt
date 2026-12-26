package com.myspace.games

import org.junit.Assert.assertEquals
import org.junit.Test

class BoostTest {
    @Test fun buildsOverlay() {
        assertEquals("mode=2", Boost.overlay(100, 0))
        assertEquals("mode=2,downscaleFactor=0.7", Boost.overlay(70, 0))
        assertEquals("mode=2,downscaleFactor=0.9,fps=60", Boost.overlay(90, 60))
    }
}
