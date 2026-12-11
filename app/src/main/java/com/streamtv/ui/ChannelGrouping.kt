package com.streamtv.ui

import androidx.compose.ui.Modifier
import com.streamtv.data.Channel
import com.streamtv.data.DefaultClassificationRegistry
import com.streamtv.data.PlaylistClassifier
import com.streamtv.data.SourceGroupRef
import com.streamtv.data.detectedLanguage
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.util.Locale

/** How the Live TV side list divides the channels; chosen in Settings › Playlist. */
enum class GroupMode(val key: String, val label: String, val heading: String) {
    Provider("provider", "Provider", "BY PROVIDER"),
    Language("language", "Language", "BY LANGUAGE"),
    Country("country", "Country", "BY COUNTRY"),
    Genre("genre", "Genre", "BY GENRE"),
    /** Countries as in "Country", with the packages kept whole: those of no country first (owner, 11 Dec). */
    Enhanced("enhanced", "Enhanced", "ENHANCED");

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: Provider
    }
}

/** One entry of the side list: what is saved as the choice, what is shown, its channels and, for a country, its code (for the flag). */
class ChannelSection(
    val token: String, val title: String, val channels: List<Channel>, val flag: String? = null,
    /** For a provider's category: the one country it is for, when that is known ("FR ⚡ CINEMA": FR). */
    val country: String? = null,
    /** "Enhanced": the package this entry belongs to (its id), */
    val brand: String? = null,
    /** the country whose entry it sits under (a package of that country; its channels are in that entry too), */
    val within: String? = null,
    /** and the heading it is folded under. */
    val fold: String? = null
)

/**
 * The side list's sections for a mode. A channel can sit in several (two languages, two
 * countries, two genres); what cannot be placed goes to "Other", always last.
 * Provider: the playlist's own categories, in its order (the token is the category name).
 * Language and Country: from the playlist's language and country tags; failing those, from a
 * prefix such as "AR | " or "FR: " on the category or the name; most channels first.
 * Genre: the categories mapped onto a short set (News, Sports...), combined ones like
 * "Comedy;Kids" split, in a fixed order.
 */
fun channelSections(live: List<Channel>, mode: GroupMode, appLanguage: String): List<ChannelSection> = when (mode) {
    GroupMode.Provider -> {
        val groups = live.groupBy { it.group.ifBlank { "Other" } }.toList()
        // Shown without the provider's decoration ("VIP ⚡", "عربي ➤ English"); saved by the name itself.
        val countries = categoryCountries(groups.map { it.first })
        groups.zip(sectionTitles(groups.map { it.first }, appLanguage)).map { (group, title) ->
            ChannelSection(group.first, title, group.second, country = countries[group.first]?.singleOrNull())
        }
    }
    GroupMode.Language -> {
        val shownIn = Locale.forLanguageTag(appLanguage)
        // The app's language first, then Arabic, then the rest by size.
        ranked(live, { code -> if (code == appLanguage) 0 else if (code == "ar") 1 else 2 }) { languagesOf(it) }.map { (code, list) ->
            ChannelSection("__lang:$code", if (code == OTHER) "Other" else languageName(code, shownIn), list)
        }
    }
    GroupMode.Country -> {
        val shownIn = Locale.forLanguageTag(appLanguage)
        // Countries speaking the app's language first, then the Arab countries, then the rest; by size within each.
        val byCategory = categoryCountries(live.mapTo(HashSet()) { it.group })
        val byCountry = ranked(live, { code -> CountryLanguage[code].let { if (it == appLanguage) 0 else if (it == "ar") 1 else 2 } }) { countriesOf(it, byCategory) }
        // A playlist that names the country of hardly any channel (many Xtream providers) would be
        // one "Other" holding everything: its own categories say more.
        val unplaced = byCountry.firstOrNull { it.first == OTHER }?.second?.size ?: 0
        if (live.isNotEmpty() && unplaced * 10 >= live.size * 8) channelSections(live, GroupMode.Provider, appLanguage)
        else byCountry.map { (code, list) ->
            if (code == OTHER) ChannelSection("__country:$code", "Other", list)
            else ChannelSection("__country:$code", countryName(code, shownIn), list, flag = code)
        }
    }
    GroupMode.Genre -> {
        val byGenre = LinkedHashMap<String, MutableList<Channel>>()
        for (channel in live) for (genre in genresOf(channel)) byGenre.getOrPut(genre) { mutableListOf() } += channel
        (Genres.map { it.first } + "Other").mapNotNull { name -> byGenre[name]?.let { ChannelSection("__genre:$name", name, it) } }
    }
    GroupMode.Enhanced -> enhancedSections(live, appLanguage)
}

/**
 * The entries of "Enhanced", flat ([byPackage] folds them): the categories of a package that names no
 * country (beIN, OSN), in the provider's order; then the countries as "Country" lists them, each
 * followed by its own packages; then the other categories that name no country.
 */
private fun enhancedSections(live: List<Channel>, appLanguage: String): List<ChannelSection> {
    val shownIn = Locale.forLanguageTag(appLanguage)
    val groups = live.groupBy { it.group.ifBlank { "Other" } }
    val titles = groups.keys.zip(sectionTitles(groups.keys.toList(), appLanguage)).toMap()
    val byCategory = categoryCountries(groups.keys)
    val brands = groups.keys.associateWith { brandOf(it) }
    val whole = groups.keys.filter { brands[it] != null && byCategory[it].isNullOrEmpty() }.toSet()
    val packages = groups.filterKeys { it in whole }.map { (group, list) ->
        val title = titles.getValue(group)
        ChannelSection(group, if (brands[group] == "bein") sportsBeinTitle(title, list) else title, list, brand = brands[group])
    }
    val rest = live.filter { it.group.ifBlank { "Other" } !in whole }
    val byCountry = ranked(rest, { code -> CountryLanguage[code].let { if (it == appLanguage) 0 else if (it == "ar") 1 else 2 } }) { countriesOf(it, byCategory) }
    val countries = byCountry.filter { it.first != OTHER }.flatMap { (code, list) ->
        val own = LinkedHashMap<String, MutableList<Channel>>()
        for (channel in list) brands[channel.group.ifBlank { "Other" }]?.let { own.getOrPut(it) { mutableListOf() } += channel }
        listOf(ChannelSection("__country:$code", countryName(code, shownIn), list, flag = code)) +
            own.map { (brand, channels) -> ChannelSection("__country:$code:$brand", brandName(brand), channels, brand = brand, within = code) }
    }
    val unplaced = byCountry.firstOrNull { it.first == OTHER }?.second.orEmpty().groupBy { it.group.ifBlank { "Other" } }
    val others = groups.keys.mapNotNull { group -> unplaced[group]?.let { ChannelSection(group, titles.getValue(group), it) } }
    return packages + countries + others
}

/**
 * [enhancedSections] folded: a package with several categories under its name, countries under their
 * region with their packages after them, and the rest under "Other". Hidden entries are simply absent.
 */
fun byPackage(sections: List<ChannelSection>): Pair<List<ChannelSection>, Map<String, String>> {
    val packages = sections.filter { it.brand != null && it.within == null }.groupBy { it.brand!! }
    val (regional, regionHeads) = byRegion(sections.filter { it.flag != null })
    val within = sections.filter { it.within != null }.groupBy { it.within!! }
    val others = sections.filter { it.flag == null && it.brand == null }
    val out = ArrayList<ChannelSection>(sections.size)
    val heads = HashMap<String, String>()
    for ((brand, list) in packages) {
        if (list.size < 2) { out += list; continue }
        // "Bein Sports" when the whole package is sports (owner, 11 Dec): the provider wrote only
        // "bein" and the channels inside are sports channels; a mixed package keeps the brand name.
        val name = if (brand == "bein" && list.all(::isSportsBeinSection)) "Bein Sports" else brandName(brand)
        heads[list.first().token] = name
        out += list.map { it.folded(name) }
    }
    var region = ""
    for (country in regional) {
        regionHeads[country.token]?.let { region = it; heads[country.token] = it }
        out += country.folded(region)
        out += within[country.flag].orEmpty().map { it.folded(region) }
    }
    others.firstOrNull()?.let { heads[it.token] = "Other" }
    out += others.map { it.folded("Other") }
    return out to heads
}

private fun ChannelSection.folded(under: String) = ChannelSection(token, title, channels, flag, country, brand, within, under)

/** Package names not written as their id with a capital. "Bein" is how the owner writes it. */
private val BrandNames = mapOf(
    "bein" to "Bein", "osn" to "OSN", "mbc" to "MBC", "stc" to "STC", "tod" to "TOD", "art" to "ART", "rtl" to "RTL",
    "hbo" to "HBO", "wwe" to "WWE", "dazn" to "DAZN", "viu" to "VIU", "iqiyi" to "iQIYI", "adtv" to "ADTV",
    "alkass" to "Al Kass", "aljazeera" to "Al Jazeera", "almajd" to "Al Majd", "amazon" to "Amazon Prime",
    "apple" to "Apple TV", "blutv" to "Blu TV", "noorplay" to "Noor Play", "hilalplay" to "Hilal Play", "watchit" to "Watch It"
)

private fun brandName(id: String) = BrandNames[id] ?: id.replaceFirstChar { it.uppercase() }

private const val OTHER = "zz"

// "Enhanced" only: which package a category belongs to. A playlist's few hundred categories are each read once.
private val groupClassifier by lazy { PlaylistClassifier(DefaultClassificationRegistry.registry) }
private val groupBrandCache = java.util.concurrent.ConcurrentHashMap<String, String>()

private fun brandOf(group: String): String? =
    groupBrandCache.getOrPut(group) {
        groupClassifier.classify(SourceGroupRef(group, group, 0)).providers.firstOrNull()?.id.orEmpty()
            .ifEmpty {
                // Provider spellings with no space ("BEINSPORTS", "BeinSports") or "Be in" never match
                // the "bein" phrase: the letters, with nothing between them, still say it.
                val compact = group.lowercase().filter { it.isLetterOrDigit() }
                if ("bein" in compact || "بيان" in compact) "bein" else ""
            }
    }.ifEmpty { null }

/** A channel whose name says sports: "beIN Sports 1", "بي ان سبورت 2". */
private fun isSportsChannel(name: String): Boolean {
    val lower = name.lowercase()
    return "sport" in lower || "سبورت" in name
}

/** At least half the channels are sports channels. */
private fun isSportsList(channels: List<Channel>): Boolean =
    channels.isNotEmpty() && channels.count { isSportsChannel(it.name) } * 2 >= channels.size

/**
 * A bare "Bein" title — the brand alone, maybe with a quality word — whose channels are sports
 * channels reads "Bein Sports": the provider wrote only "bein", the owner writes "Bein Sports"
 * (owner, 11 Dec). "Bein" -> "Bein Sports", "Bein HD" -> "Bein Sports HD".
 */
internal fun sportsBeinTitle(title: String, channels: List<Channel>): String {
    val words = title.split(' ').filter { it.isNotEmpty() }
    val bare = words.isNotEmpty() && words.all { it.equals("Bein", ignoreCase = true) || it.lowercase() in qualityWords }
    if (!bare || !isSportsList(channels)) return title
    return (listOf("Bein", "Sports") + words.filter { it.lowercase() in qualityWords }).joinToString(" ")
}

/** A section of the bein package that is sports: its title says so, or it is bare "Bein" with sports channels inside. */
private fun isSportsBeinSection(section: ChannelSection): Boolean {
    val lower = section.title.lowercase()
    return "sport" in lower || "سبورت" in section.title || sportsBeinTitle(section.title, section.channels) != section.title
}

/** Arab actors, by the classifier's person id: a list named after one of them is Arabic, whatever its titles' letters say. */
private val arabActorIds = setOf(
    "mahmoud_abdel_aziz", "karim_abdel_aziz", "tamer_hosny", "mohamed_ramadan", "mohamed_emam",
    "mohamed_saad", "ahmed_helmy", "ahmed_elsakka", "mohamed_henedy", "adel_emam", "ahmed_zaki",
    "souad_hosny", "abdel_halim", "mahmoud_yassin", "nour_elsherif", "ismail_yassin",
    "naglaa_fathy", "nadia_elgendy", "duraid_lahham"
)

internal fun isArabActorGroup(group: String): Boolean =
    groupClassifier.classify(SourceGroupRef(group, group, 0)).people.any { it.id in arabActorIds }

private fun ranked(live: List<Channel>, rank: (String) -> Int, keys: (Channel) -> Set<String>): List<Pair<String, List<Channel>>> {
    val groups = HashMap<String, MutableList<Channel>>()
    for (channel in live) for (key in keys(channel).ifEmpty { setOf(OTHER) }) groups.getOrPut(key) { mutableListOf() } += channel
    return groups.entries.sortedWith(
        compareBy<Map.Entry<String, MutableList<Channel>>> { it.key == OTHER }.thenBy { rank(it.key) }.thenByDescending { it.value.size }
    ).map { it.key to it.value }
}

/**
 * A short code in front of a provider's category: "AR | MBC", "FR: Sport", "[UK] News". Only the
 * category is read: in channel names such prefixes are too often words ("TV: ...").
 */
private val prefixCode = Regex("""^\W*([A-Za-z]{2,3})\s*[|:\]]""")
/** The code in front of a category, read once per category: thousands of channels share one. */
private val prefixCache = java.util.concurrent.ConcurrentHashMap<String, String>()
private fun prefixOf(channel: Channel): String? =
    prefixCache.getOrPut(channel.group) { prefixCode.find(channel.group)?.groupValues?.get(1)?.lowercase().orEmpty() }.ifEmpty { null }

/** Public playlists (iptv-org) end each channel id with its country: "BBCNews.uk@SD", "AlJazeera.qa". */
private val idCountry = Regex("""\.([a-z]{2})(?:@|$)""", RegexOption.IGNORE_CASE)

/** English names, native names and ISO codes (2 and 3 letters) of every language Android knows. */
private val languageCodes: Map<String, String> by lazy {
    val map = HashMap<String, String>()
    for (locale in Locale.getAvailableLocales()) {
        val code = locale.language.takeIf { it.length == 2 } ?: continue
        map[code] = code
        runCatching { map[locale.isO3Language] = code }
        map[locale.getDisplayLanguage(Locale.ENGLISH).lowercase()] = code
        map[locale.getDisplayLanguage(locale).lowercase()] = code
    }
    map["fre"] = "fr"; map["ger"] = "de"; map["dut"] = "nl"; map["per"] = "fa"; map["chi"] = "zh"; map["farsi"] = "fa"
    map
}

/**
 * Channels whose language is not their country's, from the iptv-org database (made by
 * tools/gen_channel_languages.py): "RTArabic.ru" -> "ara", "MBC1USA.us" -> "ara",
 * "France24.fr@Arabic" -> "ara". A feed marked "-" speaks its country's language after all.
 */
private val idLanguages: Map<String, String> by lazy {
    runCatching {
        object {}.javaClass.getResourceAsStream("/channel_languages.tsv")!!.bufferedReader().useLines { lines ->
            lines.mapNotNull { line -> line.split('\t').takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
        }
    }.getOrDefault(emptyMap())
}

/** The language a channel's id is filed under in that table, if any. */
private fun idLanguagesOf(channel: Channel): Set<String> {
    // Only a real channel id ("Name.cc" or "Name.cc@Feed"), not the stand-in made from the name and address.
    if (channel.id.isBlank() || '/' in channel.id || '|' in channel.id) return emptySet()
    val value = idLanguages[channel.id] ?: idLanguages[channel.id.substringBefore('@')] ?: return emptySet()
    if (value == "-") return emptySet()
    return value.split(';').mapNotNull { languageCodes[it] }.toSet()
}

/** A language said in the channel's own name: "RT Arabic", "Sky News Arabia", "Al Jazeera English". */
private val nameLanguageWords = mapOf(
    "arabic" to "ar", "arabia" to "ar", "arabi" to "ar", "عربي" to "ar", "العربية" to "ar",
    "english" to "en", "french" to "fr", "français" to "fr", "francais" to "fr",
    "spanish" to "es", "español" to "es", "espanol" to "es", "deutsch" to "de", "german" to "de",
    "russian" to "ru", "persian" to "fa", "farsi" to "fa", "turkish" to "tr", "türkçe" to "tr",
    "urdu" to "ur", "hindi" to "hi", "kurdish" to "ku", "portuguese" to "pt", "português" to "pt",
    "italian" to "it", "italiano" to "it"
)

private val nonLetters = Regex("""[^\p{L}]+""")

private fun nameLanguagesOf(channel: Channel): Set<String> =
    channel.name.lowercase().split(nonLetters).mapNotNull { nameLanguageWords[it] }.toSet()

private fun languagesOf(channel: Channel): Set<String> {
    val tagged = channel.language.split(';', ',', '/').mapNotNull { languageCodes[it.trim().lowercase()] }.toSet()
    if (tagged.isNotEmpty()) return tagged
    // The name says it ("RT Arabic"), or the channel is known to speak another language than its
    // country's ("RTArabic.ru", "MBC1USA.us"): either beats the guess from the country.
    nameLanguagesOf(channel).takeIf { it.isNotEmpty() }?.let { return it }
    idLanguagesOf(channel).takeIf { it.isNotEmpty() }?.let { return it }
    // Arabic letters in the name settle it.
    if (channel.name.any { it in '\u0600'..'\u06FF' }) return setOf("ar")
    when (val prefix = prefixOf(channel)) {
        null -> Unit
        "uk", "us", "gb" -> return setOf("en")
        else -> languageCodes[prefix]?.let { return setOf(it) }
    }
    // Otherwise the main language of the channel's country, where that is clear.
    countriesOf(channel).mapNotNull { CountryLanguage[it] }.toSet().takeIf { it.isNotEmpty() }?.let { return it }
    return when (channel.detectedLanguage()) {
        "ar" -> setOf("ar")
        "fr" -> setOf("fr")
        else -> emptySet()
    }
}

/**
 * The language of a provider's film or series list (owner, 8 Dec: Movies and Series by language), read from its name
 * ("أفلام عربية", "EN | Action", "Turkish Series", "Egypt Movies") or else from its titles' letters; null when nothing
 * tells. Titles in Latin letters with no other sign count as English (an Arabic provider's foreign lists).
 */
internal fun categoryLanguage(group: String, names: List<String>): String? {
    val lower = group.lowercase()
    val tokens = lower.split(nonLetters).toSet()
    // Dubbed in Arabic ("تركي مدبلج") is heard in Arabic.
    if ("مدبلج" in lower) return "ar"
    // A list named after an Arab actor ("Adel Imam", "Ahmed Helmy") is Arabic even when its
    // titles are written in Latin letters, or it would land in the English folder.
    if (isArabActorGroup(group)) return "ar"
    vodLanguageWords.firstOrNull { (_, keys) -> keys.any { if (it.length <= 3 && it.all { c -> c in 'a'..'z' }) it in tokens else it in lower } }?.let { return it.first }
    prefixCode.find(group)?.groupValues?.get(1)?.lowercase()?.let { prefix ->
        if (prefix == "uk" || prefix == "us" || prefix == "gb") return "en"
        languageCodes[prefix]?.let { return it }
    }
    groupCountries(group).mapNotNull { CountryLanguage[it] }.toSet().singleOrNull()?.let { return it }
    // The titles' own letters, when most of them agree.
    var arabic = 0; var cyrillic = 0; var latin = 0
    for (name in names) {
        val letter = name.firstOrNull { it.isLetter() } ?: continue
        // Letter ranges, not Character.UnicodeScript (Android 7 and up only).
        when (letter) {
            in '\u0600'..'\u06FF', in '\u0750'..'\u077F' -> arabic++
            in '\u0400'..'\u04FF' -> cyrillic++
            in 'A'..'Z', in 'a'..'z', in '\u00C0'..'\u024F' -> latin++
            else -> Unit
        }
    }
    val most = names.size / 2
    return when {
        arabic > most -> "ar"
        cyrillic > most -> "ru"
        latin > most -> "en"
        else -> null
    }
}

/** Words in a film or series list's name that say its language; short Latin ones ("vf") only as whole words. */
private val vodLanguageWords: List<Pair<String, List<String>>> = listOf(
    "ar" to listOf("عرب", "arab", "مصر", "egypt", "خليج", "gulf", "سوري", "syria", "لبنان", "leban", "مغرب", "maghreb", "عراق", "iraq",
        "سعود", "saudi", "كويت", "kuwait", "رمضان", "ramadan", "اردن", "أردن", "jordan"),
    "tr" to listOf("ترك", "turk", "türk"),
    "fr" to listOf("french", "français", "francais", "فرنس", "vf", "vostfr"),
    "de" to listOf("german", "deutsch", "ألمان", "المان"),
    "es" to listOf("spanish", "español", "espanol", "اسبان", "إسبان", "latino"),
    "it" to listOf("italian", "italia", "ايطال", "إيطال"),
    "pt" to listOf("portug", "brazil", "brasil", "برتغال"),
    "ru" to listOf("russian", "русск", "روسي"),
    "fa" to listOf("persian", "farsi", "iran", "فارس", "ايران", "إيران"),
    "ku" to listOf("kurd", "كرد"),
    "hi" to listOf("hindi", "india", "bollywood", "هند", "بوليوود"),
    "ur" to listOf("urdu", "pakistan", "باكستان"),
    "ko" to listOf("korea", "كوري"),
    "zh" to listOf("chinese", "china", "صين"),
    "ja" to listOf("japan", "يابان"),
    "en" to listOf("english", "انجليز", "إنجليز", "انكليز", "american", "امريك", "أمريك", "british", "hollywood", "هوليود", "أجنب", "اجنب", "foreign")
)

/** The main language of countries where one language clearly leads (bilingual ones are left out). */
private val CountryLanguage: Map<String, String> = buildMap {
    for (c in listOf("SA", "AE", "EG", "QA", "KW", "BH", "OM", "JO", "LB", "SY", "IQ", "PS", "YE", "LY", "TN", "DZ", "MA", "SD", "MR")) put(c, "ar")
    for (c in listOf("FR", "MC", "SN", "CI")) put(c, "fr")
    for (c in listOf("GB", "US", "AU", "NZ", "IE", "JM", "NG", "GH", "KE", "ZA", "PH")) put(c, "en")
    for (c in listOf("DE", "AT", "LI")) put(c, "de")
    for (c in listOf("ES", "MX", "AR", "CO", "CL", "PE", "VE", "EC", "BO", "PY", "UY", "CR", "PA", "DO", "GT", "HN", "NI", "SV", "CU", "PR")) put(c, "es")
    for (c in listOf("PT", "BR", "AO", "MZ")) put(c, "pt")
    for (c in listOf("IT", "SM")) put(c, "it")
    put("NL", "nl"); put("TR", "tr"); put("RU", "ru"); put("CN", "zh"); put("TW", "zh"); put("HK", "zh")
    put("IR", "fa"); put("PK", "ur"); put("IN", "hi"); put("GR", "el"); put("CY", "el"); put("HR", "hr"); put("RO", "ro")
    put("PL", "pl"); put("UA", "uk"); put("CZ", "cs"); put("SK", "sk"); put("HU", "hu"); put("BG", "bg"); put("RS", "sr")
    put("SE", "sv"); put("NO", "no"); put("DK", "da"); put("FI", "fi"); put("JP", "ja"); put("KR", "ko"); put("VN", "vi")
    put("TH", "th"); put("ID", "id"); put("MY", "ms"); put("IL", "he"); put("AL", "sq"); put("XK", "sq"); put("AM", "hy")
    put("GE", "ka"); put("AZ", "az"); put("BD", "bn"); put("LK", "si"); put("NP", "ne"); put("MN", "mn"); put("SI", "sl")
    put("BA", "bs"); put("MK", "mk"); put("LT", "lt"); put("LV", "lv"); put("EE", "et"); put("IS", "is"); put("AF", "fa")
}

/** A language named in the app's language: "Spanish" in English, "الإسبانية" in Arabic, "Espagnol" in French. */
internal fun languageName(code: String, shownIn: Locale): String =
    Locale(code).getDisplayLanguage(shownIn).ifBlank { code }.replaceFirstChar { it.titlecase(shownIn) }

private val countryCodes: Set<String> by lazy { Locale.getISOCountries().toSet() }

private fun countriesOf(channel: Channel, byCategory: Map<String, Set<String>>? = null): Set<String> {
    // A channel with no country tag skips the split: most channels of a big playlist have none,
    // and the answer then comes from its id, its group's prefix or its group, all read once per group.
    if (channel.country.isNotBlank()) {
        val tagged = channel.country.split(';', ',', '/').map { it.trim().uppercase() }
            .map { if (it == "UK") "GB" else it }.filter { it in countryCodes }.toSet()
        if (tagged.isNotEmpty()) return tagged
    }
    // Only a real channel id ("Name.cc"), not the stand-in made from the name and address.
    if ('/' !in channel.id && '|' !in channel.id) idCountry.find(channel.id)?.groupValues?.get(1)?.uppercase()?.let { code ->
        val country = if (code == "UK") "GB" else code
        if (country in countryCodes) return setOf(country)
    }
    // "AR | " in IPTV lists means Arabic, not Argentina, so it says nothing about a country.
    val prefix = prefixOf(channel)?.uppercase()?.let { if (it == "UK") "GB" else it }
    if (prefix != null && prefix != "AR" && prefix in countryCodes) return setOf(prefix)
    return byCategory?.get(channel.group) ?: groupCountries(channel.group)
}

/** Letters only, Arabic alefs made one ("الأردن" = "الاردن"), padded with spaces to match whole words. */
private fun countryText(text: String) = " " + text.replace('İ', 'I').lowercase().replace(Regex("[أإآ]"), "ا").split(nonLetters).filter { it.isNotEmpty() }.joinToString(" ") + " "

/** Country names, in English and in Arabic (usual and short), and the usual abbreviations -> code. */
private val countryWords: Map<String, String> by lazy {
    val map = HashMap<String, String>()
    for (code in countryCodes) {
        for (shownIn in listOf(Locale.ENGLISH, Locale("ar"))) {
            val name = countryText(Locale("", code).getDisplayCountry(shownIn)).trim()
            if (name.length >= 3) map[name] = code
        }
        // In the country's own language too: "Deutschland", "Hrvatska", "España".
        CountryLanguage[code]?.let { lang -> countryText(Locale(lang, code).getDisplayCountry(Locale(lang))).trim().takeIf { it.length >= 3 }?.let { map[it] = code } }
        ShortCountryNames[code]?.filterKeys { it == "en" || it == "ar" }?.values?.forEach { countryText(it).trim().takeIf { n -> n.length >= 3 }?.let { n -> map[n] = code } }
    }
    listOf(
        "ksa" to "SA", "saudi" to "SA", "السعوديه" to "SA", "السعودية" to "SA", "uae" to "AE", "emirates" to "AE", "الامارات" to "AE",
        "usa" to "US", "england" to "GB", "الاردن" to "JO", "سوريا" to "SY", "syria" to "SY", "palestine" to "PS", "فلسطين" to "PS",
        "turkey" to "TR", "turkiye" to "TR", "تركيا" to "TR", "ايران" to "IR", "newzealand" to "NZ", "bosna" to "BA"
    ).forEach { (word, code) -> map[countryText(word).trim()] = code }
    map
}

/**
 * Countries a provider's category names: "VIP ⚡ JORDAN", "السعودية ➤ Saudi Arabia". Many Xtream
 * providers tag nothing else, so without this every channel would be "Other".
 */
private fun groupCountries(group: String): Set<String> {
    if (group.isBlank()) return emptySet()
    // A provider has a few hundred categories and tens of thousands of channels: each is read once.
    return groupCountryCache.getOrPut(group) {
        val text = countryText(group)
        countryWords.filterKeys { text.contains(" $it ") }.values.toSet()
    }
}

private val groupCountryCache = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()

/** A provider's code that stands for [country]: "FR" for FR, "USA" for US, "SWIS" for Switzerland, "SL" for Slovenia. */
private fun looksLike(code: String, country: String) = code == country || code == runCatching { Locale("", country).isO3Country }.getOrNull() ||
    Locale("", country).getDisplayCountry(Locale.ENGLISH).replace(" ", "").uppercase().startsWith(code)

/**
 * A country named in front of a channel's name, as providers write it ("Tunisia Hannibal TV",
 * "Egypt ON Drama"): the country's code and the name after it; null when it starts with none, or
 * when nothing would be left.
 */
internal fun leadingCountry(name: String): Pair<String, String>? {
    val words = name.trim().split(Regex("\\s+"))
    for (n in minOf(3, words.size - 1) downTo 1) {
        val code = countryWords[countryText(words.take(n).joinToString(" ")).trim()] ?: continue
        val rest = words.drop(n).joinToString(" ")
        return if (rest.any { it.isLetterOrDigit() }) code to rest else null
    }
    return null
}

/** The code in front of a provider's category: "DE ⚡ Sky Sport", "TR ⚡ Spor", "USA ⚡ NEWS", "İN ⚡ india". */
private val categoryCode = Regex("""^[^\p{L}]*(\p{L}{1,5})\s*[⚡:|\]]""")

/**
 * The countries of a provider's categories, read as a whole. Providers put a code in front
 * ("DE ⚡ Germany", "DE ⚡ Sky Sport") and name the country in only some of them: a code is learnt
 * from the categories that name its country, and then places those that do not. A code used for two
 * countries ("BG ⚡ Belgium", "BG ⚡ Bulgaria") is left to the names. A code never explained counts as
 * a country code when several categories use it ("RU ⚡ Кино", "RU ⚡ Спорт"), never "AR" (Arabic).
 */
internal fun categoryCountries(categories: Collection<String>): Map<String, Set<String>> {
    val codeOf = categories.associateWith { categoryCode.find(it)?.groupValues?.get(1)?.replace('İ', 'I')?.uppercase() }
    val learnt = HashMap<String, MutableSet<String>>()
    val teachers = HashMap<String, Int>()
    for (category in categories) {
        val code = codeOf[category] ?: continue
        val named = groupCountries(category)
        if (named.size == 1) { learnt.getOrPut(code) { HashSet() } += named; teachers[code] = (teachers[code] ?: 0) + 1 }
    }
    // One category is weak proof ("VIP ⚡ JORDAN" does not make "VIP" Jordan), unless the code looks
    // like the country's: "USA" for US, "SWIS" for Switzerland, "SL" for Slovenia.
    learnt.entries.removeAll { (code, set) -> set.size == 1 && (teachers[code] ?: 0) < 2 && !looksLike(code, set.first()) }
    val uses = codeOf.values.filterNotNull().groupingBy { it }.eachCount()
    return categories.associateWith { category ->
        val code = codeOf[category]
        val taught = code?.let { learnt[it] }
        val iso = code?.let { if (it == "UK") "GB" else it }
        when {
            taught != null && taught.size == 1 -> taught
            else -> groupCountries(category).ifEmpty {
                if (iso != null && iso != "AR" && iso in countryCodes && (uses[code] ?: 0) >= 2 && taught.isNullOrEmpty()) setOf(iso) else emptySet()
            }
        }
    }
}

/** A country named in the app's language: "France", "السعودية" (the short name when the usual one is long). */
internal fun countryName(code: String, shownIn: Locale): String =
    ShortCountryNames[code]?.get(shownIn.language) ?: Locale("", code).getDisplayCountry(shownIn).ifBlank { code }

/** Short names for countries whose usual name is long ("المملكة العربية السعودية"), per app language. */
private val ShortCountryNames: Map<String, Map<String, String>> = mapOf(
    "SA" to mapOf("ar" to "السعودية", "zh" to "沙特"),
    "AE" to mapOf("en" to "UAE", "fr" to "Émirats", "ar" to "الإمارات", "es" to "Emiratos", "ru" to "ОАЭ", "zh" to "阿联酋",
        "tr" to "BAE", "de" to "VAE", "pt" to "Emirados", "nl" to "VAE"),
    "US" to mapOf("en" to "USA", "ar" to "أمريكا", "es" to "EE. UU.", "ru" to "США", "tr" to "ABD", "de" to "USA", "pt" to "EUA", "nl" to "VS"),
    "GB" to mapOf("en" to "UK", "ar" to "بريطانيا", "ru" to "Великобритания", "tr" to "İngiltere", "de" to "Großbritannien", "nl" to "VK"),
    "BA" to mapOf("en" to "Bosnia", "fr" to "Bosnie", "ar" to "البوسنة", "es" to "Bosnia", "ru" to "Босния", "tr" to "Bosna", "de" to "Bosnien", "pt" to "Bósnia", "nl" to "Bosnië"),
    "CF" to mapOf("ar" to "أفريقيا الوسطى"),
    "DO" to mapOf("ar" to "الدومينيكان", "en" to "Dominican Rep.", "fr" to "Rép. dominicaine", "es" to "Rep. Dominicana", "pt" to "Rep. Dominicana")
)

/** The system's emoji flag, shown only when the flat flag picture cannot be loaded. */
fun emojiFlag(code: String): String = code.uppercase().map { Character.toChars(0x1F1E6 + (it - 'A')).concatToString() }.joinToString("")

/** The genres, in the order the side list shows them, with words that point to each. */
private val Genres = listOf(
    "News" to listOf("news", "info", "actual", "أخبار", "اخبار", "nachrichten", "noticia", "haber", "legislat", "politi"),
    "Sports" to listOf("sport", "رياض", "deporte", "spor", "football", "foot"),
    "Movies" to listOf("movie", "film", "cinema", "ciné", "cine", "أفلام", "افلام", "سينما", "kino"),
    "Series" to listOf("series", "série", "serie", "مسلسل", "dizi", "drama"),
    "Kids" to listOf("kid", "child", "enfant", "cartoon", "anime", "animation", "أطفال", "اطفال", "kinder", "çocuk", "infantil"),
    "Music" to listOf("music", "musique", "أغاني", "اغاني", "موسيق", "müzik", "radio"),
    "Documentary" to listOf("docu", "وثائق", "belgesel", "nature", "history", "histoire"),
    "Religious" to listOf("relig", "islam", "quran", "coran", "قرآن", "قران", "ديني", "إسلام", "christian", "church", "catholic", "bible"),
    "Entertainment" to listOf("entertain", "comedy", "family", "classic", "divert", "variet", "منوعات", "ترفيه", "show", "عائل"),
    "General" to listOf("general", "généraliste", "عامة", "public"),
    "Business" to listOf("business", "econom", "finance", "اقتصاد", "bourse", "market"),
    "Education" to listOf("educat", "science", "culture", "learn", "تعليم", "ثقاف", "علوم"),
    "Lifestyle" to listOf("lifestyle", "travel", "cook", "food", "outdoor", "auto", "weather", "fashion", "طبخ", "سفر"),
    "Shopping" to listOf("shop", "تسوق")
)

private fun genresOf(channel: Channel): Set<String> {
    val found = channel.group.split(';').mapNotNull { part ->
        val text = part.lowercase()
        Genres.firstOrNull { (_, words) -> words.any { it in text } }?.first
    }.toSet()
    return found.ifEmpty { setOf("Other") }
}

/**
 * A country's flag, flat with softly rounded corners (the Twitter look) rather than the system's
 * wavy emoji: a small picture from flagcdn.com, fetched once and kept in the image cache. Without
 * a connection the emoji flag stands in.
 */
@androidx.compose.runtime.Composable
fun CountryFlag(code: String, modifier: Modifier = Modifier) {
    var failed by androidx.compose.runtime.remember(code) { androidx.compose.runtime.mutableStateOf(false) }
    if (failed) {
        androidx.compose.material3.Text(emojiFlag(code), modifier, fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp))
    } else {
        coil.compose.AsyncImage(
            model = "https://flagcdn.com/w80/${code.lowercase()}.png",
            contentDescription = null,
            modifier = modifier.size(24.dp, 16.dp).clip(RoundedCornerShape(3.dp)),
            contentScale = ContentScale.Crop,
            onError = { failed = true }
        )
    }
}

private val Regions: List<Pair<String, Set<String>>> = listOf(
    "Arab countries" to "SA AE IQ LB PS QA JO EG SY KW MA TN DZ LY YE OM BH SD MR SO DJ KM",
    "Europe" to "GB IE FR DE IT ES PT NL BE LU CH AT LI MC SM VA AD MT GR CY TR AL MK RS ME BA HR SI HU CZ SK PL RO BG MD UA BY RU LT LV EE FI SE NO DK IS FO XK GE AM AZ GI IM JE GG AX",
    "Americas" to "US CA MX GT BZ SV HN NI CR PA CU DO HT JM PR TT BB BS AG DM GD KN LC VC AW CW SX BQ VG VI KY BM TC GP MQ GF CO VE EC PE BO CL AR UY PY BR SR GY FK",
    "Asia" to "CN HK MO TW JP KR KP MN IN PK BD LK NP BT MV AF IR IL KZ UZ TM KG TJ TH VN LA KH MM MY SG ID PH BN TL",
    "Africa" to "NG GH KE ZA ET TZ UG RW BI CD CG CM CI SN ML BF NE TD CF GA GQ GN GW SL LR TG BJ GM CV ST AO ZM ZW MW MZ MG MU SC NA BW LS SZ ER SS RE YT",
    "Oceania" to "AU NZ FJ PG WS TO VU SB KI NR TV PF NC GU FM MH PW AS CK"
).map { (name, codes) -> name to codes.split(' ').toSet() }

/** The world region of a country code, for the headings of the country list (unknown codes: null). */
fun regionOf(code: String?): String? = code?.uppercase()?.let { c -> Regions.firstOrNull { c in it.second }?.first }

/** The region each country section is under, by the headings [byRegion] gives; "Other" is under none. */
fun regionsOf(sections: List<ChannelSection>, heads: Map<String, String>): Map<String, String> {
    val result = HashMap<String, String>()
    var current: String? = null
    var currentCountry: String? = null
    for (section in sections) {
        section.fold?.let { result[section.token] = it; continue }
        heads[section.token]?.let { current = it; currentCountry = section.country }
        val placed = section.flag != null || (section.token.startsWith("__lang:") && section.token != "__lang:$OTHER") ||
            (section.country != null && section.country == currentCountry)
        if (placed) current?.let { result[section.token] = it }
    }
    return result
}

/**
 * What the country list shows with collapsible regions: with one [open], only its countries (the
 * first carries the region's heading); with none, each region's first entry (for its heading) and
 * what is under no region ("Other").
 */
fun shownSections(sections: List<ChannelSection>, heads: Map<String, String>, regions: Map<String, String>, open: String?): List<ChannelSection> =
    if (!open.isNullOrEmpty() && open in regions.values) sections.filter { regions[it.token] == open }
    else sections.filter { it.token in heads || regions[it.token] == null }

/**
 * The region (or fold) to open so the chosen entry has its own row again, or null when it has one.
 * A closed region still lists its first entry, but only as the region's heading.
 */
fun regionToReveal(token: String, regions: Map<String, String>, open: String?): String? = regions[token]?.takeIf { it != open }

/** Moves a whole region one block up ([step] -1) or down (+1); entries outside any region stay where they are. */
fun moveRegion(list: List<ChannelSection>, region: String, step: Int, regions: Map<String, String>): List<ChannelSection> {
    val blocks = mutableListOf<MutableList<ChannelSection>>()
    for (section in list) {
        val own = regions[section.token]
        if (own != null && blocks.isNotEmpty() && regions[blocks.last().first().token] == own) blocks.last() += section
        else blocks += mutableListOf(section)
    }
    val from = blocks.indexOfFirst { regions[it.first().token] == region }
    val to = from + step
    if (from < 0 || to !in blocks.indices || regions[blocks[to].first().token] == null) return list
    java.util.Collections.swap(blocks, from, to)
    return blocks.flatten()
}

/** A moved country only swaps with one of its own region (or, with no regions, with any). */
fun sameRegion(a: String, b: String, regions: Map<String, String>): Boolean = regions[a] == regions[b]

/**
 * A provider's categories in its own order, those of one country that come one after another
 * ("FR ⚡ CINEMA", "FR ⚡ ENFANTS", "FR ⚡ Sport") folded under the country's name like a region. A
 * country with one category, and categories of no country (OSN, Netflix), stay where the provider
 * put them. Titles lose the country code the app now knows ("CINEMA", "Poland").
 */
fun byCountryRuns(sections: List<ChannelSection>, appLanguage: String): Pair<List<ChannelSection>, Map<String, String>> {
    val shownIn = Locale.forLanguageTag(appLanguage)
    val out = ArrayList<ChannelSection>(sections.size)
    val heads = HashMap<String, String>()
    var i = 0
    while (i < sections.size) {
        val country = sections[i].country
        var end = i + 1
        while (country != null && end < sections.size && sections[end].country == country) end++
        if (country != null && end - i >= 2) {
            heads[sections[i].token] = countryName(country, shownIn)
        }
        for (k in i until end) out += sections[k].let { ChannelSection(it.token, withoutCode(it.title, it.token, it.country), it.channels, it.flag, it.country) }
        i = end
    }
    return out to heads
}

/**
 * "FR CINEMA" without the "FR" the category "FR ⚡ CINEMA" starts with, when that code is the
 * category's country ("PL Poland" -> "Poland"; "CA FRANCE", French channels of Canada, keeps it).
 */
private fun withoutCode(title: String, category: String, country: String?): String {
    val code = categoryCode.find(category)?.groupValues?.get(1)?.replace('İ', 'I')?.uppercase() ?: return title
    if (country == null || !looksLike(code, country)) return title
    val words = title.split(' ')
    return if (words.size > 1 && words[0].replace('İ', 'I').equals(code, ignoreCase = true)) words.drop(1).joinToString(" ") else title
}

/**
 * Languages beyond the first [top] fold under one "More languages" heading (opened like a
 * region), so a playlist with a hundred languages keeps a short list. The first ones are the
 * app's language and the largest (the order of [sections]); "Other" stays last, outside the fold.
 */
fun foldLanguages(sections: List<ChannelSection>, top: Int = 10): Pair<List<ChannelSection>, Map<String, String>> {
    val (known, other) = sections.partition { !it.token.endsWith(":$OTHER") }
    if (known.size <= top + 1) return sections to emptyMap()
    return (known + other) to mapOf(known[top].token to "More languages")
}

/**
 * Country sections gathered by region, so CH+ / CH− can jump from one region to the next. The
 * regions come in the order of their first country and keep their countries' order (so the
 * app's language and the viewer's own arrangement still decide what comes first); countries of
 * no known region come together after them, and "Other" stays last. Also returns the heading
 * shown above the first country of each region, keyed by that country's token.
 */
fun byRegion(sections: List<ChannelSection>): Pair<List<ChannelSection>, Map<String, String>> {
    val other = sections.filter { it.flag == null }
    val groups = LinkedHashMap<String, MutableList<ChannelSection>>()
    for (section in sections) if (section.flag != null) groups.getOrPut(regionOf(section.flag) ?: "") { mutableListOf() } += section
    groups.remove("")?.let { groups["More countries"] = it }
    val heads = groups.map { (region, list) -> list.first().token to region }.toMap()
    return (groups.values.flatten() + other) to heads
}
