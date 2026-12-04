package hu.toliver.matutine.ui.components.paper

import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.Space
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pins the wash's numbers and where the page scrolls to keep the cursor's story in view. */
class GlideHighlightTest {

    @Test
    fun theWashBleedsTwentyDpAndGlidesOverThreeHundredFortyMilliseconds() {
        assertEquals(Space.s5, GlideBleed)
        assertEquals(340, MatutineMotion.glide.durationMillis)
        assertEquals(150, MatutineMotion.fast.durationMillis)
    }

    @Test
    fun aStoryInViewDoesNotMoveThePage() {
        assertEquals(300, scrollToReveal(scroll = 300, viewport = 800, top = 500f, bottom = 700f, margin = 16f))
        assertEquals(0, scrollToReveal(scroll = 0, viewport = 800, top = 40f, bottom = 300f, margin = 16f))
    }

    @Test
    fun aStoryBelowTheViewScrollsUpToItsBottomPlusTheMargin() {
        // Visible: 0 to 800. The story ends at 1000: its bottom plus 16 sits at the foot of the view.
        assertEquals(1016 - 800, scrollToReveal(scroll = 0, viewport = 800, top = 800f, bottom = 1000f, margin = 16f))
    }

    @Test
    fun aStoryAboveTheViewScrollsDownToItsTopMinusTheMargin() {
        assertEquals(484, scrollToReveal(scroll = 900, viewport = 800, top = 500f, bottom = 700f, margin = 16f))
    }

    @Test
    fun theScrollIsNeverNegative() {
        assertEquals(0, scrollToReveal(scroll = 200, viewport = 800, top = 10f, bottom = 300f, margin = 16f))
    }

    @Test
    fun aStoryTallerThanTheViewAlignsItsTop() {
        assertEquals(1184, scrollToReveal(scroll = 0, viewport = 400, top = 1200f, bottom = 1700f, margin = 16f))
    }

    @Test
    fun theMarginDecidesWhatCountsAsInView() {
        // Ends 10 above the foot of the view: inside the view, but not with 16 to spare.
        assertEquals(6, scrollToReveal(scroll = 0, viewport = 800, top = 600f, bottom = 790f, margin = 16f))
        assertEquals(0, scrollToReveal(scroll = 0, viewport = 800, top = 600f, bottom = 790f, margin = 8f))
    }
}
