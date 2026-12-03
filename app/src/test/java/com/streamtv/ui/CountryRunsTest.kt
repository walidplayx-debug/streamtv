package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

/** "By category" keeps the provider's order and folds a country's categories under its name. */
class CountryRunsTest {
    private fun channels(group: String) = listOf(Channel(id = group, name = "x", url = "http://x/$group", group = group))

    private val live = listOf("OSN", "FR ⚡ CINEMA", "FR ⚡ ENFANTS", "FR ⚡ FRANCE ™️", "مصر ➤ Egypt", "Netflix", "DE ⚡ Germany™️", "DE ⚡ Sky Sport")
        .flatMap { channels(it) }

    @Test fun aCountrysCategoriesFoldUnderItsNameInTheProvidersOrder() {
        val sections = channelSections(live, GroupMode.Provider, "en")
        val (list, heads) = byCountryRuns(sections, "en")
        assertEquals(listOf("OSN", "CINEMA", "ENFANTS", "FRANCE", "Egypt", "Netflix", "Germany", "Sky Sport"), list.map { it.title })
        assertEquals(mapOf("FR ⚡ CINEMA" to "France", "DE ⚡ Germany™️" to "Germany"), heads)
        val regions = regionsOf(list, heads)
        assertEquals("France", regions["FR ⚡ FRANCE ™️"])
        assertEquals("Germany", regions["DE ⚡ Sky Sport"])
        // A country with a single category, and categories of no country, stay outside.
        assertEquals(null, regions["مصر ➤ Egypt"])
        assertEquals(null, regions["Netflix"])
        // Closed: the headings and what is under none, in the provider's order.
        assertEquals(listOf("OSN", "CINEMA", "Egypt", "Netflix", "Germany"), shownSections(list, heads, regions, null).map { it.title })
    }

    @Test fun foldingTwiceChangesNothing() {
        val once = byCountryRuns(channelSections(live, GroupMode.Provider, "en"), "en").first
        assertEquals(once.map { it.title }, byCountryRuns(once, "en").first.map { it.title })
    }
}
