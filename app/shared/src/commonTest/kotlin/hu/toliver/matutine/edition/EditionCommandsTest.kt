package hu.toliver.matutine.edition

import androidx.compose.ui.input.key.Key
import hu.toliver.matutine.ui.components.shell.CommandSource
import hu.toliver.matutine.ui.components.shell.KeyPress
import hu.toliver.matutine.ui.components.shell.commandRowsFor
import hu.toliver.matutine.ui.components.shell.keyTableRows
import hu.toliver.matutine.ui.components.shell.resolveKeyBinding
import hu.toliver.matutine.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Pins the front page's keys, command list and cursor moves (spec sections 4.1 and 6). */
class EditionCommandsTest {

    private fun press(key: Key, character: Char? = null, shift: Boolean = false) =
        KeyPress(key, character, ctrl = false, alt = false, shift = shift)

    private val stories = listOf(
        EditionStory("Central banks signal a longer pause", "Sample Wire", "deck", "https://example.com/a", StoryRank.lead),
        EditionStory("Tech firms outline cautious hiring", "Sample Herald", "deck", "https://example.com/b", StoryRank.secondary),
        EditionStory("Transit upgrades set for weekend", "City Desk", "deck", "https://example.com/c", StoryRank.note),
        EditionStory("Central line closed on Sunday", "City Desk", "deck", "", StoryRank.note),
    )
    private val tasks = listOf(
        EditionTask("Call the plumber"),
        EditionTask("Call the bank", completed = true),
        EditionTask("Buy stamps"),
    )

    private fun spec(
        newEdition: Boolean = true,
        addTask: Boolean = true,
        settings: Boolean = true,
        admin: Boolean = false,
        typewriter: Boolean = true,
        interests: Boolean = true,
        theme: ThemeMode? = null,
        onSelectTheme: ((ThemeMode) -> Unit)? = null,
        canOpenStories: Boolean = true,
        tasksReadOnly: Boolean = false,
        opened: MutableList<String> = mutableListOf(),
        toggled: MutableList<Int> = mutableListOf(),
        added: MutableList<String> = mutableListOf(),
    ) = EditionCommandSpec(
        onNewEditionNow = if (newEdition) ({ opened += "new" }) else null,
        focusAddTask = if (addTask && !tasksReadOnly) ({ opened += "focus" }) else null,
        onSettings = if (settings) ({ opened += "settings" }) else null,
        onAdmin = if (admin) ({ opened += "admin" }) else null,
        onTypewriter = if (typewriter) ({ opened += "typewriter" }) else null,
        onInterests = if (interests) ({ opened += "interests" }) else null,
        onSources = if (settings) ({ opened += "sources" }) else null,
        theme = theme,
        onSelectTheme = onSelectTheme,
        stories = stories,
        tasks = tasks,
        canOpenStories = canOpenStories,
        onOpenStory = { opened += "open:${it.headline}" },
        onToggleTask = { toggled += it },
        onAddTask = if (tasksReadOnly) null else ({ added += it }),
    )

    private fun labels(spec: EditionCommandSpec, query: String): List<String> =
        commandRowsFor(editionCommandSource(spec), query).map { it.label }

    private fun keyActions(
        cursorKeys: Boolean = true,
        hasCursor: Boolean = false,
        openCursorStory: (() -> Unit)? = null,
        ran: MutableList<String> = mutableListOf(),
    ) = EditionKeyActions(
        cursorKeys = cursorKeys,
        hasCursor = hasCursor,
        moveCursor = { ran += "move:$it" },
        clearCursor = { ran += "clear" },
        openCursorStory = openCursorStory,
        focusAddTask = { ran += "add" },
        openSettings = { ran += "settings" },
        settingsLabel = "Settings",
        openTypewriter = { ran += "typewriter" },
    )

    // region The cursor

    @Test
    fun theCursorStartsAtTheLeadWhicheverKeyIsPressed() {
        assertEquals(0, nextStoryCursor(null, count = 4, delta = 1))
        assertEquals(0, nextStoryCursor(null, count = 4, delta = -1))
    }

    @Test
    fun jAndKWalkTheStoriesInRankOrderAndStopAtTheEnds() {
        assertEquals(1, nextStoryCursor(0, 4, 1))
        assertEquals(3, nextStoryCursor(2, 4, 1))
        assertEquals(3, nextStoryCursor(3, 4, 1))
        assertEquals(1, nextStoryCursor(2, 4, -1))
        assertEquals(0, nextStoryCursor(0, 4, -1))
    }

    @Test
    fun aCursorPastTheEndIsBroughtBackAndNoStoriesMeansNoCursor() {
        assertEquals(3, nextStoryCursor(9, 4, 1))
        assertNull(nextStoryCursor(null, 0, 1))
        assertNull(nextStoryCursor(2, 0, -1))
    }

    // endregion

    // region Keys

    @Test
    fun theKeyTableFollowsSpecSixInOrder() {
        val table = keyTableRows(
            editionKeyBindings(keyActions(hasCursor = true, openCursorStory = {})),
        )
        assertEquals(
            listOf(
                "Type a command" to "/",
                "Show every key" to "?",
                "Next or previous story" to "J K",
                "Open the story" to "Enter",
                "Add a task" to "A",
                "Settings" to ",",
                "Typewriter" to "T",
                "Close or go back" to "Esc",
            ),
            table.map { it.label to it.shortcut.label },
        )
    }

    @Test
    fun jAndKMoveTheCursorByOne() {
        val ran = mutableListOf<String>()
        val keys = editionKeyBindings(keyActions(ran = ran))
        resolveKeyBinding(keys, press(Key.J, 'j'), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.K, 'k'), textFieldFocused = false)?.run?.invoke()
        assertEquals(listOf("move:1", "move:-1"), ran)
    }

    @Test
    fun enterIsBoundOnlyWhileAStoryHasTheCursorSoAFocusedButtonKeepsIt() {
        val none = editionKeyBindings(keyActions(hasCursor = false, openCursorStory = null))
        assertNull(resolveKeyBinding(none, press(Key.Enter, '\r'), textFieldFocused = false))
        val ran = mutableListOf<String>()
        val some = editionKeyBindings(keyActions(hasCursor = true, openCursorStory = { ran += "open" }))
        resolveKeyBinding(some, press(Key.Enter, '\r'), textFieldFocused = false)?.run?.invoke()
        assertEquals(listOf("open"), ran)
    }

    @Test
    fun escapeClearsTheCursorOnlyWhenThereIsOne() {
        val none = editionKeyBindings(keyActions(hasCursor = false))
        assertNull(resolveKeyBinding(none, press(Key.Escape), textFieldFocused = false))
        val ran = mutableListOf<String>()
        val some = editionKeyBindings(keyActions(hasCursor = true, ran = ran))
        resolveKeyBinding(some, press(Key.Escape), textFieldFocused = true)?.run?.invoke()
        assertEquals(listOf("clear"), ran)
    }

    @Test
    fun aAndTheCommaAndTRunTheirActions() {
        val ran = mutableListOf<String>()
        val keys = editionKeyBindings(keyActions(ran = ran))
        resolveKeyBinding(keys, press(Key.A, 'a'), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.Comma, ','), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.T, 't'), textFieldFocused = false)?.run?.invoke()
        assertEquals(listOf("add", "settings", "typewriter"), ran)
    }

    @Test
    fun plainKeysGiveWayToATextFieldSoTypingNeverMovesTheCursor() {
        val keys = editionKeyBindings(keyActions(hasCursor = true, openCursorStory = {}))
        listOf(
            press(Key.J, 'j'),
            press(Key.K, 'k'),
            press(Key.A, 'a'),
            press(Key.Comma, ','),
            press(Key.T, 't'),
            press(Key.Enter, '\r'),
        ).forEach { assertNull(resolveKeyBinding(keys, it, textFieldFocused = true)) }
    }

    @Test
    fun unavailableActionsAreNotBound() {
        val keys = editionKeyBindings(
            EditionKeyActions(
                cursorKeys = false,
                hasCursor = false,
                moveCursor = {},
                clearCursor = {},
                openCursorStory = null,
                focusAddTask = null,
                openSettings = null,
                settingsLabel = "Settings",
                openTypewriter = null,
            ),
        )
        assertTrue(keys.none { it.enabled })
        assertEquals(
            listOf("Type a command", "Show every key"),
            keyTableRows(keys).map { it.label },
        )
    }

    @Test
    fun theWebNamesTheCommaAdmin() {
        val keys = editionKeyBindings(
            EditionKeyActions(
                cursorKeys = false,
                hasCursor = false,
                moveCursor = {},
                clearCursor = {},
                openCursorStory = null,
                focusAddTask = {},
                openSettings = {},
                settingsLabel = "Admin",
                openTypewriter = null,
            ),
        )
        assertEquals(listOf("Add a task", "Admin"), keys.filter { it.enabled }.map { it.label })
    }

    @Test
    fun newEditionNowHasNoKeyAnywhere() {
        val keys = editionKeyBindings(keyActions(hasCursor = true, openCursorStory = {}))
        assertTrue(keys.none { it.label == "New edition now" })
        val command = editionStaticCommands(spec()).single { it.label == "New edition now" }
        assertNull(command.shortcut)
    }

    // endregion

    // region Commands

    @Test
    fun anEmptyQueryShowsTheFirstSixCommandsInSpecOrder() {
        assertEquals(
            listOf("New edition now", "Add a task", "Settings", "Typewriter", "Interests", "Sources"),
            labels(spec(), ""),
        )
    }

    @Test
    fun theStaticCommandsFollowSpecOrderWithTheThemesLast() {
        val all = editionStaticCommands(spec(theme = ThemeMode.System, onSelectTheme = {}))
        assertEquals(
            listOf(
                "New edition now", "Add a task", "Settings", "Typewriter", "Interests", "Sources",
                "Theme: Dark", "Theme: Light",
            ),
            all.map { it.label },
        )
    }

    @Test
    fun theThemeInUseIsNotOffered() {
        val dark = editionStaticCommands(spec(theme = ThemeMode.Dark, onSelectTheme = {})).map { it.label }
        assertEquals(listOf("Theme: Light", "Theme: Follow system"), dark.filter { it.startsWith("Theme") })
        val light = editionStaticCommands(spec(theme = ThemeMode.Light, onSelectTheme = {})).map { it.label }
        assertEquals(listOf("Theme: Dark", "Theme: Follow system"), light.filter { it.startsWith("Theme") })
    }

    @Test
    fun noThemeCommandsWithoutAThemeOrAHandler() {
        assertTrue(editionStaticCommands(spec(theme = null, onSelectTheme = {})).none { it.label.startsWith("Theme") })
        assertTrue(editionStaticCommands(spec(theme = ThemeMode.Dark, onSelectTheme = null)).none { it.label.startsWith("Theme") })
    }

    @Test
    fun pickingAThemeReportsTheMode() {
        val picked = mutableListOf<ThemeMode>()
        val commands = editionStaticCommands(spec(theme = ThemeMode.Dark, onSelectTheme = { picked += it }))
        commands.single { it.label == "Theme: Light" }.run()
        commands.single { it.label == "Theme: Follow system" }.run()
        assertEquals(listOf(ThemeMode.Light, ThemeMode.System), picked)
    }

    @Test
    fun commandsCarryTheirKeysExceptNewEditionNow() {
        val byLabel = editionStaticCommands(spec()).associateBy { it.label }
        assertEquals(AddTaskShortcut, byLabel.getValue("Add a task").shortcut)
        assertEquals(SettingsShortcut, byLabel.getValue("Settings").shortcut)
        assertEquals(TypewriterShortcut, byLabel.getValue("Typewriter").shortcut)
        assertNull(byLabel.getValue("New edition now").shortcut)
        assertNull(byLabel.getValue("Interests").shortcut)
        assertNull(byLabel.getValue("Sources").shortcut)
    }

    @Test
    fun theWebOffersAdminAndAddATaskAndNoOpen() {
        val web = spec(newEdition = false, settings = false, admin = true, typewriter = false, interests = false, canOpenStories = false)
        assertEquals(listOf("Add a task", "Admin"), labels(web, ""))
        assertEquals(
            listOf("Mark done: Call the plumber", "Add a task: “call”"),
            labels(web, "call").filter { !it.startsWith("Mark not done") },
        )
        assertTrue(labels(web, "central").none { it.startsWith("Open: ") })
    }

    @Test
    fun sourcesAndSettingsBothOpenSettings() {
        val ran = mutableListOf<String>()
        val commands = editionStaticCommands(spec(opened = ran))
        commands.single { it.label == "Sources" }.run()
        commands.single { it.label == "Settings" }.run()
        assertEquals(listOf("sources", "settings"), ran)
    }

    @Test
    fun aQueryMatchesTheStaticCommandsByLabelAndAlias() {
        assertEquals(listOf("Settings"), labels(spec(), "settings").filter { it == "Settings" })
        assertEquals("Interests", labels(spec(), "topics").first())
        assertEquals("Sources", labels(spec(), "feeds").first())
    }

    // endregion

    // region Dynamic rows

    @Test
    fun noDynamicRowsUnderTwoCharacters() {
        assertEquals(emptyList(), editionDynamicCommands(spec(), ""))
        assertEquals(emptyList(), editionDynamicCommands(spec(), "c"))
        assertEquals(emptyList(), editionDynamicCommands(spec(), " c "))
        assertTrue(editionDynamicCommands(spec(), "ce").isNotEmpty())
    }

    @Test
    fun openRowsNameTheHeadlinesThatMatchEveryWord() {
        assertEquals(
            listOf("Open: Central banks signal a longer pause"),
            editionDynamicCommands(spec(), "central pause").map { it.label }.filter { it.startsWith("Open: ") },
        )
        assertEquals(emptyList(), editionDynamicCommands(spec(), "central zzz").filter { it.label.startsWith("Open: ") })
    }

    @Test
    fun aStoryWithoutAnAddressIsNotOffered() {
        // "Central line closed on Sunday" matches "central" too, but there is nowhere to open it.
        assertEquals(
            listOf("Open: Central banks signal a longer pause"),
            editionDynamicCommands(spec(), "central").map { it.label }.filter { it.startsWith("Open: ") },
        )
    }

    @Test
    fun openRowsAreAtMostTwo() {
        val news = (1..5).map {
            EditionStory("News item $it", "Wire", "deck", "https://example.com/$it", StoryRank.note)
        }
        val spec = EditionCommandSpec(
            onNewEditionNow = null, focusAddTask = null, onSettings = null, onAdmin = null, onTypewriter = null,
            onInterests = null, onSources = null, theme = null, onSelectTheme = null,
            stories = news, tasks = emptyList(), canOpenStories = true,
            onOpenStory = {}, onToggleTask = {}, onAddTask = null,
        )
        assertEquals(
            listOf("Open: News item 1", "Open: News item 2"),
            editionDynamicCommands(spec, "news").map { it.label },
        )
    }

    @Test
    fun openingARowOpensThatStory() {
        val opened = mutableListOf<String>()
        editionDynamicCommands(spec(opened = opened), "transit").first { it.label.startsWith("Open: ") }.run()
        assertEquals(listOf("open:Transit upgrades set for weekend"), opened)
    }

    @Test
    fun taskRowsMarkDoneOrNotDoneByTheTaskState() {
        assertEquals(
            listOf("Mark done: Call the plumber", "Mark not done: Call the bank"),
            editionDynamicCommands(spec(), "call").map { it.label }.filter { it.startsWith("Mark") },
        )
    }

    @Test
    fun aTaskRowTogglesTheTaskAtItsOwnIndex() {
        val toggled = mutableListOf<Int>()
        val rows = editionDynamicCommands(spec(toggled = toggled), "bank")
        rows.first { it.label.startsWith("Mark not done") }.run()
        editionDynamicCommands(spec(toggled = toggled), "stamps").first { it.label.startsWith("Mark done") }.run()
        assertEquals(listOf(1, 2), toggled)
    }

    @Test
    fun taskRowsAreAtMostTwo() {
        val manyTasks = (1..5).map { EditionTask("Pay bill $it") }
        val spec = EditionCommandSpec(
            onNewEditionNow = null, focusAddTask = null, onSettings = null, onAdmin = null, onTypewriter = null,
            onInterests = null, onSources = null, theme = null, onSelectTheme = null,
            stories = emptyList(), tasks = manyTasks, canOpenStories = true,
            onOpenStory = {}, onToggleTask = {}, onAddTask = {},
        )
        val rows = editionDynamicCommands(spec, "bill").map { it.label }
        assertEquals(
            listOf("Mark done: Pay bill 1", "Mark done: Pay bill 2", "Add a task: “bill”"),
            rows,
        )
    }

    @Test
    fun addATaskIsAlwaysLastAndQuotesTheTrimmedQuery() {
        val added = mutableListOf<String>()
        val rows = editionDynamicCommands(spec(added = added), "  call mum ")
        assertEquals("Add a task: “call mum”", rows.last().label)
        rows.last().run()
        assertEquals(listOf("call mum"), added)
    }

    @Test
    fun theOrderIsOpenThenTasksThenAddATask() {
        assertEquals(
            listOf(
                "Open: Tech firms outline cautious hiring",
                "Mark done: Call the plumber",
                "Mark not done: Call the bank",
                "Add a task: “ca”",
            ),
            editionDynamicCommands(spec(), "ca").map { it.label },
        )
    }

    @Test
    fun readOnlyTasksOfferNeitherMarkNorAddRows() {
        val rows = editionDynamicCommands(spec(tasksReadOnly = true), "call").map { it.label }
        assertTrue(rows.none { it.startsWith("Mark") || it.startsWith("Add a task") })
        assertTrue(editionStaticCommands(spec(tasksReadOnly = true)).none { it.label == "Add a task" })
    }

    @Test
    fun theListNeverCutsADynamicRowAndStaysAtSix() {
        val rows = commandRowsFor(editionCommandSource(spec()), "ca")
        assertTrue(rows.size <= 6)
        assertEquals("Add a task: “ca”", rows.last().label)
    }

    @Test
    fun nothingToOfferMeansNoSource() {
        val empty = EditionCommandSpec(
            onNewEditionNow = null, focusAddTask = null, onSettings = null, onAdmin = null, onTypewriter = null,
            onInterests = null, onSources = null, theme = null, onSelectTheme = null,
            stories = emptyList(), tasks = emptyList(), canOpenStories = true,
            onOpenStory = {}, onToggleTask = {}, onAddTask = null,
        )
        assertSame(CommandSource.None, editionCommandSource(empty))
        assertFalse(editionCommandSource(spec()) === CommandSource.None)
    }

    // endregion
}
