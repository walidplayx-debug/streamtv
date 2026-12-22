package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviousChannelTest {
    @Test fun aChannelCountsOnceWatchedTwentySeconds() {
        assertEquals("a", previousOf(watchedAfter(emptyList(), "a", 20_000, false), "b"))
        assertEquals(null, previousOf(watchedAfter(emptyList(), "a", 19_999, false), "b"))
    }

    @Test fun channelsPassedByAreLeftOut() {
        var watched = watchedAfter(emptyList(), "a", 3_600_000, false)
        watched = watchedAfter(watched, "b", 3_000, false)
        assertEquals("a", previousOf(watched, "c"))
    }

    @Test fun theRowGoesBackAndForthHoweverShort() {
        var watched = watchedAfter(emptyList(), "a", 3_600_000, false)
        watched = watchedAfter(watched, "b", 5_000, true)
        assertEquals("b", previousOf(watched, "a"))
        watched = watchedAfter(watched, "a", 2_000, true)
        assertEquals("a", previousOf(watched, "b"))
    }

    @Test fun backByHandOnTheSameChannelOffersTheOneBeforeIt() {
        var watched = watchedAfter(emptyList(), "x", 60_000, false)
        watched = watchedAfter(watched, "a", 60_000, false)
        watched = watchedAfter(watched, "b", 5_000, false)
        assertEquals("x", previousOf(watched, "a"))
    }
}
