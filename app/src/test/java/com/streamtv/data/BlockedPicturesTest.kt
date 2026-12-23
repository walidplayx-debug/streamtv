package com.streamtv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockedPicturesTest {
    private val kept = ArrayList<String>()
    private fun pictures(vararg known: String) = BlockedPictures(known.toSet()) { kept += it }

    @Test fun thePictureSentForEveryLogoIsFoundWithTheFirstOne() {
        assertTrue(pictures().isBlocked("arte", "purple", 0) { "purple" })
        assertEquals(listOf("purple"), kept)
    }

    @Test fun aBlockThatStartsLaterIsFoundWithTheSecondLogo() {
        val p = pictures()
        assertFalse(p.isBlocked("arte", "arte-logo", 0) { "other-logo" })
        assertFalse(p.isBlocked("tf1", "new-purple", 0) { error("not asked for one picture") })
        assertTrue(p.isBlocked("m6", "new-purple", 0) { "new-purple" })
    }

    @Test fun aGroupsSharedLogoStays() {
        val p = pictures()
        for (i in 1..20) assertFalse(p.isBlocked("bbc$i", "bbc-logo", 0) { "trt-logo" })
        assertTrue(kept.isEmpty())
    }

    @Test fun aSharedLogoIsLookedIntoThreeTimesAtMost() {
        val p = pictures()
        var asked = 0
        for (i in 1..20) p.isBlocked("bbc$i", "bbc-logo", 0) { asked++; "trt-logo" }
        assertEquals(3, asked)
    }

    @Test fun aKnownOneNeedsNoQuestionAndImgurRestsAMinute() {
        val p = pictures("purple")
        assertFalse(p.resting(1_000))
        assertTrue(p.isBlocked("arte", "purple", 1_000) { error("not asked") })
        assertTrue(p.resting(60_000))
        assertFalse(p.resting(61_000))
    }

    @Test fun withNothingToCompareTheLogoIsShown() = assertFalse(pictures().isBlocked("arte", "arte-logo", 0) { null })
}
