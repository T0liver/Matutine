package hu.toliver.matutine.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space

/*
 * The three headings of the First Light design (spec section 3.5): the section label on the
 * front page, the group title in Settings, Admin and Interests, and the sub-heading inside a
 * group. Each one sets heading semantics, and each carries its own spacing, so a screen never
 * adds a spacer around a heading.
 *
 * The heading is the label: nothing sits above it as an eyebrow or a kicker (The Label Is The
 * Heading Rule).
 */

/** [SectionHeader]: 32dp above. */
internal val SectionHeaderTopSpace: Dp = Space.s8

/** [SectionHeader]: 12dp below. */
internal val SectionHeaderBottomSpace: Dp = Space.s3

/** [GroupHeader]: 32dp above the hairline, and 32dp between the hairline and the title. */
internal val GroupHeaderTopSpace: Dp = Space.s8

/** [GroupHeader]: 16dp below the title. */
internal val GroupHeaderBottomSpace: Dp = Space.s4

/** [SubHeader]: 24dp above. */
internal val SubHeaderTopSpace: Dp = Space.s6

/** [SubHeader]: 8dp below. */
internal val SubHeaderBottomSpace: Dp = Space.s2

/**
 * Space above a [SubHeader]. The first item in a padded card drops it: the card's own padding
 * is the inset, so the 24dp does not stack on top of that padding.
 */
internal fun subHeaderTopSpace(first: Boolean): Dp = if (first) 0.dp else SubHeaderTopSpace

/** The section label is set in capitals at the call site, not in the style. */
internal fun sectionHeaderText(text: String): String = text.uppercase()

/**
 * Whether a group title has a hairline above it: every group but the first. The first group
 * starts at the top of its column.
 */
internal fun groupHeaderHasRule(first: Boolean): Boolean = !first

/** The number key of a group is shown on pointer platforms only (there is no number key on a phone). */
internal fun groupHeaderShowsKeyHint(keyHint: String?, inputKind: InputKind): Boolean =
    !keyHint.isNullOrBlank() && inputKind == InputKind.Pointer

/**
 * A section label: Briefing, Calendar, Tasks. `section` style in capitals, `ink`, 32dp above
 * and 12dp below. [trailing] sits at the end of the row (a [SavedIndicator], for example).
 * Screen readers read the text as it was given, not in capitals.
 */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = SectionHeaderTopSpace, bottom = SectionHeaderBottomSpace),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s3),
    ) {
        Text(
            text = sectionHeaderText(text),
            style = MatutineTheme.type.section,
            color = MatutineTheme.colors.ink,
            modifier = Modifier
                .weight(1f)
                .semantics {
                    heading()
                    contentDescription = text
                },
        )
        trailing?.invoke()
    }
}

/**
 * A group title: Settings and Admin groups, the two Interests questions. `title` style
 * (Newsreader 24sp 600), 16dp below. Every group but the first has a `rule` hairline 32dp
 * above it and 32dp of space between the hairline and the title; set [first] on the first
 * group of a column, which has neither.
 *
 * [keyHint] is the group's number key, shown as a keycap on pointer platforms while key hints
 * are visible. [trailing] holds a [SavedIndicator].
 */
@Composable
fun GroupHeader(
    text: String,
    modifier: Modifier = Modifier,
    keyHint: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    first: Boolean = false,
) {
    val showKeyHint = groupHeaderShowsKeyHint(keyHint, LocalInputKind.current)
    Column(modifier.fillMaxWidth()) {
        if (groupHeaderHasRule(first)) {
            Spacer(Modifier.height(GroupHeaderTopSpace))
            Hairline()
            Spacer(Modifier.height(GroupHeaderTopSpace))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s3),
        ) {
            Text(
                text = text,
                style = MatutineTheme.type.title,
                color = MatutineTheme.colors.ink,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            if (showKeyHint && keyHint != null) KeyHint(keys = listOf(keyHint))
            trailing?.invoke()
        }
        Spacer(Modifier.height(GroupHeaderBottomSpace))
    }
}

/**
 * A sub-heading inside a group: News, Calendars, With these topics, Keys. `sub` style (Schibsted
 * Grotesk 16sp 600), `ink`, 24dp above and 8dp below. Set [first] when this heading is the first
 * item in a padded card, so that 24dp does not sit on top of the card's padding.
 */
@Composable
fun SubHeader(
    text: String,
    modifier: Modifier = Modifier,
    first: Boolean = false,
) {
    Text(
        text = text,
        style = MatutineTheme.type.sub,
        color = MatutineTheme.colors.ink,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = subHeaderTopSpace(first), bottom = SubHeaderBottomSpace)
            .semantics { heading() },
    )
}
