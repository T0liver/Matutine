package hu.toliver.matutine.edition

import kotlinx.serialization.Serializable

@Serializable
enum class StoryRank {
    lead,
    secondary,
    note,
}

@Serializable
enum class EditionRole {
    morning,
    extra,
}

@Serializable
data class EditionStory(
    val headline: String,
    val sourceName: String,
    val deck: String,
    val sourceUrl: String,
    val rank: StoryRank,
    val sourceAddress: String = "",
)

@Serializable
data class EditionEvent(
    val title: String,
    val timeLabel: String,
    val sourceAddress: String = "",
)

@Serializable
data class EditionTask(
    val title: String,
    val completed: Boolean = false,
)

@Serializable
data class Edition(
    val id: String,
    val revision: Long,
    val dayKey: String,
    val role: EditionRole,
    val mastheadName: String,
    val dateLine: String,
    val isSample: Boolean,
    val briefing: String,
    val stories: List<EditionStory>,
    val events: List<EditionEvent>,
    val tasks: List<EditionTask>,
    val sourceNotes: List<String> = emptyList(),
    val failedFeedAddresses: List<String> = emptyList(),
    val failedCalendarAddresses: List<String> = emptyList(),
)

/**
 * True when this paper was saved after source rows started matching by address.
 * A paper from before that change leaves every address blank.
 */
fun editionRecordsSourceAddresses(edition: Edition): Boolean =
    edition.failedFeedAddresses.isNotEmpty() ||
        edition.failedCalendarAddresses.isNotEmpty() ||
        edition.stories.any { it.sourceAddress.isNotEmpty() } ||
        edition.events.any { it.sourceAddress.isNotEmpty() }

fun storyCountForSource(edition: Edition, address: String): Int =
    edition.stories.count { it.sourceAddress == address }

fun eventCountForSource(edition: Edition, address: String): Int =
    edition.events.count { it.sourceAddress == address }
