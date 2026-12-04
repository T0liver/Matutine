package hu.toliver.matutine.edition

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineType

/** Bleed of the typewriter's `glide` wash past the active block's bounds (spec section 4.4). */
val TypewriterGlideBleed: Dp = 22.dp

const val TYPEWRITER_RANK_LEAD: String = "Lead"
const val TYPEWRITER_RANK_SECONDARY: String = "Secondary"
const val TYPEWRITER_RANK_NOTE: String = "Note"

private val SectionHeaders = setOf(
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
    if (rawBlocks.first().first().trimmed !in SectionHeaders) {
        val headerSlices = rawBlocks.first()
        val blockIdx = blocks.size
        var nonSampleSeen = 0
        headerSlices.forEach { slice ->
            lineBlockIndices[slice.lineIndex] = blockIdx
            roles[slice.lineIndex] = if (slice.trimmed == EditionTranscript.SAMPLE) {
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

    var section = ParseSection.Stories
    var storyCount = 0

    while (rawBlockCursor < rawBlocks.size) {
        val slices = rawBlocks[rawBlockCursor]
        rawBlockCursor += 1
        val blockIdx = blocks.size
        slices.forEach { lineBlockIndices[it.lineIndex] = blockIdx }

        val firstTrimmed = slices.first().trimmed
        when (firstTrimmed) {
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
