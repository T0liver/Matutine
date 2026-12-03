package hu.toliver.matutine.theme

import hu.toliver.matutine.edition.DEFAULT_EDITION_THEME
import hu.toliver.matutine.edition.EDITION_THEME_OPTIONS
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals

class EditionThemeTest {
    @Test
    fun resolveEditionTheme_lightAndDarkGiveTheirFrostPalette() {
        assertEquals(FrostLight.toEditionColors(), resolveEditionTheme("light", systemDark = true))
        assertEquals(FrostDark.toEditionColors(), resolveEditionTheme("dark", systemDark = false))
    }

    @Test
    fun resolveEditionTheme_systemFollowsTheSystemSetting() {
        assertEquals(FrostLight.toEditionColors(), resolveEditionTheme("system", systemDark = false))
        assertEquals(FrostDark.toEditionColors(), resolveEditionTheme("system", systemDark = true))
        assertEquals(FrostDark.toEditionColors(), resolveEditionTheme(DEFAULT_EDITION_THEME, systemDark = true))
    }

    @Test
    fun resolveEditionTheme_oldNewsprintAndUnknownIdsFollowTheSystem() {
        assertEquals(FrostDark.toEditionColors(), resolveEditionTheme("newsprint", systemDark = true))
        assertEquals(FrostLight.toEditionColors(), resolveEditionTheme("newsprint", systemDark = false))
        assertEquals(FrostDark.toEditionColors(), resolveEditionTheme("future-name", systemDark = true))
        assertEquals(FrostLight.toEditionColors(), resolveEditionTheme("", systemDark = false))
    }

    @Test
    fun everyOfferedThemeIdMapsToItsThemeMode() {
        val modes = EDITION_THEME_OPTIONS.map { (id, _) -> ThemeMode.fromId(id) }
        assertEquals(listOf(ThemeMode.System, ThemeMode.Light, ThemeMode.Dark), modes)
        assertEquals(EDITION_THEME_OPTIONS.map { it.first }, modes.map { it.id })
    }
}
