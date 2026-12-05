package hu.toliver.matutine.admin

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.shell.KeyPress
import hu.toliver.matutine.ui.components.shell.commandRowsFor
import hu.toliver.matutine.ui.components.shell.keyTableRows
import hu.toliver.matutine.ui.components.shell.resolveKeyBinding
import hu.toliver.matutine.ui.theme.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins AdminScreen's groups, keys, commands, topics and scroll tracking (spec section 4.6). */
class AdminScreenTest {

    private fun press(key: Key, character: Char? = null, ctrl: Boolean = false) =
        KeyPress(key, character, ctrl = ctrl, alt = false, shift = false)

    @Test
    fun theFiveGroupsFollowSpecFourSixInOrder() {
        assertEquals(
            listOf("Sources", "Morning edition", "Briefing", "Shared token", "Interests"),
            AdminGroup.entries.map { it.title },
        )
        assertEquals(listOf("1", "2", "3", "4", "5"), AdminGroup.entries.map { it.keyNumber })
    }

    @Test
    fun expandedUsesMasterDetailWithTheSpecWidths() {
        assertFalse(adminUsesMasterDetail(WidthClass.Compact))
        assertFalse(adminUsesMasterDetail(WidthClass.Medium))
        assertTrue(adminUsesMasterDetail(WidthClass.Expanded))
        assertEquals(210.dp, AdminIndexWidth)
        assertEquals(640.dp, AdminFormMaxWidth)
    }

    @Test
    fun numberKeysJumpToEachGroupAndMergeInTheKeyTable() {
        val jumped = mutableListOf<AdminGroup>()
        val keys = adminKeyBindings(
            loading = false,
            generating = false,
            onJumpToGroup = { jumped += it },
            onGenerate = {},
            onBack = {},
        )
        resolveKeyBinding(keys, press(Key.One, '1'), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.Three, '3'), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.Five, '5'), textFieldFocused = false)?.run?.invoke()
        assertEquals(listOf(AdminGroup.Sources, AdminGroup.Briefing, AdminGroup.Interests), jumped)

        val table = keyTableRows(keys)
        assertEquals(
            listOf(
                "Type a command" to "/",
                "Show every key" to "?",
                "Go to a section" to "1 2 3 4 5",
                "Generate today's edition" to "Ctrl Enter",
                "Return to the edition" to "Esc",
            ),
            table.map { it.label to it.shortcut.label },
        )
    }

    @Test
    fun numberKeysGiveWayToATextFieldWhileCtrlEnterAndEscStillRun() {
        val ran = mutableListOf<String>()
        val keys = adminKeyBindings(
            loading = false,
            generating = false,
            onJumpToGroup = { ran += "jump:${it.title}" },
            onGenerate = { ran += "generate" },
            onBack = { ran += "back" },
        )
        assertNull(resolveKeyBinding(keys, press(Key.One, '1'), textFieldFocused = true))
        resolveKeyBinding(keys, press(Key.Enter, ctrl = true), textFieldFocused = true)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.Escape), textFieldFocused = true)?.run?.invoke()
        assertEquals(listOf("generate", "back"), ran)
    }

    @Test
    fun ctrlEnterIsDisabledWhileLoadingOrGeneratingAndEscStaysEnabled() {
        val loadingKeys = adminKeyBindings(
            loading = true,
            generating = false,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
        )
        assertNull(resolveKeyBinding(loadingKeys, press(Key.Enter, ctrl = true), textFieldFocused = false))
        assertTrue(resolveKeyBinding(loadingKeys, press(Key.Escape), textFieldFocused = false) != null)

        val generatingKeys = adminKeyBindings(
            loading = false,
            generating = true,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
        )
        assertNull(resolveKeyBinding(generatingKeys, press(Key.Enter, ctrl = true), textFieldFocused = false))
    }

    @Test
    fun commandsListGenerateReturnInterestsAndAllFiveGroups() {
        val ran = mutableListOf<String>()
        val source = adminCommandSource(
            loading = false,
            generating = false,
            onJumpToGroup = { ran += "go:${it.title}" },
            onOpenInterests = { ran += "interests" },
            onGenerate = { ran += "generate" },
            onBack = { ran += "back" },
        )
        assertEquals(
            listOf(
                "Generate today's edition",
                "Return to the edition",
                "Interests",
                "Go to: Sources",
                "Go to: Morning edition",
                "Go to: Briefing",
            ),
            commandRowsFor(source, "").map { it.label },
        )
        val tokenMatch = commandRowsFor(source, "token")
        assertEquals(listOf("Go to: Shared token"), tokenMatch.map { it.label })
        tokenMatch.single().run()
        assertEquals(listOf("go:Shared token"), ran)
    }

    @Test
    fun generateCommandIsOmittedWhileLoadingOrGenerating() {
        val whileLoading = adminStaticCommands(
            loading = true,
            generating = false,
            onJumpToGroup = {},
            onOpenInterests = {},
            onGenerate = {},
            onBack = {},
        )
        assertTrue(whileLoading.none { it.label == "Generate today's edition" })

        val whileGenerating = adminStaticCommands(
            loading = false,
            generating = true,
            onJumpToGroup = {},
            onOpenInterests = {},
            onGenerate = {},
            onBack = {},
        )
        assertTrue(whileGenerating.none { it.label == "Generate today's edition" })
    }

    @Test
    fun knownTopicsAreRegularChipsAndCustomOrDayLinesAreOwnChips() {
        assertEquals(
            listOf("Technology" to false, "bike" to true, "Finance" to false, "Dentist at 3" to true),
            adminTopicChips(listOf("Technology", "  ", "bike", "Finance", "Dentist at 3")),
        )
    }

    @Test
    fun scrollSpySelectsTheLastGroupAboveTheThreshold() {
        val tops = mapOf(
            AdminGroup.Sources to 0,
            AdminGroup.MorningEdition to 400,
            AdminGroup.Briefing to 700,
            AdminGroup.SharedToken to 1000,
            AdminGroup.Interests to 1200,
        )
        assertEquals(AdminGroup.Sources, activeAdminGroupForScroll(0, tops, thresholdPx = 48))
        assertEquals(AdminGroup.MorningEdition, activeAdminGroupForScroll(360, tops, thresholdPx = 48))
        assertEquals(AdminGroup.Briefing, activeAdminGroupForScroll(680, tops, thresholdPx = 48))
        assertEquals(AdminGroup.Interests, activeAdminGroupForScroll(1160, tops, thresholdPx = 48))
    }

    @Test
    fun feedDisplayNameAndUndoMessageUseSourceHost() {
        assertEquals("feeds.bbci.co.uk", adminFeedDisplayName("https://feeds.bbci.co.uk/news/rss.xml"))
        assertEquals("dev-wire.example", adminFeedDisplayName("https://www.dev-wire.example/feed"))
        assertEquals("Removed dev-wire.example.", adminFeedUndoMessage("dev-wire.example"))
    }

    @Test
    fun visibleFeedIndicesSkipBlankPlaceholdersAndFailedPendingAdds() {
        assertEquals(emptyList(), adminVisibleFeedIndices(listOf("")))
        assertEquals(emptyList(), adminVisibleFeedIndices(listOf("", "bad-url"), failedPendingIndex = 1))
        assertEquals(listOf(1), adminVisibleFeedIndices(listOf("", "https://a.example/rss"), failedPendingIndex = null))
        assertEquals(
            listOf(0),
            adminVisibleFeedIndices(listOf("https://a.example/rss", "bad-url"), failedPendingIndex = 1),
        )
    }

    @Test
    fun addFeedAtEndAppendsUpdatesAndSavesAcrossEmptyAndPopulatedLists() {
        // ServerAdminModel starts empty lists as listOf("")
        val serverLike = mutableListOf("")
        val calls = mutableListOf<String>()
        val idx1 = addFeedAtEnd(
            currentSize = serverLike.size,
            url = "https://a.example/rss",
            onAddFeed = {
                serverLike += ""
                calls += "add"
            },
            onFeedUrlChange = { i, v ->
                serverLike[i] = v
                calls += "change:$i=$v"
            },
            onSaveFeed = { calls += "save:${serverLike.filter { it.isNotBlank() }}" },
        )
        assertEquals(1, idx1)
        assertEquals(listOf("add", "change:1=https://a.example/rss", "save:[https://a.example/rss]"), calls)

        // Retrying after a failed add clears the stale failed slot before appending
        val afterFail = mutableListOf("https://a.example/rss", "bad-url")
        val retryCalls = mutableListOf<String>()
        val idx2 = addFeedAtEnd(
            currentSize = afterFail.size,
            url = "https://b.example/rss",
            failedPendingIndex = 1,
            onAddFeed = {
                afterFail += ""
                retryCalls += "add"
            },
            onFeedUrlChange = { i, v ->
                afterFail[i] = v
                retryCalls += "change:$i=$v"
            },
            onSaveFeed = { retryCalls += "save:${afterFail.filter { it.isNotBlank() }}" },
        )
        assertEquals(2, idx2)
        assertEquals(
            listOf(
                "change:1=",
                "add",
                "change:2=https://b.example/rss",
                "save:[https://a.example/rss, https://b.example/rss]",
            ),
            retryCalls,
        )
    }

    @Test
    fun ctrlZUndoBindingWorksOnlyWhileUndoBarIsVisible() {
        var undone = 0
        val disabledKeys = adminKeyBindings(
            loading = false,
            generating = false,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
            undoEnabled = false,
            onUndo = { undone += 1 },
        )
        assertNull(resolveKeyBinding(disabledKeys, press(Key.Z, 'z', ctrl = true), textFieldFocused = false))

        val enabledKeys = adminKeyBindings(
            loading = false,
            generating = false,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
            undoEnabled = true,
            onUndo = { undone += 1 },
        )
        resolveKeyBinding(enabledKeys, press(Key.Z, 'z', ctrl = true), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(enabledKeys, press(Key.Z, 'z', ctrl = true), textFieldFocused = true)?.run?.invoke()
        assertEquals(2, undone)
    }

    @Test
    fun dynamicCommandsOfferGoToMatchingSourcesAndAddAFeed() {
        val opened = mutableListOf<Int>()
        val added = mutableListOf<String>()
        val source = adminCommandSource(
            loading = false,
            generating = false,
            onJumpToGroup = {},
            onOpenInterests = {},
            onGenerate = {},
            onBack = {},
            feedUrls = listOf(
                "",
                "https://feeds.bbci.co.uk/news/rss.xml",
                "https://dev-wire.example/feed",
                "https://news.example/rss",
                "https://tech.example/atom",
                "https://world.example/rss",
            ),
            failedPendingIndex = 5,
            onOpenFeed = { opened += it },
            onAddFeedUrl = { added += it },
        )

        val bbcRows = commandRowsFor(source, "bbc")
        assertEquals(listOf("Go to: feeds.bbci.co.uk"), bbcRows.map { it.label })
        bbcRows.single().run()
        assertEquals(listOf(1), opened)

        // Up to three Go to rows, failed pending index omitted
        val exampleRows = commandRowsFor(source, "example")
        assertEquals(
            listOf(
                "Go to: dev-wire.example",
                "Go to: news.example",
                "Go to: tech.example",
            ),
            exampleRows.map { it.label },
        )

        // Add a feed appears when query has a dot and no whitespace
        val addRows = commandRowsFor(source, "new-feed.org/rss")
        assertEquals(listOf("Add a feed: “new-feed.org/rss”"), addRows.map { it.label })
        addRows.single().run()
        assertEquals(listOf("new-feed.org/rss"), added)

        assertFalse(isAdminAddFeedQuery("two words.com"))
        assertFalse(isAdminAddFeedQuery("nodot"))
        assertTrue(isAdminAddFeedQuery("example.com"))
    }

    @Test
    fun expandedFeedStaysVisibleWhenClearedMidEditAndCollapsesWhenSavedBlank() {
        val tracker = AdminFeedUiTracker()
        tracker.expandedIndex = 0
        val clearedMidEdit = listOf("")
        assertEquals(listOf(0), adminVisibleFeedIndices(clearedMidEdit, failedPendingIndex = null, expandedIndex = tracker.expandedIndex))
        tracker.sync(clearedMidEdit, feedError = null)
        assertEquals(0, tracker.expandedIndex)

        // Blank slot that is NOT expanded (e.g. collapsed on Done) is hidden
        tracker.expandedIndex = null
        tracker.sync(clearedMidEdit, feedError = null)
        assertEquals(emptyList(), adminVisibleFeedIndices(clearedMidEdit, failedPendingIndex = null, expandedIndex = tracker.expandedIndex))
        assertNull(tracker.expandedIndex)
    }

    @Test
    fun latchedFailedPendingAddIsClearedWhenEditingExistingRowOrGenerating() {
        val feeds = mutableListOf("https://a.example/rss", "bad-url")
        val tracker = AdminFeedUiTracker().apply {
            lastAction = AdminFeedAction.Add
            pendingAddIndex = 1
            pendingAddUrl = "bad-url"
        }
        tracker.sync(feeds, feedError = "That feed didn't load.")
        assertEquals(1, tracker.latchedFailedPendingIndex)
        assertEquals(listOf(0), adminVisibleFeedIndices(feeds, tracker.failedPendingIndex(feeds, "That feed didn't load.")))

        // Even if feedError becomes null, the latched failure keeps bad-url hidden until cleared
        assertEquals(1, tracker.failedPendingIndex(feeds, feedError = null))

        // Editing row 0 clears the failed pending slot and switches lastAction to Edit(0)
        tracker.clearAddTracking(
            feedUrls = feeds,
            feedError = null,
            nextAction = AdminFeedAction.Edit(0),
            onFeedUrlChange = { i, v -> feeds[i] = v },
        )
        assertEquals(listOf("https://a.example/rss", ""), feeds)
        assertNull(tracker.latchedFailedPendingIndex)
        assertNull(tracker.pendingAddIndex)
        assertNull(tracker.pendingAddUrl)
        assertEquals(AdminFeedAction.Edit(0), tracker.lastAction)

        // Same cleanup before Generate after a failed add
        val feedsForGenerate = mutableListOf("https://a.example/rss", "bad-url-2")
        val generateTracker = AdminFeedUiTracker().apply {
            lastAction = AdminFeedAction.Add
            pendingAddIndex = 1
            pendingAddUrl = "bad-url-2"
        }
        generateTracker.sync(feedsForGenerate, feedError = "That feed didn't load.")
        generateTracker.clearAddTracking(
            feedUrls = feedsForGenerate,
            feedError = "That feed didn't load.",
            nextAction = null,
            onFeedUrlChange = { i, v -> feedsForGenerate[i] = v },
        )
        assertEquals(listOf("https://a.example/rss", ""), feedsForGenerate)
        assertNull(generateTracker.failedPendingIndex(feedsForGenerate, feedError = "That feed didn't load."))
    }

    @Test
    fun successfulAddFollowedByRemoveOrGenerateFailureDoesNotHideSavedFeed() {
        val feeds = mutableListOf("https://a.example/rss", "https://b.example/rss")
        val tracker = AdminFeedUiTracker().apply {
            lastAction = AdminFeedAction.Add
            pendingAddIndex = 1
            pendingAddUrl = "https://b.example/rss"
        }
        // Succeeded without changing feedUrls or feedError
        tracker.sync(feeds, feedError = null)
        assertNull(tracker.latchedFailedPendingIndex)
        assertNull(tracker.failedPendingIndex(feeds, feedError = null))

        // Starting a non-add operation (Remove or Generate) clears add tracking unconditionally
        tracker.clearAddTracking(
            feedUrls = feeds,
            feedError = null,
            nextAction = null,
            onFeedUrlChange = { i, v -> feeds[i] = v },
        )
        assertEquals(listOf("https://a.example/rss", "https://b.example/rss"), feeds)
        assertNull(tracker.pendingAddIndex)
        assertNull(tracker.pendingAddUrl)
        assertNull(tracker.lastAction)

        // A later feedError from Remove/Generate must not hide or wipe the saved feed at index 1
        tracker.sync(feeds, feedError = "That feed didn't load.")
        assertNull(tracker.failedPendingIndex(feeds, feedError = "That feed didn't load."))
        assertEquals(listOf(0, 1), adminVisibleFeedIndices(feeds, tracker.failedPendingIndex(feeds, "That feed didn't load.")))
    }
}
