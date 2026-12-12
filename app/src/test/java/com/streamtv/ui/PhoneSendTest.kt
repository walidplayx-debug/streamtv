package com.streamtv.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneSendTest {
    private fun ip(vararg parts: Int) = ByteArray(4) { parts[it].toByte() }

    @Test fun onlyPlaylistFilesAreTaken() {
        assertTrue(playlistFileName("list.M3U"))
        assertTrue(playlistFileName("my.tv.m3u8"))
        assertFalse(playlistFileName("photo.jpg"))
        assertFalse(playlistFileName("list.m3u.apk"))
        assertTrue(looksLikePlaylist("\uFEFF#EXTM3U\n"))
        assertFalse(looksLikePlaylist("<html></html>"))
    }

    @Test fun onlyTheSameNetworkIsAnswered() {
        assertTrue(sameSubnet(ip(192, 168, 1, 20), ip(192, 168, 1, 7), 24))
        assertFalse(sameSubnet(ip(10, 44, 3, 2), ip(192, 168, 1, 7), 24))
        assertFalse(sameSubnet(ip(192, 168, 2, 20), ip(192, 168, 1, 7), 24))
    }
}
