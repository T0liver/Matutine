package hu.toliver.matutine.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.minTouchTarget
import hu.toliver.matutine.ui.theme.tween

/*
 * The buttons of the First Light design (DESIGN.md, Buttons; spec section 3.3): three pill
 * buttons that differ in weight, and the round icon button. Every colour comes from the
 * theme, every height from `controlHeight()`.
 *
 * Pressed: with a pointer a button fills with `press` (the filled button mixes 24% `bg` into
 * `ink`). On touch the Android ripple shows, and the filled button still darkens, because an
 * `ink` ripple cannot show on an `ink` fill.
 */

/** Which of the three weights a button has. */
internal enum class ButtonKind { Primary, Secondary, Quiet }

/**
 * What a button is painted with in one state. [fill] and [edge] at alpha 0 mean "none"; they
 * keep the `surf` hue so a fade to a hover fill never passes through grey.
 */
internal data class ButtonLook(val fill: Color, val edge: Color, val label: Color)

/** The filled button mixes 14% `bg` into `ink` under the pointer. */
internal const val FilledHoverMix: Float = 0.14f

/** The filled button mixes 24% `bg` into `ink` while pressed. */
internal const val FilledPressedMix: Float = 0.24f

/**
 * The look of a button of [kind] (spec section 3.3, table). [hovered] counts only with a pointer.
 * [pressed] counts with a pointer, and on touch for the filled button only (the others show the
 * ripple). A disabled button never reacts.
 */
internal fun buttonLook(
    kind: ButtonKind,
    colors: MatutineColors,
    enabled: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    inputKind: InputKind,
): ButtonLook {
    val none = colors.surf.copy(alpha = 0f)
    val pointer = inputKind == InputKind.Pointer
    return when (kind) {
        ButtonKind.Primary -> when {
            !enabled -> ButtonLook(fill = colors.rule, edge = none, label = colors.ink2)
            pressed -> ButtonLook(lerp(colors.ink, colors.bg, FilledPressedMix), none, colors.bg)
            hovered && pointer -> ButtonLook(lerp(colors.ink, colors.bg, FilledHoverMix), none, colors.bg)
            else -> ButtonLook(colors.ink, none, colors.bg)
        }
        ButtonKind.Secondary -> if (!enabled) {
            ButtonLook(fill = none, edge = colors.rule, label = colors.ink2)
        } else {
            val fill = when {
                pressed && pointer -> colors.press
                hovered && pointer -> colors.surf
                else -> none
            }
            ButtonLook(fill = fill, edge = colors.border, label = colors.ink)
        }
        ButtonKind.Quiet -> if (!enabled) {
            ButtonLook(fill = none, edge = none, label = colors.ink2)
        } else {
            val fill = when {
                pressed && pointer -> colors.press
                hovered && pointer -> colors.surf
                else -> none
            }
            ButtonLook(fill = fill, edge = none, label = colors.ink)
        }
    }
}

/** The spinner's track is `rule`, but on the filled button it is the label colour at 30%, so the arc stays visible. */
internal fun spinnerTrackColor(kind: ButtonKind, colors: MatutineColors, look: ButtonLook): Color =
    if (kind == ButtonKind.Primary) look.label.copy(alpha = FilledSpinnerTrackAlpha) else colors.rule

/** The track of the spinner on the filled button. */
internal const val FilledSpinnerTrackAlpha: Float = 0.3f

/** A busy or disabled button ignores presses. */
internal fun isPressable(enabled: Boolean, busy: Boolean): Boolean = enabled && !busy

/** 16dp at the start, 12dp on the icon side, and 12dp at both sides of the quiet button. */
internal fun buttonStartPadding(kind: ButtonKind, hasLeadingSlot: Boolean): Dp = when {
    kind == ButtonKind.Quiet -> Space.s3
    hasLeadingSlot -> Space.s3
    else -> Space.s4
}

/** 16dp at the end, 12dp for the quiet button. */
internal fun buttonEndPadding(kind: ButtonKind): Dp = if (kind == ButtonKind.Quiet) Space.s3 else Space.s4

/** An icon button is a circle as high as a button: 48dp on touch, 40dp with a pointer. */
internal fun iconButtonSize(inputKind: InputKind): Dp = controlHeight(inputKind)

/** The content description of an icon button is its only name, so it is never blank. */
internal fun requireContentDescription(contentDescription: String): String {
    require(contentDescription.isNotBlank()) { "AppIconButton needs a content description" }
    return contentDescription
}

/** Icons are 20dp in buttons. */
private val ButtonIconSize: Dp = 20.dp

/** Control edges are 1dp. */
private val ButtonEdgeWidth: Dp = 1.dp

/**
 * The filled button: `ink` fill, `bg` label. Each screen has at most one (The Ink Button Rule).
 *
 * While [busy] the label and the width stay as they are, the [icon] slot shows a spinner and
 * presses are ignored. Give a button that can become busy an [icon]; without one the spinner
 * takes a slot that exists only while busy, and the width grows by that slot. [shortcut] shows
 * a keycap hint while hints are visible, and a tooltip on hover or keyboard focus.
 * [fillWidth] is for Compact footers.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
    shortcut: KeyShortcut? = null,
    fillWidth: Boolean = false,
) = ActionButton(ButtonKind.Primary, text, onClick, modifier, icon, enabled, busy, shortcut, fillWidth)

/** The line button: no fill, a 1dp `border` edge, `ink` label. Hover and press fill with `surf` and `press`. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
    shortcut: KeyShortcut? = null,
    fillWidth: Boolean = false,
) = ActionButton(ButtonKind.Secondary, text, onClick, modifier, icon, enabled, busy, shortcut, fillWidth)

/** The quiet button: no fill and no edge, `ink` label. Hover and press fill with `surf` and `press`. */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
    shortcut: KeyShortcut? = null,
    fillWidth: Boolean = false,
) = ActionButton(ButtonKind.Quiet, text, onClick, modifier, icon, enabled, busy, shortcut, fillWidth)

@Composable
private fun ActionButton(
    kind: ButtonKind,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    icon: ImageVector?,
    enabled: Boolean,
    busy: Boolean,
    shortcut: KeyShortcut?,
    fillWidth: Boolean,
) {
    val inputKind = LocalInputKind.current
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val shape = MatutineShapes.full
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val pressable = isPressable(enabled, busy)
    val look = buttonLook(kind, colors, enabled, hovered && pressable, pressed && pressable, inputKind)
    val fill = animateColorAsState(look.fill, animationSpec = tween(MatutineMotion.fast), label = "buttonFill")
    val hasLeadingSlot = icon != null || busy
    val width = if (fillWidth) Modifier.fillMaxWidth() else Modifier

    val body: @Composable (Modifier) -> Unit = { bodyModifier ->
        Row(
            modifier = bodyModifier
                .heightIn(min = controlHeight(inputKind))
                .focusRing(shape)
                .clip(shape)
                .drawBehind { drawRect(fill.value) }
                .then(if (kind == ButtonKind.Secondary) Modifier.border(ButtonEdgeWidth, look.edge, shape) else Modifier)
                .pointerHoverIcon(if (pressable) PointerIcon.Hand else PointerIcon.Default)
                .clickable(
                    interactionSource = interactionSource,
                    indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                    enabled = pressable,
                    role = Role.Button,
                    onClick = onClick,
                )
                .minTouchTarget()
                .padding(start = buttonStartPadding(kind, hasLeadingSlot), end = buttonEndPadding(kind)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides look.label) {
                if (hasLeadingSlot) {
                    Box(Modifier.size(ButtonIconSize), contentAlignment = Alignment.Center) {
                        if (busy) {
                            BusySpinner(Space.s4, trackColor = spinnerTrackColor(kind, colors, look))
                        } else {
                            icon?.let { Icon(it, contentDescription = null) }
                        }
                    }
                    Spacer(Modifier.width(Space.s2))
                }
                Text(
                    text = text,
                    style = if (kind == ButtonKind.Primary) type.controlStrong else type.control,
                    color = look.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (shortcut != null) {
                    KeyHint(keys = shortcut.keys, modifier = Modifier.padding(start = Space.s2))
                }
            }
        }
    }

    if (shortcut == null) {
        body(modifier.then(width))
    } else {
        ShortcutTooltip(shortcut, modifier.then(width)) { body(width) }
    }
}

/**
 * A round button with an icon and no text: 48dp on touch, 40dp with a pointer, a 20dp icon in
 * `ink`, `surf` on hover and `press` while pressed. [contentDescription] is its name and must
 * not be blank. [outlined] adds the 1dp `border` edge (the add field's `+` button).
 */
@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shortcut: KeyShortcut? = null,
    outlined: Boolean = false,
) {
    val description = requireContentDescription(contentDescription)
    val inputKind = LocalInputKind.current
    val colors = MatutineTheme.colors
    val shape = MatutineShapes.full
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val kind = if (outlined) ButtonKind.Secondary else ButtonKind.Quiet
    val look = buttonLook(kind, colors, enabled, hovered && enabled, pressed && enabled, inputKind)
    val fill = animateColorAsState(look.fill, animationSpec = tween(MatutineMotion.fast), label = "iconButtonFill")

    val body: @Composable (Modifier) -> Unit = { bodyModifier ->
        Box(
            modifier = bodyModifier
                .size(iconButtonSize(inputKind))
                .focusRing(shape)
                .clip(shape)
                .drawBehind { drawRect(fill.value) }
                .then(if (outlined) Modifier.border(ButtonEdgeWidth, look.edge, shape) else Modifier)
                .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
                .clickable(
                    interactionSource = interactionSource,
                    indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .minTouchTarget()
                .semantics { this.contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonIconSize),
                tint = look.label,
            )
        }
    }

    if (shortcut == null) {
        body(modifier)
    } else {
        ShortcutTooltip(shortcut, modifier) { body(Modifier) }
    }
}
