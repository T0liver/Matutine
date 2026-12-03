package hu.toliver.matutine.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.lift
import hu.toliver.matutine.ui.theme.tween

/*
 * The segmented choice of the First Light design (DESIGN.md, Chips and choices; spec section
 * 3.4): a `surf` track with 3dp of padding and pill options inside it. The chosen option is a
 * `field` pill with the small lift and an `ink` label at 600; the others are `ink2`.
 *
 * The track is a radio group and each option a radio button. With a pointer the arrow keys
 * move the choice (and focus) to the next or previous option, wrapping at the ends. Touch has
 * no arrow keys, and Tab walks the options like any controls.
 *
 * `SegmentTrack` is shared with RadioPills, which adds a radio ring to each option.
 */

/** Options are radio buttons to assistive technology. */
internal val SegmentRole: Role = Role.RadioButton

/** The track pads its options by 3dp. */
internal val SegmentTrackPadding: Dp = 3.dp

/** An option is a 36dp pill. */
private val SegmentHeight: Dp = 36.dp

/** On touch a full-width track has 44dp options. */
private val SegmentHeightTouchFill: Dp = 44.dp

/** The radio ring of a radio pill is 18dp, with a 1.5dp edge. */
internal val RadioRingSize: Dp = 18.dp

internal val RadioRingEdgeWidth: Dp = 1.5.dp

/** The dot of a selected radio pill is 9dp. */
internal val RadioDotSize: Dp = 9.dp

/**
 * The height of an option: 36dp, or 44dp when the track fills the width on touch. The 48dp
 * target comes from Compose, which widens the hit area of a pressable to its minimum touch
 * target size without changing its layout, so the track keeps its design height (confirm on
 * the emulator in the component gallery story).
 */
internal fun segmentOptionHeight(inputKind: InputKind, fillWidth: Boolean): Dp =
    if (fillWidth && inputKind == InputKind.Touch) SegmentHeightTouchFill else SegmentHeight

/** How an option is painted in one state. [fill] at alpha 0 means no fill. */
internal data class SegmentLook(val fill: Color, val label: Color, val lifted: Boolean)

/**
 * The look of an option. Selected: a `field` fill, the lift and an `ink` label. Not selected: no
 * fill and an `ink2` label, which turn `press` and `ink` under the pointer or while pressed.
 * Hover and press count only with a pointer (touch shows the ripple).
 */
internal fun segmentLook(
    colors: MatutineColors,
    selected: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    inputKind: InputKind,
): SegmentLook {
    if (selected) return SegmentLook(fill = colors.field, label = colors.ink, lifted = true)
    val active = inputKind == InputKind.Pointer && (hovered || pressed)
    return SegmentLook(
        fill = if (active) colors.press else colors.surf.copy(alpha = 0f),
        label = if (active) colors.ink else colors.ink2,
        lifted = false,
    )
}

/** An arrow key moves the choice: right and down go forward (+1), left and up go back (-1). */
internal fun arrowStep(key: Key): Int? = when (key) {
    Key.DirectionRight, Key.DirectionDown -> 1
    Key.DirectionLeft, Key.DirectionUp -> -1
    else -> null
}

/** The option an arrow key moves to from [from], wrapping at both ends. [count] must be positive. */
internal fun nextOptionIndex(count: Int, from: Int, step: Int): Int {
    require(count > 0) { "A choice needs at least one option" }
    return ((from + step) % count + count) % count
}

/**
 * A row of two or three short options, one of which is chosen. [contentDescription] names the
 * group for assistive technology. With [fillWidth] the track spans its container and the
 * options share it equally (the phone layout); otherwise the track wraps its options.
 */
@Composable
fun <T> SegmentedChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
) = SegmentTrack(
    options = options,
    selected = selected,
    onSelect = onSelect,
    groupDescription = contentDescription,
    modifier = modifier,
    fillWidth = fillWidth,
    radio = false,
)

/**
 * The track and its options. With [radio] each option starts with a radio ring (18dp, `border`)
 * and a 9dp `ink` dot when chosen.
 */
@Composable
internal fun <T> SegmentTrack(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    groupDescription: String,
    modifier: Modifier,
    fillWidth: Boolean,
    radio: Boolean,
) {
    if (options.isEmpty()) return
    val colors = MatutineTheme.colors
    val requesters = remember(options.size) { List(options.size) { FocusRequester() } }
    Row(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .background(colors.surf, MatutineShapes.full)
            .padding(SegmentTrackPadding)
            .selectableGroup()
            .semantics { contentDescription = groupDescription },
    ) {
        options.forEachIndexed { index, (value, label) ->
            SegmentOption(
                label = label,
                selected = value == selected,
                radio = radio,
                fillWidth = fillWidth,
                requester = requesters[index],
                onClick = { onSelect(value) },
                onArrow = { step ->
                    val next = nextOptionIndex(options.size, index, step)
                    requesters[next].requestFocus()
                    onSelect(options[next].first)
                },
            )
        }
    }
}

@Composable
private fun RowScope.SegmentOption(
    label: String,
    selected: Boolean,
    radio: Boolean,
    fillWidth: Boolean,
    requester: FocusRequester,
    onClick: () -> Unit,
    onArrow: (Int) -> Unit,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.full
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val look = segmentLook(colors, selected, hovered, pressed, inputKind)
    val animatedFill = animateColorAsState(look.fill, animationSpec = tween(MatutineMotion.fast), label = "segmentFill")
    // The chosen pill takes its fill at once: a fading fill would show the lift's shadow under it.
    val fill = if (look.lifted) look.fill else animatedFill.value

    Row(
        modifier = Modifier
            .then(if (fillWidth) Modifier.weight(1f) else Modifier)
            .height(segmentOptionHeight(inputKind, fillWidth))
            .focusRing(shape)
            .focusRequester(requester)
            .onKeyEvent { event ->
                val step = arrowStep(event.key)
                val plain = !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed
                if (inputKind == InputKind.Pointer && event.type == KeyEventType.KeyDown && plain && step != null) {
                    onArrow(step)
                    true
                } else {
                    false
                }
            }
            .then(if (look.lifted) Modifier.lift(shape, colors.shade) else Modifier)
            .clip(shape)
            .drawBehind { drawRect(fill) }
            .pointerHoverIcon(PointerIcon.Hand)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = SegmentRole,
                onClick = onClick,
            )
            .padding(start = if (radio) Space.s3 else Space.s4, end = Space.s4),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (radio) {
            RadioMark(selected)
            Spacer(Modifier.width(Space.s2))
        }
        // The label is laid out at 600 in both states, so choosing an option never moves its neighbours.
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = type.controlStrong,
                color = Color.Transparent,
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {},
            )
            Text(
                text = label,
                style = if (selected) type.controlStrong else type.control,
                color = look.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The radio ring, with its dot when [selected]. */
@Composable
internal fun RadioMark(selected: Boolean) {
    val colors = MatutineTheme.colors
    Box(
        modifier = Modifier
            .size(RadioRingSize)
            .border(RadioRingEdgeWidth, colors.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(Modifier.size(RadioDotSize).background(colors.ink, CircleShape))
        }
    }
}
