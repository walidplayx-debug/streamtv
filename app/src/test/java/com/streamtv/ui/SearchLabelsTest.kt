package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

/** Search names its tiles as it finds them: channels of several categories under one logo (owner, 2 Jan: "bbc" showed the same tile 15 times). */
class SearchLabelsTest {
    private fun labels(vararg names: Pair<String, String>): List<String?> {
        val channels = names.mapIndexed { i, (name, group) -> Channel("$i", tidyName(name, "en"), "http://x/$i", logo = "one.png", group = group) }
        val found = distinguishingLabels(channels)
        return channels.map { found[it.key] }
    }

    @Test fun onlyWhatTellsTheChannelsApart() = assertEquals(
        listOf("South", "Yorkshire", "WALES", "London", null),
        labels(
            "UK | BBC One South HD" to "UK | General", "UK | BBC One Yorkshire HD" to "UK | General", "UK: BBC ONE WALES" to "UK | General",
            "BBC One London" to "UK BBC", "BBC One HD" to "UK BBC"
        )
    )
}
