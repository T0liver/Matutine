package hu.toliver.matutine.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.tween
import kotlinx.coroutines.delay

/*
 * "Saved." of the First Light design (DESIGN.md, Status colours; spec section 3.5): the one
 * success message. It sits inline, beside the group or question that changed, never in a toast.
 * It is `ink2` with an `ink` check: no green.
 */

/** "Saved." stays for 2.2 seconds, then fades. */
const val SavedVisibleMillis: Long = 2_200L

/** The check is 16dp. */
internal val SavedIconSize: Dp = 16.dp

/** The word that follows the check. */
internal const val SavedText: String = "Saved."

/** Stands for "nothing has been shown yet", so the very first event always counts as new. */
private object NoEventYet

/**
 * A new event is one the indicator has not shown yet: [visible] is true and [eventKey] differs
 * from the key it last showed. A key that stays the same shows nothing again, so recomposing
 * with the same event never repeats the message.
 */
internal fun savedShouldAppear(visible: Boolean, eventKey: Any?, lastShownKey: Any?): Boolean =
    visible && eventKey != lastShownKey

/**
 * A check and "Saved." in `meta`. It appears when [visible] is true and [eventKey] has changed
 * since it last appeared, stays for 2.2 seconds, then fades over `motion.standard` (under
 * reduced motion it just disappears). Pass something that changes with each save as
 * [eventKey], a counter or the time of the save. Hidden, it takes no room and says nothing,
 * unless [reserveSpace] is set: then the hidden row keeps its width so a long heading beside
 * it does not reflow when "Saved." appears. It is announced once, politely, when it appears.
 */
@Composable
fun SavedIndicator(
    visible: Boolean,
    eventKey: Any?,
    modifier: Modifier = Modifier,
    reserveSpace: Boolean = false,
) {
    var shown by remember { mutableStateOf(false) }
    var lastShownKey by remember { mutableStateOf<Any?>(NoEventYet) }

    LaunchedEffect(visible, eventKey) {
        if (!visible) {
            shown = false
            return@LaunchedEffect
        }
        if (!savedShouldAppear(visible, eventKey, lastShownKey)) return@LaunchedEffect
        lastShownKey = eventKey
        shown = true
        delay(SavedVisibleMillis)
        shown = false
    }

    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(MatutineMotion.standard),
        label = "savedIndicatorAlpha",
    )
    val hidden = !shown && alpha == 0f
    if (hidden && !reserveSpace) return

    val colors = MatutineTheme.colors
    // A reserved hidden row must not be read out: it is only holding the heading's width.
    val semanticsModifier = if (hidden) {
        Modifier.clearAndSetSemantics { }
    } else {
        Modifier.semantics(mergeDescendants = true) { liveRegion = NoticeLiveRegion }
    }
    Row(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .then(semanticsModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s1),
    ) {
        Icon(
            imageVector = MatutineIcons.Check,
            contentDescription = null,
            modifier = Modifier.size(SavedIconSize),
            tint = colors.ink,
        )
        Text(text = SavedText, style = MatutineTheme.type.meta, color = colors.ink2)
    }
}
