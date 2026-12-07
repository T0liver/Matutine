package hu.toliver.matutine.edition

import hu.toliver.matutine.settings.ADD_ANOTHER
import hu.toliver.matutine.settings.InterestChoices
import hu.toliver.matutine.settings.SAVE_TOPICS
import hu.toliver.matutine.settings.draftFromTopics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditionCopyTest {

    @Test
    fun emptySectionCopyMatchesAcceptanceCriteria() {
        assertEquals("No stories yet.", EditionCopy.NO_STORIES)
        assertEquals("No events today.", EditionCopy.NO_EVENTS)
        assertEquals("Calendar permission is off.", EditionCopy.CALENDAR_PERMISSION_OFF)
        assertEquals("No tasks yet.", EditionCopy.NO_TASKS)
        assertEquals("Setting today's edition.", EditionCopy.SETTING_TODAYS_EDITION)
        assertEquals("What do you want to read about?", EditionCopy.WHAT_DO_YOU_WANT_TO_READ_ABOUT)
        assertEquals("What should the page notice about your day?", EditionCopy.WHAT_SHOULD_THE_PAGE_NOTICE)
        assertEquals("Add another", ADD_ANOTHER)
        assertEquals("Save", SAVE_TOPICS)
        assertEquals(
            listOf(
                "Video games",
                "Technology",
                "Biology",
                "Finance",
                "Science",
                "Sports",
                "World news",
                "Culture",
                "Health",
                "Local",
            ),
            InterestChoices,
        )
    }

    @Test
    fun draftFromTopicsKeepsChoicesThenTheFreeLineThenTheDayLine() {
        val draft = draftFromTopics(listOf("Technology", "Video games", "Rust", "school"))

        assertEquals(listOf("Technology", "Video games"), draft.selected)
        assertEquals("Rust", draft.freeLine)
        assertEquals(listOf("school"), draft.dayLines)
    }

    @Test
    fun noTopicLineOpensInterestsOnlyOnThePersonsEdition() {
        assertTrue(showsNoTopicLine(isSample = false, topics = emptyList()))
        assertTrue(showsNoTopicLine(isSample = false, topics = listOf("  ")))
        assertFalse(showsNoTopicLine(isSample = true, topics = emptyList()))
        assertFalse(showsNoTopicLine(isSample = true, topics = listOf("Technology")))
        assertFalse(showsNoTopicLine(isSample = false, topics = listOf("Technology", "Video games")))
    }

    @Test
    fun calendarPermissionLineStaysOffTheSampleEdition() {
        assertFalse(showsCalendarPermissionOff(isSample = true, permissionOff = true))
        assertFalse(showsCalendarPermissionOff(isSample = true, permissionOff = false))
        assertTrue(showsCalendarPermissionOff(isSample = false, permissionOff = true))
        assertFalse(showsCalendarPermissionOff(isSample = false, permissionOff = false))
    }

    @Test
    fun welcomeCopyMatchesSpecAndShowsOnlyOnSample() {
        assertEquals("Welcome to Matutine!", EditionCopy.WELCOME_HEADING)
        assertEquals(
            "This is a sample edition for Your welcome! Add an rss feed in the settings to make today's paper.",
            EditionCopy.WELCOME_OPENING,
        )
        assertEquals(
            "The stories, the events, and the briefing on this page are examples. They stay until a feed of Yours loads.",
            EditionCopy.WELCOME_EXAMPLES,
        )
        assertEquals("How to start?", EditionCopy.WELCOME_WHAT_TO_DO)
        assertEquals(
            "Add one news feed of Your choice. Here is a collection of feeds: [RSSly.io](https://rssly.io/feeds)",
            EditionCopy.WELCOME_ADD_FEED_STEP,
        )
        assertEquals(
            "Then choose Generate today's edition. This sample disappears when Your feed loads, and will get replaced with Your amazing news!",
            EditionCopy.WELCOME_GENERATE_STEP,
        )
        assertEquals(
            "If the page says \"That feed didn't load.\", the address was not an RSS or Atom document. Please review the entered feed address.",
            EditionCopy.WELCOME_ERROR_STEP,
        )
        assertEquals("Worth knowing", EditionCopy.WELCOME_WORTH_KNOWING)
        assertEquals(
            "A calendar is optional. Interests and a briefing key can wait. They change which story leads and how the briefing is written. They are not required for the first paper.",
            EditionCopy.WELCOME_WORTH_KNOWING_BODY,
        )
        assertEquals("Add a feed", EditionCopy.WELCOME_ADD_FEED)
        assertTrue(showsWelcomeBlock(isSample = true))
        assertFalse(showsWelcomeBlock(isSample = false))

        val parsedLink = parseInlineMarkdownLink(EditionCopy.WELCOME_ADD_FEED_STEP)
        assertEquals(
            "Add one news feed of Your choice. Here is a collection of feeds: RSSly.io",
            parsedLink?.plainText,
        )
        assertEquals("RSSly.io", parsedLink?.label)
        assertEquals("https://rssly.io/feeds", parsedLink?.url)
        assertEquals("RSSly.io", parsedLink?.plainText?.substring(parsedLink.range))
    }

    @Test
    fun welcomeAddFeedControlOpensSourcesOnAppAndAdminOnWeb() {
        var sourcesOpened = 0
        var adminOpened = 0
        val appActions = EditionBarActions(
            onSettings = {},
            onSources = { sourcesOpened += 1 },
            onAdmin = null,
            onNewEditionNow = null,
            generating = false,
            onTypewriter = null,
            onInterests = null,
        )
        val webActions = EditionBarActions(
            onSettings = null,
            onSources = null,
            onAdmin = { adminOpened += 1 },
            onNewEditionNow = null,
            generating = false,
            onTypewriter = null,
            onInterests = null,
        )

        welcomeAddFeedAction(appActions)?.invoke()
        assertEquals(1, sourcesOpened)
        assertEquals(0, adminOpened)

        welcomeAddFeedAction(webActions)?.invoke()
        assertEquals(1, sourcesOpened)
        assertEquals(1, adminOpened)
    }
}
