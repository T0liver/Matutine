package hu.toliver.matutine.ui.components.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.KeyHint
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.tween
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * The command field of the First Light design (DESIGN.md, Navigation chrome; spec section 3.6):
 * a pill in the middle of the bar where the reader types what they want done. It runs actions,
 * it is not a search box: it never looks into the edition's text.
 *
 * At rest it is a 44dp pill on `surf` with the placeholder and a `/` keycap. Focused, it is open:
 * `field` fill, a 2dp `ink` edge (the 1dp edge and 1dp inner ring of every focused field), an
 * `Esc` keycap, and the command list below. Screens say what the commands are (D2); this file
 * defines none.
 */

/**
 * One thing the command field can do. [label] and [aliases] are what the reader's words are
 * matched against, [shortcut] is shown in the row, and [run] does it.
 */
data class Command(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val shortcut: KeyShortcut? = null,
    val aliases: String = "",
    val run: () -> Unit,
)

/**
 * The commands of a screen for what the reader has typed. The list shows the first six, so a
 * source returns them in the order it wants them shown: build one with [commandSourceOf].
 */
fun interface CommandSource {
    fun commands(query: String): List<Command>

    companion object {
        /** A screen without commands. The shell binds neither `/` nor `?` for it. */
        val None: CommandSource = CommandSource { emptyList() }
    }
}

// region Matching

/** The words of [query]: split at spaces, lower case, no empty ones. */
internal fun queryWords(query: String): List<String> =
    query.lowercase().split(' ', '\t').filter { it.isNotEmpty() }

/** Every word of [query] appears in the label or the aliases of this command, whatever the case. */
fun Command.matches(query: String): Boolean {
    val words = queryWords(query)
    if (words.isEmpty()) return true
    val haystack = "$label $aliases".lowercase()
    return words.all { it in haystack }
}

/** The commands that [matches] [query], in their order. An empty query keeps them all. */
fun matchCommands(commands: List<Command>, query: String): List<Command> =
    commands.filter { it.matches(query) }

/**
 * The rows for a query: the matching static commands first, then the screen's [dynamic] rows
 * ("Add a task: “…”"), at most [CommandListMaxRows] together. The dynamic rows are never cut:
 * the static ones make room.
 */
internal fun arrangeCommandRows(
    matched: List<Command>,
    dynamic: List<Command>,
    max: Int = CommandListMaxRows,
): List<Command> {
    val tail = dynamic.take(max)
    return matched.take(max - tail.size) + tail
}

/**
 * A [CommandSource] from the screen's [commands] and its [dynamic] rows. The static commands are
 * matched on every word of the query; the dynamic rows are the screen's to build from the query
 * (it decides when a query is long enough for them), and they come last.
 */
fun commandSourceOf(
    commands: List<Command>,
    dynamic: (query: String) -> List<Command> = { emptyList() },
): CommandSource = CommandSource { query ->
    arrangeCommandRows(matchCommands(commands, query), dynamic(query))
}

/** What the list shows for [query]: the source's first six rows. */
internal fun commandRowsFor(source: CommandSource, query: String): List<Command> =
    source.commands(query).take(CommandListMaxRows)

// endregion

// region Look

/** The field is 44dp high with a pointer, 48dp on touch. */
internal fun commandFieldHeight(inputKind: InputKind): Dp = when (inputKind) {
    InputKind.Touch -> 48.dp
    InputKind.Pointer -> 44.dp
}

/** An open field has a 2dp `ink` edge: 1dp edge and 1dp inner ring. */
private val CommandFieldEdgeWidth: Dp = 2.dp

/** The text starts 16dp inside the pill. */
private val CommandFieldSidePadding: Dp = Space.s4

/** The keycap at the end is `/` at rest and `Esc` when open. Only a pointer has keys to press. */
internal fun commandFieldHintKeys(open: Boolean, inputKind: InputKind): List<String> = when {
    inputKind != InputKind.Pointer -> emptyList()
    open -> listOf("Esc")
    else -> listOf("/")
}

/**
 * Whether the typed text is the `?` that opens the key table: a lone `?` in an empty field. It
 * takes the reader to keys mode instead of becoming a query.
 */
internal fun opensKeysMode(previous: String, next: String): Boolean = previous.isEmpty() && next == "?"

/**
 * Whether a `/` typed into an empty field is the echo of the key that focused it, not the
 * reader's: some platforms send the typed character after the key press that moved focus.
 */
internal fun isShortcutEcho(previous: String, next: String, sinceFocusedByKeyMillis: Long?): Boolean =
    previous.isEmpty() && next == "/" && sinceFocusedByKeyMillis != null && sinceFocusedByKeyMillis < ShortcutEchoMillis

private const val ShortcutEchoMillis: Long = 200L

// endregion

private class FocusedByKey {
    var mark: TimeMark? = null
}

/**
 * The command field, for the centre of the bar (`AppBar(center = { CommandField(...) })`). It
 * reads [source] for what to list, and shows [keys] as the key table after `?`.
 *
 * Opening: a click, `/` or Ctrl K (the key layer), or `?` for the key table. Typing narrows the
 * list; Up and Down move the active row, Enter or a click runs it, and Escape closes the list and
 * clears the field. Focus then goes back to the page, so the keys work again.
 *
 * While it is on screen it is what [ShellScope.focusCommandField] focuses.
 */
@Composable
fun ShellScope.CommandField(
    source: CommandSource,
    keys: List<KeyBinding>,
    placeholder: String = "Type a command",
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val handlers = LocalShellHandlers.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val fieldFocus = remember { FocusRequester() }
    val byKey = remember { FocusedByKey() }
    var query by remember { mutableStateOf("") }
    var keysMode by remember { mutableStateOf(false) }
    var activeRow by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    var fieldWidthPx by remember { mutableIntStateOf(0) }

    val rows = if (open && !keysMode) commandRowsFor(source, query) else emptyList()
    val active = clampActiveRow(activeRow, rows.size)

    val reset = {
        query = ""
        keysMode = false
        activeRow = 0
    }
    // Back to the page: the key layer takes focus again. Without one, focus is simply let go.
    val release = {
        val claim = handlers?.focusRoot
        if (claim != null) claim() else focusManager.clearFocus()
    }
    val run = { command: Command ->
        reset()
        release()
        command.run()
    }

    DisposableEffect(handlers) {
        val focusField: () -> Unit = {
            byKey.mark = TimeSource.Monotonic.markNow()
            requestFocusQuietly(fieldFocus)
        }
        val openKeys: () -> Unit = {
            byKey.mark = TimeSource.Monotonic.markNow()
            query = ""
            activeRow = 0
            keysMode = true
            requestFocusQuietly(fieldFocus)
        }
        handlers?.focusCommandField = focusField
        handlers?.openKeys = openKeys
        onDispose {
            if (handlers?.focusCommandField === focusField) handlers.focusCommandField = null
            if (handlers?.openKeys === openKeys) handlers.openKeys = null
            handlers?.commandOpen = false
        }
    }

    val fill = animateColorAsState(
        targetValue = if (open) colors.field else colors.surf,
        animationSpec = tween(MatutineMotion.fast),
        label = "commandFieldFill",
    )
    // Fades to the same colour at zero alpha, so the edge never passes through grey.
    val edge = animateColorAsState(
        targetValue = if (open) colors.ink else colors.ink.copy(alpha = 0f),
        animationSpec = tween(MatutineMotion.fast),
        label = "commandFieldEdge",
    )
    val hintKeys = commandFieldHintKeys(open, inputKind)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(commandFieldHeight(inputKind))
            .onSizeChanged { fieldWidthPx = it.width },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(commandFieldHeight(inputKind))
                .background(fill.value, MatutineShapes.full)
                .border(CommandFieldEdgeWidth, edge.value, MatutineShapes.full)
                // A tap on the pill's padding focuses the field too.
                .pointerInput(Unit) { detectTapGestures { requestFocusQuietly(fieldFocus) } }
                .padding(horizontal = CommandFieldSidePadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = query,
                onValueChange = { next ->
                    when {
                        opensKeysMode(query, next) -> {
                            keysMode = true
                            activeRow = 0
                        }
                        isShortcutEcho(query, next, byKey.mark?.elapsedNow()?.inWholeMilliseconds) -> Unit
                        else -> {
                            query = next
                            keysMode = false
                            activeRow = 0
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(fieldFocus)
                    .onFocusChanged {
                        open = it.isFocused
                        handlers?.commandOpen = it.isFocused
                        if (!it.isFocused) reset()
                    }
                    .reportsTextFocus()
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        val chord = event.isCtrlPressed || event.isMetaPressed || event.isAltPressed
                        when {
                            event.key == Key.Escape -> {
                                reset()
                                release()
                                true
                            }
                            chord -> false
                            event.key == Key.DirectionDown -> {
                                activeRow = nextActiveRow(active, rows.size, 1)
                                true
                            }
                            event.key == Key.DirectionUp -> {
                                activeRow = nextActiveRow(active, rows.size, -1)
                                true
                            }
                            event.key == Key.Enter || event.key == Key.NumPadEnter -> {
                                rows.getOrNull(active)?.let(run)
                                true
                            }
                            else -> false
                        }
                    }
                    .semantics { contentDescription = placeholder },
                textStyle = type.input.copy(color = colors.ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { rows.getOrNull(active)?.let(run) }),
                singleLine = true,
                cursorBrush = SolidColor(colors.sig),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = type.input,
                                color = colors.ink2,
                                maxLines = 1,
                            )
                        }
                        inner()
                    }
                },
            )
            if (hintKeys.isNotEmpty()) {
                Box(modifier = Modifier.padding(start = Space.s2)) {
                    KeyHint(keys = hintKeys, alwaysVisible = true)
                }
            }
        }
        if (open && (keysMode || rows.isNotEmpty())) {
            CommandList(
                content = if (keysMode) {
                    CommandListContent.Keys(keyTableRows(keys))
                } else {
                    CommandListContent.Commands(rows, active)
                },
                width = commandListWidth(with(density) { fieldWidthPx.toDp() }),
                onActive = { activeRow = it },
                onRun = run,
            )
        }
    }
}

/** Asks for focus and does nothing if the field has left the screen in the meantime. */
private fun requestFocusQuietly(requester: FocusRequester) {
    try {
        requester.requestFocus()
    } catch (_: IllegalStateException) {
        // The field is not composed: there is nothing to focus.
    }
}
