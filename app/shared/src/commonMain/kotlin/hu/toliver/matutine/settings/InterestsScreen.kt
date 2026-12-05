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
import hu.toliver.matutine.edition.INTEREST_CHOICES
import hu.toliver.matutine.edition.dayLinesFromInterests
import hu.toliver.matutine.edition.guessedDayLines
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

internal val InterestChoices: List<String> = INTEREST_CHOICES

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
    val ownTopics: List<String>,
    val dayLines: List<String>,
) {
    val freeLine: String
        get() = ownTopics.firstOrNull().orEmpty()
}

@Stable
internal class InterestsDraftController(
    initialPersistedTopics: List<String>,
    initialPersistedDayLines: List<String> = emptyList(),
) {
    var lastPersistedTopics by mutableStateOf(initialPersistedTopics)
    var lastPersistedDayLines by mutableStateOf(initialPersistedDayLines)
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
    ): Boolean = save(
        question = question,
        currentTopics = currentTopics,
        currentDayLines = { emptyList() },
        saver = { topics, _ -> saver(topics) },
    )

    suspend fun save(
        question: InterestQuestion,
        currentTopics: () -> List<String>,
        currentDayLines: () -> List<String>,
        saver: suspend (List<String>, List<String>) -> Boolean,
    ): Boolean = saveMutex.withLock {
        saveLocked(question, currentTopics, currentDayLines, saver)
    }

    suspend fun flushOnBack(
        currentTopics: () -> List<String>,
        saver: suspend (List<String>) -> Boolean,
    ): Boolean = flushOnBack(
        currentTopics = currentTopics,
        currentDayLines = { emptyList() },
        saver = { topics, _ -> saver(topics) },
    )

    suspend fun flushOnBack(
        currentTopics: () -> List<String>,
        currentDayLines: () -> List<String>,
        saver: suspend (List<String>, List<String>) -> Boolean,
    ): Boolean = saveMutex.withLock {
        if (pendingDayLineSave) {
            saveLocked(InterestQuestion.DayLines, currentTopics, currentDayLines, saver)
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
        currentDayLines: () -> List<String>,
        saver: suspend (List<String>, List<String>) -> Boolean,
    ): Boolean {
        if (question == InterestQuestion.DayLines) {
            pendingDayLineSave = false
        }
        val targetTopics = currentTopics()
        val targetDayLines = currentDayLines()
        val hasQuestionError = when (question) {
            InterestQuestion.Topics -> errorQ1 != null
            InterestQuestion.DayLines -> errorQ2 != null
        }
        if (
            targetTopics == lastPersistedTopics &&
            targetDayLines == lastPersistedDayLines &&
            !hasQuestionError
        ) {
            lastAttemptSucceeded = true
            return true
        }
        val ok = try {
            saver(targetTopics, targetDayLines)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }
        lastAttemptSucceeded = ok
        if (ok) {
            lastPersistedTopics = targetTopics
            lastPersistedDayLines = targetDayLines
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

internal fun draftFromTopics(topics: List<String>): InterestDraft =
    draftFromTopics(topics = topics, dayLines = guessedDayLines(topics))

internal fun draftFromTopics(
    topics: List<String>,
    dayLines: List<String>,
): InterestDraft {
    val cleanTopics = topics.map { it.trim() }.filter { it.isNotEmpty() }
    val cleanDayLines = dayLinesFromInterests(dayLines)
    val consumedAsDayLine = BooleanArray(cleanTopics.size)
    for (dayLine in cleanDayLines.asReversed()) {
        val matchIndex = (cleanTopics.lastIndex downTo 0).firstOrNull { index ->
            !consumedAsDayLine[index] && cleanTopics[index] == dayLine
        }
        if (matchIndex != null) {
            consumedAsDayLine[matchIndex] = true
        }
    }
    val known = InterestChoices.toSet()
    val selected = mutableListOf<String>()
    val ownTopics = mutableListOf<String>()
    cleanTopics.forEachIndexed { index, topic ->
        if (consumedAsDayLine[index]) return@forEachIndexed
        if (topic in known) {
            if (topic !in selected) selected += topic
        } else if (topic !in ownTopics) {
            ownTopics += topic
        }
    }
    return InterestDraft(
        selected = selected,
        ownTopics = ownTopics,
        dayLines = cleanDayLines.ifEmpty { listOf("") },
    )
}

internal fun toggleChoiceIn(selected: List<String>, choice: String): List<String> =
    if (choice in selected) selected - choice else selected + choice

internal fun addOwnTopicTo(
    selected: List<String>,
    ownTopics: List<String>,
    raw: String,
): Pair<List<String>, List<String>>? {
    val entry = raw.trim()
    if (entry.isEmpty()) return null
    val knownChoice = InterestChoices.firstOrNull { it.equals(entry, ignoreCase = true) }
    return if (knownChoice != null) {
        val nextSelected = if (knownChoice in selected) selected else selected + knownChoice
        nextSelected to ownTopics
    } else {
        val nextOwn = if (ownTopics.none { it.equals(entry, ignoreCase = true) }) {
            ownTopics + entry
        } else {
            ownTopics
        }
        selected to nextOwn
    }
}

internal fun removeOwnTopicFrom(ownTopics: List<String>, topic: String): List<String> =
    ownTopics.filterNot { it == topic }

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

/**
 * "No story today matches …" lists topics left over after a story matched. A total miss uses
 * "None of today’s stories match these topics." on its own, so the two sentences never stack.
 */
internal fun previewShowsUnmatchedTopics(preview: InterestsPreview): Boolean =
    preview.lead != null && preview.unmatchedTopics.isNotEmpty()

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
): CommandSource = interestsCommandSource(
    selected = selected,
    ownTopics = if (freeLine.isBlank()) emptyList() else listOf(freeLine),
    onBack = onBack,
    onToggleChoice = onToggleChoice,
    onAddOwnTopic = onAddOwnTopic,
    onRemoveOwnTopic = { onRemoveOwnTopic() },
    themeMode = themeMode,
    onSelectTheme = onSelectTheme,
    onGenerate = onGenerate,
)

internal fun interestsCommandSource(
    selected: List<String>,
    ownTopics: List<String>,
    onBack: () -> Unit,
    onToggleChoice: (String) -> Unit,
    onAddOwnTopic: (String) -> Unit,
    onRemoveOwnTopic: (String) -> Unit,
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
            ownTopics = ownTopics,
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
): List<Command> = interestsDynamicCommands(
    query = query,
    selected = selected,
    ownTopics = if (freeLine.isBlank()) emptyList() else listOf(freeLine),
    onToggleChoice = onToggleChoice,
    onAddOwnTopic = onAddOwnTopic,
    onRemoveOwnTopic = { onRemoveOwnTopic() },
)

internal fun interestsDynamicCommands(
    query: String,
    selected: List<String>,
    ownTopics: List<String>,
    onToggleChoice: (String) -> Unit,
    onAddOwnTopic: (String) -> Unit,
    onRemoveOwnTopic: (String) -> Unit,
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
            ownTopics.forEach { ownTopic ->
                if (ownTopic.isNotBlank() && words.all { it in ownTopic.lowercase() }) {
                    add(
                        Command(
                            id = "remove-own-$ownTopic",
                            label = REMOVE_TOPIC_PREFIX + ownTopic,
                            icon = MatutineIcons.Close,
                            run = { onRemoveOwnTopic(ownTopic) },
                        ),
                    )
                }
            }
        }
        addAll(choiceMatches.take(DYNAMIC_CHOICE_COMMAND_LIMIT))
        val isChoice = InterestChoices.any { it.equals(trimmed, ignoreCase = true) }
        val isOwn = ownTopics.any { it.isNotBlank() && it.equals(trimmed, ignoreCase = true) }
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
    dayLines: List<String> = guessedDayLines(topics),
    onSaveWithDayLines: ((List<String>, List<String>) -> Unit)? = null,
    onSaveDraftWithDayLines: (suspend (List<String>, List<String>) -> Boolean)? = null,
) {
    val colors = MatutineTheme.colors
    val pointer = LocalInputKind.current == InputKind.Pointer
    val scope = rememberCoroutineScope()

    val initialDraft = remember { draftFromTopics(topics, dayLines) }
    var hydratedTopics by remember { mutableStateOf(topics) }
    var hydratedDayLines by remember { mutableStateOf(dayLines) }
    var hasLocalEdits by remember { mutableStateOf(false) }

    var nextDayLineId by remember { mutableIntStateOf(initialDraft.dayLines.size) }
    var selected by remember { mutableStateOf(initialDraft.selected) }
    var ownTopics by remember { mutableStateOf(initialDraft.ownTopics) }
    var dayLineEntries by remember {
        mutableStateOf(initialDraft.dayLines.mapIndexed { index, text -> DayLineEntry(index, text) })
    }

    val draftController = remember {
        InterestsDraftController(
            initialPersistedTopics = topicsFromInterests(
                selectedChoices = initialDraft.selected,
                ownTopics = initialDraft.ownTopics,
                dayLines = initialDraft.dayLines,
            ),
            initialPersistedDayLines = dayLinesFromInterests(initialDraft.dayLines),
        )
    }

    if (!hasLocalEdits && (topics != hydratedTopics || dayLines != hydratedDayLines)) {
        val updatedDraft = draftFromTopics(topics, dayLines)
        hydratedTopics = topics
        hydratedDayLines = dayLines
        selected = updatedDraft.selected
        ownTopics = updatedDraft.ownTopics
        dayLineEntries = updatedDraft.dayLines.map { line -> DayLineEntry(nextDayLineId++, line) }
        draftController.lastPersistedTopics = topicsFromInterests(
            selectedChoices = updatedDraft.selected,
            ownTopics = updatedDraft.ownTopics,
            dayLines = updatedDraft.dayLines,
        )
        draftController.lastPersistedDayLines = dayLinesFromInterests(updatedDraft.dayLines)
    }

    var dayLineTypingRevision by remember { mutableIntStateOf(0) }
    var pendingFocusDayLineId by remember { mutableStateOf<Int?>(null) }
    var navigationFlushInProgress by remember { mutableStateOf(false) }
    val dayLineFocusRequesters = remember { mutableStateMapOf<Int, FocusRequester>() }

    val draftTopics = topicsFromInterests(
        selectedChoices = selected,
        ownTopics = ownTopics,
        dayLines = dayLineEntries.map { it.text },
    )
    val currentTopics: () -> List<String> = {
        topicsFromInterests(
            selectedChoices = selected,
            ownTopics = ownTopics,
            dayLines = dayLineEntries.map { it.text },
        )
    }
    val currentDayLines: () -> List<String> = {
        dayLinesFromInterests(dayLineEntries.map { it.text })
    }

    val currentOnSaveDraft by rememberUpdatedState(onSaveDraft)
    val currentOnSaveDraftWithDayLines by rememberUpdatedState(onSaveDraftWithDayLines)
    val currentOnSave by rememberUpdatedState(onSave)
    val currentOnSaveWithDayLines by rememberUpdatedState(onSaveWithDayLines)
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnGenerate by rememberUpdatedState(onGenerate)

    val hasDraftSaver = onSaveDraftWithDayLines != null || onSaveDraft != null
    val buildSaver: () -> (suspend (List<String>, List<String>) -> Boolean)? = {
        val pairSaver = currentOnSaveDraftWithDayLines
        val legacySaver = currentOnSaveDraft
        when {
            pairSaver != null -> pairSaver
            legacySaver != null -> { nextTopics, _ -> legacySaver(nextTopics) }
            else -> null
        }
    }

    val requestSave: (InterestQuestion) -> Unit = { question ->
        val saver = buildSaver()
        if (saver != null) {
            scope.launch {
                draftController.save(question, currentTopics, currentDayLines, saver)
            }
        }
    }

    val flushAndRun: (() -> Unit) -> Unit = { action ->
        val saver = buildSaver()
        if (draftController.shouldReturnImmediatelyOnBack(hasDraftSaver = saver != null)) {
            action()
        } else if (!navigationFlushInProgress && saver != null) {
            navigationFlushInProgress = true
            scope.launch {
                try {
                    if (draftController.flushOnBack(currentTopics, currentDayLines, saver)) {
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

    PlatformBackHandler(enabled = hasDraftSaver, onBack = handleBack)

    LaunchedEffect(dayLineTypingRevision) {
        if (dayLineTypingRevision == 0 || buildSaver() == null) return@LaunchedEffect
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
        selected = toggleChoiceIn(selected, choice)
        requestSave(InterestQuestion.Topics)
    }

    val addOwnTopic: (String) -> Boolean = { raw ->
        val updated = addOwnTopicTo(selected, ownTopics, raw)
        if (updated == null) {
            false
        } else {
            hasLocalEdits = true
            selected = updated.first
            ownTopics = updated.second
            requestSave(InterestQuestion.Topics)
            true
        }
    }

    val removeOwnTopic: (String) -> Unit = { topic ->
        hasLocalEdits = true
        ownTopics = removeOwnTopicFrom(ownTopics, topic)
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
            ownTopics = ownTopics,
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
                        !hasDraftSaver -> PrimaryButton(
                            text = SAVE_TOPICS,
                            onClick = {
                                val nextTopics = currentTopics()
                                val nextDayLines = currentDayLines()
                                val pairSave = currentOnSaveWithDayLines
                                if (pairSave != null) {
                                    pairSave(nextTopics, nextDayLines)
                                } else {
                                    currentOnSave(nextTopics)
                                }
                            },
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
                        // Holds its width while hidden, so the question does not wrap for 2.2s.
                        reserveSpace = true,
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
                ownTopics.forEach { topic ->
                    key(topic) {
                        RemovableChip(
                            label = topic,
                            onRemove = { removeOwnTopic(topic) },
                            removeContentDescription = removableTopicDescription(topic),
                        )
                    }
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
                        reserveSpace = true,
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
                            if (buildSaver() != null) {
                                draftController.markDayLinePending()
                            }
                            dayLineTypingRevision += 1
                        },
                        onCommit = {
                            if (buildSaver() != null) requestSave(InterestQuestion.DayLines)
                        },
                        onRemove = {
                            hasLocalEdits = true
                            val hadText = entry.text.isNotBlank()
                            dayLineEntries = if (dayLineEntries.size <= 1) {
                                listOf(entry.copy(text = ""))
                            } else {
                                dayLineEntries.filterNot { it.id == entry.id }
                            }
                            if (buildSaver() != null && (hadText || draftController.errorQ2 != null)) {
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
        SubHeader(PREVIEW_HEADING, first = true)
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
                if (previewShowsUnmatchedTopics(preview)) {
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
