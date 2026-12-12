package com.streamtv.ui

import androidx.core.content.edit
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Small one-line tips for actions nobody can see (holding OK, the arrows while watching). Each tip
 * shows the first three times it applies, once per app start, then never again; it stays until
 * OK is pressed.
 */
/** Where a tip sits: at the foot of the screen, above the player's channel bar, or under the channel grid (clear of the side list). */
enum class HintPlace { Bottom, AboveBar, UnderGrid }

object Hints {
    private const val Times = 3
    var current by mutableStateOf<String?>(null)
        private set
    var place by mutableStateOf(HintPlace.Bottom)
        private set
    private val shownThisRun = HashSet<String>()
    /** True while the start cover is up: nothing to point at yet. */
    var paused = false

    /** Shows the tip if it is still due; true when it was shown. */
    fun offer(context: Context, key: String, text: String, at: HintPlace = HintPlace.Bottom): Boolean {
        if (paused || current != null || key in shownThisRun) return false
        val prefs = context.getSharedPreferences("hints", Context.MODE_PRIVATE)
        val seen = prefs.getInt(key, 0)
        if (seen >= Times) return false
        shownThisRun += key
        prefs.edit { putInt(key, seen + 1) }
        place = at
        current = text
        return true
    }

    fun clear() { current = null }
}

/**
 * Where the tips appear: a glass pill at the foot of the screen that stays until OK is pressed.
 * While it is up the remote does nothing else, so the tip is read before going on.
 */
@Composable
fun HintOverlay() {
    val text = Hints.current ?: return
    androidx.compose.ui.window.Dialog(
        onDismissRequest = { Hints.clear() },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Nothing dimmed: only the pill appears over the screen.
        val window = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        androidx.compose.runtime.SideEffect { window?.setDimAmount(0f) }
        val focus = remember { androidx.compose.ui.focus.FocusRequester() }
        // The OK press that led here may still be held; only a press that starts here closes the tip.
        val armed = remember { booleanArrayOf(false) }
        // A press already on its way when the tip appeared (meant for the screen behind) does not
        // close it: keys only count once the tip has been up for a moment.
        val shownAt = remember { android.os.SystemClock.uptimeMillis() }
        fun settled() = android.os.SystemClock.uptimeMillis() - shownAt > 700L
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        // A dialog lays out left to right by default; the tip follows the app's language, so Arabic
        // reads in order and "under the grid" is on the grid's side.
        val rtl = LocalAppLanguage.current == "ar"
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(
            Modifier.fillMaxSize()
                .padding(
                    // Above the player's channel bar, or beside the side list (which is on the start side).
                    bottom = if (Hints.place == HintPlace.AboveBar) 116.dp else 34.dp,
                    // Clear of the side panel (about 341 dp wide since 12 Dec): it touched the panel's edge (owner, 12 Dec).
                    start = if (Hints.place == HintPlace.UnderGrid) 360.dp else 0.dp,
                    end = if (Hints.place == HintPlace.UnderGrid) 40.dp else 0.dp
                )
                .focusRequester(focus).focusable()
                .onPreviewKeyEvent { event ->
                    val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
                    when {
                        ok && event.type == KeyEventType.KeyDown -> { if (settled()) armed[0] = true; true }
                        ok && event.type == KeyEventType.KeyUp -> { if (armed[0]) Hints.clear(); true }
                        event.key == Key.Back && event.type == KeyEventType.KeyUp -> { if (settled()) Hints.clear(); true }
                        else -> true
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Row(
                Modifier.clip(CircleShape).background(ActivePalette.current.panel)
                    .border(1.dp, Color.White.copy(alpha = .16f), CircleShape)
                    .padding(start = 22.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(t(text), Modifier.weight(1f, fill = false), color = Color.White.copy(alpha = .92f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(14.dp))
                Text(
                    "OK", Modifier.clip(CircleShape).background(ActivePalette.current.focusBrush)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    color = ActivePalette.current.onLit, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
            }
        }
        }
    }
}

/**
 * "Go to number": the list on screen (so a number means its place there, as in the player's info
 * bar), and a number begun with the remote's digit keys on the channel grid.
 */
object NumberJump {
    var list: List<com.streamtv.data.Channel> = emptyList()
    var title: String = ""
    var started by mutableStateOf<String?>(null)
}
