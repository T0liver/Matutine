package hu.toliver.matutine.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Pins the five motion tokens of DESIGN.md (Motion) and the reduced-motion path: while
 * reduced motion is on, every helper returns a snap, so nothing travels.
 */
class MatutineMotionTest {

    @Test
    fun durationsAreTheDesignValues() {
        assertEquals(150, MatutineMotion.fast.durationMillis)
        assertEquals(200, MatutineMotion.standard.durationMillis)
        assertEquals(340, MatutineMotion.glide.durationMillis)
        assertEquals(280, MatutineMotion.check.durationMillis)
        assertEquals(1150, MatutineMotion.sweep.durationMillis)
    }

    @Test
    fun easingsAreTheDesignValues() {
        assertSame(FastOutSlowInEasing, MatutineMotion.fast.easing)
        assertEquals(CubicBezierEasing(0.16f, 1f, 0.3f, 1f), MatutineMotion.standard.easing)
        assertEquals(CubicBezierEasing(0.16f, 1f, 0.3f, 1f), MatutineMotion.glide.easing)
        assertEquals(CubicBezierEasing(0.65f, 0f, 0.35f, 1f), MatutineMotion.check.easing)
        assertEquals(CubicBezierEasing(0.45f, 0f, 0.2f, 1f), MatutineMotion.sweep.easing)
    }

    @Test
    fun theGlideIsTheLongestFiniteMotion() {
        val finite = listOf(MatutineMotion.fast, MatutineMotion.standard, MatutineMotion.check)
        for (token in finite) {
            assertTrue(MatutineMotion.glide.durationMillis > token.durationMillis)
        }
    }

    @Test
    fun withMotionOnEveryTokenIsATweenOfItsOwnDurationAndEasing() {
        val tokens = listOf(
            MatutineMotion.fast,
            MatutineMotion.standard,
            MatutineMotion.glide,
            MatutineMotion.check,
            MatutineMotion.sweep,
        )
        for (token in tokens) {
            val spec = motionSpec<Float>(token, reducedMotion = false)
            assertIs<TweenSpec<Float>>(spec)
            assertEquals(token.durationMillis, spec.durationMillis)
            assertEquals(token.easing, spec.easing)
        }
    }

    @Test
    fun withReducedMotionEveryTokenSnaps() {
        val tokens = listOf(
            MatutineMotion.fast,
            MatutineMotion.standard,
            MatutineMotion.glide,
            MatutineMotion.check,
            MatutineMotion.sweep,
        )
        for (token in tokens) {
            assertIs<SnapSpec<Float>>(motionSpec<Float>(token, reducedMotion = true))
        }
    }

    @Test
    fun theSnapPathIgnoresTheDelayToo() {
        val spec = motionSpec<Float>(MatutineMotion.glide, reducedMotion = true, delayMillis = 500)
        assertIs<SnapSpec<Float>>(spec)
        assertEquals(0, spec.delay)
    }

    @Test
    fun aDelayIsKeptWhenMotionIsOn() {
        val spec = motionSpec<Float>(MatutineMotion.fast, reducedMotion = false, delayMillis = 40)
        assertIs<TweenSpec<Float>>(spec)
        assertEquals(40, spec.delay)
    }

    @Test
    fun theSweepLoopsOnItsOwnToken() {
        val spec = sweepSpec<Float>()
        assertIs<InfiniteRepeatableSpec<Float>>(spec)
        assertEquals(RepeatMode.Restart, spec.repeatMode)
        val pass = spec.animation
        assertIs<TweenSpec<Float>>(pass)
        assertEquals(MatutineMotion.sweep.durationMillis, pass.durationMillis)
        assertEquals(MatutineMotion.sweep.easing, pass.easing)
    }

    @Test
    fun readingThePlatformSettingDoesNotThrow() {
        // The value depends on the device; every target must be able to answer.
        prefersReducedMotion()
    }
}
