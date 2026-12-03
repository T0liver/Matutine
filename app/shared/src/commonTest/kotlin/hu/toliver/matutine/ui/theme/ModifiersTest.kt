package hu.toliver.matutine.ui.theme

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pins the arithmetic behind the four modifiers of spec section 3.1. */
class ModifiersTest {

    @Test
    fun theMeasureIsSixtyFiveTimesTheAdvanceOfZero() {
        assertEquals(65, ReadingMeasureChars)
        assertEquals(650.dp, readingMeasureWidth(10.dp))
        assertEquals(487.5.dp, readingMeasureWidth(7.5.dp))
    }

    @Test
    fun theMeasureIsInDpWhateverTheDensity() {
        // A 20px advance at density 2 is a 10dp advance, so a 650dp measure.
        val density = 2f
        assertEquals(650.dp, readingMeasureWidth((20f / density).dp))
    }

    @Test
    fun anUnknownAdvanceSetsNoLimit() {
        assertEquals(Dp.Infinity, readingMeasureWidth(0.dp))
    }

    @Test
    fun theMinimumTargetIs48OnTouchAndNothingWithAPointer() {
        assertEquals(48.dp, minTouchTargetSize(InputKind.Touch))
        assertEquals(0.dp, minTouchTargetSize(InputKind.Pointer))
    }

    @Test
    fun theFocusRingIs2dpThickAnd2dpOutside() {
        assertEquals(2.dp, FocusRingWidth)
        assertEquals(2.dp, FocusRingGap)
    }

    @Test
    fun aRectangleGrowsOnEverySide() {
        val grown = Outline.Rectangle(Rect(0f, 0f, 100f, 40f)).grownBy(3f) as Outline.Rectangle
        assertEquals(Rect(-3f, -3f, 103f, 43f), grown.rect)
    }

    // The outlines here use one radius on all four corners. A rounded rectangle with mixed
    // corners builds a platform Path, which needs the native Skia library the unit tests do not load.

    @Test
    fun aRoundedCornerGrowsWithTheOutline() {
        val round = RoundRect(0f, 0f, 100f, 40f, CornerRadius(12f))
        val grown = (Outline.Rounded(round).grownBy(3f) as Outline.Rounded).roundRect
        assertEquals(-3f, grown.left)
        assertEquals(-3f, grown.top)
        assertEquals(103f, grown.right)
        assertEquals(43f, grown.bottom)
        assertEquals(CornerRadius(15f), grown.topLeftCornerRadius)
        assertEquals(CornerRadius(15f), grown.bottomRightCornerRadius)
    }

    @Test
    fun aSquareCornerStaysSquare() {
        assertEquals(CornerRadius.Zero, CornerRadius.Zero.grownBy(3f))
        val square = Outline.Rounded(RoundRect(0f, 0f, 100f, 40f, CornerRadius.Zero)).grownBy(3f) as Outline.Rounded
        assertEquals(CornerRadius.Zero, square.roundRect.topLeftCornerRadius)
    }

    @Test
    fun aPillStaysAPill() {
        val height = 40f
        val pill = RoundRect(0f, 0f, 120f, height, CornerRadius(height / 2f))
        val grown = (Outline.Rounded(pill).grownBy(3f) as Outline.Rounded).roundRect
        assertEquals((height + 6f) / 2f, grown.topLeftCornerRadius.x)
        assertEquals(grown.height / 2f, grown.topLeftCornerRadius.x)
    }
}
