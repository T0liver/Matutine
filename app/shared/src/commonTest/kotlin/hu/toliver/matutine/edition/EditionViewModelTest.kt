package hu.toliver.matutine.edition

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlin.coroutines.Continuation
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditionViewModelTest {
    private val edition = Edition(
        id = "morning-2026-11-10",
        revision = 2,
        dayKey = "2026-11-10",
        role = EditionRole.morning,
        mastheadName = "Matutine",
        dateLine = "Tuesday, November 10, 2026",
        isSample = false,
        briefing = "The harbor is open.",
        stories = listOf(
            EditionStory("Lead", "Desk", "Deck.", "https://example.com/lead", StoryRank.lead),
        ),
        events = listOf(EditionEvent("Standup", "09:00")),
        tasks = listOf(EditionTask("Milk")),
    )

    private val extra = Edition(
        id = "extra-2026-11-10-1",
        revision = 1,
        dayKey = "2026-11-10",
        role = EditionRole.extra,
        mastheadName = "Matutine",
        dateLine = "Tuesday, November 10, 2026",
        isSample = false,
        briefing = "Afternoon ships docked.",
        stories = listOf(
            EditionStory("Extra Lead", "Wire", "Extra deck.", "https://example.com/extra", StoryRank.lead),
        ),
        events = emptyList(),
        tasks = emptyList(),
    )

    @Test
    fun openTypewriterCapturesOpeningTranscriptAndDisablesCanDiscard() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))

        val opening = viewModel.openTypewriter()

        assertEquals(EditionTranscript.render(edition), opening)
        assertFalse(viewModel.canDiscardTypewriter(opening))
        assertNull(viewModel.typewriterError)
    }

    @Test
    fun canDiscardReflectsComparisonWithOpeningTextAcrossEditsSavesDiscardAndUndo() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()
        val firstEdit = rewritten("First edit.")
        val secondEdit = rewritten("Second edit.")

        assertFalse(viewModel.canDiscardTypewriter(opening))

        // Unsaved local edit immediately enables Discard changes.
        assertTrue(viewModel.canDiscardTypewriter(firstEdit))

        // Completed saves do not reset the opening text; Discard stays enabled.
        viewModel.saveTypewriter(firstEdit)
        assertTrue(viewModel.canDiscardTypewriter(firstEdit))

        viewModel.saveTypewriter(secondEdit)
        assertTrue(viewModel.canDiscardTypewriter(secondEdit))

        // Discarding returns text to the opening transcript, disabling Discard changes.
        val restored = viewModel.discardTypewriter()
        assertEquals(opening, restored)
        assertFalse(viewModel.canDiscardTypewriter(restored))

        // Ctrl+Z undoing the discard restores the pre-discard text and re-enables Discard changes.
        assertTrue(viewModel.canDiscardTypewriter(secondEdit))

        // Saving the undone text and discarding a second time still restores the original opening text.
        viewModel.saveTypewriter(secondEdit)
        val restoredAgain = viewModel.discardTypewriter()
        assertEquals(opening, restoredAgain)
        assertFalse(viewModel.canDiscardTypewriter(restoredAgain))
    }

    @Test
    fun canDiscardIsFalseWhenEditionIsNotReady() {
        val loadGate = CompletableDeferred<Unit>()
        val repository = RecordingEditionRepository(edition).apply { this.loadGate = loadGate }
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))

        assertTrue(viewModel.state is EditionUiState.Loading)
        assertFalse(viewModel.canDiscardTypewriter("anything"))
        assertEquals("", viewModel.openTypewriter())
        assertEquals("", viewModel.discardTypewriter())
    }

    @Test
    fun discardAfterSeveralSavesRestoresAndPersistsTheOpeningTranscript() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()

        viewModel.saveTypewriter(rewritten("First save."))
        viewModel.saveTypewriter(rewritten("Second save."))
        viewModel.saveTypewriter(rewritten("Third save."))

        assertEquals("Third save.", (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals("Third save.", repository.storedMorning.briefing)
        assertEquals(3, repository.morningUpdateCalls)

        var discardPersisted = false
        val restored = viewModel.discardTypewriter { saved -> discardPersisted = saved }

        assertEquals(opening, restored)
        assertTrue(discardPersisted)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
        assertEquals(4, repository.morningUpdateCalls)
        assertNull(viewModel.typewriterError)
        assertFalse(viewModel.canDiscardTypewriter(restored))
    }

    @Test
    fun discardWithoutExplicitOpenTypewriterStillRestoresInitialEditionAfterSaves() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))

        viewModel.saveTypewriter(rewritten("First save."))
        viewModel.saveTypewriter(rewritten("Second save."))
        assertEquals(2, repository.morningUpdateCalls)

        val restored = viewModel.discardTypewriter()

        assertEquals(EditionTranscript.render(edition), restored)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
        assertEquals(3, repository.morningUpdateCalls)
    }

    @Test
    fun inFlightSaveCannotOverwriteADiscardAfterPriorSaves() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()

        viewModel.saveTypewriter(rewritten("First save."))
        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        var inFlightSaveResult: Boolean? = null
        viewModel.saveTypewriter(rewritten("In-flight save.")) { inFlightSaveResult = it }

        val restored = viewModel.discardTypewriter()
        gate.complete(Unit)

        assertEquals(opening, restored)
        assertEquals(false, inFlightSaveResult)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
        assertNull(viewModel.typewriterError)
    }

    @Test
    fun inFlightSaveThatAlreadyWroteRemotelyIsRevertedByDiscardEvenWhenClientStateMatchesOpening() {
        val repository = RecordingEditionRepository(edition).apply { writeBeforeGate = true }
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()

        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        var staleResult: Boolean? = null
        viewModel.saveTypewriter(rewritten("Already on server.")) { staleResult = it }

        // Server copy already changed while the HTTP response is still in flight; client state is still `edition`.
        assertEquals("Already on server.", repository.storedMorning.briefing)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)

        var discardPersisted = false
        val restored = viewModel.discardTypewriter { discardPersisted = it }
        gate.complete(Unit)

        assertEquals(opening, restored)
        assertEquals(false, staleResult)
        assertTrue(discardPersisted)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
        assertNull(viewModel.typewriterError)
    }

    @Test
    fun nonCancellableStaleSaveCompletionIsDroppedByGenerationCheck() {
        val pendingSaves = ArrayDeque<Pair<Edition, Continuation<Result<Edition>>>>()
        val repository = object : RecordingEditionRepository(edition) {
            override suspend fun updateMorningEdition(edition: Edition): Result<Edition> =
                suspendCoroutine { cont -> pendingSaves.addLast(edition to cont) }
        }
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()

        var staleResult: Boolean? = null
        viewModel.saveTypewriter(rewritten("Stale save.")) { staleResult = it }
        assertEquals(1, pendingSaves.size)

        var discardPersisted: Boolean? = null
        val restored = viewModel.discardTypewriter { discardPersisted = it }
        assertEquals(opening, restored)

        // Complete the stale in-flight save with `"Stale save."`; generation bump drops it and runs the discard save.
        val (staleIncoming, staleCont) = pendingSaves.removeFirst()
        assertEquals("Stale save.", staleIncoming.briefing)
        staleCont.resume(Result.success(staleIncoming.copy(revision = 99)))
        assertEquals(false, staleResult)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)

        // Now complete the discard save and verify the opening edition wins.
        val (discardIncoming, discardCont) = pendingSaves.removeFirst()
        assertEquals(edition.briefing, discardIncoming.briefing)
        discardCont.resume(Result.success(discardIncoming.copy(revision = 100)))
        assertEquals(true, discardPersisted)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(100, (viewModel.state as EditionUiState.Ready).edition.revision)
    }

    @Test
    fun discardWithoutPersistedEditsClearsErrorWithoutWritingRepository() {
        val repository = RecordingEditionRepository(edition).apply { failSaves = true }
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()

        viewModel.saveTypewriter(rewritten("Unsaved failure."))
        assertEquals(EditionTranscript.SAVE_FAILED, viewModel.typewriterError)
        assertEquals(0, repository.morningUpdateCalls)

        var discardPersisted = true
        val restored = viewModel.discardTypewriter { saved -> discardPersisted = saved }

        assertEquals(opening, restored)
        assertFalse(discardPersisted)
        assertNull(viewModel.typewriterError)
        assertEquals(0, repository.morningUpdateCalls)
    }

    @Test
    fun reopeningTypewriterAfterEscapeUsesSavedTextAsNewOpeningBaseline() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))

        viewModel.openTypewriter()
        val sessionOneFinal = rewritten("Session one final.")
        var closed = false
        viewModel.escapeTypewriter(sessionOneFinal) { closed = true }
        assertTrue(closed)

        val sessionTwoOpening = viewModel.openTypewriter()
        assertEquals(sessionOneFinal, sessionTwoOpening)
        assertFalse(viewModel.canDiscardTypewriter(sessionTwoOpening))

        viewModel.saveTypewriter(rewritten("Session two experiment."))
        assertTrue(viewModel.canDiscardTypewriter(rewritten("Session two experiment.")))

        val restored = viewModel.discardTypewriter()
        assertEquals(sessionOneFinal, restored)
        assertEquals("Session one final.", (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals("Session one final.", repository.storedMorning.briefing)
        assertFalse(viewModel.canDiscardTypewriter(restored))
    }

    @Test
    fun discardOnExtraEditionRestoresAndPersistsExtraOpeningText() {
        val repository = RecordingEditionRepository(edition, extras = listOf(extra))
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))

        viewModel.openExtra(extra.id)
        val extraOpening = viewModel.openTypewriter()
        assertEquals(EditionTranscript.render(extra), extraOpening)

        val editedExtra1 = extraOpening.replace(extra.briefing, "Extra draft 1.")
        val editedExtra2 = extraOpening.replace(extra.briefing, "Extra draft 2.")
        viewModel.saveTypewriter(editedExtra1)
        viewModel.saveTypewriter(editedExtra2)
        assertEquals("Extra draft 2.", repository.storedExtras.single().briefing)
        assertEquals(2, repository.extraUpdateCalls)

        val restored = viewModel.discardTypewriter()

        assertEquals(extraOpening, restored)
        assertEquals(extra.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(extra.briefing, repository.storedExtras.single().briefing)
        assertEquals(3, repository.extraUpdateCalls)
    }

    @Test
    fun discardAfterFailedEscapeStillRestoresOriginalSessionOpeningText() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()

        viewModel.saveTypewriter(rewritten("Saved intermediate."))
        repository.failSaves = true
        var closed = false
        viewModel.escapeTypewriter(rewritten("Failed escape edit.")) { closed = true }
        assertFalse(closed)
        assertEquals(EditionTranscript.SAVE_FAILED, viewModel.typewriterError)

        repository.failSaves = false
        val restored = viewModel.discardTypewriter()

        assertEquals(opening, restored)
        assertNull(viewModel.typewriterError)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
    }

    @Test
    fun failedDiscardSaveSurfacesErrorAndTryAgainFinishesPersistingOpeningText() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()

        viewModel.saveTypewriter(rewritten("Saved edit."))
        assertEquals("Saved edit.", repository.storedMorning.briefing)

        repository.failSaves = true
        var discardPersisted = true
        val restored = viewModel.discardTypewriter { saved -> discardPersisted = saved }

        assertEquals(opening, restored)
        assertFalse(discardPersisted)
        assertEquals(EditionTranscript.SAVE_FAILED, viewModel.typewriterError)
        assertEquals("Saved edit.", (viewModel.state as EditionUiState.Ready).edition.briefing)

        // Clicking "Try again" calls saveTypewriter with the current draft (now `opening`).
        repository.failSaves = false
        var retriedOk = false
        viewModel.saveTypewriter(restored) { ok -> retriedOk = ok }

        assertTrue(retriedOk)
        assertNull(viewModel.typewriterError)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
    }

    @Test
    fun queuedAsyncInFlightSaveIsCancelledBeforeRunningAndDiscardPersistsOpeningText() {
        val dispatcher = QueuedTestDispatcher()
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(dispatcher))
        dispatcher.drain()

        val opening = viewModel.openTypewriter()
        viewModel.saveTypewriter(rewritten("First save."))
        dispatcher.drain()
        assertEquals("First save.", repository.storedMorning.briefing)

        var cancelledSaveResult: Boolean? = null
        viewModel.saveTypewriter(rewritten("Queued stale save.")) { cancelledSaveResult = it }
        // Before the queued coroutine even starts, the reader clicks Discard changes.
        var discardPersisted = false
        val restored = viewModel.discardTypewriter { discardPersisted = it }
        assertEquals(opening, restored)

        dispatcher.drain()

        assertEquals(false, cancelledSaveResult)
        assertTrue(discardPersisted)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
        assertEquals(2, repository.morningUpdateCalls)
    }

    @Test
    fun latchedMustPersistRetriesServerWriteOnTryAgainAndEscapeAfterFailedInFlightDiscard() {
        // Try again path: an in-flight save already wrote to the server while client `state.edition`
        // still equals `edition`; Discard cancels the in-flight save, its own save fails, and a later
        // `Try again` (`saveTypewriter(opening)`) must NOT short-circuit on `updated == ready.edition`.
        val repository = RecordingEditionRepository(edition).apply { writeBeforeGate = true }
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val opening = viewModel.openTypewriter()

        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        viewModel.saveTypewriter(rewritten("Already on server."))
        assertEquals("Already on server.", repository.storedMorning.briefing)
        assertEquals(edition.briefing, (viewModel.state as EditionUiState.Ready).edition.briefing)

        // Network drops before Discard runs, so the discard's own save fails.
        repository.saveGate = null
        repository.failSaves = true
        var discardPersisted = true
        val restored = viewModel.discardTypewriter { discardPersisted = it }
        gate.complete(Unit)

        assertEquals(opening, restored)
        assertFalse(discardPersisted)
        assertEquals(EditionTranscript.SAVE_FAILED, viewModel.typewriterError)
        assertEquals("Already on server.", repository.storedMorning.briefing)

        // Network recovers; `Try again` (`saveTypewriter(restored)`) retries the server write and clears the latch.
        repository.failSaves = false
        var retriedOk = false
        viewModel.saveTypewriter(restored) { retriedOk = it }
        assertTrue(retriedOk)
        assertNull(viewModel.typewriterError)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
        assertEquals(2, repository.morningUpdateCalls)

        // Once `saveEdition` succeeded, the latch is cleared: another save of unchanged `restored` is a no-op.
        viewModel.saveTypewriter(restored)
        assertEquals(2, repository.morningUpdateCalls)

        // Esc path: verify `escapeTypewriter(restored)` likewise honours the latch until `saveEdition` succeeds.
        val gate2 = CompletableDeferred<Unit>()
        repository.saveGate = gate2
        viewModel.saveTypewriter(rewritten("Second remote write."))
        assertEquals("Second remote write.", repository.storedMorning.briefing)

        repository.saveGate = null
        repository.failSaves = true
        viewModel.discardTypewriter()
        gate2.complete(Unit)
        assertEquals(EditionTranscript.SAVE_FAILED, viewModel.typewriterError)

        var closedOnFailedEsc = false
        viewModel.escapeTypewriter(restored) { closedOnFailedEsc = true }
        assertFalse(closedOnFailedEsc)
        assertEquals("Second remote write.", repository.storedMorning.briefing)

        repository.failSaves = false
        var closedOnRetriedEsc = false
        viewModel.escapeTypewriter(restored) { closedOnRetriedEsc = true }
        assertTrue(closedOnRetriedEsc)
        assertNull(viewModel.typewriterError)
        assertEquals(edition.briefing, repository.storedMorning.briefing)
    }

    @Test
    fun discardPassesOpeningStoriesIntoTranscriptApplyEvenAfterIntermediateSaveDeletedStories() {
        val multiStoryEdition = edition.copy(
            stories = listOf(
                EditionStory("Lead Story", "Desk", "Lead deck.", "https://example.com/1", StoryRank.lead),
                EditionStory("Second Story", "Desk", "Second deck.", "https://example.com/2", StoryRank.secondary),
                EditionStory("Third Story", "Desk", "Third deck.", "https://example.com/3", StoryRank.secondary),
                EditionStory("Fourth Story", "Desk", "Fourth deck.", "https://example.com/4", StoryRank.note),
            ),
        )
        val repository = RecordingEditionRepository(multiStoryEdition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))

        val opening = viewModel.openTypewriter()

        // Intermediate save deletes stories 2–4, shrinking `state.edition.stories` down to just `[lead]`.
        val singleStoryEdition = multiStoryEdition.copy(stories = listOf(multiStoryEdition.stories.first()))
        viewModel.saveTypewriter(EditionTranscript.render(singleStoryEdition))
        assertEquals(listOf(StoryRank.lead), (viewModel.state as EditionUiState.Ready).edition.stories.map { it.rank })

        val restored = viewModel.discardTypewriter()

        assertEquals(opening, restored)
        val expectedRanks = listOf(StoryRank.lead, StoryRank.secondary, StoryRank.secondary, StoryRank.note)
        assertEquals(expectedRanks, (viewModel.state as EditionUiState.Ready).edition.stories.map { it.rank })
        assertEquals(expectedRanks, repository.storedMorning.stories.map { it.rank })
    }

    @Test
    fun retryFeedKeepsCustomNameWeightAndOnAcrossRemoveAndRestore() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val address = "https://feeds.example/desk.rss"

        viewModel.addFeed(address)
        viewModel.updateFeedName(0, "City desk")
        viewModel.updateFeedWeight(0, SourceWeight.Less)
        viewModel.updateFeedOn(0, false)

        val before = viewModel.feedEntries.single()
        assertEquals("City desk", before.name)
        assertEquals(SourceWeight.Less, before.weight)
        assertFalse(before.on)

        viewModel.retryFeed(0)

        val after = viewModel.feedEntries.single()
        assertEquals(address, after.address)
        assertEquals("City desk", after.name)
        assertEquals(SourceWeight.Less, after.weight)
        assertFalse(after.on)
        assertNull(viewModel.feedFieldError)
        assertEquals(after, repository.savedFeedEntries().single())
    }

    @Test
    fun retryFeedKeepsCustomFieldsWhenReFetchFails() {
        val repository = RecordingEditionRepository(edition)
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))
        val address = "https://feeds.example/wire.atom"

        viewModel.addFeed(address)
        viewModel.updateFeedName(0, "Wire room")
        viewModel.updateFeedWeight(0, SourceWeight.Less)
        viewModel.updateFeedOn(0, false)

        val savedBefore = repository.savedFeedEntries().single()
        assertEquals("Wire room", savedBefore.name)
        assertEquals(SourceWeight.Less, savedBefore.weight)
        assertFalse(savedBefore.on)

        repository.failRetryFeedReFetch = true
        viewModel.retryFeed(0)

        val expected = SourceEntry(
            address = address,
            name = "Wire room",
            weight = SourceWeight.Less,
            on = false,
        )
        assertEquals(expected, viewModel.feedEntries.single())
        assertEquals(expected, repository.savedFeedEntries().single())
        assertEquals(FEED_DIDNT_LOAD, viewModel.feedFieldError)
    }

    @Test
    fun generateAndNewEditionNowResetTypewriterBaselineAndClearNewSourceMarkers() {
        val regenerated = edition.copy(revision = 3, briefing = "Regenerated morning.")
        val repository = object : RecordingEditionRepository(edition) {
            override suspend fun generateToday(): Result<Edition> {
                storedMorning = regenerated
                return Result.success(regenerated)
            }
        }
        val viewModel = EditionViewModel(repository, CoroutineScope(Dispatchers.Unconfined))

        viewModel.openTypewriter()
        viewModel.addFeed("https://dev-wire.example/atom.xml")
        viewModel.addCalendar("https://calendar.example/work.ics")
        assertEquals(setOf("https://dev-wire.example/atom.xml"), viewModel.newFeedUrls)
        assertEquals(setOf("https://calendar.example/work.ics"), viewModel.newCalendarUrls)

        viewModel.generate()

        assertTrue(viewModel.newFeedUrls.isEmpty())
        assertTrue(viewModel.newCalendarUrls.isEmpty())
        assertFalse(viewModel.canDiscardTypewriter(EditionTranscript.render(regenerated)))

        val refreshedMorning = regenerated.copy(revision = 4, briefing = "Morning after extra.")
        viewModel.openTypewriter()
        viewModel.addFeed("https://metro-wire.example/rss.xml")
        viewModel.addCalendar("https://calendar.example/home.ics")
        repository.storedMorning = refreshedMorning
        repository.storedExtras += extra

        viewModel.newEditionNow()

        assertTrue(viewModel.newFeedUrls.isEmpty())
        assertTrue(viewModel.newCalendarUrls.isEmpty())
        assertFalse(viewModel.canDiscardTypewriter(EditionTranscript.render(refreshedMorning)))
    }

    private fun rewritten(briefing: String): String =
        EditionTranscript.render(edition).replace(edition.briefing, briefing)

    private class QueuedTestDispatcher : CoroutineDispatcher() {
        private val queue = ArrayDeque<Runnable>()

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            queue.addLast(block)
        }

        fun drain() {
            while (queue.isNotEmpty()) {
                queue.removeFirst().run()
            }
        }
    }

    private open class RecordingEditionRepository(
        morning: Edition,
        extras: List<Edition> = emptyList(),
    ) : EditionRepository {
        var storedMorning: Edition = morning
        var storedExtras: MutableList<Edition> = extras.toMutableList()
        private val storedFeeds = mutableListOf<String>()
        private val storedFeedEntries = mutableListOf<SourceEntry>()
        private val storedCalendars = mutableListOf<String>()
        var failRetryFeedReFetch = false
        var morningUpdateCalls: Int = 0
        var extraUpdateCalls: Int = 0
        var failSaves: Boolean = false
        var writeBeforeGate: Boolean = false
        var loadGate: CompletableDeferred<Unit>? = null
        var saveGate: CompletableDeferred<Unit>? = null

        override suspend fun loadCurrentMorningEdition(): Result<Edition> {
            loadGate?.await()
            return Result.success(storedMorning)
        }

        override suspend fun retrySample(): Result<Edition> = Result.success(storedMorning)

        override fun savedFeedUrls(): List<String> = storedFeeds.toList()

        override suspend fun saveFeedUrl(url: String): Result<Unit> {
            storedFeeds.clear()
            storedFeeds += url.trim()
            return Result.success(Unit)
        }

        override fun savedFeedEntries(): List<SourceEntry> =
            alignSourceEntries(storedFeedEntries.toList(), storedFeeds.toList())

        override suspend fun retryFeedEntry(entry: SourceEntry, entries: List<SourceEntry>): Result<Unit> {
            if (failRetryFeedReFetch) {
                return Result.failure(IllegalStateException(FEED_DIDNT_LOAD))
            }
            return saveFeedEntries(entries)
        }

        override suspend fun saveFeedEntries(entries: List<SourceEntry>): Result<Unit> {
            val trimmed = entries
                .map { it.copy(address = it.address.trim(), name = it.name.trim()) }
                .filter { it.address.isNotEmpty() }
            storedFeeds.clear()
            storedFeeds += trimmed.map { it.address }
            storedFeedEntries.clear()
            storedFeedEntries += alignSourceEntries(trimmed, storedFeeds)
            return Result.success(Unit)
        }

        override suspend fun saveFeedUrls(urls: List<String>): Result<Unit> {
            storedFeeds.clear()
            storedFeeds += urls.map { it.trim() }.filter { it.isNotEmpty() }
            val aligned = alignSourceEntries(storedFeedEntries.toList(), storedFeeds)
            storedFeedEntries.clear()
            storedFeedEntries += aligned
            return Result.success(Unit)
        }

        override fun savedCalendarUrls(): List<String> = storedCalendars.toList()

        override suspend fun saveCalendarUrl(url: String): Result<Unit> {
            storedCalendars.clear()
            storedCalendars += url.trim()
            return Result.success(Unit)
        }

        override suspend fun saveCalendarUrls(urls: List<String>): Result<Unit> {
            storedCalendars.clear()
            storedCalendars += urls.map { it.trim() }.filter { it.isNotEmpty() }
            return Result.success(Unit)
        }

        override fun savedCalDavAccount(): CalDavAccount? = null

        override suspend fun saveCalDavAccount(url: String, username: String, password: String): Result<Unit> =
            Result.success(Unit)

        override fun savedTopics(): List<String> = emptyList()

        override fun saveTopics(topics: List<String>) = Unit

        override fun savedNotificationTime(): String = DEFAULT_NOTIFICATION_TIME

        override fun saveNotificationTime(time: String): Result<Unit> = Result.success(Unit)

        override fun savedNotificationBody(): String = EDITION_READY_NOTIFICATION_BODY

        override fun saveNotificationBody(body: String): Result<Unit> = Result.success(Unit)

        override fun savedEditionTheme(): String = DEFAULT_EDITION_THEME

        override fun saveEditionTheme(themeId: String): Result<Unit> = Result.success(Unit)

        override fun savedEditionLayout(): String = DEFAULT_EDITION_LAYOUT

        override fun saveEditionLayout(layoutId: String): Result<Unit> = Result.success(Unit)

        override fun savedGeminiKey(): String = ""

        override fun saveGeminiKey(key: String): Result<Unit> = Result.success(Unit)

        override suspend fun generateToday(): Result<Edition> = Result.success(storedMorning)

        override suspend fun newEditionNow(): Result<Edition> = Result.success(storedMorning)

        override suspend fun loadSameDayExtras(): List<Edition> = storedExtras.toList()

        override suspend fun updateMorningEdition(edition: Edition): Result<Edition> {
            if (writeBeforeGate) {
                if (failSaves) return Result.failure(IllegalStateException("save failed"))
                morningUpdateCalls += 1
                val next = edition.copy(revision = storedMorning.revision + 1)
                storedMorning = next
                saveGate?.await()
                return Result.success(next)
            }
            saveGate?.await()
            if (failSaves) return Result.failure(IllegalStateException("save failed"))
            morningUpdateCalls += 1
            val next = edition.copy(revision = storedMorning.revision + 1)
            storedMorning = next
            return Result.success(next)
        }

        override suspend fun updateExtra(edition: Edition): Result<Edition> {
            saveGate?.await()
            if (failSaves) return Result.failure(IllegalStateException("save failed"))
            extraUpdateCalls += 1
            val index = storedExtras.indexOfFirst { it.id == edition.id }
            val next = edition.copy(revision = (storedExtras.getOrNull(index)?.revision ?: edition.revision) + 1)
            if (index >= 0) storedExtras[index] = next else storedExtras += next
            return Result.success(next)
        }
    }
}
