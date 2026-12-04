package hu.toliver.matutine.edition

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.browser.openUrl
import hu.toliver.matutine.theme.EditionThemeColors
import hu.toliver.matutine.theme.LocalMatutineEditionTypography
import hu.toliver.matutine.theme.MatutineEditionTypography
import hu.toliver.matutine.ui.components.EmptyStateInlineIconSize
import hu.toliver.matutine.ui.components.Notice
import hu.toliver.matutine.ui.components.NoticeUnderlineOffset
import hu.toliver.matutine.ui.components.NoticeUnderlineThickness
import hu.toliver.matutine.ui.components.QuietButton
import hu.toliver.matutine.ui.components.SecondaryButton
import hu.toliver.matutine.ui.components.paper.EditionChoice
import hu.toliver.matutine.ui.components.paper.EditionSwitcher
import hu.toliver.matutine.ui.components.paper.Masthead
import hu.toliver.matutine.ui.components.paper.StatusLine
import hu.toliver.matutine.ui.components.shell.AdaptiveAppShell
import hu.toliver.matutine.ui.components.shell.AppBar
import hu.toliver.matutine.ui.components.shell.BarStart
import hu.toliver.matutine.ui.components.shell.Command
import hu.toliver.matutine.ui.components.shell.CommandField
import hu.toliver.matutine.ui.components.shell.CommandSource
import hu.toliver.matutine.ui.components.shell.MenuAction
import hu.toliver.matutine.ui.components.shell.MoreActions
import hu.toliver.matutine.ui.components.shell.ShellScope
import hu.toliver.matutine.ui.components.shell.commandSourceOf
import hu.toliver.matutine.ui.components.shell.rememberDocked
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.controlHeight
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.minTouchTarget
import hu.toliver.matutine.ui.theme.rememberIsWide
import hu.toliver.matutine.ui.theme.tween

/** The name the bar shows before the page has an edition of its own to name. */
private const val DEFAULT_MASTHEAD_NAME = "Matutine"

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
    modifier: Modifier = Modifier,
) {
    val typography = LocalMatutineEditionTypography.current
    // The width class, not the platform, decides the layout (D3). The layout id has no second
    // layout yet, so it only has to keep resolving.
    editionForceSingleColumnForLayout(editionLayoutId)

    val ready = state as? EditionUiState.Ready
    val actions = EditionBarActions(
        onSettings = if (readOnly) null else onOpenSettings,
        onAdmin = onOpenAdmin?.takeIf { readOnly },
        onNewEditionNow = if (!readOnly && ready != null) onNewEditionNow else null,
        generating = ready?.generating == true,
        onTypewriter = if (ready != null) onOpenTypewriter else null,
        onInterests = if (ready != null && menuShowsInterests) onOpenInterests else null,
    )
    val commands = remember(actions) { actions.commandSource() }
    val hasMasthead = state is EditionUiState.Ready || state is EditionUiState.MissingMorning
    val barName = ready?.edition?.mastheadName?.takeIf { it.isNotBlank() } ?: DEFAULT_MASTHEAD_NAME

    AdaptiveAppShell(
        modifier = modifier,
        commands = commands,
        bar = {
            EditionBar(
                name = barName,
                nameOnPage = hasMasthead,
                actions = actions,
                commands = commands,
            )
        },
    ) {
        when (state) {
            EditionUiState.Loading -> LoadingEdition()
            is EditionUiState.SampleLoadFailed -> SampleLoadError(onRetrySample, typography)
            is EditionUiState.MissingMorning -> EmptyFrontPage(
                generating = state.generating,
                notice = state.notice,
                actions = actions,
            )
            is EditionUiState.OtherError -> OtherError(state.message, typography)
            is EditionUiState.Ready -> EditionContent(
                edition = state.edition,
                generating = state.generating,
                notice = state.notice,
                actions = actions,
                taskSaved = state.taskSaved,
                showNoTopicLine = showNoTopicLine,
                onOpenInterests = onOpenInterests,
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
                typography = typography,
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
 * What the bar can do for the open state. A `null` action is not offered. Which of them are drawn
 * in the bar and which sit behind More is decided by the width class (spec section 4.1, "Bar per
 * width class").
 */
private data class EditionBarActions(
    val onSettings: (() -> Unit)?,
    val onAdmin: (() -> Unit)?,
    val onNewEditionNow: (() -> Unit)?,
    val generating: Boolean,
    val onTypewriter: (() -> Unit)?,
    val onInterests: (() -> Unit)?,
) {
    /** More holds Typewriter, New edition now (busy while generating) and Interests, in that order. */
    fun moreActions(): List<MenuAction> = buildList {
        onTypewriter?.let { add(MenuAction(TYPEWRITER_LABEL, MatutineIcons.Keyboard, it)) }
        onNewEditionNow?.let { add(MenuAction(NEW_EDITION_NOW_LABEL, MatutineIcons.Refresh, it, busy = generating)) }
        onInterests?.let { add(MenuAction(INTERESTS_LABEL, MatutineIcons.Tag, it)) }
    }

    /**
     * The command field's rows: the actions of the bar, so every one of them is reachable at
     * Expanded. Story 3.6 replaces this with the front page's full command list.
     */
    fun commandSource(): CommandSource {
        val commands = buildList {
            onSettings?.let { add(Command("settings", SETTINGS_LABEL, MatutineIcons.Sliders, run = it)) }
            onAdmin?.let { add(Command("admin", ADMIN_LABEL, MatutineIcons.Sliders, run = it)) }
            onNewEditionNow?.let { add(Command("new-edition", NEW_EDITION_NOW_LABEL, MatutineIcons.Refresh, run = it)) }
            onTypewriter?.let { add(Command("typewriter", TYPEWRITER_LABEL, MatutineIcons.Keyboard, run = it)) }
            onInterests?.let { add(Command("interests", INTERESTS_LABEL, MatutineIcons.Tag, run = it)) }
        }
        return if (commands.isEmpty()) CommandSource.None else commandSourceOf(commands)
    }
}

private const val SETTINGS_LABEL = "Settings"
private const val ADMIN_LABEL = "Admin"
private const val NEW_EDITION_NOW_LABEL = "New edition now"
private const val TYPEWRITER_LABEL = "Typewriter"
private const val INTERESTS_LABEL = "Interests"
private const val MORNING_EDITION_LABEL = "Today's morning edition"

/**
 * The pinned bar of the front page. The edition name docks into it after 70dp of scroll, when the
 * masthead is on the page ([nameOnPage]). At Expanded the actions are inline, with the command
 * field in the middle on a pointer; below that, Settings or Admin stays and the rest sits behind
 * More.
 */
@Composable
private fun ShellScope.EditionBar(
    name: String,
    nameOnPage: Boolean,
    actions: EditionBarActions,
    commands: CommandSource,
) {
    val docked = rememberDocked() && nameOnPage
    val commandField: (@Composable () -> Unit)? =
        if (commands !== CommandSource.None && inputKind == InputKind.Pointer) {
            { CommandField(source = commands, keys = emptyList()) }
        } else {
            null
        }
    AppBar(start = BarStart.Mark(name, docked), center = commandField) {
        if (widthClass == WidthClass.Expanded) {
            actions.onTypewriter?.let { QuietButton(TYPEWRITER_LABEL, it, icon = MatutineIcons.Keyboard) }
            actions.onNewEditionNow?.let {
                SecondaryButton(
                    NEW_EDITION_NOW_LABEL,
                    it,
                    icon = MatutineIcons.Refresh,
                    busy = actions.generating,
                )
            }
            ChromeLink(actions)
        } else {
            ChromeLink(actions)
            MoreActions(actions.moreActions())
        }
    }
}

/** Settings, or Admin on the web: the way out of every state. */
@Composable
private fun RowScope.ChromeLink(actions: EditionBarActions) {
    actions.onSettings?.let { QuietButton(SETTINGS_LABEL, it, icon = MatutineIcons.Sliders) }
    actions.onAdmin?.let { QuietButton(ADMIN_LABEL, it, icon = MatutineIcons.Sliders) }
}

@Composable
private fun LoadingEdition() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.s16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = EditionThemeColors.current.ink)
    }
}

@Composable
private fun SampleLoadError(
    onRetry: () -> Unit,
    typography: MatutineEditionTypography,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.s6),
    ) {
        Text(
            text = "The sample edition didn't load.",
            style = typography.body.copy(color = EditionThemeColors.current.ink),
        )
        Spacer(Modifier.height(Space.s4))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = EditionThemeColors.current.ink,
                contentColor = EditionThemeColors.current.paper,
            ),
            shape = RoundedCornerShape(4.dp),
        ) {
            Text(text = "Try again", style = typography.body.copy(color = EditionThemeColors.current.paper))
        }
    }
}

@Composable
private fun OtherError(message: String, typography: MatutineEditionTypography) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.s6),
    ) {
        Text(text = message, style = typography.body)
    }
}

@Composable
private fun EmptyFrontPage(
    generating: Boolean,
    notice: String?,
    actions: EditionBarActions,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Space.s4),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        Masthead(name = DEFAULT_MASTHEAD_NAME, date = "", isSample = false)
        StatusLine(generating = generating)
        if (!notice.isNullOrBlank()) {
            EditionNotice(notice, actions)
        }
    }
}

/** A notice with the way to fix it: Settings, or Admin on the web, when the target exists. */
@Composable
private fun EditionNotice(message: String, actions: EditionBarActions) {
    val settings = actions.onSettings
    val admin = actions.onAdmin
    when {
        settings != null -> Notice(message, actionLabel = SETTINGS_LABEL, onAction = settings)
        admin != null -> Notice(message, actionLabel = ADMIN_LABEL, onAction = admin)
        else -> Notice(message)
    }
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
    typography: MatutineEditionTypography,
) {
    val wide = editionUsesWideLayout(widthClass)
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
                    )
                }
            },
        )
        StatusLine(generating = generating)
        if (lightEdit != null) {
            LightEditStatusRow(lightEdit, typography)
        }
        if (!notice.isNullOrBlank()) {
            EditionNotice(notice, actions)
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
        if (!edition.isSample && showNoTopicLine && !readOnly) {
            NoTopicLine(onClick = onOpenInterests)
        }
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
                typography = typography,
            )
        } else {
            Spacer(Modifier.height(Space.s2))
            BriefingBlock(edition.briefing, typography, lightEdit)
            StoryBlock(edition.stories, typography, lightEdit)
            CalendarBlock(edition.events, calendarPermissionOff, onOpenCalendarPermission, typography, lightEdit)
            TaskBlock(
                tasks = edition.tasks,
                taskSaved = taskSaved,
                onToggleTask = onToggleTask,
                onAddTask = onAddTask,
                tasksReadOnly = tasksReadOnly,
                typography = typography,
            )
        }
    }
}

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
    typography: MatutineEditionTypography,
) {
    val wideWindow = rememberIsWide()
    val railWidth = editionRailWidth(wideWindow)
    val twoColumns = editionStoriesInTwoColumns(wideWindow, editionMainColumnWidth(contentWidth, railWidth))
    Spacer(Modifier.height(Space.s2))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Space.s4),
        ) {
            BriefingBlock(edition.briefing, typography, lightEdit)
            if (twoColumns) {
                StoryBlockTwoColumns(edition.stories, typography, lightEdit)
            } else {
                StoryBlock(edition.stories, typography, lightEdit)
            }
        }
        VerticalDivider(
            modifier = Modifier.fillMaxHeight(),
            thickness = 1.dp,
            color = EditionThemeColors.current.rule,
        )
        Column(
            modifier = Modifier.width(railWidth),
            verticalArrangement = Arrangement.spacedBy(Space.s4),
        ) {
            CalendarBlock(edition.events, calendarPermissionOff, onOpenCalendarPermission, typography, lightEdit)
            TaskBlock(
                tasks = edition.tasks,
                taskSaved = taskSaved,
                onToggleTask = onToggleTask,
                onAddTask = onAddTask,
                tasksReadOnly = tasksReadOnly,
                typography = typography,
            )
        }
    }
}

@Composable
private fun LightEditStatusRow(lightEdit: LightEditHooks, typography: MatutineEditionTypography) {
    if (lightEdit.error != null) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = lightEdit.error,
                style = typography.body.copy(color = EditionThemeColors.current.error),
            )
            TextButton(
                onClick = lightEdit.onDiscard,
                modifier = Modifier.heightIn(min = chromeControlMinHeight()),
                colors = ButtonDefaults.textButtonColors(contentColor = EditionThemeColors.current.ink),
            ) {
                Text(text = "Discard", style = typography.body.copy(color = EditionThemeColors.current.ink))
            }
        }
    } else if (lightEdit.saved) {
        Text(text = EditionTranscript.SAVED, style = typography.meta)
    }
}

@Composable
private fun BriefingBlock(briefing: String, typography: MatutineEditionTypography, lightEdit: LightEditHooks?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Briefing", typography)
        if (lightEdit != null) {
            LightEditLine(
                text = briefing,
                style = typography.briefing,
                resetKey = lightEdit.resetKey,
                singleLine = false,
                onCommit = { lightEdit.onCommit(LightEditField.Briefing, it) },
            )
        } else {
            Text(text = briefing, style = typography.briefing)
        }
    }
}

@Composable
private fun StoryBlock(
    stories: List<EditionStory>,
    typography: MatutineEditionTypography,
    lightEdit: LightEditHooks?,
) {
    if (stories.isEmpty()) {
        Text(text = EditionCopy.NO_STORIES, style = typography.body)
        return
    }
    StoryColumn(stories, typography, lightEdit)
}

@Composable
private fun StoryBlockTwoColumns(
    stories: List<EditionStory>,
    typography: MatutineEditionTypography,
    lightEdit: LightEditHooks?,
) {
    if (stories.isEmpty()) {
        Text(text = EditionCopy.NO_STORIES, style = typography.body)
        return
    }
    val (left, right) = storiesForTwoColumns(stories)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            StoryColumn(left, typography, lightEdit, storyOffset = 0)
        }
        Column(modifier = Modifier.weight(1f)) {
            StoryColumn(right, typography, lightEdit, storyOffset = left.size)
        }
    }
}

@Composable
private fun StoryColumn(
    stories: List<EditionStory>,
    typography: MatutineEditionTypography,
    lightEdit: LightEditHooks?,
    storyOffset: Int = 0,
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        if (stories.isEmpty()) {
            return
        }
        stories.forEachIndexed { index, story ->
            if (index > 0) {
                Spacer(Modifier.height(12.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))
            }
            StoryRow(story, typography, lightEdit, storyOffset + index)
        }
    }
}

@Composable
private fun StoryRow(
    story: EditionStory,
    typography: MatutineEditionTypography,
    lightEdit: LightEditHooks?,
    storyIndex: Int,
) {
    val headlineStyle = when (story.rank) {
        StoryRank.lead -> typography.leadCompact
        StoryRank.secondary -> typography.story
        StoryRank.note -> typography.note
    }
    val accessible = "${story.sourceName}: ${story.headline}"
    val touchTarget = if (LocalInputKind.current == InputKind.Touch) {
        Modifier.minimumInteractiveComponentSize()
    } else {
        Modifier
    }
    val openStory = lightEdit == null && story.sourceUrl.isNotBlank()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(touchTarget)
            .then(
                if (openStory) {
                    Modifier
                        .clickable { openUrl(story.sourceUrl) }
                        .semantics { contentDescription = accessible }
                } else {
                    Modifier
                },
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (lightEdit != null) {
            LightEditLine(
                text = story.headline,
                style = headlineStyle,
                resetKey = lightEdit.resetKey,
                onCommit = { lightEdit.onCommit(LightEditField.StoryHeadline(storyIndex), it) },
            )
            LightEditLine(
                text = story.sourceName,
                style = typography.meta,
                resetKey = lightEdit.resetKey,
                onCommit = { lightEdit.onCommit(LightEditField.StorySource(storyIndex), it) },
            )
            LightEditLine(
                text = story.deck,
                style = typography.body,
                resetKey = lightEdit.resetKey,
                singleLine = false,
                onCommit = { lightEdit.onCommit(LightEditField.StoryDeck(storyIndex), it) },
            )
        } else {
            Text(text = story.headline, style = headlineStyle)
            Text(
                text = story.sourceName,
                style = typography.meta,
            )
            Text(text = story.deck, style = typography.body)
        }
    }
}

@Composable
private fun CalendarBlock(
    events: List<EditionEvent>,
    calendarPermissionOff: Boolean,
    onOpenCalendarPermission: () -> Unit,
    typography: MatutineEditionTypography,
    lightEdit: LightEditHooks?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Calendar", typography)
        if (calendarPermissionOff) {
            TextButton(
                onClick = onOpenCalendarPermission,
                modifier = Modifier.heightIn(min = chromeControlMinHeight()),
                colors = ButtonDefaults.textButtonColors(contentColor = EditionThemeColors.current.ink),
            ) {
                Text(
                    text = EditionCopy.CALENDAR_PERMISSION_OFF,
                    style = typography.body.copy(color = EditionThemeColors.current.ink),
                )
            }
        }
        if (events.isEmpty()) {
            Text(text = EditionCopy.NO_EVENTS, style = typography.body)
        } else {
            events.forEachIndexed { index, event ->
                if (index > 0) {
                    Spacer(Modifier.height(8.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(8.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (lightEdit != null) {
                        LightEditLine(
                            text = event.title,
                            style = typography.body,
                            resetKey = lightEdit.resetKey,
                            onCommit = { lightEdit.onCommit(LightEditField.EventTitle(index), it) },
                        )
                        LightEditLine(
                            text = event.timeLabel,
                            style = typography.meta,
                            resetKey = lightEdit.resetKey,
                            onCommit = { lightEdit.onCommit(LightEditField.EventTime(index), it) },
                        )
                    } else {
                        Text(text = event.title, style = typography.body)
                        Text(text = event.timeLabel, style = typography.meta)
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskBlock(
    tasks: List<EditionTask>,
    taskSaved: Boolean,
    onToggleTask: (Int) -> Unit,
    onAddTask: (String) -> Unit,
    tasksReadOnly: Boolean,
    typography: MatutineEditionTypography,
) {
    var draft by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Tasks", typography)
        if (tasks.isEmpty()) {
            Text(text = EditionCopy.NO_TASKS, style = typography.body)
        } else {
            tasks.forEachIndexed { index, task ->
                TaskRow(
                    task,
                    typography,
                    onToggle = { onToggleTask(index) },
                    readOnly = tasksReadOnly,
                )
            }
        }
        if (!tasksReadOnly) {
            TaskAddLine(
                value = draft,
                onValueChange = { draft = it },
                onConfirm = {
                    onAddTask(draft)
                    draft = ""
                },
                typography = typography,
            )
        }
        if (taskSaved) {
            Text(text = EditionCopy.SAVED, style = typography.meta)
        }
    }
}

@Composable
private fun TaskAddLine(
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    typography: MatutineEditionTypography,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = chromeControlMinHeight()),
        textStyle = typography.body.copy(color = EditionThemeColors.current.ink),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onConfirm() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = EditionThemeColors.current.ink,
            unfocusedTextColor = EditionThemeColors.current.ink,
            focusedContainerColor = EditionThemeColors.current.paper,
            unfocusedContainerColor = EditionThemeColors.current.paper,
            focusedBorderColor = EditionThemeColors.current.ink,
            unfocusedBorderColor = EditionThemeColors.current.rule,
            cursorColor = EditionThemeColors.current.ink,
        ),
        shape = RoundedCornerShape(0.dp),
    )
}

@Composable
private fun TaskRow(
    task: EditionTask,
    typography: MatutineEditionTypography,
    onToggle: () -> Unit,
    readOnly: Boolean,
) {
    val touchTarget = if (LocalInputKind.current == InputKind.Touch) {
        Modifier.minimumInteractiveComponentSize()
    } else {
        Modifier
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .padding(vertical = 4.dp)
            .then(touchTarget)
            .then(
                if (readOnly) {
                    Modifier
                } else {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggle,
                    )
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .border(1.dp, EditionThemeColors.current.ink, RoundedCornerShape(0.dp))
                .then(
                    if (task.completed) {
                        Modifier.background(EditionThemeColors.current.ink)
                    } else {
                        Modifier
                    },
                ),
        )
        val titleStyle = if (task.completed) {
            typography.body.copy(textDecoration = TextDecoration.LineThrough)
        } else {
            typography.body
        }
        Text(text = task.title, style = titleStyle)
    }
}

@Composable
private fun SectionLabel(label: String, typography: MatutineEditionTypography) {
    Text(
        text = label.uppercase(),
        style = typography.kicker,
    )
}

@Composable
private fun HairlineDivider() {
    HorizontalDivider(thickness = 1.dp, color = EditionThemeColors.current.rule)
}
