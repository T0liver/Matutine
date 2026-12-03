package hu.toliver.matutine.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import hu.toliver.matutine.edition.EDITION_THEME_DARK
import hu.toliver.matutine.edition.EDITION_THEME_LIGHT
import hu.toliver.matutine.edition.EDITION_THEME_SYSTEM
import hu.toliver.matutine.theme.LocalMatutineEditionColors
import hu.toliver.matutine.theme.LocalMatutineEditionTypography
import hu.toliver.matutine.theme.rememberFrostEditionTypography
import hu.toliver.matutine.theme.toEditionColors

/*
 * The theme of the First Light design (DESIGN.md; spec section 3.1). One call provides the
 * colours, the type scale, the width class, the input kind, reduced motion, the Material 3
 * colour scheme, typography and shapes, and the surfaces nobody draws (text selection, the
 * content colour, the Android ripple and the Desktop scrollbar).
 *
 * Until Story 8.1 it also fills the old edition colours and edition typography from the
 * Frost palette, so screens that are not rebuilt yet render in Frost at once.
 */

/** Which palette the reader wants: follow the system, or Light, or Dark. */
enum class ThemeMode {
    System,
    Light,
    Dark,
    ;

    /** The id stored in the reader settings: one of the `EDITION_THEME_*` ids in core. */
    val id: String
        get() = when (this) {
            System -> EDITION_THEME_SYSTEM
            Light -> EDITION_THEME_LIGHT
            Dark -> EDITION_THEME_DARK
        }

    companion object {
        /**
         * `"light"` is [Light], `"dark"` is [Dark], `"system"` is [System]. Anything else (the
         * old `"newsprint"`, an unknown id, a missing id) is [System].
         */
        fun fromId(id: String?): ThemeMode = when (id?.trim()?.lowercase()) {
            EDITION_THEME_LIGHT -> Light
            EDITION_THEME_DARK -> Dark
            else -> System
        }
    }
}

/** The palette for [mode]. [systemDark] is the system's dark setting, read only for [ThemeMode.System]. */
internal fun frostColorsFor(mode: ThemeMode, systemDark: Boolean): MatutineColors = when (mode) {
    ThemeMode.Light -> FrostLight
    ThemeMode.Dark -> FrostDark
    ThemeMode.System -> if (systemDark) FrostDark else FrostLight
}

/**
 * The type scale of the running theme. Until a theme provides it there is none: the scale
 * needs the loaded fonts, so it has no honest default.
 */
val LocalMatutineType = staticCompositionLocalOf<MatutineType> {
    error("MatutineTheme is not provided: wrap the content in MatutineTheme { }")
}

/**
 * Provides the Frost theme for [mode]. With [ThemeMode.System] it follows the system dark
 * setting on Android, Desktop and the web.
 */
@Composable
fun MatutineTheme(
    mode: ThemeMode = ThemeMode.System,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val colors = remember(mode, systemDark) { frostColorsFor(mode, systemDark) }
    val widthClass = rememberWidthClass()
    val inputKind = rememberInputKind(widthClass)
    val type = rememberMatutineType(widthClass)
    val reducedMotion = remember { prefersReducedMotion() }
    val colorScheme = remember(colors) { colors.toColorScheme() }
    val typography = remember(type) { type.toTypography() }
    val selectionColors = remember(colors) {
        TextSelectionColors(handleColor = colors.sig, backgroundColor = colors.sel)
    }
    val editionColors = remember(colors) { colors.toEditionColors() }
    val editionTypography = rememberFrostEditionTypography(editionColors)

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = MatutineShapes.material,
        typography = typography,
    ) {
        CompositionLocalProvider(
            LocalMatutineColors provides colors,
            LocalMatutineType provides type,
            LocalWidthClass provides widthClass,
            LocalInputKind provides inputKind,
            LocalReducedMotion provides reducedMotion,
            LocalTextSelectionColors provides selectionColors,
            LocalContentColor provides colors.ink,
            LocalMatutineEditionColors provides editionColors,
            LocalMatutineEditionTypography provides editionTypography,
        ) {
            ProvidePlatformChrome(content)
        }
    }
}

/** Read the running theme's tokens: `MatutineTheme.colors.ink`, `MatutineTheme.type.lead`. */
object MatutineTheme {
    val colors: MatutineColors
        @Composable @ReadOnlyComposable get() = LocalMatutineColors.current

    val type: MatutineType
        @Composable @ReadOnlyComposable get() = LocalMatutineType.current
}

/**
 * Themes the surfaces a platform draws for itself, from the colours the theme just provided
 * through [LocalMatutineColors]. Android: an `ink` ripple at 10%. Desktop: the scrollbar, an
 * 8dp thumb in `border`. The web: nothing to add.
 */
@Composable
expect fun ProvidePlatformChrome(content: @Composable () -> Unit)
