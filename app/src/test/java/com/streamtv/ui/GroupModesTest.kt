package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Only four ways to order Live TV (owner, 11 Dec): "Enhanced" is gone, for good. */
class GroupModesTest {
    private fun channel(group: String, name: String) = Channel(id = "$group $name", name = name, url = "http://x", group = group)

    @Test fun onlyFourModesRemain() {
        assertEquals(listOf("provider", "language", "country", "genre"), GroupMode.entries.map { it.key })
    }

    /** A TV that still has "enhanced" saved falls back to Provider, not to nothing. */
    @Test fun savedEnhancedFallsBackToProvider() {
        assertEquals(GroupMode.Provider, GroupMode.of("enhanced"))
    }

    /** Language: Arabic, French and German channels each land in their own section. */
    @Test fun languageSectionsPlaceEveryChannel() {
        val live = listOf(
            channel("AR | News", "أخبار اليوم"),
            channel("FR ⚡ CINEMA", "Canal+").copy(language = "fr"),
            channel("DE ⚡ Germany", "ZDF").copy(language = "de")
        )
        val sections = channelSections(live, GroupMode.Language, "en")
        assertEquals(setOf("__lang:ar", "__lang:fr", "__lang:de"), sections.map { it.token }.toSet())
        assertEquals(3, sections.sumOf { it.channels.size })
    }

    /** Genre: News and Sports channels land apart, and an unplaced channel goes to Other. */
    @Test fun genreSectionsPlaceEveryChannel() {
        val live = listOf(
            channel("News 24", "CNN"),
            channel("Sports HD", "ESPN"),
            channel("Random Bouquet", "Mystery TV")
        )
        val sections = channelSections(live, GroupMode.Genre, "en")
        assertEquals(listOf("__genre:News", "__genre:Sports", "__genre:Other"), sections.map { it.token })
        assertEquals(3, sections.sumOf { it.channels.size })
        assertTrue(sections.all { it.channels.isNotEmpty() })
    }
}
