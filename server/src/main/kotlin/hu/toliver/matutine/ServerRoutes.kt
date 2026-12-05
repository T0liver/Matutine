package hu.toliver.matutine

import hu.toliver.matutine.edition.CALENDAR_LINK_DIDNT_OPEN
import hu.toliver.matutine.edition.DEFAULT_AI_PROVIDER
import hu.toliver.matutine.edition.FEED_DIDNT_LOAD
import hu.toliver.matutine.edition.ReaderSettings
import hu.toliver.matutine.edition.ServerProcessConfig
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.SourceList
import hu.toliver.matutine.edition.EditionRole
import hu.toliver.matutine.edition.decodeEdition
import hu.toliver.matutine.edition.decodeCalDavAccount
import hu.toliver.matutine.edition.decodeReaderSettings
import hu.toliver.matutine.edition.decodeServerProcessConfig
import hu.toliver.matutine.edition.decodeSourceList
import hu.toliver.matutine.edition.encodeCalDavAccount
import hu.toliver.matutine.edition.encodeEdition
import hu.toliver.matutine.edition.encodeEditionList
import hu.toliver.matutine.edition.encodeReaderSettings
import hu.toliver.matutine.edition.encodeServerProcessConfig
import hu.toliver.matutine.edition.encodeSourceList
import hu.toliver.matutine.edition.resolvedCalendarEntries
import hu.toliver.matutine.edition.resolvedFeedEntries
import hu.toliver.matutine.edition.retainDayLinesInTopics
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.request.receiveText
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

internal fun Route.configureMatutineApi(runtime: ServerRuntime) {
    route("/settings") {
        get {
            if (!authorize(call, runtime)) return@get
            val stored = runtime.documents.readSettings() ?: ReaderSettings()
            call.respondText(encodeReaderSettings(stored), ContentType.Application.Json)
        }
        put {
            if (!authorize(call, runtime)) return@put
            val incoming = decodeReaderSettings(call.receiveText())
            val current = runtime.documents.readSettings() ?: ReaderSettings()
            val normalizedTopics = incoming.topics.map { it.trim() }.filter { it.isNotEmpty() }
            val normalizedDayLines = retainDayLinesInTopics(normalizedTopics, incoming.dayLines)
            runtime.documents.writeSettings(
                current.copy(
                    topics = normalizedTopics,
                    dayLines = normalizedDayLines,
                    geminiKey = incoming.geminiKey.trim(),
                ),
            )
            runtime.reloadRepository()
            call.respondText(encodeReaderSettings(runtime.documents.readSettings() ?: ReaderSettings()))
        }
    }
    route("/process") {
        get {
            if (!authorize(call, runtime)) return@get
            call.respondText(encodeServerProcessConfig(runtime.effectiveProcessConfig()))
        }
        put {
            if (!authorize(call, runtime)) return@put
            val incoming = decodeServerProcessConfig(call.receiveText())
            val applied = runtime.applyProcessConfig(incoming.copy(aiProvider = DEFAULT_AI_PROVIDER))
            if (applied.isFailure) {
                val message = applied.exceptionOrNull()?.message ?: "bad_request"
                call.respondText(message, status = HttpStatusCode.BadRequest)
                return@put
            }
            call.respondText(encodeServerProcessConfig(runtime.effectiveProcessConfig()))
        }
    }
    route("/sources") {
        get {
            if (!authorize(call, runtime)) return@get
            val list = runtime.documents.readSourceList()
                ?: return@get call.respondText("absent", status = HttpStatusCode.NotFound)
            call.respondText(encodeSourceList(list), ContentType.Application.Json)
        }
        put {
            if (!authorize(call, runtime)) return@put
            val raw = call.receiveText()
            val body = decodeSourceList(raw)
            val repository = runtime.repository()
            val feeds = body.feeds.map { it.trim() }.filter { it.isNotEmpty() }
            val savedFeeds = repository.saveFeedUrls(feeds)
            if (savedFeeds.isFailure) {
                call.respondText(savedFeeds.exceptionOrNull()?.message ?: FEED_DIDNT_LOAD, status = HttpStatusCode.BadRequest)
                return@put
            }
            val calendar = body.calendars.firstOrNull()?.trim().orEmpty()
            if (calendar.isNotEmpty()) {
                val saved = repository.saveCalendarUrl(calendar)
                if (saved.isFailure) {
                    call.respondText(
                        saved.exceptionOrNull()?.message ?: CALENDAR_LINK_DIDNT_OPEN,
                        status = HttpStatusCode.BadRequest,
                    )
                    return@put
                }
            }
            // A plain address list keeps stored name, weight and on. Entry objects write those fields.
            val carriesFeedEntries = topLevelArrayCarriesObjects(raw, "feeds")
            val carriesCalendarEntries = topLevelArrayCarriesObjects(raw, "calendars")
            if (carriesFeedEntries || carriesCalendarEntries) {
                val stored = runtime.documents.readSourceList()
                if (stored != null) {
                    val nextFeeds = if (carriesFeedEntries) {
                        overlayEntryFields(stored.resolvedFeedEntries(), body.feedEntries)
                    } else {
                        stored.resolvedFeedEntries()
                    }
                    val nextCalendars = if (carriesCalendarEntries) {
                        overlayEntryFields(stored.resolvedCalendarEntries(), body.calendarEntries)
                    } else {
                        stored.resolvedCalendarEntries()
                    }
                    if (nextFeeds != stored.resolvedFeedEntries() || nextCalendars != stored.resolvedCalendarEntries()) {
                        runtime.documents.writeSourceList(
                            stored.copy(
                                id = stored.id.ifBlank { "sources" },
                                revision = stored.revision + 1,
                                feedEntries = nextFeeds,
                                calendarEntries = nextCalendars,
                            ),
                        )
                    }
                }
            }
            val saved = runtime.documents.readSourceList()
                ?: SourceList(id = "sources", revision = 1)
            call.respondText(encodeSourceList(saved), ContentType.Application.Json)
        }
    }
    route("/caldav") {
        get {
            if (!authorize(call, runtime)) return@get
            val account = runtime.documents.readCalDavAccount()
                ?: return@get call.respondText("absent", status = HttpStatusCode.NotFound)
            call.respondText(encodeCalDavAccount(account.copy(password = "")))
        }
        put {
            if (!authorize(call, runtime)) return@put
            val incoming = decodeCalDavAccount(call.receiveText())
            val repository = runtime.repository()
            val saved = repository.saveCalDavAccount(incoming.url, incoming.username, incoming.password)
            if (saved.isFailure) {
                call.respondText(
                    saved.exceptionOrNull()?.message ?: CALENDAR_LINK_DIDNT_OPEN,
                    status = HttpStatusCode.BadRequest,
                )
                return@put
            }
            val stored = requireNotNull(runtime.documents.readCalDavAccount())
            call.respondText(encodeCalDavAccount(stored.copy(password = "")))
        }
    }
    put("/editions/by-id") {
        if (!authorize(call, runtime)) return@put
        val incoming = decodeEdition(call.receiveText())
        val saved = if (incoming.role == EditionRole.extra) {
            runtime.repository().updateExtra(incoming)
        } else {
            runtime.repository().updateMorningEdition(incoming)
        }
        if (saved.isFailure) {
            call.respondText(
                saved.exceptionOrNull()?.message ?: "bad_request",
                status = HttpStatusCode.BadRequest,
            )
            return@put
        }
        call.respondText(encodeEdition(saved.getOrThrow()), ContentType.Application.Json)
    }
    get("/editions") {
        if (!authorize(call, runtime)) return@get
        call.respondText(encodeEditionList(runtime.listTodayEditions()), ContentType.Application.Json)
    }
    post("/editions") {
        if (!authorize(call, runtime)) return@post
        val generated = runtime.repository().newEditionNow()
        if (generated.isFailure) {
            call.respondText(
                generated.exceptionOrNull()?.message ?: FEED_DIDNT_LOAD,
                status = HttpStatusCode.BadRequest,
            )
            return@post
        }
        call.respondText(encodeEdition(generated.getOrThrow()), ContentType.Application.Json)
    }
    post("/editions/morning/regenerate") {
        if (!authorize(call, runtime)) return@post
        val generated = runtime.repository().generateToday()
        if (generated.isFailure) {
            call.respondText(
                generated.exceptionOrNull()?.message ?: FEED_DIDNT_LOAD,
                status = HttpStatusCode.BadRequest,
            )
            return@post
        }
        call.respondText(encodeEdition(generated.getOrThrow()), ContentType.Application.Json)
    }
}

/**
 * Copies name, weight and on from [incoming] onto stored rows with the same address.
 * An address the request does not mention keeps its stored fields. Blank addresses are ignored.
 */
private fun overlayEntryFields(stored: List<SourceEntry>, incoming: List<SourceEntry>): List<SourceEntry> {
    val remaining = incoming.map { entry ->
        entry.copy(address = entry.address.trim(), name = entry.name.trim())
    }.filter { it.address.isNotEmpty() }.toMutableList()
    return stored.map { current ->
        val index = remaining.indexOfFirst { it.address == current.address }
        if (index < 0) {
            current
        } else {
            val next = remaining.removeAt(index)
            current.copy(name = next.name, weight = next.weight, on = next.on)
        }
    }
}

/** True when a top-level JSON array contains an entry object rather than only address strings. */
private fun topLevelArrayCarriesObjects(json: String, key: String): Boolean {
    val array = topLevelArray(json, key) ?: return false
    var inString = false
    var escaped = false
    for (char in array) {
        if (inString) {
            if (escaped) {
                escaped = false
            } else if (char == '\\') {
                escaped = true
            } else if (char == '"') {
                inString = false
            }
            continue
        }
        if (char == '"') {
            inString = true
        } else if (char == '{') {
            return true
        }
    }
    return false
}

private fun topLevelArray(json: String, key: String): String? {
    var index = 0
    var depth = 0
    var expectKey = false
    while (index < json.length) {
        val char = json[index]
        if (char == '"') {
            val end = endOfJsonString(json, index)
            val text = json.substring(index + 1, end)
            if (expectKey && depth == 1 && text == key) {
                var value = end + 1
                while (value < json.length && json[value].isWhitespace()) value++
                if (value < json.length && json[value] == ':') {
                    value++
                    while (value < json.length && json[value].isWhitespace()) value++
                    if (value < json.length && json[value] == '[') {
                        return json.substring(value, endOfJsonValue(json, value))
                    }
                }
            }
            index = end + 1
            expectKey = false
            continue
        }
        when (char) {
            '{', '[' -> {
                depth++
                if (char == '{' && depth == 1) expectKey = true
            }
            '}', ']' -> depth--
            ',' -> if (depth == 1) expectKey = true
        }
        index++
    }
    return null
}

private fun endOfJsonString(json: String, open: Int): Int {
    var index = open + 1
    var escaped = false
    while (index < json.length) {
        val char = json[index]
        if (escaped) {
            escaped = false
        } else if (char == '\\') {
            escaped = true
        } else if (char == '"') {
            return index
        }
        index++
    }
    return json.lastIndex.coerceAtLeast(open)
}

private fun endOfJsonValue(json: String, start: Int): Int {
    var index = start
    var depth = 0
    var inString = false
    var escaped = false
    while (index < json.length) {
        val char = json[index]
        if (inString) {
            if (escaped) {
                escaped = false
            } else if (char == '\\') {
                escaped = true
            } else if (char == '"') {
                inString = false
            }
        } else {
            when (char) {
                '"' -> inString = true
                '[', '{' -> depth++
                ']', '}' -> {
                    depth--
                    if (depth == 0) return index + 1
                }
            }
        }
        index++
    }
    return json.length
}

private suspend fun authorize(call: ApplicationCall, runtime: ServerRuntime): Boolean {
    val authorization = call.request.headers["Authorization"]
    if (!bearerMatches(authorization, runtime.sharedToken)) {
        call.respondText("unauthorized", status = HttpStatusCode.Unauthorized)
        return false
    }
    return true
}
