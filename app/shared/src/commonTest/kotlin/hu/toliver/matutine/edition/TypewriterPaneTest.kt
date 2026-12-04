package hu.toliver.matutine.edition

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.contentMaxWidth
import hu.toliver.matutine.ui.theme.gutter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TypewriterPaneTest {

    @Test
    fun canDiscardDefaultsToTrueAndCanBeDisabled() {
        val defaultPane = TypewriterPane(
            text = "Matutine",
            saved = false,
            error = null,
            onTextChange = {},
            onPause = {},
            onDiscard = {},
            onEscape = {},
        )
        assertTrue(defaultPane.canDiscard)

        val disabledPane = TypewriterPane(
            text = "Matutine",
            saved = false,
            error = null,
            onTextChange = {},
            onPause = {},
            onDiscard = {},
            onEscape = {},
            canDiscard = false,
        )
        assertFalse(disabledPane.canDiscard)
    }

    @Test
    fun onSaveNowDefaultsToOnPauseWithCurrentText() {
        val paused = mutableListOf<String>()
        val pane = TypewriterPane(
            text = "Draft text",
            saved = false,
            error = null,
            onTextChange = {},
            onPause = { paused += it },
            onDiscard = {},
            onEscape = {},
        )

        pane.onSaveNow()

        assertEquals(listOf("Draft text"), paused)
    }

    @Test
    fun customOnSaveNowOverridesDefaultPauseCallback() {
        val paused = mutableListOf<String>()
        var savedNow = 0
        val pane = TypewriterPane(
            text = "Draft text",
            saved = false,
            error = null,
            onTextChange = {},
            onPause = { paused += it },
            onDiscard = {},
            onEscape = {},
            onSaveNow = { savedNow += 1 },
        )

        pane.onSaveNow()

        assertEquals(1, savedNow)
        assertTrue(paused.isEmpty())
    }

    @Test
    fun typewriterDimensionsMatchSpecSectionFourFour() {
        assertEquals(1_000L, TypewriterPauseMillis)
        assertEquals(112.dp, TypewriterRankGutterWidth)
        assertEquals(664.dp, TypewriterEditorMaxWidthWide)
        assertEquals(700.dp, TypewriterEditorMaxWidthExpanded)
        assertEquals(280.dp, TypewriterAsideWidth)

        // Wide sheet + gap + aside + Expanded gutters fill the 1200dp container exactly.
        val expandedInner = contentMaxWidth(WidthClass.Expanded) - gutter(WidthClass.Expanded) * 2
        val wideRow = TypewriterRankGutterWidth + TypewriterEditorMaxWidthWide + Space.s12 + TypewriterAsideWidth
        assertEquals(expandedInner, wideRow)
    }

    @Test
    fun mediumShellFillsBetweenGuttersAndExpandedUses1200dp() {
        assertEquals(Dp.Infinity, typewriterShellMaxWidth(WidthClass.Medium))
        assertEquals(1200.dp, typewriterShellMaxWidth(WidthClass.Expanded))
    }

    @Test
    fun savedBannerShowsOnlyOnCompletedSaveAndNeverReFlashesAfterExpiryOrDiscard() {
        val initial = TypewriterSavedBanner()
        // Opening with saved = false stays hidden.
        val opened = nextTypewriterSavedBanner(initial, saved = false, error = null)
        assertFalse(opened.shown)
        assertEquals(0, opened.event)

        // Completed save (false -> true) triggers the banner.
        val afterSave = nextTypewriterSavedBanner(opened, saved = true, error = null)
        assertTrue(afterSave.shown)
        assertEquals(1, afterSave.event)

        // After the 2.2s timer expires, resizing (saved stays true) must not re-show it.
        val expired = afterSave.copy(shown = false)
        val afterResize = nextTypewriterSavedBanner(expired, saved = true, error = null)
        assertFalse(afterResize.shown)
        assertEquals(1, afterResize.event)

        // A failed save hides the banner and keeps prevSaved; clearing the error on discard must not flash Saved.
        val afterError = nextTypewriterSavedBanner(afterResize, saved = true, error = EditionTranscript.SAVE_FAILED)
        assertFalse(afterError.shown)
        val afterDiscardWithErrorCleared = nextTypewriterSavedBanner(afterError, saved = true, error = null)
        assertFalse(afterDiscardWithErrorCleared.shown)
        assertEquals(1, afterDiscardWithErrorCleared.event)

        // Editing resets saved to false, allowing the next completed save to show the banner again.
        val editing = nextTypewriterSavedBanner(afterDiscardWithErrorCleared, saved = false, error = null)
        assertFalse(editing.shown)
        assertFalse(editing.prevSaved)
        val secondSave = nextTypewriterSavedBanner(editing, saved = true, error = null)
        assertTrue(secondSave.shown)
        assertEquals(2, secondSave.event)
    }

    @Test
    fun savedBannerShowsWhenCallerStartsWithSavedTrue() {
        val startedSaved = nextTypewriterSavedBanner(TypewriterSavedBanner(), saved = true, error = null)
        assertTrue(startedSaved.shown)
        assertEquals(1, startedSaved.event)
    }

    @Test
    fun manualSaveReShowsBannerOnUnchangedSyncSaveButNotWhileAsyncSaveInFlight() {
        val expired = TypewriterSavedBanner(shown = false, event = 1, prevSaved = true)

        // Sync no-op Ctrl+S (saved stays true, no error): forceShow re-shows Saved.
        val resavedSync = nextTypewriterSavedBanner(expired, saved = true, error = null, forceShow = true)
        assertTrue(resavedSync.shown)
        assertEquals(2, resavedSync.event)

        // Async save in flight (saved is false until completion): forceShow must NOT show Saved early.
        val inFlight = nextTypewriterSavedBanner(expired, saved = false, error = null, forceShow = true)
        assertFalse(inFlight.shown)
        assertEquals(1, inFlight.event)
    }

    @Test
    fun ranksDefaultToEmptyAndPreserveProvidedSlots() {
        val defaultPane = TypewriterPane(
            text = "Matutine",
            saved = false,
            error = null,
            onTextChange = {},
            onPause = {},
            onDiscard = {},
            onEscape = {},
        )
        assertTrue(defaultPane.ranks.isEmpty())

        val slots = listOf(StoryRank.lead, StoryRank.secondary, StoryRank.secondary, StoryRank.note)
        val rankedPane = TypewriterPane(
            text = "Matutine",
            saved = false,
            error = null,
            onTextChange = {},
            onPause = {},
            onDiscard = {},
            onEscape = {},
            ranks = slots,
        )
        assertEquals(slots, rankedPane.ranks)
    }
}
