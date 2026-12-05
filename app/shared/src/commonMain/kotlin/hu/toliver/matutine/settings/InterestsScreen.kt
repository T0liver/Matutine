package hu.toliver.matutine.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.edition.EditionCopy
import hu.toliver.matutine.edition.EditionStory
import hu.toliver.matutine.edition.EditionTranscript
import hu.toliver.matutine.edition.topicMatches
import hu.toliver.matutine.edition.topicsFromInterests
import hu.toliver.matutine.ui.components.AddField
import hu.toliver.matutine.ui.components.AppIconButton
import hu.toliver.matutine.ui.components.AppTextField
import hu.toliver.matutine.ui.components.DataCard
import hu.toliver.matutine.ui.components.EmptyStateInlineIconSize
import hu.toliver.matutine.ui.components.GroupHeader
import hu.toliver.matutine.ui.components.Hairline
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.PrimaryButton
import hu.toliver.matutine.ui.components.RemovableChip
import hu.toliver.matutine.ui.components.SavedIndicator
import hu.toliver.matutine.ui.components.SecondaryButton
import hu.toliver.matutine.ui.components.SubHeader
import hu.toliver.matutine.ui.components.ToggleChip
import hu.toliver.matutine.ui.components.shell.AdaptiveAppShell
import hu.toliver.matutine.ui.components.shell.AppBar
import hu.toliver.matutine.ui.components.shell.BarStart
import hu.toliver.matutine.ui.components.shell.Command
import hu.toliver.matutine.ui.components.shell.CommandField
import hu.toliver.matutine.ui.components.shell.CommandSource
import hu.toliver.matutine.ui.components.shell.FooterBar
import hu.toliver.matutine.ui.components.shell.KeyBinding
import hu.toliver.matutine.ui.components.shell.LocalTextFocus
import hu.toliver.matutine.ui.components.shell.PlatformBackHandler
import hu.toliver.matutine.ui.components.shell.commandSourceOf
import hu.toliver.matutine.ui.components.shell.queryWords
import hu.toliver.matutine.ui.components.shell.stickyInScroll
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.ThemeMode
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.readingMeasure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal val InterestChoices: List<String> = listOf(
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

internal const val ADD_ANOTHER = "Add another"
internal const val SAVE_TOPICS = "Save"

private const val INTERESTS_TITLE = "Interests"
private const val BACK_LABEL = "Back"
private const val ADD_OWN_TOPIC_LABEL = "Add your own topic"
private const val DAY_LINES_HELP = "Each line counts like a topic until you remove it."
private const val REMOVE_LINE_DESCRIPTION = "Remove this line"
private const val TOPICS_APPLY_NOTE = "Topics apply from the next edition."

private const val ADD_TOPIC_PREFIX = "Add topic: "
private const val REMOVE_TOPIC_PREFIX = "Remove topic: "
private const val ADD_OWN_TOPIC_PREFIX = "Add a topic: "
private const val OPEN_QUOTE = "“"
private const val CLOSE_QUOTE = "”"
private const val DYNAMIC_COMMAND_MIN_QUERY = 2
private const val DYNAMIC_CHOICE_COMMAND_LIMIT = 3

private const val THEME_DARK_LABEL = "Theme: Dark"
private const val THEME_LIGHT_LABEL = "Theme: Light"
private const val THEME_SYSTEM_LABEL = "Theme: Follow system"
private const val GENERATE_TODAYS_EDITION = "Generate today's edition"

private const val PREVIEW_HEADING = "With these topics"
private const val PREVIEW_NO_TOPICS =
    "Pick a topic to see which of today’s stories the next edition would lead with."
private const val PREVIEW_NONE_MATCH = "None of today’s stories match these topics."
private const val PREVIEW_LEAD_LABEL = "The next edition would lead with"
private const val PREVIEW_THEN_LABEL = "Then"
private const val PREVIEW_MATCHES_PREFIX = "Matches "
private const val PREVIEW_NO_STORY_MATCHES_PREFIX = "No story today matches "
private const val PREVIEW_THEN_LIMIT = 3

/** The form is 640dp wide at Medium and Expanded (8 * 80dp). */
private val InterestsFormMaxWidth: Dp = Space.s20 * 8

/** The preview side column is 320dp wide at Expanded (4 * 80dp). */
private val InterestsPreviewWidth: Dp = Space.s20 * 4

/** Form and preview sit 64dp apart at Expanded (spec section 4.3). */
private val InterestsPreviewGap: Dp = Space.s16

/** The preview column stays 16dp below the bar while the form scrolls. */
private val InterestsPreviewStickyInset: Dp = Space.s4

/** Day lines save 600ms after typing stops, or immediately on blur / Done (spec section 4.3). */
internal val DAY_LINE_DEBOUNCE_MILLIS: Long = MatutineMotion.standard.durationMillis * 3L

private val EscapeShortcut = KeyShortcut(key = Key.Escape, label = "Esc")
private val GenerateShortcut = KeyShortcut(key = Key.Enter, ctrl = true, label = "Ctrl Enter")

internal enum class InterestQuestion { Topics, DayLines }

private data class DayLineEntry(val id: Int, val text: String)

internal data class InterestDraft(
    val selected: List<String>,
    val freeLine: String,
    val dayLines: List<String>,
)

@Stable
internal class InterestsDraftController(initialPersistedTopics: List<String>) {
    var lastPersistedTopics by mutableStateOf(initialPersistedTopics)
    var pendingDayLineSave by mutableStateOf(false)
        private set

    var showSavedQ1 by mutableStateOf(false)
        private set
    var savedCountQ1 by mutableIntStateOf(0)
        private set
    var errorQ1 by mutableStateOf<String?>(null)
        private set

    var showSavedQ2 by mutableStateOf(false)
        private set
    var savedCountQ2 by mutableIntStateOf(0)
        private set
    var errorQ2 by mutableStateOf<String?>(null)
        private set

    val saveMutex = Mutex()
    private var lastAttemptSucceeded: Boolean = true

    fun markDayLinePending() {
        pendingDayLineSave = true
    }

    fun shouldReturnImmediatelyOnBack(hasDraftSaver: Boolean): Boolean =
        !hasDraftSaver || (!pendingDayLineSave && !saveMutex.isLocked)

    suspend fun save(
        question: InterestQuestion,
        currentTopics: () -> List<String>,
        saver: suspend (List<String>) -> Boolean,
    ): Boolean = saveMutex.withLock {
        saveLocked(question, currentTopics, saver)
    }

    suspend fun flushOnBack(
        currentTopics: () -> List<String>,
        saver: suspend (List<String>) -> Boolean,
    ): Boolean = saveMutex.withLock {
        if (pendingDayLineSave) {
            saveLocked(InterestQuestion.DayLines, currentTopics, saver)
        } else {
            val ok = lastAttemptSucceeded
            // Once Back has surfaced an in-flight failure on screen, a subsequent Back press leaves.
            lastAttemptSucceeded = true
            ok
        }
    }

    private suspend fun saveLocked(
        question: InterestQuestion,
        currentTopics: () -> List<String>,
        saver: suspend (List<String>) -> Boolean,
    ): Boolean {
        if (question == InterestQuestion.DayLines) {
            pendingDayLineSave = false
        }
        val target = currentTopics()
        val hasQuestionError = when (question) {
            InterestQuestion.Topics -> errorQ1 != null
            InterestQuestion.DayLines -> errorQ2 != null
        }
        if (target == lastPersistedTopics && !hasQuestionError) {
            lastAttemptSucceeded = true
            return true
        }
        val ok = try {
            saver(target)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }
        lastAttemptSucceeded = ok
        if (ok) {
            lastPersistedTopics = target
            errorQ1 = null
            errorQ2 = null
            when (question) {
                InterestQuestion.Topics -> {
                    savedCountQ1 += 1
                    showSavedQ1 = true
                }
                InterestQuestion.DayLines -> {
                    savedCountQ2 += 1
                    showSavedQ2 = true
                }
            }
        } else {
            when (question) {
                InterestQuestion.Topics -> {
                    showSavedQ1 = false
                    errorQ1 = EditionTranscript.SAVE_FAILED
                }
                InterestQuestion.DayLines -> {
                    showSavedQ2 = false
                    errorQ2 = EditionTranscript.SAVE_FAILED
                }
            }
        }
        return ok
    }
}

internal fun draftFromTopics(topics: List<String>): InterestDraft {
    val known = InterestChoices.toSet()
    val selected = mutableListOf<String>()
    val custom = mutableListOf<String>()
    topics.forEach { topic ->
        if (topic in known && topic !in selected) selected += topic
        else custom += topic
    }
    val dayLines = custom.drop(1)
    return InterestDraft(
        selected = selected,
        freeLine = custom.firstOrNull().orEmpty(),
        dayLines = dayLines.ifEmpty { listOf("") },
    )
}

internal fun dayLineSemanticLabel(index: Int): String = "Day line ${index + 1}"

internal fun removableTopicDescription(topic: String): String = "Remove $topic"

internal data class PreviewStoryMatch(
    val story: EditionStory,
    val matches: List<String>,
)

internal data class InterestsPreview(
    val hasTopics: Boolean,
    val lead: PreviewStoryMatch? = null,
    val then: List<PreviewStoryMatch> = emptyList(),
    val unmatchedTopics: List<String> = emptyList(),
)

internal fun buildInterestsPreview(
    topics: List<String>,
    stories: List<EditionStory>,
): InterestsPreview {
    val activeTopics = topics.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (activeTopics.isEmpty()) {
        return InterestsPreview(hasTopics = false)
    }
    val matched = stories.withIndex()
        .mapNotNull { (index, story) ->
            val hits = topicMatches(story.headline, story.deck, activeTopics)
            if (hits.isEmpty()) null else index to PreviewStoryMatch(story, hits)
        }
        .sortedWith(
            compareByDescending<Pair<Int, PreviewStoryMatch>> { it.second.matches.size }
                .thenBy { it.first },
        )
        .map { it.second }
    val matchedTopics = matched.flatMap { it.matches }.toSet()
    val unmatched = activeTopics.filterNot { it in matchedTopics }
    return InterestsPreview(
        hasTopics = true,
        lead = matched.firstOrNull(),
        then = matched.drop(1).take(PREVIEW_THEN_LIMIT),
        unmatchedTopics = unmatched,
    )
}

internal fun previewMatchesText(matches: List<String>): String =
    PREVIEW_MATCHES_PREFIX + matches.joinToString(", ") { "$OPEN_QUOTE$it$CLOSE_QUOTE" }

internal fun previewUnmatchedText(unmatched: List<String>): String =
    PREVIEW_NO_STORY_MATCHES_PREFIX + unmatched.joinToString(", ") { "$OPEN_QUOTE$it$CLOSE_QUOTE" } + "."

internal fun interestsKeyBindings(
    onBack: () -> Unit,
    onGenerate: (() -> Unit)? = null,
): List<KeyBinding> = buildList {
    if (onGenerate != null) {
        add(KeyBinding(GenerateShortcut, GENERATE_TODAYS_EDITION, run = onGenerate))
    }
    add(KeyBinding(EscapeShortcut, BACK_LABEL, run = onBack))
}

internal fun interestsCommandSource(
    selected: List<String>,
    freeLine: String,
    onBack: () -> Unit,
    onToggleChoice: (String) -> Unit,
    onAddOwnTopic: (String) -> Unit,
    onRemoveOwnTopic: () -> Unit,
    themeMode: ThemeMode? = null,
    onSelectTheme: ((ThemeMode) -> Unit)? = null,
    onGenerate: (() -> Unit)? = null,
): CommandSource {
    val staticCommands = buildList {
        if (onGenerate != null) {
            add(
                Command(
                    id = "generate",
                    label = GENERATE_TODAYS_EDITION,
                    icon = MatutineIcons.Refresh,
                    shortcut = GenerateShortcut,
                    aliases = "new edition",
                    run = onGenerate,
                ),
            )
        }
        add(Command("back", BACK_LABEL, MatutineIcons.Back, EscapeShortcut, aliases = "return close", run = onBack))
        if (themeMode != null && onSelectTheme != null) {
            listOf(
                Command("theme-dark", THEME_DARK_LABEL, MatutineIcons.Moon, aliases = "night appearance", run = { onSelectTheme(ThemeMode.Dark) }) to ThemeMode.Dark,
                Command("theme-light", THEME_LIGHT_LABEL, MatutineIcons.Sun, aliases = "day appearance", run = { onSelectTheme(ThemeMode.Light) }) to ThemeMode.Light,
                Command("theme-system", THEME_SYSTEM_LABEL, MatutineIcons.Monitor, aliases = "auto appearance", run = { onSelectTheme(ThemeMode.System) }) to ThemeMode.System,
            ).filter { (_, mode) -> mode != themeMode }.forEach { add(it.first) }
        }
    }
    return commandSourceOf(staticCommands) { query ->
        interestsDynamicCommands(
            query = query,
            selected = selected,
            freeLine = freeLine,
            onToggleChoice = onToggleChoice,
            onAddOwnTopic = onAddOwnTopic,
            onRemoveOwnTopic = onRemoveOwnTopic,
        )
    }
}

internal fun interestsDynamicCommands(
    query: String,
    selected: List<String>,
    freeLine: String,
    onToggleChoice: (String) -> Unit,
    onAddOwnTopic: (String) -> Unit,
    onRemoveOwnTopic: () -> Unit,
): List<Command> {
    val trimmed = query.trim()
    if (trimmed.length < DYNAMIC_COMMAND_MIN_QUERY) return emptyList()
    val words = queryWords(trimmed)
    if (words.isEmpty()) return emptyList()
    return buildList {
        val choiceMatches = buildList {
            InterestChoices.forEach { choice ->
                val haystack = choice.lowercase()
                if (words.all { it in haystack }) {
                    if (choice in selected) {
                        add(Command("remove-$choice", REMOVE_TOPIC_PREFIX + choice, MatutineIcons.Close, run = { onToggleChoice(choice) }))
                    } else {
                        add(Command("add-$choice", ADD_TOPIC_PREFIX + choice, MatutineIcons.Plus, run = { onToggleChoice(choice) }))
                    }
                }
            }
            if (freeLine.isNotBlank() && words.all { it in freeLine.lowercase() }) {
                add(Command("remove-own", REMOVE_TOPIC_PREFIX + freeLine, MatutineIcons.Close, run = onRemoveOwnTopic))
            }
        }
        addAll(choiceMatches.take(DYNAMIC_CHOICE_COMMAND_LIMIT))
        val isChoice = InterestChoices.any { it.equals(trimmed, ignoreCase = true) }
        val isOwn = freeLine.isNotBlank() && freeLine.equals(trimmed, ignoreCase = true)
        if (!isChoice && !isOwn) {
            add(Command("add-own-query", "$ADD_OWN_TOPIC_PREFIX$OPEN_QUOTE$trimmed$CLOSE_QUOTE", MatutineIcons.Plus, run = { onAddOwnTopic(trimmed) }))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterestsScreen(
    topics: List<String>,
    onSave: (List<String>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveDraft: (suspend (List<String>) -> Boolean)? = null,
    themeMode: ThemeMode? = null,
    onSelectTheme: ((ThemeMode) -> Unit)? = null,
    onGenerate: (() -> Unit)? = null,
    previewStories: List<EditionStory> = emptyList(),
) {
    val colors = MatutineTheme.colors
    val pointer = LocalInputKind.current == InputKind.Pointer
    val scope = rememberCoroutineScope()

    val initialDraft = remember { draftFromTopics(topics) }
    var hydratedTopics by remember { mutableStateOf(topics) }
    var hasLocalEdits by remember { mutableStateOf(false) }

    var nextDayLineId by remember { mutableIntStateOf(initialDraft.dayLines.size) }
    var selected by remember { mutableStateOf(initialDraft.selected) }
    var freeLine by remember { mutableStateOf(initialDraft.freeLine) }
    var dayLineEntries by remember {
        mutableStateOf(initialDraft.dayLines.mapIndexed { index, text -> DayLineEntry(index, text) })
    }

    val draftController = remember {
        InterestsDraftController(
            initialPersistedTopics = topicsFromInterests(
                selectedChoices = initialDraft.selected,
                freeLine = initialDraft.freeLine,
                dayLines = initialDraft.dayLines,
            ),
        )
    }

    if (!hasLocalEdits && topics != hydratedTopics) {
        val updatedDraft = draftFromTopics(topics)
        hydratedTopics = topics
        selected = updatedDraft.selected
        freeLine = updatedDraft.freeLine
        dayLineEntries = updatedDraft.dayLines.map { line -> DayLineEntry(nextDayLineId++, line) }
        draftController.lastPersistedTopics = topicsFromInterests(
            selectedChoices = updatedDraft.selected,
            freeLine = updatedDraft.freeLine,
            dayLines = updatedDraft.dayLines,
        )
    }

    var dayLineTypingRevision by remember { mutableIntStateOf(0) }
    var pendingFocusDayLineId by remember { mutableStateOf<Int?>(null) }
    var navigationFlushInProgress by remember { mutableStateOf(false) }
    val dayLineFocusRequesters = remember { mutableStateMapOf<Int, FocusRequester>() }

    val draftTopics = topicsFromInterests(
        selectedChoices = selected,
        freeLine = freeLine,
        dayLines = dayLineEntries.map { it.text },
    )
    val currentTopics: () -> List<String> = {
        topicsFromInterests(
            selectedChoices = selected,
            freeLine = freeLine,
            dayLines = dayLineEntries.map { it.text },
        )
    }

    val currentOnSaveDraft by rememberUpdatedState(onSaveDraft)
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnGenerate by rememberUpdatedState(onGenerate)

    val requestSave: (InterestQuestion) -> Unit = { question ->
        val saver = currentOnSaveDraft
        if (saver != null) {
            scope.launch {
                draftController.save(question, currentTopics, saver)
            }
        }
    }

    val flushAndRun: (() -> Unit) -> Unit = { action ->
        val saver = currentOnSaveDraft
        if (draftController.shouldReturnImmediatelyOnBack(hasDraftSaver = saver != null)) {
            action()
        } else if (!navigationFlushInProgress && saver != null) {
            navigationFlushInProgress = true
            scope.launch {
                try {
                    if (draftController.flushOnBack(currentTopics, saver)) {
                        action()
                    }
                } finally {
                    navigationFlushInProgress = false
                }
            }
        }
    }

    val handleBack: () -> Unit = { flushAndRun(currentOnBack) }
    val handleGenerate: (() -> Unit)? = if (onGenerate != null) {
        { flushAndRun { currentOnGenerate?.invoke() } }
    } else {
        null
    }

    PlatformBackHandler(enabled = onSaveDraft != null, onBack = handleBack)

    LaunchedEffect(dayLineTypingRevision) {
        if (dayLineTypingRevision == 0 || currentOnSaveDraft == null) return@LaunchedEffect
        delay(DAY_LINE_DEBOUNCE_MILLIS)
        requestSave(InterestQuestion.DayLines)
    }

    LaunchedEffect(pendingFocusDayLineId, dayLineEntries) {
        val targetId = pendingFocusDayLineId ?: return@LaunchedEffect
        val requester = dayLineFocusRequesters[targetId] ?: return@LaunchedEffect
        withFrameNanos { }
        try {
            requester.requestFocus()
        } catch (_: IllegalStateException) {
            // The field left composition before focus landed.
        }
        pendingFocusDayLineId = null
    }

    val toggleChoice: (String) -> Unit = { choice ->
        hasLocalEdits = true
        selected = if (choice in selected) selected - choice else selected + choice
        requestSave(InterestQuestion.Topics)
    }

    val addOwnTopic: (String) -> Boolean = { raw ->
        val entry = raw.trim()
        if (entry.isEmpty()) {
            false
        } else {
            hasLocalEdits = true
            val knownChoice = InterestChoices.firstOrNull { it.equals(entry, ignoreCase = true) }
            if (knownChoice != null) {
                if (knownChoice !in selected) selected = selected + knownChoice
            } else {
                // One own topic until Story 5.3 stores own topics and day lines apart.
                freeLine = entry
            }
            requestSave(InterestQuestion.Topics)
            true
        }
    }

    val removeOwnTopic: () -> Unit = {
        hasLocalEdits = true
        freeLine = ""
        requestSave(InterestQuestion.Topics)
    }

    val preview = if (previewStories.isNotEmpty()) {
        remember(draftTopics, previewStories) {
            buildInterestsPreview(topics = draftTopics, stories = previewStories)
        }
    } else {
        null
    }

    val keys = if (pointer) interestsKeyBindings(handleBack, handleGenerate) else emptyList()
    val commands = if (pointer) {
        interestsCommandSource(
            selected = selected,
            freeLine = freeLine,
            onBack = handleBack,
            onToggleChoice = toggleChoice,
            onAddOwnTopic = { addOwnTopic(it) },
            onRemoveOwnTopic = removeOwnTopic,
            themeMode = themeMode,
            onSelectTheme = onSelectTheme,
            onGenerate = handleGenerate,
        )
    } else {
        CommandSource.None
    }

    AdaptiveAppShell(
        modifier = modifier,
        commands = commands,
        keys = keys,
        bar = {
            AppBar(
                start = BarStart.Back(
                    title = INTERESTS_TITLE,
                    contentDescription = BACK_LABEL,
                    onBack = handleBack,
                    shortcut = EscapeShortcut.takeIf { pointer },
                ),
                center = if (pointer && commands !== CommandSource.None) {
                    { CommandField(source = commands, keys = keys) }
                } else {
                    null
                },
            )
        },
        footer = {
            FooterBar(
                note = TOPICS_APPLY_NOTE,
                secondary = {
                    SecondaryButton(
                        text = BACK_LABEL,
                        onClick = handleBack,
                        shortcut = EscapeShortcut.takeIf { pointer },
                    )
                },
                primary = {
                    when {
                        handleGenerate != null -> PrimaryButton(
                            text = GENERATE_TODAYS_EDITION,
                            onClick = handleGenerate,
                            shortcut = GenerateShortcut.takeIf { pointer },
                            fillWidth = widthClass == WidthClass.Compact,
                        )
                        onSaveDraft == null -> PrimaryButton(
                            text = SAVE_TOPICS,
                            onClick = { onSave(currentTopics()) },
                            fillWidth = widthClass == WidthClass.Compact,
                        )
                    }
                },
            )
        },
    ) {
        val formContent: @Composable () -> Unit = {
            GroupHeader(
                text = EditionCopy.WHAT_DO_YOU_WANT_TO_READ_ABOUT,
                first = true,
                trailing = {
                    SavedIndicator(
                        visible = draftController.showSavedQ1,
                        eventKey = draftController.savedCountQ1,
                    )
                },
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s2),
                verticalArrangement = Arrangement.spacedBy(Space.s2),
            ) {
                InterestChoices.forEach { choice ->
                    ToggleChip(
                        label = choice,
                        selected = choice in selected,
                        onToggle = { toggleChoice(choice) },
                    )
                }
                if (freeLine.isNotBlank()) {
                    RemovableChip(
                        label = freeLine,
                        onRemove = removeOwnTopic,
                        removeContentDescription = removableTopicDescription(freeLine),
                    )
                }
            }
            Spacer(Modifier.height(Space.s4))
            AddField(
                label = ADD_OWN_TOPIC_LABEL,
                addContentDescription = ADD_OWN_TOPIC_LABEL,
                onAdd = addOwnTopic,
                modifier = Modifier.reportsTextFocusWithin(),
            )
            draftController.errorQ1?.let { message ->
                Spacer(Modifier.height(Space.s2))
                InterestsSaveError(message)
            }

            GroupHeader(
                text = EditionCopy.WHAT_SHOULD_THE_PAGE_NOTICE,
                first = false,
                trailing = {
                    SavedIndicator(
                        visible = draftController.showSavedQ2,
                        eventKey = draftController.savedCountQ2,
                    )
                },
            )
            Text(
                text = DAY_LINES_HELP,
                style = MatutineTheme.type.ui,
                color = colors.ink2,
                modifier = Modifier.readingMeasure(MatutineTheme.type.ui),
            )
            Spacer(Modifier.height(Space.s4))

            dayLineEntries.forEachIndexed { index, entry ->
                if (index > 0) Spacer(Modifier.height(Space.s3))
                key(entry.id) {
                    val requester = remember(entry.id) {
                        dayLineFocusRequesters.getOrPut(entry.id) { FocusRequester() }
                    }
                    DisposableEffect(entry.id) {
                        onDispose {
                            dayLineFocusRequesters.remove(entry.id)
                        }
                    }
                    DayLineRow(
                        value = entry.text,
                        label = dayLineSemanticLabel(index),
                        focusRequester = requester,
                        onValueChange = { updated ->
                            hasLocalEdits = true
                            dayLineEntries = dayLineEntries.map {
                                if (it.id == entry.id) it.copy(text = updated) else it
                            }
                            if (currentOnSaveDraft != null) {
                                draftController.markDayLinePending()
                            }
                            dayLineTypingRevision += 1
                        },
                        onCommit = {
                            if (currentOnSaveDraft != null) requestSave(InterestQuestion.DayLines)
                        },
                        onRemove = {
                            hasLocalEdits = true
                            val hadText = entry.text.isNotBlank()
                            dayLineEntries = if (dayLineEntries.size <= 1) {
                                listOf(entry.copy(text = ""))
                            } else {
                                dayLineEntries.filterNot { it.id == entry.id }
                            }
                            if (currentOnSaveDraft != null && (hadText || draftController.errorQ2 != null)) {
                                draftController.markDayLinePending()
                                requestSave(InterestQuestion.DayLines)
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(Space.s4))
            SecondaryButton(
                text = ADD_ANOTHER,
                onClick = {
                    hasLocalEdits = true
                    val newId = nextDayLineId++
                    dayLineEntries = dayLineEntries + DayLineEntry(id = newId, text = "")
                    pendingFocusDayLineId = newId
                },
                icon = MatutineIcons.Plus,
            )
            draftController.errorQ2?.let { message ->
                Spacer(Modifier.height(Space.s2))
                InterestsSaveError(message)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Space.s6),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (preview != null && widthClass == WidthClass.Expanded) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(InterestsPreviewGap),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .widthIn(max = InterestsFormMaxWidth)
                            .fillMaxWidth(),
                    ) {
                        formContent()
                    }
                    InterestsPreviewCard(
                        preview = preview,
                        modifier = Modifier
                            .width(InterestsPreviewWidth)
                            .stickyInScroll(scrollState, InterestsPreviewStickyInset),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = InterestsFormMaxWidth)
                        .fillMaxWidth(),
                ) {
                    formContent()
                    if (preview != null) {
                        Spacer(Modifier.height(Space.s8))
                        InterestsPreviewCard(
                            preview = preview,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InterestsPreviewCard(
    preview: InterestsPreview,
    modifier: Modifier = Modifier,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    DataCard(modifier = modifier) {
        SubHeader(PREVIEW_HEADING)
        if (!preview.hasTopics) {
            Text(
                text = PREVIEW_NO_TOPICS,
                style = type.ui,
                color = colors.ink2,
                modifier = Modifier.readingMeasure(type.ui),
            )
        } else {
            val lead = preview.lead
            if (lead == null) {
                Text(
                    text = PREVIEW_NONE_MATCH,
                    style = type.ui,
                    color = colors.ink2,
                    modifier = Modifier.readingMeasure(type.ui),
                )
            } else {
                Text(
                    text = PREVIEW_LEAD_LABEL,
                    style = type.ui,
                    color = colors.ink2,
                    modifier = Modifier.readingMeasure(type.ui),
                )
                Column(verticalArrangement = Arrangement.spacedBy(Space.s1)) {
                    Text(
                        text = lead.story.headline,
                        style = type.note,
                        color = colors.ink,
                    )
                    Text(
                        text = previewMatchesText(lead.matches),
                        style = type.meta,
                        color = colors.ink2,
                    )
                }
                if (preview.then.isNotEmpty()) {
                    Text(
                        text = PREVIEW_THEN_LABEL,
                        style = type.ui,
                        color = colors.ink2,
                        modifier = Modifier.readingMeasure(type.ui),
                    )
                    preview.then.forEach { item ->
                        Hairline()
                        Column(verticalArrangement = Arrangement.spacedBy(Space.s1)) {
                            Text(
                                text = item.story.headline,
                                style = type.note,
                                color = colors.ink,
                            )
                            Text(
                                text = previewMatchesText(item.matches),
                                style = type.meta,
                                color = colors.ink2,
                            )
                        }
                    }
                }
            }
            if (preview.unmatchedTopics.isNotEmpty()) {
                Hairline()
                Text(
                    text = previewUnmatchedText(preview.unmatchedTopics),
                    style = type.ui,
                    color = colors.ink2,
                    modifier = Modifier.readingMeasure(type.ui),
                )
            }
        }
    }
}

@Composable
private fun DayLineRow(
    value: String,
    label: String,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onCommit: () -> Unit,
    onRemove: () -> Unit,
) {
    var hadFocus by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            showLabel = false,
            onDone = onCommit,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .reportsTextFocusWithin()
                .onFocusChanged {
                    if (hadFocus && !it.hasFocus) onCommit()
                    hadFocus = it.hasFocus
                },
        )
        AppIconButton(
            icon = MatutineIcons.Close,
            contentDescription = REMOVE_LINE_DESCRIPTION,
            onClick = onRemove,
        )
    }
}

@Composable
private fun InterestsSaveError(message: String) {
    val colors = MatutineTheme.colors
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
        },
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MatutineIcons.Alert,
            contentDescription = null,
            modifier = Modifier.size(EmptyStateInlineIconSize),
            tint = colors.sig,
        )
        Text(
            text = message,
            style = MatutineTheme.type.ui,
            color = colors.sig,
        )
    }
}

/**
 * Reports text focus to [LocalTextFocus] whenever any descendant text field holds focus, so
 * plain keys (`/`, `?`, etc.) reach [AddField] and day-line [AppTextField]s instead of the
 * command field.
 */
@Composable
private fun Modifier.reportsTextFocusWithin(): Modifier {
    val tracker = LocalTextFocus.current
    val state = remember { InterestsTextFocusWithin() }
    DisposableEffect(tracker) {
        onDispose {
            if (state.reported) tracker?.leave()
            state.reported = false
        }
    }
    return this.onFocusChanged {
        if (it.hasFocus != state.reported) {
            state.reported = it.hasFocus
            if (it.hasFocus) tracker?.enter() else tracker?.leave()
        }
    }
}

private class InterestsTextFocusWithin {
    var reported: Boolean = false
}
