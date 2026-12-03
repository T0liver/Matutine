package hu.toliver.matutine.ui.components

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.Space
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins the hairline, the data card and the empty state (spec section 3.5). */
class StructureTest {

    private val themes: List<MatutineColors> = listOf(FrostLight, FrostDark)

    @Test
    fun theHairlineIs1dp() {
        assertEquals(1.dp, HairlineThickness)
    }

    @Test
    fun theDataCardHas20dpPaddingAnd16dpBetweenChildren() {
        assertEquals(20.dp, DataCardPadding)
        assertEquals(Space.s5, DataCardPadding)
        assertEquals(16.dp, DataCardGap)
    }

    @Test
    fun aFullEmptyStateIsAtMost400dpWithA48dpMark() {
        assertEquals(400.dp, EmptyStateMaxWidth)
        assertEquals(48.dp, EmptyStateMarkSize)
        assertEquals(24.dp, EmptyStateActionGap)
    }

    @Test
    fun anInlineEmptyStateHas8dpAboveAndBelow() {
        assertEquals(8.dp, EmptyStateInlinePadding)
    }

    @Test
    fun theMessageIsInk2AndInkForAnError() {
        for (c in themes) {
            assertEquals(c.ink2, emptyStateMessageColor(c, Tone.Neutral))
            assertEquals(c.ink, emptyStateMessageColor(c, Tone.Error))
        }
    }

    @Test
    fun theIconIsInkAndSigForAnError() {
        for (c in themes) {
            assertEquals(c.ink, emptyStateIconColor(c, Tone.Neutral))
            assertEquals(c.sig, emptyStateIconColor(c, Tone.Error))
        }
    }

    @Test
    fun anErrorIsAnnouncedAssertivelyAndNeutralIsNotALiveRegion() {
        assertEquals(LiveRegionMode.Assertive, emptyStateLiveRegion(Tone.Error))
        assertNull(emptyStateLiveRegion(Tone.Neutral))
    }
}
