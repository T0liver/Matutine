package hu.toliver.matutine.ui.components.shell

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Pins the command field and its list: matching, the six rows, the keys and the numbers (spec section 3.6). */
class CommandFieldTest {

    private fun command(id: String, label: String, aliases: String = "", shortcut: KeyShortcut? = null) =
        Command(id = id, label = label, icon = MatutineIcons.Refresh, shortcut = shortcut, aliases = aliases, run = {})

    private val settings = command("settings", "Settings", aliases = "preferences options", shortcut = KeyShortcut(Key.Comma, label = ","))
    private val newEdition = command("new", "New edition now", aliases = "generate")
    private val addTask = command("task", "Add a task", aliases = "todo")
    private val themeDark = command("dark", "Theme: Dark", aliases = "night")
    private val all = listOf(settings, newEdition, addTask, themeDark)

    // region Matching

    @Test
    fun anEmptyQueryKeepsEveryCommandInItsOrder() {
        assertEquals(all, matchCommands(all, ""))
        assertEquals(all, matchCommands(all, "   "))
    }

    @Test
    fun aQueryMatchesEveryWordAgainstTheLabelAndTheAliasesWhateverTheCase() {
        assertEquals(listOf(settings), matchCommands(all, "SETT"))
        assertEquals(listOf(settings), matchCommands(all, "options"))
        assertEquals(listOf(newEdition), matchCommands(all, "new generate"))
        assertEquals(listOf(addTask), matchCommands(all, "todo a task"))
        assertEquals(listOf(themeDark), matchCommands(all, "dark night"))
    }

    @Test
    fun everyWordMustMatchNotJustOne() {
        assertEquals(emptyList(), matchCommands(all, "new todo"))
        assertEquals(emptyList(), matchCommands(all, "settings zzz"))
    }

    @Test
    fun theOrderOfTheWordsDoesNotMatter() {
        assertEquals(listOf(newEdition), matchCommands(all, "now new"))
        assertEquals(matchCommands(all, "task add"), matchCommands(all, "add task"))
    }

    @Test
    fun theFieldNeverSearchesTheEditionOnlyTheCommandsItWasGiven() {
        // The only text a query is matched against is a command's label and aliases.
        var read = 0
        val source = commandSourceOf(all) { read++; emptyList() }
        assertEquals(emptyList(), source.commands("harbour reopens"))
        assertEquals(1, read)
    }

    @Test
    fun noSourceHasNoCommands() {
        assertEquals(emptyList(), CommandSource.None.commands(""))
        assertEquals(emptyList(), CommandSource.None.commands("anything"))
    }

    // endregion

    // region Six rows

    private fun many(count: Int) = (1..count).map { command("c$it", "Command $it") }

    @Test
    fun theListShowsTheFirstSixCommandsOfAnEmptyQuery() {
        val source = commandSourceOf(many(9))
        assertEquals(many(9).take(6).map { it.id }, commandRowsFor(source, "").map { it.id })
        assertEquals(6, CommandListMaxRows)
    }

    @Test
    fun theDynamicRowsComeLastAndAreNeverCutOffByTheStaticOnes() {
        val dynamic = listOf(command("add", "Add a task: “x”"))
        val rows = arrangeCommandRows(many(9), dynamic)
        assertEquals(6, rows.size)
        assertEquals("add", rows.last().id)
        assertEquals(many(9).take(5).map { it.id }, rows.dropLast(1).map { it.id })
    }

    @Test
    fun fewStaticRowsLeaveRoomForTheDynamicOnes() {
        val dynamic = listOf(command("d1", "One"), command("d2", "Two"))
        val rows = arrangeCommandRows(listOf(settings), dynamic)
        assertEquals(listOf("settings", "d1", "d2"), rows.map { it.id })
    }

    @Test
    fun aSourceAppliesTheWordMatchToItsStaticCommandsThenAddsTheDynamicRows() {
        val source = commandSourceOf(all) { query ->
            if (query.trim().length >= 2) listOf(command("typed", "Add a task: “${query.trim()}”")) else emptyList()
        }
        assertEquals(listOf("settings", "new", "task", "dark"), source.commands("").map { it.id })
        assertEquals(listOf("settings", "typed"), source.commands("se").map { it.id })
        assertEquals(listOf("typed"), source.commands("zz").map { it.id })
    }

    @Test
    fun theFieldCapsWhateverASourceReturns() {
        val greedy = CommandSource { many(20) }
        assertEquals(6, commandRowsFor(greedy, "x").size)
    }

    // endregion

    // region The active row

    @Test
    fun upAndDownMoveTheActiveRowAndWrapAroundTheEnds() {
        assertEquals(1, nextActiveRow(0, 3, 1))
        assertEquals(2, nextActiveRow(1, 3, 1))
        assertEquals(0, nextActiveRow(2, 3, 1))
        assertEquals(2, nextActiveRow(0, 3, -1))
        assertEquals(0, nextActiveRow(1, 3, -1))
    }

    @Test
    fun withNoRowsTheActiveRowStaysAtZero() {
        assertEquals(0, nextActiveRow(0, 0, 1))
        assertEquals(0, nextActiveRow(5, 0, -1))
        assertEquals(0, clampActiveRow(4, 0))
    }

    @Test
    fun theActiveRowStaysInsideTheRowsThereAre() {
        assertEquals(2, clampActiveRow(7, 3))
        assertEquals(0, clampActiveRow(-1, 3))
        assertEquals(1, clampActiveRow(1, 3))
    }

    @Test
    fun aRowIsReadAsItsLabelThenItsShortcut() {
        assertEquals("Settings, ,", commandDescription("Settings", KeyShortcut(Key.Comma, label = ",")))
        assertEquals("New edition now", commandDescription("New edition now", null))
        assertEquals("Generate, Ctrl Enter", commandDescription("Generate", KeyShortcut(Key.Enter, ctrl = true, label = "Ctrl Enter")))
    }

    // endregion

    // region Keys mode

    @Test
    fun theKeyTableStartsWithTheKeysOfTheShellThenTheEnabledKeysOfTheScreen() {
        val keys = listOf(
            KeyBinding(KeyShortcut(Key.J, label = "J"), "Next or previous story") {},
            KeyBinding(KeyShortcut(Key.Z, ctrl = true, label = "Ctrl Z"), "Undo", enabled = false) {},
            KeyBinding(KeyShortcut(Key.Escape, label = "Esc"), "Close or go back") {},
        )
        val rows = keyTableRows(keys)
        assertEquals(
            listOf("Type a command", "Show every key", "Next or previous story", "Close or go back"),
            rows.map { it.label },
        )
        assertEquals(CommandShortcut, rows[0].shortcut)
        assertEquals(KeysShortcut, rows[1].shortcut)
    }

    @Test
    fun aScreenWithNoKeysStillListsTheTwoKeysOfTheShell() {
        assertEquals(2, keyTableRows(emptyList()).size)
    }

    @Test
    fun aLoneQuestionMarkInAnEmptyFieldOpensKeysMode() {
        assertTrue(opensKeysMode("", "?"))
        assertFalse(opensKeysMode("a", "a?"))
        assertFalse(opensKeysMode("", "??"))
        assertFalse(opensKeysMode("?", "?"))
    }

    // endregion

    // region The echo of the key that opened the field

    @Test
    fun aSlashRightAfterTheKeyThatFocusedTheFieldIsItsEchoNotTheReaders() {
        assertTrue(isShortcutEcho("", "/", sinceFocusedByKeyMillis = 20))
        assertFalse(isShortcutEcho("", "/", sinceFocusedByKeyMillis = 500))
        assertFalse(isShortcutEcho("", "/", sinceFocusedByKeyMillis = null))
        // A slash later in a query (a feed address) is the reader's.
        assertFalse(isShortcutEcho("https:/", "https://", sinceFocusedByKeyMillis = 20))
        assertFalse(isShortcutEcho("", "a", sinceFocusedByKeyMillis = 20))
    }

    // endregion

    // region Numbers

    @Test
    fun theFieldIs44dpWithAPointerAnd48dpOnTouch() {
        assertEquals(44.dp, commandFieldHeight(InputKind.Pointer))
        assertEquals(48.dp, commandFieldHeight(InputKind.Touch))
    }

    @Test
    fun theKeycapAtTheEndIsSlashAtRestEscWhenOpenAndNoneOnTouch() {
        assertEquals(listOf("/"), commandFieldHintKeys(open = false, inputKind = InputKind.Pointer))
        assertEquals(listOf("Esc"), commandFieldHintKeys(open = true, inputKind = InputKind.Pointer))
        assertEquals(emptyList(), commandFieldHintKeys(open = false, inputKind = InputKind.Touch))
        assertEquals(emptyList(), commandFieldHintKeys(open = true, inputKind = InputKind.Touch))
    }

    @Test
    fun theListIsAsWideAsTheFieldAndNeverBelow380dp() {
        assertEquals(380.dp, CommandListMinWidth)
        assertEquals(380.dp, commandListWidth(300.dp))
        assertEquals(380.dp, commandListWidth(380.dp))
        assertEquals(420.dp, commandListWidth(420.dp))
    }

    @Test
    fun theListRowsAre44dpWithAPointerAnd48dpOnTouchAndPaddedBy6dp() {
        assertEquals(44.dp, commandRowHeight(InputKind.Pointer))
        assertEquals(48.dp, commandRowHeight(InputKind.Touch))
        assertEquals(6.dp, CommandListPadding)
    }

    @Test
    fun theListOpens4dpBelowTheFieldWithItsLeftEdgeLevel() {
        val anchor = IntRect(left = 300, top = 10, right = 680, bottom = 54)
        val room = 24
        // The window is the list (380) plus the room on each side.
        val position = commandListPosition(anchor, IntSize(1280, 800), IntSize(380 + room * 2, 300), gapPx = 4, roomPx = room)
        assertEquals(IntOffset(300 - room, 54 + 4 - room), position)
    }

    @Test
    fun aListThatWouldRunPastTheWindowIsShiftedLeft() {
        val anchor = IntRect(left = 900, top = 10, right = 1200, bottom = 54)
        val room = 24
        val position = commandListPosition(anchor, IntSize(1280, 800), IntSize(380 + room * 2, 300), gapPx = 4, roomPx = room)
        // The list is 380 wide, so its left edge is at most 1280 - 380.
        assertEquals(1280 - 380 - room, position.x)
    }

    @Test
    fun aListNeverStartsLeftOfTheWindow() {
        val anchor = IntRect(left = -50, top = 10, right = 250, bottom = 54)
        val position = commandListPosition(anchor, IntSize(1280, 800), IntSize(380 + 48, 300), gapPx = 4, roomPx = 24)
        assertEquals(-24, position.x)
    }

    // endregion
}
