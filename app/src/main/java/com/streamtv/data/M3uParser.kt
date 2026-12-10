successfully downloaded text file (SHA: bdfc1c8833d374b8d7938f2e30f92e81fda2ab48)package com.streamtv.data

private fun displayTitle(line: String): String {
    var quote: Char? = null
    line.forEachIndexed { index, char ->
        if ((char == '"' || char == 39.toChar()) && (quote == null || quote == char)) {
            quote = if (quote == null) char else null
        } else if (char == ',' && quote == null) {
            return line.substring(index + 1).trim()
        }
    }
    return ""
}

private val attribute = Regex("""([\w-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s,]+))""")

object M3uParser {
    fun parse(text: String): List<Channel> = parse(text.lineSequence())

    /**
     * Reads the playlist line by line, so a very large one (tens of megabytes) never has to sit
     * in memory as a single string. The reader is closed when done.
     */
    fun parse(reader: java.io.Reader): List<Channel> = reader.buffered().useLines { parse(it) }

    /** Like [parse], keeping only the entries whose stream address passes [keep]. */
    fun parse(reader: java.io.Reader, keep: (String) -> Boolean): List<Channel> = reader.buffered().useLines { parse(it, keep) }

    /**
     * The TV guide the last playlist read names in its first line ("#EXTM3U url-tvg=…" or
     * "x-tvg-url=…"; the first address when it lists several), or null.
     */
    @Volatile var lastGuideUrl: String? = null
        private set

    /** The TV guide a playlist's first line ("#EXTM3U …") names, or null. */
    fun guideUrl(header: String): String? {
        val values = attribute.findAll(header).associate { m ->
            m.groupValues[1].lowercase() to (m.groupValues[2].ifEmpty { m.groupValues[3].ifEmpty { m.groupValues[4] } })
        }
        return (values["url-tvg"] ?: values["x-tvg-url"])
            ?.split(',')?.map { it.trim() }?.firstOrNull { it.startsWith("http") }
    }

    private fun parse(source: Sequence<String>, keep: (String) -> Boolean = { true }): List<Channel> {
        lastGuideUrl = null
        val reader = M3uBatchReader(source, keep)
        val result = mutableListOf<Channel>()
        while (true) {
            val batch = reader.nextBatch(1000)
            if (batch.isEmpty()) break
            result += batch
        }
        lastGuideUrl = reader.guideUrl
        return result
    }
}

/**
 * An M3U playlist read in batches, so a huge one never sits in memory as one list: the caller
 * takes up to [nextBatch] channels at a time and writes each batch away before asking for the
 * next. Only the (id, url) pairs already seen are kept, for de-duplication. It does not close
 * the lines it reads; the caller owns them.
 */
class M3uBatchReader(lines: Sequence<String>, private val keep: (String) -> Boolean = { true }) {
    // A byte-order mark may start the first line; it is not whitespace, so trim() keeps it.
    private val lines = lines.map { it.removePrefix("\uFEFF").trim().removeSuffix("\r") }.iterator()
    // Seen (id, url) pairs. A set keeps big playlists (tens of thousands of entries) fast.
    private val seen = HashSet<String>()
    private var info: String? = null
    // Player name and referrer a playlist asks for (#EXTVLCOPT lines, or attributes on #EXTINF).
    private val options = LinkedHashMap<String, String>()
    /** Channels handed out so far. */
    var total: Int = 0
        private set
    /** The TV guide the playlist's first line names, once it has been read; null until then. */
    var guideUrl: String? = null
        private set

    /** The next batch of up to [size] channels, or empty when the playlist is done. */
    fun nextBatch(size: Int = 1000): List<Channel> {
        require(size > 0) { "batch size must be positive" }
        val batch = ArrayList<Channel>(size)
        while (batch.size < size && lines.hasNext()) {
            val line = lines.next()
            when {
                line.startsWith("#EXTM3U", true) -> guideUrl = M3uParser.guideUrl(line)
                line.startsWith("#EXTINF", true) -> { info = line; options.clear() }
                line.startsWith("#EXTVLCOPT", true) -> {
                    val option = line.substringAfter(':')
                    val value = option.substringAfter('=', "").trim()
                    when (option.substringBefore('=').trim().lowercase()) {
                        "http-user-agent" -> options["User-Agent"] = value
                        "http-referrer", "http-referer" -> options["Referer"] = value
                        "http-origin" -> options["Origin"] = value
                    }
                }
                line.isNotEmpty() && !line.startsWith("#") && info != null && !keep(line) -> info = null
                line.isNotEmpty() && !line.startsWith("#") && info != null -> {
                    val raw = info
                    val attrs = attribute.findAll(raw).associate { m ->
                        m.groupValues[1].lowercase() to (m.groupValues[2].ifEmpty { m.groupValues[3].ifEmpty { m.groupValues[4] } })
                    }
                    val title = displayTitle(raw).ifEmpty { attrs["tvg-name"] ?: "Channel ${total + 1}" }
                    attrs["user-agent"]?.takeIf { it.isNotBlank() }?.let { options.putIfAbsent("User-Agent", it) }
                    (attrs["http-referrer"] ?: attrs["referrer"])?.takeIf { it.isNotBlank() }?.let { options.putIfAbsent("Referer", it) }
                    // Kept on the address after a "|", where the player reads them (and where some
                    // playlists already write them).
                    val url = if (options.isEmpty() || '|' in line) line
                        else line + "|" + options.entries.joinToString("&") { (k, v) -> k + "=" + java.net.URLEncoder.encode(v, "UTF-8") }
                    val id = attrs["tvg-id"]?.takeIf { it.isNotBlank() } ?: "$title|$url"
                    if (seen.add(id + "\u0000" + url)) {
                        // "#EXTINF:-1" is a channel; a running time of a minute or more is a film or episode.
                        val seconds = raw.substringAfter(':').trimStart().takeWhile { it.isDigit() || it == '.' || it == '-' }.toDoubleOrNull() ?: -1.0
                        batch += Channel(id, title, url, attrs["tvg-logo"], attrs["group-title"]?.takeUnless { it.equals("Undefined", true) } ?: "Other",
                            attrs["tvg-country"] ?: "", attrs["tvg-language"] ?: "", onDemand = seconds >= 60.0)
                        total++
                    }
                    info = null
                }
            }
        }
        return batch
    }
}
