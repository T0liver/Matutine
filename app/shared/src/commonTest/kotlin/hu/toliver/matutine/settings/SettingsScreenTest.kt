package hu.toliver.matutine.settings

import androidx.compose.ui.input.key.Key
import hu.toliver.matutine.edition.EDITION_THEME_DARK
import hu.toliver.matutine.edition.EDITION_THEME_LIGHT
import hu.toliver.matutine.edition.EDITION_THEME_SYSTEM
import hu.toliver.matutine.ui.components.chipSummaryDescription
import hu.toliver.matutine.ui.components.chipSummaryOverflow
import hu.toliver.matutine.ui.components.chipSummaryVisible
import hu.toliver.matutine.ui.components.shell.CommandSource
import hu.toliver.matutine.ui.components.shell.KeyPress
import hu.toliver.matutine.ui.components.shell.commandRowsFor
import hu.toliver.matutine.ui.components.shell.keyTableRows
import hu.toliver.matutine.ui.components.shell.resolveKeyBinding
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsScreenTest {

    private fun press(
        key: Key,
        character: Char? = null,
        ctrl: Boolean = false,
        alt: Boolean = false,
        shift: Boolean = false,
    ) = KeyPress(key, character, ctrl = ctrl, alt = alt, shift = shift)

    @Test
    fun visibleGroupsFollowSpecOrderAndHideDisabledSections() {
        val androidLocal = visibleSettingsGroups(
            showServerLink = true,
            showSources = true,
            showGeminiKey = true,
            showInterests = true,
            showNotification = true,
            showAppearance = true,
        )
        assertEquals(
            listOf(
                SettingsGroupId.Server,
                SettingsGroupId.Sources,
                SettingsGroupId.Briefing,
                SettingsGroupId.Interests,
                SettingsGroupId.Notification,
                SettingsGroupId.Appearance,
            ),
            androidLocal,
        )

        val desktopLocal = visibleSettingsGroups(
            showServerLink = true,
            showSources = true,
            showGeminiKey = true,
            showInterests = true,
            showNotification = false,
            showAppearance = true,
        )
        assertEquals(
            listOf(
                SettingsGroupId.Server,
                SettingsGroupId.Sources,
                SettingsGroupId.Briefing,
                SettingsGroupId.Interests,
                SettingsGroupId.Appearance,
            ),
            desktopLocal,
        )

        val desktopServerLinked = visibleSettingsGroups(
            showServerLink = true,
            showSources = false,
            showGeminiKey = false,
            showInterests = false,
            showNotification = false,
            showAppearance = true,
        )
        assertEquals(
            listOf(SettingsGroupId.Server, SettingsGroupId.Appearance),
            desktopServerLinked,
        )
    }

    @Test
    fun numberKeysJumpToVisibleGroupsInDisplayOrderAndYieldToTextFields() {
        val groups = listOf(SettingsGroupId.Server, SettingsGroupId.Appearance)
        val jumped = mutableListOf<SettingsGroupId>()
        var generated = 0
        var backed = 0
        val bindings = settingsKeyBindings(
            groups = groups,
            onJumpToGroup = { jumped += it },
            onGenerate = { generated++ },
            onBack = { backed++ },
        )

        resolveKeyBinding(bindings, press(Key.One, '1'), textFieldFocused = false)?.run?.invoke()
        resolveKeyBinding(bindings, press(Key.Two, '2'), textFieldFocused = false)?.run?.invoke()
        assertNull(resolveKeyBinding(bindings, press(Key.Three, '3'), textFieldFocused = false))
        assertEquals(listOf(SettingsGroupId.Server, SettingsGroupId.Appearance), jumped)

        // Plain digit keys must not trigger while typing inside an AppTextField.
        assertNull(resolveKeyBinding(bindings, press(Key.One, '1'), textFieldFocused = true))
        assertNull(resolveKeyBinding(bindings, press(Key.Two, '2'), textFieldFocused = true))

        // Ctrl+Enter and Esc still work when a text field has focus.
        resolveKeyBinding(bindings, press(Key.Enter, '\r', ctrl = true), textFieldFocused = true)?.run?.invoke()
        resolveKeyBinding(bindings, press(Key.Escape), textFieldFocused = true)?.run?.invoke()
        assertEquals(1, generated)
        assertEquals(1, backed)
    }

    @Test
    fun keyTableCombinesSectionNumberShortcuts() {
        val groups = listOf(
            SettingsGroupId.Server,
            SettingsGroupId.Sources,
            SettingsGroupId.Briefing,
            SettingsGroupId.Interests,
            SettingsGroupId.Appearance,
        )
        val rows = keyTableRows(settingsKeyBindings(groups, {}, {}, {}))
        assertEquals(
            listOf(
                "Type a command" to "/",
                "Show every key" to "?",
                "Go to a section" to "1 2 3 4 5",
                "Generate today's edition" to "Ctrl Enter",
                "Return to the edition" to "Esc",
            ),
            rows.map { it.label to it.shortcut.label },
        )
    }

    @Test
    fun commandsIncludeActionsVisibleGroupsAndNonCurrentThemes() {
        val groups = listOf(
            SettingsGroupId.Server,
            SettingsGroupId.Sources,
            SettingsGroupId.Briefing,
            SettingsGroupId.Interests,
            SettingsGroupId.Appearance,
        )
        val jumped = mutableListOf<SettingsGroupId>()
        val selectedThemes = mutableListOf<String>()
        var generated = 0
        var backed = 0
        val source: CommandSource = settingsCommandSource(
            groups = groups,
            onJumpToGroup = { jumped += it },
            onGenerate = { generated++ },
            onBack = { backed++ },
            currentThemeId = EDITION_THEME_SYSTEM,
            onSelectTheme = { selectedThemes += it },
        )

        val initial = commandRowsFor(source, "")
        assertEquals(
            listOf(
                "Generate today's edition",
                "Return to the edition",
                "Server",
                "Sources",
                "Briefing",
                "Interests",
            ),
            initial.map { it.label },
        )

        val appearance = commandRowsFor(source, "go to appearance")
        assertEquals(listOf("Appearance"), appearance.map { it.label })
        appearance.single().run()
        assertEquals(listOf(SettingsGroupId.Appearance), jumped)

        assertEquals(
            listOf("Appearance", "Theme: Dark", "Theme: Light"),
            commandRowsFor(source, "Appearance").map { it.label },
        )

        val themes = commandRowsFor(source, "theme")
        assertEquals(listOf("Appearance", "Theme: Dark", "Theme: Light"), themes.map { it.label })
        themes[1].run()
        themes[2].run()
        assertEquals(listOf(EDITION_THEME_DARK, EDITION_THEME_LIGHT), selectedThemes)

        // Legacy "newsprint" resolves as System, so Dark and Light are offered.
        val legacySource = settingsCommandSource(
            groups = groups,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
            currentThemeId = "newsprint",
            onSelectTheme = {},
        )
        assertEquals(
            listOf("Theme: Dark", "Theme: Light"),
            commandRowsFor(legacySource, "Theme:").map { it.label },
        )

        // When theme picker is absent, no theme commands are listed.
        val noThemeSource = settingsCommandSource(
            groups = groups,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
            currentThemeId = null,
            onSelectTheme = null,
        )
        assertTrue(commandRowsFor(noThemeSource, "Theme:").isEmpty())
    }

    @Test
    fun scrollSpyAndJumpTargetTrackVisibleGroups() {
        val groups = listOf(
            SettingsGroupId.Server,
            SettingsGroupId.Sources,
            SettingsGroupId.Briefing,
            SettingsGroupId.Appearance,
        )
        val tops = mapOf(
            SettingsGroupId.Server to 32f,
            SettingsGroupId.Sources to 340f,
            SettingsGroupId.Briefing to 720f,
            SettingsGroupId.Appearance to 980f,
        )

        assertEquals(SettingsGroupId.Server, activeSettingsGroupForScroll(groups, tops, scrollY = 0, thresholdPx = 64f))
        assertEquals(SettingsGroupId.Sources, activeSettingsGroupForScroll(groups, tops, scrollY = 300, thresholdPx = 64f))
        assertEquals(SettingsGroupId.Briefing, activeSettingsGroupForScroll(groups, tops, scrollY = 700, thresholdPx = 64f))
        assertEquals(SettingsGroupId.Appearance, activeSettingsGroupForScroll(groups, tops, scrollY = 950, thresholdPx = 64f))

        assertEquals(0, settingsJumpScrollTarget(32f, topMarginPx = 32f, maxScroll = 800))
        assertEquals(308, settingsJumpScrollTarget(340f, topMarginPx = 32f, maxScroll = 800))
        assertEquals(800, settingsJumpScrollTarget(980f, topMarginPx = 32f, maxScroll = 800))
        assertEquals(0, settingsJumpScrollTarget(340f, topMarginPx = 32f, maxScroll = Int.MAX_VALUE))
    }

    @Test
    fun resolveSectionMatchesKeyOrTitleCaseInsensitively() {
        val visible = listOf(SettingsGroupId.Server, SettingsGroupId.Sources, SettingsGroupId.Appearance)
        assertEquals(SettingsGroupId.Sources, resolveSettingsSection("sources", visible))
        assertEquals(SettingsGroupId.Sources, resolveSettingsSection("Sources", visible))
        assertEquals(SettingsGroupId.Appearance, resolveSettingsSection("Appearance", visible))
        assertNull(resolveSettingsSection("notification", visible))
        assertNull(resolveSettingsSection("  ", visible))
    }

    @Test
    fun dynamicCommandsOfferGoToSourceUpToThreeAndAddFeedWithTypographicQuotes() {
        val groups = listOf(
            SettingsGroupId.Server,
            SettingsGroupId.Sources,
            SettingsGroupId.Briefing,
            SettingsGroupId.Interests,
            SettingsGroupId.Appearance,
        )
        val targets = buildSettingsSourceTargets(
            feedUrls = listOf(
                "https://feeds.bbci.co.uk/news/rss.xml",
                "https://dev-wire.example/atom.xml",
                "https://metro-wire.example/rss",
                "https://city-wire.example/rss",
            ),
            calendarUrls = listOf("https://calendar.example/work.ics"),
            savedCalDavUrl = "https://dav.example/calendars/home",
        )
        val visited = mutableListOf<String>()
        val addedFeeds = mutableListOf<String>()
        val source = settingsCommandSource(
            groups = groups,
            onJumpToGroup = {},
            onGenerate = {},
            onBack = {},
            currentThemeId = EDITION_THEME_SYSTEM,
            onSelectTheme = {},
            sources = targets,
            onGoToSource = { visited += it.key },
            onAddFeed = { addedFeeds += it },
        )

        // Matching by host or "go to <host>" yields "Go to: {source}".
        val bbcRows = commandRowsFor(source, "bbc")
        assertEquals(listOf("Go to: feeds.bbci.co.uk"), bbcRows.map { it.label })
        bbcRows.single().run()
        assertEquals(listOf("feed-0"), visited)

        val goToCal = commandRowsFor(source, "go to dav")
        assertEquals(listOf("Sources", "Go to: dav.example"), goToCal.map { it.label })
        goToCal.last().run()
        assertEquals(listOf("feed-0", "caldav"), visited)

        // At most three "Go to: {source}" rows are returned.
        val wireRows = commandRowsFor(source, "example").filter { it.label.startsWith("Go to: ") }
        assertEquals(
            listOf(
                "Go to: dev-wire.example",
                "Go to: metro-wire.example",
                "Go to: city-wire.example",
            ),
            wireRows.map { it.label },
        )

        // A query with a dot and no space offers "Add a feed: “…”" with curly quotes.
        val addRows = commandRowsFor(source, "  news.ycombinator.com/rss  ")
        assertEquals(listOf("Add a feed: “news.ycombinator.com/rss”"), addRows.map { it.label })
        addRows.single().run()
        assertEquals(listOf("news.ycombinator.com/rss"), addedFeeds)

        // Queries with spaces or no dot never offer "Add a feed: “…”".
        assertTrue(commandRowsFor(source, "news.ycombinator.com rss").none { it.label.startsWith("Add a feed:") })
        assertTrue(commandRowsFor(source, "bbc").none { it.label.startsWith("Add a feed:") })
        assertTrue(commandRowsFor(source, ".").none { it.label.startsWith("Add a feed:") })
    }

    @Test
    fun undoShortcutIsBoundOnlyWhileUndoNoticeIsActive() {
        val groups = listOf(SettingsGroupId.Server, SettingsGroupId.Sources)
        val withoutUndo = settingsKeyBindings(groups, {}, {}, {}, onUndo = null)
        assertNull(resolveKeyBinding(withoutUndo, press(Key.Z, 'z', ctrl = true), textFieldFocused = false))

        var undone = 0
        val withUndo = settingsKeyBindings(groups, {}, {}, {}, onUndo = { undone++ })
        resolveKeyBinding(withUndo, press(Key.Z, 'z', ctrl = true), textFieldFocused = true)?.run?.invoke()
        assertEquals(1, undone)
    }

    @Test
    fun sourcesCopyHelpersMatchSpecFourTwoOne() {
        assertEquals("Removed dev-wire.example.", removedSourceMessage("dev-wire.example"))
        assertEquals("New. It joins the next edition.", sourceRowMeta("https://example.com/rss", isNew = true))
        assertEquals("https://example.com/rss", sourceRowMeta("https://example.com/rss", isNew = false))
    }

    @Test
    fun interestSummaryChipsMarksOwnTopicsAndDayLinesOnGlideAndSupportsOverflowAndEmpty() {
        assertEquals(emptyList(), interestSummaryChips(emptyList()))
        assertEquals(
            "Interests: No topics yet",
            chipSummaryDescription("Interests", emptyList(), "No topics yet"),
        )

        val topics = listOf(
            "Technology",
            "Finance",
            "Rust",
            "Dentist at three",
            "Science",
            "Sports",
            "Culture",
            "School pickup",
        )
        val chips = interestSummaryChips(topics)
        assertEquals(
            listOf(
                "Technology" to false,
                "Finance" to false,
                "Rust" to true,
                "Dentist at three" to true,
                "Science" to false,
                "Sports" to false,
                "Culture" to false,
                "School pickup" to true,
            ),
            chips,
        )
        assertEquals(6, chipSummaryVisible(chips, 6).size)
        assertEquals(2, chipSummaryOverflow(chips.size, 6))
        assertEquals(
            "Interests: Technology, Finance, Rust, Dentist at three, Science, Sports, Culture, School pickup",
            chipSummaryDescription("Interests", chips.map { it.first }, "No topics yet"),
        )
    }
}
