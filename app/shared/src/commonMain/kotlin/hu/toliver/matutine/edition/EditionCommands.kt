package hu.toliver.matutine.edition

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.LayoutCoordinates
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.shell.Command
import hu.toliver.matutine.ui.components.shell.CommandSource
import hu.toliver.matutine.ui.components.shell.KeyBinding
import hu.toliver.matutine.ui.components.shell.commandSourceOf
import hu.toliver.matutine.ui.components.shell.queryWords
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.ThemeMode

/*
 * The keys, the commands and the story cursor of the front page (spec sections 4.1 and 6). They
 * exist on pointer input only: the key layer runs there and nowhere else, and the command field
 * is not drawn on touch. Everything here is plain data and functions of what the page can do, so
 * the screen decides what is offered and these files decide how it is named and matched.
 *
 * New edition now has no key and no shortcut: it is costly and cannot be undone.
 */

// region Keys

/** J moves the cursor to the next story. */
internal val NextStoryShortcut: KeyShortcut = KeyShortcut(key = Key.J, label = "J")

/** K moves the cursor to the previous story. */
internal val PreviousStoryShortcut: KeyShortcut = KeyShortcut(key = Key.K, label = "K")

/** Enter opens the story with the cursor. */
internal val OpenStoryShortcut: KeyShortcut = KeyShortcut(key = Key.Enter, label = "Enter")

/** A focuses Add a task. */
internal val AddTaskShortcut: KeyShortcut = KeyShortcut(key = Key.A, label = "A")

/** A comma opens Settings, or Admin on the web. */
internal val SettingsShortcut: KeyShortcut = KeyShortcut(key = Key.Comma, label = ",")

/** T opens the typewriter (Desktop). */
internal val TypewriterShortcut: KeyShortcut = KeyShortcut(key = Key.T, label = "T")

/** Esc clears the cursor. */
internal val ClearCursorShortcut: KeyShortcut = KeyShortcut(key = Key.Escape, label = "Esc")

internal const val NEXT_OR_PREVIOUS_STORY_LABEL = "Next or previous story"
internal const val OPEN_THE_STORY_LABEL = "Open the story"
internal const val CLOSE_OR_GO_BACK_LABEL = "Close or go back"

/** What the front page's keys do. A `null` action is not available right now, and its key is not bound. */
internal class EditionKeyActions(
    /** J and K work: there are stories and they can be walked (not on the web, where they are edited). */
    val cursorKeys: Boolean,
    val hasCursor: Boolean,
    val moveCursor: (delta: Int) -> Unit,
    val clearCursor: () -> Unit,
    /** Opens the story with the cursor; `null` while no story has the cursor or it has no address. */
    val openCursorStory: (() -> Unit)?,
    val focusAddTask: (() -> Unit)?,
    /** Settings, or Admin on the web. */
    val openSettings: (() -> Unit)?,
    val settingsLabel: String,
    val openTypewriter: (() -> Unit)?,
)

/**
 * The key table of the front page, in the order of spec section 6: J and K, Enter, A, the comma,
 * T, then Esc. A key that does nothing right now is disabled, so it is left out of the table and
 * never swallows a press: Enter in particular is bound only while a story has the cursor, so a
 * button with focus keeps its own Enter.
 */
internal fun editionKeyBindings(actions: EditionKeyActions): List<KeyBinding> = listOf(
    KeyBinding(NextStoryShortcut, NEXT_OR_PREVIOUS_STORY_LABEL, enabled = actions.cursorKeys) {
        actions.moveCursor(1)
    },
    KeyBinding(PreviousStoryShortcut, NEXT_OR_PREVIOUS_STORY_LABEL, enabled = actions.cursorKeys) {
        actions.moveCursor(-1)
    },
    KeyBinding(OpenStoryShortcut, OPEN_THE_STORY_LABEL, enabled = actions.openCursorStory != null) {
        actions.openCursorStory?.invoke()
    },
    KeyBinding(AddTaskShortcut, ADD_A_TASK_LABEL, enabled = actions.focusAddTask != null) {
        actions.focusAddTask?.invoke()
    },
    KeyBinding(SettingsShortcut, actions.settingsLabel, enabled = actions.openSettings != null) {
        actions.openSettings?.invoke()
    },
    KeyBinding(TypewriterShortcut, TYPEWRITER_LABEL, enabled = actions.openTypewriter != null) {
        actions.openTypewriter?.invoke()
    },
    KeyBinding(ClearCursorShortcut, CLOSE_OR_GO_BACK_LABEL, enabled = actions.hasCursor) {
        actions.clearCursor()
    },
)

/**
 * Where the cursor goes when J ([delta] 1) or K ([delta] -1) is pressed with it at [current]. With
 * no cursor either key starts at the lead. It stops at the first and the last story: a page of a
 * few stories is not a loop.
 */
internal fun nextStoryCursor(current: Int?, count: Int, delta: Int): Int? {
    if (count <= 0) return null
    if (current == null) return 0
    return (current + delta).coerceIn(0, count - 1)
}

// endregion

// region Commands

/** The dynamic rows (Open, Mark done, Add a task) need at least two characters of query. */
internal const val DynamicRowMinQuery: Int = 2

/** At most two stories to open, and two tasks to mark. */
internal const val DynamicRowsPerKind: Int = 2

internal const val SOURCES_LABEL = "Sources"
internal const val THEME_DARK_LABEL = "Theme: Dark"
internal const val THEME_LIGHT_LABEL = "Theme: Light"
internal const val THEME_SYSTEM_LABEL = "Theme: Follow system"

private const val OPEN_PREFIX = "Open: "
private const val MARK_DONE_PREFIX = "Mark done: "
private const val MARK_NOT_DONE_PREFIX = "Mark not done: "
private const val ADD_A_TASK_PREFIX = "Add a task: "

/** The typographic quotes around the query in "Add a task: “…”". */
private const val OpenQuote = "“"
private const val CloseQuote = "”"

/** What the command field offers the front page, for the state it is in. */
internal class EditionCommandSpec(
    val onNewEditionNow: (() -> Unit)?,
    /** Focuses the Add a task field; `null` when tasks are read only. */
    val focusAddTask: (() -> Unit)?,
    val onSettings: (() -> Unit)?,
    val onAdmin: (() -> Unit)?,
    val onTypewriter: (() -> Unit)?,
    val onInterests: (() -> Unit)?,
    /** Opens Settings; Story 6.2 makes it open at the Sources group. */
    val onSources: (() -> Unit)?,
    /** The theme in use, and what picking another does. Offered when both are given. */
    val theme: ThemeMode?,
    val onSelectTheme: ((ThemeMode) -> Unit)?,
    val stories: List<EditionStory>,
    val tasks: List<EditionTask>,
    /** Stories can be opened from a command: not on the web, where a headline is an editable line. */
    val canOpenStories: Boolean,
    val onOpenStory: (EditionStory) -> Unit,
    val onToggleTask: (Int) -> Unit,
    /** Adds a task with this title; `null` when tasks are read only. */
    val onAddTask: ((String) -> Unit)?,
)

/**
 * The command source of the front page (spec section 4.1): the static commands in the order
 * New edition now, Add a task, Settings (Admin on the web), Typewriter, Interests, Sources and the
 * two themes that are not in use, then, for a query of two or more characters, up to two
 * "Open: headline" rows, up to two "Mark done: task" or "Mark not done: task" rows, and last
 * "Add a task: “query”". An empty query shows the first six static commands. [CommandSource.None]
 * when there is nothing to offer.
 */
internal fun editionCommandSource(spec: EditionCommandSpec): CommandSource {
    val commands = editionStaticCommands(spec)
    if (commands.isEmpty() && !editionHasDynamicRows(spec)) return CommandSource.None
    return commandSourceOf(commands) { query -> editionDynamicCommands(spec, query) }
}

private fun editionHasDynamicRows(spec: EditionCommandSpec): Boolean =
    (spec.canOpenStories && spec.stories.isNotEmpty()) || spec.tasks.isNotEmpty() || spec.onAddTask != null

internal fun editionStaticCommands(spec: EditionCommandSpec): List<Command> = buildList {
    spec.onNewEditionNow?.let {
        add(Command("new-edition", NEW_EDITION_NOW_LABEL, MatutineIcons.Refresh, aliases = "generate refresh again", run = it))
    }
    spec.focusAddTask?.let {
        add(Command("add-task", ADD_A_TASK_LABEL, MatutineIcons.Plus, AddTaskShortcut, aliases = "todo new", run = it))
    }
    spec.onSettings?.let {
        add(Command("settings", SETTINGS_LABEL, MatutineIcons.Sliders, SettingsShortcut, aliases = "preferences options", run = it))
    }
    spec.onAdmin?.let {
        add(Command("admin", ADMIN_LABEL, MatutineIcons.Sliders, SettingsShortcut, aliases = "settings preferences", run = it))
    }
    spec.onTypewriter?.let {
        add(Command("typewriter", TYPEWRITER_LABEL, MatutineIcons.Keyboard, TypewriterShortcut, aliases = "edit write", run = it))
    }
    spec.onInterests?.let {
        add(Command("interests", INTERESTS_LABEL, MatutineIcons.Tag, aliases = "topics", run = it))
    }
    spec.onSources?.let {
        add(Command("sources", SOURCES_LABEL, MatutineIcons.Rss, aliases = "feeds news calendars", run = it))
    }
    addAll(themeCommands(spec.theme, spec.onSelectTheme))
}

/** The themes other than the one in use, as "Theme: Dark", "Theme: Light" and "Theme: Follow system". */
private fun themeCommands(current: ThemeMode?, onSelect: ((ThemeMode) -> Unit)?): List<Command> {
    if (current == null || onSelect == null) return emptyList()
    return listOf(
        Command("theme-dark", THEME_DARK_LABEL, MatutineIcons.Moon, aliases = "night appearance", run = { onSelect(ThemeMode.Dark) }) to ThemeMode.Dark,
        Command("theme-light", THEME_LIGHT_LABEL, MatutineIcons.Sun, aliases = "day appearance", run = { onSelect(ThemeMode.Light) }) to ThemeMode.Light,
        Command("theme-system", THEME_SYSTEM_LABEL, MatutineIcons.Monitor, aliases = "auto appearance", run = { onSelect(ThemeMode.System) }) to ThemeMode.System,
    ).filter { (_, mode) -> mode != current }.map { it.first }
}

/** Every word of [words] appears in [text], whatever the case. */
internal fun textMatchesWords(words: List<String>, text: String): Boolean {
    if (words.isEmpty()) return false
    val haystack = text.lowercase()
    return words.all { it in haystack }
}

/** The dynamic rows for [query]: none under two characters. They come after the static ones. */
internal fun editionDynamicCommands(spec: EditionCommandSpec, query: String): List<Command> {
    val trimmed = query.trim()
    if (trimmed.length < DynamicRowMinQuery) return emptyList()
    val words = queryWords(trimmed)
    return buildList {
        if (spec.canOpenStories) {
            spec.stories
                .filter { it.sourceUrl.isNotBlank() && textMatchesWords(words, it.headline) }
                .take(DynamicRowsPerKind)
                .forEachIndexed { index, story ->
                    add(Command("open-$index", OPEN_PREFIX + story.headline, MatutineIcons.Open, run = { spec.onOpenStory(story) }))
                }
        }
        if (spec.onAddTask != null) {
            spec.tasks
                .withIndex()
                .filter { textMatchesWords(words, it.value.title) }
                .take(DynamicRowsPerKind)
                .forEach { (index, task) ->
                    val label = (if (task.completed) MARK_NOT_DONE_PREFIX else MARK_DONE_PREFIX) + task.title
                    val icon = if (task.completed) MatutineIcons.Circle else MatutineIcons.CheckCircle
                    add(Command("task-$index", label, icon, run = { spec.onToggleTask(index) }))
                }
            val submit = spec.onAddTask
            add(
                Command(
                    id = "add-task-text",
                    label = ADD_A_TASK_PREFIX + OpenQuote + trimmed + CloseQuote,
                    icon = MatutineIcons.Plus,
                    run = { submit(trimmed) },
                ),
            )
        }
    }
}

// endregion

// region Story cursor

/**
 * Where one story sits: its [coordinates] and the padding its block has above and below the
 * text, which the wash does not cover (it bleeds as far as the padding, no further).
 */
internal class StoryPlacement(
    val coordinates: LayoutCoordinates,
    val paddingTop: Float,
    val paddingBottom: Float,
)

/**
 * The story cursor: which story J and K are on, and where each story sits so the wash can glide
 * to it and the page can scroll it into view. The screen holds one for the stories it shows and
 * drops it when they change. Stories report themselves through [LocalStoryCursor].
 */
@Stable
internal class StoryCursor {
    /** The rank position of the story with the cursor, or null. */
    var index: Int? by mutableStateOf(null)

    /** The box the wash is drawn in. Story rectangles are measured against it. */
    var paper: LayoutCoordinates? = null
        private set

    private val placements = HashMap<Int, StoryPlacement>()
    private val rects = mutableStateMapOf<Int, Rect>()

    /** The wash target: the text rectangle of the story with the cursor, in the paper's coordinates. */
    val target: Rect? get() = index?.let { rects[it] }

    fun placement(index: Int): StoryPlacement? = placements[index]

    fun report(index: Int, coordinates: LayoutCoordinates, paddingTop: Float, paddingBottom: Float) {
        val placement = placements[index]
        if (placement == null || placement.coordinates !== coordinates ||
            placement.paddingTop != paddingTop || placement.paddingBottom != paddingBottom
        ) {
            placements[index] = StoryPlacement(coordinates, paddingTop, paddingBottom)
        }
        measure(index)
    }

    fun paperPlaced(coordinates: LayoutCoordinates) {
        if (paper !== coordinates) {
            paper = coordinates
            placements.keys.toList().forEach(::measure)
        }
    }

    private fun measure(index: Int) {
        val paper = paper ?: return
        val placement = placements[index] ?: return
        if (!paper.isAttached || !placement.coordinates.isAttached) return
        val block = paper.localBoundingBoxOf(placement.coordinates, clipBounds = false)
        val text = Rect(block.left, block.top + placement.paddingTop, block.right, block.bottom - placement.paddingBottom)
        if (rects[index] != text) rects[index] = text
    }
}

/** The cursor of the front page's stories, or `null` where there is none (touch, the web). */
internal val LocalStoryCursor = staticCompositionLocalOf<StoryCursor?> { null }

// endregion
