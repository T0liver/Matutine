package hu.toliver.matutine.ui.components.shell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import hu.toliver.matutine.ui.components.KeyHint
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.pop
import hu.toliver.matutine.ui.theme.tween

/*
 * The command list (DESIGN.md, Containers > Popovers; spec section 3.6): the popover under the
 * command field. It shows up to six commands, or, after `?`, the key table of the screen. It
 * runs actions; it never searches the edition.
 *
 * `pop` fill, 20dp corners, `elevation.pop`, 6dp padding, no border. Rows are 44dp, with 12dp
 * corners, a 20dp icon, the label and the keycaps at the end. The active row sits on a `glide`
 * wash that glides from row to row.
 */

/** The list shows at most six commands. */
internal const val CommandListMaxRows: Int = 6

/** The key table scrolls beyond ten rows. */
internal const val KeyTableMaxRows: Int = 10

/** The list is as wide as the field, and never narrower than 380dp. */
internal val CommandListMinWidth: Dp = 380.dp

/** The list holds its rows 6dp from its edge. */
internal val CommandListPadding: Dp = 6.dp

/** The list opens 4dp below the field. */
internal val CommandListGap: Dp = Space.s1

/** The popup window keeps this much room around the list, so the shadow is not cut off at the window's edge. */
internal val CommandListShadowRoom: Dp = 24.dp

/** The entrance rises 4dp. */
private val CommandListRise: Dp = 4.dp

/** The node that announces the active row has a size, so assistive technology does not drop it. */
private val CommandListAnnouncerSize: Dp = 1.dp

/** One command or key row: 44dp with a pointer, 48dp on touch, like a menu item. */
internal fun commandRowHeight(inputKind: InputKind): Dp = moreMenuItemHeight(inputKind)

/** The width of the list under a field of [fieldWidth]. */
internal fun commandListWidth(fieldWidth: Dp): Dp = maxOf(fieldWidth, CommandListMinWidth)

/** One line of the key table: what a key does, and the key. */
internal data class KeyRow(val label: String, val shortcut: KeyShortcut)

/**
 * The key table of a screen: the keys of the shell (the command field and this table), then the
 * enabled [keys] of the screen. A key that does nothing right now is left out. Keys that share a
 * label (J and K, "Next or previous story") are one row with their keycaps side by side.
 */
internal fun keyTableRows(keys: List<KeyBinding>): List<KeyRow> {
    val screenRows = ArrayList<KeyRow>()
    keys.filter { it.enabled }.forEach { binding ->
        val at = screenRows.indexOfFirst { it.label == binding.label }
        if (at < 0) {
            screenRows += KeyRow(binding.label, binding.shortcut)
        } else {
            val first = screenRows[at].shortcut
            screenRows[at] = KeyRow(binding.label, first.copy(label = first.label + " " + binding.shortcut.label))
        }
    }
    return listOf(
        KeyRow("Type a command", CommandShortcut),
        KeyRow("Show every key", KeysShortcut),
    ) + screenRows
}

/** What assistive technology reads for a row: the label, then the shortcut. */
internal fun commandDescription(label: String, shortcut: KeyShortcut?): String =
    if (shortcut == null) label else "$label, ${shortcut.label}"

/** The row after [current] moving by [delta] (1 or -1), wrapping round the ends. With no rows, 0. */
internal fun nextActiveRow(current: Int, count: Int, delta: Int): Int =
    if (count <= 0) 0 else ((current + delta) % count + count) % count

/** A row index kept inside the rows there are. */
internal fun clampActiveRow(index: Int, count: Int): Int = index.coerceIn(0, (count - 1).coerceAtLeast(0))

/**
 * Where the list's popup window goes: its list [gapPx] below [anchor] (the field), left edges
 * level, shifted left if it would run past the window's right edge. The window is [roomPx]
 * larger than the list on every side.
 */
internal fun commandListPosition(
    anchor: IntRect,
    window: IntSize,
    popup: IntSize,
    gapPx: Int,
    roomPx: Int,
): IntOffset {
    val listWidth = popup.width - roomPx * 2
    val left = anchor.left.coerceAtMost(window.width - listWidth).coerceAtLeast(0)
    return IntOffset(left - roomPx, anchor.bottom + gapPx - roomPx)
}

private class CommandListPositionProvider(private val gapPx: Int, private val roomPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = commandListPosition(anchorBounds, windowSize, popupContentSize, gapPx, roomPx)
}

/** What the list shows. */
internal sealed interface CommandListContent {
    /** The commands for the query, with the row at [active] washed. */
    data class Commands(val commands: List<Command>, val active: Int) : CommandListContent

    /** The key table, after `?`. */
    data class Keys(val rows: List<KeyRow>) : CommandListContent
}

/**
 * The list, as a popup under its anchor. [onActive] is called when the pointer enters a row,
 * [onRun] when a row is clicked. The rows cannot take focus: the field keeps it, so typing goes on.
 * The active row's label is announced politely.
 */
@Composable
internal fun CommandList(
    content: CommandListContent,
    width: Dp,
    onActive: (Int) -> Unit,
    onRun: (Command) -> Unit,
) {
    val colors = MatutineTheme.colors
    val density = LocalDensity.current
    val gapPx = with(density) { CommandListGap.roundToPx() }
    val roomPx = with(density) { CommandListShadowRoom.roundToPx() }
    val provider = remember(gapPx, roomPx) { CommandListPositionProvider(gapPx, roomPx) }
    val entrance = remember { Animatable(0f) }
    val entranceSpec = tween<Float>(MatutineMotion.standard)
    val risePx = with(density) { CommandListRise.toPx() }
    LaunchedEffect(Unit) { entrance.animateTo(1f, entranceSpec) }

    Popup(
        popupPositionProvider = provider,
        properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
    ) {
        Box(modifier = Modifier.padding(CommandListShadowRoom)) {
            Column(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = entrance.value
                        translationY = (1f - entrance.value) * risePx
                    }
                    .width(width)
                    .pop(MatutineShapes.lg, colors.shade)
                    .background(colors.pop, MatutineShapes.lg)
                    .padding(CommandListPadding),
            ) {
                when (content) {
                    is CommandListContent.Commands -> CommandRows(content, onActive, onRun)
                    is CommandListContent.Keys -> KeyTable(content.rows)
                }
            }
        }
    }
}

@Composable
private fun CommandRows(content: CommandListContent.Commands, onActive: (Int) -> Unit, onRun: (Command) -> Unit) {
    val colors = MatutineTheme.colors
    val rowHeight = commandRowHeight(LocalInputKind.current)
    val commands = content.commands
    if (commands.isEmpty()) return
    val washOffset by animateDpAsState(
        targetValue = rowHeight * clampActiveRow(content.active, commands.size),
        animationSpec = tween(MatutineMotion.glide),
        label = "commandWash",
    )
    val active = commands.getOrNull(content.active)
    val currentOnActive by rememberUpdatedState(onActive)

    Box(modifier = Modifier.fillMaxWidth()) {
        // The wash is one shape that slides from row to row; the rows above it carry no fill.
        Box(
            modifier = Modifier
                .offset { IntOffset(0, washOffset.roundToPx()) }
                .fillMaxWidth()
                .height(rowHeight)
                .background(colors.glide, MatutineShapes.sm),
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            commands.forEachIndexed { index, command ->
                CommandRow(
                    command = command,
                    height = rowHeight,
                    onHover = { currentOnActive(index) },
                    onRun = { onRun(command) },
                )
            }
        }
    }
    // The active row is read out as it changes: Compose has no combo-box role to do it.
    Box(
        modifier = Modifier
            .size(CommandListAnnouncerSize)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = active?.let { commandDescription(it.label, it.shortcut) }.orEmpty()
            },
    )
}

@Composable
private fun CommandRow(command: Command, height: Dp, onHover: () -> Unit, onRun: () -> Unit) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val currentOnHover by rememberUpdatedState(onHover)
    LaunchedEffect(hovered) { if (hovered) currentOnHover() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(MatutineShapes.sm)
            .pointerHoverIcon(PointerIcon.Hand)
            // The field keeps focus while a row is clicked, so the list does not close under the pointer.
            .focusProperties { canFocus = false }
            .clickable(
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = Role.Button,
                onClick = onRun,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = commandDescription(command.label, command.shortcut)
            }
            .padding(horizontal = Space.s3),
        horizontalArrangement = Arrangement.spacedBy(Space.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = command.icon,
            contentDescription = null,
            modifier = Modifier.size(MoreIconSize),
            tint = colors.ink,
        )
        Text(
            text = command.label,
            style = MatutineTheme.type.control,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (command.shortcut != null) {
            KeyHint(keys = command.shortcut.keys, alwaysVisible = true)
        }
    }
}

/** "Keys", then one row per key. The rows do nothing when pressed: it is a reference. */
@Composable
private fun KeyTable(rows: List<KeyRow>) {
    val colors = MatutineTheme.colors
    val rowHeight = commandRowHeight(LocalInputKind.current)
    Text(
        text = "Keys",
        style = MatutineTheme.type.sub,
        color = colors.ink,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Space.s3, end = Space.s3, top = Space.s3, bottom = Space.s1)
            .semantics { heading() },
    )
    Column(
        modifier = Modifier
            .heightIn(max = rowHeight * KeyTableMaxRows)
            .verticalScroll(rememberScrollState()),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .semantics(mergeDescendants = true) {
                        contentDescription = commandDescription(row.label, row.shortcut)
                    }
                    .padding(horizontal = Space.s3),
                horizontalArrangement = Arrangement.spacedBy(Space.s3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = row.label,
                    style = MatutineTheme.type.control,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                KeyHint(keys = row.shortcut.keys, alwaysVisible = true)
            }
        }
    }
}
