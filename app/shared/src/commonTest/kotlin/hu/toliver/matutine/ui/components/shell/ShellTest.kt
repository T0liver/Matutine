package hu.toliver.matutine.ui.components.shell

import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.contentMaxWidth
import hu.toliver.matutine.ui.theme.gutter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins the numbers of the shell, the bar, the footer and the sticky column (spec section 3.6). */
class ShellTest {

    // region The bar

    @Test
    fun theBarIs56dpOnCompactAndMediumAnd64dpOnExpanded() {
        assertEquals(56.dp, barHeight(WidthClass.Compact))
        assertEquals(56.dp, barHeight(WidthClass.Medium))
        assertEquals(64.dp, barHeight(WidthClass.Expanded))
    }

    @Test
    fun onlyAnExpandedBarHasACentreZone() {
        assertFalse(barShowsCenter(WidthClass.Compact))
        assertFalse(barShowsCenter(WidthClass.Medium))
        assertTrue(barShowsCenter(WidthClass.Expanded))
        assertEquals(380.dp, BarCenterMaxWidth)
    }

    @Test
    fun anIconButtonHangsHalfOfWhatItIsLargerThanItsIcon() {
        assertEquals(14.dp, barHang(InputKind.Touch))
        assertEquals(10.dp, barHang(InputKind.Pointer))
    }

    @Test
    fun theNameDocksOnceTheContentHasScrolledPast70dp() {
        assertEquals(70.dp, DockThreshold)
        assertFalse(isBarDocked(scrollValue = 0, thresholdPx = 105f))
        assertFalse(isBarDocked(scrollValue = 105, thresholdPx = 105f))
        assertTrue(isBarDocked(scrollValue = 106, thresholdPx = 105f))
    }

    @Test
    fun theDockingFadeTakes300msOnTheStandardEasing() {
        assertEquals(300, DockingMotion.durationMillis)
        assertEquals(MatutineMotion.standard.easing, DockingMotion.easing)
    }

    @Test
    fun aBackStartHasNoShortcutUnlessGivenOne() {
        val plain = BarStart.Back("Settings", "Return to the edition", onBack = {})
        assertNull(plain.shortcut)
        val keyed = BarStart.Back(
            "Settings",
            "Return to the edition",
            onBack = {},
            shortcut = KeyShortcut(Key.Escape, label = "Esc"),
        )
        assertEquals(listOf("Esc"), keyed.shortcut?.keys)
    }

    // endregion

    // region The shell

    @Test
    fun theContentIsAsWideAsTheWindowLessTheGuttersOnCompact() {
        assertEquals(358.dp, shellContentWidth(390.dp, contentMaxWidth(WidthClass.Compact), gutter(WidthClass.Compact)))
    }

    @Test
    fun theContainerCapCountsTheGutters() {
        // Medium: 720dp including two 40dp gutters leaves 640dp. Expanded: 1200dp less two 48dp gutters.
        assertEquals(640.dp, shellContentWidth(800.dp, contentMaxWidth(WidthClass.Medium), gutter(WidthClass.Medium)))
        assertEquals(1104.dp, shellContentWidth(1600.dp, contentMaxWidth(WidthClass.Expanded), gutter(WidthClass.Expanded)))
    }

    @Test
    fun aWindowNarrowerThanItsCapFillsTheWindow() {
        assertEquals(560.dp, shellContentWidth(640.dp, contentMaxWidth(WidthClass.Medium), gutter(WidthClass.Medium)))
        assertEquals(792.dp, shellContentWidth(888.dp, contentMaxWidth(WidthClass.Expanded), gutter(WidthClass.Expanded)))
    }

    @Test
    fun aWindowWithNoLimitIsTreatedAsTheCap() {
        assertEquals(640.dp, shellContentWidth(Dp.Infinity, 720.dp, 40.dp))
    }

    @Test
    fun theContentWidthNeverGoesBelowZero() {
        assertEquals(0.dp, shellContentWidth(20.dp, Dp.Infinity, 16.dp))
    }

    @Test
    fun theContentEndsWith80dpOfPaper() {
        assertEquals(80.dp, ShellBottomPadding)
    }

    // endregion

    // region More actions

    private fun action(label: String, busy: Boolean = false) =
        MenuAction(label = label, icon = MatutineIcons.Refresh, onClick = {}, busy = busy)

    @Test
    fun compactOpensASheetAndTheWiderClassesOpenAMenu() {
        assertEquals(MoreSurface.Sheet, moreSurfaceFor(WidthClass.Compact))
        assertEquals(MoreSurface.Menu, moreSurfaceFor(WidthClass.Medium))
        assertEquals(MoreSurface.Menu, moreSurfaceFor(WidthClass.Expanded))
    }

    @Test
    fun theMoreButtonIsHiddenWhenThereAreNoActions() {
        assertFalse(moreActionsShown(emptyList()))
        assertTrue(moreActionsShown(listOf(action("Interests"))))
    }

    @Test
    fun aMenuActionIsNotBusyAndHasNoShortcutUnlessGivenOne() {
        val plain = action("Interests")
        assertFalse(plain.busy)
        assertNull(plain.shortcut)
    }

    @Test
    fun theSheetRowsAre56dpAndTheMenuItemsAre44dpWithAPointerAnd48dpOnTouch() {
        assertEquals(56.dp, MoreSheetRowHeight)
        assertEquals(48.dp, moreMenuItemHeight(InputKind.Touch))
        assertEquals(44.dp, moreMenuItemHeight(InputKind.Pointer))
    }

    @Test
    fun theSheetHasA32By4dpHandleAnd20dpIcons() {
        assertEquals(32.dp, MoreHandleWidth)
        assertEquals(4.dp, MoreHandleHeight)
        assertEquals(20.dp, MoreIconSize)
        assertEquals(6.dp, MoreMenuPadding)
    }

    @Test
    fun theSheetIsRoundedAt20dpOnTopAndSquareAtTheBottom() {
        val shape = moreSheetShape() as CornerBasedShape
        val size = Size(400f, 300f)
        val density = Density(1f)
        assertEquals(20f, shape.topStart.toPx(size, density))
        assertEquals(20f, shape.topEnd.toPx(size, density))
        assertEquals(0f, shape.bottomStart.toPx(size, density))
        assertEquals(0f, shape.bottomEnd.toPx(size, density))
    }

    @Test
    fun aRowIsActiveUnderAPointerOrWithFocusButNotOnTouchOrWhileBusy() {
        // Pointer: hover, press and focus all wash the row.
        assertTrue(moreRowActive(pressable = true, hovered = true, focused = false, pressed = false, inputKind = InputKind.Pointer))
        assertTrue(moreRowActive(pressable = true, hovered = false, focused = false, pressed = true, inputKind = InputKind.Pointer))
        assertTrue(moreRowActive(pressable = true, hovered = false, focused = true, pressed = false, inputKind = InputKind.Pointer))
        // Touch: the ripple answers a press, so only focus washes the row.
        assertFalse(moreRowActive(pressable = true, hovered = true, focused = false, pressed = true, inputKind = InputKind.Touch))
        assertTrue(moreRowActive(pressable = true, hovered = false, focused = true, pressed = false, inputKind = InputKind.Touch))
        // A busy row never reacts.
        assertFalse(moreRowActive(pressable = false, hovered = true, focused = true, pressed = true, inputKind = InputKind.Pointer))
        assertFalse(moreRowActive(pressable = true, hovered = false, focused = false, pressed = false, inputKind = InputKind.Pointer))
    }

    @Test
    fun focusMovesToTheFirstActionThatCanBePressed() {
        assertEquals(0, moreFirstFocusIndex(listOf(action("New edition now"), action("Interests"))))
        assertEquals(1, moreFirstFocusIndex(listOf(action("New edition now", busy = true), action("Interests"))))
        assertNull(moreFirstFocusIndex(listOf(action("New edition now", busy = true))))
        assertNull(moreFirstFocusIndex(emptyList()))
    }

    // endregion

    // region The footer

    @Test
    fun compactStacksTheFooterAndTheOthersSetOneRow() {
        assertEquals(FooterLayout.Stacked, footerLayoutFor(WidthClass.Compact))
        assertEquals(FooterLayout.Row, footerLayoutFor(WidthClass.Medium))
        assertEquals(FooterLayout.Row, footerLayoutFor(WidthClass.Expanded))
    }

    // endregion

    // region The sticky column

    private fun offset(
        scroll: Int,
        naturalTop: Int = 200,
        columnHeight: Int = 300,
        rowHeight: Int = 1000,
        viewportHeight: Int = 800,
        topInset: Int = 16,
    ) = stickyOffset(scroll, topInset, naturalTop, columnHeight, rowHeight, viewportHeight)

    @Test
    fun aColumnStaysWhereItIsUntilItsTopReachesTheInset() {
        assertEquals(0, offset(scroll = 0))
        // The column's top is at 200 - 184 = 16 from the top of the scroll area: just at the inset.
        assertEquals(0, offset(scroll = 184))
    }

    @Test
    fun aColumnFollowsTheScrollOncePastTheInset() {
        assertEquals(1, offset(scroll = 185))
        assertEquals(116, offset(scroll = 300))
    }

    @Test
    fun aColumnStopsAtTheBottomOfItsRow() {
        // Room: the row is 1000 and the column 300, so it moves at most 700.
        assertEquals(700, offset(scroll = 900))
        assertEquals(700, offset(scroll = 5000))
    }

    @Test
    fun aColumnThatFillsItsRowDoesNotMove() {
        assertEquals(0, offset(scroll = 500, columnHeight = 1000, rowHeight = 1000))
        assertEquals(0, offset(scroll = 500, columnHeight = 1200, rowHeight = 1000))
    }

    @Test
    fun aColumnTallerThanTheViewportDoesNotStick() {
        assertEquals(0, offset(scroll = 500, columnHeight = 800, viewportHeight = 800))
        // 785 + 16 > 800: it would not fit below the inset.
        assertEquals(0, offset(scroll = 500, columnHeight = 785, viewportHeight = 800))
        assertTrue(offset(scroll = 500, columnHeight = 784, viewportHeight = 800) > 0)
    }

    @Test
    fun anUnknownViewportSticksNothing() {
        assertEquals(0, offset(scroll = 500, viewportHeight = 0))
    }

    @Test
    fun aColumnNeverMovesAboveItsNaturalPlace() {
        assertEquals(0, offset(scroll = -50))
        assertEquals(0, offset(scroll = 0, naturalTop = 600))
    }

    // endregion
}
