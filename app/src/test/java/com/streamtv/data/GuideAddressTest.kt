package com.streamtv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GuideAddressTest {
    private fun head(text: String) = EpgRepository.playlistHeader(text.toByteArray())

    @Test fun aPlaylistGivenAsTheGuideIsRecognised() =
        assertEquals("#EXTM3U x-tvg-url=\"https://h/epg/guide.xml.gz\"",
            head("﻿#EXTM3U x-tvg-url=\"https://h/epg/guide.xml.gz\"\n#EXTINF:-1,A & B\nhttp://h/1.m3u8\n"))

    @Test fun aRealGuideIsNotAPlaylist() =
        assertNull(head("<?xml version=\"1.0\"?>\n<tv></tv>"))

    @Test fun thePlaylistNamesItsGuide() =
        assertEquals("https://h/epg/guide.xml.gz", M3uParser.guideUrl("#EXTM3U x-tvg-url=\"https://h/epg/guide.xml.gz\""))

    @Test fun aPlaylistWithoutGuideNamesNone() =
        assertNull(M3uParser.guideUrl("#EXTM3U"))
}
