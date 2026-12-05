package hu.toliver.matutine

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.toliver.matutine.edition.CALENDAR_LINK_DIDNT_OPEN
import hu.toliver.matutine.edition.CalDavAccount
import hu.toliver.matutine.edition.DEFAULT_NOTIFICATION_TIME
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.FEED_DIDNT_LOAD
import hu.toliver.matutine.edition.ReaderSettings
import hu.toliver.matutine.edition.ServerProcessConfig
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.SourceList
import hu.toliver.matutine.edition.SourceWeight
import hu.toliver.matutine.edition.decodeCalDavAccount
import hu.toliver.matutine.edition.decodeEdition
import hu.toliver.matutine.edition.decodeReaderSettings
import hu.toliver.matutine.edition.decodeServerProcessConfig
import hu.toliver.matutine.edition.decodeSourceList
import hu.toliver.matutine.edition.encodeCalDavAccount
import hu.toliver.matutine.edition.encodeReaderSettings
import hu.toliver.matutine.edition.encodeServerProcessConfig
import hu.toliver.matutine.edition.encodeSourceList
import hu.toliver.matutine.edition.resolvedCalendarEntries
import hu.toliver.matutine.edition.resolvedFeedEntries
import hu.toliver.matutine.edition.retainDayLinesInTopics

class ServerAdminModel(
  val bearerToken: String,
) {
    var feedUrls by mutableStateOf<List<String>>(listOf(""))
        private set
    var feedEntries by mutableStateOf<List<SourceEntry>>(listOf(SourceEntry("")))
        private set
    var feedFieldError by mutableStateOf<String?>(null)
        private set
    var calendarUrl by mutableStateOf("")
        private set
    var calendarEntry by mutableStateOf(SourceEntry(""))
        private set
    var calendarFieldError by mutableStateOf<String?>(null)
        private set
    var calDavUrl by mutableStateOf("")
        private set
    var calDavUsername by mutableStateOf("")
        private set
    var calDavPassword by mutableStateOf("")
        private set
    var calDavFieldError by mutableStateOf<String?>(null)
        private set
    var generationTime by mutableStateOf(DEFAULT_NOTIFICATION_TIME)
        private set
    var generationTimeError by mutableStateOf<String?>(null)
        private set
    var timezone by mutableStateOf("")
        private set
    var aiProvider by mutableStateOf("gemini")
        private set
    var geminiKey by mutableStateOf("")
        private set
    var sharedToken by mutableStateOf("")
        private set
    var topics by mutableStateOf<List<String>>(emptyList())
        private set
    var dayLines by mutableStateOf<List<String>>(emptyList())
        private set
    var generating by mutableStateOf(false)
        private set
    var loading by mutableStateOf(true)
        private set

    private var loadedSettings = ReaderSettings()
    private var loadedOnce = false
    private var feedBaselineEntries = emptyList<SourceEntry>()
    private var sourcesLoaded = false
    private var savingFeeds = false
    private var calendarBaselineEntry = SourceEntry("")
    private var calDavUrlBaseline = ""
    private var calDavUsernameBaseline = ""
    private var calDavPasswordBaseline = ""

    suspend fun load() {
        if (!loadedOnce) loading = true
        try {
            val settings = apiGet("/settings", bearerToken).let { response ->
                if (response.status == 200) decodeReaderSettings(response.body) else ReaderSettings()
            }
            loadedSettings = settings
            topics = settings.topics
            dayLines = settings.dayLines
            geminiKey = settings.geminiKey
            val sources = apiGet("/sources", bearerToken)
            if (sources.status == 200) {
                val list = decodeSourceList(sources.body)
                feedBaselineEntries = present(list.resolvedFeedEntries())
                calendarBaselineEntry = present(list.resolvedCalendarEntries()).firstOrNull() ?: SourceEntry("")
                sourcesLoaded = true
            } else if (sources.status == 404) {
                feedBaselineEntries = emptyList()
                calendarBaselineEntry = SourceEntry("")
                sourcesLoaded = true
            }
            setFeedRows(feedBaselineEntries)
            setCalendar(calendarBaselineEntry)
            val calDav = apiGet("/caldav", bearerToken)
            if (calDav.status == 200) {
                val account = decodeCalDavAccount(calDav.body)
                calDavUrlBaseline = account.url
                calDavUsernameBaseline = account.username
                calDavPasswordBaseline = ""
                calDavUrl = account.url
                calDavUsername = account.username
                calDavPassword = ""
            }
            val process = apiGet("/process", bearerToken)
            if (process.status == 200) {
                val config = decodeServerProcessConfig(process.body)
                generationTime = config.generationTime.ifBlank { DEFAULT_NOTIFICATION_TIME }
                timezone = config.timezone
                aiProvider = config.aiProvider.ifBlank { "gemini" }
                sharedToken = config.sharedToken
            }
            loadedOnce = true
        } finally {
            loading = false
        }
    }

    fun updateFeedUrl(index: Int, value: String) {
        val rows = feedEntries
        if (index !in rows.indices) return
        if (rows[index].address != value) feedFieldError = null
        updateFeed(index) { it.copy(address = value) }
    }

    fun updateFeedName(index: Int, name: String) {
        updateFeed(index) { it.copy(name = name) }
    }

    fun updateFeedWeight(index: Int, weight: SourceWeight) {
        updateFeed(index) { it.copy(weight = weight) }
    }

    fun updateFeedOn(index: Int, on: Boolean) {
        updateFeed(index) { it.copy(on = on) }
    }

    fun addFeed() {
        setFeedRows(feedEntries + SourceEntry(""))
    }

    fun updateCalendarUrl(value: String) {
        if (value != calendarUrl) calendarFieldError = null
        setCalendar(calendarEntry.copy(address = value))
    }

    fun updateCalendarName(name: String) {
        setCalendar(calendarEntry.copy(name = name))
    }

    fun updateCalendarWeight(weight: SourceWeight) {
        setCalendar(calendarEntry.copy(weight = weight))
    }

    fun updateCalendarOn(on: Boolean) {
        setCalendar(calendarEntry.copy(on = on))
    }

    fun updateCalDavUrl(value: String) {
        if (value != calDavUrl) calDavFieldError = null
        calDavUrl = value
    }

    fun updateCalDavUsername(value: String) {
        if (value != calDavUsername) calDavFieldError = null
        calDavUsername = value
    }

    fun updateCalDavPassword(value: String) {
        if (value != calDavPassword) calDavFieldError = null
        calDavPassword = value
    }

    fun updateGenerationTime(value: String) {
        if (value != generationTime) generationTimeError = null
        generationTime = value
    }

    fun updateTimezone(value: String) {
        timezone = value
    }

    fun updateGeminiKey(value: String) {
        geminiKey = value
    }

    fun updateSharedToken(value: String) {
        sharedToken = value
    }

    suspend fun saveFeed() {
        persistFeeds(present(feedEntries))
    }

    suspend fun removeFeed(index: Int) {
        if (index !in feedEntries.indices) return
        val next = feedEntries.toMutableList().also { it.removeAt(index) }
        val remaining = present(next)
        if (remaining == feedBaselineEntries) {
            setFeedRows(next)
            return
        }
        val typed = feedEntries
        if (!persistFeeds(remaining)) setFeedRows(typed)
    }

    suspend fun retryFeed(index: Int) {
        val entry = feedEntries.getOrNull(index) ?: return
        val without = present(feedEntries.filterIndexed { i, _ -> i != index })
        if (!persistFeeds(without)) return
        persistFeeds(without + entry)
    }

    suspend fun saveCalendar() {
        if (!sourcesLoaded || savingFeeds) return
        val typed = calendarEntry.copy(address = calendarEntry.address.trim(), name = calendarEntry.name.trim())
        val feeds = feedBaselineEntries
        val response = apiPut(
            "/sources",
            bearerToken,
            encodeSourceList(
                SourceList(
                    feeds = feeds.map { it.address },
                    feedEntries = feeds,
                    calendars = listOf(typed.address),
                    calendarEntries = listOf(typed),
                ),
            ),
        )
        if (response.status == 200) {
            calendarBaselineEntry = typed
            setCalendar(typed)
            calendarFieldError = null
        } else if (calendarUrl == typed.address) {
            calendarFieldError = CALENDAR_LINK_DIDNT_OPEN
        }
    }

    suspend fun saveCalDav() {
        val body = encodeCalDavAccount(
            CalDavAccount(
                url = calDavUrl.trim(),
                username = calDavUsername.trim(),
                password = calDavPassword,
            ),
        )
        val response = apiPut("/caldav", bearerToken, body)
        if (response.status == 200) {
            val account = decodeCalDavAccount(response.body)
            calDavUrlBaseline = account.url
            calDavUsernameBaseline = account.username
            calDavUrl = account.url
            calDavUsername = account.username
            calDavPassword = ""
            calDavFieldError = null
        } else {
            calDavFieldError = CALENDAR_LINK_DIDNT_OPEN
        }
    }

    suspend fun saveGenerationTime() {
        val response = apiPut(
            "/process",
            bearerToken,
            encodeServerProcessConfig(
                ServerProcessConfig(
                    sharedToken = sharedToken,
                    timezone = timezone,
                    generationTime = generationTime,
                    aiProvider = aiProvider,
                ),
            ),
        )
        if (response.status == 200) {
            generationTimeError = null
        } else {
            generationTimeError = "Use a time like 07:00."
        }
    }

    suspend fun saveTimezone() {
        apiPut(
            "/process",
            bearerToken,
            encodeServerProcessConfig(
                ServerProcessConfig(
                    sharedToken = sharedToken,
                    timezone = timezone.trim(),
                    generationTime = generationTime,
                    aiProvider = aiProvider,
                ),
            ),
        )
    }

    suspend fun saveGeminiKey() {
        val settings = loadedSettings.copy(
            topics = topics,
            dayLines = dayLines,
            geminiKey = geminiKey.trim(),
        )
        val response = apiPut("/settings", bearerToken, encodeReaderSettings(settings))
        if (response.status == 200) {
            loadedSettings = runCatching { decodeReaderSettings(response.body) }.getOrDefault(settings)
        }
    }

    suspend fun saveSharedToken() {
        apiPut(
            "/process",
            bearerToken,
            encodeServerProcessConfig(
                ServerProcessConfig(
                    sharedToken = sharedToken.trim(),
                    timezone = timezone,
                    generationTime = generationTime,
                    aiProvider = aiProvider,
                ),
            ),
        )
    }

    suspend fun saveTopics(values: List<String>): Boolean =
        saveTopics(values, dayLines)

    suspend fun saveTopics(values: List<String>, dayLines: List<String>): Boolean {
        val normalizedTopics = values.map { it.trim() }.filter { it.isNotEmpty() }
        val normalizedDayLines = retainDayLinesInTopics(normalizedTopics, dayLines)
        val settings = loadedSettings.copy(
            topics = normalizedTopics,
            dayLines = normalizedDayLines,
            geminiKey = geminiKey.trim(),
        )
        val response = apiPut("/settings", bearerToken, encodeReaderSettings(settings))
        if (response.status == 200) {
            val saved = runCatching { decodeReaderSettings(response.body) }.getOrDefault(settings)
            loadedSettings = saved
            topics = saved.topics
            this.dayLines = saved.dayLines
            return true
        }
        return false
    }

    suspend fun generateEdition(): Edition? {
        generating = true
        return try {
            if (present(feedEntries) != feedBaselineEntries) saveFeed()
            val typedCalendar = calendarEntry.copy(
                address = calendarEntry.address.trim(),
                name = calendarEntry.name.trim(),
            )
            val baselineCalendar = calendarBaselineEntry.copy(
                address = calendarBaselineEntry.address.trim(),
                name = calendarBaselineEntry.name.trim(),
            )
            if (typedCalendar != baselineCalendar) saveCalendar()
            if (calDavDirty()) saveCalDav()
            val response = apiPost("/editions/morning/regenerate", bearerToken)
            if (response.status == 200) decodeEdition(response.body) else null
        } finally {
            generating = false
        }
    }

    private suspend fun persistFeeds(feeds: List<SourceEntry>): Boolean {
        if (!sourcesLoaded || savingFeeds) return false
        savingFeeds = true
        try {
            val response = apiPut(
                "/sources",
                bearerToken,
                encodeSourceList(
                    SourceList(
                        feeds = feeds.map { it.address },
                        feedEntries = feeds,
                    ),
                ),
            )
            if (response.status == 200) {
                val saved = present(decodeSourceList(response.body).resolvedFeedEntries())
                feedBaselineEntries = saved
                setFeedRows(saved)
                feedFieldError = null
                return true
            }
            feedFieldError = FEED_DIDNT_LOAD
            return false
        } finally {
            savingFeeds = false
        }
    }

    private fun updateFeed(index: Int, transform: (SourceEntry) -> SourceEntry) {
        val rows = feedEntries
        if (index !in rows.indices) return
        val next = rows.toMutableList()
        next[index] = transform(next[index])
        setFeedRows(next)
    }

    private fun setFeedRows(entries: List<SourceEntry>) {
        val rows = if (entries.isEmpty()) listOf(SourceEntry("")) else entries
        feedEntries = rows
        feedUrls = rows.map { it.address }
    }

    private fun setCalendar(entry: SourceEntry) {
        calendarEntry = entry
        calendarUrl = entry.address
    }

    private fun present(entries: List<SourceEntry>): List<SourceEntry> =
        entries.map { entry ->
            entry.copy(address = entry.address.trim(), name = entry.name.trim())
        }.filter { it.address.isNotEmpty() }

    private fun calDavDirty(): Boolean =
        calDavUrl.trim() != calDavUrlBaseline ||
            calDavUsername.trim() != calDavUsernameBaseline ||
            calDavPassword.isNotEmpty()
}
