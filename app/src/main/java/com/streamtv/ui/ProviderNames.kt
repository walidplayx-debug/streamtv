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

/** Arrows put between a name's Arabic and English halves ("ام بي سي ➤ MBC", "الشروق ➢ SUNRISE"). */
private val arrows = Regex("\\s*[➢➣➤►▶→⇒➜➔➡⮕»➝➞➟➠➥➦➧➨]\\s*")

/** "VIP", alone or as a tag ("Vip:", "VIP |", "VİP"): it only advertises the package. */
private val vipTag = Regex("(?i)(?<![\\p{L}\\p{N}])vip(?![\\p{L}\\p{N}])[\\s:|\\-–•]*")

/** A short tag in front of a name: "[osn] ", "(ar) ", "KD | ", "Sh: ", "Ar.jo: ". */
private val bracketTag = Regex("^\\s*[\\[(][^\\])]{1,12}[\\])]\\s*")
private val codeTag = Regex("^\\s*[A-Za-z]{1,4}(?:[.-][A-Za-z]{1,4})?\\s*[:|]+\\s*")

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

/** Small capitals some providers write quality in ("ʜᴅ", "ꜰʜᴅ", "ʀᴀᴡ"), as plain letters. */
private val smallCaps = mapOf(
    'ᴀ' to 'A', 'ʙ' to 'B', 'ᴄ' to 'C', 'ᴅ' to 'D', 'ᴇ' to 'E', 'ꜰ' to 'F', 'ɢ' to 'G', 'ʜ' to 'H', 'ɪ' to 'I',
    'ᴊ' to 'J', 'ᴋ' to 'K', 'ʟ' to 'L', 'ᴍ' to 'M', 'ɴ' to 'N', 'ᴏ' to 'O', 'ᴘ' to 'P', 'ǫ' to 'Q', 'ʀ' to 'R',
    'ꜱ' to 'S', 'ᴛ' to 'T', 'ᴜ' to 'U', 'ᴠ' to 'V', 'ᴡ' to 'W', 'ʏ' to 'Y', 'ᴢ' to 'Z', 'İ' to 'I'
)

/**
 * Plain text: emoji and pictographs (⚡, ™, 🫤, ★) and invisible marks (direction marks, joiners)
 * out, odd spaces made plain, small capitals and superscripts ("ᵖᵒʳᵗᵘᵍᵃˡ") made plain letters.
 */
private fun plain(text: String): String {
    val out = StringBuilder()
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        val type = Character.getType(cp)
        i += Character.charCount(cp)
        // Emoji newer than the TV's Android (🫤) are "unassigned" there: anything past 0x1F000 counts.
        val symbol = type == Character.OTHER_SYMBOL.toInt() || cp >= 0x1F000 || cp in 0x2600..0x27BF || cp == 0x2122 ||
            cp in 0xFE00..0xFE0F || cp == 0x20E3
        when {
            symbol -> out.append(' ')
            type == Character.FORMAT.toInt() -> {}
            Character.isSpaceChar(cp) -> out.append(' ')
            else -> out.append((if (cp <= 0xFFFF) smallCaps[cp.toChar()] else null) ?: String(Character.toChars(cp)))
        }
    }
    return java.text.Normalizer.normalize(out, java.text.Normalizer.Form.NFKC)
}

/** A word that says something of its own: has a letter, and is not a quality mark. */
private fun meaningful(word: String) = word.any { it.isLetter() } && word.lowercase().trim { it in Edge || it == '+' } !in qualityWords

private fun hasMeaning(text: String) = text.split(' ').any { meaningful(it) }

/**
 * The name to show: the half in the app's language when the name has an Arabic and an English
 * half, without emoji, symbols, a "VIP" tag or a short tag in front. [pickSide] false keeps both halves.
 * "شاهد الرياضية ➤ SHAHID SPORT" -> "SHAHID SPORT" (English), "شاهد الرياضية" (Arabic);
 * "VİP ⚡ Cinema Star's" -> "Cinema Star's"; "[osn] OSN Action" -> "OSN Action"; "KD | MR BEAN" -> "MR BEAN".
 */
fun tidyName(raw: String, appLanguage: String, pickSide: Boolean = true): String {
    fun clean(part: String): String {
        var name = vipTag.replace(plain(part), " ").replace(Regex("\\s+"), " ")
        // Tags in front go while what is left still says something ("MBC : 1 4K" keeps "MBC").
        // A bracketed tag ("[nl] 192 TV") goes whenever something is left.
        repeat(2) {
            bracketTag.replaceFirst(name, "").let { rest -> if (rest != name && rest.any { it.isLetterOrDigit() }) name = rest }
            codeTag.replaceFirst(name, "").let { rest -> if (rest != name && hasMeaning(rest)) name = rest }
        }
        // Loose marks (":", "*", "•") say nothing, and a word said twice ("ʜᴅ HD") once is enough.
        val words = ArrayList<String>()
        for (w in name.split(' ')) if (w.isNotEmpty() && !w.all { it in Edge } && !w.equals(words.lastOrNull(), ignoreCase = true)) words += w
        return words.joinToString(" ").trim { it in Edge }
    }
    val halves = raw.split(arrows).map { clean(it) }.filter { it.isNotBlank() }
    val name = if (halves.size > 1) (if (pickSide) pickHalf(halves, appLanguage) else null) ?: halves.joinToString(" · ")
        else halves.firstOrNull().orEmpty()
    return name.ifBlank { raw.trim() }
}

private val squareTag = Regex("\\[[^\\]]*]")
private val pipeCode = Regex("^\\s*[A-Z]{2,4}\\s*\\|\\s*")
private val bracketYear = Regex("\\(\\s*(?:19|20)\\d\\d\\s*\\)")
/** A bare year at the end, up to 2030: "Blade Runner 2049" and "Wonder Woman 1984" are names. */
private val endYear = Regex("\\s+20(?:[0-2]\\d|30)$")
/** "S01", "S02E05": two digits or an episode, so "Samsung S9" stays. */
private val seasonCode = Regex("(?i)(?<![\\p{L}\\p{N}])S(\\d{2}|\\d(?=\\s?E\\d))(?!\\d)")
private val ordinals = listOf("الثاني", "الثالث", "الرابع", "الخامس", "السادس", "السابع", "الثامن", "التاسع", "العاشر")

/**
 * A film's or series' name under its poster (owner, 8 Dec): without the provider's code, tags, year and
 * season mark, or anything repeated after the mark; a later season or part is its number: "أشغال شقة 2".
 * The title's own page keeps the provider's name.
 */
fun posterTitle(raw: String): String = twoNames(raw) ?: oneName(raw)

private val nameBreak = Regex("\\s+[-–|]\\s+")
private val partWords = Regex("\\s*(?:الجزء|الموسم)\\s*(\\d{1,2}|الأول|الاول|" + ordinals.joinToString("|") + ")")

/**
 * "Teşkilat - المنظمة الجزء الثالث" (owner, 8 Dec): the Latin name on top, the Arabic one under it, a later
 * part as its number after both. Null when the name is not such a pair.
 */
private fun twoNames(raw: String): String? {
    val halves = plain(raw).split(arrows).flatMap { it.split(nameBreak) }
    if (halves.size != 2) return null
    var part = 1
    val names = halves.map { half ->
        val word = partWords.find(half)?.groupValues?.get(1)
        val season = seasonCode.find(half)?.groupValues?.get(1)?.toInt()
        val said = word?.let { it.toIntOrNull() ?: (ordinals.indexOf(it) + 2).coerceAtLeast(1) } ?: season ?: 1
        part = maxOf(part, said)
        oneName(partWords.replace(seasonCode.find(half)?.let { half.substring(0, it.range.first) } ?: half, ""))
    }
    val latin = names.firstOrNull { isLatin(it) } ?: return null
    val arabic = names.firstOrNull { isArabic(it) } ?: return null
    return listOf(latin, arabic).joinToString("\n") { if (part > 1 && !it.endsWith(" $part")) "$it $part" else it }
}

private fun oneName(raw: String): String {
    var name = pipeCode.replaceFirst(squareTag.replace(plain(raw), " "), "")
    var season = 1
    seasonCode.find(name)?.let { mark ->
        val before = name.substring(0, mark.range.first)
        if (before.any { it.isLetterOrDigit() }) {
            season = mark.groupValues[1].toInt()
            name = before
        }
    }
    fun tidy(text: String) = text.replace(Regex("\\s+"), " ").trim { it in Edge }
    name = tidy(bracketYear.replace(name, " "))
    name = tidy(endYear.replace(name, ""))
    // A part the name says in words ("الجزء الثاني", "الجزء 3") is written as its number (owner, 9 Dec).
    partWords.find(name)?.let { said ->
        val word = said.groupValues[1]
        val number = word.toIntOrNull() ?: (ordinals.indexOf(word) + 2).coerceAtLeast(1)
        name = tidy(name.removeRange(said.range))
        if (number > season) season = number
    }
    if (season > 1 && !name.contains("part ", ignoreCase = true)) {
        // "فلوجة 2" of season 2: the number says the same as the part.
        name = tidy(name.replace(Regex("(?<!\\d)$season$"), "")) + " $season"
    }
    return name.ifBlank { raw.trim() }
}

/**
 * Section titles for the side list, each in the app's language when the provider gives two; when
 * two sections would then read the same ("بي ان سبورت ➤ beIN SD", "بي ان سبورت ➤ beIN HD" in
 * Arabic), those take their other half when it tells them apart.
 */
fun sectionTitles(names: List<String>, appLanguage: String): List<String> {
    val first = names.map { tidyName(it, appLanguage) }
    val clash = first.groupingBy { it.lowercase() }.eachCount()
    val other = if (appLanguage == "ar") "en" else "ar"
    val second = names.mapIndexed { i, name -> if ((clash[first[i].lowercase()] ?: 0) > 1) tidyName(name, other) else first[i] }
    val taken = (first + second).groupingBy { it.lowercase() }.eachCount()
    // The other half only where it tells the section apart; a provider's true duplicates ("MBC" and
    // "MBC VIP") keep the app's language.
    return names.indices.map { i -> sectionCase(if (second[i] != first[i] && (taken[second[i].lowercase()] ?: 0) == 1) second[i] else first[i]) }
}

/** A name as search compares it: small letters and digits, symbols as spaces, Arabic marks dropped. */
private fun searchForm(text: String): String {
    val out = StringBuilder()
    for (c in text.lowercase()) when {
        c.isLetterOrDigit() -> out.append(c)
        Character.getType(c) == Character.NON_SPACING_MARK.toInt() -> {}
        else -> if (out.isNotEmpty() && out.last() != ' ') out.append(' ')
    }
    return out.toString().trimEnd()
}

/**
 * How close a name is to what was typed (owner, 9 Dec): 0 the same, 1 starts with it, 2 a word starts with it,
 * 3 inside a word; null when not in the name. Symbols count for nothing ("go" finds "Go!").
 */
fun searchRank(name: String, query: String): Int? {
    val q = searchForm(query).ifEmpty { return null }
    val n = searchForm(name)
    return when {
        n == q -> 0
        n.startsWith(q) -> 1
        " $q" in " $n" -> 2
        q in n -> 3
        else -> null
    }
}

/** Closest first, then the shorter name; otherwise the provider's order. */
fun <T> searchOrder(query: String, name: (T) -> String): Comparator<T> =
    compareBy<T>({ searchRank(name(it), query) ?: Int.MAX_VALUE }, { searchForm(name(it)).length })

/**
 * Movies/Series lists named in two languages with nothing between (owner, 9 Dec: "Lebanese لبنان", "Syrian مسلسلات
 * سورية"): the Arabic words in Arabic, the Latin ones otherwise. Numbers at either end stay ("World Cup 2026"). A name
 * that is not one Arabic and one Latin run, or whose half would read like another list's, stays whole.
 */
fun sectionHalves(names: List<String>, appLanguage: String): List<String> {
    fun half(name: String): String? {
        val words = name.split(' ').filter { it.isNotBlank() }
        fun script(w: String) = if (isArabic(w)) 'A' else if (isLatin(w)) 'L' else if (arabicLetter.containsMatchIn(w)) 'X' else 'N'
        val first = words.indexOfFirst { script(it) != 'N' }
        val last = words.indexOfLast { script(it) != 'N' }
        if (first < 0) return null
        // Runs of one script; a number between them goes with the run before it.
        val runs = ArrayList<Pair<Char, MutableList<String>>>()
        for (w in words.subList(first, last + 1)) {
            val s = script(w).takeUnless { it == 'N' } ?: runs.last().first
            if (s == 'X') return null
            if (runs.lastOrNull()?.first == s) runs.last().second += w else runs += s to mutableListOf(w)
        }
        if (runs.size != 2) return null
        val latin = runs.first { it.first == 'L' }.second
        if (latin.sumOf { w -> w.count { it.isLetter() } } < 3) return null
        val picked = runs.first { it.first == (if (appLanguage == "ar") 'A' else 'L') }.second
        return (words.subList(0, first) + picked + words.subList(last + 1, words.size)).joinToString(" ")
    }
    val picked = names.map { half(it) }
    val count = picked.filterNotNull().groupingBy { it.lowercase() }.eachCount()
    return names.indices.map { i -> picked[i]?.takeIf { count[it.lowercase()] == 1 } ?: names[i] }
}

/**
 * A list's name as the side lists write it (owner, 8 Dec): a word in capitals gets only its first letter large,
 * "BEIN SPORTS HD" -> "Bein Sports HD". Quality marks (HD, SD, FHD, 4K…) and short capital words, which are mostly
 * names (MBC, OSN, TV), stay as they are; words already in mixed case and other scripts are left alone.
 * "beIN" is the one mixed-case exception: the owner writes it "Bein", so every spelling of it reads that way.
 */
fun sectionCase(name: String): String = name.split(' ').joinToString(" ") { word ->
    if (word.equals("bein", ignoreCase = true)) "Bein"
    else {
    val letters = word.filter { it.isLetter() }
    val capitals = letters.length > 3 && letters.all { it in 'A'..'Z' || it in 'À'..'Þ' }
    if (!capitals || word.lowercase() in qualityWords) word else word.first() + word.drop(1).lowercase()
    }
}

internal val qualityWords = setOf("hd", "fhd", "uhd", "sd", "4k", "8k", "hdr", "hevc", "h265", "h264", "720p", "1080p", "2160p", "480p", "360p", "720", "1080", "tv")

/**
 * The name on each channel's tile. Beyond [tidyName], the words every channel of a provider's
 * category starts with are left out, since the category already says them: in "beIN" the
 * channels "BEIN Drama 1", "BEIN Animal Planet HD" read "Drama 1", "Animal Planet HD"; in
 * "Quran", "Qu: سعد الغامدي" reads "سعد الغامدي". A name keeps enough to tell what it is: "Alwan
 * Sport 1" next to "Alwan Sport 2" reads "Sport 1", never a bare "1". Returns channel key -> name.
 */
fun tileNames(channels: List<Channel>, appLanguage: String, checkpoint: () -> Unit = {}): Map<String, String> {
    val out = HashMap<String, String>()
    val countries = categoryCountries(channels.mapTo(HashSet()) { it.group })
    for (group in channels.groupBy { it.group }.values) {
        // [checkpoint] throws once the list is no longer wanted (another section opened), so the work stops there.
        checkpoint()
        // The category's own country in front of a name ("Tunisia NAT 2" in "تونس ➤ Tunisia") goes:
        // the category says it. Another country stays ("Saudi Quran" among the Quran channels).
        val country = countries[group.first().group]?.singleOrNull()
        val words = group.map { channel ->
            val tidy = tidyName(channel.name, appLanguage)
            val own = leadingCountry(tidy)?.takeIf { it.first == country }?.second ?: tidy
            own.split(' ').filter { w -> w.isNotBlank() }.toMutableList()
        }
        // At most three lead words, each shared by at least seven channels in ten.
        if (group.size >= 3) repeat(3) {
            val lead = words.mapNotNull { it.firstOrNull()?.lowercase()?.trim { c -> c in Edge }?.takeIf { w -> w.isNotEmpty() } }
            val (word, count) = lead.groupingBy { it }.eachCount().maxByOrNull { it.value } ?: return@repeat
            if (count * 10 < group.size * 7) return@repeat
            for (w in words) {
                if (w.firstOrNull()?.lowercase()?.trim { c -> c in Edge } != word) continue
                // Never down to a bare number or letter: "BEIN Sport 2 A" reads "Sport 2 A", not "2 A".
                if (w.size > 1 && !w[1].first().isDigit() && w.drop(1).any { meaningful(it) && it.count(Char::isLetter) >= 2 }) w.removeAt(0)
            }
        }
        group.forEachIndexed { i, channel -> out[channel.key] = words[i].joinToString(" ").trim { it in Edge }.ifBlank { tidyName(channel.name, appLanguage) } }
    }
    return out
}
