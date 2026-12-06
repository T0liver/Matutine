package hu.toliver.matutine.ui.components.paper

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.edition.CALENDAR_LINK_DIDNT_OPEN
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.FEED_DIDNT_LOAD
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.editionRecordsSourceAddresses
import hu.toliver.matutine.edition.eventCountForSource
import hu.toliver.matutine.edition.storyCountForSource
import hu.toliver.matutine.edition.SourceWeight
import hu.toliver.matutine.ui.components.BusySpinner
import hu.toliver.matutine.ui.components.RowBleed
import hu.toliver.matutine.ui.components.SegmentedChoice
import hu.toliver.matutine.ui.components.rowBleed
import hu.toliver.matutine.ui.components.rowWash
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.readingMeasure
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.minTouchTarget
import hu.toliver.matutine.ui.theme.tween

/*
 * A source or calendar row in Settings and Admin (spec section 3.7): a 40dp monogram, the name
 * and metadata, an optional trailing slot, and a chevron that turns 90 degrees when expanded to
 * reveal its detail panel aligned under the name. Callers separate rows with `Hairline`.
 */

/** Minimum height of a [SourceRow]'s top line: 64dp. */
internal val SourceRowMinHeight: Dp = Space.s16

/** Horizontal gap between the monogram, the text column and the chevron: 12dp. */
internal val SourceRowGap: Dp = Space.s3

/** Vertical padding inside a [SourceRow]'s top line: 12dp. */
internal val SourceRowVerticalPadding: Dp = Space.s3

/** Size of the trailing chevron icon: 20dp. */
internal val SourceRowChevronSize: Dp = Space.s5

/** Size of the inline alert icon or busy spinner in the metadata line: 16dp. */
internal val SourceRowStatusIconSize: Dp = Space.s4

/** Start indent of the expanded panel so its children align with [SourceRow]'s name: 52dp. */
internal val SourceRowPanelIndent: Dp = MonogramDefaultSize + SourceRowGap

/** Vertical gap between children inside an expanded [SourceRow] panel: 16dp. */
internal val SourceRowPanelGap: Dp = Space.s4

/** Bottom padding below an expanded [SourceRow] panel: 20dp. */
internal val SourceRowPanelBottomPadding: Dp = Space.s5

/** Opacity of the name and monogram when a source is paused: 60%. */
internal const val SourceRowPausedAlpha: Float = 0.6f

internal const val SourceRowExpandedState: String = "Expanded"
internal const val SourceRowCollapsedState: String = "Collapsed"
internal const val SourceRowBusyMeta: String = "Reading the feed."
internal const val SourceRowPausedMeta: String = "Paused. It isn’t read for the next edition."

internal const val SourceWeightHelpLine: String =
    "Weight sets how many stories a source may bring to the page. Your topics still decide the order."
internal const val SourceWeightLabel: String = "Weight"
internal const val SourceWeightLessLabel: String = "Less"
internal const val SourceWeightNormalLabel: String = "Normal"
internal const val SourceWeightMoreLabel: String = "More"
internal const val SourceWeightLessHelp: String = "Up to 2 stories."
internal const val SourceWeightNormalHelp: String = "Up to 5 stories."
internal const val SourceWeightMoreHelp: String = "Up to 10 stories."
internal const val SourceOneStoryToday: String = "1 story today"
internal const val SourceNoStoryToday: String = "No story today"
internal const val SourceUseThisLabel: String = "Use this source"
internal const val SourceTryAgainLabel: String = "Try again"
internal const val SourceNameLabel: String = "Name"

internal val SourceWeightChoices: List<Pair<SourceWeight, String>> = listOf(
    SourceWeight.Less to SourceWeightLessLabel,
    SourceWeight.Normal to SourceWeightNormalLabel,
    SourceWeight.More to SourceWeightMoreLabel,
)

internal fun sourceWeightHelp(weight: SourceWeight): String = when (weight) {
    SourceWeight.Less -> SourceWeightLessHelp
    SourceWeight.Normal -> SourceWeightNormalHelp
    SourceWeight.More -> SourceWeightMoreHelp
}

internal fun sourceDisplayName(entry: SourceEntry): String {
    val host = sourceHost(entry.address)
    return entry.name.trim().ifBlank { host }.ifBlank { entry.address.trim() }
}

internal fun feedStoriesTodayLabel(count: Int): String = when (count) {
    0 -> SourceNoStoryToday
    1 -> SourceOneStoryToday
    else -> "$count stories today"
}

internal fun calendarEventsTodayLabel(count: Int): String = when (count) {
    0 -> SourceNoStoryToday
    1 -> "1 event today"
    else -> "$count events today"
}

internal fun countStoriesForFeed(edition: Edition?, entry: SourceEntry): Int {
    if (edition == null || edition.isSample) return 0
    if (editionRecordsSourceAddresses(edition)) {
        return storyCountForSource(edition, entry.address)
    }
    return legacyStoryCount(edition, entry)
}

internal fun countEventsForCalendar(edition: Edition?, entry: SourceEntry): Int {
    if (edition == null) return 0
    if (editionRecordsSourceAddresses(edition)) {
        return eventCountForSource(edition, entry.address)
    }
    return edition.events.size
}

internal fun calendarFailureText(edition: Edition?, entry: SourceEntry): String? {
    if (edition == null || !editionRecordsSourceAddresses(edition)) return null
    if (!entry.on || entry.address.isBlank()) return null
    return if (entry.address in edition.failedCalendarAddresses) CALENDAR_LINK_DIDNT_OPEN else null
}

internal fun feedFailureNotesByIndex(
    entries: List<SourceEntry>,
    edition: Edition?,
): Map<Int, String> {
    if (edition == null) return emptyMap()
    if (editionRecordsSourceAddresses(edition)) {
        val failures = linkedMapOf<Int, String>()
        entries.forEachIndexed { index, entry ->
            if (!entry.on || entry.address.isBlank()) return@forEachIndexed
            if (entry.address in edition.failedFeedAddresses) {
                failures[index] = FEED_DIDNT_LOAD
            }
        }
        return failures
    }
    val notes = edition.sourceNotes.filter { it == FEED_DIDNT_LOAD }.toMutableList()
    if (notes.isEmpty()) return emptyMap()
    val failures = linkedMapOf<Int, String>()
    entries.forEachIndexed { index, entry ->
        if (!entry.on || entry.address.isBlank()) return@forEachIndexed
        if (notes.isEmpty()) return@forEachIndexed
        if (legacyStoryCount(edition, entry) == 0) {
            failures[index] = notes.removeAt(0)
        }
    }
    if (notes.isNotEmpty()) {
        entries.forEachIndexed { index, entry ->
            if (!entry.on || entry.address.isBlank() || failures.containsKey(index)) return@forEachIndexed
            if (notes.isNotEmpty()) {
                failures[index] = notes.removeAt(0)
            }
        }
    }
    return failures
}

/**
 * Papers saved before addresses were recorded match a story by the row's name or host.
 * Two feeds on one host share that guess. The next generate replaces it with the address.
 */
private fun legacyStoryCount(edition: Edition, entry: SourceEntry): Int {
    val label = sourceDisplayName(entry)
    val host = sourceHost(entry.address)
    return edition.stories.count { story ->
        story.sourceName.equals(label, ignoreCase = true) ||
            (host.isNotEmpty() && story.sourceName.equals(host, ignoreCase = true)) ||
            (host.isNotEmpty() && sourceHost(story.sourceUrl).equals(host, ignoreCase = true))
    }
}

@Composable
internal fun SourceWeightControl(
    weight: SourceWeight,
    onWeightChange: (SourceWeight) -> Unit,
    showHelp: Boolean,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Space.s1),
    ) {
        Text(
            text = SourceWeightLabel,
            style = type.meta,
            color = colors.ink,
        )
        SegmentedChoice(
            options = SourceWeightChoices,
            selected = weight,
            onSelect = onWeightChange,
            contentDescription = SourceWeightLabel,
            fillWidth = fillWidth,
        )
        if (showHelp) {
            Text(
                text = sourceWeightHelp(weight),
                style = type.ui,
                color = colors.ink2,
                modifier = Modifier.readingMeasure(type.ui),
            )
        }
    }
}

private const val ChevronCollapsedDegrees: Float = 0f
private const val ChevronExpandedDegrees: Float = 90f

internal fun sourceRowStateDescription(expanded: Boolean): String =
    if (expanded) SourceRowExpandedState else SourceRowCollapsedState

internal fun sourceRowChevronRotation(expanded: Boolean): Float =
    if (expanded) ChevronExpandedDegrees else ChevronCollapsedDegrees

/**
 * A source row: [monogram], 12dp, [name] in `rowTitle` and [meta] in `meta` `ink2` below it.
 *
 * When [onToggle] is non-null, the top line acts as an expandable button (`Role.Button`) with
 * `stateDescription` `"Expanded"` or `"Collapsed"`, a `surf` hover wash bleeding 8dp on each
 * side, and a trailing `Chevron` that rotates 90° when [expanded]. When [expanded] is true,
 * [panel] renders beneath the row with 16dp vertical spacing, aligned with [name].
 *
 * [metaContent] optionally replaces the plain [meta] text (used when the phone calendar row's
 * metadata becomes the `"Calendar permission is off."` button).
 */
@Composable
fun SourceRow(
    name: String,
    meta: String,
    modifier: Modifier = Modifier,
    monogram: @Composable () -> Unit,
    expanded: Boolean = false,
    onToggle: (() -> Unit)? = null,
    error: Boolean = false,
    busy: Boolean = false,
    paused: Boolean = false,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    panel: (@Composable ColumnScope.() -> Unit)? = null,
    metaContent: (@Composable () -> Unit)? = null,
) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.md
    val chevronRotation by animateFloatAsState(
        targetValue = sourceRowChevronRotation(expanded),
        animationSpec = tween(MatutineMotion.standard),
        label = "sourceRowChevron",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (onToggle == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SourceRowMinHeight)
                    .padding(vertical = SourceRowVerticalPadding),
                horizontalArrangement = Arrangement.spacedBy(SourceRowGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SourceRowLead(
                    name = name,
                    meta = meta,
                    monogram = monogram,
                    error = error,
                    busy = busy,
                    paused = paused,
                    metaContent = metaContent,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke(this)
            }
        } else if (trailing == null) {
            val interactionSource = remember { MutableInteractionSource() }
            val enabled = !busy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .rowBleed(RowBleed)
                    .heightIn(min = SourceRowMinHeight)
                    .focusRing(shape)
                    .rowWash(shape, interactionSource, enabled = enabled)
                    .clip(shape)
                    .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onToggle,
                    )
                    .semantics { stateDescription = sourceRowStateDescription(expanded) }
                    .padding(horizontal = RowBleed, vertical = SourceRowVerticalPadding),
                horizontalArrangement = Arrangement.spacedBy(SourceRowGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SourceRowLead(
                    name = name,
                    meta = meta,
                    monogram = monogram,
                    error = error,
                    busy = busy,
                    paused = paused,
                    metaContent = metaContent,
                    modifier = Modifier.weight(1f),
                )
                if (!busy) {
                    Icon(
                        imageVector = MatutineIcons.Chevron,
                        contentDescription = null,
                        modifier = Modifier
                            .size(SourceRowChevronSize)
                            .graphicsLayer { rotationZ = chevronRotation },
                        tint = colors.ink2,
                    )
                }
            }
        } else {
            val interactionSource = remember { MutableInteractionSource() }
            val enabled = !busy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SourceRowMinHeight),
                horizontalArrangement = Arrangement.spacedBy(Space.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .rowBleed(RowBleed)
                        .heightIn(min = SourceRowMinHeight)
                        .focusRing(shape)
                        .rowWash(shape, interactionSource, enabled = enabled)
                        .clip(shape)
                        .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                            enabled = enabled,
                            role = Role.Button,
                            onClick = onToggle,
                        )
                        .semantics { stateDescription = sourceRowStateDescription(expanded) }
                        .padding(horizontal = RowBleed, vertical = SourceRowVerticalPadding),
                    horizontalArrangement = Arrangement.spacedBy(SourceRowGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SourceRowLead(
                        name = name,
                        meta = meta,
                        monogram = monogram,
                        error = error,
                        busy = busy,
                        paused = paused,
                        metaContent = metaContent,
                        modifier = Modifier.weight(1f),
                    )
                }
                trailing.invoke(this)
                if (!busy) {
                    Box(
                        modifier = Modifier
                            .size(controlHeight(inputKind))
                            .clip(MatutineShapes.full)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .pointerInput(onToggle) {
                                detectTapGestures { onToggle() }
                            }
                            .minTouchTarget()
                            .clearAndSetSemantics {},
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MatutineIcons.Chevron,
                            contentDescription = null,
                            modifier = Modifier
                                .size(SourceRowChevronSize)
                                .graphicsLayer { rotationZ = chevronRotation },
                            tint = colors.ink2,
                        )
                    }
                }
            }
        }

        if (expanded && panel != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SourceRowPanelIndent,
                        top = Space.s1,
                        bottom = SourceRowPanelBottomPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(SourceRowPanelGap),
                content = panel,
            )
        }
    }
}

@Composable
private fun SourceRowLead(
    name: String,
    meta: String,
    monogram: @Composable () -> Unit,
    error: Boolean,
    busy: Boolean,
    paused: Boolean,
    metaContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val contentAlpha = if (paused) SourceRowPausedAlpha else 1f

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(SourceRowGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.graphicsLayer { alpha = contentAlpha }) {
            monogram()
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Space.s1),
        ) {
            Text(
                text = name,
                style = type.rowTitle,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = contentAlpha },
            )
            when {
                metaContent != null -> metaContent()
                busy -> Row(
                    horizontalArrangement = Arrangement.spacedBy(Space.s2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompositionLocalProvider(LocalContentColor provides colors.ink2) {
                        BusySpinner(size = SourceRowStatusIconSize)
                    }
                    Text(
                        text = SourceRowBusyMeta,
                        style = type.meta,
                        color = colors.ink2,
                    )
                }
                error -> Row(
                    horizontalArrangement = Arrangement.spacedBy(Space.s2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = MatutineIcons.Alert,
                        contentDescription = null,
                        modifier = Modifier.size(SourceRowStatusIconSize),
                        tint = colors.sig,
                    )
                    Text(
                        text = meta,
                        style = type.meta,
                        color = colors.sig,
                    )
                }
                paused -> Text(
                    text = SourceRowPausedMeta,
                    style = type.meta,
                    color = colors.ink2,
                )
                meta.isNotBlank() -> Text(
                    text = meta,
                    style = type.meta,
                    color = colors.ink2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
