package hu.toliver.matutine.settings

import androidx.compose.ui.input.key.Key
import hu.toliver.matutine.edition.EditionStory
import hu.toliver.matutine.edition.EditionTranscript
import hu.toliver.matutine.edition.StoryRank
import hu.toliver.matutine.edition.dayLinesFromInterests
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

    @Test
    fun ctrlEnterKeyBindingGeneratesEvenWhenTextFieldFocused() {
        var backed = 0
        var generated = 0
        val keys = interestsKeyBindings(onBack = { backed += 1 }, onGenerate = { generated += 1 })
        assertEquals(listOf("Ctrl Enter", "Esc"), keys.map { it.shortcut.label })
        val ctrlEnter = KeyPress(Key.Enter, character = null, ctrl = true, alt = false, shift = false)
        resolveKeyBinding(keys, ctrlEnter, textFieldFocused = true)?.run?.invoke()
        assertEquals(1, generated)
        assertEquals(0, backed)
    }

    @Test
    fun staticCommandsIncludeGenerateFirstWhenProvided() {
        var generated = 0
        val source = interestsCommandSource(
            selected = emptyList(),
            freeLine = "",
            onBack = {},
            onToggleChoice = {},
            onAddOwnTopic = {},
            onRemoveOwnTopic = {},
            themeMode = ThemeMode.Light,
            onSelectTheme = {},
            onGenerate = { generated += 1 },
        )
        val rows = commandRowsFor(source, "")
        assertEquals(
            listOf("Generate today's edition", "Back", "Theme: Dark", "Theme: Follow system"),
            rows.map { it.label },
        )
        assertEquals("Ctrl Enter", rows.first().shortcut?.label)
        rows.first().run()
        assertEquals(1, generated)
    }

    @Test
    fun previewWithNoTopicsPromptsReaderToPickOne() {
        val stories = listOf(
            EditionStory("Central banks pause", "Wire", "Finance update", "", StoryRank.lead),
        )
        val preview = buildInterestsPreview(emptyList(), stories)
        assertFalse(preview.hasTopics)
        assertNull(preview.lead)
        assertTrue(preview.then.isEmpty())
        assertTrue(preview.unmatchedTopics.isEmpty())
    }

    @Test
    fun previewWithNoMatchingStoryReportsNoneAndUnmatchedTopics() {
        val stories = listOf(
            EditionStory("Harbor ferries resume", "Local", "Morning schedule", "", StoryRank.lead),
        )
        val preview = buildInterestsPreview(listOf("Technology", "bike"), stories)
        assertTrue(preview.hasTopics)
        assertNull(preview.lead)
        assertTrue(preview.then.isEmpty())
        assertEquals(listOf("Technology", "bike"), preview.unmatchedTopics)
        assertEquals("No story today matches “Technology”, “bike”.", previewUnmatchedText(preview.unmatchedTopics))
        assertFalse(previewShowsUnmatchedTopics(preview))
    }

    @Test
    fun previewOrdersByMostMatchedTopicsThenRankAndCapsThenAtThree() {
        val stories = listOf(
            EditionStory("Story 1", "Wire", "Finance news", "", StoryRank.lead),
            EditionStory("Story 2", "Wire", "Technology update", "", StoryRank.secondary),
            EditionStory("Story 3", "Wire", "Technology and Finance outlook", "", StoryRank.secondary),
            EditionStory("Story 4", "Wire", "More technology hiring", "", StoryRank.note),
            EditionStory("Story 5", "Wire", "Finance rates", "", StoryRank.note),
            EditionStory("Story 6", "Wire", "Technology hardware", "", StoryRank.note),
        )
        val preview = buildInterestsPreview(listOf("Technology", "Finance", "bike"), stories)
        assertTrue(preview.hasTopics)
        assertEquals("Story 3", preview.lead?.story?.headline)
        assertEquals(listOf("Technology", "Finance"), preview.lead?.matches)
        assertEquals("Matches “Technology”, “Finance”", previewMatchesText(preview.lead!!.matches))
        assertEquals(
            listOf("Story 1", "Story 2", "Story 4"),
            preview.then.map { it.story.headline },
        )
        assertEquals(listOf("Matches “Finance”", "Matches “Technology”", "Matches “Technology”"), preview.then.map { previewMatchesText(it.matches) })
        assertEquals(listOf("bike"), preview.unmatchedTopics)
        assertEquals("No story today matches “bike”.", previewUnmatchedText(preview.unmatchedTopics))
        assertTrue(previewShowsUnmatchedTopics(preview))
    }

    @Test
    fun draftFromTopicsWithExplicitEmptyDayLinesKeepsManyOwnTopics() {
        val draft = draftFromTopics(
            topics = listOf("Technology", "bike", "Rust", "Kotlin"),
            dayLines = emptyList(),
        )
        assertEquals(listOf("Technology"), draft.selected)
        assertEquals(listOf("bike", "Rust", "Kotlin"), draft.ownTopics)
        assertEquals(listOf(""), draft.dayLines)
    }

    @Test
    fun draftFromTopicsWithExplicitDayLinesSeparatesChoicesManyOwnTopicsAndDayLines() {
        val draft = draftFromTopics(
            topics = listOf("Technology", "Finance", "bike", "Rust", "Dentist at three", "Call Alex"),
            dayLines = listOf("Dentist at three", "Call Alex"),
        )
        assertEquals(listOf("Technology", "Finance"), draft.selected)
        assertEquals(listOf("bike", "Rust"), draft.ownTopics)
        assertEquals(listOf("Dentist at three", "Call Alex"), draft.dayLines)

        val overlapChoice = draftFromTopics(
            topics = listOf("Finance"),
            dayLines = listOf("Finance"),
        )
        assertEquals(emptyList(), overlapChoice.selected)
        assertEquals(emptyList(), overlapChoice.ownTopics)
        assertEquals(listOf("Finance"), overlapChoice.dayLines)

        val overlapOwnAndDay = draftFromTopics(
            topics = listOf("bike", "bike"),
            dayLines = listOf("bike"),
        )
        assertEquals(emptyList(), overlapOwnAndDay.selected)
        assertEquals(listOf("bike"), overlapOwnAndDay.ownTopics)
        assertEquals(listOf("bike"), overlapOwnAndDay.dayLines)
    }

    @Test
    fun addingAndRemovingMultipleOwnTopicsAndEditingDayLinesRoundTripsCleanly() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        var selected = listOf("Science")
        var ownTopics = emptyList<String>()
        var dayLines = listOf("")

        assertNull(addOwnTopicTo(selected, ownTopics, "   "))

        addOwnTopicTo(selected, ownTopics, "  bike  ")!!.let { (nextSelected, nextOwn) ->
            selected = nextSelected
            ownTopics = nextOwn
        }
        addOwnTopicTo(selected, ownTopics, "Rust")!!.let { (nextSelected, nextOwn) ->
            selected = nextSelected
            ownTopics = nextOwn
        }
        addOwnTopicTo(selected, ownTopics, "Kotlin")!!.let { (nextSelected, nextOwn) ->
            selected = nextSelected
            ownTopics = nextOwn
        }
        // Case-insensitive duplicate own topic does not duplicate the chip.
        addOwnTopicTo(selected, ownTopics, "BIKE")!!.let { (nextSelected, nextOwn) ->
            selected = nextSelected
            ownTopics = nextOwn
        }
        // Case-insensitive preset name toggles on the preset chip instead of an own-topic chip.
        addOwnTopicTo(selected, ownTopics, "finance")!!.let { (nextSelected, nextOwn) ->
            selected = nextSelected
            ownTopics = nextOwn
        }
        assertEquals(listOf("Science", "Finance"), selected)
        assertEquals(listOf("bike", "Rust", "Kotlin"), ownTopics)

        ownTopics = removeOwnTopicFrom(ownTopics, "Rust")
        assertEquals(listOf("bike", "Kotlin"), ownTopics)

        dayLines = listOf("Dentist at three", "", "Call Alex")
        val savedPayloads = mutableListOf<Pair<List<String>, List<String>>>()
        val controller = InterestsDraftController(emptyList(), emptyList())

        scope.launch {
            controller.save(
                question = InterestQuestion.Topics,
                currentTopics = { topicsFromInterests(selected, ownTopics, dayLines) },
                currentDayLines = { dayLinesFromInterests(dayLines) },
                saver = { t, d ->
                    savedPayloads += t to d
                    true
                },
            )
        }
        assertEquals(1, savedPayloads.size)
        val (persistedTopics, persistedDayLines) = savedPayloads.single()
        assertEquals(
            listOf("Science", "Finance", "bike", "Kotlin", "Dentist at three", "Call Alex"),
            persistedTopics,
        )
        assertEquals(listOf("Dentist at three", "Call Alex"), persistedDayLines)

        val rehydrated = draftFromTopics(persistedTopics, persistedDayLines)
        assertEquals(listOf("Science", "Finance"), rehydrated.selected)
        assertEquals(listOf("bike", "Kotlin"), rehydrated.ownTopics)
        assertEquals(listOf("Dentist at three", "Call Alex"), rehydrated.dayLines)

        // Changing a day line into an own topic keeps `topics` identical while changing `dayLines`;
        // the controller still persists the new `dayLines` partition.
        ownTopics = ownTopics + "Call Alex"
        dayLines = listOf("Dentist at three")
        scope.launch {
            controller.save(
                question = InterestQuestion.DayLines,
                currentTopics = { topicsFromInterests(selected, ownTopics, dayLines) },
                currentDayLines = { dayLinesFromInterests(dayLines) },
                saver = { t, d ->
                    savedPayloads += t to d
                    true
                },
            )
        }
        assertEquals(2, savedPayloads.size)
        assertEquals(listOf("Dentist at three"), savedPayloads.last().second)
    }

    @Test
    fun dynamicCommandsSupportMultipleOwnTopicsForRemoveAndSuppressDuplicateAdd() {
        val removedOwn = mutableListOf<String>()
        val addedOwn = mutableListOf<String>()
        val source = interestsCommandSource(
            selected = listOf("Technology"),
            ownTopics = listOf("bike", "Kotlin"),
            onBack = {},
            onToggleChoice = {},
            onAddOwnTopic = { addedOwn += it },
            onRemoveOwnTopic = { removedOwn += it },
        )

        val kotlinRows = commandRowsFor(source, "kotlin")
        assertEquals(listOf("Remove topic: Kotlin"), kotlinRows.map { it.label })
        kotlinRows.single().run()
        assertEquals(listOf("Kotlin"), removedOwn)

        val bikeRows = commandRowsFor(source, "bike")
        assertEquals(listOf("Remove topic: bike"), bikeRows.map { it.label })
        bikeRows.single().run()
        assertEquals(listOf("Kotlin", "bike"), removedOwn)

        val newOwnRows = commandRowsFor(source, "rust")
        assertEquals(listOf("Add a topic: “rust”"), newOwnRows.map { it.label })
        newOwnRows.single().run()
        assertEquals(listOf("rust"), addedOwn)
    }
}
