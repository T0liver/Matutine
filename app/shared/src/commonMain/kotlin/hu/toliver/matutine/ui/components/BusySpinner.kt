package hu.toliver.matutine.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween as composeTween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.LocalMatutineColors
import hu.toliver.matutine.ui.theme.LocalReducedMotion
import hu.toliver.matutine.ui.theme.Space

/*
 * The busy spinner of the First Light design (spec section 3.5): a 1.75dp ring arc in the
 * current content colour on a `rule` track, turning once every 1.1s, linearly. Under reduced
 * motion it is a static three-quarter arc.
 *
 * The 1.1s rotation is not a motion token yet (the motion tokens stop at the five in DESIGN.md),
 * so the duration is named here.
 */

/** One full turn takes 1.1s, linear. */
internal const val SpinnerRotationMillis: Int = 1100

/** The arc is a quarter of the ring while it turns. */
internal const val SpinnerTurningSweepDegrees: Float = 90f

/** Under reduced motion the arc is still, and three quarters of the ring so that it reads as a ring. */
internal const val SpinnerStillSweepDegrees: Float = 270f

/** The ring is drawn with a 1.75dp stroke, the same as the icons. */
private val SpinnerStroke: Dp = 1.75.dp

/** How far round the ring the arc runs: [SpinnerStillSweepDegrees] when motion is reduced. */
internal fun spinnerSweep(reducedMotion: Boolean): Float =
    if (reducedMotion) SpinnerStillSweepDegrees else SpinnerTurningSweepDegrees

/**
 * A small progress ring for a button, a row or an add field. It is decoration: it carries no
 * semantics, because the screen's status text announces progress, not the control.
 *
 * [trackColor] is `rule` by default. The filled button passes a dimmed copy of its label colour,
 * because `rule` is as light as the arc on an `ink` fill.
 */
@Composable
fun BusySpinner(
    size: Dp = Space.s4,
    modifier: Modifier = Modifier,
    trackColor: Color = LocalMatutineColors.current.rule,
) {
    val track = trackColor
    val arc = LocalContentColor.current
    val reducedMotion = LocalReducedMotion.current
    val rotation = rememberSpinnerRotation(reducedMotion)
    val sweep = spinnerSweep(reducedMotion)
    Canvas(modifier.size(size)) {
        val stroke = SpinnerStroke.toPx()
        val diameter = this.size.minDimension - stroke
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        val arcSize = Size(diameter, diameter)
        drawArc(
            color = track,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke),
        )
        drawArc(
            color = arc,
            startAngle = -90f + rotation.value,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun rememberSpinnerRotation(reducedMotion: Boolean): State<Float> {
    if (reducedMotion) return remember { mutableStateOf(0f) }
    return rememberInfiniteTransition(label = "busySpinner").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = composeTween(durationMillis = SpinnerRotationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "busySpinnerRotation",
    )
}
