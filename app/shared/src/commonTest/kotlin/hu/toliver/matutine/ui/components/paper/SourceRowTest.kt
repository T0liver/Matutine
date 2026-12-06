package hu.toliver.matutine.ui.components.paper

import androidx.compose.ui.unit.dp
import hu.toliver.matutine.edition.CALENDAR_LINK_DIDNT_OPEN
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.EditionEvent
import hu.toliver.matutine.edition.EditionRole
import hu.toliver.matutine.edition.EditionStory
import hu.toliver.matutine.edition.FEED_DIDNT_LOAD
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.SourceWeight
import hu.toliver.matutine.edition.StoryRank
import hu.toliver.matutine.edition.editionRecordsSourceAddresses
import hu.toliver.matutine.ui.theme.Space
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class SourceRowTest {

    @Test
    fun sourceHostStripsSchemeCredentialsPortPathAndLeadingWww() {
        assertEquals("feeds.bbci.co.uk", sourceHost("https://feeds.bbci.co.uk/news/rss.xml"))
        assertEquals("dev-wire.example", sourceHost("  https://dev-wire.example/atom.xml "))
        assertEquals("theguardian.com", sourceHost("https://www.theguardian.com/uk/rss"))
        assertEquals("calendar.example", sourceHost("https://user:pass@calendar.example:8443/dav/personal/?x=1#top"))
        assertEquals("calendar.example", sourceHost("calendar.example/work.ics"))
        assertEquals("[::1]", sourceHost("http://[::1]:8080/rss"))
        assertEquals("", sourceHost("   "))
    }

    @Test
    fun monogramInitialsMatchSpecWireframesAndDisplayNames() {
        assertEquals("BB", monogramInitials("feeds.bbci.co.uk"))
        assertEquals("DW", monogramInitials("dev-wire.example"))
        assertEquals("DW", monogramInitials("Dev Wire"))
        assertEquals("CA", monogramInitials("calendar.example"))
        assertEquals("TH", monogramInitials("www.theguardian.com"))
        assertEquals("DW", monogramInitials("DW"))
        assertEquals("A", monogramInitials("a"))
        assertEquals("", monogramInitials("   "))
    }

    @Test
    fun sourceRowDimensionsAndCopyMatchSpecThreeSeven() {
        assertEquals(40.dp, MonogramDefaultSize)
        assertEquals(20.dp, MonogramIconSize)
        assertEquals(64.dp, SourceRowMinHeight)
        assertEquals(Space.s3, SourceRowGap)
        assertEquals(52.dp, SourceRowPanelIndent)
        assertEquals(16.dp, SourceRowPanelGap)
        assertEquals(20.dp, SourceRowPanelBottomPadding)
        assertEquals(0.6f, SourceRowPausedAlpha)

        assertEquals("Expanded", sourceRowStateDescription(expanded = true))
        assertEquals("Collapsed", sourceRowStateDescription(expanded = false))
        assertEquals(90f, sourceRowChevronRotation(expanded = true))
        assertEquals(0f, sourceRowChevronRotation(expanded = false))
        assertEquals("Reading the feed.", SourceRowBusyMeta)
        assertEquals("Paused. It isn’t read for the next edition.", SourceRowPausedMeta)
        assertEquals("1 story today", SourceOneStoryToday)
        assertEquals("No story today", SourceNoStoryToday)
        assertEquals("Up to 5 stories.", sourceWeightHelp(SourceWeight.Normal))
        assertEquals(0, countStoriesForFeed(null, SourceEntry("https://example.com/rss.xml")))
    }

    @Test
    fun blankAddresses_keepTheHostGuessAndLeftoverNote() {
        val edition = Edition(
            id = "morning-2026-11-07",
            revision = 1,
            dayKey = "2026-11-07",
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Saturday, November 7, 2026",
            isSample = false,
            briefing = "",
            stories = listOf(
                EditionStory(
                    headline = "Lead",
                    sourceName = "Wire",
                    deck = "",
                    sourceUrl = "https://news.example/story",
                    rank = StoryRank.lead,
                ),
            ),
            events = listOf(
                EditionEvent("Standup", "9:00"),
                EditionEvent("Lunch", "12:30"),
            ),
            tasks = emptyList(),
            sourceNotes = listOf(FEED_DIDNT_LOAD),
        )
        val one = SourceEntry("https://news.example/one.xml")
        val two = SourceEntry("https://news.example/two.xml")

        assertFalse(editionRecordsSourceAddresses(edition))
        assertEquals(1, countStoriesForFeed(edition, one))
        assertEquals(1, countStoriesForFeed(edition, two))
        assertEquals(mapOf(0 to FEED_DIDNT_LOAD), feedFailureNotesByIndex(listOf(one, two), edition))
        assertEquals(2, countEventsForCalendar(edition, SourceEntry("https://cal.example/a.ics")))
        assertEquals(2, countEventsForCalendar(edition, SourceEntry("https://cal.example/b.ics")))
        assertNull(calendarFailureText(edition, SourceEntry("https://cal.example/a.ics")))
    }

    @Test
    fun recordedAddresses_matchOneRowAndLeaveAnEmptyFeedClear() {
        val one = "https://news.example/one.xml"
        val empty = "https://news.example/empty.xml"
        val bad = "https://news.example/bad.xml"
        val work = "https://cal.example/work.ics"
        val edition = Edition(
            id = "morning-2026-11-07",
            revision = 1,
            dayKey = "2026-11-07",
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Saturday, November 7, 2026",
            isSample = false,
            briefing = "",
            stories = listOf(
                EditionStory(
                    headline = "Lead",
                    sourceName = "Wire",
                    deck = "",
                    sourceUrl = "https://news.example/story",
                    rank = StoryRank.lead,
                    sourceAddress = one,
                ),
            ),
            events = listOf(
                EditionEvent("Planning", "9:30", sourceAddress = work),
                EditionEvent("Phone standup", "8:00"),
            ),
            tasks = emptyList(),
            sourceNotes = listOf(FEED_DIDNT_LOAD),
            failedFeedAddresses = listOf(bad),
            failedCalendarAddresses = listOf("https://cal.example/down.ics"),
        )

        assertEquals(1, countStoriesForFeed(edition, SourceEntry(one)))
        assertEquals(0, countStoriesForFeed(edition, SourceEntry(empty)))
        assertEquals(
            mapOf(2 to FEED_DIDNT_LOAD),
            feedFailureNotesByIndex(
                listOf(SourceEntry(one), SourceEntry(empty), SourceEntry(bad)),
                edition,
            ),
        )
        assertEquals(1, countEventsForCalendar(edition, SourceEntry(work)))
        assertEquals(0, countEventsForCalendar(edition, SourceEntry("https://cal.example/home.ics")))
        assertEquals(CALENDAR_LINK_DIDNT_OPEN, calendarFailureText(edition, SourceEntry("https://cal.example/down.ics")))
        assertNull(calendarFailureText(edition, SourceEntry(work)))
    }
}
