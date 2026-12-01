package com.streamtv.ui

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
}
