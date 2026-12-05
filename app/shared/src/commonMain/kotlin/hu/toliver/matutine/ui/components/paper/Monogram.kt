package hu.toliver.matutine.ui.components.paper

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space

/*
 * The source monogram of the First Light design (spec section 3.7): a `glide` circle holding
 * two initials in `meta` 600 `ink`, or a 20dp icon.
 */

/** Default diameter of a [Monogram]: 40dp. */
internal val MonogramDefaultSize: Dp = Space.s10

/** Icon size inside a [Monogram]: 20dp. */
internal val MonogramIconSize: Dp = Space.s5

private val GenericFeedSubdomains = setOf("www", "feeds", "feed", "rss", "atom")

/**
 * Extracts the display host from a feed, calendar or CalDAV [url], stripping scheme, userinfo,
 * port, path and a leading `www.`. Falls back to the trimmed input when no host can be parsed.
 */
fun sourceHost(url: String): String {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return ""
    val afterScheme = trimmed.substringAfter("://", trimmed)
    val authority = afterScheme
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .substringAfterLast('@')
    val host = if (authority.startsWith('[')) {
        val end = authority.indexOf(']')
        if (end > 0) authority.substring(0, end + 1) else authority
    } else {
        authority.substringBefore(':')
    }
    val stripped = if (host.startsWith("www.", ignoreCase = true) && host.length > 4) {
        host.substring(4)
    } else {
        host
    }
    return stripped.ifBlank { trimmed }
}

/**
 * Up to two uppercase initials for [text]:
 * - Multi-word names ("Dev Wire") take the first letter of the first two words ("DW").
 * - Domain hosts ("feeds.bbci.co.uk", "dev-wire.example") skip generic feed prefixes (`www`,
 *   `feeds`, `rss`, `atom`) when another domain label follows, then take the first letters of
 *   hyphenated words ("DW") or the first two letters of a single word ("BB").
 */
internal fun monogramInitials(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return ""

    val words = trimmed.split(' ', '\t').filter { it.isNotEmpty() }
    if (words.size >= 2) {
        val first = words[0].firstOrNull { it.isLetterOrDigit() }
        val second = words[1].firstOrNull { it.isLetterOrDigit() }
        if (first != null && second != null) {
            return "${first.uppercaseChar()}${second.uppercaseChar()}"
        }
    }

    val token = words.first()
    val primary = if ('.' in token) {
        var labels = token.split('.').filter { it.isNotEmpty() }
        while (labels.size >= 3 && labels.first().lowercase() in GenericFeedSubdomains) {
            labels = labels.drop(1)
        }
        labels.firstOrNull().orEmpty()
    } else {
        token
    }

    val segments = primary
        .split('-', '_')
        .map { part -> part.filter { it.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }
    if (segments.size >= 2) {
        return "${segments[0].first().uppercaseChar()}${segments[1].first().uppercaseChar()}"
    }
    val chars = segments.firstOrNull().orEmpty().take(2)
    return chars.uppercase()
}

/**
 * A round `glide` badge showing up to two initials from [text] in `meta` 600 `ink`, or a 20dp
 * [icon] in `ink`. Decorative (`clearAndSetSemantics`): the surrounding row carries the name.
 */
@Composable
fun Monogram(
    text: String? = null,
    icon: ImageVector? = null,
    size: Dp = MonogramDefaultSize,
    modifier: Modifier = Modifier,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    Box(
        modifier = modifier
            .size(size)
            .background(colors.glide, MatutineShapes.full)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(MonogramIconSize),
                tint = colors.ink,
            )
        } else if (!text.isNullOrBlank()) {
            val initials = monogramInitials(text)
            if (initials.isNotEmpty()) {
                Text(
                    text = initials,
                    style = type.meta.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink,
                    maxLines = 1,
                )
            }
        }
    }
}
