package hu.toliver.matutine.ui.components.paper

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.edition.EditionStory
import hu.toliver.matutine.edition.LightEditField
import hu.toliver.matutine.edition.LightEditHooks
import hu.toliver.matutine.edition.LightEditLine
import hu.toliver.matutine.edition.StoryRank
import hu.toliver.matutine.ui.components.KeyHint
import hu.toliver.matutine.ui.components.LocalKeyHints
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.LocalReducedMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.MotionToken
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.motionSpec
import hu.toliver.matutine.ui.theme.readingMeasure

/*
 * One story of the front page (spec section 3.7): the headline, its source and its deck, with no
 * container, fill, border, shadow or thumbnail. Rank is size and order only.
 */

/** The text of the headline link's action, for assistive technology. */
internal const val StoryOpenLabel: String = "Open the story"

/** The text beside the Enter keycap while the story has the cursor. */
internal const val StoryOpenHint: String = "Open"

/** The headline's underline draws from the start over 350ms (spec 3.7; no motion token has this length). */
internal val StoryUnderlineMotion: MotionToken = MotionToken(durationMillis = 350, easing = FastOutSlowInEasing)

/** The underline is 1dp thick. */
internal val StoryUnderlineThickness: Dp = 1.dp

/** The underline sits 3dp under the baseline. */
internal val StoryUnderlineOffset: Dp = 3.dp

/** The source line sits 8dp under the headline, and the deck 8dp under the source line. */
internal val StoryTextGap: Dp = Space.s2

/** The lead has 24dp above and below. */
internal val StoryLeadPadding: Dp = Space.s6

/** The secondary stories and notes have 20dp above. */
internal val StoryRestTopPadding: Dp = Space.s5

/** The secondary stories and notes have 24dp below. */
internal val StoryRestBottomPadding: Dp = Space.s6

/** Top padding by rank. */
internal fun storyTopPadding(rank: StoryRank): Dp = if (rank == StoryRank.lead) StoryLeadPadding else StoryRestTopPadding

/** Bottom padding by rank. */
internal fun storyBottomPadding(rank: StoryRank): Dp = if (rank == StoryRank.lead) StoryLeadPadding else StoryRestBottomPadding

/** The headline style of a rank: `lead`, `secondary` or `note`. */
@Composable
internal fun storyHeadlineStyle(rank: StoryRank): TextStyle = when (rank) {
    StoryRank.lead -> MatutineTheme.type.lead
    StoryRank.secondary -> MatutineTheme.type.secondary
    StoryRank.note -> MatutineTheme.type.note
}

/** The deck style of a rank: `deckLead` for the lead, `reading` for the rest. */
@Composable
internal fun storyDeckStyle(rank: StoryRank): TextStyle =
    if (rank == StoryRank.lead) MatutineTheme.type.deckLead else MatutineTheme.type.reading

/** Whether the headline is a link: it has an action and no light-edit hooks replace it. */
internal fun storyIsLink(onOpen: (() -> Unit)?, lightEdit: LightEditHooks?): Boolean =
    onOpen != null && lightEdit == null

/**
 * How much of each line's underline is drawn when [fraction] of the whole underline is shown:
 * the lines fill one after the other, from the first.
 */
internal fun storyUnderlineWidths(lineWidths: List<Float>, fraction: Float): List<Float> {
    var remaining = lineWidths.sum() * fraction.coerceIn(0f, 1f)
    return lineWidths.map { width ->
        val drawn = remaining.coerceIn(0f, width)
        remaining -= drawn
        drawn
    }
}

/**
 * A story at the rank it carries. The headline is the link when [onOpen] is not null: hover and
 * [hasCursor] underline it from the start. When [lightEdit] is not null (the web) the headline,
 * the source and the deck are editable lines and the block is not a link; [storyIndex] says which
 * story they edit.
 */
@Composable
fun StoryBlock(
    story: EditionStory,
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier,
    hasCursor: Boolean = false,
    lightEdit: LightEditHooks? = null,
    storyIndex: Int = 0,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val headlineStyle = storyHeadlineStyle(story.rank).copy(color = colors.ink)
    val sourceStyle = type.meta.copy(color = colors.ink2)
    val deckStyle = storyDeckStyle(story.rank).copy(color = colors.ink)
    val link = storyIsLink(onOpen, lightEdit)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = storyTopPadding(story.rank), bottom = storyBottomPadding(story.rank))
            .semantics { isTraversalGroup = true },
    ) {
        if (lightEdit != null) {
            LightEditLine(
                text = story.headline,
                style = headlineStyle,
                resetKey = lightEdit.resetKey,
                onCommit = { lightEdit.onCommit(LightEditField.StoryHeadline(storyIndex), it) },
            )
            Spacer(Modifier.height(StoryTextGap))
            LightEditLine(
                text = story.sourceName,
                style = sourceStyle,
                resetKey = lightEdit.resetKey,
                onCommit = { lightEdit.onCommit(LightEditField.StorySource(storyIndex), it) },
            )
            Spacer(Modifier.height(StoryTextGap))
            LightEditLine(
                text = story.deck,
                style = deckStyle,
                resetKey = lightEdit.resetKey,
                singleLine = false,
                modifier = Modifier.readingMeasure(deckStyle),
                onCommit = { lightEdit.onCommit(LightEditField.StoryDeck(storyIndex), it) },
            )
        } else {
            if (link && onOpen != null) {
                StoryHeadlineLink(story.headline, headlineStyle, hasCursor, onOpen)
            } else {
                Text(text = story.headline, style = headlineStyle)
            }
            Spacer(Modifier.height(StoryTextGap))
            SourceLine(story.sourceName, sourceStyle, showOpenHint = link && hasCursor)
            if (story.deck.isNotBlank()) {
                Spacer(Modifier.height(StoryTextGap))
                Text(text = story.deck, style = deckStyle, modifier = Modifier.readingMeasure(deckStyle))
            }
        }
    }
}

/**
 * The source line; with the cursor on a pointer it ends with the Enter keycap and "Open". The
 * keycap is taller than the line of text, so the hint takes no height: it is centred on the line
 * and the stories below do not move when the hint comes and goes.
 */
@Composable
private fun SourceLine(sourceName: String, style: TextStyle, showOpenHint: Boolean) {
    val hintsVisible = LocalKeyHints.current.visible
    val showHint = showOpenHint && hintsVisible && LocalInputKind.current == InputKind.Pointer
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(text = sourceName, style = style, modifier = Modifier.weight(1f, fill = true))
        if (showHint) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s2),
                modifier = Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, 0) { placeable.placeRelative(0, -placeable.height / 2) }
                },
            ) {
                KeyHint(keys = listOf("Enter"))
                Text(text = StoryOpenHint, style = style)
            }
        }
    }
}

/**
 * The headline as a link. The underline is drawn here from the live ink colour (a TextDecoration
 * keeps its first colour on Desktop), growing from the start over 350ms on hover or with the
 * cursor.
 */
@Composable
private fun StoryHeadlineLink(
    headline: String,
    style: TextStyle,
    hasCursor: Boolean,
    onOpen: () -> Unit,
) {
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.xs
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val underline by animateFloatAsState(
        targetValue = if (hovered || hasCursor) 1f else 0f,
        animationSpec = motionSpec(StoryUnderlineMotion, LocalReducedMotion.current),
        label = "storyUnderline",
    )
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val ink = MatutineTheme.colors.ink
    Text(
        text = headline,
        style = style,
        onTextLayout = { layout = it },
        modifier = Modifier
            .fillMaxWidth()
            .focusRing(shape)
            .clip(shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = Role.Button,
                onClickLabel = StoryOpenLabel,
                onClick = onOpen,
            )
            // No minTouchTarget() here: it would add layout space and loosen the rank rhythm.
            // clickable already widens its hit area to the platform's 48dp minimum touch target
            // (ViewConfiguration.minimumTouchTargetSize) without changing the measured size.
            .drawBehind {
                val result = layout ?: return@drawBehind
                if (underline <= 0f) return@drawBehind
                val lines = (0 until result.lineCount).toList()
                val widths = storyUnderlineWidths(
                    lines.map { result.getLineRight(it) - result.getLineLeft(it) },
                    underline,
                )
                lines.forEach { line ->
                    if (widths[line] <= 0f) return@forEach
                    val y = result.getLineBaseline(line) + StoryUnderlineOffset.toPx()
                    val start = result.getLineLeft(line)
                    drawLine(
                        color = ink,
                        start = Offset(start, y),
                        end = Offset(start + widths[line], y),
                        strokeWidth = StoryUnderlineThickness.toPx(),
                    )
                }
            },
    )
}
