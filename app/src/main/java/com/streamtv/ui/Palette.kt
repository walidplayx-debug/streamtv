package com.streamtv.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.streamtv.R
import kotlin.math.ceil
import kotlin.math.sin

/** The app's colours, in one place. Screens read them through [ActivePalette]. */
data class GalsaPalette(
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
    /** Posters of films and series without a picture, picked by the title's name, top to bottom. */
    val posters: List<List<Color>> = listOf(
        listOf(Color(0xFF7A2E3A), Color(0xFF1A121A)),
        listOf(Color(0xFF1F5C52), Color(0xFF11161E)),
        listOf(Color(0xFF7A5320), Color(0xFF1B1519)),
        listOf(Color(0xFF43356E), Color(0xFF14121F)),
        listOf(Color(0xFF24527A), Color(0xFF10141F)),
        listOf(Color(0xFF5E2D68), Color(0xFF17111D))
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
    /** The focus on Remove in a playlist's options, the one that is not green. */
    val danger: Color = Color(0xFFB23A3A),
    /** Secondary text over video. */
    val overlayMuted: Color = Color(0xFFB5B5BA),
    /** The pale tile behind dark logos: resting, then focused (top to bottom). */
    val lightTile: List<Color> = listOf(Color(0xFFC4CAD4), Color(0xFF8E96A5)),
    val lightTileFocused: List<Color> = listOf(Color(0xFFD3D8E0), Color(0xFFA2AAB8)),
    /** The galsa TV wordmark drawn for this theme. */
    val wordmark: Int = R.drawable.galsa_wordmark
) {
    val focusBrush: Brush get() = Brush.verticalGradient(focus)
    val pressBrush: Brush get() = Brush.verticalGradient(press)
}

private val FocusGreen = Color(0xFF178A62)

object Palettes {
    /** The app's one look. */
    val Default = GalsaPalette(
        ink = Color(0xFF000000), text = Color(0xFFFFFFFF), muted = Color(0xFF99999E), accent = Color(0xFFD5DADF), glass = Color(0xFF29292C),
        // The focus is always green, medium, with white text on it; a press keeps it (a light press colour made that text
        // vanish for a moment).
        focus = listOf(FocusGreen, FocusGreen), listFocus = listOf(FocusGreen, FocusGreen), press = listOf(FocusGreen, FocusGreen),
        lit = FocusGreen, onLit = Color.White,
        tileFocused = listOf(Color(0xFF465064), Color(0xFF2B3240)),
        tile = listOf(Color(0xFF252A33), Color(0xFF171B22)),
        welcomeTop = Color(0xFF16161A)
    )

}

/** The page backdrop (owner, 7 Dec): a grey lit from the middle, darker towards the edges; or the one tried in Settings › Backgrounds. */
fun Modifier.pageBackdrop(): Modifier = drawBehind { Backdrops.draw(this, Backdrops.chosen) }

/**
 * The backdrops to choose from in Settings › Backgrounds (owner, 8 Dec: the section stays, with the ones picked).
 * Colours, soft blurs and layered waves only; no photos (owner: pictures did not suit the app), no movement. 0 is the grey above.
 */
object Backdrops {
    /** Their names in Settings, in this order. */
    val names = listOf("Grey", "Amber", "Waves", "Spotlight", "Slate", "Dusk", "Clouds", "Steel", "Moonlight", "Sea sunset", "Stadium", "Flowers")
    val count = names.size
    /** What a first install opens on (owner, 30 Dec). */
    const val CLOUDS = 6
    var chosen by mutableIntStateOf(0)

    // Four layers of slow waves rising toward the bottom, drawn the same at any size (owner's pick, 8 Dec).
    private fun DrawScope.waves(ground: Brush, layers: List<Color>) {
        drawRect(ground)
        val scale = size.width / 1280f
        layers.forEachIndexed { k, colour ->
            val base = size.height * (.45f + k * .14f)
            drawPath(Path().apply {
                moveTo(0f, size.height)
                var x = 0f
                while (x <= size.width + 8f) {
                    val p = x / scale
                    lineTo(x, base + (28f * sin(p / 170f + k * 1.3f) + 14f * sin(p / 63f + k)) * scale)
                    x += 8f
                }
                lineTo(size.width, size.height)
                close()
            }, colour)
        }
    }

    private fun DrawScope.lit(centre: Color, middle: Color, edge: Color) = drawRect(Brush.radialGradient(
        0f to centre, .55f to middle, 1f to edge,
        center = Offset(size.width * .5f, size.height * .45f), radius = size.width * .62f
    ))
    // A soft round cloud of colour, for the blurs.
    private fun DrawScope.cloud(colour: Color, x: Float, y: Float, r: Float) = drawRect(Brush.radialGradient(
        listOf(colour, colour.copy(alpha = 0f)), center = Offset(size.width * x, size.height * y), radius = size.width * r
    ))

    /** One soft patch of colour in a [scene]: its middle and its reach, as parts of the width and height. */
    private class Blot(val colour: Color, val strength: Float, val x: Float, val y: Float, val wide: Float, val high: Float)

    private val scenes = HashMap<Int, ImageBitmap>()

    // A scene out of focus: soft patches over a ground. Painted once, small, then only stretched over the page: that many see-through
    // layers on every frame would be heavy for a TV, and there is no sharp edge to lose.
    private fun DrawScope.scene(which: Int, ground: List<Pair<Float, Color>>, blots: List<Blot>) {
        val picture = scenes.getOrPut(which) {
            ImageBitmap(320, 180).also { image ->
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(320f, 180f)) {
                    drawRect(Brush.verticalGradient(*ground.toTypedArray()))
                    for (b in blots) {
                        val middle = Offset(size.width * b.x, size.height * b.y)
                        val radius = size.width * b.wide * 1.5f
                        fun at(part: Float) = b.colour.copy(alpha = b.strength * part)
                        scale(1f, size.height * b.high * 1.5f / radius, middle) {
                            drawCircle(Brush.radialGradient(0f to at(1f), .25f to at(.82f), .5f to at(.42f), .75f to at(.1f), 1f to at(0f),
                                center = middle, radius = radius), radius, middle)
                        }
                    }
                }
            }
        }
        drawImage(picture, dstSize = IntSize(ceil(size.width).toInt(), ceil(size.height).toInt()), filterQuality = FilterQuality.Low)
    }

    /** The opening screen's own backdrop: always the grey, darker (owner, 8 Dec), whatever is chosen for the pages. */
    fun drawOpening(scope: DrawScope) = with(scope) { drawRect(Brush.verticalGradient(listOf(ActivePalette.current.welcomeTop, ActivePalette.current.ink))) }

    fun draw(scope: DrawScope, which: Int) = with(scope) {
        when (which) {
            // Charcoal with a warm amber glow in a corner.
            1 -> { drawRect(Color(0xFF1E1C1B)); cloud(Color(0xFFC9822E).copy(alpha = .35f), .85f, .85f, .6f) }
            // Navy waves.
            2 -> waves(SolidColor(Color(0xFF121826)), listOf(Color(0xFF1A2336), Color(0xFF1F2B42), Color(0xFF24334E), Color(0xFF2A3B5A)))
            // Near black under a soft spotlight from above.
            3 -> { drawRect(Color(0xFF0E0E10)); cloud(Color.White.copy(alpha = .16f), .5f, 0f, .7f) }
            // Slate: blue-grey lit from the middle (owner, 19 Dec, in Coffee's place).
            4 -> lit(Color(0xFF3B4350), Color(0xFF2C333D), Color(0xFF181C22))
            // Dusk: blue and green clouds on the dark.
            5 -> { drawRect(Color(0xFF0D1420)); cloud(Color(0xFF2E7FA8).copy(alpha = .40f), .25f, .35f, .5f); cloud(Color(0xFF2FA37A).copy(alpha = .30f), .7f, .6f, .5f) }
            // Blue and silver clouds on grey.
            6 -> { drawRect(Color(0xFF353B47)); cloud(Color(0xFF3F6FB0).copy(alpha = .55f), .25f, .3f, .55f); cloud(Color(0xFF9097A3).copy(alpha = .40f), .78f, .72f, .5f) }
            // Calm steel blue, darker at the edges.
            7 -> lit(Color(0xFF45566E), Color(0xFF3A495E), Color(0xFF232C38))
            // Four scenes out of focus (owner, 30 and 31 Dec): painted here, no photo.
            // Moonlight: a hazy moon over mountains at dusk (owner, 31 Dec, in place of the blue-to-lavender fade).
            8 -> scene(8, listOf(0f to Color(0xFF24344F), .12f to Color(0xFF33455F), .24f to Color(0xFF465A74), .34f to Color(0xFF5E6C80), .42f to Color(0xFF8B8389), .5f to Color(0xFF928689), .58f to Color(0xFF7D7A84), .66f to Color(0xFF5C6474), .75f to Color(0xFF425063), .85f to Color(0xFF2C3A4C), 1f to Color(0xFF151F2B)), listOf(
                Blot(Color(0xFF8E8A88), .7f, .79f, .22f, .2f, .24f),
                Blot(Color(0xFFF6E0C0), .95f, .781f, .305f, .05f, .085f),
                Blot(Color(0xFF4F6C88), .6f, .12f, .33f, .2f, .08f),
                Blot(Color(0xFFA0908F), .45f, .33f, .42f, .18f, .08f),
                Blot(Color(0xFF56657A), .55f, .2f, .6f, .14f, .1f),
                Blot(Color(0xFF56657A), .5f, .76f, .6f, .1f, .09f),
                Blot(Color(0xFF7F7C86), .45f, .02f, .56f, .12f, .08f),
                Blot(Color(0xFF24344A), .5f, .6f, .8f, .1f, .08f),
                Blot(Color(0xFF5A6473), .45f, .29f, .76f, .07f, .07f),
                Blot(Color(0xFF5A6473), .4f, .76f, .77f, .06f, .06f),
                Blot(Color(0xFF0E1822), .5f, .22f, .98f, .18f, .09f),
                Blot(Color(0xFF0E1822), .5f, .6f, .98f, .14f, .09f)
            ))
            // Sea sunset: an orange light on the horizon, the dark sea under it.
            9 -> scene(9, listOf(0f to Color(0xFF686C77), .16f to Color(0xFF827F85), .3f to Color(0xFFA18A76), .42f to Color(0xFFA97F55), .485f to Color(0xFF93683A), .56f to Color(0xFF574A41), .75f to Color(0xFF443F3B), 1f to Color(0xFF4A4340)), listOf(
                Blot(Color(0xFFE08E1C), .75f, .56f, .43f, .3f, .1f),
                Blot(Color(0xFFF5B860), .3f, .56f, .4f, .12f, .07f),
                Blot(Color(0xFFB9866A), .45f, .42f, .06f, .3f, .1f),
                Blot(Color(0xFF4E5C70), .55f, .02f, .04f, .26f, .22f),
                Blot(Color(0xFFA8643C), .6f, .58f, .9f, .17f, .16f),
                Blot(Color(0xFF242C32), .65f, .02f, .72f, .26f, .16f),
                Blot(Color(0xFF32302F), .6f, .97f, .95f, .24f, .18f),
                Blot(Color(0xFF8A6E62), .35f, .32f, 1f, .22f, .1f)
            ))
            // Stadium: sky, dark stands, green grass.
            10 -> scene(10, listOf(0f to Color(0xFF3C6789), .2f to Color(0xFF557C93), .38f to Color(0xFF607583), .47f to Color(0xFF343F49), .58f to Color(0xFF33393F), .645f to Color(0xFF4B4F3A), .72f to Color(0xFF5C6F22), .82f to Color(0xFF4C6A17), 1f to Color(0xFF234417)), listOf(
                Blot(Color(0xFF8FB3C2), .5f, .04f, .1f, .26f, .24f),
                Blot(Color(0xFF1D4E7E), .55f, .98f, .02f, .32f, .2f),
                Blot(Color(0xFF9AA0A2), .5f, .72f, .27f, .17f, .09f),
                Blot(Color(0xFF9AA3A8), .4f, .27f, .28f, .17f, .09f),
                Blot(Color(0xFF141B22), .8f, .02f, .44f, .16f, .11f),
                Blot(Color(0xFF141B22), .7f, .99f, .42f, .14f, .1f),
                Blot(Color(0xFF86A01F), .45f, .5f, .735f, .42f, .06f),
                Blot(Color(0xFF6A4A4C), .4f, .96f, .57f, .16f, .05f)
            ))
            // Flowers: a field in the evening, rose and violet.
            11 -> scene(11, listOf(0f to Color(0xFF74696A), .2f to Color(0xFF8A7270), .34f to Color(0xFF836A63), .48f to Color(0xFF6A4B4A), .64f to Color(0xFF654649), .8f to Color(0xFF4D3E3B), 1f to Color(0xFF2A2928)), listOf(
                Blot(Color(0xFFB0A184), .55f, .8f, .2f, .24f, .18f),
                Blot(Color(0xFF5E6B74), .55f, .3f, .01f, .28f, .1f),
                Blot(Color(0xFF1E2226), .8f, .1f, .37f, .2f, .13f),
                Blot(Color(0xFF7A4A48), .55f, .93f, .06f, .09f, .09f),
                Blot(Color(0xFF8A5A3E), .5f, .72f, .08f, .07f, .1f),
                Blot(Color(0xFFA81545), .7f, .39f, .2f, .095f, .11f),
                Blot(Color(0xFFB2203F), .62f, .545f, .395f, .1f, .09f),
                Blot(Color(0xFF651478), .75f, .515f, .61f, .105f, .085f),
                Blot(Color(0xFF9C2A40), .5f, .33f, .63f, .09f, .1f),
                Blot(Color(0xFF7A2C86), .6f, .11f, .75f, .1f, .09f),
                Blot(Color(0xFF8C5E66), .45f, .86f, .56f, .26f, .12f),
                Blot(Color(0xFF7A6470), .45f, .5f, .84f, .16f, .09f),
                Blot(Color(0xFF1C2B26), .6f, .3f, .98f, .3f, .14f),
                Blot(Color(0xFF2C3320), .55f, .98f, .95f, .2f, .18f)
            ))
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

/** The sleep timer's watch, the colours of the picture the owner chose (22 Dec): strap, rim (then in focus, a little lighter), bezel, face. */
val WatchStrap = listOf(Color(0xFF3D4350), Color(0xFF2B303A), Color(0xFF1B1E25))
val WatchRim = listOf(Color(0xFF737A88), Color(0xFF2C303A))
val WatchRimFocused = listOf(Color(0xFF9AA2B2), Color(0xFF4A505D))
val WatchBezel = Color(0xFF1B1E25)
val WatchFace = Color(0xFF08090B)

/** Ready gradients for a tile the viewer sets to "Gradient" (owner, 15 Dec): mid to deep, so the white words stay clear. */
val TileGradients = listOf(
    listOf(Color(0xFF2A7FA8), Color(0xFF123B63)), listOf(Color(0xFF5B5BD6), Color(0xFF2D2A7A)),
    listOf(Color(0xFF9B3D7A), Color(0xFF4A1A45)), listOf(Color(0xFFB8454F), Color(0xFF5A1E2B)),
    listOf(Color(0xFFB9772B), Color(0xFF5E3512)), listOf(Color(0xFF2E8B6A), Color(0xFF124A3A)),
    listOf(Color(0xFF2F9AA0), Color(0xFF0F4C5C)), listOf(Color(0xFF5F6B85), Color(0xFF2A3145))
)

/** The colours of a chosen tile style ("g0".."g7"); null for automatic, light, dark or anything unknown. */
fun tileGradient(style: String?): List<Color>? =
    style?.takeIf { it.startsWith("g") }?.drop(1)?.toIntOrNull()?.let { TileGradients.getOrNull(it) }

/** The colours in use; read by every screen. */
object ActivePalette {
    val current: GalsaPalette = Palettes.Default
}
