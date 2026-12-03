package hu.toliver.matutine.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween as composeTween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/*
 * The motion of the First Light design (DESIGN.md, Motion). One authored moment, the 340ms
 * glide of the cursor wash; everything else is a quick state change. Motion starts from a
 * visible default: nothing fades in on load.
 *
 * When the platform asks for reduced motion ([prefersReducedMotion]), every finite animation
 * becomes a [snap] and the sweep is not run at all (the status line shows a static signal
 * segment instead). Components get their specs from [tween], never from a duration literal.
 */

/** How long an animation runs and how it eases. */
data class MotionToken(val durationMillis: Int, val easing: Easing)

/** The five motion tokens. Every duration and easing is the DESIGN.md value. */
object MatutineMotion {
    /** 150ms: hover and colour changes. */
    val fast = MotionToken(durationMillis = 150, easing = FastOutSlowInEasing)

    /** 200ms: popover and sheet entrance (fade and 4dp rise), the docking name, the switch thumb. */
    val standard = MotionToken(durationMillis = 200, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))

    /** 340ms: the cursor wash and the typewriter story move. The authored moment. */
    val glide = MotionToken(durationMillis = 340, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))

    /** 280ms: the drawn check. */
    val check = MotionToken(durationMillis = 280, easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f))

    /** 1150ms per pass, looping: the status line while the edition is being set. */
    val sweep = MotionToken(durationMillis = 1150, easing = CubicBezierEasing(0.45f, 0f, 0.2f, 1f))
}

/**
 * Whether the platform asks for less motion: Android animator scale 0, the web's
 * `prefers-reduced-motion: reduce`. Desktop has no such setting and returns false.
 */
expect fun prefersReducedMotion(): Boolean

/**
 * True when animations must not run. [MatutineTheme] provides it from [prefersReducedMotion]
 * (Story 1.7). Until a theme provides it, the default reads the platform setting.
 */
val LocalReducedMotion = staticCompositionLocalOf { prefersReducedMotion() }

/** The spec for [token]: a tween, or a [snap] when [reducedMotion] is true. */
internal fun <T> motionSpec(
    token: MotionToken,
    reducedMotion: Boolean,
    delayMillis: Int = 0,
): FiniteAnimationSpec<T> =
    if (reducedMotion) {
        snap()
    } else {
        composeTween(durationMillis = token.durationMillis, delayMillis = delayMillis, easing = token.easing)
    }

/**
 * The animation spec for [token]. Returns `snap()` while [LocalReducedMotion] is true, so the
 * value jumps to its target instead of travelling.
 */
@Composable
fun <T> tween(token: MotionToken, delayMillis: Int = 0): FiniteAnimationSpec<T> =
    motionSpec(token, LocalReducedMotion.current, delayMillis)

/**
 * The looping spec for [MatutineMotion.sweep]. A loop cannot be a snap, so a caller checks
 * `LocalReducedMotion.current` first and draws the static signal segment instead of running
 * this.
 */
fun <T> sweepSpec(): InfiniteRepeatableSpec<T> = infiniteRepeatable(
    animation = composeTween(
        durationMillis = MatutineMotion.sweep.durationMillis,
        easing = MatutineMotion.sweep.easing,
    ),
    repeatMode = RepeatMode.Restart,
)
