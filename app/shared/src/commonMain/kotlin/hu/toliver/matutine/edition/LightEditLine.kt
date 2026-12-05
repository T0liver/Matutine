package hu.toliver.matutine.edition

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.tween

/*
 * One editable line of the web paper (spec section 4.1, light edit). At rest it looks like the
 * text it is. Under the pointer it takes a `surf` tint and the text cursor, which is the only
 * hint that it can be edited. While it is edited it is a `field` box with a 1dp `ink` edge and a
 * `sig` caret. The tint and the box are drawn past the line's bounds, so the text never moves
 * and the line keeps the size it has at rest. Blur commits.
 */

/** The tint and the box reach this far past the text on every side. */
private val LightEditBleed: Dp = Space.s1

/** The edge of the editing box. */
private val LightEditEdgeWidth: Dp = 1.dp

/**
 * A multi-line editor would otherwise keep Tab inside the field. Tab and Shift+Tab leave it;
 * a single line already does.
 */
internal fun lightEditTabLeavesField(singleLine: Boolean): Boolean = !singleLine

@Composable
fun LightEditLine(
    text: String,
    style: TextStyle,
    resetKey: Any,
    onCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
    editable: Boolean = true,
    singleLine: Boolean = true,
) {
    if (!editable) {
        Text(text = text, style = style, modifier = modifier)
        return
    }
    var active by remember { mutableStateOf(false) }
    var draft by remember(text, resetKey) { mutableStateOf(text) }
    var hadFocus by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val colors = MatutineTheme.colors
    val focusManager = LocalFocusManager.current
    val shape = MatutineShapes.xs
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val tint by animateColorAsState(
        targetValue = if (hovered && !active) colors.surf else colors.surf.copy(alpha = 0f),
        animationSpec = tween(MatutineMotion.fast),
        label = "lightEditTint",
    )

    LaunchedEffect(resetKey) {
        draft = text
        active = false
    }

    LaunchedEffect(active) {
        if (active) focusRequester.requestFocus()
    }

    if (!active) {
        Text(
            text = draft,
            // The line is drawn in the colour the caller chose; a decoration would keep the first
            // layout's colour on Desktop, so none is applied.
            style = style.copy(textDecoration = TextDecoration.None),
            modifier = modifier
                .fillMaxWidth()
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Text)
                .focusRing(shape)
                .drawBehind { drawLightEditBox(fill = tint, edge = null, bleed = LightEditBleed.toPx(), shape = shape.topStart.toPx(size, this)) }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                ) {
                    draft = text
                    active = true
                },
        )
        return
    }

    BasicTextField(
        value = draft,
        onValueChange = { draft = it },
        textStyle = style.copy(color = colors.ink, textDecoration = TextDecoration.None),
        cursorBrush = SolidColor(colors.sig),
        singleLine = singleLine,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { event ->
                if (!lightEditTabLeavesField(singleLine)) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown || event.key != Key.Tab) return@onPreviewKeyEvent false
                if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return@onPreviewKeyEvent false
                val direction = if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next
                focusManager.moveFocus(direction)
                true
            }
            .onFocusChanged { focus ->
                // The first callback reports "not focused" before requestFocus lands; only a
                // loss that follows a gain is a blur.
                if (focus.isFocused) {
                    hadFocus = true
                } else if (hadFocus) {
                    hadFocus = false
                    active = false
                    if (draft != text) onCommit(draft)
                }
            }
            .pointerHoverIcon(PointerIcon.Text)
            .drawBehind {
                drawLightEditBox(
                    fill = colors.field,
                    edge = colors.ink,
                    bleed = LightEditBleed.toPx(),
                    shape = shape.topStart.toPx(size, this),
                    edgeWidth = LightEditEdgeWidth.toPx(),
                )
            },
        decorationBox = { inner ->
            Box { inner() }
        },
    )
}

private fun DrawScope.drawLightEditBox(
    fill: Color,
    edge: Color?,
    bleed: Float,
    shape: Float,
    edgeWidth: Float = 0f,
) {
    val topLeft = Offset(-bleed, -bleed)
    val boxSize = Size(size.width + bleed * 2, size.height + bleed * 2)
    val radius = CornerRadius(shape, shape)
    drawRoundRect(color = fill, topLeft = topLeft, size = boxSize, cornerRadius = radius)
    if (edge != null) {
        drawRoundRect(
            color = edge,
            topLeft = topLeft,
            size = boxSize,
            cornerRadius = radius,
            style = Stroke(width = edgeWidth),
        )
    }
}
