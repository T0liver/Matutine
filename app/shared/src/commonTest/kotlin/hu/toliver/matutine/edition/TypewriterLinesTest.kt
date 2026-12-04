package hu.toliver.matutine.edition

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.buildMatutineType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TypewriterLinesTest {

    private val compactType = buildMatutineType(
        widthClass = WidthClass.Compact,
        newsreader = FontFamily.Serif,
        sourceSerif = FontFamily.Default,
        grotesk = FontFamily.SansSerif,
    )

    private val sampleEdition = Edition(
        id = "morning-2026-12-04",
        revision = 1,
        dayKey = "2026-12-04",
        role = EditionRole.morning,
        mastheadName = "Matutine",
        dateLine = "Friday, December 4, 2026",
        isSample = true,
        briefing = "The harbor is open.\nShips are moving.",
        stories = listOf(
            EditionStory(
                headline = "Lead headline",
                sourceName = "City Desk",
                deck = "Deck one.\nDeck one second line.",
                sourceUrl = "https://example.com/lead",
                rank = StoryRank.lead,
            ),
            EditionStory(
                headline = "Second headline",
                sourceName = "Wire",
                deck = "",
                sourceUrl = "http://example.com/two",
                rank = StoryRank.secondary,
            ),
            EditionStory(
                headline = "Third headline",
                sourceName = "Notes",
                deck = "",
                sourceUrl = "",
                rank = StoryRank.note,
            ),
        ),
        events = listOf(
            EditionEvent("Standup", "09:00"),
            EditionEvent("Lunch", "12:30"),
        ),
        tasks = listOf(
            EditionTask("Milk", completed = false),
            EditionTask("File notes", completed = true),
        ),
    )

    @Test
    fun constantsAndRankLabelsMatchSpecSectionFourFour() {
        assertEquals(22.dp, TypewriterGlideBleed)
        assertEquals("Lead", StoryRank.lead.typewriterLabel())
        assertEquals("Secondary", StoryRank.secondary.typewriterLabel())
        assertEquals("Note", StoryRank.note.typewriterLabel())

        // Empty ranks fall back to source order (lead, secondary, note...).
        assertEquals(StoryRank.lead, typewriterStoryRank(0, emptyList()))
        assertEquals(StoryRank.secondary, typewriterStoryRank(1, emptyList()))
        assertEquals(StoryRank.note, typewriterStoryRank(2, emptyList()))
        assertEquals(StoryRank.note, typewriterStoryRank(5, emptyList()))

        // Non-empty ranks preserve slots and default extra stories to note.
        val custom = listOf(StoryRank.lead, StoryRank.secondary, StoryRank.secondary, StoryRank.note)
        assertEquals(StoryRank.lead, typewriterStoryRank(0, custom))
        assertEquals(StoryRank.secondary, typewriterStoryRank(1, custom))
        assertEquals(StoryRank.secondary, typewriterStoryRank(2, custom))
        assertEquals(StoryRank.note, typewriterStoryRank(3, custom))
        assertEquals(StoryRank.note, typewriterStoryRank(4, custom))
    }

    @Test
    fun renderedEditionClassifiesEveryLineAndBlockIdenticallyToEditionTranscript() {
        val transcript = EditionTranscript.render(sampleEdition)
        val doc = analyzeTypewriterLines(transcript)

        val rolesByText = doc.lines.map { line ->
            transcript.substring(line.startOffset, line.endOffset) to line.role
        }

        assertEquals(
            listOf(
                "Matutine" to TypewriterLineRole.EditionName,
                "Friday, December 4, 2026" to TypewriterLineRole.Date,
                "SAMPLE EDITION" to TypewriterLineRole.SampleStamp,
                "" to TypewriterLineRole.Blank,
                "Briefing" to TypewriterLineRole.Section,
                "The harbor is open." to TypewriterLineRole.Briefing,
                "Ships are moving." to TypewriterLineRole.Briefing,
                "" to TypewriterLineRole.Blank,
                "Lead headline" to TypewriterLineRole.StoryHeadline(StoryRank.lead),
                "City Desk" to TypewriterLineRole.StorySource,
                "Deck one." to TypewriterLineRole.StoryDeck,
                "Deck one second line." to TypewriterLineRole.StoryDeck,
                "https://example.com/lead" to TypewriterLineRole.StoryLink,
                "" to TypewriterLineRole.Blank,
                "Second headline" to TypewriterLineRole.StoryHeadline(StoryRank.secondary),
                "Wire" to TypewriterLineRole.StorySource,
                "http://example.com/two" to TypewriterLineRole.StoryLink,
                "" to TypewriterLineRole.Blank,
                "Third headline" to TypewriterLineRole.StoryHeadline(StoryRank.note),
                "Notes" to TypewriterLineRole.StorySource,
                "" to TypewriterLineRole.Blank,
                "Calendar" to TypewriterLineRole.Section,
                "Standup" to TypewriterLineRole.EventTitle,
                "09:00" to TypewriterLineRole.EventTime,
                "" to TypewriterLineRole.Blank,
                "Lunch" to TypewriterLineRole.EventTitle,
                "12:30" to TypewriterLineRole.EventTime,
                "" to TypewriterLineRole.Blank,
                "Tasks" to TypewriterLineRole.Section,
                "[ ] Milk" to TypewriterLineRole.Task(
                    done = false,
                    markerEndOffset = transcript.indexOf("[ ] Milk") + 3,
                ),
                "[x] File notes" to TypewriterLineRole.Task(
                    done = true,
                    markerEndOffset = transcript.indexOf("[x] File notes") + 3,
                ),
            ),
            rolesByText,
        )

        val storyBlocks = doc.blocks.filter { it.kind == TypewriterBlockKind.Story }
        assertEquals(3, storyBlocks.size)
        assertEquals(listOf(0, 1, 2), storyBlocks.map { it.storyIndex })
        assertEquals(
            listOf(StoryRank.lead, StoryRank.secondary, StoryRank.note),
            storyBlocks.map { it.rank },
        )
    }

    @Test
    fun customRankSlotsStyleExtraSecondaryStoriesAndFallbackExtraStoriesToNote() {
        val text = """
            Matutine
            Friday

            Briefing
            Summary.

            First story
            Source A

            Second story
            Source B

            Third story
            Source C

            Fourth story
            Source D
        """.trimIndent()

        val slots = listOf(StoryRank.lead, StoryRank.secondary, StoryRank.secondary)
        val doc = analyzeTypewriterLines(text, ranks = slots)
        val headlines = doc.lines.mapNotNull { it.role as? TypewriterLineRole.StoryHeadline }

        assertEquals(
            listOf(
                StoryRank.lead,
                StoryRank.secondary,
                StoryRank.secondary,
                StoryRank.note,
            ),
            headlines.map { it.rank },
        )
    }

    @Test
    fun midBlockSectionHeadersHeaderlessTranscriptAndStampFirstMatchEditionTranscriptRules() {
        // 1. SAMPLE EDITION placed first in header + multiple date lines + mid-block headers without blank lines.
        val compactTranscript = listOf(
            "SAMPLE EDITION",
            "Morning Paper",
            "Friday",
            "Late Edition",
            "Briefing",
            "All quiet.",
            "",
            "One-line headline",
            "Calendar",
            "Check-in",
            "10:15",
            "Tasks",
            "  [X] Uppercase done",
            "Unmarked task",
        ).joinToString("\n")

        val doc = analyzeTypewriterLines(compactTranscript)
        assertEquals(TypewriterLineRole.SampleStamp, doc.lines[0].role)
        assertEquals(TypewriterLineRole.EditionName, doc.lines[1].role)
        assertEquals(TypewriterLineRole.Date, doc.lines[2].role)
        assertEquals(TypewriterLineRole.Date, doc.lines[3].role)
        assertEquals(TypewriterLineRole.Section, doc.lines[4].role)
        assertEquals(TypewriterLineRole.Briefing, doc.lines[5].role)
        assertEquals(TypewriterLineRole.Blank, doc.lines[6].role)
        assertEquals(TypewriterLineRole.StoryHeadline(StoryRank.lead), doc.lines[7].role)
        assertEquals(TypewriterLineRole.Section, doc.lines[8].role)
        assertEquals(TypewriterLineRole.EventTitle, doc.lines[9].role)
        assertEquals(TypewriterLineRole.EventTime, doc.lines[10].role)
        assertEquals(TypewriterLineRole.Section, doc.lines[11].role)
        assertEquals(
            TypewriterLineRole.Task(
                done = true,
                markerEndOffset = doc.lines[12].startOffset + 5,
            ),
            doc.lines[12].role,
        )
        assertEquals(
            TypewriterLineRole.Task(
                done = false,
                markerEndOffset = doc.lines[13].startOffset,
            ),
            doc.lines[13].role,
        )

        // 2. Transcript starting directly with Briefing has no Header block.
        val noHeader = analyzeTypewriterLines("Briefing\nDirect start.")
        assertEquals(TypewriterBlockKind.Briefing, noHeader.blocks.first().kind)
        assertEquals(TypewriterLineRole.Section, noHeader.lines[0].role)
        assertEquals(TypewriterLineRole.Briefing, noHeader.lines[1].role)
    }

    @Test
    fun visualTransformationUsesIdentityMappingNoParagraphStylesNoTextDecorationAndExactCompactRoles() {
        val transcript = EditionTranscript.render(sampleEdition)
        for (colors in listOf(FrostLight, FrostDark)) {
            val transformation = typewriterVisualTransformation(
                ranks = listOf(StoryRank.lead, StoryRank.secondary, StoryRank.note),
                type = compactType,
                colors = colors,
            )
            val transformed = transformation.filter(AnnotatedString(transcript))

            assertSame(OffsetMapping.Identity, transformed.offsetMapping)
            assertEquals(transcript, transformed.text.text)
            assertTrue(transformed.text.paragraphStyles.isEmpty(), "ParagraphStyle must never be added")
            assertTrue(
                transformed.text.spanStyles.all { it.item.textDecoration == null },
                "TextDecoration must never be used (Desktop paragraph cache bug)",
            )

            fun spanAt(substring: String) = transformed.text.spanStyles.last { range ->
                val idx = transcript.indexOf(substring)
                idx in range.start until range.end
            }.item

            // Edition name: 44sp Newsreader 600 in ink
            val nameSpan = spanAt("Matutine")
            assertEquals(44.sp, nameSpan.fontSize)
            assertEquals(FontWeight.SemiBold, nameSpan.fontWeight)
            assertEquals((-0.03).em, nameSpan.letterSpacing)
            assertEquals(colors.ink, nameSpan.color)

            // Date: 14sp Grotesk 500 in ink2
            val dateSpan = spanAt("Friday, December 4, 2026")
            assertEquals(14.sp, dateSpan.fontSize)
            assertEquals(colors.ink2, dateSpan.color)

            // SAMPLE EDITION: 12sp Grotesk 600 +0.08em in sig
            val stampSpan = spanAt("SAMPLE EDITION")
            assertEquals(12.sp, stampSpan.fontSize)
            assertEquals(FontWeight.SemiBold, stampSpan.fontWeight)
            assertEquals(0.08.em, stampSpan.letterSpacing)
            assertEquals(colors.sig, stampSpan.color)

            // Section: 13sp Grotesk 600 +0.07em in ink, characters unchanged
            val sectionSpan = spanAt("Briefing")
            assertEquals(13.sp, sectionSpan.fontSize)
            assertEquals(0.07.em, sectionSpan.letterSpacing)
            assertEquals(colors.ink, sectionSpan.color)

            // Briefing: Compact 19sp Source Serif 4 400 in ink
            val briefingSpan = spanAt("The harbor is open.")
            assertEquals(19.sp, briefingSpan.fontSize)
            assertEquals(colors.ink, briefingSpan.color)

            // Headlines at Compact sizes (34sp / 23sp / 19sp) in ink
            assertEquals(34.sp, spanAt("Lead headline").fontSize)
            assertEquals(colors.ink, spanAt("Lead headline").color)
            assertEquals(23.sp, spanAt("Second headline").fontSize)
            assertEquals(19.sp, spanAt("Third headline").fontSize)

            // Story source & link: 14sp meta in ink2; deck: 17sp reading in ink
            assertEquals(14.sp, spanAt("City Desk").fontSize)
            assertEquals(colors.ink2, spanAt("City Desk").color)
            assertEquals(17.sp, spanAt("Deck one.").fontSize)
            assertEquals(colors.ink, spanAt("Deck one.").color)
            assertEquals(14.sp, spanAt("https://example.com/lead").fontSize)
            assertEquals(colors.ink2, spanAt("https://example.com/lead").color)

            // Event title (17sp reading ink) and time (15sp time with tnum in ink)
            assertEquals(17.sp, spanAt("Standup").fontSize)
            assertEquals(colors.ink, spanAt("Standup").color)
            val timeSpan = spanAt("09:00")
            assertEquals(15.sp, timeSpan.fontSize)
            assertEquals("tnum", timeSpan.fontFeatureSettings)
            assertEquals(colors.ink, timeSpan.color)

            // Tasks: open task "[ ]" in ink2 and " Milk" in ink; done task "[x] File notes" wholly in ink2
            val openMarkerIdx = transcript.indexOf("[ ] Milk")
            val openMarkerSpan = transformed.text.spanStyles.last { openMarkerIdx in it.start until it.end }.item
            val openTitleSpan = transformed.text.spanStyles.last { (openMarkerIdx + 4) in it.start until it.end }.item
            assertEquals(17.sp, openMarkerSpan.fontSize)
            assertEquals(colors.ink2, openMarkerSpan.color)
            assertEquals(17.sp, openTitleSpan.fontSize)
            assertEquals(colors.ink, openTitleSpan.color)

            val doneTaskSpan = spanAt("File notes")
            assertEquals(17.sp, doneTaskSpan.fontSize)
            assertEquals(colors.ink2, doneTaskSpan.color)
        }
    }

    @Test
    fun blockAtOffsetAndCrlfOffsetsResolveAccurately() {
        assertNull(analyzeTypewriterLines("").blockAtOffset(0))
        assertNull(analyzeTypewriterLines("   \n  ").blockAtOffset(2))

        val crlfText = "Matutine\r\nFriday\r\n\r\nBriefing\r\nClear skies."
        val doc = analyzeTypewriterLines(crlfText)
        val transformed = buildTypewriterAnnotatedString(doc, compactType, FrostLight)
        assertEquals(crlfText, transformed.text)

        // End of "Matutine" (offset 8) is still inside Header block (block 0).
        val headerBlock = assertNotNull(doc.blockAtOffset(8))
        assertEquals(TypewriterBlockKind.Header, headerBlock.kind)

        // Blank line at offset 18 ("\r\n" at 18..20) has no active block.
        assertNull(doc.blockAtOffset(18))

        // Start of "Briefing" (offset 20) is inside Briefing block (block 1).
        val briefingBlock = assertNotNull(doc.blockAtOffset(20))
        assertEquals(TypewriterBlockKind.Briefing, briefingBlock.kind)
    }
}
