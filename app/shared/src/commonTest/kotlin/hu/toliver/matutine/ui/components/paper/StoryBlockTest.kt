package hu.toliver.matutine.ui.components.paper

import androidx.compose.ui.unit.dp
import hu.toliver.matutine.edition.LightEditHooks
import hu.toliver.matutine.edition.StoryRank
import hu.toliver.matutine.ui.theme.Space
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Pins the story block (spec section 3.7). */
class StoryBlockTest {

    @Test
    fun paddingFollowsRank() {
        assertEquals(24.dp, storyTopPadding(StoryRank.lead))
        assertEquals(24.dp, storyBottomPadding(StoryRank.lead))
        assertEquals(20.dp, storyTopPadding(StoryRank.secondary))
        assertEquals(24.dp, storyBottomPadding(StoryRank.secondary))
        assertEquals(20.dp, storyTopPadding(StoryRank.note))
        assertEquals(24.dp, storyBottomPadding(StoryRank.note))
        assertEquals(Space.s2, StoryTextGap)
    }

    @Test
    fun theHeadlineIsALinkOnlyWithAnActionAndNoLightEdit() {
        val hooks = LightEditHooks(false, null, 0, { _, _ -> }, {})
        assertTrue(storyIsLink({}, null))
        assertFalse(storyIsLink(null, null))
        assertFalse(storyIsLink({}, hooks))
        assertEquals("Open the story", StoryOpenLabel)
    }

    @Test
    fun theUnderlineIs1dpThree3dpBelowOver350ms() {
        assertEquals(1.dp, StoryUnderlineThickness)
        assertEquals(3.dp, StoryUnderlineOffset)
        assertEquals(350, StoryUnderlineMotion.durationMillis)
    }

    @Test
    fun theUnderlineFillsLineByLineFromTheStart() {
        val widths = listOf(100f, 50f)
        assertEquals(listOf(0f, 0f), storyUnderlineWidths(widths, 0f))
        assertEquals(listOf(75f, 0f), storyUnderlineWidths(widths, 0.5f))
        assertEquals(listOf(100f, 50f), storyUnderlineWidths(widths, 2f))
        assertEquals(listOf(100f, 25f), storyUnderlineWidths(listOf(100f, 50f), 125f / 150f))
        assertEquals(listOf(100f, 50f), storyUnderlineWidths(widths, 1f))
    }
}
