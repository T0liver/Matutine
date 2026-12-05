package hu.toliver.matutine

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import hu.toliver.matutine.edition.EditionScreen
import hu.toliver.matutine.edition.EditionUiState
import hu.toliver.matutine.edition.EditionViewModel
import hu.toliver.matutine.edition.TypewriterPane
import hu.toliver.matutine.edition.showsTypewriter
import hu.toliver.matutine.edition.LocalEditionRepository
import hu.toliver.matutine.edition.RemoteEditionRepository
import hu.toliver.matutine.edition.SERVER_ADDRESS_NEEDS_HTTP
import hu.toliver.matutine.edition.ServerLink
import hu.toliver.matutine.edition.normalizeServerBaseUrl
import hu.toliver.matutine.edition.openRemoteTransport
import hu.toliver.matutine.edition.calendarPermissionIsOff
import hu.toliver.matutine.edition.openCalendarPermissionSettings
import hu.toliver.matutine.edition.readCalDavCalendar
import hu.toliver.matutine.edition.readDeviceCalendar
import hu.toliver.matutine.edition.readFeedDocument
import hu.toliver.matutine.edition.summarizeWithGemini
import hu.toliver.matutine.edition.showsCalendarPermissionOff
import hu.toliver.matutine.edition.showsNoTopicLine
import hu.toliver.matutine.edition.writesDeviceCalendarSnapshot
import hu.toliver.matutine.settings.InterestsScreen
import hu.toliver.matutine.settings.SettingsGroupId
import hu.toliver.matutine.settings.SettingsScreen
import hu.toliver.matutine.settings.clearDeviceServerLink
import hu.toliver.matutine.settings.phoneSettingsVisibility
import hu.toliver.matutine.settings.readDeviceServerLink
import hu.toliver.matutine.settings.showsAndroidPaperCustomization
import hu.toliver.matutine.settings.showsNotificationTimeRow
import hu.toliver.matutine.settings.showsServerLinkSettings
import hu.toliver.matutine.settings.showsThemePicker
import hu.toliver.matutine.settings.writeDeviceServerLink
import hu.toliver.matutine.store.FileEditionStore
import hu.toliver.matutine.ui.components.shell.PlatformBackHandler
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.ThemeMode

internal sealed interface MatutineScreen {
    data object Edition : MatutineScreen
    data object Settings : MatutineScreen
    data object Typewriter : MatutineScreen
    data class Interests(val returnToSettings: Boolean) : MatutineScreen
}

/**
 * Where Back goes from this screen: Settings to the edition, Interests to Settings or the edition
 * by `returnToSettings`. The edition has none (the system closes the app) and neither has the
 * typewriter, which Desktop leaves with Escape.
 */
internal fun MatutineScreen.backTarget(): MatutineScreen? = when (this) {
    MatutineScreen.Edition, MatutineScreen.Typewriter -> null
    MatutineScreen.Settings -> MatutineScreen.Edition
    is MatutineScreen.Interests -> if (returnToSettings) MatutineScreen.Settings else MatutineScreen.Edition
}

/**
 * Holds the optional section Settings jumps to on open (spec §1.4 & §4.2). Opening via the front
 * page's Sources command or notice action sets `"sources"`; opening Settings normally or handling
 * the jump clears it.
 */
internal class SettingsNavigationState {
    var initialSection: String? by mutableStateOf(null)
        private set

    fun openSettings(): MatutineScreen {
        initialSection = null
        return MatutineScreen.Settings
    }

    fun openSources(): MatutineScreen {
        initialSection = SettingsGroupId.Sources.key
        return MatutineScreen.Settings
    }

    fun clearInitialSection() {
        initialSection = null
    }
}

/**
 * Tracks whether returning from `Interests(returnToSettings = true)` to Settings followed a
 * change to `topics` or `dayLines`, so Settings' Interests header shows `"Saved."` once on return
 * and never on an unrelated visit to Settings.
 */
internal class InterestsReturnTracker {
    private var snapshotOnOpen: Pair<List<String>, List<String>>? = null

    var savedEventCount: Int by mutableIntStateOf(0)
        private set

    var showSavedOnSettings: Boolean by mutableStateOf(false)
        private set

    fun openFromSettings(
        currentTopics: List<String>,
        dayLines: List<String> = emptyList(),
    ): MatutineScreen.Interests {
        snapshotOnOpen = currentTopics to dayLines
        showSavedOnSettings = false
        return MatutineScreen.Interests(returnToSettings = true)
    }

    fun onReturnToSettings(
        currentTopics: List<String>,
        dayLines: List<String> = emptyList(),
    ) {
        val snapshot = snapshotOnOpen
        snapshotOnOpen = null
        if (snapshot != null && (currentTopics != snapshot.first || dayLines != snapshot.second)) {
            savedEventCount += 1
            showSavedOnSettings = true
        }
    }

    fun clearOnLeaveSettings() {
        snapshotOnOpen = null
        showSavedOnSettings = false
    }
}

class WindowFlush {
    var saveOpenTypewriter: ((() -> Unit) -> Unit)? = null
}

@Composable
fun MatutineApp(
    dataRoot: String,
    trayOpenRequest: Int = 0,
    trayGenerateRequest: Int = 0,
    windowFlush: WindowFlush = WindowFlush(),
    typewriter: @Composable (TypewriterPane) -> Unit = {},
) {
    var serverRevision by remember { mutableStateOf(0) }
    var serverBaseUrl by remember { mutableStateOf("") }
    var serverToken by remember { mutableStateOf("") }
    var serverAddressError by remember { mutableStateOf<String?>(null) }
    val serverLink = remember(dataRoot, serverRevision) {
        if (showsServerLinkSettings()) readDeviceServerLink(dataRoot) else null
    }
    val viewModel = remember(dataRoot, serverRevision) {
        val store = FileEditionStore(dataRoot)
        val local = LocalEditionRepository(
            store,
            readFeed = ::readFeedDocument,
            writesDeviceCalendarSnapshot = writesDeviceCalendarSnapshot(),
            readDeviceCalendar = ::readDeviceCalendar,
            readCalDav = ::readCalDavCalendar,
            summarize = ::summarizeWithGemini,
        )
        val link = if (showsServerLinkSettings()) readDeviceServerLink(dataRoot) else null
        val repository = if (link == null) {
            local
        } else {
            RemoteEditionRepository(
                local = local,
                store = store,
                link = link,
                transport = openRemoteTransport(link.baseUrl),
                writesEditions = showsTypewriter(),
            )
        }
        EditionViewModel(repository)
    }
    LaunchedEffect(serverLink) {
        serverBaseUrl = serverLink?.baseUrl.orEmpty()
        serverToken = serverLink?.token.orEmpty()
    }
    var screen by remember { mutableStateOf<MatutineScreen>(MatutineScreen.Edition) }
    val settingsNav = remember { SettingsNavigationState() }
    val interestsTracker = remember { InterestsReturnTracker() }
    val settingsSection = settingsNav.initialSection
    var typewriterDraft by remember { mutableStateOf("") }
    var typewriterSessionSaved by remember { mutableStateOf(false) }
    LaunchedEffect(trayOpenRequest) {
        if (trayOpenRequest > 0) {
            if (screen == MatutineScreen.Typewriter) {
                viewModel.escapeTypewriter(typewriterDraft) { screen = MatutineScreen.Edition }
            } else {
                settingsNav.clearInitialSection()
                interestsTracker.clearOnLeaveSettings()
                screen = MatutineScreen.Edition
            }
        }
    }
    LaunchedEffect(trayGenerateRequest) {
        if (trayGenerateRequest > 0) {
            if (screen == MatutineScreen.Typewriter) {
                viewModel.escapeTypewriter(typewriterDraft) {
                    viewModel.generate()
                    screen = MatutineScreen.Edition
                }
            } else {
                settingsNav.clearInitialSection()
                interestsTracker.clearOnLeaveSettings()
                viewModel.generate()
                screen = MatutineScreen.Edition
            }
        }
    }
    SideEffect {
        windowFlush.saveOpenTypewriter = if (screen == MatutineScreen.Typewriter) {
            { done -> viewModel.saveTypewriter(typewriterDraft) { done() } }
        } else {
            null
        }
    }
    val calendarPermissionOff = rememberCalendarPermissionOff()
    val ready = viewModel.state as? EditionUiState.Ready
    val paperSettings = showsAndroidPaperCustomization()
    val themePicker = showsThemePicker()
    val settingsVisibility = phoneSettingsVisibility(serverLink != null)
    val goBack: () -> Unit = {
        when (val current = screen) {
            MatutineScreen.Settings -> {
                settingsNav.clearInitialSection()
                interestsTracker.clearOnLeaveSettings()
            }
            is MatutineScreen.Interests -> {
                if (current.returnToSettings) {
                    interestsTracker.onReturnToSettings(viewModel.topics, viewModel.dayLines)
                }
            }
            MatutineScreen.Edition, MatutineScreen.Typewriter -> Unit
        }
        screen.backTarget()?.let { screen = it }
    }
    PlatformBackHandler(enabled = screen.backTarget() != null, onBack = goBack)
    MatutineTheme(ThemeMode.fromId(viewModel.editionTheme)) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val current = screen) {
                MatutineScreen.Settings -> SettingsScreen(
                    feedUrl = viewModel.feedUrl,
                    onFeedUrlChange = viewModel::updateFeedUrl,
                    feedError = viewModel.feedFieldError,
                    onSaveFeed = viewModel::saveFeed,
                    calendarUrl = viewModel.calendarUrl,
                    onCalendarUrlChange = viewModel::updateCalendarUrl,
                    calendarError = viewModel.calendarFieldError,
                    onSaveCalendar = viewModel::saveCalendar,
                    calDavUrl = viewModel.calDavUrl,
                    onCalDavUrlChange = viewModel::updateCalDavUrl,
                    calDavUsername = viewModel.calDavUsername,
                    onCalDavUsernameChange = viewModel::updateCalDavUsername,
                    calDavPassword = viewModel.calDavPassword,
                    onCalDavPasswordChange = viewModel::updateCalDavPassword,
                    calDavError = viewModel.calDavFieldError,
                    onSaveCalDav = viewModel::saveCalDav,
                    geminiKey = viewModel.geminiKey,
                    onGeminiKeyChange = viewModel::updateGeminiKey,
                    onSaveGeminiKey = viewModel::saveGeminiKey,
                    onOpenInterests = { screen = interestsTracker.openFromSettings(viewModel.topics, viewModel.dayLines) },
                    onGenerate = {
                        settingsNav.clearInitialSection()
                        interestsTracker.clearOnLeaveSettings()
                        viewModel.generate()
                        screen = MatutineScreen.Edition
                    },
                    onBack = goBack,
                    notificationTime = if (showsNotificationTimeRow()) viewModel.notificationTime else null,
                    onNotificationTimeChange = if (showsNotificationTimeRow()) viewModel::updateNotificationTime else null,
                    notificationTimeError = if (showsNotificationTimeRow()) viewModel.notificationTimeError else null,
                    onSaveNotificationTime = if (showsNotificationTimeRow()) viewModel::saveNotificationTime else null,
                    notificationBody = if (paperSettings) viewModel.notificationBody else null,
                    onNotificationBodyChange = if (paperSettings) viewModel::updateNotificationBody else null,
                    onSaveNotificationBody = if (paperSettings) viewModel::saveNotificationBody else null,
                    editionThemeId = if (themePicker) viewModel.editionTheme else null,
                    onEditionThemeSelect = if (themePicker) viewModel::saveEditionTheme else null,
                    editionLayoutId = if (paperSettings) viewModel.editionLayout else null,
                    onEditionLayoutSelect = if (paperSettings) viewModel::saveEditionLayout else null,
                    showThemePicker = themePicker,
                    initialSection = settingsSection,
                    onInitialSectionHandled = settingsNav::clearInitialSection,
                    feedUrls = viewModel.feedUrls,
                    feedEntries = viewModel.feedEntries,
                    addingFeed = viewModel.addingFeed,
                    newFeedUrls = viewModel.newFeedUrls,
                    onAddFeed = viewModel::addFeed,
                    onRemoveFeed = viewModel::removeFeed,
                    onRestoreFeed = viewModel::restoreFeed,
                    onFeedNameChange = viewModel::updateFeedName,
                    onFeedWeightChange = viewModel::updateFeedWeight,
                    onFeedOnChange = viewModel::updateFeedOn,
                    onRetryFeed = viewModel::retryFeed,
                    sourcesEdition = viewModel.currentEdition(),
                    calendarUrls = viewModel.calendarUrls,
                    calendarEntries = viewModel.calendarEntries,
                    addingCalendar = viewModel.addingCalendar,
                    newCalendarUrls = viewModel.newCalendarUrls,
                    onAddCalendar = viewModel::addCalendar,
                    onRemoveCalendar = viewModel::removeCalendar,
                    onRestoreCalendar = viewModel::restoreCalendar,
                    onCalendarNameChange = viewModel::updateCalendarName,
                    onCalendarWeightChange = viewModel::updateCalendarWeight,
                    onCalendarOnChange = viewModel::updateCalendarOn,
                    onClearCalDav = viewModel::clearCalDavAccount,
                    onRestoreCalDav = viewModel::restoreCalDavAccount,
                    savedCalDavUrl = viewModel.savedCalDavUrl,
                    onCancelCalDav = viewModel::cancelCalDav,
                    sourcesSaveCount = viewModel.sourcesSaveCount,
                    showPhoneCalendar = writesDeviceCalendarSnapshot(),
                    calendarPermissionOff = calendarPermissionOff,
                    onOpenCalendarPermission = ::openCalendarPermissionSettings,
                    topics = viewModel.topics,
                    interestsSaved = interestsTracker.showSavedOnSettings,
                    interestsSaveCount = interestsTracker.savedEventCount,
                    showServerLink = showsServerLinkSettings(),
                    serverBaseUrl = serverBaseUrl,
                    onServerBaseUrlChange = {
                        serverAddressError = null
                        serverBaseUrl = it
                    },
                    serverToken = serverToken,
                    onServerTokenChange = { serverToken = it },
                    serverAddressError = serverAddressError,
                    onSaveServer = {
                        val normalized = normalizeServerBaseUrl(serverBaseUrl)
                        if (normalized == null) {
                            serverAddressError = SERVER_ADDRESS_NEEDS_HTTP
                        } else {
                            writeDeviceServerLink(dataRoot, ServerLink(baseUrl = normalized, token = serverToken))
                            serverAddressError = null
                            serverRevision += 1
                        }
                    },
                    onForgetServer = if (settingsVisibility.offerForgetServer) {
                        {
                            clearDeviceServerLink(dataRoot)
                            serverAddressError = null
                            serverRevision += 1
                        }
                    } else {
                        null
                    },
                    showSources = settingsVisibility.showSources,
                    showGeminiKey = settingsVisibility.showGeminiKey,
                    showInterests = settingsVisibility.showInterests,
                )
                is MatutineScreen.Interests -> InterestsScreen(
                    topics = viewModel.topics,
                    onSave = { topics ->
                        if (viewModel.saveTopics(topics)) {
                            screen = if (current.returnToSettings) {
                                interestsTracker.onReturnToSettings(viewModel.topics, viewModel.dayLines)
                                MatutineScreen.Settings
                            } else {
                                MatutineScreen.Edition
                            }
                        }
                    },
                    onBack = goBack,
                    onSaveDraft = { topics -> viewModel.saveTopics(topics) },
                    themeMode = ThemeMode.fromId(viewModel.editionTheme),
                    onSelectTheme = { viewModel.saveEditionTheme(it.id) },
                    onGenerate = {
                        settingsNav.clearInitialSection()
                        interestsTracker.clearOnLeaveSettings()
                        viewModel.generate()
                        screen = MatutineScreen.Edition
                    },
                    previewStories = ready?.edition?.stories.orEmpty(),
                    dayLines = viewModel.dayLines,
                    onSaveWithDayLines = { topics, dayLines ->
                        if (viewModel.saveTopics(topics, dayLines)) {
                            screen = if (current.returnToSettings) {
                                interestsTracker.onReturnToSettings(viewModel.topics, viewModel.dayLines)
                                MatutineScreen.Settings
                            } else {
                                interestsTracker.clearOnLeaveSettings()
                                MatutineScreen.Edition
                            }
                        }
                    },
                    onSaveDraftWithDayLines = { topics, dayLines ->
                        viewModel.saveTopics(topics, dayLines)
                    },
                )
                MatutineScreen.Edition -> EditionScreen(
                    state = viewModel.state,
                    onRetrySample = viewModel::retrySample,
                    onOpenSettings = { screen = settingsNav.openSettings() },
                    onOpenSources = { screen = settingsNav.openSources() },
                    showNoTopicLine = serverLink == null && ready?.let {
                        showsNoTopicLine(it.edition.isSample, viewModel.topics)
                    } == true,
                    onOpenInterests = { screen = MatutineScreen.Interests(returnToSettings = false) },
                    menuShowsInterests = serverLink == null,
                    onToggleTask = viewModel::toggleTask,
                    onAddTask = viewModel::addTask,
                    calendarPermissionOff = ready?.let {
                        showsCalendarPermissionOff(it.edition.isSample, calendarPermissionOff)
                    } == true,
                    onOpenCalendarPermission = ::openCalendarPermissionSettings,
                    editionLayoutId = viewModel.editionLayout,
                    sameDayExtras = ready?.sameDayExtras.orEmpty(),
                    onNewEditionNow = viewModel::newEditionNow,
                    themeMode = ThemeMode.fromId(viewModel.editionTheme),
                    onSelectTheme = { viewModel.saveEditionTheme(it.id) },
                    onOpenExtra = viewModel::openExtra,
                    onOpenMorning = viewModel::openMorning,
                    onOpenTypewriter = if (showsTypewriter() && ready != null) {
                        {
                            typewriterDraft = viewModel.openTypewriter()
                            typewriterSessionSaved = false
                            screen = MatutineScreen.Typewriter
                        }
                    } else {
                        null
                    },
                )
                MatutineScreen.Typewriter -> typewriter(
                    TypewriterPane(
                        text = typewriterDraft,
                        saved = typewriterSessionSaved,
                        error = viewModel.typewriterError,
                        onTextChange = {
                            typewriterSessionSaved = false
                            typewriterDraft = it
                        },
                        onPause = { text ->
                            typewriterSessionSaved = false
                            viewModel.saveTypewriter(text) { ok ->
                                if (ok && typewriterDraft == text) typewriterSessionSaved = true
                            }
                        },
                        onDiscard = {
                            typewriterSessionSaved = false
                            var target: String? = null
                            val restored = viewModel.discardTypewriter { saved ->
                                if (saved && (target == null || typewriterDraft == target)) {
                                    typewriterSessionSaved = true
                                }
                            }
                            target = restored
                            typewriterDraft = restored
                        },
                        onEscape = { viewModel.escapeTypewriter(typewriterDraft) { screen = MatutineScreen.Edition } },
                        canDiscard = viewModel.canDiscardTypewriter(typewriterDraft),
                        onSaveNow = {
                            val text = typewriterDraft
                            typewriterSessionSaved = false
                            viewModel.saveTypewriter(text) { ok ->
                                if (ok && typewriterDraft == text) typewriterSessionSaved = true
                            }
                        },
                        ranks = ready?.edition?.stories?.map { it.rank }.orEmpty(),
                    ),
                )
            }
        }
    }
}

@Composable
private fun rememberCalendarPermissionOff(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var off by remember { mutableStateOf(calendarPermissionIsOff()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) off = calendarPermissionIsOff()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return off
}

@Composable
@Preview
fun MatutineAppPreview() {
    MatutineApp(dataRoot = ".")
}
