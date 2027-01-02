package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RegionTest {
    private fun country(code: String) = ChannelSection("__country:$code", code, emptyList(), flag = code)
    private val other = ChannelSection("__country:other", "Other", emptyList())

    @Test fun countriesHaveTheirRegion() {
        assertEquals("Arab countries", regionOf("lb"))
        assertEquals("Europe", regionOf("GB"))
        assertEquals("Americas", regionOf("BR"))
        assertEquals("Asia", regionOf("IN"))
        assertEquals("Africa", regionOf("NG"))
        assertEquals("Oceania", regionOf("AU"))
        assertNull(regionOf(null))
    }

    // Western Sahara sat alone under "More countries" (owner, 12 Dec): every country has its region.
    @Test fun everyCountryHasARegion() {
        assertEquals("Arab countries", regionOf("EH"))
        assertEquals(emptyList<String>(), java.util.Locale.getISOCountries().filter { it != "AQ" && regionOf(it) == null })
    }

    @Test fun regionsFollowTheirFirstCountryAndKeepTheOrderWithin() {
        val (list, heads) = byRegion(listOf(country("GB"), country("SA"), country("FR"), country("EG"), other))
        assertEquals(listOf("GB", "FR", "SA", "EG", "Other"), list.map { it.title })
        assertEquals(mapOf("__country:GB" to "Europe", "__country:SA" to "Arab countries"), heads)
    }

    @Test fun onlyTheOpenRegionShowsItsCountries() {
        val (list, heads) = byRegion(listOf(country("GB"), country("SA"), country("FR"), country("EG"), other))
        val regions = regionsOf(list, heads)
        assertEquals("Arab countries", regions["__country:EG"])
        // An open region shows only its own countries (its first one carries the heading).
        assertEquals(listOf("SA", "EG"), shownSections(list, heads, regions, "Arab countries").map { it.title })
        // None open: one heading per region, then "Other".
        assertEquals(listOf("GB", "SA", "Other"), shownSections(list, heads, regions, null).map { it.title })
        assertEquals(listOf("GB", "SA", "Other"), shownSections(list, heads, regions, "").map { it.title })
    }

    // Back from the tiles with the chosen country in a closed region: the region must open, even
    // for its first country, which a closed region still lists, but only as the region's heading.
    @Test fun aChosenCountryInAClosedRegionOpensItForBack() {
        val (list, heads) = byRegion(listOf(country("GB"), country("SA"), country("FR"), country("EG"), other))
        val regions = regionsOf(list, heads)
        assertEquals("Arab countries", regionToReveal("__country:SA", regions, ""))
        assertEquals("Arab countries", regionToReveal("__country:EG", regions, null))
        assertEquals("Arab countries", regionToReveal("__country:EG", regions, "Europe"))
        assertNull(regionToReveal("__country:SA", regions, "Arab countries"))
        assertNull(regionToReveal("__country:other", regions, ""))
    }

    @Test fun longCountryNamesAreShort() {
        assertEquals("السعودية", countryName("SA", java.util.Locale("ar")))
        assertEquals("الإمارات", countryName("AE", java.util.Locale("ar")))
        assertEquals("UAE", countryName("AE", java.util.Locale.ENGLISH))
        assertEquals("France", countryName("FR", java.util.Locale.ENGLISH))
    }

    @Test fun unknownCountriesGoTogetherBeforeOther() {
        val (list, heads) = byRegion(listOf(country("ZZ"), country("SA"), other))
        assertEquals(listOf("SA", "ZZ", "Other"), list.map { it.title })
        assertEquals("More countries", heads["__country:ZZ"])
    }

    private fun language(code: String) = ChannelSection("__lang:$code", code, emptyList())

    @Test fun languagesPastTheFirstTenFoldUnderOneHeading() {
        val all = (1..14).map { language("l$it") } + language("zz")
        val (list, heads) = foldLanguages(all)
        assertEquals(mapOf("__lang:l11" to "More languages"), heads)
        val regions = regionsOf(list, heads)
        val closed = shownSections(list, heads, regions, null).map { it.title }
        assertEquals((1..11).map { "l$it" } + "zz", closed)
        val open = shownSections(list, heads, regions, "More languages").map { it.title }
        assertEquals(listOf("l11", "l12", "l13", "l14"), open)
    }

    /** One with a hundred channels or more keeps a row of its own, past the tenth too, in its place by size (owner, 2 Jan). */
    @Test fun aLanguageOfAHundredChannelsIsNotFolded() {
        fun sized(code: String, count: Int) = ChannelSection("__lang:$code", code, List(count) { Channel("$code$it", "$code $it", "http://x/$code$it") })
        val all = (1..10).map { sized("l$it", 200) } + sized("l11", 150) + sized("l12", 100) + sized("l13", 99) + sized("l14", 3) + sized("zz", 500)
        val (list, heads) = foldLanguages(all)
        assertEquals(all.map { it.title }, list.map { it.title })
        assertEquals(mapOf("__lang:l13" to "More languages"), heads)
        // Moved by the viewer behind a small one, it still comes before the heading.
        val moved = (1..10).map { sized("l$it", 200) } + sized("l13", 99) + sized("l14", 3) + sized("l12", 100)
        assertEquals(listOf("l12", "l13", "l14"), foldLanguages(moved).first.drop(10).map { it.title })
    }

    @Test fun fewLanguagesDoNotFold() {
        val all = (1..11).map { language("l$it") }
        assertEquals(emptyMap<String, String>(), foldLanguages(all).second)
    }

    // Moving India to the top of Asia had moved all of Asia to the top of the list; a region now
    // moves as one block, and a country only within its region.
    @Test fun aRegionMovesAsOneBlock() {
        val list = listOf("eg", "sa", "in", "jp", "fr", "zz").map { ChannelSection("__country:$it", it, emptyList()) }
        val regions = mapOf("__country:eg" to "Arab", "__country:sa" to "Arab", "__country:in" to "Asia", "__country:jp" to "Asia", "__country:fr" to "Europe")
        assertEquals(listOf("in", "jp", "eg", "sa", "fr", "zz"), moveRegion(list, "Asia", -1, regions).map { it.title })
        assertEquals(listOf("eg", "sa", "fr", "in", "jp", "zz"), moveRegion(list, "Asia", 1, regions).map { it.title })
        // Never past the entries outside any region ("Other" stays last).
        assertEquals(list, moveRegion(list, "Europe", 1, regions))
        assertEquals(true, sameRegion("__country:in", "__country:jp", regions))
        assertEquals(false, sameRegion("__country:sa", "__country:in", regions))
    }
}
