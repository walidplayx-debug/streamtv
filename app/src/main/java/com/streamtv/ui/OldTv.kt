package com.streamtv.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import kotlin.random.Random

/** The static of an old TV between two channels (owner, 24 Dec): on or off, and its one small picture of noise. */
internal object OldTv {
    var on by mutableStateOf(false)
    /** The part of [noise] shown, stretched over the screen; the rest is room to move it about. */
    val view = IntSize(512, 288)
    val room = IntSize(64, 36)
    /** Made once, off the main thread, by the player when the static is on. */
    val noise: ImageBitmap by lazy {
        val width = view.width + room.width
        val height = view.height + room.height
        val random = java.util.Random()
        val pixels = IntArray(width * height) {
            val grey = (70 + 33 * random.nextGaussian()).toInt().coerceIn(0, 150)
            (0xFF shl 24) or (grey shl 16) or (grey shl 8) or grey
        }
        Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}

/** One picture jumping about, not noise worked out anew each time: light on the TV. Darker and calmer once [slow], then still. */
@Composable
internal fun OldTvStatic(slow: Boolean) {
    var at by remember { mutableStateOf(IntOffset.Zero) }
    LaunchedEffect(slow) {
        repeat(if (slow) 40 else 60) {
            delay(if (slow) 200L else 60L)
            at = IntOffset(Random.nextInt(OldTv.room.width + 1), Random.nextInt(OldTv.room.height + 1))
        }
    }
    val dim by animateFloatAsState(if (slow) .57f else 0f, tween(500), label = "static")
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val edges = Brush.radialGradient(0f to Color.Transparent, 1f to Color.Black.copy(alpha = .55f), radius = size.width * .6f)
        val screen = IntSize(size.width.toInt(), size.height.toInt())
        onDrawBehind {
            drawImage(OldTv.noise, srcOffset = at, srcSize = OldTv.view, dstSize = screen)
            drawRect(edges)
            drawRect(Color.Black.copy(alpha = dim))
        }
    })
}
