package hu.toliver.matutine.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.tween

/*
 * The switch of the First Light design (DESIGN.md, Chips and choices > Switch; spec section
 * 3.4): a 44 x 26dp track with a 1.5dp `border` edge and `field` fill, and an 18dp thumb in
 * `border`. On, the track fills `ink` and the thumb turns `bg` and slides across over 200ms
 * (`motion.standard`; it jumps under reduced motion).
 *
 * With a label the whole row is the switch, like a task row: one focus stop, role Switch, the
 * label in `control` at the start and the switch at the end.
 */

/** The track is 44dp wide. */
internal val SwitchTrackWidth: Dp = 44.dp

/** The track is 26dp high. */
internal val SwitchTrackHeight: Dp = 26.dp

/** The thumb is an 18dp circle. */
internal val SwitchThumbSize: Dp = 18.dp

/** The track edge is 1.5dp. */
internal val SwitchEdgeWidth: Dp = 1.5.dp

/** A switch is a switch to assistive technology. */
internal val SwitchRole: Role = Role.Switch

/** How the track and thumb are painted in one state. */
internal data class SwitchLook(val fill: Color, val edge: Color, val thumb: Color)

/**
 * The look of the switch. Off: a `field` track with a `border` edge and thumb, both `ink2`
 * under the pointer, and a `press` fill while pressed. On: an `ink` track with a `bg` thumb,
 * mixed toward `bg` by 14% under the pointer and 24% while pressed, like the filled button; the
 * edge takes the track colour. Disabled: off keeps `field` with a `rule` edge and thumb; on is
 * an `ink2` track, so it still reads as on. Hover and press count only with a pointer.
 */
internal fun switchLook(
    colors: MatutineColors,
    checked: Boolean,
    enabled: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    inputKind: InputKind,
): SwitchLook {
    val pointer = inputKind == InputKind.Pointer
    return when {
        !enabled && checked -> SwitchLook(colors.ink2, colors.ink2, colors.bg)
        !enabled -> SwitchLook(colors.field, colors.rule, colors.rule)
        checked -> {
            val fill = when {
                pressed && pointer -> lerp(colors.ink, colors.bg, FilledPressedMix)
                hovered && pointer -> lerp(colors.ink, colors.bg, FilledHoverMix)
                else -> colors.ink
            }
            SwitchLook(fill, fill, colors.bg)
        }
        pressed && pointer -> SwitchLook(colors.press, colors.ink2, colors.ink2)
        hovered && pointer -> SwitchLook(colors.field, colors.ink2, colors.ink2)
        else -> SwitchLook(colors.field, colors.border, colors.border)
    }
}

/** The gap between the thumb and the track's edge: the thumb is centred on the track's height. */
internal fun switchThumbInset(): Dp = (SwitchTrackHeight - SwitchThumbSize) / 2

/** Where the thumb's start edge sits in the track: at the inset when off, at the far end when on. */
internal fun switchThumbOffset(checked: Boolean): Dp =
    if (checked) SwitchTrackWidth - SwitchThumbSize - switchThumbInset() else switchThumbInset()

/** A labelled switch row is as high as a control: 48dp on touch, 40dp with a pointer. */
internal fun switchRowMinHeight(inputKind: InputKind): Dp = controlHeight(inputKind)

/**
 * A switch. With a [label] the whole row toggles: the label sits at the start in `control` and
 * the switch at the end, and the label is the switch's name. Without one the 44 x 26dp track is
 * the control and the caller names it (for example with a label of its own beside it).
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val look = switchLook(colors, checked, enabled, hovered && enabled, pressed && enabled, inputKind)
    val indication = if (inputKind == InputKind.Touch) LocalIndication.current else null
    val cursor = if (enabled) PointerIcon.Hand else PointerIcon.Default

    if (label == null) {
        val shape = MatutineShapes.full
        SwitchTrack(
            look = look,
            checked = checked,
            modifier = modifier
                .focusRing(shape)
                .clip(shape)
                .pointerHoverIcon(cursor)
                .toggleable(
                    value = checked,
                    interactionSource = interactionSource,
                    indication = indication,
                    enabled = enabled,
                    role = SwitchRole,
                    onValueChange = onCheckedChange,
                ),
        )
    } else {
        val shape = MatutineShapes.md
        Row(
            modifier = modifier
                .fillMaxWidth()
                .rowBleed(RowBleed)
                .heightIn(min = switchRowMinHeight(inputKind))
                .focusRing(shape)
                .rowWash(shape, interactionSource, enabled)
                .clip(shape)
                .pointerHoverIcon(cursor)
                .toggleable(
                    value = checked,
                    interactionSource = interactionSource,
                    indication = indication,
                    enabled = enabled,
                    role = SwitchRole,
                    onValueChange = onCheckedChange,
                )
                .padding(horizontal = RowBleed, vertical = Space.s1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MatutineTheme.type.control,
                color = if (enabled) colors.ink else colors.ink2,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(Space.s3))
            SwitchTrack(look = look, checked = checked, modifier = Modifier)
        }
    }
}

/** The track and thumb. Colours fade and the thumb slides over `motion.standard`. */
@Composable
private fun SwitchTrack(look: SwitchLook, checked: Boolean, modifier: Modifier) {
    val shape = MatutineShapes.full
    val fill = animateColorAsState(look.fill, animationSpec = tween(MatutineMotion.standard), label = "switchFill")
    val edge = animateColorAsState(look.edge, animationSpec = tween(MatutineMotion.standard), label = "switchEdge")
    val thumb = animateColorAsState(look.thumb, animationSpec = tween(MatutineMotion.standard), label = "switchThumb")
    val thumbOffset = animateDpAsState(
        targetValue = switchThumbOffset(checked),
        animationSpec = tween(MatutineMotion.standard),
        label = "switchSlide",
    )
    Box(
        modifier = modifier
            .size(SwitchTrackWidth, SwitchTrackHeight)
            .clip(shape)
            .background(fill.value, shape)
            .border(SwitchEdgeWidth, edge.value, shape),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(thumbOffset.value.roundToPx(), 0) }
                .size(SwitchThumbSize)
                .background(thumb.value, CircleShape),
        )
    }
}
