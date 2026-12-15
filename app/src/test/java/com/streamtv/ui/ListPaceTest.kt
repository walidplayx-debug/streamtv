package com.streamtv.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Category lists (Live TV, Movies, Series): a single press glides, a held arrow steps and snaps. */
class ListPaceTest {
    @Test fun aSinglePressGlides() {
        // The last move was a second ago: nothing to fight with, so the list may animate.
        assertFalse(ListPace.snap(now = 5_000, lastMove = 4_000))
    }

    @Test fun theFirstRepeatAfterTheInitialDelayGlides() {
        // A held key waits about 400 ms before it repeats.
        assertFalse(ListPace.snap(now = 4_400, lastMove = 4_000))
    }

    @Test fun movesCloseTogetherSnapInsteadOfRestartingAnAnimation() {
        assertTrue(ListPace.snap(now = 4_100, lastMove = 4_000))
        assertTrue(ListPace.snap(now = 4_149, lastMove = 4_000))
    }

    @Test fun aHeldArrowStepsAtMostOncePerPace() {
        assertTrue(ListPace.skip(repeat = true, now = 1_050, lastStep = 1_000))
        assertFalse(ListPace.skip(repeat = true, now = 1_100, lastStep = 1_000))
    }

    @Test fun aFreshPressIsNeverSkipped() {
        assertFalse(ListPace.skip(repeat = false, now = 1_010, lastStep = 1_000))
    }
}
