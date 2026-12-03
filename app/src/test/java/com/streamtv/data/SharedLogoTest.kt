package com.streamtv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A provider's stand-in pictures, and the names a channel's own logo is looked up by. */
class SharedLogoTest {
    private fun channel(name: String, logo: String?) = Channel(id = name, name = name, url = "http://x/$name", logo = logo)

    @Test fun aPictureOnManyDifferentChannelsIsNotTheirLogo() {
        val flag = "http://p/egypt.png"
        val list = listOf("EG ON ENT", "EG CBC", "EG AL Hayah", "EG AL AHLY").map { channel(it, flag) } +
            // One channel in several qualities shares its real logo: that stays.
            listOf("TRT 1 HD", "TRT 1 FHD", "TRT 1 4K", "TRT 1 SD").map { channel(it, "http://p/trt1.png") } +
            listOf("BBC One", "BBC Two").map { channel(it, "http://p/bbc.png") }
        assertEquals(setOf(flag), sharedLogos(list))
    }

    @Test fun theCountryCodeInFrontIsLeftOutForTheLookup() {
        // The name as given is tried first, then without the code.
        assertEquals("egonsport2", logoNames("EG ON Sport 2 BK HD").first())
        assertTrue("onsport2" in logoNames("EG ON Sport 2 BK HD"))
        assertTrue("tf1" in logoNames("FR| TF1 FHD"))
        assertTrue("onent" in logoNames("[osn] EG ON ENT"))
        // A name that only looks like a code keeps it: MBC is not a country.
        assertTrue(logoNames("MBC 3 HD").none { it.startsWith("3") })
    }

    @Test fun aCountryOrAnArticleInFrontIsTriedWithout() {
        assertTrue("hannibal" in logoNames("[tun] Tunisia Hannibal HD"))
        assertTrue("hannibaltv" in logoNames("[tun] Tunisia Hannibal HD"))
        assertTrue("saheltv" in logoNames("[tun] Tunisia AL Sahel HD"))
        assertTrue("alinsentv" in logoNames("AL Insen"))
    }
}
