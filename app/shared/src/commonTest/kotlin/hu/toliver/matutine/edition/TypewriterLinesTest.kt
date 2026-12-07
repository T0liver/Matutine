package hu.toliver.matutine.edition

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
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
import kotlin.test.assertFalse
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
                EditionTranscript.WELCOME to TypewriterLineRole.Section,
                "" to TypewriterLineRole.Blank,
                EditionTranscript.WELCOME_OPENING to TypewriterLineRole.WelcomeBody,
                "" to TypewriterLineRole.Blank,
                EditionTranscript.WELCOME_EXAMPLES to TypewriterLineRole.WelcomeBody,
                "" to TypewriterLineRole.Blank,
                EditionTranscript.WELCOME_WHAT_TO_DO to TypewriterLineRole.WelcomeSubheading,
                "" to TypewriterLineRole.Blank,
                EditionTranscript.WELCOME_ADD_FEED_STEP to TypewriterLineRole.WelcomeBody,
                "" to TypewriterLineRole.Blank,
                EditionTranscript.WELCOME_GENERATE_STEP to TypewriterLineRole.WelcomeBody,
                "" to TypewriterLineRole.Blank,
                EditionTranscript.WELCOME_ERROR_STEP to TypewriterLineRole.WelcomeBody,
                "" to TypewriterLineRole.Blank,
                EditionTranscript.WELCOME_WORTH_KNOWING to TypewriterLineRole.WelcomeSubheading,
                "" to TypewriterLineRole.Blank,
                EditionTranscript.WELCOME_WORTH_KNOWING_BODY to TypewriterLineRole.WelcomeBody,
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

    @Test
    fun moveStorySwapsAdjacentStoriesPreservesRelativeCaretAndSelectionAndUpdatesRanks() {
        val transcript = EditionTranscript.render(sampleEdition)
        val ranks = listOf(StoryRank.lead, StoryRank.secondary, StoryRank.note)
        val doc0 = analyzeTypewriterLines(transcript, ranks)

        // Place caret right before "one." inside Story 0's deck ("Deck |one.\nDeck one second line.").
        val targetPhrase = "one.\nDeck"
        val initialCaret = transcript.indexOf(targetPhrase)
        assertTrue(initialCaret > 0)

        // Alt + Down: Story 0 (Lead) -> slot 1 (Secondary); Story 1 -> slot 0 (Lead).
        val moveDown1 = assertNotNull(doc0.moveStory(TextRange(initialCaret), StoryMoveDirection.Down))
        assertEquals(0, moveDown1.movedFromStoryIndex)
        assertEquals(1, moveDown1.movedToStoryIndex)
        assertEquals(targetPhrase, moveDown1.text.substring(moveDown1.selection.end, moveDown1.selection.end + targetPhrase.length))

        val doc1 = analyzeTypewriterLines(moveDown1.text, ranks)
        val stories1 = doc1.blocks.filter { it.kind == TypewriterBlockKind.Story }
        assertEquals(
            listOf(
                "Second headline" to StoryRank.lead,
                "Lead headline" to StoryRank.secondary,
                "Third headline" to StoryRank.note,
            ),
            stories1.map { block ->
                val hlLine = doc1.lines[assertNotNull(block.headlineLineIndex)]
                doc1.text.substring(hlLine.startOffset, hlLine.endOffset) to assertNotNull(block.rank)
            },
        )

        // Alt + Down again: moved story goes from slot 1 (Secondary) -> slot 2 (Note).
        val moveDown2 = assertNotNull(doc1.moveStory(moveDown1.selection, StoryMoveDirection.Down))
        assertEquals(1, moveDown2.movedFromStoryIndex)
        assertEquals(2, moveDown2.movedToStoryIndex)
        assertEquals(targetPhrase, moveDown2.text.substring(moveDown2.selection.end, moveDown2.selection.end + targetPhrase.length))

        val doc2 = analyzeTypewriterLines(moveDown2.text, ranks)
        val stories2 = doc2.blocks.filter { it.kind == TypewriterBlockKind.Story }
        assertEquals(
            listOf(
                "Second headline" to StoryRank.lead,
                "Third headline" to StoryRank.secondary,
                "Lead headline" to StoryRank.note,
            ),
            stories2.map { block ->
                val hlLine = doc2.lines[assertNotNull(block.headlineLineIndex)]
                doc2.text.substring(hlLine.startOffset, hlLine.endOffset) to assertNotNull(block.rank)
            },
        )

        // Alt + Up twice returns to exact original transcript and exact original caret offset.
        val moveUp1 = assertNotNull(doc2.moveStory(moveDown2.selection, StoryMoveDirection.Up))
        val doc3 = analyzeTypewriterLines(moveUp1.text, ranks)
        val moveUp2 = assertNotNull(doc3.moveStory(moveUp1.selection, StoryMoveDirection.Up))
        assertEquals(transcript, moveUp2.text)
        assertEquals(TextRange(initialCaret), moveUp2.selection)

        // Intra-block selection (forward and reversed) and block-boundary offsets stay exact.
        val selStart = transcript.indexOf("City Desk")
        val selEnd = selStart + 4 // "City"
        val forwardMoved = assertNotNull(doc0.moveStory(TextRange(selStart, selEnd), StoryMoveDirection.Down))
        assertEquals("City", forwardMoved.text.substring(forwardMoved.selection.start, forwardMoved.selection.end))
        val reversedMoved = assertNotNull(doc0.moveStory(TextRange(selEnd, selStart), StoryMoveDirection.Down))
        assertTrue(reversedMoved.selection.start > reversedMoved.selection.end)
        assertEquals("City", reversedMoved.text.substring(reversedMoved.selection.end, reversedMoved.selection.start))

        // CRLF delimiters and a mid-document Briefing block between stories stay untouched.
        val crlfWithMidBriefing = listOf(
            "Matutine",
            "Friday",
            "",
            "First story",
            "Desk A",
            "",
            "Briefing",
            "Mid summary.",
            "",
            "Second story",
            "Desk B",
        ).joinToString("\r\n")
        val crlfDoc = analyzeTypewriterLines(crlfWithMidBriefing)
        val firstOffset = crlfWithMidBriefing.indexOf("Desk A") + 2
        val crlfSwapped = assertNotNull(crlfDoc.moveStory(TextRange(firstOffset), StoryMoveDirection.Down))
        assertEquals(
            listOf(
                "Matutine",
                "Friday",
                "",
                "Second story",
                "Desk B",
                "",
                "Briefing",
                "Mid summary.",
                "",
                "First story",
                "Desk A",
            ).joinToString("\r\n"),
            crlfSwapped.text,
        )
        assertEquals("sk A", crlfSwapped.text.substring(crlfSwapped.selection.end, crlfSwapped.selection.end + 4))
    }

    @Test
    fun moveStoryAtBoundariesOrOutsideStoryBlocksReturnsNull() {
        val transcript = EditionTranscript.render(sampleEdition)
        val doc = analyzeTypewriterLines(transcript)
        val stories = doc.blocks.filter { it.kind == TypewriterBlockKind.Story }

        // First story moving Up -> null; last story moving Down -> null.
        assertNull(doc.moveStory(TextRange(stories.first().startOffset), StoryMoveDirection.Up))
        assertNull(doc.moveStory(TextRange(stories.first().endOffset), StoryMoveDirection.Up))
        assertNull(doc.moveStory(TextRange(stories.last().startOffset), StoryMoveDirection.Down))
        assertNull(doc.moveStory(TextRange(stories.last().endOffset), StoryMoveDirection.Down))

        // Non-story blocks: Header, Briefing, Calendar, Tasks -> null in both directions.
        for (nonStory in doc.blocks.filter { it.kind != TypewriterBlockKind.Story }) {
            assertNull(doc.moveStory(TextRange(nonStory.startOffset + 2), StoryMoveDirection.Up))
            assertNull(doc.moveStory(TextRange(nonStory.startOffset + 2), StoryMoveDirection.Down))
        }

        // Every blank line -> null in both directions.
        for (blankLine in doc.lines.filter { it.role == TypewriterLineRole.Blank }) {
            assertNull(doc.moveStory(TextRange(blankLine.startOffset), StoryMoveDirection.Up))
            assertNull(doc.moveStory(TextRange(blankLine.startOffset), StoryMoveDirection.Down))
        }

        // Single-story document -> null in both directions.
        val singleStoryDoc = analyzeTypewriterLines("Matutine\nFriday\n\nOnly story\nWire")
        val onlyStory = singleStoryDoc.blocks.single { it.kind == TypewriterBlockKind.Story }
        assertNull(singleStoryDoc.moveStory(TextRange(onlyStory.startOffset), StoryMoveDirection.Up))
        assertNull(singleStoryDoc.moveStory(TextRange(onlyStory.startOffset), StoryMoveDirection.Down))
    }

    @Test
    fun typewriterHistoryCoalescesTypingIsolatesMovesAndDiscardsAndCapsAtTwoHundredSteps() {
        assertEquals(200, TypewriterHistoryMaxSteps)
        var nowMs = 1_000L
        val history = TypewriterHistory(clockMillis = { nowMs })

        // 1. Contiguous character insertions within 800ms coalesce into a single undo step.
        var text = "Base"
        var sel = TextRange(4)
        for (ch in " edit") {
            nowMs += 50L
            val next = text + ch
            val nextSel = TextRange(next.length)
            history.recordTyping(text, sel, next, nextSel)
            text = next
            sel = nextSel
        }
        assertEquals("Base edit", text)
        assertEquals(1, history.undoCount)

        // 2. Story move is 1 atomic undo step.
        history.recordDiscreteChange(text, sel)
        text = "Moved Base edit"
        sel = TextRange(10)
        assertEquals(2, history.undoCount)

        // 3. Discard changes is 1 atomic undo step.
        history.recordDiscreteChange(text, sel)
        text = "Base"
        sel = TextRange.Zero
        assertEquals(3, history.undoCount)

        // Undo 1 undoes the discard -> restores moved text & selection.
        val undoDiscard = assertNotNull(history.undo(text, sel))
        assertEquals("Moved Base edit", undoDiscard.text)
        assertEquals(TextRange(10), undoDiscard.selection)
        text = undoDiscard.text
        sel = undoDiscard.selection

        // Undo 2 undoes the move -> restores typed text & selection.
        val undoMove = assertNotNull(history.undo(text, sel))
        assertEquals("Base edit", undoMove.text)
        assertEquals(TextRange(9), undoMove.selection)
        text = undoMove.text
        sel = undoMove.selection

        // Undo 3 undoes the coalesced typing -> restores initial "Base".
        val undoTyping = assertNotNull(history.undo(text, sel))
        assertEquals("Base", undoTyping.text)
        assertEquals(TextRange(4), undoTyping.selection)
        assertFalse(history.canUndo)
        assertNull(history.undo(undoTyping.text, undoTyping.selection))

        // Redo x3 walks forward through typing -> move -> discard.
        val redo1 = assertNotNull(history.redo("Base", TextRange(4)))
        assertEquals("Base edit", redo1.text)
        val redo2 = assertNotNull(history.redo(redo1.text, redo1.selection))
        assertEquals("Moved Base edit", redo2.text)
        val redo3 = assertNotNull(history.redo(redo2.text, redo2.selection))
        assertEquals("Base", redo3.text)
        assertEquals(TextRange.Zero, redo3.selection)
        assertFalse(history.canRedo)

        // 4. Pausing > 800ms, inserting newline, moving caret, or deleting starts distinct steps,
        // and any new edit clears the redo stack.
        val undoneOnce = assertNotNull(history.undo("Base", TextRange.Zero))
        assertTrue(history.canRedo)
        nowMs += 2_000L
        history.recordTyping(undoneOnce.text, TextRange(15), undoneOnce.text + "!", TextRange(16))
        assertFalse(history.canRedo, "New typing must clear redo stack")

        // 5. Enforce 200-step cap across 215 discrete steps.
        val cappedHistory = TypewriterHistory(clockMillis = { nowMs })
        var cur = "step-0"
        for (i in 1..215) {
            val next = "step-$i"
            cappedHistory.recordDiscreteChange(cur, TextRange(cur.length))
            cur = next
        }
        assertEquals(200, cappedHistory.undoCount)
        for (expected in 214 downTo 15) {
            val restored = assertNotNull(cappedHistory.undo(cur, TextRange(cur.length)))
            assertEquals("step-$expected", restored.text)
            cur = restored.text
        }
        assertEquals("step-15", cur)
        assertNull(cappedHistory.undo(cur, TextRange(cur.length)))
        assertEquals(200, cappedHistory.redoCount)

        for (expected in 16..215) {
            val redone = assertNotNull(cappedHistory.redo(cur, TextRange(cur.length)))
            assertEquals("step-$expected", redone.text)
            cur = redone.text
        }
        assertEquals("step-215", cur)
        assertNull(cappedHistory.redo(cur, TextRange(cur.length)))
    }
}
