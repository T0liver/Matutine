package hu.toliver.matutine.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pins the corner radii of DESIGN.md (Shapes) and the Material 3 mapping. */
class MatutineShapesTest {

    private val density = Density(1f)

    /** The radius in px (equal to dp at density 1) of all four corners, which must agree. */
    private fun CornerBasedShape.radius(size: Size): Float {
        val corners = listOf(topStart, topEnd, bottomEnd, bottomStart).map { it.toPx(size, density) }
        assertEquals(1, corners.toSet().size, "the four corners differ: $corners")
        return corners.first()
    }

    private val area = Size(200f, 200f)

    @Test
    fun theFiveTokensHaveTheirRadii() {
        assertEquals(6f, MatutineShapes.xs.radius(area))
        assertEquals(12f, MatutineShapes.sm.radius(area))
        assertEquals(16f, MatutineShapes.md.radius(area))
        assertEquals(20f, MatutineShapes.lg.radius(area))
    }

    @Test
    fun fullIsAPillAtAnyControlHeight() {
        for (height in listOf(24f, 36f, 40f, 48f)) {
            assertEquals(height / 2f, MatutineShapes.full.radius(Size(300f, height)), "pill at ${height}dp")
        }
    }

    @Test
    fun materialShapesAreBuiltFromTheTokens() {
        val m = MatutineShapes.material
        assertEquals(MatutineShapes.xs, m.extraSmall)
        assertEquals(MatutineShapes.sm, m.small)
        assertEquals(MatutineShapes.md, m.medium)
        assertEquals(MatutineShapes.lg, m.large)
        assertEquals(MatutineShapes.lg, m.extraLarge)
    }

    @Test
    fun noCornerIsAbove20dpExceptThePill() {
        val tokens = listOf(MatutineShapes.xs, MatutineShapes.sm, MatutineShapes.md, MatutineShapes.lg)
        for (shape in tokens) assertEquals(true, shape.radius(area) <= 20f)
    }
}
