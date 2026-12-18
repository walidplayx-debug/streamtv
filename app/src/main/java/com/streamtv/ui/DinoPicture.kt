package com.streamtv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.streamtv.R
import kotlinx.coroutines.delay

/**
 * The player's error card picture (owner, 18 Dec, Gemini's drawings): the dinosaur biting the cable when the TV is
 * offline, puzzled at a snowy TV when the channel does not answer. An old game's movement, in steps, three times
 * when the card opens, then still: the dinosaur hops and the sparks blink, or the "?" blinks and the snow changes.
 */
@Composable
internal fun DinoPicture(offline: Boolean, modifier: Modifier = Modifier) {
    var step by remember(offline) { mutableIntStateOf(0) }
    LaunchedEffect(offline) {
        for (i in 1..DinoSteps) { delay(400); step = i }
    }
    val blink = step < DinoSteps && step % 2 == 1
    val picture = when {
        offline && blink -> R.drawable.dino_cable_blink
        offline -> R.drawable.dino_cable
        blink -> R.drawable.dino_static_blink
        else -> R.drawable.dino_static
    }
    // The cable dinosaur hops up on the steps its sparks are lit.
    val hop = offline && step < DinoSteps && step % 2 == 0
    Image(painterResource(picture), contentDescription = null, modifier = modifier.offset(y = if (hop) (-3).dp else 0.dp))
}

/** Three rounds of two steps, then still. */
private const val DinoSteps = 6
