package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HlsAddressTest {
    @Test fun liveTsAddressAsksForHls() {
        assertEquals("http://host.tv:8080/live/user/pass/1234.m3u8", hlsAddress("http://host.tv:8080/live/user/pass/1234.ts"))
    }

    @Test fun shortAddressWithNoExtensionAsksForHls() {
        assertEquals("http://host.tv:8080/live/user/pass/1234.m3u8", hlsAddress("http://host.tv:8080/user/pass/1234"))
    }

    @Test fun headersAfterTheBarAreKept() {
        assertEquals("http://h/live/u/p/9.m3u8|User-Agent=X", hlsAddress("http://h/live/u/p/9.ts|User-Agent=X"))
    }

    @Test fun otherAddressesAreLeftAlone() {
        assertNull(hlsAddress("http://h/live/u/p/9.m3u8"))
        assertNull(hlsAddress("http://h/movie/u/p/9.mkv"))
        assertNull(hlsAddress("https://cdn.example.com/channel/index.m3u8"))
        assertNull(hlsAddress("http://h/stream/abc.ts"))
    }
}
