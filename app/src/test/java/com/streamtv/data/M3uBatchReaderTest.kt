package com.streamtv.data

import org.junit.Assert.*
import org.junit.Test

class M3uBatchReaderTest {
    private fun entry(n: Int, id: String = "id$n") =
        "#EXTINF:-1 tvg-id=\"$id\" group-title=\"News\",Channel $n\nhttps://x/$n\n"

    private fun playlist(count: Int) = buildString {
        append("#EXTM3U\n")
        repeat(count) { n -> append(entry(n)) }
    }

    private fun readAll(text: String, batchSize: Int): Pair<List<List<Channel>>, M3uBatchReader> {
        val reader = M3uBatchReader(text.lineSequence())
        val batches = mutableListOf<List<Channel>>()
        while (true) {
            val batch = reader.nextBatch(batchSize)
            if (batch.isEmpty()) break
            batches += batch
        }
        return batches to reader
    }

    @Test fun batchesSplitAtBatchSize() {
        val text = playlist(2_500)
        val (batches, reader) = readAll(text, 1000)
        assertEquals(listOf(1000, 1000, 500), batches.map { it.size })
        assertEquals(2_500, reader.total)
        // Same channels, in the same order, as reading the whole list at once.
        assertEquals(M3uParser.parse(text), batches.flatten())
    }

    @Test fun duplicateAcrossBatchBoundaryIsDroppedOnce() {
        val text = buildString {
            append("#EXTM3U\n")
            repeat(1000) { n -> append(entry(n)) }
            append(entry(999)) // exact duplicate of the last entry of the first batch
            repeat(500) { n -> append(entry(1000 + n)) }
        }
        val (batches, reader) = readAll(text, 1000)
        assertEquals(listOf(1000, 500), batches.map { it.size })
        assertEquals(1_500, reader.total)
        assertEquals(1_500, batches.flatten().distinctBy { it.key }.size)
    }

    @Test fun keepFilterAppliesAcrossBatches() {
        val text = "#EXTM3U\n#EXTINF:-1,Live\nhttp://h/live/u/p/1.ts\n" +
            "#EXTINF:-1,Show S01E01\nhttp://h/series/u/p/2.mkv\n#EXTINF:-1,Film\nhttp://h/movie/u/p/3.mp4\n"
        val reader = M3uBatchReader(text.lineSequence()) { it.contains("/series/") }
        val batches = mutableListOf<List<Channel>>()
        while (true) {
            val batch = reader.nextBatch(2)
            if (batch.isEmpty()) break
            batches += batch
        }
        assertEquals(listOf("Show S01E01"), batches.flatten().map { it.name })
    }

    @Test fun batchReaderKeepsVlcOptionsAndAttributes() {
        val text = "#EXTM3U\n#EXTINF:-1 tvg-logo=\"https://x/logo.png\" group-title=\"Sports\",A\n" +
            "#EXTVLCOPT:http-user-agent=Box 1\nhttps://x/a\n"
        val (batches, _) = readAll(text, 10)
        val channel = batches.flatten().single()
        assertEquals("https://x/a|User-Agent=Box+1", channel.url)
        assertEquals("https://x/logo.png", channel.logo)
        assertEquals("Sports", channel.group)
    }

    @Test fun batchReaderStripsByteOrderMark() {
        val (batches, _) = readAll("﻿#EXTM3U\n#EXTINF:-1,A\nhttps://x/a\n", 10)
        assertEquals(listOf("A"), batches.flatten().map { it.name })
    }

    @Test fun guideUrlIsReadFromHeader() {
        val reader = M3uBatchReader("#EXTM3U url-tvg=\"https://x/guide.xml\"\n#EXTINF:-1,A\nhttps://x/a\n".lineSequence())
        assertEquals(emptyList<Channel>(), reader.nextBatch(10).let { it } .let { list -> list }) // first batch holds the channel
        assertEquals("https://x/guide.xml", reader.guideUrl)
    }

    @Test fun emptyInputHasNoBatches() {
        val reader = M3uBatchReader("".lineSequence())
        assertTrue(reader.nextBatch(1000).isEmpty())
        assertEquals(0, reader.total)
    }

    @Test fun batchSizeMustBePositive() {
        val reader = M3uBatchReader(playlist(3).lineSequence())
        try {
            reader.nextBatch(0)
            fail("nextBatch(0) should fail")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("batch size"))
        }
    }
}
