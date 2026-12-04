package hu.toliver.matutine.ui.components.shell

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.KeyHintState
import hu.toliver.matutine.ui.components.LocalKeyHints
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.LocalWidthClass
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.contentMaxWidth
import hu.toliver.matutine.ui.theme.gutter

/*
 * The shell of the First Light design (DESIGN.md, Layout > The shell at each width; spec
 * section 3.6): the frame every screen sits in. A bar pinned at the top, a footer pinned at the
 * bottom, and between them one scrolling column, centred at 720dp (Medium) or 1200dp (Expanded)
 * with the 16 / 40 / 48dp gutters.
 *
 * There is no bottom navigation bar, rail or drawer at any width (D1): Matutine has two places,
 * and the bar reaches both.
 *
 * The key layer (`KeyLayer.kt`) wraps the whole shell and runs on pointer input only. The screen
 * gives it `keys`; it gives the command field its `commands`. The back handler arrives with
 * Story 2.4 and adds an optional parameter here.
 */

/**
 * What the shell tells the slots it hosts. The bar, the footer and the content read the width
 * class, the gutter and the scroll state from here, so they never measure the window themselves.
 */
interface ShellScope {
    /** The width class of the window. */
    val widthClass: WidthClass

    /** How the reader points: a finger or a mouse. */
    val inputKind: InputKind

    /** The side padding of the content: 16 / 40 / 48dp. */
    val gutter: Dp

    /** The scroll state of the content column. The bar reads it to dock the edition name. */
    val scrollState: ScrollState

    /** The width of the content between the gutters, in dp. */
    val contentWidth: Dp

    /** Opens the More sheet or menu. Does nothing until `MoreActions` (Story 2.2) is on screen. */
    fun openMore()

    /** Focuses the command field. Does nothing while the command field is not on screen. */
    fun focusCommandField()
}

/**
 * The actions of the shell that other shell parts provide. `MoreActions` and `CommandField`
 * set their handler while they are on screen, and [ShellScope] and the key layer call it.
 */
@Stable
internal class ShellHandlers {
    var openMore: (() -> Unit)? = null
    var focusCommandField: (() -> Unit)? = null

    /** Opens the command list in keys mode (`?`). Set by the command field. */
    var openKeys: (() -> Unit)? = null

    /** Gives focus back to the root of the shell, where the key layer listens. Set by the key layer. */
    var focusRoot: (() -> Unit)? = null

    /** Whether the command list is open: it reads Escape itself, so the key layer leaves Escape alone. */
    var commandOpen: Boolean = false
}

/** The handlers of the running shell, or `null` outside one. */
internal val LocalShellHandlers = staticCompositionLocalOf<ShellHandlers?> { null }

/**
 * Where the scrolling content starts. `stickyInScroll` measures a side column against it. It
 * holds the live coordinates of the content column, so reading it never recomposes.
 */
@Stable
internal class ShellContentAnchor {
    var coordinates: LayoutCoordinates? = null
}

/** The content anchor of the running shell, or `null` outside one. */
internal val LocalShellContentAnchor = staticCompositionLocalOf<ShellContentAnchor?> { null }

private class ShellScopeImpl(
    override val widthClass: WidthClass,
    override val inputKind: InputKind,
    override val gutter: Dp,
    override val scrollState: ScrollState,
    override val contentWidth: Dp,
    private val handlers: ShellHandlers,
) : ShellScope {
    override fun openMore() {
        handlers.openMore?.invoke()
    }

    override fun focusCommandField() {
        handlers.focusCommandField?.invoke()
    }
}

/** The content ends 80dp below its last element, so the last story is never pressed against the edge. */
internal val ShellBottomPadding: Dp = Space.s20

/**
 * The content width between the gutters: the window, capped at [maxContentWidth] (which counts
 * the gutters), less a gutter at each side. A window that reports no limit ([Dp.Infinity]) is
 * treated as exactly [maxContentWidth] wide.
 */
internal fun shellContentWidth(windowWidth: Dp, maxContentWidth: Dp, gutter: Dp): Dp {
    val outer = if (windowWidth == Dp.Infinity) maxContentWidth else minOf(windowWidth, maxContentWidth)
    return (outer - gutter * 2).coerceAtLeast(0.dp)
}

/**
 * The shell. [bar] is pinned at the top, outside the scroll, padded for the status bar.
 * [content] scrolls on [scrollState], centred, at most [maxContentWidth] wide (gutters
 * included), with the gutter at each side. [footer], when there is one, is pinned at the
 * bottom, padded for the navigation bar and lifted above the keyboard.
 *
 * Paper and chrome share one ground (`bg`), edge to edge. Give the bar to [AppBar] and the
 * footer to [FooterBar]; the shell does not draw them itself, so a screen sets its own.
 *
 * [keys] are the keys of the screen, run by the key layer on pointer input (Desktop, and the web
 * at Expanded). [commands] are what the command field runs; with any, `/`, Ctrl K and `?` work
 * once a `CommandField` is in the bar. The shell provides the key hints (`LocalKeyHints`) to
 * everything it hosts. [initialFocus] lets the key layer take focus when the shell appears;
 * turn it off where several shells share one page.
 *
 * The shell fills the space it is given. Inside a scrolling parent, give it a height.
 */
@Composable
fun AdaptiveAppShell(
    bar: @Composable ShellScope.() -> Unit,
    modifier: Modifier = Modifier,
    footer: (@Composable ShellScope.() -> Unit)? = null,
    keys: List<KeyBinding> = emptyList(),
    commands: CommandSource = CommandSource.None,
    scrollState: ScrollState = rememberScrollState(),
    maxContentWidth: Dp = contentMaxWidth(LocalWidthClass.current),
    initialFocus: Boolean = true,
    content: @Composable ShellScope.() -> Unit,
) {
    val colors = MatutineTheme.colors
    val widthClass = LocalWidthClass.current
    val inputKind = LocalInputKind.current
    val gutter = gutter(widthClass)
    val handlers = remember { ShellHandlers() }
    val anchor = remember { ShellContentAnchor() }
    val hints = remember { KeyHintState() }
    val textFocus = remember { TextFocusTracker() }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(colors.bg)) {
        val contentWidth = shellContentWidth(maxWidth, maxContentWidth, gutter)
        val scope = remember(widthClass, inputKind, gutter, scrollState, contentWidth) {
            ShellScopeImpl(widthClass, inputKind, gutter, scrollState, contentWidth, handlers)
        }
        CompositionLocalProvider(
            LocalShellHandlers provides handlers,
            LocalShellContentAnchor provides anchor,
            LocalKeyHints provides hints,
            LocalTextFocus provides textFocus,
        ) {
            KeyLayer(
                keys = keys,
                reserved = commands !== CommandSource.None,
                handlers = handlers,
                textFocus = textFocus,
                hints = hints,
                initialFocus = initialFocus,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
                        scope.bar()
                    }
                    // With no footer to lift, the content itself stays above the keyboard.
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(if (footer == null) Modifier.imePadding() else Modifier),
                    ) {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = maxContentWidth)
                                        .fillMaxWidth()
                                        .onGloballyPositioned { anchor.coordinates = it }
                                        .padding(horizontal = gutter)
                                        .padding(bottom = ShellBottomPadding),
                                ) {
                                    scope.content()
                                }
                            }
                        }
                    }
                    if (footer != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.bg)
                                .navigationBarsPadding()
                                .imePadding(),
                        ) {
                            scope.footer()
                        }
                    }
                }
            }
        }
    }
}
