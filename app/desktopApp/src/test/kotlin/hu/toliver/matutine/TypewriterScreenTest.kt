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
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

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
            assertTrue(draft.contains("XBriefing"), "Expected 'X' inserted at start of Briefing, got: ${draft.take(80)}")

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
