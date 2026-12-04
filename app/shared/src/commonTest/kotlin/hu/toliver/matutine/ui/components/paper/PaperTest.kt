package hu.toliver.matutine.ui.components.paper

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins the masthead, the status line and the edition switcher (spec section 3.7). */
class PaperTest {

    @Test
    fun theStampIsAOneDpSigOutlineWith4By10dpPadding() {
        assertEquals("SAMPLE EDITION", SampleStampText)
        assertEquals(1.dp, StampEdgeWidth)
        assertEquals(4.dp, StampVerticalPadding)
        assertEquals(10.dp, StampHorizontalPadding)
        assertEquals(12.dp, MastheadStampGap)
        assertEquals(12.dp, MastheadDateGap)
    }

    @Test
    fun aBlankDateIsNotDrawn() {
        assertFalse(mastheadShowsDate(""))
        assertFalse(mastheadShowsDate("   "))
        assertTrue(mastheadShowsDate("Wednesday, 2 December 2026"))
    }

    @Test
    fun theDateSitsBesideTheNameOnlyAtExpanded() {
        assertFalse(mastheadDateBesideName(WidthClass.Compact))
        assertFalse(mastheadDateBesideName(WidthClass.Medium))
        assertTrue(mastheadDateBesideName(WidthClass.Expanded))
    }

    @Test
    fun theStatusLineIs2dpAndTheSegment30Percent() {
        assertEquals(2.dp, StatusLineThickness)
        assertEquals(0.3f, StatusSweepFraction)
        assertEquals(Space.s2, StatusTextGap)
        assertEquals("Setting today's edition.", StatusLineGeneratingText)
    }

    @Test
    fun theSweepEntersAtTheLeftAndLeavesAtTheRight() {
        assertEquals(-0.3f, statusSweepStart(0f), 0.0001f)
        assertEquals(1f, statusSweepStart(1f), 0.0001f)
    }

    @Test
    fun theLineFlashesFor1100msWhenSettingEnds() {
        assertEquals(1100L, StatusFlashMillis)
        assertTrue(statusLineFlashes(wasGenerating = true, generating = false, reducedMotion = false))
        assertFalse(statusLineFlashes(wasGenerating = false, generating = false, reducedMotion = false))
        assertFalse(statusLineFlashes(wasGenerating = true, generating = true, reducedMotion = false))
    }

    @Test
    fun reducedMotionHasNoFlash() {
        assertFalse(statusLineFlashes(wasGenerating = true, generating = false, reducedMotion = true))
    }

    @Test
    fun theSwitcherNeedsTheMorningPillAndAnExtra() {
        val morning = EditionChoice(null, "Today's morning edition")
        assertFalse(editionSwitcherVisible(listOf(morning)))
        assertTrue(editionSwitcherVisible(listOf(morning, EditionChoice("x", "Extra"))))
        assertEquals(Role.RadioButton, SwitcherPillRole)
        assertEquals(8.dp, SwitcherGap)
    }

    @Test
    fun aPillOpensItsEditionAndTheOpenPillDoesNothing() {
        val morning = EditionChoice(null, "Today's morning edition")
        val extra = EditionChoice("extra-1", "Extra")
        assertEquals(EditionSwitcherAction.OpenMorning, editionSwitcherAction(morning, currentId = "extra-1"))
        assertEquals(EditionSwitcherAction.OpenExtra("extra-1"), editionSwitcherAction(extra, currentId = null))
        assertNull(editionSwitcherAction(morning, currentId = null))
        assertNull(editionSwitcherAction(extra, currentId = "extra-1"))
    }
}
