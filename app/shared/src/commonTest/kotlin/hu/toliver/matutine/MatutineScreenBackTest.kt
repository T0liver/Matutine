package hu.toliver.matutine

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
}
