package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/** Tiles' names are kept on the TV across updates: changed rules without a new number would leave the old names there. */
class NamingRulesTest {
    private fun source(file: String) = File("src/main/java/com/streamtv/ui/$file").readText()
    private fun String.part(from: String, to: String): String {
        val start = indexOf(from)
        val end = indexOf(to, maxOf(start, 0))
        require(start >= 0 && end > start) { "Not found any more: $from … $to" }
        return substring(start, end)
    }

    @Test fun changedNamingRulesNeedANewNumber() {
        val rules = source("ProviderNames.kt") +
            source("ChannelGrouping.kt").part("private fun countryText(", "internal fun countryName(") +
            source("ChannelLogo.kt").part("fun distinguishingLabels(", "fun QualityBadge(")
        val print = MessageDigest.getInstance("SHA-256").digest(rules.toByteArray()).joinToString("") { "%02x".format(it) }.take(12)
        assertEquals(
            "The code that names tiles changed. If any name, label or badge comes out differently, raise " +
                "TileNameCache.NAMING_RULES; either way, put the new print here.",
            "92c4ae6cbb9d", print
        )
    }
}
