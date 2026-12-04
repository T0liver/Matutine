package hu.toliver.matutine.ui.components.paper

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.LocalReducedMotion
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.sweepSpec
import hu.toliver.matutine.ui.theme.tween
import kotlinx.coroutines.delay

/*
 * The status line of the First Light design (spec section 3.7): a 2dp line the width of the
 * content under the masthead. `ink` at rest; while the edition is being set a `sig` segment
 * sweeps along a `rule` track; when setting ends it holds `sig` for 1.1s and eases back.
 */

/** The line is 2dp thick. */
internal val StatusLineThickness: Dp = 2.dp

/** The sweeping segment is 30% of the line. */
internal const val StatusSweepFraction: Float = 0.3f

/** The `sig` flash after setting ends lasts 1.1s. */
internal const val StatusFlashMillis: Long = 1100L

/** What the line says while the edition is being set. */
internal const val StatusLineGeneratingText: String = "Setting today's edition."

/** The text sits 8dp below the line. */
internal val StatusTextGap: Dp = Space.s2

/** The segment's start, in line widths, at sweep [progress] 0 to 1: it enters from the left and leaves at the right. */
internal fun statusSweepStart(progress: Float): Float =
    -StatusSweepFraction + progress * (1f + StatusSweepFraction)

/** Whether the line flashes: setting just ended, and the reader has not asked for less motion. */
internal fun statusLineFlashes(wasGenerating: Boolean, generating: Boolean, reducedMotion: Boolean): Boolean =
    wasGenerating && !generating && !reducedMotion

/**
 * The status line. [generating] true: the sweep and "Setting today's edition." (announced
 * politely as an indeterminate status). Reduced motion: a static `sig` line while generating,
 * and no flash after.
 */
@Composable
fun StatusLine(generating: Boolean, modifier: Modifier = Modifier) {
    val colors = MatutineTheme.colors
    val reducedMotion = LocalReducedMotion.current
    var wasGenerating by remember { mutableStateOf(generating) }
    var flashing by remember { mutableStateOf(false) }
    LaunchedEffect(generating, reducedMotion) {
        if (generating) {
            wasGenerating = true
            flashing = false
        } else {
            val flash = statusLineFlashes(wasGenerating, generating, reducedMotion)
            wasGenerating = false
            if (flash) {
                flashing = true
                delay(StatusFlashMillis)
            }
            flashing = false
        }
    }
    val restColor by animateColorAsState(
        targetValue = if (flashing) colors.sig else colors.ink,
        animationSpec = tween(MatutineMotion.standard),
        label = "statusLine",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (generating) {
            if (reducedMotion) {
                Canvas(Modifier.fillMaxWidth().height(StatusLineThickness)) {
                    drawRect(colors.sig)
                }
            } else {
                SweepingLine()
            }
            Text(
                text = StatusLineGeneratingText,
                style = MatutineTheme.type.ui.copy(fontWeight = FontWeight.Medium),
                color = colors.ink,
                modifier = Modifier
                    .padding(top = StatusTextGap)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                    },
            )
        } else {
            Canvas(Modifier.fillMaxWidth().height(StatusLineThickness)) {
                drawRect(restColor)
            }
        }
    }
}

/** The `rule` track with the `sig` segment passing over it. */
@Composable
private fun SweepingLine() {
    val colors = MatutineTheme.colors
    val progress by rememberInfiniteTransition(label = "statusSweep").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = sweepSpec(),
        label = "statusSweepProgress",
    )
    Canvas(Modifier.fillMaxWidth().height(StatusLineThickness)) {
        drawRect(colors.rule)
        clipRect {
            drawRect(
                color = colors.sig,
                topLeft = Offset(statusSweepStart(progress) * size.width, 0f),
                size = Size(StatusSweepFraction * size.width, size.height),
            )
        }
    }
}
