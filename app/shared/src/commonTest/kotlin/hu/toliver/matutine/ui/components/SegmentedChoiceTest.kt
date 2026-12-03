package hu.toliver.matutine.ui.components

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins the segmented choice and the radio pills of spec section 3.4. */
class SegmentedChoiceTest {

    private val themes: List<MatutineColors> = listOf(FrostLight, FrostDark)

    @Test
    fun theChosenOptionIsAFieldPillWithTheLiftAndAnInkLabel() {
        for (c in themes) {
            val chosen = segmentLook(c, selected = true, hovered = false, pressed = false, inputKind = InputKind.Pointer)
            assertEquals(c.field, chosen.fill)
            assertEquals(c.ink, chosen.label)
            assertTrue(chosen.lifted)
        }
    }

    @Test
    fun theOtherOptionsHaveNoFillNoLiftAndAnInk2Label() {
        for (c in themes) {
            val rest = segmentLook(c, selected = false, hovered = false, pressed = false, inputKind = InputKind.Pointer)
            assertEquals(0f, rest.fill.alpha)
            assertEquals(c.ink2, rest.label)
            assertFalse(rest.lifted)
        }
    }

    @Test
    fun anUnchosenOptionFillsPressAndTakesInkUnderThePointer() {
        for (c in themes) {
            val hover = segmentLook(c, selected = false, hovered = true, pressed = false, inputKind = InputKind.Pointer)
            assertEquals(c.press, hover.fill)
            assertEquals(c.ink, hover.label)
            assertFalse(hover.lifted)
        }
    }

    @Test
    fun touchShowsNoHoverOrPressFill() {
        val c = FrostLight
        val touch = segmentLook(c, selected = false, hovered = true, pressed = true, inputKind = InputKind.Touch)
        assertEquals(0f, touch.fill.alpha)
        assertEquals(c.ink2, touch.label)
    }

    @Test
    fun anOptionIs36dpOr44dpWhenAFullWidthTrackSitsOnTouch() {
        assertEquals(36.dp, segmentOptionHeight(InputKind.Pointer, fillWidth = false))
        assertEquals(36.dp, segmentOptionHeight(InputKind.Pointer, fillWidth = true))
        assertEquals(36.dp, segmentOptionHeight(InputKind.Touch, fillWidth = false))
        assertEquals(44.dp, segmentOptionHeight(InputKind.Touch, fillWidth = true))
        assertEquals(3.dp, SegmentTrackPadding)
    }

    @Test
    fun theOptionsAreRadioButtons() {
        assertEquals(Role.RadioButton, SegmentRole)
    }

    @Test
    fun theArrowKeysStepTheChoice() {
        assertEquals(1, arrowStep(Key.DirectionRight))
        assertEquals(1, arrowStep(Key.DirectionDown))
        assertEquals(-1, arrowStep(Key.DirectionLeft))
        assertEquals(-1, arrowStep(Key.DirectionUp))
        assertNull(arrowStep(Key.Enter))
        assertNull(arrowStep(Key.Tab))
        assertNull(arrowStep(Key.A))
    }

    @Test
    fun theChoiceWrapsAtBothEnds() {
        assertEquals(1, nextOptionIndex(3, 0, 1))
        assertEquals(2, nextOptionIndex(3, 1, 1))
        assertEquals(0, nextOptionIndex(3, 2, 1))
        assertEquals(2, nextOptionIndex(3, 0, -1))
        assertEquals(0, nextOptionIndex(3, 1, -1))
        // One option stays where it is.
        assertEquals(0, nextOptionIndex(1, 0, 1))
        assertEquals(0, nextOptionIndex(1, 0, -1))
    }

    @Test
    fun aChoiceNeedsAnOptionToStepThrough() {
        assertFailsWith<IllegalArgumentException> { nextOptionIndex(0, 0, 1) }
    }

    @Test
    fun theRadioRingIs18dpWithA9dpDot() {
        assertEquals(18.dp, RadioRingSize)
        assertEquals(1.5.dp, RadioRingEdgeWidth)
        assertEquals(9.dp, RadioDotSize)
    }

    @Test
    fun radioPillsDrawNothingBelowTwoOptions() {
        assertFalse(radioPillsVisible(0))
        assertFalse(radioPillsVisible(1))
        assertTrue(radioPillsVisible(2))
        assertTrue(radioPillsVisible(3))
    }
}
