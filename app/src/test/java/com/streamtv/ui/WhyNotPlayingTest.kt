package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class WhyNotPlayingTest {
    private val country = "This channel only works in its own country."
    private val hours = "This channel is not on air all day."

    @Test fun theReasonWrittenInTheNameIsSaid() {
        assertEquals(country, whyNotPlaying("arte (Germany) [Geo-blocked]"))
        assertEquals(country, whyNotPlaying("Some TV [geo blocked]"))
        assertEquals(hours, whyNotPlaying("Classic Movies (720p) [Not 24/7]"))
    }

    @Test fun withBothTheCountryComesFirst() =
        assertEquals(country, whyNotPlaying("Adult Swim West [Not 24/7;Geo-blocked]"))

    @Test fun anyOtherChannelKeepsTheUsualLine() {
        for (name in listOf("Al Jazeera", "News 24/7", "GEO News")) assertEquals("The stream is not responding right now.", whyNotPlaying(name))
    }
}
