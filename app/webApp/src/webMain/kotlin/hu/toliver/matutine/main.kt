package hu.toliver.matutine

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.ComposeViewport
import hu.toliver.matutine.admin.AdminScreen
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.EditionScreen
import hu.toliver.matutine.edition.LightEditHooks
import hu.toliver.matutine.edition.EditionUiState
import hu.toliver.matutine.edition.decodeEdition
import hu.toliver.matutine.edition.decodeReaderSettings
import hu.toliver.matutine.edition.webPaperGate
import hu.toliver.matutine.settings.InterestsScreen
import hu.toliver.matutine.ui.components.EmptyKind
import hu.toliver.matutine.ui.components.EmptyStateView
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import matutine.app.shared.generated.resources.Res
import matutine.app.shared.generated.resources.newsreader_medium
import matutine.app.shared.generated.resources.newsreader_semibold
import matutine.app.shared.generated.resources.schibsted_grotesk_medium
import matutine.app.shared.generated.resources.schibsted_grotesk_regular
import matutine.app.shared.generated.resources.schibsted_grotesk_semibold
import matutine.app.shared.generated.resources.source_serif4_regular
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.preloadFont

private sealed interface WebPaperScreen {
    data object Edition : WebPaperScreen
    data object Admin : WebPaperScreen
    data object Interests : WebPaperScreen
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val tokenFromDom = consumeMatutineBootstrap()?.token
    val tokenFromSession = readStoredBearerToken()
    val initialToken = tokenFromDom ?: tokenFromSession.orEmpty()
    val initialEditionJson = consumeBootstrapEditionJson()
    ComposeViewport {
        WhenFontsAreLoaded {
            ServerPaperApp(initialToken = initialToken, initialEditionJson = initialEditionJson)
        }
    }
}

/**
 * Holds the first Compose frame until the six font files of `MatutineFonts` have loaded, so the
 * paper opens in its own type and never reflows from a fallback face. On the web `Font(...)`
 * returns a placeholder until the bytes arrive. These calls start the same loads, with the same
 * weights `MatutineFonts` registers, so its `Font(...)` calls then find the bytes in the cache.
 * Until then nothing is drawn: the page behind the canvas is already on `--bg`.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun WhenFontsAreLoaded(content: @Composable () -> Unit) {
    val fonts = listOf(
        preloadFont(Res.font.newsreader_medium, FontWeight.Medium),
        preloadFont(Res.font.newsreader_semibold, FontWeight.SemiBold),
        preloadFont(Res.font.source_serif4_regular, FontWeight.Normal),
        preloadFont(Res.font.schibsted_grotesk_regular, FontWeight.Normal),
        preloadFont(Res.font.schibsted_grotesk_medium, FontWeight.Medium),
        preloadFont(Res.font.schibsted_grotesk_semibold, FontWeight.SemiBold),
    )
    if (fonts.all { it.value != null }) content()
}

@Composable
fun ServerPaperApp(
    initialToken: String = "",
    initialEditionJson: String? = null,
) {
    var typedToken by remember { mutableStateOf(initialToken) }
    var edition by remember { mutableStateOf<Edition?>(null) }
    var webEdition by remember { mutableStateOf<WebEditionModel?>(null) }
    var gateSubmitRequest by remember { mutableIntStateOf(0) }
    var screen by remember { mutableStateOf<WebPaperScreen>(WebPaperScreen.Edition) }
    val scope = rememberCoroutineScope()
    val admin = remember(typedToken) { ServerAdminModel(typedToken) }
    var adminTopics by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(initialToken, initialEditionJson) {
        if (initialEditionJson != null && initialToken.isNotBlank()) {
            val decoded = decodeEdition(initialEditionJson)
            typedToken = initialToken
            edition = decoded
            webEdition = WebEditionModel(initialToken, decoded, scope)
            return@LaunchedEffect
        }
        if (initialToken.isBlank() || edition != null) return@LaunchedEffect
        gateSubmitRequest = 1
    }
    LaunchedEffect(edition, typedToken) {
        if (edition != null && typedToken.isNotBlank()) {
            val response = apiGet("/settings", typedToken)
            if (response.status == 200) {
                adminTopics = decodeReaderSettings(response.body).topics
            }
        }
    }
    LaunchedEffect(screen) {
        if (screen == WebPaperScreen.Admin) {
            admin.load()
            adminTopics = admin.topics
        }
    }
    LaunchedEffect(gateSubmitRequest) {
        if (gateSubmitRequest == 0) return@LaunchedEffect
        val submittedToken = typedToken
        if (submittedToken.isBlank()) return@LaunchedEffect
        val decision = try {
            val response = fetchCurrentEdition(submittedToken)
            val gate = webPaperGate(submittedToken, response.status)
            typedToken = gate.typedToken
            if (gate.showEdition) decodeEdition(response.body) else null
        } catch (_: Throwable) {
            null
        }
        if (decision != null) {
            edition = decision
            webEdition = WebEditionModel(typedToken, decision, scope)
        }
    }
    MatutineTheme(ThemeMode.System) {
        Box(modifier = Modifier.fillMaxSize()) {
            val paperModel = webEdition
            val paper = paperModel?.edition ?: edition
            if (paper == null || paperModel == null) {
                OpeningPaperChrome()
            } else {
                val generateFromAdmin: () -> Unit = {
                    if (!admin.generating) {
                        scope.launch {
                            val next = admin.generateEdition()
                            if (next != null) {
                                edition = next
                                paperModel.replaceEdition(next)
                                adminTopics = admin.topics
                                screen = WebPaperScreen.Edition
                            }
                        }
                    }
                }
                when (screen) {
                    WebPaperScreen.Edition -> EditionScreen(
                        state = EditionUiState.Ready(paper),
                        onRetrySample = {},
                        onOpenSettings = {},
                        showNoTopicLine = !paper.isSample && adminTopics.isEmpty(),
                        onOpenInterests = {},
                        onToggleTask = paperModel::toggleTask,
                        onAddTask = paperModel::addTask,
                        readOnly = true,
                        tasksReadOnly = false,
                        onOpenAdmin = { screen = WebPaperScreen.Admin },
                        lightEdit = LightEditHooks(
                            saved = paperModel.lightEditSaved,
                            error = paperModel.lightEditError,
                            resetKey = paperModel.lightEditResetKey,
                            onCommit = paperModel::commit,
                            onDiscard = paperModel::discardLightEdit,
                        ),
                    )
                    WebPaperScreen.Admin -> AdminScreen(
                        feedUrls = admin.feedUrls,
                        feedEntries = admin.feedEntries,
                        onFeedUrlChange = admin::updateFeedUrl,
                        onFeedNameChange = admin::updateFeedName,
                        onFeedWeightChange = admin::updateFeedWeight,
                        onFeedOnChange = admin::updateFeedOn,
                        onRetryFeed = { index -> scope.launch { admin.retryFeed(index) } },
                        sourcesEdition = edition,
                        feedError = admin.feedFieldError,
                        onSaveFeed = { scope.launch { admin.saveFeed() } },
                        onAddFeed = admin::addFeed,
                        onRemoveFeed = { index -> scope.launch { admin.removeFeed(index) } },
                        calendarUrl = admin.calendarUrl,
                        onCalendarUrlChange = admin::updateCalendarUrl,
                        calendarError = admin.calendarFieldError,
                        onSaveCalendar = { scope.launch { admin.saveCalendar() } },
                        calDavUrl = admin.calDavUrl,
                        onCalDavUrlChange = admin::updateCalDavUrl,
                        calDavUsername = admin.calDavUsername,
                        onCalDavUsernameChange = admin::updateCalDavUsername,
                        calDavPassword = admin.calDavPassword,
                        onCalDavPasswordChange = admin::updateCalDavPassword,
                        calDavError = admin.calDavFieldError,
                        onSaveCalDav = { scope.launch { admin.saveCalDav() } },
                        generationTime = admin.generationTime,
                        onGenerationTimeChange = admin::updateGenerationTime,
                        generationTimeError = admin.generationTimeError,
                        onSaveGenerationTime = { scope.launch { admin.saveGenerationTime() } },
                        timezone = admin.timezone,
                        onTimezoneChange = admin::updateTimezone,
                        onSaveTimezone = { scope.launch { admin.saveTimezone() } },
                        aiProvider = admin.aiProvider,
                        geminiKey = admin.geminiKey,
                        onGeminiKeyChange = admin::updateGeminiKey,
                        onSaveGeminiKey = { scope.launch { admin.saveGeminiKey() } },
                        sharedToken = admin.sharedToken,
                        onSharedTokenChange = admin::updateSharedToken,
                        onSaveSharedToken = { scope.launch { admin.saveSharedToken() } },
                        onOpenInterests = { screen = WebPaperScreen.Interests },
                        generating = admin.generating,
                        onGenerate = generateFromAdmin,
                        onBack = { screen = WebPaperScreen.Edition },
                        topics = admin.topics,
                        loading = admin.loading,
                    )
                    WebPaperScreen.Interests -> InterestsScreen(
                        topics = admin.topics,
                        onSave = { topics ->
                            scope.launch {
                                if (admin.saveTopics(topics)) {
                                    adminTopics = admin.topics
                                    screen = WebPaperScreen.Admin
                                }
                            }
                        },
                        onBack = { screen = WebPaperScreen.Admin },
                        onSaveDraft = { topics ->
                            val ok = admin.saveTopics(topics)
                            if (ok) adminTopics = admin.topics
                            ok
                        },
                        onGenerate = generateFromAdmin,
                        previewStories = paper.stories,
                        dayLines = admin.dayLines,
                        onSaveWithDayLines = { topics, dayLines ->
                            scope.launch {
                                if (admin.saveTopics(topics, dayLines)) {
                                    adminTopics = admin.topics
                                    screen = WebPaperScreen.Admin
                                }
                            }
                        },
                        onSaveDraftWithDayLines = { topics, dayLines ->
                            val ok = admin.saveTopics(topics, dayLines)
                            if (ok) adminTopics = admin.topics
                            ok
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun OpeningPaperChrome() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatutineTheme.colors.bg),
    ) {
        if (readStoredBearerToken().isNullOrBlank()) {
            EmptyStateView(
                message = "Reload this page to enter a token.",
                kind = EmptyKind.Full,
            )
        }
    }
}
