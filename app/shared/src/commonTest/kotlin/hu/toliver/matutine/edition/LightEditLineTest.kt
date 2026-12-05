package hu.toliver.matutine.edition

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tab leaves a multi-line light-edit field and stays with the single-line default. */
class LightEditLineTest {

    @Test
    fun tabLeavesAMultiLineEditor() {
        assertTrue(lightEditTabLeavesField(singleLine = false))
        assertFalse(lightEditTabLeavesField(singleLine = true))
    }
}
