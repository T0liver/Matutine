package hu.toliver.matutine.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/*
 * The type scale of the First Light design (DESIGN.md, Typography): every role with its
 * face, weight, size, line height and tracking for Compact, Medium and Expanded windows.
 *
 * No style carries a colour. Colour comes from the component, so the dark theme and any
 * future palette apply everywhere.
 */

/**
 * The three window width classes (DESIGN.md, Layout > Width classes).
 *
 * Declared here because the type scale is the first code to need it. Story 1.6 owns
 * the width-class file and moves this enum into `WidthClass.kt`, where it adds
 * `rememberWidthClass()`, the thresholds and `InputKind`.
 */
enum class WidthClass { Compact, Medium, Expanded }

/**
 * Every text role of the design. Fifteen of them map to the Material 3 slots in
 * [toTypography]; the other six (`controlStrong`, `deckLead`, `rowTitle`, `input`, `time`
 * and `stamp`) exist only here.
 *
 * `section` is uppercase at the call site (`text.uppercase()`), not in the style.
 */
@Immutable
class MatutineType(
    /** Edition name on the front page. Material `displayLarge`. */
    val masthead: TextStyle,
    /** The lead story's headline. Material `displayMedium`. */
    val lead: TextStyle,
    /** The first line of the typewriter. Material `displaySmall`. */
    val typewriterName: TextStyle,
    /** Secondary story headline. Material `headlineLarge`. */
    val secondary: TextStyle,
    /** Group titles, Interests questions, empty-state titles. Material `headlineMedium`. */
    val title: TextStyle,
    /** Screen title in the bar. Material `headlineSmall`. */
    val barTitle: TextStyle,
    /** Note story headline. Material `titleLarge`. */
    val note: TextStyle,
    /** Sub-heading: "News", "Calendars", "Keys". Material `titleMedium`. */
    val sub: TextStyle,
    /** Section label: Briefing, Calendar, Tasks. Material `titleSmall`. */
    val section: TextStyle,
    /** The briefing paragraph. Material `bodyLarge`. */
    val briefing: TextStyle,
    /** Story decks, events, tasks. Material `bodyMedium`. */
    val reading: TextStyle,
    /** Interface text: help, empty lines, notices, status. Material `bodySmall`. */
    val ui: TextStyle,
    /** Buttons, chips, segments, menu items. Material `labelLarge`. */
    val control: TextStyle,
    /** The label of the filled button: [control] at 600. */
    val controlStrong: TextStyle,
    /** Field labels, source lines, the date line. Material `labelMedium`. */
    val meta: TextStyle,
    /** Keycaps and tooltips. Material `labelSmall`. */
    val key: TextStyle,
    /** The lead story's deck. */
    val deckLead: TextStyle,
    /** Source and calendar row names. */
    val rowTitle: TextStyle,
    /** Text typed in settings fields and the command field. */
    val input: TextStyle,
    /** Event times, with tabular figures. */
    val time: TextStyle,
    /** The SAMPLE EDITION stamp. */
    val stamp: TextStyle,
)

/**
 * The scale for [widthClass], set in the three families of `MatutineFonts.kt`.
 * Rebuilt only when the width class or a loaded font changes (on the web the
 * resource fonts arrive asynchronously).
 */
@Composable
fun rememberMatutineType(widthClass: WidthClass): MatutineType {
    val newsreader = newsreader()
    val sourceSerif = sourceSerif()
    val grotesk = schibstedGrotesk()
    return remember(widthClass, newsreader, sourceSerif, grotesk) {
        buildMatutineType(widthClass, newsreader, sourceSerif, grotesk)
    }
}

/**
 * Pure builder behind [rememberMatutineType]. It takes the families as arguments so a
 * common test can check every value without loading a font resource.
 */
internal fun buildMatutineType(
    widthClass: WidthClass,
    newsreader: FontFamily,
    sourceSerif: FontFamily,
    grotesk: FontFamily,
): MatutineType {
    // The three values of a role, in the order Compact / Medium / Expanded.
    fun pick(compact: Int, medium: Int, expanded: Int): Int = when (widthClass) {
        WidthClass.Compact -> compact
        WidthClass.Medium -> medium
        WidthClass.Expanded -> expanded
    }

    fun headline(
        weight: FontWeight,
        size: Int,
        lineHeight: Int,
        tracking: Double,
    ) = TextStyle(
        fontFamily = newsreader,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = tracking.em,
        lineBreak = LineBreak.Heading,
    )

    fun prose(family: FontFamily, weight: FontWeight, size: Int, lineHeight: Int) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = 0.0.em,
        lineBreak = LineBreak.Paragraph,
    )

    fun interfaceStyle(
        weight: FontWeight,
        size: Int,
        lineHeight: Int,
        tracking: Double = 0.0,
        features: String? = null,
    ) = TextStyle(
        fontFamily = grotesk,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = tracking.em,
        fontFeatureSettings = features,
    )

    val control = interfaceStyle(FontWeight.Medium, size = 15, lineHeight = 20)

    return MatutineType(
        masthead = headline(
            FontWeight.SemiBold,
            size = pick(56, 76, 96),
            lineHeight = pick(52, 70, 88),
            tracking = -0.03,
        ),
        lead = headline(
            FontWeight.SemiBold,
            size = pick(34, 34, 52),
            lineHeight = pick(36, 36, 56),
            tracking = -0.02,
        ),
        typewriterName = headline(FontWeight.SemiBold, size = 44, lineHeight = 48, tracking = -0.03),
        secondary = headline(
            FontWeight.Medium,
            size = pick(23, 23, 26),
            lineHeight = pick(28, 28, 30),
            tracking = -0.01,
        ),
        title = headline(FontWeight.SemiBold, size = 24, lineHeight = 28, tracking = -0.01),
        barTitle = headline(FontWeight.SemiBold, size = 22, lineHeight = 28, tracking = -0.01),
        note = headline(FontWeight.Medium, size = 19, lineHeight = 24, tracking = 0.0),
        sub = interfaceStyle(FontWeight.SemiBold, size = 16, lineHeight = 22),
        section = interfaceStyle(FontWeight.SemiBold, size = 13, lineHeight = 16, tracking = 0.07),
        briefing = prose(
            sourceSerif,
            FontWeight.Normal,
            size = pick(19, 19, 21),
            lineHeight = pick(30, 30, 32),
        ),
        reading = prose(sourceSerif, FontWeight.Normal, size = 17, lineHeight = 26),
        ui = prose(grotesk, FontWeight.Normal, size = 15, lineHeight = 22),
        control = control,
        controlStrong = control.copy(fontWeight = FontWeight.SemiBold),
        meta = interfaceStyle(FontWeight.Medium, size = 14, lineHeight = 20),
        key = interfaceStyle(FontWeight.SemiBold, size = 12, lineHeight = 16),
        deckLead = prose(
            sourceSerif,
            FontWeight.Normal,
            size = pick(18, 18, 21),
            lineHeight = pick(28, 28, 32),
        ),
        rowTitle = interfaceStyle(FontWeight.Medium, size = 16, lineHeight = 22),
        input = interfaceStyle(FontWeight.Normal, size = 16, lineHeight = 24),
        time = interfaceStyle(FontWeight.SemiBold, size = 15, lineHeight = 20, features = "tnum"),
        stamp = interfaceStyle(FontWeight.SemiBold, size = 12, lineHeight = 16, tracking = 0.08),
    )
}

/** The fifteen Material 3 slots, filled from the roles (DESIGN.md, Hierarchy table). */
fun MatutineType.toTypography(): Typography = Typography(
    displayLarge = masthead,
    displayMedium = lead,
    displaySmall = typewriterName,
    headlineLarge = secondary,
    headlineMedium = title,
    headlineSmall = barTitle,
    titleLarge = note,
    titleMedium = sub,
    titleSmall = section,
    bodyLarge = briefing,
    bodyMedium = reading,
    bodySmall = ui,
    labelLarge = control,
    labelMedium = meta,
    labelSmall = key,
)
