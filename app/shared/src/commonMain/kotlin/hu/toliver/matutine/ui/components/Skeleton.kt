package hu.toliver.matutine.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween as composeTween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.ui.theme.LocalReducedMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme

/*
 * The loading placeholder of the First Light design (DESIGN.md, Don'ts; spec section 3.5): a
 * flat `surf` block whose opacity pulses slowly. There is no shimmer and no gradient. Under
 * reduced motion the block is still.
 *
 * The 1.6s pulse is not a motion token (the tokens stop at the five in DESIGN.md), so the
 * duration is named here, as the 1.1s spinner turn is in `BusySpinner.kt`.
 */

/** One full pulse, 1 to 0.6 and back, takes 1.6s. */
const val SkeletonPulseMillis: Int = 1_600

/** The block is fully opaque at the top of the pulse. */
internal const val SkeletonHighAlpha: Float = 1f

/** The block dims to 60% at the bottom of the pulse. */
internal const val SkeletonLowAlpha: Float = 0.6f

/** Each half of the pulse (down, then up) takes half of [SkeletonPulseMillis]. */
internal const val SkeletonHalfPulseMillis: Int = SkeletonPulseMillis / 2

/** Under reduced motion the block stays at full opacity. */
internal fun skeletonStillAlpha(): Float = SkeletonHighAlpha

/**
 * Marks a container of [SkeletonBlock]s as one loading region: assistive technology hears a
 * single indeterminate progress indicator, not one per block. Put it on the container, once.
 */
fun Modifier.skeletonContainer(): Modifier =
    this.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }

/**
 * A placeholder for text or a block that is loading: flat `surf`, pulsing 1 to 0.6 to 1 over
 * 1.6s. [width] null fills the width it is given. Give the container [skeletonContainer]; a
 * block carries no semantics of its own.
 */
@Composable
fun SkeletonBlock(
    width: Dp?,
    height: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = MatutineShapes.xs,
) {
    val alpha = rememberSkeletonAlpha(LocalReducedMotion.current)
    val size = if (width != null) Modifier.size(width, height) else Modifier.fillMaxWidth().height(height)
    Box(
        modifier = modifier
            .then(size)
            .graphicsLayer { this.alpha = alpha.value }
            .background(MatutineTheme.colors.surf, shape),
    )
}

@Composable
private fun rememberSkeletonAlpha(reducedMotion: Boolean): State<Float> {
    if (reducedMotion) return remember { mutableStateOf(skeletonStillAlpha()) }
    return rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = SkeletonHighAlpha,
        targetValue = SkeletonLowAlpha,
        animationSpec = infiniteRepeatable(
            animation = composeTween(durationMillis = SkeletonHalfPulseMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
}
