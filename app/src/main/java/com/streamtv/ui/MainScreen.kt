package com.streamtv.ui

import android.content.ActivityNotFoundException
import android.net.Uri

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.foundation.basicMarquee
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.scale
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.onPreInterceptKeyBeforeSoftKeyboard
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import com.streamtv.R
import com.streamtv.data.Channel
import com.streamtv.data.ChannelKind
import com.streamtv.data.kind
import com.streamtv.data.hasFavorite
import com.streamtv.data.inFavoriteOrder
import com.streamtv.data.withMoved
import com.streamtv.data.Episode
import com.streamtv.data.Season
import com.streamtv.data.Shows
import com.streamtv.data.isShow
import com.streamtv.data.TitleInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink get() = ActivePalette.current.ink
private val White get() = ActivePalette.current.text
private val Muted get() = ActivePalette.current.muted
// The green, kept for what is chosen or on (the choice ring, "Active"), the main button and what plays now.
private val Accent get() = ActivePalette.current.number
private val Glass get() = ActivePalette.current.glass

/** Something destructive waiting for the viewer to say yes. */
private class ConfirmRequest(val question: String, val subject: String, val confirmLabel: String, val action: () -> Unit)

/** One focus colour for every control: the medium green. */
private val FocusBrush get() = ActivePalette.current.focusBrush
/** Text on the focus colour. */
private val OnFocus get() = ActivePalette.current.onLit
private val PressBrush get() = ActivePalette.current.pressBrush

/** A short "pressed" pulse so an OK press is felt even when nothing else changes on screen. */
@Composable
internal fun rememberPress(onClick: () -> Unit): Pair<Boolean, () -> Unit> {
    var pulses by remember { mutableIntStateOf(0) }
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(pulses) {
        if (pulses > 0) {
            pressed = true
            delay(170)
            pressed = false
        }
    }
    return pressed to { pulses++; onClick() }
}

@Composable
fun MainScreen(state: TvState, model: MainViewModel) {
    // The channel to put focus back on when the player closes.
    var returnKey by remember { mutableStateOf<String?>(null) }
    // Search's watch history keeps the order it had when the page opened, so a channel watched from it
    // stays in its place; the order is taken again when Search is opened anew.
    val historyOrder = remember { mutableStateOf<List<String>?>(null) }
    SideEffect { if (state.tab != "Search") historyOrder.value = null }
    // Search keeps what was typed while a result plays (owner, 8 Dec: back from a channel the results were gone and
    // had to be typed again): the words are put back if they went missing on the way.
    val typedSearch = remember { arrayOf("") }
    val wasPlaying = remember { booleanArrayOf(false) }
    if (state.tab == "Search" && !state.playing) {
        if (state.searchText.isNotEmpty()) typedSearch[0] = state.searchText
        else if (wasPlaying[0] && typedSearch[0].isNotEmpty()) { val back = typedSearch[0]; SideEffect { model.setSearchText(back) } }
        else typedSearch[0] = ""
    }
    wasPlaying[0] = state.playing
    // Looks for a newer version now and then, for the red mark on Settings.
    // Only while the app is on screen: nothing runs after Home.
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                UpdateNotice.refresh()
                kotlinx.coroutines.delay(6 * 60 * 60 * 1000L)
            }
        }
    }
    // Sleep timer: a warning a minute before, then playback stops and the app steps back to the
    // TV's home, so the TV can sleep on its own.
    val activity = LocalContext.current as? android.app.Activity
    var sleepWarning by remember { mutableStateOf(false) }
    LaunchedEffect(state.sleepAt) {
        sleepWarning = false
        val at = state.sleepAt
        if (at == 0L) return@LaunchedEffect
        delay((at - 60_000L - System.currentTimeMillis()).coerceAtLeast(0L))
        sleepWarning = true
        delay((at - System.currentTimeMillis()).coerceAtLeast(0L))
        sleepWarning = false
        model.setSleepTimer(0)
        model.stopPlaying()
        activity?.moveTaskToBack(true)
    }
    if (sleepWarning) SleepWarning(state.sleepAt, onMore = { model.setSleepTimer(30) }, onDismiss = { sleepWarning = false })
    state.reminderDue?.let { due ->
        val channel = state.channels.firstOrNull { it.key == due.channelKey }
        // Over a film or an episode it only asks; anywhere else it moves to the channel by itself.
        val watchingTitle = state.playing && state.selected?.kind()?.let { it != ChannelKind.Live } == true
        // One chime as the card appears, so a look away does not miss the channel changing by itself.
        val chimeContext = LocalContext.current
        LaunchedEffect(due) { if (state.reminderSound) playReminderChime(chimeContext) }
        ReminderCard(due, channel?.name.orEmpty(), auto = channel != null && !watchingTitle,
            onGo = { model.dismissReminder(); channel?.let { model.select(it) } }, onDismiss = model::dismissReminder)
    }
    // The Movies and Series pages keep their place (menu choice, open title) while a title plays.
    val movieUi = remember { LibraryUi() }
    val seriesUi = remember { LibraryUi() }
    // A series chosen elsewhere (search) opens on its own page under Series.
    LaunchedEffect(state.openShow) {
        state.openShow?.let { seriesUi.search = ""; seriesUi.details = it; model.showOpened() }
    }
    // Where the next movie starts: 0, or the place it was left when "Resume" was chosen.
    var vodStart by remember { mutableLongStateOf(0L) }
    // The episodes that follow the one playing, offered one by one at its end.
    // The series' episodes in order, when an episode was opened from its page: the player's previous
    // and next episode. A film, or an episode opened another way, has none.
    var upNext by remember { mutableStateOf<List<Channel>>(emptyList()) }

    // With no PIN set, hiding a channel or removing a playlist asks a plain yes/no question on the
    // back of the card instead; with a PIN, the card asks for the PIN and nothing else.
    var question by remember { mutableStateOf<CardQuestion?>(null) }
    var renaming by remember { mutableStateOf<Channel?>(null) }
    // "Search logo" from the channel card: a screen of its own, like renaming.
    var logoFor by remember { mutableStateOf<Channel?>(null) }
    // "Tile colour" in the side panel: the style being looked at (null = automatic) for one channel's tile, until OK keeps it.
    var tilePreview by remember { mutableStateOf<Pair<String, String?>?>(null) }
    logoFor?.let { target ->
        LogoSearchScreen(
            // The search starts from the channel's plain name: "[osn] OSN Discovery ID (mav) HD" -> "OSN Discovery ID".
            name = cleanChannelName(tidyName(target.name, LocalAppLanguage.current)), hasPicked = model.hasPickedLogo(target),
            onPick = { url -> model.setChannelLogo(target, url); logoFor = null },
            // The provider's picture is on other channels of the category too: the logo can go on all of them.
            shared = remember(target.key) { model.sharedPicture(target)?.second ?: 0 },
            onPickAll = { url -> model.setCategoryLogo(target, url); logoFor = null },
            onRestore = { model.setChannelLogo(target, null); logoFor = null },
            onCancel = { logoFor = null }
        )
        return
    }
    // Renaming a playlist or changing its address, from its row in Settings › Playlist.
    var playlistEdit by remember { mutableStateOf<Pair<String, PlaylistEntry>?>(null) }
    // Settings' open page, the playing playlist's buttons and the last one pressed live here, above
    // the edit screen's return: Back from renaming comes back one step, to those buttons.
    val settingsPageOpen = remember { mutableStateOf(false) }
    val playlistDetails = remember { mutableStateOf<String?>(null) }
    val lastPlaylistEdit = remember { mutableStateOf<String?>(null) }
    playlistEdit?.let { (kind, target) ->
        val rename = kind == "rename"
        SingleFieldScreen(
            title = if (rename) "Rename playlist" else "Change link", hint = if (rename) "Playlist name" else "Playlist address  https://…",
            initial = if (rename) target.name else target.url, pin = false, error = null, saveLabel = "Save",
            onSave = { value ->
                // A name of at most 30 letters (owner, 19 Dec); the row shows what fits and "…".
                if (rename) model.renamePlaylist(target, value.trim().take(30)) else model.relinkPlaylist(target, value)
                // Its buttons stay open under the new address.
                if (!rename && playlistDetails.value == target.url && value.trim().startsWith("http")) playlistDetails.value = value.trim()
                playlistEdit = null
            },
            onCancel = { playlistEdit = null }
        )
        return
    }
    renaming?.let { target ->
        SingleFieldScreen(
            title = "Rename channel", hint = "Channel name", initial = target.name, pin = false, error = null, saveLabel = "Save",
            onSave = { name -> model.renameChannel(target, name); renaming = null },
            onCancel = { renaming = null },
            // Only for a channel renamed before (owner, 12 Dec); an empty name did the same, unseen.
            onOriginal = if (target.key in state.names) ({ model.renameChannel(target, ""); renaming = null }) else null
        )
        return
    }
    // Holding OK on a channel (a tile, or the video while it plays) opens the channel card.
    var optionsFor by remember { mutableStateOf<Channel?>(null) }
    // The options card over the video, turned to the sleep timer's watch (owner, 22 Dec: no need to leave the channel).
    var sleepCard by remember { mutableStateOf(false) }
    if (sleepCard && (optionsFor == null || !state.playing)) SideEffect { sleepCard = false }
    // "Go to number": null when not asking; what was typed first otherwise (a remote digit, or nothing).
    var numberAsk by remember { mutableStateOf<String?>(null) }
    var numberError by remember { mutableStateOf<String?>(null) }
    // A digit pressed on the channel grid opens the number pad straight away.
    NumberJump.started?.let { first -> SideEffect { numberError = null; numberAsk = first; NumberJump.started = null } }
    // Arranging Favourites ("Move"), like the phone's home screen (owner, 7 Dec): the mode stays on while one
    // favourite after another is lifted (OK), carried (arrows) and put down (OK), until Done or Back.
    var arranging by remember { mutableStateOf(false) }
    // Select several (owner, 19 Dec): the channels marked on the grid, null when not marking; the last one marked.
    var selecting by remember { mutableStateOf<Set<String>?>(null) }
    var lastMarked by remember { mutableStateOf<String?>(null) }
    if (selecting != null && (state.tab != "Live TV" || state.playing)) SideEffect { selecting = null }
    var liftKey by remember { mutableStateOf<String?>(null) }
    // The tile to come back to when arranging ends.
    var lastMoved by remember { mutableStateOf<String?>(null) }
    // Another page (a tab chosen from the panel) ends arranging.
    if (arranging && (state.tab != "Live TV" || state.playing)) SideEffect { arranging = false; liftKey = null }
    // The tile after (or else before) a channel being hidden: the focus goes there once it is gone (owner, 8 Dec).
    var hideNext by remember { mutableStateOf<String?>(null) }
    // Whenever the options close, the focus goes back to their tile, or to its neighbour when it was just hidden.
    fun backTo(key: String?): String? = if (key != null && key in state.hidden) hideNext else key
    /** The tile the focus goes on to when the channels in [gone] leave the grid shown now, [at] being the one it was on. */
    fun neighbour(at: String?, gone: Set<String>): String? = nextAfter(NumberJump.list.map { it.key }, at, gone)
    // The live channel watched before this one, offered first in the options over the video; a locked or hidden one is not.
    val previousChannel = if (!state.playing || optionsFor == null) null else remember(state.watched, state.selected?.key, state.channels, state.locked) {
        previousOf(state.watched, state.selected?.key.orEmpty())?.takeIf { it !in state.locked }?.let { key -> state.channels.firstOrNull { it.key == key } }
    }
    val handleOption: (Channel, String) -> Unit = { target, option ->
        // Locking and hiding keep the card open: it turns over to ask for the PIN. A favourite keeps
        // it open too, so the star can be seen filling in. Everything else closes it.
        if (option != "lock" && option != "hide" && option != "favorite" && option != "goto" && option != "sleep") optionsFor = null
        when (option) {
            "logo" -> logoFor = target
            "goto" -> { numberError = null; numberAsk = "" }
            "favorite" -> {
                // Taken out in Favourites itself, its tile goes: the options close and the focus is on the next one, ready
                // for another (owner, 22 Dec: it stayed on the missing tile and nothing moved any more).
                if (!state.playing && state.tab == "Live TV" && NumberJump.title == "Favorites" && state.favorites.hasFavorite(target)) {
                    returnKey = neighbour(target.key, setOf(target.key))
                    optionsFor = null
                }
                model.toggleFavorite(target)
            }
            "hide" -> {
                hideNext = neighbour(target.key, setOf(target.key))
                if (state.pinSet) model.requestHide(target)
                else {
                    question = CardQuestion(target.name, "Hide this channel?", "Hide channel") {
                        model.hideChannel(target); question = null; optionsFor = null
                        if (!state.playing) returnKey = hideNext
                    }
                }
            }
            "lock" -> model.toggleLock(target)
            "sleep" -> sleepCard = true
            "previous" -> previousChannel?.let(model::selectPrevious)
            "rename" -> renaming = target
            // The channel is in hand at once: the arrows carry it, OK puts it down (owner, 24 Dec: it wiggled but stayed put).
            "move" -> { arranging = true; liftKey = target.key; lastMoved = target.key }
            "select" -> { selecting = setOf(target.key); lastMarked = target.key }
        }
        // These open a screen of their own; come back to the same tile afterwards.
        // The options were in the side panel: the focus goes back to the tile (Move puts it there itself).
        // Lock and Hide come back once their PIN is done (the card closes then).
        if (option != "favorite" && option != "lock" && option != "hide" && !state.playing) returnKey = target.key
    }
    // One card for the channel options and every PIN question: the options on its front, the PIN
    // pad on its back. A PIN asked for on its own (a locked channel, removing a playlist, changing
    // the PIN) opens the card already turned to its back, over the screen instead of a black page.
    val prompt = state.pin
    // Set when the PIN was accepted from the options: the whole card closes instead of turning back.
    var closeCard by remember { mutableStateOf(false) }
    if (closeCard && prompt == null) SideEffect { closeCard = false; if (!state.playing) returnKey = backTo(optionsFor?.key); optionsFor = null }
    val cardChannel = if (closeCard && prompt == null) null else optionsFor
    // Read here, not only in the effect below: read there alone, a new preview drew nothing until something else changed (owner, 29 Dec).
    val preview = tilePreview
    SideEffect {
        OptionsMark.key = cardChannel?.key
        // While the panel's Tile colour page is open the tile shows the style under the focus (owner, 15 Dec).
        TileStyles.map = preview?.takeIf { it.first == cardChannel?.key || selecting?.contains(it.first) == true }
            ?.let { (key, style) -> if (style == null) state.tileStyles - key else state.tileStyles + (key to style) } ?: state.tileStyles
    }
    val onLiveList = !state.playing && state.tab == "Live TV"
    // On Live TV and Search (not over the video) the options take the side panel's place, in the same glass (owner, 7 Dec).
    val inPanel = !state.playing && (state.tab == "Live TV" || state.tab == "Search")
    val cardOptions = cardChannel?.let { target ->
        CardOptions(
            channel = target, starred = state.favorites.hasFavorite(target), locked = target.key in state.locked,
            // Only the viewer's own list can be put in order.
            movable = onLiveList && NumberJump.title == "Favorites" && state.favorites.hasFavorite(target),
            // The colour of the tile is chosen in the side panel only (Live TV, Search), not over the video.
            tileColour = inPanel, tileNow = state.tileStyles[target.key],
            onTile = { style, keep -> if (keep) { model.setTileStyle(target, style); tilePreview = null } else tilePreview = target.key to style },
            selectable = onLiveList,
            sleep = if (state.playing) sleepLabel(state.sleepAt) else null,
            previous = previousChannel?.let { channelDisplayName(it.name) }
        ) { option -> handleOption(target, option) }
    }
    // The marked channels and what can be done with all of them at once (owner, 19 Dec).
    val selectAsk = selecting?.let { keys ->
        val end: () -> Unit = { selecting = null; returnKey = lastMarked }
        val firstMarked = state.channels.firstOrNull { it.key in keys }
        // In Favourites the star is taken out, not put in (owner, 22 Dec: old channels one by one took for ever).
        val inFavorites = NumberJump.title == "Favorites"
        SelectAsk(keys, remove = inFavorites,
            tile = firstMarked?.let { ch ->
                CardOptions(ch, false, false, tileColour = true, tileNow = state.tileStyles[ch.key], onTile = { style, keep ->
                    if (keep) { state.channels.filter { it.key in keys }.forEach { model.setTileStyle(it, style) }; tilePreview = null }
                    else tilePreview = ch.key to style
                }) {}
            },
            onToggle = { key -> lastMarked = key; selecting = if (key in keys) keys - key else keys + key },
            onPick = { pick ->
                // The marked tiles go away: the focus on to the nearest one left.
                val next = if (pick == "hide" || pick == "favorite" && inFavorites) neighbour(lastMarked, keys) else lastMarked
                end()
                returnKey = next
                when {
                    pick == "favorite" -> if (inFavorites) model.removeFavorites(keys) else model.addFavorites(keys)
                    // Locking and hiding ask the PIN once for all of them.
                    pick == "lock" -> model.protect { model.lockMany(keys) }
                    pick == "hide" -> model.protect { model.hideMany(keys) }
                }
            },
            onDone = end)
    }
    // Back, or the options left alone: the list again, and the focus back on the tile.
    val closeOptions: () -> Unit = { returnKey = backTo(optionsFor?.key); optionsFor = null }
    // A PIN asked for from the options in the side panel is typed in the panel too (owner, 7 Dec), and so is the one
    // that opens a locked channel from its tile (owner, 21 Dec: it was a card over the tiles).
    val panelPin = if (inPanel && prompt != null && (cardChannel != null || prompt.purpose == "open")) PanelPinAsk(pinFace(prompt, state.pinError),
        onSubmit = { code -> if (model.submitPin(code) && cardChannel != null) closeCard = true }, onCancel = model::cancelPin) else null
    // In Settings too the PIN is typed in the side panel, in place of the sections (owner, 19 Dec).
    // A new PIN kept: a tick in the panel for a moment (owner, 19 Dec: one did not know it was done).
    var pinDone by remember { mutableStateOf(false) }
    LaunchedEffect(pinDone) { if (pinDone) { delay(1500); pinDone = false } }
    val settingsPin = if (!state.playing && state.tab == "Settings" && cardChannel == null && prompt != null) PanelPinAsk(pinFace(prompt, state.pinError),
        onSubmit = { code -> val last = prompt.changing && prompt.purpose == "repeat"; if (model.submitPin(code) && last) pinDone = true }, onCancel = model::cancelPin) else null
    // A PIN asked for from a tile (a locked channel): once it closes and nothing plays, the focus goes back to
    // that tile (owner, 21 Dec: it vanished and went up).
    val pinTile = remember { arrayOfNulls<String>(1) }
    if (prompt != null && cardChannel == null && settingsPin == null) pinTile[0] = prompt.channel?.key
    else if (prompt == null && pinTile[0] != null) { val key = pinTile[0]; pinTile[0] = null; SideEffect { if (!state.playing) returnKey = backTo(key) } }
    if ((cardChannel != null && !inPanel) || (prompt != null && panelPin == null && settingsPin == null) || question != null || numberAsk != null) {
        FlipCardDialog(
            atEnd = state.playing,
            atList = false,
            pin = prompt?.let { pinFace(it, state.pinError) },
            question = question,
            onPinSubmit = { code -> if (model.submitPin(code) && cardChannel != null) { closeCard = true } },
            onPinCancel = model::cancelPin,
            onQuestionCancel = { question = null },
            onDismiss = {
                when {
                    prompt != null -> { model.cancelPin() }
                    // Back from the watch: the options again.
                    sleepCard -> { sleepCard = false }
                    question != null -> { question = null }
                    else -> { optionsFor = null; numberAsk = null }
                }
            },
            // Left alone for a while, the card puts itself away, PIN question and all.
            onIdle = { if (prompt != null) model.cancelPin(); question = null; optionsFor = null; numberAsk = null },
            // The number is the channel's place in the list on screen; it plays at once.
            number = numberAsk?.let { first ->
                NumberAsk(first, numberError, onSubmit = { n ->
                    val list = NumberJump.list
                    if (n in 1..list.size) {
                        numberAsk = null; optionsFor = null
                        // A locked one asks its PIN in the panel first: the focus stays there.
                        if (list[n - 1].key !in state.locked) returnKey = list[n - 1].key
                        model.select(list[n - 1], list, NumberJump.title)
                    } else numberError = "No channel with this number"
                }, onCancel = { numberAsk = null })
            },
            options = if (inPanel) null else cardOptions,
            sleep = sleepCard && cardChannel != null && !inPanel,
            sleepBack = { first ->
                SleepWatch(state.sleepAt, Modifier.fillMaxSize(), onDone = { sleepCard = false; optionsFor = null }, small = true, focus = first) { model.setSleepTimer(it) }
            }
        )
    }
    val openOptions: (Channel) -> Unit = { target -> optionsFor = target }

    if (state.playing && state.selected != null && state.selected.kind() != ChannelKind.Live) {
        // Movies and episodes get a real player: progress bar, seeking, pause, favourite; no zapping.
        val title = state.selected
        // A new screen for each title, so the next episode starts clean.
        key(title.key) {
            VodPlayerScreen(
                channel = title, startAt = vodStart,
                onPosition = { position, duration -> model.savePosition(title, position, duration) },
                onExit = model::stopPlaying,
                next = upNext.indexOfFirst { it.key == title.key }.takeIf { it >= 0 }?.let { upNext.getOrNull(it + 1) },
                previous = upNext.indexOfFirst { it.key == title.key }.takeIf { it > 0 }?.let { upNext[it - 1] },
                onEpisode = { coming ->
                    vodStart = state.positions[coming.key]?.takeIf { it.first < it.second * 0.95 }?.first ?: 0L
                    model.select(coming)
                }
            )
        }
        // The start point is used once; anything opened later (from Search, say) starts from the top.
        LaunchedEffect(title.key) { vodStart = 0L }
        return
    }
    if (state.playing && state.selected != null) {
        SideEffect { returnKey = state.selected.key }
        // The player keeps one layout in every language: channel names are mostly Latin, and the
        // list sliding in from the other side in Arabic felt wrong.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        PlayerScreen(
            channel = state.selected,
            channels = state.queue.ifEmpty { state.channels },
            queueTitle = state.queueTitle,
            allChannels = state.channels,
            recent = state.recent,
            programs = state.programs,
            favorites = state.favorites,
            onBack = model::stopPlaying,
            onZap = model::zap,
            onZapEnd = model::zapEnd,
            onDeadLink = model::freshLink,
            onSelect = { item, list, title -> model.select(item, list, title) },
            onOptions = { optionsFor = state.selected },
            reminders = state.reminders,
            onRemind = { program -> model.toggleReminder(state.selected, program) }
        )
        }
        return
    }

    // Text entry is a screen of its own: a floating TV keyboard would cover an inline form.
    var entry by remember { mutableStateOf("") }
    var settingsSection by remember { mutableStateOf("Playlist") }
    // The entry page opened from Settings: leaving it without adding comes back one step, onto the option it was opened from (owner, 27 Dec).
    val lastEntry = remember { mutableStateOf<String?>(null) }
    when (entry) {
        "playlist" -> {
            TextEntryScreen(
                title = "Add M3U playlist", urlHint = "Playlist address  https://…", initialUrl = "",
                exampleUrl = null, showName = true, saveLabel = "Save & load",
                onSave = { name, url ->
                    model.addPlaylist(name, url)
                    lastEntry.value = null
                    entry = ""
                },
                onCancel = { entry = "" }
            )
            return
        }
        "xtream" -> {
            XtreamEntryScreen(
                onSave = { name, url ->
                    model.addPlaylist(name.ifBlank { "Xtream" }, url)
                    lastEntry.value = null
                    entry = ""
                },
                onCancel = { entry = "" }
            )
            return
        }
        "phone" -> {
            PhoneSendScreen(
                onFile = { file, name -> model.importPlaylist(android.net.Uri.fromFile(file), name); lastEntry.value = null; entry = "" },
                // An M3U link or an Xtream login typed on the phone: added like one typed here.
                onLink = { name, url ->
                    model.addPlaylist(name, url)
                    lastEntry.value = null
                    entry = ""
                },
                onCancel = { entry = "" }
            )
            return
        }
        "epg" -> {
            TextEntryScreen(
                title = "TV guide address (XMLTV)", urlHint = "https://…", initialUrl = state.epgUrl,
                exampleUrl = null, showName = false, saveLabel = "Save & load",
                onSave = { _, url ->
                    model.setEpgUrl(url)
                    model.loadEpg()
                    entry = ""
                },
                onCancel = { entry = "" }
            )
            return
        }
    }

    if (state.ready && state.playlistUrl.isBlank() && state.channels.isEmpty()) {
        WelcomeScreen(
            loading = state.loading, name = state.importing, error = state.error,
            onAdd = { entry = "playlist" },
            onXtream = { entry = "xtream" },
            onImport = model::importPlaylist,
            onError = model::setError
        )
        return
    }

    // TV safe area: 48dp sides and 27dp top/bottom (Android TV's own margins) keep everything inside the overscan margin.
    // Every page sits on the softer, less black backdrop.
    Column(
        Modifier.fillMaxSize()
            .pageBackdrop()
            // 33 dp at the sides (owner, 7 Dec): the panel is shown 10% larger and the four tile columns still fit.
            .padding(start = 33.dp, end = 33.dp, top = 27.dp, bottom = 27.dp)
    ) {
        // Back first returns to the tab bar; from the tab bar it leaves the app.
        val tabFocus = remember { FocusRequester() }
        var topBarFocused by remember { mutableStateOf(false) }
        BackHandler(enabled = !topBarFocused) {
            if (runCatching { tabFocus.requestFocus() }.isFailure) topBarFocused = true
        }
        // No tab bar (owner, 7 Dec): the tabs sit at the top of each page's glass panel.
        // Each page draws its own panel, so the tab before and the moment of the change are kept here:
        // the new panel then goes on from where the old one was, and keeps the focus on it.
        val tabMove = remember { TabMove(state.tab) }
        if (tabMove.now != state.tab) { tabMove.now = state.tab; tabMove.at = android.os.SystemClock.uptimeMillis() }
        TabMotion(tabMove, state.tab)
        // Leaving Settings, its page first slides back behind the panel, then the tab changes (owner, 25 Dec).
        var leavingFor by remember { mutableStateOf<String?>(null) }
        // The page opened next comes out from behind the panel the same way (owner, 25 Dec: channels appearing at once after the
        // slide read as a lag): built while nothing moves, then slid. 1 everywhere else: other tabs open at once.
        var arrivals by remember { mutableIntStateOf(0) }
        val arrival = remember(arrivals) { Animatable(if (arrivals == 0) 1f else 0f) }
        LaunchedEffect(arrival) {
            if (arrival.value < 1f) { repeat(3) { withFrameNanos { } }; arrival.animateTo(1f, tween(240, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
        }
        fun openTab(tab: String) {
            if (tab != state.tab) tabMove.refocus = true
            // Changing tabs closes an open title page, and Settings' open page and Edit (back on its list).
            movieUi.details = null
            seriesUi.details = null
            if (tab != state.tab) { settingsPageOpen.value = false; playlistDetails.value = null }
            model.selectTab(tab)
        }
        val tabs = Tabs(state.tab, tabMove, { tab -> if (state.tab == "Settings" && tab != "Settings") leavingFor = tab else openTab(tab) },
            tabFocus, { topBarFocused = it }, locked = arranging || selecting != null)
        val playTitle: (Channel, Long, List<Channel>) -> Unit = { item, start, episodes -> vodStart = start; upNext = episodes; model.select(item) }
        CompositionLocalProvider(LocalTabs provides tabs, LocalArrival provides arrival) {
        // Every page in one block as tall as five rows of tiles (owner, 7 Dec: 20 tiles, none cut),
        // centred in the screen: 12 dp for the focus growth above, 424 dp of rows, 8 dp below.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(444.dp)) {
        when (state.tab) {
            // Movies and Series use the Live TV style of list for their menus.
            "Movies" -> CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { LibraryContent(ChannelKind.Movie, state, model, movieUi, returnKey, { returnKey = null }, { returnKey = it }, playTitle) }
            "Series" -> CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { LibraryContent(ChannelKind.Series, state, model, seriesUi, returnKey, { returnKey = null }, { returnKey = it }, playTitle) }
            "Search" -> SearchContent(state, model, returnKey, { returnKey = null }, openOptions, historyOrder, if (inPanel) cardOptions else null, closeOptions, panelPin) { title ->
                // A series opens on its page under Series (as before); a film on its page under Movies.
                if (title.isShow()) model.select(title) else { movieUi.search = ""; movieUi.details = title; model.selectTab("Movies") }
            }
            "Settings" -> SettingsContent(state, model, settingsSection, { settingsSection = it }, { request ->
                if (state.pinSet) {
                    model.protect(request.subject, "Please enter the PIN to remove this playlist", request.action)
                } else {
                    question = CardQuestion(request.subject, request.question, request.confirmLabel) { request.action(); question = null }
                }
            }, { kind, target -> lastPlaylistEdit.value = kind; playlistEdit = kind to target }, { lastEntry.value = it; entry = it }, settingsPageOpen, playlistDetails, lastPlaylistEdit, lastEntry, settingsPin, pinDone,
                leavingFor != null) { leavingFor?.let { tab -> leavingFor = null; arrivals++; openTab(tab) } }
            else -> LiveContent(state, model, returnKey, { returnKey = null }, openOptions, options = if (inPanel) cardOptions else null, onCloseOptions = closeOptions,
                pin = panelPin, select = selectAsk, arranging = arranging, liftKey = liftKey, onLift = { liftKey = it; lastMoved = it },
                onLifted = { order -> if (order != null) model.saveFavoriteOrder(order); liftKey = null },
                onArrangeDone = { arranging = false; liftKey = null; returnKey = lastMoved })
        }
        }
        }
        }
    }
}

/** The tabs, handed down to the glass panel of whichever page is open. */
private class Tabs(val tab: String, val move: TabMove, val onSelect: (String) -> Unit, val focus: FocusRequester, val onFocus: (Boolean) -> Unit,
    /** Arranging Favourites or marking several: the tabs cannot be reached (owner, 8 and 29 Dec: only the tiles and the panel's own rows). */
    val locked: Boolean = false)
/**
 * The tabs' movement, kept apart from the pages (each draws its own panel), so that nothing blinks or starts again when one page
 * takes another's place (owner, 29 Dec): how far each tab is stretched, and the one green marker.
 */
private class TabMove(var now: String) {
    var at = 0L
    var refocus = false
    /** The tab under the remote; kept while a page just opened takes the focus over. Null: the remote is elsewhere. */
    var on by mutableStateOf<String?>(null)
    /** Where the marker is, or is going. */
    var marked by mutableStateOf(now)
    /** How far the marker's two edges still are from [marked]'s, in pixels, and their speed. */
    val away = List(2) { mutableFloatStateOf(0f) }
    val speed = FloatArray(2)
    val stretch = TabOrder.associateWith { Animatable(if (it == now) 3.6f else 1f) }
    /** OK on a tab: the marker and its words dip for a moment. Kept here, as the page is replaced meanwhile. */
    var presses by mutableIntStateOf(0)
    val dip = Animatable(1f)
    var width = 0f
    var gap = 0f
    /** A tab's two edges, from the row's start. */
    fun edges(item: String): FloatArray {
        val unit = (width - gap * (TabOrder.size - 1)) / stretch.values.sumOf { it.value.toDouble() }.toFloat()
        var x = 0f
        for (tab in TabOrder) {
            val w = unit * stretch.getValue(tab).value
            if (tab == item) return floatArrayOf(x, x + w)
            x += w + gap
        }
        return floatArrayOf(0f, 0f)
    }
}

/** Runs [move]: OK stretches the tab opened and shrinks the one before; the marker glides to the tab under the remote. */
@Composable
private fun TabMotion(move: TabMove, tab: String) {
    LaunchedEffect(tab) {
        // The new page is built first: its heavy frames made the stretch jump.
        withFrameNanos { }
        for ((item, width) in move.stretch) launch { width.animateTo(if (item == tab) 3.6f else 1f, tween(200, easing = FastOutSlowInEasing)) }
    }
    LaunchedEffect(move.presses) {
        if (move.presses > 0) { move.dip.animateTo(.92f, tween(60)); move.dip.animateTo(1f, tween(120)) }
    }
    LaunchedEffect(move) {
        var hidden = true
        androidx.compose.runtime.snapshotFlow { move.on }.collectLatest { on ->
            if (on == null) { hidden = true; return@collectLatest }
            // The edge ahead runs a little faster than the one behind: a light stretch on the way.
            var ahead = 1
            if (hidden) { for (i in 0..1) { move.away[i].floatValue = 0f; move.speed[i] = 0f } }
            else if (on != move.marked) {
                val from = move.edges(move.marked)
                val to = move.edges(on)
                if (to[0] < from[0]) ahead = 0
                for (i in 0..1) move.away[i].floatValue += from[i] - to[i]
            }
            hidden = false
            move.marked = on
            var last = withFrameNanos { it }
            while ((0..1).any { kotlin.math.abs(move.away[it].floatValue) > .5f || kotlin.math.abs(move.speed[it]) > 5f }) withFrameNanos { now ->
                // A spring without bounce that keeps its speed when the remote moves on before it has arrived.
                val dt = ((now - last) / 1e9f).coerceIn(0f, .032f)
                last = now
                for (i in 0..1) {
                    val pull = if (i == ahead) 42f else 30f
                    val x = move.away[i].floatValue
                    val push = move.speed[i] + pull * x
                    val fade = kotlin.math.exp(-pull * dt)
                    move.away[i].floatValue = (x + push * dt) * fade
                    move.speed[i] = (move.speed[i] - pull * push * dt) * fade
                }
            }
            for (i in 0..1) { move.away[i].floatValue = 0f; move.speed[i] = 0f }
        }
    }
}
private val LocalTabs = staticCompositionLocalOf<Tabs?> { null }
/** How far the page opened after Settings has come out from behind the panel: 0 behind it, 1 in place. */
private val LocalArrival = staticCompositionLocalOf { Animatable(1f) }

/** What lies beside the panel, sliding out from its edge while [arrival] runs; read only while drawing. [mirrored]: the panel is on the right. */
private fun Modifier.slidesOut(arrival: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, mirrored: Boolean): Modifier = drawWithContent {
    if (arrival.value >= 1f) drawContent() else {
        // From this content's start back to the glass's edge.
        val gap = 38.dp.toPx()
        val away = (1f - arrival.value) * (size.width + gap)
        clipRect(if (mirrored) -size.width else -gap, -size.height, if (mirrored) size.width + gap else size.width * 2f, size.height * 2f) {
            translate(if (mirrored) away else -away) { this@drawWithContent.drawContent() }
        }
    }
}
private val TabOrder = listOf("Live TV", "Movies", "Series", "Search", "Settings")
/** Where Down from the tabs goes on a page that names one (Movies, Series: the open section); null: the nearest below. */
private object TabDown { var target: FocusRequester? = null }
/** Settings' open page: sideways from its tab goes straight into it (owner, 27 Dec); from the page the way back is the side list. */
private object TabSide { var enter: (() -> Unit)? = null }

/**
 * A page's side panel (owner, 7 Dec): black glass with a soft shine from its top corner, the tabs at
 * its top and the page's own list under a faint line. The panel is as tall as the page beside it.
 */
@Composable
private fun GlassPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    // One size always, the smaller one the owner liked (owner, 8 Dec: growing and shrinking distracted); only how see-through
    // it is changes: clear while the remote is in it, fainter while it is beside it (tiles, posters, a Settings page).
    var focusedIn by remember { mutableStateOf(false) }
    // The panel of a page just opened with OK is clear from its first frame: it fell faint and came back, a dark blink (owner, 29 Dec).
    val held = LocalTabs.current?.move?.on != null
    val faint by animateFloatAsState(if (focusedIn || held) 0f else 1f, tween(240), label = "panelFaint")
    // The whole panel 10% larger in every direction, the same shape (owner, 7 Dec: "like a zoom"): its
    // sizes and words are drawn at 1.1 of the screen's scale.
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(density.density * 1.1f, density.fontScale)) {
    val shape = RoundedCornerShape(14.dp)
    // 5% larger again (owner, 11 Dec), grown from near the tiles' side so that edge stays put and the rest goes outward:
    // a share of .21 from the outer side keeps the edge at .94 of the width, where ×.88 from the middle had it.
    val pivot = if (LocalLayoutDirection.current == LayoutDirection.Rtl) .79f else .21f
    Column(
        // Level with the first row of tiles or posters (their grids keep 12 dp above it for the focus growth).
        // No shadow: through the see-through glass it showed as a pale block.
        modifier.layout { measurable, constraints ->
            // Taller so that, at ×0.88, the glass runs from the first row's top to the last row's bottom (owner, 8 Dec:
            // as tall as the tiles, same width; the room goes to the list): 444 dp page, tiles ×1.06 ≈ -1…449 dp.
            val extra = (constraints.maxHeight * .2f).toInt()
            // A little wider, toward the screen's edge only (owner, 12 Dec): the side by the tiles stays where it was.
            val wider = 12.dp.roundToPx()
            val panel = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + wider, maxWidth = constraints.maxWidth + wider,
                minHeight = constraints.maxHeight + extra, maxHeight = constraints.maxHeight + extra))
            // placeRelative: the extra goes left, or right in Arabic.
            layout(constraints.maxWidth, constraints.maxHeight) { panel.placeRelative(-wider, -extra / 2) }
        }
            // Scaled inside this layout, from its middle, so nothing reaching past the tiles is cut off.
            .graphicsLayer {
                scaleX = .924f; scaleY = .924f; alpha = 1f - .35f * faint
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(pivot, .5f)
            }
            .onFocusChanged { focusedIn = it.hasFocus }
            .padding(top = 12.dp, bottom = 8.dp).clip(shape).background(PanelGlass).background(PanelShine)
            .border(1.dp, PanelEdge, shape).padding(10.dp)
    ) {
        TabStrip()
        Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp).height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, White.copy(alpha = .14f), Color.Transparent))))
        content()
        }
    }
}

/**
 * The five tabs as soft squares filling the row; the open one is stretched, with its name.
 * The focus is one green marker gliding between them; OK opens one (the old one shrinks, the new one stretches under it).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TabStrip() {
    val tabs = LocalTabs.current ?: return
    // OK on a tab built a new page: the focus stays on the tab just opened. The page is often drawn again a moment later
    // (Loading… then the lists, or "nothing here"), which dropped the focus onto the list or a button (owner, 15 Dec):
    // each new row puts it back until the viewer leaves the tabs with Down, or a few seconds have gone by.
    LaunchedEffect(Unit) {
        if (!tabs.move.refocus || android.os.SystemClock.uptimeMillis() - tabs.move.at > 8000L) {
            if (tabs.move.refocus) tabs.move.on = null
            tabs.move.refocus = false
            return@LaunchedEffect
        }
        repeat(20) {
            if (runCatching { tabs.focus.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val move = tabs.move
    // Faded while they cannot be reached.
    val reach = animateFloatAsState(if (tabs.locked) .35f else 1f, tween(180), label = "tabReach")
    val shown = animateFloatAsState(if (move.on != null) 1f else 0f, tween(120), label = "tabMarker")
    androidx.compose.ui.layout.Layout(
        content = {
            Box(
                Modifier.graphicsLayer { alpha = shown.value; scaleX = 1.08f * move.dip.value; scaleY = scaleX }
                    .shadow(8.dp, RoundedCornerShape(10.dp)).background(ActivePalette.current.focusBrush, RoundedCornerShape(10.dp))
            )
            for (item in TabOrder) {
                val open = item == tabs.tab
                val named by remember(item) { derivedStateOf { move.stretch.getValue(item).value > 2.2f } }
                TabSquare(item, open, move.on == item, named, move.dip,
                    (if (open) Modifier.focusRequester(tabs.focus) else Modifier)
                    // Locked (arranging Favourites, marking several): no square takes the focus, so the arrow from the tiles reaches Done.
                    .focusProperties { canFocus = !tabs.locked },
                    // A square that goes with its page (OK just opened another) does not take the marker away.
                    alert = item == "Settings" && UpdateNotice.available, onFocused = { if (it) move.on = item else if (move.on == item && !move.refocus) move.on = null }) { move.presses++; tabs.onSelect(item) }
            }
        },
        // The faint squares lie under the marker: over it they showed as a second, paler green while it left.
        modifier = Modifier.fillMaxWidth().height(36.dp).graphicsLayer { alpha = reach.value }.drawBehind {
            for (item in TabOrder) {
                val at = move.edges(item)
                drawRoundRect(White.copy(alpha = .07f), Offset(if (rtl) size.width - at[1] else at[0], 0f),
                    Size(at[1] - at[0], size.height), androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()))
            }
        }.onFocusChanged { tabs.onFocus(it.hasFocus) }
            // Down from Movies or Series stayed on the tab (seen on the emulator, 12 Dec): it goes to the open section.
            .onPreviewKeyEvent { event ->
                val side = TabSide.enter
                if (side != null && move.on == "Settings" && event.type == KeyEventType.KeyDown && event.key == (if (rtl) Key.DirectionLeft else Key.DirectionRight)) {
                    tabs.move.refocus = false
                    side()
                    return@onPreviewKeyEvent true
                }
                val down = event.key == Key.DirectionDown && event.type == KeyEventType.KeyDown
                if (down) tabs.move.refocus = false
                down && TabDown.target?.let { runCatching { it.requestFocus() }.isSuccess } == true
            }
            // Coming in from anywhere lands on the open tab, not the nearest square (owner, 8 Dec: Settings or Search lit
            // beside the open one); Left and Right stop at the row's ends, only Down leaves it.
            .focusProperties {
                enter = { if (tabs.locked) FocusRequester.Cancel else tabs.focus }
                exit = { direction -> if (direction == FocusDirection.Left || direction == FocusDirection.Right) FocusRequester.Cancel else FocusRequester.Default }
            }.focusGroup()
    ) { children, size ->
        move.width = size.maxWidth.toFloat()
        move.gap = 6.dp.toPx()
        val spots = TabOrder.map { move.edges(it) }
        val marker = move.edges(move.marked).also { for (i in 0..1) it[i] += move.away[i].floatValue }
        val placed = children.mapIndexed { i, child ->
            val at = if (i == 0) marker else spots[i - 1]
            child.measure(Constraints.fixed((at[1] - at[0]).roundToInt().coerceAtLeast(0), size.maxHeight)) to at[0].roundToInt()
        }
        // placeRelative: from the right in Arabic.
        layout(size.maxWidth, size.maxHeight) { for ((child, x) in placed) child.placeRelative(x, 0) }
    }
}

@Composable
private fun TabSquare(item: String, open: Boolean, marked: Boolean, named: Boolean, dip: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, modifier: Modifier, alert: Boolean, onFocused: (Boolean) -> Unit, onClick: () -> Unit) {
    val lift = animateFloatAsState(if (marked) 1.08f else 1f, tween(120), label = "tabLift")
    val ink = if (marked || open) White else White.copy(alpha = .65f)
    Row(
        modifier.height(36.dp).zIndex(if (marked) 1f else 0f).graphicsLayer { scaleX = lift.value * (if (marked) dip.value else 1f); scaleY = scaleX }
            // The square and the green marker are drawn behind the row (TabStrip).
            // No press shade of the system's: a dark blink on OK (owner, 29 Dec).
            .onFocusChanged { onFocused(it.isFocused) }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = if (named) 8.dp else 0.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        Image(rememberVectorPainter(remember(item) { tabIcon(item) }), contentDescription = t(item), modifier = Modifier.size(15.dp),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ink))
        if (named) {
            Spacer(Modifier.width(6.dp))
            Text(t(item), Modifier.weight(1f, fill = false), color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        if (alert) {
            Spacer(Modifier.width(3.dp))
            Box(Modifier.size(6.dp).background(ActivePalette.current.error, CircleShape))
        }
    }
}

/** The tab icons, drawn from small paths (24 × 24): the antenna, the clapper, the screen, the lens, the gear. */
private fun tabIcon(item: String): androidx.compose.ui.graphics.vector.ImageVector {
    val b = androidx.compose.ui.graphics.vector.ImageVector.Builder(item, 24.dp, 24.dp, 24f, 24f)
    fun fill(d: String, evenOdd: Boolean = false) = b.addPath(
        androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.White),
        pathFillType = if (evenOdd) androidx.compose.ui.graphics.PathFillType.EvenOdd else androidx.compose.ui.graphics.PathFillType.NonZero
    )
    fun line(d: String, width: Float) = b.addPath(
        androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toNodes(), stroke = SolidColor(Color.White),
        strokeLineWidth = width, strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round, strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round
    )
    when (item) {
        "Live TV" -> { fill("M12 9.4a2.6 2.6 0 1 0 0 5.2a2.6 2.6 0 1 0 0-5.2z"); line("M8.2 8.2a5.4 5.4 0 0 0 0 7.6M15.8 8.2a5.4 5.4 0 0 1 0 7.6M5.3 5.3a9.5 9.5 0 0 0 0 13.4M18.7 5.3a9.5 9.5 0 0 1 0 13.4", 2.2f) }
        "Movies" -> fill("M4 10h16v8.5A2.5 2.5 0 0 1 17.5 21h-11A2.5 2.5 0 0 1 4 18.5zM10.5 12.8v5l4-2.5zM3.6 8.6l-.5-2a2 2 0 0 1 1.4-2.4l11.6-3a2 2 0 0 1 2.4 1.4l.5 2z", evenOdd = true)
        "Series" -> { fill("M5 7h14a2.5 2.5 0 0 1 2.5 2.5v8A2.5 2.5 0 0 1 19 20H5a2.5 2.5 0 0 1-2.5-2.5v-8A2.5 2.5 0 0 1 5 7zM10.5 10.8v5.4l4.3-2.7z", evenOdd = true); line("M8.5 3l3.5 3.5L15.5 3", 2.2f) }
        "Search" -> { line("M10.5 4.2a6.3 6.3 0 1 0 0 12.6a6.3 6.3 0 1 0 0-12.6z", 2.6f); line("M15.3 15.3l5 5", 2.8f) }
        // The Settings cards' icons (owner, 9 Dec): the language one is the Globe drawn in code.
        "Playlist" -> fill("M4 10h12v2H4zM4 6h12v2H4zM4 14h8v2H4zM14 14v6l5-3z")
        "TV guide" -> fill("M3 4h18v3H3zM3 9h8v11H3zM13 9h8v11h-8z")
        "Sleep timer" -> fill("M12 2a10 10 0 1 0 0 20a10 10 0 0 0 0-20zM12 20a8 8 0 1 1 0-16a8 8 0 0 1 0 16zM12.5 7H11v6l5.25 3.15.75-1.23-4.5-2.67z", evenOdd = true)
        "Parental control" -> fill("M18 8h-1V6a5 5 0 0 0-10 0v2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2zM9 6a3 3 0 0 1 6 0v2H9zM12 17a2 2 0 1 1 0-4a2 2 0 0 1 0 4z", evenOdd = true)
        // Edit, on a playlist and on the TV guide page: a pencil over a square (owner's pick 2 of 4, 26 Dec); and a bin.
        "Edit", "Edit link" -> {
            line("M12.5 4.5H7a3 3 0 0 0-3 3V17a3 3 0 0 0 3 3h9.5a3 3 0 0 0 3-3v-5.5", 2f)
            fill("M9 15.2l0.7-3.4L17.9 3.6a1.5 1.5 0 0 1 2.1 0l0.6 0.6a1.5 1.5 0 0 1 0 2.1L12.4 14.5z")
        }
        "Remove" -> { line("M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13", 2f); line("M10 11v5M14 11v5", 2f) }
        // Parental control's squares: an eye crossed out, and a list.
        "Hidden" -> line("M2.5 12s3.6-6.2 9.5-6.2 9.5 6.2 9.5 6.2-3.6 6.2-9.5 6.2S2.5 12 2.5 12zM12 9.300a2.700 2.700 0 1 0 0 5.400a2.700 2.700 0 0 0 0-5.400zM4.5 3.800l15 16.400", 2f)
        "Sections" -> line("M4 6h16M4 12h16M4 18h10", 2.4f)
        "Backgrounds" -> fill("M21 19V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2zM8.5 13.5l2.5 3L14.5 12l4.5 6H5z", evenOdd = true)
        "About" -> fill("M12 2a10 10 0 1 0 0 20a10 10 0 0 0 0-20zM13 17h-2v-6h2zM13 9h-2V7h2z", evenOdd = true)
        else -> fill("M10.3 2h3.4l.5 2.6 1.9.8 2.2-1.5 2.4 2.4-1.5 2.2.8 1.9 2.6.5v3.4l-2.6.5-.8 1.9 1.5 2.2-2.4 2.4-2.2-1.5-1.9.8-.5 2.6h-3.4l-.5-2.6-1.9-.8-2.2 1.5-2.4-2.4 1.5-2.2-.8-1.9L2 13.7v-3.4l2.6-.5.8-1.9-1.5-2.2 2.4-2.4 2.2 1.5 1.9-.8zM12 8.6a3.4 3.4 0 1 0 0 6.8a3.4 3.4 0 0 0 0-6.8z", evenOdd = true)
    }
    return b.build()
}

/**
 * Up to three buttons in one frame, an icon and a word each, all the same width (owner, 24 Dec, Settings › TV guide): the
 * same strip as "Group channels by" (his choice), only the focused one filled, in green.
 */
@Composable
private fun ButtonFrame(vararg buttons: Pair<String, () -> Unit>, reload: Reload? = null, explain: (String) -> Modifier = { Modifier }) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(White.copy(alpha = .07f)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((text, onClick) in buttons) key(text) {
            var focused by remember { mutableStateOf(false) }
            val (pressed, press) = rememberPress { if (text != "Reload" || reload == null || reload.start()) onClick() }
            Row(
                explain(text).weight(1f).height(SettingHeight).clip(RoundedCornerShape(14.dp))
                    .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(Color.Transparent))
                    .onFocusChanged { focused = it.isFocused }.clickable(onClick = press).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
            ) {
                val ink = if (focused) OnFocus else White.copy(alpha = .7f)
                if (text == "Reload" && reload != null) ReloadMark(reload, ink)
                else Image(rememberVectorPainter(remember(text) { tabIcon(text) }), contentDescription = null, modifier = Modifier.size(18.dp),
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ink))
                Spacer(Modifier.width(8.dp))
                Text(t(text), Modifier.weight(1f, fill = false), color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LiveContent(
    state: TvState, model: MainViewModel, restoreKey: String?, onRestored: () -> Unit, onOptions: (Channel) -> Unit,
    options: CardOptions? = null, onCloseOptions: () -> Unit = {}, pin: PanelPinAsk? = null, select: SelectAsk? = null,
    arranging: Boolean = false, liftKey: String? = null, onLift: (String) -> Unit = {},
    onLifted: (List<String>?) -> Unit = {}, onArrangeDone: () -> Unit = {}
) {
    val context = LocalContext.current
    val live = remember(state.channels) { Memo.of("live", state.channels) { state.channels.filter { it.kind() == ChannelKind.Live } } }
    // The side list's sections, divided the way Settings › Playlist says (provider, language,
    // country or genre).
    val pickedMode = GroupMode.of(state.groupMode)
    val defaultSections = remember(live, pickedMode, state.language) { Memo.of("sections", live, pickedMode, state.language) { channelSections(live, pickedMode, state.language) } }
    // "By country" on a playlist that names no countries comes as the provider's categories:
    // heading, order and hidden entries are then the categories' own.
    val mode = if (pickedMode == GroupMode.Country && defaultSections.none { it.token.startsWith("__country:") }) GroupMode.Provider else pickedMode
    // The user's own order first (what they moved), then the rest in the default order; hidden ones left out.
    val savedOrder = state.sectionOrder[mode.key].orEmpty()
    val hidden = state.sectionHidden[mode.key].orEmpty()
    val arranged = remember(defaultSections, savedOrder, hidden) {
        val byToken = defaultSections.associateBy { it.token }
        val first = savedOrder.mapNotNull { byToken[it] }
        (first + defaultSections.filter { it.token !in savedOrder }).filter { it.token !in hidden }
            // Not part of an order saved before it existed: it comes first among the Arab countries there too.
            .let { if ("__country:$ArabicAbroad" in savedOrder) it else arabicAbroadFirst(it) }
    }
    // Moving an entry: the list being rearranged, and which entry is lifted.
    var draft by remember { mutableStateOf<List<ChannelSection>?>(null) }
    var moving by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<ChannelSection?>(null) }
    // A whole region being moved (held OK on its heading), and the heading whose menu is open.
    var movingRegion by remember { mutableStateOf<String?>(null) }
    var regionMenu by remember { mutableStateOf<String?>(null) }
    // Where each entry is on screen, so its card can open right over it.
    val rowBounds = remember { HashMap<String, androidx.compose.ui.geometry.Rect>() }
    val liftFocus = remember { FocusRequester() }
    // Countries come gathered by region, and languages past the first ten under one heading, while
    // moving too: a country moves inside its region, a region as one block.
    val grouped = when (mode) {
        GroupMode.Country -> byRegion(draft ?: arranged)
        GroupMode.Language -> foldLanguages(draft ?: arranged)
        // A provider's categories stay in its order; a country's that follow one another fold under its name.
        GroupMode.Provider -> byCountryRuns(draft ?: arranged, state.language)
        else -> null
    }
    val sections = draft ?: grouped?.first ?: arranged
    val regionHeads = grouped?.second.orEmpty()
    // "Last watched" is not in this list (it is in the player's side panel), to leave room for more lists.
    // Nothing chosen yet (app just opened): start on Favorites when there are some, else All channels.
    // A choice that no longer matches anything falls back to the default list instead of "no channels".
    val chosen = state.searchQuery
    val hasFavorites = live.any { state.favorites.hasFavorite(it) }
    // No "All channels" in any order (owner, 8 Dec for the provider's, 9 Dec for country, language and genre):
    // Favourites, then the lists.
    val noAll = true
    val stillValid = when {
        chosen.isBlank() -> false
        // Favourites is always in the list (owner, 7 Dec), empty or not: an empty one explains how to add.
        chosen == "__favorites" -> true
        chosen == "__all" -> !noAll
        else -> sections.any { it.token.equals(chosen, true) }
    }
    val query = if (stillValid) chosen else if (hasFavorites) "__favorites" else if (noAll) sections.firstOrNull()?.token ?: "__favorites" else "__all"
    val section = sections.firstOrNull { it.token.equals(query, true) }
    // Favourites built once per change, not on every redraw: a new list each time made the grid recount its tiles
    // at every step, heavy on a TV, and the focus could get lost (owner, 21 Dec).
    val favoriteList = remember(live, state.favorites, state.favoriteOrder) {
        live.filter { state.favorites.hasFavorite(it) }.inFavoriteOrder(state.favoriteOrder)
    }
    val filtered = when (query) {
        "__favorites" -> favoriteList
        "__all" -> live
        else -> section?.channels ?: live
    }
    // Only Favourites can be arranged: any other list ends it.
    if (arranging && query != "__favorites") SideEffect { onArrangeDone() }
    // Regions fold: only the open one lists its countries. Until the viewer opens or closes one,
    // the chosen country's region is open (so it is there again after a channel or a restart).
    val regions = remember(sections, regionHeads) { regionsOf(sections, regionHeads) }
    val openRegion = state.openRegion ?: section?.let { regions[it.token] }
    val shown = if (regionHeads.isEmpty()) sections else shownSections(sections, regionHeads, regions, openRegion)
    // An open region takes the list's top (owner, 7 Dec): its name where "All channels" was, its countries
    // under it; Favorites, All channels and the "By country" line come back with Back.
    val drilled = regionHeads.isNotEmpty() && !openRegion.isNullOrEmpty()
    // How many rows come before the first section in the list.
    val lead = if (drilled) 0 else if (noAll) 2 else 3
    val heading = when (query) {
        "__favorites" -> "Favorites"
        "__all" -> "All channels"
        else -> section?.title ?: "All channels"
    }
    Row(Modifier.fillMaxSize()) {
        val groupsState = rememberLazyListState()
        // The same panel shows, in turn, the list, a channel's options, its PIN or the help for arranging
        // Favourites (owner, 7 Dec): the glass stays, what is in it is pushed across (PanelSwap).
        val wantFace = if (arranging) 2 else if (pin != null) 3 else if (select != null) 4 else if (options != null) 1 else 0
        val keptSelect = remember { arrayOfNulls<SelectAsk>(1) }
        if (select != null) keptSelect[0] = select
        val selectRow = remember { FocusRequester() }
        // What a face showed stays while it is pushed out.
        val keptOptions = remember { arrayOfNulls<CardOptions>(1) }
        val keptPin = remember { arrayOfNulls<PanelPinAsk>(1) }
        if (options != null) keptOptions[0] = options
        if (pin != null) keptPin[0] = pin
        var centreKey by remember { mutableStateOf<Any?>(null) }
        CentreFocus(groupsState, centreKey)
        // While moving: the lifted entry (a country, or a region's heading) stays in the middle of the
        // list as it travels, so it never slips under the screen's edge or the "to move" line.
        suspend fun keepInMiddle(token: String) {
            val index = lead + shown.indexOfFirst { it.token == token }
            if (groupsState.layoutInfo.visibleItemsInfo.none { it.key == token }) groupsState.scrollToItem((index - 3).coerceAtLeast(0))
            withFrameNanos { }
            val info = groupsState.layoutInfo
            val row = info.visibleItemsInfo.firstOrNull { it.key == token } ?: return
            val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
            runCatching { groupsState.animateScrollBy((row.offset + row.size / 2 - middle).toFloat(), tween(160)) }
        }
        LaunchedEffect(moving, draft) {
            val token = moving ?: return@LaunchedEffect
            keepInMiddle(token)
            runCatching { liftFocus.requestFocus() }
        }
        // Coming back from a channel the list is rebuilt: bring the chosen entry back into view
        // instead of showing the top of the list.
        LaunchedEffect(Unit) {
            val top = 1
            val index = when (query) {
                "__favorites" -> top - 1
                "__all" -> top
                else -> shown.indexOfFirst { it.token.equals(query, true) }.let { if (it < 0) 0 else lead + it }
            }
            if (index > 2) groupsState.scrollToItem(index - 2)
        }
        // A long list (countries, languages): CH+ / CH− move six entries at once, and a held arrow
        // steps at a calm pace so the names can still be read on the way.
        val listScope = rememberCoroutineScope()
        val sectionFocus = remember { HashMap<String, FocusRequester>() }
        // The entry whose channels the grid shows: Back from a tile comes back to it.
        val chosenFocus = remember { FocusRequester() }
        // [focus] false: only brings the entry into view, as the remote goes into the tiles (owner, 7 Dec:
        // the list stayed where the remote left it, and nothing said which list the tiles were).
        fun backToChosen(focus: Boolean = true): Boolean {
            if (focus && runCatching { chosenFocus.requestFocus() }.isSuccess) return true
            // Scrolled out of the list: brought back into view first.
            val top = 1
            // Favorites and All channels are only in the full list: an open region closes first.
            if (drilled && (query == "__favorites" || query == "__all")) model.setOpenRegion("")
            val index = when (query) {
                "__favorites" -> 0
                "__all" -> top
                else -> {
                    // The chosen entry's region (or fold, in every list order) was closed: open it
                    // again, so the entry is there to go back to. Its first entry stays in a closed
                    // region's list, but only as the heading: Back did nothing there.
                    val region = section?.let { regionToReveal(it.token, regions, openRegion) }
                    if (region != null) model.setOpenRegion(region)
                    val at = (if (region != null) shownSections(sections, regionHeads, regions, region) else shown).indexOfFirst { it.token.equals(query, true) }
                    if (at < 0) return false
                    (if (region != null || drilled) 0 else top + 2) + at
                }
            }
            listScope.launch {
                // Two frames: a region opened just now is in the list only after the second.
                withFrameNanos { }
                withFrameNanos { }
                val info = groupsState.layoutInfo
                val inView = info.visibleItemsInfo.any { it.index == index && it.offset >= info.viewportStartOffset && it.offset + it.size <= info.viewportEndOffset }
                if (focus || !inView) groupsState.scrollToItem((index - 2).coerceAtLeast(0))
                if (focus) repeat(3) { withFrameNanos { }; if (runCatching { chosenFocus.requestFocus() }.isSuccess) return@launch }
            }
            return true
        }
        val focusedSection = remember { intArrayOf(-1) }
        val lastArrow = remember { longArrayOf(0L) }
        val lastJump = remember { longArrayOf(0L) }
        // The first country of each region, where the remote goes when the region opens.
        val firstFocus = remember { HashMap<String, FocusRequester>() }
        val backArmed = remember { booleanArrayOf(false) }
        // Closing a region: the focus back on its own heading, brought into view first (owner, 8 Dec: the list
        // had moved while drilled in, the heading was out of view and the focus landed somewhere else).
        fun closeRegion(head: String) {
            model.setOpenRegion("")
            listScope.launch {
                withFrameNanos { }
                val at = shownSections(sections, regionHeads, regions, "").indexOfFirst { it.token == head }
                if (at >= 0) groupsState.scrollToItem((3 + at - 2).coerceAtLeast(0))
                repeat(10) { withFrameNanos { }; if (runCatching { sectionFocus[head]?.requestFocus() }.isSuccess) return@launch }
            }
        }
        GlassPanel(Modifier.width(300.dp).fillMaxHeight()) {
        PanelSwap(wantFace, Modifier.weight(1f)) { face ->
        if (face == 2) ArrangeHelp(lifted = liftKey != null, onDone = onArrangeDone)
        else if (face == 3) keptPin[0]?.let { PanelPin(it) }
        else if (face == 4) keptSelect[0]?.let { SelectPanel(it, selectRow) }
        else if (face == 1) keptOptions[0]?.let { PanelOptions(it, onCloseOptions) }
        else Box(Modifier.weight(1f).fillMaxWidth().onPreviewKeyEvent { event ->
            if (moving != null || movingRegion != null) return@onPreviewKeyEvent false
            // Its release too, or the app would also take it as going back.
            if (event.type == KeyEventType.KeyUp && event.key == Key.Back && backArmed[0]) { backArmed[0] = false; return@onPreviewKeyEvent true }
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                // Back inside an open region closes it, back to the regions, on the one just left.
                Key.Back -> {
                    val head = shown.firstOrNull { it.token in regionHeads }?.token
                    if (openRegion.isNullOrEmpty() || head == null || regionHeads[head] != openRegion) false
                    else {
                        backArmed[0] = true
                        closeRegion(head)
                        true
                    }
                }
                // One jump at a time, at a calm pace: moving the focus six times per press made a
                // held or hurried CH pile up hundreds of moves, freezing or closing the app.
                Key.ChannelDown, Key.PageDown, Key.ChannelUp, Key.PageUp -> {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastJump[0] >= 140L && shown.isNotEmpty()) {
                        lastJump[0] = now
                        val down = event.key == Key.ChannelDown || event.key == Key.PageDown
                        val from = focusedSection[0]
                        // Gathered by region: to the next region's first country (up: to this region's
                        // start, or the one before); otherwise six entries at a time.
                        val starts = shown.indices.filter { shown[it].token in regionHeads }
                        val to = when {
                            starts.isNotEmpty() && down -> starts.firstOrNull { it > from } ?: from
                            starts.isNotEmpty() -> starts.lastOrNull { it < from } ?: 0
                            from < 0 -> if (down) 5 else 0
                            else -> from + if (down) 6 else -6
                        }.coerceIn(0, shown.lastIndex)
                        val base = lead
                        if (to != from) listScope.launch {
                            groupsState.scrollToItem((base + to - 2).coerceAtLeast(0))
                            withFrameNanos { }
                            runCatching { sectionFocus[shown[to].token]?.requestFocus() }
                        }
                    }
                    true
                }
                Key.DirectionDown, Key.DirectionUp -> {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (ListPace.skip(event.nativeKeyEvent.repeatCount > 0, now, lastArrow[0])) true
                    else {
                        lastArrow[0] = now
                        if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount > 0) stepHeld(groupsState, centreKey, event.key == Key.DirectionDown)
                        false
                    }
                }
                else -> false
            }
        }) {
            Column(Modifier.fillMaxSize()) {
            // An open region's heading stays at the top while its countries scroll under it (owner, 7 Dec):
            // OK or Back on it closes the region.
            val openHead = if (drilled) shown.firstOrNull { it.token in regionHeads }?.token else null
            if (openHead != null) {
                FocusRow(openRegion.orEmpty(), shown.sumOf { it.channels.size }.toString(), false, compact = true,
                    modifier = Modifier.padding(end = 8.dp).focusRequester(sectionFocus.getOrPut(openHead) { FocusRequester() }),
                    leading = { Text(if (LocalLayoutDirection.current == LayoutDirection.Rtl) "›" else "‹", color = Muted, fontSize = 18.sp) }
                ) { closeRegion(openHead) }
            }
            // While moving, room under the last entry, so even it can sit above the "to move" line.
            // Side room for the focused row's growth (it was cut on both sides, owner, 7 Dec), and a little under the last row.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // An open region shows exactly nine rows (each about 1 dp lower): the focused one in the middle, none cut and
            // no empty place at the bottom (owner, 23 Dec: 8.6 fitted, and the last one vanished on its way out).
            val gap = with(LocalDensity.current) { 2.dp.roundToPx() }
            val openRow = rowToFit(constraints.maxHeight, gap)
            val openRowHeight = with(LocalDensity.current) { (openRow - 2 * 1.dp.roundToPx()).toDp() }
            val openHeight = with(LocalDensity.current) { (OpenRows * (openRow + gap) - gap).toDp() }
            LazyColumn(state = groupsState, modifier = (if (drilled) Modifier.height(openHeight) else Modifier.fillMaxHeight().wholeRows(groupsState)).fillMaxWidth().padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = if (moving != null || movingRegion != null) 64.dp else if (drilled) 0.dp else 6.dp)) {
                if (!drilled) {
                    // Favorites keeps its size in every mode: the slim rows shrank its green indicator (owner, 11 Dec).
                    item(key = "__favorites") { FocusRow("Favorites", favoriteList.size.toString(), query == "__favorites", Modifier.onFocusChanged { if (it.isFocused) centreKey = "__favorites" }.then(if (query == "__favorites") Modifier.focusRequester(chosenFocus) else Modifier), compact = true) { model.setSearchQuery("__favorites") } }
                }
                if (!drilled && !noAll) item(key = "__all") { FocusRow("All channels", live.size.toString(), query == "__all", Modifier.onFocusChanged { if (it.isFocused) centreKey = "__all" }.then(if (query == "__all") Modifier.focusRequester(chosenFocus) else Modifier), compact = true) { model.setSearchQuery("__all") } }
                // The list's order ("By country", "By language"…), always shown: it says how the list is sorted.
                if (!drilled) item { ListHeading(mode.heading) }
                items(shown, key = { it.token }) { item ->
                    val held = remember { booleanArrayOf(false) }
                    val lifted = moving == item.token
                    val head = regionHeads[item.token]
                    val flagLead: (@Composable () -> Unit)? = item.flag?.let { code ->
                        { if (code == ArabicAbroad) Globe(White, Modifier.size(24.dp, 16.dp)) else CountryFlag(code) }
                    }
                    Column(Modifier.onFocusChanged { if (it.hasFocus) centreKey = item.token }) {
                    // A region's own row: OK opens it (and closes the one open) or closes it. CH+ / CH− land here.
                    head?.takeIf { !drilled }?.let { region ->
                        val open = region == openRegion
                        val headHeld = remember { booleanArrayOf(false) }
                        FocusRow(region, if (open) shown.sumOf { it.channels.size }.toString() else "", false, compact = true, lifted = movingRegion == region,
                            modifier = Modifier.padding(top = if (open) 0.dp else 6.dp).focusRequester(sectionFocus.getOrPut(item.token) { FocusRequester() })
                                .onGloballyPositioned { rowBounds["region:$region"] = it.boundsInWindow() }
                                .onPreviewKeyEvent { event ->
                                    val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
                                    if (movingRegion == region) {
                                        // Up and down move the whole region; OK or Back puts it down and saves the order.
                                        val list = draft ?: return@onPreviewKeyEvent true
                                        when {
                                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> draft = moveRegion(list, region, -1, regions)
                                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown -> draft = moveRegion(list, region, 1, regions)
                                            event.type == KeyEventType.KeyUp && (ok || event.key == Key.Back) -> {
                                                model.setSectionOrder(mode.key, list.map { it.token })
                                                movingRegion = null; draft = null
                                            }
                                        }
                                        true
                                    } else when {
                                        !ok -> false
                                        // Held OK on a region's heading: its menu, to move the whole region.
                                        event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0 -> { headHeld[0] = false; false }
                                        event.type == KeyEventType.KeyDown -> { if (!headHeld[0]) { headHeld[0] = true; regionMenu = region }; true }
                                        event.type == KeyEventType.KeyUp && headHeld[0] -> { headHeld[0] = false; true }
                                        else -> false
                                    }
                                },
                            leading = { Text(if (open) (if (LocalLayoutDirection.current == LayoutDirection.Rtl) "›" else "‹") else if (LocalLayoutDirection.current == LayoutDirection.Rtl) "◂" else "▸", color = Muted, fontSize = if (open) 18.sp else 22.sp) },
                            onFocus = { focusedSection[0] = shown.indexOf(item) }
                        ) {
                            model.setOpenRegion(if (open) "" else region)
                            // By country: the tiles show the region's first country at once, so going into them
                            // does not fall back to Favorites (owner, 12 Dec).
                            if (!open && mode == GroupMode.Country) model.setSearchQuery(item.token)
                            // Opened: straight to its first country, without a jump through the list; the
                            // region's heading sits at the top, its countries under it (owner, 6 Dec).
                            if (!open) listScope.launch {
                                withFrameNanos { }
                                val at = shownSections(sections, regionHeads, regions, region).indexOfFirst { it.token == item.token }
                                if (at >= 0) groupsState.scrollToItem(at)
                                // A few frames: the first country may not be in the list yet; the focus was lost and the
                                // next press went anywhere, even opening Favourites (owner, 8 Dec).
                                repeat(10) { withFrameNanos { }; if (runCatching { firstFocus[item.token]?.requestFocus() }.isSuccess) return@launch }
                            }
                        }
                    }
                    if (head == null || head == openRegion) FocusRow(
                        // By country, "Other" shows no number (owner, 12 Dec).
                        t(item.title), if (mode == GroupMode.Country && item.title == "Other") "" else item.channels.size.toString(), query.equals(item.token, true),
                        modifier = (if (lifted) Modifier.focusRequester(liftFocus) else Modifier)
                            .focusRequester(if (head == null) sectionFocus.getOrPut(item.token) { FocusRequester() } else firstFocus.getOrPut(item.token) { FocusRequester() })
                            .then(if (query.equals(item.token, true)) Modifier.focusRequester(chosenFocus) else Modifier)
                            .onFocusChanged { if (!it.isFocused && focusedSection[0] == shown.indexOf(item)) focusedSection[0] = -1 }
                            .onGloballyPositioned { rowBounds[item.token] = it.boundsInWindow() }
                            .onPreviewKeyEvent { event ->
                            val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
                            if (lifted) {
                                // Up and down move the lifted entry; OK or Back puts it down and saves the order.
                                val list = draft ?: return@onPreviewKeyEvent true
                                val at = list.indexOfFirst { it.token == item.token }
                                when {
                                    event.type != KeyEventType.KeyDown -> if (ok || event.key == Key.Back) {
                                        if (event.type == KeyEventType.KeyUp) {
                                            model.setSectionOrder(mode.key, list.map { it.token })
                                            moving = null; draft = null
                                        }
                                        true
                                    } else event.key == Key.DirectionUp || event.key == Key.DirectionDown
                                    // Only past a neighbour of the same region: India moves inside Asia, not out of it.
                                    event.key == Key.DirectionUp -> { if (at > 0 && sameRegion(list[at - 1].token, item.token, regions)) draft = list.toMutableList().apply { add(at - 1, removeAt(at)) }; true }
                                    event.key == Key.DirectionDown -> { if (at < list.size - 1 && sameRegion(list[at + 1].token, item.token, regions)) draft = list.toMutableList().apply { add(at + 1, removeAt(at)) }; true }
                                    ok || event.key == Key.Back -> true
                                    else -> true
                                }
                            } else when {
                                !ok -> false
                                // Held OK opens the entry's menu (move, move to top, hide).
                                event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0 -> { held[0] = false; false }
                                event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount > 0 -> {
                                    if (!held[0]) { held[0] = true; menuFor = item }
                                    true
                                }
                                event.type == KeyEventType.KeyUp && held[0] -> { held[0] = false; true }
                                else -> false
                            }
                        },
                        // No room kept for an unseen ▸: the names line up with "All channels" above (owner, 8 Dec).
                        leading = flagLead,
                        rowHeight = if (drilled) openRowHeight else 36.dp,
                        onFocus = {
                            val at = shown.indexOf(item)
                            focusedSection[0] = at
                            // Only worth suggesting for an entry a little way down: the first ones are already on top.
                            if (at >= 3) when (mode) {
                                GroupMode.Country -> Hints.offer(context, "section_country", "Want this country first? Hold OK and move it up", HintPlace.UnderGrid)
                                GroupMode.Language -> Hints.offer(context, "section_language", "Want this language first? Hold OK and move it up", HintPlace.UnderGrid)
                                else -> Hints.offer(context, "section_list", "Prefer this section higher? Hold OK and arrange the list your way", HintPlace.UnderGrid)
                            }
                        },
                        lifted = lifted, compact = true
                    ) { if (!lifted) model.setSearchQuery(item.token) }
                    }
                }
            }
            }
            }
            // While moving, a line at the foot of the list says how.
            if (moving != null || movingRegion != null) {
                Text(
                    t("↑↓ to move · OK to drop"), Modifier.align(Alignment.BottomCenter).clip(CircleShape)
                        .background(ActivePalette.current.panel).padding(horizontal = 14.dp, vertical = 7.dp),
                    color = White.copy(alpha = .9f), fontSize = 13.sp
                )
            }
            // The same card as a channel's, with two rows: move the entry, or hide it.
            menuFor?.let { picked ->
                FlipCardDialog(
                    atEnd = false, pin = null, question = null,
                    onPinSubmit = {}, onPinCancel = {}, onQuestionCancel = {},
                    onDismiss = { menuFor = null }, onIdle = { menuFor = null }, options = null,
                    menu = CardMenu(t(picked.title), listOf(Triple("Move section", "move", "move"), Triple("Hide this section", "hide", "hide")), rowBounds[picked.token]) { id ->
                        menuFor = null
                        if (id == "move") { draft = sections; moving = picked.token }
                        else model.hideSection(mode.key, picked.token)
                    }
                )
            }
            // A region's heading held: one row, to move the whole region.
            regionMenu?.let { region ->
                FlipCardDialog(
                    atEnd = false, pin = null, question = null,
                    onPinSubmit = {}, onPinCancel = {}, onQuestionCancel = {},
                    onDismiss = { regionMenu = null }, onIdle = { regionMenu = null }, options = null,
                    menu = CardMenu(t(region), listOf(Triple("Move section", "move", "move")), rowBounds["region:$region"]) { id ->
                        regionMenu = null
                        if (id == "move") { draft = sections; movingRegion = region }
                    }
                )
            }
            // The moved region keeps the focus on its heading, in the middle of the list, as it travels.
            LaunchedEffect(movingRegion, draft) {
                val region = movingRegion ?: return@LaunchedEffect
                val head = regionHeads.entries.firstOrNull { it.value == region }?.key ?: return@LaunchedEffect
                keepInMiddle(head)
                runCatching { sectionFocus[head]?.requestFocus() }
            }
            ScrollIndicator(groupsState, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 6.dp))
        }
        }
        }
        Spacer(Modifier.width(18.dp))
        val inTiles = remember { booleanArrayOf(false) }
        // The tiles grow toward the panel, into the room it leaves, from the screen's edge: the scroll bar and
        // ▲ CH ▼ there stay put (owner, 7 Dec: grown from the middle they touched the screen's edge).
        val outerEdge = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 0f else 1f
        Column(Modifier.weight(1f).slidesOut(LocalArrival.current, outerEdge == 0f).graphicsLayer {
        scaleX = 1.06f; scaleY = scaleX; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(outerEdge, .5f)
        }.onFocusChanged { if (it.hasFocus && !inTiles[0]) backToChosen(focus = false); inTiles[0] = it.hasFocus }) {
        // The last favourite taken out: its options or marks are gone and no tile is left, so back to the side list.
        val fromPanel = remember { booleanArrayOf(false) }
        if (options != null || select != null) SideEffect { fromPanel[0] = true }
        else if (filtered.isNotEmpty()) SideEffect { if (inTiles[0]) fromPanel[0] = false }
        if (query == "__favorites" && filtered.isEmpty() && options == null && select == null) LaunchedEffect(Unit) {
            if (fromPanel[0]) { fromPanel[0] = false; delay(400); backToChosen() }
        }
        if (query == "__favorites" && filtered.isEmpty()) Box(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
            // Back from the page's button: to Favourites in the list.
            if (event.key == Key.Back) { if (event.type == KeyEventType.KeyUp) backToChosen(); true } else false
        }) {
            // An empty Favourites explains how to add one, and so the held OK that opens a channel's options.
            EmptyState("Favorites", t("No favourites yet"), "Hold OK on any channel to open its options, then choose Add to favorites.",
                "All channels", { model.setSearchQuery("__all") }, picture = { RemoteRing(Modifier.size(96.dp), middleLit = true, held = true) })
        }
        else ChannelGrid(filtered, heading, state.favorites, model, restoreKey, onRestored, onOptions, onBack = ::backToChosen,
            arranging = arranging, liftKey = liftKey, onLift = onLift, onLifted = onLifted, onArrangeDone = onArrangeDone,
            selected = select?.keys, onToggleSelect = { select?.onToggle?.invoke(it) }, onSelectDone = { if (runCatching { selectRow.requestFocus() }.isFailure) select?.onDone?.invoke() })
        }
    }
}

/** What the Movies (or Series) page remembers while a title plays: the menu choice, the search and the open title. */
private class LibraryUi {
    var section by mutableStateOf("__all")
    var search by mutableStateOf("")
    var details by mutableStateOf<Channel?>(null)
    /** The Series folder open in the side list ("": none); null until one is opened or closed. */
    var open by mutableStateOf<String?>(null)
}

/** One folder of the Series side list (Arabic, Comedy…): its titles, and the entries it opens on. */
private class Shelf(val key: String, val title: String, val titles: List<Channel>, val subs: List<Shelf> = emptyList())

/** What the Movies or Series page shows, worked out in one go away from the screen's thread. */
private class Library(val titles: List<Channel>, val genres: Map<String, List<Channel>>, val shelves: List<Shelf>, val topRated: List<Channel>)

private fun libraryOf(kind: ChannelKind, channels: List<Channel>, language: String): Library {
    // Series: one title per show (its episodes are on its page), not one per episode.
    val titles = if (kind == ChannelKind.Series) Shows.of(channels) else channels.filter { it.kind() == kind }
    // The provider's own lists, in its order (owner, 8 Dec: he makes them for his audience, "Adel Imam films").
    val genres = titles.groupBy { it.group.ifBlank { "Other" } }
    // Folders by language (owner, 8 Dec): the ten with most titles, most first, the rest under "Other"; each opens on
    // the provider's own lists in that language. A provider in one language keeps its plain lists.
    val shelves = run {
        val shownIn = java.util.Locale.forLanguageTag(language)
        val langOf = genres.mapValues { (group, list) -> categoryLanguage(group, list.map { it.name }) ?: "" }
        val counts = HashMap<String, Int>()
        for ((group, list) in genres) counts[langOf[group]!!] = (counts[langOf[group]!!] ?: 0) + list.size
        val top = counts.keys.filter { it.isNotEmpty() }.sortedByDescending { counts[it] }.take(10)
        fun folder(group: String) = langOf[group]!!.takeIf { it in top } ?: ""
        val byFolder = genres.entries.groupBy { folder(it.key) }
        if (byFolder.size < 2) emptyList() else (top + "").mapNotNull { code ->
        val lists = byFolder[code] ?: return@mapNotNull null
        val name = if (code.isEmpty()) "Other" else languageName(code, shownIn)
        // A list named in two languages shows the app's half (owner, 9 Dec: "Lebanese لبنان" reads "لبنان" in Arabic).
        val names = sectionHalves(lists.map { tidyName(it.key, language).ifBlank { it.key } }, language)
        Shelf("o:${code.ifEmpty { "zz" }}", name, lists.flatMap { it.value }, if (lists.size < 2) emptyList() else lists.mapIndexed { i, (group, inIt) ->
            Shelf("o:${code.ifEmpty { "zz" }}/$group", sectionCase(names[i]), inIt)
        })
        }
    }
    // The provider's own ratings: its 100 best rated titles, when it rates them.
    val topRated = titles.filter { it.rating > 0f }.sortedByDescending { it.rating }.take(100)
    return Library(titles, genres, shelves, topRated)
}

/**
 * Movies or Series: a menu that always stays on the side (search, watch history, favourites and the
 * genres) and the posters beside it. OK on a poster opens the title's page, not the player.
 */
@Composable
private fun LibraryContent(
    kind: ChannelKind, state: TvState, model: MainViewModel, ui: LibraryUi,
    restoreKey: String?, onRestored: () -> Unit, onReturn: (String) -> Unit, onPlay: (Channel, Long, List<Channel>) -> Unit
) {
    // Titles, genres, folders and the best rated, worked out away from the screen's thread (owner, 8 Dec: a playlist
    // of 267 000 episodes froze the TV on the Series tab until it closed the app). Kept per page, so going back and
    // forth between Movies and Series does not work them out again.
    val language = LocalAppLanguage.current
    var library by remember(kind) { mutableStateOf(Memo.peek<Library>("library:$kind", state.channels, language)) }
    LaunchedEffect(state.channels, kind, language) {
        val ready = Memo.peek<Library>("library:$kind", state.channels, language)
        if (ready != null) { library = ready; return@LaunchedEffect }
        library = null
        val made = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { libraryOf(kind, state.channels, language) }
        Memo.put("library:$kind", state.channels, language, value = made)
        library = made
    }
    // Still reading the films and series after the live channels at start: "Loading…", not "nothing here".
    val lib = library?.takeUnless { it.titles.isEmpty() && state.restLoading } ?: run {
        // Meanwhile the panel and its tabs stay, with a word where the posters will be.
        CompositionLocalProvider(LocalLayoutDirection provides if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Row(Modifier.fillMaxSize()) {
            GlassPanel(Modifier.width(300.dp).fillMaxHeight()) { }
            Spacer(Modifier.width(18.dp))
            // In the middle of the posters' room, a thin line filling under the word as on the opening (owner, 9 Dec):
            // quickly at first, then slower, never quite full (the work has no known end).
            val fill = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(Unit) { fill.animateTo(.9f, tween(12000, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t("Loading…"), color = Muted, fontSize = 16.sp)
                    Spacer(Modifier.height(14.dp))
                    val ink = ActivePalette.current.number
                    Canvas(Modifier.width(136.dp).height(3.dp)) {
                        val rtl = layoutDirection == LayoutDirection.Rtl
                        val y = size.height / 2f
                        val reach = size.width * fill.value
                        drawLine(Color.White.copy(alpha = .12f), Offset(0f, y), Offset(size.width, y), size.height, androidx.compose.ui.graphics.StrokeCap.Round)
                        if (reach > 0f) drawLine(ink, Offset(if (rtl) size.width else 0f, y), Offset(if (rtl) size.width - reach else reach, y), size.height, androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }
        }
        }
        return
    }
    val titles = lib.titles
    val name = if (kind == ChannelKind.Movie) "movies" else "series"
    if (titles.isEmpty()) {
        val playlist = state.playlists.firstOrNull { it.url == state.playlistUrl }?.name.orEmpty()
        val hasLive = state.channels.any { it.kind() == ChannelKind.Live }
        // The panel and its tabs stay (owner, 7 Dec): without them the page looked stuck and Back went nowhere.
        CompositionLocalProvider(LocalLayoutDirection provides if (LocalAppLanguage.current == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Row(Modifier.fillMaxSize()) {
            GlassPanel(Modifier.width(300.dp).fillMaxHeight()) {
                // The tab's own icon, large and faint, in the empty panel (owner, 2 Jan, 1 of 3).
                Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Image(rememberVectorPainter(remember(kind) { tabIcon(if (kind == ChannelKind.Movie) "Movies" else "Series") }), contentDescription = null,
                        modifier = Modifier.size(112.dp), alpha = .28f)
                    Spacer(Modifier.height(14.dp))
                    Text(t("No $name"), color = White.copy(alpha = .6f), fontSize = 16.sp)
                }
            }
            EmptyState(
                if (kind == ChannelKind.Movie) "Movies" else "Series",
                if (playlist.isBlank()) t("No $name") else t("Nothing here in “%s” yet.").replace("%s", playlist),
                "Your playlist has no $name. Add one that includes them in Settings.",
                "Add a playlist", { model.selectTab("Settings") },
                if (hasLive) "Watch Live TV" else null, { model.selectTab("Live TV") }
            )
        }
        }
        return
    }
    ui.details?.takeIf { kind == ChannelKind.Series && it.url.startsWith(com.streamtv.data.ShowScheme) }?.let { show ->
        SeriesDetails(
        show, state, model,
        // The series itself goes into the watch history too: from there it opens on its page.
        onPlay = { episode, start, after -> model.rememberShow(show); onPlay(episode, start, after) },
        onFavorite = { model.toggleFavorite(show) },
        onClose = { ui.details = null; onReturn(show.key) }
        )
        return
    }
    ui.details?.let { item ->
        TitleDetails(
        loadInfo = { model.titleInfo(it) },
        item, kind, titles, state,
        onPlay = { start -> onPlay(item, start, emptyList()) },
        onFavorite = { model.toggleFavorite(item) },
        onOpen = { other -> ui.details = other },
        onClose = { ui.details = null; onReturn(item.key) }
        )
        return
    }
    val byKey = remember(titles) { titles.associateBy { it.key } }
    // History and favourites of this page only: channels keep theirs apart.
    val history = remember(byKey, state.recentVod) { state.recentVod.mapNotNull { byKey[it] } }
    val favorites = remember(titles, state.favorites) { titles.filter { state.favorites.hasFavorite(it) } }
    val genres = lib.genres
    val shelves = lib.shelves
    val shelfTitles: Map<String, List<Channel>> = remember(shelves) { shelves.flatMap { listOf(it) + it.subs }.associate { it.key to it.titles } }
    val topRated = lib.topRated
    val query = ui.search.trim()
    val chosen = ui.section
    val section = when {
        chosen == "__top" -> if (topRated.isEmpty()) "__all" else chosen
        chosen == "__history" -> if (history.isEmpty()) "__all" else chosen
        chosen == "__favorites" -> if (favorites.isEmpty()) "__all" else chosen
        genres.containsKey(chosen) || shelfTitles.containsKey(chosen) -> chosen
        // No "All" any more (owner, 8 Dec: it scattered): the first list until one is chosen.
        else -> shelves.firstOrNull()?.key ?: genres.keys.firstOrNull() ?: "__all"
    }
    val shown = when {
        query.isNotEmpty() -> titles.filter { it.name.contains(query, true) || it.group.contains(query, true) }
        section == "__top" -> topRated
        section == "__history" -> history
        section == "__favorites" -> favorites
        section == "__all" -> titles
        else -> shelfTitles[section] ?: genres[section].orEmpty()
    }
    // The open folder: the one chosen, or else the one holding the chosen entry.
    val openShelf = ui.open ?: chosen.takeIf { it.startsWith("o:") || it.startsWith("g:") }?.substringBefore('/')
    // An open language takes the list's top with its lists under it (owner, 8 Dec), like a region on Live TV; Back
    // goes back to the languages.
    val drilled = shelves.any { it.key == openShelf && it.subs.isNotEmpty() }
    val shelfRows: List<Any> = remember(shelves, openShelf) {
        buildList {
        val open = shelves.firstOrNull { it.key == openShelf && it.subs.isNotEmpty() }
        if (open != null) { add(open); addAll(open.subs) }
        else { add("BY PROVIDER"); addAll(shelves) }
        }
    }
    // The panel takes the app's side (the right in Arabic), as on Live TV; the posters stay left to right.
    CompositionLocalProvider(LocalLayoutDirection provides if (LocalAppLanguage.current == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
     Row(Modifier.fillMaxSize()) {
        val menuState = rememberLazyListState()
        var centreKey by remember { mutableStateOf<Any?>(null) }
        CentreFocus(menuState, centreKey)
        val lastStep = remember { longArrayOf(0L) }
        // On the first row the list goes right back to its top, whatever the centring left: a list left a little
        // scrolled kept its top fade over that row (owner, 9 Dec: an open language's row stuck half faded).
        val firstKey = when {
        drilled -> openShelf
        topRated.isNotEmpty() -> "__top"
        history.isNotEmpty() -> "__history"
        favorites.isNotEmpty() -> "__favorites"
        else -> shelves.firstOrNull()?.key ?: genres.keys.firstOrNull()
        }
        LaunchedEffect(centreKey) {
        if (centreKey == "__all" || (centreKey != null && centreKey == firstKey)) { withFrameNanos { }; menuState.animateScrollToItem(0) }
        }
        fun Modifier.centred(key: String) = onFocusChanged { if (it.hasFocus) centreKey = key }
        // The entry whose titles the grid shows (Action, Top rated…): Back from a poster comes back to it.
        val chosenFocus = remember { FocusRequester() }
        DisposableEffect(chosenFocus) { TabDown.target = chosenFocus; onDispose { if (TabDown.target === chosenFocus) TabDown.target = null } }
        val menuScope = rememberCoroutineScope()
        val shelfFocus = remember { HashMap<String, FocusRequester>() }
        val shelfBack = remember { booleanArrayOf(false) }
        fun chosen(key: String) = if (query.isEmpty() && section == key) Modifier.focusRequester(chosenFocus) else Modifier
        fun backToChosen(): Boolean {
        if (query.isNotEmpty()) return false
        if (runCatching { chosenFocus.requestFocus() }.isSuccess) return true
        // Scrolled out of the list: brought back into view first.
        val extras = listOf(topRated, history, favorites).count { it.isNotEmpty() }
        val index = when (section) {
            "__top" -> 0
            "__history" -> if (topRated.isNotEmpty()) 1 else 0
            "__favorites" -> extras - 1
            else -> if (shelves.isNotEmpty()) shelfRows.indexOfFirst { (it as? Shelf)?.key == section }.takeIf { it >= 0 }?.let { (if (drilled) 0 else extras) + it } ?: return false
                else genres.keys.indexOf(section).takeIf { it >= 0 }?.let { 1 + extras + it } ?: return false
        }
        menuScope.launch {
            menuState.scrollToItem((index - 2).coerceAtLeast(0))
            withFrameNanos { }
            runCatching { chosenFocus.requestFocus() }
        }
        return true
        }
        // Back from a title or the player, the chosen genre is brought back into view.
        LaunchedEffect(Unit) {
        val genreIndex = if (shelves.isNotEmpty()) shelfRows.indexOfFirst { (it as? Shelf)?.key == section }.let { if (it >= 0) it - 1 else -1 } else genres.keys.indexOf(section)
        if (query.isEmpty() && drilled) menuState.scrollToItem((genreIndex - 1).coerceAtLeast(0))
        else if (query.isEmpty() && genreIndex >= 0) {
            val before = (if (topRated.isNotEmpty()) 1 else 0) + (if (history.isNotEmpty()) 1 else 0) + (if (favorites.isNotEmpty()) 1 else 0) + 1
            menuState.scrollToItem((before + genreIndex - 2).coerceAtLeast(0))
        }
        }
        // The posters grow from the screen's edge toward the panel (owner, 8 Dec: in Arabic they grew onto the left edge).
        val outerEdge = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 0f else 1f
        // The same glass panel as Live TV (owner, 7 Dec): tabs, search box and list.
        GlassPanel(Modifier.width(300.dp).fillMaxHeight()) {
        // The search box stays where it is; the list moves under it and fades out at its line.
        // Down from the tabs skips the search box onto the first section (owner, 8 Dec); Up from the list still reaches it.
        // No search box here (owner, 8 Dec): the Search tab finds films and series.
        val fadeTop by remember { derivedStateOf { menuState.canScrollBackward } }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = menuState,
                // Side room, so the focused row's growth is not cut off at the edge of the list.
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.fillMaxSize()
                    // A held arrow steps at the same pace as on Live TV.
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown || (event.key != Key.DirectionDown && event.key != Key.DirectionUp)) return@onPreviewKeyEvent false
                        val now = android.os.SystemClock.uptimeMillis()
                        if (ListPace.skip(event.nativeKeyEvent.repeatCount > 0, now, lastStep[0])) true
                        else {
                            lastStep[0] = now
                            if (event.nativeKeyEvent.repeatCount > 0) stepHeld(menuState, centreKey, event.key == Key.DirectionDown)
                            false
                        }
                    }
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (fadeTop) drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = 36.dp.toPx()), blendMode = BlendMode.DstIn)
                    },
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (topRated.isNotEmpty() && !drilled) {
                    item { FocusRow("Top rated", topRated.size.toString(), query.isEmpty() && section == "__top", Modifier.centred("__top").then(chosen("__top")), compact = true) { ui.search = ""; ui.section = "__top" } }
                }
                if (history.isNotEmpty() && !drilled) {
                    item { FocusRow("Watch history", history.size.toString(), query.isEmpty() && section == "__history", Modifier.centred("__history").then(chosen("__history")), compact = true) { ui.search = ""; ui.section = "__history" } }
                }
                if (favorites.isNotEmpty() && !drilled) {
                    item { FocusRow("Favorites", favorites.size.toString(), query.isEmpty() && section == "__favorites", Modifier.centred("__favorites").then(chosen("__favorites")), compact = true) { ui.search = ""; ui.section = "__favorites" } }
                }
                if (shelves.isNotEmpty()) {
                    items(shelfRows, key = { if (it is Shelf) it.key else "h:$it" }) { row ->
                        if (row is String) ListHeading(row)
                        else if (row is Shelf) {
                            val head = row.key.substringBefore('/')
                            val inner = head != row.key
                            val open = row.key == openShelf
                            FocusRow(
                                row.title, row.titles.size.toString(), query.isEmpty() && section == row.key,
                                Modifier.centred(row.key).then(chosen(row.key))
                                    .then(if (inner) Modifier else Modifier.focusRequester(shelfFocus.getOrPut(row.key) { FocusRequester() }))
                                    // Back inside an open folder, or on its own row, closes it, back on its own row.
                                    .then(if (!inner && !open) Modifier else Modifier.onPreviewKeyEvent { event ->
                                        event.key == Key.Back && backToList(event, shelfBack) {
                                            ui.open = ""
                                            menuScope.launch { withFrameNanos { }; runCatching { shelfFocus[head]?.requestFocus() } }
                                            true
                                        }
                                    }),
                                compact = true,
                                leading = if (inner || row.subs.isEmpty()) null else {
                                    { Text(if (open) "▾" else if (LocalLayoutDirection.current == LayoutDirection.Rtl) "◂" else "▸", color = Muted, fontSize = 22.sp) }
                                }
                            ) {
                                ui.search = ""
                                ui.section = row.key
                                // A folder's own row shows all of it, and opens it (or closes it when open).
                                if (!inner && row.subs.isNotEmpty()) ui.open = if (open) "" else row.key
                            }
                        }
                    }
                } else {
                item { ListHeading("BY PROVIDER") }
                items(genres.toList(), key = { it.first }) { (genre, list) ->
                    FocusRow(genre, list.size.toString(), query.isEmpty() && section == genre, Modifier.centred(genre).then(chosen(genre)), compact = true) { ui.search = ""; ui.section = genre }
                }
                }
            }
            ScrollIndicator(menuState, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 4.dp))
        }
        }
        Spacer(Modifier.width(18.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(Modifier.weight(1f).fillMaxHeight().slidesOut(LocalArrival.current, outerEdge == 0f).graphicsLayer {
            scaleX = 1.06f; scaleY = scaleX; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(outerEdge, .5f)
        }) {
            if (shown.isEmpty()) {
                Text(t(if (query.isNotEmpty()) "No results" else "Nothing here yet"), color = Muted, fontSize = 18.sp, modifier = Modifier.align(Alignment.Center))
            } else {
                PosterGrid(shown, if (query.isNotEmpty()) "?$query" else section, state.favorites, state.positions, restoreKey, onRestored, onBack = ::backToChosen,
                    onFocusTitle = {}) { ui.details = it }
            }
        }
        }
    }
    }
}

/**
 * Back pressed on a grid: its press goes back to the side list's chosen entry (Action, a country)
 * instead of up to the tabs, and its release is taken too so the app does not also go back.
 * When there is no entry to go to, Back does what it did before.
 */
private fun backToList(event: androidx.compose.ui.input.key.KeyEvent, armed: BooleanArray, onBack: () -> Boolean): Boolean = when {
    event.type == KeyEventType.KeyDown -> { armed[0] = event.nativeKeyEvent.repeatCount == 0 && onBack(); armed[0] }
    event.type == KeyEventType.KeyUp && armed[0] -> { armed[0] = false; true }
    else -> false
}

/** Posters a row in the Movies and Series grids: four, larger (owner, 7 Dec), with room between them. */
private const val PosterColumns = 4

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PosterGrid(
    titles: List<Channel>, listKey: String, favorites: Set<String>, positions: Map<String, Pair<Long, Long>>,
    restoreKey: String?, onRestored: () -> Unit,
    /** Back from a poster: to the side list's chosen entry, when there is one to go to (true). */
    onBack: (() -> Boolean)? = null,
    /** The poster under the remote, named in the side panel instead of a line above the grid. */
    onFocusTitle: ((Channel) -> Unit)? = null,
    /** The line above the grid while the remote is not on a poster (the title page: "Similar"). */
    idleHeading: String? = null,
    onOpen: (Channel) -> Unit
) {
    val backArmed = remember { booleanArrayOf(false) }
    // The grid is always laid left to right; the side panel is on its right in Arabic.
    val panelOnRight = LocalAppLanguage.current == "ar"
    val towardPanel = if (panelOnRight) Key.DirectionRight else Key.DirectionLeft
    // Each list starts at its own top.
    key(listKey) {
        val restoreIndex = remember(titles, restoreKey) { if (restoreKey == null) -1 else titles.indexOfFirst { it.key == restoreKey } }
        val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = if (restoreIndex >= 0) (restoreIndex - 4).coerceAtLeast(0) else 0)
        val restoreFocus = remember { FocusRequester() }
        RestoreFocus(restoreKey, restoreIndex >= 0, restoreFocus, onRestored)
        var focusedKey by remember { mutableStateOf<String?>(null) }
        GlideToFocus(gridState) { focusedKey }
        // Coming in sideways from the panel, the focus lands on the top row in view, on the panel's side: the
        // glide keeps the focused row at the top, so landing on the row below slid the posters up (owner, 8 Dec).
        val posterFocus = remember { HashMap<String, FocusRequester>() }
        fun topRowInView(): FocusRequester {
            val shown = gridState.layoutInfo.visibleItemsInfo.filter { it.offset.y >= 0 }
            val top = shown.filter { it.row == shown.first().row }
            val target = if (panelOnRight) top.lastOrNull() else top.firstOrNull()
            return posterFocus[target?.key as? String] ?: FocusRequester.Default
        }
        // CH+ / CH- (and Page Down / Up) turn a whole page: the two rows in view on (owner, 8 Dec: page by page), same column,
        // so a library of a thousand titles is crossed in a few presses. The same keys and the same
        // direction as the channel grid, at the same calm pace when held.
        var pageTarget by remember { mutableStateOf<String?>(null) }
        val pageFocus = remember { FocusRequester() }
        val lastPage = remember { longArrayOf(0L) }
        LaunchedEffect(pageTarget) {
            val key = pageTarget ?: return@LaunchedEffect
            val index = titles.indexOfFirst { it.key == key }
            if (index < 0) { pageTarget = null; return@LaunchedEffect }
            // The new row at the top, as the grid glides to for the focus anyway (two rows in view).
            gridState.scrollToItem(minOf(index - index % PosterColumns, lastTopIndex(gridState, PosterColumns)).coerceAtLeast(0))
            repeat(20) {
                if (runCatching { pageFocus.requestFocus() }.isSuccess) { pageTarget = null; return@LaunchedEffect }
                withFrameNanos { }
            }
            pageTarget = null
        }
        Column(Modifier.fillMaxSize()) {
            // The title under the remote, named once above the grid: the posters carry no names,
            // so twice as many fit on the screen.
            val current = remember(titles, focusedKey) { titles.firstOrNull { it.key == focusedKey } ?: titles.first() }
            var inGrid by remember { mutableStateOf(false) }
            if (onFocusTitle != null) LaunchedEffect(current) { onFocusTitle(current) }
            if (onFocusTitle == null) Row(Modifier.fillMaxWidth().height(38.dp).padding(start = 12.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                // Name and group share the room before the count; a short name used to leave a gap at
                // the row's end and pull the count inwards.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                // Away from the posters (on Play), the line said the first poster's name as if it were chosen (owner, 12 Dec).
                Text(if (idleHeading != null && !inGrid) t(idleHeading) else posterTitle(current.name).replace("\n", " · "), Modifier.weight(1f, fill = false), color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(12.dp))
                val saved = positions[current.key]
                val detail = t(current.group.ifBlank { "Other" }) +
                    (saved?.let { "  ·  " + "${formatTime((it.second - it.first).coerceAtLeast(0L))} ${t("left")}" } ?: "")
                Text(detail, Modifier.weight(1f), color = Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // A fixed slot at the row's end, so the count never moves with the words before it.
                Text("${titles.size} ${t("titles")}", Modifier.width(110.dp), color = Muted, fontSize = 14.sp, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                // Exactly two whole rows in view, names included (owner, 8 Dec: rows showed cut at the top and bottom,
                // and the last names were cut): the posters are sized from the room, with 16 dp kept above and below
                // for the focused poster's growth; the gaps between columns take what width is left.
                val nameRoom = if (onFocusTitle != null) 46.dp else 0.dp
                val rowRoom = (maxHeight - 16.dp - 16.dp - 24.dp) / 2
                val posterWidth = minOf((rowRoom - nameRoom) / 1.5f, (maxWidth - 44.dp - 90.dp) / PosterColumns)
                val columnGap = ((maxWidth - 44.dp - posterWidth * PosterColumns) / (PosterColumns - 1)).coerceAtLeast(12.dp)
                // Posters held back by the width leave height over: it goes between the rows, so a third never peeks.
                val rowGap = (maxHeight - 32.dp - (posterWidth * 1.5f + nameRoom) * 2).coerceAtLeast(24.dp)
                // A third row's top edge showed under the two (owner, 11 Dec): a poster starting at the bottom is not drawn,
                // and fades in as the grid brings it up.
                val fade = with(LocalDensity.current) { 48.dp.toPx() }
                LazyVerticalGrid(
                    // Four posters a row, each with its name under it (owner, 7 Dec: "simple").
                    columns = GridCells.Fixed(PosterColumns),
                    state = gridState,
                    modifier = Modifier.fillMaxSize().onFocusChanged { inGrid = it.hasFocus }.focusProperties {
                        enter = { direction ->
                            if (direction == FocusDirection.Left || direction == FocusDirection.Right) topRowInView()
                            else focusedKey?.let { posterFocus[it] } ?: FocusRequester.Default
                        }
                        // Not on a title's own page, where Play is above the posters.
                        if (onBack != null) exit = ::stayInGrid
                    }.focusGroup().onPreviewKeyEvent { event ->
                        if (event.key == Key.Back && onBack != null) return@onPreviewKeyEvent backToList(event, backArmed, onBack)
                        // Toward the panel from the posters' edge: back to the chosen section, like Back, not up to the
                        // tabs (owner, 8 Dec).
                        if (event.key == towardPanel && onBack != null && event.type == KeyEventType.KeyDown) {
                            val at = titles.indexOfFirst { it.key == focusedKey }
                            val edge = if (panelOnRight) at % PosterColumns == PosterColumns - 1 || at == titles.lastIndex else at % PosterColumns == 0
                            if (at >= 0 && edge && onBack()) return@onPreviewKeyEvent true
                        }
                        val down = event.key == Key.ChannelDown || event.key == Key.PageDown
                        val up = event.key == Key.ChannelUp || event.key == Key.PageUp
                        if (!down && !up) return@onPreviewKeyEvent false
                        val now = android.os.SystemClock.uptimeMillis()
                        if (event.type == KeyEventType.KeyDown && now - lastPage[0] >= 140L) {
                            lastPage[0] = now
                            val from = titles.indexOfFirst { it.key == focusedKey }.coerceAtLeast(0)
                            val page = PosterColumns * 2
                            val to = (from + if (down) page else -page).coerceIn(0, titles.lastIndex)
                            if (to != from) pageTarget = titles[to].key
                        }
                        true
                    },
                    // Free room under the last row, so every row can glide up to the focus height.
                    // The bar's side (the left in Arabic, away from the panel) keeps the wider room.
                    contentPadding = PaddingValues(start = if (panelOnRight) 24.dp else 20.dp, top = 16.dp, end = if (panelOnRight) 20.dp else 24.dp, bottom = maxHeight),
                    horizontalArrangement = Arrangement.spacedBy(columnGap),
                    verticalArrangement = Arrangement.spacedBy(rowGap)
                ) {
                    gridItems(titles, key = { it.key }) { item ->
                        PosterCard(
                            item, favorites.hasFavorite(item),
                            Modifier.graphicsLayer {
                                val info = gridState.layoutInfo
                                val at = info.visibleItemsInfo.firstOrNull { it.key == item.key }
                                alpha = if (at == null) 1f else ((info.viewportSize.height - fade - at.offset.y) / fade).coerceIn(0f, 1f)
                            }.focusRequester(posterFocus.getOrPut(item.key) { FocusRequester() }).then(when (item.key) {
                                pageTarget -> Modifier.focusRequester(pageFocus)
                                restoreKey -> Modifier.focusRequester(restoreFocus)
                                else -> Modifier
                            }),
                            // Its name under it, and how far it was watched as a thin bar along its foot.
                            { focusedKey = item.key }, showTitle = onFocusTitle != null,
                            progress = positions[item.key]?.takeIf { onFocusTitle != null && it.second > 0 }?.let { (it.first.toFloat() / it.second).coerceIn(0f, 1f) }
                        ) { onOpen(item) }
                    }
                }
                // In Arabic the bar and ▲ CH ▼ go to the screen's side, together (owner, 9 Dec: the hint sat on the panel,
                // then the bar was left behind).
                ScrollIndicator(gridState, Modifier.align(if (panelOnRight) Alignment.CenterStart else Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp))
                // ▲ CH ▼ just past the bar, as beside the channel grid, when there is more than one page (owner, 8 Dec).
                if (titles.size > PosterColumns * 2) ChannelKeyHint(if (panelOnRight) Modifier.align(Alignment.CenterStart).offset(x = (-26).dp) else Modifier.align(Alignment.CenterEnd).offset(x = 26.dp))
            }
        }
    }
}

/** A title's own page: poster, name, genre, where it was left, and Play / Resume / favourite. */
@Composable
private fun TitleDetails(
    loadInfo: suspend (Channel) -> TitleInfo?,
    item: Channel, kind: ChannelKind, titles: List<Channel>, state: TvState,
    onPlay: (Long) -> Unit, onFavorite: () -> Unit, onOpen: (Channel) -> Unit, onClose: () -> Unit
) {
    BackHandler { onClose() }
    // The provider's genre and story, asked for now (an Xtream film); the page shows without them first.
    var info by remember(item.key) { mutableStateOf<TitleInfo?>(null) }
    LaunchedEffect(item.key) { info = loadInfo(item) }
    val saved = state.positions[item.key]
    val starred = state.favorites.hasFavorite(item)
    val primary = remember(item.key) { FocusRequester() }
    LaunchedEffect(item.key) {
        repeat(30) {
            if (runCatching { primary.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }
    // The film's other parts ("Rocky", "Rocky II"...), then titles of the same genre.
    // The title itself is never among them, not even a second copy of it the provider lists elsewhere (owner, 8 Dec).
    fun same(other: Channel) = other.key == item.key || other.name.trim().equals(item.name.trim(), ignoreCase = true)
    val parts = remember(item.key, titles) { MovieGenres.parts(item, titles) }
    val more = remember(item.key, titles, parts) {
        val genre = MovieGenres.of(item)
        val skip = parts.mapTo(HashSet()) { it.key }
        titles.asSequence().filter {
            !same(it) && it.key !in skip && (if (genre != null) MovieGenres.of(it) == genre else it.group == item.group)
        }.take(24).toList()
    }
    // The page eases in when a title opens.
    val enter = remember(item.key) { Animatable(0f) }
    LaunchedEffect(item.key) { enter.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
    // The whole screen is used: the title's column (poster, name, story, buttons) and beside it its
    // other parts and similar titles, a grid of posters under their own headings.
    Row(Modifier.fillMaxSize().graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 48f }) {
        TitleColumn(item, titlePills(item, info, t(if (kind == ChannelKind.Movie) "Movie" else "Series")), info?.plot) {
            if (saved != null) {
                TimeLeft(saved)
                PageButton("▶\uFE0E  " + t("Resume"), main = true, Modifier.focusRequester(primary)) { onPlay(saved.first) }
                PageButton("↺  " + t("Start over")) { onPlay(0L) }
            } else {
                PageButton("▶\uFE0E  " + t("Play"), main = true, Modifier.focusRequester(primary)) { onPlay(0L) }
            }
            PageButton("★  " + t(if (starred) "Remove from favorites" else "Add to favorites")) { onFavorite() }
        }
        Spacer(Modifier.width(28.dp))
        // Its other parts first, the rest right after them with no gap, in the posters' own grid: whole rows only,
        // the scroll bar and ▲ CH ▼ as on the Movies page (owner, 8 Dec: rows cut at the top, names left over them).
        val others = remember(parts, more) { parts + more }
        if (others.isNotEmpty()) Box(Modifier.weight(1f).fillMaxHeight()) {
            PosterGrid(others, "page:" + item.key, state.favorites, state.positions, restoreKey = null, onRestored = {}, idleHeading = "Similar", onOpen = onOpen)
        }
    }
}

/**
 * The column on a title's page: the poster with the name and what it is beside it, the story,
 * then [actions] (Play, Resume, favourite; a series' seasons), on a faint flat card.
 */
@Composable
private fun TitleColumn(item: Channel, pills: List<String>, plot: String?, actions: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.width(300.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(White.copy(alpha = .05f))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row {
            Box(
                Modifier.width(100.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp))
                    .border(1.dp, White.copy(alpha = .12f), RoundedCornerShape(10.dp))
            ) {
                ChannelLogo(
                    item.name, item.logo, Modifier.fillMaxSize(), fontSize = 18.sp, corner = 10.dp,
                    contentScale = ContentScale.Crop, face = { PosterFace(item.name) }
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, color = White, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Content))
                Spacer(Modifier.height(6.dp))
                Text(pills.joinToString("  ·  "), color = Muted, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
        plot?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(12.dp))
            // It gives way when the buttons need the room (Resume, Start over, time left), so they
            // never fall off the bottom of the screen.
            Text(it, Modifier.weight(1f, fill = false), color = White.copy(alpha = .75f), fontSize = 13.sp, lineHeight = 19.sp, maxLines = 6, overflow = TextOverflow.Ellipsis,
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Content))
        }
        Spacer(Modifier.height(8.dp))
        actions()
    }
}

/** A wide button of a title's column, named in words; focused, it takes the viewer's focus colour. */
@Composable
private fun PageButton(label: String, main: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier.padding(top = 8.dp).fillMaxWidth().height(42.dp).clip(CircleShape)
            .background(if (focused) FocusBrush else SolidColor(White.copy(alpha = if (main) .16f else .07f)))
            .border(1.dp, White.copy(alpha = if (focused) .5f else .12f), CircleShape)
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (focused) OnFocus else White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** How much of a title is left: a thin bar in the progress colour and the time. */
@Composable
private fun TimeLeft(saved: Pair<Long, Long>) {
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        val done = (saved.first.toFloat() / saved.second.coerceAtLeast(1L)).coerceIn(0f, 1f)
        Box(Modifier.width(110.dp).height(4.dp).clip(CircleShape).background(White.copy(alpha = .2f))) {
            Box(Modifier.fillMaxWidth(done).fillMaxHeight().clip(CircleShape).background(Accent))
        }
        Spacer(Modifier.width(10.dp))
        Text("${formatTime((saved.second - saved.first).coerceAtLeast(0L))} ${t("left")}", color = Muted, fontSize = 13.sp, maxLines = 1)
    }
}

/** A heading over part of a title page's grid ("Other parts", "Similar"). */
@Composable
private fun GridHeading(label: String) {
    Text(label, color = White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
}

/**
 * A series' page, as on Apple TV: the poster and Play / Resume above, then the seasons and a row
 * of episodes that slides sideways. The episodes of an Xtream series are asked for only now.
 */
@Composable
private fun SeriesDetails(
    show: Channel, state: TvState, model: MainViewModel,
    onPlay: (Channel, Long, List<Channel>) -> Unit, onFavorite: () -> Unit, onClose: () -> Unit
) {
    BackHandler { onClose() }
    var seasons by remember(show.key) { mutableStateOf<List<Season>?>(null) }
    var failed by remember(show.key) { mutableStateOf<String?>(null) }
    var attempt by remember(show.key) { mutableStateOf(0) }
    LaunchedEffect(show.key, attempt) {
        failed = null
        try {
            seasons = model.seasons(show)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = e.message ?: "Unable to load episodes"
        }
    }
    val all = seasons.orEmpty()
    // All the episodes in order, through every season: the player goes to the previous or next one.
    fun episodes(): List<Channel> = all.flatMap { it.episodes }.map { Shows.playable(show, it) }
    // Known once the seasons came (the same answer from the server carries it).
    val showInfo = remember(show.key, seasons) { if (seasons == null) null else model.showInfo(show) }
    var seasonIndex by remember(show.key) { mutableStateOf(0) }
    val season = all.getOrNull(seasonIndex.coerceIn(0, (all.size - 1).coerceAtLeast(0)))
    val primary = remember(show.key) { FocusRequester() }
    val chosenSeason = remember(show.key) { FocusRequester() }
    LaunchedEffect(show.key) {
        repeat(30) {
            if (runCatching { primary.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }
    val starred = state.favorites.hasFavorite(show)
    // Go on where the viewer stopped: the last episode watched, or the one after it once finished.
    val next: Pair<Episode, Long>? = remember(all, state.recentVod, state.positions) {
        Shows.resume(all.flatMap { it.episodes }, { Shows.playable(show, it).key }, state.recentVod, state.positions)
    }
    fun code(e: Episode) = "S${e.season} E${e.number}"
    val enter = remember(show.key) { Animatable(0f) }
    LaunchedEffect(show.key) { enter.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
    // As the film page: the series' column (poster, story, Go on, favourite, its seasons) and beside it
    // the chosen season's episodes, a grid that fills the rest of the screen.
    Row(Modifier.fillMaxSize().graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 48f }) {
        val pills = titlePills(show, showInfo, t("Series")) +
            listOfNotNull(all.size.takeIf { it > 0 }?.let { "$it ${t(if (it == 1) "season" else "seasons")}" })
        TitleColumn(show, pills, showInfo?.plot) {
            when {
                next != null -> {
                    val (episode, start) = next
                    PageButton("▶\uFE0E  " + (if (start > 0L) t("Resume") else t("Play")) + " " + code(episode), main = true, Modifier.focusRequester(primary)) {
                        onPlay(Shows.playable(show, episode), start, episodes())
                    }
                }
                failed != null -> PageButton("↻  " + t("Try again"), main = true, Modifier.focusRequester(primary)) { attempt++ }
            }
            PageButton(
                "★  " + t(if (starred) "Remove from favorites" else "Add to favorites"),
                modifier = if (next == null && failed == null) Modifier.focusRequester(primary) else Modifier
            ) { onFavorite() }
            // The seasons, one under the other: moving onto one shows its episodes at once.
            if (all.size > 1) {
                Spacer(Modifier.height(14.dp))
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(all, key = { _, s -> s.number }) { index, s ->
                        SeasonChip(
                            "${t("Season")} ${s.number}  ·  ${s.episodes.size}", index == seasonIndex,
                            Modifier.fillMaxWidth().then(if (index == seasonIndex) Modifier.focusRequester(chosenSeason) else Modifier)
                        ) { seasonIndex = index }
                    }
                }
            }
        }
        Spacer(Modifier.width(28.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            when {
                failed != null -> Text(t(failed ?: ""), color = Color(0xFFFF8A80), fontSize = 16.sp, maxLines = 2)
                seasons == null -> Text(t("Loading episodes…"), color = Muted, fontSize = 16.sp)
                season == null -> Text(t("No episodes yet"), color = Muted, fontSize = 16.sp)
                else -> {
                    GridHeading("${t("Season")} ${season.number}  ·  ${season.episodes.size}")
                    key(seasonIndex) {
                        EpisodeGrid(season.episodes) { episode, modifier, onFocus ->
                            val playable = Shows.playable(show, episode)
                            val saved = state.positions[playable.key]
                            EpisodeCard(
                                episode, show.logo,
                                saved?.let { (it.first.toFloat() / it.second.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                                modifier, onFocus
                            ) {
                                val start = saved?.takeIf { it.first < it.second * 0.95 }?.first ?: 0L
                                onPlay(playable, start, episodes())
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Episodes a row, and whole rows in view. */
private const val EpisodeColumns = 3
private const val EpisodeRows = 3

/**
 * A season's episodes: whole rows only, names included, with the scroll bar and ▲ CH ▼ as on the posters
 * (owner, 8 Dec: nothing said there were more below, and the last names were cut). CH turns a page.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun EpisodeGrid(episodes: List<Episode>, card: @Composable (Episode, Modifier, () -> Unit) -> Unit) {
    val gridState = rememberLazyGridState()
    var focusedId by remember { mutableStateOf<String?>(null) }
    GlideToFocus(gridState) { focusedId }
    val requesters = remember { HashMap<String, FocusRequester>() }
    val scope = rememberCoroutineScope()
    val lastPage = remember { longArrayOf(0L) }
    fun page(direction: Int) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastPage[0] < 140L) return
        lastPage[0] = now
        val from = episodes.indexOfFirst { it.id == focusedId }.coerceAtLeast(0)
        val to = (from + direction * EpisodeColumns * EpisodeRows).coerceIn(0, episodes.lastIndex)
        if (to == from) return
        scope.launch {
            if (episodes.size > EpisodeColumns * EpisodeRows)
                gridState.scrollToItem(minOf(to - to % EpisodeColumns - EpisodeColumns, lastTopIndex(gridState, EpisodeColumns)).coerceAtLeast(0))
            withFrameNanos { }
            runCatching { requesters[episodes[to].id]?.requestFocus() }
        }
    }
    // Coming in from the series' column: the row the glide keeps, so nothing slides.
    fun inView(): FocusRequester {
        val shown = gridState.layoutInfo.visibleItemsInfo.filter { it.offset.y >= 0 }
        val row = if (gridState.firstVisibleItemIndex > 0) shown.map { it.row }.distinct().getOrNull(1) else shown.firstOrNull()?.row
        return requesters[shown.firstOrNull { it.row == row }?.key as? String] ?: FocusRequester.Default
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The cards are sized from the room so the rows fit it exactly; the name's line is 24 dp, 8 dp under the picture.
        val room = maxHeight
        val edge = 10.dp
        val nameRoom = 32.dp
        val cardWidth = minOf(((room - edge * 2 - 16.dp * (EpisodeRows - 1)) / EpisodeRows - nameRoom) * (16f / 9f),
            (maxWidth - 10.dp - 34.dp - 20.dp * (EpisodeColumns - 1)) / EpisodeColumns)
        val rowGap = ((room - edge * 2 - (cardWidth * (9f / 16f) + nameRoom) * EpisodeRows) / (EpisodeRows - 1)).coerceAtLeast(16.dp)
        LazyVerticalGrid(
            columns = GridCells.Fixed(EpisodeColumns),
            state = gridState,
            modifier = Modifier.fillMaxSize().focusProperties {
                enter = { direction ->
                    if (direction == FocusDirection.Left || direction == FocusDirection.Right) inView()
                    else focusedId?.let { requesters[it] } ?: FocusRequester.Default
                }
            }.focusGroup().onPreviewKeyEvent { event ->
                val direction = when (event.key) {
                    Key.ChannelDown, Key.PageDown -> 1
                    Key.ChannelUp, Key.PageUp -> -1
                    else -> return@onPreviewKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) page(direction)
                true
            },
            contentPadding = PaddingValues(start = 10.dp, top = edge, end = 34.dp, bottom = room),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(rowGap)
        ) {
            gridItems(episodes, key = { it.id }) { episode ->
                Box(contentAlignment = Alignment.TopCenter) {
                    card(episode, Modifier.width(cardWidth).focusRequester(requesters.getOrPut(episode.id) { FocusRequester() })) { focusedId = episode.id }
                }
            }
        }
        if (episodes.size > EpisodeColumns * EpisodeRows) {
            ScrollIndicator(gridState, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp, horizontal = 12.dp))
            ChannelKeyHint(Modifier.align(Alignment.CenterEnd).offset(x = 14.dp))
        }
    }
}

/** The pills under a title's name: its kind, year, rating, and its genres (else its category). */
@Composable
private fun titlePills(item: Channel, info: TitleInfo?, kindLabel: String): List<String> {
    val year = info?.year?.takeIf { it > 0 } ?: item.year.takeIf { it > 0 }
    val rating = info?.rating?.takeIf { it > 0f } ?: item.rating.takeIf { it > 0f }
    val genres = info?.genres.orEmpty().ifEmpty { listOf(t(item.group.ifBlank { "Other" })) }.take(2)
    return listOfNotNull(kindLabel, year?.toString(), rating?.let { "★ " + String.format(java.util.Locale.US, "%.1f", it) }) + genres
}

@Composable
private fun SeasonChip(label: String, chosen: Boolean, modifier: Modifier = Modifier, onChoose: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier.clip(CircleShape)
            .background(if (focused) FocusBrush else SolidColor(White.copy(alpha = if (chosen) .16f else .06f)))
            .border(1.dp, White.copy(alpha = if (focused) .5f else if (chosen) .3f else .1f), CircleShape)
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onChoose() }
            .clickable { onChoose() }
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (focused) OnFocus else White, fontSize = 16.sp, fontWeight = if (chosen || focused) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

/** An episode: its picture (16:9) with how much was watched, then its number, name and length. */
@Composable
private fun EpisodeCard(episode: Episode, fallback: String?, progress: Float?, modifier: Modifier, onFocus: () -> Unit = {}, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1f, spring(dampingRatio = .7f, stiffness = 380f), label = "episodeScale")
    Column(
        modifier.zIndex(if (focused) 1f else 0f).scale(scale).onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .shadow(if (focused) 20.dp else 0.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(White.copy(alpha = .06f))
                // As on the posters: no white frame, the focused one stands out by size and shadow.
                .border(1.dp, White.copy(alpha = if (focused) .16f else .07f), RoundedCornerShape(10.dp))
        ) {
            AsyncImage(model = episode.image ?: fallback, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (progress != null) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(White.copy(alpha = .25f))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Accent))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val title = episode.title.ifBlank { "${t("Episode")} ${episode.number}" }
        Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            // The name keeps its own direction, so a Latin one reads "1 · Name", number first.
            Text("${episode.number} · $title", color = if (focused) White else White.copy(alpha = .9f), fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Content))
            if (episode.seconds > 0) Text("  " + formatTime(episode.seconds * 1000L), color = Muted, fontSize = 12.sp, maxLines = 1)
        }
    }
}

/**
 * A film or series without a picture (owner, 8 Dec): a colour of its own, its name in the middle, one line
 * under the other when long, and a small line under it.
 */
@Composable
private fun PosterFace(name: String) {
    val title = remember(name) { posterTitle(name) }
    val colours = ActivePalette.current.posters
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.verticalGradient(colours[title.hashCode().ushr(1) % colours.size])).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Smaller on a narrow poster, and for a word too long to fit the width whole.
        val longest = title.split(' ', '\n').maxOf { it.length }.coerceAtLeast(1)
        val size = minOf(maxWidth.value / 7f, maxWidth.value * 1.7f / longest).coerceIn(10f, 20f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = White, fontSize = size.sp, lineHeight = (size * 1.4f).sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 5, overflow = TextOverflow.Ellipsis,
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Content))
            Spacer(Modifier.height(10.dp))
            Box(Modifier.width(28.dp).height(2.dp).background(White.copy(alpha = .55f)))
        }
    }
}

/** Poster-shaped card with the title underneath, for movies and series. */
@Composable
private fun PosterCard(
    channel: Channel, favorite: Boolean, modifier: Modifier = Modifier, onFocus: () -> Unit = {},
    /** The name under the poster; the grid names the focused title above itself instead. */
    showTitle: Boolean = true,
    /** How much was watched (0 to 1): a thin bar along the bottom of the poster. */
    progress: Float? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.14f else 1f, spring(dampingRatio = .7f, stiffness = 380f), label = "posterScale")
    Column(
        modifier.zIndex(if (focused) 1f else 0f).scale(scale).onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                // A light shadow under every poster, deeper under the focused one, as on the channel tiles (owner, 8 Dec).
                .shadow(if (focused) 24.dp else 4.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                // No white frame: as on the channel tiles, the focused poster is picked out by its
                // size and its shadow.
                .border(1.dp, White.copy(alpha = if (focused) .16f else .07f), RoundedCornerShape(12.dp))
        ) {
            ChannelLogo(
                channel.name, channel.logo, Modifier.fillMaxSize(), fontSize = 26.sp, corner = 12.dp,
                contentScale = ContentScale.Crop, face = { PosterFace(channel.name) }
            )
            if (favorite) Text("★", Modifier.align(Alignment.TopEnd).padding(6.dp), color = White, fontSize = 15.sp)
            if (progress != null) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(White.copy(alpha = .25f))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Accent))
                }
            }
        }
        if (showTitle) {
            Spacer(Modifier.height(7.dp))
            val lines = remember(channel.name) { posterTitle(channel.name).split('\n') }
            // One name takes up to two lines; of two names each keeps its own line.
            // Every line in the middle under its poster (owner, 11 Dec).
            for (line in lines) Text(line, Modifier.fillMaxWidth(), color = if (focused) White else White.copy(alpha = .78f), fontSize = 14.sp,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center,
                style = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                maxLines = 3 - lines.size, minLines = 3 - lines.size, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
        }
    }
}

/** First screen of a fresh install: the wordmark and the three ways to add a playlist. */
@Composable
private fun WelcomeScreen(
    loading: Boolean, name: String?, error: String?, onAdd: () -> Unit, onXtream: () -> Unit,
    onImport: (Uri) -> Unit, onError: (String) -> Unit
) {
    val context = LocalContext.current
    // The file is read by the view model, off the main thread: a large one froze the screen here.
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImport(uri)
    }
    val first = remember { FocusRequester() }
    // Again when a playlist failed and the cards are back.
    LaunchedEffect(loading) {
        if (!loading) repeat(20) {
            if (runCatching { first.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }
    Box(Modifier.fillMaxSize().drawBehind { Backdrops.drawOpening(this) }, contentAlignment = Alignment.Center) {
        // While the first playlist loads, the opening's look with its name (owner, 26 Dec): the cards stayed there, dead, over a small "Loading…".
        if (loading) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val fill = remember { Animatable(0f) }
            LaunchedEffect(Unit) { fill.animateTo(.9f, tween(12000, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
            Image(painterResource(ActivePalette.current.wordmark), contentDescription = "galsa TV", modifier = Modifier.height(88.dp))
            Spacer(Modifier.height(24.dp))
            LoadingLine(fill)
            Spacer(Modifier.height(24.dp))
            if (name != null) Text(name, Modifier.padding(horizontal = 48.dp), color = White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(t("Loading…"), color = Muted, fontSize = 15.sp)
        } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(ActivePalette.current.wordmark), contentDescription = "galsa TV", modifier = Modifier.height(88.dp))
            Spacer(Modifier.height(26.dp))
            Text(t("Welcome"), color = White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(t("Choose how to add your playlist. You can change it any time in Settings."),
                color = Muted, fontSize = 17.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(30.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                WelcomeCard("M3U link", "Paste the address of an M3U or M3U8 playlist", Modifier.focusRequester(first)) { onAdd() }
                WelcomeCard("Xtream login", "Sign in with a server, username and password") { onXtream() }
                WelcomeCard("Import file", "Pick an M3U file stored on this TV") {
                    try {
                        filePicker.launch(PlaylistFileTypes)
                    } catch (_: ActivityNotFoundException) {
                        onError("No file picker is available on this TV. Use M3U link or Xtream login instead.")
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                if (error != null) t(error) else " ", color = Color(0xFFFF8B7B), fontSize = 16.sp, textAlign = TextAlign.Center, maxLines = 2
            )
        }
    }
}

@Composable
private fun WelcomeCard(title: String, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    val scale by animateFloatAsState(if (pressed) .97f else if (focused) 1.06f else 1f, spring(dampingRatio = .75f, stiffness = 400f), label = "welcomeCardScale")
    Column(
        modifier.width(230.dp).height(128.dp).scale(scale).clip(RoundedCornerShape(22.dp))
            .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(White.copy(alpha = .07f)))
            .border(1.dp, White.copy(alpha = if (focused) .5f else .10f), RoundedCornerShape(22.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = press)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(t(title), color = if (focused) OnFocus else White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Text(t(description), color = if (focused) OnFocus.copy(alpha = .8f) else White.copy(alpha = .6f), fontSize = 14.sp, lineHeight = 19.sp, maxLines = 3)
    }
}

/**
 * Apple TV feel: the page glides under the focus instead of the focus walking down the screen.
 * The focused row is brought to one fixed height (the second row when three rows fit, else the
 * first), so only the first and last rows of a list move the focus itself.
 */
@Composable
private fun GlideToFocus(gridState: LazyGridState, lastRowAtBottom: Boolean = true, focused: () -> String?) {
    // Read here, not by the grid around it: a move then works out this alone again, not the whole grid (owner, 22 Dec:
    // it stuttered with Down held).
    val focusedKey = focused()
    val lastGlide = remember { longArrayOf(0L) }
    LaunchedEffect(focusedKey) {
        val key = focusedKey ?: return@LaunchedEffect
        // A single press eases in and out and stops. With an arrow held, each step's glide used to
        // speed up and slow down again, so the grid shook; now each step glides at a steady speed
        // for just as long as the gap to the next one, and the steps join into one smooth scroll,
        // like a mouse wheel on a web page.
        val now = android.os.SystemClock.uptimeMillis()
        val gap = now - lastGlide[0]
        lastGlide[0] = now
        val glide: androidx.compose.animation.core.AnimationSpec<Float> =
            if (gap < 250L) tween(gap.toInt().coerceIn(60, 220), easing = androidx.compose.animation.core.LinearEasing)
            else tween(320, easing = FastOutSlowInEasing)
        repeat(3) {
            val info = gridState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return@LaunchedEffect
            val stride = item.size.height + info.mainAxisItemSpacing
            // A list that fits in view never moves (owner, 7 Dec: 10 channels slid up over empty room).
            val columns = info.visibleItemsInfo.count { it.row == info.visibleItemsInfo.first().row }.coerceAtLeast(1)
            val rows = (info.viewportSize.height - info.beforeContentPadding + info.mainAxisItemSpacing) / stride
            if (info.totalItemsCount <= columns * rows) return@LaunchedEffect
            val pivot = if (info.viewportSize.height >= stride * 3) 1 else 0
            // Never past the last row (owner, 7 Dec): near the end the last row stays at the bottom and the
            // focus walks down, instead of the rows sliding up over empty room.
            // Search's grid mixes headings, tiles and posters, so rows cannot be counted: it has no free room under its
            // last row and stops there by itself (owner, 9 Dec: Left on its last row made it jump).
            val lastTop = if (!lastRowAtBottom) Int.MAX_VALUE / 2 else ((info.totalItemsCount + columns - 1) / columns - rows).coerceAtLeast(0)
            val delta = (item.offset.y - maxOf(pivot, item.row - lastTop) * stride).toFloat()
            if (kotlin.math.abs(delta) < 1f) return@LaunchedEffect
            try {
                gridState.animateScrollBy(delta, glide)
                return@LaunchedEffect
            } catch (e: CancellationException) {
                // The built-in "keep the focus visible" scroll took over; try again on the next frame.
                ensureActive()
                withFrameNanos { }
            }
        }
    }
}

/**
 * Up and Down stay inside a grid of tiles or posters: from its first row, or from a row not drawn yet when hurrying, the
 * focus fell on the tabs beside it (owner, 22 Dec: Search went to Settings; the same as in Settings' pages before).
 */
@OptIn(ExperimentalComposeUiApi::class)
private fun stayInGrid(direction: FocusDirection): FocusRequester =
    if (direction == FocusDirection.Up || direction == FocusDirection.Down) FocusRequester.Cancel else FocusRequester.Default

/** Runs [block] when the focused item changes; it reads the change itself, so the grid around it is not worked out again. */
@Composable
private fun OnFocusMove(focused: () -> String?, block: (String?) -> Unit) {
    val now = focused()
    LaunchedEffect(now) { block(now) }
}

/**
 * The tile the focus goes on to when those in [gone] leave the list: the first one left after [at], else the last one
 * before it; null when none is left.
 */
internal fun nextAfter(keys: List<String>, at: String?, gone: Set<String>): String? {
    val from = if (at == null) 0 else keys.indexOf(at).coerceAtLeast(0)
    return keys.drop(from).firstOrNull { it !in gone } ?: keys.take(from).lastOrNull { it !in gone }
}

/** The first item of the last full screen of a grid: CH never turns past it, so the last row stays at the bottom. */
private fun lastTopIndex(state: LazyGridState, columns: Int): Int {
    val info = state.layoutInfo
    val first = info.visibleItemsInfo.firstOrNull() ?: return Int.MAX_VALUE
    val stride = first.size.height + info.mainAxisItemSpacing
    val rows = ((info.viewportSize.height - info.beforeContentPadding + info.mainAxisItemSpacing) / stride).coerceAtLeast(1)
    return ((info.totalItemsCount + columns - 1) / columns - rows).coerceAtLeast(0) * columns
}

/**
 * A held arrow moves the list one row in the same key press that moves the focus, so both change in one frame:
 * the green row stays in the middle and the row between the two is never drawn (owner, 15 Dec: a second green
 * row showed). The focus then lands as usual and [CentreFocus] only corrects what is left. Going down, the list
 * waits until the focused row has reached the middle.
 */
internal fun stepHeld(state: LazyListState, key: Any?, down: Boolean) {
    val info = state.layoutInfo
    val rows = info.visibleItemsInfo
    val row = rows.firstOrNull { it.key == key } ?: return
    val next = rows.firstOrNull { it.index == row.index + if (down) 1 else -1 } ?: return
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
    val centre = row.offset + row.size / 2
    if (down && centre < middle - 1) return
    state.dispatchRawDelta((next.offset + next.size / 2 - centre).toFloat())
}

/** True while an arrow is held down a side list: the rows then do not grow (owner, 15 Dec: a second green frame showed). */
private var heldArrow by mutableStateOf(false)

/**
 * Keeps the focused row of a side list in the middle while moving through it, so the eyes stay
 * in one place and the rows coming next are in view. At the ends the list stops and the focus
 * moves on. [key] is the focused row's item key.
 */
@Composable
internal fun CentreFocus(state: LazyListState, key: Any?) {
    // The row focused before: going down, the list never moves down to centre a row still above the
    // middle (the entries over it came back into view); the focus walks down until it reaches the middle.
    val last = remember(state) { arrayOfNulls<Any>(1) }
    val lastMove = remember(state) { longArrayOf(0L) }
    LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        val now = android.os.SystemClock.uptimeMillis()
        val snap = ListPace.snap(now, lastMove[0])
        lastMove[0] = now
        heldArrow = snap
        repeat(4) { attempt ->
            // A held arrow moves the list in the same frame as the focus: waiting a frame left the green row one row off.
            if (!snap || attempt > 0) withFrameNanos { }
            val info = state.layoutInfo
            val row = info.visibleItemsInfo.firstOrNull { it.key == key } ?: if (snap && attempt == 0) return@repeat else return@LaunchedEffect
            val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
            // Compared where both are now: opening a region changes the list above them.
            val before = info.visibleItemsInfo.firstOrNull { it.key == last[0] }
            val down = before != null && before.index < row.index
            last[0] = key
            if (down && row.offset + row.size / 2 < middle) return@LaunchedEffect
            try {
                val delta = (row.offset + row.size / 2 - middle).toFloat()
                // A held arrow snaps: a new animation on every key made the rows and the focus drift apart.
                if (snap) state.scrollBy(delta) else state.animateScrollBy(delta, tween(120))
                return@LaunchedEffect
            } catch (e: CancellationException) {
                // The built-in "keep the focus visible" scroll took over; try again on the next frame.
                ensureActive()
            }
        }
    }
    // The rows grow again once the arrow rests.
    LaunchedEffect(key) { delay(250); heldArrow = false }
}

/**
 * Only the rows wholly in view are drawn at the list's bottom (owner, 7 Dec, picked from three): a row cut
 * there showed half its letters. Not at the top: the list moves a few dp to centre a row, and the first
 * row (Favourites) vanished at once. While the list moves the cut row shows too, and fades once it rests
 * (owner, 23 Dec: it vanished half way out, as if it fell).
 */
@Composable
private fun Modifier.wholeRows(state: LazyListState): Modifier {
    // Read only while drawing: the list itself is not worked out again for it.
    val moving = remember(state) { Animatable(0f) }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collectLatest { moving.animateTo(if (it) 1f else 0f, tween(if (it) 60 else 200)) }
    }
    return drawWithContent {
        val info = state.layoutInfo
        val rows = info.visibleItemsInfo
        val bottom = ((rows.lastOrNull { it.offset + it.size <= info.viewportEndOffset }?.let { it.offset + it.size } ?: info.viewportEndOffset) - info.viewportStartOffset).toFloat()
        clipRect(bottom = bottom) { this@drawWithContent.drawContent() }
        if (moving.value > 0f && bottom < size.height) {
            val canvas = drawContext.canvas
            canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, bottom, size.width, size.height), androidx.compose.ui.graphics.Paint().apply { alpha = moving.value })
            clipRect(top = bottom) { this@drawWithContent.drawContent() }
            canvas.restore()
        }
    }
}

/** The rows an open region shows at once: an odd number, so the focused one is in the exact middle. */
internal const val OpenRows = 9

/** The height of a row, in pixels, for [OpenRows] of them with [gap] between to fill [room]. */
internal fun rowToFit(room: Int, gap: Int): Int = ((room + gap) / OpenRows - gap).coerceAtLeast(1)

/** After the player closes, puts focus back on the channel that was opened. */
@Composable
private fun RestoreFocus(restoreKey: String?, found: Boolean, target: FocusRequester, onRestored: () -> Unit, landed: () -> Boolean = { true }) {
    LaunchedEffect(restoreKey) {
        if (restoreKey == null) return@LaunchedEffect
        // Not while the PIN card is up: its own window takes the request, and the focus was lost when it closed.
        snapshotFlow { CardUp.shown }.first { !it }
        if (found) {
            // Asked again until the tile really has the focus: while the side panel's options still hold it
            // (they let no focus out while open), a request is quietly turned down (owner, 8 Dec: it ended on the tabs).
            repeat(60) {
                val asked = runCatching { target.requestFocus() }.isSuccess
                withFrameNanos { }
                if (asked && landed()) { onRestored(); return@LaunchedEffect }
            }
        }
        onRestored()
    }
}

/**
 * The first tile in view when the grid opens back from channel [index]: its row second from the top, as the glide
 * would put it, but never past the last [rows] rows (owner, 12 Dec: near the end the grid opened over empty room,
 * then slid back). A list that fits in view, or no tile, starts at the top.
 */
internal fun restoreStartIndex(index: Int, size: Int, columns: Int, rows: Int = 5): Int {
    if (index < 0 || size <= columns * rows) return 0
    val lastTop = ((size + columns - 1) / columns - rows).coerceAtLeast(0)
    return ((index / columns - 1).coerceAtLeast(0)).coerceAtMost(lastTop) * columns
}

/** How many tiles fit in a row of the channel grid, as last measured (a grid shown again starts from it). */
private object GridColumns { var last = 4 }

/**
 * The channel grid's drawing edge: its block, to the last pixel. Rows crossing that line slide
 * across it and are cut there, as at the top, instead of vanishing a sliver early; at rest the next
 * row stays wholly under it, so exactly the rows in the block show, none of them cut (owner, 12 Dec:
 * twenty tiles, no half row peeking at the TV's edge; the 12 dp strip first taken off cut the last
 * row's foot, and the tiles' own light shadow needs no more room than the block's 8 dp).
 */
private val GridClip = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ChannelGrid(
    channels: List<Channel>, title: String, favorites: Set<String>, model: MainViewModel,
    restoreKey: String? = null, onRestored: () -> Unit = {}, onOptions: (Channel) -> Unit = {},
    /** Back from a tile: to the side list's chosen entry, when there is one to go to (true). */
    onBack: (() -> Boolean)? = null,
    /** Opens a tile; by default it plays with this grid's channels as the side list. */
    onOpen: ((Channel) -> Unit)? = null,
    /** Arranging Favourites: OK lifts the focused tile ([onLift]); Back or Done ends it ([onArrangeDone]). */
    arranging: Boolean = false,
    /** The favourite being carried; [onLifted] gets the new order on OK, or null on Back. */
    liftKey: String? = null,
    onLift: (String) -> Unit = {},
    onLifted: (List<String>?) -> Unit = {},
    onArrangeDone: () -> Unit = {},
    /** Select several: the marked tiles (null when not marking); OK marks or unmarks, Back goes to the panel's rows, and from there ends it (owner, 29 Dec). */
    selected: Set<String>? = null, onToggleSelect: (String) -> Unit = {}, onSelectDone: () -> Unit = {}
) {
    if (channels.isEmpty()) {
        EmptyState(title, t("No channels yet"), "Add a playlist or choose another group.", "Add a playlist", { model.selectTab("Settings") })
        return
    }
    // Every list opens at its top: the grid used to keep the place of the list shown before it,
    // so Favourites could open half-way down with its first rows out of sight.
    key(title) {
    val restoreIndex = remember(channels, restoreKey) { if (restoreKey == null) -1 else channels.indexOfFirst { it.key == restoreKey } }
    // Back from a channel, the grid opens with that tile's row already where the glide would put it
    // (the second row), so nothing slides after the screen is shown.
    val startRow = restoreStartIndex(restoreIndex, channels.size, GridColumns.last)
    val topRoom = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.roundToPx() }
    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = startRow, initialFirstVisibleItemScrollOffset = if (startRow > 0) topRoom else 0)
    val restoreFocus = remember { FocusRequester() }
    val restoredIn = remember { booleanArrayOf(false) }
    RestoreFocus(restoreKey, restoreIndex >= 0, restoreFocus, onRestored) { restoredIn[0] }
    var focusedKey by remember { mutableStateOf<String?>(null) }
    GlideToFocus(gridState) { focusedKey }
    // Where the focused tile is in the list. It is nearly always in view, and those few are looked at first: going through
    // the whole list at every step got heavier the further down it was.
    fun focusedIndex(): Int = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == focusedKey }?.index
        ?.takeIf { channels.getOrNull(it)?.key == focusedKey } ?: channels.indexOfFirst { it.key == focusedKey }
    // Channels that share one logo (one channel in several languages or regions) are labelled with
    // what tells them apart; every other tile stays clean.
    // Tiles read the names without the provider's decoration and its category's repeated lead words.
    val language = LocalAppLanguage.current
    // Worked out once per list away from the screen's thread (seconds for a big list on a TV) and kept
    // on disk (TileNameCache), so a list seen before, even before the app was closed, shows its final
    // tiles at once; only a new list shows the provider's names first, then the clean ones and labels.
    val context = LocalContext.current
    val print = remember(channels, language) { TileNameCache.fingerprint(channels, language) }
    fun asMaps(entry: TileNameCache.Entry?): Triple<Map<String, String>, Map<String, String>, Map<String, String>> {
        if (entry == null || entry.names.size != channels.size) return Triple(emptyMap(), emptyMap(), emptyMap())
        fun map(values: Array<String>) = HashMap<String, String>().also { out ->
            for (i in channels.indices) if (values[i].isNotEmpty()) out[channels[i].key] = values[i]
        }
        return Triple(map(entry.names), map(entry.labels), map(entry.badges))
    }
    var clean by remember(print) { mutableStateOf(asMaps(TileNameCache.peek(print))) }
    LaunchedEffect(print) {
        if (TileNameCache.peek(print) != null) return@LaunchedEffect
        // A list only passed through (another section chosen at once) starts nothing; one left half-way stops its
        // work at the next group (owner, 8 Dec: the work of a list left behind kept the app from answering).
        kotlinx.coroutines.delay(200)
        val list = channels
        val entry = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val found = tileNames(list, language) { ensureActive() }
            ensureActive()
            val named = list.map { it.copy(name = found[it.key] ?: it.name) }
            val labels = distinguishingLabels(named)
            ensureActive()
            val badges = qualityBadges(named)
            TileNameCache.Entry(
                Array(list.size) { found[list[it].key] ?: "" },
                Array(list.size) { labels[list[it].key] ?: "" },
                Array(list.size) { badges[list[it].key] ?: "" }
            )
        }
        clean = asMaps(entry)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            TileNameCache.save(java.io.File(context.cacheDir, "tile-names"), print, entry)
        }
    }
    val names = clean.first
    val marks = clean.second
    val qualities = clean.third
    // CH+ / CH− (or Page up / down) jump five rows at a time, a whole page of 20 (owner, 8 Dec). A held
    // key repeats at a calm, fixed pace, so it speeds through the list without piling up work.
    val tileFocus = remember { HashMap<String, FocusRequester>() }
    SideEffect { NumberJump.list = channels; NumberJump.title = title }
    val pageScope = rememberCoroutineScope()
    val lastPage = remember { longArrayOf(0L) }
    fun page(direction: Int) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastPage[0] < 140L) return
        lastPage[0] = now
        val visible = gridState.layoutInfo.visibleItemsInfo
        val columns = visible.firstOrNull()?.let { first -> visible.count { it.row == first.row } }?.coerceAtLeast(1) ?: 4
        val from = focusedIndex().coerceAtLeast(0)
        val to = (from + direction * columns * 5).coerceIn(0, channels.lastIndex)
        if (to == from) return
        pageScope.launch {
            // A list that fits in view (20 or fewer) stays still: only the focus moves (owner, 7 Dec).
            if (channels.size > columns * 5) gridState.scrollToItem(minOf(to - to % columns - columns, lastTopIndex(gridState, columns)).coerceAtLeast(0))
            withFrameNanos { }
            runCatching { tileFocus[channels[to].key]?.requestFocus() }
        }
    }
    // A held down / up arrow used to outrun the rows being drawn, and the focus fell on whatever
    // tile was nearest, often in the last column. The system still moves the focus (so the grid
    // glides as before), but a held arrow steps at a calm pace, and a landing in another column
    // is put back on the tile right below / above.
    val lastStep = remember { longArrayOf(0L) }
    val expected = remember { arrayOfNulls<String>(1) }
    OnFocusMove({ focusedKey }) { now ->
        val shown = gridState.layoutInfo.visibleItemsInfo
        shown.firstOrNull()?.let { first -> GridColumns.last = shown.count { it.row == first.row }.coerceAtLeast(1) }
        val want = expected[0] ?: return@OnFocusMove
        expected[0] = null
        // Only right after the arrow, so a later left / right press is never pulled back.
        if (now != want && android.os.SystemClock.uptimeMillis() - lastStep[0] < 500L) runCatching { tileFocus[want]?.requestFocus() }
    }
    fun arrow(direction: Int, held: Boolean): Boolean {
        val now = android.os.SystemClock.uptimeMillis()
        if (held && now - lastStep[0] < 120L) return true
        lastStep[0] = now
        val visible = gridState.layoutInfo.visibleItemsInfo
        val columns = visible.firstOrNull()?.let { first -> visible.count { it.row == first.row } }?.coerceAtLeast(1) ?: return false
        val from = focusedIndex()
        var to = from + direction * columns
        // From a row above a shorter last row, down lands on the last tile.
        if (from >= 0 && to > channels.lastIndex && from / columns < channels.lastIndex / columns) to = channels.lastIndex
        expected[0] = if (from >= 0 && to in channels.indices) channels[to].key else null
        return false
    }
    val backArmed = remember { booleanArrayOf(false) }
    // The favourite lifted for moving takes the focus (the options it was chosen from have gone).
    LaunchedEffect(liftKey) {
        if (liftKey == null) return@LaunchedEffect
        repeat(10) { withFrameNanos { }; if (runCatching { tileFocus[liftKey]?.requestFocus() }.isSuccess) return@LaunchedEffect }
    }
    // While a favourite is moved, the grid shows the order as it is being made.
    var liftOrder by remember(liftKey) { mutableStateOf(if (liftKey != null) channels.map { it.key } else null) }
    // The order before the lift: each step shows the carried favourite moved from its place there to the new one.
    val liftBase = remember(liftKey) { liftOrder }
    val shownChannels = remember(liftOrder, channels) {
        liftOrder?.let { keys -> val byKey = channels.associateBy { it.key }; keys.mapNotNull { byKey[it] } } ?: channels
    }
    // Coming in from the side list, the focus lands on the first tile in view (owner, 7 Dec), not on the
    // one level with the list's row: that one sat low and the grid slid its first row away.
    fun firstInView(): FocusRequester {
        val info = gridState.layoutInfo
        val shown = info.visibleItemsInfo.filter { it.offset.y >= 0 }
        val first = shown.firstOrNull() ?: return FocusRequester.Default
        // Scrolled down, the glide keeps the focused row second from the top: landing on the first row slid the
        // grid a row on every way in from the list (owner, 7 Dec). The tile already in that place is taken.
        val stride = first.size.height + info.mainAxisItemSpacing
        val target = if (gridState.firstVisibleItemIndex > 0) shown.minWithOrNull(compareBy({ kotlin.math.abs(it.offset.y - stride) }, { it.index })) ?: first else first
        return tileFocus[target.key as? String] ?: FocusRequester.Default
    }
    // Only coming in sideways (from the side list) goes to the first tile; coming back any other way (the
    // player closed) keeps the tile last focused (owner, 7 Dec: Back from a channel landed on the first tile).
    val towardList = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
    BoxWithConstraints(Modifier.fillMaxSize().focusProperties {
        enter = { direction ->
            // Marking several, back from the panel's rows to the tile left.
            if (selected == null && (direction == FocusDirection.Left || direction == FocusDirection.Right)) firstInView()
            else focusedKey?.let { tileFocus[it] } ?: FocusRequester.Default
        }
        exit = ::stayInGrid
    }.focusGroup().onPreviewKeyEvent { event ->
        // Marking several: OK marks or unmarks the focused tile, Back goes to the panel's rows (owner, 19 and 29 Dec).
        if (selected != null) {
            val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
            if (ok) { if (event.type == KeyEventType.KeyUp) focusedKey?.let(onToggleSelect); return@onPreviewKeyEvent true }
            if (event.key == Key.Back) { if (event.type == KeyEventType.KeyUp) onSelectDone(); return@onPreviewKeyEvent true }
        }
        // Arranging, nothing carried yet: OK lifts the focused favourite, Back ends arranging (owner, 7 Dec).
        if (arranging && liftKey == null) {
            val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
            if (ok) { if (event.type == KeyEventType.KeyUp) focusedKey?.let(onLift); return@onPreviewKeyEvent true }
            if (event.key == Key.Back) { if (event.type == KeyEventType.KeyUp) onArrangeDone(); return@onPreviewKeyEvent true }
        }
        // Moving a favourite: the arrows carry it, OK puts it there, Back leaves the order as it was.
        if (liftKey != null) {
            val keys = liftOrder ?: return@onPreviewKeyEvent true
            val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
            // Placed on the key's release, so its release does not also open the channel.
            if (event.type == KeyEventType.KeyUp) {
                if (ok) onLifted(keys) else if (event.key == Key.Back) onLifted(null)
                return@onPreviewKeyEvent true
            }
            val at = keys.indexOf(liftKey)
            val columns = GridColumns.last
            val step = when (event.key) {
                towardList -> -1
                Key.DirectionLeft, Key.DirectionRight -> 1
                Key.DirectionUp -> -columns
                Key.DirectionDown -> columns
                else -> 0
            }
            val to = (at + step).coerceIn(0, keys.lastIndex)
            val from = liftBase?.indexOf(liftKey) ?: -1
            if (at >= 0 && from >= 0 && to != at) {
                // The grid keeps its first tile in view by key: when that tile moved away, the whole grid jumped a
                // row and the carried channel went out of sight (owner, 7 Dec). The grid stays where it was instead.
                val keepIndex = gridState.firstVisibleItemIndex
                val keepOffset = gridState.firstVisibleItemScrollOffset
                liftOrder = liftBase!!.withMoved(from, to)
                pageScope.launch {
                    gridState.scrollToItem(keepIndex, keepOffset)
                    withFrameNanos { }
                    runCatching { tileFocus[liftKey]?.requestFocus() }
                    val info = gridState.layoutInfo
                    val seen = info.visibleItemsInfo.firstOrNull { it.key == liftKey }
                    if (seen == null || seen.offset.y < 0 || seen.offset.y + seen.size.height > info.viewportSize.height - info.beforeContentPadding)
                        gridState.animateScrollToItem((to - to % columns - columns).coerceAtLeast(0))
                }
            }
            return@onPreviewKeyEvent true
        }
        if (event.key == Key.Back && onBack != null) return@onPreviewKeyEvent backToList(event, backArmed, onBack)
        // Toward the side list from the first column: back to the chosen entry, like Back, not to whatever
        // row sits level with the tile (or the tabs, from the top row) (owner, 7 Dec).
        // While arranging the panel holds Done instead of the list: the focus simply goes there.
        if (event.key == towardList && onBack != null && !arranging && selected == null && event.type == KeyEventType.KeyDown) {
            val at = focusedIndex()
            val columns = GridColumns.last
            val edge = at >= 0 && at % columns == 0
            if (edge && onBack()) return@onPreviewKeyEvent true
        }
        if (event.key == Key.DirectionDown || event.key == Key.DirectionUp) {
            return@onPreviewKeyEvent event.type == KeyEventType.KeyDown &&
                arrow(if (event.key == Key.DirectionDown) 1 else -1, event.nativeKeyEvent.repeatCount > 0)
        }
        val direction = when (event.key) {
            Key.ChannelDown, Key.PageDown -> 1
            Key.ChannelUp, Key.PageUp -> -1
            else -> 0
        }
        val code = event.nativeKeyEvent.keyCode
        val digit = when (code) {
            in android.view.KeyEvent.KEYCODE_0..android.view.KeyEvent.KEYCODE_9 -> '0' + (code - android.view.KeyEvent.KEYCODE_0)
            in android.view.KeyEvent.KEYCODE_NUMPAD_0..android.view.KeyEvent.KEYCODE_NUMPAD_9 -> '0' + (code - android.view.KeyEvent.KEYCODE_NUMPAD_0)
            else -> null
        }
        when {
            // The remote's digits start "Go to number" with that digit.
            digit != null -> { if (event.type == KeyEventType.KeyDown) NumberJump.started = digit.toString(); true }
            direction == 0 -> false
            else -> { if (event.type == KeyEventType.KeyDown) page(direction); true }
        }
    }) {
        // The grid reaches past the screen's bottom edge (48 dp under the block), so the last row's shadow is never cut
        // in view: it showed as a hard line on light backdrops, still did with 24 dp (owner, 11 Dec).
        val under = with(LocalDensity.current) { 56.dp.roundToPx() }
        // A row scrolled out above is not drawn: its tiles' shadows showed as a faint line over the first row (owner, 7 Dec).
        // Rows under the block are cut by the grid's clip instead (see GridClip), so they slide across its edge.
        val outside by remember { derivedStateOf {
            val info = gridState.layoutInfo
            info.visibleItemsInfo.filter { it.offset.y + it.size.height <= info.viewportStartOffset }.mapTo(HashSet()) { it.key }
        } }
        // While arranging, the focused tile (or the one carried) wiggles, saying it can be moved (owner, 7 Dec).
        val wiggle = if (arranging) rememberInfiniteTransition(label = "wiggle").animateFloat(-1.6f, 1.6f,
            infiniteRepeatable(tween(140), RepeatMode.Reverse), label = "wiggle") else null
        LazyVerticalGrid(
            // One tile size everywhere (Live TV, Favourites, Search): four across beside the Live TV
            // lists; a wider grid fits more tiles of the same size instead of stretching them.
            columns = GridCells.FixedSize(112.dp),
            state = gridState,
            modifier = Modifier.fillMaxSize().clip(GridClip).layout { measurable, constraints ->
                val height = constraints.maxHeight + under
                val grid = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(grid.width, constraints.maxHeight) { grid.place(0, 0) }
            },
            // Room around the grid so the enlarged, focused tile is never cut off.
            // The free room under the last row lets every row glide up to the focus height.
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, bottom = maxHeight, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            gridItems(shownChannels, key = { it.key }) { channel ->
                // The favourite being carried is lifted: larger and above the others (no frame: it wiggles).
                val lifted = channel.key == liftKey
                // Only the tile left and the one reached are drawn anew at a step, not every tile in view.
                val isFocused by remember(channel.key) { derivedStateOf { focusedKey == channel.key } }
                val wiggling = wiggle != null && (lifted || isFocused)
                // The focused (or carried) tile above its neighbours, its tick above it (owner, 19 Dec: the tick hid behind).
                Box(Modifier.zIndex(if (lifted) 2f else if (isFocused) 1f else 0f)) {
                ChannelCard(channel, names[channel.key] ?: channel.name, favorites.hasFavorite(channel), marks[channel.key], qualities[channel.key], channels.size > 100, { onOptions(channel) }, Modifier.fillMaxWidth().height(72.dp).graphicsLayer { alpha = if (channel.key in outside) 0f else 1f }
                    .then(if (lifted) Modifier.zIndex(2f).scale(1.08f) else Modifier)
                    .then(if (wiggling) Modifier.graphicsLayer { rotationZ = wiggle.value } else Modifier).focusRequester(tileFocus.getOrPut(channel.key) { FocusRequester() }).then(if (channel.key == restoreKey) Modifier.focusRequester(restoreFocus).onFocusChanged { restoredIn[0] = it.hasFocus } else Modifier), onFocus = { focusedKey = channel.key }, onClick = { if (onOpen != null) onOpen(channel) else model.select(channel, channels, title) }, ring = wiggle == null, marking = selected != null)
                // A marked tile: a green tick in its corner (Select several).
                if (selected != null && channel.key in selected) SelectedTick(Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).zIndex(2f))
                }
            }
        }
        // A thin, faint bar 22 dp past the last column (the left in Arabic) shows where in the list you are.
        val columns = ((maxWidth - 36.dp + 16.dp) / 128.dp).toInt().coerceAtLeast(1)
        val barAt = (columns * 128).dp + 22.dp
        ScrollIndicator(gridState, Modifier.align(Alignment.CenterStart).offset(x = barAt).fillMaxHeight().padding(vertical = 12.dp))
        // ▲ CH ▼, quiet, just past the middle of the bar (owner, 7 Dec): CH turns the grid five rows (a page) at a time.
        // Only when the list does not fit in view (more than 5 rows; owner, 7 Dec).
        if (channels.size > columns * 5) {
            ChannelKeyHint(Modifier.align(Alignment.CenterStart).offset(x = barAt + 3.dp + 14.dp - 12.dp))
        }
    }
    }
}

/** ▲ CH ▼ stacked, 24 dp wide, in the muted grey of quiet hints; the arrows about as wide as "CH". */
@Composable
private fun ChannelKeyHint(modifier: Modifier = Modifier) {
    val tint = Muted.copy(alpha = .7f)
    Column(modifier.width(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(12.dp, 8.dp)) {
            drawPath(Path().apply { moveTo(0f, size.height); lineTo(size.width, size.height); lineTo(size.width / 2f, 0f); close() }, tint)
        }
        // The word's own line room above and below is left out, so the arrows sit close to it.
        Spacer(Modifier.height(2.dp))
        Text("CH", Modifier.height(8.dp).wrapContentHeight(unbounded = true), color = tint, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Canvas(Modifier.size(12.dp, 8.dp)) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2f, size.height); close() }, tint)
        }
    }
}

@Composable
private fun ChannelCard(channel: Channel, name: String, favorite: Boolean, mark: String?, quality: String?, bigList: Boolean, onLongPress: () -> Unit, modifier: Modifier = Modifier, onFocus: () -> Unit = {}, onClick: () -> Unit, locked: Boolean = false, ring: Boolean = true, marking: Boolean = false, tips: Boolean = true) {
    var focused by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Holding OK: the first repeat of the key opens the options, and its release must not also open the channel.
    val held = remember { booleanArrayOf(false) }
    val (pressed, press) = rememberPress(onClick)
    // A dark or see-through logo gets a soft silver tile instead of the dark one, same shape and size.
    var light by remember(channel.logo) { mutableStateOf(channel.logo?.let { LogoTone.known[it] } == true) }
    // The tile colour the viewer chose for this channel (owner, 15 Dec) wins over the automatic light or dark one.
    val style = TileStyles.map[channel.key]
    val gradient = tileGradient(style)
    val onLight = when { style == "light" -> true; style == "dark" || gradient != null -> false; else -> light }
    // Marking several, the focused tile keeps its size and takes a green frame instead (owner, 19 Dec).
    val scale by animateFloatAsState(if (marking) 1f else if (pressed) 1.07f else if (focused) 1.17f else 1f, spring(dampingRatio = .7f, stiffness = 380f), label = "cardScale")
    Box(
        // The focused tile grows and sits above its neighbours.
        modifier.zIndex(if (focused) 1f else 0f).scale(scale)
            // Every tile sits on the same light shadow, under it only (owner, 30 Dec: all round, it made a dark tile's edges look
            // blurred); focus does not deepen it (owner, 12 Dec: the deepening read as an effect when moving between channels).
            .drawBehind {
                // Only the strip that shows is drawn: a few thin layers, each reaching a little lower. Hardly narrower than the
                // tile: narrower, a dark tile's bottom corners looked cut off (owner's photo, 30 Dec).
                val strip = 24.dp.toPx()
                for (step in 1..10) {
                    val reach = (step * .5f).dp.toPx()
                    drawRoundRect(Color.Black.copy(alpha = .05f), Offset(reach * .12f, size.height - strip),
                        Size(size.width - reach * .24f, strip + reach), androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()))
                }
            }
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.linearGradient(when {
                gradient != null -> if (focused) gradient.map { androidx.compose.ui.graphics.lerp(it, White, .14f) } else gradient
                onLight && focused -> ActivePalette.current.lightTileFocused
                onLight -> ActivePalette.current.lightTile
                focused -> ActivePalette.current.tileFocused
                else -> ActivePalette.current.tile
            }))
            // No white frame. Only the tile whose options are open (long OK) takes the green ring, so it is clear which channel
            // they change (owner, 12 Dec: a ring on every focused tile was not liked); never while arranging Favourites.
            .then(if ((ring && OptionsMark.key == channel.key) || (marking && focused)) Modifier.border(3.dp, FocusBrush, RoundedCornerShape(10.dp))
                else Modifier.border(1.dp, White.copy(alpha = if (onLight) (if (focused) .30f else .18f) else if (focused) .16f else .07f), RoundedCornerShape(10.dp)))
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) {
                    onFocus()
                    // In a long list, first the tip on getting around it quickly.
                    if (tips && !(bigList && Hints.offer(context, "biglist", "So many channels? CH+ / CH− jump 20 at a time, or type the channel number", HintPlace.UnderGrid)))
                        Hints.offer(context, "channel_options", "Hold OK to add the channel to favourites, lock, hide or rename it", HintPlace.UnderGrid)
                }
            }
            .onPreviewKeyEvent { event ->
                val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
                when {
                    !ok -> false
                    // The card opens in its own window and takes the release with it, so start clean on every new press.
                    event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0 -> { held[0] = false; false }
                    event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount > 0 -> {
                        if (!held[0]) { held[0] = true; onLongPress() }
                        true
                    }
                    event.type == KeyEventType.KeyUp && held[0] -> { held[0] = false; true }
                    else -> false
                }
            }
            .clickable(onClick = press),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // A provider's picture shared by a whole group (OSN on every OSN channel) whose label would be cut: the picture
        // goes small into the corner and the label is written large (owner, 8 Dec). Own logos and short labels stay.
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val labelWidth = remember(mark) {
            mark?.let { measurer.measure(sportLabelText(it), androidx.compose.ui.text.TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = GalsaFont)).size.width } ?: 0
        }
        val roomWidth = with(LocalDensity.current) { (maxWidth - 12.dp).toPx() }
        val small = mark != null && !channel.logo.isNullOrBlank() && labelWidth > roomWidth
        if (small) {
            ChannelLogo(
                name, channel.logo, Modifier.align(Alignment.TopStart).padding(start = if (quality != null) 36.dp else 10.dp, top = 8.dp).width(44.dp).height(28.dp),
                fontSize = 12.sp, corner = 4.dp, placeholder = Brush.linearGradient(channelGradient(channel.name)), onNeedsLight = { light = it }
            )
            Box(Modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp, top = 40.dp, bottom = 6.dp)) {
                FittedName(sportLabelText(mark), color = if (onLight) Color(0xFF2A3045) else White, whole = true)
            }
        } else {
        ChannelLogo(
            // Without a logo, a labelled tile's face shows the name its siblings share (the label
            // under it says which one): "ITV1" over "North West", not the same category on every tile.
            if (mark != null) sharedName(name, mark) else name, channel.logo,
            // With a label, the logo is smaller and stands clear of the words under it.
            Modifier.fillMaxSize().padding(
                start = if (mark != null) 12.dp else 8.dp, end = if (mark != null) 12.dp else 8.dp,
                top = if (mark != null) 6.dp else 8.dp, bottom = if (mark != null) 29.dp else 8.dp
            ),
            fontSize = 25.sp, corner = 8.dp,
            placeholder = Brush.linearGradient(channelGradient(channel.name)), logoPadding = 2.dp,
            group = channel.group, compact = mark != null, onNeedsLight = { light = it }
        )
        if (mark != null) SportLabel(mark, onLight, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 6.dp).height(22.dp))
        }
        // The same channel in another quality: a small badge in the corner where reading starts
        // (top left, top right in Arabic), always there (owner, 12 Dec): a small picture moves over for it; the star keeps the other one.
        if (quality != null) QualityBadge(quality, Modifier.align(Alignment.TopStart).padding(top = 6.dp, start = 6.dp))
        if (favorite) FavoriteStar(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 7.dp).size(17.dp))
        }
        // A locked channel: a black veil over the whole tile (the logo shows faintly through it)
        // and the Parental control section's own padlock on its right side; the name under the tile stays clear.
        if (locked) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)))
            Image(rememberVectorPainter(remember { tabIcon("Parental control") }), contentDescription = null,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(24.dp))
        }
    }
}

/** The channel whose options are open (long OK); its tile keeps the green ring meanwhile (owner, 12 Dec). */
private object OptionsMark { var key by mutableStateOf<String?>(null) }

/** The tile colours the viewer chose, by channel key; read by every tile (owner, 15 Dec). */
private object TileStyles { var map by mutableStateOf<Map<String, String>>(emptyMap()) }

/** A favourite's mark: a star engraved into the tile itself, nothing laid over it. */
@Composable
private fun FavoriteStar(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f + size.height * .04f
        val outer = size.width / 2f
        fun star(dx: Float, dy: Float) = Path().apply {
            for (i in 0 until 10) {
                val rr = if (i % 2 == 0) outer else outer * .45f
                val a = Math.toRadians(-90.0 + i * 36.0)
                val x = cx + dx + (rr * kotlin.math.cos(a)).toFloat()
                val y = cy + dy + (rr * kotlin.math.sin(a)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        val lip = 1.dp.toPx()
        drawPath(star(lip, lip), Color.White.copy(alpha = .22f)) // the lower lip catches the light
        drawPath(star(-lip, -lip), Color.Black.copy(alpha = .35f))                   // the upper lip is in shade
        // The cut itself, a shade of the surface it is cut into.
        drawPath(star(0f, 0f), Color.White.copy(alpha = .28f))
    }
}

private fun channelGradient(name: String): List<Color> {
    val faces = ActivePalette.current.faces
    return faces[name.hashCode().ushr(1) % faces.size]
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SearchContent(
    state: TvState, model: MainViewModel, restoreKey: String?, onRestored: () -> Unit, onOptions: (Channel) -> Unit, historyOrder: MutableState<List<String>?>,
    options: CardOptions? = null, onCloseOptions: () -> Unit = {}, pin: PanelPinAsk? = null,
    /** A film or a series found: its own page, not the player (owner, 8 Dec). */
    onOpenTitle: (Channel) -> Unit = {}
) {
    // The TV's own keyboard floats wherever it likes and covers the results, so Search has a
    // keyboard of its own: it stays on one side and the results fill the other.
    // Most channel names are in English, so the keys always open in English; the globe key turns them Arabic.
    var arabicKeys by remember { mutableStateOf(false) }
    val fieldSeen = remember { booleanArrayOf(false) }
    val text = state.searchText
    val q = text.trim()
    val pool = state.channels
    // Before anything is typed, the page shows what was watched lately, so going back to it takes one press.
    val recentNow = state.recent + state.recentVod
    val language = LocalAppLanguage.current
    SideEffect { if (historyOrder.value == null) historyOrder.value = recentNow }
    val kept = historyOrder.value
    // Worked out away from the screen's thread, once typing pauses (owner, 8 Dec: each letter searched the whole
    // list at once and the keys stuck); a new letter cancels the search before it. Channels, films, and one title
    // per series (not one per episode), each kept to a few hundred.
    // Back from a result the page is built anew: it shows what it found before at once, instead of an empty page
    // for a moment while the same search runs again (owner, 20 Dec: the results vanished for a second).
    val same = q.isNotEmpty() && LastSearch.pool === pool && LastSearch.q == q
    var found by remember { mutableStateOf(LastSearch.found?.takeIf { same } ?: SearchFound(emptyList(), emptyList(), emptyList(), "cms")) }
    LaunchedEffect(pool, q, kept) {
        if (same && found === LastSearch.found) return@LaunchedEffect
        if (q.isNotEmpty()) kotlinx.coroutines.delay(300)
        found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val hits = if (q.isEmpty()) {
                // The order of when the page opened; one watched since then comes at the end.
                val shown = if (kept == null) recentNow else kept.filter { it in recentNow } + recentNow.filterNot { it in kept }
                val order = shown.withIndex().associate { it.value to it.index }
                pool.filter { it.key in order }.sortedBy { order[it.key] }
            } else {
                // By name only, symbols ignored, closest first (owner, 9 Dec: "go!" showed a whole category whose name
                // had "go" in it, and the film "Go!" was lost among them).
                val ranked = ArrayList<Pair<Channel, Int>>()
                for (c in pool) { ensureActive(); searchRank(c.name, q)?.let { ranked += c to it } }
                ranked.sortedWith(compareBy<Pair<Channel, Int>>({ it.second }, { it.first.name.length })).map { it.first }
            }
            // Nothing typed: only the latest 8 channels, 4 films and 4 series watched (owner, 12 Dec).
            val channels = hits.filter { it.kind() == ChannelKind.Live }.take(if (q.isEmpty()) 8 else 400)
            val movies = hits.filter { it.kind() == ChannelKind.Movie }.take(if (q.isEmpty()) 4 else 300)
            val series = Shows.of(hits.filter { it.kind() == ChannelKind.Series }).let { if (q.isEmpty()) it else it.sortedWith(searchOrder(q) { s -> s.name }) }.take(if (q.isEmpty()) 4 else 300)
            // The part holding the closest title comes first (owner, 9 Dec: a film named like a channel was lost under the channels).
            val order = if (q.isEmpty()) "cms" else listOf('c' to channels, 'm' to movies, 's' to series)
                .sortedBy { (_, list) -> list.firstOrNull()?.let { searchRank(it.name, q) } ?: Int.MAX_VALUE }
                .map { it.first }.joinToString("")
            // Channels under one logo say what tells them apart, as on Live TV (owner, 2 Jan: a page of the same "BBC ONE").
            // Results come from many categories, so no category's lead words are dropped here: that left "One" under BBC ONE.
            val named = channels.map { it.copy(name = tidyName(it.name, language)) }
            SearchFound(channels, movies, series, order, distinguishingLabels(named), qualityBadges(named))
        }
        LastSearch.pool = pool; LastSearch.q = q; LastSearch.found = found
    }
    val matches = found.channels
    // The search bar is a real text field: OK on it opens the TV keyboard, so voice search and
    // typing or pasting from a phone remote app keep working. The keys below are for the D-pad.
    var editing by remember { mutableStateOf(false) }
    var barFocused by remember { mutableStateOf(false) }
    val barFocus = remember { FocusRequester() }
    val fieldFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val direction = LocalLayoutDirection.current
    val backToBar = remember { booleanArrayOf(false) }
    BackHandler(enabled = editing) { backToBar[0] = true; editing = false }
    LaunchedEffect(editing) {
        if (editing) {
            repeat(20) {
                if (runCatching { fieldFocus.requestFocus() }.isSuccess) return@LaunchedEffect
                withFrameNanos { }
            }
        } else {
            fieldSeen[0] = false
            keyboard?.hide()
            // Finished with Back or the keyboard's search key: focus returns to the search bar.
            if (backToBar[0]) { backToBar[0] = false; runCatching { barFocus.requestFocus() } }
        }
    }
    // Both halves ease in instead of snapping onto the screen.
    // Not after Settings, where the page slides out from behind the panel.
    val sliding = LocalArrival.current
    val appear = remember { Animatable(if (sliding.value < 1f) 1f else 0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(360)) }
    Row(Modifier.fillMaxSize()) {
        // The glass panel (owner, 7 Dec): tabs, the search bar, and quiet letters under it; a channel's
        // options, and their PIN, take their place in the same glass, pushed across (PanelSwap).
        val keptOptions = remember { arrayOfNulls<CardOptions>(1) }
        val keptPin = remember { arrayOfNulls<PanelPinAsk>(1) }
        if (options != null) keptOptions[0] = options
        if (pin != null) keptPin[0] = pin
        GlassPanel(Modifier.width(300.dp).fillMaxHeight()) {
        PanelSwap(if (pin != null) 3 else if (options != null) 1 else 0, Modifier.weight(1f)) { face ->
        if (face == 3) keptPin[0]?.let { PanelPin(it) }
        else if (face == 1) keptOptions[0]?.let { PanelOptions(it, onCloseOptions) }
        else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxWidth().graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 24f }) {
                Row(
                    Modifier.fillMaxWidth().height(48.dp).clip(CircleShape)
                        .background(if (barFocused || editing) FocusBrush else SolidColor(Glass.copy(alpha = .72f)))
                        .border(1.dp, White.copy(alpha = if (barFocused || editing) .5f else .14f), CircleShape)
                        .focusRequester(barFocus)
                        .onFocusChanged { barFocused = it.isFocused }
                        .clickable { editing = true }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (editing) {
                        // The field keeps what is typed itself: waiting for it to come back from the model, the TV's own keyboard lost
                        // its letters (owner, 30 Dec: nothing showed while typing).
                        var typed by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(text, androidx.compose.ui.text.TextRange(text.length))) }
                        BasicTextField(
                            value = typed, onValueChange = { typed = it; model.setSearchText(it.text) }, singleLine = true,
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (typed.text.isEmpty()) Text(t("Search channels"), color = OnFocus.copy(alpha = .75f), fontSize = 18.sp, maxLines = 1)
                                    inner()
                                }
                            },
                            textStyle = androidx.compose.ui.text.TextStyle(color = OnFocus, fontSize = 18.sp, fontFamily = GalsaFont),
                            cursorBrush = SolidColor(OnFocus),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { backToBar[0] = true; editing = false }),
                            // Back while the TV's keyboard is up ends typing at once: the keyboard took it to close itself, and the letters
                            // below came back only at a second Back.
                            modifier = Modifier.weight(1f).onPreInterceptKeyBeforeSoftKeyboard { event ->
                                if (event.key != Key.Back) false
                                else { if (event.type == KeyEventType.KeyUp) { backToBar[0] = true; editing = false }; true }
                            }.focusRequester(fieldFocus)
                                // Leaving the field with the D-pad ends typing; the keys below take over.
                                .onFocusChanged { field ->
                                    if (field.isFocused) fieldSeen[0] = true
                                    else if (fieldSeen[0] && editing) { fieldSeen[0] = false; editing = false }
                                }
                        )
                    } else {
                        Text(
                            if (text.isEmpty()) t("Search channels") else text, Modifier.weight(1f),
                            color = (if (barFocused) OnFocus else White).copy(alpha = if (text.isEmpty()) (if (barFocused) .85f else .6f) else 1f), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                // The TV keyboard and these keys never show together: while the TV keyboard is up
                // (typing in the search bar), the in-app keys step aside, and come back after.
                Box {
                androidx.compose.animation.AnimatedVisibility(visible = editing, enter = fadeIn(tween(220)), exit = fadeOut(tween(140))) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                            Text(t("Back"), Modifier.border(1.dp, White.copy(alpha = .4f), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp, vertical = 2.dp), color = White, fontSize = 15.sp, maxLines = 1)
                            Text(t("when you are done"), color = White.copy(alpha = .75f), fontSize = 15.sp, maxLines = 1)
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(visible = !editing, enter = fadeIn(tween(220)), exit = fadeOut(tween(140))) {
                    // Quiet letters right on the glass, no boxes; only the key in focus gets a white one.
                    Column(Modifier.fillMaxWidth()) {
                        val keys = if (arabicKeys) "ابتثجحخدذرزسشصضطظعغفقكلمنهويءةىأإؤئآ" else "abcdefghijklmnopqrstuvwxyz0123456789"
                        for (row in keys.chunked(6)) {
                            Row(Modifier.fillMaxWidth()) {
                                for (key in row) {
                                    SearchKey(key.toString(), Modifier.weight(1f)) { model.setSearchText(text + key) }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SearchKey("space", Modifier.weight(2f), outlined = true) { if (text.isNotEmpty()) model.setSearchText("$text ") }
                            SearchKey("⌫", Modifier.weight(1f), outlined = true) { model.setSearchText(text.dropLast(1)) }
                            SearchKey("✕", Modifier.weight(1f), outlined = true) { model.setSearchText("") }
                            SearchKey(GlobeKey, Modifier.weight(2f), outlined = true) { arabicKeys = !arabicKeys }
                        }
                        Spacer(Modifier.height(8.dp))
                        TvKeyboardButton { editing = true }
                    }
                }
                }
            }
        }
        }
        }
        Spacer(Modifier.width(18.dp))
        // The results as big as Live TV's tiles, grown from the screen's edge toward the panel (owner, 8 Dec).
        val outerEdge = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 0f else 1f
        Column(Modifier.weight(1f).fillMaxHeight().slidesOut(LocalArrival.current, outerEdge == 0f).graphicsLayer {
            alpha = appear.value; translationY = (1f - appear.value) * 24f
            scaleX = 1.06f; scaleY = scaleX; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(outerEdge, .5f)
        }) {
            // Channels as tiles, then films and series as posters of a middle size, each under its own heading (owner, 8 Dec).
            val total = found.channels.size + found.movies.size + found.series.size
            // Nothing yet: said once in the middle of the empty room, not small in its corner (owner, 12 Dec).
            if (total == 0) Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(White.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
                    Image(rememberVectorPainter(remember { tabIcon("Search") }), contentDescription = null, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(if (q.isNotEmpty()) "0 ${t("results")}" else t("Start typing to search"), color = White.copy(alpha = .9f), fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            // A new search starts at the top.
            else key(q) { SearchResults(found, state, restoreKey, onRestored, onOptions, onOpenTitle) { channel ->
                    // The player's side list is then the channel's own section in the chosen grouping
                    // (its country, language, genre or category), not the search results.
                    val live = Memo.of("live", state.channels) { state.channels.filter { it.kind() == ChannelKind.Live } }
                    val mode = GroupMode.of(state.groupMode)
                    val home = Memo.of("sections", live, mode, state.language) { channelSections(live, mode, state.language) }
                        .firstOrNull { section -> section.channels.any { it.key == channel.key } }
                    if (home != null) model.select(channel, home.channels, home.title) else model.select(channel, matches, "Search results")
                } }
        }
    }
}

/** The last search's results, kept while a result plays, so the page comes back with them already there. */
private object LastSearch { var pool: List<Channel>? = null; var q = ""; var found: SearchFound? = null }

/** What a search found: live channels, films, and one title per series; [order] of the parts ("c", "m", "s"). */
private class SearchFound(
    val channels: List<Channel>, val movies: List<Channel>, val series: List<Channel>, val order: String,
    val labels: Map<String, String> = emptyMap(), val badges: Map<String, String> = emptyMap()
)

/**
 * Search's results in one grid of 20 parts: a channel tile takes 5 (four a row, as on Live TV), a poster 4 (five a
 * row, smaller than on the Movies page); "Live TV", "Movies" and "Series" headings span the row.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SearchResults(
    found: SearchFound, state: TvState, restoreKey: String?, onRestored: () -> Unit, onOptions: (Channel) -> Unit,
    onOpenTitle: (Channel) -> Unit, onPlay: (Channel) -> Unit
) {
    val language = LocalAppLanguage.current
    val all = remember(found) { found.channels + found.movies + found.series }
    val restoreIndex = remember(all, restoreKey) { if (restoreKey == null) -1 else all.indexOfFirst { it.key == restoreKey } }
    val restoreFocus = remember { FocusRequester() }
    // Asked again until the result has the focus, as on Live TV: the panel's PIN lets none out while it is there.
    val restoredIn = remember { booleanArrayOf(false) }
    RestoreFocus(restoreKey, restoreIndex >= 0, restoreFocus, onRestored) { restoredIn[0] }
    // Back from a result (owner, 20 Dec): the grid opens with that result's row in view, one row above it, so the
    // focus can land on it; a result further down was never laid out, and the focus ended elsewhere.
    val startIndex = remember(found, restoreKey) {
        var at = 0
        for (part in found.order) {
            val list = when (part) { 'c' -> found.channels; 'm' -> found.movies; else -> found.series }
            if (list.isEmpty()) continue
            at += 1 // the part's heading
            val i = list.indexOfFirst { it.key == restoreKey }
            if (i >= 0) return@remember (at + i - if (part == 'c') 4 else 5).coerceAtLeast(0)
            at += list.size
        }
        0
    }
    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = startIndex)
    var focusedKey by remember { mutableStateOf<String?>(null) }
    GlideToFocus(gridState, lastRowAtBottom = false) { focusedKey }
    // Coming in sideways from the keyboard the focus lands on the row the glide keeps (the first row of results, or the
    // second once the grid is scrolled), on the panel's side, so the results no longer slide up (owner, 10 Dec; the same
    // as Live TV and Movies). Headings carry no requester, so only tiles and posters count.
    val requesters = remember { HashMap<String, FocusRequester>() }
    fun requesterOf(key: Any) = (key as? String)?.let { requesters[it] }
    fun inView(): FocusRequester {
        val shown = gridState.layoutInfo.visibleItemsInfo.filter { it.offset.y >= 0 && requesterOf(it.key) != null }
        val rows = shown.map { it.row }.distinct()
        val row = if (gridState.firstVisibleItemIndex > 0) rows.getOrNull(1) ?: rows.firstOrNull() else rows.firstOrNull()
        val inRow = shown.filter { it.row == row }
        // The grid follows the app's direction, so the row's first item is the one beside the panel in both.
        val target = inRow.firstOrNull()
        return target?.let { requesterOf(it.key) } ?: FocusRequester.Default
    }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(20), state = gridState,
            modifier = Modifier.fillMaxSize().padding(end = 22.dp).focusProperties {
                enter = { direction ->
                    if (direction == FocusDirection.Left || direction == FocusDirection.Right) inView()
                    else focusedKey?.let { requesters[it] } ?: FocusRequester.Default
                }
                exit = ::stayInGrid
            }.focusGroup(),
            contentPadding = PaddingValues(start = 8.dp, top = 6.dp, end = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            fun heading(label: String) = item(span = { GridItemSpan(maxLineSpan) }) {
                Text(t(label), color = Muted, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
            }
            // The grid glides to the focused item by its key in the grid ("c:", "m:", "s:" + the channel's key).
            fun Modifier.tracked(channel: Channel, part: String) = focusRequester(requesters.getOrPut(part + channel.key) { FocusRequester() })
                .then(if (channel.key == restoreKey) Modifier.focusRequester(restoreFocus).onFocusChanged { restoredIn[0] = it.hasFocus } else Modifier)
                .onFocusChanged { if (it.hasFocus) focusedKey = part + channel.key }
            for (part in found.order) when (part) {
            'c' -> if (found.channels.isNotEmpty()) {
                heading("Live TV")
                gridItems(found.channels, key = { "c:" + it.key }, span = { GridItemSpan(5) }) { channel ->
                    ChannelCard(channel, tidyName(channel.name, language), state.favorites.hasFavorite(channel), found.labels[channel.key], found.badges[channel.key], false,
                        { onOptions(channel) }, Modifier.fillMaxWidth().height(72.dp).tracked(channel, "c:"), onClick = { onPlay(channel) })
                }
            }
            'm' -> if (found.movies.isNotEmpty()) {
                heading("Movies")
                gridItems(found.movies, key = { "m:" + it.key }, span = { GridItemSpan(4) }) { movie ->
                    PosterCard(movie, state.favorites.hasFavorite(movie), Modifier.tracked(movie, "m:")) { onOpenTitle(movie) }
                }
            }
            's' -> if (found.series.isNotEmpty()) {
                heading("Series")
                gridItems(found.series, key = { "s:" + it.key }, span = { GridItemSpan(4) }) { show ->
                    PosterCard(show, state.favorites.hasFavorite(show), Modifier.tracked(show, "s:")) { onOpenTitle(show) }
                }
            }
            }
        }
        ScrollIndicator(gridState, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp))
    }
}

/** One key of the in-app search keyboard: a plain letter that fills with the focus colour. */
@Composable
private fun SearchKey(label: String, modifier: Modifier = Modifier, outlined: Boolean = false, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    val scale by animateFloatAsState(if (pressed) .92f else if (focused) 1.12f else 1f, spring(dampingRatio = .7f, stiffness = 480f), label = "searchKeyScale")
    Box(
        modifier.height(if (outlined) 40.dp else 41.dp).zIndex(if (focused) 1f else 0f).scale(scale).clip(RoundedCornerShape(9.dp))
            .background(if (pressed) PressBrush else if (focused) SolidColor(Color(0xFFF2F2F5)) else SolidColor(Color.Transparent))
            .border(1.dp, White.copy(alpha = if (focused) 0f else if (outlined) .12f else 0f), RoundedCornerShape(9.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = press),
        contentAlignment = Alignment.Center
    ) {
        val ink = if (focused) Color(0xFF141416) else White.copy(alpha = .72f)
        if (label == GlobeKey) Globe(ink, Modifier.size(20.dp))
        else Text(t(label), color = ink, fontSize = if (outlined) 15.sp else 19.sp,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

/** Under the letters: the TV's own keyboard, as OK on the search bar opens it. Low and quiet, a pale frame in focus instead of the keys' white (owner's pick, 30 Dec). */
@Composable
private fun TvKeyboardButton(onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val ink = White.copy(alpha = if (focused) 1f else .65f)
    val shape = RoundedCornerShape(9.dp)
    Row(
        Modifier.fillMaxWidth().height(27.dp).clip(shape).background(White.copy(alpha = if (focused) .12f else 0f))
            .border(1.dp, White.copy(alpha = if (focused) .72f else .16f), shape)
            .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(18.dp, 13.dp)) {
            val line = 1.2.dp.toPx()
            drawRoundRect(ink, Offset(line / 2f, line / 2f), Size(size.width - line, size.height - line), androidx.compose.ui.geometry.CornerRadius(2.5.dp.toPx()), style = Stroke(line))
            for (x in listOf(.25f, .42f, .58f, .75f)) drawCircle(ink, line * .6f, Offset(size.width * x, size.height * .36f))
            drawLine(ink, Offset(size.width * .34f, size.height * .68f), Offset(size.width * .66f, size.height * .68f), line)
        }
        Text(t("TV keyboard"), color = ink, fontSize = 14.sp, maxLines = 1)
    }
}

/** The key that switches the search letters between English and Arabic, shown as a globe like a phone's. */
private const val GlobeKey = "globe"

@Composable
private fun Globe(tint: Color, modifier: Modifier) {
    Canvas(modifier) {
        val line = Stroke(1.6.dp.toPx())
        val r = size.minDimension / 2f - line.width
        drawCircle(tint, r, style = line)
        drawOval(tint, topLeft = Offset(center.x - r * .45f, center.y - r), size = Size(r * .9f, r * 2f), style = line)
        drawLine(tint, Offset(center.x - r, center.y), Offset(center.x + r, center.y), line.width)
        drawLine(tint, Offset(center.x, center.y - r), Offset(center.x, center.y + r), line.width)
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun SettingsContent(
    state: TvState, model: MainViewModel, section: String, onSection: (String) -> Unit,
    onConfirm: (ConfirmRequest) -> Unit, onEditPlaylist: (String, PlaylistEntry) -> Unit, onEntry: (String) -> Unit,
    pageOpenState: MutableState<Boolean>, detailsState: MutableState<String?>, lastEdit: MutableState<String?>, lastEntry: MutableState<String?>,
    pin: PanelPinAsk? = null, pinDone: Boolean = false, leaving: Boolean = false, onLeft: () -> Unit = {}
) {
    val context = LocalContext.current
    // The sections as a list in the middle. Moving over them opens nothing: a section opens its
    // own page only when OK is pressed on it, and Back brings the list back on that section.
    val sections = listOf("Playlist", "TV guide", "Sleep timer", "Language", "Parental control", "Backgrounds", "About")
    // One focus target per row that never changes, so opening a section does not rebuild its row.
    val rows = remember { sections.associateWith { FocusRequester() } }
    val pageScope = rememberCoroutineScope()
    var pageOpen by pageOpenState
    // Another section closes the playlist's open Edit (owner, 10 Dec: it was still open on coming back).
    if (section != "Playlist") SideEffect { detailsState.value = null }
    val pageFocus = remember { FocusRequester() }
    // The page's first option: asked by itself, the page gave the focus to its left-most one, in Arabic the last ("Edit").
    val firstOption = remember { FocusRequester() }
    fun enterPage() { if (runCatching { firstOption.requestFocus() }.isFailure) runCatching { pageFocus.requestFocus() } }
    DisposableEffect(pin == null) { TabSide.enter = if (pin == null) ({ enterPage() }) else null; onDispose { TabSide.enter = null } }
    BackHandler(enabled = pageOpen) {
        pageOpen = false
        pageScope.launch { withFrameNanos { }; runCatching { rows.getValue(section).requestFocus() } }
    }
    val values = mapOf(
        "Playlist" to (state.playlists.firstOrNull { it.url == state.playlistUrl }?.name ?: ""),
        "TV guide" to t(if (state.programs.isNotEmpty()) "Set" else "Not set"),
        "Sleep timer" to sleepLabel(state.sleepAt),
        "Language" to (AppLanguages.firstOrNull { it.first == state.language }?.second ?: ""),
        "Parental control" to t(if (state.pinSet) "Set" else "Not set"),
        "Backgrounds" to t(Backdrops.names[Backdrops.chosen])
    )
    // Layout A (owner, 7 Dec): the sections and their values in the glass panel; the section under
    // the remote shows its page beside it. OK (or the side arrow) goes into the page; Back returns to its row.
    // The PIN pushed into the panel (owner, 19 Dec); once answered or left, the focus goes back where it was asked from.
    val keptPin = remember { arrayOfNulls<PanelPinAsk>(1) }
    if (pin != null) keptPin[0] = pin
    val askedFromPage = remember { booleanArrayOf(false) }
    var hadPin by remember { mutableStateOf(false) }
    if (pin != null && !hadPin) SideEffect { askedFromPage[0] = pageOpen; hadPin = true }
    LaunchedEffect(pin == null) {
        if (pin == null && hadPin) {
            hadPin = false
            // One frame: a page that moves the focus itself (the hidden channels shown) does it after this.
            withFrameNanos { }
            if (askedFromPage[0]) enterPage() else runCatching { rows.getValue(section).requestFocus() }
            // Once the panel has swapped back, again if the page did not get it (owner, 21 Dec: the focus went up).
            delay(360)
            if (askedFromPage[0] && !pageOpen) enterPage()
        }
    }
    // Opened from the tabs, the page slides out from behind the panel, once (owner, 25 Dec); drawn first, then moved, so it does not stutter.
    val tabs = LocalTabs.current
    val slide = remember { Animatable(if (tabs != null && android.os.SystemClock.uptimeMillis() - tabs.move.at < 700) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (slide.value < 1f) { repeat(3) { withFrameNanos { } }; slide.animateTo(1f, tween(320, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
    }
    // Back behind the panel the same way, a little quicker; the next page is built only after it, so nothing stutters.
    LaunchedEffect(leaving) { if (leaving) { slide.animateTo(0f, tween(160)); onLeft() } }
    // What the option under the remote does, at the foot of the page (owner, 25 Dec).
    val help = remember(section) { mutableStateOf<String?>(null) }
    fun Modifier.explains(text: String) = onFocusChanged { if (it.hasFocus) help.value = text else if (help.value == text) help.value = null }
    Row(Modifier.fillMaxSize().settingsLayer { slide.value }) {
        GlassPanel(Modifier.width(300.dp).fillMaxHeight()) {
            PanelSwap(if (pin != null) 3 else if (pinDone) 4 else 0, Modifier.weight(1f)) { face ->
            if (face == 3) keptPin[0]?.let { PanelPin(it) } else if (face == 4) PinChanged() else
            Column(Modifier.weight(1f).fillMaxWidth().focusProperties { enter = { rows[section] ?: FocusRequester.Default } }.focusGroup()
                .verticalScroll(rememberScrollState())) {
                sections.forEach { item ->
                    FocusRow(
                        item, values[item] ?: "", item == section,
                        modifier = Modifier.focusRequester(rows.getValue(item)), onFocus = { if (item != section) onSection(item) },
                        alert = item == "About" && UpdateNotice.available, compact = true
                    ) {
                        onSection(item)
                        pageScope.launch { withFrameNanos { }; enterPage() }
                    }
                }
            }
            }
        }
        // Every page lies on the layer behind the panel (owner, 25 Dec), its icon and name on top.
        // About: the text open in its place ("Privacy" or "Disclaimer"), its name on top of the page.
        var aboutText by remember(section) { mutableStateOf<String?>(null) }
        SettingsCard(section, aboutText ?: section, { slide.value }, Modifier.weight(1f).fillMaxHeight().onFocusChanged { pageOpen = it.hasFocus }) {
        val pageScroll = remember(section) { ScrollState(0) }
        // Every page takes the room of the card (Language was a narrow wheel; it is a list of rows now).
        // Up or Down never leave a page (owner, 19 Dec: Up on its first row jumped to the tabs); sideways goes to the sections.
        Box(Modifier.fillMaxWidth().fillMaxHeight().focusProperties {
            exit = { direction -> if (direction == FocusDirection.Up || direction == FocusDirection.Down) FocusRequester.Cancel else FocusRequester.Default }
        }.focusGroup()) {
        // Only when something is really hidden below (a few dp more than the screen is not worth a giant bar).
        if (pageScroll.maxValue > with(LocalDensity.current) { 48.dp.roundToPx() }) {
            ScrollIndicator(pageScroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 6.dp))
        }
        Column(Modifier.fillMaxSize().padding(end = 14.dp)) {
        // A short page sits in the middle of its room (owner, 25 Dec); a longer one scrolls.
        Column(Modifier.weight(1f).fillMaxWidth().focusRequester(pageFocus).focusGroup().verticalScroll(pageScroll), verticalArrangement = Arrangement.Center) {
            when (section) {
                "Playlist" -> {
                    // Back from an entry page: the four ways again, on the one it was opened from.
                    var way by remember { mutableStateOf(lastEntry.value) }
                    var adding by remember { mutableStateOf(way != null) }
                    LaunchedEffect(Unit) { lastEntry.value = null }
                    val addFocus = remember { FocusRequester() }
                    fun closeWays() { adding = false; pageScope.launch { withFrameNanos { }; runCatching { addFocus.requestFocus() } } }
                    BackHandler(enabled = adding) { closeWays() }
                    // The four ways stay open behind the picker: left without a file, the remote is still on File.
                    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                        // Read by the view model, off the main thread: a large file froze the screen here.
                        if (uri != null) { adding = false; model.importPlaylist(uri) }
                    }
                    if (adding) {
                        val first = remember { FocusRequester() }
                        LaunchedEffect(Unit) { withFrameNanos { }; runCatching { first.requestFocus() } }
                        fun start(name: String) = if (name == (way ?: "playlist")) Modifier.focusRequester(first) else Modifier
                        Text(t("Add a playlist"), Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActionRow("M3U", "Link", start("playlist").focusRequester(firstOption).explains("Type the playlist link your provider gave you.")) { if (!state.loading) { adding = false; onEntry("playlist") } }
                            ActionRow("Xtream", "Login", start("xtream").explains("Sign in with the server, username and password from your provider.")) { if (!state.loading) { adding = false; onEntry("xtream") } }
                            ActionRow("File", "From USB", Modifier.explains("Open a playlist file from a USB stick.")) {
                                try {
                                    filePicker.launch(PlaylistFileTypes)
                                } catch (_: ActivityNotFoundException) {
                                    closeWays()
                                    model.setError("No file picker is available on this TV. Use M3U link or Xtream login instead.")
                                }
                            }
                            // Sent from a phone's browser over the home network (owner, 8 Dec: his TV has no file picker).
                            ActionRow("Phone", "Send from your phone", start("phone").explains("Send a file or a link from a phone on the same Wi-Fi.")) { if (!state.loading) { adding = false; onEntry("phone") } }
                        }
                    } else {
                    val counts = remember(state.channels) { state.channels.groupingBy { it.kind() }.eachCount() }
                    // Your playlists first; the one playing carries its counts (no separate "now playing" line).
                    if (state.playlists.isNotEmpty()) {
                        // Edit beside a playlist opens its address and what can be done with it (the
                        // address of the open one is kept); OK on a playlist plays it.
                        var details by detailsState
                        val editFocus = remember { FocusRequester() }
                        val editButtons = remember { HashMap<String, FocusRequester>() }
                        // Back from Rename / Change link: the focus is put back on the button pressed.
                        LaunchedEffect(Unit) {
                            if (details != null && lastEdit.value != null) { withFrameNanos { }; runCatching { editFocus.requestFocus() } }
                            lastEdit.value = null
                        }
                        // Back with the buttons open closes them, onto that playlist's Edit.
                        BackHandler(enabled = details != null) {
                            val url = details
                            details = null
                            pageScope.launch { withFrameNanos { }; runCatching { editButtons[url]?.requestFocus() } }
                        }
                        // After a removal the remote lands on the playing playlist, not on the next
                        // row's Remove (a quick second OK removed that one too).
                        val activeFocus = remember { FocusRequester() }
                        val count = remember { intArrayOf(state.playlists.size) }
                        LaunchedEffect(state.playlists.size) {
                            if (state.playlists.size < count[0]) { withFrameNanos { }; runCatching { activeFocus.requestFocus() } }
                            count[0] = state.playlists.size
                        }
                        // Three playlists in view, the rest scroll inside: the page keeps every option
                        // on screen however many playlists are added.
                        // All the playlists in one frame, like the tab bar; while one is being edited, only that one.
                        // Edit grows this same frame downwards, with the address and options inside it.
                        // No clip on the frame: a focused or pressed pill grows a little and must not be cut.
                        // The playing playlist first (owner, 19 Dec); with more than three, the focused one is kept in the
                        // middle of the three in view and "2 / 24" says where the remote is.
                        val ordered = state.playlists.sortedByDescending { it.url == state.playlistUrl }
                        val listScroll = rememberScrollState()
                        val rowPx = with(LocalDensity.current) { (SettingHeight + 6.dp).toPx() }
                        var listFocus by remember { mutableIntStateOf(-1) }
                        Column(Modifier.fillMaxWidth().animateContentSize(tween(220))) {
                        Column(Modifier.heightIn(max = (SettingHeight + 6.dp) * 3).verticalScroll(listScroll)) {
                        // A file being imported (from the phone, say) shows by its own name until it joins the list
                        // (owner, 8 Dec: "Loading…" showed on the playlist already playing).
                        state.importing?.let { Text("$it  ·  ${t("Loading…")}" + if (state.imported > 0) "  ·  ${state.imported}" else "", Modifier.padding(horizontal = 14.dp, vertical = 10.dp), color = Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        for ((index, item) in ordered.filter { details == null || it.url == details }.withIndex()) {
                            // Keyed: opening hides the other rows, and the Edit pressed must keep the focus to close it again.
                            key(item.url) {
                                val active = item.url == state.playlistUrl
                                val detail = if (!active) null else if (state.loading && state.importing == null) t("Loading…")
                                    else "${counts[ChannelKind.Live] ?: 0} ${t("live")}  ·  ${counts[ChannelKind.Movie] ?: 0} ${t("movies")}  ·  ${counts[ChannelKind.Series] ?: 0} ${t("series")}"
                                // Back up on the first playlist, the page returns to its top: the title and
                                // "Your playlists" cannot take the focus, so they would stay scrolled away.
                                Box(Modifier.onFocusChanged {
                                    if (it.hasFocus && item == ordered.first()) pageScope.launch { pageScroll.animateScrollTo(0) }
                                    if (it.hasFocus) { listFocus = index; if (details == null) pageScope.launch { listScroll.animateScrollTo(((index - 1).coerceAtLeast(0) * rowPx).toInt()) } }
                                    else if (listFocus == index) listFocus = -1
                                }) {
                                    PlaylistRow(item, active, { if (!active) model.selectPlaylist(item) }, detail, (if (active) Modifier.focusRequester(activeFocus) else Modifier).then(if (index == 0) Modifier.focusRequester(firstOption) else Modifier)
                                            .explains(if (active) "The playlist in use now." else "Plays this playlist instead of the one in use."),
                                        Modifier.focusRequester(editButtons.getOrPut(item.url) { FocusRequester() }).explains("Rename this playlist, change its link or remove it."),
                                        reloadModifier = Modifier.explains("Downloads the playlist again.\nUse it when channels are missing or stop working."),
                                        // Refresh inside the playing playlist's own row (owner, 19 Dec), not in the row of buttons.
                                        reloading = active && state.loading && state.importing == null, failed = state.error != null,
                                        onReload = if (active && item.url.startsWith("http")) { { if (!state.loading) model.loadPlaylist(refresh = true) } } else null) {
                                        details = if (details == item.url) null else item.url
                                    }
                                }
                            }
                        }
                        }
                        if (details == null && ordered.size > 3 && listFocus >= 0) {
                            Text("${listFocus + 1} / ${ordered.size}", Modifier.fillMaxWidth().padding(horizontal = 14.dp), color = Muted, fontSize = 13.sp, textAlign = TextAlign.End)
                        }
                        state.playlists.firstOrNull { it.url == details }?.let { playing ->
                            Text(playing.url, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                            // Equal parts, short words. Room around them: the frame clips, and the focused one grows (owner, 10 Dec).
                            // One under the other, a short word and what it changes beside it (owner, 19 Dec).
                            Column(Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ActionRow("Rename", playing.name, Modifier.explains("Changes only the name shown in the app.").then(if (lastEdit.value == "rename") Modifier.focusRequester(editFocus) else Modifier)) { onEditPlaylist("rename", playing) }
                                if (playing.url.startsWith("http")) ActionRow("Change link", null, Modifier.explains("Puts a new link in place of the old one.").then(if (lastEdit.value == "relink") Modifier.focusRequester(editFocus) else Modifier)) { onEditPlaylist("relink", playing) }
                                ActionRow("Remove", null, Modifier.explains("Takes this playlist out of the app. You are asked first."), danger = true) {
                                    onConfirm(ConfirmRequest("Remove this playlist?", playing.name, "Remove") { details = null; model.removePlaylist(playing) })
                                }
                            }
                        }
                        }
                        Spacer(Modifier.height(12.dp))
                    } else {
                        Text(t("Add a playlist"), color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                    }
                    // Edit is a page of its own (owner, 19 Dec): only the playlist and what can be done with it, nothing under it.
                    if (detailsState.value == null) {
                    // One "+ Add a playlist" row (owner, 19 Dec: less crowded); it opens the four ways in this same card.
                    ActionRow("Add a playlist", null, Modifier.focusRequester(addFocus).explains("Add channels by link, Xtream login, file or phone."), plus = true) { way = null; adding = true }
                    state.error?.let { Text(t(it), color = ActivePalette.current.error, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp)) }
                    // How the Live TV side list divides the channels.
                    Spacer(Modifier.height(16.dp))
                    // A thin line above and a grey heading (owner, 19 Dec).
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(White.copy(alpha = .10f)))
                    Spacer(Modifier.height(12.dp))
                    Text(t("Group channels by"), Modifier.padding(horizontal = 14.dp), color = Muted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    // Past the row's far end the focus stays in it: it fell onto Reset order below by itself (owner, 7 Dec);
                    // toward the sections it goes there, like from every other row (owner, 19 Dec).
                    val towardList = if (LocalLayoutDirection.current == LayoutDirection.Rtl) FocusDirection.Right else FocusDirection.Left
                    var groupFocused by remember { mutableStateOf(false) }
                    var resetFocused by remember { mutableStateOf(false) }
                    Box(Modifier.focusProperties {
                        exit = { direction -> if ((direction == FocusDirection.Left || direction == FocusDirection.Right) && direction != towardList) FocusRequester.Cancel else FocusRequester.Default }
                    }.focusGroup().onFocusChanged { groupFocused = it.hasFocus }) {
                    ChoiceFrame {
                        // All four in one strip (owner, 19 Dec), a little tighter so no name is cut; the tick alone marks the chosen one (owner, 27 Dec: its fill read as beige).
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(White.copy(alpha = .07f)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (choice in GroupMode.entries) {
                                ChoiceBox(t(choice.label), state.groupMode == choice.key, Modifier.weight(1f).explains(when (choice) {
                                    GroupMode.Provider -> "Live TV keeps your provider's own groups."
                                    GroupMode.Language -> "Live TV shows the channels in groups by language."
                                    GroupMode.Country -> "Live TV shows the channels in groups by country."
                                    GroupMode.Genre -> "Live TV shows the channels in groups by genre."
                                }), compact = true) { model.setGroupMode(choice.key) }
                            }
                        }
                    }
                    }
                    // Only when something was moved or hidden.
                    if (state.sectionOrder.values.any { it.isNotEmpty() } || state.sectionHidden.values.any { it.isNotEmpty() }) {
                        Spacer(Modifier.height(12.dp))
                        // A second OK resets: one stray press no longer undoes the viewer's order.
                        var resetArmed by remember { mutableStateOf(false) }
                        // Reached only by Down from the row right above it, never from elsewhere (owner, 7 Dec).
                        // In the middle under the four choices, small and quiet: a last resort (owner, 12 Dec).
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        WhiteButton(if (resetArmed) "Press OK again to reset" else "Reset order", Modifier.explains("Puts back the groups you moved or hid.")
                            .focusProperties { canFocus = groupFocused || resetFocused }
                            .onFocusChanged { resetFocused = it.isFocused; if (!it.isFocused) resetArmed = false }, quiet = true) {
                            // It also brings back hidden groups, so once a PIN is set it asks for it (owner, 26 Dec).
                            if (state.pinSet) model.protect { model.resetSections() }
                            else if (resetArmed) { resetArmed = false; model.resetSections() } else resetArmed = true
                        }
                        }
                    }
                    }
                    Spacer(Modifier.height(8.dp))
                    }
                }
                "TV guide" -> {
                    SettingsRow("XMLTV guide URL", state.epgUrl.ifBlank { "Optional programme guide · not set" }, Modifier.explains("The link the programme names and times come from."))
                    // Back from the address page: on Edit link again.
                    val editLink = remember { FocusRequester() }
                    LaunchedEffect(Unit) {
                        if (lastEntry.value != null) { withFrameNanos { }; runCatching { editLink.requestFocus() } }
                        lastEntry.value = null
                    }
                    val explain: (String) -> Modifier = { (if (it == "Edit link") Modifier.focusRequester(editLink) else Modifier).explains(when (it) {
                        "Reload" -> "Downloads the programmes again.\nUse it when they are missing or out of date."
                        "Remove" -> "Takes this guide link out of the app."
                        else -> "Type the link of a TV guide."
                    }) }
                    Spacer(Modifier.height(14.dp))
                    if (state.epgUrl.isBlank()) ButtonFrame("Edit link" to { onEntry("epg") }, explain = explain)
                    // Remove: off until an address is set again; the playlist's own guide does not come back by itself.
                    else ButtonFrame("Edit link" to { onEntry("epg") }, "Reload" to { model.loadEpg() }, "Remove" to { model.removeEpg() },
                        reload = rememberReload(state.epgLoading, state.error != null), explain = explain)
                    state.error?.let { Text(t(it), color = ActivePalette.current.error, fontSize = 16.sp, modifier = Modifier.padding(top = 14.dp)) }
                    Text("${state.programs.size} ${t("programmes loaded")}", color = Muted, fontSize = 17.sp, modifier = Modifier.padding(top = 16.dp))
                    CardRow("Arabic TV guide", Modifier.padding(top = 14.dp).explains("Arab channels take their programmes from an Arabic guide."), on = state.arabicGuide) { model.setArabicGuide(!state.arabicGuide) }
                    CardRow("Reminder sound", Modifier.explains("Plays a short sound when a programme you set a reminder for starts."), on = state.reminderSound) { model.setReminderSound(!state.reminderSound) }
                }
                // For tonight only: playback stops at the chosen time, with a warning a minute before.
                "Sleep timer" -> {
                    // The page's whole height, so the watch sits in the middle of the card.
                    SleepWatch(state.sleepAt, Modifier.weight(1f), onDone = { runCatching { rows.getValue(section).requestFocus() } }) { model.setSleepTimer(it) }
                }
                // A list of rows now (owner, 9 Dec, Gemini's look; the wheel is gone): the ring marks the chosen language.
                "Language" -> {
                    // Two to a row, so all ten are in view (owner, 10 Dec).
                    for (pair in AppLanguages.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((code, name) in pair) CardRow(name, Modifier.weight(1f).then(if (code == AppLanguages.first().first) Modifier.focusRequester(firstOption) else Modifier), chosen = code == state.language, height = 52.dp) { model.setLanguage(code) }
                    }
                }
                // Three squares in the middle (owner, 25 Dec, picture 2; the shelves of 8 Dec are gone): what is locked, the hidden
                // channels, the hidden groups, each with how many; OK opens that one's list in their place, Back returns to its square.
                "Parental control" -> {
                    // Which channels are hidden is itself kept behind the PIN, asked once per visit.
                    var hiddenOpen by remember { mutableStateOf(false) }
                    var list by remember { mutableStateOf<String?>(null) }
                    // The square last under the remote: a PIN given up comes back to it.
                    var last by remember { mutableStateOf("Locked") }
                    val squares = remember { listOf("Locked", "Hidden", "Sections").associateWith { FocusRequester() } }
                    val locked = remember(state.channels, state.locked) { state.channels.filter { it.key in state.locked } }
                    val hiddenChannels = remember(state.hidden) { model.hiddenChannels() }
                    // Countries, languages or groups hidden from the Live TV list (held OK › Hide).
                    val live = remember(state.channels) { state.channels.filter { it.kind() == ChannelKind.Live } }
                    val hiddenSections = remember(state.sectionHidden, live, state.language) {
                        state.sectionHidden.flatMap { (mode, tokens) ->
                            val titles = channelSections(live, GroupMode.of(mode), state.language).associate { it.token to it.title }
                            tokens.map { Triple(mode, it, titles[it] ?: it.substringAfter(':')) }
                        }
                    }
                    val sizes = mapOf("Locked" to locked.size, "Hidden" to hiddenChannels.size, "Sections" to hiddenSections.size)
                    fun close() { val from = list ?: return; list = null; pageScope.launch { withFrameNanos { }; runCatching { squares.getValue(from).requestFocus() } } }
                    BackHandler(enabled = list != null) { close() }
                    // The list opened, or one of it brought back: the focus goes to its first; once it is empty, back to the squares.
                    LaunchedEffect(list, sizes[list]) {
                        val open = list ?: return@LaunchedEffect
                        if (sizes[open] == 0) { close(); return@LaunchedEffect }
                        repeat(20) { withFrameNanos { }; if (runCatching { firstOption.requestFocus() }.isSuccess) return@LaunchedEffect }
                    }
                    val shown = list
                    if (shown == null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for ((name, count) in sizes) LockSquare(name, count, Modifier.weight(1f).focusRequester(squares.getValue(name))
                                .then(if (name == last) Modifier.focusRequester(firstOption) else Modifier)
                                .onFocusChanged { if (it.isFocused) last = name }
                                // With nothing in it, how something gets there.
                                .explains(when (name) {
                                    "Locked" -> if (count > 0) "Channels that open only with the PIN." else "Hold OK on a channel to lock it."
                                    "Hidden" -> if (count > 0) "Channels you hid from the lists. The PIN is asked first." else "Hold OK on a channel to hide it."
                                    else -> if (count > 0) "Groups you hid from the Live TV list." else "Hold OK on a group in Live TV to hide it."
                                })) {
                                if (count == 0) return@LockSquare
                                if (name == "Hidden" && !hiddenOpen) model.protect { hiddenOpen = true; list = name } else list = name
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        CountTab("Change PIN", null, false, Modifier.align(Alignment.CenterHorizontally).width(220.dp).explains("Choose a new PIN. The old one is asked first."), {}) { model.changePin() }
                    } else {
                        Row(Modifier.padding(start = 12.dp, bottom = 4.dp)) {
                            Text(t(shown), color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text("  ${sizes[shown]}", color = ActivePalette.current.number, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        }
                        // Three rows in view, the rest scroll; room around the tiles for the focused one's growth.
                        LazyVerticalGrid(
                            GridCells.Fixed(if (shown == "Sections") 3 else 5), Modifier.fillMaxWidth().heightIn(max = 284.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (shown == "Sections") items(hiddenSections.size, key = { i -> "${hiddenSections[i].first}:${hiddenSections[i].second}" }) { i ->
                                val (mode, token, title) = hiddenSections[i]
                                CountTab(title, null, false, Modifier.fillMaxWidth().then(if (i == 0) Modifier.focusRequester(firstOption) else Modifier)
                                    .explains("OK shows the group in Live TV again."), {}) { model.unhideSection(mode, token) }
                            } else {
                                val channels = if (shown == "Locked") locked else hiddenChannels
                                items(channels.size, key = { i -> channels[i].key }) { i ->
                                    val channel = channels[i]
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        ChannelCard(channel, channel.name, false, null, null, false, {}, Modifier.fillMaxWidth().height(60.dp)
                                            .then(if (i == 0) Modifier.focusRequester(firstOption) else Modifier)
                                            .explains(if (shown == "Locked") "OK unlocks the channel." else "OK shows the channel again."),
                                            onClick = { if (shown == "Locked") model.toggleLock(channel) else model.unhideChannel(channel.key) }, locked = shown == "Locked", tips = false)
                                        Text(channel.name, Modifier.padding(top = 5.dp), color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (shown == "Hidden" && hiddenChannels.size > 1) CountTab("Restore all", null, false,
                            Modifier.padding(top = 6.dp).align(Alignment.CenterHorizontally).width(220.dp).explains("Shows every hidden channel again."), {}) { model.restoreHidden() }
                    }
                }
                // The backdrop changes on OK only (owner, 11 Dec: changing with every step over the names was tiring).
                "Backgrounds" -> {
                    val context = LocalContext.current
                    var kept by remember { mutableIntStateOf(Backdrops.chosen) }
                    Column(Modifier.fillMaxWidth()) {
                        // Two to a row, so all are in view (owner, 10 Dec).
                        for (pair in (0 until Backdrops.count).chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (i in pair) BackdropRow(i, kept == i, Modifier.weight(1f).then(if (i == 0) Modifier.focusRequester(firstOption) else Modifier)) {
                                kept = i
                                Backdrops.chosen = i
                                context.getSharedPreferences("backdrop", android.content.Context.MODE_PRIVATE).edit().putInt("chosen", i).apply()
                            }
                        }
                    }
                }
                "About" -> {
                    val texts = remember { listOf("Privacy", "Disclaimer").associateWith { FocusRequester() } }
                    BackHandler(enabled = aboutText != null && pageOpen) {
                        val from = aboutText
                        aboutText = null
                        pageScope.launch { withFrameNanos { }; runCatching { texts[from]?.requestFocus() } }
                    }
                    LaunchedEffect(aboutText) {
                        if (aboutText != null) repeat(20) { withFrameNanos { }; if (runCatching { firstOption.requestFocus() }.isSuccess) return@LaunchedEffect }
                    }
                    if (aboutText == null) {
                        AppUpdateSection(Modifier.focusRequester(firstOption).explains("Looks for a newer version of galsa TV."))
                        // Two short texts under the update button (owner, 2 Jan, from a picture).
                        Row(Modifier.padding(top = 12.dp).width(380.dp).align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for ((name, focus) in texts) CountTab(name, null, false, Modifier.weight(1f).focusRequester(focus)
                                .explains(if (name == "Privacy") "What the app keeps, and what it connects to." else "What galsa TV is, and what it is not."), {}) { aboutText = name }
                        }
                    } else Column(Modifier.fillMaxWidth().focusRequester(firstOption).explains("Press Back to return.").focusable().padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        for (part in if (aboutText == "Privacy") PrivacyText else DisclaimerText) Text(t(part), color = White.copy(alpha = .85f), fontSize = 20.sp, lineHeight = 32.sp)
                    }
                }
            }
        }
        // Always the same room, two lines, so nothing moves as the words change. Languages, backgrounds and the watch speak for themselves.
        if (section !in listOf("Sleep timer", "Language", "Backgrounds")) Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            help.value?.let { Text(t(it), color = White.copy(alpha = .72f), fontSize = 16.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        }
        }
        }
    }
}

/**
 * Where [GlassPanel]'s glass is drawn on a page [height] tall, in pixels from the page's start and top (its own numbers: 330 dp
 * and 13.2 more, 1.2 pages tall, ×0.924 from .21 of its width, 12 and 8 dp of its 1.1 density left free above and below).
 */
private fun Density.panelGlass(height: Float): androidx.compose.ui.geometry.Rect {
    val wide = 343.2.dp.toPx()
    val left = -13.2.dp.toPx() + wide * .21f * .076f
    val reach = height * 1.2f * .924f / 2f
    return androidx.compose.ui.geometry.Rect(left, height / 2f - reach + 12.2.dp.toPx(), left + wide * .924f, height / 2f + reach - 8.1.dp.toPx())
}

/**
 * Settings' second layer (owner, 25 Dec): the panel's own black glass, whole and rounded, from the panel's start to the page's
 * end, lying behind the panel, whose soft shadow falls on it. [open] 0 is all of it behind the panel, 1 all the way out; read
 * only while drawing. The shadow is a plain gradient, no blur.
 */
private fun Modifier.settingsLayer(open: () -> Float): Modifier = drawBehind {
    val panel = panelGlass(size.height)
    val end = panel.right + (size.width - panel.right) * open()
    val corner = androidx.compose.ui.geometry.CornerRadius(14.2.dp.toPx())
    // Mirrored in Arabic, where the panel is on the right.
    val mirrored = layoutDirection == LayoutDirection.Rtl
    withTransform({ if (mirrored) scale(-1f, 1f) }) {
        inset(panel.left, panel.top, size.width - end, size.height - panel.bottom) {
            val line = 1.dp.toPx()
            fun sheet(alpha: Float) {
                drawRoundRect(PanelGlass, cornerRadius = corner, alpha = alpha)
                drawRoundRect(PanelShine, cornerRadius = corner, alpha = alpha)
                drawRoundRect(PanelEdge, Offset(line / 2f, line / 2f), Size(size.width - line, size.height - line), corner, alpha = alpha, style = Stroke(line))
            }
            val over = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, panel.width, size.height, corner)) }
            // Under the panel it comes and goes with the slide: two whole sheets one on the other read as a doubled panel (owner, 25 Dec).
            clipPath(over) { sheet(open()) }
            clipPath(over, androidx.compose.ui.graphics.ClipOp.Difference) {
                sheet(1f)
                val from = panel.width - corner.x
                val to = minOf(panel.width + 22.dp.toPx(), size.width - corner.x)
                if (to > from) drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = .28f), Color.Transparent), from, panel.width + 22.dp.toPx()),
                    Offset(from, 0f), Size(to - from, size.height))
            }
        }
    }
}

/** Settings › About: what the two buttons open, a paragraph each. Keep them true when the app starts to keep or contact something new. */
private val PrivacyText = listOf(
    "No accounts, no ads, no tracking. Your playlists and settings are kept on this device; none of them is sent to us.",
    "The app connects to your playlist's provider, to GitHub for updates, and to logo sites for the channels' pictures."
)
private val DisclaimerText = listOf(
    "galsa TV is only a player. It contains no channels, sells no subscriptions and is not linked to any provider.",
    "You are responsible for the playlists you add."
)

/**
 * A Settings page on [settingsLayer]: from the panel's edge to the layer's end, as tall as the panel (owner, 25 Dec); the
 * section's icon and name on top, a faint line, then the page. While the layer slides out ([open]) the page rides on it.
 */
@Composable
private fun SettingsCard(section: String, title: String, open: () -> Float, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(
        modifier.layout { measurable, constraints ->
            val glass = panelGlass(constraints.maxHeight.toFloat())
            // From the glass's own edge: the panel's room is a little wider than what is drawn.
            val more = (330.dp.toPx() - glass.right).toInt()
            val card = measurable.measure(Constraints.fixed(constraints.maxWidth + more, glass.height.toInt()))
            layout(constraints.maxWidth, constraints.maxHeight) { card.placeRelative(-more, glass.top.toInt()) }
        }
            .graphicsLayer { clip = open() < 1f }
            .graphicsLayer { translationX = (open() - 1f) * size.width * (if (rtl) -1f else 1f) }
            // The page keeps 14 dp more free at its end, for a scroll bar.
            .padding(start = 30.dp, end = 16.dp, top = 18.dp, bottom = 16.dp)
    ) {
        // Everything on the page 10% smaller (owner, 25 Dec: the first, larger size was too much).
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density * .9f, density.fontScale)) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (section == "Language") Globe(White, Modifier.size(24.dp))
            else Image(rememberVectorPainter(remember(section) { tabIcon(section) }), contentDescription = null, modifier = Modifier.size(24.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(White))
            Spacer(Modifier.width(12.dp))
            Text(t(title), color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp, end = 14.dp).height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, White.copy(alpha = .14f), Color.Transparent))))
        content()
        }
    }
}

/** How tall a row or button of a Settings page is (owner, 25 Dec: larger, to suit the page as tall as the panel). */
private val SettingHeight = 48.dp

/**
 * One row of a Settings card in Gemini's spirit (owner, 9 Dec): full width, soft rounded corners, a light fill, the name on
 * the start side and its value on the end side; with [chosen] set, a mark at the end says which of several is kept (owner, 26 Dec: before the name it left the end empty);
 * with [on] set, a switch at the end says whether it is on (owner, 24 Dec: the ring is only for one of several).
 * No growing on focus (rows that change size while the page scrolls stutter). Without [onClick] the row only takes focus.
 */
@Composable
internal fun CardRow(title: String, modifier: Modifier = Modifier, value: String = "", chosen: Boolean? = null, on: Boolean? = null, height: Dp = SettingHeight, onClick: (() -> Unit)? = null) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress { onClick?.invoke() }
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.fillMaxWidth().padding(vertical = 3.dp).height(height).clip(shape)
            .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(White.copy(alpha = .07f)))
            .onFocusChanged { focused = it.isFocused }
            .then(if (onClick != null) Modifier.clickable(onClick = press) else Modifier.focusable())
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(t(title), Modifier.weight(1f), color = if (focused) OnFocus else White, fontSize = 17.sp,
            fontWeight = if (chosen == true) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (value.isNotBlank()) {
            Spacer(Modifier.width(12.dp))
            Text(value, color = if (focused) OnFocus.copy(alpha = .75f) else Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (chosen != null) { Spacer(Modifier.width(12.dp)); ChoiceMark(chosen, focused) }
        if (on != null) { Spacer(Modifier.width(12.dp)); SwitchMark(on, focused) }
    }
}

/** On or off: green with its knob at the end, or grey with it at the start; on the green of the focus, white with a green knob. */
@Composable
private fun SwitchMark(on: Boolean, focused: Boolean) {
    val at by animateFloatAsState(if (on) 1f else 0f, tween(160), label = "switch")
    val lit = ActivePalette.current.lit
    val track = if (on) (if (focused) OnFocus else lit) else if (focused) OnFocus.copy(alpha = .35f) else White.copy(alpha = .2f)
    val knob = if (on && focused) lit else White
    Canvas(Modifier.size(width = 42.dp, height = 24.dp)) {
        val radius = size.height / 2f
        drawRoundRect(track, cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius))
        val x = radius + (size.width - size.height) * at
        drawCircle(knob, radius = radius - 2.5.dp.toPx(), center = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, radius))
    }
}

/** One backdrop in Settings › Backgrounds: a small picture of it and its name; the ring says which one is kept. */
@Composable
private fun BackdropRow(which: Int, kept: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    Row(
        modifier.fillMaxWidth().padding(vertical = 3.dp).height(52.dp).clip(RoundedCornerShape(14.dp))
            .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(White.copy(alpha = .07f)))
            .onFocusChanged { focused = it.isFocused }.clickable(onClick = press)
            .padding(start = 10.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val swatch = RoundedCornerShape(14.dp)
        Box(Modifier.size(width = 52.dp, height = 32.dp).clip(swatch).drawBehind { Backdrops.draw(this, which) }.border(1.dp, White.copy(alpha = .2f), swatch))
        Spacer(Modifier.width(12.dp))
        Text(t(Backdrops.names[which]), Modifier.weight(1f), color = if (focused) OnFocus else White, fontSize = 17.sp,
            fontWeight = if (kept) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        ChoiceMark(kept, focused, size = 22.dp)
    }
}

@Composable
private fun PlaylistRow(entry: PlaylistEntry, active: Boolean, onOpen: () -> Unit, detail: String? = null, modifier: Modifier = Modifier, editModifier: Modifier = Modifier, reloadModifier: Modifier = Modifier, reloading: Boolean = false, failed: Boolean = false, onReload: (() -> Unit)? = null, onEdit: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    var editFocused by remember { mutableStateOf(false) }
    var reloadFocused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onOpen)
    val reload = rememberReload(reloading, failed)
    // Edit sits inside the playlist's own row, a small button at its end (owner, 12 Dec: outside it, it read as stray text).
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).height(SettingHeight).clip(RoundedCornerShape(14.dp))
        .background(White.copy(alpha = .07f)), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp))
                .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(Color.Transparent))
                .onFocusChanged { focused = it.isFocused }.clickable(onClick = press)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The playing list: the same round tick as every other choice; the others nothing, their room kept (owner, 27 Dec).
            ChoiceMark(active, focused, Modifier.padding(end = 12.dp))
            // As much of the name as there is room for, then "…" (owner, 19 Dec); the counts keep their place.
            Text(entry.name, Modifier.weight(1f), color = if (focused) OnFocus else White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // The playing list's channel counts, at the far end of the row.
            detail?.let { Text(it, color = if (focused) OnFocus.copy(alpha = .75f) else Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        // Refresh (two round arrows) and Edit (a pencil), each after a thin line, lit only under the remote (owner, 19 Dec),
        // as tall as the row and the same green as the name (owner, 27 Dec: the focus shrank on them); no line beside the focus.
        if (onReload != null) {
            Box(Modifier.width(1.dp).height(24.dp).background(White.copy(alpha = if (focused || reloadFocused) 0f else .18f)))
            Box(
                reloadModifier.fillMaxHeight().width(56.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (reloadFocused) FocusBrush else SolidColor(Color.Transparent))
                    .onFocusChanged { reloadFocused = it.isFocused }.clickable { if (reload.start()) onReload() },
                contentAlignment = Alignment.Center
            ) {
                ReloadMark(reload, if (reloadFocused) OnFocus else White)
            }
        }
        Box(Modifier.width(1.dp).height(24.dp).background(White.copy(alpha = if (editFocused || reloadFocused || (focused && onReload == null)) 0f else .18f)))
        // Edit: rename, change the link or remove this playlist. A pencil as large as Refresh (owner, 26 Dec: a word made them unequal).
        Box(
            editModifier.fillMaxHeight().width(56.dp).clip(RoundedCornerShape(14.dp))
                .background(if (editFocused) FocusBrush else SolidColor(Color.Transparent))
                .onFocusChanged { editFocused = it.isFocused }.clickable(onClick = onEdit),
            contentAlignment = Alignment.Center
        ) {
            Image(rememberVectorPainter(remember { tabIcon("Edit") }), contentDescription = t("Edit"), modifier = Modifier.size(20.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(if (editFocused) OnFocus else White))
        }
    }
}

/** The tick on a tile marked in Select several. */
@Composable
private fun SelectedTick(modifier: Modifier = Modifier) {
    val green = ActivePalette.current.number
    Canvas(modifier.size(24.dp)) {
        drawCircle(green); drawCircle(Color.White, style = Stroke(2.dp.toPx()))
        drawPath(Path().apply { moveTo(size.width * .28f, size.height * .52f); lineTo(size.width * .44f, size.height * .68f); lineTo(size.width * .73f, size.height * .36f) },
            Color.White, style = Stroke(size.width * .1f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}

/** A new PIN kept: a green tick and its words, in the side panel for a moment (owner, 19 Dec). */
@Composable
private fun PinChanged() {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val green = ActivePalette.current.number
        Canvas(Modifier.size(84.dp)) {
            drawCircle(green)
            drawPath(Path().apply {
                moveTo(size.width * .28f, size.height * .52f); lineTo(size.width * .44f, size.height * .68f); lineTo(size.width * .73f, size.height * .36f)
            }, Color.White, style = Stroke(size.width * .09f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        Spacer(Modifier.height(16.dp))
        Text(t("PIN changed"), color = White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A refresh button at work, see [rememberReload]. */
private class Reload {
    var asked by mutableIntStateOf(0)
    var busy by mutableStateOf(false)
    var ticked by mutableStateOf(false)
    val turn = Animatable(0f)
    val tick = Animatable(0f)
    /** Pressed: true when it may start, false while one is still running. */
    fun start(): Boolean { if (busy) return false; busy = true; asked++; return true }
}

/**
 * Refresh pressed (owner, 26 Dec: nothing said it had worked): its arrows turn, one whole turn at least, for as long as it is
 * [running], then a tick for a moment; if it [failed] they only stop (the page gives the reason in red). Playlists, TV guide.
 */
@Composable
private fun rememberReload(running: Boolean, failed: Boolean): Reload {
    val reload = remember { Reload() }
    val stillRunning by rememberUpdatedState(running)
    val hasFailed by rememberUpdatedState(failed)
    LaunchedEffect(reload.asked) {
        if (reload.asked == 0) return@LaunchedEffect
        reload.ticked = false
        do { reload.turn.snapTo(0f); reload.turn.animateTo(360f, tween(800, easing = LinearEasing)) } while (stillRunning)
        reload.turn.snapTo(0f)
        reload.busy = false
        if (hasFailed) return@LaunchedEffect
        reload.tick.snapTo(0f)
        reload.ticked = true
        reload.tick.animateTo(1f, tween(250))
        delay(1500)
        reload.ticked = false
    }
    return reload
}

/** [rememberReload]'s mark: the round arrows, turning while it works, then the tick. */
@Composable
private fun ReloadMark(reload: Reload, ink: Color) {
    if (reload.ticked) Canvas(Modifier.size(20.dp)) {
        clipRect(right = size.width * reload.tick.value) {
            drawPath(Path().apply { moveTo(size.width * .16f, size.height * .54f); lineTo(size.width * .4f, size.height * .78f); lineTo(size.width * .86f, size.height * .26f) },
                ink, style = Stroke(size.width * .13f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    } else Box(Modifier.graphicsLayer { rotationZ = reload.turn.value }) { SyncMark(ink) }
}

/** Refresh: two round arrows chasing each other (owner, 19 Dec). */
@Composable
private fun SyncMark(colour: Color, size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val stroke = w * .11f; val r = w * .34f; val c = center
        val box = Rect(c.x - r, c.y - r, c.x + r, c.y + r)
        drawArc(colour, 195f, 120f, false, box.topLeft, box.size, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        drawArc(colour, 15f, 120f, false, box.topLeft, box.size, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        // An arrowhead at the end of each arc, pointing on along it.
        for (end in listOf(315f, 135f)) {
            val a = Math.toRadians(end.toDouble()); val t = a + Math.PI / 2
            val x = c.x + r * kotlin.math.cos(a).toFloat(); val y = c.y + r * kotlin.math.sin(a).toFloat()
            val l = w * .2f
            drawPath(Path().apply {
                moveTo(x + kotlin.math.cos(t).toFloat() * l, y + kotlin.math.sin(t).toFloat() * l)
                lineTo(x + kotlin.math.cos(a).toFloat() * l * .8f, y + kotlin.math.sin(a).toFloat() * l * .8f)
                lineTo(x - kotlin.math.cos(a).toFloat() * l * .8f, y - kotlin.math.sin(a).toFloat() * l * .8f)
                close()
            }, colour)
        }
    }
}

/** A row that does one thing: a short word, and beside it in grey what it is about; [plus] puts a "+" before it. */
@Composable
private fun ActionRow(label: String, hint: String?, modifier: Modifier = Modifier, danger: Boolean = false, plus: Boolean = false, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    Row(
        modifier.fillMaxWidth().height(SettingHeight).clip(RoundedCornerShape(14.dp))
            .background(if (danger && (pressed || focused)) SolidColor(ActivePalette.current.danger) else if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(White.copy(alpha = .07f)))
            .onFocusChanged { focused = it.isFocused }.clickable(onClick = press)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (plus) Text("+", Modifier.padding(end = 12.dp), color = if (focused) OnFocus else ActivePalette.current.number, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text(t(label), Modifier.weight(1f), color = if (focused) OnFocus else if (danger) ActivePalette.current.error else White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        // A name is shown as it is; a hint is a word to translate.
        hint?.let { Text(if (label == "Rename") it else t(it), Modifier.padding(start = 12.dp), color = if (focused) OnFocus.copy(alpha = .75f) else Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        if (plus) Text("›", color = if (focused) OnFocus else Muted, fontSize = 22.sp)
    }
}

/**
 * Settings' mark of a choice (owner, 26 Dec, from a checkbox animation he sent, made round): chosen, a green disc with a white
 * tick, on the green focus a white disc with a green tick; the others show nothing, their room kept (owner, 27 Dec).
 * When the choice changes the disc grows from its middle and opens out, and the tick runs
 * in from both its ends; let go, the same backwards.
 */
@Composable
internal fun ChoiceMark(chosen: Boolean, focused: Boolean, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val on = animateFloatAsState(if (chosen) 1f else 0f, tween(330, easing = LinearEasing), label = "choice")
    val disc = if (focused) OnFocus else ActivePalette.current.number
    val ink = if (focused) ActivePalette.current.lit else Color.White
    val part = remember { Path() }
    val measure = remember { androidx.compose.ui.graphics.PathMeasure() }
    Canvas(modifier.size(size)) {
        fun step(from: Float, to: Float) = ((on.value - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        val close = step(0f, .36f)
        val open = step(.36f, .62f)
        val tick = step(.62f, 1f)
        val radius = this.size.minDimension / 2f
        if (close > 0f) drawCircle(disc, radius * (.66f * close + .34f * open))
        if (tick > 0f) {
            val whole = Path().apply {
                moveTo(center.x - radius * .44f, center.y + radius * .04f)
                lineTo(center.x - radius * .14f, center.y + radius * .34f)
                lineTo(center.x + radius * .46f, center.y - radius * .31f)
            }
            measure.setPath(whole, false)
            part.reset()
            measure.getSegment(0f, measure.length * tick / 2f, part, true)
            measure.getSegment(measure.length * (1f - tick / 2f), measure.length, part, true)
            drawPath(if (tick < 1f) part else whole, ink, style = Stroke(radius * .22f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

/**
 * The mark of a choice in the player's and the cards' menus: a ring, filled with a dot when chosen
 * (in the focus colour), empty otherwise. [ink] replaces the colours on a focused row.
 */
@Composable
internal fun RadioMark(chosen: Boolean, modifier: Modifier = Modifier, ink: Color? = null, size: Dp = 16.dp) {
    // The chosen dot takes the viewer's focus colour (red focus, red dot).
    val on = ink ?: ActivePalette.current.lit
    val off = ink?.copy(alpha = .5f) ?: Color.White.copy(alpha = .35f)
    Canvas(modifier.size(size)) {
        val stroke = 2.dp.toPx()
        drawCircle(if (chosen) on else off, radius = this.size.minDimension / 2f - stroke / 2f, style = Stroke(stroke))
        if (chosen) drawCircle(on, radius = this.size.minDimension * .2f)
    }
}

/** The same in every language (owner, 22 Dec): as big as the numbers in the watch; the translations are long ("Désactivés"). */
private const val SleepOff = "OFF"

/** The sleep timer in a word: the time it stops at, or OFF. */
private fun sleepLabel(sleepAt: Long): String = if (sleepAt > 0) SimpleDateFormat("HH:mm", Locale.US).format(Date(sleepAt)) else SleepOff

/** The sleep timer's choices, in minutes; 0 is off. */
internal val SleepSteps = listOf(0, 15, 30, 45, 60, 90, 120, 180)

/** The choice a timer with [left] minutes to go stands on: the shortest one that still covers it. */
internal fun sleepStep(left: Int): Int = SleepSteps.indexOfFirst { it >= left }.let { if (it < 0) SleepSteps.lastIndex else it }

/**
 * The sleep timer as a wristwatch (owner, 22 Dec, his own idea, picture "هـ"): the minutes left in the watch, the other
 * choices on its strap. Left / Right slide the strap, and the next number comes into the watch; the time it stops at is
 * under it. The chosen number is green, "Off" white; the grey rim lights up while the remote is on it. A choice counts at
 * once; OK presses the watch in a little, then goes back to the list ([onDone]), as Back does. [small]: on the channel's
 * options card, over the video.
 */
@Composable
private fun SleepWatch(
    sleepAt: Long, modifier: Modifier, onDone: () -> Unit, small: Boolean = false, focus: FocusRequester? = null, onSet: (Int) -> Unit
) {
    // The same watch, all of it drawn smaller: sizes, words and strap.
    val density = LocalDensity.current
    val scaled = if (small) Density(density.density * .68f, density.fontScale) else density
    CompositionLocalProvider(LocalDensity provides scaled) { SleepWatchFace(sleepAt, modifier, onDone, small, focus, onSet) }
}

@Composable
private fun SleepWatchFace(sleepAt: Long, modifier: Modifier, onDone: () -> Unit, small: Boolean, focus: FocusRequester?, onSet: (Int) -> Unit) {
    // Counts down by itself while in view (owner, 22 Dec): woken once a minute, when the number changes.
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(sleepAt) {
        while (sleepAt > System.currentTimeMillis()) {
            delay((sleepAt - System.currentTimeMillis() - 1).coerceAtLeast(0L) % 60_000L + 20L)
            tick++
        }
    }
    val left = remember(sleepAt, tick) { if (sleepAt > 0) ((sleepAt - System.currentTimeMillis() + 59_999L) / 60_000L).toInt().coerceIn(0, 180) else 0 }
    val step = sleepStep(left)
    var focused by remember { mutableStateOf(false) }
    // The watch's size: 1 at rest, a touch smaller while OK is down (owner, 22 Dec: the feel of a press).
    val press = remember { Animatable(1f) }
    val pressScope = rememberCoroutineScope()
    val okDown = remember { booleanArrayOf(false) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // More minutes: onward in the reading direction.
    val onward = if (rtl) -1f else 1f
    // Read only while drawing, so a slide redraws the watch and nothing else.
    val at = animateFloatAsState(step.toFloat(), tween(280, easing = androidx.compose.animation.core.LinearOutSlowInEasing), label = "sleepWatch")
    val measurer = androidx.compose.ui.text.rememberTextMeasurer(24)
    val off = SleepOff
    val minutes = t("minutes")
    fun words(text: String, size: Int) = measurer.measure(text,
        androidx.compose.ui.text.TextStyle(fontSize = size.sp, fontWeight = FontWeight.Bold, fontFamily = GalsaFont), maxLines = 1, softWrap = false)
    val strapWords = remember(off, measurer) { SleepSteps.map { words(if (it == 0) off else "$it", if (it == 0) 30 else 40) } }
    // The watch shows what is really left (43 of 45); the strap keeps the choices.
    val faceWords = remember(off, left, measurer) {
        SleepSteps.mapIndexed { i, m -> words(if (m == 0) off else "${if (i == step) left else m}", if (m == 0) 62 else 76) }
    }
    val unit = remember(minutes, measurer) { words(minutes, 18) }

    /** [text] with its middle at [centre], made smaller when it is wider than [room]. */
    fun androidx.compose.ui.graphics.drawscope.DrawScope.word(
        text: androidx.compose.ui.text.TextLayoutResult, centre: Offset, room: Float, colour: Color, alpha: Float = 1f, zoom: Float = 1f
    ) {
        val fit = zoom * minOf(1f, room / text.size.width)
        withTransform({ translate(centre.x, centre.y); scale(fit, fit, Offset.Zero) }) {
            drawText(text, colour, Offset(-text.size.width / 2f, -text.size.height / 2f), alpha)
        }
    }

    Box(modifier.fillMaxWidth()) {
        Box(
            // A touch above the middle (owner, 22 Dec: exactly in it, it felt low).
            Modifier.align(Alignment.Center).offset(y = (-10).dp).fillMaxWidth().height(184.dp)
                .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
                .onFocusChanged { focused = it.isFocused }.focusable()
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect) {
                        if (event.type == KeyEventType.KeyDown) {
                            if (!okDown[0]) { okDown[0] = true; pressScope.launch { press.animateTo(.94f, tween(80)) } }
                        } else if (okDown[0]) {
                            // Leaves once OK is let go: the list's row would take the release as a press of its own.
                            okDown[0] = false
                            pressScope.launch { press.animateTo(.94f, tween(60)); press.animateTo(1f, tween(130)); onDone() }
                        }
                        return@onPreviewKeyEvent true
                    }
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val more = when (event.key) { Key.DirectionRight -> !rtl; Key.DirectionLeft -> rtl; else -> return@onPreviewKeyEvent false }
                    // Off already: toward the side list goes back to it (owner, 7 Dec: the line kept the key).
                    if (!more && step == 0) return@onPreviewKeyEvent false
                    val next = (if (more) step + 1 else step - 1).coerceAtMost(SleepSteps.lastIndex)
                    if (next != step) onSet(SleepSteps[next])
                    true
                }
        ) {
            // The strap, fading out at both ends (a layer of its own, so the fade takes the numbers with it).
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val near = 51.dp.toPx()  // half its height beside the watch
                val far = 71.dp.toPx()   // and at its ends
                val flat = cx - 84.dp.toPx()
                val strap = Path().apply {
                    moveTo(0f, cy - far)
                    cubicTo(flat * .35f, cy - near - 4.dp.toPx(), flat * .65f, cy - near, flat, cy - near)
                    lineTo(size.width - flat, cy - near)
                    cubicTo(size.width - flat * .65f, cy - near, size.width - flat * .35f, cy - near - 4.dp.toPx(), size.width, cy - far)
                    lineTo(size.width, cy + far)
                    cubicTo(size.width - flat * .35f, cy + near + 4.dp.toPx(), size.width - flat * .65f, cy + near, size.width - flat, cy + near)
                    lineTo(flat, cy + near)
                    cubicTo(flat * .65f, cy + near, flat * .35f, cy + near + 4.dp.toPx(), 0f, cy + far)
                    close()
                }
                drawPath(strap, Brush.verticalGradient(WatchStrap, cy - far, cy + far))
                drawPath(strap, Color.White.copy(alpha = .16f), style = Stroke(1.dp.toPx()))
                // The first number beside the watch, the ones after it closer together.
                fun place(d: Float): Float {
                    val a = kotlin.math.abs(d)
                    val x = if (a <= 1f) 148.dp.toPx() * a else 148.dp.toPx() + 80.dp.toPx() * (a - 1f)
                    return cx + onward * (if (d < 0) -x else x)
                }
                strapWords.forEachIndexed { i, text ->
                    val d = i - at.value
                    val a = kotlin.math.abs(d)
                    // Under the watch, or past the end of the strap.
                    if (a < .4f || a > 2.7f) return@forEachIndexed
                    val beyond = (a - 1f).coerceAtLeast(0f)
                    word(text, Offset(place(d), cy), 62.dp.toPx(), White, (.88f - .42f * beyond).coerceAtLeast(0f), 1f - .27f * beyond)
                }
                for (i in 0 until SleepSteps.lastIndex) {
                    val d = i + .5f - at.value
                    if (kotlin.math.abs(d) < 1f || kotlin.math.abs(d) > 2.4f) continue
                    drawLine(Color.White.copy(alpha = .16f), Offset(place(d), cy - 9.dp.toPx()), Offset(place(d), cy + 9.dp.toPx()),
                        3.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                }
                drawRect(Brush.horizontalGradient(0f to Color.Transparent, .24f to Color.Black, .76f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn)
            }
            // The watch over it.
            Canvas(Modifier.align(Alignment.Center).size(180.dp).graphicsLayer { scaleX = press.value; scaleY = press.value }) {
                fun block(inset: Dp, corner: Dp, brush: Brush) = drawRoundRect(brush, Offset(inset.toPx(), inset.toPx()),
                    Size(size.width - 2 * inset.toPx(), size.height - 2 * inset.toPx()), androidx.compose.ui.geometry.CornerRadius(corner.toPx()))
                block(0.dp, 49.dp, Brush.verticalGradient(if (focused) WatchRimFocused else WatchRim))
                block(3.dp, 46.dp, SolidColor(WatchBezel))
                block(8.dp, 41.dp, SolidColor(WatchFace))
                clipRect(12.dp.toPx(), 0f, size.width - 12.dp.toPx(), size.height) {
                    faceWords.forEachIndexed { i, text ->
                        val d = i - at.value
                        if (kotlin.math.abs(d) >= 1f) return@forEachIndexed
                        val x = size.width / 2f + onward * d * size.width * .93f
                        if (i == 0) word(text, Offset(x, size.height / 2f), 136.dp.toPx(), White)
                        else {
                            word(text, Offset(x, size.height / 2f - 10.dp.toPx()), 144.dp.toPx(), ActivePalette.current.number)
                            word(unit, Offset(x, size.height / 2f + 42.dp.toPx()), 120.dp.toPx(), Muted)
                        }
                    }
                }
            }
        }
        // Under the watch, which stays in the middle with it or without it.
        if (sleepAt > 0) {
            Row(Modifier.align(Alignment.Center).offset(y = 112.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t("Stops at"), color = Muted, fontSize = 18.sp, maxLines = 1)
                Spacer(Modifier.width(12.dp))
                Text(SimpleDateFormat("HH:mm", Locale.US).format(Date(sleepAt)), color = White, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        // One quiet line at the bottom, like Select several's (owner, 22 Dec).
        Text(t(if (small) "OK to confirm" else "OK or Back to confirm"), Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
            color = Muted.copy(alpha = .7f), fontSize = if (small) 17.sp else 13.sp, maxLines = 1)
    }
}

/** The set of choices of a Settings page: rounded blocks a little apart, no frame around them. */
@Composable
private fun ChoiceFrame(content: @Composable ColumnScope.() -> Unit) {
    // No frame any more (owner, 9 Dec, Gemini's look): the choices are rounded blocks of their own, a little apart.
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

/** One of Parental control's three squares: its icon, its name and, in mint, how many are in it. */
@Composable
private fun LockSquare(name: String, count: Int, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    val ink = if (focused) OnFocus else White
    Column(
        modifier.height(172.dp).clip(RoundedCornerShape(18.dp))
            .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(White.copy(alpha = .07f)))
            .onFocusChanged { focused = it.isFocused }.clickable(onClick = press).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Image(rememberVectorPainter(remember(name) { tabIcon(if (name == "Locked") "Parental control" else name) }), contentDescription = null,
            modifier = Modifier.size(38.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ink))
        Text(t(name), color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("$count", color = if (focused) OnFocus else ActivePalette.current.number, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

/** A tab of Parental control: its name and, in mint, how many are in it; the open one a faint fill. */
@Composable
private fun CountTab(label: String, count: Int?, open: Boolean, modifier: Modifier = Modifier, onFocus: () -> Unit, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    Row(
        modifier.height(44.dp).clip(RoundedCornerShape(14.dp))
            .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(White.copy(alpha = if (open) .12f else .07f)))
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus() }.clickable(onClick = press)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        // The name gives way to its count when short of room ("Verrouillées" hid its number).
        Text(t(label), Modifier.weight(1f, fill = false), color = if (focused) OnFocus else if (open) White else Muted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (count != null) Text("  $count", color = if (focused) OnFocus else ActivePalette.current.number, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** A box to pick one of several: a round tick before the chosen one. */
@Composable
private fun ChoiceBox(label: String, chosen: Boolean, modifier: Modifier = Modifier, centred: Boolean = false, compact: Boolean = false, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    Row(
        modifier.height(SettingHeight).clip(RoundedCornerShape(14.dp))
            // A soft rounded block (owner, 9 Dec, Gemini's look); the tick says which one is chosen.
            .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(White.copy(alpha = if (compact) 0f else .07f)))
            .onFocusChanged { focused = it.isFocused }.clickable(onClick = press)
            .padding(horizontal = if (compact) 10.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChoiceMark(chosen, focused, size = if (compact) 20.dp else 24.dp)
        Spacer(Modifier.width(if (compact) 8.dp else 12.dp))
        Text(label, Modifier.weight(1f), color = if (focused) OnFocus else if (chosen) White else White.copy(alpha = .7f), fontSize = if (compact) 15.sp else 17.sp,
            fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
            textAlign = if (centred) TextAlign.Center else TextAlign.Start, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * A programme with a reminder starts: a card in the top corner over whatever is on screen.
 * OK goes to its channel, Back stays. With [auto], its "go now" button fills over ten seconds
 * and then goes by itself.
 */
@Composable
private fun ReminderCard(due: Reminder, channelName: String, auto: Boolean, onGo: () -> Unit, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        // No dimming: the picture behind stays as it is.
        (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.setDimAmount(0f)
        val card = remember { FocusRequester() }
        // A dialog starts left-to-right: give it the app's own direction, so Arabic reads right
        // to left and the card sits in the reading corner.
        CompositionLocalProvider(LocalLayoutDirection provides if (LocalAppLanguage.current == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.TopEnd) {
            Column(
                Modifier.width(320.dp).clip(RoundedCornerShape(20.dp)).background(ActivePalette.current.panel)
                    .border(1.dp, White.copy(alpha = .2f), RoundedCornerShape(20.dp))
                    .focusRequester(card).focusable()
                    .onPreviewKeyEvent { event ->
                        val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
                        if (ok && event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) onGo()
                        ok
                    }
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BellGlyph(ActivePalette.current.number, 20.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(listOf(t("Starts now"), channelName).filter { it.isNotBlank() }.joinToString(" · "),
                        color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(due.title, Modifier.padding(top = 4.dp, bottom = 8.dp), color = White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!auto) Text(t("OK: go to the channel · Back: stay"), color = Muted, fontSize = 13.sp)
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    val fill = remember { androidx.compose.animation.core.Animatable(0f) }
                    val accent = ActivePalette.current.number
                    LaunchedEffect(Unit) {
                        fill.animateTo(1f, androidx.compose.animation.core.tween(ReminderCountdownMillis, easing = androidx.compose.animation.core.LinearEasing))
                        onGo()
                    }
                    Box(Modifier.clip(RoundedCornerShape(50)).background(White.copy(alpha = .12f))) {
                        Box(Modifier.matchParentSize().drawBehind {
                            val w = size.width * fill.value
                            // Fills from the reading side: right in Arabic, left otherwise.
                            val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - w else 0f
                            drawRect(accent, Offset(x, 0f), androidx.compose.ui.geometry.Size(w, size.height))
                        })
                        Text(t("OK: go now"), Modifier.padding(horizontal = 14.dp, vertical = 5.dp), color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(t("Back: stay"), color = Muted, fontSize = 13.sp)
                }
            }
        }
        }
        LaunchedEffect(Unit) { runCatching { card.requestFocus() } }
    }
}

/** How long a reminder's "go now" button takes to fill before it goes by itself. */
private const val ReminderCountdownMillis = 10_000

/** The reminder card's chime: one short sound on the media volume, so it follows the TV's own volume. */
private fun playReminderChime(context: android.content.Context) {
    runCatching {
        android.media.MediaPlayer.create(context, R.raw.reminder_chime)?.apply {
            setOnCompletionListener { it.release() }
            setOnErrorListener { player, _, _ -> player.release(); true }
            start()
        }
    }
}

/**
 * A minute before the sleep timer stops playback (owner, 22 Dec, option 1): a slim bar where the channel's bar sits, the
 * picture left clear; the owner's watch, small, counts the last seconds. OK adds half an hour, Back lets it stop.
 */
@Composable
private fun SleepWarning(until: Long, onMore: () -> Unit, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        val button = remember { FocusRequester() }
        fun secondsLeft() = ((until - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceIn(0, 60)
        var seconds by remember { mutableIntStateOf(secondsLeft()) }
        LaunchedEffect(until) { while (true) { seconds = secondsLeft(); if (seconds == 0) break; delay(((until - System.currentTimeMillis() - 1).coerceAtLeast(0L)) % 1000L + 5L) } }
        Box(Modifier.fillMaxSize().padding(bottom = 30.dp), contentAlignment = Alignment.BottomCenter) {
            Row(
                Modifier.width(570.dp).clip(RoundedCornerShape(20.dp)).background(BarGrey)
                    .border(1.dp, White.copy(alpha = .18f), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(50.dp).background(Brush.verticalGradient(WatchRimFocused), RoundedCornerShape(14.dp)).padding(1.5.dp)
                        .background(WatchFace, RoundedCornerShape(12.5.dp)),
                    contentAlignment = Alignment.Center
                ) { Text("$seconds", color = ActivePalette.current.number, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(t("Sleep timer"), color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t("Playback stops in a minute"), color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                WhiteButton("30 more minutes", Modifier.focusRequester(button), bright = true) { onMore() }
            }
        }
        LaunchedEffect(Unit) { runCatching { button.requestFocus() } }
    }
}

/**
 * One compact settings row: the name and its value on the start side, the action (if any) on the
 * end side. Every row takes focus, so the remote can always reach and scroll to the last one.
 */
@Composable
private fun SettingItem(title: String, value: String, action: String? = null, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress { onClick?.invoke() }
    // No growing on focus here: rows that change size while the page scrolls made it stutter.
    Row(
        modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
            .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(White.copy(alpha = .07f)))
            .onFocusChanged { focused = it.isFocused }
            .then(if (onClick != null) Modifier.clickable(onClick = press) else Modifier.focusable())
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(t(title), color = if (focused) OnFocus else White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(t(value), color = if (focused) OnFocus.copy(alpha = .75f) else Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (action != null) {
            Spacer(Modifier.width(12.dp))
            Text(t(action), color = if (focused) OnFocus else Accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("  ›", color = if (focused) OnFocus else Muted, fontSize = 18.sp)
        }
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String, modifier: Modifier = Modifier) = SettingItem(title, subtitle, modifier = modifier)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun FocusRow(
    title: String, trailing: String, selected: Boolean, modifier: Modifier = Modifier,
    /** Called when the row takes focus (Settings opens a section without a press). */
    onFocus: (() -> Unit)? = null,
    /** Shows the red "!" mark in place of the trailing text. */
    alert: Boolean = false,
    /** Something shown before the title (a country's flag). */
    leading: (@Composable () -> Unit)? = null,
    /** Picked up to be moved: larger, with a light frame. */
    lifted: Boolean = false,
    /** Lower rows with smaller text (the Settings sections). */
    compact: Boolean = false,
    /** The trailing text sits in a small rounded chip (the Settings list). */
    chip: Boolean = false,
    /** A compact row's height. */
    rowHeight: Dp = 36.dp,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    val scale by animateFloatAsState(if (lifted) 1.06f else if (pressed) .97f else if (focused && !heldArrow) 1.025f else 1f, spring(stiffness = 430f), label = "rowScale")
    // Compact rows about 40 dp (owner, 7 Dec, pick 2): eight entries in view instead of six.
    Row(modifier.fillMaxWidth().padding(vertical = if (compact) 1.dp else 4.dp).scale(scale).clip(RoundedCornerShape(15.dp))
        .border(if (lifted) 2.dp else 0.dp, if (lifted) White.copy(alpha = .85f) else Color.Transparent, RoundedCornerShape(15.dp))
        .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(if (selected) White.copy(alpha = .06f) else if (chip) White.copy(alpha = .055f) else Color.Transparent))
        .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus?.invoke() }.clickable(onClick = press)
        // One height for every compact row, Favorites' own (owner, 11 Dec): the larger ▸ made those rows' highlight thicker.
        .then(if (compact) Modifier.height(rowHeight) else Modifier)
        .padding(horizontal = 16.dp, vertical = if (compact) 0.dp else 15.dp), verticalAlignment = Alignment.CenterVertically) {
        if (leading != null) { leading(); Spacer(Modifier.width(11.dp)) }
        // A name too long for the row, while focused, runs slowly so it can be read whole, as on Apple TV (owner, 8 Dec);
        // only the focused row moves, and only when its name does not fit. The others keep their "…".
        Text(t(title), Modifier.weight(1f, fill = !alert).then(if (focused) Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1000, delayMillis = 1200, velocity = 36.dp) else Modifier),
            color = if (focused) OnFocus else if (selected) White else White.copy(alpha = .58f), fontSize = if (compact) 17.sp else 19.sp, fontWeight = if (focused || selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, softWrap = false, overflow = if (focused) TextOverflow.Clip else TextOverflow.Ellipsis)
        // The update dot sits right beside the word, as on the Settings tab.
        if (alert) { Spacer(Modifier.width(8.dp)); AlertBadge(); Spacer(Modifier.weight(1f)) } else if (chip) {
            if (trailing.isNotBlank()) Text(
                trailing, color = if (focused) OnFocus else White.copy(alpha = .72f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 220.dp).clip(CircleShape).background(if (focused) Color.Black.copy(alpha = .22f) else White.copy(alpha = .09f)).padding(horizontal = 12.dp, vertical = 2.dp)
            )
        } else Text(trailing, color = if (focused) OnFocus.copy(alpha = .75f) else Muted, fontSize = 16.sp)
    }
}

/** The side list's order ("By country", "By provider"): a small word taking little room (owner, 11 Dec). */
@Composable
private fun ListHeading(text: String) {
    Text(t(text), color = Muted, fontSize = 9.sp, lineHeight = 12.sp, letterSpacing = .6.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 16.dp, top = 5.dp, bottom = 2.dp))
}

/**
 * An empty page (no films, no series, no channels): a large light word for the page, one bold line,
 * a quiet explanation, and the actions, left-aligned beside a thin line. [big] and [message] are
 * translated here; [bold] comes translated.
 */
@Composable
private fun EmptyState(
    big: String, bold: String, message: String, button: String, onClick: () -> Unit,
    second: String? = null, onSecond: () -> Unit = {},
    /** A small drawing beside the explanation (the remote's ring on an empty Favourites). */
    picture: (@Composable () -> Unit)? = null
) {
    Box(Modifier.fillMaxSize().padding(start = 54.dp), contentAlignment = Alignment.CenterStart) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(White.copy(alpha = .14f)))
            Spacer(Modifier.width(24.dp))
            Column(Modifier.widthIn(max = 560.dp)) {
                Text(t(big), color = White.copy(alpha = .92f), fontSize = 54.sp, fontWeight = FontWeight.ExtraLight, maxLines = 1)
                Spacer(Modifier.height(10.dp))
                Text(bold, color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                if (picture != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    picture()
                    Spacer(Modifier.width(18.dp))
                    Text(t(message), Modifier.widthIn(max = 300.dp), color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
                } else Text(t(message), color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
                Spacer(Modifier.height(26.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    WhiteButton(button, onClick = onClick)
                    if (second != null) WhiteButton(second, onClick = onSecond)
                }
            }
        }
    }
}

@Composable
private fun WhiteButton(text: String, modifier: Modifier = Modifier, bright: Boolean = false, quiet: Boolean = false, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val (pressed, press) = rememberPress(onClick)
    val scale by animateFloatAsState(if (pressed) .95f else if (focused) 1.04f else 1f, spring(stiffness = 430f), label = "buttonScale")
    // Settings' buttons are secondary: small, see-through with a thin frame, lit only under the
    // remote. [bright] keeps the white one for a lone action that must be seen at once.
    Box(modifier.scale(scale).clip(CircleShape)
        .background(if (pressed) PressBrush else if (focused) FocusBrush else SolidColor(if (bright) White.copy(alpha = .82f) else Color.Transparent))
        // [quiet]: a last resort, smaller with a fainter frame.
        .border(1.dp, if (bright || focused) Color.Transparent else White.copy(alpha = if (quiet) .10f else .22f), CircleShape)
        .onFocusChanged { focused = it.isFocused }
        .clickable(onClick = press).padding(horizontal = if (bright) 26.dp else if (quiet) 14.dp else 18.dp, vertical = if (bright) 14.dp else if (quiet) 6.dp else 9.dp)) {
        Text(t(text), color = if (focused) OnFocus else if (bright) Ink else White.copy(alpha = if (quiet) .55f else .72f),
            fontSize = if (bright) 18.sp else if (quiet) 13.sp else 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}


/** The thin mint line that fills under the wordmark while something loads. */
@Composable
private fun LoadingLine(fill: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>) {
    val ink = ActivePalette.current.number
    // Read in the draw phase only, so nothing else is rebuilt while it fills; it starts where reading starts.
    Canvas(Modifier.width(136.dp).height(3.dp)) {
        val rtl = layoutDirection == LayoutDirection.Rtl
        val y = size.height / 2f
        val reach = size.width * fill.value
        drawLine(Color.White.copy(alpha = .12f), Offset(0f, y), Offset(size.width, y), size.height, androidx.compose.ui.graphics.StrokeCap.Round)
        if (reach > 0f) drawLine(ink, Offset(if (rtl) size.width else 0f, y), Offset(if (rtl) size.width - reach else reach, y), size.height, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/**
 * Covers the first moments after the app opens with the wordmark, until the saved list is back:
 * no empty "no channels" page flashing by. Gone for good once it fades out.
 */
@Composable
fun StartCover(state: TvState) {
    var done by remember { mutableStateOf(false) }
    var waited by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(8000); waited = true }
    val starting = !state.ready ||
        (state.playlistUrl.isNotBlank() && state.channels.isEmpty() && state.error == null && !waited)
    // A thin line fills under the wordmark while the app loads (owner, 8 Dec, instead of the dots): quickly at first,
    // then slower, never quite full until the list is ready; then it fills and the cover fades.
    val fill = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { fill.animateTo(.9f, tween(7000, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
    LaunchedEffect(starting) {
        if (!starting) { fill.animateTo(1f, tween(250)); done = true }
    }
    Hints.paused = !done
    AnimatedVisibility(visible = !done, enter = fadeIn(tween(0)), exit = fadeOut(tween(420))) {
        // Always near black (owner, 26 Dec: the grey was ugly): the backdrop chosen for the pages does not reach the opening.
        Box(Modifier.fillMaxSize().drawBehind { Backdrops.drawOpening(this) }, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(ActivePalette.current.wordmark), contentDescription = "galsa TV", modifier = Modifier.height(88.dp))
                Spacer(Modifier.height(24.dp))
                LoadingLine(fill)
            }
        }
    }
}
