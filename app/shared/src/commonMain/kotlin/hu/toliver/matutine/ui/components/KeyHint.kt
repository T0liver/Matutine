package hu.toliver.matutine.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.tween

/*
 * Keyboard hints (spec section 3.3): keycaps that show a control's shortcut while the reader
 * is using the keyboard, and the shortcut model the buttons and the key layer share.
 */

/**
 * A keyboard shortcut. [label] is the text of the keycaps, one word per cap: "Ctrl Enter" is
 * two caps, "Alt Up" is a cap and an arrow. The names "Up" and "Down" draw the arrow icons.
 *
 * The key layer (Story 2.3) matches [key] with the modifiers; the buttons only show [label].
 */
data class KeyShortcut(
    val key: Key,
    val ctrl: Boolean = false,
    val alt: Boolean = false,
    val shift: Boolean = false,
    val label: String,
) {
    /** The keycap texts: [label] split at spaces. */
    val keys: List<String>
        get() = keyCapsOf(label)
}

/** Splits a shortcut label into keycap texts, ignoring extra spaces. */
internal fun keyCapsOf(label: String): List<String> = label.split(' ').filter { it.isNotEmpty() }

/**
 * Whether the keyboard hints are showing. The key layer of the shell (Story 2.3) turns
 * [visible] on at the first shortcut press and off at pointer movement or any press.
 */
@Stable
class KeyHintState(initiallyVisible: Boolean = false) {
    var visible: Boolean by mutableStateOf(initiallyVisible)
}

/** The hint state of the running shell. Outside a shell the hints stay hidden. */
val LocalKeyHints = staticCompositionLocalOf { KeyHintState() }

/** A hint shows while the shell shows hints, or always when [alwaysVisible] (the `/` cap on the command field). */
internal fun keyHintShown(hintsVisible: Boolean, alwaysVisible: Boolean): Boolean = hintsVisible || alwaysVisible

/** The arrow names draw an icon instead of text. */
internal fun keyCapIcon(label: String): ImageVector? = when (label) {
    "Up" -> MatutineIcons.Up
    "Down" -> MatutineIcons.Down
    else -> null
}

private val KeyCapHeight: Dp = 24.dp
private val KeyCapMinWidth: Dp = 24.dp
private val KeyCapPaddingSides: Dp = 6.dp
private val KeyCapIconSize: Dp = 16.dp

/**
 * The keycaps of a shortcut: 24dp tall, at least 24dp wide, on `key` with an `ink2` label, 4dp
 * apart. Visible only while [LocalKeyHints] says so, or when [alwaysVisible]. It fades over
 * `motion.fast` and takes no room while hidden. It is decoration: the action's own label is
 * what assistive technology reads.
 */
@Composable
fun KeyHint(keys: List<String>, modifier: Modifier = Modifier, alwaysVisible: Boolean = false) {
    val shown = keyHintShown(LocalKeyHints.current.visible, alwaysVisible)
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(MatutineMotion.fast),
        label = "keyHintAlpha",
    )
    if (!shown && alpha == 0f) return
    val colors = MatutineTheme.colors
    Row(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(Space.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        keys.forEach { KeyCap(label = it, container = colors.key, content = colors.ink2) }
    }
}

/** One keycap on [container] with its label or arrow in [content]. Shared with the tooltip. */
@Composable
internal fun KeyCap(label: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    val icon = keyCapIcon(label)
    Box(
        modifier = modifier
            .heightIn(min = KeyCapHeight)
            .widthIn(min = KeyCapMinWidth)
            .background(container, MatutineShapes.xs)
            .padding(horizontal = KeyCapPaddingSides),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(KeyCapIconSize), tint = content)
        } else {
            Text(text = label, style = MatutineTheme.type.key, color = content, maxLines = 1)
        }
    }
}
