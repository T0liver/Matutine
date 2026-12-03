package hu.toliver.matutine.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/*
 * The corners of the First Light design (DESIGN.md, Shapes): soft and round in the chrome,
 * square on the paper. No corner is above 20dp, and pills are only for controls up to 48dp tall.
 */
object MatutineShapes {
    /** 6dp. Keycaps, the task checkbox. */
    val xs: RoundedCornerShape = RoundedCornerShape(6.dp)

    /** 12dp. Text fields, the tooltip, menu items and command rows. */
    val sm: RoundedCornerShape = RoundedCornerShape(12.dp)

    /** 16dp. `DataCard`, the notice, the cursor wash, row hover, the undo bar. */
    val md: RoundedCornerShape = RoundedCornerShape(16.dp)

    /** 20dp. Command list, menus, the bottom sheet's top corners. */
    val lg: RoundedCornerShape = RoundedCornerShape(20.dp)

    /** A pill: buttons, chips, segments, switches, the command field, icon buttons, monograms. */
    val full: RoundedCornerShape = RoundedCornerShape(50)

    /**
     * The Material 3 `Shapes`: `extraSmall` is [xs], `small` [sm], `medium` [md], and both
     * `large` and `extraLarge` are [lg].
     */
    val material: Shapes = Shapes(
        extraSmall = xs,
        small = sm,
        medium = md,
        large = lg,
        extraLarge = lg,
    )
}
