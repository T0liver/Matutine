package hu.toliver.matutine.admin

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import hu.toliver.matutine.edition.ADMIN_LABEL
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.EditionCopy
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.SourceWeight
import hu.toliver.matutine.settings.InterestChoices
import hu.toliver.matutine.ui.components.AddField
import hu.toliver.matutine.ui.components.AppSwitch
import hu.toliver.matutine.ui.components.AppTextField
import hu.toliver.matutine.ui.components.SegmentedChoice
import hu.toliver.matutine.ui.components.ChipSummaryRow
import hu.toliver.matutine.ui.components.DataCard
import hu.toliver.matutine.ui.components.GroupHeader
import hu.toliver.matutine.ui.components.Hairline
import hu.toliver.matutine.ui.components.KeyHint
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.PrimaryButton
import hu.toliver.matutine.ui.components.SavedIndicator
import hu.toliver.matutine.ui.components.SecondaryButton
import hu.toliver.matutine.ui.components.SkeletonBlock
import hu.toliver.matutine.ui.components.SubHeader
import hu.toliver.matutine.ui.components.UndoNotice
import hu.toliver.matutine.ui.components.paper.Monogram
import hu.toliver.matutine.ui.components.paper.SourceNameLabel
import hu.toliver.matutine.ui.components.paper.SourceRow
import hu.toliver.matutine.ui.components.paper.SourceTryAgainLabel
import hu.toliver.matutine.ui.components.paper.SourceUseThisLabel
import hu.toliver.matutine.ui.components.paper.SourceWeightChoices
import hu.toliver.matutine.ui.components.paper.SourceWeightControl
import hu.toliver.matutine.ui.components.paper.SourceWeightHelpLine
import hu.toliver.matutine.ui.components.paper.SourceWeightLabel
import hu.toliver.matutine.ui.components.paper.countStoriesForFeed
import hu.toliver.matutine.ui.components.paper.feedFailureNotesByIndex
import hu.toliver.matutine.ui.components.paper.feedStoriesTodayLabel
import hu.toliver.matutine.ui.components.paper.sourceDisplayName
import hu.toliver.matutine.ui.components.paper.sourceHost
import hu.toliver.matutine.ui.components.paper.sourceWeightHelp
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
import hu.toliver.matutine.ui.components.shell.ShellScope
import hu.toliver.matutine.ui.components.shell.commandSourceOf
import hu.toliver.matutine.ui.components.shell.queryWords
import hu.toliver.matutine.ui.components.shell.stickyInScroll
import hu.toliver.matutine.ui.components.shell.undoKeyBinding
import hu.toliver.matutine.ui.components.skeletonContainer
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.LocalReducedMotion
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.fieldHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.tween
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The five groups of Admin in display order (spec section 4.6). */
internal enum class AdminGroup(
    val id: String,
    val title: String,
    val key: Key,
    val keyNumber: String,
    val icon: ImageVector,
    val aliases: String,
) {
    Sources(
        id = "sources",
        title = "Sources",
        key = Key.One,
        keyNumber = "1",
        icon = MatutineIcons.Rss,
        aliases = "feeds news calendars caldav",
    ),
    MorningEdition(
        id = "morning-edition",
        title = "Morning edition",
        key = Key.Two,
        keyNumber = "2",
        icon = MatutineIcons.Sun,
        aliases = "generation time timezone",
    ),
    Briefing(
        id = "briefing",
        title = "Briefing",
        key = Key.Three,
        keyNumber = "3",
        icon = MatutineIcons.Sliders,
        aliases = "ai provider gemini key",
    ),
    SharedToken(
        id = "shared-token",
        title = "Shared token",
        key = Key.Four,
        keyNumber = "4",
        icon = MatutineIcons.Sliders,
        aliases = "token password",
    ),
    Interests(
        id = "interests",
        title = "Interests",
        key = Key.Five,
        keyNumber = "5",
        icon = MatutineIcons.Tag,
        aliases = "topics",
    ),
}

internal val AdminIndexWidth: Dp = Space.s20 * 2 + Space.s12 + Space.s1 / 2
internal val AdminFormMaxWidth: Dp = Space.s20 * 8

internal fun adminUsesMasterDetail(widthClass: WidthClass): Boolean = widthClass == WidthClass.Expanded

private const val RETURN_TO_EDITION_LABEL = "Return to the edition"
private const val GENERATE_LABEL = "Generate today's edition"
private const val INTERESTS_LABEL = "Interests"
private const val GO_TO_SECTION_LABEL = "Go to a section"
private const val GO_TO_PREFIX = "Go to: "
private const val UNDO_REMOVAL_LABEL = "Undo a removal"
private const val NO_TOPICS_YET = "No topics yet"
private const val NO_FEEDS_YET = "No feeds yet. The front page shows the sample edition until you add one."
private const val ADDRESS_LABEL = "Address"
private const val ADD_A_FEED_LABEL = "Add a feed"
private const val ADD_A_FEED_COMMAND_PREFIX = "Add a feed: "
private const val FEED_PLACEHOLDER = "Feed or website address"
private const val REMOVE_LABEL = "Remove"
private const val REMOVED_PREFIX = "Removed "
private const val REMOVED_SUFFIX = "."
private const val OPEN_QUOTE = "“"
private const val CLOSE_QUOTE = "”"
private const val NEWS_LABEL = "News"
private const val CALENDARS_LABEL = "Calendars"
private const val CALENDAR_LINK_LABEL = "Calendar link"
private const val CALENDAR_LINK_PLACEHOLDER = "An .ics address"
private const val CALDAV_LABEL = "CalDAV"
private const val CALDAV_URL_LABEL = "URL"
private const val CALDAV_URL_PLACEHOLDER = "https://"
private const val CALDAV_USERNAME_LABEL = "Username"
private const val CALDAV_PASSWORD_LABEL = "Password"
private const val GENERATION_TIME_LABEL = "Generation time"
private const val GENERATION_TIME_PLACEHOLDER = "07:00"
private const val TIMEZONE_LABEL = "Timezone"
private const val TIMEZONE_PLACEHOLDER = "Europe/Budapest"
private const val AI_PROVIDER_LABEL = "AI provider"
private const val GEMINI_KEY_LABEL = "Gemini key"
private const val GEMINI_KEY_HELP = "Without a key, the briefing is assembled from headlines."
private const val TOKEN_LABEL = "Token"

private const val ADMIN_DYNAMIC_MIN_QUERY = 2
private const val ADMIN_DYNAMIC_GO_TO_MAX = 3
private const val SKELETON_LABEL_FRACTION = 0.3f
private const val SKELETON_CHIP_ROW_FRACTION = 0.55f

internal val AdminGenerateShortcut: KeyShortcut = KeyShortcut(key = Key.Enter, ctrl = true, label = "Ctrl Enter")
internal val AdminBackShortcut: KeyShortcut = KeyShortcut(key = Key.Escape, label = "Esc")

internal fun adminKeyBindings(
    loading: Boolean,
    generating: Boolean,
    onJumpToGroup: (AdminGroup) -> Unit,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
    undoEnabled: Boolean = false,
    onUndo: () -> Unit = {},
): List<KeyBinding> = buildList {
    AdminGroup.entries.forEach { group ->
        add(
            KeyBinding(
                shortcut = KeyShortcut(key = group.key, label = group.keyNumber),
                label = GO_TO_SECTION_LABEL,
                enabled = true,
            ) { onJumpToGroup(group) },
        )
    }
    add(
        KeyBinding(
            shortcut = AdminGenerateShortcut,
            label = GENERATE_LABEL,
            enabled = !loading && !generating,
            run = onGenerate,
        ),
    )
    add(
        KeyBinding(
            shortcut = AdminBackShortcut,
            label = RETURN_TO_EDITION_LABEL,
            enabled = true,
            run = onBack,
        ),
    )
    add(
        undoKeyBinding(
            label = UNDO_REMOVAL_LABEL,
            enabled = undoEnabled,
            onUndo = onUndo,
        ),
    )
}

internal fun adminStaticCommands(
    loading: Boolean,
    generating: Boolean,
    onJumpToGroup: (AdminGroup) -> Unit,
    onOpenInterests: () -> Unit,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
): List<Command> = buildList {
    if (!loading && !generating) {
        add(
            Command(
                id = "generate",
                label = GENERATE_LABEL,
                icon = MatutineIcons.Refresh,
                shortcut = AdminGenerateShortcut,
                aliases = "new edition refresh",
                run = onGenerate,
            ),
        )
    }
    add(
        Command(
            id = "back",
            label = RETURN_TO_EDITION_LABEL,
            icon = MatutineIcons.Back,
            shortcut = AdminBackShortcut,
            aliases = "close edition",
            run = onBack,
        ),
    )
    add(
        Command(
            id = "interests",
            label = INTERESTS_LABEL,
            icon = MatutineIcons.Tag,
            aliases = "topics",
            run = onOpenInterests,
        ),
    )
    AdminGroup.entries.forEach { group ->
        add(
            Command(
                id = "go-${group.id}",
                label = GO_TO_PREFIX + group.title,
                icon = group.icon,
                shortcut = KeyShortcut(key = group.key, label = group.keyNumber),
                aliases = "${group.title.lowercase()} ${group.aliases}",
                run = { onJumpToGroup(group) },
            ),
        )
    }
}

internal fun adminFeedDisplayName(url: String): String =
    sourceHost(url).ifBlank { url.trim() }

internal fun adminFeedUndoMessage(name: String): String =
    "$REMOVED_PREFIX$name$REMOVED_SUFFIX"

internal fun adminVisibleFeedIndices(
    feedUrls: List<String>,
    failedPendingIndex: Int? = null,
    expandedIndex: Int? = null,
): List<Int> = feedUrls.indices.filter { index ->
    index != failedPendingIndex && (feedUrls[index].isNotBlank() || index == expandedIndex)
}

internal fun addFeedAtEnd(
    currentSize: Int,
    url: String,
    failedPendingIndex: Int? = null,
    onAddFeed: () -> Unit,
    onFeedUrlChange: (Int, String) -> Unit,
    onSaveFeed: () -> Unit,
): Int {
    if (failedPendingIndex != null) {
        onFeedUrlChange(failedPendingIndex, "")
    }
    onAddFeed()
    onFeedUrlChange(currentSize, url)
    onSaveFeed()
    return currentSize
}

internal fun isAdminAddFeedQuery(query: String): Boolean {
    val trimmed = query.trim()
    return trimmed.length >= ADMIN_DYNAMIC_MIN_QUERY &&
        '.' in trimmed &&
        trimmed.none { it.isWhitespace() } &&
        trimmed.any { it.isLetterOrDigit() }
}

internal fun adminDynamicFeedCommands(
    loading: Boolean,
    feedUrls: List<String>,
    query: String,
    failedPendingIndex: Int? = null,
    onOpenFeed: ((Int) -> Unit)? = null,
    onAddFeedUrl: ((String) -> Unit)? = null,
): List<Command> {
    if (loading) return emptyList()
    val trimmed = query.trim()
    if (trimmed.length < ADMIN_DYNAMIC_MIN_QUERY) return emptyList()
    val words = queryWords(trimmed)
    return buildList {
        if (onOpenFeed != null) {
            adminVisibleFeedIndices(feedUrls, failedPendingIndex)
                .filter { index ->
                    val url = feedUrls[index]
                    val host = adminFeedDisplayName(url)
                    val haystack = "$host $url".lowercase()
                    words.all { it in haystack }
                }
                .take(ADMIN_DYNAMIC_GO_TO_MAX)
                .forEach { index ->
                    val url = feedUrls[index]
                    val host = adminFeedDisplayName(url)
                    add(
                        Command(
                            id = "go-feed-$index",
                            label = GO_TO_PREFIX + host,
                            icon = MatutineIcons.Rss,
                            aliases = url,
                            run = { onOpenFeed(index) },
                        ),
                    )
                }
        }
        if (onAddFeedUrl != null && isAdminAddFeedQuery(trimmed)) {
            add(
                Command(
                    id = "add-feed-text",
                    label = ADD_A_FEED_COMMAND_PREFIX + OPEN_QUOTE + trimmed + CLOSE_QUOTE,
                    icon = MatutineIcons.Plus,
                    run = { onAddFeedUrl(trimmed) },
                ),
            )
        }
    }
}

internal fun adminCommandSource(
    loading: Boolean,
    generating: Boolean,
    onJumpToGroup: (AdminGroup) -> Unit,
    onOpenInterests: () -> Unit,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
    feedUrls: List<String> = emptyList(),
    failedPendingIndex: Int? = null,
    onOpenFeed: ((Int) -> Unit)? = null,
    onAddFeedUrl: ((String) -> Unit)? = null,
): CommandSource = commandSourceOf(
    adminStaticCommands(
        loading = loading,
        generating = generating,
        onJumpToGroup = onJumpToGroup,
        onOpenInterests = onOpenInterests,
        onGenerate = onGenerate,
        onBack = onBack,
    ),
) { query ->
    adminDynamicFeedCommands(
        loading = loading,
        feedUrls = feedUrls,
        query = query,
        failedPendingIndex = failedPendingIndex,
        onOpenFeed = onOpenFeed,
        onAddFeedUrl = onAddFeedUrl,
    )
}

internal fun adminTopicChips(topics: List<String>): List<Pair<String, Boolean>> {
    val known = InterestChoices.toSet()
    return topics
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { topic -> topic to (topic !in known) }
}

internal fun activeAdminGroupForScroll(
    scrollY: Int,
    groupTops: Map<AdminGroup, Int>,
    thresholdPx: Int,
): AdminGroup {
    val entries = AdminGroup.entries
    val target = scrollY + thresholdPx
    var active = entries.first()
    for (group in entries) {
        val top = groupTops[group] ?: continue
        if (top <= target) active = group
    }
    return active
}

@Composable
fun AdminScreen(
    feedUrls: List<String>,
    feedEntries: List<SourceEntry> = feedUrls.map { SourceEntry(address = it) },
    onFeedUrlChange: (Int, String) -> Unit,
    onFeedNameChange: (Int, String) -> Unit = { _, _ -> },
    onFeedWeightChange: (Int, SourceWeight) -> Unit = { _, _ -> },
    onFeedOnChange: (Int, Boolean) -> Unit = { _, _ -> },
    onRetryFeed: (Int) -> Unit = {},
    sourcesEdition: Edition? = null,
    feedError: String?,
    onSaveFeed: () -> Unit,
    onAddFeed: () -> Unit,
    onRemoveFeed: (Int) -> Unit,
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
    generationTime: String,
    onGenerationTimeChange: (String) -> Unit,
    generationTimeError: String?,
    onSaveGenerationTime: () -> Unit,
    timezone: String,
    onTimezoneChange: (String) -> Unit,
    onSaveTimezone: () -> Unit,
    aiProvider: String,
    geminiKey: String,
    onGeminiKeyChange: (String) -> Unit,
    onSaveGeminiKey: () -> Unit,
    sharedToken: String,
    onSharedTokenChange: (String) -> Unit,
    onSaveSharedToken: () -> Unit,
    onOpenInterests: () -> Unit,
    onGenerate: () -> Unit,
    generating: Boolean,
    onBack: () -> Unit,
    topics: List<String> = emptyList(),
    loading: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val pointer = LocalInputKind.current == InputKind.Pointer
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val scrollGlide = tween<Float>(MatutineMotion.glide)
    val groupTops = remember { mutableStateMapOf<AdminGroup, Int>() }
    val groupFocuses = remember { AdminGroup.entries.associateWith { FocusRequester() } }
    var activeGroup by remember { mutableStateOf(AdminGroup.Sources) }
    var isJumping by remember { mutableStateOf(false) }
    var pendingJump by remember { mutableStateOf<Pair<AdminGroup, Int>?>(null) }
    var jumpRequest by remember { mutableIntStateOf(0) }
    val feedTracker = remember { AdminFeedUiTracker() }
    var pendingUndo by remember { mutableStateOf<RemovedFeedUndo?>(null) }
    var undoCounter by remember { mutableIntStateOf(0) }

    val failedPendingIndex = feedTracker.failedPendingIndex(feedUrls, feedError)
    val visibleFeedIndices = adminVisibleFeedIndices(
        feedUrls = feedUrls,
        failedPendingIndex = failedPendingIndex,
        expandedIndex = feedTracker.expandedIndex,
    )

    LaunchedEffect(feedUrls, feedError) {
        feedTracker.sync(feedUrls, feedError)
    }

    val performAddFeed: (String) -> Unit = { rawUrl ->
        val entry = rawUrl.trim()
        if (entry.isNotEmpty()) {
            val newIndex = addFeedAtEnd(
                currentSize = feedUrls.size,
                url = entry,
                failedPendingIndex = failedPendingIndex,
                onAddFeed = onAddFeed,
                onFeedUrlChange = onFeedUrlChange,
                onSaveFeed = onSaveFeed,
            )
            feedTracker.latchedFailedPendingIndex = null
            feedTracker.lastAction = AdminFeedAction.Add
            feedTracker.pendingAddIndex = newIndex
            feedTracker.pendingAddUrl = entry
        }
    }

    val undoRemovedFeed: () -> Unit = {
        val undo = pendingUndo
        if (undo != null) {
            pendingUndo = null
            performAddFeed(undo.url)
        }
    }

    val runGenerate: () -> Unit = {
        feedTracker.clearAddTracking(feedUrls, feedError, nextAction = null, onFeedUrlChange = onFeedUrlChange)
        onGenerate()
    }

    val jumpToGroup: (AdminGroup) -> Unit = { group ->
        activeGroup = group
        jumpRequest += 1
        pendingJump = group to jumpRequest
    }

    val keys = if (pointer) {
        adminKeyBindings(
            loading = loading,
            generating = generating,
            onJumpToGroup = jumpToGroup,
            onGenerate = runGenerate,
            onBack = onBack,
            undoEnabled = pendingUndo != null,
            onUndo = undoRemovedFeed,
        )
    } else {
        emptyList()
    }
    val commands = if (pointer) {
        adminCommandSource(
            loading = loading,
            generating = generating,
            onJumpToGroup = jumpToGroup,
            onOpenInterests = onOpenInterests,
            onGenerate = runGenerate,
            onBack = onBack,
            feedUrls = feedUrls,
            failedPendingIndex = failedPendingIndex,
            onOpenFeed = { index ->
                feedTracker.expandedIndex = index
                jumpToGroup(AdminGroup.Sources)
            },
            onAddFeedUrl = { url ->
                jumpToGroup(AdminGroup.Sources)
                performAddFeed(url)
            },
        )
    } else {
        CommandSource.None
    }

    AdaptiveAppShell(
        modifier = modifier,
        keys = keys,
        commands = commands,
        bar = {
            AppBar(
                start = BarStart.Back(
                    title = ADMIN_LABEL,
                    contentDescription = RETURN_TO_EDITION_LABEL,
                    onBack = onBack,
                    shortcut = AdminBackShortcut.takeIf { pointer },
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
                primary = {
                    PrimaryButton(
                        text = GENERATE_LABEL,
                        onClick = runGenerate,
                        icon = MatutineIcons.Refresh,
                        enabled = !loading,
                        busy = generating,
                        shortcut = AdminGenerateShortcut.takeIf { pointer },
                        fillWidth = widthClass == WidthClass.Compact,
                    )
                },
                secondary = {
                    SecondaryButton(
                        text = RETURN_TO_EDITION_LABEL,
                        onClick = onBack,
                        enabled = !loading,
                        shortcut = AdminBackShortcut.takeIf { pointer },
                    )
                },
                note = if (generating) EditionCopy.SETTING_TODAYS_EDITION else null,
            )
        },
    ) {
        val topInsetPx = with(density) { Space.s4.roundToPx() }
        val spyThresholdPx = with(density) { Space.s12.roundToPx() }

        LaunchedEffect(pendingJump) {
            val (group, _) = pendingJump ?: return@LaunchedEffect
            isJumping = true
            try {
                withFrameNanos { }
                val top = groupTops[group]
                if (top != null && scrollState.maxValue != Int.MAX_VALUE) {
                    val target = (top - topInsetPx).coerceIn(0, scrollState.maxValue)
                    if (target != scrollState.value) {
                        if (reducedMotion) scrollState.scrollTo(target) else scrollState.animateScrollTo(target, scrollGlide)
                    }
                }
                requestFocusQuietly(groupFocuses.getValue(group))
            } finally {
                isJumping = false
            }
        }

        LaunchedEffect(scrollState) {
            snapshotFlow { scrollState.value }.collectLatest { scrollY ->
                if (!isJumping) {
                    activeGroup = activeAdminGroupForScroll(scrollY, groupTops, spyThresholdPx)
                }
            }
        }

        val formContent: @Composable (Modifier) -> Unit = { formModifier ->
            AdminForm(
                loading = loading,
                feedUrls = feedUrls,
                feedEntries = feedEntries,
                sourcesEdition = sourcesEdition,
                onFeedNameChange = onFeedNameChange,
                onFeedWeightChange = onFeedWeightChange,
                onFeedOnChange = onFeedOnChange,
                onRetryFeed = onRetryFeed,
                visibleFeedIndices = visibleFeedIndices,
                expandedFeedIndex = feedTracker.expandedIndex,
                onToggleFeedExpand = { index ->
                    feedTracker.expandedIndex = if (feedTracker.expandedIndex == index) null else index
                },
                onFeedUrlChange = { index, value ->
                    feedTracker.clearAddTracking(
                        feedUrls = feedUrls,
                        feedError = feedError,
                        nextAction = AdminFeedAction.Edit(index),
                        onFeedUrlChange = onFeedUrlChange,
                    )
                    onFeedUrlChange(index, value)
                },
                feedError = feedError,
                editErrorIndex = (feedTracker.lastAction as? AdminFeedAction.Edit)?.index?.takeIf { !feedError.isNullOrBlank() },
                addFeedError = feedError.takeIf { feedTracker.lastAction !is AdminFeedAction.Edit && !it.isNullOrBlank() },
                onSaveFeedRow = { index ->
                    feedTracker.clearAddTracking(
                        feedUrls = feedUrls,
                        feedError = feedError,
                        nextAction = AdminFeedAction.Edit(index),
                        onFeedUrlChange = onFeedUrlChange,
                    )
                    if (feedUrls.getOrNull(index).isNullOrBlank()) {
                        feedTracker.expandedIndex = null
                    }
                    onSaveFeed()
                },
                onAddFeedUrl = { entry ->
                    performAddFeed(entry)
                    true
                },
                onRemoveFeedRow = { index, url ->
                    feedTracker.clearAddTracking(
                        feedUrls = feedUrls,
                        feedError = feedError,
                        nextAction = null,
                        onFeedUrlChange = onFeedUrlChange,
                    )
                    val name = adminFeedDisplayName(url)
                    feedTracker.expandedIndex = null
                    undoCounter += 1
                    pendingUndo = RemovedFeedUndo(
                        url = url,
                        name = name,
                        eventId = undoCounter,
                    )
                    onRemoveFeed(index)
                },
                pendingUndo = pendingUndo,
                onUndoFeedRemoval = undoRemovedFeed,
                onExpireFeedUndo = { pendingUndo = null },
                calendarUrl = calendarUrl,
                onCalendarUrlChange = onCalendarUrlChange,
                calendarError = calendarError,
                onSaveCalendar = onSaveCalendar,
                calDavUrl = calDavUrl,
                onCalDavUrlChange = onCalDavUrlChange,
                calDavUsername = calDavUsername,
                onCalDavUsernameChange = onCalDavUsernameChange,
                calDavPassword = calDavPassword,
                onCalDavPasswordChange = onCalDavPasswordChange,
                calDavError = calDavError,
                onSaveCalDav = onSaveCalDav,
                generationTime = generationTime,
                onGenerationTimeChange = onGenerationTimeChange,
                generationTimeError = generationTimeError,
                onSaveGenerationTime = onSaveGenerationTime,
                timezone = timezone,
                onTimezoneChange = onTimezoneChange,
                onSaveTimezone = onSaveTimezone,
                aiProvider = aiProvider,
                geminiKey = geminiKey,
                onGeminiKeyChange = onGeminiKeyChange,
                onSaveGeminiKey = onSaveGeminiKey,
                sharedToken = sharedToken,
                onSharedTokenChange = onSharedTokenChange,
                onSaveSharedToken = onSaveSharedToken,
                topics = topics,
                onOpenInterests = onOpenInterests,
                groupFocuses = groupFocuses,
                onGroupPlaced = { group, top -> groupTops[group] = top },
                modifier = formModifier,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Space.s8),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (adminUsesMasterDetail(widthClass)) {
                Row(
                    modifier = Modifier
                        .widthIn(max = AdminIndexWidth + Space.s16 + AdminFormMaxWidth)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s16),
                ) {
                    AdminGroupIndex(
                        activeGroup = activeGroup,
                        onSelect = { group ->
                            scope.launch { jumpToGroup(group) }
                        },
                        modifier = Modifier
                            .width(AdminIndexWidth)
                            .stickyInScroll(scrollState, Space.s4),
                    )
                    formContent(
                        Modifier
                            .weight(1f)
                            .widthIn(max = AdminFormMaxWidth),
                    )
                }
            } else {
                formContent(
                    Modifier
                        .widthIn(max = AdminFormMaxWidth)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AdminGroupIndex(
    activeGroup: AdminGroup,
    onSelect: (AdminGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val rowHeight = controlHeight(inputKind)
    val groups = AdminGroup.entries
    val activeIndex = groups.indexOf(activeGroup).coerceAtLeast(0)
    val washOffset by animateDpAsState(
        targetValue = rowHeight * activeIndex,
        animationSpec = tween(MatutineMotion.glide),
        label = "adminIndexWash",
    )

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .offset { IntOffset(0, washOffset.roundToPx()) }
                .fillMaxWidth()
                .height(rowHeight)
                .background(colors.glide, MatutineShapes.sm),
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            groups.forEach { group ->
                AdminGroupIndexRow(
                    group = group,
                    active = group == activeGroup,
                    height = rowHeight,
                    onClick = { onSelect(group) },
                )
            }
        }
    }
}

@Composable
private fun AdminGroupIndexRow(
    group: AdminGroup,
    active: Boolean,
    height: Dp,
    onClick: () -> Unit,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val pointer = inputKind == InputKind.Pointer
    val none = colors.surf.copy(alpha = 0f)
    val targetFill = when {
        active -> none
        pressed && pointer -> colors.press
        hovered && pointer -> colors.surf
        else -> none
    }
    val fill = animateColorAsState(targetFill, animationSpec = tween(MatutineMotion.fast), label = "indexRowFill")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .focusRing(MatutineShapes.sm)
            .clip(MatutineShapes.sm)
            .drawBehind { drawRect(fill.value) }
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { selected = active }
            .padding(horizontal = Space.s3),
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = group.title,
            style = if (active) type.controlStrong else type.control,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (pointer) {
            KeyHint(keys = listOf(group.keyNumber))
        }
    }
}

@Composable
private fun AdminForm(
    loading: Boolean,
    feedUrls: List<String>,
    feedEntries: List<SourceEntry>,
    sourcesEdition: Edition?,
    onFeedNameChange: (Int, String) -> Unit,
    onFeedWeightChange: (Int, SourceWeight) -> Unit,
    onFeedOnChange: (Int, Boolean) -> Unit,
    onRetryFeed: (Int) -> Unit,
    visibleFeedIndices: List<Int>,
    expandedFeedIndex: Int?,
    onToggleFeedExpand: (Int) -> Unit,
    onFeedUrlChange: (Int, String) -> Unit,
    feedError: String?,
    editErrorIndex: Int?,
    addFeedError: String?,
    onSaveFeedRow: (Int) -> Unit,
    onAddFeedUrl: (String) -> Boolean,
    onRemoveFeedRow: (Int, String) -> Unit,
    pendingUndo: RemovedFeedUndo?,
    onUndoFeedRemoval: () -> Unit,
    onExpireFeedUndo: () -> Unit,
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
    generationTime: String,
    onGenerationTimeChange: (String) -> Unit,
    generationTimeError: String?,
    onSaveGenerationTime: () -> Unit,
    timezone: String,
    onTimezoneChange: (String) -> Unit,
    onSaveTimezone: () -> Unit,
    aiProvider: String,
    geminiKey: String,
    onGeminiKeyChange: (String) -> Unit,
    onSaveGeminiKey: () -> Unit,
    sharedToken: String,
    onSharedTokenChange: (String) -> Unit,
    onSaveSharedToken: () -> Unit,
    topics: List<String>,
    onOpenInterests: () -> Unit,
    groupFocuses: Map<AdminGroup, FocusRequester>,
    onGroupPlaced: (AdminGroup, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    var geminiSaved by remember { mutableStateOf(false) }
    var geminiSaveEvent by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier.then(if (loading) Modifier.skeletonContainer() else Modifier),
    ) {
        // 1. Sources
        AdminGroupBlock(
            group = AdminGroup.Sources,
            first = true,
            focusRequester = groupFocuses.getValue(AdminGroup.Sources),
            onPlaced = onGroupPlaced,
        ) {
            Text(
                text = SourceWeightHelpLine,
                style = type.ui,
                color = colors.ink2,
            )
            SubHeader(NEWS_LABEL)
            if (loading) {
                SkeletonFieldGroup(count = 1)
            } else {
                AdminFeedFields(
                    feedEntries = feedEntries,
                    sourcesEdition = sourcesEdition,
                    onFeedNameChange = onFeedNameChange,
                    onFeedWeightChange = onFeedWeightChange,
                    onFeedOnChange = onFeedOnChange,
                    onRetryFeed = onRetryFeed,
                    visibleFeedIndices = visibleFeedIndices,
                    expandedFeedIndex = expandedFeedIndex,
                    onToggleExpand = onToggleFeedExpand,
                    onFeedUrlChange = onFeedUrlChange,
                    feedError = feedError,
                    editErrorIndex = editErrorIndex,
                    addFeedError = addFeedError,
                    onSaveRow = onSaveFeedRow,
                    onAddFeedUrl = onAddFeedUrl,
                    onRemoveRow = onRemoveFeedRow,
                    pendingUndo = pendingUndo,
                    onUndo = onUndoFeedRemoval,
                    onUndoExpire = onExpireFeedUndo,
                )
            }
            SubHeader(CALENDARS_LABEL)
            if (loading) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                    SkeletonFieldGroup(count = 1)
                    Text(
                        text = CALDAV_LABEL,
                        style = type.sub,
                        color = colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                    SkeletonFieldGroup(count = 3)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                    AppTextField(
                        value = calendarUrl,
                        onValueChange = onCalendarUrlChange,
                        label = CALENDAR_LINK_LABEL,
                        error = calendarError,
                        placeholder = CALENDAR_LINK_PLACEHOLDER,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                        onDone = onSaveCalendar,
                        modifier = Modifier.reportsTextFocusWithin(),
                    )
                    DataCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = CALDAV_LABEL,
                            style = type.sub,
                            color = colors.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                        AppTextField(
                            value = calDavUrl,
                            onValueChange = onCalDavUrlChange,
                            label = CALDAV_URL_LABEL,
                            placeholder = CALDAV_URL_PLACEHOLDER,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.reportsTextFocusWithin(),
                        )
                        AppTextField(
                            value = calDavUsername,
                            onValueChange = onCalDavUsernameChange,
                            label = CALDAV_USERNAME_LABEL,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.reportsTextFocusWithin(),
                        )
                        AppTextField(
                            value = calDavPassword,
                            onValueChange = onCalDavPasswordChange,
                            label = CALDAV_PASSWORD_LABEL,
                            error = calDavError,
                            password = true,
                            imeAction = ImeAction.Done,
                            onDone = onSaveCalDav,
                            modifier = Modifier.reportsTextFocusWithin(),
                        )
                    }
                }
            }
        }

        // 2. Morning edition
        AdminGroupBlock(
            group = AdminGroup.MorningEdition,
            first = false,
            focusRequester = groupFocuses.getValue(AdminGroup.MorningEdition),
            onPlaced = onGroupPlaced,
        ) {
            if (loading) {
                SkeletonFieldGroup(count = 2)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                    AppTextField(
                        value = generationTime,
                        onValueChange = onGenerationTimeChange,
                        label = GENERATION_TIME_LABEL,
                        error = generationTimeError,
                        placeholder = GENERATION_TIME_PLACEHOLDER,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                        onDone = onSaveGenerationTime,
                        modifier = Modifier.reportsTextFocusWithin(),
                    )
                    AppTextField(
                        value = timezone,
                        onValueChange = onTimezoneChange,
                        label = TIMEZONE_LABEL,
                        placeholder = TIMEZONE_PLACEHOLDER,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                        onDone = onSaveTimezone,
                        modifier = Modifier.reportsTextFocusWithin(),
                    )
                }
            }
        }

        // 3. Briefing
        AdminGroupBlock(
            group = AdminGroup.Briefing,
            first = false,
            focusRequester = groupFocuses.getValue(AdminGroup.Briefing),
            onPlaced = onGroupPlaced,
            trailing = { SavedIndicator(visible = geminiSaved, eventKey = geminiSaveEvent) },
        ) {
            if (loading) {
                SkeletonFieldGroup(count = 2)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                    AppTextField(
                        value = aiProvider,
                        onValueChange = {},
                        label = AI_PROVIDER_LABEL,
                        readOnly = true,
                    )
                    AppTextField(
                        value = geminiKey,
                        onValueChange = {
                            geminiSaved = false
                            onGeminiKeyChange(it)
                        },
                        label = GEMINI_KEY_LABEL,
                        help = GEMINI_KEY_HELP,
                        password = true,
                        imeAction = ImeAction.Done,
                        onDone = {
                            onSaveGeminiKey()
                            geminiSaveEvent += 1
                            geminiSaved = true
                        },
                        modifier = Modifier.reportsTextFocusWithin(),
                    )
                }
            }
        }

        // 4. Shared token
        AdminGroupBlock(
            group = AdminGroup.SharedToken,
            first = false,
            focusRequester = groupFocuses.getValue(AdminGroup.SharedToken),
            onPlaced = onGroupPlaced,
        ) {
            if (loading) {
                SkeletonFieldGroup(count = 1)
            } else {
                AppTextField(
                    value = sharedToken,
                    onValueChange = onSharedTokenChange,
                    label = TOKEN_LABEL,
                    password = true,
                    imeAction = ImeAction.Done,
                    onDone = onSaveSharedToken,
                    modifier = Modifier.reportsTextFocusWithin(),
                )
            }
        }

        // 5. Interests
        AdminGroupBlock(
            group = AdminGroup.Interests,
            first = false,
            focusRequester = groupFocuses.getValue(AdminGroup.Interests),
            onPlaced = onGroupPlaced,
        ) {
            if (loading) {
                SkeletonBlock(
                    width = null,
                    height = controlHeight(inputKind),
                    shape = MatutineShapes.full,
                    modifier = Modifier.fillMaxWidth(SKELETON_CHIP_ROW_FRACTION),
                )
            } else {
                ChipSummaryRow(
                    chips = adminTopicChips(topics),
                    emptyLabel = NO_TOPICS_YET,
                    contentDescription = INTERESTS_LABEL,
                    onClick = onOpenInterests,
                )
            }
        }
    }
}

@Composable
private fun AdminGroupBlock(
    group: AdminGroup,
    first: Boolean,
    focusRequester: FocusRequester,
    onPlaced: (AdminGroup, Int) -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val anchor = LocalShellContentAnchor.current
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!first) {
            Spacer(Modifier.height(Space.s8))
            Hairline()
            Spacer(Modifier.height(Space.s8))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates ->
                    val contentCoords = anchor?.coordinates
                    if (contentCoords != null && contentCoords.isAttached && coordinates.isAttached) {
                        val top = contentCoords.localPositionOf(coordinates, Offset.Zero).y.roundToInt()
                        onPlaced(group, top)
                    }
                }
                .focusRing(MatutineShapes.sm)
                .focusRequester(focusRequester)
                .focusable()
                // The jump target is this box. Merge the heading into it so a screen reader
                // hears the group name when focus lands here.
                .semantics(mergeDescendants = true) { },
        ) {
            GroupHeader(
                text = group.title,
                keyHint = group.keyNumber,
                trailing = trailing,
                first = true,
            )
        }
        content()
    }
}

internal sealed interface AdminFeedAction {
    data object Add : AdminFeedAction
    data class Edit(val index: Int) : AdminFeedAction
}

internal class AdminFeedUiTracker {
    var expandedIndex: Int? by mutableStateOf(null)
    var lastAction: AdminFeedAction? by mutableStateOf(null)
    var pendingAddIndex: Int? by mutableStateOf(null)
    var pendingAddUrl: String? by mutableStateOf(null)
    var latchedFailedPendingIndex: Int? by mutableStateOf(null)

    fun failedPendingIndex(feedUrls: List<String>, feedError: String?): Int? {
        val candidate = latchedFailedPendingIndex ?: pendingAddIndex?.takeIf { index ->
            lastAction == AdminFeedAction.Add && !feedError.isNullOrBlank()
        }
        return candidate?.takeIf { index ->
            index in feedUrls.indices && feedUrls[index] == pendingAddUrl
        }
    }

    fun sync(feedUrls: List<String>, feedError: String?) {
        val pendingIndex = pendingAddIndex
        if (pendingIndex != null) {
            if (lastAction == AdminFeedAction.Add && !feedError.isNullOrBlank()) {
                if (pendingIndex in feedUrls.indices && feedUrls[pendingIndex] == pendingAddUrl) {
                    latchedFailedPendingIndex = pendingIndex
                }
            } else if (latchedFailedPendingIndex == null && feedError.isNullOrBlank()) {
                if (feedUrls.getOrNull(pendingIndex) != pendingAddUrl) {
                    pendingAddIndex = null
                    pendingAddUrl = null
                    if (lastAction == AdminFeedAction.Add) lastAction = null
                }
            }
        }
        val failedIndex = failedPendingIndex(feedUrls, feedError)
        val visible = adminVisibleFeedIndices(feedUrls, failedIndex, expandedIndex)
        if (expandedIndex != null && expandedIndex !in visible) {
            expandedIndex = null
        }
    }

    fun clearAddTracking(
        feedUrls: List<String>,
        feedError: String?,
        nextAction: AdminFeedAction?,
        onFeedUrlChange: (Int, String) -> Unit,
    ) {
        val failedIndex = failedPendingIndex(feedUrls, feedError)
        if (failedIndex != null) {
            onFeedUrlChange(failedIndex, "")
        }
        latchedFailedPendingIndex = null
        pendingAddIndex = null
        pendingAddUrl = null
        lastAction = nextAction
    }
}

private data class RemovedFeedUndo(
    val url: String,
    val name: String,
    val eventId: Int,
)

@Composable
private fun AdminFeedFields(
    feedEntries: List<SourceEntry>,
    sourcesEdition: Edition?,
    onFeedNameChange: (Int, String) -> Unit,
    onFeedWeightChange: (Int, SourceWeight) -> Unit,
    onFeedOnChange: (Int, Boolean) -> Unit,
    onRetryFeed: (Int) -> Unit,
    visibleFeedIndices: List<Int>,
    expandedFeedIndex: Int?,
    onToggleExpand: (Int) -> Unit,
    onFeedUrlChange: (Int, String) -> Unit,
    feedError: String?,
    editErrorIndex: Int?,
    addFeedError: String?,
    onSaveRow: (Int) -> Unit,
    onAddFeedUrl: (String) -> Boolean,
    onRemoveRow: (Int, String) -> Unit,
    pendingUndo: RemovedFeedUndo?,
    onUndo: () -> Unit,
    onUndoExpire: () -> Unit,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    val pointerControls = inputKind == InputKind.Pointer
    val feedFailures = remember(feedEntries, sourcesEdition) {
        feedFailureNotesByIndex(feedEntries, sourcesEdition)
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (visibleFeedIndices.isEmpty()) {
            DataCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = NO_FEEDS_YET,
                    style = type.ui,
                    color = colors.ink2,
                )
            }
        } else {
            visibleFeedIndices.forEachIndexed { displayIndex, index ->
                if (displayIndex > 0) Hairline()
                val entry = feedEntries[index]
                val url = entry.address
                val displayName = sourceDisplayName(entry)
                val editError = feedError.takeIf { editErrorIndex == index && !it.isNullOrBlank() }
                val editionFailure = feedFailures[index]
                val rowError = editError ?: editionFailure
                val rowPaused = !entry.on
                val rowMeta = feedStoriesTodayLabel(countStoriesForFeed(sourcesEdition, entry))
                key(index) {
                    SourceRow(
                        name = displayName,
                        meta = rowError ?: rowMeta,
                        monogram = { Monogram(text = displayName) },
                        expanded = expandedFeedIndex == index,
                        onToggle = { onToggleExpand(index) },
                        error = rowError != null,
                        paused = rowPaused,
                        trailing = if (pointerControls && rowError == null && entry.on) {
                            {
                                SegmentedChoice(
                                    options = SourceWeightChoices,
                                    selected = entry.weight,
                                    onSelect = { onFeedWeightChange(index, it) },
                                    contentDescription = SourceWeightLabel,
                                )
                            }
                        } else {
                            null
                        },
                        panel = {
                            if (!pointerControls && rowError == null && entry.on) {
                                SourceWeightControl(
                                    weight = entry.weight,
                                    onWeightChange = { onFeedWeightChange(index, it) },
                                    showHelp = true,
                                    fillWidth = inputKind == InputKind.Touch,
                                )
                            } else if (pointerControls && entry.on) {
                                Text(
                                    text = sourceWeightHelp(entry.weight),
                                    style = type.ui,
                                    color = colors.ink2,
                                )
                            }
                            AppTextField(
                                value = entry.name,
                                onValueChange = { onFeedNameChange(index, it) },
                                label = SourceNameLabel,
                                modifier = Modifier.reportsTextFocusWithin(),
                            )
                            AppTextField(
                                value = url,
                                onValueChange = { onFeedUrlChange(index, it) },
                                label = ADDRESS_LABEL,
                                error = editError,
                                placeholder = FEED_PLACEHOLDER,
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done,
                                onDone = { onSaveRow(index) },
                                modifier = Modifier.reportsTextFocusWithin(),
                            )
                            AppSwitch(
                                checked = entry.on,
                                onCheckedChange = { onFeedOnChange(index, it) },
                                label = SourceUseThisLabel,
                            )
                            if (rowError != null) {
                                SecondaryButton(
                                    text = SourceTryAgainLabel,
                                    icon = MatutineIcons.Refresh,
                                    onClick = { onRetryFeed(index) },
                                )
                            }
                            SecondaryButton(
                                text = REMOVE_LABEL,
                                onClick = { onRemoveRow(index, url) },
                                icon = MatutineIcons.Trash,
                            )
                        },
                    )
                }
            }
        }
        if (pendingUndo != null) {
            Spacer(Modifier.height(Space.s3))
            key(pendingUndo.eventId) {
                UndoNotice(
                    message = adminFeedUndoMessage(pendingUndo.name),
                    onUndo = onUndo,
                    onExpire = onUndoExpire,
                )
            }
        }
        Spacer(Modifier.height(Space.s4))
        AddField(
            label = ADD_A_FEED_LABEL,
            addContentDescription = ADD_A_FEED_LABEL,
            onAdd = onAddFeedUrl,
            placeholder = FEED_PLACEHOLDER,
            error = addFeedError,
            keyboardType = KeyboardType.Uri,
            modifier = Modifier.reportsTextFocusWithin(),
        )
    }
}

@Composable
private fun SkeletonFieldGroup(count: Int) {
    val labelHeight = lineHeightDp(MatutineTheme.type.meta)
    val boxHeight = fieldHeight(LocalInputKind.current)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        repeat(count) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
                SkeletonBlock(
                    width = null,
                    height = labelHeight,
                    modifier = Modifier.fillMaxWidth(SKELETON_LABEL_FRACTION),
                )
                SkeletonBlock(
                    width = null,
                    height = boxHeight,
                    shape = MatutineShapes.sm,
                )
            }
        }
    }
}

@Composable
private fun lineHeightDp(style: TextStyle): Dp = with(LocalDensity.current) { style.lineHeight.toDp() }

@Composable
private fun Modifier.reportsTextFocusWithin(): Modifier {
    val tracker = LocalTextFocus.current
    val state = remember { AdminTextFocusWithin() }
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

private class AdminTextFocusWithin {
    var reported: Boolean = false
}

private fun requestFocusQuietly(requester: FocusRequester) {
    try {
        requester.requestFocus()
    } catch (_: IllegalStateException) {
        // The target is not composed yet.
    }
}
