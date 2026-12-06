package hu.toliver.matutine.edition

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

interface EditionStore {
    /** Null when the source-list document is absent. An empty document is present. */
    fun readSourceList(): SourceList?

    fun writeSourceList(sourceList: SourceList)

    /** Null when the settings document is absent. An empty topic list is present. */
    fun readSettings(): ReaderSettings?

    fun writeSettings(settings: ReaderSettings)

    fun loadMorningEdition(dayKey: String): Edition?
    fun saveMorningEdition(edition: Edition)
    fun loadExtras(dayKey: String): List<Edition>
    fun saveExtra(edition: Edition)

    /** Null when the snapshot document is absent. */
    fun readCalendarSnapshot(): CalendarSnapshot?

    fun writeCalendarSnapshot(snapshot: CalendarSnapshot)

    /** Null when the CalDAV account document is absent. */
    fun readCalDavAccount(): CalDavAccount?

    fun writeCalDavAccount(account: CalDavAccount)

    /**
     * Clears the CalDAV account. Stores that do not delete the file yet persist a blank
     * account; [CalDavAccount.isStoredAccount] treats that document as absent.
     */
    fun clearCalDavAccount() {
        writeCalDavAccount(CalDavAccount(url = "", username = "", password = ""))
    }

    /** Null when the process document is absent. */
    fun readProcessConfig(): ServerProcessConfig?

    fun writeProcessConfig(config: ServerProcessConfig)
}

class LocalEditionRepository(
    private val store: EditionStore,
    private val today: () -> LocalDate = { todayLocalDate() },
    private val forceSampleLoadFailure: () -> Boolean = { false },
    private val generateSample: (LocalDate) -> Edition = SampleGenerator::forDay,
    private val readFeed: suspend (String) -> String = { error(FEED_DIDNT_LOAD) },
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    private val writesDeviceCalendarSnapshot: Boolean = false,
    private val readDeviceCalendar: suspend (LocalDate) -> DeviceCalendarRead = { DeviceCalendarRead.Unavailable },
    private val readCalDav: suspend (CalDavAccount) -> String = { error(CALDAV_DIDNT_LOAD) },
    private val serverConfigured: Boolean = false,
    private val summarize: suspend (List<EditionStory>, String) -> String = { _, _ -> error("summarizer_unavailable") },
) : EditionRepository {
    override suspend fun loadCurrentMorningEdition(): Result<Edition> = runCatching {
        val dayKey = today().toDayKey()
        store.loadMorningEdition(dayKey)?.let { return@runCatching it }

        if (store.readSourceList() != null) {
            error(MORNING_EDITION_NOT_READY)
        }

        if (forceSampleLoadFailure()) {
            error("sample_load_failed")
        }

        generateSample(today()).also { sample ->
            store.saveMorningEdition(sample)
        }
    }

    override suspend fun retrySample(): Result<Edition> = runCatching {
        if (store.readSourceList() != null) {
            error("Sample is not used when a source list exists.")
        }
        if (forceSampleLoadFailure()) {
            error("sample_load_failed")
        }
        generateSample(today()).also { store.saveMorningEdition(it) }
    }

    override fun savedFeedUrls(): List<String> = store.readSourceList()?.feeds.orEmpty()

    override fun savedFeedEntries(): List<SourceEntry> =
        store.readSourceList()?.resolvedFeedEntries().orEmpty()

    override fun savedCalendarUrls(): List<String> = store.readSourceList()?.calendars.orEmpty()

    override fun savedCalendarEntries(): List<SourceEntry> =
        store.readSourceList()?.resolvedCalendarEntries().orEmpty()

    override fun savedTopics(): List<String> = store.readSettings()?.topics.orEmpty()

    override fun savedDayLines(): List<String> = store.readSettings()?.dayLines.orEmpty()

    override fun savedNotificationTime(): String =
        store.readSettings()?.resolvedNotificationTime() ?: DEFAULT_NOTIFICATION_TIME

    override fun savedNotificationBody(): String =
        store.readSettings()?.resolvedNotificationBody() ?: EDITION_READY_NOTIFICATION_BODY

    override fun savedEditionTheme(): String =
        store.readSettings()?.resolvedEditionTheme() ?: DEFAULT_EDITION_THEME

    override fun savedEditionLayout(): String =
        store.readSettings()?.resolvedEditionLayout() ?: DEFAULT_EDITION_LAYOUT

    override fun saveTopics(topics: List<String>) {
        val current = store.readSettings() ?: ReaderSettings()
        saveTopics(topics, current.dayLines)
    }

    override fun saveTopics(topics: List<String>, dayLines: List<String>) {
        val current = store.readSettings() ?: ReaderSettings()
        val normalizedTopics = topics.map { it.trim() }.filter { it.isNotEmpty() }
        val normalizedDayLines = retainDayLinesInTopics(normalizedTopics, dayLines)
        store.writeSettings(
            current.copy(
                topics = normalizedTopics,
                dayLines = normalizedDayLines,
            ),
        )
    }

    override fun saveNotificationTime(time: String): Result<Unit> = runCatching {
        val trimmed = time.trim()
        val parsed = parseNotificationTime(trimmed) ?: error("invalid_notification_time")
        val normalized = notificationTimeLabel(parsed.first, parsed.second)
        val current = store.readSettings() ?: ReaderSettings()
        if (current.notificationTime == normalized) {
            return@runCatching
        }
        store.writeSettings(current.copy(notificationTime = normalized))
    }

    override fun saveNotificationBody(body: String): Result<Unit> = runCatching {
        val normalized = body.trim().ifEmpty { EDITION_READY_NOTIFICATION_BODY }
        val current = store.readSettings() ?: ReaderSettings()
        if (current.resolvedNotificationBody() == normalized) {
            return@runCatching
        }
        store.writeSettings(current.copy(notificationBody = normalized))
    }

    override fun saveEditionTheme(themeId: String): Result<Unit> = runCatching {
        val normalized = normalizeEditionThemeId(themeId) ?: error("invalid_edition_theme")
        val current = store.readSettings() ?: ReaderSettings()
        if (current.resolvedEditionTheme() == normalized) {
            return@runCatching
        }
        store.writeSettings(current.copy(editionTheme = normalized))
    }

    override fun savedGeminiKey(): String = store.readSettings()?.geminiKey?.trim().orEmpty()

    override fun saveGeminiKey(key: String): Result<Unit> = runCatching {
        val normalized = key.trim()
        val current = store.readSettings() ?: ReaderSettings()
        if (current.geminiKey == normalized) return@runCatching
        store.writeSettings(current.copy(geminiKey = normalized))
    }

    override fun saveEditionLayout(layoutId: String): Result<Unit> = runCatching {
        val normalized = normalizeEditionLayoutId(layoutId) ?: error("invalid_edition_layout")
        val current = store.readSettings() ?: ReaderSettings()
        if (current.resolvedEditionLayout() == normalized) {
            return@runCatching
        }
        store.writeSettings(current.copy(editionLayout = normalized))
    }

    override suspend fun saveFeedUrl(url: String): Result<Unit> = runCatching {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) error(FEED_DIDNT_LOAD)
        val document = readDocument(trimmed)
        try {
            parseFeedDocument(document)
        } catch (error: Throwable) {
            rethrowCancellation(error)
            error(FEED_DIDNT_LOAD)
        }
        val current = store.readSourceList() ?: SourceList()
        if (current.feeds == listOf(trimmed)) return@runCatching
        val next = current.withFeedAddresses(listOf(trimmed))
        store.writeSourceList(
            next.copy(
                id = next.id.ifBlank { "sources" },
                revision = next.revision + 1,
            ),
        )
    }

    /**
     * Replaces the feed list and leaves calendars and the CalDAV account alone.
     * URLs already stored are not fetched again. An empty list is written only when a
     * source-list document already exists, so a blank save does not create one.
     */
    override suspend fun saveFeedUrls(urls: List<String>): Result<Unit> = runCatching {
        val trimmed = urls.map { it.trim() }.filter { it.isNotEmpty() }
        val current = store.readSourceList()
        if (current == null) {
            if (trimmed.isEmpty()) return@runCatching
        } else if (current.feeds == trimmed) {
            return@runCatching
        }
        val known = current?.feeds?.toSet().orEmpty()
        for (url in trimmed) {
            if (url in known) continue
            val document = readDocument(url)
            try {
                parseFeedDocument(document)
            } catch (error: Throwable) {
                rethrowCancellation(error)
                error(FEED_DIDNT_LOAD)
            }
        }
        val latest = store.readSourceList()
        if (latest == null) {
            if (trimmed.isEmpty()) return@runCatching
        } else if (latest.feeds == trimmed) {
            return@runCatching
        }
        val base = latest ?: SourceList()
        val next = base.withFeedAddresses(trimmed)
        store.writeSourceList(
            next.copy(
                id = next.id.ifBlank { "sources" },
                revision = next.revision + 1,
            ),
        )
    }

    /**
     * Replaces feed entries and their addresses without touching calendars or CalDAV.
     * URLs already stored are not fetched again; new addresses are validated like [saveFeedUrls].
     */
    override suspend fun saveFeedEntries(entries: List<SourceEntry>): Result<Unit> = runCatching {
        val trimmed = entries
            .map { it.copy(address = it.address.trim(), name = it.name.trim()) }
            .filter { it.address.isNotEmpty() }
        val addresses = trimmed.map { it.address }
        val current = store.readSourceList()
        if (current == null) {
            if (trimmed.isEmpty()) return@runCatching
        } else if (
            current.feeds == addresses &&
            current.resolvedFeedEntries() == alignSourceEntries(trimmed, addresses)
        ) {
            return@runCatching
        }
        val known = current?.feeds?.toSet().orEmpty()
        for (url in addresses) {
            if (url in known) continue
            val document = readDocument(url)
            try {
                parseFeedDocument(document)
            } catch (error: Throwable) {
                rethrowCancellation(error)
                error(FEED_DIDNT_LOAD)
            }
        }
        val latest = store.readSourceList()
        if (latest == null) {
            if (trimmed.isEmpty()) return@runCatching
        } else if (
            latest.feeds == addresses &&
            latest.resolvedFeedEntries() == alignSourceEntries(trimmed, addresses)
        ) {
            return@runCatching
        }
        val base = latest ?: SourceList()
        val next = base.copy(
            feeds = addresses,
            feedEntries = alignSourceEntries(trimmed, addresses),
        )
        store.writeSourceList(
            next.copy(
                id = next.id.ifBlank { "sources" },
                revision = next.revision + 1,
            ),
        )
    }

    /**
     * Re-fetches and parses one feed address without removing it from the stored list first.
     * On failure the source list on disk is left unchanged. On success [entry] metadata is kept
     * and the full [entries] list is written when it differs from what is stored.
     */
    override suspend fun retryFeedEntry(entry: SourceEntry, entries: List<SourceEntry>): Result<Unit> = runCatching {
        val trimmed = entry.copy(address = entry.address.trim(), name = entry.name.trim())
        if (trimmed.address.isEmpty()) error(FEED_DIDNT_LOAD)
        val document = readDocument(trimmed.address)
        try {
            parseFeedDocument(document)
        } catch (error: Throwable) {
            rethrowCancellation(error)
            error(FEED_DIDNT_LOAD)
        }
        val trimmedList = entries
            .map {
                if (it.address.trim() == trimmed.address) {
                    trimmed
                } else {
                    it.copy(address = it.address.trim(), name = it.name.trim())
                }
            }
            .filter { it.address.isNotEmpty() }
        val addresses = trimmedList.map { it.address }
        val aligned = alignSourceEntries(trimmedList, addresses)
        val current = store.readSourceList()
        if (current != null && current.feeds == addresses && current.resolvedFeedEntries() == aligned) {
            return@runCatching
        }
        val base = current ?: SourceList()
        val next = base.copy(
            feeds = addresses,
            feedEntries = aligned,
        )
        store.writeSourceList(
            next.copy(
                id = next.id.ifBlank { "sources" },
                revision = next.revision + 1,
            ),
        )
    }

    /**
     * Replaces calendar entries and their addresses without touching feeds or CalDAV.
     * URLs already stored are not fetched again; new addresses are validated like [saveCalendarUrls].
     */
    override suspend fun saveCalendarEntries(entries: List<SourceEntry>): Result<Unit> = runCatching {
        val trimmed = entries
            .map { it.copy(address = it.address.trim(), name = it.name.trim()) }
            .filter { it.address.isNotEmpty() }
        val addresses = trimmed.map { it.address }
        val current = store.readSourceList()
        if (current == null) {
            if (trimmed.isEmpty()) return@runCatching
        } else if (
            current.calendars == addresses &&
            current.resolvedCalendarEntries() == alignSourceEntries(trimmed, addresses)
        ) {
            return@runCatching
        }
        val known = current?.calendars?.toSet().orEmpty()
        for (url in addresses) {
            if (url in known) continue
            if (calendarUrlSendsPassword(url)) error(CALENDAR_LINK_DIDNT_OPEN)
            val document = try {
                readFeed(url)
            } catch (error: Throwable) {
                rethrowCancellation(error)
                error(CALENDAR_LINK_DIDNT_OPEN)
            }
            if (!document.contains("BEGIN:VCALENDAR", ignoreCase = true)) error(CALENDAR_LINK_DIDNT_OPEN)
        }
        val latest = store.readSourceList()
        if (latest == null) {
            if (trimmed.isEmpty()) return@runCatching
        } else if (
            latest.calendars == addresses &&
            latest.resolvedCalendarEntries() == alignSourceEntries(trimmed, addresses)
        ) {
            return@runCatching
        }
        val base = latest ?: SourceList()
        val next = base.copy(
            calendars = addresses,
            calendarEntries = alignSourceEntries(trimmed, addresses),
        )
        store.writeSourceList(
            next.copy(
                id = next.id.ifBlank { "sources" },
                revision = next.revision + 1,
            ),
        )
    }

    override suspend fun saveCalendarUrl(url: String): Result<Unit> = runCatching {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || calendarUrlSendsPassword(trimmed)) error(CALENDAR_LINK_DIDNT_OPEN)
        val document = try {
            readFeed(trimmed)
        } catch (error: Throwable) {
            rethrowCancellation(error)
            error(CALENDAR_LINK_DIDNT_OPEN)
        }
        if (!document.contains("BEGIN:VCALENDAR", ignoreCase = true)) error(CALENDAR_LINK_DIDNT_OPEN)
        val current = store.readSourceList() ?: SourceList()
        if (current.calendars == listOf(trimmed)) return@runCatching
        val next = current.withCalendarAddresses(listOf(trimmed))
        store.writeSourceList(
            next.copy(
                id = next.id.ifBlank { "sources" },
                revision = next.revision + 1,
            ),
        )
    }

    /**
     * Replaces the calendar link list and leaves feeds and the CalDAV account alone.
     * URLs already stored are not fetched again. An empty list is written only when a
     * source-list document already exists, so a blank save does not create one.
     */
    override suspend fun saveCalendarUrls(urls: List<String>): Result<Unit> = runCatching {
        val trimmed = urls.map { it.trim() }.filter { it.isNotEmpty() }
        val current = store.readSourceList()
        if (current == null) {
            if (trimmed.isEmpty()) return@runCatching
        } else if (current.calendars == trimmed) {
            return@runCatching
        }
        val known = current?.calendars?.toSet().orEmpty()
        for (url in trimmed) {
            if (url in known) continue
            if (calendarUrlSendsPassword(url)) error(CALENDAR_LINK_DIDNT_OPEN)
            val document = try {
                readFeed(url)
            } catch (error: Throwable) {
                rethrowCancellation(error)
                error(CALENDAR_LINK_DIDNT_OPEN)
            }
            if (!document.contains("BEGIN:VCALENDAR", ignoreCase = true)) error(CALENDAR_LINK_DIDNT_OPEN)
        }
        val latest = store.readSourceList()
        if (latest == null) {
            if (trimmed.isEmpty()) return@runCatching
        } else if (latest.calendars == trimmed) {
            return@runCatching
        }
        val base = latest ?: SourceList()
        val next = base.withCalendarAddresses(trimmed)
        store.writeSourceList(
            next.copy(
                id = next.id.ifBlank { "sources" },
                revision = next.revision + 1,
            ),
        )
    }

    /**
     * Writes a non-empty Android read. Empty, failed, and unavailable reads leave the snapshot.
     * This never saves the morning edition.
     */
    suspend fun recordDeviceCalendar() {
        recordDeviceCalendar(today())
    }

    private suspend fun recordDeviceCalendar(day: LocalDate) {
        if (!writesDeviceCalendarSnapshot) return
        val read = try {
            readDeviceCalendar(day)
        } catch (error: Throwable) {
            rethrowCancellation(error)
            DeviceCalendarRead.Failed
        }
        if (read is DeviceCalendarRead.Events && read.occurrences.isNotEmpty()) {
            store.writeCalendarSnapshot(CalendarSnapshot(occurrences = read.occurrences))
        }
    }

    /**
     * Inserts today's morning edition when it is absent and no server is configured.
     * An existing morning document, including a saved sample, is left untouched and unread from sources.
     */
    suspend fun runMorning(): Result<Edition?> = runCatching {
        val date = today()
        if (store.loadMorningEdition(date.toDayKey()) != null || serverConfigured) {
            null
        } else {
            writeGeneratedToday(date, replaceExisting = false)
        }
    }

    override suspend fun generateToday(): Result<Edition> = runCatching {
        writeGeneratedToday(today(), replaceExisting = true)
    }

    override suspend fun updateMorningEdition(edition: Edition): Result<Edition> = runCatching {
        val dayKey = today().toDayKey()
        require(edition.dayKey == dayKey && edition.role == EditionRole.morning)
        val stored = store.loadMorningEdition(dayKey) ?: error(MORNING_EDITION_NOT_READY)
        require(stored.id == edition.id)
        val next = edition.copy(revision = stored.revision + 1)
        store.saveMorningEdition(next)
        next
    }

    private suspend fun writeGeneratedToday(date: LocalDate, replaceExisting: Boolean): Edition {
        val kept = if (replaceExisting) null else store.loadMorningEdition(date.toDayKey())
        if (kept != null) return kept
        val list = store.readSourceList() ?: error(FEED_DIDNT_LOAD)
        val feeds = readActiveFeeds(list)
        val arrived = if (replaceExisting) null else store.loadMorningEdition(date.toDayKey())
        if (arrived != null) return arrived
        recordDeviceCalendar(date)
        val todayEvents = readTodayEvents(list, date)
        val existing = store.loadMorningEdition(date.toDayKey())
        if (!replaceExisting && existing != null) return existing
        val edition = EditionGenerator.fromFeedResults(
            date = date,
            parsed = feeds.parsed,
            existing = existing,
            topics = store.readSettings()?.topics.orEmpty(),
            events = todayEvents.events,
            weights = feeds.weights,
            addresses = feeds.addresses,
        )
        val noted = edition.withTodayEventNotes(todayEvents)
        val next = if (replaceExisting && existing != null && !existing.isSample) {
            keepMorningEdits(existing, noted)
        } else {
            withModelBriefing(noted)
        }
        if (!replaceExisting) {
            val current = store.loadMorningEdition(date.toDayKey())
            if (current != null) return current
        }
        store.saveMorningEdition(next)
        return next
    }

    override suspend fun newEditionNow(): Result<Edition> = runCatching {
        val date = today()
        val dayKey = date.toDayKey()
        if (store.loadMorningEdition(dayKey) == null) error(MORNING_EDITION_NOT_READY)
        val list = store.readSourceList() ?: error(FEED_DIDNT_LOAD)
        val feeds = readActiveFeeds(list)
        recordDeviceCalendar(date)
        val todayEvents = readTodayEvents(list, date)
        val edition = EditionGenerator.fromFeedResults(
            date = date,
            parsed = feeds.parsed,
            existing = null,
            topics = store.readSettings()?.topics.orEmpty(),
            events = todayEvents.events,
            weights = feeds.weights,
            addresses = feeds.addresses,
        )
        val noted = edition.withTodayEventNotes(todayEvents)
        val extra = withModelBriefing(noted).copy(
            id = nextExtraId(dayKey),
            revision = 1,
            role = EditionRole.extra,
        )
        store.saveExtra(extra)
        extra
    }

    override suspend fun loadSameDayExtras(): List<Edition> =
        store.loadExtras(today().toDayKey())

    override suspend fun updateExtra(edition: Edition): Result<Edition> = runCatching {
        val dayKey = today().toDayKey()
        require(edition.dayKey == dayKey && edition.role == EditionRole.extra)
        val stored = store.loadExtras(dayKey).singleOrNull { it.id == edition.id }
            ?: error(MORNING_EDITION_NOT_READY)
        val next = edition.copy(
            id = stored.id,
            revision = stored.revision + 1,
            dayKey = stored.dayKey,
            role = EditionRole.extra,
        )
        store.saveExtra(next)
        next
    }

    private fun nextExtraId(dayKey: String): String {
        val prefix = "extra-$dayKey-"
        val used = store.loadExtras(dayKey).mapNotNull { extra ->
            extra.id.removePrefix(prefix).toIntOrNull()
        }
        return prefix + ((used.maxOrNull() ?: 0) + 1)
    }

    override fun savedCalDavAccount(): CalDavAccount? =
        store.readCalDavAccount()?.takeIf { it.isStoredAccount() }?.copy(password = "")

    override suspend fun clearCalDavAccount(): Result<Unit> = runCatching {
        if (store.readCalDavAccount()?.isStoredAccount() != true) return@runCatching
        store.clearCalDavAccount()
    }

    override suspend fun saveCalDavAccount(url: String, username: String, password: String): Result<Unit> = runCatching {
        val trimmedUrl = url.trim()
        val trimmedUser = username.trim()
        if (trimmedUrl.isEmpty() || trimmedUser.isEmpty()) error(CALDAV_DIDNT_LOAD)
        if (!trimmedUrl.startsWith("https://")) error(CALDAV_DIDNT_LOAD)
        if (calendarUrlSendsPassword(trimmedUrl)) error(CALDAV_DIDNT_LOAD)
        val current = store.readCalDavAccount()
        if (password.isEmpty()) {
            if (current != null && current.url == trimmedUrl && current.username == trimmedUser) return@runCatching
            error(CALDAV_DIDNT_LOAD)
        }
        val next = CalDavAccount(url = trimmedUrl, username = trimmedUser, password = password)
        if (current == next) return@runCatching
        store.writeCalDavAccount(next)
    }

    private suspend fun readCalDavOccurrences(): CalDavRead {
        return try {
            val account = store.readCalDavAccount()?.takeIf { it.isStoredAccount() }
                ?: return CalDavRead(emptyList(), emptyList())
            if (account.password.isBlank()) {
                return CalDavRead(emptyList(), listOf(CALDAV_DIDNT_LOAD))
            }
            CalDavRead(
                occurrences = occurrencesFromCalDavResponse(readCalDav(account), timeZone),
                notes = emptyList(),
            )
        } catch (error: Throwable) {
            rethrowCancellation(error)
            CalDavRead(emptyList(), listOf(CALDAV_DIDNT_LOAD))
        }
    }

    private suspend fun readTodayEvents(list: SourceList, date: LocalDate): TodayEvents {
        val ics = readIcsOccurrences(list, date, timeZone)
        val calDav = readCalDavOccurrences()
        val events = editionEventsFrom(
            sources = listOf(
                ics.occurrences,
                store.readCalendarSnapshot()?.occurrences.orEmpty(),
                calDav.occurrences,
            ),
            day = date,
            zone = timeZone,
            sourceAddresses = listOf(ics.addresses),
        )
        return TodayEvents(
            events = events,
            failedCalendarAddresses = ics.failedAddresses,
            calDavNotes = calDav.notes,
        )
    }

    private suspend fun readIcsOccurrences(
        list: SourceList,
        day: LocalDate,
        zone: TimeZone,
    ): IcsRead {
        val occurrences = ArrayList<CalendarOccurrence>()
        val addresses = ArrayList<String>()
        val failedAddresses = ArrayList<String>()
        for (entry in list.resolvedCalendarEntries()) {
            if (!entry.on || entry.address.isBlank() || calendarUrlSendsPassword(entry.address)) continue
            val parsed = try {
                parseIcsOccurrences(readDocument(entry.address), zone)
            } catch (error: Throwable) {
                rethrowCancellation(error)
                failedAddresses += entry.address
                continue
            }
            val capped = capCalendarOccurrencesForDay(parsed, day, zone, entry.weight)
            occurrences += capped
            repeat(capped.size) { addresses += entry.address }
        }
        return IcsRead(occurrences, addresses, failedAddresses)
    }

    /**
     * Keeps at most the weight cap for one ICS calendar on [day].
     * Earliest start, then trimmed title. Topic rank does not apply.
     */
    private fun capCalendarOccurrencesForDay(
        occurrences: List<CalendarOccurrence>,
        day: LocalDate,
        zone: TimeZone,
        weight: SourceWeight,
    ): List<CalendarOccurrence> {
        val cap = weight.storyCap()
        val onDay = occurrences
            .filter { it.startsOn(day, zone) }
            .sortedWith(compareBy({ it.startEpochSecond }, { it.title.trim() }))
        return if (onDay.size <= cap) onDay else onDay.take(cap)
    }

    private data class ActiveFeeds(
        val parsed: List<Result<List<FeedItem>>>,
        val weights: List<SourceWeight>,
        val addresses: List<String>,
    )

    /**
     * Reads sources that are switched on. A paused source is not fetched and is not a failure.
     * [ActiveFeeds.weights] and [ActiveFeeds.addresses] line up with [ActiveFeeds.parsed], including failed reads.
     */
    private suspend fun readActiveFeeds(list: SourceList): ActiveFeeds {
        val active = list.resolvedFeedEntries().filter { it.on }
        if (active.isEmpty()) error(FEED_DIDNT_LOAD)
        val parsed = active.map { entry ->
            runCatching { parseFeedDocument(readDocument(entry.address)) }
        }
        if (parsed.none { it.isSuccess }) error(FEED_DIDNT_LOAD)
        return ActiveFeeds(
            parsed = parsed,
            weights = active.map { it.weight },
            addresses = active.map { it.address },
        )
    }

    private suspend fun readDocument(url: String): String =
        try {
            readFeed(url)
        } catch (error: Throwable) {
            rethrowCancellation(error)
            error(FEED_DIDNT_LOAD)
        }

    private suspend fun withModelBriefing(edition: Edition): Edition {
        val key = savedGeminiKey()
        if (key.isEmpty() || edition.stories.isEmpty()) return edition
        val text = try {
            summarize(edition.stories, key).trim()
        } catch (error: Throwable) {
            rethrowCancellation(error)
            return edition
        }
        if (text.isEmpty()) return edition
        return edition.copy(briefing = text)
    }
}

private data class CalDavRead(
    val occurrences: List<CalendarOccurrence>,
    val notes: List<String>,
)

private data class IcsRead(
    val occurrences: List<CalendarOccurrence>,
    val addresses: List<String>,
    val failedAddresses: List<String>,
)

private data class TodayEvents(
    val events: List<EditionEvent>,
    val failedCalendarAddresses: List<String>,
    val calDavNotes: List<String>,
)

private fun Edition.withTodayEventNotes(today: TodayEvents): Edition {
    if (today.calDavNotes.isEmpty() && today.failedCalendarAddresses.isEmpty()) return this
    return copy(
        sourceNotes = sourceNotes + today.calDavNotes,
        failedCalendarAddresses = today.failedCalendarAddresses,
    )
}

private fun rethrowCancellation(error: Throwable) {
    if (error is kotlin.coroutines.cancellation.CancellationException) throw error
}

interface EditionRepository {
    suspend fun loadCurrentMorningEdition(): Result<Edition>
    suspend fun retrySample(): Result<Edition>
    fun savedFeedUrls(): List<String>
    suspend fun saveFeedUrl(url: String): Result<Unit>
    suspend fun saveFeedUrls(urls: List<String>): Result<Unit>
    suspend fun saveFeedEntries(entries: List<SourceEntry>): Result<Unit> =
        saveFeedUrls(entries.map { it.address.trim() }.filter { it.isNotEmpty() })
    suspend fun retryFeedEntry(entry: SourceEntry, entries: List<SourceEntry>): Result<Unit> =
        saveFeedEntries(entries)
    fun savedCalendarUrls(): List<String>
    suspend fun saveCalendarUrl(url: String): Result<Unit>
    suspend fun saveCalendarUrls(urls: List<String>): Result<Unit>
    suspend fun saveCalendarEntries(entries: List<SourceEntry>): Result<Unit> =
        saveCalendarUrls(entries.map { it.address.trim() }.filter { it.isNotEmpty() })
    fun savedCalDavAccount(): CalDavAccount?
    fun savedFeedEntries(): List<SourceEntry> = savedFeedUrls().map { address -> SourceEntry(address = address) }
    fun savedCalendarEntries(): List<SourceEntry> = savedCalendarUrls().map { address -> SourceEntry(address = address) }
    suspend fun saveCalDavAccount(url: String, username: String, password: String): Result<Unit>
    suspend fun clearCalDavAccount(): Result<Unit> = Result.success(Unit)
    fun savedTopics(): List<String>
    fun saveTopics(topics: List<String>)
    fun savedDayLines(): List<String> = emptyList()
    fun saveTopics(topics: List<String>, dayLines: List<String>) = saveTopics(topics)
    fun savedNotificationTime(): String
    fun saveNotificationTime(time: String): Result<Unit>
    fun savedNotificationBody(): String
    fun saveNotificationBody(body: String): Result<Unit>
    fun savedEditionTheme(): String
    fun saveEditionTheme(themeId: String): Result<Unit>
    fun savedEditionLayout(): String
    fun saveEditionLayout(layoutId: String): Result<Unit>
    fun savedGeminiKey(): String
    fun saveGeminiKey(key: String): Result<Unit>
    suspend fun generateToday(): Result<Edition>
    suspend fun newEditionNow(): Result<Edition>
    suspend fun loadSameDayExtras(): List<Edition>
    suspend fun updateMorningEdition(edition: Edition): Result<Edition>
    suspend fun updateExtra(edition: Edition): Result<Edition>

    /** Set by a remote load that had to show the copy already on the device. */
    fun consumeLoadNotice(): String? = null
}

internal fun keepMorningEdits(existing: Edition, generated: Edition): Edition {
    val freshKeys = generated.events.map { it.title to it.timeLabel }.toSet()
    val keptLines = existing.events.filter { (it.title to it.timeLabel) !in freshKeys }
    return generated.copy(
        briefing = existing.briefing,
        events = generated.events + keptLines,
        tasks = existing.tasks,
    )
}
