package com.streamtv.ui

import com.streamtv.data.Channel
import com.streamtv.data.EpgProgram
import org.junit.Assert.assertEquals
import org.junit.Test

class GuideTest {
    private val news = Channel("news.ps", "Falastini TV", "http://h/live/u/p/1.ts")
    private fun show(channel: String, title: String, start: Long) = EpgProgram(channel, title, "", start, start + 60)

    @Test fun theChannelsProgrammesInTimeOrder() {
        val programs = listOf(show("news.ps", "Late", 300), show("other", "Elsewhere", 100), show("news.ps", "Early", 100))
        assertEquals(listOf("Early", "Late"), channelGuide(news, programs).map { it.title })
    }

    @Test fun matchedByNameToo() =
        assertEquals(listOf("By name"), channelGuide(news, listOf(show("falastini tv", "By name", 100))).map { it.title })

    @Test fun aProgrammeListedTwiceShowsOnce() =
        assertEquals(1, channelGuide(news, listOf(show("news.ps", "Same", 100), show("news.ps", "Same", 100))).size)

    @Test fun aReminderIsKeptPerChannelAndStart() {
        val record = reminderRecord(news, show("news.ps", "Late", 300))
        assertEquals(Reminder(news.key, 300, "Late"), Reminder.of(record))
    }
}
