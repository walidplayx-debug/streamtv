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

    @Test fun aFeedTagInThePlaylistStillMatchesTheGuide() {
        // iptv-org playlists name the feed ("AjmanTV.ae@SD"); guides name only the channel.
        val ajman = Channel("AjmanTV.ae@SD", "Ajman TV", "http://h/ajman.m3u8")
        assertEquals(listOf("News"), channelGuide(ajman, listOf(show("AjmanTV.ae", "News", 100))).map { it.title })
        assertEquals("AjmanTV.ae", guideId(ajman.id))
    }

    @Test fun theBarShowsAShortGroupAndTheQualityWhenItFits() {
        assertEquals("Movies · Series", barLabel("Movies;Series", ""))
        assertEquals("News · 1080P", barLabel("News", "1080P"))
        // No room for both: the group alone.
        assertEquals("Documentary", barLabel("Documentary", "1080P"))
        assertEquals("Entertainment…", barLabel("Entertainment; Kids", "720P"))
    }

    @Test fun aProgrammeListedTwiceShowsOnce() =
        assertEquals(1, channelGuide(news, listOf(show("news.ps", "Same", 100), show("news.ps", "Same", 100))).size)

    @Test fun noReminderForTheChannelAlreadyOn() {
        val due = Reminder(news.key, 300, "Late")
        val other = Channel("other", "Other", "http://h/live/u/p/9.ts")
        assertEquals(false, reminderNeeded(due, playing = true, watching = news))
        assertEquals(true, reminderNeeded(due, playing = true, watching = other))
        // Not watching (in the menus): the same channel still needs it.
        assertEquals(true, reminderNeeded(due, playing = false, watching = news))
    }

    @Test fun aReminderIsKeptPerChannelAndStart() {
        val record = reminderRecord(news, show("news.ps", "Late", 300))
        assertEquals(Reminder(news.key, 300, "Late"), Reminder.of(record))
    }
}
