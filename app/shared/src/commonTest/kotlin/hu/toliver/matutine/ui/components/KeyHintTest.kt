package hu.toliver.matutine.ui.components

import androidx.compose.ui.input.key.Key
import hu.toliver.matutine.ui.icons.MatutineIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class KeyHintTest {

    @Test
    fun aShortcutLabelIsOneKeycapPerWord() {
        assertEquals(listOf("Ctrl", "Enter"), KeyShortcut(Key.Enter, ctrl = true, label = "Ctrl Enter").keys)
        assertEquals(listOf("/"), KeyShortcut(Key.Slash, label = "/").keys)
        assertEquals(listOf("Alt", "Up"), keyCapsOf("  Alt   Up "))
        assertEquals(emptyList(), keyCapsOf(""))
    }

    @Test
    fun hintsAreHiddenUntilTheKeyLayerShowsThem() {
        assertFalse(KeyHintState().visible)
        assertTrue(KeyHintState(initiallyVisible = true).visible)
        val state = KeyHintState()
        state.visible = true
        assertTrue(state.visible)
    }

    @Test
    fun aHintShowsWhileHintsAreVisibleOrWhenAlwaysVisible() {
        assertFalse(keyHintShown(hintsVisible = false, alwaysVisible = false))
        assertTrue(keyHintShown(hintsVisible = true, alwaysVisible = false))
        assertTrue(keyHintShown(hintsVisible = false, alwaysVisible = true))
        assertTrue(keyHintShown(hintsVisible = true, alwaysVisible = true))
    }

    @Test
    fun theArrowNamesDrawTheArrowIcons() {
        assertSame(MatutineIcons.Up, keyCapIcon("Up"))
        assertSame(MatutineIcons.Down, keyCapIcon("Down"))
        assertNull(keyCapIcon("Enter"))
        assertNull(keyCapIcon("J"))
    }
}
