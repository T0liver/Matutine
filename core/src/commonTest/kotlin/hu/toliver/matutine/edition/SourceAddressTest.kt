package hu.toliver.matutine.edition

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SourceAddressTest {
    private val day = LocalDate(2026, 11, 7)

    @Test
    fun twoFeedsOnOneHost_getSeparateCounts() = runTest {
        val one = "https://news.example/one.xml"
        val two = "https://news.example/two.xml"
        val edition = generate(
            feeds = listOf(SourceEntry(one), SourceEntry(two)),
            documents = mapOf(
                one to rss("Desk", "Alpha"),
                two to rss("Desk", "Beta"),
            ),
        ).edition

        assertEquals(listOf(one, two), edition.stories.map { it.sourceAddress })
        assertEquals(1, storyCountForSource(edition, one))
        assertEquals(1, storyCountForSource(edition, two))
        assertTrue(edition.failedFeedAddresses.isEmpty())
    }

    @Test
    fun loadedFeedWithZeroStories_isNotMarkedFailed() = runTest {
        val empty = "https://news.example/empty.xml"
        val full = "https://news.example/full.xml"
        val edition = generate(
            feeds = listOf(SourceEntry(empty), SourceEntry(full)),
            documents = mapOf(
                empty to rss("Desk", headline = null),
                full to rss("Desk", "Kept"),
            ),
        ).edition

        assertEquals(listOf(full), edition.stories.map { it.sourceAddress })
        assertEquals(0, storyCountForSource(edition, empty))
        assertEquals(1, storyCountForSource(edition, full))
        assertFalse(empty in edition.failedFeedAddresses)
        assertTrue(edition.sourceNotes.isEmpty())
    }

    @Test
    fun failedFeed_isMarkedOnItsOwnRow() = runTest {
        val paused = "https://news.example/paused.xml"
        val bad = "https://news.example/bad.xml"
        val empty = "https://news.example/empty.xml"
        val full = "https://news.example/full.xml"
        val generated = generate(
            feeds = listOf(
                SourceEntry(paused, on = false),
                SourceEntry(bad),
                SourceEntry(empty),
                SourceEntry(full),
            ),
            documents = mapOf(
                empty to rss("Desk", headline = null),
                full to rss("Desk", "Kept"),
            ),
            failing = setOf(bad),
        )

        assertFalse(paused in generated.reads)
        assertEquals(listOf(full), generated.edition.stories.map { it.sourceAddress })
        assertEquals(listOf(bad), generated.edition.failedFeedAddresses)
        assertEquals(listOf(FEED_DIDNT_LOAD), generated.edition.sourceNotes)
        assertEquals(0, storyCountForSource(generated.edition, empty))
        assertEquals(0, storyCountForSource(generated.edition, bad))
        assertEquals(1, storyCountForSource(generated.edition, full))
        assertFalse(empty in generated.edition.failedFeedAddresses)
        assertFalse(paused in generated.edition.failedFeedAddresses)
    }

    @Test
    fun icsEvent_countsOnlyOnItsCalendar() = runTest {
        val paused = "https://cal.example/paused.ics"
        val work = "https://cal.example/work.ics"
        val home = "https://cal.example/home.ics"
        val down = "https://cal.example/down.ics"
        val feed = "https://news.example/full.xml"
        val generated = generate(
            feeds = listOf(SourceEntry(feed)),
            documents = mapOf(
                feed to rss("Desk", "Kept"),
                work to ics("Planning", "20261107T093000Z", "20261107T100000Z"),
                home to ics("Dentist", "20261107T150000Z", "20261107T160000Z"),
            ),
            calendars = listOf(
                SourceEntry(paused, on = false),
                SourceEntry(work),
                SourceEntry(home),
                SourceEntry(down),
            ),
            failing = setOf(down),
            snapshot = CalendarSnapshot(
                occurrences = listOf(
                    CalendarOccurrence(
                        title = "Phone standup",
                        startEpochSecond = utc(8, 0),
                        endEpochSecond = utc(8, 30),
                    ),
                ),
            ),
        )

        assertFalse(paused in generated.reads)
        assertEquals(listOf(down), generated.edition.failedCalendarAddresses)
        assertTrue(generated.edition.sourceNotes.isEmpty())
        assertFalse(generated.edition.sourceNotes.contains(CALENDAR_LINK_DIDNT_OPEN))
        assertEquals(
            listOf(
                EditionEvent("Phone standup", "8:00"),
                EditionEvent("Planning", "9:30", sourceAddress = work),
                EditionEvent("Dentist", "15:00", sourceAddress = home),
            ),
            generated.edition.events,
        )
        assertEquals(1, eventCountForSource(generated.edition, work))
        assertEquals(1, eventCountForSource(generated.edition, home))
        assertEquals(0, eventCountForSource(generated.edition, down))
        assertEquals(0, eventCountForSource(generated.edition, paused))
        assertEquals("", generated.edition.events.first().sourceAddress)
    }

    @Test
    fun legacyEditionJson_withoutTheNewFields_stillDecodes() {
        val json = """
            {"id":"morning-2026-11-07","revision":1,"dayKey":"2026-11-07","role":"morning","mastheadName":"Matutine","dateLine":"Saturday, November 7, 2026","isSample":false,"briefing":"Kept","stories":[{"headline":"Lead","sourceName":"Wire","deck":"Deck.","sourceUrl":"https://news.example/story","rank":"lead"}],"events":[{"title":"Standup","timeLabel":"9:00"}],"tasks":[],"sourceNotes":["That feed didn't load."]}
        """.trimIndent()

        val edition = decodeEdition(json)

        assertEquals("", edition.stories.single().sourceAddress)
        assertEquals("", edition.events.single().sourceAddress)
        assertTrue(edition.failedFeedAddresses.isEmpty())
        assertTrue(edition.failedCalendarAddresses.isEmpty())
        assertFalse(editionRecordsSourceAddresses(edition))
        assertEquals(listOf(FEED_DIDNT_LOAD), edition.sourceNotes)
        assertEquals("Lead", edition.stories.single().headline)
    }

    @Test
    fun transcriptApply_keepsSourceAddressOnTheSameSlot() {
        val edition = Edition(
            id = "morning-2026-11-07",
            revision = 1,
            dayKey = "2026-11-07",
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Saturday, November 7, 2026",
            isSample = false,
            briefing = "Kept",
            stories = listOf(
                EditionStory(
                    headline = "One",
                    sourceName = "Desk",
                    deck = "Deck.",
                    sourceUrl = "https://news.example/1",
                    rank = StoryRank.lead,
                    sourceAddress = "https://news.example/a.xml",
                ),
                EditionStory(
                    headline = "Two",
                    sourceName = "Desk",
                    deck = "Deck.",
                    sourceUrl = "https://news.example/2",
                    rank = StoryRank.secondary,
                    sourceAddress = "https://news.example/b.xml",
                ),
            ),
            events = listOf(
                EditionEvent("Planning", "9:30", sourceAddress = "https://cal.example/work.ics"),
                EditionEvent("Phone standup", "8:00"),
            ),
            tasks = emptyList(),
            failedFeedAddresses = listOf("https://news.example/bad.xml"),
            failedCalendarAddresses = listOf("https://cal.example/down.ics"),
        )

        val applied = EditionTranscript.apply(edition, EditionTranscript.render(edition))

        assertEquals(
            listOf("https://news.example/a.xml", "https://news.example/b.xml"),
            applied.stories.map { it.sourceAddress },
        )
        assertEquals(
            listOf("https://cal.example/work.ics", ""),
            applied.events.map { it.sourceAddress },
        )
        assertEquals(edition.failedFeedAddresses, applied.failedFeedAddresses)
        assertEquals(edition.failedCalendarAddresses, applied.failedCalendarAddresses)

        val swapped = EditionTranscript.render(edition)
            .replace(
                """
                One
                Desk
                Deck.
                https://news.example/1
                """.trimIndent(),
                "FIRST_BLOCK",
            )
            .replace(
                """
                Two
                Desk
                Deck.
                https://news.example/2
                """.trimIndent(),
                """
                One
                Desk
                Deck.
                https://news.example/1
                """.trimIndent(),
            )
            .replace(
                "FIRST_BLOCK",
                """
                Two
                Desk
                Deck.
                https://news.example/2
                """.trimIndent(),
            )
        val reordered = EditionTranscript.apply(edition, swapped)

        assertEquals(listOf("Two", "One"), reordered.stories.map { it.headline })
        assertEquals(
            listOf("https://news.example/a.xml", "https://news.example/b.xml"),
            reordered.stories.map { it.sourceAddress },
        )
    }

    private suspend fun generate(
        feeds: List<SourceEntry>,
        documents: Map<String, String>,
        calendars: List<SourceEntry> = emptyList(),
        failing: Set<String> = emptySet(),
        snapshot: CalendarSnapshot? = null,
    ): Generated {
        val reads = mutableListOf<String>()
        val store = AddressMemoryStore(
            sourceList = SourceList(
                feeds = feeds.map { it.address },
                feedEntries = feeds,
                calendars = calendars.map { it.address },
                calendarEntries = calendars,
            ),
            snapshot = snapshot,
        )
        val repo = LocalEditionRepository(
            store,
            today = { day },
            timeZone = TimeZone.UTC,
            readFeed = { url ->
                reads += url
                if (url in failing) error("offline")
                documents.getValue(url)
            },
            readCalDav = { error("caldav must not be read") },
        )
        return Generated(repo.generateToday().getOrThrow(), reads)
    }

    private fun utc(hour: Int, minute: Int): Long =
        LocalDateTime(2026, 11, 7, hour, minute, 0).toInstant(TimeZone.UTC).epochSeconds
}

private data class Generated(val edition: Edition, val reads: List<String>)

private class AddressMemoryStore(
    private var sourceList: SourceList?,
    private var snapshot: CalendarSnapshot?,
) : EditionStore {
    private var morning: Edition? = null

    override fun readSourceList(): SourceList? = sourceList

    override fun writeSourceList(sourceList: SourceList) {
        this.sourceList = sourceList
    }

    override fun readSettings(): ReaderSettings? = null

    override fun writeSettings(settings: ReaderSettings) = Unit

    override fun loadMorningEdition(dayKey: String): Edition? =
        morning?.takeIf { it.dayKey == dayKey }

    override fun saveMorningEdition(edition: Edition) {
        morning = edition
    }

    override fun loadExtras(dayKey: String): List<Edition> = emptyList()

    override fun saveExtra(edition: Edition) = Unit

    override fun readCalendarSnapshot(): CalendarSnapshot? = snapshot

    override fun writeCalendarSnapshot(snapshot: CalendarSnapshot) {
        this.snapshot = snapshot
    }

    override fun readCalDavAccount(): CalDavAccount? = null

    override fun writeCalDavAccount(account: CalDavAccount) = Unit

    override fun readProcessConfig(): ServerProcessConfig? = null

    override fun writeProcessConfig(config: ServerProcessConfig) = Unit
}

private fun rss(source: String, headline: String?): String {
    val item = if (headline == null) {
        ""
    } else {
        "<item><title>$headline</title><link>https://news.example/$headline</link><description>Deck.</description></item>"
    }
    return """<?xml version="1.0"?><rss version="2.0"><channel><title>$source</title>$item</channel></rss>"""
}

private fun ics(summary: String, start: String, end: String): String = """
    BEGIN:VCALENDAR
    BEGIN:VEVENT
    SUMMARY:$summary
    DTSTART:$start
    DTEND:$end
    END:VEVENT
    END:VCALENDAR
""".trimIndent()
