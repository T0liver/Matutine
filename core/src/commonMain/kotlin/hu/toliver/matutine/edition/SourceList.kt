package hu.toliver.matutine.edition

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * How many stories a source may bring. This is room on the page, not rank.
 * Rank still comes only from the reader's topics.
 */
@Serializable
enum class SourceWeight {
    Less,
    Normal,
    More,
}

@Serializable
data class SourceEntry(
    val address: String,
    val name: String = "",
    val weight: SourceWeight = SourceWeight.Normal,
    val on: Boolean = true,
)

/**
 * One source-list document (AD-4, AD-18).
 *
 * [feeds] and [calendars] stay the address lists the repository and the existing
 * clients already pass around. [feedEntries] and [calendarEntries] hold the name,
 * weight and on/off switch for those addresses. A stored JSON array of plain
 * strings reads as entries with defaults. The next [encodeSourceList] writes
 * each list as entry objects. The document codec is [decodeSourceList] and [encodeSourceList].
 */
data class SourceList(
    val id: String = "",
    val revision: Long = 0,
    val feeds: List<String> = emptyList(),
    val calendars: List<String> = emptyList(),
    val feedEntries: List<SourceEntry> = emptyList(),
    val calendarEntries: List<SourceEntry> = emptyList(),
)

fun SourceList.resolvedFeedEntries(): List<SourceEntry> = alignSourceEntries(feedEntries, feeds)

fun SourceList.resolvedCalendarEntries(): List<SourceEntry> = alignSourceEntries(calendarEntries, calendars)

fun SourceList.withFeedAddresses(addresses: List<String>): SourceList =
    copy(feeds = addresses, feedEntries = alignSourceEntries(feedEntries, addresses))

fun SourceList.withCalendarAddresses(addresses: List<String>): SourceList =
    copy(calendars = addresses, calendarEntries = alignSourceEntries(calendarEntries, addresses))

/**
 * Keeps name, weight and the on/off switch for an address that is still in the list.
 * A new address gets [SourceEntry] defaults. Order follows [addresses].
 */
fun alignSourceEntries(existing: List<SourceEntry>, addresses: List<String>): List<SourceEntry> {
    val unused = existing.toMutableList()
    return addresses.map { address ->
        val index = unused.indexOfFirst { it.address == address }
        if (index >= 0) unused.removeAt(index) else SourceEntry(address = address)
    }
}

fun decodeSourceList(json: String): SourceList {
    val element = editionJson.parseToJsonElement(json)
    if (element !is JsonObject) error("sources_unreadable")
    val feeds = decodeSourceEntries(element["feeds"])
    val calendars = decodeSourceEntries(element["calendars"])
    return SourceList(
        id = element.stringField("id").orEmpty(),
        revision = element.longField("revision") ?: 0L,
        feeds = feeds.map { it.address },
        calendars = calendars.map { it.address },
        feedEntries = feeds,
        calendarEntries = calendars,
    )
}

fun encodeSourceList(sourceList: SourceList): String {
    val stored = StoredSourceList(
        id = sourceList.id,
        revision = sourceList.revision,
        feeds = sourceList.resolvedFeedEntries(),
        calendars = sourceList.resolvedCalendarEntries(),
    )
    return editionJson.encodeToString(StoredSourceList.serializer(), stored)
}

@Serializable
private data class StoredSourceList(
    val id: String = "",
    val revision: Long = 0,
    val feeds: List<SourceEntry> = emptyList(),
    val calendars: List<SourceEntry> = emptyList(),
)

private fun decodeSourceEntries(element: JsonElement?): List<SourceEntry> {
    if (element == null || element is JsonNull) return emptyList()
    if (element !is JsonArray) error("sources_unreadable")
    return element.map { item ->
        when (item) {
            is JsonNull -> error("sources_unreadable")
            is JsonPrimitive -> {
                if (!item.isString) error("sources_unreadable")
                SourceEntry(address = item.content.trim())
            }
            is JsonObject -> decodeSourceEntry(item)
            else -> error("sources_unreadable")
        }
    }
}

private fun decodeSourceEntry(obj: JsonObject): SourceEntry {
    val addressElement = obj["address"] ?: error("sources_unreadable")
    if (addressElement is JsonNull || addressElement !is JsonPrimitive || !addressElement.isString) {
        error("sources_unreadable")
    }
    val cleaned = buildJsonObject {
        put("address", addressElement.content.trim())
        copyUnlessNull(obj, "name")
        copyUnlessNull(obj, "weight")
        copyUnlessNull(obj, "on")
    }
    val decoded = try {
        editionJson.decodeFromJsonElement(SourceEntry.serializer(), cleaned)
    } catch (error: SerializationException) {
        editionJson.decodeFromJsonElement(
            SourceEntry.serializer(),
            JsonObject(cleaned.filterKeys { it != "weight" }),
        )
    }
    return decoded.copy(address = decoded.address.trim())
}

private fun JsonObjectBuilder.copyUnlessNull(obj: JsonObject, key: String) {
    val value = obj[key]
    if (value != null && value !is JsonNull) put(key, value)
}

private fun JsonObject.stringField(key: String): String? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    val primitive = value as? JsonPrimitive ?: return null
    if (!primitive.isString) return null
    return primitive.content
}

private fun JsonObject.longField(key: String): Long? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    val primitive = value as? JsonPrimitive ?: return null
    return primitive.content.toLongOrNull()
}
