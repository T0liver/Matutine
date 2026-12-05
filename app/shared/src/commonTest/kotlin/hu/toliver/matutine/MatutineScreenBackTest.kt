package hu.toliver.matutine

import hu.toliver.matutine.settings.SettingsGroupId
import hu.toliver.matutine.settings.resolveSettingsSection
import hu.toliver.matutine.settings.visibleSettingsGroups
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatutineScreenBackTest {
    @Test
    fun backFromSettingsReturnsToTheEdition() {
        assertEquals(MatutineScreen.Edition, MatutineScreen.Settings.backTarget())
    }

    @Test
    fun backFromInterestsOpenedInSettingsReturnsToSettings() {
        assertEquals(MatutineScreen.Settings, MatutineScreen.Interests(returnToSettings = true).backTarget())
    }

    @Test
    fun backFromInterestsOpenedOnTheFrontPageReturnsToTheEdition() {
        assertEquals(MatutineScreen.Edition, MatutineScreen.Interests(returnToSettings = false).backTarget())
    }

    @Test
    fun theFrontPageAndTheTypewriterLeaveBackToTheSystem() {
        assertNull(MatutineScreen.Edition.backTarget())
        assertNull(MatutineScreen.Typewriter.backTarget())
    }

    @Test
    fun openSourcesSetsTheSourcesSectionAndHandlingOrNormalSettingsClearsIt() {
        val nav = SettingsNavigationState()
        val groups = visibleSettingsGroups(
            showServerLink = true,
            showSources = true,
            showGeminiKey = true,
            showInterests = true,
            showNotification = false,
            showAppearance = true,
        )

        assertNull(nav.initialSection)
        assertEquals(MatutineScreen.Settings, nav.openSources())
        assertEquals("sources", nav.initialSection)
        assertEquals(SettingsGroupId.Sources, resolveSettingsSection(nav.initialSection, groups))

        nav.clearInitialSection()
        assertNull(nav.initialSection)

        // Opening Sources then opening Settings normally clears the section.
        nav.openSources()
        assertEquals(MatutineScreen.Settings, nav.openSettings())
        assertNull(nav.initialSection)
    }

    @Test
    fun returningFromInterestsShowsSavedOnlyAfterATopicChangeAndClearsOnLeavingSettings() {
        val tracker = InterestsReturnTracker()
        assertFalse(tracker.showSavedOnSettings)
        assertEquals(0, tracker.savedEventCount)

        // Opening from Settings and returning unchanged does not trigger Saved.
        assertEquals(MatutineScreen.Interests(returnToSettings = true), tracker.openFromSettings(listOf("Technology")))
        tracker.onReturnToSettings(listOf("Technology"))
        assertFalse(tracker.showSavedOnSettings)
        assertEquals(0, tracker.savedEventCount)

        // Opening from Settings and returning after a change triggers Saved with a new event count.
        tracker.openFromSettings(listOf("Technology"))
        tracker.onReturnToSettings(listOf("Technology", "Rust"))
        assertTrue(tracker.showSavedOnSettings)
        assertEquals(1, tracker.savedEventCount)

        // Leaving Settings clears the indicator so the next unrelated visit starts clean.
        tracker.clearOnLeaveSettings()
        assertFalse(tracker.showSavedOnSettings)
        assertEquals(1, tracker.savedEventCount)

        // A second change from Settings bumps the event key again.
        tracker.openFromSettings(listOf("Technology", "Rust"))
        tracker.onReturnToSettings(listOf("Finance"))
        assertTrue(tracker.showSavedOnSettings)
        assertEquals(2, tracker.savedEventCount)

        // Returning without opening from Settings does nothing.
        tracker.clearOnLeaveSettings()
        tracker.onReturnToSettings(listOf("Sports"))
        assertFalse(tracker.showSavedOnSettings)
        assertEquals(2, tracker.savedEventCount)
    }

    @Test
    fun returningFromInterestsShowsSavedWhenDayLinesChange() {
        val tracker = InterestsReturnTracker()
        val topics = listOf("Technology")

        tracker.openFromSettings(topics, listOf("09:00 standup"))
        tracker.onReturnToSettings(topics, listOf("09:00 standup"))
        assertFalse(tracker.showSavedOnSettings)
        assertEquals(0, tracker.savedEventCount)

        tracker.openFromSettings(topics, listOf("09:00 standup"))
        tracker.onReturnToSettings(topics, listOf("09:00 standup", "14:00 dentist"))
        assertTrue(tracker.showSavedOnSettings)
        assertEquals(1, tracker.savedEventCount)
    }
}
