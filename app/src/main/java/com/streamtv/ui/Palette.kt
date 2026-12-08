package com.streamtv.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.streamtv.R

/** The app's colours, in one place. Screens read them through [ActivePalette]. */
data class StvPalette(
    /** The deepest tone: page edges, scrims, dark text on light buttons. */
    val ink: Color,
    /** Main text and light marks. */
    val text: Color,
    /** Secondary text. */
    val muted: Color,
    /** Check marks, "Active" labels and other small highlights. */
    val accent: Color,
    /** Solid dark glass behind bars and fields. */
    val glass: Color,
    /** The focused control. */
    val focus: List<Color>,
    /** The short pulse when OK is pressed. */
    val press: List<Color>,
    /** The page backdrop, top to bottom. */
    val backdrop: List<Color>,
    /** Soft colour glows over the backdrop (none on the plain black page): colour, centre and radius as parts of the width. */
    val glows: List<Glow> = emptyList(),
    /** See-through glass panels, top to bottom. */
    val glassFill: List<Color>,
    /** Channel and title tiles: focused, then resting. */
    val tileFocused: List<Color>,
    val tile: List<Color>,
    /** The focused row in the live player's channel list. */
    val listFocus: List<Color>,
    /** Top of the welcome page's gradient. */
    val welcomeTop: Color,
    /** Solid glass behind pop-ups and the players' bars and lists. */
    val panel: Color = Color(0xF01C1C1E),
    /** Faces of channels without a logo, picked by the channel's name, top to bottom. */
    val faces: List<List<Color>> = listOf(
        listOf(Color(0xFF30363B), Color(0xFF202428), Color(0xFF141719)),
        listOf(Color(0xFF3A3430), Color(0xFF29231F), Color(0xFF171513)),
        listOf(Color(0xFF34343A), Color(0xFF25252B), Color(0xFF151519)),
        listOf(Color(0xFF303A39), Color(0xFF222B2A), Color(0xFF141A19))
    ),
    /** The light pill behind the focused row in pop-ups and players, and the text on it. */
    val lit: Color = Color(0xF2F2F2F7),
    val onLit: Color = Color(0xFF1C1C1E),
    /** The app's accent, the mint of the logo: the big channel number, the typed number, "Now", reminders. */
    val number: Color = Color(0xFF21B482),
    /** The info bar's programme line, faint: the part already shown (the accent), and the part to come. */
    val progressDone: Color = Color(0x9921B482),
    val progressLeft: Color = Color(0x2EFFFFFF),
    /** Error messages. */
    val error: Color = Color(0xFFFF8B7B),
    /** Secondary text over video. */
    val overlayMuted: Color = Color(0xFFB5B5BA),
    /** The filled part of the film and episode time bar. */
    val seek: Color = Color(0xE6FFFFFF),
    /** The pale tile behind dark logos: resting, then focused (top to bottom). */
    val lightTile: List<Color> = listOf(Color(0xFFC4CAD4), Color(0xFF8E96A5)),
    val lightTileFocused: List<Color> = listOf(Color(0xFFD3D8E0), Color(0xFFA2AAB8)),
    /** The STV wordmark drawn for this theme. */
    val wordmark: Int = R.drawable.stv_wordmark
) {
    val focusBrush: Brush get() = Brush.verticalGradient(focus)
    val pressBrush: Brush get() = Brush.verticalGradient(press)
    val glassFillBrush: Brush get() = Brush.verticalGradient(glassFill)
}

object Palettes {
    /** The app's one look. */
    val Default = StvPalette(
        ink = Color(0xFF000000), text = Color(0xFFFFFFFF), muted = Color(0xFF99999E), accent = Color(0xFFD5DADF), glass = Color(0xFF29292C),
        focus = listOf(Color(0xFF8290A6), Color(0xFF647187)),
        press = listOf(Color(0xFFC6D1E3), Color(0xFF9FADC6)),
        // Black, a touch lighter at the top.
        backdrop = listOf(Color(0xFF1A1B1E), Color(0xFF0A0A0B), Color(0xFF000000)),
        glassFill = listOf(Color(0xB3262931), Color(0xB3131519)),
        tileFocused = listOf(Color(0xFF465064), Color(0xFF2B3240)),
        tile = listOf(Color(0xFF252A33), Color(0xFF171B22)),
        listFocus = listOf(Color(0xFF7C889D), Color(0xFF5F6B80)),
        welcomeTop = Color(0xFF16161A)
    )

}

/**
 * The colour of the focused row, button and menu item everywhere, picked in Settings:
 * white, green, red, blue or blue grey ([FocusHues]; "blue" is the blue grey), each light, medium or dark (0..2).
 * Gives the fill and the text drawn on it.
 */
internal val FocusHues = listOf("white", "green", "red", "trueblue", "blue")

internal fun focusColours(hue: String, shade: Int): Pair<Color, Color> {
    val dark = Color(0xFF1C1C1E)
    val i = shade.coerceIn(0, 2)
    return when (hue) {
        "green" -> listOf(Color(0xFF21B482) to Color(0xFF0B1F16), Color(0xFF178A62) to Color.White, Color(0xFF0F5A3A) to Color.White)[i]
        "blue" -> listOf(Color(0xFF8B97AC), Color(0xFF6E7A8F), Color(0xFF515D72))[i] to Color.White
        "red" -> listOf(Color(0xFFD8636B), Color(0xFFC04A55), Color(0xFF9A3340))[i] to Color.White
        "trueblue" -> listOf(Color(0xFF3D8BFF), Color(0xFF1E6FE0), Color(0xFF1450A8))[i] to Color.White
        else -> Color(0xFFF2F2F7).copy(alpha = listOf(.85f, .70f, .55f)[i]) to dark
    }
}

/** [Palettes.Default] with the chosen focus colour in every place a focus is drawn. */
internal fun paletteWithFocus(hue: String, shade: Int): StvPalette {
    val (fill, ink) = focusColours(hue, shade)
    // A press keeps the focus colour (the row shrinks a touch): a different, light press colour made
    // the white text on it vanish for a moment.
    return Palettes.Default.copy(focus = listOf(fill, fill), listFocus = listOf(fill, fill), lit = fill, onLit = ink, press = listOf(fill, fill))
}

/** The page backdrop (owner, 7 Dec): a grey lit from the middle, darker towards the edges; or the one tried in Settings › Backgrounds. */
fun Modifier.pageBackdrop(): Modifier = drawBehind { Backdrops.draw(this, Backdrops.chosen) }

/**
 * TEMPORARY (owner, 7 Dec): ten backdrops to try on the TV from Settings › Backgrounds; the section
 * goes once he has chosen. Colours, soft blurs and (owner, 8 Dec) three night photos; no movement. 0 is the grey above.
 */
object Backdrops {
    const val count = 10
    var chosen by mutableIntStateOf(0)
    /** Set by MainActivity: the photos are read from the app's resources the first time one is drawn. */
    var resources: android.content.res.Resources? = null
    private val pictures = HashMap<Int, androidx.compose.ui.graphics.ImageBitmap?>()

    // A night photo filling the space (cut to its shape from the middle), darkened so tiles and words stay clear.
    private fun DrawScope.photo(id: Int) {
        val picture = pictures.getOrPut(id) { resources?.let { android.graphics.BitmapFactory.decodeResource(it, id)?.asImageBitmap() } }
            ?: return drawRect(Color(0xFF101114))
        val fit = maxOf(size.width / picture.width, size.height / picture.height)
        val w = (size.width / fit).toInt().coerceAtMost(picture.width); val h = (size.height / fit).toInt().coerceAtMost(picture.height)
        drawImage(picture, IntOffset((picture.width - w) / 2, (picture.height - h) / 2), IntSize(w, h),
            dstSize = IntSize(size.width.toInt(), size.height.toInt()))
        drawRect(Color.Black.copy(alpha = .45f))
    }

    private fun DrawScope.lit(centre: Color, middle: Color, edge: Color) = drawRect(Brush.radialGradient(
        0f to centre, .55f to middle, 1f to edge,
        center = Offset(size.width * .5f, size.height * .45f), radius = size.width * .62f
    ))
    // A soft round cloud of colour, for the blurs.
    private fun DrawScope.cloud(colour: Color, x: Float, y: Float, r: Float) = drawRect(Brush.radialGradient(
        listOf(colour, colour.copy(alpha = 0f)), center = Offset(size.width * x, size.height * y), radius = size.width * r
    ))

    fun draw(scope: DrawScope, which: Int) = with(scope) {
        when (which) {
            // Owner, 8 Dec: 1 (the grey) and 9 stay; 2, 4, 6 and 7 replaced by a strong red and three night photos.
            // Strong red running down into black.
            1 -> drawRect(Brush.linearGradient(0f to Color(0xFF8E1119), .45f to Color(0xFF3A0A0E), 1f to Color(0xFF080607),
                start = Offset.Zero, end = Offset(size.width * .45f, size.height)))
            // Charcoal with a warm amber glow in a corner.
            2 -> { drawRect(Color(0xFF1E1C1B)); cloud(Color(0xFFC9822E).copy(alpha = .35f), .85f, .85f, .6f) }
            // A snowy mountain under the stars (photo, Unsplash).
            3 -> photo(R.drawable.backdrop_mountain)
            // Near black under a soft spotlight from above.
            4 -> { drawRect(Color(0xFF0E0E10)); cloud(Color.White.copy(alpha = .16f), .5f, 0f, .7f) }
            // A city's lights at night (photo, Unsplash).
            5 -> photo(R.drawable.backdrop_city)
            // Moonlight on the sea (photo, Unsplash).
            6 -> photo(R.drawable.backdrop_sea)
            // Dusk: blue and green clouds on the dark.
            7 -> { drawRect(Color(0xFF0D1420)); cloud(Color(0xFF2E7FA8).copy(alpha = .40f), .25f, .35f, .5f); cloud(Color(0xFF2FA37A).copy(alpha = .30f), .7f, .6f, .5f) }
            8 -> { drawRect(Color(0xFF353B47)); cloud(Color(0xFF3F6FB0).copy(alpha = .55f), .25f, .3f, .55f); cloud(Color(0xFF9097A3).copy(alpha = .40f), .78f, .72f, .5f) }
            // Calm steel blue, darker at the edges.
            9 -> lit(Color(0xFF45566E), Color(0xFF3A495E), Color(0xFF232C38))
            else -> lit(Color(0xFF555558), Color(0xFF3A3A3D), Color(0xFF242426))
        }
    }
}

/** The glass side panel of every page (owner, 7 Dec): black and see-through, a soft shine from its top corner. */
val PanelGlass = Color(0x940E0E10)
val PanelShine = Brush.linearGradient(
    0f to Color.White.copy(alpha = .13f), .28f to Color.White.copy(alpha = .04f), .55f to Color.Transparent, 1f to Color.Black.copy(alpha = .18f),
    start = Offset.Zero, end = Offset.Infinite
)
val PanelEdge = Brush.verticalGradient(listOf(Color.White.copy(alpha = .24f), Color.White.copy(alpha = .08f)))

/** Each tab's own colour when it is open: Live TV green, Movies blue, Series pink, Search white, Settings grey. */
val TabColours = mapOf(
    "Live TV" to Color(0xFF1F9D6B), "Movies" to Color(0xFF2F7BE5), "Series" to Color(0xFFD9468F),
    // Search orange (owner, 8 Dec): its white was the same as a tab in focus.
    "Search" to Color(0xFFF28C28),
    // Settings a darker grey (owner, 8 Dec): the light one read as a second focus beside the white one.
    "Settings" to Color(0xFF5E5E64)
)

/** A soft round glow of colour, fading out to nothing: the look of a blurred picture, drawn cheaply. */
data class Glow(val colour: Color, val x: Float, val y: Float, val radius: Float)


/** The colours in use; read by every screen. */
object ActivePalette {
    var current: StvPalette by mutableStateOf(paletteWithFocus("green", 1))
}
