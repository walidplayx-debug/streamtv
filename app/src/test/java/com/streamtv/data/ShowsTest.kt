package com.streamtv.data

import org.junit.Assert.*
import org.junit.Test

class ShowsTest {
    private fun ep(name: String, n: Int) = Channel("e$n", name, "http://h/series/u/p/$n.mkv")

    @Test fun readsShowName() {
        assertEquals("Dark", Shows.showName("Dark S01E02 - Lies"))
        assertEquals("The Office (US)", Shows.showName("The Office (US) - S02 E05"))
        assertNull(Shows.showName("Inception"))
    }

    @Test fun gathersEpisodesUnderOneTitle() {
        val list = listOf(ep("Dark S01E01", 1), ep("Dark S01E02", 2), ep("Dark S02E01", 3), ep("Lost S01E01", 4))
        val shows = Shows.of(list)
        // One title per season (owner, 8 Dec).
        assertEquals(listOf("Dark", "Dark S02", "Lost"), shows.map { it.name })
        assertTrue(shows.all { it.isShow() && it.kind() == ChannelKind.Series })
        val seasons = Shows.seasonsFromPlaylist(shows.first(), list)
        assertEquals(listOf(1), seasons.map { it.number })
        assertEquals(listOf(2), Shows.seasonsFromPlaylist(shows[1], list).map { it.number })
        assertEquals("Dark S02E01", Shows.playable(shows[1], Shows.seasonsFromPlaylist(shows[1], list).first().episodes.first()).name)
        assertEquals(listOf(1, 2), seasons.first().episodes.map { it.number })
    }

    @Test fun keepsApiShowsAndNamesEpisodes() {
        val show = Shows.xtream("42", "Caminandes", null, "Animation")
        assertEquals("42", Shows.xtreamId(show))
        assertEquals(listOf(show), Shows.of(listOf(show, Channel("n", "News", "http://h/live/u/p/1.ts"))))
        val episode = Episode("7", 1, 3, "Llamigos", "http://h/series/u/p/7.mp4")
        val playable = Shows.playable(show, episode)
        assertEquals("Caminandes S01E03 - Llamigos", playable.name)
        assertEquals(ChannelKind.Series, playable.kind())
    }

    @Test fun episodeNumbersStayLatinOnAnArabicTv() {
        val before = java.util.Locale.getDefault()
        java.util.Locale.setDefault(java.util.Locale("ar", "EG"))
        try {
            val episode = Episode("7", 1, 3, "Llamigos", "http://h/series/u/p/7.mp4")
            assertEquals("Caminandes S01E03 - Llamigos", Shows.playable(Shows.xtream("42", "Caminandes", null, "Animation"), episode).name)
        } finally {
            java.util.Locale.setDefault(before)
        }
    }

    /** Owner's photo, 8 Dec: "توب شيف S08 Episode 2" listed one by one, a poster each. */
    @Test fun readsOtherWaysOfWritingAnEpisode() {
        assertEquals("توب شيف", Shows.showName("توب شيف S08 Episode 2"))
        assertEquals(8 to 2, Shows.episodeOf("توب شيف S08 Episode 2"))
        assertEquals(3 to 12, Shows.episodeOf("Dark Season 3 Episode 12"))
        assertEquals(2 to 5, Shows.episodeOf("Lost S02 Ep 5"))
        assertEquals(4 to 7, Shows.episodeOf("الهيبة الموسم 4 الحلقة 7"))
        assertEquals(1 to 9, Shows.episodeOf("رشاش الحلقة 9"))
        assertEquals("الهيبة", Shows.showName("الهيبة الموسم 4 الحلقة 7"))
        assertNull(Shows.episodeOf("Top Chef S08"))
    }

    /** Owner's video, 8 Dec: "بدم بارد 2025 S01 الحلقة 4", a poster each. */
    @Test fun seasonWrittenBeforeAnArabicEpisode() {
        assertEquals(1 to 4, Shows.episodeOf("بدم بارد 2025 S01 الحلقة 4"))
        assertEquals(2 to 4, Shows.episodeOf("بدم بارد S02 الحلقة 4"))
        assertEquals("بدم بارد 2025", Shows.showTitle("بدم بارد 2025 S01 الحلقة 4"))
        assertEquals("بدم بارد S02", Shows.showTitle("بدم بارد S02 الحلقة 4"))
    }

    /** Owner's photos, 8 Dec: "9-1-1 S02 Ocean's 9-1-1", an episode with a name and no number: a poster each. */
    @Test fun episodesNamedWithoutANumberShareOnePoster() {
        val list = listOf(ep("9-1-1 S02 Under Pressure", 1), ep("9-1-1 S02 Ocean's 9-1-1", 2), ep("9-1-1 S01 Pilot", 3))
        val shows = Shows.of(list)
        assertEquals(listOf("9-1-1 S02", "9-1-1"), shows.map { it.name })
        val episodes = Shows.seasonsFromPlaylist(shows.first(), list).single().episodes
        assertEquals(listOf(1, 2), episodes.map { it.number })
        assertEquals(listOf("Under Pressure", "Ocean's 9-1-1"), episodes.map { it.title })
    }

    @Test fun apiShowsListedOnePerEpisodeBecomeOneTitle() {
        val parts = listOf(
            Shows.xtream("1", "توب شيف S08 Episode 1", "p.jpg", "Shows Now"),
            Shows.xtream("2", "توب شيف S08 Episode 2", "p.jpg", "Shows Now"),
            Shows.xtream("3", "Caminandes", null, "Animation")
        )
        val shows = Shows.of(parts)
        assertEquals(listOf("Caminandes", "توب شيف S08"), shows.map { it.name }.sorted())
        val joined = shows.first { it.name == "توب شيف S08" }
        assertEquals(listOf("1", "2"), Shows.members(joined, parts).map { Shows.xtreamId(it) })
    }
}
