package hu.toliver.matutine.ui.components.shell

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

/*
 * Side columns that stay in view (spec section 3.6, StickyInScroll): the front-page rail, the
 * Settings index, the Interests preview and the typewriter aside. They sit in a row inside the
 * shell's scrolling column, next to a taller main column. The scroll carries them away, so
 * this modifier carries them back: it places the column [topInset] below the top of the scroll
 * area while its row scrolls past, and lets it go at the row's bottom.
 */

/**
 * How far down to place a sticky column, in pixels.
 *
 * [naturalTop] is where the column would sit in the scrolled content, [columnHeight] and
 * [rowHeight] are the heights of the column and of the row that holds it, and [viewportHeight]
 * is the height of the scroll area. The column follows the scroll so that its top stays
 * [topInset] below the top of the scroll area, never above its natural place and never past
 * the bottom of its row.
 *
 * A column that is not shorter than the viewport (with [topInset]) does not stick, so the
 * reader can always scroll to the end of it. A column that fills its row has no room to move.
 */
internal fun stickyOffset(
    scroll: Int,
    topInset: Int,
    naturalTop: Int,
    columnHeight: Int,
    rowHeight: Int,
    viewportHeight: Int,
): Int {
    if (columnHeight + topInset > viewportHeight) return 0
    val room = rowHeight - columnHeight
    if (room <= 0) return 0
    return (scroll + topInset - naturalTop).coerceIn(0, room)
}

/** Where the column and its row are, measured after each layout. Reading it re-places the column. */
@Stable
private class StickyGeometry {
    var naturalTop by mutableIntStateOf(0)
    var rowHeight by mutableIntStateOf(0)
}

/**
 * Keeps this column [topInset] below the top of the shell's scroll area while its parent row
 * scrolls, and stops it at the row's bottom (see [stickyOffset]). Apply it to the side column
 * inside [AdaptiveAppShell]'s content, and give the shell's own [scrollState] (the
 * `ShellScope.scrollState`). Outside a shell it does nothing.
 *
 * Only placement moves: the layout, the reading order and the focus order do not change.
 */
@Composable
fun Modifier.stickyInScroll(scrollState: ScrollState, topInset: Dp): Modifier {
    val anchor = LocalShellContentAnchor.current ?: return this
    val geometry = remember { StickyGeometry() }
    return this
        .onGloballyPositioned { coordinates ->
            val content = anchor.coordinates
            if (content != null && content.isAttached && coordinates.isAttached) {
                // These coordinates are the column's natural place: the offset below is applied
                // inside them, so they do not move when the column sticks.
                val top = content.localPositionOf(coordinates, Offset.Zero).y.roundToInt()
                if (geometry.naturalTop != top) geometry.naturalTop = top
                val row = coordinates.parentLayoutCoordinates?.size?.height ?: 0
                if (geometry.rowHeight != row) geometry.rowHeight = row
            }
        }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
                val contentHeight = anchor.coordinates?.size?.height ?: 0
                // `maxValue` is not a real limit before the first layout; then nothing sticks.
                val viewportHeight = if (scrollState.maxValue == Int.MAX_VALUE) {
                    0
                } else {
                    contentHeight - scrollState.maxValue
                }
                val offset = stickyOffset(
                    scroll = scrollState.value,
                    topInset = topInset.roundToPx(),
                    naturalTop = geometry.naturalTop,
                    columnHeight = placeable.height,
                    rowHeight = geometry.rowHeight,
                    viewportHeight = viewportHeight,
                )
                placeable.placeRelative(0, offset)
            }
        }
}
