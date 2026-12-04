package hu.toliver.matutine.ui.components.gallery

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.buildMatutineType
import hu.toliver.matutine.ui.theme.widthClassFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Pins what the gallery shows, so a role, colour or width class added later cannot be left out of it. */
class ComponentGalleryTest {

    private fun type(widthClass: WidthClass) =
        buildMatutineType(widthClass, FontFamily.Serif, FontFamily.Serif, FontFamily.SansSerif)

    @Test
    fun everyWidthClassFrameLandsInItsOwnClass() {
        for (widthClass in WidthClass.entries) {
            assertEquals(widthClass, widthClassFor(galleryFrameWidth(widthClass)), "frame width of $widthClass")
        }
    }

    @Test
    fun theFramesAreAPhoneAndTheTwoContainers() {
        assertEquals(390.dp, galleryFrameWidth(WidthClass.Compact))
        assertEquals(720.dp, galleryFrameWidth(WidthClass.Medium))
        assertEquals(1200.dp, galleryFrameWidth(WidthClass.Expanded))
    }

    @Test
    fun compactStartsWithAFingerAndTheOthersWithAPointer() {
        assertEquals(InputKind.Touch, galleryInputKindFor(WidthClass.Compact))
        assertEquals(InputKind.Pointer, galleryInputKindFor(WidthClass.Medium))
        assertEquals(InputKind.Pointer, galleryInputKindFor(WidthClass.Expanded))
    }

    @Test
    fun theGalleryShowsEveryTypeRoleOnceInEveryClass() {
        for (widthClass in WidthClass.entries) {
            val roles = galleryTypeRoles(type(widthClass))
            assertEquals(21, roles.size, "role count at $widthClass")
            assertEquals(roles.size, roles.map { it.first }.toSet().size, "role names are unique at $widthClass")
        }
    }

    @Test
    fun everyTypeRoleHasASampleOfItsOwn() {
        val samples = galleryTypeRoles(type(WidthClass.Compact)).map { gallerySampleFor(it.first) }
        assertTrue(samples.all { it.isNotBlank() })
        assertEquals(samples.size, samples.toSet().size, "each role has its own sample")
    }

    @Test
    fun theGalleryShowsEveryColourTokenInBothThemes() {
        for (colors in listOf(FrostLight, FrostDark)) {
            val tokens = galleryColorTokens(colors)
            assertEquals(18, tokens.size)
            assertEquals(tokens.size, tokens.map { it.first }.toSet().size)
            assertEquals(colors.ink, tokens.first { it.first == "ink" }.second)
            assertEquals(colors.sig, tokens.first { it.first == "sig" }.second)
        }
    }

    @Test
    fun theGalleryShowsTheShellAtEveryWidthAsTheFrontPageAndAsSettings() {
        val specimens = galleryShellSpecimens()
        assertEquals(6, specimens.size)
        assertEquals(specimens.size, specimens.toSet().size)
        for (widthClass in WidthClass.entries) {
            assertEquals(
                setOf(false, true),
                specimens.filter { it.widthClass == widthClass }.map { it.settings }.toSet(),
                "bars shown at $widthClass",
            )
        }
    }

    @Test
    fun theIconSetTheGalleryDrawsHasTwentyThreeIcons() {
        assertEquals(23, MatutineIcons.all.size)
    }

    @Test
    fun theMoreSpecimenHasThreeSampleActionsThatReportTheirOwnLabel() {
        val chosen = mutableListOf<String>()
        val actions = galleryMoreActions { chosen += it }
        assertEquals(3, actions.size)
        assertTrue(actions.all { it.label.isNotBlank() })
        assertEquals(actions.size, actions.map { it.label }.toSet().size)
        actions.forEach { it.onClick() }
        assertEquals(actions.map { it.label }, chosen)
    }

    @Test
    fun theCommandFieldSpecimenHasMoreThanSixCommandsOfItsOwn() {
        val ran = mutableListOf<String>()
        val commands = galleryCommands { ran += it }
        assertTrue(commands.size > 6, "more than the list can show, so the cap can be seen")
        assertEquals(commands.size, commands.map { it.id }.toSet().size)
        assertEquals(commands.size, commands.map { it.label }.toSet().size)
        commands.forEach { it.run() }
        assertEquals(commands.map { it.label }, ran)
    }

    @Test
    fun theCommandFieldSpecimenAddsOneDynamicRowForALongQuery() {
        val source = galleryCommandSource()
        assertEquals(6, source.commands("").size.coerceAtMost(6))
        assertEquals(emptyList(), source.commands("zz").filter { !it.id.startsWith("add-task") })
        assertEquals(listOf("add-task-typed"), source.commands("zz").map { it.id })
        assertTrue(source.commands("s").none { it.id == "add-task-typed" })
    }

    @Test
    fun theKeyTableSpecimenHasUniqueKeysThatReportTheirOwnName() {
        val ran = mutableListOf<String>()
        val keys = galleryKeys { ran += it }
        assertEquals(keys.size, keys.map { it.shortcut.label }.toSet().size)
        assertTrue(keys.all { it.enabled && it.label.isNotBlank() })
        keys.forEach { it.run() }
        assertEquals(keys.map { it.shortcut.label }, ran)
    }
}
