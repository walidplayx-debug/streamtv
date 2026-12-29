package com.streamtv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.streamtv.data.Channel

private val CardWhite = Color.White
private val CardMuted get() = ActivePalette.current.overlayMuted
private val CardGlass get() = ActivePalette.current.panel
private val CardBorder = Color(0x33FFFFFF)
private val CardWidth = 264.dp
// One row height in every language (Arabic letters made the rows taller), and a channel card
// as tall as its most rows (heading 28 + 8, six rows of 42 + 4, 16 above and below): it never changes size.
// A little lower (owner, 19 Dec): every option fits the side panel, the last one too.
private val OptionRowHeight = 36.dp
private val OptionsHeight = 344.dp

/** What the front of the card offers for a channel. [onPick] gets "favorite", "hide", "lock" or "rename". */
class CardOptions(
    val channel: Channel, val starred: Boolean, val locked: Boolean,
    /** A favourite seen in Favourites: it can be moved ("move"). */
    val movable: Boolean = false,
    /** "Tile colour" is offered (the side panel only): [tileNow] is the style kept for the tile (null = automatic). */
    val tileColour: Boolean = false, val tileNow: String? = null,
    /** The style under the focus ([keep] false: only shown on the tile) or chosen with OK ([keep] true). */
    val onTile: (style: String?, keep: Boolean) -> Unit = { _, _ -> },
    /** "Select several" is offered (the Live TV grid only). */
    val selectable: Boolean = false,
    /** "Sleep timer" is offered (over the video only), with this at its end: OFF, or the time it stops at. */
    val sleep: String? = null,
    /** "Previous channel" is offered first (over the video only): the name of that channel. */
    val previous: String? = null,
    val onPick: (String) -> Unit
)

/** The same card with other rows: a heading, then (label, icon, id) rows; [onPick] gets the id. */
/** "Go to number" on the back of the card: what was typed so far (from the remote), and what to do with it. */
class NumberAsk(val initial: String, val error: String?, val onSubmit: (Int) -> Unit, val onCancel: () -> Unit)

class CardMenu(
    val heading: String, val rows: List<Triple<String, String, String>>,
    /** Where the entry is on screen: the card opens over it, as wide as the list. */
    val anchor: androidx.compose.ui.geometry.Rect? = null,
    val onPick: (String) -> Unit
)

/** What the back of the card shows: who it is about, what it asks, and what went wrong last time. */
data class PinFace(val heading: String, val message: String, val error: String?, val title: String? = null, val step: Int? = null)

/** A yes/no question on the back of the card, used when no PIN is set (hiding a channel, removing a playlist). */
class CardQuestion(val heading: String, val question: String, val confirmLabel: String, val action: () -> Unit)

/** The words on the back of the card for a PIN question. */
fun pinFace(prompt: PinPrompt, wrong: Boolean): PinFace {
    val message = when (prompt.purpose) {
        "lock" -> "Please enter the PIN to lock this channel"
        "hide" -> "Please enter the PIN to hide this channel"
        "unlock" -> "Please enter the PIN to unlock this channel"
        "open" -> "Please enter the PIN to open this channel"
        "verify" -> "Enter your current PIN"
        "set" -> when {
            prompt.channel == null -> "Choose a new 4-digit PIN"
            prompt.then == "hide" -> "Choose a 4-digit PIN to hide this channel"
            else -> "Choose a 4-digit PIN to lock this channel"
        }
        "repeat" -> "Enter the same PIN again to confirm"
        else -> prompt.reason ?: "Please enter the PIN to continue"
    }
    val error = when {
        prompt.mismatch -> "The PINs did not match"
        wrong -> "Wrong PIN"
        else -> null
    }
    // Changing the PIN: a big title and the step, so each step is felt (owner, 19 Dec: only a small line changed).
    val step = if (!prompt.changing) null else when (prompt.purpose) { "verify" -> 1; "set" -> 2; "repeat" -> 3; else -> null }
    val title = if (step == null) null else listOf("Current PIN", "New PIN", "Confirm")[step - 1]
    return PinFace(heading = prompt.channel?.name ?: prompt.label ?: "Parental control", message = message, error = error, title = title, step = step)
}

/** requestFocus() throws while the target is not on screen yet; wait a few frames for it. */
private suspend fun FocusRequester.focusWhenReady() {
    repeat(20) {
        if (runCatching { requestFocus() }.isSuccess) return
        withFrameNanos { }
    }
}

/**
 * One floating card for everything about a channel. The front holds the options; the back holds
 * the PIN pad. Asking for the PIN turns the card over in place: both faces share one size and one
 * position, so only the face changes. A PIN asked for on its own (a locked channel, removing a
 * playlist, changing the PIN) opens the card already showing its back.
 */
/**
 * True while the card (its own window) is on screen. The focus is sent back to a tile only once it has gone: sent
 * while the PIN was being typed, it was turned down, and after the card nothing had the focus, so the next press
 * started from the top (owner, 21 Dec: after a PIN the focus vanished and went up).
 */
object CardUp { var shown by mutableStateOf(false) }

@Composable
fun FlipCardDialog(
    /** Over the playing video: on the side of the screen, with nothing dimmed. */
    atEnd: Boolean,
    /** Live TV's channel card: on the side where the list is, with nothing dimmed. */
    atList: Boolean = false,
    /** The PIN pad on the back; or [question], a yes/no question there instead. */
    pin: PinFace?,
    question: CardQuestion?,
    onPinSubmit: (String) -> Unit,
    onPinCancel: () -> Unit,
    onQuestionCancel: () -> Unit,
    onDismiss: () -> Unit,
    /** Nothing pressed for a while (8 s on the options, 20 s on the PIN pad): put the card away. */
    onIdle: () -> Unit,
    /** The front; null when the card only asks for the PIN. */
    options: CardOptions?,
    /** Another front with rows of its own (a side-list entry's card), used instead of [options]. */
    menu: CardMenu? = null,
    /** A channel number pad on the back ("Go to number"). */
    number: NumberAsk? = null,
    /** The sleep timer's watch on the back, while [sleep] is true; it takes the focus it is given. */
    sleep: Boolean = false,
    sleepBack: @Composable (FocusRequester) -> Unit = {}
) {
    val hasFront = options != null || menu != null
    DisposableEffect(Unit) { CardUp.shown = true; onDispose { CardUp.shown = false } }
    // The dialog's own window does not take the app's right-to-left direction, so it is read out here.
    val appRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { if (atEnd || atList) window?.setDimAmount(0f) }

        // The back keeps its last words while the card turns back to the front. Before the first
        // question it is laid out empty: both faces are measured from the very first frame, so the
        // card never changes height when it turns over.
        val keptFace = remember { arrayOf(PinFace(heading = "", message = "", error = null)) }
        if (pin != null) keptFace[0] = pin
        val face = pin ?: keptFace[0]
        val keptQuestion = remember { arrayOf(CardQuestion("", "", "Cancel") {}) }
        if (question != null) keptQuestion[0] = question
        val ask = question ?: keptQuestion[0]
        // Which back is in use (PIN pad, question, number pad); kept while the card turns back to the front.
        val keptMode = remember { intArrayOf(0) }
        if (pin != null) keptMode[0] = 0 else if (question != null) keptMode[0] = 1 else if (number != null) keptMode[0] = 2 else if (sleep) keptMode[0] = 3
        val questionMode = keptMode[0] == 1
        val numberMode = keptMode[0] == 2
        val sleepMode = keptMode[0] == 3
        val keptNumber = remember { arrayOf(NumberAsk("", null, {}, {})) }
        if (number != null) keptNumber[0] = number
        val ask2 = number ?: keptNumber[0]
        val flipped = pin != null || question != null || number != null || sleep

        val rotation = remember { Animatable(if (flipped) 180f else 0f) }
        LaunchedEffect(flipped) { rotation.animateTo(if (flipped) 180f else 0f, tween(560, easing = FastOutSlowInEasing)) }
        // The card fades in at its final size: growing in while the first row also grew into its
        // focus look read as a little stretch, as if something were wrong.
        val appear = remember { Animatable(0f) }
        LaunchedEffect(Unit) { appear.animateTo(1f, tween(180)) }
        // Rows animate their focus only once the card has settled; the first highlight is instant.
        var settled by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { kotlinx.coroutines.delay(250); settled = true }
        val backVisible = rotation.value > 90f

        var digits by remember { mutableStateOf("") }
        // The channel number typed so far; it may start with the digit pressed on the remote.
        var typed by remember { mutableStateOf<String>(number?.initial ?: "") }
        fun type(digit: Char) {
            if (!flipped || questionMode || sleepMode) return
            if (numberMode) { if (typed.length < 5) typed += digit; return }
            if (digits.length >= 4) return
            val next = digits + digit
            if (next.length == 4) { digits = ""; onPinSubmit(next) } else digits = next
        }
        LaunchedEffect(flipped) { digits = ""; if (!numberMode) typed = "" }
        val numberFirst = remember { FocusRequester() }
        val numberGo = remember { FocusRequester() }

        // One focus target per option; the card remembers the last one focused, so turning back
        // from the PIN pad puts the white highlight where it was (on "Lock channel", say).
        val rowFocus = remember { mutableMapOf<String, FocusRequester>() }
        val lastRow = remember { arrayOf(menu?.rows?.firstOrNull()?.third ?: if (options?.previous != null) "previous" else "favorite") }
        val backFirst = remember { FocusRequester() }
        val questionFirst = remember { FocusRequester() }
        val sleepFirst = remember { FocusRequester() }
        // Focus follows the face: wait one frame so the face just turned to can take focus.
        LaunchedEffect(flipped, questionMode, numberMode, sleepMode) {
            withFrameNanos { }
            // A number begun on the remote has focus on Go, so OK opens it at once.
            if (flipped) (if (sleepMode) sleepFirst else if (questionMode) questionFirst else if (numberMode) (if (typed.isNotEmpty()) numberGo else numberFirst) else backFirst).focusWhenReady()
            else if (hasFront) rowFocus.getOrPut(lastRow[0]) { FocusRequester() }.focusWhenReady()
        }
        // Every key press restarts the idle clock.
        var keyTick by remember { mutableStateOf(0) }
        LaunchedEffect(keyTick, flipped) {
            kotlinx.coroutines.delay(if (flipped) 20_000L else 8_000L)
            onIdle()
        }
        // The OK press that opened this card may still be held down; ignore it until it is released.
        val armed = remember { booleanArrayOf(false) }

        // A side-list entry's card opens over the list, as wide as it, always in the middle of the
        // screen's height, and slides in gently from the screen edge on the list's side.
        val anchor = menu?.anchor
        val screenDensity = androidx.compose.ui.platform.LocalDensity.current
        val screenWidth = with(screenDensity) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
        val fromRight = anchor != null && anchor.center.x > screenWidth / 2f
        val slide = remember { Animatable(1f) }
        LaunchedEffect(Unit) { if (anchor != null) slide.animateTo(0f, tween(320, easing = FastOutSlowInEasing)) else slide.snapTo(0f) }
        Box(
            // Away from the video the card starts right under the tab bar (27 safe area + 62 bar + 18).
            Modifier.fillMaxSize().then(if (anchor != null) Modifier else Modifier.absolutePadding(left = if (atList && !appRtl) 48.dp else 24.dp, top = if (atEnd) 24.dp else 107.dp, right = if (atList && appRtl) 48.dp else 24.dp, bottom = 24.dp)),
            contentAlignment = if (anchor != null) androidx.compose.ui.AbsoluteAlignment.CenterLeft else if (atList) (if (appRtl) androidx.compose.ui.AbsoluteAlignment.TopRight else androidx.compose.ui.AbsoluteAlignment.TopLeft) else if (atEnd) Alignment.CenterEnd else Alignment.TopCenter
        ) {
            Box(
                Modifier
                    .graphicsLayer {
                        rotationY = rotation.value
                        cameraDistance = 16f * density
                        alpha = appear.value.coerceIn(0f, 1f)
                        if (anchor != null) {
                            val travel = if (fromRight) screenWidth - anchor.left else anchor.right
                            translationX = (if (fromRight) travel else -travel) * slide.value
                        }
                    }
                    .then(
                        if (anchor == null) Modifier.width(CardWidth)
                        else with(screenDensity) {
                            Modifier.absoluteOffset(x = anchor.left.toDp()).width(anchor.width.toDp())
                        }
                    )
                    .clip(RoundedCornerShape(28.dp)).background(CardGlass)
                    .border(1.dp, CardBorder, RoundedCornerShape(28.dp))
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) keyTick++
                        val code = event.nativeKeyEvent.keyCode
                        val digit = when (code) {
                            in android.view.KeyEvent.KEYCODE_0..android.view.KeyEvent.KEYCODE_9 -> '0' + (code - android.view.KeyEvent.KEYCODE_0)
                            in android.view.KeyEvent.KEYCODE_NUMPAD_0..android.view.KeyEvent.KEYCODE_NUMPAD_9 -> '0' + (code - android.view.KeyEvent.KEYCODE_NUMPAD_0)
                            else -> null
                        }
                        if (digit != null) {
                            // Number keys on the remote type the PIN.
                            if (event.type == KeyEventType.KeyDown) type(digit)
                            return@onPreviewKeyEvent true
                        }
                        val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
                        when {
                            !ok || armed[0] -> false
                            event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0 -> { armed[0] = true; false }
                            else -> true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Both faces are always laid out, so the card is as big as the bigger one and never
                // changes size; the face turned away is invisible and cannot take focus.
                if (hasFront) {
                    Column(
                        Modifier.fillMaxWidth().graphicsLayer { alpha = if (backVisible) 0f else 1f }
                            .then(if (options != null) Modifier.height(OptionsHeight) else Modifier)
                            // "Previous channel" takes the room left in the card, which keeps its size (owner, 22 Dec).
                            .padding(horizontal = 14.dp, vertical = if (options?.previous != null) 12.dp else 16.dp)
                    ) {
                        if (options != null) ChannelOptionsFront(options, enabled = !flipped, settled = settled, focus = rowFocus) { lastRow[0] = it }
                        else if (menu != null) {
                            Text(menu.heading, color = CardWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 12.dp))
                            Spacer(Modifier.height(10.dp))
                            for ((label, icon, id) in menu.rows) {
                                val requester = remember(id) { rowFocus.getOrPut(id) { FocusRequester() } }
                                OptionRow(label, icon, !flipped, settled, Modifier.focusRequester(requester), { lastRow[0] = id }) { menu.onPick(id) }
                            }
                        }
                    }
                }
                // A menu card never turns over, so it has no back and is only as tall as its rows.
                if (menu == null) Box(
                    Modifier.fillMaxWidth().graphicsLayer { rotationY = 180f; alpha = if (backVisible) 1f else 0f },
                    contentAlignment = Alignment.Center
                ) {
                    // The PIN pad sets the size of the back; the question sits in the same space.
                    Column(
                        Modifier.fillMaxWidth().graphicsLayer { alpha = if (questionMode || numberMode || sleepMode) 0f else 1f }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PinBack(face, digits, enabled = flipped && !questionMode && !numberMode && !sleepMode, first = backFirst,
                            onDigit = { type(it) }, onDelete = { digits = digits.dropLast(1) }, onCancel = onPinCancel)
                    }
                    Column(
                        Modifier.matchParentSize().graphicsLayer { alpha = if (numberMode) 1f else 0f }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        NumberBack(typed, ask2.error, enabled = flipped && numberMode, first = numberFirst, go = numberGo,
                            onDigit = { type(it) }, onDelete = { typed = typed.dropLast(1) },
                            onGo = { typed.toIntOrNull()?.let { ask2.onSubmit(it) } })
                    }
                    Column(
                        Modifier.matchParentSize().graphicsLayer { alpha = if (questionMode) 1f else 0f }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        QuestionBack(ask, enabled = flipped && questionMode, first = questionFirst,
                            onCancel = onQuestionCancel, onConfirm = { ask.action() })
                    }
                    // Edge to edge, for the watch's strap; in the app's own direction, which the dialog does not take.
                    if (sleepMode) CompositionLocalProvider(LocalLayoutDirection provides if (appRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        // Turned away, it is still there behind the options: it must not take the focus from them (owner, 22 Dec).
                        Column(Modifier.matchParentSize().focusProperties { canFocus = flipped }.padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t("Sleep timer"), color = CardWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Box(Modifier.weight(1f)) { sleepBack(sleepFirst) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinBack(
    face: PinFace, digits: String, enabled: Boolean, first: FocusRequester,
    onDigit: (Char) -> Unit, onDelete: () -> Unit, onCancel: () -> Unit
) {
    face.step?.let { step ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i -> Box(Modifier.width(18.dp).height(5.dp).clip(CircleShape).background(if (i < step) ActivePalette.current.number else CardMuted.copy(alpha = .35f))) }
        }
        Text("$step / 3", Modifier.padding(top = 4.dp), color = CardMuted, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
    }
    Text(t(face.title ?: face.heading), color = CardWhite, fontSize = if (face.title != null) 21.sp else 17.sp, fontWeight = FontWeight.Bold,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(4.dp))
    Text(t(face.message), color = CardMuted, fontSize = 14.sp, textAlign = TextAlign.Center,
        maxLines = 2, minLines = 2, lineHeight = 18.sp)
    Spacer(Modifier.height(10.dp))
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(4) { index ->
                    Box(
                        Modifier.size(13.dp).clip(CircleShape)
                            .background(if (index < digits.length) CardWhite else Color.Transparent)
                            .border(1.5.dp, CardWhite.copy(alpha = .55f), CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(if (face.error != null && digits.isEmpty()) t(face.error) else " ", color = Color(0xFFFF8B7B), fontSize = 13.sp, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            for (row in listOf("123", "456", "789", "<0x")) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (key in row) {
                        PinKey(
                            label = when (key) { '<' -> "⌫"; 'x' -> "✕"; else -> key.toString() },
                            enabled = enabled,
                            modifier = if (key == '1') Modifier.focusRequester(first) else Modifier
                        ) {
                            when (key) {
                                '<' -> onDelete()
                                'x' -> onCancel()
                                else -> onDigit(key)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** The number pad on the back: the number typed, large, then digits, delete and Go. */
@Composable
private fun NumberBack(
    typed: String, error: String?, enabled: Boolean, first: FocusRequester, go: FocusRequester,
    onDigit: (Char) -> Unit, onDelete: () -> Unit, onGo: () -> Unit
) {
    Text(t("Go to number"), color = CardMuted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    Spacer(Modifier.height(4.dp))
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(typed.ifEmpty { "–" }, color = ActivePalette.current.number, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(if (error != null) t(error) else " ", color = Color(0xFFFF8B7B), fontSize = 13.sp, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            for (row in listOf("123", "456", "789", "<0>")) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (key in row) {
                        PinKey(
                            label = when (key) { '<' -> "⌫"; '>' -> "OK"; else -> key.toString() },
                            enabled = enabled,
                            modifier = when (key) { '1' -> Modifier.focusRequester(first); '>' -> Modifier.focusRequester(go); else -> Modifier }
                        ) {
                            when (key) {
                                '<' -> onDelete()
                                '>' -> onGo()
                                else -> onDigit(key)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun QuestionBack(ask: CardQuestion, enabled: Boolean, first: FocusRequester, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Text(t(ask.heading), color = CardMuted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(6.dp))
    Text(t(ask.question), color = CardWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center, maxLines = 2)
    Spacer(Modifier.height(24.dp))
    // Focus starts on Cancel, so a stray OK press removes nothing.
    CardChoice(t("Cancel"), danger = false, enabled = enabled, modifier = Modifier.focusRequester(first), onClick = onCancel)
    Spacer(Modifier.height(10.dp))
    CardChoice(t(ask.confirmLabel), danger = true, enabled = enabled, onClick = onConfirm)
}

/** A wide button on the back of the card; [danger] is a soft, muted red rather than a loud one. */
@Composable
private fun CardChoice(label: String, danger: Boolean, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.03f else 1f, spring(stiffness = 430f), label = "choiceScale")
    val background = when {
        danger && focused -> Color(0xFFB5544D)
        danger -> Color(0x33C0544D)
        focused -> ActivePalette.current.lit
        else -> Color(0x1FFFFFFF)
    }
    val text = when {
        danger && focused -> CardWhite
        danger -> Color(0xFFEFA39B)
        focused -> ActivePalette.current.onLit
        else -> CardWhite
    }
    Box(
        modifier.fillMaxWidth().height(48.dp).scale(scale).clip(CircleShape).background(background)
            .focusProperties { canFocus = enabled }
            .onFocusChanged { focused = it.isFocused }
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PinKey(label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.1f else 1f, spring(stiffness = 430f), label = "pinKeyScale")
    Box(
        modifier.size(40.dp).scale(scale).clip(CircleShape)
            .background(if (focused) ActivePalette.current.lit else Color(0x1FFFFFFF))
            .focusProperties { canFocus = enabled }
            .onFocusChanged { focused = it.isFocused }
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (focused) ActivePalette.current.onLit else CardWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * The channel's options drawn inside a side panel (Live TV, Search), in place of its list (owner, 7 Dec: the
 * same glass, no card of its own). Back, or nothing pressed for 8 s, puts the list back.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun PanelOptions(options: CardOptions, onClose: () -> Unit) {
    val focus = remember { mutableMapOf<String, FocusRequester>() }
    // The Tile colour page, pushed across like the options themselves; Back returns to the options, onto its row.
    var tilePage by remember { mutableStateOf(false) }
    val cameBack = remember { booleanArrayOf(false) }
    val rows = remember(options) {
        CardOptions(options.channel, options.starred, options.locked, options.movable, options.tileColour, options.tileNow, options.onTile, options.selectable) { pick ->
            if (pick == "tile") { cameBack[0] = true; tilePage = true } else options.onPick(pick)
        }
    }
    LaunchedEffect(tilePage) { if (!tilePage) { withFrameNanos { }; focus[if (cameBack[0]) "tile" else "favorite"]?.focusWhenReady() } }
    var keyTick by remember { mutableStateOf(0) }
    // A little longer on the colours: the tile beside is being looked at.
    LaunchedEffect(keyTick, tilePage) { kotlinx.coroutines.delay(if (tilePage) 20_000L else 8_000L); if (tilePage) options.onTile(options.tileNow, false); onClose() }
    // The long OK that opened the options is still held: its release must not pick the first row.
    val armed = remember { booleanArrayOf(false) }
    // Toward the tiles beside the panel: out of the options, onto the channel's tile, as Back does (owner, 22 Dec).
    val towardTiles = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
    Column(
        Modifier.fillMaxSize().padding(top = 8.dp)
            .focusProperties { exit = { FocusRequester.Cancel } }.focusGroup()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) keyTick++
                val ok = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.ButtonSelect
                when {
                    // A fresh press (back from the PIN, say) counts at once; only the held one is skipped.
                    ok && !armed[0] && event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0 -> { armed[0] = true; false }
                    ok && !armed[0] -> { if (event.type == KeyEventType.KeyUp) armed[0] = true; true }
                    event.key == towardTiles && !tilePage -> { if (event.type == KeyEventType.KeyDown) onClose(); true }
                    // Back from the colours puts the tile's own colour back and returns to the options.
                    event.key == Key.Back -> {
                        if (event.type == KeyEventType.KeyUp) { if (tilePage) { options.onTile(options.tileNow, false); tilePage = false } else onClose() }
                        true
                    }
                    else -> false
                }
            }
    ) {
        PanelSwap(if (tilePage) 1 else 0, Modifier.fillMaxSize()) { face ->
            if (face == 1) TileColourPage(options) { style -> options.onTile(style, true); onClose() }
            else ChannelOptionsFront(rows, enabled = true, settled = true, focus = focus, onFocused = {})
        }
    }
}

/**
 * "Tile colour" inside the side panel (owner, 15 Dec): the channel's name, Auto / Light / Dark, and the eight ready
 * gradients as small tiles. The channel's own tile beside the panel shows the one under the focus; OK keeps it.
 */
@Composable
private fun TileColourPage(options: CardOptions, onKeep: (String?) -> Unit) {
    val now = options.tileNow
    val ids = remember { listOf<String?>(null, "light", "dark") + TileGradients.indices.map { "g$it" } }
    val focus = remember { ids.associateWith { FocusRequester() } }
    // OK on a colour only picks it (the tile shows it, the mark moves) and goes on to Done; Done keeps it (owner, 15 Dec).
    var picked by remember { mutableStateOf(now) }
    val done = remember { FocusRequester() }
    val pick: (String?) -> Unit = { style -> picked = style; options.onTile(style, false); runCatching { done.requestFocus() } }
    LaunchedEffect(Unit) { withFrameNanos { }; focus[now?.takeIf { it in ids }]?.focusWhenReady() }
    Column(Modifier.fillMaxSize()) {
        Text(channelDisplayName(options.channel.name), color = CardWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(28.dp).padding(horizontal = 12.dp))
        Spacer(Modifier.height(8.dp))
        for ((label, style) in listOf("Auto" to null, "Light" to "light", "Dark" to "dark")) {
            OptionRow(label, "tile", enabled = true, settled = true, modifier = Modifier.focusRequester(focus.getValue(style)),
                onFocused = { options.onTile(style, false) }, chosen = picked == style) { pick(style) }
        }
        Spacer(Modifier.height(10.dp))
        var onColours by remember { mutableStateOf(false) }
        Column(Modifier.onFocusChanged { onColours = it.hasFocus }) {
        for (line in 0 until TileGradients.size / 4) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (column in 0 until 4) {
                    val id = "g${line * 4 + column}"
                    TileSwatch(TileGradients[line * 4 + column], chosen = picked == id, among = onColours, modifier = Modifier.weight(1f).focusRequester(focus.getValue(id)),
                        onFocused = { options.onTile(id, false) }) { pick(id) }
                }
            }
        }
        }
        Spacer(Modifier.height(8.dp))
        // On Done the tile shows the picked colour again, not the one last passed over.
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).onFocusChanged { if (it.hasFocus) options.onTile(picked, false) }) {
            CardChoice(t("Done"), danger = false, enabled = true, modifier = Modifier.focusRequester(done)) { onKeep(picked) }
        }
    }
}

/**
 * One ready gradient as a small tile. [among]: the remote is on the colours; the one under it grows and the rest fade
 * (owner's pick 2 of 3, 29 Dec: a green ring was lost among the colours). The picked one carries the tick.
 */
@Composable
private fun TileSwatch(colours: List<Color>, chosen: Boolean, among: Boolean, modifier: Modifier, onFocused: () -> Unit, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val grown = animateFloatAsState(if (focused) 1.28f else 1f, tween(150), label = "swatch")
    val seen = animateFloatAsState(if (among && !focused) .38f else 1f, tween(150), label = "swatchSeen")
    Box(
        modifier.height(40.dp).zIndex(if (focused) 1f else 0f).graphicsLayer { scaleX = grown.value; scaleY = grown.value; alpha = seen.value }.clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(colours))
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { ChoiceMark(chosen, focused = true, size = 18.dp) }
}

/** Select several (owner, 19 Dec): the channels marked on the grid, and what to do with all of them. */
class SelectAsk(
    val keys: Set<String>,
    /** The first marked channel's tile options, for Tile colour (the colour then goes to every marked one). */
    val tile: CardOptions?,
    val onToggle: (String) -> Unit, val onPick: (String) -> Unit, val onDone: () -> Unit,
    /** In Favourites: "favorite" takes the marked ones out. */
    val remove: Boolean = false
)

/** The side panel while channels are being marked: how many, and the actions for all of them; Back or Done ends it. [first]: where Back from the tiles lands. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun SelectPanel(ask: SelectAsk, first: FocusRequester) {
    var page by remember { mutableIntStateOf(0) }
    // Back from the colours lands on their row; without this the focus was lost.
    val tileRow = remember { FocusRequester() }
    val cameBack = remember { booleanArrayOf(false) }
    LaunchedEffect(page) { if (page == 1) cameBack[0] = true else if (cameBack[0]) { withFrameNanos { }; tileRow.focusWhenReady() } }
    Column(
        // The colours are left with Done or Back only.
        Modifier.fillMaxSize().padding(top = 8.dp).focusProperties { exit = { if (page == 1) FocusRequester.Cancel else FocusRequester.Default } }.focusGroup().onPreviewKeyEvent { event ->
            if (event.key != Key.Back) return@onPreviewKeyEvent false
            if (event.type == KeyEventType.KeyUp) {
                if (page == 1) ask.tile?.let { it.onTile(it.tileNow, false) }
                if (page != 0) page = 0 else ask.onDone()
            }
            true
        }
    ) {
        PanelSwap(page, Modifier.fillMaxSize()) { face ->
            when (face) {
                1 -> ask.tile?.let { options -> TileColourPage(options) { style -> options.onTile(style, true); ask.onDone() } }
                else -> {
                    Text(if (ask.keys.size == 1) t("1 selected") else "${ask.keys.size} ${t("selected")}", color = CardWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp))
                    Spacer(Modifier.height(6.dp))
                    val enabled = ask.keys.isNotEmpty()
                    OptionRow(if (ask.remove) "Remove from favorites" else "Add to favorites", if (ask.remove) "starFilled" else "star", enabled, true, if (enabled) Modifier.focusRequester(first) else Modifier, {}) { ask.onPick("favorite") }
                    OptionRow("Lock channel", "lock", enabled, true, Modifier, {}) { ask.onPick("lock") }
                    OptionRow("Hide channel", "hide", enabled, true, Modifier, {}) { ask.onPick("hide") }
                    if (ask.tile != null) OptionRow("Tile colour", "tile", enabled, true, Modifier.focusRequester(tileRow), {}) { page = 1 }
                    OptionRow("Done", "select", true, true, if (enabled) Modifier else Modifier.focusRequester(first), {}) { ask.onDone() }
                    // One quiet line at the bottom, centred, no frame (owner, 21 Dec; one short line that fits, 29 Dec).
                    Spacer(Modifier.weight(1f))
                    Text(t("OK marks, then pick from the list"), Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), color = CardMuted.copy(alpha = .7f),
                        fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

/** A PIN asked for from the options shown in a side panel: it is typed in the same panel (owner, 7 Dec). */
class PanelPinAsk(val face: PinFace, val onSubmit: (String) -> Unit, val onCancel: () -> Unit)

/**
 * What the side panel shows changing (list, options, PIN, help): the old content is pushed out to the panel's
 * outer side and the new comes in from the tiles' side; going back, the other way (owner, 7 Dec: the fade was
 * not felt). A higher [want] is a step further in.
 */
@Composable
fun PanelSwap(want: Int, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.(Int) -> Unit) {
    var face by remember { mutableIntStateOf(want) }
    // -1: out at the panel's outer side, 0: in place, 1: out at the tiles' side.
    val shift = remember { Animatable(0f) }
    val toStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    LaunchedEffect(want) {
        if (face == want) return@LaunchedEffect
        val forward = want > face
        shift.animateTo(if (forward) -1f else 1f, tween(140, easing = FastOutSlowInEasing))
        face = want
        shift.snapTo(if (forward) 1f else -1f)
        shift.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
    }
    Column(modifier.graphicsLayer {
        translationX = shift.value * toStart * 64.dp.toPx()
        alpha = 1f - kotlin.math.abs(shift.value)
    }) { content(face) }
}

/** The PIN pad inside a side panel: the same keys as the card's back; Back returns to the options. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun PanelPin(ask: PanelPinAsk) {
    var digits by remember { mutableStateOf("") }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { withFrameNanos { }; first.focusWhenReady() }
    var keyTick by remember { mutableStateOf(0) }
    LaunchedEffect(keyTick) { kotlinx.coroutines.delay(20_000L); ask.onCancel() }
    fun type(digit: Char) {
        val next = digits + digit
        if (next.length == 4) { digits = ""; ask.onSubmit(next) } else digits = next
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp)
            .focusProperties { exit = { FocusRequester.Cancel } }.focusGroup()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) keyTick++
                val code = event.nativeKeyEvent.keyCode
                val digit = when (code) {
                    in android.view.KeyEvent.KEYCODE_0..android.view.KeyEvent.KEYCODE_9 -> '0' + (code - android.view.KeyEvent.KEYCODE_0)
                    in android.view.KeyEvent.KEYCODE_NUMPAD_0..android.view.KeyEvent.KEYCODE_NUMPAD_9 -> '0' + (code - android.view.KeyEvent.KEYCODE_NUMPAD_0)
                    else -> null
                }
                when {
                    digit != null -> { if (event.type == KeyEventType.KeyDown) type(digit); true }
                    event.key == Key.Back -> { if (event.type == KeyEventType.KeyUp) ask.onCancel(); true }
                    else -> false
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PinBack(ask.face, digits, enabled = true, first = first, onDigit = { type(it) }, onDelete = { digits = digits.dropLast(1) }, onCancel = ask.onCancel)
    }
}

/**
 * Arranging Favourites, in the side panel (owner, 7 Dec): a drawing of the remote's ring, lit where the next press
 * is (the middle to pick or place, the arrows while carrying), one line saying what it does, and Done.
 */
@Composable
fun ArrangeHelp(lifted: Boolean, onDone: () -> Unit) {
    var doneFocused by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 12.dp)
            // Back on Done ends arranging too.
            .onPreviewKeyEvent { event -> if (event.key == Key.Back) { if (event.type == KeyEventType.KeyUp) onDone(); true } else false },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Text(t("Arrange favourites"), color = CardWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(18.dp))
        RemoteRing(Modifier.size(132.dp), arrowsLit = lifted, middleLit = !lifted)
        Spacer(Modifier.height(16.dp))
        Text(
            t(when { lifted -> "Move it, then press OK to place it"; doneFocused -> "Press OK to finish"; else -> "Choose a channel and press OK" }),
            color = CardWhite, fontSize = 16.sp, textAlign = TextAlign.Center, maxLines = 2, minLines = 2, lineHeight = 21.sp
        )
        Spacer(Modifier.height(14.dp))
        if (lifted) {
            Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("↶", color = CardMuted, fontSize = 18.sp)
                Spacer(Modifier.width(8.dp))
                Text(t("Cancel the move"), color = CardMuted, fontSize = 14.sp, maxLines = 1)
            }
        } else Box(Modifier.width(200.dp).onFocusChanged { doneFocused = it.hasFocus }) {
            CardChoice(t("Done"), danger = false, enabled = true, onClick = onDone)
        }
        // Said outright: the way out was not found (owner, 11 Dec).
        if (!lifted) Text(t("Or press Back"), Modifier.padding(top = 8.dp), color = CardMuted, fontSize = 14.sp, maxLines = 1)
    }
}

/**
 * A remote's direction ring with OK in the middle, as on most TV remotes (owner, 7 Dec: his own remote's mark is not
 * on every remote). Lit where the next press is: the arrows ([arrowsLit], green) or OK ([middleLit], white);
 * [held] adds a green arc round OK: hold it.
 */
@Composable
fun RemoteRing(modifier: Modifier, arrowsLit: Boolean = false, middleLit: Boolean = false, held: Boolean = false) {
    val green = ActivePalette.current.number
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color(0x14FFFFFF), r, c)
            drawCircle(Color(0x26FFFFFF), r, c, style = Stroke(width = 1.5.dp.toPx()))
            // The four arrows on the ring.
            val tip = r * .86f
            val half = r * .09f
            val arrow = if (arrowsLit) green else Color(0x59FFFFFF)
            for (turn in 0 until 4) {
                val a = Math.toRadians(turn * 90.0)
                val dx = kotlin.math.cos(a).toFloat()
                val dy = kotlin.math.sin(a).toFloat()
                val p = Path().apply {
                    moveTo(c.x + dx * tip, c.y + dy * tip)
                    lineTo(c.x + dx * (tip - half * 1.6f) - dy * half, c.y + dy * (tip - half * 1.6f) + dx * half)
                    lineTo(c.x + dx * (tip - half * 1.6f) + dy * half, c.y + dy * (tip - half * 1.6f) - dx * half)
                    close()
                }
                drawPath(p, arrow)
            }
            val mid = r * .42f
            drawCircle(Color(0xFF0C0C0E), mid, c)
            drawCircle(if (middleLit) CardWhite else Color(0x33FFFFFF), mid, c, style = Stroke(width = (if (middleLit) 2.5.dp else 1.5.dp).toPx()))
            if (held) {
                val arc = mid + 5.dp.toPx()
                drawArc(green, startAngle = -60f, sweepAngle = 270f, useCenter = false, topLeft = Offset(c.x - arc, c.y - arc),
                    size = Size(arc * 2f, arc * 2f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Text("OK", color = if (middleLit) CardWhite else CardWhite.copy(alpha = .55f), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** The front of the card: the channel's options. */
@Composable
private fun ChannelOptionsFront(
    options: CardOptions, enabled: Boolean, settled: Boolean,
    focus: MutableMap<String, FocusRequester>, onFocused: (String) -> Unit
) {
    val row: @Composable (String, String, String) -> Unit = { label, icon, option ->
        OptionItem(label, icon, option, options, enabled, settled, focus, onFocused)
    }
    val channel = options.channel
    val starred = options.starred
    val locked = options.locked
    Text(channelDisplayName(channel.name), color = CardWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(28.dp).padding(horizontal = 12.dp))
    Spacer(Modifier.height(if (options.previous != null) 4.dp else 8.dp))
    if (options.previous != null) row("Previous channel", "swap", "previous")
    // A favourite's star is filled in white; taking it out leaves the outline again.
    row(if (starred) "Remove from favorites" else "Add to favorites", if (starred) "starFilled" else "star", "favorite")
    // Several channels marked, then one action for all of them (owner, 19 Dec).
    if (options.selectable) row("Select several", "select", "select")
    row("Hide channel", "hide", "hide")
    row(if (locked) "Unlock channel" else "Lock channel", "lock", "lock")
    row("Rename", "edit", "rename")
    // Find another logo for the channel and pick one.
    row("Search logo", "logo", "logo")
    // Light, dark or one of eight gradients for this channel's tile (owner, 15 Dec); not over the video.
    if (options.tileColour) row("Tile colour", "tile", "tile")
    if (options.movable) row("Move", "move", "move")
    if (options.sleep != null) row("Sleep timer", "history", "sleep")
}

@Composable
private fun OptionItem(
    label: String, icon: String, option: String, options: CardOptions, enabled: Boolean, settled: Boolean,
    focus: MutableMap<String, FocusRequester>, onFocused: (String) -> Unit
) {
    val requester = remember(option) { focus.getOrPut(option) { FocusRequester() } }
    OptionRow(label, icon, enabled, settled, Modifier.focusRequester(requester), { onFocused(option) }, value = if (option == "sleep") options.sleep else null, name = if (option == "previous") options.previous else null) { options.onPick(option) }
}

/** One action on the front of the card. */
@Composable
private fun OptionRow(label: String, icon: String, enabled: Boolean, settled: Boolean, modifier: Modifier, onFocused: () -> Unit, chosen: Boolean? = null, value: String? = null, name: String? = null, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (focused) 1.03f else 1f,
        if (settled) spring<Float>(dampingRatio = .78f, stiffness = 420f) else snap<Float>(),
        label = "optionScale"
    )
    Row(
        modifier.fillMaxWidth().padding(vertical = 2.dp).scale(scale).clip(RoundedCornerShape(16.dp))
            .background(if (focused) ActivePalette.current.lit else Color.Transparent)
            .focusProperties { canFocus = enabled }
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .height(if (name != null) 44.dp else OptionRowHeight).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OptionIcon(icon, if (focused) ActivePalette.current.onLit.copy(alpha = .7f) else if (icon == "starFilled") CardWhite else Color(0xB3FFFFFF), Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        // The label small, over the name of the channel it goes to.
        if (name != null) Column(Modifier.weight(1f)) {
            Text(t(label), color = if (focused) ActivePalette.current.onLit.copy(alpha = .85f) else CardMuted, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(name, color = if (focused) ActivePalette.current.onLit else CardWhite, fontSize = 15.sp, lineHeight = 19.sp,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else Text(t(label), color = if (focused) ActivePalette.current.onLit else CardWhite, fontSize = 15.sp,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = value != null || chosen != null))
        if (value != null) Text(value, color = if (focused) ActivePalette.current.onLit else CardMuted, fontSize = 13.sp, maxLines = 1,
            modifier = Modifier.padding(start = 6.dp))
        // A row that is one of several: the tick at its end, on the chosen one only.
        if (chosen != null) ChoiceMark(chosen, focused, size = 18.dp)
    }
}

/** Simple one-colour line icons for the options: "star", "hide", "history", "lock" or "edit". */
@Composable
private fun OptionIcon(kind: String, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val line = Stroke(width = w * .09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            // A tick in a circle: select.
            "select" -> {
                drawCircle(tint, w * .42f, center, style = line)
                drawPath(Path().apply { moveTo(w * .3f, h * .52f); lineTo(w * .45f, h * .66f); lineTo(w * .7f, h * .38f) }, tint, style = line)
            }
            // Two arrows, there and back: the previous channel.
            "swap" -> {
                drawPath(Path().apply { moveTo(w * .12f, h * .34f); lineTo(w * .86f, h * .34f); moveTo(w * .68f, h * .16f); lineTo(w * .86f, h * .34f); lineTo(w * .68f, h * .52f) }, tint, style = line)
                drawPath(Path().apply { moveTo(w * .88f, h * .7f); lineTo(w * .14f, h * .7f); moveTo(w * .32f, h * .52f); lineTo(w * .14f, h * .7f); lineTo(w * .32f, h * .88f) }, tint, style = line)
            }
            "star", "starFilled" -> {
                val path = Path()
                val outer = w * .46f
                val inner = outer * .46f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outer else inner
                    val angle = Math.toRadians(-90.0 + i * 36.0)
                    val x = w / 2f + (r * kotlin.math.cos(angle)).toFloat()
                    val y = h / 2f + (r * kotlin.math.sin(angle)).toFloat() + outer * .06f
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                if (kind == "starFilled") drawPath(path, tint)
                drawPath(path, tint, style = line)
            }
            "hide" -> {
                // An eye with a line through it.
                val eye = Path().apply {
                    moveTo(w * .06f, h * .5f)
                    quadraticBezierTo(w * .5f, h * .08f, w * .94f, h * .5f)
                    quadraticBezierTo(w * .5f, h * .92f, w * .06f, h * .5f)
                    close()
                }
                drawPath(eye, tint, style = line)
                drawCircle(tint, radius = w * .12f, center = Offset(w * .5f, h * .5f), style = line)
                drawLine(tint, Offset(w * .16f, h * .86f), Offset(w * .84f, h * .14f), strokeWidth = w * .09f, cap = StrokeCap.Round)
            }
            "history" -> {
                // A clock face.
                drawCircle(tint, radius = w * .42f, center = Offset(w * .5f, h * .5f), style = line)
                drawLine(tint, Offset(w * .5f, h * .5f), Offset(w * .5f, h * .26f), strokeWidth = w * .09f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .5f, h * .5f), Offset(w * .68f, h * .6f), strokeWidth = w * .09f, cap = StrokeCap.Round)
            }
            "number" -> {
                // A hash sign.
                val s = w * .09f
                drawLine(tint, Offset(w * .38f, h * .1f), Offset(w * .3f, h * .9f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .7f, h * .1f), Offset(w * .62f, h * .9f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .14f, h * .36f), Offset(w * .9f, h * .36f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .1f, h * .64f), Offset(w * .86f, h * .64f), strokeWidth = s, cap = StrokeCap.Round)
            }
            "logo" -> {
                // A picture: a frame with a hill and a sun.
                drawRoundRect(tint, Offset(w * .08f, h * .16f), androidx.compose.ui.geometry.Size(w * .84f, h * .68f),
                    androidx.compose.ui.geometry.CornerRadius(w * .12f), style = line)
                val hill = Path().apply { moveTo(w * .16f, h * .76f); lineTo(w * .42f, h * .46f); lineTo(w * .6f, h * .64f); lineTo(w * .7f, h * .54f); lineTo(w * .84f, h * .76f) }
                drawPath(hill, tint, style = line)
                drawCircle(tint, radius = w * .07f, center = Offset(w * .68f, h * .36f))
            }
            "tile" -> {
                // A rounded square, half filled: the tile and its colour.
                drawRoundRect(tint, Offset(w * .1f, h * .1f), androidx.compose.ui.geometry.Size(w * .8f, h * .8f),
                    androidx.compose.ui.geometry.CornerRadius(w * .16f), style = line)
                drawRoundRect(tint.copy(alpha = .55f), Offset(w * .26f, h * .26f), androidx.compose.ui.geometry.Size(w * .48f, h * .48f),
                    androidx.compose.ui.geometry.CornerRadius(w * .08f))
            }
            "move" -> {
                // Up and down arrows.
                val s = w * .09f
                drawLine(tint, Offset(w * .5f, h * .1f), Offset(w * .5f, h * .9f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .5f, h * .1f), Offset(w * .28f, h * .32f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .5f, h * .1f), Offset(w * .72f, h * .32f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .5f, h * .9f), Offset(w * .28f, h * .68f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .5f, h * .9f), Offset(w * .72f, h * .68f), strokeWidth = s, cap = StrokeCap.Round)
            }
            "lock" -> {
                drawRoundRect(tint, topLeft = Offset(w * .18f, h * .44f), size = Size(w * .64f, h * .48f),
                    cornerRadius = CornerRadius(w * .1f), style = line)
                drawArc(tint, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * .3f, h * .1f), size = Size(w * .4f, h * .68f), style = line)
            }
            else -> {
                // A pencil over a baseline.
                drawLine(tint, Offset(w * .26f, h * .68f), Offset(w * .76f, h * .18f), strokeWidth = w * .17f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * .14f, h * .9f), Offset(w * .86f, h * .9f), strokeWidth = w * .09f, cap = StrokeCap.Round)
            }
        }
    }
}
