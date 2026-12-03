package hu.toliver.matutine.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.minTouchTarget
import hu.toliver.matutine.ui.theme.tween

/*
 * The chips of the First Light design (DESIGN.md, Chips and choices; spec section 3.4):
 * the topic chip that toggles, the own-topic chip that removes, the small summary chip, and
 * the summary row that opens a whole list.
 *
 * A selected chip carries a check glyph as well as a fill, so colour is never the only cue.
 */

/** A toggle chip is a checkbox to assistive technology. */
internal val ToggleChipRole: Role = Role.Checkbox

/** The plus and check icons inside a toggle chip are 16dp. */
private val ChipIconSize: Dp = 16.dp

/** The close icon inside a removable chip is 16dp. */
private val RemoveIconSize: Dp = 16.dp

/** Control edges are 1dp. */
private val ChipEdgeWidth: Dp = 1.dp

/** A summary chip is 32dp tall. */
internal val SummaryChipHeight: Dp = 32.dp

/** The chevron at the end of a summary row is 20dp. */
private val ChevronSize: Dp = 20.dp

/** A removable chip has a 40dp round remove button on touch and a 32dp one with a pointer. */
internal fun removeButtonSize(inputKind: InputKind): Dp = when (inputKind) {
    InputKind.Touch -> 40.dp
    InputKind.Pointer -> 32.dp
}

/**
 * The room left after the remove button. On touch the button's 48dp target already holds 4dp
 * of air at its end; with a pointer the 32dp button gets that 4dp from the chip.
 */
internal fun removeButtonEndPadding(inputKind: InputKind): Dp = when (inputKind) {
    InputKind.Touch -> 0.dp
    InputKind.Pointer -> Space.s1
}

/** A chip is as high as a control: 48dp on touch, 40dp with a pointer. */
internal fun chipHeight(inputKind: InputKind): Dp = controlHeight(inputKind)

/** How a chip is painted in one state. [fill] and [edge] at alpha 0 mean "none". */
internal data class ChipLook(val fill: Color, val edge: Color, val content: Color)

/**
 * The look of a topic chip. At rest: no fill, a `border` edge, `ink` content. Selected: an `ink`
 * fill with `bg` content, mixed toward `bg` by 14% under the pointer and 24% while pressed, like
 * the filled button; the edge takes the fill so the chip keeps its size. Unselected hover fills
 * `surf` and press fills `press`, with a pointer only (touch shows the ripple).
 */
internal fun toggleChipLook(
    colors: MatutineColors,
    selected: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    inputKind: InputKind,
): ChipLook {
    val pointer = inputKind == InputKind.Pointer
    if (selected) {
        val fill = when {
            pressed -> lerp(colors.ink, colors.bg, FilledPressedMix)
            hovered && pointer -> lerp(colors.ink, colors.bg, FilledHoverMix)
            else -> colors.ink
        }
        return ChipLook(fill = fill, edge = fill, content = colors.bg)
    }
    val none = colors.surf.copy(alpha = 0f)
    val fill = when {
        pressed && pointer -> colors.press
        hovered && pointer -> colors.surf
        else -> none
    }
    return ChipLook(fill = fill, edge = colors.border, content = colors.ink)
}

/** The hover and press fill behind the remove button, on the `glide` chip. */
internal fun removeButtonFill(colors: MatutineColors, hovered: Boolean, pressed: Boolean, inputKind: InputKind): Color {
    val none = colors.press.copy(alpha = 0f)
    return if (inputKind == InputKind.Pointer && (hovered || pressed)) colors.press else none
}

/** A summary chip is `surf`; one for an own topic or a day line is `glide`. */
internal fun summaryChipFill(colors: MatutineColors, own: Boolean): Color = if (own) colors.glide else colors.surf

/** The chips a summary row draws: the first [max]. */
internal fun <T> chipSummaryVisible(chips: List<T>, max: Int): List<T> = chips.take(max.coerceAtLeast(0))

/** How many chips the summary row leaves out, for its "+n". */
internal fun chipSummaryOverflow(count: Int, max: Int): Int = (count - max.coerceAtLeast(0)).coerceAtLeast(0)

/**
 * What assistive technology reads for a summary row: [name], then every topic (not only the
 * ones drawn) or [emptyLabel].
 */
internal fun chipSummaryDescription(name: String, topics: List<String>, emptyLabel: String): String =
    if (topics.isEmpty()) "$name: $emptyLabel" else "$name: ${topics.joinToString(", ")}"

/**
 * A topic chip: a pill with a `border` edge, a plus icon and the label. Selected, it fills `ink`
 * and shows a check icon in place of the plus. [onToggle] runs on every press; the chip is a
 * checkbox to assistive technology, so it announces checked and not checked.
 */
@Composable
fun ToggleChip(
    label: String,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.full
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val look = toggleChipLook(colors, selected, hovered, pressed, inputKind)
    val fill = animateColorAsState(look.fill, animationSpec = tween(MatutineMotion.fast), label = "chipFill")
    val edge = animateColorAsState(look.edge, animationSpec = tween(MatutineMotion.fast), label = "chipEdge")

    Row(
        modifier = modifier
            .heightIn(min = chipHeight(inputKind))
            .focusRing(shape)
            .clip(shape)
            .drawBehind { drawRect(fill.value) }
            .border(ChipEdgeWidth, edge.value, shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .toggleable(
                value = selected,
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = ToggleChipRole,
                onValueChange = { onToggle() },
            )
            .padding(start = Space.s3, end = Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (selected) MatutineIcons.Check else MatutineIcons.Plus,
            contentDescription = null,
            modifier = Modifier.size(ChipIconSize),
            tint = look.content,
        )
        Spacer(Modifier.width(Space.s1))
        Text(
            text = label,
            style = type.control,
            color = look.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * An own-topic chip: a pill on `glide` with no edge, the label, and a round remove button
 * (40dp on touch with a 48dp target, 32dp with a pointer). [removeContentDescription] is the
 * button's name and must not be blank, for example "Remove Rust".
 */
@Composable
fun RemovableChip(
    label: String,
    onRemove: () -> Unit,
    removeContentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    val description = requireContentDescription(removeContentDescription)
    Row(
        modifier = modifier
            .heightIn(min = chipHeight(inputKind))
            .background(summaryChipFill(colors, own = true), MatutineShapes.full)
            .padding(start = Space.s4, end = removeButtonEndPadding(inputKind)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = type.control,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(Space.s1))
        RemoveButton(description, onRemove)
    }
}

@Composable
private fun RemoveButton(contentDescription: String, onClick: () -> Unit) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.full
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val fill = animateColorAsState(
        targetValue = removeButtonFill(colors, hovered, pressed, inputKind),
        animationSpec = tween(MatutineMotion.fast),
        label = "removeFill",
    )
    Box(
        modifier = Modifier
            .size(removeButtonSize(inputKind))
            .focusRing(shape)
            .clip(shape)
            .drawBehind { drawRect(fill.value) }
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = Role.Button,
                onClick = onClick,
            )
            .minTouchTarget()
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MatutineIcons.Close,
            contentDescription = null,
            modifier = Modifier.size(RemoveIconSize),
            tint = colors.ink,
        )
    }
}

/**
 * A small read-only pill, 32dp tall: `surf`, or `glide` when [own] (an own topic or a day
 * line). It is decoration for what the row beside it names, so it is not a focus stop.
 */
@Composable
fun SummaryChip(label: String, own: Boolean = false) {
    val colors = MatutineTheme.colors
    Box(
        modifier = Modifier
            .height(SummaryChipHeight)
            .background(summaryChipFill(colors, own), MatutineShapes.full)
            .padding(horizontal = Space.s3),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MatutineTheme.type.meta,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A full-width row button that summarises a list: up to [max] summary chips (a pair is the label
 * and whether it is an own topic), then "+n" for the rest, then a chevron. With no chips it shows
 * [emptyLabel] as a chip. The row is one focus stop; assistive technology reads [contentDescription]
 * (the row's name) followed by every topic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipSummaryRow(
    chips: List<Pair<String, Boolean>>,
    emptyLabel: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    max: Int = 6,
) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.md
    val interactionSource = remember { MutableInteractionSource() }
    val description = chipSummaryDescription(contentDescription, chips.map { it.first }, emptyLabel)
    val overflow = chipSummaryOverflow(chips.size, max)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .rowBleed(RowBleed)
            .heightIn(min = controlHeight(inputKind))
            .focusRing(shape)
            .rowWash(shape, interactionSource)
            .clip(shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = Role.Button,
                onClick = onClick,
            )
            .clearAndSetSemantics { this.contentDescription = description }
            .padding(horizontal = RowBleed, vertical = Space.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Space.s2),
            verticalArrangement = Arrangement.spacedBy(Space.s2),
        ) {
            if (chips.isEmpty()) {
                SummaryChip(emptyLabel)
            } else {
                chipSummaryVisible(chips, max).forEach { (label, own) -> SummaryChip(label, own) }
                if (overflow > 0) SummaryChip("+$overflow")
            }
        }
        Spacer(Modifier.width(Space.s2))
        Icon(
            imageVector = MatutineIcons.Chevron,
            contentDescription = null,
            modifier = Modifier.size(ChevronSize),
            tint = colors.ink2,
        )
    }
}
