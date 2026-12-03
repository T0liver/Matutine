package hu.toliver.matutine.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import matutine.app.shared.generated.resources.Res
import matutine.app.shared.generated.resources.newsreader_medium
import matutine.app.shared.generated.resources.newsreader_semibold
import matutine.app.shared.generated.resources.schibsted_grotesk_medium
import matutine.app.shared.generated.resources.schibsted_grotesk_regular
import matutine.app.shared.generated.resources.schibsted_grotesk_semibold
import matutine.app.shared.generated.resources.source_serif4_regular
import org.jetbrains.compose.resources.Font

/*
 * The three type families of the First Light design (DESIGN.md, Typography).
 * Every file is a static OFL instance, never a variable font, so Android, Skia
 * (Desktop) and the web draw the same weights.
 *
 * Each family is built once per composition. On the web the resource fonts load
 * asynchronously: Font() returns a placeholder until the bytes arrive, so the
 * family is remembered against the loaded Font values and rebuilt when they change.
 */

/** Newsreader 16pt: headlines and titles (Medium 500, SemiBold 600). */
@Composable
fun newsreader(): FontFamily {
    val medium = Font(Res.font.newsreader_medium, FontWeight.Medium)
    val semiBold = Font(Res.font.newsreader_semibold, FontWeight.SemiBold)
    return remember(medium, semiBold) { FontFamily(medium, semiBold) }
}

/**
 * Source Serif 4: reading text. Registered once, at Normal weight, so a bold request
 * never selects a synthesized fake bold from the same file.
 */
@Composable
fun sourceSerif(): FontFamily {
    val regular = Font(Res.font.source_serif4_regular, FontWeight.Normal)
    return remember(regular) { FontFamily(regular) }
}

/** Schibsted Grotesk: controls and metadata (Regular 400, Medium 500, SemiBold 600). */
@Composable
fun schibstedGrotesk(): FontFamily {
    val regular = Font(Res.font.schibsted_grotesk_regular, FontWeight.Normal)
    val medium = Font(Res.font.schibsted_grotesk_medium, FontWeight.Medium)
    val semiBold = Font(Res.font.schibsted_grotesk_semibold, FontWeight.SemiBold)
    return remember(regular, medium, semiBold) { FontFamily(regular, medium, semiBold) }
}
