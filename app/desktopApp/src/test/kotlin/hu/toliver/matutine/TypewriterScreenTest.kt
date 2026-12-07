package hu.toliver.matutine

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.EditionEvent
import hu.toliver.matutine.edition.EditionRole
import hu.toliver.matutine.edition.EditionStory
import hu.toliver.matutine.edition.EditionTask
import hu.toliver.matutine.edition.EditionTranscript
import hu.toliver.matutine.edition.StoryRank
import hu.toliver.matutine.edition.TypewriterPane
import hu.toliver.matutine.edition.analyzeTypewriterLines
import hu.toliver.matutine.edition.typewriterVisualTransformation
import hu.toliver.matutine.ui.theme.FrostDark
import hu.toliver.matutine.ui.theme.FrostLight
import hu.toliver.matutine.ui.theme.LocalReducedMotion
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.ThemeMode
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.rememberMatutineType
import kotlin.coroutines.CoroutineContext
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Delay
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.Runnable

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class TypewriterScreenTest {

    private val testEdition = Edition(
        id = "morning-2026-12-04",
        revision = 1,
        dayKey = "2026-12-04",
        role = EditionRole.morning,
        mastheadName = "Matutine",
        dateLine = "Friday, 4 December 2026",
        isSample = true,
        briefing = "Central banks held rates steady this morning while shipping lanes reopened across the northern harbor after two days of fog.",
        stories = listOf(
            EditionStory(
                headline = "Central banks signal a longer pause on rates across major economies",
                sourceName = "Sample Wire",
                deck = "Officials pointed to steadier inflation and calmer energy markets.",
                sourceUrl = "https://example.com/sample/lead",
                rank = StoryRank.lead,
            ),
            EditionStory(
                headline = "Tech firms outline cautious hiring plans",
                sourceName = "Tech Daily",
                deck = "Budgets stay focused on core infrastructure.",
                sourceUrl = "https://example.com/sample/two",
                rank = StoryRank.secondary,
            ),
            EditionStory(
                headline = "City museum opens winter photography wing",
                sourceName = "Metro Arts",
                deck = "",
                sourceUrl = "https://example.com/sample/three",
                rank = StoryRank.secondary,
            ),
            EditionStory(
                headline = "Local transit adds early tram service",
                sourceName = "City Desk",
                deck = "",
                sourceUrl = "",
                rank = StoryRank.note,
            ),
        ),
        events = listOf(
            EditionEvent("Standup", "09:00"),
        ),
        tasks = listOf(
            EditionTask("Buy milk", completed = false),
            EditionTask("Send report", completed = true),
        ),
    )

    @Test
    fun styledBasicTextFieldPreservesLineCountsOffsetsArrowKeysHitTestingAndSelectionOnDesktop() {
        val transcript = EditionTranscript.render(testEdition)
        val ranks = testEdition.stories.map { it.rank }

        var plainLayout: TextLayoutResult? = null
        var styledLayout: TextLayoutResult? = null
        var tfv by mutableStateOf(TextFieldValue(transcript, TextRange(4))) // "Matu|tine"
        val focusRequester = FocusRequester()

        // First measure line count with no soft wraps at wide width to ensure zero phantom lines.
        val wideScene = ImageComposeScene(width = 2400, height = 1600, density = Density(1f))
        try {
            wideScene.setContent {
                MatutineTheme(ThemeMode.Light) {
                    val compactType = rememberMatutineType(WidthClass.Compact)
                    val colors = MatutineTheme.colors
                    Box(modifier = Modifier.width(2200.dp)) {
                        BasicTextField(
                            value = transcript,
                            onValueChange = {},
                            textStyle = compactType.reading.copy(color = colors.ink),
                            onTextLayout = { plainLayout = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            wideScene.render(0L)
            val expectedUnwrappedLines = assertNotNull(plainLayout).lineCount

            wideScene.setContent {
                MatutineTheme(ThemeMode.Light) {
                    val compactType = rememberMatutineType(WidthClass.Compact)
                    val colors = MatutineTheme.colors
                    val vt = typewriterVisualTransformation(ranks, compactType, colors)
                    Box(modifier = Modifier.width(2200.dp)) {
                        BasicTextField(
                            value = tfv,
                            onValueChange = { tfv = it },
                            textStyle = compactType.reading.copy(
                                color = colors.ink,
                                lineHeight = TextUnit.Unspecified,
                            ),
                            cursorBrush = SolidColor(colors.sig),
                            visualTransformation = vt,
                            onTextLayout = { styledLayout = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            wideScene.render(0L)
            val unwrappedStyled = assertNotNull(styledLayout)
            assertEquals(
                expectedUnwrappedLines,
                unwrappedStyled.lineCount,
                "SpanStyle-only VisualTransformation must produce zero phantom lines",
            )
        } finally {
            wideScene.close()
        }

        val scene = ImageComposeScene(width = 900, height = 1600, density = Density(1f))
        try {
            // Mount at actual 664dp Wide editor width so headlines and briefing wrap realistically.
            scene.setContent {
                MatutineTheme(ThemeMode.Light) {
                    val compactType = rememberMatutineType(WidthClass.Compact)
                    val colors = MatutineTheme.colors
                    val vt = typewriterVisualTransformation(ranks, compactType, colors)
                    Box(modifier = Modifier.width(664.dp)) {
                        BasicTextField(
                            value = tfv,
                            onValueChange = { tfv = it },
                            textStyle = compactType.reading.copy(
                                color = colors.ink,
                                lineHeight = TextUnit.Unspecified,
                            ),
                            cursorBrush = SolidColor(colors.sig),
                            visualTransformation = vt,
                            onTextLayout = { styledLayout = it },
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        )
                    }
                }
            }
            scene.render(0L)
            focusRequester.requestFocus()
            scene.render(16_000_000L)
            val layout = assertNotNull(styledLayout)

            // Verify natural per-role line heights descend strictly by role size.
            val nameHeight = layout.getLineBottom(0) - layout.getLineTop(0)
            val dateHeight = layout.getLineBottom(1) - layout.getLineTop(1)
            val leadLine = layout.getLineForOffset(transcript.indexOf("Central banks signal"))
            val secondaryLine = layout.getLineForOffset(transcript.indexOf("Tech firms outline"))
            val noteLine = layout.getLineForOffset(transcript.indexOf("Local transit adds"))
            val leadHeight = layout.getLineBottom(leadLine) - layout.getLineTop(leadLine)
            val secondaryHeight = layout.getLineBottom(secondaryLine) - layout.getLineTop(secondaryLine)
            val noteHeight = layout.getLineBottom(noteLine) - layout.getLineTop(noteLine)
            assertTrue(nameHeight > leadHeight, "44sp name ($nameHeight) > 34sp lead ($leadHeight)")
            assertTrue(leadHeight > secondaryHeight, "34sp lead ($leadHeight) > 23sp secondary ($secondaryHeight)")
            assertTrue(secondaryHeight > noteHeight, "23sp secondary ($secondaryHeight) > 19sp note ($noteHeight)")
            assertTrue(noteHeight > dateHeight, "19sp note ($noteHeight) > 14sp meta ($dateHeight)")

            // Verify every offset cursor rect sits within its visual line bounds.
            for (offset in 0..transcript.length) {
                val rect = layout.getCursorRect(offset)
                val line = layout.getLineForOffset(offset)
                assertTrue(rect.height > 0f)
                assertTrue(rect.top >= layout.getLineTop(line) - 1f)
                assertTrue(rect.bottom <= layout.getLineBottom(line) + 1f)
            }

            // Verify Down x5 and Up x5 walk lines 0..5..0 cleanly and preserve column x (offset 4).
            val downLines = mutableListOf(layout.getLineForOffset(tfv.selection.start))
            for (step in 1..5) {
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyUp))
                scene.render((20L + step * 20L) * 1_000_000L)
                downLines += layout.getLineForOffset(tfv.selection.start)
            }
            assertEquals(listOf(0, 1, 2, 3, 4, 5), downLines)

            val upLines = mutableListOf<Int>()
            for (step in 1..5) {
                scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyUp))
                scene.render((200L + step * 20L) * 1_000_000L)
                upLines += layout.getLineForOffset(tfv.selection.start)
            }
            assertEquals(listOf(4, 3, 2, 1, 0), upLines)
            assertEquals(4, tfv.selection.start)

            // Verify click hit-testing and multi-block selection geometry.
            val targetOffset = transcript.indexOf("Standup") + 3
            val charBox = layout.getBoundingBox(targetOffset)
            val clickPoint = Offset(charBox.left + 1f, charBox.center.y)
            scene.sendPointerEvent(PointerEventType.Press, clickPoint)
            scene.sendPointerEvent(PointerEventType.Release, clickPoint)
            scene.render(400_000_000L)
            assertEquals(targetOffset, tfv.selection.start)

            val selectionBounds = layout.getPathForRange(0, transcript.indexOf("Sample Wire") + 5).getBounds()
            assertTrue(selectionBounds.height > 200f && selectionBounds.width > 200f)

            // Verify rankLabels align with wrapped headline visual lines.
            val doc = analyzeTypewriterLines(transcript, ranks)
            val rankLabels = doc.rankLabels(layout)
            assertEquals(
                listOf("Lead", "Secondary", "Secondary", "Note"),
                rankLabels.map { it.text },
            )
            assertEquals(layout.getLineTop(leadLine), rankLabels[0].topPx)
            assertEquals(layout.getLineTop(secondaryLine), rankLabels[1].topPx)
            assertEquals(layout.getLineTop(noteLine), rankLabels[3].topPx)
        } finally {
            scene.close()
        }
    }

    @Test
    fun typewriterScreenDrawsGlideWashGlidesBetweenBlocksRendersGutterAndSavesIdenticalBytes() {
        val initialText = EditionTranscript.render(testEdition)
        val ranks = testEdition.stories.map { it.rank }
        var draft by mutableStateOf(initialText)
        val savedPayloads = mutableListOf<String>()
        var reducedMotion by mutableStateOf(false)
        var themeMode by mutableStateOf(ThemeMode.Light)

        val scene = ImageComposeScene(width = 1280, height = 1000, density = Density(1f))
        var clockMs = 0L
        fun advanceFrames(steps: Int, stepMs: Long = 16L): ImageBitmap {
            var last: ImageBitmap? = null
            repeat(steps) {
                clockMs += stepMs
                last = scene.render(clockMs * 1_000_000L).toComposeImageBitmap()
            }
            return assertNotNull(last)
        }

        try {
            scene.setContent {
                MatutineTheme(themeMode) {
                    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
                        TypewriterScreen(
                            TypewriterPane(
                                text = draft,
                                saved = false,
                                error = null,
                                ranks = ranks,
                                onTextChange = { draft = it },
                                onPause = { savedPayloads += it },
                                onDiscard = { draft = initialText },
                                onEscape = {},
                            ),
                        )
                    }
                }
            }

            // Step frames so widthClass settles, focus lands on BasicTextField, and 150ms fade-in completes.
            val imgLight = advanceFrames(steps = 20, stepMs = 16L)
            val headerWashBounds = findColorBounds(imgLight, FrostLight.glide)
            assertNotNull(headerWashBounds, "Expected FrostLight.glide wash behind focused header block")
            assertTrue(
                headerWashBounds.second - headerWashBounds.first > 80,
                "Header wash height should cover header block plus bleed: $headerWashBounds",
            )

            // Move caret down 4 lines (rendering 1ms between presses so BasicTextField recomposes each step)
            // into Briefing block: alpha stays > 0 across the 1ms blank-line pass, so wash glides over 340ms!
            repeat(4) {
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyUp))
                advanceFrames(steps = 1, stepMs = 2L)
            }
            // Sample mid-flight (~110ms into 340ms glide) and after completion (~420ms).
            val imgMidGlide = advanceFrames(steps = 6, stepMs = 18L)
            val midBounds = assertNotNull(findColorBounds(imgMidGlide, FrostLight.glide))
            val imgEndGlide = advanceFrames(steps = 20, stepMs = 20L)
            val endBounds = assertNotNull(findColorBounds(imgEndGlide, FrostLight.glide))
            assertTrue(
                midBounds.first > headerWashBounds.first && midBounds.first < endBounds.first,
                "Wash top must glide smoothly from ${headerWashBounds.first} through ${midBounds.first} to ${endBounds.first}",
            )

            // Switch to Dark theme and verify FrostDark.glide renders without stale theme colours.
            themeMode = ThemeMode.Dark
            val imgDark = advanceFrames(steps = 15, stepMs = 20L)
            assertNotNull(
                findColorBounds(imgDark, FrostDark.glide),
                "Expected FrostDark.glide wash in Dark theme",
            )

            // Move caret up 1 line onto the blank line between Header and Briefing -> wash fades out completely.
            scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyUp))
            val imgOnBlank = advanceFrames(steps = 15, stepMs = 20L)
            assertEquals(
                null,
                findColorBounds(imgOnBlank, FrostDark.glide),
                "Glide wash must hide when caret sits on a blank line",
            )

            // Under LocalReducedMotion = true, moving back down into Briefing snaps immediately!
            reducedMotion = true
            scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyUp))
            val imgSnap = advanceFrames(steps = 3, stepMs = 5L)
            assertNotNull(
                findColorBounds(imgSnap, FrostDark.glide),
                "Under LocalReducedMotion, GlideHighlight must snap immediately",
            )

            // Type characters, Enter and Backspace into TypewriterScreen AND into a plain BasicTextField,
            // then save via Ctrl+S and verify the saved text is byte-for-byte identical to the plain field!
            val awtTarget = java.awt.Canvas()
            fun typedKey(ch: Char): KeyEvent = KeyEvent(
                key = Key.Unknown,
                type = KeyEventType.Unknown,
                codePoint = ch.code,
                nativeEvent = java.awt.event.KeyEvent(
                    awtTarget,
                    java.awt.event.KeyEvent.KEY_TYPED,
                    0L,
                    0,
                    java.awt.event.KeyEvent.VK_UNDEFINED,
                    ch,
                ),
            )

            val editEvents = listOf(
                typedKey('X'),
                typedKey('y'),
                KeyEvent(key = Key.Backspace, type = KeyEventType.KeyDown),
                KeyEvent(key = Key.Backspace, type = KeyEventType.KeyUp),
                KeyEvent(key = Key.Enter, type = KeyEventType.KeyDown),
                KeyEvent(key = Key.Enter, type = KeyEventType.KeyUp),
                KeyEvent(key = Key.Backspace, type = KeyEventType.KeyDown),
                KeyEvent(key = Key.Backspace, type = KeyEventType.KeyUp),
            )
            editEvents.forEach { ev ->
                scene.sendKeyEvent(ev)
                advanceFrames(steps = 1, stepMs = 10L)
            }
            assertTrue(draft.contains("XWelcome"), "Expected 'X' inserted at start of Welcome, got: ${draft.take(80)}")

            // Apply the exact same initial caret movement + edit events to a plain unstyled BasicTextField.
            var plainDraft by mutableStateOf(initialText)
            val plainFocus = FocusRequester()
            val plainScene = ImageComposeScene(width = 1280, height = 1000, density = Density(1f))
            try {
                plainScene.setContent {
                    BasicTextField(
                        value = plainDraft,
                        onValueChange = { plainDraft = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(plainFocus),
                    )
                }
                plainScene.render(0L)
                plainFocus.requestFocus()
                plainScene.render(16_000_000L)
                // 4 Down, 1 Up, 1 Down = net 4 Down to start of Briefing, then same editEvents:
                repeat(4) {
                    plainScene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyDown))
                    plainScene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyUp))
                    plainScene.render((20L + it * 5L) * 1_000_000L)
                }
                editEvents.forEachIndexed { idx, ev ->
                    plainScene.sendKeyEvent(ev)
                    plainScene.render((100L + idx * 5L) * 1_000_000L)
                }
            } finally {
                plainScene.close()
            }
            assertEquals(plainDraft, draft, "Styled typewriter text must match plain BasicTextField byte-for-byte")

            val countBeforeCtrlS = savedPayloads.size
            scene.sendKeyEvent(KeyEvent(key = Key.S, type = KeyEventType.KeyDown, isCtrlPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.S, type = KeyEventType.KeyUp, isCtrlPressed = true))
            advanceFrames(steps = 2, stepMs = 16L)
            assertEquals(countBeforeCtrlS + 1, savedPayloads.size)
            assertTrue(savedPayloads.all { it == plainDraft })

            // External discard resets editor text back to initialText, and empty text clears wash.
            draft = initialText
            advanceFrames(steps = 3, stepMs = 16L)
            draft = ""
            val imgEmpty = advanceFrames(steps = 15, stepMs = 20L)
            assertEquals(
                null,
                findColorBounds(imgEmpty, FrostDark.glide),
                "Empty editor must show no glide wash",
            )
        } finally {
            scene.close()
        }
    }

    @Test
    fun altArrowsSwapStoriesPreserveCaretGlideBothBlocksOver340msAndSnapUnderReducedMotion() {
        // Construct Story 0 (Lead) and Story 1 (Secondary) with non-overlapping horizontal ink
        // markers on their 17sp deck lines (whose font size stays 17sp across all story ranks!),
        // placed well to the right of short headlines/tasks so each x-band isolates one story!
        val deck0Marker = " ".repeat(28) + "WWWWWWWW"
        val deck1Marker = " ".repeat(54) + "WWWWWWWW"
        val glideEdition = Edition(
            id = "morning-2026-12-04",
            revision = 1,
            dayKey = "2026-12-04",
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Friday, 4 December 2026",
            isSample = false,
            briefing = "Short.",
            stories = listOf(
                EditionStory(
                    headline = "Lead",
                    sourceName = "Alpha",
                    deck = deck0Marker,
                    sourceUrl = "https://a.example",
                    rank = StoryRank.lead,
                ),
                EditionStory(
                    headline = "Second",
                    sourceName = "Beta",
                    deck = deck1Marker,
                    sourceUrl = "https://b.example",
                    rank = StoryRank.secondary,
                ),
                EditionStory(
                    headline = "Third",
                    sourceName = "Gamma",
                    deck = "",
                    sourceUrl = "",
                    rank = StoryRank.note,
                ),
            ),
            events = listOf(EditionEvent("Standup", "09:00")),
            tasks = listOf(EditionTask("Task one", completed = false)),
        )
        val initialText = EditionTranscript.render(glideEdition)
        val ranks = listOf(StoryRank.lead, StoryRank.secondary, StoryRank.note)
        var draft by mutableStateOf(initialText)
        val savedPayloads = mutableListOf<String>()
        var reducedMotion by mutableStateOf(false)

        val dispatcher = VirtualDelayDispatcher()
        val scene = ImageComposeScene(
            width = 1280,
            height = 1000,
            density = Density(1f),
            coroutineContext = dispatcher,
        )
        var clockMs = 0L
        fun advanceFrames(steps: Int, stepMs: Long = 16L): ImageBitmap {
            var last: ImageBitmap? = null
            repeat(steps) {
                clockMs += stepMs
                dispatcher.advanceBy(stepMs)
                last = scene.render(clockMs * 1_000_000L).toComposeImageBitmap()
                dispatcher.drain()
            }
            return assertNotNull(last)
        }
        val awtTarget = java.awt.Canvas()
        fun typedKey(ch: Char): KeyEvent = KeyEvent(
            key = Key.Unknown,
            type = KeyEventType.Unknown,
            codePoint = ch.code,
            nativeEvent = java.awt.event.KeyEvent(
                awtTarget,
                java.awt.event.KeyEvent.KEY_TYPED,
                0L,
                0,
                java.awt.event.KeyEvent.VK_UNDEFINED,
                ch,
            ),
        )

        try {
            scene.setContent {
                MatutineTheme(ThemeMode.Light) {
                    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
                        TypewriterScreen(
                            TypewriterPane(
                                text = draft,
                                saved = false,
                                error = null,
                                ranks = ranks,
                                onTextChange = { draft = it },
                                onPause = { savedPayloads += it },
                                onDiscard = { draft = initialText },
                                onEscape = {},
                            ),
                        )
                    }
                }
            }

            // Settle initial render & focus.
            advanceFrames(steps = 20, stepMs = 16L)

            // Caret starts at offset 0 (in Header): Alt+Down and Alt+Up must do NOTHING.
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyUp, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionUp, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionUp, type = KeyEventType.KeyUp, isAltPressed = true))
            advanceFrames(steps = 70, stepMs = 16L) // > 1100ms
            assertEquals(initialText, draft, "Alt+Arrow in Header must not modify text")
            assertEquals(0, savedPayloads.size, "No-op Alt+Arrow must not schedule pause save")

            // Navigate down into Story 0's source line ("Alpha"):
            // 0: Matutine, 1: Friday, 2: blank, 3: Briefing, 4: Short., 5: blank, 6: Lead, 7: Alpha
            repeat(7) {
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyUp))
                advanceFrames(steps = 1, stepMs = 5L)
            }
            // Move right 2 chars to sit at "Al|pha".
            repeat(2) {
                scene.sendKeyEvent(KeyEvent(Key.DirectionRight, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionRight, KeyEventType.KeyUp))
                advanceFrames(steps = 1, stepMs = 5L)
            }
            val imgBeforeSwap = advanceFrames(steps = 25, stepMs = 18L)

            // Boundary no-op: Story 0 is the first story, so Alt+Up must do nothing and keep caret put!
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionUp, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionUp, type = KeyEventType.KeyUp, isAltPressed = true))
            advanceFrames(steps = 70, stepMs = 16L) // > 1100ms
            assertEquals(initialText, draft, "Alt+Up at first story must be a no-op")
            assertEquals(0, savedPayloads.size, "No-op Alt+Up at first story must not trigger pause save")

            // Locate horizontal x-bands of deck0Marker and deck1Marker inside the editor column (x = 320..820).
            val story0XRange = findInkXCluster(imgBeforeSwap, FrostLight.ink, yRange = 240..380, minX = 320, maxX = 820)
            val story1XRange = findInkXCluster(imgBeforeSwap, FrostLight.ink, yRange = 380..540, minX = story0XRange.last + 20, maxX = 820)
            val story0YBefore = assertNotNull(
                findColorCenterY(imgBeforeSwap, FrostLight.ink, xRange = story0XRange, yRange = 200..650),
                "Expected Story 0 deck marker ink in x=$story0XRange",
            )
            val story1YBefore = assertNotNull(
                findColorCenterY(imgBeforeSwap, FrostLight.ink, xRange = story1XRange, yRange = 200..650),
                "Expected Story 1 deck marker ink in x=$story1XRange",
            )
            val washBefore = assertNotNull(findColorBounds(imgBeforeSwap, FrostLight.glide))
            assertTrue(story0YBefore < story1YBefore, "Before swap Story 0 ($story0YBefore) must sit above Story 1 ($story1YBefore)")

            // Press Alt+Down to swap Story 0 and Story 1!
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyUp, isAltPressed = true))

            // Sample mid-flight at ~90ms and ~170ms (within the 340ms MatutineMotion.glide animation).
            val imgEarlyMid = advanceFrames(steps = 5, stepMs = 18L) // +90ms
            val imgHalfMid = advanceFrames(steps = 5, stepMs = 16L) // +170ms total

            // Let 340ms glide finish (~458ms total), BEFORE the 1000ms pause save fires.
            val imgSettled = advanceFrames(steps = 16, stepMs = 18L) // +458ms total
            assertEquals(0, savedPayloads.size, "Pause save must wait for full 1000ms debounce")

            val story0YAfter = assertNotNull(
                findColorCenterY(imgSettled, FrostLight.ink, xRange = story0XRange, yRange = 200..680),
            )
            val story1YAfter = assertNotNull(
                findColorCenterY(imgSettled, FrostLight.ink, xRange = story1XRange, yRange = 200..680),
            )
            val washAfter = assertNotNull(findColorBounds(imgSettled, FrostLight.glide))
            assertTrue(story1YAfter < story0YAfter, "After swap Story 1 ($story1YAfter) must sit above Story 0 ($story0YAfter)")

            // Verify BOTH Story 0 and Story 1 were mid-flight during the 340ms glide!
            val story0YEarly = assertNotNull(
                findColorCenterY(imgEarlyMid, FrostLight.ink, xRange = story0XRange, yRange = 200..680),
            )
            val story1YEarly = assertNotNull(
                findColorCenterY(imgEarlyMid, FrostLight.ink, xRange = story1XRange, yRange = 200..680),
            )
            val story0YHalf = assertNotNull(
                findColorCenterY(imgHalfMid, FrostLight.ink, xRange = story0XRange, yRange = 200..680),
            )
            val story1YHalf = assertNotNull(
                findColorCenterY(imgHalfMid, FrostLight.ink, xRange = story1XRange, yRange = 200..680),
            )
            val washHalf = assertNotNull(findColorBounds(imgHalfMid, FrostLight.glide))

            assertTrue(
                story0YBefore < story0YEarly && story0YEarly < story0YHalf && story0YHalf < story0YAfter,
                "Moved Story 0 must glide downward smoothly: before=$story0YBefore -> 90ms=$story0YEarly -> 170ms=$story0YHalf -> settled=$story0YAfter",
            )
            assertTrue(
                story1YBefore > story1YEarly && story1YEarly > story1YHalf && story1YHalf > story1YAfter,
                "Counterpart Story 1 must glide upward smoothly: before=$story1YBefore -> 90ms=$story1YEarly -> 170ms=$story1YHalf -> settled=$story1YAfter",
            )
            assertTrue(
                washHalf.first > washBefore.first && washHalf.first < washAfter.first,
                "GlideHighlight wash must glide alongside moved story: before=${washBefore.first} -> 170ms=${washHalf.first} -> settled=${washAfter.first}",
            )

            // Advance past 1000ms total since the move -> 1s pause save fires automatically!
            advanceFrames(steps = 38, stepMs = 16L) // +608ms -> >1060ms since move
            assertEquals(1, savedPayloads.size, "1s pause auto-save must run after a story move")
            val swappedOnceText = draft
            assertEquals(swappedOnceText, savedPayloads.single())

            // Verify caret stayed at exact relative offset ("Al|pha") inside moved Story 0
            // by typing '!' right now without moving the caret!
            scene.sendKeyEvent(typedKey('!'))
            advanceFrames(steps = 2, stepMs = 16L)
            assertTrue(
                draft.contains("Al!pha"),
                "Caret must remain at exact relative offset inside moved story, got:\n$draft",
            )
            scene.sendKeyEvent(KeyEvent(Key.Backspace, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(Key.Backspace, KeyEventType.KeyUp))
            advanceFrames(steps = 2, stepMs = 16L)

            // Move Story 0 down one more time into last story (slot 2), then verify Alt+Down at last story is a no-op.
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyUp, isAltPressed = true))
            advanceFrames(steps = 70, stepMs = 16L) // settles + saves
            val atBottomText = draft
            val savesAtBottom = savedPayloads.size
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyUp, isAltPressed = true))
            advanceFrames(steps = 70, stepMs = 16L)
            assertEquals(atBottomText, draft, "Alt+Down at last story must be a no-op")
            assertEquals(savesAtBottom, savedPayloads.size, "No-op Alt+Down at last story must not save")

            // Move back up to slot 1 so Story 0 and Story 1 are adjacent again, then test LocalReducedMotion = true!
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionUp, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionUp, type = KeyEventType.KeyUp, isAltPressed = true))
            advanceFrames(steps = 30, stepMs = 18L)

            reducedMotion = true
            advanceFrames(steps = 2, stepMs = 10L)
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionUp, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionUp, type = KeyEventType.KeyUp, isAltPressed = true))
            val imgReducedSnap = advanceFrames(steps = 2, stepMs = 5L) // Only 10ms elapsed!
            val story0YSnap = assertNotNull(
                findColorCenterY(imgReducedSnap, FrostLight.ink, xRange = story0XRange, yRange = 200..680),
            )
            val story1YSnap = assertNotNull(
                findColorCenterY(imgReducedSnap, FrostLight.ink, xRange = story1XRange, yRange = 200..680),
            )
            assertEquals(initialText, draft)
            assertTrue(
                abs(story0YSnap - story0YBefore) <= 2f && abs(story1YSnap - story1YBefore) <= 2f,
                "Under LocalReducedMotion, both swapped blocks must snap immediately (got $story0YSnap vs $story0YBefore, $story1YSnap vs $story1YBefore)",
            )
        } finally {
            scene.close()
        }
    }

    @Test
    fun ctrlZAndCtrlShiftZUndoAndRedoTypingMovesAndDiscardsAcross200StepsAndAutoSave() {
        val initialText = EditionTranscript.render(testEdition.copy(isSample = false))
        val ranks = testEdition.stories.map { it.rank }
        var draft by mutableStateOf(initialText)
        val savedPayloads = mutableListOf<String>()
        var discardClicks = 0

        val dispatcher = VirtualDelayDispatcher()
        val scene = ImageComposeScene(
            width = 1280,
            height = 1000,
            density = Density(1f),
            coroutineContext = dispatcher,
        )
        var clockMs = 0L
        fun advanceFrames(steps: Int, stepMs: Long = 16L) {
            repeat(steps) {
                clockMs += stepMs
                dispatcher.advanceBy(stepMs)
                scene.render(clockMs * 1_000_000L)
                dispatcher.drain()
            }
        }
        val awtTarget = java.awt.Canvas()
        fun typedKey(ch: Char): KeyEvent = KeyEvent(
            key = Key.Unknown,
            type = KeyEventType.Unknown,
            codePoint = ch.code,
            nativeEvent = java.awt.event.KeyEvent(
                awtTarget,
                java.awt.event.KeyEvent.KEY_TYPED,
                0L,
                0,
                java.awt.event.KeyEvent.VK_UNDEFINED,
                ch,
            ),
        )
        fun sendCtrlZ(shift: Boolean = false) {
            scene.sendKeyEvent(
                KeyEvent(
                    key = Key.Z,
                    type = KeyEventType.KeyDown,
                    isCtrlPressed = true,
                    isShiftPressed = shift,
                ),
            )
            scene.sendKeyEvent(
                KeyEvent(
                    key = Key.Z,
                    type = KeyEventType.KeyUp,
                    isCtrlPressed = true,
                    isShiftPressed = shift,
                ),
            )
        }

        try {
            scene.setContent {
                MatutineTheme(ThemeMode.Light) {
                    CompositionLocalProvider(LocalReducedMotion provides true) {
                        TypewriterScreen(
                            TypewriterPane(
                                text = draft,
                                saved = false,
                                error = null,
                                ranks = ranks,
                                onTextChange = { draft = it },
                                onPause = { savedPayloads += it },
                                onDiscard = {
                                    discardClicks += 1
                                    draft = initialText
                                },
                                onEscape = {},
                            ),
                        )
                    }
                }
            }
            advanceFrames(steps = 10, stepMs = 16L)

            // 1. Move caret down 7 visual lines (past 2-line wrapped briefing + blank line) into Lead story headline.
            repeat(7) {
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyUp))
                advanceFrames(steps = 1, stepMs = 5L)
            }

            // 2. Type "BREAKING: " (coalesces into 1 typing undo step).
            for (ch in "BREAKING: ") {
                scene.sendKeyEvent(typedKey(ch))
                advanceFrames(steps = 1, stepMs = 5L)
            }
            val afterTyping = draft
            assertTrue(
                afterTyping.contains("BREAKING: Central banks signal"),
                "Expected BREAKING: at Lead headline, got:\n${afterTyping.take(320)}",
            )

            // 3. Alt+Down to move the edited Lead story down to slot 1 (1 move undo step).
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyDown, isAltPressed = true))
            scene.sendKeyEvent(KeyEvent(key = Key.DirectionDown, type = KeyEventType.KeyUp, isAltPressed = true))
            advanceFrames(steps = 2, stepMs = 16L)
            val afterMove = draft
            assertTrue(afterMove.indexOf("Tech firms outline") < afterMove.indexOf("BREAKING: Central banks signal"))

            // 4. Click the actual "Discard changes" SecondaryButton in the top-right AppBar!
            val discardClick = Offset(1040f, 32f)
            scene.sendPointerEvent(PointerEventType.Press, discardClick)
            scene.sendPointerEvent(PointerEventType.Release, discardClick)
            advanceFrames(steps = 3, stepMs = 16L)
            assertEquals(1, discardClicks, "Expected real click on AppBar Discard changes button")
            assertEquals(initialText, draft, "Discard changes must revert draft to initialText")

            // 5. Ctrl+Z #1 MUST undo the discard (even after clicking AppBar button!) AND trigger 1s pause save!
            val savesBeforeUndo = savedPayloads.size
            sendCtrlZ(shift = false)
            advanceFrames(steps = 2, stepMs = 16L)
            assertEquals(afterMove, draft, "First Ctrl+Z must undo Discard changes")
            advanceFrames(steps = 70, stepMs = 16L) // > 1100ms
            assertEquals(savesBeforeUndo + 1, savedPayloads.size, "Undo must schedule 1s pause auto-save")
            assertEquals(afterMove, savedPayloads.last())

            // Also verify an external pane.text revert (e.g. command/parent discard) is recorded & undoable:
            draft = initialText
            advanceFrames(steps = 3, stepMs = 16L)
            assertEquals(initialText, draft)
            sendCtrlZ(shift = false)
            advanceFrames(steps = 2, stepMs = 16L)
            assertEquals(afterMove, draft, "Ctrl+Z must also undo external pane.text discard")

            // 6. Ctrl+Z #2 undoes the Alt+Down story move -> back to afterTyping.
            sendCtrlZ(shift = false)
            advanceFrames(steps = 2, stepMs = 16L)
            assertEquals(afterTyping, draft, "Second Ctrl+Z must undo story move")

            // 7. Ctrl+Z #3 undoes the typed "BREAKING: " -> back to initialText.
            sendCtrlZ(shift = false)
            advanceFrames(steps = 2, stepMs = 16L)
            assertEquals(initialText, draft, "Third Ctrl+Z must undo typing")

            // Extra Ctrl+Z when stack is empty must be a no-op (never invoking BasicTextField's internal undo).
            sendCtrlZ(shift = false)
            advanceFrames(steps = 2, stepMs = 10L)
            assertEquals(initialText, draft)

            // 8. Ctrl+Shift+Z x3 redoes typing -> move -> discard, and triggers 1s pause save!
            sendCtrlZ(shift = true)
            advanceFrames(steps = 2, stepMs = 16L)
            assertEquals(afterTyping, draft, "First Ctrl+Shift+Z must redo typing")

            sendCtrlZ(shift = true)
            advanceFrames(steps = 2, stepMs = 16L)
            assertEquals(afterMove, draft, "Second Ctrl+Shift+Z must redo story move")

            val savesBeforeRedo = savedPayloads.size
            sendCtrlZ(shift = true)
            advanceFrames(steps = 2, stepMs = 16L)
            assertEquals(initialText, draft, "Third Ctrl+Shift+Z must redo discard")
            advanceFrames(steps = 70, stepMs = 16L) // > 1100ms
            assertEquals(savesBeforeRedo + 1, savedPayloads.size, "Redo must schedule 1s pause auto-save")
            assertEquals(initialText, savedPayloads.last())

            // 9. Verify 200-step undo cap through real Ctrl+Z presses across 205 Alt-arrow story moves:
            for (step in 1..25) {
                scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyUp))
                advanceFrames(steps = 1, stepMs = 2L)
            }
            repeat(7) {
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyUp))
                advanceFrames(steps = 1, stepMs = 5L)
            }
            val moveStates = mutableListOf(draft)
            for (i in 1..205) {
                val key = if (i % 2 == 1) Key.DirectionDown else Key.DirectionUp
                scene.sendKeyEvent(KeyEvent(key = key, type = KeyEventType.KeyDown, isAltPressed = true))
                scene.sendKeyEvent(KeyEvent(key = key, type = KeyEventType.KeyUp, isAltPressed = true))
                advanceFrames(steps = 1, stepMs = 5L)
                moveStates += draft
            }
            assertTrue(moveStates[1] != moveStates[0], "Story moves must alternate state")
            assertEquals(moveStates[1], draft) // 205 is odd -> swapped state

            // Undo 200 times: goes from moveStates[205] back to moveStates[5] (5 is odd -> swapped state!).
            // If history were unbounded (>=201), a 201st undo would flip to moveStates[4] (even -> initialText)!
            repeat(200) {
                sendCtrlZ(shift = false)
                advanceFrames(steps = 1, stepMs = 2L)
            }
            assertEquals(moveStates[5], draft, "After 200 undos from step 205, state must equal step 5")

            // 201st Ctrl+Z must do NOTHING because history is capped at 200 steps!
            sendCtrlZ(shift = false)
            advanceFrames(steps = 2, stepMs = 10L)
            assertEquals(moveStates[5], draft, "201st Ctrl+Z must not exceed 200-step undo history")
        } finally {
            scene.close()
        }
    }

    @Test
    fun discardChangesAfterAutoSaveShowsSavedIndicatorForSyncAndAsyncSavesAndShowsErrorOnFailure() {
        val initialText = EditionTranscript.render(testEdition)
        val ranks = testEdition.stories.map { it.rank }
        var draft by mutableStateOf(initialText)
        var saved by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        var discardMode by mutableStateOf("syncSuccess")
        var discardCalls = 0

        val awtTarget = java.awt.Canvas()
        fun typedKey(ch: Char): KeyEvent = KeyEvent(
            key = Key.Unknown,
            type = KeyEventType.Unknown,
            codePoint = ch.code,
            nativeEvent = java.awt.event.KeyEvent(
                awtTarget,
                java.awt.event.KeyEvent.KEY_TYPED,
                0L,
                0,
                java.awt.event.KeyEvent.VK_UNDEFINED,
                ch,
            ),
        )

        val dispatcher = VirtualDelayDispatcher()
        val scene = ImageComposeScene(
            width = 1280,
            height = 1000,
            density = Density(1f),
            coroutineContext = dispatcher,
        )
        var clockMs = 0L
        fun advanceFrames(steps: Int, stepMs: Long = 16L): ImageBitmap {
            var last: org.jetbrains.skia.Image? = null
            repeat(steps) {
                clockMs += stepMs
                dispatcher.advanceBy(stepMs)
                last = scene.render(clockMs * 1_000_000L)
                dispatcher.drain()
            }
            return assertNotNull(last).toComposeImageBitmap()
        }

        val barCenterX = 430..800
        val barCenterY = 8..56
        val discardClick = Offset(1040f, 32f)

        try {
            scene.setContent {
                MatutineTheme(ThemeMode.Light) {
                    CompositionLocalProvider(LocalReducedMotion provides true) {
                        TypewriterScreen(
                            TypewriterPane(
                                text = draft,
                                saved = saved,
                                error = error,
                                ranks = ranks,
                                canDiscard = draft != initialText,
                                onTextChange = {
                                    saved = false
                                    error = null
                                    draft = it
                                },
                                onPause = {
                                    saved = false
                                    error = null
                                    saved = true
                                },
                                onDiscard = {
                                    discardCalls += 1
                                    saved = false
                                    error = null
                                    draft = initialText
                                    when (discardMode) {
                                        "syncSuccess" -> saved = true
                                        "asyncInFlight" -> Unit
                                        "syncFailure" -> error = EditionTranscript.SAVE_FAILED
                                    }
                                },
                                onEscape = {},
                            ),
                        )
                    }
                }
            }

            // 1. Initial state: no "Saved." and no error in the AppBar center slot.
            val imgInitial = advanceFrames(steps = 10, stepMs = 16L)
            assertEquals(0, countCoolInkPixels(imgInitial, barCenterX, barCenterY))
            assertEquals(0, countSignalPixels(imgInitial, barCenterX, barCenterY))

            // 2. Type an edit and advance >1000ms so auto-save sets `saved = true` and shows "Saved.".
            scene.sendKeyEvent(typedKey('!'))
            advanceFrames(steps = 2, stepMs = 16L)
            assertTrue(draft != initialText)
            val imgAfterAutoSave = advanceFrames(steps = 70, stepMs = 16L) // >1100ms
            assertTrue(saved)
            val autoSaveInk = countCoolInkPixels(imgAfterAutoSave, barCenterX, barCenterY)
            assertTrue(
                autoSaveInk > 20 && countSignalPixels(imgAfterAutoSave, barCenterX, barCenterY) == 0,
                "Expected 'Saved.' cool ink pixels in AppBar center after auto-save, got coolInk=$autoSaveInk",
            )

            // 3. Advance >2200ms so "Saved." fades out completely while `saved` stays `true`.
            val imgFaded = advanceFrames(steps = 150, stepMs = 16L) // +2400ms
            assertTrue(saved, "pane.saved remains true after Saved. banner expires")
            assertEquals(
                0,
                countCoolInkPixels(imgFaded, barCenterX, barCenterY),
                "Saved. banner must expire after 2.2s",
            )

            // 4. Click "Discard changes" with synchronous save (`saved = false` -> `saved = true` in same frame):
            //    `pane.saved` coalesces as `true -> true`, and "Saved." MUST appear!
            discardMode = "syncSuccess"
            scene.sendPointerEvent(PointerEventType.Press, discardClick)
            scene.sendPointerEvent(PointerEventType.Release, discardClick)
            val imgAfterSyncDiscard = advanceFrames(steps = 5, stepMs = 16L)
            assertEquals(1, discardCalls)
            assertEquals(initialText, draft)
            assertTrue(saved)
            val syncDiscardInk = countCoolInkPixels(imgAfterSyncDiscard, barCenterX, barCenterY)
            assertTrue(
                syncDiscardInk > 20 && countSignalPixels(imgAfterSyncDiscard, barCenterX, barCenterY) == 0,
                "Expected 'Saved.' to appear when Discard changes saves synchronously after faded auto-save, got coolInk=$syncDiscardInk",
            )

            // 5. While "Saved." is STILL visible (~1440ms into 2200ms), edit + auto-save + click "Discard changes"
            //    synchronously: "Saved." must remain visible and reset its 2.2s timer!
            advanceFrames(steps = 150, stepMs = 16L) // let previous banner expire cleanly
            scene.sendKeyEvent(typedKey('?'))
            advanceFrames(steps = 70, stepMs = 16L) // auto-save fires; "Saved." visible near start of 2.2s window
            advanceFrames(steps = 90, stepMs = 16L) // +1440ms into 2200ms (still visible, ~760ms left)
            scene.sendPointerEvent(PointerEventType.Press, discardClick)
            scene.sendPointerEvent(PointerEventType.Release, discardClick)
            val imgWhileShownDiscard = advanceFrames(steps = 5, stepMs = 16L)
            assertEquals(2, discardCalls)
            assertTrue(
                countCoolInkPixels(imgWhileShownDiscard, barCenterX, barCenterY) > 20,
                "Expected 'Saved.' to stay visible immediately after synchronous Discard changes",
            )
            // Advance +1200ms (past the old ~760ms deadline, still within the new 2200ms window): must STILL be shown!
            val imgResetTimer = advanceFrames(steps = 75, stepMs = 16L) // +1200ms
            assertTrue(
                countCoolInkPixels(imgResetTimer, barCenterX, barCenterY) > 20,
                "Discard changes save must reset the 2.2s Saved. timer",
            )
            // Advance another +1200ms (>2400ms since discard): now faded.
            val imgExpiredAgain = advanceFrames(steps = 80, stepMs = 16L)
            assertEquals(0, countCoolInkPixels(imgExpiredAgain, barCenterX, barCenterY))

            // 6. Asynchronous Discard save: "Saved." must NOT appear while in flight (`saved == false`),
            //    and MUST appear once `saved = true` arrives!
            scene.sendKeyEvent(typedKey('~'))
            advanceFrames(steps = 70, stepMs = 16L) // auto-save
            advanceFrames(steps = 150, stepMs = 16L) // fade out (`saved == true`)
            discardMode = "asyncInFlight"
            scene.sendPointerEvent(PointerEventType.Press, discardClick)
            scene.sendPointerEvent(PointerEventType.Release, discardClick)
            val imgInFlight = advanceFrames(steps = 20, stepMs = 16L) // +320ms in flight
            assertEquals(3, discardCalls)
            assertEquals(
                0,
                countCoolInkPixels(imgInFlight, barCenterX, barCenterY),
                "Saved. must NOT appear while async discard save is still in flight",
            )
            saved = true
            val imgAsyncCompleted = advanceFrames(steps = 5, stepMs = 16L)
            assertTrue(
                countCoolInkPixels(imgAsyncCompleted, barCenterX, barCenterY) > 20,
                "Saved. must appear once async discard save completes",
            )
            advanceFrames(steps = 150, stepMs = 16L) // fade out

            // 7. Failed Discard save (`saved = false`, `error = SAVE_FAILED`): error shows in `sig`, NOT "Saved."!
            scene.sendKeyEvent(typedKey('#'))
            advanceFrames(steps = 70, stepMs = 16L) // auto-save
            advanceFrames(steps = 150, stepMs = 16L) // fade out (`saved == true`)
            discardMode = "syncFailure"
            scene.sendPointerEvent(PointerEventType.Press, discardClick)
            scene.sendPointerEvent(PointerEventType.Release, discardClick)
            val imgFailed = advanceFrames(steps = 5, stepMs = 16L)
            assertEquals(4, discardCalls)
            val failedSig = countSignalPixels(imgFailed, barCenterX, barCenterY)
            assertTrue(
                failedSig > 20,
                "Failed discard save must show signal-colored error status in AppBar, got sig=$failedSig",
            )
        } finally {
            scene.close()
        }

        // 8. Medium width (760dp): verify synchronous Discard after faded auto-save shows "Saved." in pinned strip!
        draft = initialText
        saved = false
        error = null
        discardMode = "syncSuccess"
        val mediumDispatcher = VirtualDelayDispatcher()
        val mediumScene = ImageComposeScene(
            width = 760,
            height = 800,
            density = Density(1f),
            coroutineContext = mediumDispatcher,
        )
        var mediumClockMs = 0L
        fun advanceMedium(steps: Int, stepMs: Long = 16L): ImageBitmap {
            var last: org.jetbrains.skia.Image? = null
            repeat(steps) {
                mediumClockMs += stepMs
                mediumDispatcher.advanceBy(stepMs)
                last = mediumScene.render(mediumClockMs * 1_000_000L)
                mediumDispatcher.drain()
            }
            return assertNotNull(last).toComposeImageBitmap()
        }
        try {
            mediumScene.setContent {
                MatutineTheme(ThemeMode.Light) {
                    CompositionLocalProvider(LocalReducedMotion provides true) {
                        TypewriterScreen(
                            TypewriterPane(
                                text = draft,
                                saved = saved,
                                error = error,
                                ranks = ranks,
                                canDiscard = draft != initialText,
                                onTextChange = {
                                    saved = false
                                    draft = it
                                },
                                onPause = {
                                    saved = false
                                    saved = true
                                },
                                onDiscard = {
                                    saved = false
                                    draft = initialText
                                    saved = true
                                },
                                onEscape = {},
                            ),
                        )
                    }
                }
            }
            advanceMedium(steps = 10, stepMs = 16L)
            mediumScene.sendKeyEvent(typedKey('!'))
            val imgMediumAutoSaved = advanceMedium(steps = 70, stepMs = 16L) // auto-save
            // x = 40..140 sits inside the 112dp rank gutter (40..152), which has zero Header glyphs when unmounted
            // and holds the start-aligned "✓ Saved." strip when mounted below the 56dp AppBar.
            val mediumStripX = 40..140
            val mediumStripY = 58..92
            assertTrue(countCoolInkPixels(imgMediumAutoSaved, mediumStripX, mediumStripY) > 20)
            val imgMediumFaded = advanceMedium(steps = 150, stepMs = 16L) // fade out
            assertEquals(0, countCoolInkPixels(imgMediumFaded, mediumStripX, mediumStripY))

            val mediumDiscardClick = Offset(560f, 28f)
            mediumScene.sendPointerEvent(PointerEventType.Press, mediumDiscardClick)
            mediumScene.sendPointerEvent(PointerEventType.Release, mediumDiscardClick)
            val imgMediumDiscarded = advanceMedium(steps = 5, stepMs = 16L)
            assertEquals(initialText, draft)
            val mediumInk = countCoolInkPixels(imgMediumDiscarded, mediumStripX, mediumStripY)
            assertTrue(
                mediumInk > 20 && countSignalPixels(imgMediumDiscarded, mediumStripX, mediumStripY) == 0,
                "Medium pinned status strip must show 'Saved.' on synchronous Discard changes after auto-save, got coolInk=$mediumInk",
            )
        } finally {
            mediumScene.close()
        }
    }

    /** Counts darkened cool (`ink` / `ink2`, never warm `sig`) glyph/icon pixels against `FrostLight.bg`. */
    private fun countCoolInkPixels(
        bitmap: ImageBitmap,
        xRange: IntRange,
        yRange: IntRange,
    ): Int {
        val map = bitmap.toPixelMap()
        var count = 0
        val clampedY = yRange.first.coerceAtLeast(0)..yRange.last.coerceAtMost(map.height - 1)
        val clampedX = xRange.first.coerceAtLeast(0)..xRange.last.coerceAtMost(map.width - 1)
        for (y in clampedY) {
            for (x in clampedX) {
                val c = map[x, y]
                if (c.blue < FrostLight.bg.blue - 0.15f && c.red <= c.blue + 0.02f) {
                    count++
                }
            }
        }
        return count
    }

    /** Counts warm vermilion (`FrostLight.sig`) icon/text pixels against `FrostLight.bg`. */
    private fun countSignalPixels(
        bitmap: ImageBitmap,
        xRange: IntRange,
        yRange: IntRange,
    ): Int {
        val map = bitmap.toPixelMap()
        var count = 0
        val clampedY = yRange.first.coerceAtLeast(0)..yRange.last.coerceAtMost(map.height - 1)
        val clampedX = xRange.first.coerceAtLeast(0)..xRange.last.coerceAtMost(map.width - 1)
        for (y in clampedY) {
            for (x in clampedX) {
                val c = map[x, y]
                if (c.red - c.blue > 0.20f) {
                    count++
                }
            }
        }
        return count
    }

    /** Finds the horizontal `(minX..maxX)` span of [target]-colored glyph pixels inside [yRange]. */
    private fun findInkXCluster(
        bitmap: ImageBitmap,
        target: Color,
        yRange: IntRange,
        minX: Int = 180,
        maxX: Int = 820,
    ): IntRange {
        val map = bitmap.toPixelMap()
        var firstX = Int.MAX_VALUE
        var lastX = Int.MIN_VALUE
        val clampedY = yRange.first.coerceAtLeast(0)..yRange.last.coerceAtMost(map.height - 1)
        val clampedX = minX.coerceAtLeast(0)..maxX.coerceAtMost(map.width - 1)
        for (y in clampedY) {
            for (x in clampedX) {
                val c = map[x, y]
                if (abs(c.red - target.red) < 0.08f &&
                    abs(c.green - target.green) < 0.08f &&
                    abs(c.blue - target.blue) < 0.08f
                ) {
                    if (x < firstX) firstX = x
                    if (x > lastX) lastX = x
                }
            }
        }
        assertTrue(firstX < lastX, "Expected ink cluster in y=$yRange, x=$clampedX")
        return (firstX - 4)..(lastX + 4)
    }

    /** Computes the average `y` of [target]-colored glyph pixels within [xRange] and [yRange]. */
    private fun findColorCenterY(
        bitmap: ImageBitmap,
        target: Color,
        xRange: IntRange,
        yRange: IntRange,
    ): Float? {
        val map = bitmap.toPixelMap()
        var sumY = 0.0
        var count = 0
        val clampedY = yRange.first.coerceAtLeast(0)..yRange.last.coerceAtMost(map.height - 1)
        val clampedX = xRange.first.coerceAtLeast(0)..xRange.last.coerceAtMost(map.width - 1)
        for (y in clampedY) {
            for (x in clampedX) {
                val c = map[x, y]
                if (abs(c.red - target.red) < 0.12f &&
                    abs(c.green - target.green) < 0.12f &&
                    abs(c.blue - target.blue) < 0.12f
                ) {
                    sumY += y
                    count++
                }
            }
        }
        return if (count >= 10) (sumY / count).toFloat() else null
    }

    /** Returns `(minY, maxY)` of pixels matching [target] within 1/255 channel rounding, or `null` if absent. */
    private fun findColorBounds(bitmap: ImageBitmap, target: Color): Pair<Int, Int>? {
        val map = bitmap.toPixelMap()
        var minY = Int.MAX_VALUE
        var maxY = Int.MIN_VALUE
        var count = 0
        for (y in 0 until map.height) {
            // Sample every 4th x pixel for speed across 1280x1000 frames.
            var x = 0
            while (x < map.width) {
                val c = map[x, y]
                if (abs(c.red - target.red) < 0.006f &&
                    abs(c.green - target.green) < 0.006f &&
                    abs(c.blue - target.blue) < 0.006f
                ) {
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    count++
                }
                x += 4
            }
        }
        return if (count >= 20) minY to maxY else null
    }
}

@OptIn(InternalCoroutinesApi::class, ExperimentalCoroutinesApi::class)
private class VirtualDelayDispatcher : CoroutineDispatcher(), Delay {
    private class TimedTask(
        val wakeAtMs: Long,
        val action: () -> Unit,
        var cancelled: Boolean = false,
    )

    private var nowMs: Long = 0L
    private val queue = ArrayDeque<Runnable>()
    private val delayed = mutableListOf<TimedTask>()

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        queue.addLast(block)
    }

    override fun scheduleResumeAfterDelay(
        timeMillis: Long,
        continuation: CancellableContinuation<Unit>,
    ) {
        val task = TimedTask(nowMs + timeMillis.coerceAtLeast(0L), {
            with(continuation) { resumeUndispatched(Unit) }
        })
        delayed += task
        continuation.invokeOnCancellation { task.cancelled = true }
    }

    override fun invokeOnTimeout(
        timeMillis: Long,
        block: Runnable,
        context: CoroutineContext,
    ): DisposableHandle {
        val task = TimedTask(nowMs + timeMillis.coerceAtLeast(0L), { block.run() })
        delayed += task
        return DisposableHandle { task.cancelled = true }
    }

    fun advanceBy(deltaMs: Long) {
        nowMs += deltaMs.coerceAtLeast(0L)
        drain()
    }

    fun drain() {
        while (true) {
            val due = delayed
                .filter { !it.cancelled && it.wakeAtMs <= nowMs }
                .sortedBy { it.wakeAtMs }
            delayed.removeAll { it.cancelled || it.wakeAtMs <= nowMs }
            due.forEach { it.action() }
            if (queue.isEmpty() && delayed.none { !it.cancelled && it.wakeAtMs <= nowMs }) break
            while (queue.isNotEmpty()) {
                queue.removeFirst().run()
            }
        }
    }
}
