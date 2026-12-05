package com.streamtv.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Readings taken on the owner's TV (average lightness, share of dark points). */
class LogoToneTest {
    @Test fun aLogoWithAThirdOfDarkPointsGetsTheLightTile() {
        // CNBC PRIME: 0.32 of its points are dark, it stayed on the dark tile and was hard to read.
        assertTrue(LogoTone.plate(light = .45, darkShare = .32f))
    }

    @Test fun univisionGreyWordsStayOnTheDarkTile() {
        assertFalse(LogoTone.plate(light = .38, darkShare = .19f))
    }

    @Test fun clearCasesKeepTheirTile() {
        assertTrue(LogoTone.plate(light = .09, darkShare = .73f)) // Universal Crime, black letters
        assertFalse(LogoTone.plate(light = .50, darkShare = 0f)) // Universal TV, pink letters
    }
}
