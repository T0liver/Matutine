package hu.toliver.matutine.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Pins the spacing scale and the derived sizes of spec section 2. */
class MatutineSpacingTest {

    private val scale = listOf(
        Space.s1, Space.s2, Space.s3, Space.s4, Space.s5, Space.s6,
        Space.s8, Space.s10, Space.s12, Space.s16, Space.s20,
    )

    @Test
    fun spaceHasTheElevenStepsOfDesignMd() {
        assertEquals(
            listOf(4, 8, 12, 16, 20, 24, 32, 40, 48, 64, 80).map { it.dp },
            scale,
        )
    }

    @Test
    fun everyStepIsOnTheFourDpGridAndGrows() {
        for (step in scale) assertEquals(0f, step.value % 4f, "$step is not a multiple of 4dp")
        assertEquals(scale.sorted(), scale)
        assertEquals(scale.size, scale.toSet().size)
    }

    @Test
    fun controlHeightIs48OnTouchAnd40WithAPointer() {
        assertEquals(48.dp, controlHeight(InputKind.Touch))
        assertEquals(40.dp, controlHeight(InputKind.Pointer))
    }

    @Test
    fun fieldHeightIs48OnTouchAnd42WithAPointer() {
        assertEquals(48.dp, fieldHeight(InputKind.Touch))
        assertEquals(42.dp, fieldHeight(InputKind.Pointer))
    }

    @Test
    fun gutterIs16And40And48ByWidthClass() {
        assertEquals(16.dp, gutter(WidthClass.Compact))
        assertEquals(40.dp, gutter(WidthClass.Medium))
        assertEquals(48.dp, gutter(WidthClass.Expanded))
    }

    @Test
    fun gutterComesFromTheSpacingScale() {
        assertEquals(Space.s4, gutter(WidthClass.Compact))
        assertEquals(Space.s10, gutter(WidthClass.Medium))
        assertEquals(Space.s12, gutter(WidthClass.Expanded))
    }

    @Test
    fun contentMaxWidthFillsThenCapsAt720And1200() {
        assertEquals(Dp.Infinity, contentMaxWidth(WidthClass.Compact))
        assertEquals(720.dp, contentMaxWidth(WidthClass.Medium))
        assertEquals(1200.dp, contentMaxWidth(WidthClass.Expanded))
    }

    @Test
    fun theContentAlwaysHasRoomForItsGutters() {
        for (widthClass in WidthClass.entries) {
            assertTrue(
                contentMaxWidth(widthClass) > gutter(widthClass) * 2,
                "no room for two gutters at $widthClass",
            )
        }
    }
}
