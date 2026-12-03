package hu.toliver.matutine.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.ThemeMode
import hu.toliver.matutine.ui.theme.frostColorsFor

data class MatutineEditionColors(
    val paper: Color,
    val ink: Color,
    val inkSecondary: Color,
    val rule: Color,
    val accent: Color,
    val error: Color,
) {
    companion object {
        fun newsprint(): MatutineEditionColors = MatutineEditionColors(
            paper = NewsprintColors.paper,
            ink = NewsprintColors.ink,
            inkSecondary = NewsprintColors.inkSecondary,
            rule = NewsprintColors.rule,
            accent = NewsprintColors.accent,
            error = NewsprintColors.error,
        )
    }
}

/**
 * The old edition colours filled from a Frost palette: paper is `bg`, ink is `ink`,
 * inkSecondary is `ink2`, rule is `rule`, and accent and error are both `sig`. It lets screens
 * that are not rebuilt yet render in Frost. Removed with the old theme in Story 8.1.
 */
fun MatutineColors.toEditionColors(): MatutineEditionColors = MatutineEditionColors(
    paper = bg,
    ink = ink,
    inkSecondary = ink2,
    rule = rule,
    accent = sig,
    error = sig,
)

val LocalMatutineEditionColors = staticCompositionLocalOf { FrostLight.toEditionColors() }

object EditionThemeColors {
    val current: MatutineEditionColors
        @Composable get() = LocalMatutineEditionColors.current
}

/**
 * The edition colours for a stored theme id: `light` and `dark` give the Frost palette of that
 * name, and `system`, an unknown id or the old `newsprint` give the palette that follows
 * [systemDark]. It no longer forces Newsprint.
 */
fun resolveEditionTheme(themeId: String, systemDark: Boolean = false): MatutineEditionColors =
    frostColorsFor(ThemeMode.fromId(themeId), systemDark).toEditionColors()
