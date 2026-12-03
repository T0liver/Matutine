package hu.toliver.matutine.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * The Frost palette of the First Light design (DESIGN.md, Colors).
 * This is the only file in the app that may hold a colour literal (the No Literal Rule).
 * Components read these tokens through MatutineTheme.colors, never a hex value and
 * never MaterialTheme.colorScheme directly.
 */

/**
 * The semantic colour tokens. Every field is named and described in the DESIGN.md table.
 *
 * `shade` is the shadow colour and `scrim` the colour behind the bottom sheet; both carry alpha.
 */
@Immutable
data class MatutineColors(
    /** Window paper: the one ground for paper and chrome alike. */
    val bg: Color,
    /** Ramp step that fills `surfaceContainerLowest`. No component reads it. */
    val surfaceLowest: Color,
    /** Ramp step that fills `surfaceContainerLow`. No component reads it. */
    val surfaceLow: Color,
    /** Tinted surface: hover fills, the command field at rest, tracks, DataCard, skeletons. */
    val surf: Color,
    /** Field white: text field fill, the selected segment. */
    val field: Color,
    /** Popover: command list, menus, the bottom sheet. */
    val pop: Color,
    /** Keycap fill for keyboard hints. */
    val key: Color,
    /** Pressed tint for buttons, chips and rows. */
    val press: Color,
    /** First-light wash: the cursor wash, the active command row, own-topic chips. */
    val glide: Color,
    /** Hairline divider. Decorative only: never text and never a control edge. */
    val rule: Color,
    /** Control edge: field, chip, checkbox and switch outlines. */
    val border: Color,
    /** Primary text and the filled button. */
    val ink: Color,
    /** Second ink: metadata, help text, placeholders. */
    val ink2: Color,
    /** The one warm signal: status line, stamp, error, notice border, focus ring, caret. */
    val sig: Color,
    /** Text on a signal fill. Reserved. */
    val onSig: Color,
    /** Text selection background. */
    val sel: Color,
    /** Shadow colour, used only inside the pop and lift elevations. */
    val shade: Color,
    /** Scrim behind the bottom sheet. */
    val scrim: Color,
    val isDark: Boolean,
)

/** The light theme. Every value is normative (DESIGN.md, Colors). */
val FrostLight: MatutineColors = MatutineColors(
    bg = Color(0xFFF6FAFD),
    surfaceLowest = Color(0xFFFDFEFF),
    surfaceLow = Color(0xFFF0F4F9),
    surf = Color(0xFFE9EEF5),
    field = Color(0xFFFDFEFF),
    pop = Color(0xFFFDFEFF),
    key = Color(0xFFE0E7EE),
    press = Color(0xFFDDE4EA),
    glide = Color(0xFFE2EDFA),
    rule = Color(0xFFDBE0E7),
    border = Color(0xFF7A8188),
    ink = Color(0xFF13181D),
    ink2 = Color(0xFF525960),
    sig = Color(0xFFBA3B14),
    onSig = Color(0xFFFFFBF9),
    sel = Color(0xFFFCCABD),
    // rgba(38, 47, 56, .12)
    shade = Color(0x1F262F38),
    // ink at 32%
    scrim = Color(0x5213181D),
    isDark = false,
)

/** The dark theme. Every value is normative (DESIGN.md, Colors). */
val FrostDark: MatutineColors = MatutineColors(
    bg = Color(0xFF0D1115),
    surfaceLowest = Color(0xFF090D10),
    surfaceLow = Color(0xFF121519),
    surf = Color(0xFF181C21),
    field = Color(0xFF121519),
    pop = Color(0xFF1E2227),
    key = Color(0xFF23282E),
    press = Color(0xFF23282E),
    glide = Color(0xFF222B35),
    rule = Color(0xFF2C3136),
    border = Color(0xFF6C7279),
    ink = Color(0xFFEAEDF1),
    ink2 = Color(0xFFAFB5BB),
    sig = Color(0xFFEE6B47),
    onSig = Color(0xFF280C05),
    sel = Color(0xFF5C2E22),
    // rgba(0, 0, 0, .50)
    shade = Color(0x80000000),
    // black at 60%
    scrim = Color(0x99000000),
    isDark = true,
)

/**
 * Builds the Material 3 colour scheme from the tokens, as in the DESIGN.md mapping table,
 * so that Material components, the ripple, the caret and selection resolve to the palette.
 * No role keeps its template default, and `surfaceTint` equals the surface so tonal
 * elevation adds nothing.
 *
 * `surfaceDim` and `surfaceBright` are not in the table; they are set so that no template
 * default leaks and the surface ramp stays ordered: dim is the darker step, bright the lighter.
 */
fun MatutineColors.toColorScheme(): ColorScheme {
    val surfaceContainerHigh = if (isDark) pop else key
    return if (isDark) {
        darkColorScheme(
            primary = ink,
            onPrimary = bg,
            primaryContainer = glide,
            onPrimaryContainer = ink,
            inversePrimary = glide,
            secondary = ink2,
            onSecondary = bg,
            secondaryContainer = surf,
            onSecondaryContainer = ink,
            tertiary = sig,
            onTertiary = onSig,
            tertiaryContainer = sel,
            onTertiaryContainer = ink,
            background = bg,
            onBackground = ink,
            surface = bg,
            onSurface = ink,
            surfaceVariant = surf,
            onSurfaceVariant = ink2,
            surfaceTint = bg,
            inverseSurface = ink,
            inverseOnSurface = bg,
            error = sig,
            onError = onSig,
            errorContainer = sel,
            onErrorContainer = ink,
            outline = border,
            outlineVariant = rule,
            scrim = scrim,
            surfaceBright = pop,
            surfaceDim = bg,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surf,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = press,
        )
    } else {
        lightColorScheme(
            primary = ink,
            onPrimary = bg,
            primaryContainer = glide,
            onPrimaryContainer = ink,
            inversePrimary = glide,
            secondary = ink2,
            onSecondary = bg,
            secondaryContainer = surf,
            onSecondaryContainer = ink,
            tertiary = sig,
            onTertiary = onSig,
            tertiaryContainer = sel,
            onTertiaryContainer = ink,
            background = bg,
            onBackground = ink,
            surface = bg,
            onSurface = ink,
            surfaceVariant = surf,
            onSurfaceVariant = ink2,
            surfaceTint = bg,
            inverseSurface = ink,
            inverseOnSurface = bg,
            error = sig,
            onError = onSig,
            errorContainer = sel,
            onErrorContainer = ink,
            outline = border,
            outlineVariant = rule,
            scrim = scrim,
            surfaceBright = bg,
            surfaceDim = surf,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surf,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = press,
        )
    }
}

/**
 * The WCAG 2.2 contrast ratio of two colours: (L1 + 0.05) / (L2 + 0.05), with L1 the lighter
 * relative luminance. Alpha is ignored, so pass opaque colours. The result is always at least 1.
 */
fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    val lighter = maxOf(la, lb)
    val darker = minOf(la, lb)
    return (lighter + 0.05) / (darker + 0.05)
}

private fun relativeLuminance(color: Color): Double {
    val r = linearChannel(color.red)
    val g = linearChannel(color.green)
    val b = linearChannel(color.blue)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

private fun linearChannel(channel: Float): Double {
    // Work from the 8-bit value so the result matches the hex arithmetic of the WCAG formula.
    val c = (channel * 255f).roundToInt() / 255.0
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}
