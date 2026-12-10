package com.streamtv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The 523 group names of the reference playlist, verbatim, with the facts each one must give. */
class PlaylistClassificationGroupsTest {
    private val classifier = PlaylistClassifier(DefaultClassificationRegistry.registry)

    private fun classify(name: String) = classifier.classify(SourceGroupRef("g", name, 0))

    /** number, name, providers, countries, regions, flag (P person, E event, U unresolved). */
    private val rows = javaClass.getResourceAsStream("/classification/groups-523.tsv")!!
        .bufferedReader().readLines().filter { it.isNotBlank() }.map { it.split('\t') }

    private fun field(value: String) = if (value == "-") emptySet() else value.split(',').toSet()

    @Test fun all523GroupsGiveTheExpectedFacts() {
        assertEquals(523, rows.size)
        val wrong = rows.mapNotNull { (number, name, providers, countries, regions, flag) ->
            val r = classify(name)
            val got = listOf(
                r.providers.map { it.id }.toSet(),
                r.countries.map { it.id }.toSet(),
                r.regions.map { it.id }.toSet(),
                when {
                    r.people.isNotEmpty() -> "P"
                    r.events.isNotEmpty() -> "E"
                    (r.providers + r.countries + r.regions + r.genres).isEmpty() -> "U"
                    else -> "-"
                }
            )
            val expected = listOf(field(providers), field(countries), field(regions), flag)
            if (got == expected) null else "#$number $name: expected $expected got $got"
        }
        assertTrue(wrong.joinToString("\n", "${wrong.size} wrong:\n"), wrong.isEmpty())
    }

    private operator fun <T> List<T>.component6() = this[5]

    @Test fun contradictingPrefixesAreReportedForReview() {
        listOf("CA ⚡ FRANCE  ™️", "NL⚡NEWZEALAND", "BG ⚡ Belgium ™️").forEach { name ->
            val r = classify(name)
            assertTrue(name, r.needsReview)
            assertEquals(name, ClassificationConfidence.Low, r.confidence)
            assertEquals(name, 1, r.countries.size)
        }
    }

    @Test fun aWordInsideALongerPhraseIsNotAProviderOrCountry() {
        assertTrue(classify("فن ITU♬NES ➤ iTunes Art").providers.isEmpty())
        assertTrue(classify("المغرب العربي - Maghreb").countries.isEmpty())
        assertEquals(listOf("art"), classify("ART & iTunes Art").providers.map { it.id })
    }

    @Test fun lookAlikeWordsDoNotMatch() {
        listOf("Cooking", "Kingdom", "Cartoon", "Bosna", "Cinema", "Romantic", "نور الشريف").forEach {
            val r = classify(it)
            assertTrue(it, r.providers.isEmpty())
            assertTrue(it, r.countries.none { c -> c.id == "OM" })
        }
    }

    @Test fun readsTatweelSmallCapsAndMisspelledCodec() {
        assertEquals(listOf("weyyak"), classify("ويــاك").providers.map { it.id })
        val small = classify("RU ⚡ ʜᴇᴠᴄ ° ʀᴀᴡ ™️")
        assertEquals(setOf("HEVC"), small.attributes.codecs)
        assertEquals(setOf("raw"), small.attributes.quality)
        assertEquals(setOf("HEVC"), classify("SOLO SPORT HEVEC").attributes.codecs)
    }

    @Test fun dubbingAndSubtitlesAreAttributes() {
        assertEquals(setOf("dubbed"), classify("يعرض الآن مدبلج – Dub Now").attributes.dubbing)
        assertEquals(setOf("subtitled"), classify("English Movies (Multi Sub)").attributes.dubbing)
    }
}
