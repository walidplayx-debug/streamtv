package com.streamtv.ui

import androidx.core.graphics.get
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.graphics.drawable.BitmapDrawable
import coil.compose.AsyncImage
import coil.request.ImageRequest

fun channelInitials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val raw = if (words.size > 1) words.take(2).mapNotNull { it.firstOrNull() }.joinToString("") else name.trim().take(2)
    return raw.uppercase().ifBlank { "TV" }
}

/**
 * Channel logo with an initials placeholder. The placeholder is shown while the logo is
 * loading, when there is no logo, and when the logo fails to load; it is removed once the
 * logo is on screen so it never shows through transparent artwork.
 */
@Composable
fun ChannelLogo(
    name: String,
    logo: String?,
    modifier: Modifier = Modifier,
    fontSize: TextUnit,
    corner: Dp = 10.dp,
    placeholder: Brush = Brush.linearGradient(ActivePalette.current.faces[2].take(2)),
    logoPadding: Dp = 0.dp,
    contentScale: ContentScale = ContentScale.Fit,
    /** When given, a channel without a logo shows its name under its category's colour instead of initials. */
    group: String? = null,
    /**
     * The tile shows a label under the face (the words that tell this channel from its siblings),
     * so the face has room for one line only: the shared name, without the category above it.
     */
    compact: Boolean = false,
    /** When given, drawn instead of the initials while there is no picture (a film's or series' poster). */
    face: (@Composable () -> Unit)? = null,
    /**
     * When given, the logo is judged once as it loads, and this is told whether it is dark or
     * see-through enough to need a light tile behind it (false while loading or without a logo).
     */
    onNeedsLight: ((Boolean) -> Unit)? = null
) {
    val smartPlate = onNeedsLight != null
    var loaded by remember(logo) { mutableStateOf(false) }
    var failed by remember(logo) { mutableStateOf(false) }
    val hasLogo = !logo.isNullOrBlank() && !failed
    val context = LocalContext.current
    // Pixels are read only when the plate is wanted, so other logos keep the faster hardware bitmaps.
    val model = remember(logo, smartPlate) {
        if (smartPlate && logo != null && !LogoTone.known.containsKey(logo)) ImageRequest.Builder(context).data(logo).allowHardware(false).build() else logo
    }
    Box(modifier.clip(RoundedCornerShape(corner)), contentAlignment = Alignment.Center) {
        if (!hasLogo || !loaded) {
            if (face != null) {
                face()
            } else if (group != null) {
                CategoryFace(name, group, compact)
            } else {
                Box(Modifier.fillMaxSize().background(placeholder), contentAlignment = Alignment.Center) {
                    Text(channelInitials(name), color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
        if (hasLogo) {
            AsyncImage(
                model = model,
                contentDescription = name,
                modifier = Modifier.fillMaxSize().padding(logoPadding),
                contentScale = contentScale,
                onSuccess = { success ->
                    if (smartPlate) {
                        val dark = LogoTone.known[logo] ?: ((success.result.drawable as? BitmapDrawable)?.bitmap
                            ?.let { LogoTone.needsPlate(it) } ?: false).also { LogoTone.known[logo] = it }
                        onNeedsLight(dark)
                    }
                    loaded = true
                },
                onError = { failed = true; onNeedsLight?.invoke(false) }
            )
        }
    }
}

/**
 * The face of a channel without a logo: its name only, cleaned of tags, split over two balanced
 * lines when that reads better, at the largest size the tile holds. [group] and [compact] are kept
 * for the callers; the face no longer shows the category.
 */
@Composable
private fun CategoryFace(name: String, @Suppress("UNUSED_PARAMETER") group: String, @Suppress("UNUSED_PARAMETER") compact: Boolean = false) {
    // No face of its own (owner, 8 Dec): the name is written on the tile itself, nearly edge to edge.
    Box(Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 1.dp)) {
        val clean = cleanChannelName(name)
        val face = remember(clean) { nameFace(clean) }
        if (face != null) FaceLines(face) else FittedName(clean)
    }
}

/** A name written line by line: [grey] is the grey line, [small] lines are 3/4 of the others' size. */
data class NameFace(val lines: List<String>, val grey: Int = -1, val small: Set<Int> = emptySet(), val centred: Boolean = true)

/**
 * The owner's pictures of 12 Dec, null for any other name (written as before): two long English words, the first grey
 * over the second, from the left ("Rashid" / "Almajed"); two words, Arabic or one of them under 4 letters, one line in
 * the middle ("راشد الماجد", "Sky عربية"); four Arabic pieces, two lines of two ("و" goes with the word after it);
 * English words then an Arabic one, three lines in the middle, the first grey ("BBC" / "News" / "عربية").
 */
fun nameFace(name: String): NameFace? {
    val words = name.split(' ').filter { it.isNotBlank() }
    fun arabic(w: String) = w.any { it in '؀'..'ۿ' }
    fun latin(w: String) = w.any { it in 'A'..'Z' || it in 'a'..'z' }
    if (words.none(::latin) && words.any(::arabic)) {
        val pieces = ArrayList<String>()
        var and = ""
        for (w in words) if (w == "و") and += "و " else { pieces += and + w; and = "" }
        if (and.isNotEmpty()) return null
        return when (pieces.size) {
            2 -> NameFace(listOf(pieces.joinToString(" ")))
            4 -> NameFace(listOf(pieces[0] + " " + pieces[1], pieces[2] + " " + pieces[3]))
            else -> null
        }
    }
    if (words.size == 2) return when {
        words.any { it.length < 4 } || words.any(::arabic) -> NameFace(listOf(words.joinToString(" ")))
        else -> NameFace(words, grey = 0, small = setOf(0), centred = false)
    }
    if (words.size >= 3 && arabic(words.last()) && words.dropLast(1).none(::arabic))
        return NameFace(listOf(words[0], words.subList(1, words.size - 1).joinToString(" "), words.last()), grey = 0, small = setOf(0, 2))
    return null
}

/** [NameFace] drawn at the largest size every line fits, the block in the tile's middle. */
@Composable
private fun FaceLines(face: NameFace) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        fun sizeOf(i: Int, main: Float) = if (i in face.small) main * .75f else main
        val fit = remember(face, maxW, maxH) {
            var low = MinNameSize; var high = MaxNameSize
            while (high - low > .5f) {
                val mid = (low + high) / 2f
                var h = 0
                var fits = true
                for (i in face.lines.indices) {
                    val size = measurer.measure(face.lines[i], nameStyle(sizeOf(i, mid)), softWrap = false).size
                    h += size.height
                    if (size.width > maxW) fits = false
                }
                if (fits && h <= maxH) low = mid else high = mid
            }
            low
        }
        var size by remember(fit) { mutableStateOf(fit) }
        val align = if (face.centred) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start
        val content = androidx.compose.ui.text.style.TextDirection.Content
        Column(Modifier.fillMaxWidth()) {
            for (i in face.lines.indices) {
                Text(
                    face.lines[i], Modifier.fillMaxWidth(), style = nameStyle(sizeOf(i, size)).copy(textDirection = content),
                    color = if (i == face.grey) Color.White.copy(alpha = .65f) else Color.White, textAlign = align, maxLines = 1,
                    softWrap = false, onTextLayout = { if (it.hasVisualOverflow && size > MinNameSize) size -= 1f }
                )
            }
        }
    }
}

/**
 * The whole name, never cut (owner, 8 Dec), in the middle of the tile (owner, 13 Dec), on one line or two, whichever
 * allows the larger size. A brand or "قناة" in front is written small and grey over the rest ([nameParts]).
 */
@Composable
internal fun FittedName(name: String, color: Color = Color.White, whole: Boolean = false) {
    // [whole]: the name as one block at the bottom where it starts, no small first word (a shared logo's label).
    val (lead, rest) = remember(name, whole) { if (whole) null to name else nameParts(name) }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = if (whole) Alignment.BottomStart else Alignment.Center) {
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val leadSize = 12f
        val fit = remember(name, maxW, maxH) {
            val room = maxH - if (lead == null) 0f else with(density) { (leadSize * 1.2f).sp.toPx() }
            val candidates = listOfNotNull(rest, smartSplit(rest))
            var best = candidates.first() to MinNameSize
            for (text in candidates) {
                // Largest size, in half points, whose layout stays inside the room left.
                var low = MinNameSize; var high = MaxNameSize
                while (high - low > .5f) {
                    val mid = (low + high) / 2f
                    val size = measurer.measure(text, nameStyle(mid), softWrap = false).size
                    if (size.width <= maxW && size.height <= room) low = mid else high = mid
                }
                // Two lines only when they allow a clearly larger size: "BBC One" stays on one line.
                if (low > best.second * (if (text == rest) 1f else 1.1f)) best = text to low
            }
            best
        }
        // Should the drawn text still not fit (fonts measured and drawn apart), it steps down until it does: never "…".
        var size by remember(fit) { mutableStateOf(fit.second) }
        val align = if (whole) androidx.compose.ui.text.style.TextAlign.Start else androidx.compose.ui.text.style.TextAlign.Center
        val content = androidx.compose.ui.text.style.TextDirection.Content
        Column(Modifier.fillMaxWidth()) {
            if (lead != null) Text(
                lead, Modifier.fillMaxWidth(), style = nameStyle(leadSize).copy(fontWeight = FontWeight.SemiBold, textDirection = content,
                    // Spaced letters for a brand (OSN); Arabic letters must stay joined.
                    letterSpacing = if (lead.any { it in '\u0600'..'\u06FF' }) 0.sp else 3.sp),
                color = color.copy(alpha = .6f), textAlign = align, maxLines = 1, softWrap = false
            )
            Text(
                fit.first, Modifier.fillMaxWidth(), style = nameStyle(size).copy(textDirection = content), color = color, textAlign = align,
                softWrap = false, onTextLayout = { if (it.hasVisualOverflow && size > MinNameSize) size -= 1f }
            )
        }
    }
}

/**
 * A name as the tile writes it: the first word apart, small, and the rest ("Globo" + "NSC Criciuma"), or no lead
 * for a single word. Short words and numbers stay with the word before them ("MBC 3" is one word), and a short first
 * word with the next ("TV Cultura" + "Educativa").
 */
fun nameParts(name: String): Pair<String?, String> {
    val chunks = nameChunks(name)
    // An Arabic first word belongs to the name ("الشرق الأوسط"); "قناة" says nothing, so it may step aside.
    val whole = chunks.size < 2 || (chunks.first() != "قناة" && chunks.first().any { it in '\u0600'..'\u06FF' })
    return if (whole) null to name.trim() else chunks.first() to chunks.drop(1).joinToString(" ")
}

private const val MinNameSize = 11f
private const val MaxNameSize = 34f

private fun nameStyle(size: Float) = TextStyle(
    fontSize = size.sp, lineHeight = (size * 1.12f).sp, fontWeight = FontWeight.Bold, fontFamily = StvFont,
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

/** Tags, quality marks and anything in brackets left out: "Adult Swim West [Not 24/7;Geo-blocked]" -> "Adult Swim West". */
fun cleanChannelName(name: String): String {
    val noBrackets = name.replace(Regex("""[\(\[\{][^)\]}]*[\)\]\}]"""), " ")
    val quality = setOf("hd", "fhd", "uhd", "sd", "4k", "8k", "hevc", "h265", "h264", "720p", "1080p", "2160p", "480p", "360p")
    val words = noBrackets.split(Regex("\\s+")).filter { it.isNotBlank() && it.lowercase().trim('|', '-', ':') !in quality }
    val cleaned = words.joinToString(" ").trim(' ', '|', '-', ':', '•')
    return cleaned.ifBlank { name.trim() }
}

/**
 * The name over two lines of about the same length, or null when it is one word. Numbers and
 * very short words stay with the word before them ("MBC 3", "Mubasher 24"); a word is never cut.
 */
fun smartSplit(name: String): String? {
    val chunks = nameChunks(name)
    if (chunks.size < 2) return null
    // The most even split; among splits about as even (one letter apart), the one with the longer
    // first line, so the name's lead words stay together: "Adult Swim / West", not "Adult / Swim West".
    val splits = (1 until chunks.size).map { at ->
        val first = chunks.subList(0, at).joinToString(" ").length
        val second = chunks.subList(at, chunks.size).joinToString(" ").length
        Triple(at, first, maxOf(first, second))
    }
    val even = splits.minOf { it.third }
    val bestAt = splits.filter { it.third <= even + 1 }.maxBy { it.second }.first
    return chunks.subList(0, bestAt).joinToString(" ") + "\n" + chunks.subList(bestAt, chunks.size).joinToString(" ")
}

/** The name's words, short pieces glued to their neighbour so they never stand alone ("MBC 3", "TV Cultura"). */
private fun nameChunks(name: String): List<String> {
    val words = name.split(' ').filter { it.isNotBlank() }
    val chunks = ArrayList<String>()
    for (word in words) {
        val short = word.length <= 2 || word.all { it.isDigit() || it == '+' }
        if (short && chunks.isNotEmpty()) chunks[chunks.size - 1] = chunks.last() + " " + word else chunks += word
    }
    if (chunks.size > 1 && (chunks[0].length <= 2)) { chunks[1] = chunks[0] + " " + chunks[1]; chunks.removeAt(0) }
    return chunks
}

/**
 * Decides which logos need a light plate: those that are mostly dark, or whose drawn parts are
 * dark enough to vanish against the dark tile through their see-through gaps. Each logo is
 * judged once and remembered.
 */
object LogoTone {
    val known = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun needsPlate(bitmap: android.graphics.Bitmap): Boolean {
        if (bitmap.width <= 0 || bitmap.height <= 0) return false
        val steps = 28
        var drawn = 0
        var dark = 0
        var light = 0.0
        for (y in 0 until steps) for (x in 0 until steps) {
            val c = bitmap[x * (bitmap.width - 1) / (steps - 1), y * (bitmap.height - 1) / (steps - 1)]
            val a = (c ushr 24) and 0xFF
            if (a < 60) continue
            val l = (.299 * ((c shr 16) and 0xFF) + .587 * ((c shr 8) and 0xFF) + .114 * (c and 0xFF)) / 255.0
            drawn++
            light += l
            if (l < .22) dark++
        }
        if (drawn < steps) return false
        return plate(light / drawn, dark.toFloat() / drawn)
    }

    /**
     * A light tile for a logo that is dark on average, or whose dark points are a quarter or more
     * of it: CNBC (0.32) needs one, Univision's grey words (0.19) read well on the dark tile.
     */
    fun plate(light: Double, darkShare: Float): Boolean = light < .36 || darkShare > .25f
}

/**
 * For channels that share one logo (a family: beIN Sports, OSN, one channel in several languages),
 * the words that tell each apart: the words every channel of the family has (the logo says them),
 * picture sizes ("720", "1080") and quality tags are left out. "DW Arabic", "DW English" ->
 * "Arabic", "English"; "Alwan Sport 1", "Alwan Sport 2" -> "1", "2". (On a sports tile the label
 * also loses "Sports": see [sportLabelText].) Returns channel key -> label.
 */
fun distinguishingLabels(channels: List<com.streamtv.data.Channel>): Map<String, String> {
    val quality = setOf("hd", "fhd", "uhd", "sd", "4k", "hevc", "h265", "tv")
    // Every picture size, with or without "p" (576p, 240p were missing: "576p" showed beside the SD tag).
    val size = Regex("(240|360|480|540|576|720|1080|1440|2160)p?")
    // Words in round brackets count like the others ("France" in "arte (France)"); tags in square
    // ones ("[Geo-blocked]") and picture sizes never show. (Patterns made once, not once per name.)
    val tag = Regex("""\[[^\]]*]"""); val round = Regex("[()]"); val space = Regex("\\s+")
    fun words(name: String) = name.replace(tag, " ").replace(round, " ")
        .split(space).filter { it.isNotBlank() && it.lowercase() !in quality && !size.matches(it.lowercase()) }
    val out = HashMap<String, String>()
    channels.filter { !it.logo.isNullOrBlank() }.groupBy { it.logo!! }.values.filter { it.size > 1 }.forEach { group ->
        val all = group.map { words(it.name) }
        // Only the words every channel under the logo has are the logo's ("beIN", "arte"): a word some
        // of them share still tells those from the rest ("Germany" in two of three). Numbers always
        // tell channels apart, so they are never the logo's.
        val counts = all.flatMap { w -> w.filter { word -> word.any { it.isLetter() } }.map { it.lowercase() }.toSet() }.groupingBy { it }.eachCount()
        val family = counts.filter { it.value == group.size }.keys
        group.zip(all).forEach { (channel, w) ->
            val label = w.filter { it.lowercase() !in family }.joinToString(" ")
            if (label.isNotBlank()) out[channel.key] = label
        }
    }
    return out
}

/**
 * What a group of sibling channels share, once the words of [mark] (the part that tells this one
 * apart) are taken out: "ITV1 North West (1080p)" with mark "North West" -> "ITV1". The name
 * itself when nothing is left.
 */
fun sharedName(name: String, mark: String?): String {
    if (mark.isNullOrBlank()) return name
    val noise = Regex("""\s*[\(\[][^)\]]*[\)\]]""")
    val quality = setOf("hd", "fhd", "uhd", "sd", "4k", "hevc", "h265", "720p", "1080p", "2160p", "480p", "360p")
    val own = mark.lowercase().split(Regex("\\s+")).toSet()
    val left = noise.replace(name, " ").split(Regex("\\s+"))
        .filter { it.isNotBlank() && it.lowercase() !in own && it.lowercase() !in quality }
        .joinToString(" ")
    return left.ifBlank { name }
}


/**
 * A sports label without what the logo already says ("Sport", "Sports") and without picture sizes
 * ("720", "1080"), which are not the channel's number: "Sports HD1 1080" -> "HD1",
 * "Sport SD4" -> "SD4", "720 English 1" -> "English 1". The label itself when nothing would be left.
 */
internal fun sportLabelText(text: String): String {
    val words = text.split(' ').filter { it.isNotBlank() }
    val kept = words.filter { w ->
        val plain = w.lowercase().trim('.', ',', ':')
        plain !in setOf("sport", "sports", "spor") && !Regex("(360|480|576|720|1080|2160)p?").matches(plain)
    }
    return kept.joinToString(" ").ifBlank { text }
}

/** A family tile's label: what tells the channel apart ("7", "Xtra 7", "News"), bold and clear. */
@Composable
fun SportLabel(text: String, onLight: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(
            sportLabelText(text), color = if (onLight) Color(0xFF2A3045) else Color(0xFFD6D8DE), fontSize = 17.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false), fontFamily = StvFont)
        )
    }
}

/** A stream's quality as a short tag: "4K", "HD" or "SD" (empty when the name says nothing). FHD is HD, UHD is 4K. */
fun qualityTag(name: String): String {
    val q = Regex("\\b(\\d{3,4}p|4K|UHD|FHD|HD|SD)\\b", RegexOption.IGNORE_CASE).find(name)?.value?.uppercase() ?: return ""
    return when (q) {
        "4K", "UHD", "2160P" -> "4K"
        "SD", "480P", "360P", "576P", "240P" -> "SD"
        else -> "HD"
    }
}

/**
 * Channels that come in more than one quality (ZDF HD next to ZDF SD): channel key -> its quality
 * tag. Versions are told by name, whatever their logos: the name without its quality marks and
 * [tags]. A channel in one version gets none, even when its name says HD. Give it the tiles' clean
 * names, so "ʜᴅ" and the like read as HD.
 */
fun qualityBadges(channels: List<com.streamtv.data.Channel>): Map<String, String> {
    val marks = Regex("\\b(\\d{3,4}p|4K|8K|UHD|FHD|HD|SD|HEVC|H26[45])\\b", RegexOption.IGNORE_CASE)
    val tag = Regex("""\[[^\]]*]"""); val round = Regex("[()]"); val space = Regex("\\s+")
    fun version(name: String) = marks.replace(name.replace(tag, " ").replace(round, " "), " ")
        .lowercase().split(space).filter { it.isNotBlank() }.joinToString(" ")
    val out = HashMap<String, String>()
    for (group in channels.groupBy { version(it.name) }.values) {
        if (group.size < 2) continue
        val tags = group.associate { it.key to qualityTag(it.name) }
        if (tags.values.toSet().size > 1) tags.forEach { (key, tag) -> if (tag.isNotEmpty()) out[key] = tag }
    }
    return out
}

/** The quality badge at the foot of a tile: a dark pill, red for 4K. */
@Composable
fun QualityBadge(tag: String, modifier: Modifier = Modifier) {
    // A small see-through dark tag with a thin light frame: readable over any logo, light or dark.
    Text(
        tag,
        modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF14161E).copy(alpha = .6f))
            .border(1.dp, Color.White.copy(alpha = .35f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        // Without the font's spare room above and below, the tag hugs the letters: low and slim.
        style = androidx.compose.ui.text.TextStyle(
            lineHeight = 9.sp,
            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both
            )
        )
    )
}
