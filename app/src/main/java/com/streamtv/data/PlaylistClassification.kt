package com.streamtv.data

import java.text.Normalizer
import java.util.Locale

/**
 * A stable reference to a source group. Classification never owns or rewrites source data.
 * sourceId must come from the playlist parser; originalOrder is the position in that source.
 */
data class SourceGroupRef(
    val sourceId: String,
    val originalName: String,
    val originalOrder: Int
)

enum class ClassificationConfidence { High, Medium, Low, Unknown }

data class ClassificationMatch(
    val id: String,
    val displayName: String,
    val confidence: ClassificationConfidence,
    val matchedAlias: String
)

data class ClassificationAttributes(
    val quality: Set<String> = emptySet(),
    val codecs: Set<String> = emptySet(),
    val languageHints: Set<String> = emptySet(),
    val dubbing: Set<String> = emptySet()
)

data class PlaylistGroupClassification(
    val source: SourceGroupRef,
    val providers: List<ClassificationMatch> = emptyList(),
    val countries: List<ClassificationMatch> = emptyList(),
    val regions: List<ClassificationMatch> = emptyList(),
    val genres: List<ClassificationMatch> = emptyList(),
    val people: List<ClassificationMatch> = emptyList(),
    val events: List<ClassificationMatch> = emptyList(),
    val attributes: ClassificationAttributes = ClassificationAttributes(),
    val confidence: ClassificationConfidence = ClassificationConfidence.Unknown,
    val needsReview: Boolean = false,
    val reviewReasons: List<String> = emptyList()
)

data class ClassificationDefinition(
    val id: String,
    val displayName: String,
    val aliases: Set<String>
)

/**
 * Registries are data, not branches in the resolver. A new provider/country/genre is added by
 * supplying another definition; the algorithm remains unchanged.
 */
data class PlaylistClassificationRegistry(
    val providers: List<ClassificationDefinition> = emptyList(),
    val countries: List<ClassificationDefinition> = emptyList(),
    val regions: List<ClassificationDefinition> = emptyList(),
    val genres: List<ClassificationDefinition> = emptyList(),
    val languages: List<ClassificationDefinition> = emptyList(),
    val people: List<ClassificationDefinition> = emptyList(),
    val events: List<ClassificationDefinition> = emptyList(),
    /** Normalized "XX ⚡" group prefix to a country id. A hint only: used when the name has no place. */
    val countryPrefixes: Map<String, String> = emptyMap(),
    /** Prefixes that win when the name says another country ("CA ⚡ FRANCE" is French Canada). */
    val strongPrefixes: Set<String> = emptySet()
)

/**
 * Provider-agnostic group classifier. It adds facts to a source reference and never changes the
 * source name, group order, channel list, or the existing ProviderNames display-cleanup pipeline.
 *
 * Matching is phrase/token based (not substring/fuzzy matching). Country prefixes are read only
 * from the structured "XX ⚡" form and only for codes the registry lists; they are hints, and a
 * prefix that contradicts the name is reported for review.
 */
class PlaylistClassifier(
    private val registry: PlaylistClassificationRegistry
) {
    fun classify(source: SourceGroupRef): PlaylistGroupClassification {
        val normalized = normalize(source.originalName)
        val regions = match(registry.regions, normalized)
        val genres = match(registry.genres, normalized)
        val people = match(registry.people, normalized)
        val events = match(registry.events, normalized)
        // A provider or country found only inside a longer phrase is not one: "iTunes Art" is not
        // ART, "المغرب العربي" (Maghreb) is not Morocco.
        val longer = listOf(registry.regions, registry.genres, registry.people, registry.events)
            .flatten()
            .flatMap { it.aliases }
            .map(::normalize)
            .filter { containsPhrase(normalized, it) }
        val providers = match(registry.providers, normalized).outside(longer, normalized)
        val named = match(registry.countries, normalized).outside(longer, normalized)
        val hint = prefixCountry(source.originalName)
        val contradiction = hint != null && named.isNotEmpty() && named.none { it.id == hint.id }
        val countries = when {
            hint == null -> named
            contradiction && normalize(hint.matchedAlias) in registry.strongPrefixes -> listOf(hint)
            named.isEmpty() && regions.isEmpty() -> listOf(hint)
            else -> named
        }
        val languages = match(registry.languages, normalized).map { it.id }.toSet()
        val attributes = attributes(normalized).copy(languageHints = languages)

        // Technical attributes (4K, HEVC, dubbed, language hints) describe a group but do not
        // identify its semantic category. An attribute-only name such as "H265" remains reviewable.
        val hasSemanticMatch = providers.isNotEmpty() || countries.isNotEmpty() ||
            regions.isNotEmpty() || genres.isNotEmpty() || people.isNotEmpty() || events.isNotEmpty()
        val reasons = buildList {
            if (countries.size > 1) add("More than one country alias matched")
            if (providers.size > 1) add("More than one provider alias matched")
            if (contradiction) add("Country prefix contradicts the name")
            if (!hasSemanticMatch) add("No provider, country, region, or genre matched")
        }
        val confidence = when {
            countries.size > 1 || providers.size > 1 || contradiction -> ClassificationConfidence.Low
            !hasSemanticMatch -> ClassificationConfidence.Unknown
            providers.isNotEmpty() || countries.size == 1 || regions.size == 1 -> ClassificationConfidence.High
            else -> ClassificationConfidence.Medium
        }
        return PlaylistGroupClassification(
            source = source,
            providers = providers,
            countries = countries,
            regions = regions,
            genres = genres,
            people = people,
            events = events,
            attributes = attributes,
            confidence = confidence,
            needsReview = reasons.isNotEmpty(),
            reviewReasons = reasons
        )
    }

    private fun match(
        definitions: List<ClassificationDefinition>,
        normalizedSource: String
    ): List<ClassificationMatch> {
        val matches = LinkedHashMap<String, ClassificationMatch>()
        for (definition in definitions) {
            for (alias in definition.aliases) {
                val normalizedAlias = normalize(alias)
                if (normalizedAlias.isEmpty()) continue
                if (containsPhrase(normalizedSource, normalizedAlias)) {
                    matches.putIfAbsent(
                        definition.id,
                        ClassificationMatch(
                            id = definition.id,
                            displayName = definition.displayName,
                            confidence = ClassificationConfidence.High,
                            matchedAlias = alias
                        )
                    )
                    break
                }
            }
        }
        return matches.values.toList()
    }

    private fun prefixCountry(name: String): ClassificationMatch? {
        if ('⚡' !in name) return null
        val code = normalize(name.substringBefore('⚡'))
        val id = registry.countryPrefixes[code] ?: return null
        val displayName = registry.countries.firstOrNull { it.id == id }?.displayName ?: id
        return ClassificationMatch(id, displayName, ClassificationConfidence.Medium, code)
    }

    private fun List<ClassificationMatch>.outside(
        longer: List<String>,
        normalizedSource: String
    ): List<ClassificationMatch> = filterNot { match ->
        val alias = normalize(match.matchedAlias)
        longer.any { phrase ->
            phrase != alias && containsPhrase(phrase, alias) &&
                !containsPhrase(" $normalizedSource ".replace(" $phrase ", " | ").trim(), alias)
        }
    }

    private fun containsPhrase(source: String, phrase: String): Boolean {
        val paddedSource = " $source "
        return paddedSource.contains(" $phrase ")
    }

    private fun attributes(text: String): ClassificationAttributes {
        val tokens = text.split(' ').filter { it.isNotBlank() }.toSet()
        val quality = linkedSetOf<String>()
        val codecs = linkedSetOf<String>()
        val dubbing = linkedSetOf<String>()
        tokens.filterTo(quality) { it in QUALITY }
        if (tokens.any { it in setOf("hevc", "hevec", "h265") }) codecs += "HEVC"
        if ("h264" in tokens || "avc" in tokens) codecs += "H.264"
        if (tokens.any { it in setOf("مدبلج", "مدبلجة", "dubbed", "dubbing", "dub") }) dubbing += "dubbed"
        if (tokens.any { it in setOf("مترجم", "مترجمة", "subtitled", "subtitle", "subtitles", "sub") }) {
            dubbing += "subtitled"
        }
        return ClassificationAttributes(quality = quality, codecs = codecs, dubbing = dubbing)
    }

    companion object {
        private val QUALITY =
            setOf("hd", "sd", "fhd", "uhd", "4k", "8k", "720p", "1080p", "2160p", "raw", "3d")

        /** Small capitals some playlists use ("ʜᴇᴠᴄ ʀᴀᴡ"); NFKD leaves them as they are. */
        private val SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘʀᴛᴜᴠᴡʏᴢ".zip("abcdefghijklmnoprtuvwyz").toMap()

        /** Stable, script-tolerant normalization used only for matching; never written back. */
        internal fun normalize(value: String): String {
            val decomposed = Normalizer.normalize(value, Normalizer.Form.NFKD)
            val out = StringBuilder(decomposed.length)
            var pendingSpace = false
            for (raw in decomposed.lowercase(Locale.ROOT)) {
                val c = when (raw) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى' -> 'ي'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    'ـ' -> continue // Arabic tatweel: "ويــاك" is "وياك"
                    else -> SMALL_CAPS[raw] ?: raw
                }
                val type = Character.getType(c)
                if (type == Character.NON_SPACING_MARK.toInt() ||
                    type == Character.COMBINING_SPACING_MARK.toInt() ||
                    type == Character.ENCLOSING_MARK.toInt()) continue
                if (c.isLetterOrDigit()) {
                    if (pendingSpace && out.isNotEmpty()) out.append(' ')
                    out.append(c)
                    pendingSpace = false
                } else {
                    pendingSpace = true
                }
            }
            return out.toString().trim()
        }
    }
}
