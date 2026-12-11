package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

/** "Enhanced": packages of no country first and whole, countries with their own packages, the rest last. */
class EnhancedGroupingTest {
    private fun channel(group: String) = Channel(id = group, name = "x", url = "http://x/$group", group = group)

    private val live = listOf(
        "VİP ⚡ BEIN SPORTS HD", "VİP ⚡ OSN", "VİP ⚡ BEIN SPORTS SD", "اخبار ➤ News",
        "DE ⚡ Germany™️", "DE ⚡ Sky Sport", "DE ⚡ Sky CInema", "مصر ➤ Egypt"
    ).map { channel(it) }

    private val folded = byPackage(channelSections(live, GroupMode.Enhanced, "en"))
    private val list = folded.first
    private val heads = folded.second

    @Test fun packagesOfNoCountryComeFirstAndStayTogether() {
        assertEquals(
            listOf("VİP ⚡ BEIN SPORTS HD", "VİP ⚡ BEIN SPORTS SD", "VİP ⚡ OSN"),
            list.take(3).map { it.token }
        )
        assertEquals("beIN", heads["VİP ⚡ BEIN SPORTS HD"])
    }

    @Test fun aCountrysPackageSitsUnderTheCountryAndIsCountedInIt() {
        val germany = list.indexOfFirst { it.token == "__country:DE" }
        assertEquals(3, list[germany].channels.size)
        assertEquals("__country:DE:sky", list[germany + 1].token)
        assertEquals(2, list[germany + 1].channels.size)
        assertEquals("DE", list[germany + 1].within)
    }

    @Test fun theRestIsLastUnderOther() {
        assertEquals("اخبار ➤ News", list.last().token)
        assertEquals("Other", heads["اخبار ➤ News"])
        assertEquals("Other", regionsOf(list, heads)["اخبار ➤ News"])
    }

    @Test fun closedListShowsHeadingsAndSinglePackages() {
        val shown = shownSections(list, heads, regionsOf(list, heads), null).map { it.token }
        assertEquals("VİP ⚡ BEIN SPORTS HD", shown.first())
        assertEquals(false, "VİP ⚡ BEIN SPORTS SD" in shown)
        assertEquals(true, "VİP ⚡ OSN" in shown)
        assertEquals(false, "__country:DE:sky" in shown)
    }
}
