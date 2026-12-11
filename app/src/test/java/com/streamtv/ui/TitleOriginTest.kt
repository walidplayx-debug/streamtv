package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

class TitleOriginTest {
    private fun show(name: String, group: String) = Channel("id:$name", name, "show://$name", group = group)
    private fun origin(name: String, group: String) = TitleOrigins.of(show(name, group))

    @Test fun categoryWordsInEitherLanguage() {
        assertEquals("Arabic", origin("احلى نصيب", "شاهد عربية – SH Arabic"))
        assertEquals("Arabic", origin("باب الحارة", "مسلسلات سورية - Syrian "))
        assertEquals("Arabic", origin("x", "Egyptian"))
        assertEquals("Turkish", origin("قيامة أرطغرل", "مسلسلات تركية – Turkish"))
        assertEquals("Turkish", origin("x", "يعرض الآن تركي – TR Sub"))
        assertEquals("Foreign", origin("x", "مسلسلات أجنبية - Foreign Series"))
        assertEquals("Asian", origin("x", "كورية - Korean "))
        assertEquals("Dubbed", origin("x", "مدبلجة - Dubbed "))
        assertEquals("Kids & anime", origin("x", "يعرض الآن أنمي – Anime Now"))
        assertEquals("Shows", origin("x", "برامج و مسابقات تلفزيونية "))
    }

    @Test fun podcastsAreShows() {
        assertEquals("Shows", origin("x", "Podcasts – بودكاست"))
        assertEquals("Shows", origin("x", "بودكاست عربي"))
    }

    @Test fun anArabActorsListIsArabic() {
        assertEquals("Arabic", origin("El Erhabi", "Adel Imam"))
        assertEquals("Arabic", origin("Keda Reda", "Ahmed Helmy"))
        assertEquals("Foreign", origin("Top Gun", "Tom Cruise"))
    }

    @Test fun kidsAndShowsComeBeforeTheCountry() {
        assertEquals("Kids & anime", origin("x", "شاهد أطفال – SH Kids"))
        assertEquals("Shows", origin("x", "مطبخ رمضان 2026 – Cooking 26"))
    }

    @Test fun `tr and dub count only as whole words`() {
        assertEquals("Foreign", origin("Monk", "Street drama"))
        assertEquals("Foreign", origin("Doubt", "Dublin stories"))
    }

    @Test fun aCategoryThatSaysNothingGoesByTheTitlesScript() {
        assertEquals("Foreign", origin("Monk", "نتفلكس دراما – NF Drama"))
        assertEquals("Arabic", origin("طاش ما طاش", "مسلسلات او اس ان – OSN Series"))
    }

    @Test fun originsKeepTheirFixedOrder() {
        val titles = listOf(show("Monk", "NF"), show("أ", "خليجية - Gulf"), show("b", "Turkish"))
        assertEquals(listOf("Arabic", "Turkish", "Foreign"), TitleOrigins.group(titles).keys.toList())
    }
}
