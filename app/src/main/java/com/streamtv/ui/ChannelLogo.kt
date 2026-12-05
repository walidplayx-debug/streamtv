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
            if (group != null) {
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
    Box(
        Modifier.fillMaxSize().background(Brush.linearGradient(ActivePalette.current.faces[0].take(2))).padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        FittedName(cleanChannelName(name))
    }
}

/** The name at the largest size that fits, on the layout (one line or two) that allows the larger size. */
@Composable
private fun FittedName(name: String) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val fit = remember(name, maxW, maxH) {
            val candidates = listOfNotNull(name, smartSplit(name))
            var best = candidates.first() to MinNameSize
            for (text in candidates) {
                // Largest size, in half points, whose layout stays inside the face.
                var low = MinNameSize; var high = MaxNameSize
                while (high - low > .5f) {
                    val mid = (low + high) / 2f
                    val size = measurer.measure(text, nameStyle(mid), softWrap = false).size
                    if (size.width <= maxW && size.height <= maxH) low = mid else high = mid
                }
                // Two lines only when they allow a clearly larger size: "BBC One" stays on one line.
                if (low > best.second * (if (text == name) 1f else 1.1f)) best = text to low
            }
            best
        }
        Text(
            fit.first, style = nameStyle(fit.second), color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2, softWrap = false, overflow = TextOverflow.Ellipsis
        )
    }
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
    val words = name.split(' ').filter { it.isNotBlank() }
    // Glue short pieces to their neighbour so they never sit alone on a line.
    val chunks = ArrayList<String>()
    for (word in words) {
        val short = word.length <= 2 || word.all { it.isDigit() || it == '+' }
        if (short && chunks.isNotEmpty()) chunks[chunks.size - 1] = chunks.last() + " " + word else chunks += word
    }
    if (chunks.size > 1 && (chunks[0].length <= 2)) { chunks[1] = chunks[0] + " " + chunks[1]; chunks.removeAt(0) }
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

/**
 * Decides which logos need the light tile: the tile on which less of the logo vanishes. A point is
 * lost on the dark tile when it is dim (contrast < 3: black, navy, blue) and on the light tile when
 * it is pale (contrast < 2.5: white, light grey, yellow); a strong red, orange, yellow, green or pink
 * shows on both. A patch of lost points counts only when it meets the tile (touches a see-through
 * point) and is not a ground: other colours of the logo closed in by it (Al Arabiya's navy square,
 * a black box behind white words). A solid shape with see-through holes (A&E, the "20" disc, the
 * Bundestag eagle) has nothing inside it, so it is lost. The light tile is taken when more than 4%
 * is lost on the dark one and clearly more than on the light one. A logo that fills its picture
 * brings its own background and keeps the dark tile. Each logo is judged once and remembered.
 */
object LogoTone {
    val known = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    // The middle of each tile's gradient (Palette: tile, lightTile), as relative luminance.
    private val darkTile = luminance(0xFF1E222A.toInt())
    private val lightTile = luminance(0xFFA9B0BC.toInt())

    fun needsPlate(bitmap: android.graphics.Bitmap): Boolean {
        if (bitmap.width <= 0 || bitmap.height <= 0) return false
        val steps = 28
        return needsPlate(IntArray(steps * steps) { i ->
            bitmap[(i % steps) * (bitmap.width - 1) / (steps - 1), (i / steps) * (bitmap.height - 1) / (steps - 1)]
        }, steps)
    }

    /** [grid]: the logo's points (ARGB), [steps] by [steps], row after row. */
    fun needsPlate(grid: IntArray, steps: Int): Boolean {
        val size = steps * steps
        val drawnAt = BooleanArray(size) { (grid[it] ushr 24) >= 60 }
        val drawn = drawnAt.count { it }
        if (drawn < steps || drawn * 10 >= size * 9) return false
        val dim = BooleanArray(size)
        val pale = BooleanArray(size)
        for (i in 0 until size) {
            if (!drawnAt[i] || strongHue(grid[i])) continue
            val l = luminance(grid[i])
            dim[i] = contrast(l, darkTile) < 3.0
            pale[i] = contrast(l, lightTile) < 2.5
        }
        val lostOnDark = lost(dim, drawnAt, steps).toFloat() / drawn
        val lostOnLight = lost(pale, drawnAt, steps).toFloat() / drawn
        return lostOnDark >= .04f && lostOnDark > 1.5f * lostOnLight
    }

    /** How many points of [kind] are lost: patches that meet the tile and close in no other colour. */
    private fun lost(kind: BooleanArray, drawnAt: BooleanArray, n: Int): Int {
        val patch = IntArray(n * n) { -1 }
        var total = 0
        var id = 0
        for (start in 0 until n * n) {
            if (!kind[start] || patch[start] >= 0) continue
            val members = ArrayList<Int>()
            val stack = arrayListOf(start)
            patch[start] = id
            var meetsTile = false
            var x0 = n; var y0 = n; var x1 = -1; var y1 = -1
            while (stack.isNotEmpty()) {
                val i = stack.removeAt(stack.size - 1)
                members.add(i)
                val x = i % n; val y = i / n
                x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y)
                for ((a, b) in arrayOf(x - 1 to y, x + 1 to y, x to y - 1, x to y + 1)) {
                    if (a !in 0 until n || b !in 0 until n || !drawnAt[b * n + a]) { meetsTile = true; continue }
                    val j = b * n + a
                    if (kind[j] && patch[j] < 0) { patch[j] = id; stack.add(j) }
                }
            }
            if (meetsTile) {
                var inside = 0
                for (y in y0..y1) for (x in x0..x1) {
                    val i = y * n + x
                    if (!drawnAt[i] || kind[i]) continue
                    if ((0 until x).any { patch[y * n + it] == id } && (x + 1 until n).any { patch[y * n + it] == id } &&
                        (0 until y).any { patch[it * n + x] == id } && (y + 1 until n).any { patch[it * n + x] == id }) inside++
                }
                if (inside * 20 < members.size) total += members.size
            }
            id++
        }
        return total
    }

    /** Saturated and not blue or violet (Lab chroma above 45, hue outside 230-320 degrees). */
    private fun strongHue(c: Int): Boolean {
        fun lin(v: Int) = (v / 255.0).let { if (it <= .04045) it / 12.92 else Math.pow((it + .055) / 1.055, 2.4) }
        val r = lin((c shr 16) and 0xFF); val g = lin((c shr 8) and 0xFF); val b = lin(c and 0xFF)
        fun f(t: Double) = if (t > .008856) Math.cbrt(t) else 7.787 * t + 16.0 / 116
        val fx = f((.4124 * r + .3576 * g + .1805 * b) / .9505)
        val fy = f(.2126 * r + .7152 * g + .0722 * b)
        val fz = f((.0193 * r + .1192 * g + .9505 * b) / 1.089)
        val la = 500 * (fx - fy); val lb = 200 * (fy - fz)
        val hue = (Math.toDegrees(Math.atan2(lb, la)) + 360) % 360
        return Math.hypot(la, lb) > 45 && hue !in 230.0..320.0
    }

    private fun luminance(c: Int): Double {
        fun lin(v: Int) = (v / 255.0).let { if (it <= .04045) it / 12.92 else Math.pow((it + .055) / 1.055, 2.4) }
        return .2126 * lin((c shr 16) and 0xFF) + .7152 * lin((c shr 8) and 0xFF) + .0722 * lin(c and 0xFF)
    }

    private fun contrast(a: Double, b: Double) = (maxOf(a, b) + .05) / (minOf(a, b) + .05)
}

/**
 * For channels that share one logo (a family: beIN Sports, OSN, one channel in several languages),
 * the words that tell each apart: the words every channel of the family has (the logo says them),
 * picture sizes ("720", "1080") and quality tags are left out. "DW Arabic", "DW English" ->
 * "Arabic", "English"; "Alwan Sport 1", "Alwan Sport 2" -> "1", "2". (On a sports tile the label
 * also loses "Sports": see [sportLabelText].) Returns channel key -> label.
 */
fun distinguishingLabels(channels: List<com.streamtv.data.Channel>): Map<String, String> {
    val quality = setOf("hd", "fhd", "uhd", "sd", "4k", "hevc", "h265", "720p", "1080p", "2160p", "480p", "360p", "tv",
        "720", "1080", "2160", "576", "480", "360")
    // Words in round brackets count like the others ("France" in "arte (France)"); tags in square
    // ones ("[Geo-blocked]") and picture sizes never show.
    fun words(name: String) = name.replace(Regex("""\[[^\]]*]"""), " ").replace(Regex("[()]"), " ")
        .split(Regex("\\s+")).filter { it.isNotBlank() && it.lowercase() !in quality }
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
 * The label on a tile: the distinguishing words under the logo, dark on a silver tile and light on
 * a dark one, so it always reads.
 */
@Composable
fun TileLabel(text: String, onLight: Boolean, modifier: Modifier = Modifier) {
    // No extra font padding: the line sits centred and its descenders (y, g, p) are never cut.
    Box(modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(
            text, color = if (onLight) Color(0xFF2A3045) else Color(0xFFD6D8DE), fontSize = 13.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false), lineHeight = 15.sp, fontFamily = StvFont)
        )
    }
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
    fun version(name: String) = marks.replace(name.replace(Regex("""\[[^\]]*]"""), " ").replace(Regex("[()]"), " "), " ")
        .lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" ")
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
