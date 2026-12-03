package hu.toliver.matutine.ui.theme

import kotlin.test.Test
import kotlin.test.assertFalse

class ReducedMotionJvmTest {

    @Test
    fun desktopNeverAsksForReducedMotion() {
        assertFalse(prefersReducedMotion())
    }
}
