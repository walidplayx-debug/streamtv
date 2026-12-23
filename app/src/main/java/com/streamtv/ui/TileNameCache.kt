package com.streamtv.ui

import com.streamtv.data.Channel
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The tiles' clean names, labels and quality badges of each channel list, kept on disk. Working
 * them out takes seconds for a big list on a TV, and the grid used to change a few seconds after it
 * appeared (labels and badges arriving, logos shrinking). Now a list is worked out once and read
 * back at start. A list is known by a fingerprint of what the results depend on (keys, names, logos,
 * categories, app language, [NAMING_RULES]): a new playlist, a picked logo or another language makes a
 * new one; an update of the app does not, unless it names tiles differently.
 */
object TileNameCache {
    /** One list: each channel's clean name, label and badge, in the list's order ("" for none). */
    class Entry(val names: Array<String>, val labels: Array<String>, val badges: Array<String>)

    private val known = ConcurrentHashMap<String, Entry>()
    private const val KEPT = 40

    /**
     * Raise by one whenever tiles' names, labels or badges come out differently, so that lists kept by the old
     * rules go. NamingRulesTest stops the build when the rules' code changes, as a reminder.
     */
    const val NAMING_RULES = 1

    fun fingerprint(channels: List<Channel>, language: String, rules: Int = NAMING_RULES): String {
        var h = (1125899906842597L xor language.hashCode().toLong()) * 31 + rules
        for (c in channels) {
            h = 31 * h + c.key.hashCode()
            h = 31 * h + c.name.hashCode()
            h = 31 * h + (c.logo?.hashCode() ?: 0)
            h = 31 * h + c.group.hashCode()
        }
        return java.lang.Long.toHexString(h) + "-" + channels.size
    }

    fun peek(print: String): Entry? = known[print]

    /** Reads the lists kept in [dir] (at start, away from the screen's thread). */
    fun load(dir: File) {
        val files = dir.listFiles()?.filter { !it.name.endsWith(".tmp") }?.sortedByDescending { it.lastModified() } ?: return
        for (file in files.drop(KEPT)) file.delete()
        for (file in files.take(KEPT)) runCatching {
            val rows = file.readLines().map { it.split('\t', limit = 3) }
            known.putIfAbsent(file.name, Entry(
                Array(rows.size) { rows[it].getOrElse(0) { "" } },
                Array(rows.size) { rows[it].getOrElse(1) { "" } },
                Array(rows.size) { rows[it].getOrElse(2) { "" } }
            ))
        }
    }

    /** Keeps [entry] for this session and writes it to [dir] for the next ones. */
    fun save(dir: File, print: String, entry: Entry) {
        known[print] = entry
        runCatching {
            dir.mkdirs()
            fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')
            val temp = File(dir, "$print.tmp")
            temp.bufferedWriter().use { out ->
                for (i in entry.names.indices) {
                    out.write(clean(entry.names[i])); out.write("\t")
                    out.write(clean(entry.labels[i])); out.write("\t")
                    out.write(clean(entry.badges[i])); out.write("\n")
                }
            }
            temp.renameTo(File(dir, print))
        }
    }
}
