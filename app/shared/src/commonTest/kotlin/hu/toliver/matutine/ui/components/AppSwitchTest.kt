package hu.toliver.matutine.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineMotion
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pins the switch of spec section 3.4. */
class AppSwitchTest {

    private val themes: List<MatutineColors> = listOf(FrostLight, FrostDark)

    private fun look(
        c: MatutineColors,
        checked: Boolean,
        enabled: Boolean = true,
        hovered: Boolean = false,
        pressed: Boolean = false,
        input: InputKind = InputKind.Pointer,
    ) = switchLook(c, checked, enabled, hovered, pressed, input)

    @Test
    fun theTrackIs44By26dpWithAn18dpThumbAndA1And5dpEdge() {
        assertEquals(44.dp, SwitchTrackWidth)
        assertEquals(26.dp, SwitchTrackHeight)
        assertEquals(18.dp, SwitchThumbSize)
        assertEquals(1.5.dp, SwitchEdgeWidth)
    }

    @Test
    fun offIsAFieldTrackWithABorderEdgeAndThumb() {
        for (c in themes) {
            val off = look(c, checked = false)
            assertEquals(c.field, off.fill)
            assertEquals(c.border, off.edge)
            assertEquals(c.border, off.thumb)
        }
    }

    @Test
    fun onIsAnInkTrackWithABgThumb() {
        for (c in themes) {
            val on = look(c, checked = true)
            assertEquals(c.ink, on.fill)
            assertEquals(c.ink, on.edge)
            assertEquals(c.bg, on.thumb)
        }
    }

    @Test
    fun theThumbSlidesFromTheStartInsetToTheFarInset() {
        // 4dp from the edge when off, and 22dp from the start when on (44 - 18 - 4).
        assertEquals(4.dp, switchThumbInset())
        assertEquals(4.dp, switchThumbOffset(checked = false))
        assertEquals(22.dp, switchThumbOffset(checked = true))
    }

    @Test
    fun theSlideTakes200msAndTheSwitchIsASwitch() {
        assertEquals(200, MatutineMotion.standard.durationMillis)
        assertEquals(Role.Switch, SwitchRole)
    }

    @Test
    fun hoverAndPressDarkenOffAndLightenOnWithAPointer() {
        for (c in themes) {
            assertEquals(c.ink2, look(c, checked = false, hovered = true).edge)
            assertEquals(c.press, look(c, checked = false, pressed = true).fill)
            assertEquals(lerp(c.ink, c.bg, 0.14f), look(c, checked = true, hovered = true).fill)
            assertEquals(lerp(c.ink, c.bg, 0.24f), look(c, checked = true, pressed = true).fill)
        }
    }

    @Test
    fun touchShowsNoHoverOrPressChange() {
        val c = FrostLight
        assertEquals(look(c, checked = false), look(c, checked = false, hovered = true, pressed = true, input = InputKind.Touch))
        assertEquals(look(c, checked = true), look(c, checked = true, hovered = true, pressed = true, input = InputKind.Touch))
    }

    @Test
    fun aDisabledSwitchIgnoresHoverAndStillShowsItsState() {
        for (c in themes) {
            val off = look(c, checked = false, enabled = false, hovered = true)
            assertEquals(c.rule, off.edge)
            assertEquals(c.rule, off.thumb)
            val on = look(c, checked = true, enabled = false, hovered = true)
            assertEquals(c.ink2, on.fill)
            assertEquals(c.bg, on.thumb)
        }
    }

    @Test
    fun aLabelledRowIsAControlHigh() {
        assertEquals(48.dp, switchRowMinHeight(InputKind.Touch))
        assertEquals(40.dp, switchRowMinHeight(InputKind.Pointer))
    }
}
