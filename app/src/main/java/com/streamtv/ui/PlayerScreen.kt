package com.streamtv.ui

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.Tracks
import android.util.Log
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import com.streamtv.data.Channel
import com.streamtv.data.ChannelKind
import com.streamtv.data.kind
import com.streamtv.data.hasFavorite
import com.streamtv.data.EpgProgram
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

private val PlayerWhite = Color.White
private val PlayerMuted get() = ActivePalette.current.overlayMuted
private val PlayerGlassBorder = Color(0x33FFFFFF)
/** The channel bar on its own (no button under the remote) closes after this long (owner, 18 Dec: 3 s, was 4). */
private const val InfoBarMillis = 3000L
/** On the bar's small buttons or their menu, left alone this long, the bar closes. */
private const val TrackIdleMillis = 10_000L
/** With a guide, the info bar turns over to its back after this long. */
private const val ListIdleMillis = 8000L
private const val StallMillis = 15000L
/** The static is alone this long before the spinner shows on it (owner, 24 Dec: 3 s, no sound). */
private const val StaticAloneMillis = 3000L
/** Pauses before each automatic reconnect, then the error card. */
private val RetryPauses = longArrayOf(300, 1_000, 2_000, 3_000, 5_000, 8_000)

private enum class OverlayState { None, InfoBar, ChannelList }

/** requestFocus() throws while the target is not on screen yet; wait a few frames for it. */
private suspend fun FocusRequester.requestFocusSafely() {
    repeat(20) {
        if (runCatching { requestFocus() }.isSuccess) return
        withFrameNanos { }
    }
}

// The player is handed each stream as a MediaSource (headers, live settings), an API media3 marks unstable.
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun PlayerScreen(
    channel: Channel,
    channels: List<Channel>,
    queueTitle: String,
    allChannels: List<Channel>,
    recent: List<String>,
    programs: List<EpgProgram>,
    favorites: Set<String>,
    onBack: () -> Unit,
    onZap: (Int) -> Unit,
    onSelect: (Channel, List<Channel>, String) -> Unit,
    /** Holding OK opens the channel card (the same one as on the channel tiles). */
    onOptions: () -> Unit = {},
    /** A channel that does not answer: looks for a newer link; true when it found one, which then comes as [channel]. */
    onDeadLink: suspend (Channel) -> Boolean = { false },
    /** Programmes to be reminded of (see [reminderRecord]); OK on a coming one in the guide list toggles it. */
    reminders: Set<String> = emptySet(),
    onRemind: (EpgProgram) -> Unit = {}
) {
    val context = LocalContext.current
    // Live channels: a first-times tip on the remote's keys while watching.
    LaunchedEffect(Unit) {
        if (channel.kind() == ChannelKind.Live) Hints.offer(context, "player", "↑↓ change channel · ←→ channel list · Hold OK for options", HintPlace.AboveBar)
    }
    // In a right-to-left layout the panel sits on the right, so the arrow keys swap roles.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val side = if (rtl) 1 else -1
    // One player for the whole time the player is open: a channel change hands it the new stream
    // (below). A new player per channel, with the old one shut down on the main thread, held the
    // screen for a moment on every change: the bar's name trembled and zapping felt laggy.
    val player = remember { Players.create(context) }
    // The sound in the app's language when a channel offers several (Arabic and English commentary, say).
    val soundLanguage = LocalAppLanguage.current
    LaunchedEffect(player, soundLanguage) {
        Players.preferSound(player, soundLanguage)
        // Captions with no language (CEA-608) are always read, so the app knows whether any arrive;
        // they show only once the viewer turns subtitles on.
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setSelectUndeterminedTextLanguage(true).build()
    }
    var buffering by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    // The TV itself has no internet (owner, 18 Dec): the card shows the dinosaur biting the cable and the channel comes
    // back by itself once the internet returns. A failed address lookup counts toward it (see tvOffline).
    var offline by remember { mutableStateOf(false) }
    val lookupFailed = remember { booleanArrayOf(false) }
    // Whether this channel has shown a picture since it was opened: opening gets ten seconds
    // to answer (below); a channel that already played keeps the patient reconnects.
    var played by remember { mutableStateOf(false) }
    // Old-TV static between two channels (Settings › Backgrounds, off by default): only on a change of channel, never on
    // the first one opened nor on a channel that stops while playing. The spinner joins it once the channel is slow.
    var changed by remember { mutableStateOf(false) }
    val openedOne = remember { booleanArrayOf(false) }
    var slow by remember(channel.url) { mutableStateOf(false) }
    LaunchedEffect(channel.url) { delay(StaticAloneMillis); slow = true }
    LaunchedEffect(OldTv.on) { if (OldTv.on) withContext(Dispatchers.Default) { OldTv.noise } }
    var audioWarning by remember { mutableStateOf(false) }
    var autoRetries by remember { mutableIntStateOf(0) }
    var overlayState by remember { mutableStateOf(OverlayState.InfoBar) }
    var infoBarTick by remember { mutableIntStateOf(0) }
    // The channel's sound tracks and subtitles, for the small icons inside the info bar: sound
    // when there are two or more, subtitles when there are any. A second OK on the bar reaches them.
    var liveSounds by remember { mutableStateOf<List<Tracks.Group>>(emptyList()) }
    var liveTextTracks by remember { mutableStateOf<List<Tracks.Group>>(emptyList()) }
    // The picture as it really arrives, measured, not the name's "4K" (owner, 18 Dec): for the bar's quality button.
    var picture by remember { mutableStateOf<androidx.media3.common.Format?>(null) }
    // Streams always list a caption slot (CEA-608), even with nothing in it: such a track counts
    // only once text has really come on this channel. Tracks the stream names with a language count at once.
    var captionsSeen by remember { mutableStateOf(false) }
    val liveSubtitles = liveTextTracks.filter { group ->
        val format = group.getTrackFormat(0)
        captionsSeen || !format.label.isNullOrBlank() || format.language.let { !it.isNullOrBlank() && it != "und" }
    }
    // Subtitles on or off: the text is always read (see above), only shown when on. Kept between channels.
    var subtitlesShown by remember { mutableStateOf(false) }
    // The channel's programmes, for the guide list above the bar's "EPG" button: from the one on now
    // (those already over are left out: they cannot be watched again or reminded of). Worked out
    // again whenever the guide list opens, so it always starts at what is on at that moment.
    var guideOpenedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val guide = remember(channel.key, programs, guideOpenedAt) {
        channelGuide(channel, programs).filter { it.endEpochMillis > guideOpenedAt }
    }
    // Sound, subtitles and the TV guide appear only when the channel provides them.
    // The guide always last, at the bar's edge; sound and subtitles, which come from the stream a moment later, appear
    // beside it without moving it (owner, 12 Dec). No "More": the options stay on a held OK.
    // The picture's quality beside the guide once the first frame has come (owner, 18 Dec).
    val trackButtons = listOfNotNull("subtitles".takeIf { liveSubtitles.isNotEmpty() }, "audio".takeIf { liveSounds.size > 1 },
        "quality".takeIf { picture != null }, "guide".takeIf { guide.isNotEmpty() })
    // Where each icon sits across the screen, so its menu opens right above it.
    val trackButtonX = remember { mutableStateMapOf<String, Float>() }
    // The info bar's left and right edges across the screen: its menus open flush with its end (owner, 12 Dec).
    var barEdges by remember { mutableStateOf(0f to 0f) }
    // The button under the remote (-1: none), and the menu open above them ("audio", "subtitles" or null).
    var trackButton by remember { mutableIntStateOf(-1) }
    // The button just pressed with OK, sunk for a moment.
    var pressedButton by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pressedButton) { if (pressedButton != null) { delay(140); pressedButton = null } }
    var trackMenu by remember { mutableStateOf<String?>(null) }
    var trackMenuIndex by remember { mutableIntStateOf(0) }
    /** Plays sound [index], or shows subtitles [index] (0: none, then the channel's subtitles). */
    fun chooseTrack(menu: String, index: Int) {
        val params = player.trackSelectionParameters.buildUpon()
        if (menu == "audio") liveSounds.getOrNull(index)?.let {
            params.setOverrideForType(androidx.media3.common.TrackSelectionOverride(it.mediaTrackGroup, 0))
        } else if (index == 0) subtitlesShown = false
        else liveSubtitles.getOrNull(index - 1)?.let {
            subtitlesShown = true
            params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(androidx.media3.common.TrackSelectionOverride(it.mediaTrackGroup, 0))
        }
        player.trackSelectionParameters = params.build()
    }
    val playerFocusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }
    val currentChannelIndex = channels.indexOfFirst { it.key == channel.key }.coerceAtLeast(0)
    val current = playerProgram(channel, programs)

    // The lists the side panel can page through with left/right: only the list the channel was
    // opened from, Favorites and Last watched. Fewer pages, no going round in circles.
    val isLive = remember(channel.url) { channel.kind() == ChannelKind.Live }
    // Built off the main thread: sorting a whole playlist on every channel change made the
    // open panel stutter for a moment when a channel was picked.
    var liveLists by remember { mutableStateOf<List<Pair<String, List<Channel>>>>(listOf(queueTitle to channels)) }
    LaunchedEffect(allChannels, recent, favorites, queueTitle, channels, isLive) {
        val built = if (!isLive) listOf(queueTitle to channels) else withContext(Dispatchers.Default) { buildList {
            val live = allChannels.filter { it.kind() == ChannelKind.Live }
            val byKey = live.associateBy { it.key }
            val watched = recent.mapNotNull { byKey[it] }
            add(queueTitle to channels)
            val starred = live.filter { favorites.hasFavorite(it) }
            if (starred.isNotEmpty() && queueTitle != "Favorites") add("Favorites" to starred)
            if (watched.isNotEmpty() && queueTitle != "Last watched") add("Last watched" to watched)
        } }
        liveLists = built
    }
    // Keep the side panel's pages and their order stable for the entire time it is open.
    // Fresh recent-watch data is picked up the next time the viewer opens the panel.
    var frozenLists by remember { mutableStateOf<List<Pair<String, List<Channel>>>?>(null) }
    val lists = frozenLists ?: liveLists
    var listTitle by remember { mutableStateOf(queueTitle) }
    var listDirection by remember { mutableIntStateOf(1) }
    var listTick by remember { mutableIntStateOf(0) }
    // False right after opening (focus goes to the playing channel); true once the user pages.
    var listPaged by remember { mutableStateOf(false) }
    val listNameFocusRequester = remember { FocusRequester() }
    var nameFocused by remember { mutableStateOf(false) }
    // The list of lists, opened with OK on the list name.
    var pickerOpen by remember { mutableStateOf(false) }
    val lastBack = remember { longArrayOf(0L) }
    val lastStep = remember { longArrayOf(0L) }
    val okArmed = remember { booleanArrayOf(false) }
    // OK while watching: a short press acts on release, a held press opens the channel card.
    val okShort = remember { booleanArrayOf(false) }
    val listIndex = lists.indexOfFirst { it.first == listTitle }.coerceAtLeast(0)
    fun openList() {
        frozenLists = liveLists
        listTitle = queueTitle
        listPaged = false
        nameFocused = false
        pickerOpen = false
        listTick++
        overlayState = OverlayState.ChannelList
    }
    fun stepList(delta: Int) {
        if (lists.size < 2) return
        // A held arrow repeats many times a second; page at a calm pace so the slide of one
        // list finishes before the next begins, instead of piling animations on each other.
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastStep[0] < 260L) return
        lastStep[0] = now
        listDirection = delta
        // Paging is done on the list name: it takes focus, the channels below just follow.
        listPaged = true
        runCatching { listNameFocusRequester.requestFocus() }
        listTitle = lists[(listIndex + delta + lists.size) % lists.size].first
    }

    // The picture's view, and the app's own subtitle view over it.
    val playerView = remember { arrayOfNulls<PlayerView>(1) }
    // A fresh start always joins the stream at its live point, never where it dropped.
    fun restart() {
        failed = false
        offline = false
        lookupFailed[0] = false
        buffering = true
        player.stop()
        player.setMediaSource(Players.stream(context, channel.url))
        player.prepare()
        player.playWhenReady = true
    }
    // A dropped stream reconnects by itself, quietly, a few times with growing pauses (the spinner
    // stays up); the error card shows only if it still fails. Once it plays again the count starts
    // over, so a long match survives any number of short drops.
    val retryScope = rememberCoroutineScope()
    val retryJob = remember { arrayOfNulls<Job>(1) }
    val connectivity = remember { context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager }
    fun isOffline(): Boolean {
        val caps = runCatching { connectivity.activeNetwork?.let { connectivity.getNetworkCapabilities(it) } }.getOrNull()
        return tvOffline(caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
            caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true, lookupFailed[0])
    }
    fun onStreamProblem() {
        if (retryJob[0]?.isActive == true) return
        // Offline: no point in reconnecting now; the card waits for the internet instead.
        if (isOffline()) {
            player.stop()
            buffering = false
            offline = true
            failed = true
            return
        }
        // Failed again right after a new try: its link may be an old one (owner, 22 Dec: a refresh in Settings brought such channels back).
        if (autoRetries == 1) retryScope.launch { onDeadLink(channel) }
        if (autoRetries < RetryPauses.size) {
            val pause = RetryPauses[autoRetries]
            autoRetries++
            buffering = true
            // The last picture stays, frozen under the spinner, instead of a black flash on each try.
            playerView[0]?.setKeepContentOnPlayerReset(true)
            player.stop()
            retryJob[0] = retryScope.launch { delay(pause); restart() }
        } else {
            player.stop()
            buffering = false
            offline = isOffline()
            failed = true
        }
    }
    // Back online: a channel the offline card stopped starts again by itself.
    DisposableEffect(connectivity) {
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: android.net.Network, caps: android.net.NetworkCapabilities) {
                val online = !tvOffline(caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET),
                    caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED), lookupFailed[0])
                if (online) retryScope.launch { if (offline && failed) { autoRetries = 0; restart() } }
            }
        }
        val request = android.net.NetworkRequest.Builder().addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        runCatching { connectivity.registerNetworkCallback(request, callback) }
        onDispose { runCatching { connectivity.unregisterNetworkCallback(callback) } }
    }
    fun showInfoBar() {
        overlayState = OverlayState.InfoBar
        infoBarTick++
    }
    // A held up/down still zaps, but at a calm pace: each zap starts a new stream, and dozens a
    // second only pile up half-started downloads (which also drag the picture quality down).
    val lastZap = remember { longArrayOf(0L) }
    fun zap(delta: Int, held: Boolean) {
        val now = android.os.SystemClock.uptimeMillis()
        if (held && now - lastZap[0] < 350L) return
        lastZap[0] = now
        onZap(delta)
        showInfoBar()
    }

    // Keep the audio warning visible for the whole channel session.
    // It is cleared only when channel.url changes below.

    // A channel change (and the first channel): the same player takes the new stream at its live
    // point; a retry still pending for the previous channel is dropped.
    LaunchedEffect(channel.url) {
        retryJob[0]?.cancel()
        failed = false
        offline = false
        lookupFailed[0] = false
        played = false
        changed = openedOne[0]
        openedOne[0] = true
        audioWarning = false
        liveSounds = emptyList(); liveTextTracks = emptyList(); captionsSeen = false; picture = null
        trackButton = -1; trackMenu = null
        buffering = true
        autoRetries = 0
        // Another channel: its first picture comes on black, not on the last one's frozen frame.
        playerView[0]?.setKeepContentOnPlayerReset(false)
        player.stop()
        player.setMediaSource(Players.stream(context, channel.url))
        player.prepare()
        player.playWhenReady = true
    }
    // The player's listener and the lifecycle observer live as long as the player, so they call
    // the newest versions of these (made for the channel now playing), not the first ones.
    val streamProblem by rememberUpdatedState(newValue = { onStreamProblem() })
    val restartNow by rememberUpdatedState(newValue = { restart() })
    val captionView = remember { arrayOfNulls<androidx.media3.ui.SubtitleView>(1) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            // Live subtitles (CEA-608 above all) carry their own place, width and size, which threw
            // them off the side of the screen. Their lines are shown instead as one centred block,
            // wrapped, at the bottom, in the same size as on films. Pictures (DVB) are left as they are.
            // They go to the app's own subtitle view only: PlayerView also drew every update in its
            // own view first, so captions shook, jumped around, blinked and sometimes showed twice.
            override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                if (cueGroup.cues.any { !it.text.isNullOrBlank() || it.bitmap != null }) captionsSeen = true
                val view = captionView[0] ?: return
                val cues = cueGroup.cues
                if (cues.isEmpty() || cues.any { it.text == null }) { view.setCues(cues); return }
                // Roll-up captions repeat and pile lines: the last two different lines are enough.
                val lines = cues.flatMap { it.text.toString().lines() }.map { it.trim() }.filter { it.isNotEmpty() }.distinct().takeLast(2)
                view.setCues(if (lines.isEmpty()) emptyList() else listOf(androidx.media3.common.text.Cue.Builder().setText(lines.joinToString("\n")).build()))
            }
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                picture = player.videoFormat?.takeIf { it.width > 0 && it.height > 0 }
            }
            override fun onTracksChanged(tracks: Tracks) {
                val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                val formats = audioGroups.flatMap { group -> (0 until group.length).map { index ->
                    val format = group.getTrackFormat(index)
                    "${format.sampleMimeType ?: "unknown"}/${format.codecs ?: "unknown"}${if (group.isTrackSelected(index)) " [selected]" else ""}"
                } }
                Log.i("STV-Audio", "${channel.name}: ${if (formats.isEmpty()) "no audio tracks" else formats.joinToString()}")
                if (player.playbackState == Player.STATE_READY && audioGroups.isEmpty()) audioWarning = true
                liveSounds = audioGroups.filter { it.isSupported }
                liveTextTracks = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> buffering = true
                    Player.STATE_READY -> {
                        buffering = false; failed = false; autoRetries = 0; played = true
                        val hasAudio = player.currentTracks.groups.any { it.type == C.TRACK_TYPE_AUDIO }
                        if (!hasAudio) audioWarning = true
                    }
                    Player.STATE_ENDED -> streamProblem()
                    else -> Unit
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                Log.e("STV-Audio", "${channel.name}: playback error ${error.errorCodeName}: ${error.message}", error)
                val causeText = generateSequence<Throwable>(error) { it.cause }.joinToString(" ") { it.javaClass.simpleName + ": " + (it.message ?: "") }
                if (causeText.contains("audio", ignoreCase = true) || causeText.contains("decoder", ignoreCase = true)) audioWarning = true
                if (causeText.contains("UnknownHostException")) lookupFailed[0] = true
                streamProblem()
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    // Home (or anything else that takes the app off screen) stops playback, sound included;
    // coming back starts the channel again.
    val lifecycleOwner = LocalLifecycleOwner.current
    val stoppedInBackground = remember { booleanArrayOf(false) }
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    stoppedInBackground[0] = true
                    retryJob[0]?.cancel()
                    buffering = false
                    player.playWhenReady = false
                    player.stop()
                }
                Lifecycle.Event.ON_START -> if (stoppedInBackground[0]) {
                    stoppedInBackground[0] = false
                    restartNow()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Opening a channel: ten seconds to show a picture, then the card says it does not answer
    // instead of the spinner turning for the better part of a minute (owner, 12 Dec). The retries
    // above still run inside those ten seconds; a channel that already played is not on this clock.
    LaunchedEffect(channel.url, failed) {
        if (!played && !failed) {
            delay(10_000)
            // Before giving up, a little longer for the playlist to come with a newer link; the channel then starts over with it.
            if (!played && !isOffline() && withTimeoutOrNull(15_000) { onDeadLink(channel) } == true) return@LaunchedEffect
            if (!played) {
                retryJob[0]?.cancel()
                player.stop()
                buffering = false
                offline = isOffline()
                failed = true
            }
        }
    }
    // A stream that buffers forever is treated like a broken one.
    LaunchedEffect(player, channel.url, buffering, failed, autoRetries) {
        if (buffering && !failed) {
            delay(StallMillis)
            onStreamProblem()
        }
    }
    // Picture and sound that stop with no error and no spinner (the stream's clock jumped, often
    // when the provider restarts the channel) left the player "playing" a still frame for good:
    // if the position stands still for 3 s, the channel starts again, as when the viewer zaps back.
    LaunchedEffect(player, channel.url, buffering, failed) {
        if (buffering || failed) return@LaunchedEffect
        var last = -1L
        var still = 0
        while (true) {
            delay(1_000)
            val position = player.currentPosition
            if (player.playWhenReady && player.playbackState == Player.STATE_READY && position == last) {
                if (++still >= 3) { onStreamProblem(); return@LaunchedEffect }
            } else still = 0
            last = position
        }
    }

    LaunchedEffect(channel.key) { if (overlayState != OverlayState.ChannelList) showInfoBar() }
    LaunchedEffect(subtitlesShown) {
        captionView[0]?.visibility = if (subtitlesShown) android.view.View.VISIBLE else android.view.View.GONE
    }
    // Subtitles move up above the info bar (and its small buttons) while it shows.
    LaunchedEffect(overlayState) {
        captionView[0]?.setBottomPaddingFraction(
            // Live channels put news tickers and headline bands in their bottom quarter:
            // subtitles sit just above it, where the picture is free.
            if (overlayState == OverlayState.InfoBar) .30f else .27f
        )
    }
    // On the small buttons or their menu the bar stays longer, and goes with them after 10 s without a key (owner, 12 Dec).
    val onTrackButtons = trackButton >= 0 || trackMenu != null
    LaunchedEffect(overlayState, infoBarTick, onTrackButtons) {
        if (overlayState == OverlayState.InfoBar) {
            delay(if (onTrackButtons) TrackIdleMillis else InfoBarMillis)
            if (overlayState == OverlayState.InfoBar) { trackButton = -1; trackMenu = null; overlayState = OverlayState.None }
        }
    }
    // The list stays open after choosing a channel and closes only when left alone for a while.
    LaunchedEffect(overlayState, listTick) {
        if (overlayState == OverlayState.ChannelList) {
            delay(ListIdleMillis)
            if (overlayState == OverlayState.ChannelList) overlayState = OverlayState.None
        }
    }
    val showErrorCard = failed && overlayState != OverlayState.ChannelList
    // Left alone for a minute, the error card steps back to the channels (focus on this one),
    // rather than staying up for ever or zapping on by itself. Any key starts the minute again.
    var keyTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(showErrorCard, keyTick) {
        if (showErrorCard) { delay(60_000); onBack() }
    }
    LaunchedEffect(overlayState == OverlayState.ChannelList, showErrorCard) {
        when {
            overlayState == OverlayState.ChannelList -> Unit
            showErrorCard -> retryFocusRequester.requestFocusSafely()
            else -> playerFocusRequester.requestFocusSafely()
        }
    }

    // Back from the channels goes to the list name, from the list name it closes the panel.
    fun backInList() {
        when {
            pickerOpen -> {
                pickerOpen = false
                listPaged = true
                nameFocused = true
                runCatching { listNameFocusRequester.requestFocus() }
            }
            nameFocused -> overlayState = OverlayState.None
            else -> {
                // Set directly so the next Back always closes, even if focus could not move.
                nameFocused = true
                runCatching { listNameFocusRequester.requestFocus() }
            }
        }
    }
    // Back: closes the channel list, else hides the info bar at the bottom, and only then leaves the player.
    fun back() {
        // The same press can arrive twice (as a key and as a system back); count it once, or the
        // second would leave the player right after the first hid the bar or closed the list.
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastBack[0] < 300L) return
        lastBack[0] = now
        // From the sound/subtitle menu back to its button, from the buttons back to the bar.
        if (trackMenu != null) { trackMenu = null; return }
        if (trackButton >= 0) { trackButton = -1; return }
        when (overlayState) {
            OverlayState.ChannelList -> backInList()
            OverlayState.InfoBar -> overlayState = OverlayState.None
            else -> onBack()
        }
    }
    BackHandler { back() }

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .focusRequester(playerFocusRequester).focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) keyTick++
                val listOpen = overlayState == OverlayState.ChannelList
                if (event.type == KeyEventType.KeyUp) {
                    return@onPreviewKeyEvent when (event.key) {
                        // Back is fully handled on key down; swallow the release so nothing else reacts.
                        Key.Back -> true
                        // The list of lists opens on release, so the same press cannot also pick a row in it.
                        Key.Enter, Key.NumPadEnter, Key.DirectionCenter, Key.ButtonSelect -> when {
                            okArmed[0] -> { okArmed[0] = false; pickerOpen = true; true }
                            okShort[0] -> {
                                okShort[0] = false
                                // Short press only shows the info bar; favourites are in the hold-OK options.
                                // With the bar already up, it goes to the buttons, on EPG at the edge first (owner, 12 Dec).
                                if (overlayState == OverlayState.InfoBar && trackButtons.isNotEmpty()) trackButton = trackButtons.size - 1 else showInfoBar()
                                true
                            }
                            else -> false
                        }
                        else -> false
                    }
                }
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (listOpen) listTick++
                // On the sound/subtitle buttons or their menu, the keys move there (Back goes through back()).
                if (onTrackButtons) infoBarTick++
                if (event.key != Key.Back && onTrackButtons) {
                    val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
                    val first = event.nativeKeyEvent.repeatCount == 0
                    val menu = trackMenu
                    if (menu != null) {
                        val rows = when (menu) { "audio" -> liveSounds.size; "guide" -> guide.size; else -> liveSubtitles.size + 1 }
                        when {
                            // The quality card only shows the picture: OK closes it.
                            menu == "quality" -> if (ok && first) trackMenu = null
                            event.key == Key.DirectionUp -> trackMenuIndex = (trackMenuIndex - 1).coerceAtLeast(0)
                            event.key == Key.DirectionDown -> trackMenuIndex = (trackMenuIndex + 1).coerceAtMost((rows - 1).coerceAtLeast(0))
                            // In the guide, OK on a coming programme sets (or clears) a reminder; on others it closes the list.
                            ok && first && menu == "guide" -> guide.getOrNull(trackMenuIndex)
                                ?.takeIf { it.startEpochMillis > System.currentTimeMillis() }?.let(onRemind) ?: run { trackMenu = null }
                            ok && first -> { chooseTrack(menu, trackMenuIndex); trackMenu = null }
                        }
                    } else when {
                        event.key == Key.DirectionLeft || event.key == Key.DirectionRight -> {
                            val step = if ((event.key == Key.DirectionRight) != rtl) 1 else -1
                            trackButton = (trackButton + step).coerceIn(0, (trackButtons.size - 1).coerceAtLeast(0))
                        }
                        ok && first -> trackButtons.getOrNull(trackButton)?.let { name ->
                            pressedButton = name
                            trackMenu = name
                            trackMenuIndex = if (name == "audio") liveSounds.indexOfFirst { it.isSelected }.coerceAtLeast(0)
                                // The guide opens on what is on now (or the first to come).
                                else if (name == "guide") { guideOpenedAt = System.currentTimeMillis(); 0 }
                                else if (subtitlesShown) liveSubtitles.indexOfFirst { it.isSelected } + 1 else 0
                        }
                        // Up or down leaves the buttons; channels change again from the next press.
                        event.key == Key.DirectionUp || event.key == Key.DirectionDown -> trackButton = -1
                    }
                    return@onPreviewKeyEvent true
                }
                when (event.key) {
                    // With the channel list open, CH+ / CH− page through it instead (handled by the list).
                    Key.ChannelUp -> if (listOpen) false else { zap(1, event.nativeKeyEvent.repeatCount > 0); true }
                    Key.ChannelDown -> if (listOpen) false else { zap(-1, event.nativeKeyEvent.repeatCount > 0); true }
                    // Handled here, before the system moves focus on its own for the Back key.
                    Key.Back -> { back(); true }
                    Key.DirectionUp -> if (listOpen) false else { zap(1, event.nativeKeyEvent.repeatCount > 0); true }
                    Key.DirectionDown -> if (listOpen) false else { zap(-1, event.nativeKeyEvent.repeatCount > 0); true }
                    // On the list name, left/right page between lists; on the channels they close the panel.
                    // "Open" is the arrow pointing at the panel's side of the screen.
                    Key.DirectionLeft, Key.DirectionRight -> {
                        val step = if ((event.key == Key.DirectionRight) != rtl) 1 else -1
                        // A held arrow repeats many times a second. Only paging the lists uses the
                        // repeats; opening and closing the panel take the first press only, so a held
                        // arrow opens the panel once and leaves it open instead of flashing it on and off.
                        val held = event.nativeKeyEvent.repeatCount > 0
                        when {
                            listOpen && pickerOpen -> true
                            listOpen && nameFocused -> { stepList(step); true }
                            held -> true
                            listOpen -> { overlayState = OverlayState.None; true }
                            showErrorCard -> false
                            // Either arrow brings the list up; the same arrow puts it away again.
                            else -> { openList(); true }
                        }
                    }
                    // OK only brings up the info bar; the channel list opens with the arrow key.
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter,
                    Key.ButtonSelect -> when {
                        // OK on the list name opens the list of lists (on release, see above).
                        listOpen && nameFocused && !pickerOpen -> { okArmed[0] = true; true }
                        listOpen || showErrorCard -> false
                        // First key down arms a short press; a repeat means the key is being held.
                        event.nativeKeyEvent.repeatCount == 0 -> { okShort[0] = true; true }
                        okShort[0] -> {
                            okShort[0] = false
                            // The card opens in its own window, which also takes the release of this press.
                            // The info bar steps away so the two never sit on top of each other.
                            overlayState = OverlayState.None
                            onOptions()
                            true
                        }
                        else -> true
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                PlayerView(it).apply {
                    playerView[0] = this
                    // Never shown: subtitles are drawn by the app's own view below.
                    subtitleView?.visibility = android.view.View.GONE
                    this.player = player
                    // The screen stays on while a channel is on screen, not while browsing menus.
                    keepScreenOn = true
                    useController = false
                    isFocusable = false
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                }
            },
            update = { it.player = player }
        )
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                androidx.media3.ui.SubtitleView(it).apply {
                    captionView[0] = this
                    Players.styleSubtitles(this)
                    // On live channels: smaller, on a light see-through dark box, readable over any picture.
                    setStyle(androidx.media3.ui.CaptionStyleCompat(
                        android.graphics.Color.WHITE, 0x73000000, android.graphics.Color.TRANSPARENT,
                        androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_NONE, android.graphics.Color.TRANSPARENT, null
                    ))
                    setFractionalTextSize(androidx.media3.ui.SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * .72f)
                    visibility = if (subtitlesShown) android.view.View.VISIBLE else android.view.View.GONE
                }
            }
        )

        val static = OldTv.on && changed && buffering && !played && !failed
        AnimatedVisibility(static, enter = EnterTransition.None, exit = fadeOut(tween(130))) { OldTvStatic(slow) }

        if (audioWarning) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 22.dp, end = 22.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ActivePalette.current.panel)
                    .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(audioWarningText(LocalAppLanguage.current), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        if (buffering && !failed && (slow || !static)) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center).size(46.dp),
                color = PlayerWhite.copy(alpha = .9f),
                trackColor = PlayerWhite.copy(alpha = .14f),
                strokeWidth = 3.dp
            )
        }

        if (showErrorCard) {
            // Back to the card from before the dinosaurs (owner, 21 Dec), with its no-internet version: the line on top,
            // the channel's name, a quieter line, and the two buttons each on its own. Offline, the second button opens
            // the TV's network settings.
            Column(
                Modifier.align(Alignment.Center).width(360.dp).clip(RoundedCornerShape(22.dp))
                    .background(ActivePalette.current.panel)
                    .border(1.dp, PlayerGlassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(t(if (offline) "No internet connection" else "Can't play this channel"), color = PlayerWhite, fontSize = 19.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(5.dp))
                Text(channelDisplayName(channel.name), color = PlayerMuted, fontSize = 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                // Its own direction from its words: in Arabic the full stop ends up on the left.
                Text(t(if (offline) "Back by itself once you're online." else whyNotPlaying(channel.name)),
                    color = PlayerMuted, fontSize = 13.sp, textAlign = TextAlign.Center,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Content))
                Spacer(Modifier.height(16.dp))
                // The two buttons the same width in one frame across the card (owner, 21 Dec, option 4: one was wider
                // than the other); the green slides from one to the other, like the white square between the tabs.
                var focusedButton by remember { mutableStateOf(-1) }
                BoxWithConstraints(
                    Modifier.fillMaxWidth().clip(CircleShape).background(Color(0x14FFFFFF))
                        .border(1.dp, Color(0x24FFFFFF), CircleShape).padding(5.dp)
                ) {
                    val half = (maxWidth - 6.dp) / 2
                    val slide by animateDpAsState(if (focusedButton == 1) half + 6.dp else 0.dp,
                        tween(280, easing = androidx.compose.animation.core.LinearOutSlowInEasing), label = "errorCardFocus")
                    if (focusedButton >= 0) Box(Modifier.offset(x = slide).width(half).height(40.dp).clip(CircleShape)
                        .background(ActivePalette.current.lit))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        fun onFocus(i: Int, on: Boolean) { if (on) focusedButton = i else if (focusedButton == i) focusedButton = -1 }
                        CardButton("Retry", Modifier.weight(1f).focusRequester(retryFocusRequester), focusedButton == 0, { onFocus(0, it) }) {
                            autoRetries = 0; restart()
                        }
                        if (offline) CardButton("Network settings", Modifier.weight(1f), focusedButton == 1, { onFocus(1, it) }) {
                            runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) }
                                .onFailure { runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS)) } }
                        }
                        else CardButton("Next channel", Modifier.weight(1f), focusedButton == 1, { onFocus(1, it) }) { onZap(1) }
                    }
                }
            }
        }

        // The info bar never coexists with the channel list and never changes size. The channel's
        // guide is behind its "EPG" button (a list above the bar), so the bar itself never turns over.
        if (overlayState != OverlayState.ChannelList) AnimatedVisibility(
            visible = overlayState == OverlayState.InfoBar,
            // Drawn 10% smaller, all of it shrunk together, nothing cut; still 32 dp off the bottom; 5% shorter since (owner, 12 Dec).
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp).fillMaxWidth(.6175f).height(72.dp)
                .graphicsLayer { scaleX = .9f; scaleY = .9f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f) },
            enter = fadeIn(animationSpec = tween(260)) +
                slideInVertically(animationSpec = spring(dampingRatio = .82f, stiffness = 360f)) { it / 2 },
            exit = fadeOut(animationSpec = tween(220)) +
                slideOutVertically(animationSpec = tween(220)) { it / 3 }
        ) {
            // The owner's grey card (12 Dec, from a picture he chose): flat grey, 25% see-through, soft corners, a thin
            // rim lighter below; the number alone in green, a thin line, the name and what is on; on the right the
            // buttons as grey pills of one size, the guide at the edge.
            val shape = RoundedCornerShape(20.dp)
            val card = Modifier.fillMaxSize()
                .onGloballyPositioned { val b = it.boundsInRoot(); if (barEdges != b.left to b.right) barEdges = b.left to b.right }
                .clip(shape)
                .background(BarGrey)
                .border(1.dp, Brush.verticalGradient(listOf(PlayerWhite.copy(alpha = .10f), PlayerWhite.copy(alpha = .22f))), shape)
                .padding(horizontal = 16.dp)
            Row(card, verticalAlignment = Alignment.CenterVertically) {
                // Room for three digits, so the bar keeps still while zapping; only a fourth widens it.
                Box(Modifier.widthIn(min = 44.dp).animateContentSize(spring(dampingRatio = .85f, stiffness = 420f)), contentAlignment = Alignment.Center) {
                    Text((currentChannelIndex + 1).toString(), color = ActivePalette.current.number, fontSize = 26.sp,
                        lineHeight = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFeatureSettings = "tnum",
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ))
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.width(1.dp).height(34.dp).background(PlayerWhite.copy(alpha = .16f)))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    // The provider's decoration left out ("SY : Syria TV 4K" -> "Syria TV 4K", "سوريا ➤ Syria" -> one half).
                    val language = LocalAppLanguage.current
                    // 5% larger (owner, 18 Dec).
                    Text(channelDisplayName(tidyName(channel.name, language)), color = PlayerWhite, fontSize = 17.85.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // What is on now, up to a little before the programme line (owner, 23 Dec: the group's short room cut it);
                    // without a guide, the group (and the quality) as before.
                    Text(current?.title ?: barLabel(tidyName(channel.group, language), channelQuality(channel.name)),
                        if (current != null) Modifier else Modifier.widthIn(max = BarLabelWidth), color = PlayerMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(12.dp))
                // The buttons, and under them how far the programme on now has gone: as wide as all three buttons from the
                // start, so it does not grow as sound and subtitles appear (owner, 12 Dec); the buttons keep to the edge.
                Column(horizontalAlignment = Alignment.End) {
                Row {
                // Subtitles and sound with the language in use, then the guide at the edge.
                trackButtons.forEachIndexed { index, name ->
                    val lit = trackButton == index || trackMenu == name
                    // A grey pill, its marks a little dimmed (owner, 12 Dec: they glared); under the remote white with dark marks.
                    val ink = if (lit) BarInk else PlayerWhite.copy(alpha = .78f)
                    val code = when (name) {
                        // Off: the icon alone, as subtitles are mostly off.
                        "subtitles" -> if (subtitlesShown) liveSubtitles.indexOfFirst { it.isSelected }.let { trackCode(liveSubtitles.getOrNull(it), it) } else ""
                        "audio" -> liveSounds.indexOfFirst { it.isSelected }.let { trackCode(liveSounds.getOrNull(it), it) }
                        else -> ""
                    }
                    if (index > 0) Spacer(Modifier.width(6.dp))
                    val scale by animateFloatAsState(if (pressedButton == name) .95f else 1f, spring(stiffness = 500f), label = "barButton")
                    Row(
                        Modifier.onGloballyPositioned { val x = it.positionInRoot().x + it.size.width / 2f; if (trackButtonX[name] != x) trackButtonX[name] = x }
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .size(width = BarButtonWidth, height = 30.dp).clip(CircleShape)
                            .background(if (lit) PlayerWhite else PlayerWhite.copy(alpha = .12f)),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (name) {
                            "guide" -> BarLetters("EPG", ink)
                            "quality" -> BarLetters(picture?.let { pictureQuality(it.width, it.height) }.orEmpty(), ink)
                            "subtitles" -> BarLetters("CC", ink)
                            // Smaller beside a language, so both fit the pill.
                            else -> TrackGlyph(name, ink, if (code.isNotEmpty()) 13.dp else 16.dp)
                        }
                        if (code.isNotEmpty()) Text(code, Modifier.padding(start = 4.dp), color = ink, fontSize = 12.sp, lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1,
                            style = androidx.compose.ui.text.TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
                    }
                }
                }
                // Without a guide, nothing.
                if (current != null) {
                    val progress = ((System.currentTimeMillis() - current.startEpochMillis).toFloat() /
                        (current.endEpochMillis - current.startEpochMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.width(BarButtonWidth * 3 + 12.dp).height(3.dp).clip(CircleShape).background(ActivePalette.current.progressLeft)) {
                        Box(Modifier.fillMaxWidth(progress).height(3.dp).clip(CircleShape).background(ActivePalette.current.progressDone))
                    }
                }
                }
            }
        }

        // The sound or subtitle menu opens right above its icon in the bar, in the bar's own style.
        // The last menu opened, kept while it fades out so it neither goes blank nor jumps away.
        val shown = remember { arrayOf("audio") }
        trackMenu?.let { shown[0] = it }
        val wheelHalf = with(androidx.compose.ui.platform.LocalDensity.current) { ((if (shown[0] == "guide") GuideWheelWidth else TrackWheelWidth) / 2).toPx() }
        AnimatedVisibility(
            visible = overlayState == OverlayState.InfoBar && trackMenu != null,
            modifier = Modifier.align(androidx.compose.ui.AbsoluteAlignment.BottomLeft).padding(bottom = 112.dp)
                // Flush with the bar's end, where EPG sits (its left end in Arabic), instead of centred on the button.
                .absoluteOffset { IntOffset((if (rtl) barEdges.first else barEdges.second - 2 * wheelHalf).roundToInt().coerceAtLeast(0), 0) },
            enter = fadeIn(tween(160)), exit = fadeOut(tween(140))
        ) {
            val language = LocalAppLanguage.current
            fun label(group: Tracks.Group, index: Int, word: String): String {
                val format = group.getTrackFormat(0)
                val code = format.language?.takeIf { it.isNotBlank() && it != "und" }
                val name = format.label?.takeIf { it.isNotBlank() }
                    ?: code?.let { java.util.Locale(it).getDisplayLanguage(java.util.Locale(language)).replaceFirstChar { c -> c.uppercase() } }
                    ?: "$word ${index + 1}"
                return if (group.type == C.TRACK_TYPE_AUDIO && format.channelCount >= 6) "$name 5.1" else name
            }
            val audioWord = t("Audio")
            val subtitleWord = t("Subtitles")
            if (shown[0] == "quality") picture?.let { QualityCard(it) }
            else if (shown[0] == "guide") GuideWheel(guide, trackMenuIndex, reminders.filter { it.startsWith(channel.key + "\t") }.mapNotNullTo(HashSet()) { Reminder.of(it)?.start })
            else if (shown[0] == "audio") TrackWheel(audioWord, liveSounds.mapIndexed { i, g -> MenuRow(label(g, i, audioWord), checked = g.isSelected) }, trackMenuIndex)
            else TrackWheel(subtitleWord, listOf(MenuRow(t("Off"), checked = !subtitlesShown)) +
                liveSubtitles.mapIndexed { i, g -> MenuRow(label(g, i, subtitleWord), checked = subtitlesShown && g.isSelected) }, trackMenuIndex)
        }

        AnimatedVisibility(
            visible = overlayState == OverlayState.ChannelList,
            // The main pages' glass panel: same place and size (owner, 16 Dec).
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 25.dp).offset(y = 2.dp).width(317.dp).height(472.dp),
            enter = slideInHorizontally(initialOffsetX = { side * it },
                animationSpec = spring(dampingRatio = .86f, stiffness = 300f)) + fadeIn(tween(220)),
            exit = slideOutHorizontally(targetOffsetX = { side * it }, animationSpec = tween(220)) + fadeOut(tween(180))
        ) {
            Column(
                // The main panel's glass, darker over the video (owner, 16 Dec: 95%).
                Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    .background(PanelGlass.copy(alpha = .95f)).background(PanelShine)
                    .border(1.dp, PanelEdge, RoundedCornerShape(14.dp))
                    .padding(top = 8.dp)
            ) {
                val many = lists.size > 1
                val pop = remember { Animatable(1f) }
                LaunchedEffect(listTitle) {
                    if (listPaged) {
                        pop.snapTo(1.07f)
                        pop.animateTo(1f, spring(dampingRatio = .6f, stiffness = 420f))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(18.dp))
                        .background(if (nameFocused) Color(0x29FFFFFF) else Color.Transparent)
                        .border(1.dp, if (nameFocused) Color(0x66FFFFFF) else Color.Transparent, RoundedCornerShape(18.dp))
                        .focusRequester(listNameFocusRequester)
                        .onFocusChanged { nameFocused = it.isFocused }
                        .focusable()
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val arrow = if (!many || pickerOpen) 0f else if (nameFocused) 1f else .5f
                    Text(if (rtl) "›" else "‹", color = PlayerWhite.copy(alpha = arrow), fontSize = 17.sp)
                    AnimatedContent(
                        targetState = listTitle,
                        modifier = Modifier.weight(1f).scale(pop.value),
                        transitionSpec = {
                            (slideInHorizontally(tween(180)) { listDirection * it / 4 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(120)) { -listDirection * it / 4 } + fadeOut(tween(100)))
                        },
                        label = "listTitle"
                    ) { title ->
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t(title), color = PlayerWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
                            val size = lists.firstOrNull { it.first == title }?.second?.size ?: 0
                            Text(if (size == 1) "1 ${t("channel")}" else "$size ${t("channels")}", color = Color(0x99FFFFFF), fontSize = 9.sp, maxLines = 1, lineHeight = 11.sp)
                        }
                    }
                    Text(if (rtl) "‹" else "›", color = PlayerWhite.copy(alpha = arrow), fontSize = 17.sp)
                }
                // The main panel's thin line under its tabs.
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp).height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .14f), Color.Transparent))))
                AnimatedContent(
                    targetState = if (pickerOpen) ListPickerKey else listTitle,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        (slideInHorizontally(tween(200)) { listDirection * it / 3 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(130)) { -listDirection * it / 3 } + fadeOut(tween(110)))
                    },
                    label = "listPage"
                ) { title ->
                    if (title == ListPickerKey) {
                        ListPicker(lists, listTitle) { picked ->
                            listDirection = 1
                            listTitle = picked
                            listPaged = false
                            nameFocused = false
                            pickerOpen = false
                        }
                    } else {
                        val page = lists.firstOrNull { it.first == title }?.second.orEmpty()
                        ChannelListPage(page, channel, takeFocus = !listPaged, onClose = { overlayState = OverlayState.None }) { item ->
                            onSelect(item, page, title)
                        }
                    }
                }
            }
        }
    }
}

private const val ListPickerKey = "\u0000lists"

/** Every list by name, so the viewer can jump straight to one. Opens focused on the current list. */
@Composable
private fun ListPicker(lists: List<Pair<String, List<Channel>>>, current: String, onPick: (String) -> Unit) {
    val currentIndex = remember(lists) { lists.indexOfFirst { it.first == current }.coerceAtLeast(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentIndex - 2).coerceAtLeast(0))
    val anchor = remember { FocusRequester() }
    LaunchedEffect(Unit) { anchor.requestFocusSafely() }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(lists.size, key = { lists[it].first }) { index ->
            val (name, channels) = lists[index]
            val isCurrent = index == currentIndex
            var focused by remember { mutableStateOf(false) }
            val itemScale by animateFloatAsState(if (focused) 1.04f else 1f, spring(dampingRatio = .78f, stiffness = 420f), label = "listItemScale")
            Row(
                (if (isCurrent) Modifier.focusRequester(anchor) else Modifier)
                    .fillMaxWidth().scale(itemScale).clip(RoundedCornerShape(16.dp))
                    .background(
                        when {
                            focused -> ActivePalette.current.lit
                            isCurrent -> Color(0x1FFFFFFF)
                            else -> Color.Transparent
                        }
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onPick(name) }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(t(name), Modifier.weight(1f), color = if (focused) ActivePalette.current.onLit else PlayerWhite, fontSize = 17.sp,
                    fontWeight = if (isCurrent || focused) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(10.dp))
                Text(channels.size.toString(), color = if (focused) ActivePalette.current.onLit.copy(alpha = .6f) else Color(0x99FFFFFF), fontSize = 14.sp, maxLines = 1)
            }
        }
    }
}

/** One list of the side panel. Opens scrolled to, and focused on, the playing channel. */
@Composable
private fun ChannelListPage(items: List<Channel>, playing: Channel, takeFocus: Boolean, onClose: () -> Unit, onPick: (Channel) -> Unit) {
    val playingIndex = remember(items) { items.indexOfFirst { it.key == playing.key } }
    val anchorKey = remember(items) { (items.getOrNull(playingIndex) ?: items.firstOrNull())?.key }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (playingIndex - 2).coerceAtLeast(0))
    val anchor = remember { FocusRequester() }
    // Keep one authoritative focused row for the whole list. Per-row remembered focus
    // flags can briefly disagree while Compose dispatches focus loss/gain callbacks.
    var focusedKey by remember(items) { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { if (takeFocus) anchor.requestFocusSafely() }
    // CH+ / CH− (Page up / down) jump eight rows at a time; held, at a calm fixed pace.
    val rowFocus = remember(items) { HashMap<String, FocusRequester>() }
    val pageScope = rememberCoroutineScope()
    val lastPage = remember { longArrayOf(0L) }
    // The same rule as the other side lists (owner, 16 Dec): the focused row stays in the middle; a held arrow
    // steps at a steady pace and the list moves in the same key press (ListPace, stepHeld, CentreFocus).
    val lastArrow = remember { longArrayOf(0L) }
    CentreFocus(listState, focusedKey)
    fun page(direction: Int) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastPage[0] < 140L) return
        lastPage[0] = now
        val from = items.indexOfFirst { it.key == focusedKey }.coerceAtLeast(0)
        val to = (from + direction * 8).coerceIn(0, items.lastIndex)
        if (to == from) return
        pageScope.launch {
            listState.scrollToItem((to - 2).coerceAtLeast(0))
            withFrameNanos { }
            runCatching { rowFocus[items[to].key]?.requestFocus() }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
        if (event.key == Key.DirectionDown || event.key == Key.DirectionUp) {
            val now = android.os.SystemClock.uptimeMillis()
            val repeat = event.nativeKeyEvent.repeatCount > 0
            if (ListPace.skip(repeat, now, lastArrow[0])) return@onPreviewKeyEvent true
            lastArrow[0] = now
            if (event.type == KeyEventType.KeyDown && repeat) stepHeld(listState, focusedKey, event.key == Key.DirectionDown)
            return@onPreviewKeyEvent false
        }
        val direction = when (event.key) {
            Key.ChannelDown, Key.PageDown -> 1
            Key.ChannelUp, Key.PageUp -> -1
            else -> 0
        }
        if (direction == 0) false else { if (event.type == KeyEventType.KeyDown) page(direction); true }
    }) {
    // Nine whole channels in view (owner, 16 Dec), whatever the TV's text size: the same 8 dp room above and below, so at
    // the list's start, its end and with the focused row in the middle no half row shows.
    val rowHeight = (maxHeight - 32.dp) / 9
    // Rows melt away a little before the list's bottom edge, like Apple TV (owner, 16 Dec), only when more rows follow.
    // At the top they simply go under the line below the list's name (owner: no fade there).
    val fadeBottom by remember { derivedStateOf { listState.canScrollForward } }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val gap = 6.dp.toPx() / size.height
                val edge = gap + 36.dp.toPx() / size.height
                val bottom = if (fadeBottom) Color.Transparent else Color.Black
                drawRect(Brush.verticalGradient(0f to Color.Black, 1f - edge to Color.Black, 1f - gap to bottom, 1f to bottom), blendMode = BlendMode.DstIn)
            },
        // Room on every side so the 1.04 focus scale is never clipped; equal above and below (see rowHeight).
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        // Compact rows: about half as many again fit on screen, with the same logo, name, group and quality.
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(items, key = { it.key }) { item ->
            val isPlaying = item.key == playing.key
            val focused = focusedKey == item.key
            // The "now playing" mark fades out instead of snapping off when another channel is picked.
            val playingMark by animateFloatAsState(if (isPlaying) 1f else 0f, tween(260), label = "playingMark")
            val itemScale by animateFloatAsState(
                if (focused) 1.04f else 1f,
                spring(dampingRatio = .78f, stiffness = 420f),
                label = "channelItemScale"
            )
            Row(
                (if (item.key == anchorKey) Modifier.focusRequester(anchor) else Modifier)
                    .focusRequester(rowFocus.getOrPut(item.key) { FocusRequester() })
                    .fillMaxWidth().height(rowHeight).scale(itemScale).clip(RoundedCornerShape(16.dp))
                    // The focus colour picked in Settings, as everywhere in the app.
                    .background(
                        if (focused) Brush.verticalGradient(ActivePalette.current.listFocus)
                        else SolidColor(Color.White.copy(alpha = .10f * playingMark))
                    )
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            focusedKey = item.key
                        } else if (focusedKey == item.key) {
                            // An older row's delayed focus-loss callback must not clear a
                            // newer row that has already acquired focus.
                            focusedKey = null
                        }
                    }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (isPlaying) onClose() else onPick(item) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelLogo(item.name, item.logo, Modifier.size(30.dp), fontSize = 11.sp, corner = 7.dp)
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text(
                        channelDisplayName(item.name),
                        color = if (focused) ActivePalette.current.onLit else Color.White.copy(alpha = .80f),
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.group,
                        color = if (focused) ActivePalette.current.onLit.copy(alpha = .7f) else Color.White.copy(alpha = .46f),
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val quality = channelQuality(item.name)
                if (quality.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.clip(RoundedCornerShape(6.dp))
                            .background(if (focused) ActivePalette.current.onLit.copy(alpha = .12f) else Color.White.copy(alpha = .10f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(quality, color = if (focused) ActivePalette.current.onLit.copy(alpha = .8f) else Color.White.copy(alpha = .60f), fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
    // A thin, faint bar on the edge shows where in the list you are.
    ScrollIndicator(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(top = 6.dp, bottom = 22.dp, end = 5.dp))
    }
}

@Composable
private fun CardButton(label: String, modifier: Modifier, focused: Boolean, onFocused: (Boolean) -> Unit, onClick: () -> Unit) {
    // No fill of its own: the green behind the focused one is drawn by its frame, so it can slide.
    Box(
        modifier.height(40.dp).clip(CircleShape)
            .onFocusChanged { onFocused(it.isFocused) }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(t(label), color = if (focused) ActivePalette.current.onLit else PlayerWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1)
    }
}


private fun audioWarningText(language: String): String = when (language) {
    "ar" -> "لا يوجد صوت من المصدر"
    "fr" -> "Aucun son provenant de la source"
    "es" -> "No hay audio de la fuente"
    "ru" -> "В источнике нет звука"
    "zh" -> "信号源没有音频"
    "tr" -> "Kaynakta ses yok"
    "de" -> "Kein Ton von der Quelle"
    "pt" -> "Sem áudio da fonte"
    "nl" -> "Geen geluid van de bron"
    else -> "No audio from source"
}

/** 24-hour clock with Western digits, like the clock on the main screen. */
private fun guideClock(millis: Long): String =
    java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(millis))

/**
 * The channel's id as guides write it: iptv-org playlists add the feed ("AjmanTV.ae@SD"),
 * guides name only the channel ("AjmanTV.ae").
 */
internal fun guideId(id: String): String = id.substringBefore('@')

/** A guide programme belongs to [channel]: by its id (with or without the feed), or by its name. */
private fun EpgProgram.matches(channel: Channel): Boolean =
    channelId == channel.id || channelId == guideId(channel.id) || channelId.equals(channel.name, true)

/** The channel's programmes (by id or by name, as [playerProgram] matches them) in time order, each once. */
internal fun channelGuide(channel: Channel, programs: List<EpgProgram>): List<EpgProgram> =
    programs.filter { it.matches(channel) }
        .distinctBy { it.startEpochMillis }.sortedBy { it.startEpochMillis }

private fun playerProgram(channel: Channel, programs: List<EpgProgram>): EpgProgram? {
    val now = System.currentTimeMillis()
    return programs.firstOrNull {
        it.matches(channel) &&
            it.startEpochMillis <= now && it.endEpochMillis > now
    }
}

internal fun channelDisplayName(name: String): String =
    name.replace(Regex("\\s*\\((?:\\d{3,4}p|4K|HD|SD)\\)\\s*", RegexOption.IGNORE_CASE), " ").trim()

internal fun channelQuality(name: String): String =
    Regex("\\b(\\d{3,4}p|4K|HD|SD)\\b", RegexOption.IGNORE_CASE).find(name)?.value?.uppercase().orEmpty()

internal val TrackWheelWidth = 160.dp
private const val TrackWheelRows = 5
private val TrackWheelRow = 30.dp
private val GuideWheelWidth = 300.dp
private val GuideWheelRow = 34.dp

/** The most room of the group under the channel's name, every button's size, and the length of the programme line. */
private val BarLabelWidth = 110.dp
private val BarButtonWidth = 58.dp
/** The info bar's grey, 15% see-through (owner, 12 Dec: 25% was too clear), and the marks on a pill under the remote. */
internal val BarGrey = Color(0xD9202022)
private val BarInk = Color(0xFF1A1A1C)

/** A bar mark made of letters ("EPG", "CC"), drawn inside the button's frame. */
@Composable
private fun BarLetters(text: String, ink: Color) {
    Text(text, color = ink, fontSize = 12.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        style = androidx.compose.ui.text.TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
}

/** The picture as it really arrives, above the bar's quality button: its size, then what the stream says of its speed, codec and rate. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun QualityCard(format: androidx.media3.common.Format) {
    Column(
        Modifier.width(TrackWheelWidth).clip(RoundedCornerShape(20.dp))
            // The info bar's grey card (owner, 12 Dec).
            .background(BarGrey)
            .border(1.dp, Brush.verticalGradient(listOf(PlayerWhite.copy(alpha = .10f), PlayerWhite.copy(alpha = .22f))), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("${format.width} × ${format.height}", color = PlayerWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        for (line in pictureDetails(format.frameRate, format.sampleMimeType, format.bitrate)) {
            Text(line, color = PlayerMuted, fontSize = 11.sp, maxLines = 1)
        }
    }
}

/** The TV is offline with no network that reaches the internet, or with one that is not online and could not even look up the stream's address. */
internal fun tvOffline(hasInternet: Boolean, validated: Boolean, lookupFailed: Boolean): Boolean =
    !hasInternet || (!validated && lookupFailed)

/** SD, HD or 4K from the picture's real size (a wide film's short height still counts by its width). */
internal fun pictureQuality(width: Int, height: Int): String = when {
    width >= 3200 || height >= 2000 -> "4K"
    width >= 1200 || height >= 700 -> "HD"
    else -> "SD"
}

/** "50 fps · HEVC" and "6.2 Mb/s", each part only when the stream says it (unknown values are below zero). */
internal fun pictureDetails(fps: Float, mime: String?, bitrate: Int): List<String> {
    val rate = if (fps > 0f) Math.round(fps * 100) / 100f else 0f
    val speed = if (rate <= 0f) null else (if (rate % 1f == 0f) rate.toInt().toString() else rate.toString()) + " fps"
    val codec = when (mime) {
        "video/hevc" -> "HEVC"; "video/avc" -> "H.264"; "video/av01" -> "AV1"
        "video/x-vnd.on2.vp9" -> "VP9"; "video/mpeg2" -> "MPEG-2"; "video/dolby-vision" -> "Dolby Vision"
        else -> null
    }
    val first = listOfNotNull(speed, codec).joinToString(" · ")
    val second = if (bitrate > 0) String.format(java.util.Locale.US, "%.1f Mb/s", bitrate / 1_000_000f) else ""
    return listOf(first, second).filter { it.isNotEmpty() }
}

/**
 * The group under the channel's name: "Movies;Series" as "Movies · Series", with the quality after
 * it only when both fit the room (about 16 characters); longer is cut with "…".
 */
internal fun barLabel(group: String, quality: String): String {
    val text = group.split(';').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" · ")
    val both = listOf(text, quality).filter { it.isNotBlank() }.joinToString(" · ")
    return when {
        both.length <= 16 -> both
        text.length <= 16 -> text
        else -> text.take(15).trimEnd(' ', '·') + "…"
    }
}

/** Short language of a sound or subtitle track for the bar ("EN", "AR"), or its number when it has none. */
private fun trackCode(group: Tracks.Group?, index: Int): String {
    val code = group?.getTrackFormat(0)?.language?.takeIf { it.isNotBlank() && it != "und" }
    return code?.take(2)?.uppercase() ?: (index + 1).coerceAtLeast(1).toString()
}

/** The small marks of the bar's icons: a sound wave, three lines for more. */
@Composable
private fun TrackGlyph(name: String, ink: Color, glyph: androidx.compose.ui.unit.Dp = 16.dp) {
    Canvas(Modifier.size(glyph)) {
        val w = size.width
        val h = size.height
        val line = 1.6.dp.toPx()
        when (name) {
            "audio" -> {
                val heights = floatArrayOf(.3f, .6f, .85f, .6f, .3f)
                for (i in heights.indices) {
                    val x = w * (.14f + .18f * i)
                    val half = h * heights[i] / 2f
                    drawLine(ink, Offset(x, h / 2f - half), Offset(x, h / 2f + half), strokeWidth = line, cap = StrokeCap.Round)
                }
            }
            // "More": three dots, as on Apple TV (three bars read as a vent).
            else -> for (i in 0..2) drawCircle(ink, radius = 1.7.dp.toPx(), center = Offset(w * (.18f + .32f * i), h / 2f))
        }
    }
}

/**
 * The sound or subtitle menu, in the info bar's style: the row under the remote stays in the
 * middle of a long list and the list slides past it, the others fading with distance.
 */
@Composable
private fun TrackWheel(title: String, rows: List<MenuRow>, focused: Int) {
    // As tall as its rows, up to five: two subtitles make a small menu, not a tall empty one.
    // Past five, the row under the remote stays in the middle (and at the ends, the list stops).
    val visible = rows.size.coerceIn(1, TrackWheelRows)
    val shift by animateDpAsState(TrackWheelRow * (visible / 2 - focused).coerceIn(visible - rows.size, 0), tween(160), label = "trackWheel")
    Column(
        Modifier.width(TrackWheelWidth).clip(RoundedCornerShape(20.dp))
            // The info bar's grey card (owner, 12 Dec).
            .background(BarGrey)
            .border(1.dp, Brush.verticalGradient(listOf(PlayerWhite.copy(alpha = .10f), PlayerWhite.copy(alpha = .22f))), RoundedCornerShape(20.dp))
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = PlayerMuted, fontSize = 11.sp, maxLines = 1)
        Box(Modifier.fillMaxWidth().height(TrackWheelRow * visible).clipToBounds()) {
            Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).offset(y = shift)) {
                rows.forEachIndexed { i, row ->
                    val distance = kotlin.math.abs(i - focused)
                    Row(
                        Modifier.fillMaxWidth().height(TrackWheelRow).padding(horizontal = 10.dp)
                            .graphicsLayer { alpha = when (distance) { 0 -> 1f; 1 -> .6f; else -> .3f } },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        RadioMark(row.checked, size = 12.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(row.label, color = if (distance == 0) PlayerWhite else PlayerMuted,
                            fontSize = if (distance == 0) 16.sp else 13.sp,
                            fontWeight = if (distance == 0) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * The guide list above the bar's "EPG" button: the channel's programmes, five at a time around the
 * one under the remote, in the style of the sound and subtitle menus. Below, for one still to come,
 * what OK does (set or cancel a reminder). Reads in the app's language.
 */
@Composable
private fun GuideWheel(programs: List<EpgProgram>, focused: Int, reminded: Set<Long>) {
    val now = System.currentTimeMillis()
    val visible = programs.size.coerceIn(1, TrackWheelRows)
    val shift by animateDpAsState(GuideWheelRow * (visible / 2 - focused).coerceIn(visible - programs.size, 0), tween(160), label = "guideWheel")
    val rtl = LocalAppLanguage.current == "ar"
    CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
    Column(
        Modifier.width(GuideWheelWidth).clip(RoundedCornerShape(20.dp))
            // The info bar's grey card (owner, 12 Dec).
            .background(BarGrey)
            .border(1.dp, Brush.verticalGradient(listOf(PlayerWhite.copy(alpha = .10f), PlayerWhite.copy(alpha = .22f))), RoundedCornerShape(20.dp))
            .padding(vertical = 8.dp)
    ) {
        Text(t("TV guide"), Modifier.align(Alignment.CenterHorizontally), color = PlayerMuted, fontSize = 11.sp, maxLines = 1)
        Box(Modifier.fillMaxWidth().height(GuideWheelRow * visible).clipToBounds()) {
            Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).offset(y = shift)) {
                programs.forEachIndexed { i, program ->
                    val distance = kotlin.math.abs(i - focused)
                    val lit = distance == 0
                    val onNow = program.startEpochMillis <= now && now < program.endEpochMillis
                    // Lit: dark on the light pill. Programmes already over are dimmer than the ones to come.
                    val ink = if (lit) ActivePalette.current.onLit else if (program.endEpochMillis <= now) PlayerMuted else PlayerWhite
                    Row(
                        Modifier.fillMaxWidth().height(GuideWheelRow).padding(horizontal = 8.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (lit) ActivePalette.current.lit else Color.Transparent)
                            .graphicsLayer { alpha = when (distance) { 0 -> 1f; 1 -> .6f; else -> .3f } }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Times keep Western digits and their own left-to-right order, as on the clock.
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(guideClock(program.startEpochMillis), color = if (lit) ink else PlayerMuted, fontSize = if (lit) 14.sp else 12.sp,
                                maxLines = 1, style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(program.title, Modifier.weight(1f), color = ink, fontSize = if (lit) 16.sp else 13.sp,
                            fontWeight = if (lit) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (program.startEpochMillis in reminded) {
                            Spacer(Modifier.width(6.dp))
                            BellGlyph(if (lit) ink else ActivePalette.current.number)
                        }
                        if (onNow) {
                            Spacer(Modifier.width(6.dp))
                            Text(t("Now"), Modifier.clip(RoundedCornerShape(5.dp))
                                .background(if (lit) ActivePalette.current.onLit else ActivePalette.current.number).padding(horizontal = 5.dp),
                                // On the lit row the tag is the row's colours swapped, so it reads with any focus
                                // colour (white text on a white tag vanished with blue or red).
                                color = if (lit) ActivePalette.current.lit else ActivePalette.current.onLit, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        val program = programs.getOrNull(focused)
        val hint = when {
            program == null || program.startEpochMillis <= now -> ""
            program.startEpochMillis in reminded -> t("Press OK to cancel the reminder")
            else -> t("Press OK to set a reminder")
        }
        Box(Modifier.padding(horizontal = 12.dp).padding(top = 4.dp).fillMaxWidth().height(1.dp).background(PlayerWhite.copy(alpha = .10f)))
        // Only what OK does, in the middle; the line keeps its room so the list does not jump.
        Text(hint, Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 6.dp).height(18.dp),
            color = PlayerMuted, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
    }
}

/** A small bell: a programme with a reminder, in the guide list and on the reminder card. */
@Composable
internal fun BellGlyph(ink: Color, size: androidx.compose.ui.unit.Dp = 19.dp) {
    // A rounded, filled bell with its clapper (drawn on a 24-unit square, then scaled).
    val bell = remember {
        PathParser().parsePathString(
            "M12 2.5a1.3 1.3 0 0 1 1.3 1.3v.6A6.5 6.5 0 0 1 18.5 11v4.5l1.8 2.4c.4.5 0 1.1-.6 1.1H4.3c-.6 0-1-.6-.6-1.1" +
                "l1.8-2.4V11a6.5 6.5 0 0 1 5.2-6.6v-.6A1.3 1.3 0 0 1 12 2.5zM9.5 20.5a2.5 2.5 0 0 0 5 0z"
        ).toPath()
    }
    Canvas(Modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) { drawPath(bell, ink) }
    }
}

private val GeoBlocked = Regex("geo[ -]?block", RegexOption.IGNORE_CASE)
private val NotAllDay = Regex("not 24/7", RegexOption.IGNORE_CASE)

/** The error card's line for a channel that does not play: the reason its list wrote in its name, if any (owner, 23 Dec). */
internal fun whyNotPlaying(name: String): String = when {
    GeoBlocked.containsMatchIn(name) -> "This channel only works in its own country."
    NotAllDay.containsMatchIn(name) -> "This channel is not on air all day."
    else -> "The stream is not responding right now."
}
