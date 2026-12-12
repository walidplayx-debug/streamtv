package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayingLogoTest {
    private val provider = "http://provider/abc-shared.png"
    private val raw = Channel(id = "wsoc", name = "WSOC-TV", url = "http://x/wsoc", logo = provider, group = "USA")

    @Test fun theChannelBarShowsTheLogoPickedForTheWholeCategory() {
        // The channel was opened from the grid, where the public index had put its own picture.
        val opened = raw.copy(logo = "http://index/abc-white.jpg")
        val picked = mapOf(groupLogoKey("USA", provider) to "http://new/abc.png")
        assertEquals("http://new/abc.png", playingChannel(opened, listOf(raw), emptyMap(), picked).logo)
    }

    @Test fun aRemovedLogoLeavesTheChannelWithNone() {
        val picked = mapOf(raw.key to NoLogo)
        assertEquals(null, playingChannel(raw, listOf(raw), emptyMap(), picked).logo)
    }

    @Test fun aLogoRemovedForTheWholeCategoryLeavesItsChannelsWithNone() {
        val picked = mapOf(groupLogoKey("USA", provider) to NoLogo)
        assertEquals(null, playingChannel(raw, listOf(raw), emptyMap(), picked).logo)
    }

    @Test fun aLogoPickedForTheChannelItselfStillWins() {
        val picked = mapOf(raw.key to "http://own.png", groupLogoKey("USA", provider) to "http://new/abc.png")
        assertEquals("http://own.png", playingChannel(raw, listOf(raw), emptyMap(), picked).logo)
    }
}
