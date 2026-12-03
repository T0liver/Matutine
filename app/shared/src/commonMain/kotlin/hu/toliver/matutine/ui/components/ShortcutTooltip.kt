package hu.toliver.matutine.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import kotlinx.coroutines.delay

/*
 * The shortcut tooltip (spec section 3.3): "Press" and the keycaps, above a control, after
 * 400ms of hover or at once on keyboard focus. Pointer only.
 *
 * Decision (Story 1.10): a `Popup`, not Material 3 `TooltipBox`. On 1.12.0-alpha03 `TooltipBox`
 * takes no delay (its signature is the position provider, the tooltip, a `TooltipState` with
 * `isPersistent` and a mutex, and a few flags), so the hover delay cannot be set to 400ms, and
 * it adds long-press behaviour on touch that the spec rules out. A `Popup` gives the exact delay,
 * the keyboard-focus trigger and the Escape, press and exit rules with a few lines.
 */

/** The tooltip waits 400ms of hover before it shows. */
internal const val ShortcutTooltipDelayMillis: Long = 400L

/**
 * Whether the tooltip is up. Hover shows it once the delay has passed, keyboard focus shows it
 * at once, and a press or Escape hides it until the hover or the focus changes.
 */
internal fun shouldShowShortcutTooltip(
    hoverDelayElapsed: Boolean,
    keyboardFocus: Boolean,
    dismissed: Boolean,
): Boolean = (hoverDelayElapsed || keyboardFocus) && !dismissed

/**
 * Where the tooltip sits: centred above the control, [gapPx] clear of it, kept inside the
 * window. When there is no room above, it goes below.
 */
internal fun tooltipPosition(
    anchor: IntRect,
    windowSize: IntSize,
    popupSize: IntSize,
    gapPx: Int,
): IntOffset {
    val x = (anchor.center.x - popupSize.width / 2)
        .coerceAtMost(windowSize.width - popupSize.width)
        .coerceAtLeast(0)
    val above = anchor.top - gapPx - popupSize.height
    val y = if (above >= 0) above else anchor.bottom + gapPx
    return IntOffset(x, y)
}

private class ShortcutTooltipPositionProvider(private val gapPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = tooltipPosition(anchorBounds, windowSize, popupContentSize, gapPx)
}

/**
 * Shows "Press" and the keycaps of [shortcut] above [content] after 400ms of pointer hover, or
 * at once when [content] takes keyboard focus. It hides when the pointer leaves, on a press and
 * on Escape. It does nothing on touch. [modifier] sizes and places the wrapper, so a caller's
 * `weight` or `fillMaxWidth` goes here and not on [content].
 */
@Composable
fun ShortcutTooltip(
    shortcut: KeyShortcut,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (LocalInputKind.current != InputKind.Pointer) {
        Box(modifier) { content() }
        return
    }
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    var hoverDelayElapsed by remember { mutableStateOf(false) }
    // A press or Escape hides the tooltip until the pointer enters again or the focus is lost.
    // A press also moves focus to the control, so gaining focus must not bring the tooltip back.
    var dismissed by remember { mutableStateOf(false) }
    LaunchedEffect(hovered) { dismissed = false }
    LaunchedEffect(focused) { if (!focused) dismissed = false }

    LaunchedEffect(hovered) {
        if (hovered) {
            delay(ShortcutTooltipDelayMillis)
            hoverDelayElapsed = true
        } else {
            hoverDelayElapsed = false
        }
    }

    val keyboardFocus = focused && LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val visible = shouldShowShortcutTooltip(hoverDelayElapsed, keyboardFocus, dismissed)
    val gapPx = with(LocalDensity.current) { Space.s2.roundToPx() }
    val positionProvider = remember(gapPx) { ShortcutTooltipPositionProvider(gapPx) }

    Box(
        modifier = modifier
            .hoverable(hoverSource)
            .onFocusChanged { focused = it.hasFocus }
            .onPreviewKeyEvent { event ->
                if (visible && event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                    dismissed = true
                    true
                } else {
                    false
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) dismissed = true
                    }
                }
            },
    ) {
        content()
        if (visible) {
            Popup(
                popupPositionProvider = positionProvider,
                properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
            ) {
                TooltipSurface(shortcut)
            }
        }
    }
}

@Composable
private fun TooltipSurface(shortcut: KeyShortcut) {
    val colors = MatutineTheme.colors
    Row(
        modifier = Modifier
            .background(colors.ink, MatutineShapes.sm)
            .padding(horizontal = TooltipPaddingSides, vertical = TooltipPaddingVertical),
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "Press", style = MatutineTheme.type.key, color = colors.bg)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s1), verticalAlignment = Alignment.CenterVertically) {
            // `ink2` caps with `bg` labels: 6.77:1 in light, 9.16:1 in dark.
            shortcut.keys.forEach { KeyCap(label = it, container = colors.ink2, content = colors.bg) }
        }
    }
}

/** 10dp at the sides of the tooltip, 6dp above and below. */
private val TooltipPaddingSides: Dp = 10.dp
private val TooltipPaddingVertical: Dp = 6.dp
