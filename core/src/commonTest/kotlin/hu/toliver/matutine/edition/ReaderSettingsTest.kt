package hu.toliver.matutine.edition

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReaderSettingsTest {
    @Test
    fun emptySettingsDocument_defaultsNotificationTimeToSeven() {
        val settings = decodeReaderSettings("{}")
        assertEquals(DEFAULT_NOTIFICATION_TIME, settings.notificationTime)
        assertEquals(DEFAULT_NOTIFICATION_TIME, settings.resolvedNotificationTime())
    }

    @Test
    fun parseNotificationTime_acceptsHourAndMinute() {
        assertEquals(7 to 0, parseNotificationTime("07:00"))
        assertEquals(23 to 59, parseNotificationTime("23:59"))
        assertNull(parseNotificationTime("25:00"))
        assertNull(parseNotificationTime("seven"))
    }

    @Test
    fun resolvedNotificationTime_fallsBackWhenInvalid() {
        val settings = ReaderSettings(notificationTime = "bad")
        assertEquals(DEFAULT_NOTIFICATION_TIME, settings.resolvedNotificationTime())
    }

    @Test
    fun emptySettingsDocument_defaultsPaperCustomization() {
        val settings = decodeReaderSettings("{}")
        assertEquals(EDITION_READY_NOTIFICATION_BODY, settings.resolvedNotificationBody())
        assertEquals(DEFAULT_EDITION_THEME, settings.resolvedEditionTheme())
        assertEquals(DEFAULT_EDITION_LAYOUT, settings.resolvedEditionLayout())
        assertEquals("", settings.geminiKey)
    }

    @Test
    fun resolvedNotificationBody_fallsBackWhenBlank() {
        val settings = ReaderSettings(notificationBody = "  ")
        assertEquals(EDITION_READY_NOTIFICATION_BODY, settings.resolvedNotificationBody())
    }

    @Test
    fun resolvedThemeAndLayout_fallBackWhenUnknown() {
        val settings = ReaderSettings(editionTheme = "moonlit", editionLayout = "tabloid")
        assertEquals(DEFAULT_EDITION_THEME, settings.resolvedEditionTheme())
        assertEquals(DEFAULT_EDITION_LAYOUT, settings.resolvedEditionLayout())
    }

    @Test
    fun themeOptions_areSystemLightAndDark() {
        assertEquals(
            listOf("system" to "Follow system", "light" to "Light", "dark" to "Dark"),
            EDITION_THEME_OPTIONS,
        )
        assertEquals("system", DEFAULT_EDITION_THEME)
    }

    @Test
    fun layoutOptions_stayNewsprintColumns() {
        assertEquals(listOf("newsprint" to "Newsprint columns"), EDITION_LAYOUT_OPTIONS)
        assertEquals("newsprint", DEFAULT_EDITION_LAYOUT)
    }

    @Test
    fun resolvedEditionTheme_keepsEachKnownId() {
        assertEquals("system", ReaderSettings(editionTheme = "system").resolvedEditionTheme())
        assertEquals("light", ReaderSettings(editionTheme = "light").resolvedEditionTheme())
        assertEquals("dark", ReaderSettings(editionTheme = "dark").resolvedEditionTheme())
        assertEquals("dark", ReaderSettings(editionTheme = "  Dark ").resolvedEditionTheme())
    }

    @Test
    fun resolvedEditionTheme_readsOldNewsprintAsSystem() {
        val settings = decodeReaderSettings("""{"editionTheme":"newsprint"}""")
        assertEquals("newsprint", settings.editionTheme)
        assertEquals("system", settings.resolvedEditionTheme())
    }

    @Test
    fun resolvedEditionTheme_readsUnknownEmptyAndMissingIdsAsSystem() {
        assertEquals("system", ReaderSettings(editionTheme = "moonlit").resolvedEditionTheme())
        assertEquals("system", ReaderSettings(editionTheme = "").resolvedEditionTheme())
        assertEquals("system", decodeReaderSettings("{}").resolvedEditionTheme())
    }

    @Test
    fun normalizeEditionThemeId_acceptsOnlyTheThreeIds() {
        assertEquals("system", normalizeEditionThemeId("system"))
        assertEquals("light", normalizeEditionThemeId(" Light "))
        assertEquals("dark", normalizeEditionThemeId("DARK"))
        assertNull(normalizeEditionThemeId("newsprint"))
        assertNull(normalizeEditionThemeId(""))
    }

    @Test
    fun legacySettingsJsonWithoutDayLines_guessesFirstCustomAsOwnAndRestAsDayLines() {
        val legacyJson = """{"topics":["Technology","bike","Dentist at three","Finance","Call Alex"]}"""
        assertFalse(legacyJson.contains("dayLines"))

        val decoded = decodeReaderSettings(legacyJson)
        assertEquals(
            listOf("Technology", "bike", "Dentist at three", "Finance", "Call Alex"),
            decoded.topics,
        )
        assertEquals(listOf("Dentist at three", "Call Alex"), decoded.dayLines)

        val nullDayLines = decodeReaderSettings(
            """{"topics":["Technology","bike","Dentist at three"],"dayLines":null}""",
        )
        assertEquals(listOf("Dentist at three"), nullDayLines.dayLines)

        val encoded = encodeReaderSettings(decoded)
        assertTrue(encoded.contains(""""dayLines":["Dentist at three","Call Alex"]"""))
    }

    @Test
    fun newSettingsJsonWithExplicitEmptyDayLines_keepsEmptyDayLinesWithManyOwnTopics() {
        val json = """{"topics":["Technology","bike","Rust","Kotlin"],"dayLines":[]}"""
        val decoded = decodeReaderSettings(json)
        assertEquals(listOf("Technology", "bike", "Rust", "Kotlin"), decoded.topics)
        assertEquals(emptyList(), decoded.dayLines)

        val roundTripped = decodeReaderSettings(encodeReaderSettings(decoded))
        assertEquals(listOf("Technology", "bike", "Rust", "Kotlin"), roundTripped.topics)
        assertEquals(emptyList(), roundTripped.dayLines)
    }

    @Test
    fun topicsFromInterestsWithMultipleOwnTopics_ordersChoicesThenOwnTopicsThenDayLines() {
        val topics = topicsFromInterests(
            selectedChoices = listOf("Science", "Local"),
            ownTopics = listOf("  bike ", "", "Rust"),
            dayLines = listOf("  Dentist at three ", " "),
        )
        val dayLines = dayLinesFromInterests(listOf("  Dentist at three ", " "))

        assertEquals(listOf("Science", "Local", "bike", "Rust", "Dentist at three"), topics)
        assertEquals(listOf("Dentist at three"), dayLines)
    }

    @Test
    fun retainDayLinesInTopics_keepsOnlyMarkedSubsetRespectingMultiplicity() {
        val topics = listOf("Technology", "bike", "Dentist at three", "bike")
        assertEquals(
            listOf("Dentist at three", "bike"),
            retainDayLinesInTopics(topics, listOf("  Dentist at three ", "missing", "bike", "")),
        )
        assertEquals(
            listOf("Dentist at three"),
            retainDayLinesInTopics(
                listOf("Technology", "Dentist at three"),
                listOf("Dentist at three", "Dentist at three"),
            ),
        )
        assertEquals(emptyList(), retainDayLinesInTopics(emptyList(), listOf("Dentist at three")))
    }
}
