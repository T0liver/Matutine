package hu.toliver.matutine.ui.components.shell

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.KeyHintState
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.UndoShortcut
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import kotlinx.coroutines.launch

/*
 * The key layer of the First Light design (DESIGN.md, Navigation chrome > Key hints; spec
 * sections 3.6 and 6): one place that turns key presses into the actions of a screen, so the
 * reader on a desktop never has to reach for the mouse.
 *
 * It lives at the root of the shell and runs on pointer input only: a phone has no keyboard to
 * press the keys on. Plain keys (`/`, `?`, J, K, A, a comma, T, 1 to 6, Enter) give way to a
 * text field that has focus, so typing "journal" in a field never jumps to a story. Escape and
 * every Ctrl or Alt chord always pass.
 *
 * The first shortcut that runs shows the key hints. The hints go away again on the next press of
 * a pointer button, or when the pointer has moved more than 8dp.
 */

/**
 * One key of a screen: [shortcut] runs [run], and [label] names it in the key table that `?`
 * opens. A binding that is not [enabled] is not matched and is left out of the table, so a key
 * that does nothing right now (Ctrl Z with no Undo bar) never swallows a press.
 *
 * A plain Enter or Space binding takes the key from a button that has focus. Bind them only
 * while that is what the reader means.
 */
data class KeyBinding(
    val shortcut: KeyShortcut,
    val label: String,
    val enabled: Boolean = true,
    val run: () -> Unit,
)

/** `/` focuses the command field. */
val CommandShortcut: KeyShortcut = KeyShortcut(key = Key.Slash, label = "/")

/** Ctrl K focuses the command field too. */
val CommandChordShortcut: KeyShortcut = KeyShortcut(key = Key.K, ctrl = true, label = "Ctrl K")

/** `?` (Shift and `/` on a US keyboard) opens the command list in keys mode. */
val KeysShortcut: KeyShortcut = KeyShortcut(key = Key.Slash, shift = true, label = "?")

/**
 * Ctrl Z, for as long as an Undo bar shows. A `UndoNotice` answers it only while focus is in the
 * bar; this binding answers it from anywhere on the screen. Pass it in `keys` with [enabled] set
 * to "an Undo bar is showing" and [label] set to what the table should say.
 */
fun undoKeyBinding(label: String, enabled: Boolean, onUndo: () -> Unit): KeyBinding =
    KeyBinding(shortcut = UndoShortcut, label = label, enabled = enabled, run = onUndo)

/** The hints hide when the pointer has moved more than 8dp. */
internal val KeyHintMoveThreshold: Dp = 8.dp

/** The key layer runs on pointer input only. */
internal fun keyLayerActive(inputKind: InputKind): Boolean = inputKind == InputKind.Pointer

// region Matching

/**
 * A key press, reduced to what shortcuts are matched on. [character] is the character the press
 * types, when it types one: it lets `?` and `,` match on a keyboard where they sit on other keys.
 * Ctrl stands for Cmd on a Mac too.
 */
internal data class KeyPress(
    val key: Key,
    val character: Char?,
    val ctrl: Boolean,
    val alt: Boolean,
    val shift: Boolean,
)

internal fun KeyEvent.toKeyPress(): KeyPress {
    val code = utf16CodePoint
    return KeyPress(
        key = key,
        character = if (code in PrintableFrom..PrintableTo && code != DeleteCode) code.toChar() else null,
        ctrl = isCtrlPressed || isMetaPressed,
        alt = isAltPressed,
        shift = isShiftPressed,
    )
}

private const val PrintableFrom = 33
private const val PrintableTo = 0xFFFF
private const val DeleteCode = 127

/**
 * The character a shortcut is written as, when its label is a single mark such as `/`, `?` or a
 * comma. Such a shortcut matches on the character typed, so it works wherever that character is
 * typed; every other shortcut matches on its key.
 */
internal val KeyShortcut.symbol: Char?
    get() = if (!ctrl && !alt && label.length == 1 && !label[0].isLetterOrDigit()) label[0] else null

/** Whether [press] is this shortcut. Ctrl and Alt must be exactly as the shortcut says. */
internal fun KeyShortcut.matches(press: KeyPress): Boolean {
    if (press.ctrl != ctrl || press.alt != alt) return false
    val mark = symbol
    if (mark != null && press.character != null) return press.character == mark
    return press.key == key && press.shift == shift
}

/** A plain key: no Ctrl, no Alt, and not Escape. Plain keys give way to a text field. */
internal fun isPlainKey(shortcut: KeyShortcut): Boolean =
    !shortcut.ctrl && !shortcut.alt && shortcut.key != Key.Escape

/** A shortcut runs unless it is a plain key and a text field has focus. */
internal fun keyMayRun(shortcut: KeyShortcut, textFieldFocused: Boolean): Boolean =
    !(textFieldFocused && isPlainKey(shortcut))

/** The binding [press] runs, or null: the first one that is enabled, matches and may run. */
internal fun resolveKeyBinding(
    bindings: List<KeyBinding>,
    press: KeyPress,
    textFieldFocused: Boolean,
): KeyBinding? = bindings.firstOrNull {
    it.enabled && it.shortcut.matches(press) && keyMayRun(it.shortcut, textFieldFocused)
}

/**
 * The keys the shell itself owns: `/` and Ctrl K for the command field, `?` for the key table.
 * They work while the command field is on screen (Expanded), and are not matched otherwise.
 */
internal fun reservedBindings(handlers: ShellHandlers): List<KeyBinding> {
    val focusField = handlers.focusCommandField
    val openKeys = handlers.openKeys
    return listOf(
        KeyBinding(CommandShortcut, "Type a command", enabled = focusField != null) { focusField?.invoke() },
        KeyBinding(CommandChordShortcut, "Type a command", enabled = focusField != null) { focusField?.invoke() },
        KeyBinding(KeysShortcut, "Show every key", enabled = openKeys != null) { openKeys?.invoke() },
    )
}

/** Whether a pointer that rested at [from] and is now at [to] has moved far enough to hide the hints. */
internal fun hintsHiddenByMove(from: Offset, to: Offset, thresholdPx: Float): Boolean =
    (to - from).getDistance() > thresholdPx

// endregion

// region Text focus

/**
 * Counts the text fields that have focus. The key layer cannot see what holds focus, so a text
 * field says so with [reportsTextFocus]; while any does, plain keys are left to it.
 */
@Stable
internal class TextFocusTracker {
    private var count by mutableIntStateOf(0)

    /** Whether a text field has focus. */
    val active: Boolean get() = count > 0

    fun enter() {
        count++
    }

    fun leave() {
        if (count > 0) count--
    }
}

/** The text focus of the running shell, or null outside one. */
internal val LocalTextFocus = staticCompositionLocalOf<TextFocusTracker?> { null }

/**
 * Put this on every text field (`AppTextField`, `AddField`, the typewriter, the command field):
 * while the field has focus, the key layer ignores plain keys, so the letters reach the field.
 * It does nothing outside a shell.
 */
@Composable
fun Modifier.reportsTextFocus(): Modifier {
    val tracker = LocalTextFocus.current
    val state = remember { TextFocusReport() }
    DisposableEffect(tracker) {
        onDispose {
            // The field left the screen while it had focus.
            if (state.reported) tracker?.leave()
            state.reported = false
        }
    }
    return this.onFocusChanged {
        if (it.isFocused != state.reported) {
            state.reported = it.isFocused
            if (it.isFocused) tracker?.enter() else tracker?.leave()
        }
    }
}

private class TextFocusReport {
    var reported: Boolean = false
}

// endregion

/**
 * The key layer around [content]. On pointer input it holds focus at the root of the shell, so
 * keys reach it when nothing else has focus, and it runs [keys] and the reserved keys. On touch
 * it adds nothing.
 *
 * [initialFocus] takes focus when the shell appears and nothing else has it.
 */
@Composable
internal fun KeyLayer(
    keys: List<KeyBinding>,
    reserved: Boolean,
    handlers: ShellHandlers,
    textFocus: TextFocusTracker,
    hints: KeyHintState,
    initialFocus: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val active = keyLayerActive(LocalInputKind.current)
    val layer = if (active) {
        Modifier.keyLayer(keys, reserved, handlers, textFocus, hints, initialFocus)
    } else {
        Modifier
    }
    Box(modifier = modifier.then(layer)) { content() }
}

@Composable
private fun Modifier.keyLayer(
    keys: List<KeyBinding>,
    reserved: Boolean,
    handlers: ShellHandlers,
    textFocus: TextFocusTracker,
    hints: KeyHintState,
    initialFocus: Boolean,
): Modifier {
    val root = remember { FocusRequester() }
    val currentKeys by rememberUpdatedState(keys)
    val currentReserved by rememberUpdatedState(reserved)
    var rootHasFocus by remember { mutableStateOf(false) }
    val thresholdPx = with(LocalDensity.current) { KeyHintMoveThreshold.toPx() }
    val scope = rememberCoroutineScope()

    DisposableEffect(handlers) {
        val claim: () -> Unit = { requestFocusQuietly(root) }
        handlers.focusRoot = claim
        onDispose {
            if (handlers.focusRoot === claim) handlers.focusRoot = null
        }
    }
    LaunchedEffect(initialFocus) {
        if (initialFocus) {
            withFrameNanos { }
            if (!rootHasFocus) requestFocusQuietly(root)
        }
    }

    return this
        .hintsHideOnPointer(hints, thresholdPx)
        .claimFocusOnBlankClick { requestFocusQuietly(root) }
        .onFocusChanged {
            val lost = rootHasFocus && !it.hasFocus
            rootHasFocus = it.hasFocus
            // Focus that left a control that has gone (a removed row) must not leave the keys dead.
            if (lost) {
                scope.launch {
                    withFrameNanos { }
                    if (!rootHasFocus) requestFocusQuietly(root)
                }
            }
        }
        .focusRequester(root)
        .focusable()
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val press = event.toKeyPress()
            // The open command list reads Escape itself.
            if (press.key == Key.Escape && handlers.commandOpen) return@onPreviewKeyEvent false
            val bindings = (if (currentReserved) reservedBindings(handlers) else emptyList()) + currentKeys
            val binding = resolveKeyBinding(bindings, press, textFocus.active)
                ?: return@onPreviewKeyEvent false
            hints.visible = true
            binding.run()
            true
        }
}

/** Hides the hints on a press, or when the pointer moves more than 8dp from where it rested. */
private fun Modifier.hintsHideOnPointer(hints: KeyHintState, thresholdPx: Float): Modifier =
    pointerInput(hints, thresholdPx) {
        awaitPointerEventScope {
            var rest: Offset? = null
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val position = event.changes.firstOrNull()?.position ?: continue
                when (event.type) {
                    PointerEventType.Press -> {
                        hints.visible = false
                        rest = position
                    }
                    PointerEventType.Move -> {
                        val from = rest ?: position
                        if (!hints.visible || hintsHiddenByMove(from, position, thresholdPx)) {
                            // While the hints are hidden the pointer's resting place follows it;
                            // once they show it stays where they appeared.
                            hints.visible = false
                            rest = position
                        } else {
                            rest = from
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

/**
 * A click that nothing consumed (blank paper) takes focus to the root, so a text field or a
 * button does not keep it, and the keys work again.
 */
private fun Modifier.claimFocusOnBlankClick(claim: () -> Unit): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                if (event.type == PointerEventType.Release && event.changes.none { it.isConsumed }) claim()
            }
        }
    }

/** Asks for focus and does nothing if the target has left the screen in the meantime. */
private fun requestFocusQuietly(requester: FocusRequester) {
    try {
        requester.requestFocus()
    } catch (_: IllegalStateException) {
        // The root is not composed: there is nothing to focus.
    }
}
