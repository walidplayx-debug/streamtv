package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SleepStepTest {
    private fun choice(left: Int) = SleepSteps[sleepStep(left)]

    @Test fun offStandsOnOff() = assertEquals(0, choice(0))

    @Test fun aTimerJustSetStandsOnItsOwnChoice() = SleepSteps.forEach { assertEquals(it, choice(it)) }

    @Test fun aRunningTimerStaysOnItsChoiceUntilTheShorterOne() {
        assertEquals(45, choice(43))
        assertEquals(45, choice(31))
        assertEquals(30, choice(30))
        assertEquals(15, choice(1))
    }
}
