package hu.toliver.matutine.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.Space
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Pins the table of spec section 3.3 for the three buttons and the icon button. */
class ButtonsTest {

    private val themes: List<MatutineColors> = listOf(FrostLight, FrostDark)

    private fun look(
        kind: ButtonKind,
        colors: MatutineColors,
        enabled: Boolean = true,
        hovered: Boolean = false,
        pressed: Boolean = false,
        input: InputKind = InputKind.Pointer,
    ) = buttonLook(kind, colors, enabled, hovered, pressed, input)

    @Test
    fun theFilledButtonRestsOnInkWithABgLabel() {
        for (c in themes) {
            val rest = look(ButtonKind.Primary, c)
            assertEquals(c.ink, rest.fill)
            assertEquals(c.bg, rest.label)
        }
    }

    @Test
    fun theFilledButtonMixesBgIntoInkOnHoverAndPress() {
        for (c in themes) {
            assertEquals(lerp(c.ink, c.bg, 0.14f), look(ButtonKind.Primary, c, hovered = true).fill)
            assertEquals(lerp(c.ink, c.bg, 0.24f), look(ButtonKind.Primary, c, pressed = true).fill)
            // Pressed wins over hover.
            assertEquals(lerp(c.ink, c.bg, 0.24f), look(ButtonKind.Primary, c, hovered = true, pressed = true).fill)
        }
    }

    @Test
    fun theFilledButtonDarkensOnPressOnTouchButIgnoresHover() {
        val c = FrostLight
        assertEquals(c.ink, look(ButtonKind.Primary, c, hovered = true, input = InputKind.Touch).fill)
        assertEquals(
            lerp(c.ink, c.bg, 0.24f),
            look(ButtonKind.Primary, c, pressed = true, input = InputKind.Touch).fill,
        )
    }

    @Test
    fun theLineButtonHasABorderEdgeAndNoFillAtRest() {
        for (c in themes) {
            val rest = look(ButtonKind.Secondary, c)
            assertEquals(0f, rest.fill.alpha)
            assertEquals(c.border, rest.edge)
            assertEquals(c.ink, rest.label)
        }
    }

    @Test
    fun theQuietButtonHasNoEdgeAndNoFillAtRest() {
        for (c in themes) {
            val rest = look(ButtonKind.Quiet, c)
            assertEquals(0f, rest.fill.alpha)
            assertEquals(0f, rest.edge.alpha)
            assertEquals(c.ink, rest.label)
        }
    }

    @Test
    fun lineAndQuietButtonsFillWithSurfOnHoverAndPressOnPress() {
        for (c in themes) {
            for (kind in listOf(ButtonKind.Secondary, ButtonKind.Quiet)) {
                assertEquals(c.surf, look(kind, c, hovered = true).fill)
                assertEquals(c.press, look(kind, c, pressed = true).fill)
                assertEquals(c.press, look(kind, c, hovered = true, pressed = true).fill)
            }
        }
    }

    @Test
    fun lineAndQuietButtonsOnTouchShowTheRippleNotAFill() {
        val c = FrostLight
        for (kind in listOf(ButtonKind.Secondary, ButtonKind.Quiet)) {
            assertEquals(0f, look(kind, c, hovered = true, pressed = true, input = InputKind.Touch).fill.alpha)
        }
    }

    @Test
    fun disabledButtonsUseInk2AndTheRuleAndNeverReact() {
        for (c in themes) {
            val primary = look(ButtonKind.Primary, c, enabled = false, hovered = true, pressed = true)
            assertEquals(c.rule, primary.fill)
            assertEquals(c.ink2, primary.label)

            val secondary = look(ButtonKind.Secondary, c, enabled = false, hovered = true, pressed = true)
            assertEquals(0f, secondary.fill.alpha)
            assertEquals(c.rule, secondary.edge)
            assertEquals(c.ink2, secondary.label)

            val quiet = look(ButtonKind.Quiet, c, enabled = false, hovered = true, pressed = true)
            assertEquals(0f, quiet.fill.alpha)
            assertEquals(0f, quiet.edge.alpha)
            assertEquals(c.ink2, quiet.label)
        }
    }

    @Test
    fun theSpinnerTrackIsRuleExceptOnTheFilledButton() {
        for (c in themes) {
            val primary = look(ButtonKind.Primary, c)
            assertEquals(c.bg.copy(alpha = 0.3f), spinnerTrackColor(ButtonKind.Primary, c, primary))
            val secondary = look(ButtonKind.Secondary, c)
            assertEquals(c.rule, spinnerTrackColor(ButtonKind.Secondary, c, secondary))
            assertEquals(c.rule, spinnerTrackColor(ButtonKind.Quiet, c, look(ButtonKind.Quiet, c)))
        }
    }

    @Test
    fun aBusyOrDisabledButtonIgnoresPresses() {
        assertTrue(isPressable(enabled = true, busy = false))
        assertFalse(isPressable(enabled = true, busy = true))
        assertFalse(isPressable(enabled = false, busy = false))
        assertFalse(isPressable(enabled = false, busy = true))
    }

    @Test
    fun paddingIs16dpOr12dpOnTheIconSideAndQuietIs12dpBothSides() {
        assertEquals(Space.s4, buttonStartPadding(ButtonKind.Primary, hasLeadingSlot = false))
        assertEquals(Space.s3, buttonStartPadding(ButtonKind.Primary, hasLeadingSlot = true))
        assertEquals(Space.s4, buttonEndPadding(ButtonKind.Primary))
        assertEquals(Space.s4, buttonStartPadding(ButtonKind.Secondary, hasLeadingSlot = false))
        assertEquals(Space.s3, buttonStartPadding(ButtonKind.Secondary, hasLeadingSlot = true))
        assertEquals(Space.s4, buttonEndPadding(ButtonKind.Secondary))
        assertEquals(Space.s3, buttonStartPadding(ButtonKind.Quiet, hasLeadingSlot = false))
        assertEquals(Space.s3, buttonStartPadding(ButtonKind.Quiet, hasLeadingSlot = true))
        assertEquals(Space.s3, buttonEndPadding(ButtonKind.Quiet))
    }

    @Test
    fun iconButtonsAre48dpOnTouchAnd40dpWithAPointer() {
        assertEquals(48.dp, iconButtonSize(InputKind.Touch))
        assertEquals(40.dp, iconButtonSize(InputKind.Pointer))
    }

    @Test
    fun anIconButtonNeedsAContentDescription() {
        assertEquals("Settings", requireContentDescription("Settings"))
        assertFailsWith<IllegalArgumentException> { requireContentDescription("") }
        assertFailsWith<IllegalArgumentException> { requireContentDescription("   ") }
    }
}
