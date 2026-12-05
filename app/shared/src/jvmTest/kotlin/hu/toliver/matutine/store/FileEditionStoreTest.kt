package hu.toliver.matutine.store

import hu.toliver.matutine.edition.CalDavAccount
import hu.toliver.matutine.edition.CalendarOccurrence
import hu.toliver.matutine.edition.CalendarSnapshot
import hu.toliver.matutine.edition.EditionRole
import hu.toliver.matutine.edition.LocalEditionRepository
import hu.toliver.matutine.edition.ReaderSettings
import hu.toliver.matutine.edition.SampleGenerator
import hu.toliver.matutine.edition.SourceList
import hu.toliver.matutine.edition.StoryRank
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FileEditionStoreTest {
    @Test
    fun absentList_buildsSampleWithoutCreatingSourceList() = runBlocking {
        val dir = Files.createTempDirectory("matutine-absent").toFile()
        val store = FileEditionStore(dir.absolutePath)
        val edition = LocalEditionRepository(store)
            .loadCurrentMorningEdition()
            .getOrThrow()

        assertTrue(edition.isSample)
        assertEquals(StoryRank.lead, edition.stories.first().rank)
        assertNull(store.readSourceList())
        assertNull(store.readSettings())
        assertFalse(File(dir, "sources.json").exists())
        assertFalse(File(dir, "settings.json").exists())
    }

    @Test
    fun emptySourceList_doesNotBuildSample() = runBlocking {
        val dir = Files.createTempDirectory("matutine-empty").toFile()
        File(dir, "sources.json").writeText("""{"feeds":[],"calendars":[]}""")
        val store = FileEditionStore(dir.absolutePath)
        val result = LocalEditionRepository(store).loadCurrentMorningEdition()

        assertTrue(result.isFailure)
        assertTrue(store.readSourceList()?.feeds?.isEmpty() == true)
        assertFalse(File(dir, "editions").exists())
    }

    @Test
    fun writeSourceList_storesOneDocument() {
        val dir = Files.createTempDirectory("matutine-write-sources").toFile()
        val store = FileEditionStore(dir.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 1,
                feeds = listOf("https://example.com/rss.xml"),
                calendars = listOf("https://example.com/cal.ics"),
            ),
        )

        val file = File(dir, "sources.json")
        assertTrue(file.exists())
        assertFalse(file.readText().contains("Central banks"))
        assertEquals(listOf("https://example.com/rss.xml"), store.readSourceList()?.feeds)
        assertEquals(listOf("https://example.com/cal.ics"), store.readSourceList()?.calendars)
        assertEquals(1, store.readSourceList()?.revision)
    }

    @Test
    fun writeSettings_storesTopicsWithoutTouchingTheSourceList() {
        val dir = Files.createTempDirectory("matutine-settings").toFile()
        val store = FileEditionStore(dir.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 1,
                feeds = listOf("https://example.com/rss.xml"),
                calendars = listOf("https://example.com/cal.ics"),
            ),
        )

        store.writeSettings(ReaderSettings(topics = listOf("Technology", "Video games", "Rust", "school")))

        val settings = File(dir, "settings.json")
        assertTrue(settings.exists())
        assertEquals(
            listOf("Technology", "Video games", "Rust", "school"),
            store.readSettings()?.topics,
        )
        assertEquals(listOf("https://example.com/rss.xml"), store.readSourceList()?.feeds)
        assertEquals(listOf("https://example.com/cal.ics"), store.readSourceList()?.calendars)
        assertFalse(settings.readText().contains("https://example.com"))
    }

    @Test
    fun writeCalDavAccount_storesThePasswordOnlyInCalDavJson() {
        val dir = Files.createTempDirectory("matutine-caldav").toFile()
        val store = FileEditionStore(dir.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 1,
                feeds = listOf("https://example.com/rss.xml"),
            ),
        )
        store.writeCalDavAccount(
            CalDavAccount(
                url = "https://calendar.example/dav/personal/",
                username = "o",
                password = "local-secret",
            ),
        )

        val accountFile = File(dir, "caldav.json")
        assertTrue(accountFile.exists())
        assertEquals("local-secret", store.readCalDavAccount()?.password)
        assertFalse(File(dir, "sources.json").readText().contains("local-secret"))
        assertFalse(accountFile.readText().contains("BEGIN:VTODO"))
    }

    @Test
    fun corruptSourceList_failsLoadAndDoesNotWriteSample() = runBlocking {
        val dir = Files.createTempDirectory("matutine-corrupt").toFile()
        File(dir, "sources.json").writeText("not json")
        val store = FileEditionStore(dir.absolutePath)

        val result = LocalEditionRepository(store).loadCurrentMorningEdition()

        assertTrue(result.isFailure)
        assertFalse(File(dir, "editions").exists())
        assertEquals("not json", File(dir, "sources.json").readText())
    }

    @Test
    fun calendarSnapshot_roundTripsAndIsAbsentUntilWritten() {
        val dir = Files.createTempDirectory("matutine-snapshot").toFile()
        val store = FileEditionStore(dir.absolutePath)
        assertNull(store.readCalendarSnapshot())
        assertFalse(File(dir, "calendar-snapshot.json").exists())

        val snapshot = CalendarSnapshot(
            occurrences = listOf(
                CalendarOccurrence(title = "Planning", startEpochSecond = 1, endEpochSecond = 2),
            ),
        )
        store.writeCalendarSnapshot(snapshot)

        assertEquals(snapshot, store.readCalendarSnapshot())
        assertTrue(File(dir, "calendar-snapshot.json").exists())
        assertNull(store.readSourceList())
    }

    @Test
    fun saveExtra_roundTripsWithoutRewritingTheMorningFile() {
        val dir = Files.createTempDirectory("matutine-extra").toFile()
        val store = FileEditionStore(dir.absolutePath)
        val morning = SampleGenerator.forDay(LocalDate(2026, 11, 7)).copy(
            id = "morning-2026-11-07",
            isSample = false,
            briefing = "Morning stays",
        )
        store.saveMorningEdition(morning)
        val morningFile = File(dir, "editions/2026-11-07-morning.json")
        val before = morningFile.readText()
        val extra = morning.copy(
            id = "extra-2026-11-07-1",
            revision = 1,
            role = EditionRole.extra,
            briefing = "Extra",
        )
        val otherDay = extra.copy(id = "extra-2026-11-06-1", dayKey = "2026-11-06")

        store.saveExtra(extra)
        store.saveExtra(otherDay)

        assertEquals(before, morningFile.readText())
        assertEquals(listOf(extra), store.loadExtras("2026-11-07"))
        assertEquals(listOf(otherDay), store.loadExtras("2026-11-06"))
        assertEquals(morning, store.loadMorningEdition("2026-11-07"))
    }

    @Test
    fun legacySettingsFileWithoutDayLines_readsGuessAndRewritesNewShapeOnSave() {
        val dir = Files.createTempDirectory("matutine-legacy-settings").toFile()
        val settingsFile = File(dir, "settings.json")
        val legacyJson = """{"topics":["Technology","bike","Dentist at three","Call Alex"]}"""
        settingsFile.writeText(legacyJson)

        val store = FileEditionStore(dir.absolutePath)
        val repo = LocalEditionRepository(store)

        assertEquals(
            listOf("Technology", "bike", "Dentist at three", "Call Alex"),
            repo.savedTopics(),
        )
        assertEquals(listOf("Dentist at three", "Call Alex"), repo.savedDayLines())
        assertEquals(legacyJson, settingsFile.readText())

        repo.saveTopics(
            topics = listOf("Technology", "bike", "Rust"),
            dayLines = emptyList(),
        )
        assertTrue(settingsFile.readText().contains(""""dayLines":[]"""))

        val reloadedRepo = LocalEditionRepository(FileEditionStore(dir.absolutePath))
        assertEquals(listOf("Technology", "bike", "Rust"), reloadedRepo.savedTopics())
        assertEquals(emptyList(), reloadedRepo.savedDayLines())
    }
}
