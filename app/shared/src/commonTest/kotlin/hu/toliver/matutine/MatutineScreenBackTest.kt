package hu.toliver.matutine

import hu.toliver.matutine.settings.SettingsGroupId
import hu.toliver.matutine.settings.resolveSettingsSection
import hu.toliver.matutine.settings.visibleSettingsGroups
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}
