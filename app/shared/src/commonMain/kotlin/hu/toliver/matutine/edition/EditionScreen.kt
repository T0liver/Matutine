package hu.toliver.matutine.edition

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.browser.openUrl
import hu.toliver.matutine.ui.components.AddField
import hu.toliver.matutine.ui.components.CheckRow
import hu.toliver.matutine.ui.components.EmptyStateInlineIconSize
import hu.toliver.matutine.ui.components.SavedIndicator
import hu.toliver.matutine.ui.components.NoticeUnderlineOffset
import hu.toliver.matutine.ui.components.NoticeUnderlineThickness
import hu.toliver.matutine.ui.components.EmptyStateView
import hu.toliver.matutine.ui.components.Hairline
import hu.toliver.matutine.ui.components.PrimaryButton
import hu.toliver.matutine.ui.components.QuietButton
import hu.toliver.matutine.ui.components.SectionHeader
import hu.toliver.matutine.ui.components.SecondaryButton
import hu.toliver.matutine.ui.components.SubHeader
import hu.toliver.matutine.ui.components.paper.EditionChoice
import hu.toliver.matutine.ui.components.paper.EditionSwitcher
import hu.toliver.matutine.ui.components.paper.EventRow
import hu.toliver.matutine.ui.components.paper.GlideBleed
import hu.toliver.matutine.ui.components.paper.GlideHighlight
import hu.toliver.matutine.ui.components.paper.Masthead
import hu.toliver.matutine.ui.components.paper.StatusLine
import hu.toliver.matutine.ui.components.paper.StoryBlock
import hu.toliver.matutine.ui.components.paper.scrollToReveal
import hu.toliver.matutine.ui.components.paper.storyBottomPadding
import hu.toliver.matutine.ui.components.paper.storyTopPadding
import hu.toliver.matutine.ui.components.shell.AdaptiveAppShell
import hu.toliver.matutine.ui.components.shell.AppBar
import hu.toliver.matutine.ui.components.shell.BarStart
import hu.toliver.matutine.ui.components.shell.CommandField
import hu.toliver.matutine.ui.components.shell.CommandSource
import hu.toliver.matutine.ui.components.shell.KeyBinding
import hu.toliver.matutine.ui.components.shell.LocalShellContentAnchor
import hu.toliver.matutine.ui.components.shell.LocalTextFocus
import hu.toliver.matutine.ui.components.shell.MenuAction
import hu.toliver.matutine.ui.components.shell.MoreActions
import hu.toliver.matutine.ui.components.shell.ShellScope
import hu.toliver.matutine.ui.components.shell.rememberDocked
import hu.toliver.matutine.ui.components.shell.stickyInScroll
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.LocalReducedMotion
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.ThemeMode
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.minTouchTarget
import hu.toliver.matutine.ui.theme.readingMeasure
import hu.toliver.matutine.ui.theme.rememberIsWide
import hu.toliver.matutine.ui.theme.tween
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** The name the bar shows before the page has an edition of its own to name. */
internal const val DEFAULT_MASTHEAD_NAME = "Matutine"

/** The light-edit action that drops the unsaved text (spec section 5). */
private const val DISCARD_LABEL = "Discard"

@Composable
fun EditionScreen(
    state: EditionUiState,
    onRetrySample: () -> Unit,
    onOpenSettings: () -> Unit,
    showNoTopicLine: Boolean,
    onOpenInterests: () -> Unit,
    onToggleTask: (Int) -> Unit,
    onAddTask: (String) -> Unit,
    calendarPermissionOff: Boolean = false,
    onOpenCalendarPermission: () -> Unit = {},
    editionLayoutId: String = DEFAULT_EDITION_LAYOUT,
    onOpenTypewriter: (() -> Unit)? = null,
    sameDayExtras: List<Edition> = emptyList(),
    onNewEditionNow: () -> Unit = {},
    onOpenExtra: (String) -> Unit = {},
    onOpenMorning: () -> Unit = {},
    readOnly: Boolean = false,
    tasksReadOnly: Boolean = readOnly,
    onOpenAdmin: (() -> Unit)? = null,
    lightEdit: LightEditHooks? = null,
    menuShowsInterests: Boolean = false,
    themeMode: ThemeMode? = null,
    onSelectTheme: ((ThemeMode) -> Unit)? = null,
    onOpenSources: () -> Unit = onOpenSettings,
    modifier: Modifier = Modifier,
) {
    val ready = state as? EditionUiState.Ready
    val actions = EditionBarActions(
        onSettings = if (readOnly) null else onOpenSettings,
        onSources = if (readOnly) null else onOpenSources,
        onAdmin = onOpenAdmin?.takeIf { readOnly },
        onNewEditionNow = if (!readOnly && ready != null) onNewEditionNow else null,
        generating = ready?.generating == true,
        onTypewriter = if (ready != null) onOpenTypewriter else null,
        onInterests = if (ready != null && menuShowsInterests) onOpenInterests else null,
    )
    val noTopicAction = if (readOnly) onOpenAdmin else onOpenInterests
    val hasMasthead = state is EditionUiState.Ready || state is EditionUiState.MissingMorning
    val barName = ready?.edition?.mastheadName?.takeIf { it.isNotBlank() } ?: DEFAULT_MASTHEAD_NAME

    // The keys, the commands and the story cursor exist on pointer input only: on touch the key
    // layer does not run and the command field is not drawn.
    val pointer = LocalInputKind.current == InputKind.Pointer
    val stories = ready?.edition?.stories.orEmpty()
    val tasks = ready?.edition?.tasks.orEmpty()
    // A new cursor for new stories: it starts on no story, with no stale positions.
    val cursor = remember(stories) { StoryCursor() }
    val cursorEnabled = pointer && ready != null && lightEdit == null && stories.isNotEmpty()
    val addTaskFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val canAddTask = ready != null && !tasksReadOnly
    // One frame late: the typed character of the key that asked for focus has gone by then, so
    // "a" is not typed into the field it just focused.
    val focusAddTask: () -> Unit = {
        scope.launch {
            withFrameNanos { }
            try {
                addTaskFocus.requestFocus()
            } catch (_: IllegalStateException) {
                // The field has left the screen: there is nothing to focus.
            }
        }
    }
    val openStory: (EditionStory) -> Unit = { story -> openUrl(story.sourceUrl) }
    val cursorStory = cursor.index?.let { stories.getOrNull(it) }

    val keys = if (pointer) {
        editionKeyBindings(
            EditionKeyActions(
                cursorKeys = cursorEnabled,
                hasCursor = cursor.index != null,
                moveCursor = { delta -> cursor.index = nextStoryCursor(cursor.index, stories.size, delta) },
                clearCursor = { cursor.index = null },
                openCursorStory = cursorStory
                    ?.takeIf { cursorEnabled && it.sourceUrl.isNotBlank() }
                    ?.let { story -> { openStory(story) } },
                focusAddTask = focusAddTask.takeIf { canAddTask },
                openSettings = actions.onSettings ?: actions.onAdmin,
                settingsLabel = if (actions.onSettings != null) SETTINGS_LABEL else ADMIN_LABEL,
                openTypewriter = actions.onTypewriter,
            ),
        )
    } else {
        emptyList()
    }
    val commands = if (pointer) {
        editionCommandSource(
            EditionCommandSpec(
                onNewEditionNow = actions.onNewEditionNow,
                focusAddTask = focusAddTask.takeIf { canAddTask },
                onSettings = actions.onSettings,
                onAdmin = actions.onAdmin,
                onTypewriter = actions.onTypewriter,
                onInterests = actions.onInterests,
                onSources = actions.onSources,
                theme = themeMode,
                onSelectTheme = onSelectTheme,
                stories = stories,
                tasks = tasks,
                canOpenStories = lightEdit == null,
                onOpenStory = openStory,
                onToggleTask = onToggleTask,
                onAddTask = onAddTask.takeIf { canAddTask },
            ),
        )
    } else {
        CommandSource.None
    }

    AdaptiveAppShell(
        modifier = modifier,
        commands = commands,
        keys = keys,
        bar = {
            // Focus that reaches a bar button ends the cursor, so Enter presses the button.
            Box(modifier = Modifier.onFocusChanged { if (it.hasFocus) cursor.index = null }) {
                EditionBar(
                    name = barName,
                    nameOnPage = hasMasthead,
                    actions = actions,
                    commands = commands,
                    keys = keys,
                )
            }
        },
    ) {
        when (state) {
            EditionUiState.Loading -> LoadingEdition()
            is EditionUiState.SampleLoadFailed -> SampleLoadError(state.message, onRetrySample)
            is EditionUiState.MissingMorning -> MissingMorning(
                generating = state.generating,
                notice = state.notice,
                onSettings = actions.onSources,
                onAdmin = actions.onAdmin,
            )
            is EditionUiState.OtherError -> OtherError(state.message)
            is EditionUiState.Ready -> EditionContent(
                edition = state.edition,
                generating = state.generating,
                notice = state.notice,
                actions = actions,
                taskSaved = state.taskSaved,
                // The line goes to Interests, or on the web (read only) to Admin (D16).
                showNoTopicLine = showNoTopicLine && noTopicAction != null,
                onOpenInterests = noTopicAction ?: {},
                onToggleTask = onToggleTask,
                onAddTask = onAddTask,
                calendarPermissionOff = calendarPermissionOff,
                onOpenCalendarPermission = onOpenCalendarPermission,
                sameDayExtras = sameDayExtras,
                onOpenExtra = onOpenExtra,
                onOpenMorning = onOpenMorning,
                readOnly = readOnly,
                tasksReadOnly = tasksReadOnly,
                lightEdit = lightEdit,
                cursor = cursor.takeIf { cursorEnabled },
                addTaskFocus = addTaskFocus,
            )
        }
    }
}

data class LightEditHooks(
    val saved: Boolean,
    val error: String?,
    val resetKey: Int,
    val onCommit: (LightEditField, String) -> Unit,
    val onDiscard: () -> Unit,
)

/**
 * What the bar and notices can do for the open state. A `null` action is not offered. Which of
 * them are drawn in the bar and which sit behind More is decided by the width class (spec section
 * 4.1, "Bar per width class").
 */
internal data class EditionBarActions(
    val onSettings: (() -> Unit)?,
    val onSources: (() -> Unit)?,
    val onAdmin: (() -> Unit)?,
    val onNewEditionNow: (() -> Unit)?,
    val generating: Boolean,
    val onTypewriter: (() -> Unit)?,
    val onInterests: (() -> Unit)?,
) {
    /**
     * More holds Typewriter, New edition now (busy while generating) and Interests, in that
     * order. With a pointer the Typewriter row shows its key while the hints are visible.
     */
    fun moreActions(pointer: Boolean): List<MenuAction> = buildList {
        onTypewriter?.let {
            add(
                MenuAction(
                    TYPEWRITER_LABEL,
                    MatutineIcons.Keyboard,
                    it,
                    shortcut = TypewriterShortcut.takeIf { pointer },
                ),
            )
        }
        onNewEditionNow?.let { add(MenuAction(NEW_EDITION_NOW_LABEL, MatutineIcons.Refresh, it, busy = generating)) }
        onInterests?.let { add(MenuAction(INTERESTS_LABEL, MatutineIcons.Tag, it)) }
    }
}

internal const val SETTINGS_LABEL = "Settings"
internal const val ADMIN_LABEL = "Admin"
internal const val NEW_EDITION_NOW_LABEL = "New edition now"
internal const val TYPEWRITER_LABEL = "Typewriter"
internal const val INTERESTS_LABEL = "Interests"
private const val BRIEFING_LABEL = "Briefing"
private const val CALENDAR_LABEL = "Calendar"
private const val TASKS_LABEL = "Tasks"
internal const val ADD_A_TASK_LABEL = "Add a task"
private const val ADD_TASK_DESCRIPTION = "Add task"

/** The two day columns at Medium are 40dp apart, as the story columns are. */
private val EditionDayColumnGap: Dp = Space.s10

/** The rail stays 16dp below the bar while the stories scroll. */
private val EditionRailStickyInset: Dp = Space.s4

/**
 * Whether Calendar and Tasks take two columns under the stories: at Medium, when the content is
 * at least 600dp wide ([EditionTwoColumnMinWidth]). Expanded draws the rail instead, and Compact stacks them.
 */
internal fun editionDayInTwoColumns(widthClass: WidthClass, contentWidth: Dp): Boolean =
    widthClass == WidthClass.Medium && contentWidth >= EditionTwoColumnMinWidth
private const val MORNING_EDITION_LABEL = "Today's morning edition"

/**
 * The pinned bar of the front page. The edition name docks into it after 70dp of scroll, when the
 * masthead is on the page ([nameOnPage]). At Expanded the actions are inline, with the command
 * field in the middle on a pointer; below that, Settings or Admin stays and the rest sits behind
 * More. With a pointer the buttons show their keys while the hints are visible, and a "Press"
 * tooltip; New edition now has no key. The command field's key table lists [keys].
 */
@Composable
private fun ShellScope.EditionBar(
    name: String,
    nameOnPage: Boolean,
    actions: EditionBarActions,
    commands: CommandSource,
    keys: List<KeyBinding>,
) {
    val docked = rememberDocked() && nameOnPage
    val pointer = inputKind == InputKind.Pointer
    val commandField: (@Composable () -> Unit)? =
        if (commands !== CommandSource.None && pointer) {
            { CommandField(source = commands, keys = keys) }
        } else {
            null
        }
    AppBar(start = BarStart.Mark(name, docked), center = commandField) {
        if (widthClass == WidthClass.Expanded) {
            actions.onTypewriter?.let {
                QuietButton(
                    TYPEWRITER_LABEL,
                    it,
                    icon = MatutineIcons.Keyboard,
                    shortcut = TypewriterShortcut.takeIf { pointer },
                )
            }
            actions.onNewEditionNow?.let {
                SecondaryButton(
                    NEW_EDITION_NOW_LABEL,
                    it,
                    icon = MatutineIcons.Refresh,
                    busy = actions.generating,
                )
            }
            ChromeLink(actions, pointer)
        } else {
            ChromeLink(actions, pointer)
            MoreActions(actions.moreActions(pointer))
        }
    }
}

/** Settings, or Admin on the web: the way out of every state. The comma is its key. */
@Composable
private fun RowScope.ChromeLink(actions: EditionBarActions, pointer: Boolean) {
    val shortcut = SettingsShortcut.takeIf { pointer }
    actions.onSettings?.let { QuietButton(SETTINGS_LABEL, it, icon = MatutineIcons.Sliders, shortcut = shortcut) }
    actions.onAdmin?.let { QuietButton(ADMIN_LABEL, it, icon = MatutineIcons.Sliders, shortcut = shortcut) }
}

/** Source notes: one `sig` line each, with the alert icon. */
@Composable
private fun SourceNote(note: String) {
    val colors = MatutineTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = MatutineIcons.Alert,
            contentDescription = null,
            modifier = Modifier.padding(top = Space.s1).size(EmptyStateInlineIconSize),
            tint = colors.sig,
        )
        Text(text = note, style = MatutineTheme.type.ui, color = colors.sig)
    }
}

/**
 * "What do you want to read about?": a quiet button whose label is underlined, because it reads
 * as a link. The underline is drawn from the live colour (TextDecoration keeps the first
 * layout's colour on Desktop).
 */
@Composable
private fun NoTopicLine(onClick: () -> Unit) {
    val inputKind = LocalInputKind.current
    val colors = MatutineTheme.colors
    val shape = MatutineShapes.full
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val pointer = inputKind == InputKind.Pointer
    val none = colors.surf.copy(alpha = 0f)
    val target = when {
        pressed && pointer -> colors.press
        hovered && pointer -> colors.surf
        else -> none
    }
    val fill = animateColorAsState(target, animationSpec = tween(MatutineMotion.fast), label = "noTopicFill")
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val label = colors.ink
    Box(
        modifier = Modifier
            .heightIn(min = controlHeight(inputKind))
            .focusRing(shape)
            .clip(shape)
            .drawBehind { drawRect(fill.value) }
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = Role.Button,
                onClick = onClick,
            )
            .minTouchTarget()
            .padding(horizontal = Space.s3),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = EditionCopy.WHAT_DO_YOU_WANT_TO_READ_ABOUT,
            style = MatutineTheme.type.control,
            color = label,
            onTextLayout = { layout = it },
            modifier = Modifier.drawBehind {
                val result = layout ?: return@drawBehind
                val y = result.getLineBaseline(0) + NoticeUnderlineOffset.toPx()
                drawLine(
                    color = label,
                    start = Offset(result.getLineLeft(0), y),
                    end = Offset(result.getLineRight(0), y),
                    strokeWidth = NoticeUnderlineThickness.toPx(),
                )
            },
        )
    }
}

@Composable
private fun ShellScope.EditionContent(
    edition: Edition,
    generating: Boolean,
    notice: String?,
    actions: EditionBarActions,
    taskSaved: Boolean,
    showNoTopicLine: Boolean,
    onOpenInterests: () -> Unit,
    onToggleTask: (Int) -> Unit,
    onAddTask: (String) -> Unit,
    calendarPermissionOff: Boolean,
    onOpenCalendarPermission: () -> Unit,
    onOpenExtra: (String) -> Unit,
    onOpenMorning: () -> Unit,
    sameDayExtras: List<Edition>,
    readOnly: Boolean,
    tasksReadOnly: Boolean,
    lightEdit: LightEditHooks?,
    cursor: StoryCursor?,
    addTaskFocus: FocusRequester,
) {
    val wide = editionUsesWideLayout(widthClass)
    if (cursor != null) ScrollCursorIntoView(cursor)
    // The paper: the wash is drawn first, under the text, in the same scroll container.
    CompositionLocalProvider(LocalStoryCursor provides cursor) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (cursor == null) {
                        Modifier
                    } else {
                        // Focus that reaches the page (a link, the task field) ends the cursor, so
                        // Enter does what the focused control does.
                        Modifier
                            .onGloballyPositioned { cursor.paperPlaced(it) }
                            .onFocusChanged { if (it.hasFocus) cursor.index = null }
                    },
                ),
        ) {
            if (cursor != null) {
                GlideHighlight(target = cursor.target, modifier = Modifier.matchParentSize())
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space.s4),
                verticalArrangement = Arrangement.spacedBy(Space.s4),
            ) {
                Masthead(
                    name = edition.mastheadName,
                    date = edition.dateLine,
                    isSample = edition.isSample,
                    nameSlot = lightEdit?.let { hooks ->
                        { text, style ->
                            LightEditLine(
                                text = text,
                                style = style,
                                resetKey = hooks.resetKey,
                                onCommit = { hooks.onCommit(LightEditField.Masthead, it) },
                                modifier = Modifier.reportsTextFocusWithin(),
                            )
                        }
                    },
                    dateSlot = lightEdit?.let { hooks ->
                        { text, style ->
                            LightEditLine(
                                text = text,
                                style = style,
                                resetKey = hooks.resetKey,
                                onCommit = { hooks.onCommit(LightEditField.DateLine, it) },
                                modifier = Modifier.reportsTextFocusWithin(),
                            )
                        }
                    },
                )
                StatusLine(generating = generating)
                if (lightEdit != null) {
                    LightEditStatusRow(lightEdit, savedKey = edition)
                }
                if (!notice.isNullOrBlank()) {
                    EditionNotice(notice, actions.onSources, actions.onAdmin)
                }
                edition.sourceNotes.forEach { note -> SourceNote(note) }
                if (sameDayExtras.isNotEmpty() || edition.role == EditionRole.extra) {
                    val choices = remember(sameDayExtras) {
                        listOf(EditionChoice(null, MORNING_EDITION_LABEL)) +
                            sameDayExtras.map { EditionChoice(it.id, sameDayExtraLabel(it)) }
                    }
                    EditionSwitcher(
                        choices = choices,
                        currentId = edition.id.takeIf { edition.role == EditionRole.extra },
                        onOpenMorning = onOpenMorning,
                        onOpenExtra = onOpenExtra,
                    )
                }
                if (!edition.isSample && showNoTopicLine) {
                    NoTopicLine(onClick = onOpenInterests)
                }
                val onAddFeed = welcomeAddFeedAction(actions)
                if (wide) {
                    WideEditionBody(
                        edition = edition,
                        taskSaved = taskSaved,
                        onToggleTask = onToggleTask,
                        onAddTask = onAddTask,
                        calendarPermissionOff = calendarPermissionOff,
                        onOpenCalendarPermission = onOpenCalendarPermission,
                        tasksReadOnly = tasksReadOnly,
                        lightEdit = lightEdit,
                        addTaskFocus = addTaskFocus,
                        onAddFeed = onAddFeed,
                    )
                } else {
                    MainColumn(edition, twoColumns = false, lightEdit = lightEdit, onAddFeed = onAddFeed)
                    // Under the stories: two columns from 600dp of content, one under the other below it.
                    val dayBlocks: @Composable (Modifier) -> Unit = { blockModifier ->
                        CalendarBlock(
                            events = edition.events,
                            calendarPermissionOff = calendarPermissionOff,
                            onOpenCalendarPermission = onOpenCalendarPermission,
                            lightEdit = lightEdit,
                            modifier = blockModifier,
                        )
                        TasksBlock(
                            tasks = edition.tasks,
                            taskSaved = taskSaved,
                            onToggleTask = onToggleTask,
                            onAddTask = onAddTask,
                            tasksReadOnly = tasksReadOnly,
                            addTaskFocus = addTaskFocus,
                            modifier = blockModifier,
                        )
                    }
                    if (editionDayInTwoColumns(widthClass, contentWidth)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(EditionDayColumnGap),
                        ) { dayBlocks(Modifier.weight(1f)) }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) { dayBlocks(Modifier) }
                    }
                }
            }
        }
    }
}

/**
 * Scrolls the page so the story with the cursor is in view, over the same 340ms as the wash (a
 * jump under reduced motion). Nothing moves when the story is already in view. A new press
 * while it scrolls takes over from where it is.
 */
@Composable
private fun ShellScope.ScrollCursorIntoView(cursor: StoryCursor) {
    val anchor = LocalShellContentAnchor.current
    val density = LocalDensity.current
    val reduced = LocalReducedMotion.current
    val glide = tween<Float>(MatutineMotion.glide)
    val margin = with(density) { Space.s4.toPx() }
    val bleed = with(density) { GlideBleed.toPx() }
    LaunchedEffect(cursor, anchor) {
        snapshotFlow { cursor.index }.collectLatest { index ->
            val placement = index?.let(cursor::placement) ?: return@collectLatest
            val content = anchor?.coordinates ?: return@collectLatest
            if (!content.isAttached || !placement.coordinates.isAttached) return@collectLatest
            // maxValue is no limit before the first layout; then there is nothing to scroll.
            if (scrollState.maxValue == Int.MAX_VALUE) return@collectLatest
            val block = content.localBoundingBoxOf(placement.coordinates, clipBounds = false)
            val viewport = content.size.height - scrollState.maxValue
            val target = scrollToReveal(
                scroll = scrollState.value,
                viewport = viewport,
                top = block.top + placement.paddingTop - bleed,
                bottom = block.bottom - placement.paddingBottom + bleed,
                margin = margin,
            )
            if (target != scrollState.value) {
                if (reduced) scrollState.scrollTo(target) else scrollState.animateScrollTo(target, glide)
            }
        }
    }
}

/**
 * Reports to the key layer while focus is in this part of the page, so plain keys (J, A, the
 * comma) are left to the text field in it. The key layer's own [reportsTextFocus] listens for the
 * field itself; this one also covers a field inside a wrapper, which is where `AddField` and the
 * web's light-edit lines are put.
 */
@Composable
private fun Modifier.reportsTextFocusWithin(): Modifier {
    val tracker = LocalTextFocus.current
    val state = remember { TextFocusWithin() }
    DisposableEffect(tracker) {
        onDispose {
            // The field left the screen while it had focus.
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

/**
 * The wide body: the main column and the rail 64dp apart (the gap is space, there is no divider).
 * The rail holds Calendar then Tasks and stays in view while the stories scroll, when it is
 * shorter than the window.
 */
internal fun welcomeAddFeedAction(actions: EditionBarActions): (() -> Unit)? =
    actions.onSources ?: actions.onAdmin

@Composable
private fun ShellScope.WideEditionBody(
    edition: Edition,
    taskSaved: Boolean,
    onToggleTask: (Int) -> Unit,
    onAddTask: (String) -> Unit,
    calendarPermissionOff: Boolean,
    onOpenCalendarPermission: () -> Unit,
    tasksReadOnly: Boolean,
    lightEdit: LightEditHooks?,
    addTaskFocus: FocusRequester,
    onAddFeed: (() -> Unit)?,
) {
    val wideWindow = rememberIsWide()
    val railWidth = editionRailWidth(wideWindow)
    val twoColumns = editionStoriesInTwoColumns(wideWindow, editionMainColumnWidth(contentWidth, railWidth))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EditionRailGap),
    ) {
        Column(
            modifier = Modifier.weight(1f),
        ) {
            MainColumn(edition, twoColumns, lightEdit, onAddFeed)
        }
        Column(modifier = Modifier.width(railWidth).stickyInScroll(scrollState, EditionRailStickyInset)) {
            CalendarBlock(
                events = edition.events,
                calendarPermissionOff = calendarPermissionOff,
                onOpenCalendarPermission = onOpenCalendarPermission,
                lightEdit = lightEdit,
            )
            TasksBlock(
                tasks = edition.tasks,
                taskSaved = taskSaved,
                onToggleTask = onToggleTask,
                onAddTask = onAddTask,
                tasksReadOnly = tasksReadOnly,
                addTaskFocus = addTaskFocus,
            )
        }
    }
}

/**
 * The light-edit status row (spec section 4.1): the Saved indicator, or "Couldn't save. Your text
 * is still here." with the alert icon in `sig` and Discard. The row keeps one line of height at
 * rest, so "Saved." appearing and leaving never moves the page. [savedKey] changes with each
 * saved edition.
 */
@Composable
private fun LightEditStatusRow(lightEdit: LightEditHooks, savedKey: Any?) {
    val colors = MatutineTheme.colors
    val lineHeight = with(LocalDensity.current) { MatutineTheme.type.meta.lineHeight.toDp() }
    val error = lightEdit.error
    if (error != null) {
        Row(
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
                text = error,
                style = MatutineTheme.type.ui,
                color = colors.sig,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            QuietButton(text = DISCARD_LABEL, onClick = lightEdit.onDiscard)
        }
    } else {
        Box(modifier = Modifier.heightIn(min = lineHeight), contentAlignment = Alignment.CenterStart) {
            SavedIndicator(visible = lightEdit.saved, eventKey = savedKey)
        }
    }
}

/** The main column: the sample welcome (when a sample), the briefing, the page rule, then the stories in rank order. */
@Composable
private fun MainColumn(
    edition: Edition,
    twoColumns: Boolean,
    lightEdit: LightEditHooks?,
    onAddFeed: (() -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showsWelcomeBlock(edition.isSample)) {
            WelcomeBlock(onAddFeed = onAddFeed)
        }
        BriefingBlock(edition.briefing, lightEdit)
        Spacer(Modifier.height(Space.s6))
        Box(modifier = Modifier.fillMaxWidth().height(StoriesRuleThickness).background(MatutineTheme.colors.ink))
        Stories(edition.stories, twoColumns, lightEdit)
    }
}

@Composable
private fun WelcomeBlock(onAddFeed: (() -> Unit)?) {
    val colors = MatutineTheme.colors
    val openingStyle = MatutineTheme.type.briefing.copy(color = colors.ink)
    val readingStyle = MatutineTheme.type.reading.copy(color = colors.ink)
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(EditionCopy.WELCOME_HEADING)
        Text(
            text = EditionCopy.WELCOME_OPENING,
            style = openingStyle,
            modifier = Modifier.readingMeasure(openingStyle),
        )
        Spacer(Modifier.height(Space.s3))
        Text(
            text = EditionCopy.WELCOME_EXAMPLES,
            style = readingStyle,
            modifier = Modifier.readingMeasure(readingStyle),
        )
        SubHeader(EditionCopy.WELCOME_WHAT_TO_DO)
        InlineLinkText(
            text = EditionCopy.WELCOME_ADD_FEED_STEP,
            style = readingStyle,
            modifier = Modifier.readingMeasure(readingStyle),
        )
        Spacer(Modifier.height(Space.s3))
        Text(
            text = EditionCopy.WELCOME_GENERATE_STEP,
            style = readingStyle,
            modifier = Modifier.readingMeasure(readingStyle),
        )
        Spacer(Modifier.height(Space.s3))
        Text(
            text = EditionCopy.WELCOME_ERROR_STEP,
            style = readingStyle,
            modifier = Modifier.readingMeasure(readingStyle),
        )
        SubHeader(EditionCopy.WELCOME_WORTH_KNOWING)
        Text(
            text = EditionCopy.WELCOME_WORTH_KNOWING_BODY,
            style = readingStyle,
            modifier = Modifier.readingMeasure(readingStyle),
        )
        if (onAddFeed != null) {
            Spacer(Modifier.height(Space.s5))
            PrimaryButton(
                text = EditionCopy.WELCOME_ADD_FEED,
                onClick = onAddFeed,
                icon = MatutineIcons.Plus,
            )
        }
        Spacer(Modifier.height(Space.s6))
        Hairline()
    }
}

private val InlineMarkdownLink = Regex("""\[([^\]]+)]\((https?://[^)\s]+)\)""")

internal data class ParsedInlineLink(
    val plainText: String,
    val label: String,
    val url: String,
    val range: IntRange,
)

internal fun parseInlineMarkdownLink(text: String): ParsedInlineLink? {
    val match = InlineMarkdownLink.find(text) ?: return null
    val label = match.groupValues[1]
    val url = match.groupValues[2]
    val start = match.range.first
    val plain = text.substring(0, start) + label + text.substring(match.range.last + 1)
    return ParsedInlineLink(
        plainText = plain,
        label = label,
        url = url,
        range = start until (start + label.length),
    )
}

/**
 * Renders prose that may contain one inline `[label](url)` link so only the link text itself is
 * clickable and underlined (using the live `ink` colour, avoiding the Desktop `TextDecoration` cache).
 */
@Composable
private fun InlineLinkText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
) {
    val parsed = remember(text) { parseInlineMarkdownLink(text) }
    if (parsed == null) {
        Text(text = text, style = style, modifier = modifier)
        return
    }
    val linkColor = MatutineTheme.colors.ink
    val annotated = remember(parsed, linkColor) {
        buildAnnotatedString {
            append(parsed.plainText.substring(0, parsed.range.first))
            withLink(
                LinkAnnotation.Clickable(
                    tag = parsed.url,
                    styles = TextLinkStyles(style = SpanStyle(color = linkColor)),
                    linkInteractionListener = { openUrl(parsed.url) },
                ),
            ) {
                append(parsed.label)
            }
            append(parsed.plainText.substring(parsed.range.last + 1))
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = annotated,
        style = style,
        onTextLayout = { layout = it },
        modifier = modifier.drawBehind {
            val result = layout ?: return@drawBehind
            if (parsed.range.isEmpty()) return@drawBehind
            val firstLine = result.getLineForOffset(parsed.range.first)
            val lastLine = result.getLineForOffset(parsed.range.last)
            for (line in firstLine..lastLine) {
                val segStart = maxOf(parsed.range.first, result.getLineStart(line))
                val segEnd = minOf(parsed.range.last + 1, result.getLineEnd(line, visibleEnd = true))
                if (segEnd > segStart) {
                    val left = result.getBoundingBox(segStart).left
                    val right = result.getBoundingBox(segEnd - 1).right
                    val y = result.getLineBaseline(line) + NoticeUnderlineOffset.toPx()
                    drawLine(
                        color = linkColor,
                        start = Offset(left, y),
                        end = Offset(right, y),
                        strokeWidth = NoticeUnderlineThickness.toPx(),
                    )
                }
            }
        },
    )
}

@Composable
private fun BriefingBlock(briefing: String, lightEdit: LightEditHooks?) {
    val style = MatutineTheme.type.briefing.copy(color = MatutineTheme.colors.ink)
    SectionHeader(BRIEFING_LABEL)
    if (lightEdit != null) {
        LightEditLine(
            text = briefing,
            style = style,
            resetKey = lightEdit.resetKey,
            singleLine = false,
            modifier = Modifier.readingMeasure(style).reportsTextFocusWithin(),
            onCommit = { lightEdit.onCommit(LightEditField.Briefing, it) },
        )
    } else {
        Text(text = briefing, style = style, modifier = Modifier.readingMeasure(style))
    }
}

/**
 * The stories in the order they arrive (rank is data, the client never re-sorts). The lead spans
 * the column. The rest follow under hairlines, in one column or, when [twoColumns], split by
 * [storiesForTwoColumns] so reading goes down the left column and then the right.
 */
@Composable
private fun Stories(
    stories: List<EditionStory>,
    twoColumns: Boolean,
    lightEdit: LightEditHooks?,
) {
    if (stories.isEmpty()) {
        EmptyStateView(message = EditionCopy.NO_STORIES)
        return
    }
    val lead = stories.first()
    val rest = stories.drop(1)
    StoryItem(lead, 0, lightEdit)
    if (rest.isEmpty()) return
    Hairline()
    if (twoColumns) {
        val (left, right) = storiesForTwoColumns(rest)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.s10),
        ) {
            Column(modifier = Modifier.weight(1f)) { StoryColumn(left, 1, lightEdit) }
            Column(modifier = Modifier.weight(1f)) { StoryColumn(right, 1 + left.size, lightEdit) }
        }
    } else {
        StoryColumn(rest, 1, lightEdit)
    }
}

/** [stories] one under the other with a hairline between them; [firstIndex] is the first one's rank position. */
@Composable
private fun StoryColumn(
    stories: List<EditionStory>,
    firstIndex: Int,
    lightEdit: LightEditHooks?,
) {
    stories.forEachIndexed { index, story ->
        if (index > 0) Hairline()
        StoryItem(story, firstIndex + index, lightEdit)
    }
}

/**
 * One story at rank position [index]. With a cursor on the page (a pointer, no light edit) it
 * reports where it sits, so the wash can glide to it and the page can scroll it into view, and it
 * carries the cursor's underline and "Open" hint when J and K have brought the cursor here.
 */
@Composable
private fun StoryItem(story: EditionStory, index: Int, lightEdit: LightEditHooks?) {
    val cursor = LocalStoryCursor.current
    val density = LocalDensity.current
    val paddingTop = with(density) { storyTopPadding(story.rank).toPx() }
    val paddingBottom = with(density) { storyBottomPadding(story.rank).toPx() }
    val onOpen = story.sourceUrl.takeIf { it.isNotBlank() }?.let { url -> { openUrl(url) } }
    val modifier = if (cursor != null) {
        // Before the block's own padding, so the rectangle is the whole block.
        Modifier.onGloballyPositioned { cursor.report(index, it, paddingTop, paddingBottom) }
    } else if (lightEdit != null) {
        Modifier.reportsTextFocusWithin()
    } else {
        Modifier
    }
    StoryBlock(
        story = story,
        onOpen = onOpen,
        modifier = modifier,
        hasCursor = cursor?.index == index,
        lightEdit = lightEdit,
        storyIndex = index,
    )
}

/**
 * Calendar: the section heading, the permission button when the calendar is off, then one
 * [EventRow] per event under hairlines, or "No events today.".
 */
@Composable
private fun CalendarBlock(
    events: List<EditionEvent>,
    calendarPermissionOff: Boolean,
    onOpenCalendarPermission: () -> Unit,
    lightEdit: LightEditHooks?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(CALENDAR_LABEL)
        if (calendarPermissionOff) {
            QuietButton(
                text = EditionCopy.CALENDAR_PERMISSION_OFF,
                onClick = onOpenCalendarPermission,
                icon = MatutineIcons.Chevron,
            )
        }
        if (events.isEmpty()) {
            EmptyStateView(message = EditionCopy.NO_EVENTS)
        } else {
            events.forEachIndexed { index, event ->
                if (index > 0) Hairline()
                EventRow(
                    time = event.timeLabel,
                    title = event.title,
                    timeSlot = lightEdit?.let { hooks ->
                        { text, style ->
                            LightEditLine(
                                text = text,
                                style = style,
                                resetKey = hooks.resetKey,
                                onCommit = { hooks.onCommit(LightEditField.EventTime(index), it) },
                                modifier = Modifier.reportsTextFocusWithin(),
                            )
                        }
                    },
                    titleSlot = lightEdit?.let { hooks ->
                        { text, style ->
                            LightEditLine(
                                text = text,
                                style = style,
                                resetKey = hooks.resetKey,
                                onCommit = { hooks.onCommit(LightEditField.EventTitle(index), it) },
                                modifier = Modifier.reportsTextFocusWithin(),
                            )
                        }
                    },
                )
            }
        }
    }
}

/**
 * Tasks: the section heading with "Saved." after a save, one [CheckRow] per task (disabled when
 * [tasksReadOnly]) or "No tasks yet.", and the add field unless [tasksReadOnly].
 */
@Composable
private fun TasksBlock(
    tasks: List<EditionTask>,
    taskSaved: Boolean,
    onToggleTask: (Int) -> Unit,
    onAddTask: (String) -> Unit,
    tasksReadOnly: Boolean,
    addTaskFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(
            TASKS_LABEL,
            trailing = { SavedIndicator(visible = taskSaved, eventKey = tasks) },
        )
        if (tasks.isEmpty()) {
            EmptyStateView(message = EditionCopy.NO_TASKS)
        } else {
            tasks.forEachIndexed { index, task ->
                CheckRow(
                    text = task.title,
                    checked = task.completed,
                    onCheckedChange = { onToggleTask(index) },
                    enabled = !tasksReadOnly,
                )
            }
        }
        if (!tasksReadOnly) {
            AddField(
                label = ADD_A_TASK_LABEL,
                addContentDescription = ADD_TASK_DESCRIPTION,
                onAdd = { title ->
                    onAddTask(title)
                    true
                },
                // The key (A) and the "Add a task" command focus the field through this requester.
                // The field has no focus report of its own, so it is reported from around it.
                modifier = Modifier
                    .padding(top = Space.s3)
                    .focusRequester(addTaskFocus)
                    .reportsTextFocusWithin(),
            )
        }
    }
}
