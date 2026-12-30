package com.streamtv
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.streamtv.ui.LocalAppLanguage
import com.streamtv.ui.MainScreen
import com.streamtv.ui.MainViewModel
import com.streamtv.ui.StreamTheme
class MainActivity : ComponentActivity() {
    private val model: MainViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No screen-on flag for the whole app: the players keep the screen on while something plays,
        // and the TV may dim or sleep as usual while the menus sit idle.
        // TV keyboards float over the window; text entry has its own top-aligned screen instead.
        window.setSoftInputMode(SOFT_INPUT_ADJUST_NOTHING)
        // Back with nothing left to close steps out to the TV's home instead of closing the app, so
        // coming back finds the same screen at once (as Apple's apps do), with no new start.
        onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) }
        // Settings › Backgrounds: the backdrop kept (one from an older, longer list falls back to the grey). A first install opens on
        // Clouds; an app updated without ever choosing one stays on the grey (owner, 30 Dec).
        val backdrop = getSharedPreferences("backdrop", MODE_PRIVATE)
        if (!backdrop.contains("chosen")) {
            val app = packageManager.getPackageInfo(packageName, 0)
            backdrop.edit().putInt("chosen", if (app.firstInstallTime == app.lastUpdateTime) com.streamtv.ui.Backdrops.CLOUDS else 0).apply()
        }
        com.streamtv.ui.Backdrops.chosen = backdrop.getInt("chosen", 0).takeIf { it < com.streamtv.ui.Backdrops.count } ?: 0
        // Opened from another app's "Open with" on an M3U file: added as a new playlist (once, not again on a restore).
        if (savedInstanceState == null) openFile(intent)
        setContent {
            StreamTheme {
                // Layout direction follows the language chosen in the app, not the TV's system language.
                val state by model.state.collectAsState()
                CompositionLocalProvider(
                    LocalAppLanguage provides state.language,
                    LocalLayoutDirection provides if (state.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    androidx.compose.foundation.layout.Box {
                        MainScreen(state, model)
                        com.streamtv.ui.StartCover(state)
                        com.streamtv.ui.HintOverlay()
                    }
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFile(intent)
    }
    private fun openFile(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) intent.data?.let { model.importOpened(it) }
    }
    override fun onStart() {
        super.onStart()
        // The TV keeps the app in memory for days; an old guide is loaded again on coming back.
        model.refreshEpgIfStale()
        model.refreshPlaylistIfStale()
    }
}
