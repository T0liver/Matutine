package hu.toliver.matutine.edition

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.contentMaxWidth

class TypewriterPane(
    val text: String,
    val saved: Boolean,
    val error: String?,
    val onTextChange: (String) -> Unit,
    val onPause: (String) -> Unit,
    val onDiscard: () -> Unit,
    val onEscape: () -> Unit,
    val canDiscard: Boolean = true,
    val onSaveNow: () -> Unit = { onPause(text) },
    val ranks: List<StoryRank> = emptyList(),
)

/** Pause length before the typewriter auto-saves after typing stops. */
const val TypewriterPauseMillis: Long = 1_000L

/** Width of the left gutter reserved for story rank labels ("Lead", "Secondary", "Note"). */
val TypewriterRankGutterWidth: Dp = 112.dp

/** Maximum editor width at >= 1180dp (112 + 664 + 48 + 280 inside the 1200dp container). */
val TypewriterEditorMaxWidthWide: Dp = 664.dp

/** Maximum editor width at 840–1179dp (centered together with the 112dp rank gutter). */
val TypewriterEditorMaxWidthExpanded: Dp = 700.dp

/** Width of the reference aside shown at >= 1180dp. */
val TypewriterAsideWidth: Dp = 280.dp

/**
 * Shell max content width for the typewriter (spec section 4.4): at Medium (720–839dp) the editor
 * fills the window between 40dp gutters instead of capping at 720dp; at Expanded it uses 1200dp.
 */
fun typewriterShellMaxWidth(widthClass: WidthClass): Dp =
    if (widthClass == WidthClass.Medium) Dp.Infinity else contentMaxWidth(widthClass)

/**
 * Tracks the typewriter's "Saved." banner state above the responsive bar/inline status split so
 * neither reopening, in-flight saves, error-then-discard, nor window resizes across 840dp show
 * "Saved." without a newly completed save.
 */
data class TypewriterSavedBanner(
    val shown: Boolean = false,
    val event: Int = 0,
    val prevSaved: Boolean = false,
)

fun nextTypewriterSavedBanner(
    current: TypewriterSavedBanner,
    saved: Boolean,
    error: String?,
    forceShow: Boolean = false,
): TypewriterSavedBanner {
    val hasError = !error.isNullOrBlank()
    val newlySaved = !hasError && saved && (!current.prevSaved || forceShow)
    val nextShown = when {
        hasError -> false
        newlySaved -> true
        !saved -> false
        else -> current.shown
    }
    val nextEvent = if (newlySaved) current.event + 1 else current.event
    return TypewriterSavedBanner(
        shown = nextShown,
        event = nextEvent,
        prevSaved = saved,
    )
}


