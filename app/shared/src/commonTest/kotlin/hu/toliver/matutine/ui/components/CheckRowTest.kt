package hu.toliver.matutine.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineMotion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Pins the task row of spec section 3.4 and the row wash and bleed shared with the switch and the summary row. */
class CheckRowTest {

    private val themes: List<MatutineColors> = listOf(FrostLight, FrostDark)

    @Test
    fun theBoxIs22dpWithA1And5dpEdge() {
        assertEquals(22.dp, CheckBoxSize)
        assertEquals(1.5.dp, CheckBoxEdgeWidth)
    }

    @Test
    fun anUncheckedBoxHasNoFillAndABorderEdge() {
        for (c in themes) {
            val look = checkBoxLook(c, checked = false, enabled = true, hovered = false)
            assertEquals(0f, look.fill.alpha)
            assertEquals(c.border, look.edge)
        }
    }

    @Test
    fun aCheckedBoxFillsInkWithABgCheck() {
        for (c in themes) {
            val look = checkBoxLook(c, checked = true, enabled = true, hovered = false)
            assertEquals(c.ink, look.fill)
            assertEquals(c.ink, look.edge)
            assertEquals(c.bg, look.glyph)
        }
    }

    @Test
    fun hoverTurnsAnUncheckedEdgeInk2ButLeavesACheckedBoxAlone() {
        for (c in themes) {
            assertEquals(c.ink2, checkBoxLook(c, checked = false, enabled = true, hovered = true).edge)
            assertEquals(c.ink, checkBoxLook(c, checked = true, enabled = true, hovered = true).fill)
        }
    }

    @Test
    fun aDisabledBoxHasARuleEdgeAndACheckedOneFillsInk2() {
        for (c in themes) {
            assertEquals(c.rule, checkBoxLook(c, checked = false, enabled = false, hovered = true).edge)
            assertEquals(c.ink2, checkBoxLook(c, checked = true, enabled = false, hovered = true).fill)
        }
    }

    @Test
    fun aDoneTaskIsStruckThroughInInk2() {
        for (c in themes) {
            assertEquals(c.ink, checkRowTextColor(c, checked = false, enabled = true))
            assertEquals(c.ink2, checkRowTextColor(c, checked = true, enabled = true))
            assertEquals(c.ink2, checkRowTextColor(c, checked = false, enabled = false))
        }
        assertTrue(checkRowIsStruck(checked = true))
        assertFalse(checkRowIsStruck(checked = false))
    }

    @Test
    fun theStrikeIsDrawnInTheTextColourOfTheLiveTheme() {
        // The row draws the strike from checkRowTextColor on every composition, so it follows a
        // Light and Dark switch; the colour of the two themes differs, so a stale one would show.
        for (c in themes) {
            assertEquals(c.ink2, checkRowTextColor(c, checked = true, enabled = true))
            assertEquals(c.ink2, checkRowTextColor(c, checked = true, enabled = false))
        }
        assertNotEquals(
            checkRowTextColor(FrostLight, checked = true, enabled = true),
            checkRowTextColor(FrostDark, checked = true, enabled = true),
        )
    }

    @Test
    fun theStrikeIs1dpAndRunsThroughTheMiddleOfTheXHeight() {
        assertEquals(1.dp, CheckRowStrikeThickness)
        // A 20px font has a 10px x-height; the middle is 5px above the baseline.
        assertEquals(95f, checkRowStrikeY(baseline = 100f, fontSizePx = 20f))
        // A second line, one line lower, is struck one line lower.
        assertEquals(120f - 5f, checkRowStrikeY(baseline = 120f, fontSizePx = 20f))
    }

    @Test
    fun theCheckDrawsOverTheCheckTokenAndIsSetByTheCheckedState() {
        assertEquals(280, MatutineMotion.check.durationMillis)
        assertEquals(1f, checkDrawTarget(checked = true))
        assertEquals(0f, checkDrawTarget(checked = false))
    }

    @Test
    fun theRowIsAControlHighAndACheckbox() {
        assertEquals(48.dp, checkRowMinHeight(InputKind.Touch))
        assertEquals(40.dp, checkRowMinHeight(InputKind.Pointer))
        assertEquals(Role.Checkbox, CheckRowRole)
    }

    @Test
    fun theCheckRunsFromItsShortStrokeToItsLongOneInsideTheBox() {
        val box = 24f
        val (start, corner, end) = checkGlyphPoints(box)
        // The icon's own points, (4,12), (9,17) and (20,6), when the box is the 24 unit grid.
        assertEquals(4f, start.x)
        assertEquals(12.5f, start.y)
        assertEquals(9f, corner.x)
        assertEquals(17.5f, corner.y)
        assertEquals(20f, end.x)
        assertEquals(6.5f, end.y)
        for (p in listOf(start, corner, end)) {
            assertTrue(p.x in 0f..box && p.y in 0f..box)
        }
        // It scales with the box.
        val half = checkGlyphPoints(12f)
        assertEquals(start.x / 2f, half[0].x)
        assertEquals(end.y / 2f, half[2].y)
        // The glyph is centred: its top and bottom are equally far from the box's edges.
        assertEquals(box - corner.y, end.y)
    }

    @Test
    fun theRowWashIsSurfUnderThePointerAndPressWhilePressed() {
        for (c in themes) {
            assertEquals(c.surf, rowWashColor(c, enabled = true, hovered = true, pressed = false, InputKind.Pointer))
            assertEquals(c.press, rowWashColor(c, enabled = true, hovered = true, pressed = true, InputKind.Pointer))
            assertEquals(0f, rowWashColor(c, enabled = true, hovered = false, pressed = false, InputKind.Pointer).alpha)
        }
    }

    @Test
    fun theRowWashIsNotDrawnOnTouchOrWhenDisabled() {
        val c = FrostLight
        assertEquals(0f, rowWashColor(c, enabled = true, hovered = true, pressed = true, InputKind.Touch).alpha)
        assertEquals(0f, rowWashColor(c, enabled = false, hovered = true, pressed = true, InputKind.Pointer).alpha)
    }

    @Test
    fun theRowWashKeepsTheSurfHueWhenItIsHidden() {
        val none: Color = rowWashColor(FrostLight, enabled = true, hovered = false, pressed = false, InputKind.Pointer)
        assertEquals(FrostLight.surf.copy(alpha = 0f), none)
    }

    @Test
    fun aBleedingRowMeasuresItsChildWiderAndReportsTheOriginalWidth() {
        val bleed = 16
        val bounded = bleedConstraints(Constraints(minWidth = 300, maxWidth = 300), bleed)
        assertEquals(332, bounded.minWidth)
        assertEquals(332, bounded.maxWidth)
        assertEquals(300, bleedLayoutWidth(childWidth = 332, bleedPx = bleed))
        // Without a minimum the child may still be narrower.
        assertEquals(0, bleedConstraints(Constraints(maxWidth = 300), bleed).minWidth)
        // An unbounded width stays unbounded.
        assertEquals(Constraints.Infinity, bleedConstraints(Constraints(), bleed).maxWidth)
        // A child narrower than the two bleeds reports zero, not a negative width.
        assertEquals(0, bleedLayoutWidth(childWidth = 10, bleedPx = bleed))
    }
}
