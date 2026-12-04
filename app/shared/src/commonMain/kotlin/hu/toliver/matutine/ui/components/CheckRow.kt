package hu.toliver.matutine.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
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
import hu.toliver.matutine.ui.theme.tween
import kotlin.math.floor

/*
 * The task checkbox row of the First Light design (DESIGN.md, Chips and choices > Checkbox;
 * spec section 3.4): a 22dp box, a check that draws itself over `motion.check`, and the task
 * text, which strikes through in `ink2` once it is done.
 *
 * The whole row is the checkbox: one focus stop, one name (the task text), role Checkbox.
 * Hover and press fill a 16dp-corner shape that bleeds 8dp past the text on each side, so the
 * text keeps its place in the column.
 *
 * `rowBleed` and `rowWash` are shared with the labelled switch (AppSwitch.kt) and the summary
 * row (Chips.kt): every row of the design hovers the same way.
 */

/** The checkbox is 22dp square. */
internal val CheckBoxSize: Dp = 22.dp

/** The checkbox edge is 1.5dp. */
internal val CheckBoxEdgeWidth: Dp = 1.5.dp

/** The check is drawn on a 24-unit grid scaled onto a 20dp square, centred in the box. */
private val CheckGlyphSize: Dp = 20.dp

/** The check is stroked 2dp wide with round caps. */
private val CheckStrokeWidth: Dp = 2.dp

/** The wash of a hovered row reaches 8dp past the text on each side. */
internal val RowBleed: Dp = Space.s2

/** A checkbox row is a checkbox to assistive technology. */
internal val CheckRowRole: Role = Role.Checkbox

// region Row wash and bleed

/**
 * The fill behind a row: `surf` under the pointer, `press` while pressed, nothing on touch
 * (the ripple shows there) and nothing when disabled. It keeps the `surf` hue at alpha 0 so
 * the fade never passes through grey.
 */
internal fun rowWashColor(
    colors: MatutineColors,
    enabled: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    inputKind: InputKind,
): Color {
    val none = colors.surf.copy(alpha = 0f)
    if (!enabled || inputKind != InputKind.Pointer) return none
    return when {
        pressed -> colors.press
        hovered -> colors.surf
        else -> none
    }
}

/**
 * Fills the element with the row wash over `motion.fast` while the pointer hovers or presses it.
 * The caller makes the element hoverable on [interactionSource] (`toggleable`, `clickable`).
 * Put it before `clip`, and give the element the shape through the caller's `clip` or ring.
 */
@Composable
internal fun Modifier.rowWash(shape: Shape, interactionSource: InteractionSource, enabled: Boolean = true): Modifier {
    val inputKind = LocalInputKind.current
    val colors = MatutineTheme.colors
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val wash = animateColorAsState(
        targetValue = rowWashColor(colors, enabled, hovered, pressed, inputKind),
        animationSpec = tween(MatutineMotion.fast),
        label = "rowWash",
    )
    return this.drawBehind {
        val color = wash.value
        if (color.alpha > 0f) drawOutline(shape.createOutline(size, layoutDirection, this), color)
    }
}

/** The constraints a bleeding row measures its child with: [bleedPx] wider on each side. */
internal fun bleedConstraints(constraints: Constraints, bleedPx: Int): Constraints = constraints.copy(
    minWidth = if (constraints.minWidth > 0) constraints.minWidth + 2 * bleedPx else 0,
    maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + 2 * bleedPx else constraints.maxWidth,
)

/** The width a bleeding row reports: its child's width without the two bleeds. */
internal fun bleedLayoutWidth(childWidth: Int, bleedPx: Int): Int = (childWidth - 2 * bleedPx).coerceAtLeast(0)

/**
 * Lets the element reach [bleed] past the layout width on each side while the layout itself
 * keeps its width, so a row's text lines up with the column and its hover wash and focus ring
 * reach 8dp beyond it. The element pads its own content by [bleed] on both sides.
 */
internal fun Modifier.rowBleed(bleed: Dp): Modifier = this.layout { measurable, constraints ->
    val bleedPx = bleed.roundToPx()
    val placeable = measurable.measure(bleedConstraints(constraints, bleedPx))
    layout(bleedLayoutWidth(placeable.width, bleedPx), placeable.height) {
        placeable.place(-bleedPx, 0)
    }
}

// endregion

// region Looks

/** The box of a checkbox in one state. Alpha 0 in [fill] means no fill. */
internal data class CheckBoxLook(val fill: Color, val edge: Color, val glyph: Color)

/**
 * The look of the 22dp box. Unchecked: no fill and a `border` edge, which turns `ink2` under
 * the pointer. Checked: an `ink` fill with a `bg` check. Disabled: a `rule` edge, and a checked
 * box fills `ink2` so it still reads as checked.
 */
internal fun checkBoxLook(colors: MatutineColors, checked: Boolean, enabled: Boolean, hovered: Boolean): CheckBoxLook {
    val none = colors.ink.copy(alpha = 0f)
    return when {
        !enabled && checked -> CheckBoxLook(colors.ink2, colors.ink2, colors.bg)
        !enabled -> CheckBoxLook(none, colors.rule, colors.bg)
        checked -> CheckBoxLook(colors.ink, colors.ink, colors.bg)
        hovered -> CheckBoxLook(none, colors.ink2, colors.bg)
        else -> CheckBoxLook(none, colors.border, colors.bg)
    }
}

/** A done task is struck through in `ink2`; an open one is `ink`. A disabled row is `ink2` too. */
internal fun checkRowTextColor(colors: MatutineColors, checked: Boolean, enabled: Boolean): Color =
    if (checked || !enabled) colors.ink2 else colors.ink

/** Only a done task is struck through. The strike is drawn by the row, not by `TextDecoration`. */
internal fun checkRowIsStruck(checked: Boolean): Boolean = checked

/** The strike is 1dp thick, in the colour of the text it crosses. */
internal val CheckRowStrikeThickness: Dp = 1.dp

/** The x-height of the reading face as a share of its font size. The strike runs through its middle. */
internal const val CheckRowXHeightRatio: Float = 0.5f

/** The strike's vertical position: half an x-height above the [baseline], for a font of [fontSizePx]. */
internal fun checkRowStrikeY(baseline: Float, fontSizePx: Float): Float =
    baseline - fontSizePx * CheckRowXHeightRatio / 2f

/** The check is fully drawn when checked and not drawn at all when not. */
internal fun checkDrawTarget(checked: Boolean): Float = if (checked) 1f else 0f

/** A row is as high as a control: 48dp on touch, 40dp with a pointer. */
internal fun checkRowMinHeight(inputKind: InputKind): Dp = controlHeight(inputKind)

/**
 * The three points of the check in a square of side [box], from its short stroke to its long
 * one. They are the points of the Check icon (4,12), (9,17) and (20,6) on its 24-unit grid,
 * scaled to [box] and centred in it.
 */
internal fun checkGlyphPoints(box: Float): List<Offset> {
    val unit = box / CheckGrid
    // The icon spans x 4..20 and y 6..17 of the grid; centring that span centres the glyph.
    val dx = (CheckGrid - (CheckRight + CheckLeft)) / 2f
    val dy = (CheckGrid - (CheckBottom + CheckTop)) / 2f
    return listOf(
        Offset((CheckLeft + dx) * unit, (CheckMidY + dy) * unit),
        Offset((CheckMidX + dx) * unit, (CheckBottom + dy) * unit),
        Offset((CheckRight + dx) * unit, (CheckTop + dy) * unit),
    )
}

private const val CheckGrid = 24f
private const val CheckLeft = 4f
private const val CheckMidX = 9f
private const val CheckRight = 20f
private const val CheckTop = 6f
private const val CheckMidY = 12f
private const val CheckBottom = 17f

// endregion

/**
 * A task row: a checkbox and its text. The whole row toggles. Checking draws the check over
 * `motion.check` (it appears at once under reduced motion) and strikes the text through in
 * `ink2`. [text] is the row's name for assistive technology, so it must not be blank.
 */
@Composable
fun CheckRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.md
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val look = checkBoxLook(colors, checked, enabled, hovered && inputKind == InputKind.Pointer)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .rowBleed(RowBleed)
            .heightIn(min = checkRowMinHeight(inputKind))
            .focusRing(shape)
            .rowWash(shape, interactionSource, enabled)
            .clip(shape)
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                enabled = enabled,
                role = CheckRowRole,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = RowBleed, vertical = Space.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckBox(look, checked)
        Spacer(Modifier.width(Space.s3))
        // The strike is drawn here, not with TextDecoration.LineThrough: on Desktop a decoration
        // keeps the colour of the first layout, so after a Light and Dark switch it stays in the old
        // theme's ink. The line follows every line of the text, so a wrapped task is struck on each.
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        val textColor = checkRowTextColor(colors, checked, enabled)
        val struck = checkRowIsStruck(checked)
        Text(
            text = text,
            style = type.reading,
            color = textColor,
            onTextLayout = { layout = it },
            modifier = Modifier
                .weight(1f)
                .drawBehind {
                    val result = layout ?: return@drawBehind
                    if (!struck) return@drawBehind
                    val fontSizePx = type.reading.fontSize.toPx()
                    val thickness = CheckRowStrikeThickness.toPx()
                    for (line in 0 until result.lineCount) {
                        // Snapped so the line fills whole pixel rows and stays crisp.
                        val y = floor(checkRowStrikeY(result.getLineBaseline(line), fontSizePx)) + thickness / 2f
                        drawLine(
                            color = textColor,
                            start = Offset(result.getLineLeft(line), y),
                            end = Offset(result.getLineRight(line), y),
                            strokeWidth = thickness,
                        )
                    }
                },
        )
    }
}

/** The 22dp box: fill and edge fade over `motion.fast`, the check draws over `motion.check`. */
@Composable
private fun CheckBox(look: CheckBoxLook, checked: Boolean) {
    val shape = MatutineShapes.xs
    val fill = animateColorAsState(look.fill, animationSpec = tween(MatutineMotion.fast), label = "checkFill")
    val edge = animateColorAsState(look.edge, animationSpec = tween(MatutineMotion.fast), label = "checkEdge")
    val progress = animateFloatAsState(
        targetValue = checkDrawTarget(checked),
        animationSpec = tween(MatutineMotion.check),
        label = "checkDraw",
    )
    Box(
        modifier = Modifier
            .size(CheckBoxSize)
            .background(fill.value, shape)
            .border(CheckBoxEdgeWidth, edge.value, shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(CheckGlyphSize)) {
            val drawn = progress.value
            if (drawn > 0f) {
                val points = checkGlyphPoints(size.minDimension)
                val full = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    lineTo(points[1].x, points[1].y)
                    lineTo(points[2].x, points[2].y)
                }
                val partial = if (drawn >= 1f) {
                    full
                } else {
                    val measure = PathMeasure().apply { setPath(full, false) }
                    Path().also { measure.getSegment(0f, measure.length * drawn, it, true) }
                }
                drawPath(
                    path = partial,
                    color = look.glyph,
                    style = Stroke(
                        width = CheckStrokeWidth.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}
