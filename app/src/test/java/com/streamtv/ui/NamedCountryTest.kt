package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** By country, a channel is where its name says it is for, not where its company is (owner, 22 Dec). */
class NamedCountryTest {
    private fun channel(name: String, id: String, group: String = "General") = Channel(id = id, name = name, url = "http://x/$id", group = group)

    /** The country code each channel is filed under, by name. */
    private fun placed(vararg live: Channel, language: String = "en"): Map<String, String> =
        channelSections(live.toList(), GroupMode.Country, language)
            .flatMap { section -> section.channels.map { it.name to section.token.removePrefix("__country:") } }.toMap()

    @Test fun theNameWinsOverTheCompanysCountry() {
        val expected = mapOf(
            channel("MBC Masr", "MBCMasr.sa") to "EG", channel("MBC Masr Drama (1080p)", "MBCMasrDrama.sa") to "EG",
            channel("MBC Iraq", "MBCIraq.sa") to "IQ", channel("MBC 1", "MBC1.sa") to "SA",
            channel("AMC Hungary", "AMCHungary.uk") to "HU", channel("BBC Earth Czechia", "BBCEarth.uk@Czechia") to "CZ",
            channel("Cartoon Network Germany", "CartoonNetwork.uk@Germany") to "DE", channel("Cartoon Network Turkiye", "CartoonNetwork.uk@Turkiye") to "TR",
            channel("RT France", "RTFrance.ru") to "FR", channel("BBC Four", "BBCFour.uk") to "GB"
        )
        assertEquals(expected.entries.associate { it.key.name to it.value }, placed(*expected.keys.toTypedArray()))
    }

    /** Kosovo's code is not in the official list of countries: its channels were under "Other" (owner's photo, 2 Jan). */
    @Test fun kosovoIsACountryOfEurope() {
        assertEquals(mapOf("KTV" to "XK", "T7" to "XK"), placed(channel("KTV", "KTV.xk"), channel("T7", "T7.xk@SD")))
        assertEquals("Europe", regionOf("XK"))
    }

    @Test fun theUsualSpellingsAreKnown() {
        assertEquals("EG", namedCountry("ام بي سي مصر"))
        assertEquals("CZ", namedCountry("AXN Czech Republic"))
        assertEquals("BG", namedCountry("AMC Bulgary"))
        assertEquals("TR", namedCountry("Eurosport Türkiye"))
        assertEquals("SS", namedCountry("South Sudan TV"))
        assertEquals("GB", namedCountry("BBC One Northern Ireland HD"))
    }

    /** No guessing: two countries, or a word that is often something else, leave it to the rest. */
    @Test fun anUnclearNameDecidesNothing() {
        assertNull(namedCountry("TV5 Monde France Belgique Suisse"))
        assertNull(namedCountry("Georgia Public Broadcasting"))
        assertNull(namedCountry("New England Sports Network"))
        assertNull(namedCountry("Indiana Sports"))
        assertEquals("CN", namedCountry("Inner Mongolia Football"))
        assertNull(namedCountry("Channel 1"))
        assertEquals("US", placed(channel("Georgia Public Broadcasting", "GPB.us"))["Georgia Public Broadcasting"])
    }

    private val abroad = arrayOf(
        channel("DW Arabic", "DW.de@Arabic"), channel("BBC Arabic", "BBCArabic.uk"), channel("France 24 Arabic", "France24.fr@Arabic"),
        channel("TRT Arabi", "TRTArabi.tr"), channel("Alhurra", "Alhurra.us")
    )

    @Test fun arabicChannelsOfForeignCompaniesHaveTheirOwnEntry() {
        val rest = arrayOf(
            channel("Alhurra Iraq", "AlhurraIraq.us") to "IQ", channel("Sky News Arabia", "SkyNewsArabia.ae") to "AE",
            channel("DW Deutsch", "DW.de") to "DE", channel("France 24", "France24.fr") to "FR", channel("France 24 English", "France24.fr@English") to "FR",
            channel("BabyFirst", "BabyFirst.us") to "US"
        )
        assertEquals(abroad.associate { it.name to ArabicAbroad } + rest.associate { it.first.name to it.second },
            placed(*abroad, *rest.map { it.first }.toTypedArray()))
    }

    /** First among the Arab countries, which come after the app's own language as before. */
    @Test fun itComesFirstAmongTheArabCountries() {
        val live = listOf(channel("DW Arabic", "DW.de@Arabic"), channel("MBC 1", "MBC1.sa"), channel("MBC 2", "MBC2.sa"), channel("ON E", "ONE.eg"), channel("TF1", "TF1.fr"), channel("ZDF", "ZDF.de"))
        val (list, heads) = byRegion(channelSections(live, GroupMode.Country, "fr"))
        assertEquals(listOf("FR", "DE", ArabicAbroad, "SA", "EG"), list.map { it.flag })
        assertEquals("Arab countries", heads["__country:$ArabicAbroad"])
        // An order saved before it existed puts it last; it still goes to the front of its region.
        val saved = list.filter { it.flag != ArabicAbroad } + list.filter { it.flag == ArabicAbroad }
        assertEquals(listOf("FR", "DE", ArabicAbroad, "SA", "EG"), arabicAbroadFirst(saved).map { it.flag })
    }
}
