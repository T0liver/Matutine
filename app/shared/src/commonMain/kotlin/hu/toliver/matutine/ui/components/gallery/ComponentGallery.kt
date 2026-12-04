package hu.toliver.matutine.ui.components.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.AddField
import hu.toliver.matutine.ui.components.AppIconButton
import hu.toliver.matutine.ui.components.AppSwitch
import hu.toliver.matutine.ui.components.AppTextField
import hu.toliver.matutine.ui.components.BusySpinner
import hu.toliver.matutine.ui.components.CheckRow
import hu.toliver.matutine.ui.components.ChipSummaryRow
import hu.toliver.matutine.ui.components.DataCard
import hu.toliver.matutine.ui.components.EmptyKind
import hu.toliver.matutine.ui.components.EmptyStateView
import hu.toliver.matutine.ui.components.GroupHeader
import hu.toliver.matutine.ui.components.Hairline
import hu.toliver.matutine.ui.components.KeyHint
import hu.toliver.matutine.ui.components.KeyHintState
import hu.toliver.matutine.ui.components.KeyShortcut
import hu.toliver.matutine.ui.components.LocalKeyHints
import hu.toliver.matutine.ui.components.Notice
import hu.toliver.matutine.ui.components.PrimaryButton
import hu.toliver.matutine.ui.components.QuietButton
import hu.toliver.matutine.ui.components.RadioPills
import hu.toliver.matutine.ui.components.RemovableChip
import hu.toliver.matutine.ui.components.SavedIndicator
import hu.toliver.matutine.ui.components.SecondaryButton
import hu.toliver.matutine.ui.components.SectionHeader
import hu.toliver.matutine.ui.components.SegmentedChoice
import hu.toliver.matutine.ui.components.ShortcutTooltip
import hu.toliver.matutine.ui.components.SkeletonBlock
import hu.toliver.matutine.ui.components.SubHeader
import hu.toliver.matutine.ui.components.SummaryChip
import hu.toliver.matutine.ui.components.Tone
import hu.toliver.matutine.ui.components.ToggleChip
import hu.toliver.matutine.ui.components.UndoNotice
import hu.toliver.matutine.ui.components.shell.AdaptiveAppShell
import hu.toliver.matutine.ui.components.shell.AppBar
import hu.toliver.matutine.ui.components.shell.BarStart
import hu.toliver.matutine.ui.components.shell.Command
import hu.toliver.matutine.ui.components.shell.CommandField
import hu.toliver.matutine.ui.components.shell.CommandSource
import hu.toliver.matutine.ui.components.shell.FooterBar
import hu.toliver.matutine.ui.components.shell.KeyBinding
import hu.toliver.matutine.ui.components.shell.MenuAction
import hu.toliver.matutine.ui.components.shell.MoreActions
import hu.toliver.matutine.ui.components.shell.commandSourceOf
import hu.toliver.matutine.ui.components.shell.rememberDocked
import hu.toliver.matutine.ui.components.shell.stickyInScroll
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.LocalMatutineType
import hu.toliver.matutine.ui.theme.LocalWidthClass
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.MatutineType
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.ThemeMode
import hu.toliver.matutine.ui.theme.WidthClass
import hu.toliver.matutine.ui.theme.contentMaxWidth
import hu.toliver.matutine.ui.theme.gutter
import hu.toliver.matutine.ui.theme.rememberMatutineType

/*
 * The component gallery (Story 1.14, requirement RD7): every component of `ui/components` in
 * every state, in one scrolling page, with a Light and Dark toggle, a width-class toggle and
 * an input toggle. It is a developer tool. Nothing in the shipped apps calls it; the Desktop
 * module starts it from its own entry point (`:app:desktopApp:runGallery`).
 *
 * The toggles do not resize the window. The width class, the input kind and the type scale are
 * provided to the preview frame by hand, and the frame is as wide as that class is
 * (390dp for Compact, then the container widths of the design), so Compact, Medium and
 * Expanded can be judged side by side on one big monitor.
 */

/** Compact is previewed at the width of a current phone. */
private val CompactFrameWidth: Dp = 390.dp

/** Medium and Expanded are previewed at their container widths. Compact fills a phone. */
internal fun galleryFrameWidth(widthClass: WidthClass): Dp = when (widthClass) {
    WidthClass.Compact -> CompactFrameWidth
    WidthClass.Medium, WidthClass.Expanded -> contentMaxWidth(widthClass)
}

/** The input a class starts with: a finger on Compact, a pointer above it. The toggle can override it. */
internal fun galleryInputKindFor(widthClass: WidthClass): InputKind =
    if (widthClass == WidthClass.Compact) InputKind.Touch else InputKind.Pointer

/** Every role of the type scale, in the order the design lists them, with the sample line it is shown with. */
internal fun galleryTypeRoles(type: MatutineType): List<Pair<String, TextStyle>> = listOf(
    "masthead" to type.masthead,
    "lead" to type.lead,
    "typewriterName" to type.typewriterName,
    "secondary" to type.secondary,
    "title" to type.title,
    "barTitle" to type.barTitle,
    "note" to type.note,
    "sub" to type.sub,
    "section" to type.section,
    "briefing" to type.briefing,
    "reading" to type.reading,
    "ui" to type.ui,
    "control" to type.control,
    "controlStrong" to type.controlStrong,
    "meta" to type.meta,
    "key" to type.key,
    "deckLead" to type.deckLead,
    "rowTitle" to type.rowTitle,
    "input" to type.input,
    "time" to type.time,
    "stamp" to type.stamp,
)

/** The text a role is shown with: a short line of the kind of copy that role carries. */
internal fun gallerySampleFor(role: String): String = when (role) {
    "masthead" -> "Matutine"
    "lead" -> "The harbour reopens after three weeks"
    "typewriterName" -> "Typewriter"
    "secondary" -> "Councils agree a new budget for the winter"
    "title" -> "Settings"
    "barTitle" -> "Interests"
    "note" -> "A short note from the desk"
    "sub" -> "Sources"
    "section" -> "Briefing"
    "briefing" -> "Rain clears by noon, and the trains are running on time."
    "reading" -> "The body of a story is set in a serif at a comfortable measure."
    "ui" -> "Nothing here yet."
    "control" -> "Generate"
    "controlStrong" -> "Generate today's edition"
    "meta" -> "Saved. Last generated 06:40"
    "key" -> "Ctrl K"
    "deckLead" -> "A line under the lead that says what happened"
    "rowTitle" -> "Morning stand-up"
    "input" -> "Type a topic"
    "time" -> "07:45  09:30  11:00"
    "stamp" -> "Thu 3 Dec"
    else -> "The quick brown fox jumps over the lazy dog"
}

/** Every colour token, by the name `DESIGN.md` gives it. `isDark` is not a colour and is left out. */
internal fun galleryColorTokens(colors: MatutineColors): List<Pair<String, Color>> = listOf(
    "bg" to colors.bg,
    "surfaceLowest" to colors.surfaceLowest,
    "surfaceLow" to colors.surfaceLow,
    "surf" to colors.surf,
    "field" to colors.field,
    "pop" to colors.pop,
    "key" to colors.key,
    "press" to colors.press,
    "glide" to colors.glide,
    "rule" to colors.rule,
    "border" to colors.border,
    "ink" to colors.ink,
    "ink2" to colors.ink2,
    "sig" to colors.sig,
    "onSig" to colors.onSig,
    "sel" to colors.sel,
    "shade" to colors.shade,
    "scrim" to colors.scrim,
)

private val SwatchSize: Dp = 48.dp

private val SwatchLabelWidth: Dp = 112.dp

private val GalleryFieldWidth: Dp = 320.dp

private val PreviewEdgeWidth: Dp = 1.dp

private val HintSwitchWidth: Dp = 160.dp

private val GalleryPadding: Dp = Space.s6

/**
 * The gallery. [modifier] is applied to the whole window content. [initialMode] and
 * [initialWidthClass] are what the toggles show first.
 */
@Composable
fun ComponentGallery(
    modifier: Modifier = Modifier,
    initialMode: ThemeMode = ThemeMode.Light,
    initialWidthClass: WidthClass = WidthClass.Compact,
) {
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var widthClass by rememberSaveable { mutableStateOf(initialWidthClass) }
    var inputOverride by rememberSaveable { mutableStateOf<InputKind?>(null) }
    val hints = remember { KeyHintState() }
    val inputKind = inputOverride ?: galleryInputKindFor(widthClass)

    MatutineTheme(mode = mode) {
        val colors = MatutineTheme.colors
        CompositionLocalProvider(LocalKeyHints provides hints) {
            Column(modifier = modifier.fillMaxSize().background(colors.surfaceLow)) {
                GalleryToolbar(
                    mode = mode,
                    onMode = { mode = it },
                    widthClass = widthClass,
                    onWidthClass = {
                        widthClass = it
                        inputOverride = null
                    },
                    inputKind = inputKind,
                    onInputKind = { inputOverride = it },
                    hints = hints,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(GalleryPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    PreviewFrame(widthClass = widthClass, inputKind = inputKind) {
                        GalleryContent()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GalleryToolbar(
    mode: ThemeMode,
    onMode: (ThemeMode) -> Unit,
    widthClass: WidthClass,
    onWidthClass: (WidthClass) -> Unit,
    inputKind: InputKind,
    onInputKind: (InputKind) -> Unit,
    hints: KeyHintState,
) {
    val colors = MatutineTheme.colors
    Column(modifier = Modifier.fillMaxWidth().background(colors.bg)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = GalleryPadding, vertical = Space.s3),
            horizontalArrangement = Arrangement.spacedBy(Space.s6),
            verticalArrangement = Arrangement.spacedBy(Space.s3),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Component gallery", style = MatutineTheme.type.barTitle, color = colors.ink)
            SegmentedChoice(
                options = listOf(ThemeMode.Light to "Light", ThemeMode.Dark to "Dark"),
                selected = mode,
                onSelect = onMode,
                contentDescription = "Theme",
            )
            SegmentedChoice(
                options = WidthClass.entries.map { it to it.name },
                selected = widthClass,
                onSelect = onWidthClass,
                contentDescription = "Width class",
            )
            SegmentedChoice(
                options = InputKind.entries.map { it to it.name },
                selected = inputKind,
                onSelect = onInputKind,
                contentDescription = "Input kind",
            )
            AppSwitch(
                checked = hints.visible,
                onCheckedChange = { hints.visible = it },
                label = "Key hints",
                modifier = Modifier.width(HintSwitchWidth),
            )
        }
        Hairline()
    }
}

/** Provides what a window of [widthClass] would, to the content of the frame. */
@Composable
private fun PreviewFrame(widthClass: WidthClass, inputKind: InputKind, content: @Composable () -> Unit) {
    val colors = MatutineTheme.colors
    val type = rememberMatutineType(widthClass)
    CompositionLocalProvider(
        LocalWidthClass provides widthClass,
        LocalInputKind provides inputKind,
        LocalMatutineType provides type,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = galleryFrameWidth(widthClass))
                .fillMaxWidth()
                .background(colors.bg)
                .border(PreviewEdgeWidth, colors.rule)
                .padding(horizontal = gutter(widthClass), vertical = Space.s6),
        ) {
            content()
        }
    }
}

@Composable
private fun GalleryContent() {
    TypeSection()
    ColourSection()
    IconSection()
    ButtonSection()
    KeySection()
    FieldSection()
    SelectionSection()
    StructureSection()
    FeedbackSection()
    ShellSection()
}

// region Layout helpers

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrapRow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s3),
        verticalArrangement = Arrangement.spacedBy(Space.s3),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** A caption in `meta` and `ink2` over what it names. */
@Composable
private fun Specimen(caption: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Space.s2)) {
        Text(caption, style = MatutineTheme.type.meta, color = MatutineTheme.colors.ink2)
        content()
    }
}

@Composable
private fun Stack(content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s4)) { content() }
}

// endregion

// region Type and colour and icons

@Composable
private fun TypeSection() {
    SectionHeader("Type")
    Stack {
        for ((role, style) in galleryTypeRoles(MatutineTheme.type)) {
            Specimen("$role  ${style.fontSize.value.toInt()}sp") {
                Text(gallerySampleFor(role), style = style, color = MatutineTheme.colors.ink)
            }
        }
        Specimen("time with tnum: the three lines are as wide as each other") {
            Column {
                for (line in listOf("1111", "0000", "1010")) {
                    Text(line, style = MatutineTheme.type.time, color = MatutineTheme.colors.ink)
                }
            }
        }
    }
}

@Composable
private fun ColourSection() {
    val colors = MatutineTheme.colors
    SectionHeader("Colour")
    WrapRow {
        for ((name, color) in galleryColorTokens(colors)) {
            Column(modifier = Modifier.widthIn(max = SwatchLabelWidth), verticalArrangement = Arrangement.spacedBy(Space.s1)) {
                Box(
                    modifier = Modifier
                        .size(SwatchSize)
                        .background(color, MatutineShapes.sm)
                        .border(PreviewEdgeWidth, colors.rule, MatutineShapes.sm),
                )
                Text(name, style = MatutineTheme.type.meta, color = colors.ink2)
            }
        }
    }
}

@Composable
private fun IconSection() {
    val colors = MatutineTheme.colors
    SectionHeader("Icons")
    WrapRow {
        for ((name, icon) in MatutineIcons.all) {
            Column(
                modifier = Modifier.widthIn(max = SwatchLabelWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.s1),
            ) {
                Icon(icon, contentDescription = null, tint = colors.ink)
                Text(name, style = MatutineTheme.type.meta, color = colors.ink2)
            }
        }
    }
    SubHeader("The mark")
    WrapRow {
        Specimen("Mark") { Icon(MatutineIcons.Mark, contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(Space.s12)) }
        Specimen("MarkMono") { Icon(MatutineIcons.MarkMono, contentDescription = null, tint = colors.ink, modifier = Modifier.size(Space.s12)) }
    }
}

// endregion

// region Buttons, keys

@Composable
private fun ButtonSection() {
    SectionHeader("Buttons")
    Stack {
        Specimen("PrimaryButton: rest, icon, disabled, busy, shortcut") {
            WrapRow {
                PrimaryButton("Generate", onClick = {})
                PrimaryButton("Generate", onClick = {}, icon = MatutineIcons.Refresh)
                PrimaryButton("Generate", onClick = {}, icon = MatutineIcons.Refresh, enabled = false)
                PrimaryButton("Generating", onClick = {}, icon = MatutineIcons.Refresh, busy = true)
                PrimaryButton("Save", onClick = {}, shortcut = KeyShortcut(Key.Enter, ctrl = true, label = "Ctrl Enter"))
            }
        }
        Specimen("SecondaryButton") {
            WrapRow {
                SecondaryButton("Edit", onClick = {})
                SecondaryButton("Edit", onClick = {}, icon = MatutineIcons.Keyboard)
                SecondaryButton("Edit", onClick = {}, enabled = false)
                SecondaryButton("Saving", onClick = {}, icon = MatutineIcons.Check, busy = true)
                SecondaryButton("Open", onClick = {}, shortcut = KeyShortcut(Key.O, ctrl = true, label = "Ctrl O"))
            }
        }
        Specimen("QuietButton") {
            WrapRow {
                QuietButton("Cancel", onClick = {})
                QuietButton("Cancel", onClick = {}, icon = MatutineIcons.Close)
                QuietButton("Cancel", onClick = {}, enabled = false)
                QuietButton("Working", onClick = {}, icon = MatutineIcons.Refresh, busy = true)
                QuietButton("Back", onClick = {}, shortcut = KeyShortcut(Key.Escape, label = "Esc"))
            }
        }
        Specimen("fillWidth, as in a Compact footer") {
            PrimaryButton("Generate today's edition", onClick = {}, icon = MatutineIcons.Refresh, fillWidth = true)
        }
        Specimen("AppIconButton: rest, outlined, disabled, shortcut") {
            WrapRow {
                AppIconButton(MatutineIcons.More, "More actions", onClick = {})
                AppIconButton(MatutineIcons.Plus, "Add", onClick = {}, outlined = true)
                AppIconButton(MatutineIcons.Trash, "Remove", onClick = {}, enabled = false)
                AppIconButton(MatutineIcons.Keyboard, "Show keys", onClick = {}, shortcut = KeyShortcut(Key.Slash, label = "/"))
            }
        }
    }
}

@Composable
private fun KeySection() {
    SectionHeader("Keys and spinner")
    Stack {
        Specimen("KeyHint, always visible: one cap, two caps, arrows") {
            WrapRow {
                KeyHint(listOf("/"), alwaysVisible = true)
                KeyHint(listOf("Ctrl", "Enter"), alwaysVisible = true)
                KeyHint(listOf("Alt", "Up"), alwaysVisible = true)
                KeyHint(listOf("Alt", "Down"), alwaysVisible = true)
            }
        }
        Specimen("ShortcutTooltip: hover or focus the control for 400ms") {
            ShortcutTooltip(KeyShortcut(Key.K, ctrl = true, label = "Ctrl K")) {
                SecondaryButton("Command field", onClick = {})
            }
        }
        Specimen("BusySpinner: 16dp, 20dp, 24dp") {
            WrapRow {
                BusySpinner(Space.s4)
                BusySpinner(Space.s5)
                BusySpinner(Space.s6)
            }
        }
    }
}

// endregion

// region Fields

@Composable
private fun FieldSection() {
    var plain by remember { mutableStateOf("") }
    var filled by remember { mutableStateOf("Dev Wire") }
    var helped by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf("not a link") }
    var secret by remember { mutableStateOf("hunter2") }
    var number by remember { mutableIntStateOf(0) }
    var lastAdded by remember { mutableStateOf("Nothing added yet.") }
    val fieldWidth = Modifier.widthIn(max = GalleryFieldWidth).fillMaxWidth()

    SectionHeader("Fields")
    Stack {
        AppTextField(plain, { plain = it }, label = "Feed name", placeholder = "Dev Wire", modifier = fieldWidth)
        AppTextField(filled, { filled = it }, label = "Feed name, with text", modifier = fieldWidth)
        AppTextField(
            helped, { helped = it },
            label = "Feed address",
            help = "The link to the feed, starting with https.",
            keyboardType = KeyboardType.Uri,
            modifier = fieldWidth,
        )
        AppTextField(wrong, { wrong = it }, label = "Feed address, with error", error = "This is not a link.", modifier = fieldWidth)
        AppTextField(secret, { secret = it }, label = "Token", password = true, modifier = fieldWidth)
        AppTextField("Disabled text", {}, label = "Disabled", enabled = false, modifier = fieldWidth)
        AppTextField("Read-only text", {}, label = "Read-only", readOnly = true, modifier = fieldWidth)
        AppTextField(
            "", {},
            label = "Search",
            showLabel = false,
            placeholder = "Search, with the label hidden",
            modifier = fieldWidth,
        )
        Specimen("AddField: type a topic and press Enter or +") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
                AddField(
                    label = "Add a topic",
                    addContentDescription = "Add topic",
                    onAdd = {
                        number++
                        lastAdded = "Added \"$it\" ($number)."
                        true
                    },
                    placeholder = "Chess",
                    modifier = fieldWidth,
                )
                Text(lastAdded, style = MatutineTheme.type.meta, color = MatutineTheme.colors.ink2)
            }
        }
        Specimen("AddField, busy") {
            AddField(
                label = "Add a feed",
                addContentDescription = "Add feed",
                onAdd = { false },
                busy = true,
                modifier = fieldWidth,
            )
        }
        Specimen("AddField, with error") {
            AddField(
                label = "Add a feed",
                addContentDescription = "Add feed",
                onAdd = { false },
                error = "This feed is already on the list.",
                modifier = fieldWidth,
            )
        }
    }
}

// endregion

// region Selection

@Composable
private fun SelectionSection() {
    var checkedA by remember { mutableStateOf(false) }
    var checkedB by remember { mutableStateOf(true) }
    var topics by remember { mutableStateOf(setOf("Chess")) }
    var removed by remember { mutableStateOf(false) }
    var segment by remember { mutableStateOf("Daily") }
    var radio by remember { mutableStateOf("Morning") }
    var switchA by remember { mutableStateOf(false) }
    var switchB by remember { mutableStateOf(true) }

    SectionHeader("Selection")
    Stack {
        Specimen("CheckRow: unchecked, checked, disabled, disabled and checked") {
            Column {
                CheckRow("Water the plants", checked = checkedA, onCheckedChange = { checkedA = it })
                CheckRow("Send the invoice", checked = checkedB, onCheckedChange = { checkedB = it })
                CheckRow("Call the bank", checked = false, onCheckedChange = {}, enabled = false)
                CheckRow("Book the train", checked = true, onCheckedChange = {}, enabled = false)
            }
        }
        Specimen("ToggleChip") {
            WrapRow {
                for (topic in listOf("Chess", "Cycling", "Local news", "Jazz")) {
                    ToggleChip(
                        label = topic,
                        selected = topic in topics,
                        onToggle = { topics = if (topic in topics) topics - topic else topics + topic },
                    )
                }
            }
        }
        Specimen("RemovableChip and SummaryChip, own and fixed") {
            WrapRow {
                if (!removed) RemovableChip("Dev Wire", onRemove = { removed = true }, removeContentDescription = "Remove Dev Wire")
                RemovableChip("Harbour Post", onRemove = {}, removeContentDescription = "Remove Harbour Post")
                SummaryChip("Chess")
                SummaryChip("Own topic", own = true)
            }
        }
        Specimen("ChipSummaryRow: with topics, overflowing, empty") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
                ChipSummaryRow(
                    chips = listOf("Chess" to false, "Jazz" to false, "Own topic" to true),
                    emptyLabel = "None chosen",
                    contentDescription = "Interests",
                    onClick = {},
                )
                ChipSummaryRow(
                    chips = listOf(
                        "Chess" to false, "Cycling" to false, "Local news" to false, "Jazz" to false,
                        "Sailing" to false, "Cooking" to false, "Rail" to true, "Birds" to true,
                    ),
                    emptyLabel = "None chosen",
                    contentDescription = "Interests, many",
                    onClick = {},
                )
                ChipSummaryRow(
                    chips = emptyList(),
                    emptyLabel = "None chosen",
                    contentDescription = "Interests, none",
                    onClick = {},
                )
            }
        }
        Specimen("SegmentedChoice, and filling the width") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s3)) {
                val options = listOf("Daily" to "Daily", "Weekly" to "Weekly", "Never" to "Never")
                SegmentedChoice(options, segment, { segment = it }, contentDescription = "How often")
                SegmentedChoice(options, segment, { segment = it }, contentDescription = "How often, filled", fillWidth = true)
            }
        }
        Specimen("RadioPills") {
            RadioPills(
                label = "Edition time",
                options = listOf("Morning" to "Morning", "Noon" to "Noon", "Evening" to "Evening"),
                selected = radio,
                onSelect = { radio = it },
            )
        }
        Specimen("AppSwitch: off, on, disabled, disabled and on, no label") {
            Column {
                AppSwitch(switchA, { switchA = it }, label = "Show the briefing")
                AppSwitch(switchB, { switchB = it }, label = "Show the calendar")
                AppSwitch(false, {}, label = "Show tasks", enabled = false)
                AppSwitch(true, {}, label = "Show sources", enabled = false)
                AppSwitch(switchA, { switchA = it }, label = null)
            }
        }
    }
}

// endregion

// region Structure and feedback

@Composable
private fun StructureSection() {
    SectionHeader("Structure")
    Stack {
        Specimen("SectionHeader with trailing") {
            SectionHeader("Calendar", trailing = { Text("3 today", style = MatutineTheme.type.meta, color = MatutineTheme.colors.ink2) })
        }
        Specimen("GroupHeader: first, then a second with a key hint") {
            Column {
                GroupHeader("Feeds", first = true)
                Text("Rows of the first group.", style = MatutineTheme.type.ui, color = MatutineTheme.colors.ink2)
                GroupHeader("Calendars", keyHint = "2")
                Text("Rows of the second group.", style = MatutineTheme.type.ui, color = MatutineTheme.colors.ink2)
            }
        }
        Specimen("SubHeader and Hairline") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s3)) {
                SubHeader("Calendar links")
                Hairline()
            }
        }
        Specimen("DataCard") {
            DataCard(modifier = Modifier.fillMaxWidth()) {
                Text("Last edition", style = MatutineTheme.type.rowTitle, color = MatutineTheme.colors.ink)
                Text("Thursday 3 December, 06:40, 24 stories", style = MatutineTheme.type.meta, color = MatutineTheme.colors.ink2)
            }
        }
        Specimen("EmptyStateView: inline, inline error") {
            Column {
                EmptyStateView("No stories yet.")
                EmptyStateView("The feed could not be read.", tone = Tone.Error)
            }
        }
        Specimen("EmptyStateView, full: with a mark and an action, and as an error") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                Box(Modifier.fillMaxWidth().height(GalleryEmptyHeight)) {
                    EmptyStateView(
                        message = "Generate today's edition to see it here.",
                        kind = EmptyKind.Full,
                        title = "No edition yet",
                        icon = MatutineIcons.Sun,
                        action = { PrimaryButton("Generate", onClick = {}, icon = MatutineIcons.Refresh) },
                    )
                }
                Box(Modifier.fillMaxWidth().height(GalleryEmptyHeight)) {
                    EmptyStateView(
                        message = "Check the connection and try again.",
                        kind = EmptyKind.Full,
                        title = "Could not load",
                        icon = MatutineIcons.Alert,
                        tone = Tone.Error,
                        action = { SecondaryButton("Try again", onClick = {}, icon = MatutineIcons.Refresh) },
                    )
                }
            }
        }
    }
}

private val GalleryEmptyHeight: Dp = 280.dp

private val SkeletonLongWidth: Dp = 240.dp

private val SkeletonLineHeight: Dp = 16.dp

private val SkeletonLeadHeight: Dp = 36.dp

@Composable
private fun FeedbackSection() {
    var undoShown by remember { mutableStateOf(true) }
    var undoRound by remember { mutableIntStateOf(1) }
    var savedKey by remember { mutableIntStateOf(0) }
    var savedVisible by remember { mutableStateOf(false) }
    var noticeAction by remember { mutableStateOf("The action has not been used.") }

    SectionHeader("Feedback")
    Stack {
        Specimen("Notice: message, and with an action") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s3)) {
                Notice("The edition is from yesterday.")
                Notice(
                    "Your session ended.",
                    actionLabel = "Sign in",
                    onAction = { noticeAction = "The action was used." },
                )
                Text(noticeAction, style = MatutineTheme.type.meta, color = MatutineTheme.colors.ink2)
            }
        }
        Specimen("UndoNotice: 8 seconds, paused by hover or focus") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s3)) {
                if (undoShown) {
                    UndoNotice(
                        message = "Removed Dev Wire. ($undoRound)",
                        onUndo = { undoShown = false },
                        onExpire = { undoShown = false },
                    )
                }
                SecondaryButton("Show it again", onClick = {
                    undoRound++
                    undoShown = true
                })
            }
        }
        Specimen("SavedIndicator: shows for 2.2 seconds") {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s4), verticalAlignment = Alignment.CenterVertically) {
                SecondaryButton("Save", onClick = {
                    savedKey++
                    savedVisible = true
                })
                SavedIndicator(visible = savedVisible, eventKey = savedKey)
            }
        }
        Specimen("SkeletonBlock: a lead and two lines") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s3)) {
                SkeletonBlock(width = null, height = SkeletonLeadHeight)
                SkeletonBlock(width = null, height = SkeletonLineHeight)
                SkeletonBlock(width = SkeletonLongWidth, height = SkeletonLineHeight)
            }
        }
    }
}

// endregion

// region Shell

/** One shell in the gallery: a width class, and whether it is the front page or a screen with a Back bar and a footer. */
internal data class GalleryShellSpecimen(val widthClass: WidthClass, val settings: Boolean)

/** The shell at every width class, once as the front page (the Mark bar) and once as Settings (the Back bar and a footer). */
internal fun galleryShellSpecimens(): List<GalleryShellSpecimen> =
    WidthClass.entries.flatMap {
        listOf(GalleryShellSpecimen(it, settings = false), GalleryShellSpecimen(it, settings = true))
    }

/**
 * The sample actions of the More specimens. They exist for the gallery only: no screen has
 * secondary actions yet, so these are not the actions of any screen.
 */
internal fun galleryMoreActions(onChosen: (String) -> Unit = {}): List<MenuAction> = listOf(
    MenuAction(
        label = "New edition now",
        icon = MatutineIcons.Refresh,
        onClick = { onChosen("New edition now") },
        shortcut = KeyShortcut(Key.N, ctrl = true, label = "Ctrl N"),
    ),
    MenuAction(label = "Interests", icon = MatutineIcons.Tag, onClick = { onChosen("Interests") }),
    MenuAction(label = "Typewriter", icon = MatutineIcons.Keyboard, onClick = { onChosen("Typewriter") }),
)

/**
 * The sample commands of the command field specimens. They exist for the gallery only: the
 * screens define their own commands in their own stories (D2). Every label is a string of the
 * copy register.
 */
internal fun galleryCommands(onRun: (String) -> Unit = {}): List<Command> = listOf(
    Command("new-edition", "New edition now", MatutineIcons.Refresh, aliases = "generate refresh", run = { onRun("New edition now") }),
    Command(
        "add-task", "Add a task", MatutineIcons.Plus,
        shortcut = KeyShortcut(Key.A, label = "A"), aliases = "todo", run = { onRun("Add a task") },
    ),
    Command(
        "settings", "Settings", MatutineIcons.Sliders,
        shortcut = KeyShortcut(Key.Comma, label = ","), aliases = "preferences options", run = { onRun("Settings") },
    ),
    Command(
        "typewriter", "Typewriter", MatutineIcons.Keyboard,
        shortcut = KeyShortcut(Key.T, label = "T"), aliases = "edit", run = { onRun("Typewriter") },
    ),
    Command("interests", "Interests", MatutineIcons.Tag, aliases = "topics", run = { onRun("Interests") }),
    Command("sources", "Sources", MatutineIcons.Rss, aliases = "feeds news calendars", run = { onRun("Sources") }),
    Command("theme-dark", "Theme: Dark", MatutineIcons.Moon, aliases = "night", run = { onRun("Theme: Dark") }),
    Command("theme-follow", "Theme: Follow system", MatutineIcons.Monitor, run = { onRun("Theme: Follow system") }),
)

/** The sample commands, plus one dynamic row, "Add a task: “…”", for a query of two characters or more. */
internal fun galleryCommandSource(onRun: (String) -> Unit = {}): CommandSource =
    commandSourceOf(galleryCommands(onRun)) { query ->
        val typed = query.trim()
        if (typed.length < 2) {
            emptyList()
        } else {
            listOf(Command("add-task-typed", "Add a task: “$typed”", MatutineIcons.Plus, run = { onRun("Add a task: $typed") }))
        }
    }

/** The sample keys of the specimens, and what `?` lists. */
internal fun galleryKeys(onRun: (String) -> Unit = {}): List<KeyBinding> = listOf(
    KeyBinding(KeyShortcut(Key.J, label = "J"), "Next or previous story") { onRun("J") },
    KeyBinding(KeyShortcut(Key.A, label = "A"), "Add a task") { onRun("A") },
    KeyBinding(KeyShortcut(Key.Comma, label = ","), "Settings") { onRun(",") },
    KeyBinding(KeyShortcut(Key.T, label = "T"), "Typewriter") { onRun("T") },
    KeyBinding(KeyShortcut(Key.Escape, label = "Esc"), "Close or go back") { onRun("Esc") },
)

/** Tall enough to scroll the docking name into the bar and to see the footer pinned. */
private val ShellSpecimenHeight: Dp = 440.dp

/** The rail of the Expanded front page. */
private val ShellRailWidth: Dp = 300.dp

private const val ShellFillerStories: Int = 8

private const val ShellNothingRun: String = "Nothing run yet. Click a shell, then press / or ? (Expanded), or J, A, T, a comma."

private const val ShellFillerRows: Int = 3

@Composable
private fun ShellSection() {
    SectionHeader("Shell")
    Text(
        "Each shell is as wide as its class: 390dp, 720dp and 1200dp. Scroll inside one to dock the name " +
            "and to see the rail stay in view. Scroll sideways here to see the wider ones.",
        style = MatutineTheme.type.ui,
        color = MatutineTheme.colors.ink2,
    )
    Spacer(Modifier.height(Space.s4))
    MoreSpecimens()
    Spacer(Modifier.height(Space.s6))
    Column(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Space.s6),
    ) {
        for (specimen in galleryShellSpecimens()) {
            val frame = galleryFrameWidth(specimen.widthClass).value.toInt()
            val screen = if (specimen.settings) "Settings: Back bar and footer" else "Front page: Mark bar"
            Specimen("$screen, ${specimen.widthClass.name} (${frame}dp)") {
                ShellPreview(specimen)
            }
        }
    }
}

/** The More button on its own: a sheet at Compact, a menu anchored to the button at Medium and Expanded. */
@Composable
private fun MoreSpecimens() {
    var chosen by remember { mutableStateOf("Nothing chosen yet.") }
    val actions = galleryMoreActions { chosen = "Chose \"$it\"." }
    Stack {
        Specimen("MoreActions: a sheet at Compact, a menu at Medium and Expanded. Focus returns to the button.") {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s4), verticalAlignment = Alignment.CenterVertically) {
                MoreActions(actions)
                Text(chosen, style = MatutineTheme.type.meta, color = MatutineTheme.colors.ink2)
            }
        }
        Specimen("MoreActions, one action busy") {
            MoreActions(actions.mapIndexed { index, action -> if (index == 0) action.copy(busy = true) else action })
        }
        Specimen("MoreActions with no actions draws nothing") {
            MoreActions(emptyList())
        }
    }
}

/** Provides what a window of the specimen's class would, then draws one shell in a frame as wide as that class. */
@Composable
private fun ShellPreview(specimen: GalleryShellSpecimen) {
    val widthClass = specimen.widthClass
    val type = rememberMatutineType(widthClass)
    CompositionLocalProvider(
        LocalWidthClass provides widthClass,
        LocalInputKind provides galleryInputKindFor(widthClass),
        LocalMatutineType provides type,
    ) {
        Box(
            modifier = Modifier
                .width(galleryFrameWidth(widthClass))
                .height(ShellSpecimenHeight)
                .border(PreviewEdgeWidth, MatutineTheme.colors.rule),
        ) {
            if (specimen.settings) SettingsShell() else FrontPageShell()
        }
    }
}

@Composable
private fun FrontPageShell() {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    var lastRun by remember { mutableStateOf(ShellNothingRun) }
    val keys = galleryKeys { lastRun = "Key $it" }
    val commands = galleryCommandSource { lastRun = "Command: $it" }
    AdaptiveAppShell(
        keys = keys,
        commands = commands,
        initialFocus = false,
        bar = {
            AppBar(
                start = BarStart.Mark("Matutine", docked = rememberDocked()),
                center = { CommandField(commands, keys) },
                actions = {
                    if (widthClass == WidthClass.Expanded) {
                        QuietButton("Typewriter", onClick = {}, icon = MatutineIcons.Keyboard)
                        QuietButton("New edition now", onClick = {}, icon = MatutineIcons.Refresh)
                        QuietButton("Settings", onClick = {}, icon = MatutineIcons.Sliders)
                    } else {
                        QuietButton("Settings", onClick = {}, icon = MatutineIcons.Sliders)
                        MoreActions(galleryMoreActions())
                    }
                },
            )
        },
    ) {
        Text(lastRun, style = type.meta, color = colors.ink2, modifier = Modifier.padding(top = Space.s3))
        Text(
            "Matutine",
            style = type.masthead,
            color = colors.ink,
            modifier = Modifier.padding(top = Space.s8, bottom = Space.s3),
        )
        Hairline()
        Spacer(Modifier.height(Space.s5))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s16)) {
            Column(modifier = Modifier.weight(1f)) {
                repeat(ShellFillerStories) { index -> ShellStory(index + 1) }
            }
            if (widthClass == WidthClass.Expanded) {
                Column(modifier = Modifier.width(ShellRailWidth).stickyInScroll(scrollState, Space.s4)) {
                    SectionHeader("Calendar")
                    Text("07:45  Stand-up", style = type.time, color = colors.ink)
                    Text("11:00  Dentist", style = type.time, color = colors.ink)
                    SectionHeader("Tasks")
                    Text("Water the plants", style = type.reading, color = colors.ink)
                    Text("Send the invoice", style = type.reading, color = colors.ink)
                }
            }
        }
    }
}

@Composable
private fun ShellStory(number: Int) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = Space.s5),
        verticalArrangement = Arrangement.spacedBy(Space.s1),
    ) {
        Text("Story headline $number", style = type.secondary, color = colors.ink)
        Text("Dev Wire", style = type.meta, color = colors.ink2)
        Text("A line under the headline that says what happened.", style = type.reading, color = colors.ink)
    }
    Hairline()
}

@Composable
private fun SettingsShell() {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    var lastRun by remember { mutableStateOf(ShellNothingRun) }
    val keys = galleryKeys { lastRun = "Key $it" }
    val commands = galleryCommandSource { lastRun = "Command: $it" }
    AdaptiveAppShell(
        keys = keys,
        commands = commands,
        initialFocus = false,
        bar = {
            AppBar(
                start = BarStart.Back(
                    title = "Settings",
                    contentDescription = "Return to the edition",
                    onBack = {},
                    shortcut = KeyShortcut(Key.Escape, label = "Esc"),
                ),
                center = { CommandField(commands, keys) },
            )
        },
        footer = {
            FooterBar(
                primary = { PrimaryButton("Generate today's edition", onClick = {}, icon = MatutineIcons.Refresh) },
                secondary = { SecondaryButton("Interests", onClick = {}) },
                note = "Saved. Last generated 06:40",
            )
        },
    ) {
        Text(lastRun, style = type.meta, color = colors.ink2, modifier = Modifier.padding(top = Space.s3))
        for ((index, group) in listOf("Feeds", "Calendars", "Account", "Theme", "Keys").withIndex()) {
            GroupHeader(group, first = index == 0)
            repeat(ShellFillerRows) { row ->
                Text(
                    "Row ${row + 1} of $group",
                    style = type.reading,
                    color = colors.ink,
                    modifier = Modifier.padding(vertical = Space.s2),
                )
            }
        }
    }
}

// endregion
