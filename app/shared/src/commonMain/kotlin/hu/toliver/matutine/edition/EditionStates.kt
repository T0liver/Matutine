package hu.toliver.matutine.edition

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.ui.components.EmptyKind
import hu.toliver.matutine.ui.components.EmptyStateView
import hu.toliver.matutine.ui.components.Notice
import hu.toliver.matutine.ui.components.PrimaryButton
import hu.toliver.matutine.ui.components.SkeletonBlock
import hu.toliver.matutine.ui.components.Tone
import hu.toliver.matutine.ui.components.paper.Masthead
import hu.toliver.matutine.ui.components.paper.StatusLine
import hu.toliver.matutine.ui.components.shell.ShellBottomPadding
import hu.toliver.matutine.ui.components.shell.ShellScope
import hu.toliver.matutine.ui.components.shell.barHeight
import hu.toliver.matutine.ui.components.skeletonContainer
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.rememberIsWide

/*
 * The states of the front page that have no paper yet or no paper at all (spec section 4.1,
 * State checklist): the loading skeleton, the two errors and the missing morning edition. They
 * all sit on the shell's `bg`, the same ground as the paper, and the bar around them already
 * offers Settings only.
 */

/** The page rule under the briefing is 2dp, drawn in `ink`. */
private val PageRuleThickness: Dp = Space.s1 / 2

/** The shortest a centred error may be, so a very short window still leaves it room. */
private val ErrorMinHeight: Dp = Space.s20 * 4

/** What the skeleton's blocks measure, as fractions of the width they sit in. */
private const val MASTHEAD_FRACTION = 0.6f
private const val DATE_FRACTION = 0.4f
private const val SECTION_LABEL_FRACTION = 0.2f
private const val LAST_BRIEFING_LINE_FRACTION = 0.7f
private const val LEAD_SECOND_LINE_FRACTION = 0.8f
private const val SOURCE_FRACTION = 0.3f
private const val EVENT_TIME_FRACTION = 0.25f
private const val EVENT_TITLE_FRACTION = 0.7f

/** The briefing skeleton has three lines. */
private const val BRIEFING_LINES = 3

/** The rail skeleton has two event rows. */
private const val RAIL_EVENT_ROWS = 2

/**
 * The shape of the page while the edition loads: masthead, date, the status line at rest, the
 * briefing, the page rule and the lead; on Expanded a rail with two event rows. Flat `surf`
 * blocks that pulse, announced once as one indeterminate progress region.
 */
@Composable
internal fun ShellScope.LoadingEdition() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Space.s4)
            .skeletonContainer(),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        SkeletonBlock(null, lineHeightDp(MatutineTheme.type.masthead), Modifier.fillMaxWidth(MASTHEAD_FRACTION))
        SkeletonBlock(null, lineHeightDp(MatutineTheme.type.meta), Modifier.fillMaxWidth(DATE_FRACTION))
        StatusLine(generating = false)
        Spacer(Modifier.height(Space.s2))
        if (editionUsesWideLayout(widthClass)) {
            val railWidth = editionRailWidth(rememberIsWide())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s16)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                    SkeletonMain()
                }
                Column(modifier = Modifier.width(railWidth), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                    SkeletonRail()
                }
            }
        } else {
            SkeletonMain()
        }
    }
}

/** Section label, three briefing lines, the page rule, a two-line lead and its source. */
@Composable
private fun SkeletonMain() {
    val type = MatutineTheme.type
    SkeletonBlock(null, lineHeightDp(type.section), Modifier.fillMaxWidth(SECTION_LABEL_FRACTION))
    Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
        repeat(BRIEFING_LINES) { line ->
            val last = line == BRIEFING_LINES - 1
            SkeletonBlock(
                null,
                lineHeightDp(type.briefing),
                if (last) Modifier.fillMaxWidth(LAST_BRIEFING_LINE_FRACTION) else Modifier,
            )
        }
    }
    Box(modifier = Modifier.fillMaxWidth().height(PageRuleThickness).background(MatutineTheme.colors.ink))
    Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
        SkeletonBlock(null, lineHeightDp(type.lead))
        SkeletonBlock(null, lineHeightDp(type.lead), Modifier.fillMaxWidth(LEAD_SECOND_LINE_FRACTION))
    }
    SkeletonBlock(null, lineHeightDp(type.meta), Modifier.fillMaxWidth(SOURCE_FRACTION))
}

/** The rail: a section label and two events, each a time and a title. */
@Composable
private fun SkeletonRail() {
    val type = MatutineTheme.type
    SkeletonBlock(null, lineHeightDp(type.section), Modifier.fillMaxWidth(SECTION_LABEL_FRACTION))
    repeat(RAIL_EVENT_ROWS) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s1)) {
            SkeletonBlock(null, lineHeightDp(type.meta), Modifier.fillMaxWidth(EVENT_TIME_FRACTION))
            SkeletonBlock(null, lineHeightDp(type.ui), Modifier.fillMaxWidth(EVENT_TITLE_FRACTION))
        }
    }
}

@Composable
private fun lineHeightDp(style: TextStyle): Dp = with(LocalDensity.current) { style.lineHeight.toDp() }

/** The sample edition did not load: a full error with the one way forward, Try again. */
@Composable
internal fun ShellScope.SampleLoadError(message: String, onRetry: () -> Unit) {
    CenteredInViewport {
        EmptyStateView(
            message = message,
            kind = EmptyKind.Full,
            icon = MatutineIcons.Alert,
            tone = Tone.Error,
            action = { PrimaryButton("Try again", onRetry) },
        )
    }
}

/** Any other failure: the message, and Settings in the bar. */
@Composable
internal fun ShellScope.OtherError(message: String) {
    CenteredInViewport {
        EmptyStateView(
            message = message,
            kind = EmptyKind.Full,
            icon = MatutineIcons.Alert,
            tone = Tone.Error,
        )
    }
}

/**
 * No morning edition yet: the masthead without a date, the status line (sweeping while the
 * edition is being set) and the notice, and nothing else.
 */
@Composable
internal fun MissingMorning(
    generating: Boolean,
    notice: String?,
    onSettings: (() -> Unit)?,
    onAdmin: (() -> Unit)?,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Space.s4),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        Masthead(name = DEFAULT_MASTHEAD_NAME, date = "", isSample = false)
        StatusLine(generating = generating)
        if (!notice.isNullOrBlank()) {
            EditionNotice(notice, onSettings, onAdmin)
        }
    }
}

/** A notice with the way to fix it: Settings, or Admin on the web, when the target exists. */
@Composable
internal fun EditionNotice(message: String, onSettings: (() -> Unit)?, onAdmin: (() -> Unit)?) {
    when {
        onSettings != null -> Notice(message, actionLabel = SETTINGS_LABEL, onAction = onSettings)
        onAdmin != null -> Notice(message, actionLabel = ADMIN_LABEL, onAction = onAdmin)
        else -> Notice(message)
    }
}

/**
 * Centres [content] in the viewport below the bar. The shell's column scrolls, so a bare
 * `fillMaxSize` would only wrap; the height is the window less the bar, the status bar and the
 * 80dp the shell leaves under its content, so the error never makes the page scroll.
 */
@Composable
private fun ShellScope.CenteredInViewport(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val statusBar = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val height = (windowHeight - barHeight(widthClass) - statusBar - ShellBottomPadding)
        .coerceAtLeast(ErrorMinHeight)
    Box(modifier = Modifier.fillMaxWidth().height(height)) { content() }
}
