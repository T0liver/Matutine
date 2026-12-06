package hu.toliver.matutine.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.EditionCopy
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.SourceWeight
import hu.toliver.matutine.ui.components.AddField
import hu.toliver.matutine.ui.components.AppSwitch
import hu.toliver.matutine.ui.components.AppTextField
import hu.toliver.matutine.ui.components.DataCard
import hu.toliver.matutine.ui.components.EmptyStateView
import hu.toliver.matutine.ui.components.Hairline
import hu.toliver.matutine.ui.components.QuietButton
import hu.toliver.matutine.ui.components.SavedIndicator
import hu.toliver.matutine.ui.components.SecondaryButton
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
import hu.toliver.matutine.ui.components.paper.calendarEventsTodayLabel
import hu.toliver.matutine.ui.components.paper.calendarFailureText
import hu.toliver.matutine.ui.components.paper.countEventsForCalendar
import hu.toliver.matutine.ui.components.paper.countStoriesForFeed
import hu.toliver.matutine.ui.components.paper.feedFailureNotesByIndex
import hu.toliver.matutine.ui.components.paper.feedStoriesTodayLabel
import hu.toliver.matutine.ui.components.paper.sourceDisplayName
import hu.toliver.matutine.ui.components.paper.sourceHost
import hu.toliver.matutine.ui.components.paper.sourceWeightHelp
import hu.toliver.matutine.ui.components.SegmentedChoice
import hu.toliver.matutine.ui.components.shell.LocalShellContentAnchor
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.readingMeasure

/*
 * The Sources group of Settings (spec section 4.2.1): News feeds, the phone calendar row on
 * Android (D15), .ics calendar links, and one CalDAV account.
 */

internal const val NEWS_SUBHEADER = "News"
internal const val CALENDARS_SUBHEADER = "Calendars"
internal const val NO_FEEDS_YET =
    "No feeds yet. The front page shows the sample edition until you add one."
internal const val NO_CALENDARS_YET = "No calendars yet."
internal const val NEW_SOURCE_META = "New. It joins the next edition."

internal const val ADD_A_FEED_LABEL = "Add a feed"
internal const val FEED_PLACEHOLDER = "Feed or website address"
internal const val ADD_A_CALENDAR_LINK_LABEL = "Add a calendar link"
internal const val CALENDAR_LINK_PLACEHOLDER = "An .ics address"

internal const val ADDRESS_LABEL = "Address"
internal const val REMOVE_SOURCE_LABEL = "Remove"
internal const val CALENDAR_LINK_ROW_LABEL = "Calendar link"

internal const val PHONE_CALENDAR_NAME = "Phone calendar"
internal const val PHONE_CALENDAR_META = "Reads the calendars on this phone."

internal const val ADD_CALDAV_ACCOUNT_LABEL = "Add a CalDAV account"
internal const val ADD_ACCOUNT_LABEL = "Add account"
internal const val SAVE_ACCOUNT_LABEL = "Save account"
internal const val CANCEL_LABEL = "Cancel"
internal const val CALDAV_META_LABEL = "CalDAV"
internal const val CALDAV_URL_FIELD_LABEL = "URL"
internal const val CALDAV_URL_PLACEHOLDER = "https://"
internal const val CALDAV_USERNAME_FIELD_LABEL = "Username"
internal const val CALDAV_PASSWORD_FIELD_LABEL = "Password"

internal const val CALDAV_SOURCE_KEY = "caldav"

internal fun feedSourceKey(index: Int): String = "feed-$index"
internal fun calendarSourceKey(index: Int): String = "calendar-$index"

internal fun removedSourceMessage(name: String): String = "Removed $name."

internal fun sourceRowMeta(address: String, isNew: Boolean): String =
    if (isNew) NEW_SOURCE_META else address

/** A source listed in Settings that the command field's `"Go to: {source}"` rows can jump to. */
internal data class SettingsSourceTarget(
    val key: String,
    val name: String,
    val address: String = "",
    val icon: ImageVector = MatutineIcons.Rss,
)

/** Builds the ordered list of jumpable sources in `SourcesGroup`: feeds, calendar links, then saved CalDAV. */
internal fun buildSettingsSourceTargets(
    feedUrls: List<String>,
    calendarUrls: List<String>,
    savedCalDavUrl: String,
): List<SettingsSourceTarget> = buildList {
    feedUrls.forEachIndexed { index, url ->
        val host = sourceHost(url)
        if (host.isNotEmpty()) {
            add(SettingsSourceTarget(feedSourceKey(index), host, url, MatutineIcons.Rss))
        }
    }
    calendarUrls.forEachIndexed { index, url ->
        val host = sourceHost(url)
        if (host.isNotEmpty()) {
            add(SettingsSourceTarget(calendarSourceKey(index), host, url, MatutineIcons.Calendar))
        }
    }
    val calDavHost = sourceHost(savedCalDavUrl)
    if (calDavHost.isNotEmpty()) {
        add(SettingsSourceTarget(CALDAV_SOURCE_KEY, calDavHost, savedCalDavUrl, MatutineIcons.Calendar))
    }
}

private enum class RemovedSourceKind { Feed, Calendar, CalDav }

private data class RemovedSource(
    val kind: RemovedSourceKind,
    val index: Int,
    val url: String,
    val name: String,
    val token: Int,
    val calDavUsername: String = "",
    val calDavPassword: String = "",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SourcesGroup(
    headerSlot: @Composable (trailing: (@Composable () -> Unit)?) -> Unit,
    feedEntries: List<SourceEntry>,
    addingFeed: Boolean,
    newFeedUrls: Set<String>,
    feedError: String?,
    onAddFeed: (String) -> Unit,
    onRemoveFeed: (Int) -> Unit,
    onRestoreFeed: (Int, String) -> Unit,
    onFeedNameChange: (Int, String) -> Unit = { _, _ -> },
    onFeedWeightChange: (Int, SourceWeight) -> Unit = { _, _ -> },
    onFeedOnChange: (Int, Boolean) -> Unit = { _, _ -> },
    onRetryFeed: (Int) -> Unit = {},
    edition: Edition? = null,
    calendarEntries: List<SourceEntry> = emptyList(),
    addingCalendar: Boolean,
    newCalendarUrls: Set<String>,
    calendarError: String?,
    onAddCalendar: (String) -> Unit,
    onRemoveCalendar: (Int) -> Unit,
    onRestoreCalendar: (Int, String) -> Unit,
    onCalendarNameChange: (Int, String) -> Unit = { _, _ -> },
    onCalendarWeightChange: (Int, SourceWeight) -> Unit = { _, _ -> },
    onCalendarOnChange: (Int, Boolean) -> Unit = { _, _ -> },
    onClearCalDav: () -> Unit = {},
    onRestoreCalDav: (String, String, String) -> Unit = { _, _, _ -> },
    savedCalDavUrl: String,
    calDavUrl: String,
    onCalDavUrlChange: (String) -> Unit,
    calDavUsername: String,
    onCalDavUsernameChange: (String) -> Unit,
    calDavPassword: String,
    onCalDavPasswordChange: (String) -> Unit,
    calDavError: String?,
    onSaveCalDav: () -> Unit,
    onCancelCalDav: () -> Unit,
    sourcesSaveCount: Int,
    showPhoneCalendar: Boolean,
    calendarPermissionOff: Boolean,
    onOpenCalendarPermission: () -> Unit,
    expandedSourceKey: String?,
    onExpandedSourceKeyChange: (String?) -> Unit,
    sourceRowTops: MutableMap<String, Float>,
    onActiveUndoChange: ((() -> Unit)?) -> Unit,
) {
    val feedUrls = feedEntries.map { it.address }
    val calendarUrls = calendarEntries.map { it.address }
    val inputKind = LocalInputKind.current
    val pointerControls = inputKind == InputKind.Pointer
    val feedFailures = remember(feedEntries, edition) { feedFailureNotesByIndex(feedEntries, edition) }
    val anchor = LocalShellContentAnchor.current
    var undo by remember { mutableStateOf<RemovedSource?>(null) }
    var undoCounter by remember { mutableIntStateOf(0) }

    var pendingFeedAdd by remember { mutableStateOf<String?>(null) }
    var feedFieldResetKey by remember { mutableIntStateOf(0) }

    var pendingCalendarAdd by remember { mutableStateOf<String?>(null) }
    var calendarFieldResetKey by remember { mutableIntStateOf(0) }

    val hasSavedCalDav = savedCalDavUrl.isNotBlank()
    var calDavFormOpen by remember { mutableStateOf(false) }

    LaunchedEffect(hasSavedCalDav) {
        if (hasSavedCalDav) calDavFormOpen = false
    }

    LaunchedEffect(pendingFeedAdd, addingFeed, feedUrls, feedError) {
        val pending = pendingFeedAdd ?: return@LaunchedEffect
        if (addingFeed) return@LaunchedEffect
        if (feedError == null && pending in feedUrls) {
            feedFieldResetKey++
            pendingFeedAdd = null
        } else if (feedError != null) {
            pendingFeedAdd = null
        }
    }

    LaunchedEffect(pendingCalendarAdd, addingCalendar, calendarUrls, calendarError) {
        val pending = pendingCalendarAdd ?: return@LaunchedEffect
        if (addingCalendar) return@LaunchedEffect
        if (calendarError == null && pending in calendarUrls) {
            calendarFieldResetKey++
            pendingCalendarAdd = null
        } else if (calendarError != null) {
            pendingCalendarAdd = null
        }
    }

    val performUndo: (() -> Unit)? = undo?.let { current ->
        {
            undo = null
            when (current.kind) {
                RemovedSourceKind.Feed -> onRestoreFeed(current.index, current.url)
                RemovedSourceKind.Calendar -> onRestoreCalendar(current.index, current.url)
                RemovedSourceKind.CalDav -> onRestoreCalDav(current.url, current.calDavUsername, current.calDavPassword)
            }
        }
    }
    SideEffect {
        onActiveUndoChange(performUndo)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        headerSlot {
            SavedIndicator(visible = sourcesSaveCount > 0, eventKey = sourcesSaveCount)
        }

        Text(
            text = SourceWeightHelpLine,
            style = MatutineTheme.type.ui,
            color = MatutineTheme.colors.ink2,
            modifier = Modifier.readingMeasure(MatutineTheme.type.ui),
        )
        Spacer(Modifier.height(Space.s4))

        // News
        SubHeader(text = NEWS_SUBHEADER)
        if (feedUrls.isEmpty()) {
            DataCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = NO_FEEDS_YET,
                    style = MatutineTheme.type.ui,
                    color = MatutineTheme.colors.ink,
                    modifier = Modifier.readingMeasure(MatutineTheme.type.ui),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                feedEntries.forEachIndexed { index, entry ->
                    if (index > 0) Hairline()
                    val url = entry.address
                    val rowKey = feedSourceKey(index)
                    val displayName = sourceDisplayName(entry)
                    val expanded = expandedSourceKey == rowKey
                    val isNew = url in newFeedUrls
                    val rowBusy = addingFeed && index == feedEntries.lastIndex
                    val failureText = feedFailures[index]
                    val rowError = failureText != null
                    val rowPaused = !entry.on
                    val rowMeta = when {
                        isNew -> NEW_SOURCE_META
                        else -> feedStoriesTodayLabel(countStoriesForFeed(edition, entry))
                    }
                    SourceRow(
                        name = displayName,
                        meta = failureText ?: rowMeta,
                        monogram = { Monogram(text = displayName) },
                        expanded = expanded,
                        onToggle = {
                            onExpandedSourceKeyChange(if (expanded) null else rowKey)
                        },
                        error = rowError,
                        busy = rowBusy,
                        paused = rowPaused,
                        trailing = if (pointerControls && !rowBusy && !rowError && entry.on) {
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
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val content = anchor?.coordinates
                            if (content != null && content.isAttached && coords.isAttached) {
                                sourceRowTops[rowKey] = content.localPositionOf(coords, Offset.Zero).y
                            }
                        },
                        panel = {
                            if (!pointerControls && !rowError && entry.on) {
                                SourceWeightControl(
                                    weight = entry.weight,
                                    onWeightChange = { onFeedWeightChange(index, it) },
                                    showHelp = true,
                                    fillWidth = inputKind == InputKind.Touch,
                                )
                            } else if (pointerControls && entry.on) {
                                Text(
                                    text = sourceWeightHelp(entry.weight),
                                    style = MatutineTheme.type.ui,
                                    color = MatutineTheme.colors.ink2,
                                )
                            }
                            AppTextField(
                                value = entry.name,
                                onValueChange = { onFeedNameChange(index, it) },
                                label = SourceNameLabel,
                                modifier = Modifier.settingsTextFocusWithin(),
                            )
                            SourceAddressReadout(address = url)
                            AppSwitch(
                                checked = entry.on,
                                onCheckedChange = { onFeedOnChange(index, it) },
                                label = SourceUseThisLabel,
                            )
                            if (rowError) {
                                SecondaryButton(
                                    text = SourceTryAgainLabel,
                                    icon = MatutineIcons.Refresh,
                                    onClick = { onRetryFeed(index) },
                                )
                            }
                            SecondaryButton(
                                text = REMOVE_SOURCE_LABEL,
                                icon = MatutineIcons.Trash,
                                onClick = {
                                    onExpandedSourceKeyChange(null)
                                    undoCounter++
                                    undo = RemovedSource(
                                        kind = RemovedSourceKind.Feed,
                                        index = index,
                                        url = url,
                                        name = displayName,
                                        token = undoCounter,
                                    )
                                    onRemoveFeed(index)
                                },
                            )
                        },
                    )
                }
            }
        }

        val currentUndo = undo
        if (currentUndo != null && currentUndo.kind == RemovedSourceKind.Feed) {
            Spacer(Modifier.height(Space.s3))
            key(currentUndo.token) {
                UndoNotice(
                    message = removedSourceMessage(currentUndo.name),
                    onUndo = { performUndo?.invoke() },
                    onExpire = { if (undo?.token == currentUndo.token) undo = null },
                )
            }
        }

        Spacer(Modifier.height(Space.s4))
        key(feedFieldResetKey) {
            AddField(
                label = ADD_A_FEED_LABEL,
                addContentDescription = ADD_A_FEED_LABEL,
                placeholder = FEED_PLACEHOLDER,
                error = feedError,
                keyboardType = KeyboardType.Uri,
                busy = addingFeed,
                onAdd = { entry ->
                    pendingFeedAdd = entry
                    onAddFeed(entry)
                    false
                },
                modifier = Modifier.settingsTextFocusWithin(),
            )
        }

        // Calendars
        SubHeader(text = CALENDARS_SUBHEADER)
        val hasCalendarRows = showPhoneCalendar || calendarUrls.isNotEmpty() || hasSavedCalDav
        if (!hasCalendarRows) {
            EmptyStateView(message = NO_CALENDARS_YET)
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                var rowCount = 0
                if (showPhoneCalendar) {
                    rowCount++
                    SourceRow(
                        name = PHONE_CALENDAR_NAME,
                        meta = PHONE_CALENDAR_META,
                        monogram = { Monogram(icon = MatutineIcons.Phone) },
                        metaContent = if (calendarPermissionOff) {
                            {
                                QuietButton(
                                    text = EditionCopy.CALENDAR_PERMISSION_OFF,
                                    onClick = onOpenCalendarPermission,
                                    icon = MatutineIcons.Chevron,
                                )
                            }
                        } else {
                            null
                        },
                    )
                }

                calendarEntries.forEachIndexed { index, entry ->
                    if (rowCount > 0) Hairline()
                    rowCount++
                    val url = entry.address
                    val rowKey = calendarSourceKey(index)
                    val displayName = sourceDisplayName(entry)
                    val expanded = expandedSourceKey == rowKey
                    val isNew = url in newCalendarUrls
                    val rowPaused = !entry.on
                    val failureText = calendarFailureText(edition, entry)
                    val rowError = failureText != null
                    val eventCount = countEventsForCalendar(edition, entry)
                    val rowMeta = when {
                        isNew -> NEW_SOURCE_META
                        else -> calendarEventsTodayLabel(eventCount)
                    }
                    SourceRow(
                        name = displayName,
                        meta = failureText ?: rowMeta,
                        monogram = { Monogram(icon = MatutineIcons.Calendar) },
                        expanded = expanded,
                        onToggle = {
                            onExpandedSourceKeyChange(if (expanded) null else rowKey)
                        },
                        error = rowError,
                        paused = rowPaused,
                        trailing = if (pointerControls && !rowError && entry.on) {
                            {
                                SegmentedChoice(
                                    options = SourceWeightChoices,
                                    selected = entry.weight,
                                    onSelect = { onCalendarWeightChange(index, it) },
                                    contentDescription = SourceWeightLabel,
                                )
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val content = anchor?.coordinates
                            if (content != null && content.isAttached && coords.isAttached) {
                                sourceRowTops[rowKey] = content.localPositionOf(coords, Offset.Zero).y
                            }
                        },
                        panel = {
                            if (!pointerControls && !rowError && entry.on) {
                                SourceWeightControl(
                                    weight = entry.weight,
                                    onWeightChange = { onCalendarWeightChange(index, it) },
                                    showHelp = true,
                                    fillWidth = inputKind == InputKind.Touch,
                                )
                            } else if (pointerControls && !rowError && entry.on) {
                                Text(
                                    text = sourceWeightHelp(entry.weight),
                                    style = MatutineTheme.type.ui,
                                    color = MatutineTheme.colors.ink2,
                                )
                            }
                            AppTextField(
                                value = entry.name,
                                onValueChange = { onCalendarNameChange(index, it) },
                                label = SourceNameLabel,
                                modifier = Modifier.settingsTextFocusWithin(),
                            )
                            SourceAddressReadout(address = url)
                            AppSwitch(
                                checked = entry.on,
                                onCheckedChange = { onCalendarOnChange(index, it) },
                                label = SourceUseThisLabel,
                            )
                            SecondaryButton(
                                text = REMOVE_SOURCE_LABEL,
                                icon = MatutineIcons.Trash,
                                onClick = {
                                    onExpandedSourceKeyChange(null)
                                    undoCounter++
                                    undo = RemovedSource(
                                        kind = RemovedSourceKind.Calendar,
                                        index = index,
                                        url = url,
                                        name = displayName,
                                        token = undoCounter,
                                    )
                                    onRemoveCalendar(index)
                                },
                            )
                        },
                    )
                }

                if (hasSavedCalDav) {
                    if (rowCount > 0) Hairline()
                    val host = sourceHost(savedCalDavUrl)
                    val expanded = expandedSourceKey == CALDAV_SOURCE_KEY
                    val eventCount = edition?.events?.size ?: 0
                    SourceRow(
                        name = host,
                        meta = calendarEventsTodayLabel(eventCount) + " · $CALDAV_META_LABEL",
                        monogram = { Monogram(icon = MatutineIcons.Calendar) },
                        expanded = expanded,
                        onToggle = {
                            onExpandedSourceKeyChange(if (expanded) null else CALDAV_SOURCE_KEY)
                        },
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val content = anchor?.coordinates
                            if (content != null && content.isAttached && coords.isAttached) {
                                sourceRowTops[CALDAV_SOURCE_KEY] =
                                    content.localPositionOf(coords, Offset.Zero).y
                            }
                        },
                        panel = {
                            CalDavAccountFields(
                                calDavUrl = calDavUrl,
                                onCalDavUrlChange = onCalDavUrlChange,
                                calDavUsername = calDavUsername,
                                onCalDavUsernameChange = onCalDavUsernameChange,
                                calDavPassword = calDavPassword,
                                onCalDavPasswordChange = onCalDavPasswordChange,
                                calDavError = calDavError,
                                onSubmit = onSaveCalDav,
                            )
                            SecondaryButton(
                                text = SAVE_ACCOUNT_LABEL,
                                onClick = onSaveCalDav,
                            )
                            SecondaryButton(
                                text = REMOVE_SOURCE_LABEL,
                                icon = MatutineIcons.Trash,
                                onClick = {
                                    onExpandedSourceKeyChange(null)
                                    undoCounter++
                                    undo = RemovedSource(
                                        kind = RemovedSourceKind.CalDav,
                                        index = 0,
                                        url = savedCalDavUrl,
                                        name = host,
                                        token = undoCounter,
                                        calDavUsername = calDavUsername,
                                        calDavPassword = calDavPassword,
                                    )
                                    onClearCalDav()
                                },
                            )
                        },
                    )
                }
            }
        }

        if (
            currentUndo != null &&
            (currentUndo.kind == RemovedSourceKind.Calendar || currentUndo.kind == RemovedSourceKind.CalDav)
        ) {
            Spacer(Modifier.height(Space.s3))
            key(currentUndo.token) {
                UndoNotice(
                    message = removedSourceMessage(currentUndo.name),
                    onUndo = { performUndo?.invoke() },
                    onExpire = { if (undo?.token == currentUndo.token) undo = null },
                )
            }
        }

        Spacer(Modifier.height(Space.s4))
        key(calendarFieldResetKey) {
            AddField(
                label = ADD_A_CALENDAR_LINK_LABEL,
                addContentDescription = ADD_A_CALENDAR_LINK_LABEL,
                placeholder = CALENDAR_LINK_PLACEHOLDER,
                error = calendarError,
                keyboardType = KeyboardType.Uri,
                busy = addingCalendar,
                onAdd = { entry ->
                    pendingCalendarAdd = entry
                    onAddCalendar(entry)
                    false
                },
                modifier = Modifier.settingsTextFocusWithin(),
            )
        }

        if (!hasSavedCalDav) {
            Spacer(Modifier.height(Space.s4))
            if (calDavFormOpen || calDavError != null) {
                DataCard(modifier = Modifier.fillMaxWidth()) {
                    CalDavAccountFields(
                        calDavUrl = calDavUrl,
                        onCalDavUrlChange = onCalDavUrlChange,
                        calDavUsername = calDavUsername,
                        onCalDavUsernameChange = onCalDavUsernameChange,
                        calDavPassword = calDavPassword,
                        onCalDavPasswordChange = onCalDavPasswordChange,
                        calDavError = calDavError,
                        onSubmit = onSaveCalDav,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Space.s2),
                        verticalArrangement = Arrangement.spacedBy(Space.s2),
                    ) {
                        SecondaryButton(
                            text = ADD_ACCOUNT_LABEL,
                            onClick = onSaveCalDav,
                        )
                        QuietButton(
                            text = CANCEL_LABEL,
                            onClick = {
                                calDavFormOpen = false
                                onCancelCalDav()
                            },
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.padding(top = Space.s1)) {
                    SecondaryButton(
                        text = ADD_CALDAV_ACCOUNT_LABEL,
                        icon = MatutineIcons.Plus,
                        onClick = { calDavFormOpen = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceAddressReadout(address: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s1)) {
        Text(
            text = ADDRESS_LABEL,
            style = MatutineTheme.type.meta,
            color = MatutineTheme.colors.ink,
        )
        Text(
            text = address,
            style = MatutineTheme.type.ui,
            color = MatutineTheme.colors.ink2,
        )
    }
}

@Composable
private fun CalDavAccountFields(
    calDavUrl: String,
    onCalDavUrlChange: (String) -> Unit,
    calDavUsername: String,
    onCalDavUsernameChange: (String) -> Unit,
    calDavPassword: String,
    onCalDavPasswordChange: (String) -> Unit,
    calDavError: String?,
    onSubmit: () -> Unit,
) {
    AppTextField(
        value = calDavUrl,
        onValueChange = onCalDavUrlChange,
        label = CALDAV_URL_FIELD_LABEL,
        placeholder = CALDAV_URL_PLACEHOLDER,
        keyboardType = KeyboardType.Uri,
        imeAction = ImeAction.Next,
        modifier = Modifier.settingsTextFocusWithin(),
    )
    AppTextField(
        value = calDavUsername,
        onValueChange = onCalDavUsernameChange,
        label = CALDAV_USERNAME_FIELD_LABEL,
        keyboardType = KeyboardType.Text,
        imeAction = ImeAction.Next,
        modifier = Modifier.settingsTextFocusWithin(),
    )
    AppTextField(
        value = calDavPassword,
        onValueChange = onCalDavPasswordChange,
        label = CALDAV_PASSWORD_FIELD_LABEL,
        error = calDavError,
        password = true,
        imeAction = ImeAction.Done,
        onDone = onSubmit,
        modifier = Modifier.settingsTextFocusWithin(),
    )
}
