package com.streamtv.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Logos for channels the playlist gives none, from the free public iptv-org database.
 *
 * The index (channel id -> logo address, and channel name -> channel id) is downloaded at most
 * once a week, read as a stream so the large files never sit in memory whole, and kept on the
 * device as a small text file. Matching is then done on the device: first by the playlist's
 * tvg-id, then by the channel's name with quality marks (HD, 1080p, ...) left out.
 */
object LogoIndex {
    private const val LogosUrl = "https://iptv-org.github.io/api/logos.json"
    private const val ChannelsUrl = "https://iptv-org.github.io/api/channels.json"
    private const val MaxAgeMillis = 7L * 24 * 60 * 60 * 1000

    @Volatile private var byId: Map<String, String> = emptyMap()
    @Volatile private var byName: Map<String, String> = emptyMap()
    /** For a logo on Imgur, the same channel's logo kept somewhere else, where there is one. */
    @Volatile private var elsewhere: Map<String, String> = emptyMap()
    // Answers already worked out, per playlist entry, so a list is filled in once and not on every change.
    private val answers = java.util.concurrent.ConcurrentHashMap<String, String>()
    private const val None = ""

    val ready: Boolean get() = byId.isNotEmpty()

    fun elsewhere(logo: String): String? = elsewhere[logo]

    /** Any channel's logo on Imgur but [not]: to compare with (see [BlockedPictures]). */
    fun anyOnImgur(not: String): String? = byId.values.filter { onImgur(it) && it != not }.randomOrNull()

    /** Reads the saved index, refreshing it first when it is missing or over a week old. True when an index is ready. */
    suspend fun load(context: Context): Boolean = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, "logo-index.tsv")
        val fresh = file.isFile && System.currentTimeMillis() - file.lastModified() < MaxAgeMillis
        // A failed refresh keeps the old index (or none); the app works the same without it.
        if (!fresh) runCatching { download(file) }
        if (!file.isFile) return@withContext false
        runCatching { read(file) }.isSuccess && ready
    }

    /** The playlist entries, with a logo filled in where the playlist had none and the index has one. */
    fun fill(channels: List<Channel>): List<Channel> {
        if (!ready) return channels
        // A whole list at once (not the one channel being restored) says which pictures are shared.
        if (channels.size > 1) shared = sharedLogos(channels)
        val stand = shared
        return channels.map { channel ->
            // A picture the provider puts on many different channels (a country's flag, a package's
            // logo) is not the channel's own: its own is looked for, and the picture kept if none is found.
            if (!channel.logo.isNullOrBlank() && channel.logo !in stand) channel
            else {
                val url = answers.getOrPut(channel.key) { lookup(channel) ?: None }
                if (url == None) channel else channel.copy(logo = url).also { it.kindCache = channel.kindCache }
            }
        }
    }

    @Volatile private var shared: Set<String> = emptySet()

    private fun lookup(channel: Channel): String? {
        val id = channel.id.trim()
        byId[id]?.let { return it }
        // iptv-org ids may carry a feed: "France3.fr@Paris".
        byId[id.substringBefore('@')]?.let { return it }
        // The plain name first; the other spellings only when it is not known.
        byName[normalize(channel.name)]?.let { id -> byId[id]?.let { return it } }
        for (name in logoNames(channel.name)) byName[name]?.let { id -> byId[id]?.let { return it } }
        return null
    }

    /**
     * Logos of channels whose name matches [query], best first: the same name, then names that start
     * with it, then names that contain it. Empty when the index is not loaded.
     */
    fun search(query: String, limit: Int): List<String> {
        val q = normalize(query)
        if (q.length < 2) return emptyList()
        val scored = ArrayList<Pair<Int, String>>()
        for ((name, id) in byName) {
            val score = when {
                name == q -> 0
                name.startsWith(q) -> 1
                name.length >= 3 && q.startsWith(name) -> 2
                name.contains(q) -> 3
                else -> continue
            }
            byId[id]?.let { scored += score to it }
        }
        return scored.sortedBy { it.first }.map { it.second }.distinct().take(limit)
    }

    private val bracketed = Regex("""[(\[].*?[)\]]""")
    private val quality = Regex("""\b(hd|fhd|uhd|sd|4k|8k|hevc|h265|h264|backup|bk|raw|orig|\d{3,4}p)\b""")

    /** "MBC 3 HD (1080p)" and "mbc3" both become "mbc3". Arabic and other letters are kept. */
    fun normalize(name: String): String =
        name.lowercase().replace(bracketed, " ").replace(quality, " ").filter { it.isLetterOrDigit() }

    private fun read(file: File) {
        val ids = HashMap<String, String>()
        val names = HashMap<String, String>()
        val others = HashMap<String, String>()
        file.forEachLine { line ->
            val parts = line.split('\t')
            if (parts.size == 3) when (parts[0]) {
                "i" -> ids[parts[1]] = parts[2]
                "n" -> names.putIfAbsent(parts[1], parts[2])
                "o" -> others[parts[1]] = parts[2]
            }
        }
        byId = ids
        byName = names
        elsewhere = others
        answers.clear()
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "galsaTV-Android-App")
        }

    private fun download(target: File) {
        // 1. One logo per channel: in use, not SVG (the app cannot draw SVG), the main feed first.
        val logos = HashMap<String, String>()
        val ranks = HashMap<String, Int>()
        val others = HashMap<String, String>()
        val logoConnection = open(LogosUrl)
        try {
            if (logoConnection.responseCode !in 200..299) return
            JsonReader(InputStreamReader(logoConnection.inputStream, Charsets.UTF_8)).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    var channel: String? = null
                    var feed: String? = null
                    var inUse = true
                    var format = ""
                    var url: String? = null
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "channel" -> channel = reader.stringOrNull()
                            "feed" -> feed = reader.stringOrNull()
                            "in_use" -> inUse = if (reader.peek() == JsonToken.BOOLEAN) reader.nextBoolean() else { reader.skipValue(); true }
                            "format" -> format = reader.stringOrNull().orEmpty()
                            "url" -> url = reader.stringOrNull()
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    if (channel == null || url == null || !url.startsWith("http")) continue
                    if (format.equals("SVG", true) || url.endsWith(".svg", true)) continue
                    if (inUse && !onImgur(url)) others.putIfAbsent(channel, url)
                    val rank = (if (inUse) 2 else 0) + (if (feed == null) 1 else 0)
                    if (rank > (ranks[channel] ?: -1)) {
                        ranks[channel] = rank
                        logos[channel] = url
                    }
                }
                reader.endArray()
            }
        } finally {
            logoConnection.disconnect()
        }
        if (logos.isEmpty()) return

        // 2. Names (and other names) of the channels that have a logo.
        val names = HashMap<String, String>()
        val channelConnection = open(ChannelsUrl)
        try {
            if (channelConnection.responseCode in 200..299) {
                JsonReader(InputStreamReader(channelConnection.inputStream, Charsets.UTF_8)).use { reader ->
                    reader.beginArray()
                    while (reader.hasNext()) {
                        var id: String? = null
                        val found = ArrayList<String>(2)
                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "id" -> id = reader.stringOrNull()
                                "name" -> reader.stringOrNull()?.let { found += it }
                                "alt_names" -> if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                                    reader.beginArray()
                                    while (reader.hasNext()) reader.stringOrNull()?.let { found += it }
                                    reader.endArray()
                                } else reader.skipValue()
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()
                        if (id == null || id !in logos) continue
                        for (name in found) {
                            val key = normalize(name)
                            if (key.length >= 2) names.putIfAbsent(key, id)
                        }
                    }
                    reader.endArray()
                }
            }
        } finally {
            channelConnection.disconnect()
        }

        // 3. Saved as a small text file; written aside first so a cut-off download never leaves half an index.
        val temp = File(target.parentFile, target.name + ".part")
        temp.bufferedWriter().use { out ->
            for ((id, url) in logos) {
                if ('\t' in id || '\n' in id || '\t' in url || '\n' in url) continue
                out.write("i\t$id\t$url\n")
            }
            for ((id, other) in others) {
                val url = logos[id]?.takeIf { onImgur(it) } ?: continue
                if ('\t' in other || '\n' in other || '\t' in url || '\n' in url) continue
                out.write("o\t$url\t$other\n")
            }
            for ((name, id) in names) {
                if ('\t' in name || '\n' in name) continue
                out.write("n\t$name\t$id\n")
            }
        }
        if (!temp.renameTo(target)) {
            target.delete()
            temp.renameTo(target)
        }
    }

    private fun JsonReader.stringOrNull(): String? =
        if (peek() == JsonToken.STRING) nextString() else { skipValue(); null }
}

/** Whether a picture is kept on Imgur (see [BlockedPictures]). */
internal fun onImgur(url: String): Boolean = url.contains("imgur.com/")

/**
 * Pictures a provider puts on many different channels: used by four channels or more, under at
 * least three different names ("EG ON ENT", "EG CBC", "EG AL Hayah" all showing Egypt's flag).
 */
internal fun sharedLogos(channels: List<Channel>): Set<String> {
    val names = HashMap<String, MutableSet<String>>()
    val uses = HashMap<String, Int>()
    for (channel in channels) {
        val logo = channel.logo?.takeIf { it.isNotBlank() } ?: continue
        uses[logo] = (uses[logo] ?: 0) + 1
        names.getOrPut(logo) { HashSet() } += LogoIndex.normalize(channel.name)
    }
    return uses.filter { (logo, count) -> count >= 4 && (names[logo]?.size ?: 0) >= 3 }.keys
}

private val countryCodes: Set<String> by lazy {
    val codes = HashSet<String>()
    for (code in java.util.Locale.getISOCountries()) {
        codes += code
        runCatching { codes += java.util.Locale("", code).isO3Country }
    }
    codes += listOf("UK", "KSA", "GLF")
    codes
}

/**
 * The names a channel's logo is looked up by, best first, each as [LogoIndex.normalize] makes
 * it: the name itself, the name without the provider's decoration, and that without a country
 * code in front ("EG ON Sport 2 BK HD" -> "onsport2"), which providers add so that other apps
 * group the channels.
 */
internal fun logoNames(name: String): List<String> {
    val tidy = com.streamtv.ui.tidyName(name, "en")
    val words = tidy.split(' ').filter { it.isNotBlank() }
    val first = words.firstOrNull()
    val noCode = if (first != null && words.size > 1 && first.length in 2..3 && first.all { it in 'A'..'Z' } && first in countryCodes)
        words.drop(1).joinToString(" ") else null
    // A country written in front ("Tunisia Hannibal", "EG Egypt ON Drama"): the channel's own name after it.
    val noCountry = com.streamtv.ui.leadingCountry(noCode ?: tidy)?.second
    // "AL Sahel" is "Sahel TV" there: the article in front is tried without too.
    val noArticle = (noCountry ?: noCode ?: tidy).split(' ').let { w -> if (w.size > 1 && w[0].lowercase() in setOf("al", "el")) w.drop(1).joinToString(" ") else null }
    val names = listOfNotNull(name, tidy, noCode, noCountry, noArticle).map { LogoIndex.normalize(it) }.filter { it.length >= 2 }
    // The database writes "Al Insen TV" where a provider writes "AL Insen", and the other way round.
    return (names + names.map { if (it.endsWith("tv") && it.length > 4) it.dropLast(2) else it + "tv" }).distinct()
}
