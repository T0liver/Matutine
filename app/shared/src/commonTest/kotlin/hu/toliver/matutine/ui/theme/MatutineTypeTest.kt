package hu.toliver.matutine.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the type scale of DESIGN.md (Typography) for each width class. The families are
 * stand-ins, so the test needs no font resource: it pins size, line height, weight,
 * tracking, line breaking and the Material 3 mapping.
 */
class MatutineTypeTest {

    private val newsreader = FontFamily.Serif
    private val sourceSerif = FontFamily.Cursive
    private val grotesk = FontFamily.SansSerif

    private fun type(widthClass: WidthClass) =
        buildMatutineType(widthClass, newsreader, sourceSerif, grotesk)

    private fun TextStyle.size() = fontSize.value
    private fun TextStyle.height() = lineHeight.value
    private fun TextStyle.tracking() = letterSpacing.value

    private fun MatutineType.roles(): Map<String, TextStyle> = mapOf(
        "masthead" to masthead, "lead" to lead, "typewriterName" to typewriterName,
        "secondary" to secondary, "title" to title, "barTitle" to barTitle, "note" to note,
        "sub" to sub, "section" to section, "briefing" to briefing, "reading" to reading,
        "ui" to ui, "control" to control, "controlStrong" to controlStrong, "meta" to meta,
        "key" to key, "deckLead" to deckLead, "rowTitle" to rowTitle, "input" to input,
        "time" to time, "stamp" to stamp,
    )

    @Test
    fun leadSecondaryAndNoteSizesPerClass() {
        val expected = mapOf(
            WidthClass.Compact to Triple(34f, 23f, 19f),
            WidthClass.Medium to Triple(34f, 23f, 19f),
            WidthClass.Expanded to Triple(52f, 26f, 19f),
        )
        for ((widthClass, sizes) in expected) {
            val t = type(widthClass)
            assertEquals(sizes.first, t.lead.size(), "lead size at $widthClass")
            assertEquals(sizes.second, t.secondary.size(), "secondary size at $widthClass")
            assertEquals(sizes.third, t.note.size(), "note size at $widthClass")
        }
    }

    @Test
    fun rankReadsLeadOverSecondaryOverNoteInEveryClass() {
        for (widthClass in WidthClass.entries) {
            val t = type(widthClass)
            assertTrue(t.lead.size() > t.secondary.size(), "lead > secondary at $widthClass")
            assertTrue(t.secondary.size() > t.note.size(), "secondary > note at $widthClass")
        }
    }

    @Test
    fun mastheadIs56And76And96() {
        assertEquals(56f, type(WidthClass.Compact).masthead.size())
        assertEquals(76f, type(WidthClass.Medium).masthead.size())
        assertEquals(96f, type(WidthClass.Expanded).masthead.size())
        assertEquals(52f, type(WidthClass.Compact).masthead.height())
        assertEquals(70f, type(WidthClass.Medium).masthead.height())
        assertEquals(88f, type(WidthClass.Expanded).masthead.height())
    }

    @Test
    fun scaledRolesCarryTheirLineHeightsPerClass() {
        val lead = mapOf(WidthClass.Compact to 36f, WidthClass.Medium to 36f, WidthClass.Expanded to 56f)
        val secondary = mapOf(WidthClass.Compact to 28f, WidthClass.Medium to 28f, WidthClass.Expanded to 30f)
        val briefing = mapOf(WidthClass.Compact to 19f, WidthClass.Medium to 19f, WidthClass.Expanded to 21f)
        val briefingHeight = mapOf(WidthClass.Compact to 30f, WidthClass.Medium to 30f, WidthClass.Expanded to 32f)
        val deck = mapOf(WidthClass.Compact to 18f, WidthClass.Medium to 18f, WidthClass.Expanded to 21f)
        val deckHeight = mapOf(WidthClass.Compact to 28f, WidthClass.Medium to 28f, WidthClass.Expanded to 32f)
        for (widthClass in WidthClass.entries) {
            val t = type(widthClass)
            assertEquals(lead.getValue(widthClass), t.lead.height(), "lead height at $widthClass")
            assertEquals(secondary.getValue(widthClass), t.secondary.height(), "secondary height at $widthClass")
            assertEquals(briefing.getValue(widthClass), t.briefing.size(), "briefing size at $widthClass")
            assertEquals(briefingHeight.getValue(widthClass), t.briefing.height(), "briefing height at $widthClass")
            assertEquals(deck.getValue(widthClass), t.deckLead.size(), "deck size at $widthClass")
            assertEquals(deckHeight.getValue(widthClass), t.deckLead.height(), "deck height at $widthClass")
        }
    }

    @Test
    fun fixedRolesKeepOneSizeInEveryClass() {
        // role -> size, line height, tracking in em
        val fixed = mapOf<String, Triple<Float, Float, Float>>(
            "typewriterName" to Triple(44f, 48f, -0.03f),
            "title" to Triple(24f, 28f, -0.01f),
            "barTitle" to Triple(22f, 28f, -0.01f),
            "note" to Triple(19f, 24f, 0f),
            "sub" to Triple(16f, 22f, 0f),
            "section" to Triple(13f, 16f, 0.07f),
            "reading" to Triple(17f, 26f, 0f),
            "ui" to Triple(15f, 22f, 0f),
            "control" to Triple(15f, 20f, 0f),
            "controlStrong" to Triple(15f, 20f, 0f),
            "meta" to Triple(14f, 20f, 0f),
            "key" to Triple(12f, 16f, 0f),
            "rowTitle" to Triple(16f, 22f, 0f),
            "input" to Triple(16f, 24f, 0f),
            "time" to Triple(15f, 20f, 0f),
            "stamp" to Triple(12f, 16f, 0.08f),
        )
        for (widthClass in WidthClass.entries) {
            val roles = type(widthClass).roles()
            for ((name, expected) in fixed) {
                val style = roles.getValue(name)
                assertEquals(expected.first, style.size(), "$name size at $widthClass")
                assertEquals(expected.second, style.height(), "$name line height at $widthClass")
                assertEquals(expected.third, style.tracking(), 1e-6f, "$name tracking at $widthClass")
            }
        }
    }

    @Test
    fun trackingOfTheScaledHeadlines() {
        for (widthClass in WidthClass.entries) {
            val t = type(widthClass)
            assertEquals(-0.03f, t.masthead.tracking(), 1e-6f)
            assertEquals(-0.02f, t.lead.tracking(), 1e-6f)
            assertEquals(-0.01f, t.secondary.tracking(), 1e-6f)
            assertEquals(0f, t.briefing.tracking(), 1e-6f)
        }
    }

    @Test
    fun weightsFollowTheHierarchyTable() {
        val t = type(WidthClass.Compact)
        val expected = mapOf(
            "masthead" to FontWeight.SemiBold, "lead" to FontWeight.SemiBold,
            "typewriterName" to FontWeight.SemiBold, "secondary" to FontWeight.Medium,
            "title" to FontWeight.SemiBold, "barTitle" to FontWeight.SemiBold,
            "note" to FontWeight.Medium, "sub" to FontWeight.SemiBold,
            "section" to FontWeight.SemiBold, "briefing" to FontWeight.Normal,
            "reading" to FontWeight.Normal, "ui" to FontWeight.Normal,
            "control" to FontWeight.Medium, "controlStrong" to FontWeight.SemiBold,
            "meta" to FontWeight.Medium, "key" to FontWeight.SemiBold,
            "deckLead" to FontWeight.Normal, "rowTitle" to FontWeight.Medium,
            "input" to FontWeight.Normal, "time" to FontWeight.SemiBold,
            "stamp" to FontWeight.SemiBold,
        )
        val roles = t.roles()
        assertEquals(expected.keys, roles.keys)
        for ((name, weight) in expected) {
            assertEquals(weight, roles.getValue(name).fontWeight, "$name weight")
        }
    }

    @Test
    fun eachRoleUsesItsOneFace() {
        val t = type(WidthClass.Compact)
        val serifHeadlines = listOf(t.masthead, t.lead, t.typewriterName, t.secondary, t.title, t.barTitle, t.note)
        val readingFace = listOf(t.briefing, t.reading, t.deckLead)
        val interfaceFace = listOf(
            t.sub, t.section, t.ui, t.control, t.controlStrong, t.meta, t.key,
            t.rowTitle, t.input, t.time, t.stamp,
        )
        serifHeadlines.forEach { assertEquals(newsreader, it.fontFamily) }
        readingFace.forEach { assertEquals(sourceSerif, it.fontFamily) }
        interfaceFace.forEach { assertEquals(grotesk, it.fontFamily) }
    }

    @Test
    fun noStyleCarriesAColour() {
        for (widthClass in WidthClass.entries) {
            for ((name, style) in type(widthClass).roles()) {
                assertEquals(Color.Unspecified, style.color, "$name colour at $widthClass")
                assertNull(style.brush, "$name brush at $widthClass")
            }
        }
    }

    @Test
    fun headlinesBalanceAndProseWraps() {
        for (widthClass in WidthClass.entries) {
            val t = type(widthClass)
            val headlines = listOf(t.masthead, t.lead, t.typewriterName, t.secondary, t.title, t.barTitle, t.note)
            val prose = listOf(t.briefing, t.reading, t.ui, t.deckLead)
            headlines.forEach { assertEquals(LineBreak.Heading, it.lineBreak, "headline line break at $widthClass") }
            prose.forEach { assertEquals(LineBreak.Paragraph, it.lineBreak, "prose line break at $widthClass") }
        }
    }

    @Test
    fun onlyTimeAsksForTabularFigures() {
        for (widthClass in WidthClass.entries) {
            val roles = type(widthClass).roles()
            assertEquals("tnum", roles.getValue("time").fontFeatureSettings)
            for ((name, style) in roles) {
                if (name != "time") assertNull(style.fontFeatureSettings, "$name has no font feature")
            }
        }
    }

    @Test
    fun toTypographyMapsTheRolesToTheFifteenSlots() {
        for (widthClass in WidthClass.entries) {
            val t = type(widthClass)
            val m = t.toTypography()
            assertEquals(t.masthead, m.displayLarge)
            assertEquals(t.lead, m.displayMedium)
            assertEquals(t.typewriterName, m.displaySmall)
            assertEquals(t.secondary, m.headlineLarge)
            assertEquals(t.title, m.headlineMedium)
            assertEquals(t.barTitle, m.headlineSmall)
            assertEquals(t.note, m.titleLarge)
            assertEquals(t.sub, m.titleMedium)
            assertEquals(t.section, m.titleSmall)
            assertEquals(t.briefing, m.bodyLarge)
            assertEquals(t.reading, m.bodyMedium)
            assertEquals(t.ui, m.bodySmall)
            assertEquals(t.control, m.labelLarge)
            assertEquals(t.meta, m.labelMedium)
            assertEquals(t.key, m.labelSmall)
        }
    }
}
