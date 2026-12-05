package hu.toliver.matutine.edition

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SourceListTest {
    @Test
    fun legacyStringList_readsAsEntriesWithDefaultsAndWritesTheEntryShape() {
        val legacy = """
            {"id":"sources","revision":4,"feeds":["https://a.example/rss"," https://b.example/rss "],"calendars":["https://a.example/cal.ics"]}
        """.trim()
        assertFalse(legacy.contains("\"address\""))

        val decoded = decodeSourceList(legacy)

        assertEquals(listOf("https://a.example/rss", "https://b.example/rss"), decoded.feeds)
        assertEquals(listOf("https://a.example/cal.ics"), decoded.calendars)
        assertEquals(
            listOf(
                SourceEntry("https://a.example/rss"),
                SourceEntry("https://b.example/rss"),
            ),
            decoded.feedEntries,
        )
        assertEquals(SourceEntry("https://a.example/cal.ics"), decoded.calendarEntries.single())
        assertEquals(SourceWeight.Normal, decoded.feedEntries.first().weight)
        assertTrue(decoded.feedEntries.first().on)
        assertEquals("", decoded.feedEntries.first().name)

        val written = encodeSourceList(decoded)
        assertFalse(written.contains("feedEntries"))
        assertFalse(written.contains("calendarEntries"))
        val document = editionJson.parseToJsonElement(written).jsonObject
        val feeds = document["feeds"]!!.jsonArray
        assertTrue(feeds.all { it is JsonObject })
        assertEquals("https://a.example/rss", feeds.first().jsonObject["address"]!!.jsonPrimitive.content)
        assertEquals("Normal", feeds.first().jsonObject["weight"]!!.jsonPrimitive.content)
        assertEquals("true", feeds.first().jsonObject["on"]!!.jsonPrimitive.content)
        assertEquals(decoded, decodeSourceList(written))
        assertEquals(decoded.feedEntries, decodeSourceList(written).feedEntries)
        assertEquals(decoded.calendarEntries, decodeSourceList(written).calendarEntries)
        assertEquals(decoded.feeds, decodeSourceList(written).feeds)
    }

    @Test
    fun entryDocument_roundTripsNameWeightAndSwitchAndNullFieldsUseDefaults() {
        val wire = SourceEntry(
            address = "https://example.com/rss.xml",
            name = "Wire",
            weight = SourceWeight.Less,
            on = false,
        )
        val encoded = encodeSourceList(
            SourceList(
                id = "sources",
                revision = 3,
                feeds = listOf(wire.address),
                feedEntries = listOf(wire),
                calendars = listOf("https://example.com/cal.ics"),
                calendarEntries = listOf(
                    SourceEntry(
                        address = "https://example.com/cal.ics",
                        name = "Desk",
                        weight = SourceWeight.More,
                        on = true,
                    ),
                ),
            ),
        )
        val back = decodeSourceList(encoded)
        assertEquals(wire, back.feedEntries.single())
        assertEquals(listOf(wire.address), back.feeds)
        assertEquals("Desk", back.calendarEntries.single().name)
        assertEquals(SourceWeight.More, back.calendarEntries.single().weight)

        val withNulls = decodeSourceList(
            """
            {"feeds":[{"address":" https://example.com/rss.xml ","name":null,"weight":null,"on":null}],"calendars":null}
            """.trim(),
        )
        assertEquals(SourceEntry("https://example.com/rss.xml"), withNulls.feedEntries.single())
        assertEquals(listOf("https://example.com/rss.xml"), withNulls.feeds)
        assertTrue(withNulls.calendars.isEmpty())

        val unknownWeight = decodeSourceList(
            """{"feeds":[{"address":"https://example.com/rss.xml","weight":"Loud","on":false}]}""",
        )
        assertEquals(
            SourceEntry("https://example.com/rss.xml", weight = SourceWeight.Normal, on = false),
            unknownWeight.feedEntries.single(),
        )
    }

    @Test
    fun addressOnlyList_encodesAsEntries() {
        val encoded = encodeSourceList(
            SourceList(
                feeds = listOf("https://example.com/rss.xml"),
                calendars = listOf("https://example.com/cal.ics"),
            ),
        )
        val decoded = decodeSourceList(encoded)
        assertEquals(SourceEntry("https://example.com/rss.xml"), decoded.feedEntries.single())
        assertEquals(SourceEntry("https://example.com/cal.ics"), decoded.calendarEntries.single())
        assertTrue(editionJson.parseToJsonElement(encoded).jsonObject["feeds"]!!.jsonArray.first() is JsonObject)
    }
}
