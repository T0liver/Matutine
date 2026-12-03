package hu.toliver.matutine.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp

/*
 * The four modifiers every interactive component shares (spec section 3.1): the reading
 * measure, the keyboard focus ring, the pointer hover tint and the minimum touch target.
 *
 * Colours come from the Frost tokens, never from a literal. Durations come from
 * [MatutineMotion].
 */

/**
 * The colours of the running theme. `MatutineTheme` (Story 1.7) provides it from the theme
 * mode; until then the default is the light palette, so the modifiers below work in a
 * preview or a test. Declared here because these modifiers are the first code to read it.
 */
val LocalMatutineColors = staticCompositionLocalOf { FrostLight }

// region Reading measure

/** Prose never runs wider than 65ch (the Measure Rule). */
const val ReadingMeasureChars: Int = 65

/**
 * The widest a run of prose may be: 65 times the advance of "0", or no limit when the
 * advance is not known yet (zero).
 */
internal fun readingMeasureWidth(zeroAdvance: Dp): Dp =
    if (zeroAdvance.value > 0f) zeroAdvance * ReadingMeasureChars else Dp.Infinity

/**
 * Caps the width at 65ch of [style]: 65 times the advance of "0" in that style, measured
 * with `rememberTextMeasurer()`. Use it on the briefing, story decks, help text and notices.
 */
@Composable
fun Modifier.readingMeasure(style: TextStyle): Modifier {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val maxWidth = remember(measurer, style, density) {
        val advance = measurer.measure(text = "0", style = style, maxLines = 1).size.width
        readingMeasureWidth(with(density) { advance.toDp() })
    }
    return this.widthIn(max = maxWidth)
}

// endregion

// region Focus ring

/** The ring is 2dp thick. */
internal val FocusRingWidth: Dp = 2.dp

/** The ring sits 2dp outside the control's shape. */
internal val FocusRingGap: Dp = 2.dp

/**
 * Grows the outline by [delta] pixels on every side. Rounded corners grow with it, so a ring
 * around a 12dp corner keeps concentric curves, and a pill stays a pill. Square corners stay
 * square. A shape that is neither a rectangle nor a rounded rectangle is returned as it is.
 */
internal fun Outline.grownBy(delta: Float): Outline = when (this) {
    is Outline.Rectangle -> Outline.Rectangle(
        Rect(rect.left - delta, rect.top - delta, rect.right + delta, rect.bottom + delta),
    )
    is Outline.Rounded -> Outline.Rounded(
        RoundRect(
            left = roundRect.left - delta,
            top = roundRect.top - delta,
            right = roundRect.right + delta,
            bottom = roundRect.bottom + delta,
            topLeftCornerRadius = roundRect.topLeftCornerRadius.grownBy(delta),
            topRightCornerRadius = roundRect.topRightCornerRadius.grownBy(delta),
            bottomRightCornerRadius = roundRect.bottomRightCornerRadius.grownBy(delta),
            bottomLeftCornerRadius = roundRect.bottomLeftCornerRadius.grownBy(delta),
        ),
    )
    is Outline.Generic -> this
}

internal fun CornerRadius.grownBy(delta: Float): CornerRadius =
    if (x <= 0f && y <= 0f) this else CornerRadius((x + delta).coerceAtLeast(0f), (y + delta).coerceAtLeast(0f))

private fun DrawScope.drawFocusRing(shape: Shape, color: Color) {
    val width = FocusRingWidth.toPx()
    // The stroke is centred on its path: its inner edge sits one gap outside the shape.
    val centre = FocusRingGap.toPx() + width / 2f
    val outline = shape.createOutline(size, layoutDirection, this).grownBy(centre)
    drawOutline(outline, color, style = Stroke(width = width))
}

/**
 * Draws the keyboard focus ring: 2dp in `sig`, 2dp outside [shape], only while the input mode
 * is keyboard, so a click or a tap never leaves a ring behind.
 *
 * Place it before the focusable modifier (`Modifier.focusRing(shape).clip(shape).clickable { }`):
 * it watches the focus of what comes after it, and draws outside its own bounds, so no
 * `clip` may come before it.
 */
@Composable
fun Modifier.focusRing(shape: Shape): Modifier {
    val color = LocalMatutineColors.current.sig
    val inputModeManager = LocalInputModeManager.current
    var focused by remember { mutableStateOf(false) }
    return this
        .onFocusChanged { focused = it.hasFocus }
        .drawWithContent {
            drawContent()
            if (focused && inputModeManager.inputMode == InputMode.Keyboard) {
                drawFocusRing(shape, color)
            }
        }
}

// endregion

// region Hover tint

/**
 * Fills [shape] with `surf` while the pointer hovers it, over `motion.fast`. Only with a
 * pointer ([InputKind.Pointer]): on touch the modifier does nothing. The caller makes the
 * element hoverable on [interactionSource], for example with `clickable(interactionSource)`.
 */
@Composable
fun Modifier.hoverTint(shape: Shape, interactionSource: InteractionSource): Modifier {
    val inputKind = LocalInputKind.current
    val surf = LocalMatutineColors.current.surf
    val hovered by interactionSource.collectIsHoveredAsState()
    // Fades to the same colour at zero alpha, not to Transparent, so the blend never greys.
    val tint = animateColorAsState(
        targetValue = if (hovered && inputKind == InputKind.Pointer) surf else surf.copy(alpha = 0f),
        animationSpec = tween(MatutineMotion.fast),
        label = "hoverTint",
    )
    return this.drawBehind {
        val color = tint.value
        if (color.alpha > 0f) drawOutline(shape.createOutline(size, layoutDirection, this), color)
    }
}

// endregion

// region Minimum touch target

/** The least a pressable element measures: 48dp on touch, no minimum with a pointer. */
internal fun minTouchTargetSize(inputKind: InputKind): Dp = when (inputKind) {
    InputKind.Touch -> controlHeight(InputKind.Touch)
    InputKind.Pointer -> 0.dp
}

/**
 * Makes the element at least 48dp wide and high on touch, with its visible mark centred in
 * that space. The 22dp checkbox and the 36dp segment keep their size and gain the room.
 * With a pointer it does nothing.
 *
 * Place it after the pressable modifier (`Modifier.clickable { }.minTouchTarget()`), so the
 * added space belongs to the target.
 */
@Composable
fun Modifier.minTouchTarget(): Modifier {
    val min = minTouchTargetSize(LocalInputKind.current)
    if (min == 0.dp) return this
    return this.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val minPx = min.roundToPx()
        val width = constraints.constrainWidth(maxOf(placeable.width, minPx))
        val height = constraints.constrainHeight(maxOf(placeable.height, minPx))
        layout(width, height) {
            placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2)
        }
    }
}

// endregion
