package hu.toliver.matutine.theme

import androidx.compose.ui.text.TextStyle
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import kotlin.test.Test
import kotlin.test.assertEquals

/** The old edition colours and typography, filled from Frost until Story 8.1. */
class FrostCompatibilityTest {

    @Test
    fun editionColorsAreFilledFromFrostLight() {
        val colors = FrostLight.toEditionColors()
        assertEquals(FrostLight.bg, colors.paper)
        assertEquals(FrostLight.ink, colors.ink)
        assertEquals(FrostLight.ink2, colors.inkSecondary)
        assertEquals(FrostLight.rule, colors.rule)
        assertEquals(FrostLight.sig, colors.accent)
        assertEquals(FrostLight.sig, colors.error)
    }

    @Test
    fun editionColorsAreFilledFromFrostDark() {
        val colors = FrostDark.toEditionColors()
        assertEquals(FrostDark.bg, colors.paper)
        assertEquals(FrostDark.ink, colors.ink)
        assertEquals(FrostDark.ink2, colors.inkSecondary)
        assertEquals(FrostDark.rule, colors.rule)
        assertEquals(FrostDark.sig, colors.accent)
        assertEquals(FrostDark.sig, colors.error)
    }

    @Test
    fun theEditionTypographyTakesItsColoursFromFrost() {
        val plain = TextStyle()
        val old = MatutineEditionTypography(
            masthead = plain, mastheadCompact = plain, lead = plain, leadCompact = plain,
            story = plain, note = plain, briefing = plain, body = plain, meta = plain,
            kicker = plain, typewriter = plain,
        )
        val colors = FrostDark.toEditionColors()
        val styled = old.withColors(colors)

        val inkStyles = listOf(
            styled.masthead, styled.mastheadCompact, styled.lead, styled.leadCompact, styled.story,
            styled.note, styled.briefing, styled.body, styled.typewriter,
        )
        inkStyles.forEach { assertEquals(FrostDark.ink, it.color) }
        assertEquals(FrostDark.ink2, styled.meta.color)
        assertEquals(FrostDark.ink2, styled.kicker.color)
    }
}
