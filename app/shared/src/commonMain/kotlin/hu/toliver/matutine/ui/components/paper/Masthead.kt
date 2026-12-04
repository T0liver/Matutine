package hu.toliver.matutine.ui.components.paper

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.LocalWidthClass
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass

/*
 * The masthead of the First Light design (DESIGN.md, Front-page signatures; spec section 3.7):
 * the edition name set large, the date line under it, and on the sample edition the stamp.
 */

/** The stamp's copy. */
internal const val SampleStampText: String = "SAMPLE EDITION"

/** The date sits 12dp below the name. */
internal val MastheadDateGap: Dp = Space.s3

/** The stamp follows the date by 12dp on the same line. */
internal val MastheadStampGap: Dp = Space.s3

/** The stamp's outline is 1dp, in `sig`. */
internal val StampEdgeWidth: Dp = 1.dp

/** The stamp has 4dp above and below its text. */
internal val StampVerticalPadding: Dp = Space.s1

/** The stamp has 10dp at each side of its text. */
internal val StampHorizontalPadding: Dp = 10.dp

/** A blank date is not drawn, so it leaves no empty gap. */
internal fun mastheadShowsDate(date: String): Boolean = date.isNotBlank()

/** Whether the date and the stamp share the name's row, at its end: only at Expanded. */
internal fun mastheadDateBesideName(widthClass: WidthClass): Boolean = widthClass == WidthClass.Expanded

/**
 * The edition [name] in the masthead role, `ink`, announced as a heading; under it the [date]
 * in `meta` and `ink2` (not drawn when blank); and, when [isSample], the `SAMPLE EDITION`
 * stamp, a 1dp `sig` outline pill, after the date (under it where the line is too short).
 *
 * At Expanded the date and the stamp sit at the end of the name's row, on its last baseline.
 * [nameSlot] and [dateSlot] replace the plain text: they receive the text and the style to draw
 * it with (the web wraps them in an editable line). A date slot is drawn even when the date is
 * blank, because an editable line has to be reachable.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Masthead(
    name: String,
    date: String,
    isSample: Boolean,
    modifier: Modifier = Modifier,
    nameSlot: (@Composable (String, TextStyle) -> Unit)? = null,
    dateSlot: (@Composable (String, TextStyle) -> Unit)? = null,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val nameStyle = type.masthead.copy(color = colors.ink)
    val dateStyle = type.meta.copy(color = colors.ink2)
    val showDate = dateSlot != null || mastheadShowsDate(date)

    val nameContent: @Composable (Modifier) -> Unit = { nameModifier ->
        if (nameSlot != null) {
            BaselineGroup(nameModifier.semantics { heading() }) { nameSlot(name, nameStyle) }
        } else {
            Text(text = name, style = nameStyle, modifier = nameModifier.semantics { heading() })
        }
    }
    val dateContent: @Composable (Modifier) -> Unit = { dateModifier ->
        if (dateSlot != null) {
            BaselineGroup(dateModifier) { dateSlot(date, dateStyle) }
        } else {
            Text(text = date, style = dateStyle, modifier = dateModifier)
        }
    }

    if (mastheadDateBesideName(LocalWidthClass.current)) {
        Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
            nameContent(Modifier.weight(1f).alignByBaseline())
            if (showDate || isSample) Spacer(Modifier.width(MastheadStampGap))
            if (showDate) dateContent(Modifier.width(IntrinsicSize.Max).alignByBaseline())
            if (showDate && isSample) Spacer(Modifier.width(MastheadStampGap))
            if (isSample) SampleStamp(Modifier.alignByBaseline())
        }
    } else {
        Column(modifier = modifier) {
            nameContent(Modifier)
            if (showDate || isSample) {
                Spacer(Modifier.height(MastheadDateGap))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MastheadStampGap),
                    verticalArrangement = Arrangement.spacedBy(Space.s2),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showDate) dateContent(Modifier)
                    if (isSample) SampleStamp(Modifier)
                }
            }
        }
    }
}

/** The stamp: one text with its outline, so its baseline is the text's. */
@Composable
private fun SampleStamp(modifier: Modifier) {
    Text(
        text = SampleStampText,
        style = MatutineTheme.type.stamp,
        color = MatutineTheme.colors.sig,
        maxLines = 1,
        modifier = modifier
            .border(StampEdgeWidth, MatutineTheme.colors.sig, MatutineShapes.full)
            .padding(horizontal = StampHorizontalPadding, vertical = StampVerticalPadding),
    )
}

/**
 * Wraps a slot so the group can carry semantics and still hand its child's baselines to a row
 * that aligns on them.
 */
@Composable
private fun BaselineGroup(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val placeable = measurables.firstOrNull()?.measure(constraints)
        val width = placeable?.width ?: constraints.minWidth
        val height = placeable?.height ?: constraints.minHeight
        val lines = if (placeable == null) {
            emptyMap()
        } else {
            mapOf<AlignmentLine, Int>(FirstBaseline to placeable[FirstBaseline], LastBaseline to placeable[LastBaseline])
        }
        layout(width, height, lines) { placeable?.place(0, 0) }
    }
}
