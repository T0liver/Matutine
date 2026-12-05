package hu.toliver.matutine.theme

import hu.toliver.matutine.edition.EDITION_THEME_OPTIONS
import hu.toliver.matutine.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals

class EditionThemeTest {
    @Test
    fun everyOfferedThemeIdMapsToItsThemeMode() {
        val modes = EDITION_THEME_OPTIONS.map { (id, _) -> ThemeMode.fromId(id) }
        assertEquals(listOf(ThemeMode.System, ThemeMode.Light, ThemeMode.Dark), modes)
        assertEquals(EDITION_THEME_OPTIONS.map { it.first }, modes.map { it.id })
    }
}