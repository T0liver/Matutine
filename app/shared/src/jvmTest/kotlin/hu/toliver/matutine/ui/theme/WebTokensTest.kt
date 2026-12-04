package hu.toliver.matutine.ui.theme

import androidx.compose.ui.graphics.Color
import java.io.File
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Keeps the web token gate's `tokens.css` in step with [FrostLight] and [FrostDark]
 * (DESIGN.md, the No Literal Rule). `tokens.css` is the only CSS file allowed to hold a colour.
 */
class WebTokensTest {

    private val resources = findWebResources()
    private val css = File(resources, "tokens.css").readText()

    @Test
    fun lightValuesMatchFrostLight() {
        assertEquals(expected(FrostLight), parse(lightBlock(css)))
    }

    @Test
    fun darkValuesMatchFrostDark() {
        assertEquals(expected(FrostDark), parse(darkBlock(css)))
    }

    @Test
    fun stylesheetAndPageHoldNoColourLiteral() {
        val literal = Regex("#[0-9a-fA-F]{3,8}\\b|\\b(?:rgb|hsl)a?\\(")
        for (name in listOf("styles.css", "index.html")) {
            val found = literal.findAll(File(resources, name).readText()).map { it.value }.toList()
            assertTrue(found.isEmpty(), "$name holds colour literals $found; use tokens.css")
        }
    }

    @Test
    fun pageLoadsTokensBeforeStyles() {
        val html = File(resources, "index.html").readText()
        val tokens = html.indexOf("href=\"tokens.css\"")
        val styles = html.indexOf("href=\"styles.css\"")
        assertTrue(tokens in 0 until styles, "index.html must link tokens.css before styles.css")
    }

    private fun expected(colors: MatutineColors): Map<String, String> = linkedMapOf(
        "--bg" to hex(colors.bg),
        "--surface-lowest" to hex(colors.surfaceLowest),
        "--surface-low" to hex(colors.surfaceLow),
        "--surf" to hex(colors.surf),
        "--field" to hex(colors.field),
        "--pop" to hex(colors.pop),
        "--key" to hex(colors.key),
        "--press" to hex(colors.press),
        "--glide" to hex(colors.glide),
        "--rule" to hex(colors.rule),
        "--border" to hex(colors.border),
        "--ink" to hex(colors.ink),
        "--ink2" to hex(colors.ink2),
        "--sig" to hex(colors.sig),
        "--on-sig" to hex(colors.onSig),
        "--sel" to hex(colors.sel),
        "--shade" to hex(colors.shade),
        "--scrim" to hex(colors.scrim),
    )

    /** `#RRGGBB`, or `#RRGGBBAA` when the colour is not opaque. */
    private fun hex(color: Color): String {
        fun channel(value: Float) = "%02X".format((value * 255f).roundToInt())
        val rgb = channel(color.red) + channel(color.green) + channel(color.blue)
        val alpha = (color.alpha * 255f).roundToInt()
        return if (alpha == 255) "#$rgb" else "#$rgb${channel(color.alpha)}"
    }

    /** The declarations of the first `:root` block, which holds the light values. */
    private fun lightBlock(source: String): String {
        val start = source.indexOf(":root")
        return source.substring(start, source.indexOf("}", start))
    }

    /** The declarations of the `:root` block inside `prefers-color-scheme: dark`. */
    private fun darkBlock(source: String): String {
        val media = source.indexOf("@media (prefers-color-scheme: dark)")
        assertTrue(media >= 0, "tokens.css has no prefers-color-scheme: dark block")
        val start = source.indexOf(":root", media)
        return source.substring(start, source.indexOf("}", start))
    }

    /** Every `--name: #hex;` declaration of a block, in order of appearance. */
    private fun parse(block: String): Map<String, String> {
        val declaration = Regex("(--[a-z0-9-]+)\\s*:\\s*(#[0-9A-Fa-f]+)\\s*;")
        return declaration.findAll(block).associate { it.groupValues[1] to it.groupValues[2].uppercase() }
    }

    /** Gradle runs tests in `app/shared`, an IDE may run them elsewhere: walk up to find the file. */
    private fun findWebResources(): File {
        val relative = "app/webApp/src/webMain/resources"
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            val candidate = File(dir, relative)
            if (File(candidate, "tokens.css").isFile) return candidate
            dir = dir.parentFile
        }
        error("Could not find $relative above ${System.getProperty("user.dir")}")
    }
}
