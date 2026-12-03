package hu.toliver.matutine.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space

/*
 * The panel of the First Light design (spec section 3.5): `surf` fill, 16dp corners, 20dp
 * padding, no edge and no shadow, 16dp between children. It holds the Interests preview, the
 * CalDAV account form and the empty source line.
 */

/** The gap between the children of a [DataCard]: 16dp. */
internal val DataCardGap: Dp = Space.s4

/** The padding of a [DataCard] unless the caller says otherwise: 20dp on every side. */
internal val DataCardPadding: Dp = Space.s5

/**
 * A tinted panel. It has no edge and no shadow: tone alone sets it apart from the paper.
 *
 * Never put a [DataCard] inside another [DataCard], never wrap a story in one, never lay out
 * equal tiles of them, and never put a [Notice] inside one.
 */
@Composable
fun DataCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(DataCardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(MatutineShapes.md)
            .background(MatutineTheme.colors.surf)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(DataCardGap),
        content = content,
    )
}
