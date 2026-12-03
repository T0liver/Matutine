package hu.toliver.matutine.ui.icons

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import hu.toliver.matutine.ui.theme.FrostLight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins the icon set of DESIGN.md (Icons): the names, the 24dp grid and the 1.75dp round stroke. */
class MatutineIconsTest {

    private val designList = listOf(
        "Sliders", "Refresh", "Keyboard", "More", "Check", "Plus", "Back", "Chevron", "Alert", "Sun",
        "Moon", "Monitor", "Open", "Circle", "CheckCircle", "Close", "Trash", "Calendar", "Phone",
        "Up", "Down", "Tag", "Rss",
    )

    private fun VectorNode.paths(): List<VectorPath> = when (this) {
        is VectorPath -> listOf(this)
        is VectorGroup -> flatMap { it.paths() }
    }

    private fun ImageVector.paths(): List<VectorPath> = root.paths()

    @Test
    fun theSetHoldsExactlyTheIconsOfTheDesignInOrder() {
        assertEquals(designList, MatutineIcons.all.keys.toList())
        assertEquals(23, MatutineIcons.all.size)
    }

    @Test
    fun everyIconIsDrawnOnA24GridAt24dp() {
        for ((name, icon) in MatutineIcons.all) {
            assertEquals(24f, icon.viewportWidth, "$name viewport width")
            assertEquals(24f, icon.viewportHeight, "$name viewport height")
            assertEquals(24f, icon.defaultWidth.value, "$name default width")
            assertEquals(24f, icon.defaultHeight.value, "$name default height")
        }
    }

    @Test
    fun everyIconIsAnOutlineWithARound175Stroke() {
        for ((name, icon) in MatutineIcons.all) {
            val paths = icon.paths()
            assertTrue(paths.isNotEmpty(), "$name has no path")
            for (path in paths) {
                assertNotNull(path.stroke, "$name path has no stroke")
                assertNull(path.fill, "$name path is filled")
                assertEquals(1.75f, path.strokeLineWidth, "$name stroke width")
                assertEquals(StrokeCap.Round, path.strokeLineCap, "$name stroke cap")
                assertEquals(StrokeJoin.Round, path.strokeLineJoin, "$name stroke join")
                assertTrue(path.pathData.size > 1, "$name path did not parse")
            }
        }
    }

    @Test
    fun theStrokesAreOpaqueSoTheTintCanColourThem() {
        for ((name, icon) in MatutineIcons.all) {
            for (path in icon.paths()) {
                val brush = path.stroke
                assertTrue(brush is SolidColor && brush.value.alpha == 1f, "$name stroke is not opaque")
            }
        }
    }

    @Test
    fun theMarkIsInkOnPaperWithASignalLine() {
        val mark = MatutineIcons.Mark
        assertEquals(24f, mark.viewportWidth)
        assertEquals(24f, mark.viewportHeight)
        val paths = mark.paths()
        val fills = paths.mapNotNull { (it.fill as? SolidColor)?.value }
        assertEquals(listOf(FrostLight.bg, FrostLight.ink), fills, "tile, then letter")
        val strokes = paths.filter { it.stroke != null }
        assertEquals(1, strokes.size, "one signal line")
        assertEquals(FrostLight.sig, (strokes.single().stroke as SolidColor).value)
        assertEquals(1.75f, strokes.single().strokeLineWidth)
        assertEquals(StrokeCap.Round, strokes.single().strokeLineCap)
    }

    @Test
    fun theMonoMarkUsesOneColourAndNoTile() {
        val paths = MatutineIcons.MarkMono.paths()
        assertEquals(2, paths.size, "the letter and the line")
        val colours = paths.mapNotNull { ((it.fill ?: it.stroke) as? SolidColor)?.value }.toSet()
        assertEquals(1, colours.size, "one colour")
        assertEquals(1f, colours.single().alpha)
    }
}
