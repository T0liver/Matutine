package hu.toliver.matutine.ui.components

import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.InputKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Pins the spacing and rules of the three headings (spec section 3.5). */
class HeadersTest {

    @Test
    fun theSectionHeaderHas32dpAboveAnd12dpBelow() {
        assertEquals(32.dp, SectionHeaderTopSpace)
        assertEquals(12.dp, SectionHeaderBottomSpace)
    }

    @Test
    fun theSectionHeaderIsSetInCapitals() {
        assertEquals("BRIEFING", sectionHeaderText("Briefing"))
        assertEquals("CALENDAR", sectionHeaderText("CALENDAR"))
    }

    @Test
    fun theGroupHeaderHas32dpAboveAnd16dpBelow() {
        assertEquals(32.dp, GroupHeaderTopSpace)
        assertEquals(16.dp, GroupHeaderBottomSpace)
    }

    @Test
    fun everyGroupButTheFirstHasAHairlineAbove() {
        assertFalse(groupHeaderHasRule(first = true))
        assertTrue(groupHeaderHasRule(first = false))
    }

    @Test
    fun theSubHeaderHas24dpAboveAnd8dpBelow() {
        assertEquals(24.dp, SubHeaderTopSpace)
        assertEquals(8.dp, SubHeaderBottomSpace)
        assertEquals(24.dp, subHeaderTopSpace(first = false))
    }

    @Test
    fun theFirstSubHeaderInACardDropsItsTopSpace() {
        assertEquals(0.dp, subHeaderTopSpace(first = true))
    }

    @Test
    fun theNumberKeyShowsOnPointerPlatformsOnly() {
        assertTrue(groupHeaderShowsKeyHint("1", InputKind.Pointer))
        assertFalse(groupHeaderShowsKeyHint("1", InputKind.Touch))
        assertFalse(groupHeaderShowsKeyHint(null, InputKind.Pointer))
        assertFalse(groupHeaderShowsKeyHint(" ", InputKind.Pointer))
    }
}
