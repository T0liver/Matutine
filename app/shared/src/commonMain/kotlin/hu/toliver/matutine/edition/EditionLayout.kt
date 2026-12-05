package hu.toliver.matutine.edition

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass

/** The rail is 300dp for windows from 840dp and 340dp from 1180dp (spec section 4.1, width rules at Expanded). */
fun editionRailWidth(wideWindow: Boolean): Dp = if (wideWindow) 340.dp else 300.dp

/** The gap between the main column and the rail. */
internal val EditionRailGap: Dp = Space.s16

/** The main column is what is left of the content after the rail and its gap. */
fun editionMainColumnWidth(contentWidth: Dp, railWidth: Dp): Dp =
    (contentWidth - railWidth - EditionRailGap).coerceAtLeast(0.dp)

/** The 2dp `ink` rule the stories start under. */
internal val StoriesRuleThickness: Dp = 2.dp

/** The stories after the lead sit in one column when the main column is narrower than this. */
internal val EditionTwoColumnMinWidth: Dp = 600.dp

/**
 * Whether the stories after the lead take two columns at Expanded: always from 1180dp, and below
 * that only when the main column is at least 600dp wide.
 */
fun editionStoriesInTwoColumns(wideWindow: Boolean, mainColumnWidth: Dp): Boolean =
    wideWindow || mainColumnWidth >= EditionTwoColumnMinWidth

/**
 * The width class decides the layout on every platform, Android included (D3): the rail and the
 * wide body are drawn at Expanded, one column below it.
 */
fun editionUsesWideLayout(widthClass: WidthClass): Boolean = widthClass == WidthClass.Expanded

/** Split ranked stories for a two-column broadsheet: read down the left column, then the right. */
fun storiesForTwoColumns(stories: List<EditionStory>): Pair<List<EditionStory>, List<EditionStory>> {
    if (stories.isEmpty()) return emptyList<EditionStory>() to emptyList()
    val midpoint = (stories.size + 1) / 2
    return stories.take(midpoint) to stories.drop(midpoint)
}
