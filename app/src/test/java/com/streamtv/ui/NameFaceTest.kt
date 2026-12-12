package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The owner's six pictures of 12 Dec: how a channel without a logo writes its name. */
class NameFaceTest {
    @Test fun twoLongEnglishWordsGreyOverWhiteFromTheLeft() {
        assertEquals(NameFace(listOf("Rashid", "Almajed"), grey = 0, small = setOf(0), centred = false), nameFace("Rashid Almajed"))
    }

    @Test fun twoArabicWordsOneLine() {
        assertEquals(NameFace(listOf("راشد الماجد")), nameFace("راشد الماجد"))
    }

    @Test fun twoWordsWithAShortOneOneLine() {
        assertEquals(NameFace(listOf("Sky عربية")), nameFace("Sky عربية"))
        assertEquals(NameFace(listOf("BBC News")), nameFace("BBC News"))
    }

    @Test fun fourArabicPiecesTwoAndTwo() {
        assertEquals(NameFace(listOf("اخبار الشرق", "الاوسط 24")), nameFace("اخبار الشرق الاوسط 24"))
        // "و" stays with the word after it.
        assertEquals(NameFace(listOf("انا و هواك", "و انت و انا")), nameFace("انا و هواك و انت و انا"))
    }

    @Test fun englishThenAnArabicWord() {
        assertEquals(NameFace(listOf("BBC", "News", "عربية"), grey = 0, small = setOf(0, 2)), nameFace("BBC News عربية"))
    }

    @Test fun otherNamesKeepTheOldWay() {
        assertNull(nameFace("Aeolos"))
        assertNull(nameFace("Globo NSC Criciuma"))
        assertNull(nameFace("الجزيرة مباشر الان"))
    }
}
