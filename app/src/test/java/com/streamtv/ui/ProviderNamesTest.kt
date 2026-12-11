package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

/** Names as an Xtream provider gives them (from the owner's TV, December 2026). */
class ProviderNamesTest {
    private fun channel(name: String, group: String, logo: String? = null) =
        Channel(id = name, name = name, url = "http://x/$name", logo = logo, group = group)

    @Test fun twoHalvesShowTheOneInTheAppLanguage() {
        assertEquals("SHAHID SPORT", tidyName("شاهد الرياضية ➤ SHAHID SPORT", "en"))
        assertEquals("شاهد الرياضية", tidyName("شاهد الرياضية ➤ SHAHID SPORT", "ar"))
        assertEquals("MBC", tidyName("ام بي سي ➤ MBC", "fr"))
    }

    @Test fun packageTagsAndSymbolsGo() {
        assertEquals("Cinema Star's", tidyName("VIP ⚡ Cinema Star's", "en"))
        assertEquals("JORDAN", tidyName("ViP ⚡ JORDAN", "ar"))
        assertEquals("BEIN Animal Planet HD", tidyName("Vip: BEIN Animal Planet HD", "en"))
        assertEquals("bein", tidyName("vip🫤bein", "en"))
        // A name that is only decoration stays as it was.
        assertEquals("VIP", tidyName("VIP", "en"))
        // "VIP" inside a word is part of the name.
        assertEquals("Vipers TV", tidyName("Vipers TV", "en"))
    }

    @Test fun shortTagsInFrontGoButNeverTheWholeName() {
        assertEquals("سعد الغامدي", tidyName("Qu: سعد الغامدي", "en"))
        assertEquals("MBC 1", tidyName("AR | MBC 1", "ar"))
        assertEquals("MR BEAN HD", tidyName("KD | MR BEAN HD", "en"))
        assertEquals("OSN Discovery ID (mav) HD", tidyName("[osn] OSN Discovery ID (mav) HD", "en"))
        assertEquals("192 TV HD", tidyName("[nl] 192 TV HD", "en"))
        // What is left must say something: "MBC : 1 4K" keeps "MBC".
        assertEquals("MBC 1 4K", tidyName("MBC : 1 4K", "en"))
    }

    @Test fun providerLettering() {
        // Turkish capital İ, small capitals, superscripts, ™, invisible marks.
        assertEquals("Cinema Star's", tidyName("VİP ⚡ Cinema Star's ", "en"))
        assertEquals("TRT SPOR RAW HD", tidyName("TRT SPOR ʀᴀᴡ HD", "en"))
        assertEquals("Exxen Sports 1 HD", tidyName("Exxen Sports 1 ʜᴅ HD", "en"))
        assertEquals("DE Germany", tidyName("DE ⚡ Germany™️", "en"))
        assertEquals("Nickelodeon", tidyName("نيكلودين VIP ➤ Nickelodeon VIP", "en"))
        assertEquals("نيكلودين", tidyName("نيكلودين VIP ➤ Nickelodeon VIP", "ar"))
        assertEquals("SUNRISE", tidyName("الشروق ➢  SUNRISE", "en"))
        assertEquals("MBC", tidyName("ام بي سي\u200F ➤ MBC\u00A0", "en"))
    }

    @Test fun sectionsThatWouldReadTheSameKeepTheirOtherHalf() {
        val names = listOf("بي ان سبورت ➤ beIN SD", "بي ان سبورت ➤ beIN HD", "اخبار ➤ News")
        assertEquals(listOf("Bein SD", "Bein HD", "اخبار"), sectionTitles(names, "ar"))
        assertEquals(listOf("Bein SD", "Bein HD", "News"), sectionTitles(names, "en"))
        // True duplicates stay in the app's language rather than mixing both.
        assertEquals(listOf("MBC", "MBC"), sectionTitles(listOf("ام بي سي ➤ MBC", "ام بي سي  ➤ MBC VIP"), "en"))
    }

    @Test fun wordsTheWholeCategoryStartsWithAreLeftOffTheTiles() {
        val bein = listOf("Vip: BEIN Animal Planet HD", "BEIN Drama 1", "BEIN Movies 1", "Vip: BEIN BOX 1", "Vip: BEIN BOX 2")
            .map { channel(it, "بي ان سبورت ➤ B") }
        assertEquals(listOf("Animal Planet HD", "Drama 1", "Movies 1", "BOX 1", "BOX 2"), bein.map { tileNames(bein, "en")[it.key] })

        val quran = listOf("Qu: سعد الغامدي", "Qu: محمد ايوب", "Qu: المنشاوي").map { channel(it, "إسلامي ➤ Islamic") }
        assertEquals(listOf("سعد الغامدي", "محمد ايوب", "المنشاوي"), quran.map { tileNames(quran, "ar")[it.key] })
    }

    @Test fun aTileNameIsNeverABareNumber() {
        val alwan = listOf("Alwan Sport 1 HD", "Alwan Sport 1 SD", "Alwan Sport 2 HD", "Alwan Sport 3 HD").map { channel(it, "Alwan") }
        assertEquals(listOf("Sport 1 HD", "Sport 1 SD", "Sport 2 HD", "Sport 3 HD"), alwan.map { tileNames(alwan, "en")[it.key] })
        val bein2 = listOf("(ar) BEIN Sport 2 A HD", "(ar) BEIN Sport 2 B HD", "(ar) BEIN Sport 2 C HD").map { channel(it, "beIN 2") }
        assertEquals(listOf("Sport 2 A HD", "Sport 2 B HD", "Sport 2 C HD"), bein2.map { tileNames(bein2, "en")[it.key] })
    }

    @Test fun aMixedCategoryKeepsItsNames() {
        val news = listOf("Al Jazeera", "BBC News", "Sky News Arabia", "France 24").map { channel(it, "News") }
        assertEquals(news.map { it.name }, news.map { tileNames(news, "en")[it.key] })
    }

    @Test fun aFamilyUnderOneLogoShowsOnlyWhatTellsItsChannelsApart() {
        val alwan = listOf("Sport 1 HD", "Sport 1 SD", "Sport 2 HD").map { channel(it, "Alwan", logo = "http://logo/alwan.png") }
        val labels = distinguishingLabels(alwan)
        assertEquals(listOf("1", "1", "2"), alwan.map { labels[it.key] })
        val dw = listOf("DW Arabic", "DW English").map { channel(it, "News", logo = "http://logo/dw.png") }
        assertEquals(listOf("Arabic", "English"), dw.map { distinguishingLabels(dw)[it.key] })
        // beIN: nine SPORTS and nine Xtra under one logo; on the tile "Sports" goes too.
        val bein = (1..9).map { "beIN SPORTS $it 1080" } + (1..9).map { "beIN Xtra $it" } + listOf("beIN Sports News")
        val family = bein.map { channel(it, "beIN", logo = "http://logo/bein.png") }
        val shown = distinguishingLabels(family).let { l -> family.map { sportLabelText(l[it.key]!!) } }
        assertEquals("7", shown[6]); assertEquals("Xtra 7", shown[15]); assertEquals("News", shown[18])
    }

    @Test fun aPictureSizeIsNeverTheLabelTheQualityTagSaysIt() {
        // Owner, 6 Dec: "HBO 576p" showed "576p" under the logo next to its SD tag.
        val hbo = listOf("HBO HD", "HBO Taiwan", "HBO 576p", "HBO (240p)").map { channel(it, "Movies", logo = "http://logo/hbo.png") }
        val labels = distinguishingLabels(hbo)
        assertEquals(listOf(null, "Taiwan", null, null), hbo.map { labels[it.key] })
    }

    @Test fun whatTellsSiblingsApartMayBeInBrackets() {
        // One arte logo picked for all: only the brackets differ, and the tiles had no label.
        // The owner's three: "Germany" in two of them is not the family's, and a [tag] never shows.
        val arte = listOf("arte (France)", "arte (Germany) HD", "arte (Germany) [Geo-blocked]").map { channel(it, "France", logo = "http://logo/arte.png") }
        assertEquals(listOf("France", "Germany", "Germany"), arte.map { distinguishingLabels(arte)[it.key] })
        // Any word some siblings share still tells them from the rest, in brackets or not.
        val sky = listOf("Sky Sport Germany", "Sky Sport Germany 2", "Sky Sport Austria").map { channel(it, "DE", logo = "http://logo/sky.png") }
        assertEquals(listOf("Germany", "Germany 2", "Austria"), sky.map { distinguishingLabels(sky)[it.key] })
        // A tag in square brackets stays out.
        val swim = listOf("Adult Swim West [Geo-blocked]", "Adult Swim East").map { channel(it, "US", logo = "http://logo/as.png") }
        assertEquals(listOf("West", "East"), swim.map { distinguishingLabels(swim)[it.key] })
    }

    @Test fun theQualityBadgeShowsOnlyWhenAChannelComesInTwoQualities() {
        // Two versions of one channel, whatever their logos: the HD one gets the badge.
        val arte = listOf(channel("arte (Germany) HD", "DE", logo = "http://logo/a.png"), channel("arte (Germany) [Geo-blocked]", "DE", logo = "http://logo/b.png"))
        assertEquals(listOf("HD", null), arte.map { qualityBadges(arte)[it.key] })
        // One version only: no badge, even when its name says HD.
        val alone = listOf(channel("Arte HD", "DE"), channel("ZDF FHD", "DE"))
        assertEquals(emptyMap<String, String>(), qualityBadges(alone))
        // The ways providers write it: FHD is HD, UHD is 4K.
        val zdf = listOf(channel("ZDF FHD", "DE"), channel("ZDF UHD", "DE"), channel("ZDF SD", "DE"))
        assertEquals(listOf("HD", "4K", "SD"), zdf.map { qualityBadges(zdf)[it.key] })
    }

    @Test fun aSportsLabelLeavesOutWhatTheLogoSaysAndPictureSizes() {
        assertEquals("HD1", sportLabelText("Sports HD1 1080"))
        assertEquals("SD4", sportLabelText("Sport SD4"))
        assertEquals("English 1", sportLabelText("720 English 1"))
        assertEquals("Xtra SD1", sportLabelText("Xtra SD1"))
        assertEquals("6", sportLabelText("SPORTS 6"))
        assertEquals("Sports", sportLabelText("Sports"))
    }

    @Test fun theCategorysOwnCountryInFrontOfANameGoesOffTheTile() {
        val tunisia = listOf("[tun] Tunisia NAT 2 HD", "[tun] Tunisia Hannibal HD", "Almostkella").map { channel(it, "تونس ➤ Tunisia") }
        assertEquals(listOf("NAT 2 HD", "Hannibal HD", "Almostkella"), tunisia.map { tileNames(tunisia, "en")[it.key] })
        // Another country, or a category of none, keeps it: "Saudi Quran" next to "Misr Quran".
        val quran = listOf("Saudi Quran HD", "MISR Quran Kareem HD", "Sunnah HD").map { channel(it, "إسلامي ➤ Islamic") }
        assertEquals("Saudi Quran HD", tileNames(quran, "en")[quran[0].key])
    }

    /** A list left half-way stops at its next group instead of running to the end (owner, 8 Dec). */
    @Test fun nameWorkStopsWhenNoLongerWanted() {
        val list = (1..30).map { channel("Channel $it", "Group ${it % 3}") }
        var groups = 0
        val stopped = runCatching { tileNames(list, "en") { if (++groups == 2) throw java.util.concurrent.CancellationException() } }
        assertEquals(true, stopped.exceptionOrNull() is java.util.concurrent.CancellationException)
        assertEquals(2, groups)
    }

    /** Owner, 8 Dec: "BEIN SPORTS HD" reads "Bein Sports HD"; quality marks and short names stay in capitals. */
    @Test fun listNamesInCapitalsGetOnlyTheirFirstLetterLarge() {
        assertEquals("Bein Sports HD", sectionCase("BEIN SPORTS HD"))
        assertEquals("Bein Sports HD", sectionCase("beIN Sports HD"))
        assertEquals("Bein SD", sectionCase("beIN SD"))
        assertEquals("Bein Entertainment", sectionCase("BEIN ENTERTAINMENT"))
        assertEquals("Bein Sports 4k", sectionCase("BEIN SPORTS 4k"))
        assertEquals("Bein Sports FHD", sectionCase("BEIN SPORTS FHD"))
        assertEquals("EL 8 Sports", sectionCase("EL 8 SPORTS"))
        assertEquals("MBC", sectionCase("MBC"))
        assertEquals("Al Kass Sport", sectionCase("Al KASS SPORT"))
        assertEquals("مسلسلات مصرية", sectionCase("مسلسلات مصرية"))
        assertEquals("Shahid Original", sectionCase("Shahid Original"))
    }
}
