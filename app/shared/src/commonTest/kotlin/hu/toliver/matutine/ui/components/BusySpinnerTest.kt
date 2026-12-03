package hu.toliver.matutine.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class BusySpinnerTest {

    @Test
    fun oneTurnTakes1100ms() {
        assertEquals(1100, SpinnerRotationMillis)
    }

    @Test
    fun theArcIsAQuarterWhileTurningAndThreeQuartersWhenStill() {
        assertEquals(90f, spinnerSweep(reducedMotion = false))
        assertEquals(270f, spinnerSweep(reducedMotion = true))
    }
}
