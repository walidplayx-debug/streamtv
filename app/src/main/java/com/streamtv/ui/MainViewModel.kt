package com.streamtv.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.streamtv.data.Channel
import com.streamtv.data.PlaylistRepository
import com.streamtv.data.StreamDatabase
import com.streamtv.data.ChannelEntity
import com.streamtv.data.PlaylistPreferences
import com.streamtv.data.M3uParser
import com.streamtv.data.M3uBatchReader
import com.streamtv.data.EpgProgram
import com.streamtv.data.EpgRepository
import com.streamtv.data.ChannelKind
import com.streamtv.data.kind
import com.streamtv.data.hasFavorite
import com.streamtv.data.lastWatched
import com.streamtv.data.movedKeys
import com.streamtv.data.rescueDue
import com.streamtv.data.LogoIndex
import com.streamtv.data.XtreamAccount
import com.streamtv.data.Season
import com.streamtv.data.ShowDetails
import com.streamtv.data.TitleInfo
import com.streamtv.data.Shows
import com.streamtv.data.isShow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PlaylistEntry(val name: String, val url: String)

/**
 * A PIN question on screen. purpose: "set", "repeat" (the new PIN typed a second time), "open",
 * "lock", "unlock", "hide", "verify" or "confirm".
 * [then]: for "set" with a channel, what happens to it once the new PIN is chosen ("lock" or "hide").
 * [mismatch]: the second entry of a new PIN did not match the first; it is chosen again.
 * [label] and [reason]: heading and message of a "confirm" question.
 */
data class PinPrompt(
    val purpose: String, val channel: Channel? = null, val from: List<Channel>? = null, val title: String? = null,
    val then: String = "lock", val mismatch: Boolean = false, val label: String? = null, val reason: String? = null,
    /** Changing the PIN from Settings: its three steps are numbered (owner, 19 Dec). */
    val changing: Boolean = false
)

data class TvState(
    /** When the sleep timer stops playback (ms since 1970); 0 when it is off. */
    val sleepAt: Long = 0L,
    val playlistUrl: String = "", val playlistName: String = "", val playlists: List<PlaylistEntry> = emptyList(),
    val epgUrl: String = "", val programs: List<EpgProgram> = emptyList(), val channels: List<Channel> = emptyList(),
    val selected: Channel? = null, val loading: Boolean = false, val error: String? = null,
    /** The name of a playlist file being imported, shown with "Loading…" until it is in the list. */
    val importing: String? = null,
    /** The TV guide is being downloaded. */
    val epgLoading: Boolean = false,
    /** Channels of that file already imported, so the list can show the count while it loads. */
    val imported: Int = 0,
    /** At start, while the films and series of the cached playlist are still being read after its live channels. */
    val restLoading: Boolean = false,
    val favorites: Set<String> = emptySet(), val tab: String = "Live TV", val playing: Boolean = false, val searchQuery: String = "",
    /** The list the playing channel was opened from; the player browses and zaps inside it. */
    val queue: List<Channel> = emptyList(),
    /** Name of that list, shown as the heading of the in-player channel list. */
    val queueTitle: String = "All channels",
    /** Keys of recently watched channels, newest first. */
    val recent: List<String> = emptyList(),
    /** The last two live channels left, newest first (keys; see [watchedAfter]): for "Previous channel". */
    val watched: List<String> = emptyList(),
    /** The favourites' order, as the viewer moved them (channel keys). */
    val favoriteOrder: List<String> = emptyList(),
    /** True once the saved settings were read, so first-run screens do not flash. */
    val ready: Boolean = false,
    /** Interface language, one of [AppLanguages]. */
    val language: String = "en",
    /** How the Live TV side list divides channels: "provider", "language", "country" or "genre". */
    val groupMode: String = "provider",
    /** The side list's order chosen by the user, and the entries hidden, per grouping mode. */
    val sectionOrder: Map<String, List<String>> = emptyMap(),
    val sectionHidden: Map<String, List<String>> = emptyMap(),
    /** Channels the viewer removed from every list (by key). */
    val hidden: Set<String> = emptySet(),
    /** Programmes to be reminded of (see [reminderRecord]), and the one starting now, shown as a card. */
    val reminders: Set<String> = emptySet(), val reminderDue: Reminder? = null,
    /** The reminder card plays a short chime (Settings › TV guide). */
    val reminderSound: Boolean = true,
    /** The Arabic guide is used beside the playlist's own ([mergedGuide]). */
    val arabicGuide: Boolean = false,
    /** The region open in the country list ("": none); null until the viewer opens or closes one (then the chosen country's). */
    val openRegion: String? = null,
    /** Channels that need the PIN before they play (by key). */
    val locked: Set<String> = emptySet(),
    /** Names the viewer gave to channels (key -> name). */
    val names: Map<String, String> = emptyMap(),
    /** Logos picked by the viewer (by channel key). */
    val logos: Map<String, String> = emptyMap(),
    /** Tile colours the viewer chose (by channel key): "light", "dark" or a gradient "g0".."g7"; none = automatic. */
    val tileStyles: Map<String, String> = emptyMap(),
    val pinSet: Boolean = false,
    val pin: PinPrompt? = null,
    /** A series asked to open from outside its page (search): the Series page opens it. */
    val openShow: Channel? = null,
    val pinError: Boolean = false,
    /** What is typed in the Search tab; separate from the Live TV list choice (searchQuery). */
    val searchText: String = "",
    /** Movies and episodes watched, newest first (apart from the channels' [recent]). */
    val recentVod: List<String> = emptyList(),
    /** Where each movie or episode was left (key -> position to duration, in milliseconds). */
    val positions: Map<String, Pair<Long, Long>> = emptyMap(),
    /** Goes up when the public logo index is ready, so the lists pick up the logos it fills in. */
    val logoVersion: Int = 0
)

/** The state once the last playlist is removed: nothing playing, and nothing loading (the load on its way was stopped). */
internal fun TvState.withoutPlaylists(): TvState = copy(
    playlists = emptyList(), playlistUrl = "", playlistName = "", channels = emptyList(), queue = emptyList(),
    selected = null, playing = false, error = null, searchQuery = "", searchText = "",
    loading = false, importing = null, imported = 0,
    // The next playlist is added from the welcome screen; afterwards the app opens on Live TV.
    tab = "Live TV"
)

/** Where a logo picked for all of a category's channels that show one provider picture is kept. */
internal fun groupLogoKey(group: String, picture: String) = "group:$group|$picture"

/** Kept as the picked logo when the viewer removed it (owner, 12 Dec): the tile shows the name. */
internal const val NoLogo = "none"

/**
 * [original] is the provider's own picture of the channel: a logo picked for every channel of its
 * category showing that picture applies, unless the channel has one of its own.
 */
private fun personal(channel: Channel, names: Map<String, String>, picked: Map<String, String>, original: String? = null): Channel {
    val name = names[channel.key]
    val logo = picked[channel.key] ?: original?.let { picked[groupLogoKey(channel.group, it)] }
    return if (name == null && logo == null) channel
    else channel.copy(name = name ?: channel.name, logo = if (logo == NoLogo) null else logo ?: channel.logo).also { it.kindCache = channel.kindCache }
}

/**
 * The channel playing, with the viewer's name and logo. It may come from a list that already shows
 * another picture (the public index's), so a logo picked for its category is found by the
 * provider's own picture, as in the lists: the channel bar kept the old logo otherwise.
 */
internal fun playingChannel(chosen: Channel, channels: List<Channel>, names: Map<String, String>, picked: Map<String, String>): Channel {
    val original = if (picked.keys.any { it.startsWith("group:") }) channels.firstOrNull { it.key == chosen.key }?.logo ?: chosen.logo else chosen.logo
    return personal(chosen, names, picked, original)
}

/**
 * Applies the viewer's hidden channels and custom names to a list, and fills in logos from the
 * public index for channels the playlist gives none, remembering the last result.
 */
private class ChannelView {
    private var list: List<Channel>? = null
    private var hidden: Set<String>? = null
    private var names: Map<String, String>? = null
    private var picked: Map<String, String>? = null
    private var logos: Int = -1
    private var result: List<Channel> = emptyList()
    fun of(source: List<Channel>, hidden: Set<String>, names: Map<String, String>, picked: Map<String, String>, logos: Int): List<Channel> {
        if (source === this.list && hidden === this.hidden && names === this.names && picked === this.picked && logos == this.logos) return result
        this.list = source; this.hidden = hidden; this.names = names; this.picked = picked; this.logos = logos
        val list = LogoIndex.fill(source)
        // The provider's own pictures, needed only when a logo was picked for a whole category.
        val originals = if (picked.keys.any { it.startsWith("group:") }) source.associate { it.key to it.logo } else emptyMap()
        result = if (hidden.isEmpty() && names.isEmpty() && picked.isEmpty()) list else list.mapNotNull { channel ->
            val key = channel.key
            if (key in hidden) null else personal(channel, names, picked, originals[key])
        }
        return result
    }
}
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PlaylistRepository()
    private val epgRepository = EpgRepository()
    private val dao = StreamDatabase.get(application).channelDao()
    private val preferences = PlaylistPreferences(application)
    private val playlistDirectory = File(application.filesDir, "playlists")
    private var lastChannelId: String = ""
    private val _state = MutableStateFlow(TvState())
    private val channelsView = ChannelView()
    private val queueView = ChannelView()
    private var pinCode: String = ""
    private var pendingAction: (() -> Unit)? = null
    /** A new PIN typed once, waiting to be typed again. */
    private var pendingPin: String = ""
    /**
     * The playlist being loaded. Only one at a time: a slow download that finished after the
     * viewer had already picked another playlist used to put the old channels back.
     */
    private var playlistJob: Job? = null
    private var epgJob: Job? = null
    private var reminderJob: Job? = null
    private var logoJob: Job? = null
    /** When the guide was last loaded; it holds only the next day, so it is refreshed when older. */
    private var epgLoadedAt = 0L
    /** The programmes of each guide; the state's are the two together ([mergedGuide]). */
    private var ownPrograms: List<EpgProgram> = emptyList()
    private var arabicPrograms: List<EpgProgram> = emptyList()

    private fun startPlaylistJob(block: suspend CoroutineScope.() -> Unit) {
        playlistJob?.cancel()
        playlistJob = viewModelScope.launch(block = block)
    }

    /** Channels whose link the provider changed since they were put on screen: the old key to the one they have now. */
    private val links = HashMap<String, String>()
    /** When a channel that did not answer last had the playlist downloaded again (time since the TV started). */
    private var rescuedAt: Long? = null

    /**
     * What a refresh of the playlist on screen changed in the links of the channels the viewer keeps something for
     * (favourites, locks, names…), the one selected and those it was opened from.
     */
    private suspend fun linksMoved(channels: List<Channel>): Map<String, String> {
        // Right after the start only the live channels may be there yet.
        if (_state.value.restLoading) withTimeoutOrNull(30_000) { _state.first { !it.restLoading } }
        val now = _state.value
        val known = links.values.toList()
        return withContext(Dispatchers.Default) {
            val kept = HashSet<String>(known)
            for (keys in listOf(now.favorites, now.hidden, now.locked, now.names.keys, now.logos.keys, now.tileStyles.keys, now.positions.keys,
                now.recent, now.recentVod, now.favoriteOrder, now.watched)) kept += keys
            for (record in now.reminders) Reminder.of(record)?.let { kept += it.channelKey }
            for (item in now.queue) kept += item.key
            now.selected?.let { kept += it.key }
            kept += lastChannelId
            movedKeys(kept, now.channels, channels)
        }
    }

    /** The state with [channels] in, and everything kept by a key that moved carried over with it, at once: a lock never opens. */
    private fun TvState.following(channels: List<Channel>, moved: Map<String, String>): TvState {
        if (moved.isEmpty()) return copy(channels = channels)
        fun key(old: String) = moved[old] ?: old
        // While something plays it stays as it is (the player would start over); the rest of its list moves.
        val playingKey = selected?.key.takeIf { playing }
        val wanted = moved.values.toHashSet()
        val fresh = channels.filter { it.key in wanted }.associateBy { it.key }
        fun now(c: Channel) = if (c.key == playingKey) c else moved[c.key]?.let { fresh[it] } ?: c
        return copy(
            channels = channels, queue = queue.map(::now), selected = selected?.let(::now),
            favorites = favorites.mapTo(HashSet(), ::key), hidden = hidden.mapTo(HashSet(), ::key), locked = locked.mapTo(HashSet(), ::key),
            names = names.mapKeys { key(it.key) }, logos = logos.mapKeys { key(it.key) }, tileStyles = tileStyles.mapKeys { key(it.key) },
            positions = positions.mapKeys { key(it.key) }, recent = recent.map(::key), watched = watched.map(::key), recentVod = recentVod.map(::key),
            favoriteOrder = favoriteOrder.map(::key),
            reminders = reminders.mapTo(HashSet()) { record -> Reminder.of(record)?.let { key(it.channelKey) + record.removePrefix(it.channelKey) } ?: record }
        )
    }

    /** After [following]: remembered for what is still on screen with its old link, and saved. */
    private suspend fun keepMoved(moved: Map<String, String>) {
        if (moved.isEmpty()) return
        for (entry in links.entries) moved[entry.value]?.let { entry.setValue(it) }
        links.putAll(moved)
        lastChannelId = moved[lastChannelId] ?: lastChannelId
        preferences.moveKeys(moved)
        scheduleReminders()
    }

    /** The playing channel goes on with its new link, if a refresh brought one. */
    private fun takeNewLink(old: String): Boolean {
        val now = _state.value
        if (now.selected?.key != old) return false
        // A provider going back to an earlier link leaves nothing new to try.
        val key = links[old]?.takeIf { it != old } ?: return false
        val fresh = now.channels.firstOrNull { it.key == key } ?: return false
        _state.value = now.copy(selected = fresh, queue = now.queue.map { if (it.key == old) fresh else it })
        return true
    }

    /**
     * A channel that does not answer (owner, 22 Dec): its link may be an old one. The playlist is downloaded again,
     * quietly, at most once in ten minutes; true when that brought another link, which is then playing.
     */
    suspend fun freshLink(channel: Channel): Boolean {
        if (takeNewLink(channel.key)) return true
        val url = _state.value.playlistUrl
        if (url.isBlank() || url.startsWith("local://")) return false
        if (playlistJob?.isActive != true) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (!rescueDue(now, rescuedAt)) return false
            rescuedAt = now
            loadPlaylist(quiet = true, liveOnly = true)
        }
        playlistJob?.join()
        return takeNewLink(channel.key)
    }

    /** The app came back on screen: a TV keeps it in memory for days, so the daily refresh is checked here too. */
    fun refreshPlaylistIfStale() {
        val url = _state.value.playlistUrl
        if (url.isBlank() || url.startsWith("local://") || _state.value.channels.isEmpty()) return
        viewModelScope.launch {
            val (stampUrl, stampAt) = preferences.cacheStamp()
            if (stampUrl == url && System.currentTimeMillis() - stampAt < CacheMaxAgeMillis) return@launch
            if (playlistJob?.isActive != true && _state.value.playlistUrl == url) loadPlaylist(quiet = true)
        }
    }

    /** The channels of a playlist address: downloaded, or read from a file imported earlier. */
    private suspend fun readChannels(url: String): List<Channel> =
        if (url.startsWith("local://")) withContext(Dispatchers.IO) {
            M3uParser.parse(File(playlistDirectory, url.removePrefix("local://")).reader())
                .also { require(it.isNotEmpty()) { "The saved M3U file contains no playable channels" } }
                .onEach { it.kind() }
        } else repository.load(url)
    /** What the screens see: the raw state with hidden channels removed and custom names applied. */
    val state: StateFlow<TvState> = _state.map { raw ->
        raw.copy(
            channels = channelsView.of(raw.channels, raw.hidden, raw.names, raw.logos, raw.logoVersion),
            queue = queueView.of(raw.queue, raw.hidden, raw.names, raw.logos, raw.logoVersion),
            selected = raw.selected?.let { chosen -> playingChannel(LogoIndex.fill(listOf(chosen)).first(), raw.channels, raw.names, raw.logos) }
        )
    // Filling in logos and names over tens of thousands of channels takes seconds on a TV: done away
    // from the thread that draws the screen and reads the remote, which froze the app.
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, TvState())
    init {
        // Logos for channels without one: read once at start (downloaded at most once a week).
        logoJob = viewModelScope.launch {
            if (LogoIndex.load(getApplication())) _state.value = _state.value.copy(logoVersion = _state.value.logoVersion + 1)
        }
        viewModelScope.launch { preferences.hiddenKeys.collect { keys -> _state.value = _state.value.copy(hidden = keys) } }
        viewModelScope.launch {
            // Reminders of programmes that started while the app was closed are dropped.
            val saved = preferences.reminders.first()
            val missed = saved.filter { (Reminder.of(it)?.start ?: 0L) < System.currentTimeMillis() - REMINDER_LATE_MILLIS }.toSet()
            _state.value = _state.value.copy(reminders = saved - missed)
            if (missed.isNotEmpty()) preferences.saveReminders(saved - missed)
            scheduleReminders()
        }
        viewModelScope.launch { preferences.reminderSound.collect { on -> _state.value = _state.value.copy(reminderSound = on) } }
        viewModelScope.launch { preferences.lockedKeys.collect { keys -> _state.value = _state.value.copy(locked = keys) } }
        viewModelScope.launch { preferences.channelNames.collect { names -> _state.value = _state.value.copy(names = names) } }
        viewModelScope.launch { preferences.channelLogos.collect { logos -> _state.value = _state.value.copy(logos = logos) } }
        viewModelScope.launch { preferences.channelTileStyles.collect { styles -> _state.value = _state.value.copy(tileStyles = styles) } }
        // Until the viewer picks a PIN, 0000 is it, so locking and deleting always ask for one.
        viewModelScope.launch { preferences.pin.collect { value -> pinCode = value; _state.value = _state.value.copy(pinSet = true) } }
    }
    init {
        viewModelScope.launch {
            // Cache first, as the big apps do: the last playlist is on screen at once, and it is
            // downloaded again only when it is old, quietly, while the viewer already watches.
            // (It used to be downloaded again at every start, before anything could be watched.)
            // Fast start (owner, 8 Dec: a playlist of 300 000 entries kept the opening screen up for minutes): the live
            // channels first, then the whole list (films and series) read in the background while the viewer watches.
            val live = withContext(Dispatchers.IO) { dao.getLive().map { it.toChannel().also { c -> c.kind() } } }
            val cached = live.ifEmpty { withContext(Dispatchers.IO) { dao.getAll().map { it.toChannel().also { c -> c.kind() } } } }
            if (cached.isNotEmpty() && _state.value.channels.isEmpty()) {
                _state.value = _state.value.copy(channels = cached, selected = cached.lastWatched(lastChannelId) ?: cached.firstOrNull(), restLoading = live.isNotEmpty())
                if (live.isNotEmpty()) viewModelScope.launch {
                    val all = runCatching { withContext(Dispatchers.IO) { dao.getAll().map { it.toChannel().also { c -> c.kind() } } } }.getOrElse { emptyList() }
                    // Only if nothing replaced the list meanwhile (another playlist chosen, a reload).
                    if (all.size > live.size && _state.value.channels === live) {
                        _state.value = _state.value.copy(channels = all, selected = _state.value.selected ?: all.lastWatched(lastChannelId))
                    }
                    _state.value = _state.value.copy(restLoading = false)
                }
            }
            // While the opening screen shows: the tiles' names kept from before, and the logo index
            // (it changes logos, so the grid would otherwise be worked out again a moment later).
            withContext(Dispatchers.IO) { TileNameCache.load(File(getApplication<Application>().cacheDir, "tile-names")) }
            withTimeoutOrNull(3_000) { logoJob?.join() }
            preferences.playlistUrl.collect { saved ->
                // No playlist is bundled: a fresh install shows the welcome screen instead.
                if (_state.value.playlistUrl.isBlank() && saved.isNotBlank()) {
                    _state.value = _state.value.copy(playlistUrl = saved)
                    val (stampUrl, stampAt) = preferences.cacheStamp()
                    val fresh = stampUrl == saved && System.currentTimeMillis() - stampAt < CacheMaxAgeMillis
                    when {
                        _state.value.channels.isEmpty() -> loadPlaylist()
                        !fresh && !saved.startsWith("local://") -> loadPlaylist(quiet = true)
                    }
                }
                _state.value = _state.value.copy(ready = true)
            }
        }
    }
    init {
        viewModelScope.launch {
            val arabic = preferences.arabicGuide()
            _state.value = _state.value.copy(arabicGuide = arabic)
            // No guide of the playlist's: the Arabic one loads alone, once there are channels.
            if (arabic && preferences.epgUrl.first().isBlank()) launch {
                _state.first { it.channels.isNotEmpty() }
                if (epgJob?.isActive != true) loadEpg(silent = true)
            }
            preferences.epgUrl.collect { saved ->
                if (saved.isNotBlank() && _state.value.epgUrl.isBlank()) {
                    _state.value = _state.value.copy(epgUrl = saved)
                    // The guide keeps only the playlist's own channels, so it waits for them.
                    withTimeoutOrNull(60_000) { _state.first { it.channels.isNotEmpty() } }
                    // The saved guide loads by itself on start; a failure here stays quiet.
                    loadEpg(silent = true)
                }
            }
        }
    }
    init {
        viewModelScope.launch {
            preferences.favoriteIds.collect { ids -> _state.value = _state.value.copy(favorites = ids) }
        }
        viewModelScope.launch {
            preferences.favoriteOrder.collect { keys -> _state.value = _state.value.copy(favoriteOrder = keys) }
        }
    }
    /** Keeps the favourites in the order the viewer moved them to. */
    fun saveFavoriteOrder(keys: List<String>) {
        _state.value = _state.value.copy(favoriteOrder = keys)
        viewModelScope.launch { preferences.saveFavoriteOrder(keys) }
    }
    init {
        viewModelScope.launch {
            preferences.lastChannelId.collect { id ->
                lastChannelId = id
                val last = _state.value.channels.lastWatched(id)
                // Never swap out what is playing: a movie open on screen stays the movie.
                if (last != null && !_state.value.playing) _state.value = _state.value.copy(selected = last)
            }
        }
    }
    init {
        viewModelScope.launch {
            preferences.savedPlaylists.collect { saved ->
                val entries = saved.mapNotNull { raw ->
                    val split = raw.split("\t", limit = 2)
                    if (split.size == 2) PlaylistEntry(split[0], split[1]) else null
                }.sortedBy { it.name.lowercase() }
                _state.value = _state.value.copy(playlists = entries)
            }
        }
    }

    init {
        viewModelScope.launch {
            preferences.recentKeys.collect { keys -> _state.value = _state.value.copy(recent = keys) }
        }
        viewModelScope.launch {
            preferences.recentVodKeys.collect { keys -> _state.value = _state.value.copy(recentVod = keys) }
        }
        viewModelScope.launch {
            preferences.positions.collect { saved -> _state.value = _state.value.copy(positions = saved) }
        }
    }
    init {
        viewModelScope.launch {
            preferences.language.collect { code -> _state.value = _state.value.copy(language = code) }
        }
        viewModelScope.launch {
            preferences.groupMode.collect { mode -> _state.value = _state.value.copy(groupMode = mode) }
        }
        viewModelScope.launch {
            // The app reopens on the side list's last choice (a country, say).
            val choice = preferences.liveChoice.first()
            if (_state.value.searchQuery.isBlank()) _state.value = _state.value.copy(searchQuery = choice)
        }
        viewModelScope.launch {
            preferences.sectionOrder.collect { order -> _state.value = _state.value.copy(sectionOrder = order) }
        }
        viewModelScope.launch {
            preferences.sectionHidden.collect { hidden -> _state.value = _state.value.copy(sectionHidden = hidden) }
        }
    }
    fun setSectionOrder(mode: String, tokens: List<String>) {
        val order = _state.value.sectionOrder + (mode to tokens)
        _state.value = _state.value.copy(sectionOrder = order)
        viewModelScope.launch { preferences.saveSectionOrder(order) }
    }
    fun hideSection(mode: String, token: String) {
        val hidden = _state.value.sectionHidden + (mode to (_state.value.sectionHidden[mode].orEmpty() + token).distinct())
        _state.value = _state.value.copy(sectionHidden = hidden, searchQuery = if (_state.value.searchQuery == token) "__all" else _state.value.searchQuery)
        viewModelScope.launch { preferences.saveSectionHidden(hidden) }
    }
    /** Back to the default order, with every hidden entry shown again. */
    fun resetSections() {
        _state.value = _state.value.copy(sectionOrder = emptyMap(), sectionHidden = emptyMap())
        viewModelScope.launch { preferences.saveSectionOrder(emptyMap()); preferences.saveSectionHidden(emptyMap()) }
    }
    fun setGroupMode(mode: String) {
        // The old choice in the side list belongs to the old sections; start again from the top.
        // A region opened in the old mode belongs to its headings too: leaving it open drilled the
        // new mode's list into a heading that is not there (owner, 11 Dec: Language stopped working
        // after switching from a mode with an open region).
        _state.value = _state.value.copy(groupMode = mode, searchQuery = "", openRegion = null)
        viewModelScope.launch { preferences.saveGroupMode(mode) }
    }
    fun setLanguage(code: String) {
        _state.value = _state.value.copy(language = code)
        viewModelScope.launch { preferences.saveLanguage(code) }
    }
    /** The tile colour chosen for [channel]; null puts the automatic one back. */
    fun setTileStyle(channel: Channel, style: String?) {
        val styles = if (style == null) _state.value.tileStyles - channel.key else _state.value.tileStyles + (channel.key to style)
        _state.value = _state.value.copy(tileStyles = styles)
        viewModelScope.launch { preferences.saveChannelTileStyles(styles) }
    }
    /** A logo picked by the viewer for [channel]; null puts the playlist's own logo back. */
    fun setChannelLogo(channel: Channel, url: String?) {
        val own = _state.value.logos
        // "Original logo" on a channel with no logo of its own takes back the one picked for its category.
        val logos = when {
            !url.isNullOrBlank() -> own + (channel.key to url.trim())
            channel.key in own -> own - channel.key
            else -> sharedPicture(channel)?.let { own - groupLogoKey(channel.group, it.first) } ?: own
        }
        _state.value = _state.value.copy(logos = logos)
        viewModelScope.launch { preferences.saveChannelLogos(logos) }
    }

    /**
     * The provider's own picture of [channel] when other channels of its category show it too, and
     * how many show it (the channel included); null when the picture is its own.
     */
    fun sharedPicture(channel: Channel): Pair<String, Int>? {
        val raw = _state.value.channels
        val picture = raw.firstOrNull { it.key == channel.key }?.logo?.takeIf { it.isNotBlank() } ?: return null
        val count = raw.count { it.group == channel.group && it.logo == picture }
        return if (count >= 2) picture to count else null
    }

    /** Whether a logo was picked for [channel], by itself or for every channel of its category with its picture. */
    fun hasPickedLogo(channel: Channel): Boolean =
        channel.key in _state.value.logos || sharedPicture(channel)?.let { groupLogoKey(channel.group, it.first) in _state.value.logos } == true

    /** [url] for every channel of [channel]'s category that shows its provider picture, except those with a logo of their own. */
    fun setCategoryLogo(channel: Channel, url: String) {
        val picture = sharedPicture(channel)?.first ?: return setChannelLogo(channel, url)
        val logos = _state.value.logos - channel.key + (groupLogoKey(channel.group, picture) to url.trim())
        _state.value = _state.value.copy(logos = logos)
        viewModelScope.launch { preferences.saveChannelLogos(logos) }
    }
    fun showOpened() { _state.value = _state.value.copy(openShow = null) }

    // The last series opened, so going back and forth does not ask the server again.
    private val seasonCache = object : LinkedHashMap<String, ShowDetails>(16, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ShowDetails>?) = size > 12
    }
    // The last films opened: their genre and story, asked for once.
    private val infoCache = object : LinkedHashMap<String, TitleInfo?>(32, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TitleInfo?>?) = size > 40
    }

    /** A series' seasons: from the server for an Xtream series (once), else from the playlist. */
    suspend fun seasons(show: Channel): List<Season> {
        // One title made of a provider's one-series-per-episode entries: each asked for (a few at a time), together.
        val members = Shows.members(show, _state.value.channels)
        if (members.isNotEmpty()) {
            val gate = kotlinx.coroutines.sync.Semaphore(4)
            val episodes = kotlinx.coroutines.coroutineScope {
                members.map { member ->
                    async {
                        val own = gate.withPermit { runCatching { seasons(member) }.getOrElse { if (it is CancellationException) throw it; emptyList() } }.flatMap { it.episodes }
                        // The entry's name says which episode it is when it holds only one.
                        val said = Shows.episodeOf(member.name)
                        when {
                            said == null -> own
                            own.size == 1 -> listOf(own.first().copy(season = said.first, number = said.second))
                            else -> own.map { it.copy(season = said.first) }
                        }
                    }
                }.awaitAll().flatten()
            }
            return episodes.groupBy { it.season }.toSortedMap().map { (n, list) -> Season(n, list.sortedBy { it.number }) }
        }
        if (Shows.xtreamId(show) == null) {
            val channels = _state.value.channels
            return withContext(Dispatchers.Default) { Shows.seasonsFromPlaylist(show, channels) }
        }
        val cacheKey = _state.value.playlistUrl + "|" + show.key
        synchronized(seasonCache) { seasonCache[cacheKey] }?.let { return it.seasons }
        val loaded = repository.show(_state.value.playlistUrl, show)
        if (loaded.seasons.isNotEmpty()) synchronized(seasonCache) { seasonCache[cacheKey] = loaded }
        return loaded.seasons
    }

    /** What the provider tells about a series, once its seasons were asked for; null otherwise. */
    fun showInfo(show: Channel): TitleInfo? =
        synchronized(seasonCache) { seasonCache[_state.value.playlistUrl + "|" + show.key] }?.info

    /** A film's genre, story, year and rating from its Xtream account (asked for once, again if it failed); null elsewhere. */
    suspend fun titleInfo(movie: Channel): TitleInfo? {
        val cacheKey = _state.value.playlistUrl + "|" + movie.key
        synchronized(infoCache) { if (infoCache.containsKey(cacheKey)) return infoCache[cacheKey] }
        val info = runCatching { repository.movieInfo(_state.value.playlistUrl, movie) }
            .getOrElse { if (it is CancellationException) throw it; return null }
        synchronized(infoCache) { infoCache[cacheKey] = info }
        return info
    }

    /** A series an episode is played from: listed in the Series page's watch history. */
    fun rememberShow(show: Channel) = rememberWatched(show)

    private fun rememberWatched(channel: Channel) {
        if (channel.kind() != ChannelKind.Live) {
            // Movies and episodes have a history of their own.
            val vod = (listOf(channel.key) + _state.value.recentVod.filterNot { it == channel.key }).take(40)
            _state.value = _state.value.copy(recentVod = vod)
            viewModelScope.launch { preferences.saveRecentVod(vod) }
            return
        }
        val updated = (listOf(channel.key) + _state.value.recent.filterNot { it == channel.key }).take(20)
        _state.value = _state.value.copy(recent = updated)
        viewModelScope.launch { preferences.saveRecent(updated) }
    }

    fun setError(value: String) { _state.value = _state.value.copy(error = value) }
    /** A file another app opened with galsa TV ("Open with"): imported under the file's own name. */
    fun importOpened(uri: Uri) {
        val shown = runCatching {
            getApplication<Application>().contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment
        importPlaylist(uri, shown?.substringAfterLast('/')?.substringBeforeLast('.')?.takeIf { it.isNotBlank() })
    }
    fun importPlaylist(uri: Uri, fileName: String? = null) {
        startPlaylistJob {
            val name = fileName ?: _state.value.playlistName.trim().ifBlank { "Imported playlist ${_state.value.playlists.size + 1}" }
            // The list on screen now, put back if this import fails after some of it was replaced.
            val before = _state.value.channels
            val beforeSelected = _state.value.selected
            _state.value = _state.value.copy(loading = true, error = null, importing = name, imported = 0)
            runCatching {
                // Reading, parsing and writing a large file must not freeze the screen: all of it
                // happens here, off the main thread (the file used to be read on the main thread).
                withContext(Dispatchers.IO) {
                    val fileName = "import-${System.currentTimeMillis()}.m3u"
                    playlistDirectory.mkdirs()
                    val file = File(playlistDirectory, fileName)
                    // Copied to the app's own file first, then read from there line by line.
                    try {
                        getApplication<Application>().contentResolver.openInputStream(uri)
                            ?.use { source -> file.outputStream().use { source.copyTo(it) } }
                            ?: error("Unable to open the selected M3U file")
                        // Streamed into the cache in batches of 1 000: a huge playlist used to sit
                        // in memory as one list (and a second copy again for the database write) and
                        // ran small TVs out of memory. The live channels already read show on screen
                        // while the rest is still being imported.
                        val imported = ArrayList<Channel>()
                        val live = ArrayList<Channel>()
                        var published = 0
                        var cleared = false
                        val input = file.reader().buffered()
                        try {
                            val batches = M3uBatchReader(input.lineSequence())
                            while (true) {
                                val batch = batches.nextBatch(1000)
                                if (batch.isEmpty()) break
                                for (index in batch.indices) batch[index].kind()
                                if (!cleared) {
                                    dao.clear()
                                    cleared = true
                                }
                                dao.insertAll(batch.map { ChannelEntity.from(it) })
                                imported += batch
                                live += batch.filter { it.kind() == ChannelKind.Live }
                                // The screen is redrawn from the state on every change, so the count
                                // and the channels go out together, and only every IMPORT_PUBLISH_EVERY
                                // channels: each one reworks the whole list on a background thread.
                                if (published == 0 || batches.total - published >= IMPORT_PUBLISH_EVERY) {
                                    published = batches.total
                                    // This runs on a background thread: update() keeps a change made meanwhile on the
                                    // main thread (a favourite, a hidden channel) instead of writing over it.
                                    _state.update { it.copy(
                                        imported = published,
                                        channels = live.toList(),
                                        selected = live.lastWatched(lastChannelId) ?: live.firstOrNull()
                                    ) }
                                }
                            }
                        } finally {
                            input.close()
                        }
                        require(imported.isNotEmpty()) { "The selected file contains no playable M3U channels" }
                        Triple(imported, name, fileName)
                    } catch (e: Throwable) {
                        file.delete()
                        // A half-imported cache must not survive: the next start would show half a
                        // playlist instead of loading the saved one again. A cancelled import is
                        // left alone: the job that replaced it writes the cache instead.
                        if (e !is CancellationException) runCatching { dao.clear() }
                        throw e
                    }
                }
            }
                .onSuccess { (channels, name, fileName) ->
                    val localUrl = "local://$fileName"
                    dropGuideOf(_state.value.playlistUrl)
                    val updated = (_state.value.playlists.filterNot { it.url == localUrl } + PlaylistEntry(name, localUrl))
                    _state.value = _state.value.copy(
                        channels = channels, selected = channels.lastWatched(lastChannelId) ?: channels.firstOrNull(), loading = false,
                        tab = "Live TV", playlistName = name, playlistUrl = localUrl, playlists = updated, importing = null, imported = 0
                    )
                    preferences.savePlaylists(updated.map { "${it.name}\t${it.url}" }.toSet())
                    // Remembered as the active playlist, so the app reopens on it.
                    preferences.savePlaylist(localUrl)
                    preferences.saveCacheStamp(localUrl)
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _state.value = _state.value.copy(
                        channels = before, selected = beforeSelected, loading = false, importing = null, imported = 0,
                        error = e.message ?: "Unable to import playlist"
                    )
                }
        }
    }
    /** A guide address set by the viewer; it also turns the guide back on after a removal. */
    fun setEpgUrl(value: String) {
        _state.value = _state.value.copy(epgUrl = value)
        viewModelScope.launch { preferences.saveEpgOff(false) }
    }
    /** Clears the TV guide and keeps it off until the viewer sets an address again. */
    fun removeEpg() {
        epgJob?.cancel()
        ownPrograms = emptyList()
        _state.value = _state.value.copy(epgUrl = "", programs = arabicPrograms)
        viewModelScope.launch { preferences.saveEpg(""); preferences.saveEpgOff(true) }
        if (_state.value.arabicGuide && arabicPrograms.isEmpty()) loadEpg(silent = true)
    }
    /** The guide an Xtream account brought with it leaves with that account; one set by hand stays. */
    private fun dropGuideOf(playlistUrl: String) {
        if (!cameWithPlaylist(_state.value.epgUrl, playlistUrl)) return
        epgJob?.cancel()
        ownPrograms = emptyList()
        _state.value = _state.value.copy(epgUrl = "", programs = arabicPrograms)
        viewModelScope.launch { preferences.saveEpg("") }
    }
    /** Settings › TV guide: the Arabic guide beside the playlist's own, on or off. */
    fun setArabicGuide(on: Boolean) {
        _state.value = _state.value.copy(arabicGuide = on, error = null)
        viewModelScope.launch { preferences.saveArabicGuide(on) }
        if (on) loadEpg(arabicOnly = epgJob?.isActive != true)
        else {
            arabicPrograms = emptyList()
            _state.value = _state.value.copy(programs = ownPrograms)
        }
    }
    /**
     * A new playlist by its address. It is saved, and takes over from the playing one, only once its channels
     * have come in: one that does not work is not added (owner, 12 Dec).
     */
    fun addPlaylist(name: String, url: String) {
        val value = url.trim()
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            _state.value = _state.value.copy(error = "Enter a valid http(s) playlist URL")
            return
        }
        val shown = name.trim().ifBlank { "Playlist ${_state.value.playlists.size + 1}" }
        loadPlaylist(value, openLive = true, adding = PlaylistEntry(shown, value))
    }
    /** A saved playlist under a new name; a blank name keeps the old one. */
    fun renamePlaylist(entry: PlaylistEntry, name: String) {
        val value = name.trim().ifBlank { return }
        val updated = _state.value.playlists.map { if (it.url == entry.url) it.copy(name = value) else it }
        val active = entry.url == _state.value.playlistUrl
        _state.value = _state.value.copy(playlists = updated, playlistName = if (active) value else _state.value.playlistName)
        viewModelScope.launch { preferences.savePlaylists(updated.map { "${it.name}\t${it.url}" }.toSet()) }
    }

    /** A saved playlist at a new address; the playing one loads again from it. */
    fun relinkPlaylist(entry: PlaylistEntry, url: String) {
        val value = url.trim()
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            _state.value = _state.value.copy(error = "Enter a valid http(s) playlist URL")
            return
        }
        if (value == entry.url) return
        val moved = entry.copy(url = value)
        val updated = _state.value.playlists.filterNot { it.url == value }.map { if (it.url == entry.url) moved else it }
        _state.value = _state.value.copy(playlists = updated)
        viewModelScope.launch { preferences.savePlaylists(updated.map { "${it.name}\t${it.url}" }.toSet()) }
        if (entry.url == _state.value.playlistUrl) selectPlaylist(moved)
    }

    fun removePlaylist(entry: PlaylistEntry) {
        val updated = _state.value.playlists.filterNot { it.url == entry.url }
        val wasActive = entry.url == _state.value.playlistUrl
        val nothingLeft = updated.isEmpty()
        // A load still on its way would bring the channels of a removed playlist back.
        if (nothingLeft) playlistJob?.cancel()
        if (nothingLeft) dropGuideOf(entry.url)
        _state.value = if (nothingLeft) {
            // No playlist left: drop its channels too, so the app goes back to the welcome screen.
            _state.value.withoutPlaylists()
        } else {
            _state.value.copy(playlists = updated)
        }
        viewModelScope.launch {
            // Clear the active address first, so nothing reloads the playlist that was just removed.
            if (nothingLeft) preferences.savePlaylist("")
            preferences.savePlaylists(updated.map { "${it.name}\t${it.url}" }.toSet())
            if (nothingLeft) dao.clear()
            if (entry.url.startsWith("local://")) {
                File(playlistDirectory, entry.url.removePrefix("local://")).delete()
            }
        }
        // The playing playlist was removed but others remain: move to the first of them.
        if (!nothingLeft && wasActive) selectPlaylist(updated.first())
    }
    fun selectPlaylist(entry: PlaylistEntry) {
        if (entry.url != _state.value.playlistUrl) dropGuideOf(_state.value.playlistUrl)
        _state.value = _state.value.copy(playlistName = entry.name, playlistUrl = entry.url)
        if (!entry.url.startsWith("local://")) {
            loadPlaylist(entry.url)
            return
        }
        startPlaylistJob {
            // One being added meanwhile was stopped: its "Loading…" line goes too.
            _state.value = _state.value.copy(loading = true, error = null, importing = null, imported = 0)
            runCatching { readChannels(entry.url) }.onSuccess { channels ->
                _state.value = _state.value.copy(channels = channels, selected = channels.lastWatched(lastChannelId) ?: channels.firstOrNull(), loading = false, tab = "Live TV")
                // Remembered as the active playlist, so the app reopens on it.
                preferences.savePlaylist(entry.url)
                dao.replaceAll(channels)
                preferences.saveCacheStamp(entry.url)
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Unable to load saved playlist")
            }
        }
    }
    /** Loads the playlist's guide, then the Arabic one when it is on (or that one alone); one failing leaves the other. */
    fun loadEpg(silent: Boolean = false, arabicOnly: Boolean = false) {
        val url = _state.value.epgUrl
        epgJob?.cancel()
        // An error from before would read as this one failing.
        _state.update { it.copy(epgLoading = true, error = if (silent) it.error else null) }
        val job = viewModelScope.launch {
            // Only programmes of this playlist's channels (matched by id or by name, as the player does).
            val channels = _state.value.channels
            val ids = HashSet<String>(channels.size * 2)
            for (c in channels) if (c.kind() == ChannelKind.Live) { ids += c.id; ids += guideId(c.id); ids += c.name.lowercase() }
            val wanted: ((String) -> Boolean)? = if (ids.isEmpty()) null else { id -> id in ids || id.lowercase() in ids }
            val arabic = _state.value.arabicGuide
            if (!arabicOnly && (url.isNotBlank() || !arabic)) runCatching { epgRepository.load(url, wanted) }.onSuccess { (guide, items) ->
                ownPrograms = items
                // A playlist given as the guide is replaced by the guide it names.
                _state.value = _state.value.copy(epgUrl = guide)
                showGuides(channels)
                epgLoadedAt = System.currentTimeMillis()
                preferences.saveEpg(guide)
            }.onFailure { e ->
                if (e is CancellationException) throw e
                if (!silent) _state.value = _state.value.copy(error = e.message ?: "Unable to load EPG")
            }
            if (arabic) runCatching { epgRepository.load(ArabicGuideUrl, wanted) }.onSuccess { (_, items) ->
                // Turned off meanwhile: not brought back.
                if (_state.value.arabicGuide) {
                    arabicPrograms = items
                    showGuides(channels)
                    if (url.isBlank()) epgLoadedAt = System.currentTimeMillis()
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                if (!silent) _state.value = _state.value.copy(error = e.message ?: "Unable to load EPG")
            }
        }
        epgJob = job
        // Finished, failed or stopped alike; not when a newer download has taken its place.
        job.invokeOnCompletion { if (epgJob === job) _state.update { it.copy(epgLoading = false) } }
    }
    private suspend fun showGuides(channels: List<Channel>) {
        val own = ownPrograms
        val arabic = arabicPrograms
        val both = withContext(Dispatchers.Default) { mergedGuide(own, arabic, channels) }
        _state.value = _state.value.copy(programs = if (_state.value.arabicGuide) both else own)
    }
    /** OK on a coming programme in the player's guide list: remind of it, or no longer. */
    fun toggleReminder(channel: Channel, program: EpgProgram) {
        val record = reminderRecord(channel, program)
        val reminders = _state.value.reminders.let { if (record in it) it - record else it + record }
        _state.value = _state.value.copy(reminders = reminders)
        viewModelScope.launch { preferences.saveReminders(reminders) }
        scheduleReminders()
    }
    fun dismissReminder() { _state.value = _state.value.copy(reminderDue = null) }
    fun setReminderSound(on: Boolean) {
        _state.value = _state.value.copy(reminderSound = on)
        viewModelScope.launch { preferences.saveReminderSound(on) }
    }
    /** Waits for the next reminder (only while the app runs), then shows it and waits for the one after. */
    private fun scheduleReminders() {
        reminderJob?.cancel()
        val next = _state.value.reminders.mapNotNull { record -> Reminder.of(record)?.let { record to it } }.minByOrNull { it.second.start } ?: return
        reminderJob = viewModelScope.launch {
            delay((next.second.start - System.currentTimeMillis()).coerceAtLeast(0L))
            val reminders = _state.value.reminders - next.first
            val needed = reminderNeeded(next.second, _state.value.playing, _state.value.selected, System.currentTimeMillis())
            _state.value = _state.value.copy(reminders = reminders, reminderDue = if (needed) next.second else _state.value.reminderDue)
            preferences.saveReminders(reminders)
            scheduleReminders()
        }
    }
    /**
     * Called whenever the app comes back on screen. The guide holds only the next 24 hours, and a
     * TV keeps the app in memory for days, so a guide loaded long ago is quietly loaded again.
     */
    fun refreshEpgIfStale() {
        if ((_state.value.epgUrl.isBlank() && !_state.value.arabicGuide) || epgJob?.isActive == true) return
        if (System.currentTimeMillis() - epgLoadedAt < EpgMaxAgeMillis) return
        loadEpg(silent = true)
    }
    private companion object {
        /** Made every day by tools/tv_guide.py (the branch `epg`): Arab channels, with the right hours. */
        const val ArabicGuideUrl = "https://raw.githubusercontent.com/walidplayx-debug/streamtv/epg/guide.xml.gz"
        const val EpgMaxAgeMillis = 6L * 60 * 60 * 1000
        /** A cached playlist older than this is downloaded again (quietly) at start. */
        const val CacheMaxAgeMillis = 24L * 60 * 60 * 1000
    }
    fun setSearchText(value: String) { _state.value = _state.value.copy(searchText = value) }
    fun setSearchQuery(value: String) {
        _state.value = _state.value.copy(searchQuery = value)
        viewModelScope.launch { preferences.saveLiveChoice(value) }
    }
    fun setOpenRegion(region: String) { _state.value = _state.value.copy(openRegion = region) }
    // Leaving a tab leaves its typed search behind: coming back to Search finds it clean.
    fun selectTab(value: String) {
        val now = _state.value
        _state.value = now.copy(tab = value, searchText = if (value == now.tab) now.searchText else "")
    }
    fun select(channel: Channel, from: List<Channel>? = null, title: String? = null) {
        // A locked channel asks for the PIN first.
        if (channel.key in _state.value.locked) {
            _state.value = _state.value.copy(pin = PinPrompt("open", channel, from, title), pinError = false)
            return
        }
        play(channel, from, title)
    }
    private fun play(channel: Channel, from: List<Channel>?, title: String?) {
        // A series is not a stream: it opens on its seasons and episodes.
        if (channel.isShow()) {
            _state.value = _state.value.copy(tab = "Series", openShow = channel)
            return
        }
        if (channel.kind() != ChannelKind.Live) {
            // A movie plays on its own: no channel list, no zapping, and the last channel stays the last channel.
            _state.value = _state.value.copy(selected = channel, playing = true)
            rememberWatched(channel)
            return
        }
        lastChannelId = channel.key
        val current = _state.value.queue
        val queue = from ?: if (current.any { it.key == channel.key }) current else _state.value.channels
        _state.value = _state.value.copy(
            selected = channel, playing = true, queue = queue,
            queueTitle = title ?: if (from == null && queue === current) _state.value.queueTitle else "All channels"
        )
        rememberWatched(channel)
        viewModelScope.launch { preferences.saveLastChannel(channel.key) }
    }
    /** Set by [selectPrevious]: the channel it leaves counts, however short it was watched. */
    private var swapping = false
    /** "Previous channel" in the options over the video. */
    fun selectPrevious(channel: Channel) { swapping = true; select(channel) }
    init {
        viewModelScope.launch {
            var now: String? = null
            var since = 0L
            _state.map { s -> s.selected?.takeIf { s.playing && it.kind() == ChannelKind.Live }?.key }.distinctUntilChanged().collect { key ->
                val left = now?.let { links[it] ?: it }
                now = key
                // The same channel going on with a new link was not left.
                if (left != null && left == key) return@collect
                val time = android.os.SystemClock.elapsedRealtime()
                if (left != null) _state.value = _state.value.copy(watched = watchedAfter(_state.value.watched, left, time - since, swapping))
                swapping = false
                since = time
            }
        }
    }
    fun stopPlaying() { _state.value = _state.value.copy(playing = false) }
    /** Stops playback in [minutes] from now (0 turns it off). For tonight only: nothing is saved. */
    fun setSleepTimer(minutes: Int) {
        _state.value = _state.value.copy(sleepAt = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L)
    }
    /** [passing]: an arrow is held; the channels passed over do not enter the history (it keeps 20), [zapEnd] adds the last. */
    fun zap(delta: Int, passing: Boolean = false) {
        val channels = _state.value.queue.ifEmpty { _state.value.channels }
        if (channels.isEmpty()) return
        val current = channels.indexOfFirst { it.key == _state.value.selected?.key }.let { if (it < 0) 0 else it }
        // Zapping skips channels that are hidden or locked.
        val skip = _state.value.hidden + _state.value.locked
        var next = current
        var selected: Channel? = null
        for (step in 1..channels.size) {
            next = (next + delta + channels.size) % channels.size
            if (channels[next].key !in skip) { selected = channels[next]; break }
        }
        if (selected == null || selected.key == _state.value.selected?.key) return
        lastChannelId = selected.key
        _state.value = _state.value.copy(selected = selected)
        if (!passing) zapEnd()
    }
    fun zapEnd() {
        val channel = _state.value.selected ?: return
        rememberWatched(channel)
        viewModelScope.launch { preferences.saveLastChannel(channel.key) }
    }
    /** Remembers where a movie was left, so it can be resumed. Very start or very end: nothing to resume. */
    fun savePosition(channel: Channel, position: Long, duration: Long) {
        val keep = duration > 0 && position > 30_000L && position < duration - 60_000L
        val current = _state.value.positions
        val updated = if (keep) (current - channel.key) + (channel.key to (position to duration)) else current - channel.key
        if (updated == current) return
        val trimmed = if (updated.size > 200) updated.entries.drop(updated.size - 200).associate { it.key to it.value } else updated
        _state.value = _state.value.copy(positions = trimmed)
        viewModelScope.launch { preferences.savePositions(trimmed) }
    }
    fun hideChannel(channel: Channel) {
        val hidden = _state.value.hidden + channel.key
        _state.value = _state.value.copy(hidden = hidden)
        viewModelScope.launch { preferences.saveHidden(hidden) }
        if (_state.value.playing && _state.value.selected?.key == channel.key) {
            zap(1)
            if (_state.value.selected?.key == channel.key) stopPlaying()
        }
    }
    /** The hidden channels themselves (the screens' list leaves them out), to show them in Settings. */
    fun hiddenChannels(): List<Channel> = _state.value.channels.filter { it.key in _state.value.hidden }
    fun unhideChannel(key: String) {
        val hidden = _state.value.hidden - key
        _state.value = _state.value.copy(hidden = hidden)
        viewModelScope.launch { preferences.saveHidden(hidden) }
    }
    fun unhideSection(mode: String, token: String) {
        val hidden = _state.value.sectionHidden + (mode to _state.value.sectionHidden[mode].orEmpty().minus(token))
        _state.value = _state.value.copy(sectionHidden = hidden)
        viewModelScope.launch { preferences.saveSectionHidden(hidden) }
    }
    fun restoreHidden() {
        _state.value = _state.value.copy(hidden = emptySet())
        viewModelScope.launch { preferences.saveHidden(emptySet()) }
    }
    fun renameChannel(channel: Channel, name: String) {
        val clean = name.trim().replace("\t", " ").replace("\n", " ")
        val names = if (clean.isBlank()) _state.value.names - channel.key else _state.value.names + (channel.key to clean)
        _state.value = _state.value.copy(names = names)
        viewModelScope.launch { preferences.saveChannelNames(names) }
    }
    fun toggleLock(channel: Channel) {
        when {
            channel.key in _state.value.locked -> _state.value = _state.value.copy(pin = PinPrompt("unlock", channel), pinError = false)
            // Locking asks for the PIN too, so nobody can lock channels by accident or as a prank.
            else -> _state.value = _state.value.copy(pin = PinPrompt("lock", channel), pinError = false)
        }
    }
    /** Hiding asks for the PIN on the card, the same way locking does. */
    fun requestHide(channel: Channel) {
        _state.value = _state.value.copy(
            pin = PinPrompt("hide", channel),
            pinError = false
        )
    }
    private fun setLocked(keys: Set<String>) {
        _state.value = _state.value.copy(locked = keys)
        viewModelScope.launch { preferences.saveLocked(keys) }
    }
    fun changePin() {
        _state.value = _state.value.copy(pin = PinPrompt("verify", changing = true), pinError = false)
    }
    /** Runs [action] only after the PIN (0000 until the viewer picks one) is entered. */
    fun protect(label: String? = null, reason: String? = null, action: () -> Unit) {
        pendingAction = action
        _state.value = _state.value.copy(pin = PinPrompt("confirm", label = label, reason = reason), pinError = false)
    }
    fun cancelPin() {
        pendingAction = null
        pendingPin = ""
        _state.value = _state.value.copy(pin = null, pinError = false)
    }
    /** Returns true when the PIN was accepted and the question is finished (nothing more to ask). */
    fun submitPin(value: String): Boolean {
        val prompt = _state.value.pin ?: return false
        if (prompt.purpose == "set") {
            if (!Regex("\\d{4}").matches(value)) { _state.value = _state.value.copy(pinError = true); return false }
            // A new PIN is typed twice, so a slip of the finger cannot lock the viewer out.
            pendingPin = value
            _state.value = _state.value.copy(pin = prompt.copy(purpose = "repeat", mismatch = false), pinError = false)
            return false
        }
        if (prompt.purpose == "repeat") {
            val first = pendingPin
            pendingPin = ""
            if (value != first) {
                _state.value = _state.value.copy(pin = prompt.copy(purpose = "set", mismatch = true), pinError = false)
                return false
            }
            pinCode = value
            _state.value = _state.value.copy(pin = null, pinError = false, pinSet = true)
            viewModelScope.launch { preferences.savePin(value) }
            prompt.channel?.let { if (prompt.then == "hide") hideChannel(it) else setLocked(_state.value.locked + it.key) }
            return true
        }
        if (!pinMatches(value, pinCode)) { _state.value = _state.value.copy(pinError = true); return false }
        _state.value = _state.value.copy(pin = null, pinError = false)
        when (prompt.purpose) {
            "open" -> prompt.channel?.let { play(it, prompt.from, prompt.title) }
            "unlock" -> prompt.channel?.let { setLocked(_state.value.locked - it.key) }
            "lock" -> prompt.channel?.let { setLocked(_state.value.locked + it.key) }
            "hide" -> prompt.channel?.let { hideChannel(it) }
            // The old PIN was right: the same card now asks for the new one.
            "verify" -> { _state.value = _state.value.copy(pin = PinPrompt("set", changing = prompt.changing)); return false }
            "confirm" -> { val action = pendingAction; pendingAction = null; action?.invoke() }
        }
        return true
    }
    /** Several channels at once (Select several, owner, 19 Dec): into Favourites, locked or hidden. */
    fun addFavorites(keys: Set<String>) {
        val f = _state.value.favorites + keys
        _state.value = _state.value.copy(favorites = f)
        viewModelScope.launch { preferences.saveFavorites(f) }
    }
    fun removeFavorites(keys: Set<String>) {
        val f = _state.value.favorites.toMutableSet()
        f.removeAll(keys)
        // One saved the old way, by the shared id: the other streams with that id stay.
        val old = _state.value.channels.filter { it.key in keys && it.id in f }.mapTo(HashSet()) { it.id }
        if (old.isNotEmpty()) { f.removeAll(old); _state.value.channels.filter { it.id in old && it.key !in keys }.forEach { f.add(it.key) } }
        _state.value = _state.value.copy(favorites = f)
        viewModelScope.launch { preferences.saveFavorites(f) }
    }
    fun lockMany(keys: Set<String>) = setLocked(_state.value.locked + keys)
    fun hideMany(keys: Set<String>) = _state.value.channels.filter { it.key in keys }.forEach { hideChannel(it) }
    /** Favourites are kept per playlist entry, so two streams that share an id stay independent. */
    fun toggleFavorite(channel: Channel) {
        val f = _state.value.favorites.toMutableSet()
        if (f.hasFavorite(channel)) {
            if (f.remove(channel.id)) {
                // An entry saved the old way, by the shared id: the other streams with that id stay.
                _state.value.channels.filter { it.id == channel.id && it.key != channel.key }.forEach { f.add(it.key) }
            }
            f.remove(channel.key)
        } else {
            f.add(channel.key)
        }
        _state.value = _state.value.copy(favorites = f)
        viewModelScope.launch { preferences.saveFavorites(f) }
    }
    /** Moves favourites saved by the old shared id over to the playlist entries that have that id. */
    private fun moveOldFavorites(channels: List<Channel>) {
        val saved = _state.value.favorites
        if (saved.isEmpty() || channels.isEmpty()) return
        val keys = channels.mapTo(HashSet()) { it.key }
        val byId = channels.groupBy { it.id }
        // Only entries that match this playlist are moved; others may belong to another playlist.
        val old = saved.filter { it !in keys && byId.containsKey(it) }
        if (old.isEmpty()) return
        val updated = (saved - old.toSet()) + old.flatMap { id -> byId[id].orEmpty().map { it.key } }
        _state.value = _state.value.copy(favorites = updated)
        viewModelScope.launch { preferences.saveFavorites(updated) }
    }
    /**
     * [openLive]: a playlist that was just added opens on Live TV once its channels are in.
     * [quiet]: a background refresh of the playlist already on screen. No loading state and no
     * error: the cached channels stay until the new ones are complete, then swap in at once.
     *
     * An Xtream account arrives in two parts: its live channels first (seconds), then its movies
     * and series while the viewer can already watch, as the big IPTV apps do. [liveOnly]: a quiet refresh that leaves an
     * Xtream account's movies and series as they are.
     */
    fun loadPlaylist(urlOverride: String? = null, openLive: Boolean = false, quiet: Boolean = false, adding: PlaylistEntry? = null, refresh: Boolean = false, liveOnly: Boolean = false) {
        val url = (urlOverride ?: _state.value.playlistUrl).trim()
        startPlaylistJob {
            // A playlist being added shows by its own name while it loads, as an imported file does.
            if (!quiet) _state.value = _state.value.copy(loading = true, error = null, importing = adding?.name, imported = 0)
            // An imported file is read again from the app's copy (it is the active playlist after a restart too).
            runCatching { readChannels(url).also { require(adding == null || it.isNotEmpty()) } }.onSuccess { first ->
                if (adding != null) {
                    // The account before leaves with its guide, or the new one would be left without its own.
                    if (url != _state.value.playlistUrl) dropGuideOf(_state.value.playlistUrl)
                    val updated = _state.value.playlists.filterNot { it.url == url } + adding
                    _state.value = _state.value.copy(playlists = updated, playlistName = adding.name, playlistUrl = url)
                    preferences.savePlaylists(updated.map { "${it.name}\t${it.url}" }.toSet())
                }
                // A guide that comes with the playlist (an Xtream account's own, or the one an M3U names
                // in its first line) is used when no guide was set, as the big apps do.
                val guide = XtreamAccount.from(url)?.guideUrl ?: M3uParser.lastGuideUrl
                // A reload while something plays leaves it playing.
                val keep = quiet || _state.value.playing
                var channels = first
                // The same playlist again: what the viewer keeps follows channels whose link changed.
                val again = adding == null && url == _state.value.playlistUrl
                if (quiet) {
                    val before = if (XtreamAccount.from(url) != null) _state.value.channels else emptyList()
                    channels = PlaylistRepository.refreshed(first, if (liveOnly) emptyList() else repository.loadMore(url, first), before)
                    val moved = if (again) linksMoved(channels) else emptyMap()
                    _state.value = _state.value.following(channels, moved)
                    keepMoved(moved)
                } else {
                    val moved = if (again) linksMoved(channels) else emptyMap()
                    _state.value = _state.value.following(channels, moved)
                    _state.value = _state.value.copy(loading = false, importing = null, selected = if (keep) _state.value.selected else channels.firstOrNull())
                    keepMoved(moved)
                    if (openLive) _state.value = _state.value.copy(tab = "Live TV", searchQuery = "")
                }
                moveOldFavorites(channels)
                preferences.savePlaylist(url)
                dao.replaceAll(channels)
                if (takesPlaylistGuide(guide, _state.value.epgUrl, preferences.epgOff(), refresh)) {
                    _state.value = _state.value.copy(epgUrl = guide!!)
                    if (refresh) preferences.saveEpgOff(false)
                    loadEpg(silent = true)
                } else if (!quiet && _state.value.arabicGuide) loadEpg(silent = true) // Kept only for the channels of the list before.
                if (!quiet) {
                    val more = repository.loadMore(url, first)
                    if (more.isNotEmpty()) {
                        channels = PlaylistRepository.merge(first, more)
                        _state.value = _state.value.copy(channels = channels)
                        dao.replaceAll(channels)
                    }
                }
                if (!liveOnly || XtreamAccount.from(url) == null) preferences.saveCacheStamp(url)
            }.onFailure { e ->
                if (e is CancellationException) throw e
                val message = if (adding != null) "This playlist does not work, so it was not added" else e.message ?: "Unable to load playlist"
                if (!quiet) _state.value = _state.value.copy(loading = false, importing = null, error = message)
            }
        }
    }
}

/** A programme the viewer asked to be reminded of: its channel (by key), when it starts, its name. */
data class Reminder(val channelKey: String, val start: Long, val title: String) {
    companion object {
        fun of(record: String): Reminder? = record.split('\t').takeIf { it.size == 3 }
            ?.let { (key, start, title) -> start.toLongOrNull()?.let { Reminder(key, it, title) } }
    }
}

/**
 * A reminder is worth showing unless its channel is the one already playing, or its programme
 * began long ago ([REMINDER_LATE_MILLIS]): a TV asleep overnight lets the wait run on after waking.
 */
internal fun reminderNeeded(due: Reminder, playing: Boolean, watching: Channel?, now: Long = due.start): Boolean =
    now - due.start <= REMINDER_LATE_MILLIS && !(playing && watching?.key == due.channelKey)

/** A reminder still shows this long after its programme started (the app was opened just then). */
internal const val REMINDER_LATE_MILLIS = 5L * 60 * 1000

/** Channels imported between screen updates while a playlist loads: each one reworks the whole list on a background thread. */
internal const val IMPORT_PUBLISH_EVERY = 50_000

/** How a reminder is saved: "channel key<TAB>start<TAB>title". */
internal fun reminderRecord(channel: Channel, program: EpgProgram): String =
    channel.key + "\t" + program.startEpochMillis + "\t" + program.title.replace('\t', ' ')

/**
 * True when the guide a playlist brings ([guide]) is to be used: none is set, and the guide was not removed in
 * Settings ([off]), or the viewer pressed Refresh, which brings it back (owner, 19 Dec).
 */
internal fun takesPlaylistGuide(guide: String?, current: String, off: Boolean, refresh: Boolean): Boolean =
    guide != null && current.isBlank() && (refresh || !off)

/**
 * The playlist's guide and the Arabic one together. A channel the Arabic guide has takes its programmes from there
 * alone: its hours are corrected, and two guides mixed on one channel would overlap. Matched as the player does.
 */
internal fun mergedGuide(own: List<EpgProgram>, arabic: List<EpgProgram>, channels: List<Channel>): List<EpgProgram> {
    if (own.isEmpty() || arabic.isEmpty()) return own + arabic
    val ids = arabic.mapTo(HashSet()) { it.channelId }
    val names = ids.mapTo(HashSet()) { it.lowercase() }
    val replaced = HashSet<String>()
    val replacedNames = HashSet<String>()
    for (c in channels) if (c.id in ids || guideId(c.id) in ids || c.name.lowercase() in names) {
        replaced += c.id; replaced += guideId(c.id); replacedNames += c.name.lowercase()
    }
    return arabic + own.filterNot { it.channelId in replaced || it.channelId.lowercase() in replacedNames }
}

/** True when [epgUrl] is the guide of the Xtream account behind [playlistUrl]. */
internal fun cameWithPlaylist(epgUrl: String, playlistUrl: String): Boolean =
    epgUrl.isNotBlank() && XtreamAccount.from(playlistUrl)?.guideUrl == epgUrl

/** The PIN a viewer has before choosing one. */
internal const val DefaultPin = "0000"

/** True when [typed] is the saved PIN, or 0000 while none has been saved. */
internal fun pinMatches(typed: String, saved: String): Boolean = typed == saved.ifBlank { DefaultPin }

/**
 * The live channels left, newest first, after leaving [left]: it counts once watched for 20 seconds, so channels only
 * passed by do not; or at once when left by "Previous channel" itself ([swapped]), so that goes back and forth (owner, 22 Dec).
 */
internal fun watchedAfter(watched: List<String>, left: String, millis: Long, swapped: Boolean): List<String> =
    if (swapped || millis >= 20_000L) (listOf(left) + (watched - left)).take(2) else watched

/** The channel "Previous channel" goes to from [now]. */
internal fun previousOf(watched: List<String>, now: String): String? = watched.firstOrNull { it != now }
