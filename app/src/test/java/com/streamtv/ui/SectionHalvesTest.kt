package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** Movies/Series lists the provider names in two languages with no mark between (owner's TV, 9 Dec). */
class SectionHalvesTest {
    @Test fun arabicAppShowsTheArabicHalf() {
        assertEquals(listOf("لبنان", "مسلسلات سورية", "مصرية قديمة"),
            sectionHalves(listOf("Lebanese لبنان", "Syrian مسلسلات سورية", "مصرية قديمة Old Egyptian"), "ar"))
    }

    @Test fun otherLanguagesShowTheLatinHalf() {
        assertEquals(listOf("Lebanese", "Syrian", "Old Egyptian"),
            sectionHalves(listOf("Lebanese لبنان", "Syrian مسلسلات سورية", "مصرية قديمة Old Egyptian"), "en"))
    }

    @Test fun aNumberAtAnEndStaysWithEitherHalf() {
        assertEquals(listOf("World Cup 2026"), sectionHalves(listOf("World Cup كأس العالم 2026"), "en"))
        assertEquals(listOf("كأس العالم 2026"), sectionHalves(listOf("World Cup كأس العالم 2026"), "ar"))
    }

    @Test fun namesInOneLanguageOrMixedStayWhole() {
        assertEquals(listOf("Netflix", "أفلام عربية", "Qu: سعد الغامدي", "MBC مسلسلات MBC"),
            sectionHalves(listOf("Netflix", "أفلام عربية", "Qu: سعد الغامدي", "MBC مسلسلات MBC"), "ar"))
    }

    @Test fun halvesThatWouldReadTheSameStayWhole() {
        assertEquals(listOf("Ramadan 2025 رمضان", "Ramadan 2024 رمضان", "لبنان"),
            sectionHalves(listOf("Ramadan 2025 رمضان", "Ramadan 2024 رمضان", "Lebanese لبنان"), "ar"))
    }
}
