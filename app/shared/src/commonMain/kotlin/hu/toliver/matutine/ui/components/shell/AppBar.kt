package hu.toliver.matutine.ui.components.shell

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.AppIconButton
import hu.toliver.matutine.ui.components.Hairline
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.iconButtonSize
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.MotionToken
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.tween

/*
 * The bar of the First Light design (DESIGN.md, Navigation chrome; spec section 3.6). It is flat
 * on `bg`, with no shadow. On the front page it starts with the edition name, which docks into
 * the bar once the masthead scrolls away; on every other screen it starts with a Back button and
 * the screen's title. A hairline under the bar shows while it is docked.
 */

/** What a bar starts with. */
sealed interface BarStart {
    /**
     * The front page: the edition [name], hidden until [docked], then fading and rising in over
     * 300ms. A hairline joins it to the page.
     */
    data class Mark(val name: String, val docked: Boolean) : BarStart

    /**
     * Every other screen: a Back button named [contentDescription], then [title]. The bar is
     * always docked. [shortcut] is the key that goes back, shown in the button's tooltip.
     */
    data class Back(
        val title: String,
        val contentDescription: String,
        val onBack: () -> Unit,
        val shortcut: KeyShortcut? = null,
    ) : BarStart
}

/**
 * The bar is at least 56dp on Compact and Medium, and at least 64dp on Expanded. It grows past
 * that when the centre (a wrapped status at large text) is taller, so nothing is clipped.
 */
internal fun barHeight(widthClass: WidthClass): Dp = when (widthClass) {
    WidthClass.Compact, WidthClass.Medium -> 56.dp
    WidthClass.Expanded -> 64.dp
}

/** Only an Expanded bar has room for a centre zone, the command field. */
internal fun barShowsCenter(widthClass: WidthClass): Boolean = widthClass == WidthClass.Expanded

/** The command field in the centre zone is at most 380dp wide. */
internal val BarCenterMaxWidth: Dp = 380.dp

/** The edition name or the title never takes more than this once a centre zone shares the bar. */
internal val BarStartMaxWidth: Dp = 320.dp

/** The icon in a button is 20dp. */
private val BarGlyphSize: Dp = 20.dp

/**
 * How far an icon button hangs into the gutter, so its icon, not its round edge, lines up with
 * the page's left and right edge: half of what the button is larger than its icon.
 */
internal fun barHang(inputKind: InputKind): Dp = (iconButtonSize(inputKind) - BarGlyphSize) / 2

/** The edition name docks once the content has scrolled more than 70dp. */
internal val DockThreshold: Dp = 70.dp

/** Whether the content has scrolled far enough for the edition name to dock into the bar. */
internal fun isBarDocked(scrollValue: Int, thresholdPx: Float): Boolean = scrollValue > thresholdPx

/**
 * The docking fade and rise take 300ms (DESIGN.md, Navigation chrome), on the standard easing.
 * No motion token has this length: `motion.standard` is the 200ms of popovers and sheets.
 */
internal val DockingMotion: MotionToken = MotionToken(
    durationMillis = 300,
    easing = MatutineMotion.standard.easing,
)

/** The name starts 8dp lower and rises to its place. */
private val DockingRise: Dp = Space.s2

/**
 * Whether the front page has scrolled far enough to dock the edition name: more than 70dp. It
 * recomposes the caller only when the answer changes, not on every pixel of the scroll.
 */
@Composable
fun ShellScope.rememberDocked(threshold: Dp = DockThreshold): Boolean {
    val thresholdPx = with(LocalDensity.current) { threshold.toPx() }
    val docked by remember(scrollState, thresholdPx) {
        derivedStateOf { isBarDocked(scrollState.value, thresholdPx) }
    }
    return docked
}

/**
 * The bar. Put it in the `bar` slot of [AdaptiveAppShell].
 *
 * [start] is the [BarStart.Mark] of the front page or the [BarStart.Back] of any other screen.
 * [center] is the command field, shown only at Expanded, up to 380dp wide in the free space
 * between the start and the actions. [actions] sit at the end, 8dp apart: on Compact and Medium
 * at most a labelled quiet button and the More button, on Expanded every action, labelled.
 */
@Composable
fun ShellScope.AppBar(
    start: BarStart,
    modifier: Modifier = Modifier,
    center: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = MatutineTheme.colors
    val docked = when (start) {
        is BarStart.Mark -> start.docked
        is BarStart.Back -> true
    }
    val rule by animateFloatAsState(
        targetValue = if (docked) 1f else 0f,
        animationSpec = tween(MatutineMotion.fast),
        label = "barRule",
    )
    val centerSlot = if (barShowsCenter(widthClass)) center else null
    val hang = barHang(inputKind)

    val minHeight = barHeight(widthClass)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .background(colors.bg),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = contentWidth + gutter * 2)
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .padding(horizontal = gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (centerSlot != null) {
                Box(modifier = Modifier.widthIn(max = BarStartMaxWidth)) { BarStartContent(start, hang) }
                Box(
                    modifier = Modifier.weight(1f).padding(horizontal = Space.s4),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.widthIn(max = BarCenterMaxWidth).fillMaxWidth()) { centerSlot() }
                }
            } else {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    BarStartContent(start, hang)
                }
            }
            Row(
                modifier = Modifier.offset(x = hang),
                horizontalArrangement = Arrangement.spacedBy(Space.s2),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        Hairline(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer { alpha = rule },
        )
    }
}

@Composable
private fun BarStartContent(start: BarStart, hang: Dp) {
    when (start) {
        is BarStart.Mark -> MarkStart(start)
        is BarStart.Back -> BackStart(start, hang)
    }
}

@Composable
private fun MarkStart(start: BarStart.Mark) {
    val alpha by animateFloatAsState(
        targetValue = if (start.docked) 1f else 0f,
        animationSpec = tween(DockingMotion),
        label = "barMarkAlpha",
    )
    val rise by animateDpAsState(
        targetValue = if (start.docked) 0.dp else DockingRise,
        animationSpec = tween(DockingMotion),
        label = "barMarkRise",
    )
    Text(
        text = start.name,
        style = MatutineTheme.type.barTitle,
        color = MatutineTheme.colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .graphicsLayer {
                this.alpha = alpha
                translationY = rise.toPx()
            }
            // The masthead on the page is the heading; the hidden name is not read out twice.
            .then(if (start.docked) Modifier else Modifier.clearAndSetSemantics { }),
    )
}

@Composable
private fun BackStart(start: BarStart.Back, hang: Dp) {
    Row(
        modifier = Modifier.offset(x = -hang),
        horizontalArrangement = Arrangement.spacedBy(Space.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(
            icon = MatutineIcons.Back,
            contentDescription = start.contentDescription,
            onClick = start.onBack,
            shortcut = start.shortcut,
        )
        Text(
            text = start.title,
            style = MatutineTheme.type.barTitle,
            color = MatutineTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { heading() },
        )
    }
}
