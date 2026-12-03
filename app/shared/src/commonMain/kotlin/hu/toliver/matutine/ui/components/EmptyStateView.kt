package hu.toliver.matutine.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.readingMeasure

/*
 * The empty state of the First Light design (spec section 3.5). Inline is one quiet line for a
 * list that has nothing yet ("No stories yet."). Full fills the content area for a screen that
 * has nothing to show, or that failed to load, and offers one action.
 */

/** How the empty state sits on the page. */
enum class EmptyKind { Inline, Full }

/** How the message should be read. [Error] is announced assertively and drawn with the alert icon. */
enum class Tone { Neutral, Error }

/** The Full state is at most 400dp wide. */
internal val EmptyStateMaxWidth: Dp = 400.dp

/** The mark above a Full state's title: a 48dp circle on `glide`. */
internal val EmptyStateMarkSize: Dp = 48.dp

/** The icon inside the mark: 24dp. */
internal val EmptyStateMarkIconSize: Dp = 24.dp

/** The icon beside an inline error: 16dp. */
internal val EmptyStateInlineIconSize: Dp = 16.dp

/** An inline line has 8dp above and below. */
internal val EmptyStateInlinePadding: Dp = Space.s2

/** 24dp between the message and the action of a Full state. */
internal val EmptyStateActionGap: Dp = Space.s6

/** 16dp between the mark and the title (or the message, when there is no title). */
internal val EmptyStateMarkGap: Dp = Space.s4

/** 8dp between the title and the message. */
internal val EmptyStateTitleGap: Dp = Space.s2

/** The message is `ink2`, and `ink` for an error, which the alert icon and the live region mark. */
internal fun emptyStateMessageColor(colors: MatutineColors, tone: Tone): Color =
    if (tone == Tone.Error) colors.ink else colors.ink2

/** The icon is `ink`, and `sig` for an error. */
internal fun emptyStateIconColor(colors: MatutineColors, tone: Tone): Color =
    if (tone == Tone.Error) colors.sig else colors.ink

/** An error interrupts a screen reader; a neutral state is not announced as a change. */
internal fun emptyStateLiveRegion(tone: Tone): LiveRegionMode? =
    if (tone == Tone.Error) LiveRegionMode.Assertive else null

/**
 * Says that there is nothing here, or that something failed.
 *
 * [EmptyKind.Inline] is the [message] on one line in `ui` and `ink2`, with 8dp above and below
 * (an error adds the alert icon). [EmptyKind.Full] centres in the space it is given, at most
 * 400dp wide: an optional mark with [icon] on `glide`, an optional [title], the [message], 24dp,
 * then [action]. Give a Full state `Modifier.fillMaxSize()` (or a weight) in the content area to
 * centre it vertically; in a scrolling column it takes only the height it needs.
 *
 * With [Tone.Error] the message is announced assertively.
 */
@Composable
fun EmptyStateView(
    message: String,
    modifier: Modifier = Modifier,
    kind: EmptyKind = EmptyKind.Inline,
    title: String? = null,
    icon: ImageVector? = null,
    tone: Tone = Tone.Neutral,
    action: (@Composable () -> Unit)? = null,
) {
    when (kind) {
        EmptyKind.Inline -> InlineEmptyState(message, modifier, tone)
        EmptyKind.Full -> FullEmptyState(message, modifier, title, icon, tone, action)
    }
}

@Composable
private fun InlineEmptyState(message: String, modifier: Modifier, tone: Tone) {
    val colors = MatutineTheme.colors
    val style = MatutineTheme.type.ui
    Row(
        modifier = modifier
            .readingMeasure(style)
            .padding(vertical = EmptyStateInlinePadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tone == Tone.Error) {
            Icon(
                imageVector = MatutineIcons.Alert,
                contentDescription = null,
                modifier = Modifier.size(EmptyStateInlineIconSize),
                tint = emptyStateIconColor(colors, tone),
            )
            Spacer(Modifier.width(Space.s2))
        }
        Text(
            text = message,
            style = style,
            color = emptyStateMessageColor(colors, tone),
            modifier = Modifier.messageSemantics(tone),
        )
    }
}

@Composable
private fun FullEmptyState(
    message: String,
    modifier: Modifier,
    title: String?,
    icon: ImageVector?,
    tone: Tone,
    action: (@Composable () -> Unit)?,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = EmptyStateMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                // Stands in for the paper Monogram (a later story): a 48dp circle on glide.
                Box(
                    modifier = Modifier
                        .size(EmptyStateMarkSize)
                        .background(colors.glide, MatutineShapes.full),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(EmptyStateMarkIconSize),
                        tint = emptyStateIconColor(colors, tone),
                    )
                }
                Spacer(Modifier.height(EmptyStateMarkGap))
            }
            if (title != null) {
                Text(
                    text = title,
                    style = type.title,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(EmptyStateTitleGap))
            }
            Text(
                text = message,
                style = type.ui,
                color = emptyStateMessageColor(colors, tone),
                textAlign = TextAlign.Center,
                modifier = Modifier.messageSemantics(tone),
            )
            if (action != null) {
                Spacer(Modifier.height(EmptyStateActionGap))
                action()
            }
        }
    }
}

/** An error message is a live region, so a screen reader reads it as soon as it appears. */
private fun Modifier.messageSemantics(tone: Tone): Modifier {
    val region = emptyStateLiveRegion(tone) ?: return this
    return this.semantics { liveRegion = region }
}
