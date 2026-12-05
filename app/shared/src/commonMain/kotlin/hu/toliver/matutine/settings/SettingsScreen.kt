package hu.toliver.matutine.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.edition.EDITION_LAYOUT_OPTIONS
import hu.toliver.matutine.edition.EDITION_THEME_DARK
import hu.toliver.matutine.edition.EDITION_THEME_LIGHT
import hu.toliver.matutine.edition.EDITION_THEME_OPTIONS
import hu.toliver.matutine.edition.EDITION_THEME_SYSTEM
import hu.toliver.matutine.ui.components.AppTextField
import hu.toliver.matutine.ui.components.ChipSummaryRow
import hu.toliver.matutine.ui.components.GroupHeader
import hu.toliver.matutine.ui.components.KeyHint
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.PrimaryButton
import hu.toliver.matutine.ui.components.QuietButton
import hu.toliver.matutine.ui.components.RadioPills
import hu.toliver.matutine.ui.components.SavedIndicator
import hu.toliver.matutine.ui.components.SecondaryButton
import hu.toliver.matutine.ui.components.shell.AdaptiveAppShell
import hu.toliver.matutine.ui.components.shell.AppBar
import hu.toliver.matutine.ui.components.shell.BarStart
import hu.toliver.matutine.ui.components.shell.Command
import hu.toliver.matutine.ui.components.shell.CommandField
import hu.toliver.matutine.ui.components.shell.CommandSource
import hu.toliver.matutine.ui.components.shell.FooterBar
import hu.toliver.matutine.ui.components.shell.KeyBinding
import hu.toliver.matutine.ui.components.shell.LocalShellContentAnchor
import hu.toliver.matutine.ui.components.shell.LocalTextFocus
import hu.toliver.matutine.ui.components.shell.commandSourceOf
import hu.toliver.matutine.ui.components.shell.queryWords
import hu.toliver.matutine.ui.components.shell.stickyInScroll
import hu.toliver.matutine.ui.components.shell.undoKeyBinding
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.LocalReducedMotion
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.SourceWeight
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.ThemeMode
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.hoverTint
import hu.toliver.matutine.ui.theme.minTouchTarget
import hu.toliver.matutine.ui.theme.tween
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Width of the sticky section index column at Expanded (spec §4.2): 210dp. */
private val SettingsIndexWidth: Dp = Space.s10 * 5 + Space.s2 + Space.s1 / 2

/** Maximum width of the settings form column (spec §4.2): 640dp. */
private val SettingsFormMaxWidth: Dp = Space.s20 * 8

/** Gap between the sticky index and the form at Expanded (spec §4.2). */
private val SettingsIndexGap: Dp = Space.s16

/** Combined width of index + gap + form, centered inside the 1200dp container. */
private val SettingsExpandedRowMaxWidth: Dp = SettingsIndexWidth + SettingsIndexGap + SettingsFormMaxWidth

/** Vertical offset from the top of a non-first [GroupHeader] to its title row (32dp + 1dp + 32dp). */
private val NonFirstHeaderTopOffset: Dp = Space.s8 * 2 + Space.s1 / 4

private const val SETTINGS_TITLE = "Settings"
private const val RETURN_TO_EDITION_LABEL = "Return to the edition"
private const val GENERATE_EDITION_LABEL = "Generate today's edition"
private const val GO_TO_SECTION_LABEL = "Go to a section"

private const val SERVER_ADDRESS_LABEL = "Server address"
private const val TOKEN_LABEL = "Token"
private const val SAVE_SERVER_LABEL = "Save server"
private const val FORGET_SERVER_LABEL = "Forget server"
private const val GEMINI_KEY_LABEL = "Gemini key"
private const val GEMINI_KEY_HELP = "Without a key, the briefing is assembled from headlines."
private const val INTERESTS_LABEL = "Interests"
private const val NO_TOPICS_YET_LABEL = "No topics yet"
private const val NOTIFICATION_TIME_LABEL = "Notification time"
private const val NOTIFICATION_TEXT_LABEL = "Notification text"
private const val THEME_LABEL = "Theme"
private const val LAYOUT_LABEL = "Layout"
private const val UNDO_LABEL = "Undo"

private const val THEME_DARK_COMMAND = "Theme: Dark"
private const val THEME_LIGHT_COMMAND = "Theme: Light"
private const val THEME_SYSTEM_COMMAND = "Theme: Follow system"
private const val GO_TO_SOURCE_PREFIX = "Go to: "
private const val ADD_A_FEED_COMMAND_PREFIX = "Add a feed: "
private const val OpenQuote = "“"
private const val CloseQuote = "”"

internal const val MaxDynamicSourceRows: Int = 3

internal val GenerateEditionShortcut = KeyShortcut(key = Key.Enter, ctrl = true, label = "Ctrl Enter")
internal val ReturnToEditionShortcut = KeyShortcut(key = Key.Escape, label = "Esc")

private val KnownInterestChoices: Set<String> = InterestChoices.toSet()

/**
 * Maps saved topics to `(label, own)` pairs for [ChipSummaryRow]: preset [InterestChoices]
 * render on `surf` (`own = false`), while own topics and day lines render on `glide`
 * (`own = true`).
 */
internal fun interestSummaryChips(topics: List<String>): List<Pair<String, Boolean>> =
    topics
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { topic -> topic to (topic !in KnownInterestChoices) }

/** The six settings groups in display order (spec §4.2). */
internal enum class SettingsGroupId(val key: String, val title: String) {
    Server("server", "Server"),
    Sources("sources", "Sources"),
    Briefing("briefing", "Briefing"),
    Interests("interests", "Interests"),
    Notification("notification", "Notification"),
    Appearance("appearance", "Appearance"),
}

/** Visible groups in display order after hiding by platform and server link state. */
internal fun visibleSettingsGroups(
    showServerLink: Boolean,
    showSources: Boolean,
    showGeminiKey: Boolean,
    showInterests: Boolean,
    showNotification: Boolean,
    showAppearance: Boolean,
): List<SettingsGroupId> = buildList {
    if (showServerLink) add(SettingsGroupId.Server)
    if (showSources) add(SettingsGroupId.Sources)
    if (showGeminiKey) add(SettingsGroupId.Briefing)
    if (showInterests) add(SettingsGroupId.Interests)
    if (showNotification) add(SettingsGroupId.Notification)
    if (showAppearance) add(SettingsGroupId.Appearance)
}

/** Resolves an optional [initialSection] key or title to a visible group. */
internal fun resolveSettingsSection(
    section: String?,
    groups: List<SettingsGroupId>,
): SettingsGroupId? {
    val query = section?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return groups.firstOrNull {
        it.key.equals(query, ignoreCase = true) || it.title.equals(query, ignoreCase = true)
    }
}

/** The 1..n shortcut for a visible group at 1-based [number]. */
internal fun digitKeyShortcut(number: Int): KeyShortcut? = when (number) {
    1 -> KeyShortcut(Key.One, label = "1")
    2 -> KeyShortcut(Key.Two, label = "2")
    3 -> KeyShortcut(Key.Three, label = "3")
    4 -> KeyShortcut(Key.Four, label = "4")
    5 -> KeyShortcut(Key.Five, label = "5")
    6 -> KeyShortcut(Key.Six, label = "6")
    else -> null
}

private fun SettingsGroupId.icon(): ImageVector = when (this) {
    SettingsGroupId.Server -> MatutineIcons.Sliders
    SettingsGroupId.Sources -> MatutineIcons.Rss
    SettingsGroupId.Briefing -> MatutineIcons.Keyboard
    SettingsGroupId.Interests -> MatutineIcons.Tag
    SettingsGroupId.Notification -> MatutineIcons.Phone
    SettingsGroupId.Appearance -> MatutineIcons.Sun
}

private fun SettingsGroupId.aliases(number: Int): String = when (this) {
    SettingsGroupId.Server -> "go to server link token section group $number"
    SettingsGroupId.Sources -> "go to sources feeds news calendars caldav section group $number"
    SettingsGroupId.Briefing -> "go to briefing gemini key section group $number"
    SettingsGroupId.Interests -> "go to interests topics section group $number"
    SettingsGroupId.Notification -> "go to notification time text section group $number"
    SettingsGroupId.Appearance -> "go to appearance theme layout dark light section group $number"
}

/**
 * Scroll target for jumping to a group title at [titleTopPx] so it sits [topMarginPx] below
 * the top of the scroll area, clamped to `[0, maxScroll]`.
 */
internal fun settingsJumpScrollTarget(
    titleTopPx: Float,
    topMarginPx: Float,
    maxScroll: Int,
): Int {
    if (maxScroll == Int.MAX_VALUE || maxScroll <= 0) return 0
    return (titleTopPx - topMarginPx).roundToInt().coerceIn(0, maxScroll)
}

/**
 * Scroll-spy: returns the last visible group whose title sits at or above `scrollY + thresholdPx`,
 * defaulting to the first visible group.
 */
internal fun activeSettingsGroupForScroll(
    groups: List<SettingsGroupId>,
    titleTops: Map<SettingsGroupId, Float>,
    scrollY: Int,
    thresholdPx: Float,
): SettingsGroupId? {
    if (groups.isEmpty()) return null
    val cutoff = scrollY + thresholdPx
    var active = groups.first()
    for (group in groups) {
        val top = titleTops[group] ?: continue
        if (top <= cutoff) active = group
    }
    return active
}

internal fun settingsKeyBindings(
    groups: List<SettingsGroupId>,
    onJumpToGroup: (SettingsGroupId) -> Unit,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
    onUndo: (() -> Unit)? = null,
): List<KeyBinding> = buildList {
    groups.forEachIndexed { index, group ->
        val shortcut = digitKeyShortcut(index + 1) ?: return@forEachIndexed
        add(KeyBinding(shortcut, GO_TO_SECTION_LABEL, enabled = true) { onJumpToGroup(group) })
    }
    add(KeyBinding(GenerateEditionShortcut, GENERATE_EDITION_LABEL, enabled = true, run = onGenerate))
    add(undoKeyBinding(label = UNDO_LABEL, enabled = onUndo != null) { onUndo?.invoke() })
    add(KeyBinding(ReturnToEditionShortcut, RETURN_TO_EDITION_LABEL, enabled = true, run = onBack))
}

internal fun isFeedAddressQuery(trimmed: String): Boolean =
    trimmed.contains('.') && trimmed.none { it.isWhitespace() } && trimmed.any { it != '.' }

internal fun settingsDynamicCommands(
    sources: List<SettingsSourceTarget>,
    onGoToSource: (SettingsSourceTarget) -> Unit,
    onAddFeed: ((String) -> Unit)?,
    query: String,
): List<Command> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return emptyList()
    val stripped = when {
        trimmed.equals("go", ignoreCase = true) ||
            trimmed.equals("go to", ignoreCase = true) ||
            trimmed.equals("go to:", ignoreCase = true) -> ""
        else -> trimmed
            .replace(Regex("^go\\s+to:?\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^go\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
    }
    val words = queryWords(stripped)
    return buildList {
        if (words.isNotEmpty()) {
            sources
                .filter { source ->
                    val haystack = "${source.name} ${source.address}".lowercase()
                    words.all { it in haystack }
                }
                .take(MaxDynamicSourceRows)
                .forEach { source ->
                    add(
                        Command(
                            id = "goto-source-${source.key}",
                            label = GO_TO_SOURCE_PREFIX + source.name,
                            icon = source.icon,
                            run = { onGoToSource(source) },
                        ),
                    )
                }
        }
        if (onAddFeed != null && isFeedAddressQuery(trimmed)) {
            add(
                Command(
                    id = "add-feed-query",
                    label = ADD_A_FEED_COMMAND_PREFIX + OpenQuote + trimmed + CloseQuote,
                    icon = MatutineIcons.Plus,
                    run = { onAddFeed(trimmed) },
                ),
            )
        }
    }
}

internal fun settingsCommandSource(
    groups: List<SettingsGroupId>,
    onJumpToGroup: (SettingsGroupId) -> Unit,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
    currentThemeId: String?,
    onSelectTheme: ((String) -> Unit)?,
    sources: List<SettingsSourceTarget> = emptyList(),
    onGoToSource: (SettingsSourceTarget) -> Unit = {},
    onAddFeed: ((String) -> Unit)? = null,
): CommandSource {
    val commands = buildList {
        add(
            Command(
                id = "generate",
                label = GENERATE_EDITION_LABEL,
                icon = MatutineIcons.Refresh,
                shortcut = GenerateEditionShortcut,
                aliases = "new edition refresh",
                run = onGenerate,
            ),
        )
        add(
            Command(
                id = "back",
                label = RETURN_TO_EDITION_LABEL,
                icon = MatutineIcons.Back,
                shortcut = ReturnToEditionShortcut,
                aliases = "back close edition",
                run = onBack,
            ),
        )
        groups.forEachIndexed { index, group ->
            val number = index + 1
            add(
                Command(
                    id = "goto-${group.key}",
                    label = group.title,
                    icon = group.icon(),
                    shortcut = digitKeyShortcut(number),
                    aliases = group.aliases(number),
                    run = { onJumpToGroup(group) },
                ),
            )
        }
        if (currentThemeId != null && onSelectTheme != null) {
            val currentMode = ThemeMode.fromId(currentThemeId)
            listOf(
                Triple(ThemeMode.Dark, THEME_DARK_COMMAND, MatutineIcons.Moon) to
                    ("night appearance dark" to EDITION_THEME_DARK),
                Triple(ThemeMode.Light, THEME_LIGHT_COMMAND, MatutineIcons.Sun) to
                    ("day appearance light" to EDITION_THEME_LIGHT),
                Triple(ThemeMode.System, THEME_SYSTEM_COMMAND, MatutineIcons.Monitor) to
                    ("auto appearance system follow" to EDITION_THEME_SYSTEM),
            ).filter { (triple, _) -> triple.first != currentMode }
                .forEach { (triple, meta) ->
                    val (mode, label, icon) = triple
                    val (aliases, id) = meta
                    add(
                        Command(
                            id = "theme-${mode.id}",
                            label = label,
                            icon = icon,
                            aliases = aliases,
                            run = { onSelectTheme(id) },
                        ),
                    )
                }
        }
    }
    return commandSourceOf(commands) { query ->
        settingsDynamicCommands(sources, onGoToSource, onAddFeed, query)
    }
}

@Composable
fun SettingsScreen(
    feedUrl: String,
    onFeedUrlChange: (String) -> Unit,
    feedError: String?,
    onSaveFeed: () -> Unit,
    calendarUrl: String,
    onCalendarUrlChange: (String) -> Unit,
    calendarError: String?,
    onSaveCalendar: () -> Unit,
    calDavUrl: String,
    onCalDavUrlChange: (String) -> Unit,
    calDavUsername: String,
    onCalDavUsernameChange: (String) -> Unit,
    calDavPassword: String,
    onCalDavPasswordChange: (String) -> Unit,
    calDavError: String?,
    onSaveCalDav: () -> Unit,
    geminiKey: String,
    onGeminiKeyChange: (String) -> Unit,
    onSaveGeminiKey: () -> Unit,
    onOpenInterests: () -> Unit,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
    notificationTime: String? = null,
    onNotificationTimeChange: ((String) -> Unit)? = null,
    notificationTimeError: String? = null,
    onSaveNotificationTime: (() -> Unit)? = null,
    notificationBody: String? = null,
    onNotificationBodyChange: ((String) -> Unit)? = null,
    onSaveNotificationBody: (() -> Unit)? = null,
    editionThemeId: String? = null,
    onEditionThemeSelect: ((String) -> Unit)? = null,
    editionLayoutId: String? = null,
    onEditionLayoutSelect: ((String) -> Unit)? = null,
    showServerLink: Boolean = false,
    serverBaseUrl: String = "",
    onServerBaseUrlChange: (String) -> Unit = {},
    serverToken: String = "",
    onServerTokenChange: (String) -> Unit = {},
    serverAddressError: String? = null,
    onSaveServer: () -> Unit = {},
    onForgetServer: (() -> Unit)? = null,
    showSources: Boolean = true,
    showGeminiKey: Boolean = true,
    showInterests: Boolean = true,
    showThemePicker: Boolean = editionThemeId != null && onEditionThemeSelect != null,
    initialSection: String? = null,
    onInitialSectionHandled: () -> Unit = {},
    feedUrls: List<String> = listOfNotNull(feedUrl.trim().takeIf { it.isNotEmpty() }),
    feedEntries: List<SourceEntry> = feedUrls.map { SourceEntry(address = it) },
    addingFeed: Boolean = false,
    newFeedUrls: Set<String> = emptySet(),
    onAddFeed: ((String) -> Unit)? = null,
    onRemoveFeed: (Int) -> Unit = {},
    onRestoreFeed: (Int, String) -> Unit = { _, _ -> },
    onFeedNameChange: (Int, String) -> Unit = { _, _ -> },
    onFeedWeightChange: (Int, SourceWeight) -> Unit = { _, _ -> },
    onFeedOnChange: (Int, Boolean) -> Unit = { _, _ -> },
    onRetryFeed: (Int) -> Unit = {},
    sourcesEdition: Edition? = null,
    calendarUrls: List<String> = listOfNotNull(calendarUrl.trim().takeIf { it.isNotEmpty() }),
    calendarEntries: List<SourceEntry> = calendarUrls.map { SourceEntry(address = it) },
    addingCalendar: Boolean = false,
    newCalendarUrls: Set<String> = emptySet(),
    onAddCalendar: ((String) -> Unit)? = null,
    onRemoveCalendar: (Int) -> Unit = {},
    onRestoreCalendar: (Int, String) -> Unit = { _, _ -> },
    onCalendarNameChange: (Int, String) -> Unit = { _, _ -> },
    onCalendarWeightChange: (Int, SourceWeight) -> Unit = { _, _ -> },
    onCalendarOnChange: (Int, Boolean) -> Unit = { _, _ -> },
    onClearCalDav: () -> Unit = {},
    onRestoreCalDav: (String, String, String) -> Unit = { _, _, _ -> },
    savedCalDavUrl: String? = null,
    onCancelCalDav: () -> Unit = {},
    sourcesSaveCount: Int = 0,
    showPhoneCalendar: Boolean = false,
    calendarPermissionOff: Boolean = false,
    onOpenCalendarPermission: () -> Unit = {},
    topics: List<String> = emptyList(),
    interestsSaved: Boolean = false,
    interestsSaveCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    val hasNotificationTime =
        notificationTime != null && onNotificationTimeChange != null && onSaveNotificationTime != null
    val hasNotificationBody =
        notificationBody != null && onNotificationBodyChange != null && onSaveNotificationBody != null
    val hasThemePicker = showThemePicker && editionThemeId != null && onEditionThemeSelect != null
    val hasLayoutPicker =
        editionLayoutId != null && onEditionLayoutSelect != null && EDITION_LAYOUT_OPTIONS.size >= 2

    val groups = remember(
        showServerLink,
        showSources,
        showGeminiKey,
        showInterests,
        hasNotificationTime,
        hasNotificationBody,
        hasThemePicker,
        hasLayoutPicker,
    ) {
        visibleSettingsGroups(
            showServerLink = showServerLink,
            showSources = showSources,
            showGeminiKey = showGeminiKey,
            showInterests = showInterests,
            showNotification = hasNotificationTime || hasNotificationBody,
            showAppearance = hasThemePicker || hasLayoutPicker,
        )
    }

    val pointer = LocalInputKind.current == InputKind.Pointer
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val groupTitleTops = remember(groups) { mutableStateMapOf<SettingsGroupId, Float>() }
    val sourceRowTops = remember(groups) { mutableStateMapOf<String, Float>() }
    val headerFocusRequesters = remember(groups) { groups.associateWith { FocusRequester() } }
    var activeGroup by remember(groups) { mutableStateOf(groups.firstOrNull()) }
    var pinnedGroup by remember(groups) { mutableStateOf<SettingsGroupId?>(null) }
    var jumpedGroup by remember(groups) { mutableStateOf<SettingsGroupId?>(null) }
    var programmaticScroll by remember { mutableStateOf(false) }
    var expandedSourceKey by remember { mutableStateOf<String?>(null) }
    var activeUndo by remember { mutableStateOf<(() -> Unit)?>(null) }
    val fallbackSavedCalDavUrl = remember { calDavUrl.trim() }
    val effectiveSavedCalDavUrl = savedCalDavUrl ?: fallbackSavedCalDavUrl
    val effectiveAddFeed: (String) -> Unit = onAddFeed ?: { url ->
        onFeedUrlChange(url)
        onSaveFeed()
    }
    val effectiveAddCalendar: (String) -> Unit = onAddCalendar ?: { url ->
        onCalendarUrlChange(url)
        onSaveCalendar()
    }

    val topMarginPx = with(density) { Space.s8.toPx() }
    val scrollThresholdPx = with(density) { Space.s16.toPx() }
    val glideSpec = tween<Float>(MatutineMotion.glide)

    val jumpToGroup: (SettingsGroupId) -> Unit = { group ->
        pinnedGroup = group
        activeGroup = group
        jumpedGroup = group
        scope.launch {
            programmaticScroll = true
            try {
                val titleTop = groupTitleTops[group]
                if (titleTop != null) {
                    val target = settingsJumpScrollTarget(titleTop, topMarginPx, scrollState.maxValue)
                    if (target != scrollState.value) {
                        if (reducedMotion) scrollState.scrollTo(target) else scrollState.animateScrollTo(target, glideSpec)
                    }
                }
                withFrameNanos { }
                try {
                    headerFocusRequesters[group]?.requestFocus()
                } catch (_: IllegalStateException) {
                    if (jumpedGroup == group) jumpedGroup = null
                }
            } finally {
                programmaticScroll = false
            }
        }
    }

    val goToSource: (SettingsSourceTarget) -> Unit = { target ->
        expandedSourceKey = target.key
        pinnedGroup = SettingsGroupId.Sources
        activeGroup = SettingsGroupId.Sources
        scope.launch {
            programmaticScroll = true
            try {
                withFrameNanos { }
                val rowTop = sourceRowTops[target.key] ?: groupTitleTops[SettingsGroupId.Sources]
                if (rowTop != null) {
                    val scrollTarget = settingsJumpScrollTarget(rowTop, topMarginPx, scrollState.maxValue)
                    if (scrollTarget != scrollState.value) {
                        if (reducedMotion) {
                            scrollState.scrollTo(scrollTarget)
                        } else {
                            scrollState.animateScrollTo(scrollTarget, glideSpec)
                        }
                    }
                }
            } finally {
                programmaticScroll = false
            }
        }
    }

    LaunchedEffect(groups, scrollState) {
        snapshotFlow { scrollState.value to scrollState.isScrollInProgress }
            .collect { (scrollY, inProgress) ->
                if (!programmaticScroll) {
                    if (inProgress) pinnedGroup = null
                    activeGroup = pinnedGroup ?: activeSettingsGroupForScroll(
                        groups = groups,
                        titleTops = groupTitleTops,
                        scrollY = scrollY,
                        thresholdPx = scrollThresholdPx,
                    )
                }
            }
    }

    val currentOnInitialSectionHandled by rememberUpdatedState(onInitialSectionHandled)
    LaunchedEffect(initialSection, groups) {
        if (initialSection.isNullOrBlank()) return@LaunchedEffect
        val target = resolveSettingsSection(initialSection, groups)
        if (target != null) {
            snapshotFlow { groupTitleTops[target] to scrollState.maxValue }
                .first { (top, max) -> top != null && max != Int.MAX_VALUE }
            jumpToGroup(target)
        }
        currentOnInitialSectionHandled()
    }

    var briefingSaveEvent by remember { mutableIntStateOf(0) }
    var briefingSaved by remember { mutableStateOf(false) }

    val sourcesVisible = SettingsGroupId.Sources in groups
    val sourceTargets = remember(sourcesVisible, feedUrls, calendarUrls, effectiveSavedCalDavUrl) {
        if (sourcesVisible) {
            buildSettingsSourceTargets(feedUrls, calendarUrls, effectiveSavedCalDavUrl)
        } else {
            emptyList()
        }
    }

    val keys = if (pointer) {
        settingsKeyBindings(
            groups = groups,
            onJumpToGroup = jumpToGroup,
            onGenerate = onGenerate,
            onBack = onBack,
            onUndo = activeUndo,
        )
    } else {
        emptyList()
    }
    val commands = if (pointer) {
        settingsCommandSource(
            groups = groups,
            onJumpToGroup = jumpToGroup,
            onGenerate = onGenerate,
            onBack = onBack,
            currentThemeId = if (hasThemePicker) editionThemeId else null,
            onSelectTheme = if (hasThemePicker) onEditionThemeSelect else null,
            sources = sourceTargets,
            onGoToSource = goToSource,
            onAddFeed = if (sourcesVisible) {
                { url ->
                    jumpToGroup(SettingsGroupId.Sources)
                    effectiveAddFeed(url)
                }
            } else {
                null
            },
        )
    } else {
        CommandSource.None
    }

    val currentFormState = rememberUpdatedState(
        SettingsFormState(
            groups = groups,
            groupTitleTops = groupTitleTops,
            sourceRowTops = sourceRowTops,
            headerFocusRequesters = headerFocusRequesters,
            jumpedGroup = jumpedGroup,
            onClearJumpedGroup = { group -> if (jumpedGroup == group) jumpedGroup = null },
            serverBaseUrl = serverBaseUrl,
            onServerBaseUrlChange = onServerBaseUrlChange,
            serverAddressError = serverAddressError,
            serverToken = serverToken,
            onServerTokenChange = onServerTokenChange,
            onSaveServer = onSaveServer,
            onForgetServer = onForgetServer,
            feedEntries = feedEntries,
            addingFeed = addingFeed,
            newFeedUrls = newFeedUrls,
            feedError = feedError,
            onAddFeed = effectiveAddFeed,
            onRemoveFeed = onRemoveFeed,
            onRestoreFeed = onRestoreFeed,
            onFeedNameChange = onFeedNameChange,
            onFeedWeightChange = onFeedWeightChange,
            onFeedOnChange = onFeedOnChange,
            onRetryFeed = onRetryFeed,
            edition = sourcesEdition,
            calendarEntries = calendarEntries,
            addingCalendar = addingCalendar,
            newCalendarUrls = newCalendarUrls,
            calendarError = calendarError,
            onAddCalendar = effectiveAddCalendar,
            onRemoveCalendar = onRemoveCalendar,
            onRestoreCalendar = onRestoreCalendar,
            onCalendarNameChange = onCalendarNameChange,
            onCalendarWeightChange = onCalendarWeightChange,
            onCalendarOnChange = onCalendarOnChange,
            onClearCalDav = onClearCalDav,
            onRestoreCalDav = onRestoreCalDav,
            savedCalDavUrl = effectiveSavedCalDavUrl,
            calDavUrl = calDavUrl,
            onCalDavUrlChange = onCalDavUrlChange,
            calDavUsername = calDavUsername,
            onCalDavUsernameChange = onCalDavUsernameChange,
            calDavPassword = calDavPassword,
            onCalDavPasswordChange = onCalDavPasswordChange,
            calDavError = calDavError,
            onSaveCalDav = onSaveCalDav,
            onCancelCalDav = onCancelCalDav,
            sourcesSaveCount = sourcesSaveCount,
            showPhoneCalendar = showPhoneCalendar,
            calendarPermissionOff = calendarPermissionOff,
            onOpenCalendarPermission = onOpenCalendarPermission,
            expandedSourceKey = expandedSourceKey,
            onExpandedSourceKeyChange = { expandedSourceKey = it },
            onActiveUndoChange = { activeUndo = it },
            geminiKey = geminiKey,
            onGeminiKeyChange = onGeminiKeyChange,
            onSaveGeminiKey = {
                onSaveGeminiKey()
                briefingSaveEvent++
                briefingSaved = true
            },
            briefingSaved = briefingSaved,
            briefingSaveEvent = briefingSaveEvent,
            topics = topics,
            interestsSaved = interestsSaved,
            interestsSaveCount = interestsSaveCount,
            onOpenInterests = onOpenInterests,
            notificationTime = notificationTime,
            onNotificationTimeChange = onNotificationTimeChange,
            notificationTimeError = notificationTimeError,
            onSaveNotificationTime = onSaveNotificationTime,
            notificationBody = notificationBody,
            onNotificationBodyChange = onNotificationBodyChange,
            onSaveNotificationBody = onSaveNotificationBody,
            hasThemePicker = hasThemePicker,
            editionThemeId = editionThemeId,
            onEditionThemeSelect = onEditionThemeSelect,
            editionLayoutId = editionLayoutId,
            onEditionLayoutSelect = onEditionLayoutSelect,
        ),
    )

    val formContent = remember {
        movableContentOf {
            val state = currentFormState.value
            val anchor = LocalShellContentAnchor.current
            Column(modifier = Modifier.fillMaxWidth()) {
                state.groups.forEachIndexed { index, group ->
                    androidx.compose.runtime.key(group) {
                        val isFirst = index == 0
                        val keyHint = "${index + 1}"
                        val requester = state.headerFocusRequesters[group] ?: FocusRequester()
                        var hadFocus by remember(group) { mutableStateOf(false) }
                        val anchorModifier = Modifier
                            .onGloballyPositioned { coords ->
                                val content = anchor?.coordinates
                                if (content != null && content.isAttached && coords.isAttached) {
                                    state.groupTitleTops[group] = content.localPositionOf(coords, Offset.Zero).y
                                }
                            }
                            .focusRequester(requester)
                            .focusProperties { canFocus = state.jumpedGroup == group }
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    hadFocus = true
                                } else if (hadFocus) {
                                    hadFocus = false
                                    state.onClearJumpedGroup(group)
                                }
                            }
                            .focusable()

                        when (group) {
                            SettingsGroupId.Server -> ServerGroup(
                                keyHint = keyHint,
                                isFirst = isFirst,
                                anchorModifier = anchorModifier,
                                serverBaseUrl = state.serverBaseUrl,
                                onServerBaseUrlChange = state.onServerBaseUrlChange,
                                serverAddressError = state.serverAddressError,
                                serverToken = state.serverToken,
                                onServerTokenChange = state.onServerTokenChange,
                                onSaveServer = state.onSaveServer,
                                onForgetServer = state.onForgetServer,
                            )
                            SettingsGroupId.Sources -> SourcesGroup(
                                headerSlot = { trailing ->
                                    SettingsGroupHeader(
                                        group = SettingsGroupId.Sources,
                                        keyHint = keyHint,
                                        isFirst = isFirst,
                                        anchorModifier = anchorModifier,
                                        trailing = trailing,
                                    )
                                },
                                feedEntries = state.feedEntries,
                                addingFeed = state.addingFeed,
                                newFeedUrls = state.newFeedUrls,
                                feedError = state.feedError,
                                onAddFeed = state.onAddFeed,
                                onRemoveFeed = state.onRemoveFeed,
                                onRestoreFeed = state.onRestoreFeed,
                                onFeedNameChange = state.onFeedNameChange,
                                onFeedWeightChange = state.onFeedWeightChange,
                                onFeedOnChange = state.onFeedOnChange,
                                onRetryFeed = state.onRetryFeed,
                                edition = state.edition,
                                calendarEntries = state.calendarEntries,
                                addingCalendar = state.addingCalendar,
                                newCalendarUrls = state.newCalendarUrls,
                                calendarError = state.calendarError,
                                onAddCalendar = state.onAddCalendar,
                                onRemoveCalendar = state.onRemoveCalendar,
                                onRestoreCalendar = state.onRestoreCalendar,
                                onCalendarNameChange = state.onCalendarNameChange,
                                onCalendarWeightChange = state.onCalendarWeightChange,
                                onCalendarOnChange = state.onCalendarOnChange,
                                onClearCalDav = state.onClearCalDav,
                                onRestoreCalDav = state.onRestoreCalDav,
                                savedCalDavUrl = state.savedCalDavUrl,
                                calDavUrl = state.calDavUrl,
                                onCalDavUrlChange = state.onCalDavUrlChange,
                                calDavUsername = state.calDavUsername,
                                onCalDavUsernameChange = state.onCalDavUsernameChange,
                                calDavPassword = state.calDavPassword,
                                onCalDavPasswordChange = state.onCalDavPasswordChange,
                                calDavError = state.calDavError,
                                onSaveCalDav = state.onSaveCalDav,
                                onCancelCalDav = state.onCancelCalDav,
                                sourcesSaveCount = state.sourcesSaveCount,
                                showPhoneCalendar = state.showPhoneCalendar,
                                calendarPermissionOff = state.calendarPermissionOff,
                                onOpenCalendarPermission = state.onOpenCalendarPermission,
                                expandedSourceKey = state.expandedSourceKey,
                                onExpandedSourceKeyChange = state.onExpandedSourceKeyChange,
                                sourceRowTops = state.sourceRowTops,
                                onActiveUndoChange = state.onActiveUndoChange,
                            )
                            SettingsGroupId.Briefing -> BriefingGroup(
                                keyHint = keyHint,
                                isFirst = isFirst,
                                anchorModifier = anchorModifier,
                                geminiKey = state.geminiKey,
                                onGeminiKeyChange = state.onGeminiKeyChange,
                                onSaveGeminiKey = state.onSaveGeminiKey,
                                saved = state.briefingSaved,
                                savedEventKey = state.briefingSaveEvent,
                            )
                            SettingsGroupId.Interests -> InterestsGroup(
                                keyHint = keyHint,
                                isFirst = isFirst,
                                anchorModifier = anchorModifier,
                                topics = state.topics,
                                saved = state.interestsSaved,
                                savedEventKey = state.interestsSaveCount,
                                onOpenInterests = state.onOpenInterests,
                            )
                            SettingsGroupId.Notification -> NotificationGroup(
                                keyHint = keyHint,
                                isFirst = isFirst,
                                anchorModifier = anchorModifier,
                                notificationTime = state.notificationTime,
                                onNotificationTimeChange = state.onNotificationTimeChange,
                                notificationTimeError = state.notificationTimeError,
                                onSaveNotificationTime = state.onSaveNotificationTime,
                                notificationBody = state.notificationBody,
                                onNotificationBodyChange = state.onNotificationBodyChange,
                                onSaveNotificationBody = state.onSaveNotificationBody,
                            )
                            SettingsGroupId.Appearance -> AppearanceGroup(
                                keyHint = keyHint,
                                isFirst = isFirst,
                                anchorModifier = anchorModifier,
                                showThemePicker = state.hasThemePicker,
                                editionThemeId = state.editionThemeId,
                                onEditionThemeSelect = state.onEditionThemeSelect,
                                editionLayoutId = state.editionLayoutId,
                                onEditionLayoutSelect = state.onEditionLayoutSelect,
                            )
                        }
                    }
                }
            }
        }
    }

    AdaptiveAppShell(
        modifier = modifier,
        scrollState = scrollState,
        keys = keys,
        commands = commands,
        bar = {
            val commandField: (@Composable () -> Unit)? =
                if (commands !== CommandSource.None && pointer) {
                    { CommandField(source = commands, keys = keys) }
                } else {
                    null
                }
            AppBar(
                start = BarStart.Back(
                    title = SETTINGS_TITLE,
                    contentDescription = RETURN_TO_EDITION_LABEL,
                    onBack = onBack,
                    shortcut = ReturnToEditionShortcut.takeIf { pointer },
                ),
                center = commandField,
            )
        },
        footer = {
            FooterBar(
                primary = {
                    PrimaryButton(
                        text = GENERATE_EDITION_LABEL,
                        onClick = onGenerate,
                        icon = MatutineIcons.Refresh,
                        shortcut = GenerateEditionShortcut.takeIf { pointer },
                        fillWidth = widthClass == WidthClass.Compact,
                    )
                },
                secondary = {
                    SecondaryButton(
                        text = RETURN_TO_EDITION_LABEL,
                        onClick = onBack,
                        shortcut = ReturnToEditionShortcut.takeIf { pointer },
                    )
                },
            )
        },
    ) {
        when (widthClass) {
            WidthClass.Compact -> Box(modifier = Modifier.fillMaxWidth().padding(top = Space.s8)) {
                formContent()
            }
            WidthClass.Medium -> Box(
                modifier = Modifier.fillMaxWidth().padding(top = Space.s8),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(modifier = Modifier.widthIn(max = SettingsFormMaxWidth).fillMaxWidth()) {
                    formContent()
                }
            }
            WidthClass.Expanded -> Box(
                modifier = Modifier.fillMaxWidth().padding(top = Space.s8),
                contentAlignment = Alignment.TopCenter,
            ) {
                Row(
                    modifier = Modifier.widthIn(max = SettingsExpandedRowMaxWidth).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SettingsIndexGap),
                    verticalAlignment = Alignment.Top,
                ) {
                    SettingsIndex(
                        groups = groups,
                        activeGroup = activeGroup,
                        onSelect = jumpToGroup,
                        modifier = Modifier
                            .width(SettingsIndexWidth)
                            .stickyInScroll(scrollState, Space.s8),
                    )
                    Box(modifier = Modifier.weight(1f).widthIn(max = SettingsFormMaxWidth)) {
                        formContent()
                    }
                }
            }
        }
    }
}

private data class SettingsFormState(
    val groups: List<SettingsGroupId>,
    val groupTitleTops: MutableMap<SettingsGroupId, Float>,
    val sourceRowTops: MutableMap<String, Float>,
    val headerFocusRequesters: Map<SettingsGroupId, FocusRequester>,
    val jumpedGroup: SettingsGroupId?,
    val onClearJumpedGroup: (SettingsGroupId) -> Unit,
    val serverBaseUrl: String,
    val onServerBaseUrlChange: (String) -> Unit,
    val serverAddressError: String?,
    val serverToken: String,
    val onServerTokenChange: (String) -> Unit,
    val onSaveServer: () -> Unit,
    val onForgetServer: (() -> Unit)?,
    val feedEntries: List<SourceEntry>,
    val addingFeed: Boolean,
    val newFeedUrls: Set<String>,
    val feedError: String?,
    val onAddFeed: (String) -> Unit,
    val onRemoveFeed: (Int) -> Unit,
    val onRestoreFeed: (Int, String) -> Unit,
    val onFeedNameChange: (Int, String) -> Unit,
    val onFeedWeightChange: (Int, SourceWeight) -> Unit,
    val onFeedOnChange: (Int, Boolean) -> Unit,
    val onRetryFeed: (Int) -> Unit,
    val edition: Edition?,
    val calendarEntries: List<SourceEntry>,
    val addingCalendar: Boolean,
    val newCalendarUrls: Set<String>,
    val calendarError: String?,
    val onAddCalendar: (String) -> Unit,
    val onRemoveCalendar: (Int) -> Unit,
    val onRestoreCalendar: (Int, String) -> Unit,
    val onCalendarNameChange: (Int, String) -> Unit,
    val onCalendarWeightChange: (Int, SourceWeight) -> Unit,
    val onCalendarOnChange: (Int, Boolean) -> Unit,
    val onClearCalDav: () -> Unit,
    val onRestoreCalDav: (String, String, String) -> Unit,
    val savedCalDavUrl: String,
    val calDavUrl: String,
    val onCalDavUrlChange: (String) -> Unit,
    val calDavUsername: String,
    val onCalDavUsernameChange: (String) -> Unit,
    val calDavPassword: String,
    val onCalDavPasswordChange: (String) -> Unit,
    val calDavError: String?,
    val onSaveCalDav: () -> Unit,
    val onCancelCalDav: () -> Unit,
    val sourcesSaveCount: Int,
    val showPhoneCalendar: Boolean,
    val calendarPermissionOff: Boolean,
    val onOpenCalendarPermission: () -> Unit,
    val expandedSourceKey: String?,
    val onExpandedSourceKeyChange: (String?) -> Unit,
    val onActiveUndoChange: ((() -> Unit)?) -> Unit,
    val geminiKey: String,
    val onGeminiKeyChange: (String) -> Unit,
    val onSaveGeminiKey: () -> Unit,
    val briefingSaved: Boolean,
    val briefingSaveEvent: Int,
    val topics: List<String>,
    val interestsSaved: Boolean,
    val interestsSaveCount: Int,
    val onOpenInterests: () -> Unit,
    val notificationTime: String?,
    val onNotificationTimeChange: ((String) -> Unit)?,
    val notificationTimeError: String?,
    val onSaveNotificationTime: (() -> Unit)?,
    val notificationBody: String?,
    val onNotificationBodyChange: ((String) -> Unit)?,
    val onSaveNotificationBody: (() -> Unit)?,
    val hasThemePicker: Boolean,
    val editionThemeId: String?,
    val onEditionThemeSelect: ((String) -> Unit)?,
    val editionLayoutId: String?,
    val onEditionLayoutSelect: ((String) -> Unit)?,
)

@Composable
private fun SettingsGroupHeader(
    group: SettingsGroupId,
    keyHint: String,
    isFirst: Boolean,
    anchorModifier: Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        GroupHeader(
            text = group.title,
            keyHint = keyHint,
            trailing = trailing,
            first = isFirst,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isFirst) Modifier else Modifier.padding(top = NonFirstHeaderTopOffset))
                .height(Space.s8)
                .semantics { contentDescription = group.title }
                .then(anchorModifier),
        )
    }
}

@Composable
private fun SettingsIndex(
    groups: List<SettingsGroupId>,
    activeGroup: SettingsGroupId?,
    onSelect: (SettingsGroupId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Space.s1),
    ) {
        groups.forEachIndexed { index, group ->
            SettingsIndexRow(
                title = group.title,
                number = "${index + 1}",
                active = group == activeGroup,
                onClick = { onSelect(group) },
            )
        }
    }
}

@Composable
private fun SettingsIndexRow(
    title: String,
    number: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.sm
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pointer = inputKind == InputKind.Pointer
    val targetFill: Color = when {
        active -> colors.glide
        pressed && pointer -> colors.press
        else -> colors.glide.copy(alpha = 0f)
    }
    val fill by animateColorAsState(targetFill, animationSpec = tween(MatutineMotion.fast), label = "indexFill")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = controlHeight(inputKind))
            .focusRing(shape)
            .clip(shape)
            .drawBehind { drawRect(fill) }
            .then(if (active) Modifier else Modifier.hoverTint(shape, interactionSource))
            .pointerHoverIcon(PointerIcon.Hand)
            .selectable(
                selected = active,
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = Role.Tab,
                onClick = onClick,
            )
            .minTouchTarget()
            .padding(horizontal = Space.s3),
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = if (active) type.controlStrong else type.control,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        KeyHint(keys = listOf(number))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServerGroup(
    keyHint: String,
    isFirst: Boolean,
    anchorModifier: Modifier,
    serverBaseUrl: String,
    onServerBaseUrlChange: (String) -> Unit,
    serverAddressError: String?,
    serverToken: String,
    onServerTokenChange: (String) -> Unit,
    onSaveServer: () -> Unit,
    onForgetServer: (() -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroupHeader(
            group = SettingsGroupId.Server,
            keyHint = keyHint,
            isFirst = isFirst,
            anchorModifier = anchorModifier,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            AppTextField(
                value = serverBaseUrl,
                onValueChange = onServerBaseUrlChange,
                label = SERVER_ADDRESS_LABEL,
                error = serverAddressError,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
                modifier = Modifier.settingsTextFocusWithin(),
            )
            AppTextField(
                value = serverToken,
                onValueChange = onServerTokenChange,
                label = TOKEN_LABEL,
                password = true,
                imeAction = ImeAction.Done,
                onDone = onSaveServer,
                modifier = Modifier.settingsTextFocusWithin(),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.s2),
                verticalArrangement = Arrangement.spacedBy(Space.s2),
            ) {
                SecondaryButton(text = SAVE_SERVER_LABEL, onClick = onSaveServer)
                if (onForgetServer != null) {
                    QuietButton(text = FORGET_SERVER_LABEL, onClick = onForgetServer)
                }
            }
        }
    }
}

@Composable
private fun BriefingGroup(
    keyHint: String,
    isFirst: Boolean,
    anchorModifier: Modifier,
    geminiKey: String,
    onGeminiKeyChange: (String) -> Unit,
    onSaveGeminiKey: () -> Unit,
    saved: Boolean,
    savedEventKey: Int,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroupHeader(
            group = SettingsGroupId.Briefing,
            keyHint = keyHint,
            isFirst = isFirst,
            anchorModifier = anchorModifier,
            trailing = { SavedIndicator(visible = saved, eventKey = savedEventKey) },
        )
        AppTextField(
            value = geminiKey,
            onValueChange = onGeminiKeyChange,
            label = GEMINI_KEY_LABEL,
            help = GEMINI_KEY_HELP,
            password = true,
            imeAction = ImeAction.Done,
            onDone = onSaveGeminiKey,
            modifier = Modifier.settingsTextFocusWithin(),
        )
    }
}

@Composable
private fun InterestsGroup(
    keyHint: String,
    isFirst: Boolean,
    anchorModifier: Modifier,
    topics: List<String>,
    saved: Boolean,
    savedEventKey: Int,
    onOpenInterests: () -> Unit,
) {
    val chips = remember(topics) { interestSummaryChips(topics) }
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroupHeader(
            group = SettingsGroupId.Interests,
            keyHint = keyHint,
            isFirst = isFirst,
            anchorModifier = anchorModifier,
            trailing = { SavedIndicator(visible = saved, eventKey = savedEventKey) },
        )
        ChipSummaryRow(
            chips = chips,
            emptyLabel = NO_TOPICS_YET_LABEL,
            contentDescription = INTERESTS_LABEL,
            onClick = onOpenInterests,
        )
    }
}

@Composable
private fun NotificationGroup(
    keyHint: String,
    isFirst: Boolean,
    anchorModifier: Modifier,
    notificationTime: String?,
    onNotificationTimeChange: ((String) -> Unit)?,
    notificationTimeError: String?,
    onSaveNotificationTime: (() -> Unit)?,
    notificationBody: String?,
    onNotificationBodyChange: ((String) -> Unit)?,
    onSaveNotificationBody: (() -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroupHeader(
            group = SettingsGroupId.Notification,
            keyHint = keyHint,
            isFirst = isFirst,
            anchorModifier = anchorModifier,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            if (notificationTime != null && onNotificationTimeChange != null && onSaveNotificationTime != null) {
                AppTextField(
                    value = notificationTime,
                    onValueChange = onNotificationTimeChange,
                    label = NOTIFICATION_TIME_LABEL,
                    error = notificationTimeError,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                    onDone = onSaveNotificationTime,
                    modifier = Modifier.settingsTextFocusWithin(),
                )
            }
            if (notificationBody != null && onNotificationBodyChange != null && onSaveNotificationBody != null) {
                AppTextField(
                    value = notificationBody,
                    onValueChange = onNotificationBodyChange,
                    label = NOTIFICATION_TEXT_LABEL,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                    onDone = onSaveNotificationBody,
                    modifier = Modifier.settingsTextFocusWithin(),
                )
            }
        }
    }
}

@Composable
private fun AppearanceGroup(
    keyHint: String,
    isFirst: Boolean,
    anchorModifier: Modifier,
    showThemePicker: Boolean,
    editionThemeId: String?,
    onEditionThemeSelect: ((String) -> Unit)?,
    editionLayoutId: String?,
    onEditionLayoutSelect: ((String) -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroupHeader(
            group = SettingsGroupId.Appearance,
            keyHint = keyHint,
            isFirst = isFirst,
            anchorModifier = anchorModifier,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            if (showThemePicker && editionThemeId != null && onEditionThemeSelect != null) {
                RadioPills(
                    label = THEME_LABEL,
                    options = EDITION_THEME_OPTIONS,
                    selected = ThemeMode.fromId(editionThemeId).id,
                    onSelect = onEditionThemeSelect,
                )
            }
            if (editionLayoutId != null && onEditionLayoutSelect != null) {
                RadioPills(
                    label = LAYOUT_LABEL,
                    options = EDITION_LAYOUT_OPTIONS,
                    selected = editionLayoutId,
                    onSelect = onEditionLayoutSelect,
                )
            }
        }
    }
}

/**
 * Reports to the key layer while focus is within an [AppTextField] or [hu.toliver.matutine.ui.components.AddField],
 * so typing digits `1`–`6` or `/` inside a field never triggers settings shortcuts.
 */
@Composable
internal fun Modifier.settingsTextFocusWithin(): Modifier {
    val tracker = LocalTextFocus.current
    val state = remember { TextFocusWithin() }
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

private class TextFocusWithin {
    var reported: Boolean = false
}
