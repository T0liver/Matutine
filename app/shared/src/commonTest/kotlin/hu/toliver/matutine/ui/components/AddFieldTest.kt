package hu.toliver.matutine.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Pins the rules of the add field (spec section 3.4). */
class AddFieldTest {

    @Test
    fun theEntryIsTheTrimmedText() {
        assertEquals("Dev Wire", addFieldSubmission("  Dev Wire \n"))
    }

    @Test
    fun blankTextIsNotAnEntry() {
        assertNull(addFieldSubmission(""))
        assertNull(addFieldSubmission("   "))
        assertNull(addFieldSubmission("\t\n"))
    }

    @Test
    fun theFieldClearsWhenTheEntryWasAccepted() {
        assertEquals("", addFieldTextAfter("https://example.org/feed", accepted = true))
    }

    @Test
    fun theFieldKeepsItsTextWhenTheEntryWasRefused() {
        assertEquals("not a url", addFieldTextAfter("not a url", accepted = false))
    }
}
