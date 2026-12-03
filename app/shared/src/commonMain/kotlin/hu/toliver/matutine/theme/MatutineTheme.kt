package hu.toliver.matutine.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import hu.toliver.matutine.ui.theme.ThemeMode
import hu.toliver.matutine.ui.theme.MatutineTheme as FrostTheme

/*
 * Compatibility shim until Story 8.1. The theme is `ui/theme/MatutineTheme.kt`; this file only
 * keeps the old call `MatutineTheme(editionColors = ...) { }` working, and the old
 * `LocalMatutineEditionTypography` that unmigrated screens still read.
 */

val LocalMatutineEditionTypography = staticCompositionLocalOf<MatutineEditionTypography> {
    error("Matutine edition typography not provided")
}

/**
 * The old entry point. [editionColors] is no longer read: every screen renders in the Frost
 * palette, and the theme follows the system dark setting. It fills the full window as before.
 */
@Composable
fun MatutineTheme(
    @Suppress("UNUSED_PARAMETER") editionColors: MatutineEditionColors = MatutineEditionColors.newsprint(),
    content: @Composable () -> Unit,
) {
    FrostTheme(mode = ThemeMode.System) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

/**
 * The old edition typography with its colours taken from [colors] instead of Newsprint, so a
 * screen that reads `typography.body` without a colour is still legible in the dark theme.
 * Sizes and faces stay as they were until the screen is rebuilt.
 */
@Composable
internal fun rememberFrostEditionTypography(colors: MatutineEditionColors): MatutineEditionTypography {
    val typography = rememberMatutineEditionTypography(compactMasthead = true)
    return remember(typography, colors) { typography.withColors(colors) }
}

/** The styles with their colour set: [MatutineEditionColors.inkSecondary] for meta and kicker, ink for the rest. */
internal fun MatutineEditionTypography.withColors(colors: MatutineEditionColors): MatutineEditionTypography =
    copy(
        masthead = masthead.copy(color = colors.ink),
        mastheadCompact = mastheadCompact.copy(color = colors.ink),
        lead = lead.copy(color = colors.ink),
        leadCompact = leadCompact.copy(color = colors.ink),
        story = story.copy(color = colors.ink),
        note = note.copy(color = colors.ink),
        briefing = briefing.copy(color = colors.ink),
        body = body.copy(color = colors.ink),
        meta = meta.copy(color = colors.inkSecondary),
        kicker = kicker.copy(color = colors.inkSecondary),
        typewriter = typewriter.copy(color = colors.ink),
    )
