package hu.toliver.matutine.ui.components.paper

import androidx.compose.ui.unit.dp
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.SourceWeight
import hu.toliver.matutine.ui.theme.Space
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
