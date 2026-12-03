package hu.toliver.matutine.ui.theme

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Pins the two shadows of DESIGN.md (Elevation & Depth). The modifiers apply these specs
 * through `Modifier.shadow`, so checking the specs checks what is drawn: how high, and in
 * which colour.
 */
class MatutineElevationTest {

    @Test
    fun liftIs2dpInTheShadeColour() {
        for (shade in listOf(FrostLight.shade, FrostDark.shade)) {
            val spec = liftShadow(shade)
            assertEquals(2.dp, spec.elevation)
            assertEquals(shade, spec.ambient)
            assertEquals(shade, spec.spot)
        }
    }

    @Test
    fun popIs16dpInTheShadeColour() {
        for (shade in listOf(FrostLight.shade, FrostDark.shade)) {
            val spec = popShadow(shade)
            assertEquals(16.dp, spec.elevation)
            assertEquals(shade, spec.ambient)
            assertEquals(shade, spec.spot)
        }
    }

    @Test
    fun popFloatsHigherThanLift() {
        assertTrue(PopElevation > LiftElevation)
    }

    @Test
    fun theShadeColourIsTranslucentSoTheShadowStaysSoft() {
        assertTrue(FrostLight.shade.alpha < 1f)
        assertTrue(FrostDark.shade.alpha < 1f)
    }
}
