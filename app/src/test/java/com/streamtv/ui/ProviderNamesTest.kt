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

    @Test fun aShortTagIsNotAnEnglishHalf() {
        assertEquals("Qu: سعد الغامدي", tidyName("Qu: سعد الغامدي", "en"))
        assertEquals("AR | MBC 1", tidyName("AR | MBC 1", "ar"))
    }

    @Test fun sectionsThatWouldReadTheSameKeepTheirOtherHalf() {
        val names = listOf("بي ان سبورت ➤ beIN SD", "بي ان سبورت ➤ beIN HD", "اخبار ➤ News")
        assertEquals(listOf("beIN SD", "beIN HD", "اخبار"), sectionTitles(names, "ar"))
        assertEquals(listOf("beIN SD", "beIN HD", "News"), sectionTitles(names, "en"))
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
    }

    @Test fun aMixedCategoryKeepsItsNames() {
        val news = listOf("Al Jazeera", "BBC News", "Sky News Arabia", "France 24").map { channel(it, "News") }
        assertEquals(news.map { it.name }, news.map { tileNames(news, "en")[it.key] })
    }

    @Test fun aSharedLogoLabelSaysMoreThanANumber() {
        val alwan = listOf("Sport 1 HD", "Sport 1 SD", "Sport 2 HD").map { channel(it, "Alwan", logo = "http://logo/alwan.png") }
        val labels = distinguishingLabels(alwan)
        assertEquals(listOf("Sport 1", "Sport 1", "Sport 2"), alwan.map { labels[it.key] })
        // Words that do tell them apart are still enough on their own.
        val dw = listOf("DW Arabic", "DW English").map { channel(it, "News", logo = "http://logo/dw.png") }
        assertEquals(listOf("Arabic", "English"), dw.map { distinguishingLabels(dw)[it.key] })
    }
}
