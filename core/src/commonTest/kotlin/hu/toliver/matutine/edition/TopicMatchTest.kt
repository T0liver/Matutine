package hu.toliver.matutine.edition

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TopicMatchTest {

    @Test
    fun topicMatches_agreesWithTopicFitAcrossHeadlineAndDeck() {
        val topics = listOf("  Technology ", "", "Video games", "Biology", "  ")
        val active = topics.map { it.trim() }.filter { it.isNotEmpty() }
        val items = listOf(
            FeedItem("Desk", "Markets open higher", "Traders watched the open.", "https://example.com/1"),
            FeedItem("Desk", "A studio ships video games", "Players lined up.", "https://example.com/2"),
            FeedItem("Desk", "TECHNOLOGY firms buy studios", "A week of Video Games.", "https://example.com/3"),
            FeedItem("Desk", "Quiet morning", "Advances in biology and technology.", "https://example.com/4"),
        )

        items.forEach { item ->
            val matches = topicMatches(item.headline, item.deck, topics)
            assertEquals(topicFit(item, active), matches.size, "Expected count match for ${item.headline}")
        }

        assertEquals(emptyList(), topicMatches(items[0].headline, items[0].deck, topics))
        assertEquals(listOf("Video games"), topicMatches(items[1].headline, items[1].deck, topics))
        assertEquals(listOf("Technology", "Video games"), topicMatches(items[2].headline, items[2].deck, topics))
        assertEquals(listOf("Technology", "Biology"), topicMatches(items[3].headline, items[3].deck, topics))
    }

    @Test
    fun topicMatches_returnsEmptyForBlankOrEmptyTopics() {
        assertEquals(emptyList(), topicMatches("Central banks pause", "Rates hold steady", emptyList()))
        assertEquals(emptyList(), topicMatches("Central banks pause", "Rates hold steady", listOf("", "   ")))
    }

    @Test
    fun topicMatches_matchesGeneratorStoryOrder() {
        val topics = listOf("Technology", "Finance")
        val items = listOf(
            FeedItem("Wire", "Local park opens", "Trees planted.", "https://example.com/1"),
            FeedItem("Wire", "Central banks pause", "Finance update.", "https://example.com/2"),
            FeedItem("Wire", "Technology stocks rally", "Finance desks watch closely.", "https://example.com/3"),
        )
        val generated = EditionGenerator.fromFeedResults(
            date = LocalDate(2026, 12, 4),
            parsed = listOf(Result.success(items)),
            existing = null,
            topics = topics,
        )

        assertEquals(
            listOf("Technology stocks rally", "Central banks pause", "Local park opens"),
            generated.stories.map { it.headline },
        )
        assertEquals(
            listOf(listOf("Technology", "Finance"), listOf("Finance"), emptyList()),
            generated.stories.map { topicMatches(it.headline, it.deck, topics) },
        )
    }
}
