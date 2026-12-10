package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

/** Xtream providers name the country only in their categories, if at all. */
class GroupCountryTest {
    private fun channels(group: String, count: Int) =
        (1..count).map { Channel(id = "$group $it", name = "Channel $it", url = "http://x/$group/$it", group = group) }

    @Test fun aCategoryNamingACountryPlacesItsChannels() {
        val live = channels("ViP ⚡ JORDAN", 5) + channels("السعودية ➤ Saudi Arabia", 5) + channels("الأردن ➤ Jordan", 2) + channels("OSN", 2)
        val sections = channelSections(live, GroupMode.Country, "en")
        assertEquals(mapOf("__country:JO" to 7, "__country:SA" to 5, "__country:zz" to 2), sections.associate { it.token to it.channels.size })
    }

    @Test fun aPlaylistWithoutCountriesShowsItsCategories() {
        val live = channels("ViP ⚡ AMAZON PRIME", 10) + channels("بي ان سبورت ➤ beIN SD", 10) + channels("VIP ⚡ JORDAN", 1)
        val sections = channelSections(live, GroupMode.Country, "en")
        assertEquals(listOf("beIN SD", "Amazon Prime", "Jordan"), sections.map { it.title })
    }

    @Test fun wordsInsideOtherWordsAreNoCountry() {
        val live = channels("Indian Movies", 1) + channels("Abd Al Basit", 1) + channels("France", 3)
        val sections = channelSections(live, GroupMode.Country, "en")
        assertEquals(mapOf("__country:FR" to 3, "__country:zz" to 2), sections.associate { it.token to it.channels.size })
    }

    @Test fun aCodeLearntFromTheCategoriesThatNameTheCountry() {
        val cats = listOf("DE ⚡ Germany™️", "DE ⚡ Sky Sport™️", "BG ⚡ Belgium ™️", "BG ⚡ Bulgaria", "RU ⚡ Кино ™️", "RU ⚡ Спорт ™️", "WS ⚡ World Sport ™️", "İN ⚡ india", "İN ⚡ Sport")
        val found = categoryCountries(cats)
        assertEquals(setOf("DE"), found["DE ⚡ Sky Sport™️"])
        assertEquals(setOf("BE"), found["BG ⚡ Belgium ™️"])
        assertEquals(setOf("BG"), found["BG ⚡ Bulgaria"])
        assertEquals(setOf("RU"), found["RU ⚡ Кино ™️"])
        assertEquals(emptySet<String>(), found["WS ⚡ World Sport ™️"])
        assertEquals(setOf("IN"), found["İN ⚡ Sport"])
    }
    @Test fun classifierAliasesPlaceCountriesNotKnownToTheLegacyNameTable() {
        val sections = channelSections(channels("Afagnstan", 2), GroupMode.Country, "en")
        assertEquals(listOf("__country:AF"), sections.map { it.token })
    }

    @Test fun recognizedProvidersArePrioritizedBeforeRegionsAndCountries() {
        val live = channels("Unknown News", 1) + channels("Egypt", 1) + channels("Gulf", 1) +
            channels("Netflix", 1) + channels("beIN Sports", 1) + channels("OSN", 1)
        val sections = channelSections(live, GroupMode.Provider, "en")
        assertEquals(
            listOf("beIN Sports", "OSN", "Netflix", "Gulf", "Egypt", "Unknown News"),
            sections.map { it.title }
        )
    }

}
