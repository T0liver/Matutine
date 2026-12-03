package hu.toliver.matutine.ui.components

import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins the table of spec section 3.4 for `AppTextField`. */
class AppTextFieldTest {

    private val themes: List<MatutineColors> = listOf(FrostLight, FrostDark)

    private fun look(
        colors: MatutineColors,
        enabled: Boolean = true,
        readOnly: Boolean = false,
        focused: Boolean = false,
        hovered: Boolean = false,
    ) = fieldLook(colors, enabled, readOnly, focused, hovered)

    @Test
    fun aFieldRestsOnFieldWhiteWithAOneDpBorderEdge() {
        for (c in themes) {
            val rest = look(c)
            assertEquals(c.field, rest.fill)
            assertEquals(c.border, rest.edge)
            assertEquals(1.dp, rest.edgeWidth)
            assertEquals(c.ink, rest.text)
            assertTrue(rest.boxed)
        }
    }

    @Test
    fun hoverTurnsTheEdgeToSecondInk() {
        for (c in themes) {
            val hover = look(c, hovered = true)
            assertEquals(c.ink2, hover.edge)
            assertEquals(1.dp, hover.edgeWidth)
        }
    }

    @Test
    fun focusTurnsTheEdgeToInkAndMakesItTwoDpWithTheInnerRing() {
        for (c in themes) {
            val focus = look(c, focused = true)
            assertEquals(c.ink, focus.edge)
            assertEquals(2.dp, focus.edgeWidth)
            // Focus wins over hover.
            assertEquals(c.ink, look(c, focused = true, hovered = true).edge)
        }
    }

    @Test
    fun noFieldEdgeIsTheSignal() {
        // The caret is the signal; the field has no sig ring and an error keeps the edge (spec 3.4).
        for (c in themes) {
            val looks = listOf(
                look(c),
                look(c, hovered = true),
                look(c, focused = true),
                look(c, enabled = false),
                look(c, readOnly = true),
            )
            for (l in looks) assertFalse(l.edge == c.sig, "edge must not be sig")
        }
    }

    @Test
    fun aDisabledFieldHasARuleEdgeAndSecondInkText() {
        for (c in themes) {
            val disabled = look(c, enabled = false, hovered = true, focused = true)
            assertEquals(c.rule, disabled.edge)
            assertEquals(c.ink2, disabled.text)
            assertEquals(c.field, disabled.fill)
        }
    }

    @Test
    fun aReadOnlyFieldHasNoEdgeNoFillAndAnInkValue() {
        for (c in themes) {
            val readOnly = look(c, readOnly = true, focused = true, hovered = true)
            assertEquals(0f, readOnly.fill.alpha)
            assertEquals(0f, readOnly.edge.alpha)
            assertEquals(c.ink, readOnly.text)
            assertFalse(readOnly.boxed)
        }
    }

    @Test
    fun fieldsAreFortyEightDpOnTouchAndFortyTwoWithAPointer() {
        assertEquals(48.dp, textFieldMinHeight(InputKind.Touch))
        assertEquals(42.dp, textFieldMinHeight(InputKind.Pointer))
    }

    @Test
    fun aPasswordFieldMasksTheTextAndAsksForAPasswordKeyboard() {
        assertEquals(KeyboardType.Password, fieldKeyboardType(password = true, keyboardType = KeyboardType.Uri))
        assertIs<PasswordVisualTransformation>(fieldVisualTransformation(password = true))
    }

    @Test
    fun aPlainFieldKeepsTheKeyboardTypeAndShowsTheText() {
        assertEquals(KeyboardType.Uri, fieldKeyboardType(password = false, keyboardType = KeyboardType.Uri))
        assertEquals(VisualTransformation.None, fieldVisualTransformation(password = false))
    }

    @Test
    fun anErrorReplacesTheHelp() {
        val message = fieldMessage(error = "That feed didn't load.", help = "Paste the address.")
        assertEquals(FieldMessage.Error("That feed didn't load."), message)
    }

    @Test
    fun helpShowsWhenThereIsNoError() {
        assertEquals(FieldMessage.Help("Paste the address."), fieldMessage(error = null, help = "Paste the address."))
        assertEquals(FieldMessage.Help("Paste the address."), fieldMessage(error = "", help = "Paste the address."))
    }

    @Test
    fun blankErrorAndHelpDrawNothing() {
        assertNull(fieldMessage(error = null, help = null))
        assertNull(fieldMessage(error = "  ", help = ""))
    }
}
