package hu.toliver.matutine.edition

import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/** Room on the page. Rank does not read this. */
internal const val LESS_STORY_CAP = 2
internal const val NORMAL_STORY_CAP = 5
internal const val MORE_STORY_CAP = 10

internal fun SourceWeight.storyCap(): Int = when (this) {
    SourceWeight.Less -> LESS_STORY_CAP
    SourceWeight.Normal -> NORMAL_STORY_CAP
    SourceWeight.More -> MORE_STORY_CAP
}

object EditionGenerator {
    fun fromFeedResults(
        date: LocalDate,
        parsed: List<Result<List<FeedItem>>>,
        existing: Edition?,
        topics: List<String> = emptyList(),
        events: List<EditionEvent> = emptyList(),
        weights: List<SourceWeight> = emptyList(),
        addresses: List<String> = emptyList(),
    ): Edition {
        if (parsed.none { it.isSuccess }) {
            error(FEED_DIDNT_LOAD)
        }
        val activeTopics = topics.map { it.trim() }.filter { it.isNotEmpty() }
        val kept = ArrayList<SourcedItem>()
        val failedFeedAddresses = ArrayList<String>()
        parsed.forEachIndexed { sourceIndex, result ->
            val address = addresses.getOrNull(sourceIndex).orEmpty()
            val items = result.getOrNull()
            if (items == null) {
                if (sourceIndex < addresses.size) failedFeedAddresses += address
                return@forEachIndexed
            }
            val cap = (weights.getOrNull(sourceIndex) ?: SourceWeight.Normal).storyCap()
            selectForSource(items, cap, activeTopics).forEach { item ->
                kept += SourcedItem(item, kept.size, address)
            }
        }
        val stories = kept.sortedWith(pageOrder(activeTopics)).mapIndexed { index, sourced ->
            val item = sourced.item
            EditionStory(
                headline = item.headline,
                sourceName = item.sourceName,
                deck = item.deck,
                sourceUrl = item.sourceUrl,
                rank = rankForSourceOrder(index),
                sourceAddress = sourced.sourceAddress,
            )
        }
        val personal = existing != null && !existing.isSample
        val failures = parsed.count { it.isFailure }
        return Edition(
            id = if (personal) existing.id else "morning-${date.toDayKey()}",
            revision = if (personal) existing.revision + 1 else 1,
            dayKey = date.toDayKey(),
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = date.toDateLine(),
            isSample = false,
            briefing = extractiveBriefing(kept.map { it.item }),
            stories = stories,
            events = events,
            tasks = emptyList(),
            sourceNotes = List(failures) { FEED_DIDNT_LOAD },
            failedFeedAddresses = failedFeedAddresses,
        )
    }
}

private data class SourcedItem(
    val item: FeedItem,
    val sourceOrder: Int,
    val sourceAddress: String,
)

/**
 * Keeps at most [cap] items. Topic fit decides which ones stay.
 * Equal fit keeps the newer date, then the earlier item in the source.
 * The survivors go back into source order so a later tie-break can use it.
 */
private fun selectForSource(items: List<FeedItem>, cap: Int, topics: List<String>): List<FeedItem> {
    if (items.size <= cap) return items
    return items.withIndex()
        .sortedWith(withinSourceOrder(topics))
        .take(cap)
        .sortedBy { it.index }
        .map { it.value }
}

private fun withinSourceOrder(topics: List<String>): Comparator<IndexedValue<FeedItem>> =
    compareByDescending<IndexedValue<FeedItem>> { topicFit(it.value, topics) }
        .then(byNewerDate { it.value.published })
        .thenBy { it.index }

private fun pageOrder(topics: List<String>): Comparator<SourcedItem> =
    compareByDescending<SourcedItem> { topicFit(it.item, topics) }
        .then(byNewerDate { it.item.published })
        .thenBy { it.sourceOrder }

private fun <T> byNewerDate(published: (T) -> Instant?): Comparator<T> =
    Comparator { left, right -> newerFirst(published(left), published(right)) }

/** A missing date is not newer. Two missing dates compare equal. */
private fun newerFirst(left: Instant?, right: Instant?): Int = when {
    left == null && right == null -> 0
    left == null -> 1
    right == null -> -1
    left > right -> -1
    left < right -> 1
    else -> 0
}

internal fun topicFit(item: FeedItem, topics: List<String>): Int {
    val headline = item.headline.lowercase()
    val deck = item.deck.lowercase()
    return topics.count { topic ->
        val needle = topic.lowercase()
        headline.contains(needle) || deck.contains(needle)
    }
}
