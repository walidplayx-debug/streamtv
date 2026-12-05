package com.streamtv.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Small invented logos, 28 by 28 points; 0 is see-through. */
class LogoToneTest {
    private val n = 28
    private val red = 0xFFE4002B.toInt()
    private val navy = 0xFF192346.toInt()
    private val skyBlue = 0xFF0A32C8.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val grey = 0xFF6E6E6E.toInt()

    private fun logo(paint: (x: Int, y: Int) -> Int) = IntArray(n * n) { paint(it % n, it / n) }

    @Test fun aSmallNavyWordUnderABigRedOneGetsTheLightTile() {
        // HSE TREND: "TREND" vanished into the dark tile.
        assertTrue(LogoTone.needsPlate(logo { x, y ->
            when { y in 4..10 && x in 4..23 -> red; y in 13..14 && x in 6..21 -> navy; else -> 0 }
        }, n))
    }

    @Test fun skyBlueWordsBesideBoxesGetTheLightTile() {
        // Sky Sport: blue "sky", a red box with white words, a white box with blue words.
        assertTrue(LogoTone.needsPlate(logo { x, y ->
            when {
                y in 9..16 && x in 1..6 -> if ((x + y) % 2 == 0) skyBlue else 0
                y in 10..15 && x in 7..16 -> if (y in 12..13 && x in 9..14) white else red
                y in 10..15 && x in 17..26 -> if (y in 12..13 && x in 19..24) skyBlue else white
                else -> 0
            }
        }, n))
    }

    @Test fun whiteWordsKeepTheDarkTile() {
        assertFalse(LogoTone.needsPlate(logo { x, y -> if (y in 10..11 && x in 2..25) white else 0 }, n))
    }

    @Test fun greyAndRedWordsKeepTheDarkTile() {
        // Univision's grey words and arte's red read well on the dark tile.
        assertFalse(LogoTone.needsPlate(logo { x, y -> when { y in 8..9 && x in 2..25 -> grey; y in 14..15 && x in 2..25 -> red; else -> 0 } }, n))
    }

    @Test fun darkWordsGetTheLightTile() {
        assertTrue(LogoTone.needsPlate(logo { x, y -> if (y in 10..11 && x in 2..25) navy else 0 }, n))
    }

    @Test fun aLogoWithItsOwnBackgroundKeepsTheDarkTile() {
        // Al Arabiya: white words on a full navy square.
        assertFalse(LogoTone.needsPlate(logo { x, y -> if (y in 12..13 && x in 6..21) white else navy }, n))
        // A navy panel behind white words, see-through around it: the navy is the logo's own ground.
        assertFalse(LogoTone.needsPlate(logo { x, y -> when { y !in 6..21 || x !in 4..23 -> 0; y in 12..13 && x in 8..19 -> white; else -> navy } }, n))
    }
}
