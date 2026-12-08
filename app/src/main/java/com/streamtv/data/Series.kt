package com.streamtv.data

/**
 * A series is shown as one title (its poster) and opens on its seasons and episodes. The title is
 * a [Channel] whose address starts with [ShowScheme]: it is never played itself.
 *
 * - An Xtream account's series come from its API ("stv-show:xtream:<series id>"); their episodes
 *   are asked for only when the series is opened, as the big apps do.
 * - Episodes in an M3U playlist ("Show S01E02") are gathered under one title per show
 *   ("stv-show:m3u:<show name>"), their seasons and episodes read from the names.
 */
const val ShowScheme = "stv-show:"

fun Channel.isShow(): Boolean = url.startsWith(ShowScheme)

data class Episode(
    val id: String, val season: Int, val number: Int, val title: String, val url: String,
    val image: String? = null, val plot: String = "", val seconds: Int = 0
)

data class Season(val number: Int, val episodes: List<Episode>)

/** What the provider tells about one film or series, asked for when its page opens. */
data class TitleInfo(val genres: List<String>, val plot: String, val year: Int, val rating: Float)

/** A series' page: its seasons, and what the provider tells about it. */
data class ShowDetails(val seasons: List<Season>, val info: TitleInfo?)

object Shows {
    // The ways providers write an episode, the usual first: "S01E02", "S01 E02", "S08 Episode 2", "S02 Ep 5",
    // "Season 3 Episode 12", "الموسم 4 الحلقة 7", "S01 الحلقة 4", "الحلقة 9" (season 1). Each gives the season and the episode.
    private val markers = listOf(
        Regex("""\bS(\d{1,2})\s?E(\d{1,3})\b""", RegexOption.IGNORE_CASE),
        Regex("""\bS(\d{1,2})\s*(?:Episode|Ep\.?)\s*(\d{1,3})\b""", RegexOption.IGNORE_CASE),
        Regex("""\bSeason\s*(\d{1,2})\s*(?:Episode|Ep\.?)\s*(\d{1,3})\b""", RegexOption.IGNORE_CASE),
        Regex("""الموسم\s*(\d{1,2})\s*الحلقة\s*(\d{1,3})"""),
        Regex("""\bS(\d{1,2})\s*الحلقة\s*(\d{1,3})""", RegexOption.IGNORE_CASE),
        Regex("""()الحلقة\s*(\d{1,3})""")
    )
    private fun marker(name: String): MatchResult? = markers.firstNotNullOfOrNull { it.find(name) }

    /** The season and episode a name says ("S08 Episode 2" -> 8 to 2); null when it says none. */
    fun episodeOf(name: String): Pair<Int, Int>? =
        marker(name)?.let { (it.groupValues[1].toIntOrNull() ?: 1) to (it.groupValues[2].toIntOrNull() ?: 0) }

    fun xtream(seriesId: String, name: String, cover: String?, group: String, rating: Float = 0f, year: Int = 0) =
        Channel("show:$seriesId", name, "${ShowScheme}xtream:$seriesId", cover, group, onDemand = true, rating = rating, year = year)

    fun xtreamId(show: Channel): String? = show.url.removePrefix(ShowScheme).takeIf { it.startsWith("xtream:") }?.removePrefix("xtream:")

    /** "Show Name S01E02 - Title" → "Show Name"; null for a name without an episode marker. */
    fun showName(episode: String): String? {
        val match = marker(episode) ?: return null
        return episode.substring(0, match.range.first).trim().trimEnd('-', '|', ':', '.', '_', ' ').trim().takeIf { it.isNotEmpty() }
    }

    private val seasonAtEnd = Regex("""\s+S\d{1,2}$""", RegexOption.IGNORE_CASE)

    /**
     * The title an episode is gathered under: one per season (owner, 8 Dec), a later season marked after
     * the show's name ("Dark S02"); null for a name without an episode marker.
     */
    fun showTitle(episode: String): String? {
        val name = showName(episode)?.replace(seasonAtEnd, "") ?: return null
        val season = episodeOf(episode)?.first ?: 1
        return if (season > 1) "%s S%02d".format(java.util.Locale.US, name, season) else name
    }

    // "9-1-1 S02 Ocean's 9-1-1": the season and the episode's name, no number.
    private val named = Regex("""^(.*?[^\s\-|:])[\s\-|:]+S(\d{2})\s+(\S.*)$""", RegexOption.IGNORE_CASE)

    /** A playlist's own episode entry: the title it goes under, its season, number (0: none written) and name. */
    private class Listed(val show: String, val season: Int, val number: Int, val title: String)

    private fun listed(name: String): Listed? {
        val match = marker(name)
        if (match != null) {
            val title = name.substring(match.range.last + 1).trim().trimStart('-', '|', ':', '.').trim()
            return showTitle(name)?.let { Listed(it, match.groupValues[1].toIntOrNull() ?: 1, match.groupValues[2].toIntOrNull() ?: 0, title) }
        }
        val (show, season, title) = named.find(name)?.destructured ?: return null
        val number = season.toInt()
        return Listed(if (number > 1) "$show S$season" else show, number, 0, title)
    }

    /**
     * The Series page's titles: the playlist's shows (from the API), then one title per season for
     * episodes listed one by one. An episode whose name gives no show stays a title of its own.
     */
    fun of(channels: List<Channel>): List<Channel> {
        val result = ArrayList<Channel>()
        val seen = HashSet<String>()
        val byShow = LinkedHashMap<String, Channel>()
        // A provider that lists each episode as a series of its own ("توب شيف S08 Episode 2"): one title for them.
        val parts = LinkedHashMap<String, MutableList<Channel>>()
        for (c in channels) {
            if (c.kind() != ChannelKind.Series) continue
            if (c.isShow()) {
                val joined = showTitle(c.name)?.takeIf { xtreamId(c) != null }
                if (joined != null) parts.getOrPut(joined.lowercase()) { ArrayList() } += c
                else if (seen.add(c.key)) result += c
                continue
            }
            val name = listed(c.name)?.show
            if (name == null) { result += c; continue }
            byShow.getOrPut(name.lowercase()) {
                Channel("show:m3u:$name", name, "${ShowScheme}m3u:$name", c.logo, c.group, onDemand = true)
            }
        }
        for (list in parts.values) {
            val first = list.first()
            if (list.size < 2) { if (seen.add(first.key)) result += first; continue }
            val name = showTitle(first.name)!!
            result += Channel("show:group:$name", name, "${ShowScheme}group:$name", first.logo, first.group, onDemand = true, rating = first.rating, year = first.year)
        }
        result += byShow.values
        return result
    }

    /** The series that make one title of [show] (one per episode, see [of]); empty for any other title. */
    fun members(show: Channel, channels: List<Channel>): List<Channel> {
        val name = show.url.removePrefix(ShowScheme).takeIf { it.startsWith("group:") }?.removePrefix("group:")?.lowercase() ?: return emptyList()
        return channels.filter { it.isShow() && xtreamId(it) != null && showTitle(it.name)?.lowercase() == name }
    }

    /** The seasons of a show gathered from a playlist's own episode entries. */
    fun seasonsFromPlaylist(show: Channel, channels: List<Channel>): List<Season> {
        val name = show.url.removePrefix(ShowScheme).removePrefix("m3u:").lowercase()
        val episodes = ArrayList<Episode>()
        for (c in channels) {
            if (c.isShow() || c.kind() != ChannelKind.Series) continue
            val found = listed(c.name) ?: continue
            if (found.show.lowercase() != name) continue
            // Without a written number, the provider's order counts them.
            val number = if (found.number > 0) found.number else episodes.count { it.season == found.season } + 1
            episodes += Episode(c.key, found.season, number, found.title, c.url, c.logo)
        }
        return episodes.groupBy { it.season }.toSortedMap().map { (n, list) -> Season(n, list.sortedBy { it.number }) }
    }

    /** What the player gets for an episode: a playable entry named after the show and episode. */
    /**
     * Where a series page picks up: the newest episode watched goes on from its saved place, or the
     * one after it once finished (a finished episode keeps no place); with nothing watched, the first.
     */
    fun <E> resume(episodes: List<E>, key: (E) -> String, recent: List<String>, positions: Map<String, Pair<Long, Long>>): Pair<E, Long>? {
        val index = episodes.withIndex().associate { key(it.value) to it.index }
        val last = recent.firstNotNullOfOrNull { index[it] } ?: return episodes.firstOrNull()?.let { it to 0L }
        val saved = positions[key(episodes[last])]
        if (saved != null && saved.first < saved.second * 0.95) return episodes[last] to saved.first
        return (episodes.getOrNull(last + 1) ?: episodes.first()) to 0L
    }

    fun playable(show: Channel, episode: Episode): Channel {
        val label = "%s S%02dE%02d".format(java.util.Locale.US, show.name.replace(seasonAtEnd, ""), episode.season, episode.number) +
            (episode.title.takeIf { it.isNotBlank() && !it.equals(show.name, true) }?.let { " - $it" } ?: "")
        return Channel("ep:${episode.id}", label, episode.url, episode.image ?: show.logo, show.group, onDemand = true)
    }
}
