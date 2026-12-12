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

/** The TV's address on the home network (Wi-Fi or cable), for a phone to reach it; null without a network. */
private fun localAddress(): String? = runCatching {
    java.net.NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().flatMap { it.inetAddresses.toList() }
        .firstOrNull { !it.isLoopbackAddress && it is java.net.Inet4Address && it.isSiteLocalAddress }?.hostAddress
}.getOrNull()

/** The file types the TV's picker offers: playlists, and the untyped files download apps make of them. */
internal val PlaylistFileTypes = arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/x-mpegurl", "application/vnd.apple.mpegurl",
    "video/x-mpegurl", "application/octet-stream", "text/plain")

/** Only these files are taken from a phone (owner, 12 Dec). */
internal fun playlistFileName(name: String): Boolean = name.lowercase().let { it.endsWith(".m3u") || it.endsWith(".m3u8") }

/** True when the start of a file reads as a playlist. */
internal fun looksLikePlaylist(start: String): Boolean = start.contains("#EXTM3U", true) || start.contains("#EXTINF", true)

/** True when both IPv4 addresses are on the network of the first [prefix] bits. An odd prefix (some TVs) is not judged. */
internal fun sameSubnet(a: ByteArray, b: ByteArray, prefix: Int): Boolean {
    if (prefix !in 8..30) return true
    if (a.size != 4 || b.size != 4) return false
    fun bits(x: ByteArray) = x.fold(0) { all, byte -> (all shl 8) or (byte.toInt() and 0xff) }
    return (bits(a) ushr (32 - prefix)) == (bits(b) ushr (32 - prefix))
}

/** True when [client] is on the TV's own network, the one [ip] is on. */
private fun onHomeNetwork(client: java.net.InetAddress, ip: String): Boolean = runCatching {
    val own = java.net.InetAddress.getByName(ip)
    val prefix = java.net.NetworkInterface.getByInetAddress(own)?.interfaceAddresses?.firstOrNull { it.address == own }?.networkPrefixLength?.toInt() ?: 0
    client.isSiteLocalAddress && sameSubnet(client.address, own.address, prefix)
}.getOrDefault(true)

/**
 * Send a playlist from a phone (owner, 8 Dec: TVs often have no file picker). While this screen is open the app
 * answers on the home network: the phone's browser opens the address shown and sends a file, an M3U link or an
 * Xtream login; [onFile] or [onLink] then gets it, with its name. Nothing listens once the screen is closed.
 */
@Composable
fun PhoneSendScreen(onFile: (file: java.io.File, name: String) -> Unit, onLink: (name: String, url: String) -> Unit, onCancel: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var address by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Waiting for the phone…") }
    var received by remember { mutableStateOf(0L) }
    val cancel = remember { FocusRequester() }
    val server = remember { arrayOfNulls<java.net.ServerSocket>(1) }
    BackHandler { onCancel() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { runCatching { server[0]?.close() } } }
    LaunchedEffect(Unit) {
        repeat(20) { if (runCatching { cancel.requestFocus() }.isSuccess) return@LaunchedEffect; withFrameNanos { } }
    }
    LaunchedEffect(Unit) {
        val ip = localAddress() ?: run { status = "No network connection"; return@LaunchedEffect }
        val done = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val socket = runCatching { java.net.ServerSocket(8080) }.getOrNull() ?: runCatching { java.net.ServerSocket(0) }.getOrNull()
                ?: return@withContext null
            server[0] = socket
            address = "http://$ip" + (if (socket.localPort == 80) "" else ":${socket.localPort}")
            // One request at a time: the page, then the file.
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                val got = runCatching {
                    client.use {
                        // A phone from another network is not answered.
                        if (!onHomeNetwork(it.inetAddress, ip)) null
                        else serve(it, java.io.File(context.cacheDir, "phone-upload.m3u")) { bytes -> received = bytes; status = "Receiving…" }
                    }
                }.getOrNull()
                if (got != null) { runCatching { socket.close() }; return@withContext got }
            }
            null
        }
        if (done != null) done.url?.let { onLink(done.name, it) } ?: done.file?.let { onFile(it, done.name) }
    }
    Box(Modifier.fillMaxSize().background(EntryInk), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.padding(top = 40.dp).width(506.dp)) {
            EntryTitle(t("Send from your phone"), "")
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                // The phone's camera opens the address from the code; the address is written beside it too.
                Box(Modifier.width(200.dp).height(200.dp).clip(RoundedCornerShape(12.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    address?.let { QrCode(it, Modifier.width(176.dp).height(176.dp)) }
                }
                Column(Modifier.weight(1f)) {
                    Text(t("Scan the code with a phone on the same Wi-Fi, or open this address, then send a file, an M3U link or an Xtream login."), color = EntryWhite.copy(alpha = .7f), fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(address ?: "…", color = EntryWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.height(10.dp))
                    Text(t(status) + if (received > 0) "  ${received / 1_000_000} MB" else "", color = ActivePalette.current.number, fontSize = 15.sp, maxLines = 1)
                    Spacer(Modifier.height(14.dp))
                    EntryButton("Cancel", soft = true, modifier = Modifier.width(160.dp).focusRequester(cancel)) { onCancel() }
                }
            }
        }
    }
}

/** A QR code of [text], drawn as dark squares (black on the white box around it). */
@Composable
private fun QrCode(text: String, modifier: Modifier = Modifier) {
    val matrix = remember(text) { com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0) }
    androidx.compose.foundation.Canvas(modifier) {
        val cell = size.minDimension / matrix.width
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) drawRect(Color.Black, androidx.compose.ui.geometry.Offset(x * cell, y * cell), androidx.compose.ui.geometry.Size(cell + .5f, cell + .5f))
        }
    }
}

/** What the phone sent: a playlist [file], or a playlist address ([url]: an M3U link, or an Xtream login made into one). */
private class PhoneSent(val name: String, val file: java.io.File? = null, val url: String? = null)

/**
 * The page the phone opens, in the phone's own language when the app has it (else English): three choices, File,
 * M3U link and Xtream, each with its fields and one Send button.
 */
private fun phonePage(language: String): String {
    fun tr(text: String) = translate(language, text).replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;")
    val dir = if (language == "ar") "rtl" else "ltr"
    return """<!doctype html><html lang=$language dir=$dir><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1">
<title>STV</title><style>
body{font:17px system-ui,sans-serif;background:#1c1c1f;color:#eee;margin:0;padding:24px;max-width:480px}
h2{font-weight:600;margin:0 0 18px}.tabs{display:flex;gap:6px;background:#2a2a2e;border-radius:24px;padding:4px;margin-bottom:18px}
.tabs button{flex:1;border:0;border-radius:20px;padding:10px 4px;background:none;color:#bbb;font:inherit}
.tabs button.on{background:#21B482;color:#fff;font-weight:600}
input{box-sizing:border-box;width:100%;margin:0 0 12px;padding:12px;border-radius:12px;border:1px solid #444;background:#111;color:#eee;font:inherit}
input:focus{outline:none;border-color:#21B482}.go{width:100%;padding:14px;border:0;border-radius:12px;background:#21B482;color:#fff;font:600 18px system-ui,sans-serif}
.go:disabled{opacity:.4}.p{display:none}.p.on{display:block}#m{margin-top:14px;color:#21B482;min-height:1.2em}
</style><body><h2>${tr("Send a playlist to STV")}</h2>
<div class=tabs><button id=b0 class=on onclick="k(0)">${tr("File")}</button><button id=b1 onclick="k(1)">${tr("M3U link")}</button><button id=b2 onclick="k(2)">Xtream</button></div>
<div id=p0 class="p on"><input type=file id=f accept=".m3u,.m3u8,audio/x-mpegurl,audio/mpegurl,application/vnd.apple.mpegurl"></div>
<div id=p1 class=p><input id=u type=url dir=ltr placeholder="${tr("Playlist address  https://…")}"><input id=n1 placeholder="${tr("Name (optional)")}"></div>
<div id=p2 class=p><input id=sv type=url dir=ltr placeholder="${tr("Server  http://example.com:8080")}"><input id=us dir=ltr autocapitalize=off placeholder="${tr("Username")}"><input id=pw dir=ltr autocapitalize=off placeholder="${tr("Password")}"><input id=n2 placeholder="${tr("Name (optional)")}"></div>
<button class=go id=go onclick="s()">${tr("Send")}</button><p id=m></p>
<script>var c=0;function g(i){return document.getElementById(i)}
function k(i){c=i;for(var j=0;j<3;j++){g('b'+j).className=j==i?'on':'';g('p'+j).className=j==i?'p on':'p'}g('m').textContent=''}
var busy=0,sent=0,lost=0,bad="${tr("Choose an .m3u or .m3u8 playlist file")}",gone="${tr("Disconnected. Use the same Wi-Fi as the TV.")}";
function done(x){busy=1;x.onload=function(){busy=0;sent=x.status==200;g('m').textContent=sent?'✓':bad};x.onerror=function(){busy=0;g('m').textContent='✗'}}
function link(ok){lost=ok?0:lost+1;g('go').disabled=lost>1;if(lost>1)g('m').textContent=gone;else if(ok&&g('m').textContent==gone)g('m').textContent=''}
function ping(){if(sent)return;if(busy){setTimeout(ping,2000);return}var p=new XMLHttpRequest();p.open('GET','/ping?'+Date.now());p.timeout=4000;
p.onloadend=function(){if(!busy&&!sent)link(p.status==200);setTimeout(ping,2000)};p.send()}
ping()
function s(){var m=g('m'),x=new XMLHttpRequest();
if(c==0){var f=g('f').files[0];if(!f)return;if(!/\.m3u8?$/i.test(f.name)){m.textContent=bad;return}x.open('POST','/upload?name='+encodeURIComponent(f.name));
x.upload.onprogress=function(e){m.textContent=Math.round(e.loaded*100/e.total)+'%'};done(x);x.send(f);return}
var b;if(c==1){var u=g('u').value.trim();if(!/^https?:\/\//i.test(u)){m.textContent="${tr("Enter a valid http(s) playlist URL")}";return}
b='url='+encodeURIComponent(u)+'&name='+encodeURIComponent(g('n1').value.trim())}
else{if(!g('sv').value.trim()||!g('us').value.trim()||!g('pw').value.trim()){m.textContent="${tr("Fill in the server, username and password")}";return}
b='server='+encodeURIComponent(g('sv').value)+'&user='+encodeURIComponent(g('us').value)+'&pass='+encodeURIComponent(g('pw').value)+'&name='+encodeURIComponent(g('n2').value.trim())}
x.open('POST','/link');x.setRequestHeader('Content-Type','application/x-www-form-urlencoded');done(x);x.send(b)}</script>"""
}

/**
 * Answers one phone request: the page for a GET (in the phone's language); a POST /upload?name=… whose body (the file
 * itself) is written to [into]; or a POST /link with an M3U link or an Xtream login. [progress] hears the bytes written.
 */
private fun serve(client: java.net.Socket, into: java.io.File, progress: (Long) -> Unit): PhoneSent? {
    // A connection that says nothing must not hold up the next request.
    client.soTimeout = 3_000
    val input = java.io.BufferedInputStream(client.getInputStream())
    // The request line and headers, up to the empty line; the body follows in the same stream.
    val head = StringBuilder()
    while (!head.endsWith("\r\n\r\n")) { val b = input.read(); if (b < 0) return null; head.append(b.toChar()) }
    val lines = head.lines()
    val target = lines.first().split(' ').getOrNull(1) ?: "/"
    val output = client.getOutputStream()
    fun reply(body: String, type: String = "text/plain", status: String = "200 OK") {
        val bytes = body.toByteArray()
        output.write("HTTP/1.1 $status\r\nContent-Type: $type; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
        output.write(bytes); output.flush()
    }
    // "ar-SA,ar;q=0.9,en;q=0.8" -> "ar", when the app has that language.
    val language = lines.firstOrNull { it.startsWith("accept-language:", true) }?.substringAfter(':')?.trim()?.take(2)?.lowercase()
        ?.takeIf { code -> AppLanguages.any { it.first == code } } ?: "en"
    val post = lines.first().startsWith("POST")
    // The phone's page asks this every few seconds, to say when it can no longer reach the TV.
    if (target.startsWith("/ping")) { reply("OK"); return null }
    if (!post || !(target.startsWith("/upload") || target.startsWith("/link"))) { reply(phonePage(language), "text/html"); return null }
    val length = lines.firstOrNull { it.startsWith("content-length:", true) }?.substringAfter(':')?.trim()?.toLongOrNull() ?: return null
    if (target.startsWith("/link")) {
        if (length > 16_384) return null
        val body = ByteArray(length.toInt())
        var read = 0
        while (read < body.size) { val n = input.read(body, read, body.size - read); if (n < 0) return null; read += n }
        val form = String(body).split('&').associate { java.net.URLDecoder.decode(it.substringBefore('='), "UTF-8") to java.net.URLDecoder.decode(it.substringAfter('=', ""), "UTF-8") }
        val name = form["name"].orEmpty()
        val sent = form["url"]?.trim()?.let { PhoneSent(name, url = it) }
            ?: PhoneSent(name.ifBlank { "Xtream" }, url = xtreamPlaylistUrl(form["server"].orEmpty(), form["user"].orEmpty(), form["pass"].orEmpty()))
        reply("OK")
        return sent
    }
    val name = java.net.URLDecoder.decode(target.substringAfter("name=", "playlist"), "UTF-8")
    fun refuse(): PhoneSent? { reply("NO", status = "415 Unsupported Media Type"); return null }
    if (!playlistFileName(name)) return refuse()
    client.soTimeout = 30_000
    var left = length
    val buffer = ByteArray(64 * 1024)
    into.outputStream().use { file ->
        while (left > 0) {
            val n = input.read(buffer, 0, minOf(buffer.size.toLong(), left).toInt())
            if (n < 0) return null
            file.write(buffer, 0, n); left -= n
            if ((length - left) % (1 shl 20) < n) progress(length - left)
        }
    }
    val start = ByteArray(64 * 1024)
    val got = into.inputStream().use { it.read(start) }.coerceAtLeast(0)
    if (!looksLikePlaylist(String(start, 0, got))) return refuse()
    reply("OK")
    return PhoneSent(name.substringAfterLast('/').substringBeforeLast('.').ifBlank { "Playlist" }, file = into)
}

/** One field in the top half of the screen: a channel name, or a 4-digit PIN when [pin] is true. */
@Composable
fun SingleFieldScreen(
    title: String, hint: String, initial: String, pin: Boolean, error: String?, saveLabel: String,
    onSave: (String) -> Unit, onCancel: () -> Unit,
    /** When given, an "Original name" button puts the playlist's own name back (a channel renamed before). */
    onOriginal: (() -> Unit)? = null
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
                if (onOriginal != null) EntryButton("Original name") { keyboard?.hide(); onOriginal() }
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
                Modifier.width(640.dp).clip(RoundedCornerShape(28.dp))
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
                    // No logo at all: the tile shows the name (owner, 12 Dec: a package's one picture on twenty series).
                    EntryButton("Remove logo") { keyboard?.hide(); if (shared >= 2) pending = NoLogo else onPick(NoLogo) }
                    EntryButton("Cancel") { keyboard?.hide(); onCancel() }
                    status?.let { Text(t(it), color = EntryMuted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
            Spacer(Modifier.height(26.dp))
            pending?.let { url ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (url != NoLogo) LogoChoice(url, Modifier) {}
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
