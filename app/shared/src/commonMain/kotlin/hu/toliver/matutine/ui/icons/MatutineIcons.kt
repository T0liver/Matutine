package hu.toliver.matutine.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.FrostLight

/*
 * The icon set of the First Light design (DESIGN.md, Icons; spec 3.2).
 *
 * Every icon is an ImageVector on a 24dp grid, drawn as outlines only: a 1.75dp stroke with round
 * caps and round joins, no fill. The paths are adapted from Lucide (ISC licence, see
 * files/licenses/lucide-ISC.txt). The strokes are painted in black because Compose tints a vector
 * with a single colour: use `Icon(imageVector, ...)`, whose tint defaults to LocalContentColor, so an
 * icon follows the text colour around it (ink, ink2, sig). Rendered sizes: 20dp in buttons and rows,
 * 16dp inside keycaps and chips, 24dp in the bottom sheet.
 *
 * No Material icons dependency, no emoji and no Unicode glyph stands in for an icon.
 */
object MatutineIcons {

    private const val GRID = 24f
    private const val STROKE_WIDTH = 1.75f

    /** The tint is applied over the vector, so the stroke only needs to be opaque. */
    private val strokeBrush = SolidColor(Color.Black)

    /** A circle as two half arcs. */
    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    /** A rounded rectangle, clockwise from the top left corner. */
    private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float): String =
        "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r $r" +
            "v${h - 2 * r}a$r $r 0 0 1 ${-r} ${r}" +
            "h${-(w - 2 * r)}a$r $r 0 0 1 ${-r} ${-r}" +
            "v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}z"

    /** Builds one outline icon from SVG path data strings. */
    private fun outline(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = GRID.dp,
            defaultHeight = GRID.dp,
            viewportWidth = GRID,
            viewportHeight = GRID,
        )
        for (data in paths) {
            builder.addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                stroke = strokeBrush,
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }

    /** Settings and Admin. */
    val Sliders: ImageVector by lazy {
        outline(
            "Sliders",
            "M21 4H14", "M10 4H3", "M21 12H12", "M8 12H3", "M21 20H16", "M12 20H3",
            "M14 2v4", "M8 10v4", "M16 18v4",
        )
    }

    /** New edition now. */
    val Refresh: ImageVector by lazy {
        outline(
            "Refresh",
            "M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8",
            "M21 3v5h-5",
            "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16",
            "M8 16H3v5",
        )
    }

    /** The Typewriter. */
    val Keyboard: ImageVector by lazy {
        outline(
            "Keyboard",
            rect(2f, 4f, 20f, 16f, 2f),
            "M6 8h.01", "M10 8h.01", "M14 8h.01", "M18 8h.01",
            "M8 12h.01", "M12 12h.01", "M16 12h.01",
            "M7 16h10",
        )
    }

    /** The More button: three dots. */
    val More: ImageVector by lazy {
        outline("More", circle(12f, 12f, 1f), circle(19f, 12f, 1f), circle(5f, 12f, 1f))
    }

    /** Saved, and a selected chip. */
    val Check: ImageVector by lazy { outline("Check", "M20 6 9 17l-5-5") }

    /** Add. */
    val Plus: ImageVector by lazy { outline("Plus", "M5 12h14", "M12 5v14") }

    /** Return: an arrow pointing left. */
    val Back: ImageVector by lazy { outline("Back", "M12 19l-7-7 7-7", "M19 12H5") }

    /** Points right. Turn it 90 degrees for an expanded row. */
    val Chevron: ImageVector by lazy { outline("Chevron", "M9 18l6-6-6-6") }

    /** Errors and notices. */
    val Alert: ImageVector by lazy {
        outline("Alert", circle(12f, 12f, 10f), "M12 8v4", "M12 16h.01")
    }

    /** The Light theme. */
    val Sun: ImageVector by lazy {
        outline(
            "Sun",
            circle(12f, 12f, 4f),
            "M12 2v2", "M12 20v2", "M4.93 4.93l1.41 1.41", "M17.66 17.66l1.41 1.41",
            "M2 12h2", "M20 12h2", "M6.34 17.66l-1.41 1.41", "M19.07 4.93l-1.41 1.41",
        )
    }

    /** The Dark theme. */
    val Moon: ImageVector by lazy {
        outline("Moon", "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9z")
    }

    /** Follow system. */
    val Monitor: ImageVector by lazy {
        outline("Monitor", rect(2f, 3f, 20f, 14f, 2f), "M8 21h8", "M12 17v4")
    }

    /** Open the story: an arrow leaving a box. */
    val Open: ImageVector by lazy {
        outline(
            "Open",
            "M15 3h6v6",
            "M10 14L21 3",
            "M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6",
        )
    }

    /** An unchecked task. */
    val Circle: ImageVector by lazy { outline("Circle", circle(12f, 12f, 10f)) }

    /** A checked task. */
    val CheckCircle: ImageVector by lazy {
        outline("CheckCircle", circle(12f, 12f, 10f), "M9 12l2 2 4-4")
    }

    /** Remove, dismiss, Esc. */
    val Close: ImageVector by lazy { outline("Close", "M18 6L6 18", "M6 6l12 12") }

    /** Delete. */
    val Trash: ImageVector by lazy {
        outline(
            "Trash",
            "M3 6h18",
            "M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6",
            "M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2",
            "M10 11v6", "M14 11v6",
        )
    }

    /** Calendar links. */
    val Calendar: ImageVector by lazy {
        outline("Calendar", "M8 2v4", "M16 2v4", rect(3f, 4f, 18f, 18f, 2f), "M3 10h18")
    }

    /** A phone. */
    val Phone: ImageVector by lazy {
        outline("Phone", rect(5f, 2f, 14f, 20f, 2f), "M12 18h.01")
    }

    /** Key arrow up, move a story up. */
    val Up: ImageVector by lazy { outline("Up", "M5 12l7-7 7 7", "M12 19V5") }

    /** Key arrow down, move a story down. */
    val Down: ImageVector by lazy { outline("Down", "M12 5v14", "M19 12l-7 7-7-7") }

    /** Topics. */
    val Tag: ImageVector by lazy {
        outline(
            "Tag",
            "M12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414" +
                "l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z",
            circle(7.5f, 7.5f, 0.5f),
        )
    }

    /** A feed source. */
    val Rss: ImageVector by lazy {
        outline(
            "Rss",
            "M4 11a9 9 0 0 1 9 9",
            "M4 4a16 16 0 0 1 16 16",
            circle(5f, 19f, 1f),
        )
    }

    // The Newsreader style "M" of the mark (D11), drawn as filled shapes on the 24 grid. The left
    // stem and the right diagonal are thin, the left diagonal and the right stem are thick, and the
    // four slab serifs are 1.1 tall, like the face at display sizes. All shapes run clockwise, so
    // they merge into one letter under the non-zero fill rule.
    private val markLetter: String =
        "M3.8 4.6h6.1v1.1H3.8z" + // top left serif
            "M14.3 4.6h5.9v1.1h-5.9z" + // top right serif
            "M3.8 13.9h6.1V15H3.8z" + // left foot
            "M14.3 13.9h5.9V15h-5.9z" + // right foot
            "M6.2 4.6h1.3V15H6.2z" + // thin left stem
            "M6.2 4.6H9L13.2 15H10.4z" + // thick left diagonal
            "M15 4.6h1.4L13.4 15H12z" + // thin right diagonal
            "M16.3 4.6h1.9V15h-1.9z" // thick right stem

    /** The signal line under the M: a round-capped stroke at the weight of the icon set. */
    private const val MARK_SIGNAL_LINE = "M5 18.4H19"

    /** The rounded paper tile behind the full colour mark. */
    private val markTile: String = rect(0f, 0f, GRID, GRID, 5.5f)

    /**
     * The mark: a Newsreader style "M" in ink with a signal line under it, on a rounded tile of Frost
     * paper (D11). Its colours are fixed (FrostLight `ink`, `sig` and `bg`), so it reads on any
     * surface; draw it as is, without a tint. Used for the window, the tray and the launcher art.
     */
    val Mark: ImageVector by lazy {
        ImageVector.Builder(
            name = "Mark",
            defaultWidth = GRID.dp,
            defaultHeight = GRID.dp,
            viewportWidth = GRID,
            viewportHeight = GRID,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(markTile).toNodes(),
                fill = SolidColor(FrostLight.bg),
            )
            addPath(
                pathData = PathParser().parsePathString(markLetter).toNodes(),
                fill = SolidColor(FrostLight.ink),
            )
            addPath(
                pathData = PathParser().parsePathString(MARK_SIGNAL_LINE).toNodes(),
                stroke = SolidColor(FrostLight.sig),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
    }

    /**
     * The mark in one colour with no tile, for system surfaces that tint it themselves (the
     * notification small icon, themed launcher icons). It is painted in black: tint it. Android needs
     * its small icon as a white vector on transparent, which Story 2.6 writes as a resource from the
     * same paths.
     */
    val MarkMono: ImageVector by lazy {
        ImageVector.Builder(
            name = "MarkMono",
            defaultWidth = GRID.dp,
            defaultHeight = GRID.dp,
            viewportWidth = GRID,
            viewportHeight = GRID,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(markLetter).toNodes(),
                fill = strokeBrush,
            )
            addPath(
                pathData = PathParser().parsePathString(MARK_SIGNAL_LINE).toNodes(),
                stroke = strokeBrush,
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
    }

    /** The 23 outline icons of DESIGN.md (Icons), by name, in the order the design lists them. */
    val all: Map<String, ImageVector> by lazy {
        listOf(
            Sliders, Refresh, Keyboard, More, Check, Plus, Back, Chevron, Alert, Sun, Moon, Monitor,
            Open, Circle, CheckCircle, Close, Trash, Calendar, Phone, Up, Down, Tag, Rss,
        ).associateBy { it.name }
    }
}
