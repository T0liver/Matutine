package hu.toliver.matutine.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The spacing of the First Light design (DESIGN.md, Layout > Spacing) and the sizes that
 * follow the window and the input (spec section 2, Derived sizes).
 *
 * Every padding, gap and offset in the app is a multiple of 4dp taken from [Space]. Line
 * heights are tuned to each face and are not forced onto the grid.
 */

/** The 4dp grid. The number in a name is the multiple of 4dp. */
object Space {
    /** 4dp. Icon to label inside a chip, the keycap gap. */
    val s1: Dp = 4.dp

    /** 8dp. Between buttons in a row, chip gap, label to field. */
    val s2: Dp = 8.dp

    /** 12dp. Masthead to date line, icon to label in a button. */
    val s3: Dp = 12.dp

    /** 16dp. The Compact gutter, field to field, padding in a row. */
    val s4: Dp = 16.dp

    /** 20dp. Story top padding, `DataCard` padding. */
    val s5: Dp = 20.dp

    /** 24dp. Story bottom padding, footer padding. */
    val s6: Dp = 24.dp

    /** 32dp. Between front-page sections, the top of a settings group. */
    val s8: Dp = 32.dp

    /** 40dp. The Medium gutter, the gap between story columns. */
    val s10: Dp = 40.dp

    /** 48dp. The Expanded gutter, the gap between the typewriter sheet and its aside. */
    val s12: Dp = 48.dp

    /** 64dp. The gap between the main column and the rail, settings index and form. */
    val s16: Dp = 64.dp

    /** 80dp. Bottom padding at the end of the front page. */
    val s20: Dp = 80.dp
}

/**
 * How the reader points: a finger or a mouse. It sets the height of controls and fields.
 *
 * Declared here because the derived sizes are the first code to need it. Story 1.6 owns
 * the width-class file and moves this enum into `WidthClass.kt`, where it adds the
 * platform rules (Android `Touch`, Desktop `Pointer`, the web `Pointer` at Expanded).
 */
enum class InputKind { Touch, Pointer }

/** Height of a button, chip or row: 48dp on touch, 40dp with a pointer. */
fun controlHeight(inputKind: InputKind): Dp = when (inputKind) {
    InputKind.Touch -> 48.dp
    InputKind.Pointer -> 40.dp
}

/** Height of a text field: 48dp on touch, 42dp with a pointer. */
fun fieldHeight(inputKind: InputKind): Dp = when (inputKind) {
    InputKind.Touch -> 48.dp
    InputKind.Pointer -> 42.dp
}

/** Side padding of a screen: 16dp Compact, 40dp Medium, 48dp Expanded. */
fun gutter(widthClass: WidthClass): Dp = when (widthClass) {
    WidthClass.Compact -> Space.s4
    WidthClass.Medium -> Space.s10
    WidthClass.Expanded -> Space.s12
}

/**
 * The widest the content may be, gutters included: Compact fills the window
 * ([Dp.Infinity], which `widthIn(max = ...)` treats as no limit), Medium is 720dp and
 * Expanded is 1200dp.
 */
fun contentMaxWidth(widthClass: WidthClass): Dp = when (widthClass) {
    WidthClass.Compact -> Dp.Infinity
    WidthClass.Medium -> 720.dp
    WidthClass.Expanded -> 1200.dp
}
