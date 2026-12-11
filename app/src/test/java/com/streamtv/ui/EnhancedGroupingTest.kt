package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

/** "Enhanced": packages of no country first and whole, countries with their own packages, the rest last. */
class EnhancedGroupingTest {
    private fun channel(group: String) = Channel(id = group, name = "x", url = "http://x/$group", group = group)
    private fun named(group: String, name: String) = Channel(id = "$group $name", name = name, url = "http://x", group = group)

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
        // Both bein sections are sports, so the package reads "Bein Sports" (owner, 11 Dec).
        assertEquals("Bein Sports", heads["VİP ⚡ BEIN SPORTS HD"])
    }

    /** A bare "bein" group whose channels are sports channels reads "Bein Sports" (owner, 11 Dec). */
    @Test fun bareBeinWithSportsChannelsReadsBeinSports() {
        val live = listOf(
            named("beIN", "beIN Sports 1"), named("beIN", "beIN Sports 2"),
            named("beIN HD", "beIN Sports 3 HD"), named("beIN HD", "beIN Sports 4 HD")
        )
        val sections = channelSections(live, GroupMode.Enhanced, "en")
        assertEquals(listOf("Bein Sports", "Bein Sports HD"), sections.map { it.title })
        assertEquals("Bein Sports", byPackage(sections).second.values.first())
        // Provider mode is as before: the bare group still reads "Bein" there.
        assertEquals(listOf("Bein", "Bein HD"), channelSections(live, GroupMode.Provider, "en").map { it.title })
    }

    /** A bare "bein" group with other channels inside keeps the brand name. */
    @Test fun bareBeinWithOtherChannelsStaysBein() {
        val live = listOf(
            named("beIN", "beIN Movies 1"), named("beIN", "beIN Drama 1"),
            named("beIN HD", "beIN Movies 2 HD"), named("beIN HD", "beIN Series 1 HD")
        )
        val sections = channelSections(live, GroupMode.Enhanced, "en")
        assertEquals(listOf("Bein", "Bein HD"), sections.map { it.title })
        assertEquals("Bein", byPackage(sections).second.values.first())
    }

    /** A package mixing sports and other bein sections keeps the brand name as its heading. */
    @Test fun mixedSportsAndEntertainmentKeepsBeinHeading() {
        val live = listOf(
            named("beIN Sports HD", "beIN Sports 1 HD"), named("beIN Sports HD", "beIN Sports 2 HD"),
            named("beIN Entertainment", "beIN Drama 1"), named("beIN Entertainment", "beIN Movies 1")
        )
        val folded = byPackage(channelSections(live, GroupMode.Enhanced, "en"))
        assertEquals("Bein", folded.second.values.first())
    }

    /** The owner writes it "Bein Sports": every provider spelling of it folds under that one name. */
    @Test fun beinIsRecognisedHoweverTheProviderSpellsIt() {
        val variants = listOf(
            "VİP ⚡ BEIN SPORTS HD", "beIN Sports SD", "بي ان سبورت ➤ beIN 4K", "BeinSports News", "BEINSPORTS XTRA"
        ).map { channel(it) }
        val folded = byPackage(channelSections(variants, GroupMode.Enhanced, "en"))
        assertEquals(listOf("Bein"), folded.second.values.distinct())
        assertEquals(5, folded.first.size)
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

    /** A big playlist (500 groups, 10 channels each) still groups the same way in Enhanced. */
    @Test fun aBigPlaylistStillGroupsInEnhanced() {
        val channels = (0 until 500).flatMap { g ->
            val group = if (g % 10 == 0) "VİP ⚡ BEIN SPORTS $g" else if (g % 5 == 0) "DE ⚡ Germany $g" else "Group $g"
            (0 until 10).map { i -> Channel(id = "c$g-$i", name = "x", url = "http://x/$g/$i", group = group) }
        }
        val sections = channelSections(channels, GroupMode.Enhanced, "en")
        assertEquals(5000, sections.sumOf { it.channels.size })
        val folded = byPackage(sections)
        assertEquals("Bein Sports", folded.second["VİP ⚡ BEIN SPORTS 0"])
        assertEquals(setOf("Bein Sports", "Europe", "Other"), folded.second.values.toSet())
    }
}
