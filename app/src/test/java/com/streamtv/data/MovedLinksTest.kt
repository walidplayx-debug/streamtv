package com.streamtv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MovedLinksTest {
    private fun channel(name: String, url: String, group: String = "Egypt", id: String = "$name|$url") = Channel(id, name, url, group = group)

    @Test fun aChannelWithANewLinkKeepsWhatWasSavedForIt() {
        val old = channel("CBC", "http://a/1?token=old")
        val new = channel("CBC", "http://a/1?token=new")
        assertEquals(mapOf(old.key to new.key), movedKeys(setOf(old.key), listOf(old), listOf(new)))
    }

    @Test fun aChannelWithTheSameLinkIsNotMoved() {
        val same = channel("CBC", "http://a/1")
        assertTrue(movedKeys(setOf(same.key), listOf(same), listOf(same)).isEmpty())
    }

    @Test fun onlyWantedKeysAreMoved() {
        val one = channel("CBC", "http://a/1"); val two = channel("DMC", "http://a/2")
        val moved = movedKeys(setOf(one.key), listOf(one, two), listOf(channel("CBC", "http://b/1"), channel("DMC", "http://b/2")))
        assertEquals(setOf(one.key), moved.keys)
    }

    @Test fun theSameNameInAnotherCategoryIsAnotherChannel() {
        val old = channel("One", "http://a/1", "Egypt")
        assertTrue(movedKeys(setOf(old.key), listOf(old), listOf(channel("One", "http://b/1", "Sport"))).isEmpty())
    }

    @Test fun severalOfOneNameAreMatchedInOrderOrNotAtAll() {
        val old = listOf(channel("CBC", "http://a/1"), channel("CBC", "http://a/2"))
        val new = listOf(channel("CBC", "http://b/1"), channel("CBC", "http://b/2"))
        assertEquals(new[1].key, movedKeys(setOf(old[1].key), old, new)[old[1].key])
        assertTrue(movedKeys(setOf(old[1].key), old, new.take(1)).isEmpty())
    }

    @Test fun aRescueWaitsTenMinutesForTheNext() {
        assertTrue(rescueDue(5_000, null))
        assertFalse(rescueDue(60_000, 5_000))
        assertTrue(rescueDue(605_000, 5_000))
    }
}
