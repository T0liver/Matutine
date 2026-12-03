package hu.toliver.matutine.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** Pins the theme mode ids and which palette each mode resolves to. */
class MatutineThemeTest {

    @Test
    fun fromIdMapsLightAndDark() {
        assertEquals(ThemeMode.Light, ThemeMode.fromId("light"))
        assertEquals(ThemeMode.Dark, ThemeMode.fromId("dark"))
        assertEquals(ThemeMode.Light, ThemeMode.fromId("  Light "))
    }

    @Test
    fun fromIdReadsEverythingElseAsSystem() {
        assertEquals(ThemeMode.System, ThemeMode.fromId("system"))
        assertEquals(ThemeMode.System, ThemeMode.fromId("newsprint"))
        assertEquals(ThemeMode.System, ThemeMode.fromId("future-name"))
        assertEquals(ThemeMode.System, ThemeMode.fromId(""))
        assertEquals(ThemeMode.System, ThemeMode.fromId(null))
    }

    @Test
    fun systemModeFollowsTheSystemDarkSetting() {
        assertSame(FrostLight, frostColorsFor(ThemeMode.System, systemDark = false))
        assertSame(FrostDark, frostColorsFor(ThemeMode.System, systemDark = true))
    }

    @Test
    fun lightAndDarkModesIgnoreTheSystemDarkSetting() {
        assertSame(FrostLight, frostColorsFor(ThemeMode.Light, systemDark = true))
        assertSame(FrostLight, frostColorsFor(ThemeMode.Light, systemDark = false))
        assertSame(FrostDark, frostColorsFor(ThemeMode.Dark, systemDark = true))
        assertSame(FrostDark, frostColorsFor(ThemeMode.Dark, systemDark = false))
    }
}
