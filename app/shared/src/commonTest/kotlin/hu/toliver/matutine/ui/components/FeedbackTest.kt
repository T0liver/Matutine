package hu.toliver.matutine.ui.components

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.Space
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins the notice, the undo bar, "Saved." and the skeleton (spec section 3.5). */
class FeedbackTest {

    @Test
    fun theNoticeHasA1dpEdgeAnd12By16dpPadding() {
        assertEquals(1.dp, NoticeEdgeWidth)
        assertEquals(12.dp, NoticeVerticalPadding)
        assertEquals(16.dp, NoticeHorizontalPadding)
        assertEquals(20.dp, NoticeIconSize)
        assertEquals(Space.s3, NoticeVerticalPadding)
    }

    @Test
    fun theNoticeActionUnderlineIsDrawnBelowTheBaseline() {
        assertEquals(1.dp, NoticeUnderlineThickness)
        assertEquals(2.dp, NoticeUnderlineOffset)
        assertEquals(34f, noticeUnderlineY(baseline = 30f, offsetPx = 4f))
    }

    @Test
    fun aNoticeAnnouncesPolitely() {
        assertEquals(LiveRegionMode.Polite, NoticeLiveRegion)
    }

    @Test
    fun aNoticeShowsAnActionOnlyWithALabelAndACallback() {
        assertTrue(noticeHasAction("Settings") {})
        assertFalse(noticeHasAction(null) {})
        assertFalse(noticeHasAction("  ") {})
        assertFalse(noticeHasAction("Settings", null))
    }

    @Test
    fun theUndoBarExpiresAfterEightSeconds() {
        assertEquals(8_000L, UndoNoticeDurationMillis)
    }

    @Test
    fun theUndoTimerPausesOnHoverOrFocus() {
        assertFalse(undoTimerPaused(hovered = false, focused = false))
        assertTrue(undoTimerPaused(hovered = true, focused = false))
        assertTrue(undoTimerPaused(hovered = false, focused = true))
        assertTrue(undoTimerPaused(hovered = true, focused = true))
    }

    @Test
    fun aPausedTimerKeepsWhatIsLeftAndNeverGoesBelowZero() {
        assertEquals(5_000L, undoRemainingMillis(8_000L, 3_000L))
        assertEquals(0L, undoRemainingMillis(1_000L, 2_500L))
        assertEquals(8_000L, undoRemainingMillis(8_000L, 0L))
    }

    @Test
    fun ctrlZGoingDownIsUndoAndNothingElseIs() {
        assertTrue(isUndoKey(Key.Z, ctrl = true, keyDown = true))
        assertFalse(isUndoKey(Key.Z, ctrl = false, keyDown = true))
        assertFalse(isUndoKey(Key.Z, ctrl = true, keyDown = false))
        assertFalse(isUndoKey(Key.Y, ctrl = true, keyDown = true))
        assertEquals("Ctrl Z", UndoShortcut.label)
    }

    @Test
    fun theUndoHintBelongsToPointerPlatforms() {
        assertEquals(UndoShortcut, undoShortcutFor(InputKind.Pointer))
        assertNull(undoShortcutFor(InputKind.Touch))
    }

    @Test
    fun savedStaysFor2200ms() {
        assertEquals(2_200L, SavedVisibleMillis)
        assertEquals("Saved.", SavedText)
        assertEquals(16.dp, SavedIconSize)
    }

    @Test
    fun savedAppearsOnlyForAnEventItHasNotShown() {
        assertTrue(savedShouldAppear(visible = true, eventKey = 1, lastShownKey = null))
        assertTrue(savedShouldAppear(visible = true, eventKey = 2, lastShownKey = 1))
        assertFalse(savedShouldAppear(visible = true, eventKey = 2, lastShownKey = 2))
        assertFalse(savedShouldAppear(visible = false, eventKey = 3, lastShownKey = 2))
    }

    @Test
    fun theSkeletonPulsesOneToPointSixToOneOver1600ms() {
        assertEquals(1_600, SkeletonPulseMillis)
        assertEquals(800, SkeletonHalfPulseMillis)
        assertEquals(1f, SkeletonHighAlpha)
        assertEquals(0.6f, SkeletonLowAlpha)
        assertEquals(SkeletonPulseMillis, SkeletonHalfPulseMillis * 2)
    }

    @Test
    fun theSkeletonIsStillAtFullOpacityUnderReducedMotion() {
        assertEquals(1f, skeletonStillAlpha())
    }
}
