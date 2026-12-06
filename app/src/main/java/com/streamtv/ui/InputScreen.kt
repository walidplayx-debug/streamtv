package com.streamtv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val EntryInk get() = ActivePalette.current.ink
private val EntryWhite get() = ActivePalette.current.text
private val EntryMuted get() = ActivePalette.current.muted
private val EntryGlass get() = ActivePalette.current.glass

/**
 * Full-screen text entry for TV. Floating TV keyboards sit over the lower half of the screen
 * and do not resize the window, so every control lives in the top half. Owner's look (6 Dec): no
 * card, a quiet title, the link first, soft corners, one row of buttons (no Paste: on a TV the link
 * comes from the phone's keyboard). ✓ on a phone or OK on the remote moves on: link, name, save.
 */
@Composable
fun TextEntryScreen(
    title: String,
    urlHint: String,
    initialUrl: String,
    exampleUrl: String?,
    showName: Boolean,
    saveLabel: String,
    onSave: (name: String, url: String) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf(initialUrl) }
    var message by remember { mutableStateOf<String?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current
    val urlField = remember { FocusRequester() }
    val nameField = remember { FocusRequester() }
    val saveButton = remember { FocusRequester() }

    fun submit() {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            message = "The address must start with http:// or https://"
            return
        }
        keyboard?.hide()
        onSave(name.trim(), cleanUrl)
    }
    fun toSave() { keyboard?.hide(); runCatching { saveButton.requestFocus() } }

    BackHandler { keyboard?.hide(); onCancel() }
    LaunchedEffect(Unit) {
        repeat(20) {
            if (runCatching { urlField.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }

    Box(Modifier.fillMaxSize().background(EntryInk), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.padding(top = 40.dp).width(466.dp)) {
            EntryTitle(t(title), "M3U")
            Spacer(Modifier.height(14.dp))
            EntryField(
                soft = true, value = url, hint = urlHint, onValueChange = { url = it; message = null },
                modifier = Modifier.fillMaxWidth().focusRequester(urlField),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = if (showName) ImeAction.Next else ImeAction.Done),
                keyboardActions = onAnyAction { if (showName) runCatching { nameField.requestFocus() } else toSave() }
            )
            if (showName) {
                Spacer(Modifier.height(9.dp))
                EntryField(
                    soft = true, value = name, hint = "Name (optional)", onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(nameField),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = onAnyAction { toSave() }
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EntryButton(saveLabel, soft = true, primary = true, modifier = Modifier.weight(2f).focusRequester(saveButton)) { submit() }
                EntryButton("Clear", soft = true, modifier = Modifier.weight(1f)) { url = ""; message = null }
                EntryButton("Cancel", soft = true, modifier = Modifier.weight(1f)) { keyboard?.hide(); onCancel() }
            }
            if (exampleUrl != null) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("Example"), color = EntryMuted, fontSize = 14.sp)
                    Spacer(Modifier.width(10.dp))
                    EntryButton(exampleUrl, small = true) { url = exampleUrl; message = null }
                }
            }
            message?.let {
                Spacer(Modifier.height(10.dp))
                Text(t(it), color = Color(0xFFFF8B7B), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Whatever action a keyboard sends: a phone's ✓ (Google TV app) sends "Done" where the field
 * waited for "Next", and nothing happened until OK on the remote (owner, 6 Dec).
 */
private fun onAnyAction(go: () -> Unit) = KeyboardActions(
    onDone = { go() }, onGo = { go() }, onNext = { go() }, onSearch = { go() }, onSend = { go() }
)

/** An entry screen's title: mid size and a soft white, the playlist kind ("M3U") a little stronger. */
@Composable
private fun EntryTitle(text: String, strong: String) {
    val at = text.indexOf(strong)
    Text(
        androidx.compose.ui.text.buildAnnotatedString {
            append(text)
            if (at >= 0) addStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = EntryWhite), at, at + strong.length)
        },
        color = EntryWhite.copy(alpha = .8f), fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1
    )
}

/** Builds the M3U address an Xtream Codes server exposes for an account. */
fun xtreamPlaylistUrl(server: String, username: String, password: String): String {
    val trimmed = server.trim().trimEnd('/')
    val base = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "http://$trimmed"
    fun enc(value: String) = java.net.URLEncoder.encode(value.trim(), "UTF-8")
    return "$base/get.php?username=${enc(username)}&password=${enc(password)}&type=m3u_plus&output=ts"
}

/** Playlist addresses can carry a password; show only what identifies the playlist. */
fun playlistLabel(url: String): String = when {
    url.isBlank() -> "None yet"
    url.startsWith("local://") -> "Imported file"
    url.contains("/get.php?") -> {
        val host = url.substringAfter("://").substringBefore('/')
        val user = url.substringAfter("username=", "").substringBefore('&')
        "Xtream  ·  $host  ·  $user"
    }
    else -> url
}

/** Xtream Codes login, in the look of [TextEntryScreen]: server; username and password; name; buttons. */
@Composable
fun XtreamEntryScreen(onSave: (name: String, url: String) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var server by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current
    val nameField = remember { FocusRequester() }
    val serverField = remember { FocusRequester() }
    val userField = remember { FocusRequester() }
    val passField = remember { FocusRequester() }
    val saveButton = remember { FocusRequester() }

    fun submit() {
        if (server.isBlank() || username.isBlank() || password.isBlank()) {
            message = "Fill in the server, username and password"
            return
        }
        keyboard?.hide()
        onSave(name.trim(), xtreamPlaylistUrl(server, username, password))
    }

    BackHandler { keyboard?.hide(); onCancel() }
    LaunchedEffect(Unit) {
        repeat(20) {
            if (runCatching { serverField.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }

    Box(Modifier.fillMaxSize().background(EntryInk), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.padding(top = 40.dp).width(506.dp)) {
            EntryTitle(t("Xtream Codes login"), "Xtream")
            Spacer(Modifier.height(14.dp))
            EntryField(
                soft = true, value = server, hint = "Server  http://example.com:8080", onValueChange = { server = it; message = null },
                modifier = Modifier.fillMaxWidth().focusRequester(serverField),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                keyboardActions = onAnyAction { runCatching { userField.requestFocus() } }
            )
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EntryField(
                    soft = true, value = username, hint = "Username", onValueChange = { username = it; message = null },
                    modifier = Modifier.weight(1f).focusRequester(userField),
                    keyboardOptions = KeyboardOptions(autoCorrect = false, imeAction = ImeAction.Next),
                    keyboardActions = onAnyAction { runCatching { passField.requestFocus() } }
                )
                EntryField(
                    soft = true, value = password, hint = "Password", onValueChange = { password = it; message = null },
                    modifier = Modifier.weight(1f).focusRequester(passField),
                    keyboardOptions = KeyboardOptions(autoCorrect = false, imeAction = ImeAction.Next),
                    keyboardActions = onAnyAction { runCatching { nameField.requestFocus() } }
                )
            }
            Spacer(Modifier.height(9.dp))
            EntryField(
                soft = true, value = name, hint = "Name (optional)", onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth().focusRequester(nameField),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = onAnyAction { keyboard?.hide(); runCatching { saveButton.requestFocus() } }
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EntryButton("Save & load", soft = true, primary = true, modifier = Modifier.weight(2f).focusRequester(saveButton)) { submit() }
                EntryButton("Clear", soft = true, modifier = Modifier.weight(1f)) { server = ""; username = ""; password = ""; name = ""; message = null }
                EntryButton("Cancel", soft = true, modifier = Modifier.weight(1f)) { keyboard?.hide(); onCancel() }
            }
            message?.let {
                Spacer(Modifier.height(10.dp))
                Text(t(it), color = Color(0xFFFF8B7B), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** One field in the top half of the screen: a channel name, or a 4-digit PIN when [pin] is true. */
@Composable
fun SingleFieldScreen(
    title: String, hint: String, initial: String, pin: Boolean, error: String?, saveLabel: String,
    onSave: (String) -> Unit, onCancel: () -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    val keyboard = LocalSoftwareKeyboardController.current
    val field = remember { FocusRequester() }
    val saveButton = remember { FocusRequester() }
    BackHandler { keyboard?.hide(); onCancel() }
    LaunchedEffect(Unit) {
        repeat(20) {
            if (runCatching { field.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }
    // A soft card centred in the top half of the screen: the TV keyboard rises from the bottom
    // and sits right under it, so the field, the buttons and the keyboard read as one block.
    Box(Modifier.fillMaxSize().background(EntryInk), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.padding(top = 64.dp).width(460.dp).clip(RoundedCornerShape(28.dp))
                .background(EntryWhite.copy(alpha = .05f))
                .border(1.dp, EntryWhite.copy(alpha = .06f), RoundedCornerShape(28.dp))
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Text(t(title), color = EntryWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(12.dp))
            EntryField(
                value = value, hint = hint,
                onValueChange = { typed -> value = if (pin) typed.filter { it.isDigit() }.take(4) else typed },
                modifier = Modifier.fillMaxWidth().focusRequester(field),
                keyboardOptions = KeyboardOptions(keyboardType = if (pin) KeyboardType.NumberPassword else KeyboardType.Text, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    keyboard?.hide()
                    runCatching { saveButton.requestFocus() }
                }),
                masked = pin
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EntryButton(saveLabel, primary = true, modifier = Modifier.focusRequester(saveButton)) { keyboard?.hide(); onSave(value) }
                EntryButton("Cancel") { keyboard?.hide(); onCancel() }
                error?.let { Text(t(it), color = Color(0xFFFF8B7B), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}

@Composable
private fun EntryField(
    value: String,
    hint: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    masked: Boolean = false,
    /** The M3U / Xtream look (owner, 6 Dec): lower, soft corners, a mint ring on focus. */
    soft: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(if (soft) 12.dp else 16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = TextStyle(color = EntryWhite, fontSize = if (soft) 16.sp else 18.sp),
        cursorBrush = SolidColor(EntryWhite),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Box(
                (if (soft) Modifier.fillMaxWidth().height(44.dp).clip(shape).background(EntryWhite.copy(alpha = if (focused) .11f else .07f))
                    .then(if (focused) Modifier.border(2.dp, ActivePalette.current.number, shape) else Modifier)
                else Modifier.fillMaxWidth().height(52.dp).clip(shape).background(EntryGlass)
                    .border(if (focused) 2.dp else 1.dp, EntryWhite.copy(alpha = if (focused) .85f else .10f), shape))
                    .padding(horizontal = if (soft) 16.dp else 18.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) Text(t(hint), color = EntryMuted, fontSize = if (soft) 16.sp else 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                inner()
            }
        }
    )
}

@Composable
private fun EntryButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    small: Boolean = false,
    /** The M3U / Xtream look: 44 dp, soft corners, no frame; the main one green, a white ring when focused. */
    soft: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.04f else 1f, spring(stiffness = 430f), label = "entryButtonScale")
    val shape = if (soft) RoundedCornerShape(12.dp) else CircleShape
    Box(
        (if (soft) modifier.height(44.dp) else modifier).scale(scale).clip(shape)
            // Focused: the viewer's focus colour, as everywhere else in the app.
            .background(if (focused || (soft && primary)) ActivePalette.current.lit else if (soft) EntryWhite.copy(alpha = .07f) else EntryGlass)
            .then(
                if (!soft) Modifier.border(1.dp, EntryWhite.copy(alpha = if (primary) .7f else .12f), shape)
                else if (focused && primary) Modifier.border(2.dp, EntryWhite.copy(alpha = .85f), shape) else Modifier
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = if (small) 16.dp else if (soft) 12.dp else 24.dp, vertical = if (small) 8.dp else if (soft) 0.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            t(text),
            color = if (focused || (soft && primary)) ActivePalette.current.onLit else EntryWhite,
            fontSize = if (small) 14.sp else if (soft) 16.sp else 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * "Search logo" from the channel card: the channel's name in a field (changed with the TV keyboard),
 * then up to ten logos found for it, in two rows. OK on one makes it the channel's logo.
 */
@Composable
fun LogoSearchScreen(
    name: String,
    /** The viewer picked a logo before: "Original logo" puts the playlist's own back. */
    hasPicked: Boolean,
    onPick: (String) -> Unit,
    /** How many channels of the category show the same provider picture (0: the picture is its own). */
    shared: Int = 0,
    /** The logo picked for all of them. */
    onPickAll: (String) -> Unit = onPick,
    onRestore: () -> Unit,
    onCancel: () -> Unit
) {
    var value by remember { mutableStateOf(name) }
    var results by remember { mutableStateOf<List<String>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    var round by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val field = remember { FocusRequester() }
    val searchButton = remember { FocusRequester() }
    val firstResult = remember { FocusRequester() }
    // A logo picked for a channel whose picture others share: for all of them, or this one only.
    var pending by remember { mutableStateOf<String?>(null) }
    val firstChoice = remember { FocusRequester() }
    BackHandler { keyboard?.hide(); if (pending != null) pending = null else onCancel() }
    LaunchedEffect(pending) {
        if (pending != null) repeat(20) {
            if (runCatching { firstChoice.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }
    LaunchedEffect(Unit) {
        repeat(20) {
            if (runCatching { field.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }
    LaunchedEffect(round) {
        if (round == 0) return@LaunchedEffect
        results = emptyList()
        // A pasted picture address is shown as it is, ready to be picked with OK.
        status = "Searching…"
        val link = com.streamtv.data.LogoSearch.pastedPicture(context, value)
        status = if (link == null) "Searching…" else null
        val found = if (link != null) listOf(link) else com.streamtv.data.LogoSearch.search(value)
        results = found
        status = if (found.isEmpty()) "No logos found" else null
        // The first logo takes focus, so the remote is right on the choices.
        if (found.isNotEmpty()) repeat(20) {
            if (runCatching { firstResult.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        } else runCatching { searchButton.requestFocus() }
    }
    fun search() {
        keyboard?.hide()
        if (value.isNotBlank()) round++
    }
    Box(Modifier.fillMaxSize().background(EntryInk), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // The same soft card as the other entry screens, in the top part of the screen.
            Column(
                Modifier.width(560.dp).clip(RoundedCornerShape(28.dp))
                    .background(EntryWhite.copy(alpha = .05f))
                    .border(1.dp, EntryWhite.copy(alpha = .06f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Text(t("Search logo"), color = EntryWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(12.dp))
                EntryField(
                    value = value, hint = "Channel name or picture link",
                    onValueChange = { value = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(field),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { search() }, onDone = { search() })
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EntryButton("Search", primary = true, modifier = Modifier.focusRequester(searchButton)) { search() }
                    if (hasPicked) EntryButton("Original logo") { keyboard?.hide(); onRestore() }
                    EntryButton("Cancel") { keyboard?.hide(); onCancel() }
                    status?.let { Text(t(it), color = EntryMuted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
            Spacer(Modifier.height(26.dp))
            pending?.let { url ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LogoChoice(url, Modifier) {}
                    // This channel first: the whole category only when asked for.
                    EntryButton("This channel only", primary = true, modifier = Modifier.focusRequester(firstChoice)) { onPick(url) }
                    EntryButton(t("All channels with this picture") + " · " + shared) { onPickAll(url) }
                }
                return@Column
            }
            results.chunked(5).forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEachIndexed { index, url ->
                        LogoChoice(
                            url,
                            if (rowIndex == 0 && index == 0) Modifier.focusRequester(firstResult) else Modifier
                        ) { if (shared >= 2) pending = url else onPick(url) }
                    }
                }
            }
        }
    }
}

/** One logo to pick: on a mid-grey plate, so dark and light logos both show. */
@Composable
private fun LogoChoice(url: String, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1f, spring(stiffness = 430f), label = "logoChoice")
    Box(
        modifier.width(150.dp).height(96.dp).scale(scale).clip(RoundedCornerShape(14.dp))
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF4A505C), Color(0xFF2F343D))))
            .border(if (focused) 2.dp else 1.dp, EntryWhite.copy(alpha = if (focused) .9f else .10f), RoundedCornerShape(14.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        coil.compose.AsyncImage(
            model = url, contentDescription = null, modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit
        )
    }
}
