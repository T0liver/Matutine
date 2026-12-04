package hu.toliver.matutine.edition

import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditionLayoutTest {

    @Test
    fun widthClassNotPlatformDecidesTheWideLayout() {
        assertTrue(editionUsesWideLayout(WidthClass.Expanded))
        assertFalse(editionUsesWideLayout(WidthClass.Medium))
        assertFalse(editionUsesWideLayout(WidthClass.Compact))
    }

    @Test
    fun railAndStoryColumnsFollowTheWidthRules() {
        assertEquals(300.dp, editionRailWidth(wideWindow = false))
        assertEquals(340.dp, editionRailWidth(wideWindow = true))
        assertEquals(744.dp - 300.dp - 64.dp, editionMainColumnWidth(744.dp, 300.dp))
        assertFalse(editionStoriesInTwoColumns(wideWindow = false, mainColumnWidth = 599.dp))
        assertTrue(editionStoriesInTwoColumns(wideWindow = false, mainColumnWidth = 600.dp))
        assertTrue(editionStoriesInTwoColumns(wideWindow = true, mainColumnWidth = 500.dp))
    }

    @Test
    fun calendarAndTasksAreTwoUpAtMediumFrom600dpOfContent() {
        assertTrue(editionDayInTwoColumns(WidthClass.Medium, 600.dp))
        assertTrue(editionDayInTwoColumns(WidthClass.Medium, 640.dp))
        assertFalse(editionDayInTwoColumns(WidthClass.Medium, 599.dp))
        assertFalse(editionDayInTwoColumns(WidthClass.Compact, 700.dp))
        assertFalse(editionDayInTwoColumns(WidthClass.Expanded, 1000.dp))
    }

    @Test
    fun wideLayoutRequiresDesktopWidthAndNotForcedSingleColumn() {
        assertTrue(usesWideEditionLayout(960.dp, forceSingleColumn = false))
        assertTrue(usesWideEditionLayout(1200.dp, forceSingleColumn = false))
        assertFalse(usesWideEditionLayout(959.dp, forceSingleColumn = false))
        assertFalse(usesWideEditionLayout(1200.dp, forceSingleColumn = true))
    }

    @Test
    fun twoColumnSplitPreservesRankOrderDownLeftThenRight() {
        val stories = listOf(
            story("a"),
            story("b"),
            story("c"),
            story("d"),
            story("e"),
        )
        val (left, right) = storiesForTwoColumns(stories)
        assertEquals(listOf("a", "b", "c"), left.map { it.headline })
        assertEquals(listOf("d", "e"), right.map { it.headline })
    }

    @Test
    fun twoColumnSplitHandlesOddCount() {
        val stories = listOf(story("1"), story("2"), story("3"))
        val (left, right) = storiesForTwoColumns(stories)
        assertEquals(2, left.size)
        assertEquals(1, right.size)
    }

    private fun story(headline: String) = EditionStory(
        headline = headline,
        sourceName = "Source",
        deck = "deck",
        sourceUrl = "https://example.com",
        rank = StoryRank.note,
    )
}
