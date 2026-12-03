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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.minTouchTarget
import hu.toliver.matutine.ui.theme.readingMeasure
import hu.toliver.matutine.ui.theme.tween

/*
 * The notice of the First Light design (DESIGN.md, Front-page signatures; spec section 3.5):
 * a sentence that names a problem, in a box with a 1dp `sig` edge. It is the only boxed thing
 * that carries the signal colour, and it never has a shadow.
 */

/** The edge is 1dp, in `sig`. */
internal val NoticeEdgeWidth: Dp = 1.dp

/** The alert icon is 20dp. */
internal val NoticeIconSize: Dp = 20.dp

/** 12dp above and below. */
internal val NoticeVerticalPadding: Dp = Space.s3

/** 16dp at each side. */
internal val NoticeHorizontalPadding: Dp = Space.s4

/** 12dp between the icon and the sentence. */
internal val NoticeIconGap: Dp = Space.s3

/** The action label has 12dp at each side, like the quiet button. */
private val NoticeActionPadding: Dp = Space.s3

/** The action underline is 1dp thick, in the label colour. */
internal val NoticeUnderlineThickness: Dp = 1.dp

/** The action underline sits 2dp below the baseline. */
internal val NoticeUnderlineOffset: Dp = 2.dp

/** The line's vertical position: [offsetPx] below the [baseline]. */
internal fun noticeUnderlineY(baseline: Float, offsetPx: Float): Float = baseline + offsetPx

/** A notice shows its action only when it has both a label and a callback. */
internal fun noticeHasAction(actionLabel: String?, onAction: (() -> Unit)?): Boolean =
    !actionLabel.isNullOrBlank() && onAction != null

/** A notice is announced politely: it does not interrupt what the reader is hearing. */
internal val NoticeLiveRegion: LiveRegionMode = LiveRegionMode.Polite

/**
 * A boxed sentence about a problem: a 1dp `sig` edge, 16dp corners, the alert icon in `sig`,
 * the [message] in `ui` and `ink`, and an optional quiet, underlined action ([actionLabel] and
 * [onAction], for example "Settings" or "Admin"). It is at most 65ch wide, and the message is
 * announced politely.
 *
 * Never put a [Notice] inside a [DataCard].
 */
@Composable
fun Notice(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MatutineTheme.colors
    val style = MatutineTheme.type.ui
    Row(
        modifier = modifier
            .readingMeasure(style)
            .fillMaxWidth()
            .clip(MatutineShapes.md)
            .border(NoticeEdgeWidth, colors.sig, MatutineShapes.md)
            .padding(horizontal = NoticeHorizontalPadding, vertical = NoticeVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoticeIconGap),
    ) {
        Icon(
            imageVector = MatutineIcons.Alert,
            contentDescription = null,
            modifier = Modifier.size(NoticeIconSize),
            tint = colors.sig,
        )
        Text(
            text = message,
            style = style,
            color = colors.ink,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = NoticeLiveRegion },
        )
        if (noticeHasAction(actionLabel, onAction) && actionLabel != null && onAction != null) {
            NoticeAction(actionLabel, onAction)
        }
    }
}

/** The quiet button's look with an underlined label, because the action reads as a link. */
@Composable
private fun NoticeAction(label: String, onClick: () -> Unit) {
    val inputKind = LocalInputKind.current
    val colors = MatutineTheme.colors
    val shape = MatutineShapes.full
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val look = buttonLook(ButtonKind.Quiet, colors, enabled = true, hovered = hovered, pressed = pressed, inputKind = inputKind)
    val fill = animateColorAsState(look.fill, animationSpec = tween(MatutineMotion.fast), label = "noticeActionFill")
    Box(
        modifier = Modifier
            .heightIn(min = controlHeight(inputKind))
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
            .padding(horizontal = NoticeActionPadding),
        contentAlignment = Alignment.Center,
    ) {
        // The underline is drawn here, not with TextDecoration.Underline: on Desktop the decoration
        // keeps the colour of the first layout, so after a Light and Dark switch it is invisible.
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        val underlineColor = look.label
        Text(
            text = label,
            style = MatutineTheme.type.control,
            color = underlineColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layout = it },
            modifier = Modifier.drawBehind {
                val result = layout ?: return@drawBehind
                val y = noticeUnderlineY(result.getLineBaseline(0), NoticeUnderlineOffset.toPx())
                drawLine(
                    color = underlineColor,
                    start = Offset(result.getLineLeft(0), y),
                    end = Offset(result.getLineRight(0), y),
                    strokeWidth = NoticeUnderlineThickness.toPx(),
                )
            },
        )
    }
}
