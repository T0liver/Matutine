package hu.toliver.matutine.edition

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class SourceCapTest {
    private val day = LocalDate(2026, 12, 5)
    private val topics = listOf("Technology", "Finance")

    @Test
    fun weight_doesNotChangeRankWhenCapsAreNotReached() {
        val parsed = listOf(
            Result.success(
                listOf(
                    item("Park opens", "Trees planted."),
                    item("Port reopens", "Ships return."),
                ),
            ),
            Result.success(
                listOf(item("Technology stocks rally", "Finance desks watch closely.")),
            ),
        )
        val expected = listOf(
            "Technology stocks rally" to StoryRank.lead,
            "Park opens" to StoryRank.secondary,
            "Port reopens" to StoryRank.note,
        )
        val assignments = listOf(
            listOf(SourceWeight.Less, SourceWeight.Less),
            listOf(SourceWeight.Normal, SourceWeight.Normal),
            listOf(SourceWeight.More, SourceWeight.More),
            listOf(SourceWeight.Less, SourceWeight.More),
            listOf(SourceWeight.More, SourceWeight.Less),
            emptyList(),
        )
        assignments.forEach { weights ->
            val stories = edition(parsed, topics, weights).stories
            assertEquals(expected, stories.map { it.headline to it.rank }, weights.toString())
        }
    }

    @Test
    fun capsAreTwoFiveAndTenChosenByTopicFit() {
        val titles = (1..12).map { "Story $it" }
        val parsed = listOf(Result.success(titles.map { item(it, "Deck.") }))
        fun headlines(weight: SourceWeight) =
            edition(parsed, emptyList(), listOf(weight)).stories.map { it.headline }

        assertEquals(LESS_STORY_CAP, SourceWeight.Less.storyCap())
        assertEquals(NORMAL_STORY_CAP, SourceWeight.Normal.storyCap())
        assertEquals(MORE_STORY_CAP, SourceWeight.More.storyCap())
        assertEquals(titles.take(2), headlines(SourceWeight.Less))
        assertEquals(titles.take(5), headlines(SourceWeight.Normal))
        assertEquals(titles.take(10), headlines(SourceWeight.More))
    }

    @Test
    fun lessWeight_keepsTheTwoBestTopicFits() {
        val parsed = listOf(
            Result.success(
                listOf(
                    item("Alpha", "Quiet."),
                    item("Beta rust", "A note."),
                    item("Gamma", "School and rust."),
                    item("Delta", "Nothing."),
                ),
            ),
        )
        val stories = edition(parsed, listOf("rust", "school"), listOf(SourceWeight.Less)).stories
        assertEquals(listOf("Gamma", "Beta rust"), stories.map { it.headline })
        assertEquals(listOf(StoryRank.lead, StoryRank.secondary), stories.map { it.rank })
    }

    @Test
    fun equalTopicFit_newerDateThenSourceOrder() {
        val older = Instant.parse("2020-01-01T00:00:00Z")
        val newer = Instant.parse("2024-06-01T00:00:00Z")
        val parsed = listOf(
            Result.success(
                listOf(
                    item("Older match", "games", older),
                    item("Newer match", "games", newer),
                    item("Undated match", "games"),
                ),
            ),
            Result.success(
                listOf(item("Same day later source", "games", newer)),
            ),
        )
        val headlines = edition(
            parsed,
            listOf("games"),
            listOf(SourceWeight.More, SourceWeight.Less),
        ).stories.map { it.headline }
        assertEquals(
            listOf("Newer match", "Same day later source", "Older match", "Undated match"),
            headlines,
        )
    }

    @Test
    fun lessWeight_equalFitKeepsTheNewerDates() {
        val parsed = listOf(
            Result.success(
                listOf(
                    item("Year 2020", "games", Instant.parse("2020-01-01T00:00:00Z")),
                    item("Year 2021", "games", Instant.parse("2021-01-01T00:00:00Z")),
                    item("Year 2024", "games", Instant.parse("2024-01-01T00:00:00Z")),
                    item("Year 2022", "games", Instant.parse("2022-01-01T00:00:00Z")),
                ),
            ),
        )
        val headlines = edition(parsed, listOf("games"), listOf(SourceWeight.Less)).stories.map { it.headline }
        assertEquals(listOf("Year 2024", "Year 2022"), headlines)
    }

    @Test
    fun undatedItems_keepSourceOrder() {
        val parsed = listOf(
            Result.success(
                listOf(
                    item("First", "games"),
                    item("Second", "games"),
                    item("Third", "games"),
                    item("Fourth", "games"),
                ),
            ),
        )
        val headlines = edition(parsed, listOf("games"), listOf(SourceWeight.Less)).stories.map { it.headline }
        assertEquals(listOf("First", "Second"), headlines)
    }

    @Test
    fun failingSource_notesOnceAndThePageCompletes() {
        val edition = edition(
            listOf(
                Result.failure(IllegalStateException("nope")),
                Result.success(listOf(item("Kept", "Deck."))),
            ),
            emptyList(),
            emptyList(),
        )
        assertEquals(listOf("Kept"), edition.stories.map { it.headline })
        assertEquals(listOf(FEED_DIDNT_LOAD), edition.sourceNotes)
    }

    @Test
    fun everySourceFailing_errors() {
        val result = runCatching {
            edition(
                listOf(Result.failure(IllegalStateException("nope"))),
                emptyList(),
                emptyList(),
            )
        }
        assertTrue(result.isFailure)
        assertEquals(FEED_DIDNT_LOAD, result.exceptionOrNull()?.message)
    }

    @Test
    fun parseRss_readsPubDateAndPrefersItOverDcDate() {
        val both = parseRss(
            rssItem(
                "Both",
                "<pubDate>Sun, 19 May 2002 15:21:36 GMT</pubDate><dc:date>2024-01-01T00:00:00Z</dc:date>",
            ),
        ).single()
        assertEquals(utc(2002, 5, 19, 15, 21, 36), both.published)

        val offset = parseRss(
            rssItem("Offset", "<pubDate>Mon, 20 May 2002 10:00:00 +0200</pubDate>"),
        ).single()
        assertEquals(utc(2002, 5, 20, 8, 0, 0), offset.published)

        val dcOnly = parseRss(rssItem("Dc", "<dc:date>2024-01-01</dc:date>")).single()
        assertEquals(Instant.parse("2024-01-01T00:00:00Z"), dcOnly.published)

        val unreadable = parseRss(rssItem("Plain", "<pubDate>not a date</pubDate>")).single()
        assertEquals("Plain", unreadable.headline)
        assertNull(unreadable.published)
    }

    @Test
    fun parseAtom_prefersPublishedOverUpdated() {
        val entry = parseAtom(
            """
            <?xml version="1.0"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Desk</title>
              <entry>
                <title>Dated</title>
                <link rel="alternate" href="https://example.com/dated"/>
                <published>2003-12-13T18:30:02Z</published>
                <updated>2020-01-01T00:00:00Z</updated>
                <summary>Deck</summary>
              </entry>
              <entry>
                <title>Updated only</title>
                <link href="https://example.com/updated"/>
                <updated>2021-02-03T04:05:06Z</updated>
                <summary>Deck</summary>
              </entry>
            </feed>
            """.trimIndent(),
        )
        assertEquals(Instant.parse("2003-12-13T18:30:02Z"), entry[0].published)
        assertEquals(Instant.parse("2021-02-03T04:05:06Z"), entry[1].published)
    }

    private fun edition(
        parsed: List<Result<List<FeedItem>>>,
        topics: List<String>,
        weights: List<SourceWeight>,
    ) = EditionGenerator.fromFeedResults(
        date = day,
        parsed = parsed,
        existing = null,
        topics = topics,
        weights = weights,
    )
}

private fun item(headline: String, deck: String, published: Instant? = null) = FeedItem(
    sourceName = "Desk",
    headline = headline,
    deck = deck,
    sourceUrl = "https://example.com/$headline",
    published = published,
)

private fun rssItem(title: String, extra: String) = """
    <?xml version="1.0"?>
    <rss version="2.0">
      <channel>
        <title>Desk</title>
        <item>
          <title>$title</title>
          <link>https://example.com/$title</link>
          <description>Deck.</description>
          $extra
        </item>
      </channel>
    </rss>
""".trimIndent()

private fun utc(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int): Instant =
    LocalDateTime(year, month, day, hour, minute, second).toInstant(TimeZone.UTC)
