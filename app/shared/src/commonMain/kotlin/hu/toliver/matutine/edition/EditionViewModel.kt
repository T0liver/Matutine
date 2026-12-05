package hu.toliver.matutine.edition

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import hu.toliver.matutine.settings.onNotificationTimeSaved
import kotlinx.coroutines.launch

sealed interface EditionUiState {
    data object Loading : EditionUiState

    data class Ready(
        val edition: Edition,
        val generating: Boolean = false,
        val notice: String? = null,
        val taskSaved: Boolean = false,
        val sameDayExtras: List<Edition> = emptyList(),
    ) : EditionUiState

    data class SampleLoadFailed(val message: String = "The sample edition didn't load.") : EditionUiState

    data class MissingMorning(
        val generating: Boolean = false,
        val notice: String? = null,
    ) : EditionUiState

    data class OtherError(val message: String) : EditionUiState
}

class EditionViewModel(
    private val repository: EditionRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    var state: EditionUiState by mutableStateOf(EditionUiState.Loading)
        private set

    var feedUrl by mutableStateOf("")
        private set

    var feedUrls by mutableStateOf<List<String>>(emptyList())
        private set

    var feedEntries by mutableStateOf<List<SourceEntry>>(emptyList())
        private set

    var addingFeed by mutableStateOf(false)
        private set

    var newFeedUrls by mutableStateOf<Set<String>>(emptySet())
        private set

    var feedFieldError by mutableStateOf<String?>(null)
        private set

    var calendarUrl by mutableStateOf("")
        private set

    var calendarUrls by mutableStateOf<List<String>>(emptyList())
        private set

    var calendarEntries by mutableStateOf<List<SourceEntry>>(emptyList())
        private set

    var addingCalendar by mutableStateOf(false)
        private set

    var newCalendarUrls by mutableStateOf<Set<String>>(emptySet())
        private set

    var calendarFieldError by mutableStateOf<String?>(null)
        private set

    var calDavUrl by mutableStateOf("")
        private set

    var savedCalDavUrl by mutableStateOf("")
        private set

    var calDavUsername by mutableStateOf("")
        private set

    var calDavPassword by mutableStateOf("")
        private set

    var calDavFieldError by mutableStateOf<String?>(null)
        private set

    var sourcesSaveCount by mutableStateOf(0)
        private set

    var topics by mutableStateOf<List<String>>(emptyList())
        private set

    var dayLines by mutableStateOf<List<String>>(emptyList())
        private set

    var notificationTime by mutableStateOf(DEFAULT_NOTIFICATION_TIME)
        private set

    var notificationTimeError by mutableStateOf<String?>(null)
        private set

    var notificationBody by mutableStateOf(EDITION_READY_NOTIFICATION_BODY)
        private set

    var editionTheme by mutableStateOf(DEFAULT_EDITION_THEME)
        private set

    var editionLayout by mutableStateOf(DEFAULT_EDITION_LAYOUT)
        private set

    var geminiKey by mutableStateOf("")
        private set

    var typewriterSaved by mutableStateOf(false)
        private set

    var typewriterError by mutableStateOf<String?>(null)
        private set

    private var typewriterGeneration = 0
    private var typewriterSaveJob: Job? = null
    private var typewriterMustPersist = false
    private var typewriterOpeningText: String? = null
    private var typewriterOpeningStories: List<EditionStory>? = null
    private var feedMutationVersion = 0
    private var calendarMutationVersion = 0

    private var feedBaseline: String = ""
    private var calendarBaseline: String = ""
    private var calDavUrlBaseline: String = ""
    private var calDavUsernameBaseline: String = ""
    private var notificationTimeBaseline: String = DEFAULT_NOTIFICATION_TIME
    private var notificationBodyBaseline: String = EDITION_READY_NOTIFICATION_BODY
    private var geminiKeyBaseline: String = ""

    init {
        feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(emptyList())
        feedUrls = feedEntries.map { it.address }
        feedBaseline = feedUrls.singleOrNull().orEmpty()
        feedUrl = feedBaseline
        calendarEntries = runCatching { repository.savedCalendarEntries() }.getOrDefault(emptyList())
        calendarUrls = calendarEntries.map { it.address }
        calendarBaseline = calendarUrls.firstOrNull().orEmpty()
        calendarUrl = calendarBaseline
        val calDav = runCatching { repository.savedCalDavAccount() }.getOrNull()
        calDavUrlBaseline = calDav?.url.orEmpty()
        calDavUsernameBaseline = calDav?.username.orEmpty()
        savedCalDavUrl = calDavUrlBaseline
        calDavUrl = calDavUrlBaseline
        calDavUsername = calDavUsernameBaseline
        topics = runCatching { repository.savedTopics() }.getOrDefault(emptyList())
        dayLines = runCatching { repository.savedDayLines() }.getOrDefault(emptyList())
        notificationTimeBaseline = runCatching { repository.savedNotificationTime() }.getOrDefault(DEFAULT_NOTIFICATION_TIME)
        notificationTime = notificationTimeBaseline
        notificationBodyBaseline = runCatching { repository.savedNotificationBody() }.getOrDefault(EDITION_READY_NOTIFICATION_BODY)
        notificationBody = notificationBodyBaseline
        editionTheme = runCatching { repository.savedEditionTheme() }.getOrDefault(DEFAULT_EDITION_THEME)
        editionLayout = runCatching { repository.savedEditionLayout() }.getOrDefault(DEFAULT_EDITION_LAYOUT)
        geminiKeyBaseline = runCatching { repository.savedGeminiKey() }.getOrDefault("")
        geminiKey = geminiKeyBaseline
        load()
    }

    fun updateNotificationTime(value: String) {
        if (value != notificationTime) notificationTimeError = null
        notificationTime = value
    }

    fun saveNotificationTime() {
        val typed = notificationTime
        repository.saveNotificationTime(typed)
            .onSuccess {
                notificationTimeBaseline = repository.savedNotificationTime()
                if (notificationTime == typed) notificationTime = notificationTimeBaseline
                notificationTimeError = null
                onNotificationTimeSaved()
            }
            .onFailure {
                if (notificationTime == typed) notificationTimeError = "Use a time like 07:00."
            }
    }

    fun updateNotificationBody(value: String) {
        notificationBody = value
    }

    fun saveNotificationBody() {
        val typed = notificationBody
        repository.saveNotificationBody(typed)
            .onSuccess {
                notificationBodyBaseline = repository.savedNotificationBody()
                if (notificationBody == typed) notificationBody = notificationBodyBaseline
            }
    }

    fun saveEditionTheme(themeId: String) {
        repository.saveEditionTheme(themeId)
            .onSuccess { editionTheme = repository.savedEditionTheme() }
    }

    fun updateGeminiKey(value: String) {
        geminiKey = value
    }

    fun saveGeminiKey() {
        persistGeminiKey(geminiKey)
    }

    fun saveEditionLayout(layoutId: String) {
        repository.saveEditionLayout(layoutId)
            .onSuccess { editionLayout = repository.savedEditionLayout() }
    }

    fun updateFeedUrl(value: String) {
        if (value != feedUrl) feedFieldError = null
        feedUrl = value
    }

    fun updateFeedName(index: Int, name: String) {
        if (index !in feedEntries.indices) return
        feedEntries = feedEntries.toMutableList().also { it[index] = it[index].copy(name = name) }
        persistFeedEntries()
    }

    fun updateFeedWeight(index: Int, weight: SourceWeight) {
        if (index !in feedEntries.indices) return
        feedEntries = feedEntries.toMutableList().also { it[index] = it[index].copy(weight = weight) }
        persistFeedEntries()
    }

    fun updateFeedOn(index: Int, on: Boolean) {
        if (index !in feedEntries.indices) return
        feedEntries = feedEntries.toMutableList().also { it[index] = it[index].copy(on = on) }
        persistFeedEntries()
    }

    fun updateCalendarName(index: Int, name: String) {
        if (index !in calendarEntries.indices) return
        calendarEntries = calendarEntries.toMutableList().also { it[index] = it[index].copy(name = name) }
        persistCalendarEntries()
    }

    fun updateCalendarWeight(index: Int, weight: SourceWeight) {
        if (index !in calendarEntries.indices) return
        calendarEntries = calendarEntries.toMutableList().also { it[index] = it[index].copy(weight = weight) }
        persistCalendarEntries()
    }

    fun updateCalendarOn(index: Int, on: Boolean) {
        if (index !in calendarEntries.indices) return
        calendarEntries = calendarEntries.toMutableList().also { it[index] = it[index].copy(on = on) }
        persistCalendarEntries()
    }

    fun retryFeed(index: Int) {
        val entry = feedEntries.getOrNull(index) ?: return
        val without = feedEntries.filterIndexed { i, _ -> i != index }
        if (addingFeed) return
        addingFeed = true
        feedFieldError = null
        val versionAtStart = feedMutationVersion
        scope.launch {
            val cleared = repository.saveFeedUrls(without.map { it.address })
            if (cleared.isFailure) {
                addingFeed = false
                feedFieldError = FEED_DIDNT_LOAD
                return@launch
            }
            val restored = repository.saveFeedUrls((without + entry).map { it.address })
            addingFeed = false
            restored
                .onSuccess {
                    if (feedMutationVersion == versionAtStart) {
                        feedMutationVersion += 1
                        feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(feedEntries)
                        syncFeedFromEntries()
                        feedFieldError = null
                        sourcesSaveCount += 1
                    }
                }
                .onFailure {
                    feedFieldError = FEED_DIDNT_LOAD
                }
        }
    }

    fun clearCalDavAccount() {
        scope.launch {
            repository.clearCalDavAccount()
                .onSuccess {
                    savedCalDavUrl = ""
                    calDavUrl = ""
                    calDavUrlBaseline = ""
                    calDavUsername = ""
                    calDavUsernameBaseline = ""
                    calDavPassword = ""
                    calDavFieldError = null
                    sourcesSaveCount += 1
                }
        }
    }

    fun restoreCalDavAccount(url: String, username: String, password: String) {
        calDavUrl = url
        calDavUsername = username
        calDavPassword = password
        saveCalDav()
    }

    fun currentEdition(): Edition? = (state as? EditionUiState.Ready)?.edition

    fun updateCalendarUrl(value: String) {
        if (value != calendarUrl) calendarFieldError = null
        calendarUrl = value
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

    fun saveFeed() {
        val typed = feedUrl
        scope.launch {
            repository.saveFeedUrl(typed)
                .onSuccess {
                    feedMutationVersion += 1
                    feedUrls = runCatching { repository.savedFeedUrls() }.getOrDefault(listOf(typed.trim()))
                    feedBaseline = typed.trim()
                    if (feedUrl == typed) feedUrl = feedBaseline
                    feedFieldError = null
                    sourcesSaveCount += 1
                }
                .onFailure {
                    if (feedUrl == typed) feedFieldError = FEED_DIDNT_LOAD
                }
        }
    }

    fun addFeed(url: String) {
        if (addingFeed) return
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            feedFieldError = FEED_DIDNT_LOAD
            return
        }
        val snapshot = feedUrls
        val wasNew = trimmed !in snapshot
        val candidate = if (wasNew) snapshot + trimmed else snapshot
        val versionAtStart = feedMutationVersion
        addingFeed = true
        feedFieldError = null
        scope.launch {
            var expectedVersion = versionAtStart
            var base = snapshot
            var target = candidate
            var saved = repository.saveFeedUrls(target)
            while (saved.isSuccess && (feedMutationVersion != expectedVersion || feedUrls != base)) {
                base = feedUrls
                expectedVersion = feedMutationVersion
                target = if (trimmed in base) base else base + trimmed
                saved = repository.saveFeedUrls(target)
            }
            addingFeed = false
            saved
                .onSuccess {
                    feedMutationVersion += 1
                    feedUrls = runCatching { repository.savedFeedUrls() }.getOrDefault(target)
                    feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(feedEntries)
                    if (wasNew) newFeedUrls = newFeedUrls + trimmed
                    syncSingleFeedField()
                    feedFieldError = null
                    sourcesSaveCount += 1
                }
                .onFailure {
                    feedFieldError = FEED_DIDNT_LOAD
                }
        }
    }

    fun removeFeed(index: Int) {
        if (index !in feedUrls.indices) return
        val previous = feedUrls
        val removed = previous[index]
        val previousNew = newFeedUrls
        val next = previous.toMutableList().apply { removeAt(index) }
        val version = ++feedMutationVersion
        feedUrls = next
        feedEntries = feedEntries.filterIndexed { i, _ -> i != index }
        newFeedUrls = newFeedUrls - removed
        syncSingleFeedField()
        scope.launch {
            repository.saveFeedUrls(next)
                .onSuccess {
                    if (feedMutationVersion != version) {
                        repository.saveFeedUrls(feedUrls)
                    } else if (feedUrls == next) {
                        feedUrls = runCatching { repository.savedFeedUrls() }.getOrDefault(next)
                        feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(feedEntries)
                        syncSingleFeedField()
                    }
                }
                .onFailure {
                    if (feedMutationVersion == version && feedUrls == next) {
                        feedMutationVersion += 1
                        feedUrls = previous
                        feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(feedEntries)
                        newFeedUrls = previousNew
                        syncSingleFeedField()
                    }
                }
        }
    }

    fun restoreFeed(index: Int, url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed in feedUrls) return
        val previous = feedUrls
        val insertAt = index.coerceIn(0, previous.size)
        val next = previous.toMutableList().apply { add(insertAt, trimmed) }
        val version = ++feedMutationVersion
        feedUrls = next
        feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(
            next.map { address -> SourceEntry(address = address) },
        )
        syncSingleFeedField()
        scope.launch {
            repository.saveFeedUrls(next)
                .onSuccess {
                    if (feedMutationVersion != version) {
                        repository.saveFeedUrls(feedUrls)
                    } else if (feedUrls == next) {
                        feedUrls = runCatching { repository.savedFeedUrls() }.getOrDefault(next)
                        feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(feedEntries)
                        syncSingleFeedField()
                    }
                    feedFieldError = null
                    sourcesSaveCount += 1
                }
                .onFailure {
                    if (feedMutationVersion == version && feedUrls == next) {
                        feedMutationVersion += 1
                        feedUrls = previous
                        feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(feedEntries)
                        syncSingleFeedField()
                    }
                    feedFieldError = FEED_DIDNT_LOAD
                }
        }
    }

    fun saveCalendar() {
        val typed = calendarUrl
        scope.launch {
            repository.saveCalendarUrl(typed)
                .onSuccess {
                    calendarMutationVersion += 1
                    calendarUrls = runCatching { repository.savedCalendarUrls() }.getOrDefault(listOf(typed.trim()))
                    calendarBaseline = typed.trim()
                    if (calendarUrl == typed) calendarUrl = calendarBaseline
                    calendarFieldError = null
                    sourcesSaveCount += 1
                }
                .onFailure {
                    if (calendarUrl == typed) calendarFieldError = CALENDAR_LINK_DIDNT_OPEN
                }
        }
    }

    fun addCalendar(url: String) {
        if (addingCalendar) return
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            calendarFieldError = CALENDAR_LINK_DIDNT_OPEN
            return
        }
        val snapshot = calendarUrls
        val wasNew = trimmed !in snapshot
        val candidate = if (wasNew) snapshot + trimmed else snapshot
        val versionAtStart = calendarMutationVersion
        addingCalendar = true
        calendarFieldError = null
        scope.launch {
            var expectedVersion = versionAtStart
            var base = snapshot
            var target = candidate
            var saved = repository.saveCalendarUrls(target)
            while (saved.isSuccess && (calendarMutationVersion != expectedVersion || calendarUrls != base)) {
                base = calendarUrls
                expectedVersion = calendarMutationVersion
                target = if (trimmed in base) base else base + trimmed
                saved = repository.saveCalendarUrls(target)
            }
            addingCalendar = false
            saved
                .onSuccess {
                    calendarMutationVersion += 1
                    calendarUrls = runCatching { repository.savedCalendarUrls() }.getOrDefault(target)
                    calendarEntries = runCatching { repository.savedCalendarEntries() }.getOrDefault(calendarEntries)
                    if (wasNew) newCalendarUrls = newCalendarUrls + trimmed
                    syncSingleCalendarField()
                    calendarFieldError = null
                    sourcesSaveCount += 1
                }
                .onFailure {
                    calendarFieldError = CALENDAR_LINK_DIDNT_OPEN
                }
        }
    }

    fun removeCalendar(index: Int) {
        if (index !in calendarUrls.indices) return
        val previous = calendarUrls
        val removed = previous[index]
        val previousNew = newCalendarUrls
        val next = previous.toMutableList().apply { removeAt(index) }
        val version = ++calendarMutationVersion
        calendarUrls = next
        calendarEntries = calendarEntries.filterIndexed { i, _ -> i != index }
        newCalendarUrls = newCalendarUrls - removed
        syncSingleCalendarField()
        scope.launch {
            repository.saveCalendarUrls(next)
                .onSuccess {
                    if (calendarMutationVersion != version) {
                        repository.saveCalendarUrls(calendarUrls)
                    } else if (calendarUrls == next) {
                        calendarUrls = runCatching { repository.savedCalendarUrls() }.getOrDefault(next)
                        calendarEntries = runCatching { repository.savedCalendarEntries() }.getOrDefault(calendarEntries)
                        syncSingleCalendarField()
                    }
                }
                .onFailure {
                    if (calendarMutationVersion == version && calendarUrls == next) {
                        calendarMutationVersion += 1
                        calendarUrls = previous
                        calendarEntries = runCatching { repository.savedCalendarEntries() }.getOrDefault(calendarEntries)
                        newCalendarUrls = previousNew
                        syncSingleCalendarField()
                    }
                }
        }
    }

    fun restoreCalendar(index: Int, url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed in calendarUrls) return
        val previous = calendarUrls
        val insertAt = index.coerceIn(0, previous.size)
        val next = previous.toMutableList().apply { add(insertAt, trimmed) }
        val version = ++calendarMutationVersion
        calendarUrls = next
        calendarEntries = runCatching { repository.savedCalendarEntries() }.getOrDefault(
            next.map { address -> SourceEntry(address = address) },
        )
        syncSingleCalendarField()
        scope.launch {
            repository.saveCalendarUrls(next)
                .onSuccess {
                    if (calendarMutationVersion != version) {
                        repository.saveCalendarUrls(calendarUrls)
                    } else if (calendarUrls == next) {
                        calendarUrls = runCatching { repository.savedCalendarUrls() }.getOrDefault(next)
                        calendarEntries = runCatching { repository.savedCalendarEntries() }.getOrDefault(calendarEntries)
                        syncSingleCalendarField()
                    }
                    calendarFieldError = null
                    sourcesSaveCount += 1
                }
                .onFailure {
                    if (calendarMutationVersion == version && calendarUrls == next) {
                        calendarMutationVersion += 1
                        calendarUrls = previous
                        calendarEntries = runCatching { repository.savedCalendarEntries() }.getOrDefault(calendarEntries)
                        syncSingleCalendarField()
                    }
                    calendarFieldError = CALENDAR_LINK_DIDNT_OPEN
                }
        }
    }

    fun saveCalDav() {
        val typedUrl = calDavUrl
        val typedUsername = calDavUsername
        val typedPassword = calDavPassword
        scope.launch {
            persistCalDav(typedUrl, typedUsername, typedPassword)
        }
    }

    fun cancelCalDav() {
        calDavUrl = calDavUrlBaseline
        calDavUsername = calDavUsernameBaseline
        calDavPassword = ""
        calDavFieldError = null
    }

    fun saveTopics(values: List<String>): Boolean =
        runCatching {
            repository.saveTopics(values)
            topics = repository.savedTopics()
            dayLines = repository.savedDayLines()
        }.isSuccess

    fun saveTopics(values: List<String>, dayLines: List<String>): Boolean =
        runCatching {
            repository.saveTopics(values, dayLines)
            topics = repository.savedTopics()
            this.dayLines = repository.savedDayLines()
        }.isSuccess

    fun generate() {
        val restore: (String) -> EditionUiState = when (val current = state) {
            is EditionUiState.Ready -> {
                if (current.generating) return
                val failed = { notice: String -> current.copy(generating = false, notice = notice) }
                state = current.copy(generating = true, notice = null)
                failed
            }
            is EditionUiState.MissingMorning -> {
                if (current.generating) return
                val failed = { notice: String -> current.copy(generating = false, notice = notice) }
                state = current.copy(generating = true, notice = null)
                failed
            }
            else -> return
        }
        val typed = feedUrl
        val typedCalendar = calendarUrl
        scope.launch {
            if (typed.isNotBlank() && typed.trim() != feedBaseline) {
                val saved = repository.saveFeedUrl(typed)
                if (saved.isFailure) {
                    if (feedUrl == typed) feedFieldError = FEED_DIDNT_LOAD
                    state = restore(FEED_DIDNT_LOAD)
                    return@launch
                }
                feedMutationVersion += 1
                feedUrls = runCatching { repository.savedFeedUrls() }.getOrDefault(listOf(typed.trim()))
                feedBaseline = typed.trim()
                if (feedUrl == typed) feedUrl = feedBaseline
                feedFieldError = null
            }
            var calendarNotice: String? = null
            if (typedCalendar.isNotBlank() && typedCalendar.trim() != calendarBaseline) {
                val saved = repository.saveCalendarUrl(typedCalendar)
                if (saved.isFailure) {
                    if (calendarUrl == typedCalendar) calendarFieldError = CALENDAR_LINK_DIDNT_OPEN
                    calendarNotice = CALENDAR_LINK_DIDNT_OPEN
                } else {
                    calendarMutationVersion += 1
                    calendarUrls = runCatching { repository.savedCalendarUrls() }.getOrDefault(listOf(typedCalendar.trim()))
                    calendarBaseline = typedCalendar.trim()
                    if (calendarUrl == typedCalendar) calendarUrl = calendarBaseline
                    calendarFieldError = null
                }
            }
            val typedCalDavUrl = calDavUrl
            val typedCalDavUsername = calDavUsername
            val typedCalDavPassword = calDavPassword
            val calDavSaved = if (calDavFieldsDirty(typedCalDavUrl, typedCalDavUsername, typedCalDavPassword)) {
                persistCalDav(typedCalDavUrl, typedCalDavUsername, typedCalDavPassword)
            } else {
                true
            }
            val notice = if (!calDavSaved && calendarNotice == null) CALDAV_DIDNT_LOAD else calendarNotice
            val typedKey = geminiKey
            if (typedKey.trim() != geminiKeyBaseline) persistGeminiKey(typedKey)
            repository.generateToday()
                .onSuccess { edition ->
                    feedFieldError = null
                    resetTypewriterSession()
                    newFeedUrls = emptySet()
                    newCalendarUrls = emptySet()
                    state = EditionUiState.Ready(
                        edition,
                        notice = notice,
                        sameDayExtras = loadExtras(),
                    )
                }
                .onFailure { error ->
                    val shown = when (val message = error.message) {
                        TOKEN_DOES_NOT_MATCH, SERVER_COPY_ON_DEVICE -> message
                        else -> FEED_DIDNT_LOAD
                    }
                    state = restore(shown)
                }
        }
    }

    fun load() {
        resetTypewriterSession()
        state = EditionUiState.Loading
        scope.launch {
            repository.loadCurrentMorningEdition()
                .onSuccess { edition ->
                    resetTypewriterSession()
                    state = EditionUiState.Ready(
                        edition,
                        notice = repository.consumeLoadNotice(),
                        sameDayExtras = loadExtras(),
                    )
                }
                .onFailure { error ->
                    repository.consumeLoadNotice()
                    resetTypewriterSession()
                    state = mapFailure(error)
                }
        }
    }

    fun newEditionNow() {
        val current = state as? EditionUiState.Ready ?: return
        if (current.generating) return
        state = current.copy(generating = true, notice = null)
        scope.launch {
            repository.newEditionNow()
                .onSuccess {
                    val morning = repository.loadCurrentMorningEdition().getOrThrow()
                    resetTypewriterSession()
                    newFeedUrls = emptySet()
                    newCalendarUrls = emptySet()
                    state = EditionUiState.Ready(morning, sameDayExtras = loadExtras())
                }
                .onFailure {
                    val shown = state as? EditionUiState.Ready ?: current
                    state = shown.copy(generating = false, notice = FEED_DIDNT_LOAD)
                }
        }
    }

    fun openExtra(id: String) {
        val current = state as? EditionUiState.Ready ?: return
        val extra = current.sameDayExtras.singleOrNull { it.id == id } ?: return
        resetTypewriterSession()
        state = current.copy(edition = extra, taskSaved = false)
    }

    fun openMorning() {
        val current = state as? EditionUiState.Ready ?: return
        scope.launch {
            repository.loadCurrentMorningEdition()
                .onSuccess { morning ->
                    resetTypewriterSession()
                    state = current.copy(
                        edition = morning,
                        sameDayExtras = loadExtras(),
                        taskSaved = false,
                    )
                }
        }
    }

    fun retrySample() {
        resetTypewriterSession()
        state = EditionUiState.Loading
        scope.launch {
            repository.retrySample()
                .onSuccess { edition ->
                    resetTypewriterSession()
                    state = EditionUiState.Ready(edition)
                }
                .onFailure {
                    resetTypewriterSession()
                    state = EditionUiState.SampleLoadFailed()
                }
        }
    }

    fun toggleTask(index: Int) {
        val current = state as? EditionUiState.Ready ?: return
        if (current.generating) return
        val tasks = current.edition.tasks.toMutableList()
        if (index !in tasks.indices) return
        val task = tasks[index]
        tasks[index] = task.copy(completed = !task.completed)
        persistEdition(current.edition.copy(tasks = tasks), current)
    }

    fun addTask(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val current = state as? EditionUiState.Ready ?: return
        if (current.generating) return
        val tasks = current.edition.tasks + EditionTask(title = trimmed)
        persistEdition(current.edition.copy(tasks = tasks), current)
    }

    fun openTypewriter(): String {
        typewriterError = null
        typewriterMustPersist = false
        val ready = state as? EditionUiState.Ready
        if (ready == null) {
            typewriterOpeningText = null
            typewriterOpeningStories = null
            return ""
        }
        typewriterOpeningStories = ready.edition.stories
        return EditionTranscript.render(ready.edition).also {
            typewriterOpeningText = it
        }
    }

    fun canDiscardTypewriter(text: String): Boolean {
        val ready = state as? EditionUiState.Ready ?: return false
        return text != currentTypewriterOpeningText(ready)
    }

    fun saveTypewriter(text: String, onResult: (Boolean) -> Unit = {}) {
        val inFlight = typewriterSaveJob?.isCompleted == false
        if (inFlight) typewriterMustPersist = true
        saveTypewriter(
            text = text,
            forcePersist = typewriterMustPersist || inFlight,
            onResult = onResult,
        )
    }

    private fun saveTypewriter(
        text: String,
        forcePersist: Boolean,
        onResult: (Boolean) -> Unit = {},
        onPersisted: (Boolean) -> Unit = {},
    ) {
        val ready = state as? EditionUiState.Ready
        if (ready == null) {
            onPersisted(false)
            onResult(false)
            return
        }
        val openingText = currentTypewriterOpeningText(ready)
        val openingStories = typewriterOpeningStories
        val baseEdition = if (text == openingText && openingStories != null) {
            ready.edition.copy(stories = openingStories)
        } else {
            ready.edition
        }
        val updated = EditionTranscript.apply(baseEdition, text)
        val alreadyMatchesReady = updated == ready.edition ||
            (EditionTranscript.render(ready.edition) == text &&
                ready.edition.stories.map { it.rank } == baseEdition.stories.map { it.rank })
        if (!forcePersist && alreadyMatchesReady) {
            typewriterError = null
            onPersisted(false)
            onResult(true)
            return
        }
        val generation = ++typewriterGeneration
        val previousJob = typewriterSaveJob
        previousJob?.cancel()
        var reported = false
        fun finish(persisted: Boolean, ok: Boolean) {
            if (reported) return
            reported = true
            onPersisted(persisted)
            onResult(ok)
        }
        val job = scope.launch {
            previousJob?.join()
            saveEdition(updated)
                .onSuccess { saved ->
                    if (generation != typewriterGeneration) {
                        finish(persisted = false, ok = false)
                        return@onSuccess
                    }
                    typewriterMustPersist = false
                    val current = state as? EditionUiState.Ready
                    if (current != null) state = current.copy(edition = saved)
                    typewriterError = null
                    typewriterSaved = true
                    finish(persisted = true, ok = true)
                }
                .onFailure {
                    if (generation != typewriterGeneration) {
                        finish(persisted = false, ok = false)
                        return@onFailure
                    }
                    typewriterError = EditionTranscript.SAVE_FAILED
                    finish(persisted = false, ok = false)
                }
        }
        job.invokeOnCompletion { cause ->
            if (cause != null) {
                finish(persisted = false, ok = false)
            }
        }
        typewriterSaveJob = job
    }

    fun discardTypewriter(): String = discardTypewriter {}

    fun discardTypewriter(onSaved: (Boolean) -> Unit): String {
        val hadInFlightSave = typewriterSaveJob?.isCompleted == false
        if (hadInFlightSave) typewriterMustPersist = true
        typewriterGeneration += 1
        typewriterSaveJob?.cancel()
        typewriterError = null
        val ready = state as? EditionUiState.Ready
        if (ready == null) {
            onSaved(false)
            return ""
        }
        val opening = currentTypewriterOpeningText(ready)
        saveTypewriter(
            text = opening,
            forcePersist = typewriterMustPersist || hadInFlightSave,
            onPersisted = onSaved,
        )
        return opening
    }

    fun escapeTypewriter(text: String, close: () -> Unit) {
        saveTypewriter(text) { saved ->
            if (saved) {
                resetTypewriterSession()
                close()
            }
        }
    }

    private fun currentTypewriterOpeningText(ready: EditionUiState.Ready): String {
        val existing = typewriterOpeningText
        if (existing != null) return existing
        typewriterOpeningStories = ready.edition.stories
        return EditionTranscript.render(ready.edition).also {
            typewriterOpeningText = it
        }
    }

    private fun resetTypewriterSession() {
        typewriterOpeningText = null
        typewriterOpeningStories = null
        typewriterMustPersist = false
    }

    private fun persistEdition(updated: Edition, previous: EditionUiState.Ready) {
        resetTypewriterSession()
        state = previous.copy(edition = updated)
        val rollback = previous
        scope.launch {
            saveEdition(updated)
                .onSuccess { saved ->
                    val current = state as? EditionUiState.Ready
                    if (current != null && current.edition.tasks == updated.tasks) {
                        resetTypewriterSession()
                        state = current.copy(edition = saved, taskSaved = true)
                    }
                }
                .onFailure {
                    val current = state as? EditionUiState.Ready
                    if (current != null && current.edition.tasks == updated.tasks) {
                        resetTypewriterSession()
                        state = rollback
                    }
                }
        }
    }

    private suspend fun loadExtras(): List<Edition> =
        runCatching { repository.loadSameDayExtras() }.getOrDefault(emptyList())

    private suspend fun saveEdition(edition: Edition): Result<Edition> =
        if (edition.role == EditionRole.extra) {
            repository.updateExtra(edition)
        } else {
            repository.updateMorningEdition(edition)
        }

    private fun persistGeminiKey(typed: String): Boolean {
        val saved = repository.saveGeminiKey(typed)
        if (saved.isSuccess) {
            geminiKeyBaseline = typed.trim()
            if (geminiKey == typed) geminiKey = geminiKeyBaseline
            return true
        }
        if (geminiKey == typed) geminiKey = geminiKeyBaseline
        return false
    }

    private fun syncSingleFeedField() {
        val wasClean = feedUrl == feedBaseline
        feedBaseline = feedUrls.singleOrNull().orEmpty()
        if (wasClean) feedUrl = feedBaseline
    }

    private fun syncFeedFromEntries() {
        feedUrls = feedEntries.map { it.address }
        syncSingleFeedField()
    }

    private fun persistFeedEntries() {
        val snapshot = feedEntries
        scope.launch {
            repository.saveFeedEntries(snapshot)
                .onSuccess {
                    feedEntries = runCatching { repository.savedFeedEntries() }.getOrDefault(snapshot)
                    syncFeedFromEntries()
                    sourcesSaveCount += 1
                }
        }
    }

    private fun persistCalendarEntries() {
        val snapshot = calendarEntries
        scope.launch {
            repository.saveCalendarEntries(snapshot)
                .onSuccess {
                    calendarEntries = runCatching { repository.savedCalendarEntries() }.getOrDefault(snapshot)
                    calendarUrls = calendarEntries.map { it.address }
                    syncSingleCalendarField()
                    sourcesSaveCount += 1
                }
        }
    }

    private fun syncSingleCalendarField() {
        val wasClean = calendarUrl == calendarBaseline
        calendarBaseline = calendarUrls.firstOrNull().orEmpty()
        if (wasClean) calendarUrl = calendarBaseline
    }

    private fun calDavFieldsDirty(url: String, username: String, password: String): Boolean =
        password.isNotEmpty() || url.trim() != calDavUrlBaseline || username.trim() != calDavUsernameBaseline

    private suspend fun persistCalDav(typedUrl: String, typedUsername: String, typedPassword: String): Boolean {
        if (!calDavFieldsDirty(typedUrl, typedUsername, typedPassword)) return true
        val saved = repository.saveCalDavAccount(typedUrl, typedUsername, typedPassword)
        if (saved.isSuccess) {
            calDavUrlBaseline = typedUrl.trim()
            calDavUsernameBaseline = typedUsername.trim()
            savedCalDavUrl = calDavUrlBaseline
            if (calDavUrl == typedUrl) calDavUrl = calDavUrlBaseline
            if (calDavUsername == typedUsername) calDavUsername = calDavUsernameBaseline
            if (calDavPassword == typedPassword) calDavPassword = ""
            calDavFieldError = null
            sourcesSaveCount += 1
            return true
        }
        if (calDavUrl == typedUrl && calDavUsername == typedUsername && calDavPassword == typedPassword) {
            calDavFieldError = CALDAV_DIDNT_LOAD
        }
        return false
    }

    private fun mapFailure(error: Throwable): EditionUiState {
        if (error.message == "sample_load_failed") {
            return EditionUiState.SampleLoadFailed()
        }
        if (error.message == SERVER_COPY_ON_DEVICE || error.message == TOKEN_DOES_NOT_MATCH) {
            return EditionUiState.MissingMorning(notice = error.message)
        }
        if (error.message == MORNING_EDITION_NOT_READY) {
            return EditionUiState.MissingMorning()
        }
        return EditionUiState.OtherError(error.message ?: "Couldn't load the edition.")
    }
}
