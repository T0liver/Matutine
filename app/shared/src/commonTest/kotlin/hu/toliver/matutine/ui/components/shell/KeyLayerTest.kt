package hu.toliver.matutine.ui.components.shell

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.UndoShortcut
import hu.toliver.matutine.ui.theme.InputKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins what the key layer matches, ignores and passes (spec sections 3.6 and 6). */
class KeyLayerTest {

    private fun press(
        key: Key,
        character: Char? = null,
        ctrl: Boolean = false,
        alt: Boolean = false,
        shift: Boolean = false,
    ) = KeyPress(key, character, ctrl, alt, shift)

    private fun binding(shortcut: KeyShortcut, enabled: Boolean = true, ran: MutableList<String> = mutableListOf()) =
        KeyBinding(shortcut, label = shortcut.label, enabled = enabled) { ran += shortcut.label }

    private val j = KeyShortcut(Key.J, label = "J")
    private val comma = KeyShortcut(Key.Comma, label = ",")
    private val escape = KeyShortcut(Key.Escape, label = "Esc")
    private val ctrlEnter = KeyShortcut(Key.Enter, ctrl = true, label = "Ctrl Enter")
    private val altUp = KeyShortcut(Key.DirectionUp, alt = true, label = "Alt Up")

    // region Pointer input only

    @Test
    fun theKeyLayerRunsOnPointerInputOnly() {
        assertTrue(keyLayerActive(InputKind.Pointer))
        assertFalse(keyLayerActive(InputKind.Touch))
    }

    // endregion

    // region Matching

    @Test
    fun aLetterMatchesOnItsKeyAndNeedsNoModifier() {
        assertTrue(j.matches(press(Key.J, 'j')))
        assertFalse(j.matches(press(Key.K, 'k')))
        assertFalse(j.matches(press(Key.J, 'J', shift = true)))
        assertFalse(j.matches(press(Key.J, 'j', ctrl = true)))
        assertFalse(j.matches(press(Key.J, 'j', alt = true)))
    }

    @Test
    fun aChordNeedsExactlyItsModifiers() {
        assertTrue(CommandChordShortcut.matches(press(Key.K, 'k', ctrl = true)))
        assertFalse(CommandChordShortcut.matches(press(Key.K, 'k')))
        assertFalse(CommandChordShortcut.matches(press(Key.K, 'k', ctrl = true, alt = true)))
        assertTrue(altUp.matches(press(Key.DirectionUp, alt = true)))
        assertFalse(altUp.matches(press(Key.DirectionUp)))
    }

    @Test
    fun slashAndQuestionMarkAreToldApartByTheCharacterTyped() {
        assertTrue(CommandShortcut.matches(press(Key.Slash, '/')))
        assertFalse(CommandShortcut.matches(press(Key.Slash, '?', shift = true)))
        assertTrue(KeysShortcut.matches(press(Key.Slash, '?', shift = true)))
        assertFalse(KeysShortcut.matches(press(Key.Slash, '/')))
    }

    @Test
    fun aMarkMatchesWhereverItIsTyped() {
        // On a German keyboard `/` is Shift 7 and `?` is Shift ß: the key is not Slash at all.
        assertTrue(CommandShortcut.matches(press(Key.Seven, '/', shift = true)))
        assertTrue(KeysShortcut.matches(press(Key.Minus, '?', shift = true)))
        assertTrue(comma.matches(press(Key.Comma, ',')))
    }

    @Test
    fun withNoCharacterAMarkFallsBackToItsKeyAndShift() {
        assertTrue(CommandShortcut.matches(press(Key.Slash)))
        assertFalse(CommandShortcut.matches(press(Key.Slash, shift = true)))
        assertTrue(KeysShortcut.matches(press(Key.Slash, shift = true)))
    }

    @Test
    fun onlyASingleMarkIsASymbol() {
        assertEquals('/', CommandShortcut.symbol)
        assertEquals('?', KeysShortcut.symbol)
        assertEquals(',', comma.symbol)
        assertNull(j.symbol)
        assertNull(escape.symbol)
        assertNull(CommandChordShortcut.symbol)
        assertNull(KeyShortcut(Key.Slash, ctrl = true, label = "/").symbol)
    }

    @Test
    fun theUndoShortcutIsCtrlZ() {
        assertTrue(UndoShortcut.matches(press(Key.Z, 'z', ctrl = true)))
        assertFalse(UndoShortcut.matches(press(Key.Z, 'Z', ctrl = true, shift = true)))
        assertFalse(UndoShortcut.matches(press(Key.Z, 'z')))
    }

    // endregion

    // region Text fields

    @Test
    fun plainKeysGiveWayToATextFieldAndEverythingElseDoesNot() {
        assertFalse(keyMayRun(j, textFieldFocused = true))
        assertFalse(keyMayRun(comma, textFieldFocused = true))
        assertFalse(keyMayRun(CommandShortcut, textFieldFocused = true))
        assertFalse(keyMayRun(KeysShortcut, textFieldFocused = true))
        assertFalse(keyMayRun(KeyShortcut(Key.Enter, label = "Enter"), textFieldFocused = true))
        // Escape and every Ctrl or Alt chord always pass.
        assertTrue(keyMayRun(escape, textFieldFocused = true))
        assertTrue(keyMayRun(ctrlEnter, textFieldFocused = true))
        assertTrue(keyMayRun(CommandChordShortcut, textFieldFocused = true))
        assertTrue(keyMayRun(altUp, textFieldFocused = true))
        assertTrue(keyMayRun(UndoShortcut, textFieldFocused = true))
    }

    @Test
    fun withNoTextFieldEveryKeyMayRun() {
        for (shortcut in listOf(j, comma, escape, ctrlEnter, altUp, CommandShortcut, KeysShortcut)) {
            assertTrue(keyMayRun(shortcut, textFieldFocused = false), shortcut.label)
        }
    }

    @Test
    fun aTextFieldKeepsTheLettersButNotEscapeOrChords() {
        val bindings = listOf(binding(j), binding(escape), binding(ctrlEnter), binding(altUp))
        assertNull(resolveKeyBinding(bindings, press(Key.J, 'j'), textFieldFocused = true))
        assertEquals(j, resolveKeyBinding(bindings, press(Key.J, 'j'), textFieldFocused = false)?.shortcut)
        assertEquals(escape, resolveKeyBinding(bindings, press(Key.Escape), textFieldFocused = true)?.shortcut)
        assertEquals(ctrlEnter, resolveKeyBinding(bindings, press(Key.Enter, ctrl = true), textFieldFocused = true)?.shortcut)
        assertEquals(altUp, resolveKeyBinding(bindings, press(Key.DirectionUp, alt = true), textFieldFocused = true)?.shortcut)
    }

    @Test
    fun theTextFocusTrackerCountsFieldsAndNeverGoesBelowZero() {
        val tracker = TextFocusTracker()
        assertFalse(tracker.active)
        tracker.enter()
        assertTrue(tracker.active)
        tracker.enter()
        tracker.leave()
        assertTrue(tracker.active)
        tracker.leave()
        assertFalse(tracker.active)
        tracker.leave()
        assertFalse(tracker.active)
        tracker.enter()
        assertTrue(tracker.active)
    }

    // endregion

    // region Bindings

    @Test
    fun aDisabledBindingIsNotMatched() {
        val ran = mutableListOf<String>()
        val bindings = listOf(binding(j, enabled = false, ran = ran))
        assertNull(resolveKeyBinding(bindings, press(Key.J, 'j'), textFieldFocused = false))
    }

    @Test
    fun theFirstMatchingBindingWins() {
        val first = KeyBinding(j, "First") {}
        val second = KeyBinding(j, "Second") {}
        assertEquals("First", resolveKeyBinding(listOf(first, second), press(Key.J, 'j'), false)?.label)
    }

    @Test
    fun theUndoBindingRunsOnCtrlZFromAnywhereWhileAnUndoBarShows() {
        var undone = 0
        val bar = undoKeyBinding("Undo a removal", enabled = true) { undone++ }
        val gone = undoKeyBinding("Undo a removal", enabled = false) { undone++ }
        assertEquals(UndoShortcut, bar.shortcut)
        // A text field has focus: Ctrl Z is a chord, so it still reaches the binding.
        resolveKeyBinding(listOf(bar), press(Key.Z, 'z', ctrl = true), textFieldFocused = true)?.run?.invoke()
        assertEquals(1, undone)
        assertNull(resolveKeyBinding(listOf(gone), press(Key.Z, 'z', ctrl = true), textFieldFocused = false))
    }

    @Test
    fun theShellKeysWorkOnlyWhileTheCommandFieldIsOnScreen() {
        val handlers = ShellHandlers()
        val bare = reservedBindings(handlers)
        assertEquals(3, bare.size)
        assertTrue(bare.none { it.enabled })

        var focused = 0
        var keysOpened = 0
        handlers.focusCommandField = { focused++ }
        handlers.openKeys = { keysOpened++ }
        val live = reservedBindings(handlers)
        assertTrue(live.all { it.enabled })
        resolveKeyBinding(live, press(Key.Slash, '/'), false)?.run?.invoke()
        resolveKeyBinding(live, press(Key.K, 'k', ctrl = true), false)?.run?.invoke()
        resolveKeyBinding(live, press(Key.Slash, '?', shift = true), false)?.run?.invoke()
        assertEquals(2, focused)
        assertEquals(1, keysOpened)
    }

    @Test
    fun theShellKeysAreTheOnesTheDesignNames() {
        assertEquals(listOf("/"), CommandShortcut.keys)
        assertEquals(listOf("Ctrl", "K"), CommandChordShortcut.keys)
        assertEquals(listOf("?"), KeysShortcut.keys)
    }

    // endregion

    // region Key hints

    @Test
    fun theHintsHideWhenThePointerMovesMoreThan8dp() {
        assertEquals(8.dp, KeyHintMoveThreshold)
        val rest = Offset(100f, 100f)
        // At a density of 1, 8dp is 8px: exactly 8 stays, more goes.
        assertFalse(hintsHiddenByMove(rest, Offset(108f, 100f), 8f))
        assertTrue(hintsHiddenByMove(rest, Offset(109f, 100f), 8f))
        assertFalse(hintsHiddenByMove(rest, Offset(105f, 106f), 8f))
        assertTrue(hintsHiddenByMove(rest, Offset(106f, 107f), 8f))
        assertFalse(hintsHiddenByMove(rest, rest, 8f))
    }

    // endregion
}
