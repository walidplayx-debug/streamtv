package com.streamtv.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PicturePickTest {
    private val thumb = "https://tse1.mm.bing.net/th?id=OIP.abc"

    @Test fun aSeeThroughOriginalIsKeptInsteadOfBingsJpegCopy() {
        assertEquals("https://example.com/abc_logo.png", LogoSearch.picturePick("https://example.com/abc_logo.png", thumb))
        assertEquals("https://example.com/abc.SVG?v=2", LogoSearch.picturePick("https://example.com/abc.SVG?v=2", thumb))
    }

    @Test fun aJpegOriginalUsesTheAlwaysReachableCopy() {
        assertEquals(thumb, LogoSearch.picturePick("https://example.com/abc.jpg", thumb))
    }

    @Test fun withoutACopyTheOriginalIsUsed() {
        assertEquals("https://example.com/abc.jpg", LogoSearch.picturePick("https://example.com/abc.jpg", ""))
    }
}
