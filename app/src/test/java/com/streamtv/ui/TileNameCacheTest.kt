package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files

class TileNameCacheTest {
    private val list = listOf(
        Channel("a", "VIP | 2M HD", "http://x/1", logo = "http://l/2m.png", group = "Morocco"),
        Channel("b", "2M +1", "http://x/2", logo = "http://l/2m.png", group = "Morocco")
    )

    @Test fun theFingerprintChangesWithWhatTheTilesDependOn() {
        val print = TileNameCache.fingerprint(list, "ar")
        assertEquals(print, TileNameCache.fingerprint(list.map { it.copy() }, "ar"))
        assertNotEquals(print, TileNameCache.fingerprint(list, "en"))
        assertNotEquals(print, TileNameCache.fingerprint(list.reversed(), "ar"))
        assertNotEquals(print, TileNameCache.fingerprint(listOf(list[0].copy(logo = "http://l/other.png"), list[1]), "ar"))
        assertNotEquals(print, TileNameCache.fingerprint(listOf(list[0].copy(name = "2M"), list[1]), "ar"))
        // A new app version may name tiles differently (owner, 6 Dec: "576p" stayed after its fix).
        assertNotEquals(TileNameCache.fingerprint(list, "ar", version = 1), TileNameCache.fingerprint(list, "ar", version = 2))
    }

    @Test fun aListSavedIsReadBackAfterARestart() {
        val first = Files.createTempDirectory("tiles").toFile()
        val entry = TileNameCache.Entry(arrayOf("2M HD", "2M +1"), arrayOf("", "+1"), arrayOf("HD", ""))
        TileNameCache.save(first, "list-one", entry)
        // Another start: the file is read from disk under its own name.
        val second = Files.createTempDirectory("tiles").toFile()
        File(first, "list-one").copyTo(File(second, "list-two"))
        TileNameCache.load(second)
        val back = TileNameCache.peek("list-two")!!
        assertArrayEquals(entry.names, back.names)
        assertArrayEquals(entry.labels, back.labels)
        assertArrayEquals(entry.badges, back.badges)
    }
}
