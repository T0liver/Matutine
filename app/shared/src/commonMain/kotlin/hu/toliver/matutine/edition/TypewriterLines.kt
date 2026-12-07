package hu.toliver.matutine.edition

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineType
import kotlin.time.TimeSource

/** Bleed of the typewriter's `glide` wash past the active block's bounds (spec section 4.4). */
val TypewriterGlideBleed: Dp = 22.dp

/** Maximum number of undo steps retained in the typewriter session (Story 4.3). */
const val TypewriterHistoryMaxSteps: Int = 200

/** Contiguous single-character typing window coalesced into one undo step. */
internal const val TypewriterTypingCoalesceMillis: Long = 800L

private const val SwapEdgeBandPadPx: Float = 16f

const val TYPEWRITER_RANK_LEAD: String = "Lead"
const val TYPEWRITER_RANK_SECONDARY: String = "Secondary"
const val TYPEWRITER_RANK_NOTE: String = "Note"

private val SectionHeaders = setOf(
    EditionTranscript.WELCOME,
    EditionTranscript.BRIEFING,
    EditionTranscript.CALENDAR,
    EditionTranscript.TASKS,
)

/** Margin label for [StoryRank] in the typewriter's 112dp rank gutter (spec section 4.4, 5.2). */
fun StoryRank.typewriterLabel(): String = when (this) {
    StoryRank.lead -> TYPEWRITER_RANK_LEAD
    StoryRank.secondary -> TYPEWRITER_RANK_SECONDARY
    StoryRank.note -> TYPEWRITER_RANK_NOTE
}

/**
 * Resolves the rank slot for the story at [storyIndex]. Uses [ranks] in order when provided (falling
 * back to [StoryRank.note] for added stories beyond the slot list), or source-order defaults
 * (`lead`, `secondary`, `note`) when [ranks] is empty.
 */
fun typewriterStoryRank(storyIndex: Int, ranks: List<StoryRank>): StoryRank =
    if (ranks.isEmpty()) {
        when (storyIndex) {
            0 -> StoryRank.lead
            1 -> StoryRank.secondary
            else -> StoryRank.note
        }
    } else {
        ranks.getOrElse(storyIndex) { StoryRank.note }
    }

enum class TypewriterBlockKind {
    Header,
    Welcome,
    Briefing,
    Story,
    Calendar,
    Tasks,
}

sealed interface TypewriterLineRole {
    data object Blank : TypewriterLineRole
    data object EditionName : TypewriterLineRole
    data object Date : TypewriterLineRole
    data object SampleStamp : TypewriterLineRole
    data object Section : TypewriterLineRole
    data object WelcomeSubheading : TypewriterLineRole
    data object WelcomeBody : TypewriterLineRole
    data object Briefing : TypewriterLineRole
    data class StoryHeadline(val rank: StoryRank) : TypewriterLineRole
    data object StorySource : TypewriterLineRole
    data object StoryDeck : TypewriterLineRole
    data object StoryLink : TypewriterLineRole
    data object EventTitle : TypewriterLineRole
    data object EventTime : TypewriterLineRole
    data class Task(val done: Boolean, val markerEndOffset: Int) : TypewriterLineRole
}

data class TypewriterLine(
    val lineIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val delimEndOffset: Int,
    val role: TypewriterLineRole,
    val blockIndex: Int?,
)

data class TypewriterBlock(
    val blockIndex: Int,
    val kind: TypewriterBlockKind,
    val firstLineIndex: Int,
    val lastLineIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val storyIndex: Int? = null,
    val rank: StoryRank? = null,
    val headlineLineIndex: Int? = null,
    val headlineStartOffset: Int? = null,
)

data class TypewriterRankLabel(
    val storyIndex: Int,
    val rank: StoryRank,
    val text: String,
    val topPx: Float,
)

enum class StoryMoveDirection(val step: Int) {
    Up(-1),
    Down(1),
}

data class StoryMoveResult(
    val text: String,
    val selection: TextRange,
    val movedFromStoryIndex: Int,
    val movedToStoryIndex: Int,
)

/**
 * Partition of `BasicTextField`'s vertical coordinate space during a 340ms story-swap glide:
 * `(-inf, cut0)` stationary above, `[cut0, cut1)` upper swapped story translated by [upperDeltaY],
 * `[cut1, cut2)` stationary middle (empty when stories are adjacent), `[cut2, cut3)` lower swapped
 * story translated by [lowerDeltaY], and `[cut3, +inf)` stationary below.
 */
data class TypewriterSwapBands(
    val cut0: Float,
    val cut1: Float,
    val cut2: Float,
    val cut3: Float,
    val upperDeltaY: Float,
    val lowerDeltaY: Float,
    val movedIsUpper: Boolean,
)

data class TypewriterHistoryEntry(
    val text: String,
    val selection: TextRange,
) {
    fun clampedSelection(): TextRange = TextRange(
        start = selection.start.coerceIn(0, text.length),
        end = selection.end.coerceIn(0, text.length),
    )
}

/**
 * Bounded undo/redo stack for the typewriter (Story 4.3). Coalesces contiguous single-character
 * typing within [coalesceWindowMillis] while keeping every story move, newline/block edit and
 * discard as an atomic undo step, capped at [maxSteps].
 */
class TypewriterHistory(
    val maxSteps: Int = TypewriterHistoryMaxSteps,
    private val coalesceWindowMillis: Long = TypewriterTypingCoalesceMillis,
    private val clockMillis: () -> Long = defaultMonotonicClockMillis(),
) {
    private enum class CoalesceKind { None, Insert, Delete }

    private val undoEntries = ArrayDeque<TypewriterHistoryEntry>()
    private val redoEntries = ArrayDeque<TypewriterHistoryEntry>()
    private var coalesceKind: CoalesceKind = CoalesceKind.None
    private var lastTypingMillis: Long = 0L
    private var lastExpectedCaret: Int = -1

    val undoCount: Int get() = undoEntries.size
    val redoCount: Int get() = redoEntries.size
    val canUndo: Boolean get() = undoEntries.isNotEmpty()
    val canRedo: Boolean get() = redoEntries.isNotEmpty()

    /** Resets typing coalescing when the caret or selection moves without changing text. */
    fun onSelectionChanged() {
        coalesceKind = CoalesceKind.None
        lastExpectedCaret = -1
    }

    /** Records an interactive text edit from `BasicTextField`, coalescing contiguous character runs. */
    fun recordTyping(
        previousText: String,
        previousSelection: TextRange,
        newText: String,
        newSelection: TextRange,
    ) {
        if (newText == previousText) return
        redoEntries.clear()
        val now = clockMillis()
        val detectedKind = classifySingleCharEdit(
            previousText = previousText,
            previousSelection = previousSelection,
            newText = newText,
            newSelection = newSelection,
        )
        val canCoalesce = undoEntries.isNotEmpty() &&
            detectedKind != CoalesceKind.None &&
            detectedKind == coalesceKind &&
            previousSelection.collapsed &&
            previousSelection.end == lastExpectedCaret &&
            now >= lastTypingMillis &&
            (now - lastTypingMillis) <= coalesceWindowMillis

        if (!canCoalesce) {
            pushUndo(TypewriterHistoryEntry(previousText, previousSelection))
        }
        if (detectedKind != CoalesceKind.None && newSelection.collapsed) {
            coalesceKind = detectedKind
            lastTypingMillis = now
            lastExpectedCaret = newSelection.end
        } else {
            onSelectionChanged()
        }
    }

    /** Records an atomic step (Alt-arrow story move or Discard changes) without coalescing. */
    fun recordDiscreteChange(
        previousText: String,
        previousSelection: TextRange,
    ) {
        redoEntries.clear()
        onSelectionChanged()
        pushUndo(TypewriterHistoryEntry(previousText, previousSelection))
    }

    /** Pops the latest undo step and records the current state for [redo], or returns `null`. */
    fun undo(
        currentText: String,
        currentSelection: TextRange,
    ): TypewriterHistoryEntry? {
        if (undoEntries.isEmpty()) return null
        onSelectionChanged()
        val target = undoEntries.removeLast()
        redoEntries.addLast(TypewriterHistoryEntry(currentText, currentSelection))
        return TypewriterHistoryEntry(target.text, target.clampedSelection())
    }

    /** Pops the latest redo step and records the current state for [undo], or returns `null`. */
    fun redo(
        currentText: String,
        currentSelection: TextRange,
    ): TypewriterHistoryEntry? {
        if (redoEntries.isEmpty()) return null
        onSelectionChanged()
        val target = redoEntries.removeLast()
        pushUndo(TypewriterHistoryEntry(currentText, currentSelection))
        return TypewriterHistoryEntry(target.text, target.clampedSelection())
    }

    private fun pushUndo(entry: TypewriterHistoryEntry) {
        if (maxSteps <= 0) return
        undoEntries.addLast(entry)
        while (undoEntries.size > maxSteps) {
            undoEntries.removeFirst()
        }
    }

    private fun classifySingleCharEdit(
        previousText: String,
        previousSelection: TextRange,
        newText: String,
        newSelection: TextRange,
    ): CoalesceKind {
        if (!previousSelection.collapsed || !newSelection.collapsed) return CoalesceKind.None
        if (newText.length == previousText.length + 1) {
            val pos = previousSelection.end
            if (pos in 0..previousText.length && newSelection.end == pos + 1) {
                val ch = newText[pos]
                if (ch != '\n' && ch != '\r' &&
                    previousText.regionMatches(0, newText, 0, pos) &&
                    previousText.regionMatches(pos, newText, pos + 1, previousText.length - pos)
                ) {
                    return CoalesceKind.Insert
                }
            }
        } else if (newText.length == previousText.length - 1) {
            val pos = newSelection.end
            if (pos in 0..newText.length &&
                (pos == previousSelection.end - 1 || pos == previousSelection.end)
            ) {
                val ch = previousText[pos]
                if (ch != '\n' && ch != '\r' &&
                    previousText.regionMatches(0, newText, 0, pos) &&
                    previousText.regionMatches(pos + 1, newText, pos, newText.length - pos)
                ) {
                    return CoalesceKind.Delete
                }
            }
        }
        return CoalesceKind.None
    }
}

private fun defaultMonotonicClockMillis(): () -> Long {
    val mark = TimeSource.Monotonic.markNow()
    return { mark.elapsedNow().inWholeMilliseconds }
}

data class TypewriterDocument(
    val text: String,
    val lines: List<TypewriterLine>,
    val blocks: List<TypewriterBlock>,
) {
    /** Line containing character [offset] (clamped to `0..text.length`). */
    fun lineAtOffset(offset: Int): TypewriterLine? {
        if (lines.isEmpty()) return null
        val clamped = offset.coerceIn(0, text.length)
        for (i in 0 until lines.lastIndex) {
            val line = lines[i]
            if (clamped < line.delimEndOffset) return line
        }
        return lines.last()
    }

    /** Block holding [offset], or `null` when the text is blank or the caret sits on a blank line. */
    fun blockAtOffset(offset: Int): TypewriterBlock? {
        if (text.isBlank()) return null
        val blockIdx = lineAtOffset(offset)?.blockIndex ?: return null
        return blocks.getOrNull(blockIdx)
    }

    /**
     * Swaps the story block holding `selection.end` with the adjacent story in [direction],
     * preserving exact relative offsets inside the moved block and leaving every delimiter and
     * non-story block untouched. Returns `null` outside story blocks or at the first/last story.
     */
    fun moveStory(
        selection: TextRange,
        direction: StoryMoveDirection,
    ): StoryMoveResult? {
        val movedBlock = blockAtOffset(selection.end) ?: return null
        if (movedBlock.kind != TypewriterBlockKind.Story) return null
        val stories = blocks.filter { it.kind == TypewriterBlockKind.Story }
        val fromIdx = movedBlock.storyIndex ?: return null
        val toIdx = fromIdx + direction.step
        if (toIdx !in stories.indices) return null
        val otherBlock = stories[toIdx]

        val upper = if (direction.step < 0) otherBlock else movedBlock
        val lower = if (direction.step < 0) movedBlock else otherBlock

        val prefix = text.substring(0, upper.startOffset)
        val upperText = text.substring(upper.startOffset, upper.endOffset)
        val middle = text.substring(upper.endOffset, lower.startOffset)
        val lowerText = text.substring(lower.startOffset, lower.endOffset)
        val suffix = text.substring(lower.endOffset, text.length)

        val swappedText = buildString(text.length) {
            append(prefix)
            append(lowerText)
            append(middle)
            append(upperText)
            append(suffix)
        }

        val newMovedStart = if (direction.step < 0) {
            upper.startOffset
        } else {
            upper.startOffset + lowerText.length + middle.length
        }
        val movedLength = movedBlock.endOffset - movedBlock.startOffset
        val relEnd = (selection.end - movedBlock.startOffset).coerceIn(0, movedLength)
        val newEnd = newMovedStart + relEnd
        val newStart = if (selection.start in movedBlock.startOffset..movedBlock.endOffset) {
            newMovedStart + (selection.start - movedBlock.startOffset)
        } else {
            newEnd
        }
        return StoryMoveResult(
            text = swappedText,
            selection = TextRange(newStart, newEnd),
            movedFromStoryIndex = fromIdx,
            movedToStoryIndex = toIdx,
        )
    }

    /**
     * Visual top `y` of the story at [storyIndex] in [layoutResult], accounting for any in-flight
     * [activeBands] displacement so rapid consecutive moves continue smoothly from mid-flight.
     */
    fun storyBlockTopPx(
        storyIndex: Int,
        layoutResult: TextLayoutResult?,
        activeBands: TypewriterSwapBands? = null,
    ): Float? {
        val result = layoutResult ?: return null
        if (result.lineCount == 0 || result.layoutInput.text.text != text) return null
        val block = blocks.firstOrNull {
            it.kind == TypewriterBlockKind.Story && it.storyIndex == storyIndex
        } ?: return null
        val rawTop = result.getLineTop(result.getLineForOffset(block.startOffset))
        val bands = activeBands ?: return rawTop
        return when {
            rawTop >= bands.cut0 && rawTop < bands.cut1 -> rawTop + bands.upperDeltaY
            rawTop >= bands.cut2 && rawTop < bands.cut3 -> rawTop + bands.lowerDeltaY
            else -> rawTop
        }
    }

    /**
     * Computes the vertical clip bands and animated displacements (`progress` from `1f` down to
     * `0f`) for the two swapped stories in post-swap [layoutResult].
     */
    fun swapBands(
        layoutResult: TextLayoutResult?,
        movedStoryIndex: Int,
        otherStoryIndex: Int,
        preMovedTopPx: Float,
        preOtherTopPx: Float,
        progress: Float,
    ): TypewriterSwapBands? {
        if (progress <= 0f) return null
        val result = layoutResult ?: return null
        if (result.lineCount == 0 || result.layoutInput.text.text != text) return null

        val movedBlock = blocks.firstOrNull {
            it.kind == TypewriterBlockKind.Story && it.storyIndex == movedStoryIndex
        } ?: return null
        val otherBlock = blocks.firstOrNull {
            it.kind == TypewriterBlockKind.Story && it.storyIndex == otherStoryIndex
        } ?: return null
        if (movedBlock.blockIndex == otherBlock.blockIndex) return null

        val movedIsUpper = movedBlock.blockIndex < otherBlock.blockIndex
        val upperBlock = if (movedIsUpper) movedBlock else otherBlock
        val lowerBlock = if (movedIsUpper) otherBlock else movedBlock

        val upperTop = result.getLineTop(result.getLineForOffset(upperBlock.startOffset))
        val upperBottom = result.getLineBottom(result.getLineForOffset(upperBlock.endOffset))
        val lowerTop = result.getLineTop(result.getLineForOffset(lowerBlock.startOffset))
        val lowerBottom = result.getLineBottom(result.getLineForOffset(lowerBlock.endOffset))

        val prevBlock = blocks.getOrNull(upperBlock.blockIndex - 1)
        val prevBottom = prevBlock?.let { result.getLineBottom(result.getLineForOffset(it.endOffset)) }
        val cut0 = if (prevBottom != null) (prevBottom + upperTop) * 0.5f else upperTop - SwapEdgeBandPadPx

        val cut1: Float
        val cut2: Float
        if (lowerBlock.blockIndex == upperBlock.blockIndex + 1) {
            val mid = (upperBottom + lowerTop) * 0.5f
            cut1 = mid
            cut2 = mid
        } else {
            val firstMid = blocks[upperBlock.blockIndex + 1]
            val lastMid = blocks[lowerBlock.blockIndex - 1]
            val firstMidTop = result.getLineTop(result.getLineForOffset(firstMid.startOffset))
            val lastMidBottom = result.getLineBottom(result.getLineForOffset(lastMid.endOffset))
            cut1 = (upperBottom + firstMidTop) * 0.5f
            cut2 = (lastMidBottom + lowerTop) * 0.5f
        }

        val nextBlock = blocks.getOrNull(lowerBlock.blockIndex + 1)
        val nextTop = nextBlock?.let { result.getLineTop(result.getLineForOffset(it.startOffset)) }
        val cut3 = if (nextTop != null) (lowerBottom + nextTop) * 0.5f else lowerBottom + SwapEdgeBandPadPx

        val movedNewTop = if (movedIsUpper) upperTop else lowerTop
        val otherNewTop = if (movedIsUpper) lowerTop else upperTop
        val movedDeltaY = (preMovedTopPx - movedNewTop) * progress
        val otherDeltaY = (preOtherTopPx - otherNewTop) * progress

        return TypewriterSwapBands(
            cut0 = cut0,
            cut1 = cut1,
            cut2 = cut2,
            cut3 = cut3,
            upperDeltaY = if (movedIsUpper) movedDeltaY else otherDeltaY,
            lowerDeltaY = if (movedIsUpper) otherDeltaY else movedDeltaY,
            movedIsUpper = movedIsUpper,
        )
    }

    /** Rank gutter entries positioned at each story headline's top `y` in [layoutResult]. */
    fun rankLabels(layoutResult: TextLayoutResult): List<TypewriterRankLabel> {
        if (layoutResult.lineCount == 0 || layoutResult.layoutInput.text.text != text) {
            return emptyList()
        }
        return blocks.mapNotNull { block ->
            val storyIdx = block.storyIndex ?: return@mapNotNull null
            val rank = block.rank ?: return@mapNotNull null
            val headlineOffset = block.headlineStartOffset ?: return@mapNotNull null
            val visualLine = layoutResult.getLineForOffset(headlineOffset)
            TypewriterRankLabel(
                storyIndex = storyIdx,
                rank = rank,
                text = rank.typewriterLabel(),
                topPx = layoutResult.getLineTop(visualLine),
            )
        }
    }

    /**
     * Bounds of the block holding [caretOffset] in the sheet's coordinate space, or `null` when
     * the editor is unfocused, the text is blank, or the caret sits on a blank line between blocks.
     */
    fun activeBlockRect(
        caretOffset: Int,
        editorFocused: Boolean,
        layoutResult: TextLayoutResult?,
        editorLeftPx: Float,
        editorWidthPx: Float,
    ): Rect? {
        if (!editorFocused || editorWidthPx <= 0f) return null
        val result = layoutResult ?: return null
        if (result.lineCount == 0 || result.layoutInput.text.text != text) return null
        val block = blockAtOffset(caretOffset) ?: return null
        val firstVisualLine = result.getLineForOffset(block.startOffset)
        val lastVisualLine = result.getLineForOffset(block.endOffset)
        return Rect(
            left = editorLeftPx,
            top = result.getLineTop(firstVisualLine),
            right = editorLeftPx + editorWidthPx,
            bottom = result.getLineBottom(lastVisualLine),
        )
    }
}

private data class RawLineSlice(
    val lineIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val delimEndOffset: Int,
    val rawText: String,
    val trimmed: String,
)

private enum class ParseSection {
    Welcome,
    Stories,
    Calendar,
    Tasks,
}

/**
 * Classifies every line and block of [text] using the exact block-splitting and section rules of
 * [EditionTranscript], assigning story headline ranks from [ranks] (or source-order defaults when
 * [ranks] is empty).
 */
fun analyzeTypewriterLines(
    text: String,
    ranks: List<StoryRank> = emptyList(),
): TypewriterDocument {
    val rawLines = scanRawLines(text)
    val roles = Array<TypewriterLineRole>(rawLines.size) { TypewriterLineRole.Blank }
    val lineBlockIndices = arrayOfNulls<Int>(rawLines.size)

    // Group non-blank lines into blocks, splitting before mid-block section headers just as
    // EditionTranscript.sectionBlocks does.
    val rawBlocks = mutableListOf<List<RawLineSlice>>()
    var current = mutableListOf<RawLineSlice>()
    fun flush() {
        if (current.isNotEmpty()) {
            rawBlocks += current
            current = mutableListOf()
        }
    }
    rawLines.forEach { slice ->
        if (slice.trimmed.isEmpty()) {
            flush()
        } else {
            if (current.isNotEmpty() && slice.trimmed in SectionHeaders) {
                flush()
            }
            current += slice
        }
    }
    flush()

    if (rawBlocks.isEmpty()) {
        val lines = rawLines.map { slice ->
            TypewriterLine(
                lineIndex = slice.lineIndex,
                startOffset = slice.startOffset,
                endOffset = slice.endOffset,
                delimEndOffset = slice.delimEndOffset,
                role = TypewriterLineRole.Blank,
                blockIndex = null,
            )
        }
        return TypewriterDocument(text = text, lines = lines, blocks = emptyList())
    }

    val blocks = mutableListOf<TypewriterBlock>()
    var rawBlockCursor = 0

    // First block is the masthead header unless it begins with a section header.
    var isSample = false
    if (rawBlocks.first().first().trimmed !in SectionHeaders) {
        val headerSlices = rawBlocks.first()
        val blockIdx = blocks.size
        var nonSampleSeen = 0
        headerSlices.forEach { slice ->
            lineBlockIndices[slice.lineIndex] = blockIdx
            roles[slice.lineIndex] = if (slice.trimmed == EditionTranscript.SAMPLE) {
                isSample = true
                TypewriterLineRole.SampleStamp
            } else if (nonSampleSeen++ == 0) {
                TypewriterLineRole.EditionName
            } else {
                TypewriterLineRole.Date
            }
        }
        blocks += TypewriterBlock(
            blockIndex = blockIdx,
            kind = TypewriterBlockKind.Header,
            firstLineIndex = headerSlices.first().lineIndex,
            lastLineIndex = headerSlices.last().lineIndex,
            startOffset = headerSlices.first().startOffset,
            endOffset = headerSlices.last().endOffset,
        )
        rawBlockCursor = 1
    }

    var section = if (isSample && hasBriefingHeader(rawBlocks, rawBlockCursor)) {
        ParseSection.Welcome
    } else {
        ParseSection.Stories
    }
    var storyCount = 0

    while (rawBlockCursor < rawBlocks.size) {
        val slices = rawBlocks[rawBlockCursor]
        rawBlockCursor += 1
        val blockIdx = blocks.size
        slices.forEach { lineBlockIndices[it.lineIndex] = blockIdx }

        val firstTrimmed = slices.first().trimmed
        when (firstTrimmed) {
            EditionTranscript.WELCOME -> {
                roles[slices.first().lineIndex] = TypewriterLineRole.Section
                assignWelcomeRoles(slices.drop(1), roles)
                section = ParseSection.Welcome
                blocks += TypewriterBlock(
                    blockIndex = blockIdx,
                    kind = TypewriterBlockKind.Welcome,
                    firstLineIndex = slices.first().lineIndex,
                    lastLineIndex = slices.last().lineIndex,
                    startOffset = slices.first().startOffset,
                    endOffset = slices.last().endOffset,
                )
            }
            EditionTranscript.BRIEFING -> {
                roles[slices.first().lineIndex] = TypewriterLineRole.Section
                slices.drop(1).forEach { slice ->
                    roles[slice.lineIndex] = TypewriterLineRole.Briefing
                }
                section = ParseSection.Stories
                blocks += TypewriterBlock(
                    blockIndex = blockIdx,
                    kind = TypewriterBlockKind.Briefing,
                    firstLineIndex = slices.first().lineIndex,
                    lastLineIndex = slices.last().lineIndex,
                    startOffset = slices.first().startOffset,
                    endOffset = slices.last().endOffset,
                )
            }
            EditionTranscript.CALENDAR -> {
                roles[slices.first().lineIndex] = TypewriterLineRole.Section
                assignEventRoles(slices.drop(1), roles)
                section = ParseSection.Calendar
                blocks += TypewriterBlock(
                    blockIndex = blockIdx,
                    kind = TypewriterBlockKind.Calendar,
                    firstLineIndex = slices.first().lineIndex,
                    lastLineIndex = slices.last().lineIndex,
                    startOffset = slices.first().startOffset,
                    endOffset = slices.last().endOffset,
                )
            }
            EditionTranscript.TASKS -> {
                roles[slices.first().lineIndex] = TypewriterLineRole.Section
                assignTaskRoles(slices.drop(1), roles)
                section = ParseSection.Tasks
                blocks += TypewriterBlock(
                    blockIndex = blockIdx,
                    kind = TypewriterBlockKind.Tasks,
                    firstLineIndex = slices.first().lineIndex,
                    lastLineIndex = slices.last().lineIndex,
                    startOffset = slices.first().startOffset,
                    endOffset = slices.last().endOffset,
                )
            }
            else -> when (section) {
                ParseSection.Welcome -> {
                    assignWelcomeRoles(slices, roles)
                    blocks += TypewriterBlock(
                        blockIndex = blockIdx,
                        kind = TypewriterBlockKind.Welcome,
                        firstLineIndex = slices.first().lineIndex,
                        lastLineIndex = slices.last().lineIndex,
                        startOffset = slices.first().startOffset,
                        endOffset = slices.last().endOffset,
                    )
                }
                ParseSection.Stories -> {
                    val currentStoryIdx = storyCount
                    storyCount += 1
                    val rank = typewriterStoryRank(currentStoryIdx, ranks)
                    val hasTrailingUrl = isStoryUrl(slices.last().trimmed)
                    val bodyCount = if (hasTrailingUrl) slices.size - 1 else slices.size
                    slices.forEachIndexed { idx, slice ->
                        roles[slice.lineIndex] = when {
                            hasTrailingUrl && idx == bodyCount -> TypewriterLineRole.StoryLink
                            idx == 0 -> TypewriterLineRole.StoryHeadline(rank)
                            idx == 1 -> TypewriterLineRole.StorySource
                            else -> TypewriterLineRole.StoryDeck
                        }
                    }
                    val headlineSlice = slices.first().takeIf { bodyCount > 0 }
                    blocks += TypewriterBlock(
                        blockIndex = blockIdx,
                        kind = TypewriterBlockKind.Story,
                        firstLineIndex = slices.first().lineIndex,
                        lastLineIndex = slices.last().lineIndex,
                        startOffset = slices.first().startOffset,
                        endOffset = slices.last().endOffset,
                        storyIndex = currentStoryIdx,
                        rank = rank,
                        headlineLineIndex = headlineSlice?.lineIndex,
                        headlineStartOffset = headlineSlice?.startOffset,
                    )
                }
                ParseSection.Calendar -> {
                    assignEventRoles(slices, roles)
                    blocks += TypewriterBlock(
                        blockIndex = blockIdx,
                        kind = TypewriterBlockKind.Calendar,
                        firstLineIndex = slices.first().lineIndex,
                        lastLineIndex = slices.last().lineIndex,
                        startOffset = slices.first().startOffset,
                        endOffset = slices.last().endOffset,
                    )
                }
                ParseSection.Tasks -> {
                    assignTaskRoles(slices, roles)
                    blocks += TypewriterBlock(
                        blockIndex = blockIdx,
                        kind = TypewriterBlockKind.Tasks,
                        firstLineIndex = slices.first().lineIndex,
                        lastLineIndex = slices.last().lineIndex,
                        startOffset = slices.first().startOffset,
                        endOffset = slices.last().endOffset,
                    )
                }
            }
        }
    }

    val lines = rawLines.map { slice ->
        TypewriterLine(
            lineIndex = slice.lineIndex,
            startOffset = slice.startOffset,
            endOffset = slice.endOffset,
            delimEndOffset = slice.delimEndOffset,
            role = roles[slice.lineIndex],
            blockIndex = lineBlockIndices[slice.lineIndex],
        )
    }
    return TypewriterDocument(text = text, lines = lines, blocks = blocks)
}

/**
 * Builds the styled [AnnotatedString] for [document] using per-line [SpanStyle]s only (no
 * `ParagraphStyle`), preserving exact character length and offsets for [OffsetMapping.Identity].
 */
fun buildTypewriterAnnotatedString(
    document: TypewriterDocument,
    type: MatutineType,
    colors: MatutineColors,
): AnnotatedString {
    val source = document.text
    if (source.isEmpty()) return AnnotatedString("")

    val builder = AnnotatedString.Builder(source)
    document.lines.forEach { line ->
        val start = line.startOffset
        val end = line.delimEndOffset
        if (end <= start) return@forEach

        when (val role = line.role) {
            TypewriterLineRole.Blank ->
                builder.addStyle(type.reading.spanWithColor(colors.ink), start, end)
            TypewriterLineRole.EditionName ->
                builder.addStyle(type.typewriterName.spanWithColor(colors.ink), start, end)
            TypewriterLineRole.Date ->
                builder.addStyle(type.meta.spanWithColor(colors.ink2), start, end)
            TypewriterLineRole.SampleStamp ->
                builder.addStyle(type.stamp.spanWithColor(colors.sig), start, end)
            TypewriterLineRole.Section ->
                builder.addStyle(type.section.spanWithColor(colors.ink), start, end)
            TypewriterLineRole.WelcomeSubheading ->
                builder.addStyle(type.sub.spanWithColor(colors.ink), start, end)
            TypewriterLineRole.WelcomeBody ->
                builder.addStyle(type.reading.spanWithColor(colors.ink), start, end)
            TypewriterLineRole.Briefing ->
                builder.addStyle(type.briefing.spanWithColor(colors.ink), start, end)
            is TypewriterLineRole.StoryHeadline -> {
                val headlineStyle = when (role.rank) {
                    StoryRank.lead -> type.lead
                    StoryRank.secondary -> type.secondary
                    StoryRank.note -> type.note
                }
                builder.addStyle(headlineStyle.spanWithColor(colors.ink), start, end)
            }
            TypewriterLineRole.StorySource,
            TypewriterLineRole.StoryLink ->
                builder.addStyle(type.meta.spanWithColor(colors.ink2), start, end)
            TypewriterLineRole.StoryDeck,
            TypewriterLineRole.EventTitle ->
                builder.addStyle(type.reading.spanWithColor(colors.ink), start, end)
            TypewriterLineRole.EventTime ->
                builder.addStyle(type.time.spanWithColor(colors.ink), start, end)
            is TypewriterLineRole.Task -> {
                val markerSpan = type.reading.spanWithColor(colors.ink2)
                if (role.done) {
                    builder.addStyle(markerSpan, start, end)
                } else {
                    val split = role.markerEndOffset.coerceIn(start, end)
                    if (split > start) {
                        builder.addStyle(markerSpan, start, split)
                    }
                    if (end > split) {
                        builder.addStyle(type.reading.spanWithColor(colors.ink), split, end)
                    }
                }
            }
        }
    }
    return builder.toAnnotatedString()
}

/**
 * [VisualTransformation] that styles each line of the typewriter transcript by its role while
 * keeping [OffsetMapping.Identity] so offsets, caret, selection and saved text never shift.
 */
fun typewriterVisualTransformation(
    ranks: List<StoryRank>,
    type: MatutineType,
    colors: MatutineColors,
): VisualTransformation = TypewriterVisualTransformation(
    ranks = ranks,
    type = type,
    colors = colors,
)

private data class TypewriterVisualTransformation(
    val ranks: List<StoryRank>,
    val type: MatutineType,
    val colors: MatutineColors,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val doc = analyzeTypewriterLines(text.text, ranks)
        return TransformedText(
            text = buildTypewriterAnnotatedString(doc, type, colors),
            offsetMapping = OffsetMapping.Identity,
        )
    }
}

private fun androidx.compose.ui.text.TextStyle.spanWithColor(
    color: androidx.compose.ui.graphics.Color,
): SpanStyle = toSpanStyle().copy(color = color)

private fun hasBriefingHeader(rawBlocks: List<List<RawLineSlice>>, fromIndex: Int): Boolean {
    for (i in fromIndex until rawBlocks.size) {
        if (rawBlocks[i].firstOrNull()?.trimmed == EditionTranscript.BRIEFING) return true
    }
    return false
}

private fun assignWelcomeRoles(
    slices: List<RawLineSlice>,
    roles: Array<TypewriterLineRole>,
) {
    slices.forEach { slice ->
        roles[slice.lineIndex] = when (slice.trimmed) {
            EditionTranscript.WELCOME_WHAT_TO_DO,
            EditionTranscript.WELCOME_WORTH_KNOWING,
            -> TypewriterLineRole.WelcomeSubheading
            else -> TypewriterLineRole.WelcomeBody
        }
    }
}

private fun assignEventRoles(
    slices: List<RawLineSlice>,
    roles: Array<TypewriterLineRole>,
) {
    slices.forEachIndexed { idx, slice ->
        roles[slice.lineIndex] = if (idx % 2 == 0) {
            TypewriterLineRole.EventTitle
        } else {
            TypewriterLineRole.EventTime
        }
    }
}

private fun assignTaskRoles(
    slices: List<RawLineSlice>,
    roles: Array<TypewriterLineRole>,
) {
    slices.forEach { slice ->
        roles[slice.lineIndex] = parseTaskRole(slice)
    }
}

private fun parseTaskRole(slice: RawLineSlice): TypewriterLineRole.Task {
    val raw = slice.rawText
    val leadTrim = raw.indexOfFirst { !it.isWhitespace() }
    if (leadTrim >= 0 && leadTrim + 3 <= raw.length && raw[leadTrim] == '[' && raw[leadTrim + 2] == ']') {
        val mark = raw[leadTrim + 1]
        if (mark == ' ' || mark == 'x' || mark == 'X') {
            return TypewriterLineRole.Task(
                done = mark == 'x' || mark == 'X',
                markerEndOffset = slice.startOffset + leadTrim + 3,
            )
        }
    }
    return TypewriterLineRole.Task(done = false, markerEndOffset = slice.startOffset)
}

private fun isStoryUrl(trimmedLine: String): Boolean =
    trimmedLine.startsWith("https://") || trimmedLine.startsWith("http://")

private fun scanRawLines(text: String): List<RawLineSlice> {
    val result = mutableListOf<RawLineSlice>()
    var lineIndex = 0
    var lineStart = 0
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        if (ch == '\r' || ch == '\n') {
            val lineEnd = i
            val delimEnd = if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i + 2 else i + 1
            val raw = text.substring(lineStart, lineEnd)
            result += RawLineSlice(
                lineIndex = lineIndex,
                startOffset = lineStart,
                endOffset = lineEnd,
                delimEndOffset = delimEnd,
                rawText = raw,
                trimmed = raw.trim(),
            )
            lineIndex += 1
            lineStart = delimEnd
            i = delimEnd
        } else {
            i += 1
        }
    }
    val tail = text.substring(lineStart, text.length)
    result += RawLineSlice(
        lineIndex = lineIndex,
        startOffset = lineStart,
        endOffset = text.length,
        delimEndOffset = text.length,
        rawText = tail,
        trimmed = tail.trim(),
    )
    return result
}
