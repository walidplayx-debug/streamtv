package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** The bar's quality button reads the picture's real size, not the channel's name (owner, 18 Dec). */
class PictureQualityTest {
    @Test fun fromTheRealSize() {
        assertEquals("4K", pictureQuality(3840, 2160))
        assertEquals("4K", pictureQuality(4096, 2160))
        assertEquals("HD", pictureQuality(1920, 1080))
        assertEquals("HD", pictureQuality(1280, 720))
        assertEquals("HD", pictureQuality(1440, 1080))
        // A wide film: short, but HD by its width.
        assertEquals("HD", pictureQuality(1920, 800))
        assertEquals("SD", pictureQuality(720, 576))
        assertEquals("SD", pictureQuality(960, 540))
    }

    @Test fun detailsOnlyWhatTheStreamSays() {
        assertEquals(listOf("50 fps · HEVC", "18.0 Mb/s"), pictureDetails(50f, "video/hevc", 18_000_000))
        assertEquals(listOf("29.97 fps · H.264"), pictureDetails(29.97f, "video/avc", -1))
        assertEquals(listOf("H.264"), pictureDetails(-1f, "video/avc", -1))
        assertEquals(emptyList<String>(), pictureDetails(-1f, null, -1))
    }
}
