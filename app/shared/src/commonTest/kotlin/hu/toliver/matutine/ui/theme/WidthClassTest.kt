package hu.toliver.matutine.ui.theme

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Pins the width thresholds of DESIGN.md and the input rules of spec section 2. */
class WidthClassTest {

    @Test
    fun belowSixHundredIsCompact() {
        assertEquals(WidthClass.Compact, widthClassFor(0.dp))
        assertEquals(WidthClass.Compact, widthClassFor(360.dp))
        assertEquals(WidthClass.Compact, widthClassFor(599.dp))
        assertEquals(WidthClass.Compact, widthClassFor(599.9.dp))
    }

    @Test
    fun fromSixHundredToEightThirtyNineIsMedium() {
        assertEquals(WidthClass.Medium, widthClassFor(600.dp))
        assertEquals(WidthClass.Medium, widthClassFor(720.dp))
        assertEquals(WidthClass.Medium, widthClassFor(839.dp))
        assertEquals(WidthClass.Medium, widthClassFor(839.9.dp))
    }

    @Test
    fun fromEightHundredFortyIsExpanded() {
        assertEquals(WidthClass.Expanded, widthClassFor(840.dp))
        assertEquals(WidthClass.Expanded, widthClassFor(1180.dp))
        assertEquals(WidthClass.Expanded, widthClassFor(1280.dp))
        assertEquals(WidthClass.Expanded, widthClassFor(3840.dp))
    }

    @Test
    fun theThresholdsAreTheDesignValues() {
        assertEquals(600.dp, MediumMinWidth)
        assertEquals(840.dp, ExpandedMinWidth)
        assertEquals(1180.dp, WideMinWidth)
    }

    @Test
    fun wideStartsAtElevenEighty() {
        assertFalse(isWideWindow(0.dp))
        assertFalse(isWideWindow(840.dp))
        assertFalse(isWideWindow(1179.dp))
        assertFalse(isWideWindow(1179.9.dp))
        assertTrue(isWideWindow(1180.dp))
        assertTrue(isWideWindow(1280.dp))
    }

    @Test
    fun aWideWindowIsAlwaysExpanded() {
        for (width in listOf(1180, 1280, 1920)) {
            assertTrue(isWideWindow(width.dp))
            assertEquals(WidthClass.Expanded, widthClassFor(width.dp))
        }
    }

    @Test
    fun androidIsTouchAtEveryWidth() {
        for (widthClass in WidthClass.entries) {
            assertEquals(InputKind.Touch, inputKindFor(PlatformInput.Touch, widthClass))
        }
    }

    @Test
    fun desktopIsPointerAtEveryWidth() {
        for (widthClass in WidthClass.entries) {
            assertEquals(InputKind.Pointer, inputKindFor(PlatformInput.Pointer, widthClass))
        }
    }

    @Test
    fun theWebIsPointerAtExpandedAndTouchBelow() {
        assertEquals(InputKind.Touch, inputKindFor(PlatformInput.FollowsWidth, WidthClass.Compact))
        assertEquals(InputKind.Touch, inputKindFor(PlatformInput.FollowsWidth, WidthClass.Medium))
        assertEquals(InputKind.Pointer, inputKindFor(PlatformInput.FollowsWidth, WidthClass.Expanded))
    }

    @Test
    fun aPhoneBrowserGetsTouchAndADesktopBrowserGetsAPointer() {
        assertEquals(InputKind.Touch, inputKindFor(PlatformInput.FollowsWidth, widthClassFor(390.dp)))
        assertEquals(InputKind.Pointer, inputKindFor(PlatformInput.FollowsWidth, widthClassFor(1440.dp)))
    }
}
