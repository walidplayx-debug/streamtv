package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A big country (300+ channels) opens into All, News, Sports, Music, Movies, Family, Other; a channel is in one of them only (owner, 15 Dec). */
class CountrySubSectionsTest {
    private fun channel(id: String, group: String) = Channel(id, id, "http://x/$id", group = group)
    private val us = { channels: List<Channel> -> ChannelSection("__country:US", "USA", channels, flag = "US") }

    @Test fun aChannelOfTwoGenresGoesToTheFirstInThePriority() {
        assertEquals("News", subSectionOf(channel("a", "News;Sports")))
        assertEquals("Sports", subSectionOf(channel("b", "Sports;Music")))
        assertEquals("Music", subSectionOf(channel("c", "Music;Movies")))
        assertEquals("Movies", subSectionOf(channel("d", "Movies;Kids")))
    }

    @Test fun kidsSeriesAndEntertainmentAreFamily() {
        assertEquals("Family", subSectionOf(channel("a", "Kids")))
        assertEquals("Family", subSectionOf(channel("b", "Series")))
        assertEquals("Family", subSectionOf(channel("c", "Comedy")))
    }

    @Test fun whatIsNoneOfThemIsOther() {
        assertEquals("Other", subSectionOf(channel("a", "Documentary")))
        assertEquals("Other", subSectionOf(channel("b", "Religious")))
        assertEquals("Other", subSectionOf(channel("c", "")))
    }

    @Test fun theSectionsCountEveryChannelOnce() {
        val channels = listOf("News", "Sports", "Music", "Movies", "Kids", "Documentary", "News;Sports", "Kids;Movies").mapIndexed { i, g -> channel("c$i", g) }
        val subs = countrySubSections(us(channels))
        assertEquals(listOf("All", "News", "Sports", "Music", "Movies", "Family", "Other"), subs.map { it.title })
        assertEquals(channels.size, subs.first().channels.size)
        assertEquals(channels.size, subs.drop(1).sumOf { it.channels.size })
        assertEquals(listOf("__country:US#all", "__country:US#news", "__country:US#sports", "__country:US#music", "__country:US#movies", "__country:US#family", "__country:US#other"), subs.map { it.token })
    }

    @Test fun anEmptySectionIsLeftOut() {
        val subs = countrySubSections(us(listOf(channel("a", "News"), channel("b", "Sports"))))
        assertEquals(listOf("All", "News", "Sports"), subs.map { it.title })
    }

    @Test fun onlyCountriesWithThreeHundredChannelsOpen() {
        assertEquals(300, BIG_COUNTRY)
        assertTrue(isBigCountry(us(List(300) { channel("c$it", "News") })))
        assertTrue(!isBigCountry(us(List(299) { channel("c$it", "News") })))
        // A language or a provider's category is not a country.
        assertTrue(!isBigCountry(ChannelSection("__lang:ar", "Arabic", List(500) { channel("c$it", "News") })))
    }

    @Test fun aSectionKnowsItsCountry() {
        assertEquals("__country:US", subParent("__country:US#news"))
        assertEquals("", subParent("__country:US"))
        assertEquals("", subParent("__favorites"))
    }
}
