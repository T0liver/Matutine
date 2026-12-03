package hu.toliver.matutine.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The window width class and the input kind of the First Light design (DESIGN.md, Layout >
 * Width classes; spec section 2, Ambient values).
 *
 * The layout follows the window, not the platform: an Android tablet in landscape is
 * Expanded and a narrow desktop window is Compact. The width comes from
 * `LocalWindowInfo.current.containerSize`, which on Compose 1.12.2 reports the window on
 * Android and Desktop and the canvas on the web (the 1.6 spike note is in the story log).
 *
 * `MatutineTheme` (Story 1.7) calls [rememberWidthClass] and [rememberInputKind] once and
 * provides the results through [LocalWidthClass] and [LocalInputKind].
 */

/** The three window width classes. */
enum class WidthClass { Compact, Medium, Expanded }

/** How the reader points: a finger or a mouse. It sets the height of controls and fields. */
enum class InputKind { Touch, Pointer }

/** Windows from 600dp are at least [WidthClass.Medium]. */
val MediumMinWidth: Dp = 600.dp

/** Windows from 840dp are [WidthClass.Expanded]. */
val ExpandedMinWidth: Dp = 840.dp

/** Windows from 1180dp are wide: the front-page rail is 340dp and the typewriter has an aside. */
val WideMinWidth: Dp = 1180.dp

/** Compact below 600dp, Medium from 600dp to 839dp, Expanded from 840dp. */
fun widthClassFor(windowWidth: Dp): WidthClass = when {
    windowWidth >= ExpandedMinWidth -> WidthClass.Expanded
    windowWidth >= MediumMinWidth -> WidthClass.Medium
    else -> WidthClass.Compact
}

/** True from 1180dp. A wide window is always [WidthClass.Expanded]. */
fun isWideWindow(windowWidth: Dp): Boolean = windowWidth >= WideMinWidth

/**
 * What a platform says about how it is pointed at, before the window width is considered.
 * Android is always a touch device and Desktop always has a pointer. A browser can be either:
 * a phone browser is a touch device, a desktop browser is not, so the web follows the width.
 */
enum class PlatformInput { Touch, Pointer, FollowsWidth }

/** Android: [PlatformInput.Touch]. Desktop: [PlatformInput.Pointer]. Web: [PlatformInput.FollowsWidth]. */
expect fun platformInput(): PlatformInput

/**
 * The input kind for a platform and a window. A platform that follows the width (the web)
 * has a pointer at [WidthClass.Expanded] and a finger below it.
 */
fun inputKindFor(platformInput: PlatformInput, widthClass: WidthClass): InputKind = when (platformInput) {
    PlatformInput.Touch -> InputKind.Touch
    PlatformInput.Pointer -> InputKind.Pointer
    PlatformInput.FollowsWidth ->
        if (widthClass == WidthClass.Expanded) InputKind.Pointer else InputKind.Touch
}

/**
 * The window width in dp, as a state. Reading it in a composable recomposes on every pixel of
 * a resize, so callers derive from it (see [rememberWidthClass]) instead of reading it directly.
 */
@Composable
private fun rememberWindowWidth(): State<Dp> {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current.density
    return remember(windowInfo, density) {
        derivedStateOf { (windowInfo.containerSize.width / density).dp }
    }
}

/**
 * The [WidthClass] of the window. The caller recomposes only when the class changes, not on
 * every pixel of a resize.
 */
@Composable
fun rememberWidthClass(): WidthClass {
    val width = rememberWindowWidth()
    val widthClass by remember(width) { derivedStateOf { widthClassFor(width.value) } }
    return widthClass
}

/** Whether the window is at least [WideMinWidth]. Recomposes only when the answer changes. */
@Composable
fun rememberIsWide(): Boolean {
    val width = rememberWindowWidth()
    val isWide by remember(width) { derivedStateOf { isWideWindow(width.value) } }
    return isWide
}

/** The [InputKind] for the running platform at [widthClass]. */
@Composable
fun rememberInputKind(widthClass: WidthClass): InputKind =
    remember(widthClass) { inputKindFor(platformInput(), widthClass) }

/**
 * The width class of the window. Until a theme provides it, the default is [WidthClass.Compact],
 * the layout that always fits.
 */
val LocalWidthClass = staticCompositionLocalOf { WidthClass.Compact }

/**
 * How the reader points. Until a theme provides it, the default is [InputKind.Touch], whose
 * larger targets are always safe.
 */
val LocalInputKind = staticCompositionLocalOf { InputKind.Touch }
