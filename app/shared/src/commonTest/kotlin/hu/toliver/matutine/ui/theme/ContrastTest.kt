package hu.toliver.matutine.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Recomputes the "Verified contrast pairs" table of DESIGN.md with the WCAG 2.2 formula,
 * for both themes. Text pairs must reach 4.5, UI pairs (control edges, the focus ring) 3.0.
 * Each row also pins the documented ratio to two decimals, so a changed token fails here
 * until DESIGN.md and the palette agree again.
 */
class ContrastTest {

    private enum class Kind(val minimum: Double) {
        Text(4.5),
        Ui(3.0),

        /** Decorative hairline: documented, exempt from the minimum. */
        Decorative(1.0),
    }

    private class PairRow(
        val name: String,
        val foreground: (MatutineColors) -> Color,
        val background: (MatutineColors) -> Color,
        val kind: Kind,
        val light: Double,
        val dark: Double,
    )

    private val pairs = listOf(
        PairRow("ink on bg", { it.ink }, { it.bg }, Kind.Text, 17.02, 16.14),
        PairRow("ink on surf", { it.ink }, { it.surf }, Kind.Text, 15.32, 14.58),
        PairRow("ink on field", { it.ink }, { it.field }, Kind.Text, 17.68, 15.59),
        PairRow("ink on pop", { it.ink }, { it.pop }, Kind.Text, 17.68, 13.62),
        PairRow("ink on glide", { it.ink }, { it.glide }, Kind.Text, 15.07, 12.21),
        PairRow("ink on sel", { it.ink }, { it.sel }, Kind.Text, 12.18, 9.57),
        PairRow("bg on ink", { it.bg }, { it.ink }, Kind.Text, 17.02, 16.14),
        PairRow("ink2 on bg", { it.ink2 }, { it.bg }, Kind.Text, 6.77, 9.16),
        PairRow("ink2 on surf", { it.ink2 }, { it.surf }, Kind.Text, 6.09, 8.27),
        PairRow("ink2 on field", { it.ink2 }, { it.field }, Kind.Text, 7.03, 8.85),
        PairRow("ink2 on pop", { it.ink2 }, { it.pop }, Kind.Text, 7.03, 7.73),
        PairRow("ink2 on glide", { it.ink2 }, { it.glide }, Kind.Text, 6.00, 6.93),
        PairRow("ink2 on key", { it.ink2 }, { it.key }, Kind.Text, 5.69, 7.18),
        PairRow("sig on bg", { it.sig }, { it.bg }, Kind.Text, 5.37, 6.16),
        PairRow("sig on surf", { it.sig }, { it.surf }, Kind.Text, 4.84, 5.57),
        PairRow("sig on field", { it.sig }, { it.field }, Kind.Text, 5.59, 5.95),
        PairRow("sig on glide", { it.sig }, { it.glide }, Kind.Text, 4.76, 4.66),
        PairRow("sig on key", { it.sig }, { it.key }, Kind.Text, 4.52, 4.83),
        PairRow("onSig on sig", { it.onSig }, { it.sig }, Kind.Text, 5.48, 5.96),
        PairRow("border on bg", { it.border }, { it.bg }, Kind.Ui, 3.76, 3.90),
        PairRow("border on field", { it.border }, { it.field }, Kind.Ui, 3.91, 3.77),
        PairRow("border on surf", { it.border }, { it.surf }, Kind.Ui, 3.38, 3.52),
        PairRow("sig on bg (focus ring)", { it.sig }, { it.bg }, Kind.Ui, 5.37, 6.16),
        PairRow("rule on bg (hairline)", { it.rule }, { it.bg }, Kind.Decorative, 1.26, 1.44),
    )

    @Test
    fun everyPairClearsItsMinimumInLight() = assertEveryPair("light", FrostLight) { it.light }

    @Test
    fun everyPairClearsItsMinimumInDark() = assertEveryPair("dark", FrostDark) { it.dark }

    private fun assertEveryPair(theme: String, colors: MatutineColors, documented: (PairRow) -> Double) {
        for (pair in pairs) {
            val ratio = contrastRatio(pair.foreground(colors), pair.background(colors))
            assertTrue(
                ratio >= pair.kind.minimum,
                "$theme: ${pair.name} is $ratio, needs ${pair.kind.minimum}",
            )
            assertEquals(
                documented(pair),
                ratio,
                absoluteTolerance = 0.006,
                message = "$theme: ${pair.name} no longer matches the DESIGN.md table",
            )
        }
    }

    @Test
    fun hairlineIsDecorativeAndNeverReachesTheUiMinimum() {
        assertTrue(contrastRatio(FrostLight.rule, FrostLight.bg) < 3.0)
        assertTrue(contrastRatio(FrostDark.rule, FrostDark.bg) < 3.0)
    }

    @Test
    fun signalOnPressStaysBelowTextMinimumInLight() {
        // The rule "signal text never sits on press" stays documented by this number.
        val ratio = contrastRatio(FrostLight.sig, FrostLight.press)
        assertTrue(ratio < 4.5, "sig on press is $ratio in light, the DESIGN.md rule says it fails AA")
        assertEquals(4.39, ratio, absoluteTolerance = 0.006)
    }

    @Test
    fun contrastRatioFollowsTheWcagFormula() {
        val black = Color(0xFF000000)
        val white = Color(0xFFFFFFFF)
        assertEquals(21.0, contrastRatio(black, white), absoluteTolerance = 1e-9)
        assertEquals(21.0, contrastRatio(white, black), absoluteTolerance = 1e-9)
        assertEquals(1.0, contrastRatio(white, white), absoluteTolerance = 1e-9)
        // #777777 on white is the well-known 4.48:1 pair.
        assertEquals(4.48, contrastRatio(Color(0xFF777777), white), absoluteTolerance = 0.006)
    }

    @Test
    fun lightTokensHoldTheDocumentedValues() = assertTokens(
        FrostLight,
        "bg" to "F6FAFD", "surfaceLowest" to "FDFEFF", "surfaceLow" to "F0F4F9", "surf" to "E9EEF5",
        "field" to "FDFEFF", "pop" to "FDFEFF", "key" to "E0E7EE", "press" to "DDE4EA",
        "glide" to "E2EDFA", "rule" to "DBE0E7", "border" to "7A8188", "ink" to "13181D",
        "ink2" to "525960", "sig" to "BA3B14", "onSig" to "FFFBF9", "sel" to "FCCABD",
        "shade" to "1F262F38", "scrim" to "5213181D",
    )

    @Test
    fun darkTokensHoldTheDocumentedValues() = assertTokens(
        FrostDark,
        "bg" to "0D1115", "surfaceLowest" to "090D10", "surfaceLow" to "121519", "surf" to "181C21",
        "field" to "121519", "pop" to "1E2227", "key" to "23282E", "press" to "23282E",
        "glide" to "222B35", "rule" to "2C3136", "border" to "6C7279", "ink" to "EAEDF1",
        "ink2" to "AFB5BB", "sig" to "EE6B47", "onSig" to "280C05", "sel" to "5C2E22",
        "shade" to "80000000", "scrim" to "99000000",
    )

    private fun assertTokens(colors: MatutineColors, vararg expected: kotlin.Pair<String, String>) {
        val actual = mapOf(
            "bg" to colors.bg, "surfaceLowest" to colors.surfaceLowest, "surfaceLow" to colors.surfaceLow,
            "surf" to colors.surf, "field" to colors.field, "pop" to colors.pop, "key" to colors.key,
            "press" to colors.press, "glide" to colors.glide, "rule" to colors.rule,
            "border" to colors.border, "ink" to colors.ink, "ink2" to colors.ink2, "sig" to colors.sig,
            "onSig" to colors.onSig, "sel" to colors.sel, "shade" to colors.shade, "scrim" to colors.scrim,
        )
        assertEquals(actual.keys, expected.map { it.first }.toSet(), "every token is asserted")
        for ((token, hex) in expected) {
            assertEquals(hex, hexOf(actual.getValue(token)), "token $token")
        }
    }

    /** RRGGBB for an opaque colour, AARRGGBB when it carries alpha. */
    private fun hexOf(color: Color): String {
        val argb = color.toArgb().toLong() and 0xFFFFFFFFL
        val digits = argb.toString(16).uppercase().padStart(8, '0')
        return if (digits.startsWith("FF")) digits.drop(2) else digits
    }

    @Test
    fun colorSchemeMapsEveryRoleAsDocumented() {
        for (colors in listOf(FrostLight, FrostDark)) {
            val scheme = colors.toColorScheme()
            val theme = if (colors.isDark) "dark" else "light"
            assertEquals(colors.ink, scheme.primary, "$theme primary")
            assertEquals(colors.bg, scheme.onPrimary, "$theme onPrimary")
            assertEquals(colors.glide, scheme.primaryContainer, "$theme primaryContainer")
            assertEquals(colors.ink, scheme.onPrimaryContainer, "$theme onPrimaryContainer")
            assertEquals(colors.ink2, scheme.secondary, "$theme secondary")
            assertEquals(colors.bg, scheme.onSecondary, "$theme onSecondary")
            assertEquals(colors.surf, scheme.secondaryContainer, "$theme secondaryContainer")
            assertEquals(colors.ink, scheme.onSecondaryContainer, "$theme onSecondaryContainer")
            assertEquals(colors.sig, scheme.tertiary, "$theme tertiary")
            assertEquals(colors.onSig, scheme.onTertiary, "$theme onTertiary")
            assertEquals(colors.sel, scheme.tertiaryContainer, "$theme tertiaryContainer")
            assertEquals(colors.ink, scheme.onTertiaryContainer, "$theme onTertiaryContainer")
            assertEquals(colors.sig, scheme.error, "$theme error")
            assertEquals(colors.onSig, scheme.onError, "$theme onError")
            assertEquals(colors.sel, scheme.errorContainer, "$theme errorContainer")
            assertEquals(colors.ink, scheme.onErrorContainer, "$theme onErrorContainer")
            assertEquals(colors.bg, scheme.background, "$theme background")
            assertEquals(colors.ink, scheme.onBackground, "$theme onBackground")
            assertEquals(colors.bg, scheme.surface, "$theme surface")
            assertEquals(colors.ink, scheme.onSurface, "$theme onSurface")
            assertEquals(colors.surf, scheme.surfaceVariant, "$theme surfaceVariant")
            assertEquals(colors.ink2, scheme.onSurfaceVariant, "$theme onSurfaceVariant")
            assertEquals(colors.surfaceLowest, scheme.surfaceContainerLowest, "$theme surfaceContainerLowest")
            assertEquals(colors.surfaceLow, scheme.surfaceContainerLow, "$theme surfaceContainerLow")
            assertEquals(colors.surf, scheme.surfaceContainer, "$theme surfaceContainer")
            assertEquals(colors.press, scheme.surfaceContainerHighest, "$theme surfaceContainerHighest")
            assertEquals(scheme.surface, scheme.surfaceTint, "$theme surfaceTint equals the surface")
            assertEquals(colors.border, scheme.outline, "$theme outline")
            assertEquals(colors.rule, scheme.outlineVariant, "$theme outlineVariant")
            assertEquals(colors.ink, scheme.inverseSurface, "$theme inverseSurface")
            assertEquals(colors.bg, scheme.inverseOnSurface, "$theme inverseOnSurface")
            assertEquals(colors.glide, scheme.inversePrimary, "$theme inversePrimary")
            assertEquals(colors.scrim, scheme.scrim, "$theme scrim")
        }
        assertEquals(FrostLight.key, FrostLight.toColorScheme().surfaceContainerHigh, "light surfaceContainerHigh is the keycap")
        assertEquals(FrostDark.pop, FrostDark.toColorScheme().surfaceContainerHigh, "dark surfaceContainerHigh is the popover")
    }

    @Test
    fun surfaceRampIsMonotonicInBothThemes() {
        fun luminanceOrder(steps: List<Color>): List<Double> =
            steps.map { contrastRatio(it, Color(0xFF000000)) }

        // Light runs from the lightest to the darkest step, dark from the darkest to the lightest.
        val light = FrostLight.toColorScheme()
        val lightRamp = luminanceOrder(
            listOf(
                light.surfaceContainerLowest, light.surfaceContainerLow, light.surfaceContainer,
                light.surfaceContainerHigh, light.surfaceContainerHighest,
            ),
        )
        assertTrue(lightRamp.zipWithNext().all { (a, b) -> a >= b }, "light ramp gets darker: $lightRamp")

        val dark = FrostDark.toColorScheme()
        val darkRamp = luminanceOrder(
            listOf(
                dark.surfaceContainerLowest, dark.surfaceContainerLow, dark.surfaceContainer,
                dark.surfaceContainerHigh, dark.surfaceContainerHighest,
            ),
        )
        assertTrue(darkRamp.zipWithNext().all { (a, b) -> a <= b }, "dark ramp gets lighter: $darkRamp")
    }
}
