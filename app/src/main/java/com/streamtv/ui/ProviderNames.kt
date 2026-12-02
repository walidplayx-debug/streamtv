package com.streamtv.ui

import com.streamtv.data.Channel

/*
 * Providers, Xtream ones above all, dress their names up: "VIP ⚡ Cinema Star's",
 * "شاهد الرياضية ➤ SHAHID SPORT", "Vip: BEIN Animal Planet HD", "Qu: سعد الغامدي".
 * These give the name a viewer should read. The stored name is never changed: the player's bar,
 * search and renaming still use it whole.
 */

private val arabicLetter = Regex("[\\u0600-\\u06FF]")
private val latinLetter = Regex("[A-Za-z]")

/** Arrows put between a name's Arabic and English halves. */
private val arrows = Regex("\\s*[➤►▶→⇒➜➔➡⮕»]\\s*")

/** " | ", " - " or " / " between two halves, spaces around it. */
private val bars = Regex("\\s+[|/\\-–]\\s+")

/** "VIP", alone or as a tag ("Vip:", "VIP |"): it only advertises the package. */
private val vipTag = Regex("(?i)(?<![\\p{L}\\p{N}])vip(?![\\p{L}\\p{N}])[\\s:|\\-–•]*")

private const val Edge = " \t:|-–•._*~,"

private fun isArabic(text: String) = arabicLetter.containsMatchIn(text) && !latinLetter.containsMatchIn(text)
private fun isLatin(text: String) = latinLetter.containsMatchIn(text) && !arabicLetter.containsMatchIn(text)

/** The half in the app's language: the Arabic one in Arabic, the Latin one otherwise; null when unclear. */
private fun pickHalf(halves: List<String>, appLanguage: String): String? {
    if (halves.size != 2) return null
    val arabic = halves.firstOrNull { isArabic(it) } ?: return null
    val latin = halves.firstOrNull { isLatin(it) } ?: return null
    // "Qu: سعد الغامدي" is a tag and a name, not two halves: the Latin side must be a word.
    if (latin.count { it.isLetter() } < 3) return null
    return if (appLanguage == "ar") arabic else latin
}

/** Emoji and pictographs (⚡, 🫤, ★...), and the joiners and variation marks that come with them. */
private fun withoutSymbols(text: String): String {
    val out = StringBuilder()
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        val type = Character.getType(cp)
        // Emoji newer than the TV's Android (🫤) are "unassigned" there: anything past 0x1F000 counts.
        val symbol = type == Character.OTHER_SYMBOL.toInt() || cp >= 0x1F000 || cp in 0x2600..0x27BF ||
            cp in 0xFE00..0xFE0F || cp == 0x200D || cp == 0x20E3
        out.append(if (symbol) " " else String(Character.toChars(cp)))
        i += Character.charCount(cp)
    }
    return out.toString()
}

/**
 * The name to show: the half in the app's language when the name has an Arabic and an English
 * half, without emoji, symbols or a "VIP" tag. [pickSide] false keeps both halves.
 * "شاهد الرياضية ➤ SHAHID SPORT" -> "SHAHID SPORT" (English), "شاهد الرياضية" (Arabic);
 * "VIP ⚡ Cinema Star's" -> "Cinema Star's"; "Vip: BEIN Animal Planet HD" -> "BEIN Animal Planet HD".
 */
fun tidyName(raw: String, appLanguage: String, pickSide: Boolean = true): String {
    var name = raw
    val byArrow = raw.split(arrows).filter { it.isNotBlank() }
    if (byArrow.size > 1) {
        name = (if (pickSide) pickHalf(byArrow, appLanguage) else null) ?: byArrow.joinToString(" · ")
    } else if (pickSide) {
        pickHalf(raw.split(bars).filter { it.isNotBlank() }, appLanguage)?.let { name = it }
    }
    name = vipTag.replace(withoutSymbols(name), " ")
    name = name.replace(Regex("\\s+"), " ").trim { it in Edge }
    return name.ifBlank { raw.trim() }
}

/**
 * Section titles for the side list, each in the app's language when the provider gives two; when
 * two sections would then read the same ("بي ان سبورت ➤ beIN SD", "بي ان سبورت ➤ beIN HD" in
 * Arabic), those take their other half, and failing that both.
 */
fun sectionTitles(names: List<String>, appLanguage: String): List<String> {
    val first = names.map { tidyName(it, appLanguage) }
    val clash = first.groupingBy { it.lowercase() }.eachCount()
    val other = if (appLanguage == "ar") "en" else "ar"
    val second = names.mapIndexed { i, name -> if ((clash[first[i].lowercase()] ?: 0) > 1) tidyName(name, other) else first[i] }
    val clash2 = second.groupingBy { it.lowercase() }.eachCount()
    return names.mapIndexed { i, name -> if ((clash2[second[i].lowercase()] ?: 0) > 1) tidyName(name, appLanguage, pickSide = false) else second[i] }
}

private val qualityWords = setOf("hd", "fhd", "uhd", "sd", "4k", "8k", "hevc", "h265", "h264", "720p", "1080p", "2160p", "480p", "360p", "tv")

/** A word that says something of its own: has a letter, and is not a quality mark. */
private fun meaningful(word: String) = word.any { it.isLetter() } && word.lowercase().trim { it in Edge } !in qualityWords

/**
 * The name on each channel's tile. Beyond [tidyName], the words every channel of a provider's
 * category starts with are left out, since the category already says them: in "beIN" the
 * channels "BEIN Drama 1", "BEIN Animal Planet HD" read "Drama 1", "Animal Planet HD"; in
 * "Quran", "Qu: سعد الغامدي" reads "سعد الغامدي". A name keeps enough to tell what it is: "Alwan
 * Sport 1" next to "Alwan Sport 2" reads "Sport 1", never a bare "1". Returns channel key -> name.
 */
fun tileNames(channels: List<Channel>, appLanguage: String): Map<String, String> {
    val out = HashMap<String, String>()
    for (group in channels.groupBy { it.group }.values) {
        val words = group.map { tidyName(it.name, appLanguage).split(' ').filter { w -> w.isNotBlank() }.toMutableList() }
        // At most three lead words, each shared by at least seven channels in ten.
        if (group.size >= 3) repeat(3) {
            val lead = words.mapNotNull { it.firstOrNull()?.lowercase()?.trim { c -> c in Edge }?.takeIf { w -> w.isNotEmpty() } }
            val (word, count) = lead.groupingBy { it }.eachCount().maxByOrNull { it.value } ?: return@repeat
            if (count * 10 < group.size * 7) return@repeat
            for (w in words) {
                if (w.firstOrNull()?.lowercase()?.trim { c -> c in Edge } != word) continue
                if (w.drop(1).any { meaningful(it) }) w.removeAt(0)
            }
        }
        group.forEachIndexed { i, channel -> out[channel.key] = words[i].joinToString(" ").trim { it in Edge }.ifBlank { tidyName(channel.name, appLanguage) } }
    }
    return out
}
