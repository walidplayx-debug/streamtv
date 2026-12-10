package com.streamtv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistClassificationTest {
    private val classifier = PlaylistClassifier(
        PlaylistClassificationRegistry(
            providers = listOf(
                ClassificationDefinition("bein", "beIN", setOf("beIN", "بي ان", "bein sports")),
                ClassificationDefinition("netflix", "Netflix", setOf("Netflix", "نتفلكس")),
                ClassificationDefinition("shahid", "Shahid", setOf("Shahid", "شاهد")),
                ClassificationDefinition("art", "ART", setOf("ART")),
                ClassificationDefinition("cine", "CINE", setOf("CINE")),
                ClassificationDefinition("king", "KING", setOf("KING")),
                ClassificationDefinition("osn", "OSN", setOf("OSN")),
                ClassificationDefinition("noorplay", "Noor Play", setOf("Noor Play", "نور بلاي"))
            ),
            countries = listOf(
                ClassificationDefinition("FR", "France", setOf("France", "فرنسا")),
                ClassificationDefinition("EG", "Egypt", setOf("Egypt", "مصر"))
            ),
            regions = listOf(
                ClassificationDefinition("gulf", "Gulf", setOf("Gulf", "الخليج")),
                ClassificationDefinition("levant", "Levant", setOf("Levant", "بلاد الشام"))
            ),
            genres = listOf(
                ClassificationDefinition("sports", "Sports", setOf("Sports", "رياضة")),
                ClassificationDefinition("cinema", "Cinema", setOf("Cinema", "أفلام"))
            )
        )
    )

    @Test fun resolvesArabicAndLatinProviderAliasesWithoutChangingSourceName() {
        val source = SourceGroupRef("group-17", "France ⚡ بي ان SPORTS HD", 16)
        val result = classifier.classify(source)

        assertEquals(source, result.source)
        assertEquals("France ⚡ بي ان SPORTS HD", result.source.originalName)
        assertEquals(listOf("bein"), result.providers.map { it.id })
        assertEquals(listOf("FR"), result.countries.map { it.id })
        assertEquals(listOf("sports"), result.genres.map { it.id })
        assertTrue("hd" in result.attributes.quality)
    }

    @Test fun keepsTwoProvidersAsTwoFactsAndRequestsReview() {
        val result = classifier.classify(SourceGroupRef("g2", "Netflix & Shahid", 1))
        assertEquals(setOf("netflix", "shahid"), result.providers.map { it.id }.toSet())
        assertTrue(result.needsReview)
    }

    @Test fun regionIsNotMistakenForCountry() {
        val result = classifier.classify(SourceGroupRef("g3", "Gulf Movies", 2))
        assertEquals(listOf("gulf"), result.regions.map { it.id })
        assertTrue(result.countries.isEmpty())
    }

    @Test fun technicalAttributesDoNotBecomeProviders() {
        val result = classifier.classify(SourceGroupRef("g4", "LOCAL 8K HEVC مدبلج", 3))
        assertTrue(result.providers.isEmpty())
        assertEquals(setOf("8k"), result.attributes.quality)
        assertEquals(setOf("HEVC"), result.attributes.codecs)
        assertEquals(setOf("dubbed"), result.attributes.dubbing)
    }

    @Test fun unknownNamesRemainUnclassifiedAndReviewable() {
        val result = classifier.classify(SourceGroupRef("g5", "PUR PLUS", 4))
        assertTrue(result.providers.isEmpty())
        assertTrue(result.countries.isEmpty())
        assertTrue(result.needsReview)
        assertEquals(ClassificationConfidence.Unknown, result.confidence)
    }

    @Test fun countryCodesAreNotGuessedFromShortPrefixes() {
        val result = classifier.classify(SourceGroupRef("g6", "BG Belgium", 5))
        assertTrue(result.countries.isEmpty())
        assertFalse(result.countries.any { it.id == "BG" })
    }

    @Test fun technicalOnlyGroupRemainsReviewable() {
        val result = classifier.classify(SourceGroupRef("g7", "H265", 23))
        assertEquals(setOf("HEVC"), result.attributes.codecs)
        assertTrue(result.providers.isEmpty())
        assertTrue(result.needsReview)
        assertEquals(ClassificationConfidence.Unknown, result.confidence)
    }

    @Test fun aliasesMatchWholeWordsAndDoNotLeakIntoSimilarNames() {
        val result = classifier.classify(
            SourceGroupRef("g8", "WEYYAK CINEMA KINGDOM BOSNA نور الشريف", 404)
        )
        assertTrue(result.providers.isEmpty())
    }

    @Test fun realStandaloneProviderAliasesStillMatch() {
        val result = classifier.classify(SourceGroupRef("g9", "OSN Movies", 44))
        assertEquals(listOf("osn"), result.providers.map { it.id })
        assertFalse(result.needsReview)
    }
}
