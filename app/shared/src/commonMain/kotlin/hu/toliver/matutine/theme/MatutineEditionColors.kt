package hu.toliver.matutine.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import hu.toliver.matutine.edition.DEFAULT_EDITION_THEME
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.MatutineColors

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

fun resolveEditionTheme(themeId: String): MatutineEditionColors = when (themeId.trim().lowercase()) {
    DEFAULT_EDITION_THEME -> MatutineEditionColors.newsprint()
    else -> MatutineEditionColors.newsprint()
}
