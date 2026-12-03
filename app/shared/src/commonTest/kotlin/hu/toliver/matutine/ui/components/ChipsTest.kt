package hu.toliver.matutine.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Pins the chips of spec section 3.4. */
class ChipsTest {

    private val themes: List<MatutineColors> = listOf(FrostLight, FrostDark)

    private fun look(
        c: MatutineColors,
        selected: Boolean,
        hovered: Boolean = false,
        pressed: Boolean = false,
        input: InputKind = InputKind.Pointer,
    ) = toggleChipLook(c, selected, hovered, pressed, input)

    @Test
    fun aTopicChipAtRestHasABorderEdgeNoFillAndInkContent() {
        for (c in themes) {
            val rest = look(c, selected = false)
            assertEquals(0f, rest.fill.alpha)
            assertEquals(c.border, rest.edge)
            assertEquals(c.ink, rest.content)
        }
    }

    @Test
    fun aSelectedTopicChipFillsInkWithABgLabelAndKeepsItsSize() {
        for (c in themes) {
            val chosen = look(c, selected = true)
            assertEquals(c.ink, chosen.fill)
            assertEquals(c.bg, chosen.content)
            // The edge takes the fill, so the 1dp edge never shows as a ring.
            assertEquals(chosen.fill, chosen.edge)
        }
    }

    @Test
    fun anUnselectedChipFillsSurfOnHoverAndPressWhilePressedWithAPointer() {
        for (c in themes) {
            assertEquals(c.surf, look(c, selected = false, hovered = true).fill)
            assertEquals(c.press, look(c, selected = false, hovered = true, pressed = true).fill)
        }
    }

    @Test
    fun aSelectedChipMixesBgIntoInkLikeTheFilledButton() {
        for (c in themes) {
            assertEquals(lerp(c.ink, c.bg, 0.14f), look(c, selected = true, hovered = true).fill)
            assertEquals(lerp(c.ink, c.bg, 0.24f), look(c, selected = true, pressed = true).fill)
        }
    }

    @Test
    fun touchShowsNoHoverAndLeavesAnUnselectedPressToTheRipple() {
        val c = FrostLight
        val hover = look(c, selected = false, hovered = true, input = InputKind.Touch)
        val press = look(c, selected = false, pressed = true, input = InputKind.Touch)
        assertEquals(0f, hover.fill.alpha)
        assertEquals(0f, press.fill.alpha)
        // The selected chip still darkens on a press, because an ink ripple cannot show on ink.
        assertEquals(lerp(c.ink, c.bg, 0.24f), look(c, selected = true, pressed = true, input = InputKind.Touch).fill)
    }

    @Test
    fun aChipIsAControlHighAndATopicChipIsACheckbox() {
        assertEquals(48.dp, chipHeight(InputKind.Touch))
        assertEquals(40.dp, chipHeight(InputKind.Pointer))
        assertEquals(Role.Checkbox, ToggleChipRole)
    }

    @Test
    fun theRemoveButtonIs40dpOnTouchAnd32dpWithAPointer() {
        assertEquals(40.dp, removeButtonSize(InputKind.Touch))
        assertEquals(32.dp, removeButtonSize(InputKind.Pointer))
        // Both sit 4dp from the end of the chip: touch inside its 48dp target, a pointer by padding.
        assertEquals(0.dp, removeButtonEndPadding(InputKind.Touch))
        assertEquals(4.dp, removeButtonEndPadding(InputKind.Pointer))
    }

    @Test
    fun theRemoveButtonFillsPressOnTheGlideChipUnderThePointerOnly() {
        val c = FrostLight
        assertEquals(c.press, removeButtonFill(c, hovered = true, pressed = false, InputKind.Pointer))
        assertEquals(c.press, removeButtonFill(c, hovered = false, pressed = true, InputKind.Pointer))
        assertEquals(0f, removeButtonFill(c, hovered = false, pressed = false, InputKind.Pointer).alpha)
        assertEquals(0f, removeButtonFill(c, hovered = true, pressed = true, InputKind.Touch).alpha)
    }

    @Test
    fun aRemoveButtonNeedsAName() {
        assertFailsWith<IllegalArgumentException> { requireContentDescription("  ") }
    }

    @Test
    fun aSummaryChipIs32dpAndOwnTopicsAreGlide() {
        assertEquals(32.dp, SummaryChipHeight)
        for (c in themes) {
            assertEquals(c.surf, summaryChipFill(c, own = false))
            assertEquals(c.glide, summaryChipFill(c, own = true))
        }
    }

    @Test
    fun theSummaryRowDrawsTheFirstSixAndCountsTheRest() {
        val chips = (1..9).map { "Topic $it" to false }
        assertEquals(6, chipSummaryVisible(chips, 6).size)
        assertEquals("Topic 1", chipSummaryVisible(chips, 6).first().first)
        assertEquals(3, chipSummaryOverflow(chips.size, 6))
        assertEquals(0, chipSummaryOverflow(6, 6))
        assertEquals(0, chipSummaryOverflow(2, 6))
        assertEquals(emptyList(), chipSummaryVisible(emptyList<String>(), 6))
    }

    @Test
    fun theSummaryRowIsDescribedByItsNameAndEveryTopic() {
        // Every topic is listed, also the ones the row leaves out.
        assertEquals("Interests: AI, Rust, Chess", chipSummaryDescription("Interests", listOf("AI", "Rust", "Chess"), "No topics yet"))
        assertEquals("Interests: No topics yet", chipSummaryDescription("Interests", emptyList(), "No topics yet"))
    }
}
