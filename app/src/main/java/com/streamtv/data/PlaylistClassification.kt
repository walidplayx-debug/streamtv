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
    val languages: List<ClassificationDefinition> = emptyList()
)

/**
 * Provider-agnostic group classifier. It adds facts to a source reference and never changes the
 * source name, group order, channel list, or the existing ProviderNames display-cleanup pipeline.
 *
 * Matching is phrase/token based (not substring/fuzzy matching). Two-letter country prefixes are
 * intentionally not interpreted here: they are ambiguous and require structured playlist metadata
 * or a separately validated country signal.
 */
class PlaylistClassifier(
    private val registry: PlaylistClassificationRegistry
) {
    fun classify(source: SourceGroupRef): PlaylistGroupClassification {
        val normalized = normalize(source.originalName)
        val providers = match(registry.providers, normalized)
        val countries = match(registry.countries, normalized)
        val regions = match(registry.regions, normalized)
        val genres = match(registry.genres, normalized)
        val languages = match(registry.languages, normalized).map { it.id }.toSet()
        val attributes = attributes(normalized).copy(languageHints = languages)

        val reasons = buildList {
            if (countries.size > 1) add("More than one country alias matched")
            if (providers.size > 1) add("More than one provider alias matched")
            if (providers.isEmpty() && countries.isEmpty() && regions.isEmpty() && genres.isEmpty() && attributes == ClassificationAttributes()) {
                add("No registered classification matched")
            }
        }
        val recognized = providers.isNotEmpty() || countries.isNotEmpty() ||
            regions.isNotEmpty() || genres.isNotEmpty() || attributes != ClassificationAttributes()
        val confidence = when {
            countries.size > 1 || providers.size > 1 -> ClassificationConfidence.Low
            !recognized -> ClassificationConfidence.Unknown
            providers.isNotEmpty() || countries.size == 1 || regions.size == 1 -> ClassificationConfidence.High
            else -> ClassificationConfidence.Medium
        }
        return PlaylistGroupClassification(
            source = source,
            providers = providers,
            countries = countries,
            regions = regions,
            genres = genres,
            attributes = attributes,
            confidence = confidence,
            needsReview = reasons.isNotEmpty() && (countries.size > 1 || providers.size > 1 || !recognized),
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

    private fun containsPhrase(source: String, phrase: String): Boolean {
        val paddedSource = " $source "
        return paddedSource.contains(" $phrase ")
    }

    private fun attributes(text: String): ClassificationAttributes {
        val tokens = text.split(' ').filter { it.isNotBlank() }.toSet()
        val quality = linkedSetOf<String>()
        val codecs = linkedSetOf<String>()
        val dubbing = linkedSetOf<String>()
        if (tokens.any { it in setOf("hd", "sd", "fhd", "uhd", "4k", "8k", "720p", "1080p", "2160p") }) {
            tokens.filterTo(quality) { it in setOf("hd", "sd", "fhd", "uhd", "4k", "8k", "720p", "1080p", "2160p") }
        }
        if ("hevc" in tokens || "h265" in tokens) codecs += "HEVC"
        if ("h264" in tokens || "avc" in tokens) codecs += "H.264"
        if (tokens.any { it in setOf("مدبلج", "مدبلجة", "dubbed", "dubbing") }) dubbing += "dubbed"
        if (tokens.any { it in setOf("مترجم", "مترجمة", "subtitled", "subtitle", "subtitles") }) dubbing += "subtitled"
        return ClassificationAttributes(quality = quality, codecs = codecs, dubbing = dubbing)
    }

    companion object {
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
                    else -> raw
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
