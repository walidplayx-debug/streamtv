package com.streamtv.ui

import com.streamtv.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Test

/** The version people see (owner, 2 Jan 2027: 1.01, one hundredth more with each update). */
class ShownVersionTest {
    @Test fun startsAt101AndGoesUpByItself() {
        assertEquals("1.01", shownVersion(785))
        assertEquals("1.10", shownVersion(794))
        assertEquals("1.99", shownVersion(883))
        assertEquals("2.00", shownVersion(884))
    }
    /** The build file works it out too: both must say the same. */
    @Test fun sameAsTheBuildFile() = assertEquals(BuildConfig.VERSION_NAME, shownVersion(BuildConfig.VERSION_CODE.toLong()))
}
