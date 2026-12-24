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

    @Test fun theArabicGuideTakesItsOwnChannelsAndLeavesTheRest() {
        val mbc = Channel("MBC1.ae@SD", "MBC 1", "http://h/1.m3u8")
        val cnn = Channel("CNN.us@East", "CNN", "http://h/2.m3u8")
        val own = listOf(show("MBC1.ae", "Wrong hour", 100), show("CNN.us", "US news", 100), show("falastini tv", "Old", 100))
        val arabic = listOf(show("MBC1.ae", "Right hour", 200), show("news.ps", "New", 200))
        val both = mergedGuide(own, arabic, listOf(mbc, cnn, news))
        assertEquals(listOf("Right hour"), channelGuide(mbc, both).map { it.title })
        assertEquals(listOf("US news"), channelGuide(cnn, both).map { it.title })
        // The playlist's guide named this one by its name: still replaced, not mixed.
        assertEquals(listOf("New"), channelGuide(news, both).map { it.title })
        // One guide missing leaves the other whole.
        assertEquals(own, mergedGuide(own, emptyList(), listOf(mbc)))
        assertEquals(arabic, mergedGuide(emptyList(), arabic, listOf(mbc)))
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

    // The TV slept all night with the app in memory: the reminder's wait ran on after waking, hours
    // after the programme. Such a reminder is dropped; one just a minute late still shows.
    @Test fun aReminderLongPastItsProgrammeIsDropped() {
        val due = Reminder(news.key, 1_000_000, "Late")
        assertEquals(false, reminderNeeded(due, playing = false, watching = null, now = 1_000_000 + 8L * 60 * 60 * 1000))
        assertEquals(true, reminderNeeded(due, playing = false, watching = null, now = 1_000_000 + 60_000))
    }

    @Test fun aReminderIsKeptPerChannelAndStart() {
        val record = reminderRecord(news, show("news.ps", "Late", 300))
        assertEquals(Reminder(news.key, 300, "Late"), Reminder.of(record))
    }
}
