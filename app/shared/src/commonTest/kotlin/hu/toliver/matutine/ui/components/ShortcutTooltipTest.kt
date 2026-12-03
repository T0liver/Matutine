package hu.toliver.matutine.ui.components

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShortcutTooltipTest {

    @Test
    fun hoverWaits400ms() {
        assertEquals(400L, ShortcutTooltipDelayMillis)
    }

    @Test
    fun hoverShowsItOnlyAfterTheDelay() {
        assertFalse(shouldShowShortcutTooltip(hoverDelayElapsed = false, keyboardFocus = false, dismissed = false))
        assertTrue(shouldShowShortcutTooltip(hoverDelayElapsed = true, keyboardFocus = false, dismissed = false))
    }

    @Test
    fun keyboardFocusShowsItAtOnce() {
        assertTrue(shouldShowShortcutTooltip(hoverDelayElapsed = false, keyboardFocus = true, dismissed = false))
    }

    @Test
    fun aPressOrEscapeHidesItWhateverTriggeredIt() {
        assertFalse(shouldShowShortcutTooltip(hoverDelayElapsed = true, keyboardFocus = false, dismissed = true))
        assertFalse(shouldShowShortcutTooltip(hoverDelayElapsed = false, keyboardFocus = true, dismissed = true))
        assertFalse(shouldShowShortcutTooltip(hoverDelayElapsed = true, keyboardFocus = true, dismissed = true))
    }

    private val window = IntSize(1000, 800)
    private val popup = IntSize(100, 30)

    @Test
    fun theTooltipSitsCentredAboveTheControlWithTheGap() {
        val anchor = IntRect(left = 400, top = 300, right = 500, bottom = 340)
        assertEquals(IntOffset(x = 400, y = 300 - 8 - 30), tooltipPosition(anchor, window, popup, gapPx = 8))
    }

    @Test
    fun theTooltipStaysInsideTheWindowSideways() {
        val left = IntRect(0, 300, 20, 340)
        assertEquals(0, tooltipPosition(left, window, popup, gapPx = 8).x)
        val right = IntRect(980, 300, 1000, 340)
        assertEquals(900, tooltipPosition(right, window, popup, gapPx = 8).x)
    }

    @Test
    fun theTooltipGoesBelowWhenThereIsNoRoomAbove() {
        val anchor = IntRect(left = 400, top = 10, right = 500, bottom = 50)
        assertEquals(IntOffset(x = 400, y = 50 + 8), tooltipPosition(anchor, window, popup, gapPx = 8))
    }
}
