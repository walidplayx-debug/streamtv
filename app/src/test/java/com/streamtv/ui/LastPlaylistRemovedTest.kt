package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The last playlist removed while it was still loading left the welcome screen on "Loading…" for good. */
class LastPlaylistRemovedTest {
    @Test fun nothingIsLeftLoading() {
        val entry = PlaylistEntry("tva", "http://example.com/a.m3u")
        val after = TvState(playlists = listOf(entry), playlistUrl = entry.url, loading = true, importing = "tva", imported = 5).withoutPlaylists()
        assertEquals(false, after.loading)
        assertNull(after.importing)
        assertEquals(0, after.imported)
        assertEquals("", after.playlistUrl)
        assertEquals(emptyList<PlaylistEntry>(), after.playlists)
    }
}
