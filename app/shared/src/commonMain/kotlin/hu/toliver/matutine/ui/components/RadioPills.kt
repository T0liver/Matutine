package hu.toliver.matutine.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space

/*
 * Radio pills (DESIGN.md, Chips and choices; spec section 3.4): the segmented track with a
 * radio ring in front of each label, and a label above the group. Used where the options are
 * words that need a radio to read as a choice (Theme: Follow system, Light, Dark).
 */

/** A choice of one is noise (D14): the pills are drawn only with two or more options. */
internal fun radioPillsVisible(optionCount: Int): Boolean = optionCount >= 2

/**
 * A labelled group of radio pills. [label] sits above the track in `meta` and names the group
 * for assistive technology. With fewer than two options nothing is drawn, not even the label,
 * and the caller's callback stays wired.
 */
@Composable
fun <T> RadioPills(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!radioPillsVisible(options.size)) return
    Column(modifier = modifier) {
        // The group carries the label for assistive technology, so the visible copy is hidden from it.
        Text(
            text = label,
            style = MatutineTheme.type.meta,
            color = MatutineTheme.colors.ink,
            modifier = Modifier.padding(bottom = Space.s2).clearAndSetSemantics {},
        )
        SegmentTrack(
            options = options,
            selected = selected,
            onSelect = onSelect,
            groupDescription = label,
            modifier = Modifier,
            fillWidth = false,
            radio = true,
        )
    }
}
