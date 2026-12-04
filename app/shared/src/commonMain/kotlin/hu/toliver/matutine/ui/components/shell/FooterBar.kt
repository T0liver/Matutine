package hu.toliver.matutine.ui.components.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.toliver.matutine.ui.components.Hairline
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass

/*
 * The footer of the First Light design (spec section 3.6): the screen's main action, pinned at
 * the bottom of Settings, Interests and Admin, so the reader never scrolls to find it.
 */

/** How the footer sets its parts. */
internal enum class FooterLayout {
    /** Compact: the note on its own line, then the primary action across the full width. */
    Stacked,

    /** Medium and Expanded: one row, the note at the start, the secondary and primary actions at the end. */
    Row,
}

/** Compact stacks the footer; Medium and Expanded set it in one row. */
internal fun footerLayoutFor(widthClass: WidthClass): FooterLayout = when (widthClass) {
    WidthClass.Compact -> FooterLayout.Stacked
    WidthClass.Medium, WidthClass.Expanded -> FooterLayout.Row
}

/**
 * The footer. Put it in the `footer` slot of [AdaptiveAppShell]: a `rule` hairline across the
 * top, `bg` behind, 16dp above and below, and the row as wide as the content.
 *
 * [primary] is the one filled button of the screen. On Compact it spans the full width, and
 * [secondary] is not shown, because the bar's back button does the same thing. On Medium and
 * Expanded [note] sits at the start and [secondary] and [primary] at the end, 8dp apart.
 */
@Composable
fun ShellScope.FooterBar(
    primary: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    secondary: (@Composable () -> Unit)? = null,
    note: String? = null,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    Column(modifier = modifier.fillMaxWidth().background(colors.bg)) {
        Hairline()
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Box(
                modifier = Modifier
                    .widthIn(max = contentWidth + gutter * 2)
                    .fillMaxWidth()
                    .padding(horizontal = gutter, vertical = Space.s4),
            ) {
                when (footerLayoutFor(widthClass)) {
                    FooterLayout.Stacked -> Column(verticalArrangement = Arrangement.spacedBy(Space.s3)) {
                        if (note != null) {
                            Text(text = note, style = type.ui, color = colors.ink2)
                        }
                        // The minimum width passes down, so a button fills the row without being asked to.
                        Box(modifier = Modifier.fillMaxWidth(), propagateMinConstraints = true) { primary() }
                    }
                    FooterLayout.Row -> Row(
                        horizontalArrangement = Arrangement.spacedBy(Space.s2),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (note != null) {
                            Text(
                                text = note,
                                style = type.ui,
                                color = colors.ink2,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        secondary?.invoke()
                        primary()
                    }
                }
            }
        }
    }
}
