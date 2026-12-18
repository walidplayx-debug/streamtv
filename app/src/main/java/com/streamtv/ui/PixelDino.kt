package com.streamtv.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The player's error card pictures (owner, 18 Dec): a green pixel dinosaur in the old games' style.
 * Biting the internet cable when the TV is offline; puzzled in front of a snowy TV when a channel does not answer.
 * A still picture, no movement. The drawing's own colours, not the theme's: it is an illustration.
 */
@Composable
internal fun PixelDino(offline: Boolean, modifier: Modifier = Modifier) {
    val rows = if (offline) DinoCable else DinoStatic
    val pixel = 2.5.dp
    Canvas(modifier.size(pixel * rows[0].length, pixel * rows.size)) {
        val side = size.width / rows[0].length
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, mark ->
                DinoColours[mark]?.let { drawRect(it, Offset(x * side, y * side), Size(side + .5f, side + .5f)) }
            }
        }
    }
}

private val DinoColours = mapOf(
    'a' to Color(0xFF16161C),
    'b' to Color(0xFF5CB260),
    'c' to Color(0xFFF08C32),
    'd' to Color(0xFFFFFFFF),
    'e' to Color(0xFF14141A),
    'f' to Color(0xFFFFD640),
    'g' to Color(0xFF6E747E),
    'h' to Color(0xFF464A52),
    'i' to Color(0xFFBAE296),
    'j' to Color(0xFFC8C8D2),
    'k' to Color(0xFF969AA4),
    'l' to Color(0xFF5A5E68),
    'm' to Color(0xFF1E1E22),
    'n' to Color(0xFF6E6E6E),
    'o' to Color(0xFFAAAAAA),
    'p' to Color(0xFFE6E6E6),
    'q' to Color(0xFF3C3C3C)
)

private val DinoCable = listOf(
    "...........................aaaaaaa..............",
    "......................a..aabbbbbbbaa............",
    "...................aaacaabbbbbbbbbbbaa..........",
    "..................accccbbbbbbbbbbbbbbba.........",
    "...................accbbbbbbbbbbbbbbbbba........",
    "...................accbbbbbbbbbbbbbdddba........",
    "..................a.acbbbbbbbbbbbbbddebbaaaa....",
    "...............aaacabbbbbbbbbbbbbbbdddbbbbbba.f.",
    "..............accccabbbbbbbbbbbbbbbbbbbbbbbbfa.f",
    "...............accaabbbbbbbbbbbbbbbbbbbbbbbbbba.",
    "...............accaabbbbbbbbbbbbbbbbbbbbbbbbbba.",
    "................acaabbbbbbbbbbbbbbbbbbbbdbbdbbag",
    "..............a..a.abbbbbbbbbbbbbbbbaaaahagggggg",
    "...........aaacaaaabbbbbbbbbbbbbbbbbbbbhhhgbbba.",
    "..........accccabbbbbbbbbbbbbbbbbbbbbhhhhbbbbbaf",
    "...........accabbbbbbbbbbbbbbbbbbbbbhhhbbbbbbf..",
    "...........accbbbbbbbbbbbbbbbbbbbbbhhhbbbbbba...",
    "...........aacbbbbbbbbbbbbbbbbbbbbhhhaaaaaaa....",
    "........aaacbbbbbbbbbbbbbbbbbbbbbbhh............",
    ".......accccbbbbbbbbbbiiiibbbbbbbhhh............",
    "........accbbbbbbbbbiiiiiiiibbaaahh.............",
    "........accbbbbbbbbiiiiiiiiibabbbaba............",
    ".........acbbbbbbbiiiiiiiiiiabbbbbaa............",
    "......aaacbbbbbbbbiiiiiiiiiiabbbbbaa............",
    ".....accccbbbbbbbiiiiiiiiiiiabbbbba.............",
    "......accabbbbbbbiiiiiiiiiiihabbbaa.............",
    "......accabbbbbbbiiiiiiiiiihhhaaaba.............",
    ".......acbbbbbbbbiiiiiiiiiihhiibbba.............",
    ".....aabbbbbbbbbbiiiiiiiiihhhiibba..............",
    "....abbbbbbbbbbbbbiiiiiiihhhiibbba..............",
    "..aabbbbbbbbbbbbbbbbbiiihhhibbbbbaa.............",
    ".abbbbbbbbbbbbbbbbbbbbbihhbbbbbbbbba............",
    ".abbbbbbbbbbbbbbbbbbbbbhhhbbbbbbbbbba...........",
    "jbjjaaaaaaaaabbbbbbbbbhhhbbbbbbbbbbba...........",
    "jjjj........abbbbbbbbhhhbbbbbbbbbbbba...........",
    "jjjjh........abbbbbbbhhbbabbbbbbbbba............",
    "jjjjhhhhhhhhh.aabbbbhhhaa.aabbbbbaa.............",
    "............hhhhhhhhhh......aaaaa..............."
)

private val DinoStatic = listOf(
    "..............................................fff...........................",
    "...........................aaaaaaa...........f...f..........................",
    "......................a..aabbbbbbbaa............f...........................",
    "...................aaacaabbbbbbbbbbbaa.........f............................",
    "..................accccbbbbbbbbbbbbbbba.....................................",
    "...................accbbbbbbbbbbbbbbbbba.......f............................",
    "...................accbbbbbbbbbbbbbdddba....................................",
    "..................a.acbbbbbbbbbbbbbddebbaaaa................................",
    "...............aaacabbbbbbbbbbbbbbbdddbbbbbba...............................",
    "..............accccabbbbbbbbbbbbbbbbbbbbbbbbba...........k............k.....",
    "...............accaabbbbbbbbbbbbbbbbbbbbbbbbbba...........k..........k......",
    "...............accaabbbbbbbbbbbbbbbbbbbbbbbbbba...........k..........k......",
    "................acaabbbbbbbbbbbbbbbbbbbbdbbdbba............k........k.......",
    "..............a..a.abbbbbbbbbbbbbbbbaaaaaaaaaaa............k........k.......",
    "...........aaacaaaabbbbbbbbbbbbbbbbbbbbbbbbbbba.............k......k........",
    "..........accccabbbbbbbbbbbbbbbbbbbbbbbbbbbbbba.......aaaaaaaaaaaaaaaaaaaa..",
    "...........accabbbbbbbbbbbbbbbbbbbbbbbbbbbbbba........alllllllllllllllllla..",
    "...........accbbbbbbbbbbbbbbbbbbbbbbbbbbbbbba.........almmmmmmmmmmmmmmmmla..",
    "...........aacbbbbbbbbbbbbbbbbbbbbbbaaaaaaaa..........almnnopqqponnpppnmla..",
    "........aaacbbbbbbbbbbbbbbbbbbbbbbaa..................almnnpqqnqoqoppppmla..",
    ".......accccbbbbbbbbbbiiiibbbbbbba....................almpnoqqnpnopoppomla..",
    "........accbbbbbbbbbiiiiiiiibbbbbba...................almpnoqonoqnooqqpmla..",
    "........accbbbbbbbbiiiiiiiiibbbbbbba..................almpqoqpnqoppqqqpmla..",
    ".........acbbbbbbbiiiiiiiiiibbbbbbba..................almoonqoqqqqnpoonmla..",
    "......aaacbbbbbbbbiiiiiiiiiibbbbbbba..................almqooonppppqopnomla..",
    ".....accccbbbbbbbiiiiiiiiiiiibbbbba...................almpoooqpoqpnqopomla..",
    "......accabbbbbbbiiiiiiiiiiiiibbbba...................almoopqqqoopoononmla..",
    "......accabbbbbbbiiiiiiiiiiiiiibbba...................almoooopqqnonononmla..",
    ".......acbbbbbbbbiiiiiiiiiiiiiibbba...................almpqqoonpnqonponmla..",
    ".....aabbbbbbbbbbiiiiiiiiiiiiiibba....................almqqnonooqonpoopmla..",
    "....abbbbbbbbbbbbbiiiiiiiiiiiibbba....................almmmmmmmmmmmmmmmmla..",
    "..aabbbbbbbbbbbbbbbbbiiiiiiibbbbbaa...................alllllllllllllllllla..",
    ".abbbbbbbbbbbbbbbbbbbbbiiibbbbbbbbba..................aaaaaaaaaaaaaaaaaaaa..",
    ".abbbbbbbbbbbbbbbbbbbbbbibbbbbbbbbbba.....................k..........k......",
    "abaaaaaaaaaaabbbbbbbbbbbibbbbbbbbbbba....................k............k.....",
    ".a..........abbbbbbbbbbbbbbbbbbbbbbba....................k............k.....",
    ".............abbbbbbbbbbbabbbbbbbbba....................k..............k....",
    "..............aabbbbbaaaa.aabbbbbaa.....................k..............k....",
    "................aaaaa.......aaaaa..........................................."
)
