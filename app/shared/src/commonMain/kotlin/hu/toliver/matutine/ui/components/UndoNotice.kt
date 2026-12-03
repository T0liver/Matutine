package hu.toliver.matutine.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/*
 * The undo bar of the First Light design (spec section 3.5). Removing something never asks
 * "Are you sure?": it takes effect at once and the bar offers Undo for 8 seconds. The bar sits
 * inline, under the list it belongs to, and is never a toast.
 */

/** The bar offers Undo for 8 seconds. */
const val UndoNoticeDurationMillis: Long = 8_000L

/**
 * Ctrl Z on a pointer platform. The bar answers it while it has focus; the shell's key layer
 * (Story 2.3) binds the same shortcut for as long as an [UndoNotice] shows.
 */
val UndoShortcut: KeyShortcut = KeyShortcut(key = Key.Z, ctrl = true, label = "Ctrl Z")

/** The timer stands still while the pointer is over the bar or focus is inside it. */
internal fun undoTimerPaused(hovered: Boolean, focused: Boolean): Boolean = hovered || focused

/** What is left of the time after [elapsedMillis] of running: never below zero. */
internal fun undoRemainingMillis(remainingMillis: Long, elapsedMillis: Long): Long =
    (remainingMillis - elapsedMillis).coerceAtLeast(0L)

/** Whether a key press is Ctrl Z going down. */
internal fun isUndoKey(key: Key, ctrl: Boolean, keyDown: Boolean): Boolean =
    keyDown && ctrl && key == UndoShortcut.key

/** The Ctrl Z hint belongs to pointer platforms; on a phone there is no keyboard to press it on. */
internal fun undoShortcutFor(inputKind: InputKind): KeyShortcut? =
    if (inputKind == InputKind.Pointer) UndoShortcut else null

/**
 * An inline bar that says what was done ([message], for example "Removed Dev Wire.") and offers
 * Undo. `surf` fill, 16dp corners, 8dp by 16dp padding, the message in `ui` and `ink`, and a
 * quiet Undo button at the end. It calls [onExpire] after [durationMillis] (8 seconds), and the
 * timer pauses while the bar has hover or focus. Undo and Ctrl Z call [onUndo]. The message is
 * announced politely.
 *
 * The caller removes the bar in [onUndo] and in [onExpire]. A new [message] restarts the timer.
 */
@Composable
fun UndoNotice(
    message: String,
    onUndo: () -> Unit,
    onExpire: () -> Unit,
    modifier: Modifier = Modifier,
    durationMillis: Long = UndoNoticeDurationMillis,
) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val currentOnUndo by rememberUpdatedState(onUndo)
    val currentOnExpire by rememberUpdatedState(onExpire)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val paused = undoTimerPaused(hovered, focused)
    val remaining = remember(message, durationMillis) { mutableLongStateOf(durationMillis) }

    LaunchedEffect(message, durationMillis, paused) {
        if (paused) return@LaunchedEffect
        val started = TimeSource.Monotonic.markNow()
        try {
            delay(remaining.longValue)
            remaining.longValue = 0L
            currentOnExpire()
        } finally {
            // Cancelled by a pause, a new message or leaving the screen: keep what is left.
            remaining.longValue = undoRemainingMillis(remaining.longValue, started.elapsedNow().inWholeMilliseconds)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surf, MatutineShapes.md)
            .hoverable(interactionSource)
            .onFocusChanged { focused = it.hasFocus }
            .onPreviewKeyEvent { event ->
                val undo = isUndoKey(event.key, event.isCtrlPressed, event.type == KeyEventType.KeyDown)
                if (undo) currentOnUndo()
                undo
            }
            .padding(horizontal = Space.s4, vertical = Space.s2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s3),
    ) {
        Text(
            text = message,
            style = MatutineTheme.type.ui,
            color = colors.ink,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = NoticeLiveRegion },
        )
        QuietButton(
            text = "Undo",
            onClick = { currentOnUndo() },
            shortcut = undoShortcutFor(inputKind),
        )
    }
}
