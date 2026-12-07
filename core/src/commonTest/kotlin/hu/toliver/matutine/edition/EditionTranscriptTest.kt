package hu.toliver.matutine.edition

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditionTranscriptTest {
    private val edition = Edition(
        id = "morning-2026-11-10",
        revision = 4,
        dayKey = "2026-11-10",
        role = EditionRole.morning,
        mastheadName = "Matutine",
        dateLine = "Tuesday, November 10, 2026",
        isSample = true,
        briefing = "The harbor is open.\nShips are moving.",
        stories = listOf(
            EditionStory(
                headline = "Lead headline",
                sourceName = "City Desk",
                deck = "Deck one.",
                sourceUrl = "https://example.com/lead",
                rank = StoryRank.lead,
            ),
            EditionStory(
                headline = "Second headline",
                sourceName = "Wire",
                deck = "Deck two.",
                sourceUrl = "https://example.com/two",
                rank = StoryRank.secondary,
            ),
            EditionStory(
                headline = "Note headline",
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
            EditionTask("Milk"),
            EditionTask("File notes", completed = true),
        ),
        sourceNotes = listOf("Kept note"),
    )

    @Test
    fun renderRoundTripsTheEditionWithoutRankWords() {
        val text = EditionTranscript.render(edition)

        assertTrue(text.contains("Matutine"))
        assertTrue(text.contains("Tuesday, November 10, 2026"))
        assertTrue(text.contains(EditionTranscript.SAMPLE))
        assertTrue(text.contains("Briefing"))
        assertTrue(text.contains("The harbor is open."))
        assertTrue(text.contains("Lead headline"))
        assertTrue(text.contains("Calendar"))
        assertTrue(text.contains("Tasks"))
        assertTrue(text.contains("[ ] Milk"))
        assertTrue(text.contains("[x] File notes"))
        assertFalse(text.lineSequence().any { it == "lead" || it == "secondary" || it == "note" })

        val applied = EditionTranscript.apply(edition, text)

        assertEquals(edition.mastheadName, applied.mastheadName)
        assertEquals(edition.dateLine, applied.dateLine)
        assertEquals(edition.dayKey, applied.dayKey)
        assertEquals(edition.id, applied.id)
        assertEquals(edition.role, applied.role)
        assertEquals(edition.revision, applied.revision)
        assertEquals(edition.sourceNotes, applied.sourceNotes)
        assertTrue(applied.isSample)
        assertEquals(edition.briefing, applied.briefing)
        assertEquals(edition.stories, applied.stories)
        assertEquals(edition.events, applied.events)
        assertEquals(edition.tasks, applied.tasks)
        assertEquals(text, EditionTranscript.render(applied))
    }

    @Test
    fun printedDateChangesWithoutTheDayKey() {
        val text = EditionTranscript.render(edition).replace(
            "Tuesday, November 10, 2026",
            "Wednesday, November 11, 2026",
        )

        val applied = EditionTranscript.apply(edition, text)

        assertEquals("Wednesday, November 11, 2026", applied.dateLine)
        assertEquals("2026-11-10", applied.dayKey)
        assertEquals(edition.id, applied.id)
    }

    @Test
    fun reorderingStoryBlocksReappliesRanks() {
        val text = EditionTranscript.render(edition)
            .replace(
                """
                Lead headline
                City Desk
                Deck one.
                https://example.com/lead
                """.trimIndent(),
                "LEAD_BLOCK",
            )
            .replace(
                """
                Second headline
                Wire
                Deck two.
                https://example.com/two
                """.trimIndent(),
                """
                Lead headline
                City Desk
                Deck one.
                https://example.com/lead
                """.trimIndent(),
            )
            .replace(
                "LEAD_BLOCK",
                """
                Second headline
                Wire
                Deck two.
                https://example.com/two
                """.trimIndent(),
            )

        val applied = EditionTranscript.apply(edition, text)

        assertEquals(listOf("Second headline", "Lead headline", "Note headline"), applied.stories.map { it.headline })
        assertEquals(
            listOf(StoryRank.lead, StoryRank.secondary, StoryRank.note),
            applied.stories.map { it.rank },
        )
        assertEquals("https://example.com/two", applied.stories.first().sourceUrl)
    }

    @Test
    fun addedTaskAndStoryLinesAreKept() {
        val text = EditionTranscript.render(edition) + "\n[ ] Walk\n"

        val withStory = text.replace(
            "Briefing\nThe harbor is open.\nShips are moving.\n",
            """
            Briefing
            The harbor is open.
            Ships are moving.

            Extra headline
            Extra source
            Extra deck.
            https://example.com/extra

            """.trimIndent() + "\n",
        )
        val applied = EditionTranscript.apply(edition, withStory)

        assertEquals("Walk", applied.tasks.last().title)
        assertFalse(applied.tasks.last().completed)
        assertEquals("Extra headline", applied.stories.first().headline)
        assertEquals(StoryRank.lead, applied.stories.first().rank)
        assertEquals("https://example.com/extra", applied.stories.first().sourceUrl)
    }

    private val fiveSlotEdition = Edition(
        id = "morning-2026-11-10",
        revision = 4,
        dayKey = "2026-11-10",
        role = EditionRole.morning,
        mastheadName = "Matutine",
        dateLine = "Tuesday, November 10, 2026",
        isSample = false,
        briefing = "The harbor is open.",
        stories = listOf(
            EditionStory("Story one", "Desk A", "Deck one.", "https://example.com/1", StoryRank.lead),
            EditionStory("Story two", "Desk B", "Deck two.", "https://example.com/2", StoryRank.secondary),
            EditionStory("Story three", "Desk C", "Deck three.", "https://example.com/3", StoryRank.secondary),
            EditionStory("Story four", "Desk D", "Deck four.", "https://example.com/4", StoryRank.secondary),
            EditionStory("Story five", "Desk E", "", "", StoryRank.note),
        ),
        events = listOf(EditionEvent("Standup", "9:00")),
        tasks = listOf(EditionTask("Milk")),
        sourceNotes = listOf("Kept note"),
    )

    @Test
    fun equalStoryCountKeepsRankSlotsInOrderAndPreservesEditionMetadata() {
        val roundTripped = EditionTranscript.apply(fiveSlotEdition, EditionTranscript.render(fiveSlotEdition))
        assertEquals(fiveSlotEdition, roundTripped)

        val reordered = listOf(
            fiveSlotEdition.stories[3].copy(headline = "Story four edited"),
            fiveSlotEdition.stories[0],
            fiveSlotEdition.stories[1],
            fiveSlotEdition.stories[2],
            fiveSlotEdition.stories[4],
        )
        val text = EditionTranscript.render(fiveSlotEdition.copy(stories = reordered))

        val applied = EditionTranscript.apply(fiveSlotEdition, text)

        assertEquals(
            listOf("Story four edited", "Story one", "Story two", "Story three", "Story five"),
            applied.stories.map { it.headline },
        )
        assertEquals(
            listOf(
                StoryRank.lead,
                StoryRank.secondary,
                StoryRank.secondary,
                StoryRank.secondary,
                StoryRank.note,
            ),
            applied.stories.map { it.rank },
        )
        assertEquals(1, applied.stories.count { it.rank == StoryRank.lead })
        assertEquals(fiveSlotEdition.copy(stories = applied.stories), applied)
    }

    @Test
    fun moreStoriesThanSlotsMarksExtraStoriesAsNotes() {
        val sevenStories = fiveSlotEdition.stories + listOf(
            EditionStory("Story six", "Desk F", "Deck six.", "https://example.com/6", StoryRank.lead),
            EditionStory("Story seven", "Desk G", "", "", StoryRank.secondary),
        )
        val applied = EditionTranscript.apply(
            fiveSlotEdition,
            EditionTranscript.render(fiveSlotEdition.copy(stories = sevenStories)),
        )

        assertEquals(
            listOf(
                StoryRank.lead,
                StoryRank.secondary,
                StoryRank.secondary,
                StoryRank.secondary,
                StoryRank.note,
                StoryRank.note,
                StoryRank.note,
            ),
            applied.stories.map { it.rank },
        )
        assertEquals(1, applied.stories.count { it.rank == StoryRank.lead })

        val emptyBase = fiveSlotEdition.copy(stories = emptyList())
        val addedToEmpty = EditionTranscript.apply(
            emptyBase,
            EditionTranscript.render(fiveSlotEdition.copy(stories = fiveSlotEdition.stories.take(2))),
        )
        assertEquals(listOf(StoryRank.note, StoryRank.note), addedToEmpty.stories.map { it.rank })
        assertEquals(0, addedToEmpty.stories.count { it.rank == StoryRank.lead })
    }

    @Test
    fun fewerStoriesThanSlotsUsesSlotsInOrderFromTop() {
        val threeApplied = EditionTranscript.apply(
            fiveSlotEdition,
            EditionTranscript.render(fiveSlotEdition.copy(stories = fiveSlotEdition.stories.take(3))),
        )
        assertEquals(
            listOf(StoryRank.lead, StoryRank.secondary, StoryRank.secondary),
            threeApplied.stories.map { it.rank },
        )
        assertEquals(1, threeApplied.stories.count { it.rank == StoryRank.lead })

        val oneApplied = EditionTranscript.apply(
            fiveSlotEdition,
            EditionTranscript.render(fiveSlotEdition.copy(stories = fiveSlotEdition.stories.take(1))),
        )
        assertEquals(listOf(StoryRank.lead), oneApplied.stories.map { it.rank })
        assertEquals(1, oneApplied.stories.count { it.rank == StoryRank.lead })

        val zeroApplied = EditionTranscript.apply(
            fiveSlotEdition,
            EditionTranscript.render(fiveSlotEdition.copy(stories = emptyList())),
        )
        assertTrue(zeroApplied.stories.isEmpty())
    }

    @Test
    fun atMostOneStoryIsLeadWhenBaseHasDuplicateLeads() {
        val duplicateLeads = fiveSlotEdition.copy(
            stories = listOf(
                fiveSlotEdition.stories[0].copy(rank = StoryRank.lead),
                fiveSlotEdition.stories[1].copy(rank = StoryRank.lead),
                fiveSlotEdition.stories[2].copy(rank = StoryRank.secondary),
                fiveSlotEdition.stories[4].copy(rank = StoryRank.note),
            ),
        )

        val applied = EditionTranscript.apply(duplicateLeads, EditionTranscript.render(duplicateLeads))

        assertEquals(1, applied.stories.count { it.rank == StoryRank.lead })
        assertEquals(
            listOf(StoryRank.lead, StoryRank.secondary, StoryRank.secondary, StoryRank.note),
            applied.stories.map { it.rank },
        )
    }

    @Test
    fun userEditsFromTypewriterSurviveRegenerate() = runTest {
        var storedMorning: Edition? = fiveSlotEdition
        var storedSources: SourceList? = SourceList(feeds = listOf("https://example.com/rss.xml"))
        val store = object : EditionStore {
            override fun readSourceList(): SourceList? = storedSources
            override fun writeSourceList(sourceList: SourceList) {
                storedSources = sourceList
            }
            override fun readSettings(): ReaderSettings? = null
            override fun writeSettings(settings: ReaderSettings) = Unit
            override fun loadMorningEdition(dayKey: String): Edition? =
                storedMorning?.takeIf { it.dayKey == dayKey && it.role == EditionRole.morning }
            override fun saveMorningEdition(edition: Edition) {
                storedMorning = edition
            }
            override fun loadExtras(dayKey: String): List<Edition> = emptyList()
            override fun saveExtra(edition: Edition) = Unit
            override fun readCalendarSnapshot(): CalendarSnapshot? = null
            override fun writeCalendarSnapshot(snapshot: CalendarSnapshot) = Unit
            override fun readCalDavAccount(): CalDavAccount? = null
            override fun writeCalDavAccount(account: CalDavAccount) = Unit
            override fun readProcessConfig(): ServerProcessConfig? = null
            override fun writeProcessConfig(config: ServerProcessConfig) = Unit
        }
        val rss = """
            <?xml version="1.0"?>
            <rss version="2.0">
              <channel>
                <title>Fresh Wire</title>
                <item>
                  <title>Fresh lead</title>
                  <link>https://example.com/fresh</link>
                  <description>Fresh deck.</description>
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val repo = LocalEditionRepository(
            store = store,
            today = { LocalDate(2026, 11, 10) },
            readFeed = { rss },
        )

        val editedText = EditionTranscript.render(
            fiveSlotEdition.copy(
                briefing = "Rewritten by hand.",
                stories = fiveSlotEdition.stories.reversed(),
                events = fiveSlotEdition.events + EditionEvent("Dentist", "14:00"),
                tasks = listOf(
                    EditionTask("Milk", completed = true),
                    EditionTask("Call Sam", completed = false),
                ),
            ),
        )
        val applied = EditionTranscript.apply(fiveSlotEdition, editedText)
        assertEquals(
            listOf(
                StoryRank.lead,
                StoryRank.secondary,
                StoryRank.secondary,
                StoryRank.secondary,
                StoryRank.note,
            ),
            applied.stories.map { it.rank },
        )

        val saved = repo.updateMorningEdition(applied).getOrThrow()
        assertEquals(5, saved.revision)

        val regenerated = repo.generateToday().getOrThrow()

        assertEquals(fiveSlotEdition.id, regenerated.id)
        assertEquals(6, regenerated.revision)
        assertEquals("Rewritten by hand.", regenerated.briefing)
        assertEquals(applied.tasks, regenerated.tasks)
        assertTrue(regenerated.events.contains(EditionEvent("Standup", "9:00")))
        assertTrue(regenerated.events.contains(EditionEvent("Dentist", "14:00")))
        assertEquals(1, regenerated.stories.count { it.rank == StoryRank.lead })
    }

    @Test
    fun sampleTranscriptPlacesWelcomeAfterSampleStampAndBeforeBriefing() {
        val text = EditionTranscript.render(edition)
        val expectedWelcome = listOf(
            EditionTranscript.WELCOME,
            "",
            EditionTranscript.WELCOME_OPENING,
            "",
            EditionTranscript.WELCOME_EXAMPLES,
            "",
            EditionTranscript.WELCOME_WHAT_TO_DO,
            "",
            EditionTranscript.WELCOME_ADD_FEED_STEP,
            "",
            EditionTranscript.WELCOME_GENERATE_STEP,
            "",
            EditionTranscript.WELCOME_ERROR_STEP,
            "",
            EditionTranscript.WELCOME_WORTH_KNOWING,
            "",
            EditionTranscript.WELCOME_WORTH_KNOWING_BODY,
        ).joinToString("\n")

        val stampIdx = text.indexOf(EditionTranscript.SAMPLE)
        val welcomeIdx = text.indexOf(expectedWelcome)
        val briefingIdx = text.indexOf("\n${EditionTranscript.BRIEFING}\n")

        assertTrue(stampIdx >= 0, "Expected SAMPLE EDITION in sample transcript")
        assertTrue(welcomeIdx > stampIdx, "Expected canonical Welcome block after SAMPLE EDITION")
        assertTrue(briefingIdx > welcomeIdx, "Expected Welcome block before Briefing")
    }

    @Test
    fun editingOrDeletingWelcomeBlockInSampleTranscriptRestoresCanonicalCopyAndKeepsSample() {
        val canonical = EditionTranscript.render(edition)

        // 1. Editing text inside the Welcome block does not clear isSample or change briefing/stories.
        val editedBody = canonical.replace(
            "A calendar is optional.",
            "Edited welcome text.",
        )
        val afterBodyEdit = EditionTranscript.apply(edition, editedBody)
        assertTrue(afterBodyEdit.isSample)
        assertEquals(edition.briefing, afterBodyEdit.briefing)
        assertEquals(edition.stories, afterBodyEdit.stories)
        assertEquals(canonical, EditionTranscript.render(afterBodyEdit))

        // 2. Editing or removing the Welcome heading line itself still ignores the block before Briefing.
        val editedHeading = canonical.replace("\n${EditionTranscript.WELCOME}\n", "\nHello\n")
        val afterHeadingEdit = EditionTranscript.apply(edition, editedHeading)
        assertTrue(afterHeadingEdit.isSample)
        assertEquals(edition.briefing, afterHeadingEdit.briefing)
        assertEquals(edition.stories, afterHeadingEdit.stories)
        assertEquals(canonical, EditionTranscript.render(afterHeadingEdit))

        // 3. Deleting the entire Welcome block keeps isSample, keeps briefing/stories, and restores canonical Welcome.
        val deletedWelcome = canonical.substringBefore("\n${EditionTranscript.WELCOME}\n") +
            "\n\n" +
            canonical.substringAfter("\n${EditionTranscript.BRIEFING}\n")
                .let { "${EditionTranscript.BRIEFING}\n$it" }
        val afterDelete = EditionTranscript.apply(edition, deletedWelcome)
        assertTrue(afterDelete.isSample)
        assertEquals(edition.briefing, afterDelete.briefing)
        assertEquals(edition.stories, afterDelete.stories)
        assertEquals(canonical, EditionTranscript.render(afterDelete))
    }

    @Test
    fun realEditionTranscriptOmitsWelcomeAndApplyIgnoresPastedWelcome() {
        val realText = EditionTranscript.render(fiveSlotEdition)

        assertFalse(realText.contains(EditionTranscript.SAMPLE))
        assertFalse(realText.contains(EditionTranscript.WELCOME))
        assertFalse(realText.contains(EditionTranscript.WELCOME_OPENING))
        assertFalse(realText.contains(EditionTranscript.WELCOME_WHAT_TO_DO))
        assertFalse(realText.contains(EditionTranscript.WELCOME_WORTH_KNOWING))

        val withPastedWelcome = realText.replace(
            "\n${EditionTranscript.BRIEFING}\n",
            "\n${EditionTranscript.WELCOME}\n\n${EditionTranscript.WELCOME_OPENING}\n\n${EditionTranscript.BRIEFING}\n",
        )
        val applied = EditionTranscript.apply(fiveSlotEdition, withPastedWelcome)
        assertFalse(applied.isSample)
        assertEquals(fiveSlotEdition.briefing, applied.briefing)
        assertEquals(fiveSlotEdition.stories, applied.stories)
        assertEquals(realText, EditionTranscript.render(applied))
    }

    @Test
    fun sampleGeneratorDoesNotEmbedWelcomeIntoBriefingOrStories() {
        val sample = SampleGenerator.forDay(LocalDate(2026, 12, 7))
        assertTrue(sample.isSample)
        assertFalse(sample.briefing.contains(EditionTranscript.WELCOME_OPENING))
        assertFalse(sample.briefing.contains(EditionTranscript.WELCOME))
        assertTrue(sample.stories.none { it.headline.contains(EditionTranscript.WELCOME) || it.deck.contains(EditionTranscript.WELCOME_OPENING) })
    }
}
