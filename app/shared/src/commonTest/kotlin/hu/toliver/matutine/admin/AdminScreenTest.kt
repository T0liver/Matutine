package hu.toliver.matutine.admin

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.shell.KeyPress
import hu.toliver.matutine.ui.components.shell.commandRowsFor
import hu.toliver.matutine.ui.components.shell.keyTableRows
import hu.toliver.matutine.ui.components.shell.resolveKeyBinding
import hu.toliver.matutine.ui.theme.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins AdminScreen's groups, keys, commands, topics and scroll tracking (spec section 4.6). */
class AdminScreenTest {

    private fun press(key: Key, character: Char? = null, ctrl: Boolean = false) =
        KeyPress(key, character, ctrl = ctrl, alt = false, shift = false)

    @Test
    fun theFiveGroupsFollowSpecFourSixInOrder() {
        assertEquals(
            listOf("Sources", "Morning edition", "Briefing", "Shared token", "Interests"),
            AdminGroup.entries.map { it.title },
        )
        assertEquals(listOf("1", "2", "3", "4", "5"), AdminGroup.entries.map { it.keyNumber })
    }

    @Test
    fun expandedUsesMasterDetailWithTheSpecWidths() {
        assertFalse(adminUsesMasterDetail(WidthClass.Compact))
        assertFalse(adminUsesMasterDetail(WidthClass.Medium))
        assertTrue(adminUsesMasterDetail(WidthClass.Expanded))
        assertEquals(210.dp, AdminIndexWidth)
        assertEquals(640.dp, AdminFormMaxWidth)
    }

    @Test
    fun numberKeysJumpToEachGroupAndMergeInTheKeyTable() {
        val jumped = mutableListOf<AdminGroup>()
        val keys = adminKeyBindings(
            loading = false,
            generating = false,
            onJumpToGroup = { jumped += it },
            onGenerate = {},
            onBack = {},
        )
        resolveKeyBinding(keys, press(Key.One, '1'), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.Three, '3'), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.Five, '5'), textFieldFocused = false)?.run?.invoke()
        assertEquals(listOf(AdminGroup.Sources, AdminGroup.Briefing, AdminGroup.Interests), jumped)

        val table = keyTableRows(keys)
        assertEquals(
            listOf(
                "Type a command" to "/",
                "Show every key" to "?",
                "Go to a section" to "1 2 3 4 5",
                "Generate today's edition" to "Ctrl Enter",
                "Return to the edition" to "Esc",
            ),
            table.map { it.label to it.shortcut.label },
        )
    }

    @Test
    fun numberKeysGiveWayToATextFieldWhileCtrlEnterAndEscStillRun() {
        val ran = mutableListOf<String>()
        val keys = adminKeyBindings(
            loading = false,
            generating = false,
            onJumpToGroup = { ran += "jump:${it.title}" },
            onGenerate = { ran += "generate" },
            onBack = { ran += "back" },
        )
        assertNull(resolveKeyBinding(keys, press(Key.One, '1'), textFieldFocused = true))
        resolveKeyBinding(keys, press(Key.Enter, ctrl = true), textFieldFocused = true)?.run?.invoke()
        resolveKeyBinding(keys, press(Key.Escape), textFieldFocused = true)?.run?.invoke()
        assertEquals(listOf("generate", "back"), ran)
    }

    @Test
    fun ctrlEnterIsDisabledWhileLoadingOrGeneratingAndEscStaysEnabled() {
        val loadingKeys = adminKeyBindings(
            loading = true,
            generating = false,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
        )
        assertNull(resolveKeyBinding(loadingKeys, press(Key.Enter, ctrl = true), textFieldFocused = false))
        assertTrue(resolveKeyBinding(loadingKeys, press(Key.Escape), textFieldFocused = false) != null)

        val generatingKeys = adminKeyBindings(
            loading = false,
            generating = true,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
        )
        assertNull(resolveKeyBinding(generatingKeys, press(Key.Enter, ctrl = true), textFieldFocused = false))
    }

    @Test
    fun commandsListGenerateReturnInterestsAndAllFiveGroups() {
        val ran = mutableListOf<String>()
        val source = adminCommandSource(
            loading = false,
            generating = false,
            onJumpToGroup = { ran += "go:${it.title}" },
            onOpenInterests = { ran += "interests" },
            onGenerate = { ran += "generate" },
            onBack = { ran += "back" },
        )
        assertEquals(
            listOf(
                "Generate today's edition",
                "Return to the edition",
                "Interests",
                "Go to: Sources",
                "Go to: Morning edition",
                "Go to: Briefing",
            ),
            commandRowsFor(source, "").map { it.label },
        )
        val tokenMatch = commandRowsFor(source, "token")
        assertEquals(listOf("Go to: Shared token"), tokenMatch.map { it.label })
        tokenMatch.single().run()
        assertEquals(listOf("go:Shared token"), ran)
    }

    @Test
    fun generateCommandIsOmittedWhileLoadingOrGenerating() {
        val whileLoading = adminStaticCommands(
            loading = true,
            generating = false,
            onJumpToGroup = {},
            onOpenInterests = {},
            onGenerate = {},
            onBack = {},
        )
        assertTrue(whileLoading.none { it.label == "Generate today's edition" })

        val whileGenerating = adminStaticCommands(
            loading = false,
            generating = true,
            onJumpToGroup = {},
            onOpenInterests = {},
            onGenerate = {},
            onBack = {},
        )
        assertTrue(whileGenerating.none { it.label == "Generate today's edition" })
    }

    @Test
    fun knownTopicsAreRegularChipsAndCustomOrDayLinesAreOwnChips() {
        assertEquals(
            listOf("Technology" to false, "bike" to true, "Finance" to false, "Dentist at 3" to true),
            adminTopicChips(listOf("Technology", "  ", "bike", "Finance", "Dentist at 3")),
        )
    }

    @Test
    fun scrollSpySelectsTheLastGroupAboveTheThreshold() {
        val tops = mapOf(
            AdminGroup.Sources to 0,
            AdminGroup.MorningEdition to 400,
            AdminGroup.Briefing to 700,
            AdminGroup.SharedToken to 1000,
            AdminGroup.Interests to 1200,
        )
        assertEquals(AdminGroup.Sources, activeAdminGroupForScroll(0, tops, thresholdPx = 48))
        assertEquals(AdminGroup.MorningEdition, activeAdminGroupForScroll(360, tops, thresholdPx = 48))
        assertEquals(AdminGroup.Briefing, activeAdminGroupForScroll(680, tops, thresholdPx = 48))
        assertEquals(AdminGroup.Interests, activeAdminGroupForScroll(1160, tops, thresholdPx = 48))
    }
}
