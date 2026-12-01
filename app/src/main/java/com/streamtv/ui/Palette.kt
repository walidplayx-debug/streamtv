package com.streamtv.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    /** Soft colour glows over the backdrop (the "blur" backgrounds): colour, centre and radius as parts of the width. */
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
    val backdropBrush: Brush get() = Brush.verticalGradient(backdrop)
    val glassFillBrush: Brush get() = Brush.verticalGradient(glassFill)
}

object Palettes {
    /** The app's one look. */
    val Default = StvPalette(
        ink = Color(0xFF000000), text = Color(0xFFFFFFFF), muted = Color(0xFF99999E), accent = Color(0xFFD5DADF), glass = Color(0xFF29292C),
        focus = listOf(Color(0xFF8290A6), Color(0xFF647187)),
        press = listOf(Color(0xFFC6D1E3), Color(0xFF9FADC6)),
        backdrop = listOf(Color(0xFF1A1D24), Color(0xFF111318), Color(0xFF0B0C0F)),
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
        "red" -> listOf(Color(0xFFD0595A), Color(0xFFB03A36), Color(0xFF8A2622))[i] to Color.White
        "trueblue" -> listOf(Color(0xFF3D8BFF), Color(0xFF1E6FE0), Color(0xFF1450A8))[i] to Color.White
        else -> Color(0xFFF2F2F7).copy(alpha = listOf(.85f, .70f, .55f)[i]) to dark
    }
}

/** [Palettes.Default] with the chosen focus colour in every place a focus is drawn, on the chosen [Backdrops] entry. */
internal fun paletteWithFocus(hue: String, shade: Int, backdrop: Int = 0): StvPalette {
    val (fill, ink) = focusColours(hue, shade)
    val page = Backdrops.getOrElse(backdrop) { Backdrops[0] }
    val colours = if (page.colours.size > 1) page.colours else page.colours + page.colours
    return Palettes.Default.copy(focus = listOf(fill, fill), listFocus = listOf(fill, fill), lit = fill, onLit = ink, backdrop = colours, glows = page.glows)
}

/** The page backdrop with its glows (if any), under a faint dark veil so text stays easy to read. */
fun Modifier.pageBackdrop(): Modifier = drawBehind {
    val palette = ActivePalette.current
    drawRect(palette.backdropBrush)
    if (palette.glows.isEmpty()) return@drawBehind
    for (glow in palette.glows) {
        val centre = Offset(size.width * glow.x, size.height * glow.y)
        drawCircle(Brush.radialGradient(listOf(glow.colour, glow.colour.copy(alpha = 0f)), centre, size.width * glow.radius), size.width * glow.radius, centre)
    }
    drawRect(Color(0x2E0A0C12))
}

/** A soft round glow of colour, fading out to nothing: the look of a blurred picture, drawn cheaply. */
data class Glow(val colour: Color, val x: Float, val y: Float, val radius: Float)

/** The backgrounds offered in Settings › Appearance: a name, the backdrop top to bottom, and its glows. */
internal class Backdrop(val name: String, val colours: List<Color>, val glows: List<Glow> = emptyList())

private fun glows(vararg g: Pair<Long, FloatArray>) = g.map { (c, v) -> Glow(Color(c), v[0], v[1], v[2]) }

internal val Backdrops = listOf(
    Backdrop("Navy", listOf(Color(0xFF1A1D24), Color(0xFF111318), Color(0xFF0B0C0F))),
    Backdrop("Charcoal", listOf(Color(0xFF1C1C1E), Color(0xFF0D0D0F))),
    Backdrop("Night green", listOf(Color(0xFF0F2A22), Color(0xFF0A1713), Color(0xFF060C0A))),
    Backdrop("Night blue", listOf(Color(0xFF14233F), Color(0xFF0C1628), Color(0xFF070C16))),
    Backdrop("Night violet", listOf(Color(0xFF241A3A), Color(0xFF161025), Color(0xFF0C0914))),
    Backdrop("Burgundy", listOf(Color(0xFF3A1518), Color(0xFF220C0E), Color(0xFF120708))),
    Backdrop("Aurora", listOf(Color(0xFF141826)), glows(0xFF1F8F78 to floatArrayOf(.2f, .25f, .45f), 0xFF5B3FA0 to floatArrayOf(.8f, .7f, .5f), 0xFF1D4F8F to floatArrayOf(.7f, .1f, .37f))),
    Backdrop("Sunset", listOf(Color(0xFF1A1420)), glows(0xFFB0493C to floatArrayOf(.15f, .8f, .45f), 0xFF7A3C86 to floatArrayOf(.75f, .25f, .45f), 0xFFC27A3A to floatArrayOf(.85f, .9f, .33f))),
    Backdrop("Ocean", listOf(Color(0xFF0F1A26)), glows(0xFF1C6FA8 to floatArrayOf(.25f, .3f, .45f), 0xFF178A72 to floatArrayOf(.75f, .75f, .45f), 0xFF2B3F8F to floatArrayOf(.85f, .15f, .37f))),
    Backdrop("Silver", listOf(Color(0xFF262B35)), glows(0xFF5D6B82 to floatArrayOf(.2f, .2f, .5f), 0xFF3F4A5C to floatArrayOf(.8f, .8f, .5f), 0xFF7A8599 to floatArrayOf(.7f, .3f, .33f))),
    Backdrop("Mint", listOf(Color(0xFF0C1A16)), glows(0xFF21B482 to floatArrayOf(.25f, .7f, .4f), 0xFF0F5A3A to floatArrayOf(.8f, .25f, .5f), 0xFF2B6F8F to floatArrayOf(.75f, .85f, .33f))),
    Backdrop("Lilac", listOf(Color(0xFF1A1626)), glows(0xFF8A5FC0 to floatArrayOf(.2f, .25f, .4f), 0xFFC0608A to floatArrayOf(.8f, .8f, .4f), 0xFF4A5FC0 to floatArrayOf(.8f, .15f, .37f)))
)

/** The colours in use; read by every screen. */
object ActivePalette {
    var current: StvPalette by mutableStateOf(paletteWithFocus("white", 0))
}
