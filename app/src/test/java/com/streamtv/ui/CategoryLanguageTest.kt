package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** The language of a provider's film or series list (owner, 8 Dec: Movies and Series by language). */
class CategoryLanguageTest {
    @Test fun fromTheListName() {
        assertEquals("ar", categoryLanguage("أفلام عربية كوميدي", emptyList()))
        assertEquals("ar", categoryLanguage("أفلام عادل إمام", listOf("الإرهابي", "عريس من جهة أمنية")))
        assertEquals("ar", categoryLanguage("مسلسلات تركية مدبلجة", emptyList()))
        assertEquals("tr", categoryLanguage("مسلسلات تركية مترجمة", emptyList()))
        assertEquals("tr", categoryLanguage("Turkish Series", emptyList()))
        assertEquals("fr", categoryLanguage("FR | Films", emptyList()))
        assertEquals("en", categoryLanguage("EN | Action", emptyList()))
        assertEquals("en", categoryLanguage("أفلام أجنبية", emptyList()))
        assertEquals("hi", categoryLanguage("Bollywood", emptyList()))
        assertEquals("ar", categoryLanguage("Egypt Movies", emptyList()))
    }

    @Test fun fromTheTitlesLetters() {
        assertEquals("ar", categoryLanguage("Netflix", listOf("الهيبة", "رشاش", "Paranormal")))
        assertEquals("en", categoryLanguage("Action", listOf("Heat", "Ronin", "Collateral")))
        assertEquals(null, categoryLanguage("Mix", listOf("Heat", "الهيبة")))
    }
}
