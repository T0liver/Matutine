package hu.toliver.matutine.edition

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

const val DEFAULT_NOTIFICATION_TIME = "07:00"
const val EDITION_READY_NOTIFICATION_BODY = "Today's edition is ready."
const val EDITION_NOTIFICATION_TITLE = "Matutine"
const val EDITION_THEME_SYSTEM = "system"
const val EDITION_THEME_LIGHT = "light"
const val EDITION_THEME_DARK = "dark"

/**
 * The theme a reader has not chosen yet. A stored `newsprint` (the only id before the redesign),
 * an unknown id or a missing id all read as this. Reading never rewrites the stored value: it
 * changes only when the reader picks a theme.
 */
const val DEFAULT_EDITION_THEME = EDITION_THEME_SYSTEM
const val DEFAULT_EDITION_LAYOUT = "newsprint"

val EDITION_THEME_OPTIONS: List<Pair<String, String>> = listOf(
    EDITION_THEME_SYSTEM to "Follow system",
    EDITION_THEME_LIGHT to "Light",
    EDITION_THEME_DARK to "Dark",
)

val EDITION_LAYOUT_OPTIONS: List<Pair<String, String>> = listOf(
    DEFAULT_EDITION_LAYOUT to "Newsprint columns",
)

val INTEREST_CHOICES: List<String> = listOf(
    "Video games",
    "Technology",
    "Biology",
    "Finance",
    "Science",
    "Sports",
    "World news",
    "Culture",
    "Health",
    "Local",
)

private val knownEditionThemes = EDITION_THEME_OPTIONS.map { it.first }.toSet()
private val knownEditionLayouts = EDITION_LAYOUT_OPTIONS.map { it.first }.toSet()
private val knownInterestChoices = INTEREST_CHOICES.toSet()

@Serializable
data class ReaderSettings(
    val topics: List<String> = emptyList(),
    val dayLines: List<String> = emptyList(),
    val notificationTime: String = DEFAULT_NOTIFICATION_TIME,
    val notificationBody: String = EDITION_READY_NOTIFICATION_BODY,
    val editionTheme: String = DEFAULT_EDITION_THEME,
    val editionLayout: String = DEFAULT_EDITION_LAYOUT,
    val geminiKey: String = "",
)

fun ReaderSettings.resolvedNotificationTime(): String =
    notificationTime.takeIf { parseNotificationTime(it) != null } ?: DEFAULT_NOTIFICATION_TIME

fun ReaderSettings.resolvedNotificationBody(): String =
    notificationBody.trim().takeIf { it.isNotEmpty() } ?: EDITION_READY_NOTIFICATION_BODY

fun ReaderSettings.resolvedEditionTheme(): String {
    val normalized = editionTheme.trim().lowercase()
    return normalized.takeIf { it in knownEditionThemes } ?: DEFAULT_EDITION_THEME
}

fun ReaderSettings.resolvedEditionLayout(): String {
    val normalized = editionLayout.trim().lowercase()
    return normalized.takeIf { it in knownEditionLayouts } ?: DEFAULT_EDITION_LAYOUT
}

fun normalizeEditionThemeId(value: String): String? {
    val normalized = value.trim().lowercase()
    return normalized.takeIf { it in knownEditionThemes }
}

fun normalizeEditionLayoutId(value: String): String? {
    val normalized = value.trim().lowercase()
    return normalized.takeIf { it in knownEditionLayouts }
}

fun notificationTimeLabel(hour: Int, minute: Int): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

fun parseNotificationTime(value: String): Pair<Int, Int>? {
    val parts = value.trim().split(':')
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour to minute
}

fun decodeReaderSettings(json: String): ReaderSettings {
    val element = editionJson.parseToJsonElement(json)
    if (element is JsonObject) {
        val rawDayLines = element["dayLines"]
        if (rawDayLines == null || rawDayLines is JsonNull) {
            val cleaned = if (rawDayLines is JsonNull) JsonObject(element - "dayLines") else element
            val decoded = editionJson.decodeFromJsonElement(ReaderSettings.serializer(), cleaned)
            return decoded.copy(dayLines = guessedDayLines(decoded.topics))
        }
    }
    return editionJson.decodeFromJsonElement(ReaderSettings.serializer(), element)
}

fun encodeReaderSettings(settings: ReaderSettings): String =
    editionJson.encodeToString(ReaderSettings.serializer(), settings)

/**
 * Legacy fallback for settings stored before `dayLines` existed: known choices belong on preset
 * chips, the first remaining topic is the reader's own topic, and any later ones are day lines.
 */
fun guessedDayLines(topics: List<String>): List<String> {
    val selected = mutableSetOf<String>()
    val custom = mutableListOf<String>()
    for (raw in topics) {
        val topic = raw.trim()
        if (topic.isEmpty()) continue
        if (topic in knownInterestChoices && selected.add(topic)) continue
        custom += topic
    }
    return custom.drop(1)
}

/**
 * Normalizes [dayLines] and keeps only entries present in [normalizedTopics] (respecting
 * multiplicity), so `ReaderSettings.dayLines` is always a marked subset of `topics`.
 */
fun retainDayLinesInTopics(
    normalizedTopics: List<String>,
    dayLines: List<String>,
): List<String> {
    if (normalizedTopics.isEmpty() || dayLines.isEmpty()) return emptyList()
    val remaining = normalizedTopics.groupingBy { it }.eachCount().toMutableMap()
    val result = mutableListOf<String>()
    for (raw in dayLines) {
        val line = raw.trim()
        if (line.isEmpty()) continue
        val count = remaining[line] ?: 0
        if (count > 0) {
            remaining[line] = count - 1
            result += line
        }
    }
    return result
}

/** Non-blank day lines in order, trimmed for storage. */
fun dayLinesFromInterests(dayLines: List<String>): List<String> =
    dayLines.map { it.trim() }.filter { it.isNotEmpty() }

/** Selected choices, then the free line, then day lines. Blank lines are not topics. */
fun topicsFromInterests(
    selectedChoices: List<String>,
    freeLine: String,
    dayLines: List<String>,
): List<String> =
    topicsFromInterests(
        selectedChoices = selectedChoices,
        ownTopics = listOf(freeLine),
        dayLines = dayLines,
    )

/** Selected choices, then own topics, then day lines. Blank lines are not topics. */
fun topicsFromInterests(
    selectedChoices: List<String>,
    ownTopics: List<String>,
    dayLines: List<String>,
): List<String> =
    (selectedChoices + ownTopics + dayLines).map { it.trim() }.filter { it.isNotEmpty() }
