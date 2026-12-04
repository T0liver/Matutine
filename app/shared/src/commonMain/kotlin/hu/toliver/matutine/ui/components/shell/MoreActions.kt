package hu.toliver.matutine.ui.components.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.AppIconButton
import hu.toliver.matutine.ui.components.BusySpinner
import hu.toliver.matutine.ui.components.KeyHint
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.isPressable
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.LocalWidthClass
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.PopElevation
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.tween
import kotlinx.coroutines.launch

/*
 * The More button of the First Light design (DESIGN.md, Navigation chrome and Containers; spec
 * section 3.6): one button that opens the secondary actions of a screen. There is no bottom
 * navigation bar at any width (D1), so on a phone the actions open in a bottom sheet, in reach
 * of the thumb, and on a wider window in a menu anchored to the button.
 *
 * Screens say which actions they have; this file adds none (D2). With no actions the button is
 * not drawn at all.
 */

/**
 * One secondary action. [busy] shows a spinner in place of the [icon] and ignores presses, the
 * way a busy button does. [shortcut] shows its keycaps at the end of the row while key hints are
 * visible.
 */
data class MenuAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val busy: Boolean = false,
    val shortcut: KeyShortcut? = null,
)

/** What a More button opens. */
internal enum class MoreSurface {
    /** Compact: a Material 3 `ModalBottomSheet`. */
    Sheet,

    /** Medium and Expanded: a Material 3 `DropdownMenu` anchored to the button. */
    Menu,
}

/**
 * Compact opens a sheet; Medium opens a menu. Expanded puts the actions in the bar and does not
 * use More, but a screen that still draws one gets the menu, never a sheet on a wide window.
 */
internal fun moreSurfaceFor(widthClass: WidthClass): MoreSurface = when (widthClass) {
    WidthClass.Compact -> MoreSurface.Sheet
    WidthClass.Medium, WidthClass.Expanded -> MoreSurface.Menu
}

/** The More button is hidden when there is nothing to put behind it (D2). */
internal fun moreActionsShown(actions: List<MenuAction>): Boolean = actions.isNotEmpty()

/** A row of the bottom sheet is at least 56dp high. */
internal val MoreSheetRowHeight: Dp = 56.dp

/** An item of the menu is 44dp high with a pointer and 48dp on touch. */
internal fun moreMenuItemHeight(inputKind: InputKind): Dp = when (inputKind) {
    InputKind.Touch -> 48.dp
    InputKind.Pointer -> 44.dp
}

/** The icon in a row is 20dp. */
internal val MoreIconSize: Dp = 20.dp

/** The handle of the sheet is 32dp wide and 4dp high. */
internal val MoreHandleWidth: Dp = 32.dp
internal val MoreHandleHeight: Dp = 4.dp

/** The menu holds its items 6dp from its edge. */
internal val MoreMenuPadding: Dp = 6.dp

/** The menu opens 4dp below the button. */
private val MoreMenuGap: Dp = Space.s1

/**
 * The sheet's corners: 20dp at the top, square at the bottom, where it meets the edge of the
 * screen.
 */
internal fun moreSheetShape(): Shape =
    MatutineShapes.lg.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)

/**
 * Whether a row shows the `glide` wash. The wash is the active item: under the pointer, with
 * keyboard focus, or pressed with a pointer. On touch the ripple answers a press instead. A busy
 * row never reacts.
 */
internal fun moreRowActive(
    pressable: Boolean,
    hovered: Boolean,
    focused: Boolean,
    pressed: Boolean,
    inputKind: InputKind,
): Boolean {
    if (!pressable) return false
    val pointer = inputKind == InputKind.Pointer
    return focused || (pointer && (hovered || pressed))
}

/** The index of the row that takes focus when the surface opens: the first one that can be pressed. */
internal fun moreFirstFocusIndex(actions: List<MenuAction>): Int? =
    actions.indexOfFirst { isPressable(enabled = true, busy = it.busy) }.takeIf { it >= 0 }

/**
 * The More button. [actions] are the screen's secondary actions; with none, nothing is drawn.
 * The button's name is [contentDescription], "More actions" by default.
 *
 * Compact opens the actions in a bottom sheet, Medium in a menu anchored to the button. Focus
 * moves to the first action when the surface opens and back to the button when it closes. A
 * choice, Escape or Back, a tap outside, or a drag on the sheet closes it.
 *
 * While it is on screen inside an [AdaptiveAppShell] it is what [ShellScope.openMore] opens.
 */
@Composable
fun MoreActions(actions: List<MenuAction>, contentDescription: String = "More actions") {
    if (!moreActionsShown(actions)) return
    MoreActionsButton(actions, contentDescription)
}

@Composable
private fun MoreActionsButton(actions: List<MenuAction>, contentDescription: String) {
    val surface = moreSurfaceFor(LocalWidthClass.current)
    var open by remember { mutableStateOf(false) }
    var hasOpened by remember { mutableStateOf(false) }
    val buttonFocus = remember { FocusRequester() }
    val handlers = LocalShellHandlers.current

    DisposableEffect(handlers) {
        val opener: () -> Unit = {
            hasOpened = true
            open = true
        }
        handlers?.openMore = opener
        onDispose {
            if (handlers?.openMore === opener) handlers.openMore = null
        }
    }

    // Focus goes back to the button once the surface has left the screen.
    LaunchedEffect(open) {
        if (!open && hasOpened) {
            withFrameNanosTwice()
            requestFocusQuietly(buttonFocus)
        }
    }

    Box {
        AppIconButton(
            icon = MatutineIcons.More,
            contentDescription = contentDescription,
            onClick = {
                hasOpened = true
                open = true
            },
            modifier = Modifier.focusRequester(buttonFocus),
        )
        when (surface) {
            MoreSurface.Menu -> ActionMenu(
                actions = actions,
                expanded = open,
                contentDescription = contentDescription,
                onClose = { open = false },
            )
            MoreSurface.Sheet -> if (open) {
                MoreSheet(
                    actions = actions,
                    contentDescription = contentDescription,
                    onClose = { open = false },
                )
            }
        }
    }
}

/** The bottom sheet of Compact. `pop` fill, 20dp top corners, a `border` handle, the `scrim` behind. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreSheet(actions: List<MenuAction>, contentDescription: String, onClose: () -> Unit) {
    val colors = MatutineTheme.colors
    // A phone's sheet has two places: closed, and open to the height of its rows.
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val firstFocus = remember { FocusRequester() }
    val focusIndex = moreFirstFocusIndex(actions)

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        shape = moreSheetShape(),
        containerColor = colors.pop,
        contentColor = colors.ink,
        tonalElevation = 0.dp,
        scrimColor = colors.scrim,
        dragHandle = { MoreSheetHandle() },
        // The rows end above the navigation bar, and the sheet itself reaches the screen's edge.
        contentWindowInsets = { WindowInsets.navigationBars },
    ) {
        LaunchedEffect(Unit) {
            withFrameNanosTwice()
            requestFocusQuietly(firstFocus)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { paneTitle = contentDescription }
                .padding(horizontal = Space.s2, vertical = Space.s1),
        ) {
            actions.forEachIndexed { index, action ->
                ActionRow(
                    action = action,
                    minHeight = MoreSheetRowHeight,
                    inset = Space.s2,
                    focusRequester = if (index == focusIndex) firstFocus else null,
                    onChoose = {
                        action.onClick()
                        // Slide the sheet away, then tell the owner it is gone.
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onClose() }
                    },
                )
            }
        }
    }
}

@Composable
private fun MoreSheetHandle() {
    Box(
        modifier = Modifier
            .padding(vertical = Space.s3)
            .size(width = MoreHandleWidth, height = MoreHandleHeight)
            .background(MatutineTheme.colors.border, MatutineShapes.full),
    )
}

/**
 * The menu of Medium, anchored to the button. `pop` fill, 20dp corners, `elevation.pop`, no
 * border. Material draws the menu's shadow itself, in its default shadow colour, not in `shade`.
 */
@Composable
private fun ActionMenu(
    actions: List<MenuAction>,
    expanded: Boolean,
    contentDescription: String,
    onClose: () -> Unit,
) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val firstFocus = remember { FocusRequester() }
    val focusIndex = moreFirstFocusIndex(actions)

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onClose,
        offset = DpOffset(0.dp, MoreMenuGap),
        shape = MatutineShapes.lg,
        containerColor = colors.pop,
        tonalElevation = 0.dp,
        shadowElevation = PopElevation,
        border = null,
    ) {
        LaunchedEffect(Unit) {
            withFrameNanosTwice()
            requestFocusQuietly(firstFocus)
        }
        // Room inside the scrolling area, so a focus ring is not cut off at the first and last item.
        Column(
            modifier = Modifier
                .semantics { paneTitle = contentDescription }
                .padding(horizontal = MoreMenuPadding, vertical = Space.s1),
        ) {
            actions.forEachIndexed { index, action ->
                ActionRow(
                    action = action,
                    minHeight = moreMenuItemHeight(inputKind),
                    inset = Space.s3,
                    focusRequester = if (index == focusIndex) firstFocus else null,
                    onChoose = {
                        onClose()
                        action.onClick()
                    },
                )
            }
        }
    }
}

/**
 * One action: a 20dp icon (a spinner while busy), the label in `control`, and the keycaps of its
 * shortcut at the end. The active row is washed in `glide`.
 */
@Composable
private fun ActionRow(
    action: MenuAction,
    minHeight: Dp,
    inset: Dp,
    focusRequester: FocusRequester?,
    onChoose: () -> Unit,
) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.sm
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val pressable = isPressable(enabled = true, busy = action.busy)
    val active = moreRowActive(pressable, hovered, focused, pressed, inputKind)
    // Fades to the same colour at zero alpha, so the blend never passes through grey.
    val wash = animateColorAsState(
        targetValue = if (active) colors.glide else colors.glide.copy(alpha = 0f),
        animationSpec = tween(MatutineMotion.fast),
        label = "moreRowWash",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .focusRing(shape)
            .clip(shape)
            .drawBehind { drawRect(wash.value) }
            .pointerHoverIcon(if (pressable) PointerIcon.Hand else PointerIcon.Default)
            .clickable(
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                enabled = pressable,
                role = Role.Button,
                onClick = onChoose,
            )
            .padding(horizontal = inset),
        horizontalArrangement = Arrangement.spacedBy(Space.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(MoreIconSize), contentAlignment = Alignment.Center) {
            if (action.busy) {
                CompositionLocalProvider(LocalContentColor provides colors.ink2) {
                    BusySpinner(Space.s4)
                }
            } else {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    modifier = Modifier.size(MoreIconSize),
                    tint = colors.ink,
                )
            }
        }
        Text(
            text = action.label,
            style = MatutineTheme.type.control,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (action.shortcut != null) {
            KeyHint(keys = action.shortcut.keys)
        }
    }
}

/** Waits for the surface to be laid out: focus cannot be asked of a row that has no place yet. */
private suspend fun withFrameNanosTwice() {
    withFrameNanos { }
    withFrameNanos { }
}

/** Asks for focus and does nothing if the target has left the screen in the meantime. */
private fun requestFocusQuietly(requester: FocusRequester) {
    try {
        requester.requestFocus()
    } catch (_: IllegalStateException) {
        // The row or the button is no longer composed: there is nothing to focus.
    }
}
