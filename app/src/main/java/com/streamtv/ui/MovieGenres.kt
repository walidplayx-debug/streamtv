package com.streamtv.ui

import com.streamtv.data.Channel

/**
 * The ten genres the Movies page shows, the same for every provider, whatever its own categories
 * are called or however many it has. A title's genre is read from its provider category name
 * (in English, French or Arabic); a title that fits none is only under "All".
 */
internal object MovieGenres {
    val order = listOf(
        "Action", "Comedy", "Drama", "Horror", "Romance",
        "Thriller", "Science fiction", "Animation", "Documentary", "Family"
    )

    // Checked in this order, so "Animation" wins over "Family" for "Kids animation" and so on.
    private val words: List<Pair<String, List<String>>> = listOf(
        "Documentary" to listOf("documentar", "documentaire", "وثائقي", "docu"),
        "Animation" to listOf("animation", "anime", "animé", "cartoon", "كرتون", "انمي", "أنمي", "رسوم متحركة"),
        "Horror" to listOf("horror", "horreur", "رعب", "terror", "épouvante"),
        "Science fiction" to listOf("sci-fi", "scifi", "sci fi", "science fiction", "science-fiction", "خيال علمي", "fantasy", "fantastique", "فانتازيا"),
        "Romance" to listOf("romance", "romantic", "romantique", "رومانس", "رومانسي"),
        "Comedy" to listOf("comedy", "comédie", "comedie", "كوميد", "humour", "stand-up", "standup"),
        "Thriller" to listOf("thriller", "crime", "policier", "mystery", "suspense", "إثارة", "اثارة", "جريمة", "غموض", "تشويق"),
        "Action" to listOf("action", "adventure", "aventure", "war", "guerre", "western", "martial", "أكشن", "اكشن", "حركة", "مغامرة", "حرب"),
        "Family" to listOf("family", "famille", "kids", "children", "enfant", "jeunesse", "عائلي", "أطفال", "اطفال", "disney"),
        "Drama" to listOf("drama", "drame", "دراما", "biograph", "سيرة")
    )

    private val cache = HashMap<String, String?>()

    /** The genre of a title, from its provider category; null when none fits. */
    fun of(channel: Channel): String? = synchronized(cache) {
        cache.getOrPut(channel.group) {
            val group = channel.group.lowercase()
            words.firstOrNull { (_, keys) -> keys.any { it in group } }?.first
        }
    }

    /** The titles of each genre, in [order]; genres without titles are left out. */
    fun group(titles: List<Channel>): LinkedHashMap<String, List<Channel>> {
        val byGenre = HashMap<String, MutableList<Channel>>()
        for (title in titles) of(title)?.let { byGenre.getOrPut(it) { ArrayList() } += title }
        val result = LinkedHashMap<String, List<Channel>>()
        for (genre in order) byGenre[genre]?.let { result[genre] = it }
        return result
    }

    private val year = Regex("""[(\[]?\b(19|20)\d{2}\b[)\]]?""")
    private val quality = Regex("""\b(4k|uhd|fhd|hd|sd|1080p|720p|480p|multi|vostfr|vf|vo)\b""", RegexOption.IGNORE_CASE)
    // A number or Roman numeral as a word of its own at the end ("Rocky II", "Part 2"), never the
    // last letters of a word ("Max").
    private val partEnd = Regex("""\s+(?:(?:part|partie|chapter|chapitre|الجزء|جزء|vol\.?|volume)\s*)?(\d{1,2}|ii|iii|iv|v|vi|vii|viii|ix|x)$""", RegexOption.IGNORE_CASE)

    /**
     * The name a film shares with its other parts: "Fast & Furious 7 (2015)" and "Fast & Furious 9"
     * both give "fast & furious". Null when nothing marks it as a part of something, or when what
     * is left is too short to be safe.
     */
    fun saga(name: String): String? {
        var base = name.substringBefore(":").substringBefore(" - ")
        base = quality.replace(year.replace(base, " "), " ").replace(Regex("\\s+"), " ").trim().lowercase()
        val match = partEnd.find(base) ?: return base.takeIf { it.length >= 4 && name.lowercase().trim() != base }
        return base.substring(0, match.range.first).trim().takeIf { it.length >= 4 }
    }

    private val article = Regex("""^(the|a|an|le|la|les|l')\s+""")

    /** A title's first two words without year, signs or a leading "The": "harry potter". Null for a one-word name. */
    private fun lead(name: String): String? {
        val words = article.replace(year.replace(name.lowercase(), " ").trim(), "")
            .split(Regex("""[^\p{L}\p{N}']+""")).filter { it.isNotEmpty() }
        return if (words.size < 2) null else words[0] + " " + words[1]
    }

    /**
     * A film's other parts, oldest first: the same [saga] ("Rocky", "Rocky II"), or in the same provider
     * list the same first two words (owner, 9 Dec: "Harry Potter and the …" in his "Movie Series" list).
     */
    fun parts(item: Channel, titles: List<Channel>): List<Channel> {
        val saga = saga(item.name)
        val lead = lead(item.name)
        if (saga == null && lead == null) return emptyList()
        fun same(other: Channel) = other.key == item.key || other.name.trim().equals(item.name.trim(), ignoreCase = true)
        fun yearOf(c: Channel) = c.year.takeIf { it > 0 } ?: year.find(c.name)?.value?.filter { it.isDigit() }?.toIntOrNull() ?: 9999
        return titles.filter {
            !same(it) && (
                (saga != null && it.name.startsWith(saga.take(4), ignoreCase = true) && saga(it.name) == saga) ||
                (lead != null && it.group == item.group && lead(it.name) == lead))
        }.sortedWith(compareBy({ yearOf(it) }, { it.name.lowercase() })).take(24)
    }
}

/**
 * Where a series comes from (Arabic, Turkish, Foreign…), read from its provider category in Arabic
 * or English, the same for every provider. A category that says nothing of it (a platform such as
 * Netflix or OSN) leaves it to the title: Arabic letters make it Arabic, others Foreign.
 */
internal object TitleOrigins {
    val order = listOf("Arabic", "Turkish", "Foreign", "Asian", "Dubbed", "Kids & anime", "Shows")

    // Checked in this order: kids' and TV shows first, so "SH Kids" or "Ramadan cooking" go there
    // and not under a country. Short words ("tr", "dub") count only as whole words.
    private val words: List<Pair<String, List<String>>> = listOf(
        "Kids & anime" to listOf("أطفال", "اطفال", "kids", "children", "anime", "أنمي", "انمي", "cartoon", "كرتون", "سبيستون", "spacetoon", "crunchyroll"),
        "Shows" to listOf("برامج", "shows", "مسابقات", "قرآن", "quran", "مطبخ", "cooking", "ثقف", "educate", "وثائقي", "documentar", "reality", "الواقع",
            "إسلامي", "اسلامي", "islamic", "مسرح", "theater", "theatre", "أغاني", "اغاني", "مباريات", "matches", "تعلم", "learn",
            "بودكاست", "podcast"),
        "Dubbed" to listOf("مدبلج", "dubbed", "dub"),
        "Turkish" to listOf("ترك", "turkish", "turk", "türk", "tr"),
        "Asian" to listOf("آسيو", "اسيو", "asian", "korea", "كوري", "صين", "chinese", "japan", "ياباني", "هند", "indian", "thai"),
        "Arabic" to listOf("عرب", "arab", "سوري", "syria", "مصر", "egypt", "خليج", "gulf", "لبنان", "leban", "مغرب", "maghreb",
            "عراق", "iraq", "أردن", "jordan", "سعود", "saudi", "كويت", "kuwait", "رمضان", "ramadan"),
        "Foreign" to listOf("أجنب", "اجنب", "foreign", "european", "أوروب", "اوروب", "american", "british",
            "ألمان", "المان", "german", "فرنس", "french", "إسبان", "اسبان", "spanish", "إيطال", "ايطال", "italian")
    )
    private val shortWords = setOf("tr", "dub")
    private val cache = HashMap<String, String?>()

    private fun ofGroup(group: String): String? = synchronized(cache) {
        cache.getOrPut(group) {
            // A list named after an Arab actor is Arabic even when its titles are in Latin letters.
            if (isArabActorGroup(group)) "Arabic"
            else {
            val lower = group.lowercase()
            val tokens = lower.split(Regex("[^\\p{L}]+")).toSet()
            words.firstOrNull { (_, keys) -> keys.any { if (it in shortWords) it in tokens else it in lower } }?.first
            }
        }
    }

    fun of(title: Channel): String =
        ofGroup(title.group) ?: if (title.name.any { it in '؀'..'ۿ' }) "Arabic" else "Foreign"

    /** The titles of each origin, in [order]; origins without titles are left out. */
    fun group(titles: List<Channel>): LinkedHashMap<String, List<Channel>> {
        val byOrigin = titles.groupBy { of(it) }
        val result = LinkedHashMap<String, List<Channel>>()
        for (origin in order) byOrigin[origin]?.let { result[origin] = it }
        return result
    }
}
