package com.myspace.games

import org.junit.Assert.assertEquals
import org.junit.Test

class LogicTest {
    private val a = Record(1000, "g.a", 600, 5, 39.5, listOf(36, 39))

    @Test fun historyRoundTripAndReplace() {
        val once = History.add("", a)
        val twice = History.add(once, a.copy(seconds = 900))
        assertEquals(1, History.list(twice).size)
        assertEquals(a.copy(seconds = 900), History.list(twice)[0])
    }

    @Test fun weeklyTotals() {
        val list = listOf(a, a.copy(time = 2000, seconds = 100), a.copy(time = 3000, pkg = "g.b", seconds = 1000))
        assertEquals(listOf("g.b" to 1000L, "g.a" to 700L), History.weekly(list, 5000))
    }

    @Test fun ranksAndNet() {
        assertEquals(70, Rank.points(30, 300, 40))
        assertEquals("محترف", Rank.title(70))
        assertEquals(75, Rank.accuracy(3, 1))
        assertEquals("ماكو اتصال", NetTest.report(listOf(null, null)))
    }

    @Test fun pullOdds() {
        assertEquals(63.4, PullMath.chance(1.0, 100), 0.1)
        assertEquals(69, PullMath.pullsFor(1.0, 50.0))
    }
}
