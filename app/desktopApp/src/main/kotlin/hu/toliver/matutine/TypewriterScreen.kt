package hu.toliver.matutine

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.edition.TypewriterAsideWidth
import hu.toliver.matutine.edition.TypewriterEditorMaxWidthExpanded
import hu.toliver.matutine.edition.TypewriterEditorMaxWidthWide
import hu.toliver.matutine.edition.TypewriterPane
import hu.toliver.matutine.edition.TypewriterPauseMillis
import hu.toliver.matutine.edition.TypewriterRankGutterWidth
import hu.toliver.matutine.edition.TypewriterSavedBanner
import hu.toliver.matutine.edition.nextTypewriterSavedBanner
import hu.toliver.matutine.edition.typewriterShellMaxWidth
import hu.toliver.matutine.ui.components.Hairline
import hu.toliver.matutine.ui.components.KeyHint
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.PrimaryButton
import hu.toliver.matutine.ui.components.QuietButton
import hu.toliver.matutine.ui.components.SavedIndicator
import hu.toliver.matutine.ui.components.SavedVisibleMillis
import hu.toliver.matutine.ui.components.SecondaryButton
import hu.toliver.matutine.ui.components.SubHeader
import hu.toliver.matutine.ui.components.shell.AdaptiveAppShell
import hu.toliver.matutine.ui.components.shell.AppBar
import hu.toliver.matutine.ui.components.shell.BarStart
import hu.toliver.matutine.ui.components.shell.KeyBinding
import hu.toliver.matutine.ui.components.shell.reportsTextFocus
import hu.toliver.matutine.ui.components.shell.stickyInScroll
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.LocalWidthClass
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.rememberIsWide
import kotlinx.coroutines.delay

private const val TYPEWRITER_TITLE = "Typewriter"
private const val DONE_LABEL = "Done"
private const val DISCARD_CHANGES_LABEL = "Discard changes"
private const val TRY_AGAIN_LABEL = "Try again"
private const val SAVE_NOW_LABEL = "Save now"
private const val EDITOR_CONTENT_DESCRIPTION = "Edition"
private const val ASIDE_TITLE = "How the typewriter reads the page"

private val EscapeShortcut = KeyShortcut(key = Key.Escape, label = "Esc")
private val SaveNowShortcut = KeyShortcut(key = Key.S, ctrl = true, label = "Ctrl S")

@Composable
fun TypewriterScreen(pane: TypewriterPane) {
    val currentPane by rememberUpdatedState(pane)
    val widthClass = LocalWidthClass.current
    val isWide = rememberIsWide()
    val focusRequester = remember { FocusRequester() }
    var dirtyForPause by remember { mutableStateOf(false) }
    var savedBanner by remember { mutableStateOf(TypewriterSavedBanner()) }
    var manualSaveTrigger by remember { mutableIntStateOf(0) }
    var handledManualSaveTrigger by remember { mutableIntStateOf(0) }

    val triggerSaveNow: () -> Unit = {
        dirtyForPause = false
        manualSaveTrigger += 1
        currentPane.onSaveNow()
    }
    val triggerEscape: () -> Unit = {
        dirtyForPause = false
        currentPane.onEscape()
    }
    val triggerDiscard: () -> Unit = {
        dirtyForPause = false
        savedBanner = savedBanner.copy(shown = false)
        currentPane.onDiscard()
    }
    val handleTextChange: (String) -> Unit = { newText ->
        if (newText != currentPane.text) {
            dirtyForPause = true
            savedBanner = savedBanner.copy(shown = false)
        }
        currentPane.onTextChange(newText)
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    LaunchedEffect(pane.text, dirtyForPause) {
        if (!dirtyForPause) return@LaunchedEffect
        delay(TypewriterPauseMillis)
        dirtyForPause = false
        currentPane.onPause(pane.text)
    }
    LaunchedEffect(pane.saved, pane.error, manualSaveTrigger) {
        val manualRequested = manualSaveTrigger != handledManualSaveTrigger
        handledManualSaveTrigger = manualSaveTrigger
        savedBanner = nextTypewriterSavedBanner(
            current = savedBanner,
            saved = pane.saved,
            error = pane.error,
            forceShow = manualRequested,
        )
    }
    LaunchedEffect(savedBanner.shown, savedBanner.event) {
        if (savedBanner.shown) {
            delay(SavedVisibleMillis)
            savedBanner = savedBanner.copy(shown = false)
        }
    }

    val keys = remember {
        listOf(
            KeyBinding(SaveNowShortcut, SAVE_NOW_LABEL) { triggerSaveNow() },
            KeyBinding(EscapeShortcut, DONE_LABEL) { triggerEscape() },
        )
    }

    AdaptiveAppShell(
        keys = keys,
        maxContentWidth = typewriterShellMaxWidth(widthClass),
        bar = {
            Column(modifier = Modifier.fillMaxWidth().background(MatutineTheme.colors.bg)) {
                AppBar(
                    start = BarStart.Back(
                        title = TYPEWRITER_TITLE,
                        contentDescription = DONE_LABEL,
                        onBack = triggerEscape,
                        shortcut = EscapeShortcut,
                    ),
                    center = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            TypewriterStatus(
                                saved = savedBanner.shown,
                                saveEvent = savedBanner.event,
                                error = pane.error,
                                onTryAgain = triggerSaveNow,
                            )
                        }
                    },
                    actions = {
                        SecondaryButton(
                            text = DISCARD_CHANGES_LABEL,
                            onClick = triggerDiscard,
                            enabled = pane.canDiscard,
                        )
                        PrimaryButton(
                            text = DONE_LABEL,
                            onClick = triggerEscape,
                            shortcut = EscapeShortcut,
                        )
                    },
                )
                // AppBar hides its center slot below Expanded, so pin the Medium status strip
                // below AppBar outside the scroll container where editor focus cannot scroll it away.
                if (widthClass != WidthClass.Expanded && (savedBanner.shown || !pane.error.isNullOrBlank())) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter, vertical = Space.s2),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TypewriterStatus(
                            saved = savedBanner.shown,
                            saveEvent = savedBanner.event,
                            error = pane.error,
                            onTryAgain = triggerSaveNow,
                        )
                    }
                    Hairline()
                }
            }
        },
    ) {
        when {
            widthClass == WidthClass.Expanded && isWide -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s12),
                ) {
                    TypewriterSheet(
                        text = pane.text,
                        onTextChange = handleTextChange,
                        focusRequester = focusRequester,
                        editorMaxWidth = TypewriterEditorMaxWidthWide,
                        modifier = Modifier.weight(1f).padding(top = Space.s6),
                    )
                    TypewriterAside(
                        modifier = Modifier
                            .width(TypewriterAsideWidth)
                            .stickyInScroll(scrollState, Space.s4),
                    )
                }
            }
            widthClass == WidthClass.Expanded -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = Space.s6),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    TypewriterSheet(
                        text = pane.text,
                        onTextChange = handleTextChange,
                        focusRequester = focusRequester,
                        editorMaxWidth = TypewriterEditorMaxWidthExpanded,
                        modifier = Modifier
                            .widthIn(max = TypewriterRankGutterWidth + TypewriterEditorMaxWidthExpanded)
                            .fillMaxWidth(),
                    )
                }
            }
            else -> {
                TypewriterSheet(
                    text = pane.text,
                    onTextChange = handleTextChange,
                    focusRequester = focusRequester,
                    editorMaxWidth = null,
                    modifier = Modifier.fillMaxWidth().padding(top = Space.s6),
                )
            }
        }
    }
}

@Composable
private fun TypewriterStatus(
    saved: Boolean,
    saveEvent: Int,
    error: String?,
    onTryAgain: () -> Unit,
) {
    val colors = MatutineTheme.colors
    if (!error.isNullOrBlank()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = rememberVectorPainter(MatutineIcons.Alert),
                contentDescription = null,
                modifier = Modifier.size(Space.s4),
                colorFilter = ColorFilter.tint(colors.sig),
            )
            BasicText(
                text = error,
                style = MatutineTheme.type.ui.copy(color = colors.sig),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            QuietButton(text = TRY_AGAIN_LABEL, onClick = onTryAgain)
        }
    } else {
        SavedIndicator(visible = saved, eventKey = saveEvent)
    }
}

@Composable
private fun TypewriterSheet(
    text: String,
    onTextChange: (String) -> Unit,
    focusRequester: FocusRequester,
    editorMaxWidth: Dp?,
    modifier: Modifier = Modifier,
) {
    val colors = MatutineTheme.colors
    val editorMinHeight = Space.s20 * 4
    Row(modifier = modifier) {
        // Rank labels arrive in Story 4.2.
        Box(modifier = Modifier.width(TypewriterRankGutterWidth))
        val editorModifier = Modifier
            .weight(1f)
            .let { if (editorMaxWidth != null) it.widthIn(max = editorMaxWidth) else it }
            .heightIn(min = editorMinHeight)
            .focusRequester(focusRequester)
            .reportsTextFocus()
            .semantics { contentDescription = EDITOR_CONTENT_DESCRIPTION }
        BasicTextField(
            value = text,
            onValueChange = onTextChange,
            textStyle = MatutineTheme.type.reading.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.sig),
            modifier = editorModifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypewriterAside(modifier: Modifier = Modifier) {
    val colors = MatutineTheme.colors
    val textStyle = MatutineTheme.type.ui.copy(color = colors.ink2)
    Column(modifier = modifier) {
        SubHeader(ASIDE_TITLE)
        Hairline()
        AsideRuleText("A blank line starts a new block.")
        Hairline()
        AsideRuleText("Each story is a headline, its source, its text and its link.")
        Hairline()
        AsideRuleText("The ranks stay in place. Whichever story is first is the lead.")
        Hairline()
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Space.s3)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Alt Up, Alt Down move the story you’re in."
                },
            horizontalArrangement = Arrangement.spacedBy(Space.s2),
            verticalArrangement = Arrangement.spacedBy(Space.s1),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            KeyHint(keys = listOf("Alt", "Up"), alwaysVisible = true)
            KeyHint(keys = listOf("Alt", "Down"), alwaysVisible = true)
            BasicText(text = "move the story you’re in.", style = textStyle)
        }
        Hairline()
        AsideRuleText("Tasks start with [ ] when open and [x] when done.")
        Hairline()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Space.s3)
                .semantics(mergeDescendants = true) {
                    contentDescription = "It saves a second after you stop typing. Esc saves and goes back to the front page."
                },
            verticalArrangement = Arrangement.spacedBy(Space.s2),
        ) {
            BasicText(
                text = "It saves a second after you stop typing.",
                style = textStyle,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.s2),
                verticalAlignment = Alignment.Top,
            ) {
                KeyHint(keys = listOf("Esc"), alwaysVisible = true)
                BasicText(
                    text = "saves and goes back to the front page.",
                    style = textStyle,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AsideRuleText(text: String) {
    BasicText(
        text = text,
        style = MatutineTheme.type.ui.copy(color = MatutineTheme.colors.ink2),
        modifier = Modifier.fillMaxWidth().padding(vertical = Space.s3),
    )
}
