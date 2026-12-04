package hu.toliver.matutine.ui.components.paper

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space

/*
 * One event of the front page's Calendar (spec section 3.7): the time in a fixed column, then
 * the title. The time uses the `time` style, whose tabular figures keep a column of times
 * aligned. The caller draws a `Hairline` between rows, the way the stories do.
 */

/** The time column is 56dp wide, so every title starts at the same place. */
internal val EventTimeColumnWidth: Dp = 56.dp

/** The title starts 12dp after the time column. */
internal val EventColumnGap: Dp = Space.s3

/** A row has 12dp above and below. */
internal val EventRowVerticalPadding: Dp = Space.s3

/**
 * An event: [time] in `time` (`ink`) in a 56dp column, 12dp of space, then [title] in `reading`
 * (`ink`), the two on one baseline. [timeSlot] and [titleSlot] let the web wrap the text in a
 * light-edit line; they receive the text and the style to draw it in. Without slots the row is
 * one element for assistive technology, read as "09:30 Team standup".
 */
@Composable
fun EventRow(
    time: String,
    title: String,
    modifier: Modifier = Modifier,
    timeSlot: (@Composable (String, TextStyle) -> Unit)? = null,
    titleSlot: (@Composable (String, TextStyle) -> Unit)? = null,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val timeStyle = type.time.copy(color = colors.ink)
    val titleStyle = type.reading.copy(color = colors.ink)
    val editable = timeSlot != null || titleSlot != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (editable) Modifier else Modifier.semantics(mergeDescendants = true) {})
            .padding(vertical = EventRowVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(EventColumnGap),
        verticalAlignment = Alignment.Top,
    ) {
        EventCell(time, timeStyle, timeSlot, Modifier.width(EventTimeColumnWidth).alignByBaseline())
        EventCell(title, titleStyle, titleSlot, Modifier.weight(1f).alignByBaseline())
    }
}

/** The text of one cell, or the caller's slot for it. A slot sits in a box, which cannot report a baseline. */
@Composable
private fun EventCell(
    text: String,
    style: TextStyle,
    slot: (@Composable (String, TextStyle) -> Unit)?,
    modifier: Modifier,
) {
    if (slot == null) {
        Text(text = text, style = style, modifier = modifier)
    } else {
        Box(modifier = modifier) { slot(text, style) }
    }
}
