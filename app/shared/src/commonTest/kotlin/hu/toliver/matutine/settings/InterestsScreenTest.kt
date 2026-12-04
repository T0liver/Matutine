package hu.toliver.matutine.settings

import androidx.compose.ui.input.key.Key
import hu.toliver.matutine.edition.EditionTranscript
import hu.toliver.matutine.edition.topicsFromInterests
import hu.toliver.matutine.ui.components.shell.KeyPress
import hu.toliver.matutine.ui.components.shell.commandRowsFor
import hu.toliver.matutine.ui.components.shell.resolveKeyBinding
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.ThemeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InterestsScreenTest {

    @Test
    fun draftFromTopicsSplitsKnownChoicesOneOwnTopicAndDayLines() {
        val draft = draftFromTopics(listOf("Technology", "bike", "Dentist at three", "Finance", "Call Alex"))
        assertEquals(listOf("Technology", "Finance"), draft.selected)
        assertEquals("bike", draft.freeLine)
        assertEquals(listOf("Dentist at three", "Call Alex"), draft.dayLines)
    }

    @Test
    fun draftFromTopicsProvidesOneEmptyDayLineWhenNoneSaved() {
        val draft = draftFromTopics(listOf("Science"))
        assertEquals(listOf("Science"), draft.selected)
        assertEquals("", draft.freeLine)
        assertEquals(listOf(""), draft.dayLines)
    }

    @Test
    fun topicsFromInterestsRoundTripsThroughDraftFromTopics() {
        val saved = topicsFromInterests(
            selectedChoices = listOf("Science", "Local"),
            freeLine = "  Rust  ",
            dayLines = listOf("", "Dentist at three", "   "),
        )
        assertEquals(listOf("Science", "Local", "Rust", "Dentist at three"), saved)
        val rehydrated = draftFromTopics(saved)
        assertEquals(listOf("Science", "Local"), rehydrated.selected)
        assertEquals("Rust", rehydrated.freeLine)
        assertEquals(listOf("Dentist at three"), rehydrated.dayLines)
    }

    @Test
    fun dayLineSemanticLabelIsOneBased() {
        assertEquals("Day line 1", dayLineSemanticLabel(0))
        assertEquals("Day line 3", dayLineSemanticLabel(2))
    }

    @Test
    fun removableTopicDescriptionNamesTheTopic() {
        assertEquals("Remove Rust", removableTopicDescription("Rust"))
    }

    @Test
    fun dayLineDebounceDerivesFromMotionToken() {
        assertEquals(MatutineMotion.standard.durationMillis * 3L, DAY_LINE_DEBOUNCE_MILLIS)
        assertEquals(600L, DAY_LINE_DEBOUNCE_MILLIS)
    }

    @Test
    fun escapeKeyBindingRunsBack() {
        var backed = 0
        val keys = interestsKeyBindings(onBack = { backed += 1 })
        val press = KeyPress(Key.Escape, character = null, ctrl = false, alt = false, shift = false)
        resolveKeyBinding(keys, press, textFieldFocused = true)?.run?.invoke()
        assertEquals(1, backed)
    }

    @Test
    fun staticCommandsIncludeBackAndNonCurrentThemes() {
        val source = interestsCommandSource(
            selected = emptyList(),
            freeLine = "",
            onBack = {},
            onToggleChoice = {},
            onAddOwnTopic = {},
            onRemoveOwnTopic = {},
            themeMode = ThemeMode.Light,
            onSelectTheme = {},
        )
        assertEquals(
            listOf("Back", "Theme: Dark", "Theme: Follow system"),
            commandRowsFor(source, "").map { it.label },
        )
    }

    @Test
    fun dynamicCommandsRequireTwoCharsAndOfferAddRemoveAndCustomTopic() {
        val toggled = mutableListOf<String>()
        val addedOwn = mutableListOf<String>()
        var removedOwn = 0
        val source = interestsCommandSource(
            selected = listOf("Technology"),
            freeLine = "bike",
            onBack = {},
            onToggleChoice = { toggled += it },
            onAddOwnTopic = { addedOwn += it },
            onRemoveOwnTopic = { removedOwn += 1 },
        )

        assertTrue(
            interestsDynamicCommands("t", listOf("Technology"), "bike", {}, {}, {}).isEmpty(),
        )

        val techRows = commandRowsFor(source, "tech")
        assertEquals(
            listOf("Remove topic: Technology", "Add a topic: “tech”"),
            techRows.map { it.label },
        )
        techRows.first().run()
        assertEquals(listOf("Technology"), toggled)
        techRows.last().run()
        assertEquals(listOf("tech"), addedOwn)

        val exactChoiceRows = commandRowsFor(source, "biology")
        assertEquals(listOf("Add topic: Biology"), exactChoiceRows.map { it.label })

        val ownRows = commandRowsFor(source, "bike")
        assertEquals(listOf("Remove topic: bike"), ownRows.map { it.label })
        ownRows.first().run()
        assertEquals(1, removedOwn)
    }

    @Test
    fun dynamicChoiceCommandsCapAtThree() {
        val rows = interestsDynamicCommands(
            query = "o",
            selected = emptyList(),
            freeLine = "",
            onToggleChoice = {},
            onAddOwnTopic = {},
            onRemoveOwnTopic = {},
        )
        assertTrue(rows.isEmpty())

        val multi = interestsDynamicCommands(
            query = "e",
            selected = emptyList(),
            freeLine = "",
            onToggleChoice = {},
            onAddOwnTopic = {},
            onRemoveOwnTopic = {},
        )
        assertTrue(multi.isEmpty())

        // "ce" matches "Finance" and "Science" (2) plus "Add a topic: “ce”"
        val ce = interestsDynamicCommands(
            query = "ce",
            selected = emptyList(),
            freeLine = "",
            onToggleChoice = {},
            onAddOwnTopic = {},
            onRemoveOwnTopic = {},
        )
        assertEquals(
            listOf("Add topic: Finance", "Add topic: Science", "Add a topic: “ce”"),
            ce.map { it.label },
        )
        assertNull(ce.first().shortcut)
    }

    @Test
    fun draftSaveShowsSavedOnlyOnChangedQuestionAndClearsBothErrorsOnSuccess() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val controller = InterestsDraftController(emptyList())
        var current = listOf("Dentist at three")
        var firstResult: Boolean? = null
        var secondResult: Boolean? = null

        scope.launch {
            firstResult = controller.save(InterestQuestion.DayLines, { current }) { false }
        }
        assertEquals(false, firstResult)
        assertEquals(EditionTranscript.SAVE_FAILED, controller.errorQ2)
        assertFalse(controller.showSavedQ2)
        assertNull(controller.errorQ1)

        current = listOf("Technology", "Dentist at three")
        scope.launch {
            secondResult = controller.save(InterestQuestion.Topics, { current }) { true }
        }
        assertEquals(true, secondResult)
        assertNull(controller.errorQ1)
        assertNull(controller.errorQ2)
        assertTrue(controller.showSavedQ1)
        assertEquals(1, controller.savedCountQ1)
        assertFalse(controller.showSavedQ2)
        assertEquals(0, controller.savedCountQ2)
        assertEquals(listOf("Technology", "Dentist at three"), controller.lastPersistedTopics)
    }

    @Test
    fun backFlushesPendingDayLineAndAllowsSecondBackAfterFailure() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val controller = InterestsDraftController(listOf("Technology"))
        assertTrue(controller.shouldReturnImmediatelyOnBack(hasDraftSaver = true))
        assertTrue(controller.shouldReturnImmediatelyOnBack(hasDraftSaver = false))

        controller.markDayLinePending()
        assertFalse(controller.shouldReturnImmediatelyOnBack(hasDraftSaver = true))

        val savedPayloads = mutableListOf<List<String>>()
        val current = listOf("Technology", "Dentist at three")
        var firstBackAllowed: Boolean? = null
        scope.launch {
            firstBackAllowed = controller.flushOnBack({ current }) { topics ->
                savedPayloads += topics
                false
            }
        }
        assertEquals(false, firstBackAllowed)
        assertFalse(controller.pendingDayLineSave)
        assertEquals(EditionTranscript.SAVE_FAILED, controller.errorQ2)
        assertEquals(listOf(listOf("Technology", "Dentist at three")), savedPayloads)
        assertTrue(controller.shouldReturnImmediatelyOnBack(hasDraftSaver = true))

        controller.markDayLinePending()
        var secondBackAllowed: Boolean? = null
        scope.launch {
            secondBackAllowed = controller.flushOnBack({ current }) { topics ->
                savedPayloads += topics
                true
            }
        }
        assertEquals(true, secondBackAllowed)
        assertFalse(controller.pendingDayLineSave)
        assertNull(controller.errorQ2)
        assertTrue(controller.showSavedQ2)
        assertEquals(listOf("Technology", "Dentist at three"), controller.lastPersistedTopics)
    }

    @Test
    fun backWaitsForInFlightSaveBeforeReturning() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val controller = InterestsDraftController(emptyList())
        val gate = CompletableDeferred<Unit>()
        val current = listOf("Science")
        var saveResult: Boolean? = null
        var backResult: Boolean? = null

        scope.launch {
            saveResult = controller.save(InterestQuestion.Topics, { current }) {
                gate.await()
                true
            }
        }
        assertFalse(controller.shouldReturnImmediatelyOnBack(hasDraftSaver = true))

        scope.launch {
            backResult = controller.flushOnBack({ current }) { true }
        }
        assertNull(backResult)

        gate.complete(Unit)
        assertEquals(true, saveResult)
        assertEquals(true, backResult)
    }

    @Test
    fun backStaysOnInFlightFailureAndAllowsSubsequentBack() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val controller = InterestsDraftController(emptyList())
        val gate = CompletableDeferred<Unit>()
        val current = listOf("Science")
        var saveResult: Boolean? = null
        var firstBackResult: Boolean? = null
        var secondBackResult: Boolean? = null

        scope.launch {
            saveResult = controller.save(InterestQuestion.DayLines, { current }) {
                gate.await()
                false
            }
        }
        scope.launch {
            firstBackResult = controller.flushOnBack({ current }) { true }
        }
        assertNull(firstBackResult)

        gate.complete(Unit)
        assertEquals(false, saveResult)
        assertEquals(false, firstBackResult)
        assertEquals(EditionTranscript.SAVE_FAILED, controller.errorQ2)
        assertTrue(controller.shouldReturnImmediatelyOnBack(hasDraftSaver = true))

        scope.launch {
            secondBackResult = controller.flushOnBack({ current }) { true }
        }
        assertEquals(true, secondBackResult)
    }
}
