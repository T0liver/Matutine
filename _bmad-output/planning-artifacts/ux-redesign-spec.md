---
status: final
date: 2026-12-02
workflowType: ux-design
project_name: Matutine
designDirection: "First Light (variant E, Frost palette)"
designSource: DESIGN.md
prototype: _bmad-output/ui-audit/design-variants-preview-3.html
inputDocuments:
  - DESIGN.md
  - PRODUCT.md
  - _bmad-output/planning-artifacts/prds/prd-Matutine-2026-11-07/prd.md
  - _bmad-output/planning-artifacts/prds/prd-Matutine-2026-11-07/reconcile-visual-unbound.md
  - _bmad-output/ui-audit/app-ui-inventory.md
  - _bmad-output/ui-audit/navigation-map.md
  - _bmad-output/ui-audit/current-theme-audit.md
  - _bmad-output/ui-audit/design-variants-preview-3.html
outputs:
  - _bmad-output/planning-artifacts/ux-redesign-epics.md
---

# Matutine UX redesign specification

This is the UX architecture for the First Light redesign. `DESIGN.md` at the project root fixes how things look: tokens, type, spacing, shapes, elevation and the Do and Don't rules. This file fixes what gets built: the shared components, each screen's structure and states, and the contract with the code that must not change. `ux-redesign-epics.md` orders the work.

Read `DESIGN.md` first. Every colour, size and duration named here is a token from it.

**Paths.** Unless a path starts with a module (`core/`, `server/`, `app/androidApp/`, `app/desktopApp/`, `app/webApp/`), it is relative to `app/shared/src/commonMain/kotlin/hu/toliver/matutine/`.

## 0. Decisions in this spec

The brief for this spec asked for some patterns that the locked design (variant E) replaces. Each is a deliberate decision. The ones marked **behaviour** change what the app does, and each sits in its own story so it can be reviewed or dropped alone.

| # | Decision | Why | Kind | Story |
|---|---|---|---|---|
| D1 | No bottom navigation bar, navigation rail or drawer at any width. The top bar reaches both places; each screen's own side column (rail, index, preview, aside) fills the "sidebar" role at Expanded | Two places, not three to five destinations. A permanent nav strip would cost 80dp on every phone for one tap | Presentation | 2.1 |
| D2 | Compact secondary actions open a bottom sheet; Medium uses an anchored menu; Expanded shows them in the bar | As briefed, scaled to two or three actions | Presentation | 2.2 |
| D3 | Android follows the width class like every other platform. An Android tablet in landscape gets the broadsheet. `editionForceSingleColumn()` stops deciding the layout | One layout rule for every platform | Presentation | 3.1 |
| D4 | Android system back follows the existing transitions (Settings → Edition, Interests → its parent). From the front page it still closes the app | Today back closes the app from any screen, which loses the place | **Behaviour** | 2.4 |
| D5 | Theme ids become `system`, `light`, `dark`; the stored `newsprint` reads as `system`. Appearance appears on Desktop too | Approved theme options. Dark mode needs a real setting | **Behaviour** (stored value set) | 1.8 |
| D6 | Interests save as you change them and show "Saved."; Back keeps changes | Approved in round three. Back never loses work | **Behaviour** | 5.1 |
| D7 | Day lines are stored in their own list | Today the screen guesses which saved words are day lines | **Behaviour** (core, server) | 5.3 |
| D8 | A typewriter save keeps the page's rank slots in order | Today a save turns every story after the second into a note | **Behaviour** (core) | 4.4 |
| D9 | "Discard changes" restores the text from when the typewriter opened | Today Discard only drops the last second of typing | **Behaviour** | 4.5 |
| D10 | Source weight is room on the page, not importance. Built after the redesign | Keeps product principle 2 as written | **Behaviour** (feature) | Epic 9 |
| D11 | The mark is a Newsreader "M" in ink on Frost paper with a signal line under it: launcher, tray, window and notification icons | Today these are the Compose template and `ic_dialog_info` | Presentation | 2.5, 2.6 |
| D12 | The masthead tops out at 96sp, not the prototype's 104sp | Craft floor caps display type at 6rem | Presentation | 1.3 |
| D13 | Light signal is #BA3B14, not the prototype's first Frost value #C0401C | Keeps signal text at AA on the `glide` wash | Presentation | 1.2 |
| D14 | A picker with one option is hidden (today: Layout, "Newsprint columns"). The callback stays wired | Hick's law: a choice of one is noise | Presentation | 6.1 |
| D15 | The phone calendar row in Sources shows the permission state instead of a switch | There is no stored on/off for the phone calendar; a switch would invent one | Presentation | 6.2 |
| D16 | The web front page's "What do you want to read about?" opens Admin | Today it does nothing on the web | Presentation | 3.7 |
| D17 | `.impeccable/design.json` is not written | Optional sidecar; `DESIGN.md` carries every token | Process | — |

All decisions D1–D16 and the new copy in §5.3 were approved by the owner on 2026-12-03. Day lines are kept until removed (today's behaviour); they do not clear themselves each morning.

## 1. Contract: what must not change

The redesign replaces presentation. It does not change state, routes, storage, generation or sync, except for the flagged rows in §0, each in its own story.

### 1.1 Routes

| Graph | Values | Rule |
|---|---|---|
| `MatutineScreen` (`MatutineApp.kt`) | `Edition`, `Settings`, `Typewriter`, `Interests(returnToSettings)` | Same values, same initial value (`Edition`), same transitions as `navigation-map.md` §1.1. Tray Open and Generate keep escaping the typewriter first |
| `WebPaperScreen` (`app/webApp/.../main.kt`) | `Edition`, `Admin`, `Interests` | Same values and transitions as `navigation-map.md` §1.2 |
| HTML gate | boot → gate → Compose | Same requests, same `sessionStorage` key, same 401 copy |

No navigation library, deep link, archive, day control or new destination is added. Same-day extras stay state inside `Edition`. New controls only call existing transitions: the front page's More sheet calls the existing `Interests(returnToSettings = false)` transition, and Android back (D4) calls the existing `onBack` callbacks.

### 1.2 State

- `EditionUiState` keeps its five variants and the `Ready` fields `edition`, `generating`, `notice`, `taskSaved`, `sameDayExtras`. Each variant gets a designed state in §3.1.
- No `EditionViewModel`, `WebEditionModel` or `ServerAdminModel` property or function is removed, renamed or changes meaning outside the flagged stories. New members are additive and listed in §1.4.
- Rank is data. Clients never re-sort stories. `storiesForTwoColumns` only splits the ranked list for display, and reading order and focus order stay in rank order.
- Every screen's public signature stays source-compatible. New parameters have defaults. Removed parameters are removed only in the cleanup story (8.1), after every caller has moved.

### 1.3 Platform flags

Unchanged: `showsTypewriter()`, `showsNotificationTimeRow()`, `showsServerLinkSettings()`, `phoneSettingsVisibility()`, `showsCalendarPermissionOff()`, `calendarPermissionIsOff()`, `openCalendarPermissionSettings()`. Changed by decision: `editionForceSingleColumn()` no longer drives the layout (D3), and `showsAndroidPaperCustomization()` no longer hides Appearance on Desktop (D5; a new `showsThemePicker()` is true on Android and Desktop, false on web).

### 1.4 Additive surface

| Owner | Addition | Story |
|---|---|---|
| `core` `ReaderSettings` | `EDITION_THEME_OPTIONS = system / light / dark`, `DEFAULT_EDITION_THEME = "system"`, read `newsprint` as `system` | 1.8 |
| `EditionScreen` | `menuShowsInterests: Boolean = false` | 3.1 |
| `InterestsScreen` | `onSaveDraft: (suspend (List<String>) -> Boolean)? = null`, `onGenerate: (() -> Unit)? = null`, `previewStories: List<EditionStory> = emptyList()` | 5.1, 5.2 |
| `core` | public `topicMatches(headline: String, text: String, topics: List<String>): List<String>` built on the generator's `topicFit` | 5.2 |
| `TypewriterPane` | `ranks: List<StoryRank> = emptyList()`, `canDiscard: Boolean = true`, `onSaveNow: () -> Unit = onPause` | 4.1, 4.2 |
| `EditionRepository` | `saveFeedUrls(urls)` (exists on `LocalEditionRepository`), `saveCalendarUrls(urls)` | 6.2 |
| `EditionViewModel` | `feedUrls`, `calendarUrls`, `addFeed(url)`, `removeFeed(index)`, `restoreFeed(index, url)`, the same three for calendars | 6.2 |
| `SettingsScreen` | `feedUrls`, `calendarUrls` and their callbacks, `topics`, `showThemePicker`, `initialSection: String? = null` | 6.1–6.3 |
| `MatutineApp` | A remembered `settingsSection: String?` that the front page's Sources command and its notice action set (not a route) | 6.2 |
| `AdminScreen` | `topics: List<String> = emptyList()`, `loading: Boolean = false` | 7.1 |
| `ServerAdminModel` | `loading` state | 7.1 |
| `expect` | `prefersReducedMotion()`, `PlatformBackHandler(enabled, onBack)`, `showsThemePicker()` | 1.5, 2.4, 6.1 |

### 1.5 Copy

Every string listed in `app-ui-inventory.md` §6 stays exact. New and changed strings are in §5 of this file. Glossary terms are fixed (`PRODUCT.md`): never "feed", "issue", "digest" or "article" for an edition or a story.

## 2. UI layer architecture

```text
ui/
  theme/        MatutineTheme, MatutineColors, MatutineType, MatutineFonts, MatutineSpacing,
                MatutineShapes, MatutineElevation, MatutineMotion, WidthClass, Modifiers
  icons/        MatutineIcons
  components/   Buttons, KeyHint, ShortcutTooltip, AppTextField, AddField, CheckRow, Chips,
                SegmentedChoice, RadioPills, AppSwitch, Headers, DataCard, Hairline,
                EmptyStateView, Notice, UndoNotice, SavedIndicator, Skeleton, BusySpinner
  components/shell/   AdaptiveAppShell, AppBar, FooterBar, MoreActions, CommandField,
                      CommandList, KeyLayer, StickyInScroll, PlatformBackHandler
  components/paper/   Masthead, StatusLine, EditionSwitcher, StoryBlock, GlideHighlight,
                      EventRow, SourceRow, Monogram
```

Screens stay where they are (`edition/`, `settings/`, `admin/`, and `app/desktopApp/.../TypewriterScreen.kt`). Screens compose components; components read tokens; nothing outside `ui/theme/` holds a colour, size or duration literal.

**Ambient values** provided by `MatutineTheme`:

| Local | Type | Source |
|---|---|---|
| `LocalMatutineColors` | `MatutineColors` | Theme mode and `isSystemInDarkTheme()` |
| `LocalMatutineType` | `MatutineType` | Width class |
| `LocalWidthClass` | `WidthClass` | Window width in dp from `LocalWindowInfo.current.containerSize`; spike in 1.6 confirms it on all four targets, with a root `BoxWithConstraints` as the fallback |
| `LocalInputKind` | `InputKind` (`Touch`, `Pointer`) | Android: `Touch`. Desktop: `Pointer`. Web: `Pointer` at Expanded, `Touch` below |
| `LocalKeyHints` | `KeyHintState` | `AdaptiveAppShell`'s key layer |
| `LocalReducedMotion` | `Boolean` | `prefersReducedMotion()` |

**Derived sizes** (`ui/theme/MatutineSpacing.kt`):

| Name | Rule |
|---|---|
| `controlHeight` | 48dp when `InputKind.Touch`, else 40dp |
| `fieldHeight` | 48dp touch, 42dp pointer |
| `gutter` | 16 / 40 / 48dp by width class |
| `contentMaxWidth` | Compact: fill. Medium: 720dp. Expanded: 1200dp including gutters |
| `isWide` | window ≥ 1180dp |

## 3. Component inventory

Build order follows Epic 1 and Epic 2. Each entry gives the file, the signature, the anatomy in tokens, the states, the adaptive rules and the accessibility contract. "Touch" and "Pointer" refer to `LocalInputKind`.

Shared interaction rules for every pressable component:

- **Hover** (pointer only): fill changes over `motion.fast`; the pointer icon is `PointerIcon.Hand`.
- **Pressed:** pointer uses the `press` fill; touch uses an `ink` ripple at 10% (Android only).
- **Focus:** keyboard focus draws the 2dp `sig` ring 2dp outside the shape (`Modifier.focusRing(shape)`), only when the input mode is keyboard.
- **Disabled:** `ink2` content, no fill change on hover, `semantics { disabled() }`.
- **Minimum target:** 48dp on touch, even when the visible mark is smaller.

### 3.1 Theme layer (`ui/theme/`)

#### `MatutineTheme`

- **File:** `ui/theme/MatutineTheme.kt` (new package). The old `theme/MatutineTheme.kt` becomes a shim that calls it, until 8.1.

```kotlin
enum class ThemeMode { System, Light, Dark; companion object { fun fromId(id: String?): ThemeMode } }

@Composable
fun MatutineTheme(mode: ThemeMode = ThemeMode.System, content: @Composable () -> Unit)

object MatutineTheme {
    val colors: MatutineColors @Composable get
    val type: MatutineType @Composable get
}
```

- Builds `FrostLight` or `FrostDark`, the Material 3 `ColorScheme` from `DESIGN.md` §Colors, `Typography` and `Shapes` from `DESIGN.md`.
- Provides `LocalTextSelectionColors(handleColor = sig, backgroundColor = sel)`, `LocalContentColor = ink`, the Android ripple (`ink` 10%), the Desktop `LocalScrollbarStyle` (8dp thumb in `border`, 4dp corners) through an `expect fun ProvidePlatformChrome(content)`.
- `fromId`: `"light"` → Light, `"dark"` → Dark, anything else (including `"newsprint"` and null) → System.
- **Compatibility:** until 8.1, it also provides the old `EditionThemeColors` and `LocalMatutineEditionTypography` filled from Frost (paper = `bg`, ink = `ink`, inkSecondary = `ink2`, rule = `rule`, accent = `sig`, error = `sig`), so screens not yet rebuilt render in Frost at once.

#### `MatutineColors`

- **File:** `ui/theme/MatutineColors.kt`. The only file allowed to hold colour literals.

```kotlin
@Immutable data class MatutineColors(
    val bg: Color, val surfaceLowest: Color, val surfaceLow: Color, val surf: Color,
    val field: Color, val pop: Color, val key: Color, val press: Color, val glide: Color,
    val rule: Color, val border: Color, val ink: Color, val ink2: Color,
    val sig: Color, val onSig: Color, val sel: Color, val shade: Color, val scrim: Color,
    val isDark: Boolean,
)
val FrostLight: MatutineColors
val FrostDark: MatutineColors
fun MatutineColors.toColorScheme(): ColorScheme
fun contrastRatio(a: Color, b: Color): Double   // WCAG 2.2, used by the test
```

Values are exactly `DESIGN.md` §Colors. `ContrastTest` in `commonTest` asserts every row of the verified pairs table.

#### `MatutineType`

- **File:** `ui/theme/MatutineType.kt`.

```kotlin
@Immutable class MatutineType(
    val masthead: TextStyle, val lead: TextStyle, val typewriterName: TextStyle,
    val secondary: TextStyle, val title: TextStyle, val barTitle: TextStyle, val note: TextStyle,
    val sub: TextStyle, val section: TextStyle, val briefing: TextStyle, val reading: TextStyle,
    val ui: TextStyle, val control: TextStyle, val controlStrong: TextStyle, val meta: TextStyle,
    val key: TextStyle, val deckLead: TextStyle, val rowTitle: TextStyle, val input: TextStyle,
    val time: TextStyle, val stamp: TextStyle,
)
@Composable fun rememberMatutineType(widthClass: WidthClass): MatutineType
fun MatutineType.toTypography(): Typography
```

Values are exactly `DESIGN.md` §Typography. Styles carry no colour. Headlines use `LineBreak.Heading`, prose `LineBreak.Paragraph`. `section` is uppercase at the call site (`text.uppercase()`), not in the style.

#### Spacing, shapes, elevation, motion

| File | Content |
|---|---|
| `ui/theme/MatutineSpacing.kt` | `object Space { s1 = 4.dp … s20 = 80.dp }`, `controlHeight()`, `fieldHeight()`, `gutter()`, `contentMaxWidth()` |
| `ui/theme/MatutineShapes.kt` | `object MatutineShapes { xs, sm, md, lg, full }` and the Material 3 `Shapes` |
| `ui/theme/MatutineElevation.kt` | `Modifier.lift(shape)`, `Modifier.pop(shape)`: the two shadows with `shade` |
| `ui/theme/MatutineMotion.kt` | Durations and easings from `DESIGN.md` §Motion; `@Composable fun <T> tween(token)` that returns `snap()` when `LocalReducedMotion` is true; `expect fun prefersReducedMotion(): Boolean` |
| `ui/theme/WidthClass.kt` | `enum class WidthClass { Compact, Medium, Expanded }`, `enum class InputKind`, `rememberWidthClass()` |
| `ui/theme/Modifiers.kt` | `readingMeasure(style)`, `focusRing(shape)`, `hoverTint(shape, interactionSource)`, `minTouchTarget()` |

`prefersReducedMotion()` actuals: Android reads `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`; web reads `matchMedia("(prefers-reduced-motion: reduce)")`; Desktop returns false.

`readingMeasure(style)` measures the advance of "0" in `style` with `rememberTextMeasurer()` and applies `widthIn(max = 65 × advance)`.

### 3.2 Icons

#### `MatutineIcons`

- **File:** `ui/icons/MatutineIcons.kt`. Licence note `files/licenses/lucide-ISC.txt`.
- `ImageVector`s on a 24dp grid, 1.75dp round-capped stroke, `ink` by default (they take `LocalContentColor`).
- Set: `Sliders`, `Refresh`, `Keyboard`, `More`, `Check`, `Plus`, `Back`, `Chevron`, `Alert`, `Sun`, `Moon`, `Monitor`, `Open`, `Circle`, `CheckCircle`, `Close`, `Trash`, `Calendar`, `Phone`, `Up`, `Down`, `Tag`, `Rss`.
- Rendered sizes: 20dp in buttons and rows, 16dp inside keycaps and chips, 24dp in the bottom sheet.

### 3.3 Actions

#### `PrimaryButton`, `SecondaryButton`, `QuietButton`

- **File:** `ui/components/Buttons.kt`. **Replaces:** raw `Button`, `OutlinedButton`, `TextButton` call sites and the typewriter's hand-built Discard `Box`.

```kotlin
@Composable fun PrimaryButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    icon: ImageVector? = null, enabled: Boolean = true, busy: Boolean = false,
    shortcut: KeyShortcut? = null, fillWidth: Boolean = false,
)
// SecondaryButton and QuietButton: same parameters.
data class KeyShortcut(val key: Key, val ctrl: Boolean = false, val alt: Boolean = false,
                       val shift: Boolean = false, val label: String)   // label: "Ctrl Enter"
```

| Part | Primary | Secondary | Quiet |
|---|---|---|---|
| Fill | `ink` | none | none |
| Edge | none | 1dp `border` | none |
| Label | `bg`, `controlStrong` (15sp 600) | `ink`, `control` | `ink`, `control` |
| Hover | `ink` mixed with 14% `bg` | `surf` | `surf` |
| Pressed | `ink` mixed with 24% `bg` | `press` | `press` |
| Disabled | `rule` fill, `ink2` label | `rule` edge, `ink2` label | `ink2` label |
| Shape, height | `full`; `controlHeight` | same | same |
| Padding | 16dp sides; 12dp on the icon side | same | 12dp sides |
| Icon | 20dp, 8dp before the label | same | same |

- **Busy:** label and width unchanged; the icon slot shows `BusySpinner(16.dp)` (or replaces the icon); clicks are ignored; `semantics { disabled() }`. Progress is announced by the screen's status text, not by the button.
- **Shortcut:** when set and the key layer is active, a `KeyHint` appears at the end of the label while hints are visible, and a `ShortcutTooltip` reads "Press" followed by the keycaps.
- **Adaptive:** `fillWidth` is used only in Compact footers.
- **Accessibility:** `Role.Button`, label = text.

#### `AppIconButton`

```kotlin
@Composable fun AppIconButton(
    icon: ImageVector, contentDescription: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true, shortcut: KeyShortcut? = null,
)
```

48dp circle on touch, 40dp on pointer, 20dp icon in `ink`, hover `surf`, pressed `press`. `contentDescription` is required and never empty.

#### `KeyHint`

- **File:** `ui/components/KeyHint.kt`.

```kotlin
@Composable fun KeyHint(keys: List<String>, modifier: Modifier = Modifier, alwaysVisible: Boolean = false)
```

Keycaps: 24dp tall, min width 24dp, 6dp horizontal padding, `xs` corners, `key` fill, `ink2` label in `key` style; 4dp between caps; arrow names render the `Up` and `Down` icons at 16dp. Visible only when `LocalKeyHints.current.visible` or `alwaysVisible` (the `/` cap on the command field). Fades over `motion.fast`. `clearAndSetSemantics {}`: hints are decoration; the action's own label is what assistive tech reads.

#### `ShortcutTooltip`

```kotlin
@Composable fun ShortcutTooltip(shortcut: KeyShortcut, content: @Composable () -> Unit)
```

Pointer only. Shows after 400ms of hover, or at once on keyboard focus, above the control with 8dp offset: `inverseSurface` (`ink`) fill, `sm` corners, 6dp × 10dp padding, "Press" in `key` style in `bg`, followed by the keycaps. Inside the tooltip, keycaps use an `ink2` fill with `bg` labels (6.77:1 light, 9.16:1 dark). Hides on pointer exit, press or Escape. Not shown on touch. Built on Material 3 `TooltipBox` if its delay can be set on 1.12.0-alpha03; otherwise a `Popup` (decided in 1.10).

### 3.4 Inputs

#### `AppTextField`

- **File:** `ui/components/AppTextField.kt`. **Replaces:** `newsprintField`, `adminField`, `labeledField`, the inline calendar and notification fields, `TopicLine`.
- Keep it a top-level composable, never an inline lambda at a call site (the existing comment records an Android text-layout crash with an inline field).

```kotlin
@Composable fun AppTextField(
    value: String, onValueChange: (String) -> Unit, label: String,
    modifier: Modifier = Modifier,
    error: String? = null, help: String? = null, placeholder: String? = null,
    password: Boolean = false, keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done, onDone: (() -> Unit)? = null,
    enabled: Boolean = true, readOnly: Boolean = false, showLabel: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
)
```

| Part | Spec |
|---|---|
| Label | `meta` (14sp 500) `ink`, 8dp above the field. `showLabel = false` keeps it as the semantic label only (day lines) |
| Field | `BasicTextField` with a decoration box: `field` fill, 1dp `border`, `sm` corners, `fieldHeight`, 14dp sides, `input` style, `sig` caret |
| Placeholder | `input` in `ink2` |
| Focus | Edge turns `ink`, plus a 1dp `ink` inner ring (2dp total). No `sig` ring on fields; the caret is the signal |
| Error | Alert icon (16dp) and the sentence in `sig` `meta`, 8dp below; the edge stays `border`; `semantics { error(message) }` |
| Help | `ui` (15sp) `ink2`, 8dp below, capped by `readingMeasure`. Error replaces help while shown |
| Password | `PasswordVisualTransformation()`, `KeyboardType.Password`, no reveal control |
| Read-only | No edge, no fill, `ink` value: used for "AI provider" |
| Width | Fills its column (max 640dp in Settings) |

States: rest · hover (edge `ink2`) · focus · error · disabled (`rule` edge, `ink2` text) · read-only.

#### `AddField`

```kotlin
@Composable fun AddField(
    label: String, addContentDescription: String, onAdd: (String) -> Boolean,
    modifier: Modifier = Modifier, placeholder: String? = null, error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text, busy: Boolean = false,
)
```

An `AppTextField` and an `AppIconButton(Plus)` 8dp apart, the button with a 1dp `border` edge. Enter or the button calls `onAdd(text.trim())`; the field clears when it returns true and keeps the text when it returns false. Blank text does nothing. While `busy` the button shows `BusySpinner`. Uses: "Add a task", "Add a feed", "Add a calendar link", "Add your own topic".

#### `CheckRow`

- **Replaces:** `TaskRow` and its 16dp square.

```kotlin
@Composable fun CheckRow(
    text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true,
)
```

Row min height = `controlHeight`; 22dp box with 1.5dp `border`, `xs` corners; 12dp gap; text in `reading`. Checked: `ink` box, check drawn in `bg` over `motion.check`, text struck through in `ink2`. Hover fills a `md` shape in `surf` that bleeds 8dp each side. `Modifier.toggleable(role = Role.Checkbox)` on the whole row.

#### Chips (`ui/components/Chips.kt`)

```kotlin
@Composable fun ToggleChip(label: String, selected: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier)
@Composable fun RemovableChip(label: String, onRemove: () -> Unit, removeContentDescription: String, modifier: Modifier = Modifier)
@Composable fun SummaryChip(label: String, own: Boolean = false)
@Composable fun ChipSummaryRow(chips: List<Pair<String, Boolean>>, emptyLabel: String,
                               contentDescription: String, onClick: () -> Unit, max: Int = 6)
```

| Chip | Spec |
|---|---|
| `ToggleChip` | `full`, `controlHeight`, 1dp `border`, `Plus` icon 16dp then label in `control`. Selected: `ink` fill, `bg` label, `Check` icon. Role checkbox |
| `RemovableChip` | `full` on `glide`, no edge, label then a 40dp (touch 48dp target) round `Close` button |
| `SummaryChip` | `full`, 32dp tall, `surf` fill (`glide` when `own`), `meta` label |
| `ChipSummaryRow` | A full-width row button: up to `max` chips in a `FlowRow` (8dp gaps), then `+n`, then a `Chevron`. Empty shows `emptyLabel` ("No topics yet"). One focus stop; `contentDescription` lists the topics |

#### `SegmentedChoice` and `RadioPills`

```kotlin
@Composable fun <T> SegmentedChoice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit,
                                    contentDescription: String, modifier: Modifier = Modifier, fillWidth: Boolean = false)
@Composable fun <T> RadioPills(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit,
                               modifier: Modifier = Modifier)
```

Track: `surf`, `full`, 3dp padding. Options: 36dp pills (44dp when `fillWidth` on touch, still a 48dp target) in `control` `ink2`. Selected: `field` fill with `elevation.lift`, `ink` label at 600. `RadioPills` adds the 18dp radio ring in `border` with a 9dp `ink` dot when on, and the label above in `meta`. Both are `selectableGroup()` with `Role.RadioButton` per option; arrow keys move the selection on pointer platforms. `RadioPills` renders nothing when `options.size < 2` (D14).

#### `AppSwitch`

```kotlin
@Composable fun AppSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String?,
                          modifier: Modifier = Modifier, enabled: Boolean = true)
```

44 × 26dp track, 1.5dp `border` edge, `field` fill, 18dp thumb in `border`. On: `ink` track, `bg` thumb, thumb slides over 200ms (`motion.standard`). With a label, the whole row is the toggle (`Role.Switch`), label in `control` at the start, switch at the end. Used from Epic 9 ("Use this source").

### 3.5 Structure and feedback

#### `SectionHeader`, `GroupHeader`, `SubHeader`

- **File:** `ui/components/Headers.kt`. **Replaces:** `SectionLabel`, the ad hoc Settings and Interests titles.

```kotlin
@Composable fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null)
@Composable fun GroupHeader(text: String, modifier: Modifier = Modifier, keyHint: String? = null,
                            trailing: (@Composable () -> Unit)? = null)
@Composable fun SubHeader(text: String, modifier: Modifier = Modifier)
```

| Header | Style | Spacing | Use |
|---|---|---|---|
| `SectionHeader` | `section`, uppercase, `ink` | 32dp above, 12dp below | Briefing, Calendar, Tasks |
| `GroupHeader` | `title` (Newsreader 24sp 600) | 32dp above (first group: 0), 16dp below; a `rule` hairline 32dp above every group but the first | Settings and Admin groups, the two Interests questions |
| `SubHeader` | `sub` (Grotesk 16sp 600) | 24dp above, 8dp below | News, Calendars, With these topics, Keys |

All three set `semantics { heading() }`. `trailing` holds a `SavedIndicator`. `keyHint` shows the group's number key on pointer platforms.

#### `DataCard`

```kotlin
@Composable fun DataCard(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(Space.s5),
                         content: @Composable ColumnScope.() -> Unit)
```

`surf` fill, `md` corners, 20dp padding, no edge, no shadow, 16dp vertical gap between children. Used for the Interests preview, the CalDAV account form and the empty source line. Rule: a `DataCard` never contains another `DataCard`, never wraps a story, and never appears in an equal-tile grid. A `DataCard` may not contain a `Notice`.

#### `Hairline`

1dp `rule`. `HorizontalDivider(thickness = 1.dp, color = rule)`. Vertical hairlines are not used (the rail is set apart by space; this removes the `VerticalDivider` height bug).

#### `EmptyStateView`

```kotlin
enum class EmptyKind { Inline, Full }
@Composable fun EmptyStateView(
    message: String, modifier: Modifier = Modifier, kind: EmptyKind = EmptyKind.Inline,
    title: String? = null, icon: ImageVector? = null, tone: Tone = Tone.Neutral,
    action: (@Composable () -> Unit)? = null,
)
enum class Tone { Neutral, Error }
```

| Kind | Spec |
|---|---|
| Inline | One line in `ui` (15sp) `ink2`, 8dp vertical padding. "No stories yet.", "No events today.", "No tasks yet.", "No feeds yet. …", "No calendars yet." |
| Full | Centered in the content area, max 400dp wide: optional 48dp `Monogram` with `icon` (on `glide`; `sig` icon when `Tone.Error`), optional `title` in `title`, `message` in `ui` `ink` (error) or `ink2`, 24dp, then `action`. Vertically centered in the viewport below the bar |

`Tone.Error` sets `liveRegion = Assertive` on the message.

#### `Notice`

```kotlin
@Composable fun Notice(message: String, modifier: Modifier = Modifier,
                       actionLabel: String? = null, onAction: (() -> Unit)? = null)
```

1dp `sig` edge, `md` corners, 12dp × 16dp padding, `Alert` icon 20dp in `sig`, message in `ui` `ink`, then a `QuietButton` with an underlined label (`Settings` or `Admin`). `liveRegion = Polite`, role alert semantics through `semantics { liveRegion }` and the message. Never inside a `DataCard`. Max width `readingMeasure(ui)`.

#### `UndoNotice`

```kotlin
@Composable fun UndoNotice(message: String, onUndo: () -> Unit, onExpire: () -> Unit,
                           modifier: Modifier = Modifier, durationMillis: Long = 8_000)
```

An inline bar under the list it belongs to: `surf` fill, `md` corners, 8dp × 16dp padding, message in `ui` `ink`, `QuietButton("Undo")` at the end. Expires after 8s; the timer pauses while the bar has hover or focus. `liveRegion = Polite`. Pointer: Ctrl Z while it shows calls `onUndo`.

#### `SavedIndicator`

```kotlin
@Composable fun SavedIndicator(visible: Boolean, eventKey: Any?, modifier: Modifier = Modifier)
```

`Check` 16dp in `ink` plus "Saved." in `meta` `ink2`. Appears when `visible` is true and `eventKey` changed, then fades after 2.2s (`motion.standard`). Under reduced motion it disappears without a fade. Announced once (`liveRegion = Polite`).

#### `SkeletonBlock` and `BusySpinner`

```kotlin
@Composable fun SkeletonBlock(width: Dp?, height: Dp, modifier: Modifier = Modifier, shape: Shape = MatutineShapes.xs)
@Composable fun BusySpinner(size: Dp = 16.dp, modifier: Modifier = Modifier)
```

Skeleton: flat `surf`, opacity pulses 1 → 0.6 → 1 over 1.6s; static under reduced motion. No shimmer. The skeleton's container has `semantics { progressBarRangeInfo = Indeterminate }` once, not per block. Spinner: a 1.75dp ring arc in `LocalContentColor` on a `rule` track, 1.1s linear rotation; under reduced motion a static three-quarter arc.

### 3.6 Shell (`ui/components/shell/`)

#### `AdaptiveAppShell`

```kotlin
@Composable fun AdaptiveAppShell(
    bar: @Composable ShellScope.() -> Unit,
    modifier: Modifier = Modifier,
    footer: (@Composable ShellScope.() -> Unit)? = null,
    keys: List<KeyBinding> = emptyList(),
    commands: CommandSource = CommandSource.None,
    scrollState: ScrollState = rememberScrollState(),
    maxContentWidth: Dp = contentMaxWidth(),
    content: @Composable ShellScope.() -> Unit,
)
interface ShellScope {
    val widthClass: WidthClass; val inputKind: InputKind; val gutter: Dp
    val scrollState: ScrollState; val contentWidth: Dp
    fun openMore(); fun focusCommandField()
}
data class KeyBinding(val shortcut: KeyShortcut, val label: String, val enabled: Boolean = true, val run: () -> Unit)
```

| Responsibility | Spec |
|---|---|
| Ground | `bg` behind everything, edge to edge |
| Bar | `bar` slot pinned at the top, outside the scroll, padded for `WindowInsets.statusBars` |
| Content | `Column(verticalScroll(scrollState))`, centered, `widthIn(max = maxContentWidth)`, horizontal `gutter`, 80dp bottom padding (plus the footer height when one exists) |
| Footer | `footer` slot pinned at the bottom, padded for `WindowInsets.navigationBars`, `imePadding()` |
| Key layer | `onPreviewKeyEvent` at the root, active when `inputKind == Pointer` (see `KeyLayer`) |
| Popovers | Hosts the command list, menus and the bottom sheet above the bar (layer order in `DESIGN.md`) |
| Back | Registers `PlatformBackHandler` when a screen passes `onBack` through its bar navigation |

Adaptive: gutter and max width from §2; Compact has no key layer, Medium neither, Expanded has it.

#### `AppBar`

```kotlin
sealed interface BarStart {
    data class Mark(val name: String, val docked: Boolean) : BarStart          // front page
    data class Back(val title: String, val contentDescription: String, val onBack: () -> Unit,
                    val shortcut: KeyShortcut? = null) : BarStart              // other screens
}
@Composable fun ShellScope.AppBar(start: BarStart, modifier: Modifier = Modifier,
                                  center: (@Composable () -> Unit)? = null,
                                  actions: @Composable RowScope.() -> Unit = {})
```

| | Compact | Medium | Expanded |
|---|---|---|---|
| Height | 56dp | 56dp | 64dp |
| Inner width | Gutters 16 | Content width, gutters 40 | 1200dp, gutters 48 |
| Start | Mark or Back | Mark or Back | Mark or Back |
| Center | none | none | `CommandField`, max 380dp, centered in the free space |
| Actions | Up to two: a labelled quiet button and `More` | Same | All actions labelled, 8dp apart |

`Mark`: the edition name in `barTitle`, hidden (alpha 0, 8dp lower) until `docked`, then fades and rises over 300ms. A `rule` hairline appears under the bar when docked. `Back`: `AppIconButton(Back)` then the title in `barTitle`; always docked. Bar fill `bg`, no shadow. The bar is a semantic heading container only for `Back` (the title is `heading()`).

`docked` on the front page is `scrollState.value > 70.dp` in px.

#### `FooterBar`

```kotlin
@Composable fun ShellScope.FooterBar(
    primary: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    secondary: (@Composable () -> Unit)? = null,
    note: String? = null,
)
```

Top `rule` hairline, `bg` fill, 16dp vertical padding, content-width row. Compact: `note` (if any) on its own line in `ui` `ink2`, then `primary` with `fillWidth = true`; `secondary` is not shown because the bar's back button does the same thing. Medium and Expanded: `note` at the start, then `secondary` and `primary` at the end, 8dp apart.

#### `MoreActions` (`MoreSheet`, `ActionMenu`)

```kotlin
data class MenuAction(val label: String, val icon: ImageVector, val onClick: () -> Unit,
                      val busy: Boolean = false, val shortcut: KeyShortcut? = null)
@Composable fun MoreActions(actions: List<MenuAction>, contentDescription: String = "More actions")
```

Renders an `AppIconButton(More)` that opens:

| Width class | Surface | Spec |
|---|---|---|
| Compact | `MoreSheet`: Material 3 `ModalBottomSheet` | `pop` fill, `lg` top corners, 32 × 4dp handle in `border`, `scrim`; rows 56dp with a 24dp icon and `control` label, 16dp sides; padded for navigation bars. Closes on a choice, a scrim tap, a drag or back |
| Medium | `ActionMenu`: Material 3 `DropdownMenu` anchored to the button | `pop` fill, `lg` corners, `elevation.pop`, no border, 6dp padding; items 48dp, `sm` corners, active item `glide` |
| Expanded | Not used; actions sit in the bar | — |

Hidden when `actions` is empty. Focus moves into the surface on open and back to the button on close. The button's label is "More actions"; the sheet and the menu are announced by their own containers.

#### `KeyLayer`

- **File:** `ui/components/shell/KeyLayer.kt`.
- Active only on pointer input. Single-character shortcuts (`/`, `?`, `J`, `K`, `A`, `,`, `T`, `1`–`6`) are ignored while a text field has focus. Ctrl and Alt chords and Escape always work.
- `KeyHintState.visible` turns true on the first shortcut press and false on any pointer move over 8dp or any press.
- `?` opens the command list in keys mode. `/` and Ctrl K focus the command field.

#### `CommandField` and `CommandList`

```kotlin
data class Command(val id: String, val label: String, val icon: ImageVector,
                   val shortcut: KeyShortcut? = null, val aliases: String = "", val run: () -> Unit)
fun interface CommandSource { fun commands(query: String): List<Command>; companion object { val None: CommandSource } }
@Composable fun ShellScope.CommandField(source: CommandSource, keys: List<KeyBinding>, placeholder: String = "Type a command")
```

| Part | Spec |
|---|---|
| Field at rest | 44dp pill on `surf`, no icon; 16dp sides; placeholder "Type a command" in `input` `ink2`; a `/` `KeyHint` (always visible) at the end |
| Field open | `field` fill, 1dp `ink` edge plus inner ring, an `Esc` keycap at the end |
| List | Popover under the field, same width (min 380dp): `pop`, `lg`, `elevation.pop`, 6dp padding. Up to 6 rows, 44dp each: 20dp icon, label in `control`, keycaps at the end; active row `glide` with `sm` corners |
| Empty query | The screen's first six commands |
| Matching | Every word of the query appears in label + aliases, case-insensitive. Then the screen's dynamic rows (§4.3) |
| `?` | The list shows "Keys" (`SubHeader`) and the screen's key table instead of commands |
| Keys | Up and Down move the active row, Enter runs it, Esc closes and clears. Pointer hover sets the active row |
| Accessibility | The field's semantic label is "Type a command". List rows are `Role.Button` with their label and shortcut as the description. The active row's label is announced through a `liveRegion = Polite` text node, because Compose has no combo-box role |

The command field runs actions; it never searches the edition's text.

#### `StickyInScroll`

```kotlin
fun Modifier.stickyInScroll(scrollState: ScrollState, topInset: Dp): Modifier
```

For side columns (front-page rail, Settings index, Interests preview, typewriter aside) inside the shell's scrolling column: offsets the column so it stays `topInset` below the bar while its parent row scrolls, and stops at the row's bottom. Applied only when the column is shorter than the viewport.

#### `PlatformBackHandler`

`expect @Composable fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)`. Android: `androidx.activity.compose.BackHandler`. Desktop and web: no-op (Escape is in the key layer).

### 3.7 Paper (`ui/components/paper/`)

#### `Masthead`

```kotlin
@Composable fun Masthead(name: String, date: String, isSample: Boolean, modifier: Modifier = Modifier,
                         nameSlot: (@Composable (String, TextStyle) -> Unit)? = null,
                         dateSlot: (@Composable (String, TextStyle) -> Unit)? = null)
```

- Name in `masthead` (56 / 76 / 96sp) `ink`, `heading()`.
- Date in `meta` `ink2`, 12dp below the name. A blank date is not drawn (no empty gap).
- `SAMPLE EDITION` stamp: 1dp `sig` outline pill, 4dp × 10dp padding, `stamp` style in `sig`, 12dp after the date on the same line (wraps under it on Compact).
- Expanded: date and stamp align to the end of the row, on the name's last baseline.
- `nameSlot` and `dateSlot` let the web wrap them in `LightEditLine`.

#### `StatusLine`

```kotlin
@Composable fun StatusLine(generating: Boolean, modifier: Modifier = Modifier)
```

A 2dp line the width of the content, 16dp below the masthead. At rest: `ink`. Generating: `rule` track with a `sig` segment (30% wide) sweeping across on `motion.sweep`, plus "Setting today's edition." in `ui` 500 `ink` 8dp below, `liveRegion = Polite`, `progressBarRangeInfo = Indeterminate`. When `generating` turns false: the line shows `sig` for 1.1s, then eases back to `ink`. Reduced motion: a static `sig` line while generating; no flash.

#### `EditionSwitcher`

```kotlin
data class EditionChoice(val id: String?, val label: String)   // id null = the morning edition
@Composable fun EditionSwitcher(choices: List<EditionChoice>, currentId: String?,
                                onOpenMorning: () -> Unit, onOpenExtra: (String) -> Unit,
                                modifier: Modifier = Modifier)
```

Shown only when `sameDayExtras` is non-empty or the open edition is an extra. A `FlowRow` of pills (8dp gaps), 16dp below the status line: the first pill is "Today's morning edition", then one pill per extra labelled with `sameDayExtraLabel`. Pills use the `ToggleChip` look without icons; the current one is `ink`-filled. `selectableGroup()`, `Role.RadioButton`. Choosing the current pill does nothing.

#### `StoryBlock`

```kotlin
@Composable fun StoryBlock(story: EditionStory, onOpen: (() -> Unit)?, modifier: Modifier = Modifier,
                           hasCursor: Boolean = false, lightEdit: LightEditHooks? = null)
```

| Rank | Headline | Deck | Top / bottom padding |
|---|---|---|---|
| lead | `lead` (34 / 34 / 52sp) | `deckLead` (18 → 21sp) | 24 / 24dp |
| secondary | `secondary` (23 / 23 / 26sp) | `reading` | 20 / 24dp |
| note | `note` (19sp) | `reading` | 20 / 24dp |

- Source line in `meta` `ink2`, 8dp under the headline; deck 8dp under the source; deck width `readingMeasure`.
- On pointer, an `Enter` `KeyHint` with "Open" in `meta` shows at the end of the source line while hints are visible and the story has the cursor.
- The headline is the link (`onOpen` non-null): hover and `hasCursor` draw an underline from the start over 350ms (1dp `ink`, 3dp under the baseline). `onClickLabel = "Open the story"`. Pointer icon `Hand`.
- `lightEdit` non-null (web): headline, source and deck render as `LightEditLine` and the block is not a link.
- No container, fill, border, shadow or thumbnail. Each `StoryBlock` is a semantic group (`mergeDescendants = false`, `isTraversalGroup = true`) so assistive tech reads headline, source and deck in order.

#### `GlideHighlight`

```kotlin
@Composable fun GlideHighlight(target: Rect?, modifier: Modifier = Modifier, bleed: Dp = 20.dp)
```

Draws a `glide` rectangle with `md` corners behind the target bounds plus `bleed` on each side. Moves between targets on `motion.glide` (position and size together). `null` fades it out over `motion.fast`. Reduced motion: jumps. Drawn under the text in the same scroll container. Used for the front-page story cursor and the typewriter block under the caret.

#### `EventRow`

```kotlin
@Composable fun EventRow(time: String, title: String, modifier: Modifier = Modifier,
                         timeSlot: (@Composable (String, TextStyle) -> Unit)? = null,
                         titleSlot: (@Composable (String, TextStyle) -> Unit)? = null)
// The slots let the web wrap time and title in LightEditLine.
```

Time in `time` (Grotesk 15sp 600, `tnum`) `ink` in a 56dp column, 12dp gap, title in `reading` `ink`. 12dp vertical padding; `Hairline` between rows.

#### `SourceRow` and `Monogram`

```kotlin
@Composable fun Monogram(text: String? = null, icon: ImageVector? = null, size: Dp = 40.dp)
@Composable fun SourceRow(
    name: String, meta: String, modifier: Modifier = Modifier,
    monogram: @Composable () -> Unit, expanded: Boolean = false, onToggle: (() -> Unit)? = null,
    error: Boolean = false, busy: Boolean = false, paused: Boolean = false,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    panel: (@Composable ColumnScope.() -> Unit)? = null,
)
```

- `Monogram`: `glide` circle, two initials in `meta` 600 `ink`, or a 20dp icon.
- `SourceRow`: min height 64dp; monogram, 12dp, name in `rowTitle`, meta in `meta` `ink2` below it; `trailing` (weight segment on pointer, Epic 9) before a `Chevron` that turns 90° when expanded. `error`: meta shows the `Alert` icon and the error sentence in `sig`. `busy`: `BusySpinner` and "Reading the feed." in the meta. `paused`: name and monogram at 60% opacity, meta "Paused. It isn’t read for the next edition."
- `panel`: shown under the row when `expanded`, 16dp gap between children, aligned with the name.
- Rows are separated by `Hairline`. Hover: `surf` shape with `md` corners bleeding 8dp. `onToggle` makes the top line a button with `stateDescription` "Expanded" / "Collapsed" and `Role.Button`.

#### `LightEditLine` (existing, restyled)

- **File:** `edition/LightEditLine.kt` (public, kept).
- Rest: plain text in the slot's style. Pointer hover: `surf` fill, `sm` corners, bleeding 6dp; pointer icon `Text`.
- Editing: the same text style in a `BasicTextField` on `field`, 1dp `ink` edge plus inner ring, `sm` corners, `sig` caret. Commit on blur, as today.
- Status row under the edited block: `SavedIndicator`, or the error ("Couldn't save. Your text is still here.") in `sig` with `Alert` and a `QuietButton("Discard")`.

## 4. Screen blueprints

One entry per surface in `app-ui-inventory.md` §3 (S1–S11). Each entry has the contract (what it calls), wireframes, the hierarchy changes, the UX reasoning, and a state checklist. Wireframes are schematic: `[Label]` is a button, `( )` a chip or pill, `[ ... ]` a field, `===` the 2dp ink rule, `---` a hairline, `#` a skeleton block, `*` the docked edition name.

Every blueprint keeps the screen's current routes, callbacks and view-model state. Where a row says "calls", the callback already exists unless §1.4 lists it.

### 4.1 S1 Front page

- **Files:** `edition/EditionScreen.kt` (rebuilt on `AdaptiveAppShell`), new `edition/EditionStates.kt` for the non-ready states, `edition/EditionLayout.kt` (new width rules), `ui/components/paper/*`.
- **Callers:** `MatutineApp` (Android, Desktop), `ServerPaperApp` (web).
- **Mode:** Read. The paper leads; chrome stays quiet.

#### Contract

| Control | Calls | Shown when |
|---|---|---|
| Settings (bar) | `onOpenSettings` | `!readOnly` |
| Admin (bar) | `onOpenAdmin` | `onOpenAdmin != null` (web) |
| More → New edition now | `onNewEditionNow` | `!readOnly`, state `Ready`; busy while `generating` |
| More → Typewriter (Medium); bar Typewriter (Expanded) | `onOpenTypewriter` | `onOpenTypewriter != null` and state `Ready` |
| More → Interests | `onOpenInterests` | `menuShowsInterests` (new, default false; `MatutineApp` passes `!serverConfigured`) |
| "What do you want to read about?" line | `onOpenInterests`; on web `onOpenAdmin` (D16) | `showNoTopicLine` |
| Notice action "Settings" / "Admin" | `onOpenSettings` / `onOpenAdmin` | `notice` not blank and the target exists |
| Edition switcher pills | `onOpenMorning`, `onOpenExtra(id)` | `sameDayExtras` non-empty or the open edition is an extra |
| Headline | `openUrl(story.sourceUrl)` (unchanged, direct) | `lightEdit == null` and the URL is not blank |
| Task row | `onToggleTask(index)` | always; disabled when `tasksReadOnly` |
| Add a task | `onAddTask(title)` | `!tasksReadOnly` |
| "Calendar permission is off." | `onOpenCalendarPermission` | `calendarPermissionOff` |
| Try again (sample failed) | `onRetrySample` | `SampleLoadFailed` |
| Light edit lines, Discard | `LightEditHooks` | `lightEdit != null` (web) |

`editionLayoutId` stays a parameter and is still read through `editionForceSingleColumnForLayout`; with D3 the width class, not the platform flag, decides columns. Until a second layout exists, the only layout id draws the layout below.

#### Bar per width class

| | Compact | Medium | Expanded |
|---|---|---|---|
| Android | `*` · [Settings] · More (sheet: New edition now, Interests) | `*` · [Settings] · More (menu) | `*` · [New edition now] · [Settings] (no command field on touch) |
| Desktop | — (window minimum is 720dp) | `*` · [Settings] · More (menu: Typewriter, New edition now, Interests) | `*` · command field · [Typewriter] · [New edition now] (secondary) · [Settings] |
| Web | `*` · [Admin] | `*` · [Admin] | `*` · command field · [Admin] |

Settings and Admin are quiet buttons with the `Sliders` icon and their label. New edition now is a secondary button with `Refresh`; Typewriter a quiet button with `Keyboard`. On Android at Expanded the actions are inline because there is room, but no command field (touch).

#### Wireframes

Compact (Android, 412dp), sample edition:

```text
+--------------------------------------------+
|                         [Settings]   (:)   |  bar 56dp; * docks at the start after 70dp of scroll
+--------------------------------------------+
| Matutine                                   |  masthead 56sp
| Wednesday, 2 December 2026                 |  meta, ink2
| (SAMPLE EDITION)                           |  stamp, sample only
| ========================================== |  status line (sweeps while generating)
| Setting today's edition.                   |  only while generating
| [! That feed didn't load.      Settings ]  |  notice, only with a notice
| (Today's morning edition) (Extra: ...)     |  switcher, only with extras
|                                            |
| BRIEFING                                   |
| Central banks held rates and signalled ... |  briefing 19/30, max 65ch
| Summary assembled from headlines.          |
| ========================================== |  page rule
| Central banks signal a longer pause        |  lead 34sp
| on rates                                   |
| Sample Wire                                |
| Deck text in Source Serif, 18sp ...        |
| ------------------------------------------ |
| Tech firms outline cautious hiring plans   |  secondary 23sp
| Sample Herald                              |
| ------------------------------------------ |
| Brief: Transit upgrades set for weekend    |  note 19sp
| City Desk                                  |
|                                            |
| CALENDAR                                   |
| 09:30  Team standup                        |
| ------------------------------------------ |
| 12:30  Lunch with Alex                     |
|                                            |
| TASKS                                      |
| No tasks yet.                              |
| Add a task                                 |
| [                                  ]  (+)  |
+--------------------------------------------+
```

Medium (720dp column):

```text
+------------------------------------------------------------+
|                                        [Settings]   (:)    |
+------------------------------------------------------------+
|   Matutine                                       (76sp)    |
|   Wednesday, 2 December 2026   (SAMPLE EDITION)            |
|   ======================================================   |
|   BRIEFING                                                 |
|   Briefing text, max 65ch ...                              |
|   ======================================================   |
|   Lead headline 34sp ...                                   |
|   ------------------------------------------------------   |
|   Secondary ...                                            |
|   ------------------------------------------------------   |
|   Note ...                                                 |
|                                                            |
|   CALENDAR                    |   TASKS          ✓ Saved.  |  two-up when the column is >= 600dp
|   09:30  Team standup         |   [ ] Call the plumber     |
|   12:30  Lunch with Alex      |   Add a task               |
|                               |   [               ]  (+)   |
+------------------------------------------------------------+
```

Expanded (1440dp window, 1200dp container):

```text
+------------------------------------------------------------------------------------------------------+
| Matutine*        [ Type a command                       / ]   Typewriter  [New edition now]  Settings |
+------------------------------------------------------------------------------------------------------+
|  Matutine                                                          Wednesday, 2 December 2026        |
|  (96sp)                                                                       (SAMPLE EDITION)       |
|  ==================================================================================================  |
|  (Today's morning edition) (Extra: ...)                                                              |
|                                                                                                      |
|  BRIEFING                                                   |     CALENDAR                           |
|  Briefing text, 21/32, max 65ch ...                         |     09:30  Team standup                |
|                                                             |     -------------------------------    |
|  =========================================================  |     12:30  Lunch with Alex             |
|  Central banks signal a longer pause on rates      (52sp)   |                                        |
|  Sample Wire                                  [Enter] Open  |     TASKS                    ✓ Saved.  |
|  Deck, 21/32, max 65ch ...                                  |     [ ] Call the plumber               |
|  ---------------------------------------------------------  |     Add a task                         |
|  Tech firms outline cautious    |  Brief: Transit upgrades  |     [                     ]  (+)       |
|  hiring plans          (26sp)   |  set for weekend  (19sp)  |                                        |
|  Sample Herald                  |  City Desk                |     rail stays in view while the       |
|                                                             |     stories scroll                     |
+------------------------------------------------------------------------------------------------------+
   main column 700dp                                    64dp gap   rail 340dp
```

Width rules at Expanded:

| Window | Rail | Stories after the lead |
|---|---|---|
| 840–1179dp | 300dp | One column if the main column is under 600dp, else two |
| ≥ 1180dp | 340dp | Two columns (left gets the first `(n+1)/2` of the ranked rest, via `storiesForTwoColumns`) |

The lead always spans the main column. Reading and focus order: masthead, stamp, status, notice, switcher, briefing, lead, then the rest in rank order (left column top to bottom, then right), Calendar, Tasks.

#### Hierarchy changes (/distill)

1. Chrome moves out of the paper into a pinned bar. The loose row of text buttons at the top of the scroll is gone, so the actions never scroll away (audit: "Entire page scrolls, including the chrome buttons").
2. One primary chrome action per width class is visible; New edition now moves behind More on Compact and Medium. Settings stays visible because it is the way out of every failure.
3. The masthead becomes the largest thing on the page and the 2dp status line under it replaces the free-floating "Setting today's edition." line; progress lives where the edition will appear.
4. Rank is size and order only: lead 52 / secondary 26 / note 19 at Expanded. Every `StoryBlock` drops its container. Hairlines separate stories after the lead; space separates sections.
5. The rail loses its vertical divider and gains a fixed width and its own scroll position.
6. Section labels lose their role as decoration and become the headings themselves (Briefing, Calendar, Tasks).
7. Errors that used to recolour body text become one `Notice` with a way to fix it.
8. The sample edition's stamp is the only signal colour on a resting sample page.

#### UX reasoning

- **Fitts's law.** Compact actions sit in the top bar at 48dp; the task checkbox target grows from 16dp to the full 48dp row; Add a task has a 48dp add button next to the field. On Expanded, the command field is centered in the bar, the shortest average distance from either column.
- **Hick's law.** The bar shows two choices on phones (Settings, More) and at most three labelled actions on Desktop. The More sheet holds two items. The command list shows six rows at most.
- **Miller's law.** The page groups into four chunks the reader can hold: masthead, briefing, stories, day (Calendar and Tasks). The bundled sample has three stories; a busy edition still reads as lead, then a ranked list.
- **Gestalt.** Proximity: 8–12dp inside a story, 20–24dp between stories, 32dp between sections, 64dp between the main column and the rail. Similarity: one headline face whose size alone encodes rank. Continuity: two story columns read down, then across, matching rank. Common region is used only for the cursor wash and the notice; nothing else on the paper is boxed. Figure and ground: one `bg` ground for paper and chrome.
- **Von Restorff.** The signal appears only on the stamp, the status sweep, errors and focus, so it always means "look here".
- **Doherty threshold.** Task toggles show the drawn check at once (optimistic, rolled back by the existing view-model path on failure); "Saved." follows when `taskSaved` turns true.

#### State checklist

| State | `EditionUiState` | Bar | Body |
|---|---|---|---|
| **Loading skeleton** | `Loading` | Settings only (no More, no Typewriter) | Masthead block (60% wide, masthead height), date block, status line at rest, section-label block, three briefing lines, the page rule, a two-line lead block and its source block; on Expanded a rail with two event rows. Flat `surf`, 1.6s pulse |
| **Empty: no morning edition** | `MissingMorning` | Settings unless `readOnly` | Masthead "Matutine", no date line, status line (sweeping when `generating`, with "Setting today's edition."), `Notice` when `notice` is set. Nothing else: no placeholder sections |
| **Empty: sections** | `Ready` with empty lists | Full | Inline `EmptyStateView`: "No stories yet.", "No events today.", "No tasks yet."; Add a task stays unless `tasksReadOnly` |
| **Empty: no topics** | `Ready`, `showNoTopicLine` | Full | "What do you want to read about?" as a quiet underlined button under the status line |
| **Populated** | `Ready` | Full | As the wireframes |
| **Populated, generating** | `Ready(generating = true)` | New edition now busy (spinner, same label) | Previous paper stays; status line sweeps; "Setting today's edition." |
| **Populated, landed** | `generating` true → false | Full | Status line flashes `sig` for 1.1s |
| **Populated, notice** | `Ready(notice = …)` | Full | `Notice` under the status line with the exact string and the Settings or Admin action |
| **Populated, source notes** | `edition.sourceNotes` non-empty | Full | Each note as a line in `ui` `sig` with `Alert`, under the notice slot |
| **Populated, task saved** | `taskSaved` | Full | `SavedIndicator` in the Tasks header, keyed on the task list |
| **Populated, permission off** | `calendarPermissionOff` | Full | "Calendar permission is off." as a quiet button with `Chevron` above the events |
| **Error: sample failed** | `SampleLoadFailed` | Settings | Full `EmptyStateView`, `Tone.Error`, `Alert` monogram, "The sample edition didn't load.", `PrimaryButton("Try again")` |
| **Error: other** | `OtherError` | Settings (new: today this state has no way out) | Full `EmptyStateView`, `Tone.Error`, the message (default "Couldn't load the edition.") |
| **Error: light edit** (web) | `lightEdit.error` | Admin | Under the edited block: the error in `sig` and `Discard` |

The web never shows `Loading`, `MissingMorning`, `SampleLoadFailed` or `OtherError` (`navigation-map.md` §3.2); the designs exist for Android and Desktop.

#### Keys and commands (pointer)

Front-page keys: `/` or Ctrl K, `?`, J and K (move the story cursor), Enter (open the story with the cursor; on web, start editing its headline), A (focus Add a task), `,` (Settings; Admin on web), T (Typewriter, Desktop), Esc (clear the cursor, close a popover).

Commands: New edition now, Add a task, Settings, Typewriter, Interests, Sources (opens Settings at the Sources group through `initialSection`, see §4.2), the two theme modes that are not current (Android and Desktop). Dynamic rows when the query has two or more characters: up to two "Open: {headline}" (not on web), up to two "Mark done: {task}" or "Mark not done: {task}", and always last "Add a task: “{query}”". Web: Admin, Add a task, Mark done, Add a task: "…".

### 4.2 S2 Settings (Android, Desktop)

- **Files:** `settings/SettingsScreen.kt` (rebuilt), new `settings/SourcesGroup.kt`, `settings/ServerLinkSettings.kt` (unchanged logic).
- **Caller:** `MatutineApp` (`MatutineScreen.Settings`).
- **Mode:** Operate.

#### Contract

Every current parameter keeps its meaning. Additions (§1.4): `feedUrls`, `onAddFeed`, `onRemoveFeed`, `onRestoreFeed`, the same for calendars, `topics` (for the summary row), `showThemePicker`, `initialSection: String? = null`. `MatutineApp` keeps `initialSection` in a `remember`ed variable that the front page's Sources command and the notice action set, and clears it when Settings opens. It is not a route.

| Control | Calls |
|---|---|
| Back (bar), Return to the edition (footer), Esc | `onBack` |
| Generate today's edition (footer), Ctrl Enter | `onGenerate` (still generates and returns to the front page) |
| Save server / Forget server | `onSaveServer` / `onForgetServer` |
| Feed rows, Add a feed, Remove, Undo | `onAddFeed(url)`, `onRemoveFeed(i)`, `onRestoreFeed(i, url)` (6.2). Before 6.2: the single feed field with `onFeedUrlChange` and `onSaveFeed` on Done |
| Calendar link rows, Add a calendar link | Same pattern for calendars |
| CalDAV form | `onCalDav*Change`, `onSaveCalDav` |
| Gemini key | `onGeminiKeyChange`, `onSaveGeminiKey` on Done |
| Interests row | `onOpenInterests` |
| Notification time, text | `onNotificationTimeChange`, `onSaveNotificationTime`, `onNotificationBodyChange`, `onSaveNotificationBody` |
| Theme | `onEditionThemeSelect(id)` with `system`, `light`, `dark` |
| Layout | `onEditionLayoutSelect(id)`; hidden while there is one option (D14) |

#### Groups

| # | Group | Contents | Android | Desktop | Server linked |
|---|---|---|---|---|---|
| 1 | Server | Server address (URL keyboard), Token (password), [Save server] (secondary), [Forget server] (quiet, only with a stored link). Error "Use an http or https address." under the address | ✓ | ✓ | ✓ |
| 2 | Sources | §4.2.1 | ✓ | ✓ | hidden |
| 3 | Briefing | Gemini key (password), help "Without a key, the briefing is assembled from headlines."; "Saved." in the header after Done | ✓ | ✓ | hidden |
| 4 | Interests | `ChipSummaryRow` of the saved topics (own topics and day lines on `glide`), "No topics yet" when empty | ✓ | ✓ | hidden |
| 5 | Notification | Notification time (error "Use a time like 07:00."), Notification text | ✓ | — | ✓ |
| 6 | Appearance | Theme: `RadioPills` Follow system / Light / Dark. Layout: hidden while one option | ✓ | ✓ (Theme) | ✓ |

Groups are numbered in display order after hiding, so the number keys always run 1 to n.

##### 4.2.1 Sources group

Before Epic 9 (multiple addresses, no weight):

```text
Sources                                           ✓ Saved.
News
(BB) feeds.bbci.co.uk                                     >    name = host; meta = the address
     https://feeds.bbci.co.uk/news/rss.xml
--------------------------------------------------------------
(DW) dev-wire.example                                     >
--------------------------------------------------------------
[ Removed dev-wire.example.                        Undo ]     UndoNotice, 8s
Add a feed
[ Feed or website address                          ]  (+)     error: "That feed didn't load."
Calendars
(ph) Phone calendar                                           Android only; meta: "Reads the calendars
     Reads the calendars on this phone.                       on this phone." or the permission line
(ca) calendar.example                                     >
Add a calendar link
[ An .ics address                                  ]  (+)     error: "That calendar link didn't open."
[+ Add a CalDAV account]                                      secondary; opens the DataCard below
+------------------------------------------------------------+
| URL [ https://        ]  Username [      ]  Password [   ] |  DataCard; error "That CalDAV calendar
| [Add account]  [Cancel]                                    |  didn't load."
+------------------------------------------------------------+
```

- Opening a feed or calendar row shows its address and [Remove] (secondary, `Trash`). Remove takes effect at once and shows the `UndoNotice` ("Removed {name}."); Undo restores the address at its old index.
- Adding validates by reading the address through the existing save path. While it reads, the add button shows the spinner. On success the new row appears with meta "New. It joins the next edition." until the next edition. On failure the error shows under the field and the text stays.
- The empty News list shows "No feeds yet. The front page shows the sample edition until you add one." in a `DataCard`; the empty Calendars list shows "No calendars yet." inline (Android always has the phone calendar row, so the line shows only on Desktop).
- The phone calendar row (Android) has no switch (D15). When permission is off, its meta is the existing quiet button "Calendar permission is off.", which calls `openCalendarPermissionSettings`.
- In the CalDAV form, Add account is a secondary button and Cancel a quiet one; the footer's Generate stays the one filled button.
- One CalDAV account, as stored today. Once saved it is a row (Calendar monogram, name = host, meta "CalDAV"); opening it shows the three fields prefilled and [Save account]. There is no Remove for CalDAV until core can clear the account (Epic 9).
- Epic 9 adds the help line "Weight sets how many stories a source may bring to the page. Your topics still decide the order.", the weight segment, Name, Use this source, per-source status and Try again.

#### Wireframes

Compact:

```text
+--------------------------------------------+
| <-  Settings                               |  Back = "Return to the edition"
+--------------------------------------------+
| Server                                     |  GroupHeader 24sp
| Server address                             |
| [                                        ] |
| Token                                      |
| [ ••••••••                               ] |
| [Save server]                              |
| ------------------------------------------ |
| Sources                                    |
| News                                       |
| (BB) feeds.bbci.co.uk                   >  |
| Add a feed                                 |
| [ Feed or website address        ]  (+)    |
| Calendars ...                              |
| ------------------------------------------ |
| Briefing                                   |
| Gemini key                                 |
| [ ••••••••                               ] |
| Without a key, the briefing is assembled   |
| from headlines.                            |
| ------------------------------------------ |
| Interests                                  |
| (Technology) (Finance) (bike) +2        >  |
| ------------------------------------------ |
| Notification ...                           |
| Appearance                                 |
| Theme                                      |
| ((o) Follow system | ( ) Light | ( ) Dark) |
+--------------------------------------------+
| [        Generate today's edition        ] |  sticky footer, full width
+--------------------------------------------+
```

Expanded:

```text
+-----------------------------------------------------------------------------------------------+
| <-  Settings                  [ Type a command                      / ]                       |
+-----------------------------------------------------------------------------------------------+
|                                                                                               |
|   Server       1  |   Server                                                                  |
|  [Sources      2] |   Server address                                                          |
|   Briefing     3  |   [                                                        ]              |
|   Interests    4  |   Token                                                                   |
|   Appearance   5  |   [ ••••••••                                               ]              |
|                   |                                                   [Save server]           |
|  index 210dp,     |   -------------------------------------------------------                 |
|  stays in view,   |   Sources                                                  ✓ Saved.       |
|  active = glide   |   News                                                                    |
|                   |   (BB) feeds.bbci.co.uk                                          >        |
|                   |        https://feeds.bbci.co.uk/news/rss.xml                              |
|                   |   ...                                                                     |
|                   |   form 640dp                                                              |
+-----------------------------------------------------------------------------------------------+
|                                               [Return to the edition]  [Generate today's edition] |
+-----------------------------------------------------------------------------------------------+
     index 210 + 64 gap + form 640, centered in 1200
```

Medium: the Compact layout in a centered 640dp column, with the footer's secondary and primary buttons in one row.

#### Hierarchy changes (/distill)

1. One flat form becomes up to six named groups with 24sp titles and hairlines between them.
2. Generate today's edition moves from the end of a long scroll to a pinned footer.
3. The Interests "row" that was easy to miss becomes a summary of the reader's actual topics.
4. Labels (14sp 500), values (16sp), help (15sp `ink2`) and errors (14sp `sig` with an icon) get four distinct styles instead of one 16sp body style.
5. "Selected" text rows become radio pills with a visible dot.
6. The single-option Layout picker disappears until it has a second option.
7. Field edges change from `ink` to `border`; focus gets the 2dp ink ring.

#### UX reasoning

- **Fitts's law.** The primary action is pinned at the bottom (thumb zone on phones, end of the reading path on Desktop); every field is 48dp on touch; the add buttons sit at the end of their field.
- **Hick's law.** At most six groups, each with one job; the index on Expanded turns a long scroll into one choice of six.
- **Miller's law.** Six groups at most; the summary row shows six chips and "+n".
- **Gestalt.** Common region only for the CalDAV form and the empty-feeds line (`DataCard`); proximity groups label, field and help (8dp) apart from the next field (16dp) and the next group (32dp plus a hairline). The index and the form align on the same top line.
- **Jakob's law.** Back at the start of the bar, Save on Enter, master-detail settings on Desktop: the layout people already know from system settings.

#### State checklist

| State | Design |
|---|---|
| **Loading skeleton** | Not needed: fields are prefilled from `EditionViewModel` init before the screen draws. If the platform reads slowly in future, use `SkeletonBlock`s shaped as label + field per group |
| **Empty** | No feeds: the `DataCard` line. No calendars: "No calendars yet." No topics: "No topics yet" chip. Empty fields show their placeholders |
| **Populated** | As the wireframes |
| **Error** | Field errors inline with `Alert`, previous value kept; add errors under the add field, text kept; Remove has Undo instead of a confirmation |
| **Saved** | `SavedIndicator` in the group header after a successful save (Sources, Briefing, Interests return) |
| **Server linked** | Sources, Briefing and Interests hidden; Forget server shown; numbering follows the visible groups |

#### Keys and commands (pointer)

Keys: 1–n jump to a group (focus moves to its header), Ctrl Enter generates, Esc returns to the edition. Commands: Generate today's edition, Return to the edition, each visible group by name, the two theme modes that are not current; dynamic "Go to: {source}" (up to three) and "Add a feed: “{query}”" when the query has a dot and no space.

### 4.3 S3 Interests

- **Files:** `settings/InterestsScreen.kt` (rebuilt), `core/.../edition/TopicMatch.kt` (new public wrapper, 5.2).
- **Callers:** `MatutineApp` (`Interests(returnToSettings)`), `ServerPaperApp` (`WebPaperScreen.Interests`).
- **Mode:** Operate.

#### Contract

| Control | Calls |
|---|---|
| Back (bar), Back (footer), Esc | `onBack` (unchanged: returns to Settings or the front page, or to Admin on web) |
| Any change | `onSaveDraft(topics)` when provided (D6); otherwise the old Save button and `onSave` remain |
| Generate today's edition (footer), Ctrl Enter | `onGenerate` when provided; `MatutineApp` passes `{ viewModel.generate(); screen = Edition }`, web passes the Admin generate path then Edition |

`onSaveDraft` is `(suspend (List<String>) -> Boolean)?`. `MatutineApp` passes `viewModel::saveTopics`; web passes `admin::saveTopics` and updates `adminTopics` on true. The draft still converts with `topicsFromInterests` and rehydrates with `draftFromTopics`, so the saved list has the same shape as today.

#### Layout

| Part | Spec |
|---|---|
| Question 1 | `GroupHeader("What do you want to read about?")` with `SavedIndicator` trailing |
| Choices | Ten `ToggleChip`s in a `FlowRow`, 8dp gaps: Video games, Technology, Biology, Finance, Science, Sports, World news, Culture, Health, Local |
| Own topics | `RemovableChip`s on `glide` after the choices. One own topic until 5.3 (the field replaces it); many after 5.3 |
| Add your own topic | `AddField`, 16dp below the chips |
| Question 2 | `GroupHeader("What should the page notice about your day?")`, a hairline above |
| Help | "Each line counts like a topic until you remove it." |
| Day lines | One `AppTextField` per line (label hidden, semantic label "Day line {n}") with an `AppIconButton(Close, "Remove this line")`; saves on blur or 600ms after typing stops |
| Add another | `SecondaryButton` with `Plus`; appends an empty line and focuses it; an empty line is not saved |
| Preview | `DataCard`: `SubHeader("With these topics")`, then the preview rules below |
| Footer | Note "Topics apply from the next edition.", [Back] (Medium and Expanded), [Generate today's edition] |
| Save failure | "Couldn't save. Your text is still here." in `sig` with `Alert` under the question that changed; the draft stays |

Preview rules (from the prototype; reads the current edition's stories through `previewStories`, ranks nothing, stores nothing):

| Situation | Text |
|---|---|
| No topics | "Pick a topic to see which of today’s stories the next edition would lead with." |
| No story matches | "None of today’s stories match these topics." |
| Matches | "The next edition would lead with" + the best-matching headline in `note` + "Matches “{topic}”" in `meta` `ink2`; then "Then" and up to three more headlines with their matches |
| Topics that match nothing | "No story today matches “{topic}”, “{topic}”." |

Matching uses the core `topicMatches` wrapper over the generator's `topicFit`, so the preview agrees with the generator. Order: most matched topics first, then rank order.

#### Wireframes

Compact:

```text
+--------------------------------------------+
| <-  Interests                              |
+--------------------------------------------+
| What do you want to read about?  ✓ Saved.  |
| (+ Video games) (✓ Technology) (+ Biology) |
| (✓ Finance) (+ Science) (+ Sports)         |
| (+ World news) (+ Culture) (+ Health)      |
| (+ Local) (bike  x)                        |
| Add your own topic                         |
| [                                  ]  (+)  |
| ------------------------------------------ |
| What should the page notice about your     |
| day?                                       |
| Each line counts like a topic until you    |
| remove it.                                 |
| [ Dentist at three               ]   (x)   |
| [+ Add another]                            |
|                                            |
| +----------------------------------------+ |
| | With these topics                      | |
| | The next edition would lead with       | |
| | Central banks signal a longer pause    | |
| | Matches “Finance”                      | |
| +----------------------------------------+ |
+--------------------------------------------+
| Topics apply from the next edition.        |
| [        Generate today's edition        ] |
+--------------------------------------------+
```

Expanded:

```text
+-----------------------------------------------------------------------------------------------+
| <-  Interests                 [ Type a command                      / ]                       |
+-----------------------------------------------------------------------------------------------+
|   What do you want to read about?      ✓ Saved.   |   +---------------------------------+     |
|   (+ Video games) (✓ Technology) (+ Biology)      |   | With these topics               |     |
|   (✓ Finance) (+ Science) (+ Sports) (+ World ... |   | The next edition would lead     |     |
|   (bike  x) (Kotlin  x)                           |   | with                            |     |
|   Add your own topic                              |   | Central banks signal a longer   |     |
|   [                                  ]  (+)       |   | pause on rates                  |     |
|   ---------------------------------------------   |   | Matches “Finance”               |     |
|   What should the page notice about your day?     |   | Then                            |     |
|   Each line counts like a topic until you ...     |   | 1. Tech firms outline ...       |     |
|   [ Dentist at three                 ]   (x)      |   | No story today matches “bike”.  |     |
|   [+ Add another]                                 |   +---------------------------------+     |
|   form 640dp                                      |   preview 320dp, stays in view            |
+-----------------------------------------------------------------------------------------------+
| Topics apply from the next edition.                         [Back]  [Generate today's edition] |
+-----------------------------------------------------------------------------------------------+
```

#### Hierarchy changes (/distill)

1. The two questions become headings (24sp) instead of body text, so the screen reads as two decisions.
2. Save disappears: each change saves and says "Saved." beside its question. Back never loses work (D6).
3. Own topics and day lines become removable items instead of loose unlabeled fields.
4. A preview answers "what will this do?" before the reader generates.
5. Generate moves to the footer, next to the note that topics apply from the next edition.

#### UX reasoning

- **Fitts's law.** Chips are 48dp tall on touch and wrap to the column; remove buttons are 48dp targets; Generate is pinned at the bottom.
- **Hick's law.** Ten fixed choices plus the reader's own: one decision per chip, no nested categories.
- **Miller's law.** Ten choices in three or four visual rows; the preview shows the lead and up to three more.
- **Gestalt.** Similarity: own topics share the `glide` wash with the front-page cursor and the command list, marking them as the reader's own. Proximity: chips, own topics and the add field sit together under question 1; common region (`DataCard`) only for the preview, which is a different kind of content.
- **Feedback (Doherty).** A chip changes at once; "Saved." follows the save; the preview updates with each change.

#### State checklist

| State | Design |
|---|---|
| **Loading skeleton** | Not needed on Android and Desktop (topics come from the view model). On web, Admin has already loaded topics before Interests opens |
| **Empty** | No chips on, no own topics, no day lines: one empty day-line field; preview shows "Pick a topic …". An empty save is allowed |
| **Populated** | As the wireframes |
| **Error** | Save failure under the question; the draft stays; the next change retries |
| **No preview data** | `previewStories` empty: the preview card is hidden |

#### Keys and commands (pointer)

Keys: Enter or Space toggles the focused chip, Ctrl Enter generates, Esc goes back. Commands: Generate today's edition, Back, theme modes; dynamic "Add topic: {choice}" or "Remove topic: {choice}" (up to three) and "Add a topic: “{query}”" when the query is not a choice or an own topic.

### 4.4 S4 Typewriter (Desktop)

- **Files:** `app/desktopApp/src/main/kotlin/hu/toliver/matutine/TypewriterScreen.kt` (rebuilt), `edition/TypewriterPane.kt` (additive fields), new `edition/TypewriterLines.kt` (line roles, `VisualTransformation`), `core/.../EditionTranscript.kt` (4.4 only).
- **Caller:** `MatutineApp` (`MatutineScreen.Typewriter`), Desktop only. Not reachable on Android or web, so no "not available" screen ships.
- **Mode:** Operate, set in the paper's own type.

#### Contract

| Control | Calls |
|---|---|
| Typing | `onTextChange` (local draft, as today) |
| 1s pause | `onPause` (`saveTypewriter`, as today) |
| Ctrl S | `onSaveNow` (new; defaults to `onPause`) |
| Try again (after a failed save) | `onSaveNow` |
| Discard changes | `onDiscard` (`discardTypewriter()`); disabled when `canDiscard` is false |
| Done, Back (bar), Esc | `onEscape` (`escapeTypewriter`: closes only when the save succeeds) |
| Window close | `WindowFlush.saveOpenTypewriter` (unchanged) |

The text is still `EditionTranscript`. Styling is a `VisualTransformation` that never changes offsets, so `render` and `apply` are untouched by the visual work (4.1–4.3).

#### Layout

| Part | Spec |
|---|---|
| Bar | Back (`contentDescription` "Done", Esc) and title "Typewriter"; center: status; end: [Discard changes] (secondary) and [Done] (primary) |
| Status | Empty while typing; `SavedIndicator` after a save; on failure `Alert` + "Couldn't save. Your text is still here." in `sig` + `QuietButton("Try again")`; `liveRegion = Polite` |
| Sheet | Rank gutter 112dp, then the editor. The editor is one `BasicTextField`, `sig` caret, no edge, on `bg` |
| Rank gutter | "Lead", "Secondary", "Note" in `meta` `ink2`, end-aligned 16dp from the editor, at the top of each story's headline line (read from `TextLayoutResult`) |
| Glide | `GlideHighlight` behind the block that holds the caret, bleeding 22dp, 340ms between blocks |
| Aside (≥ 1180dp) | 280dp, 48dp after the sheet, stays in view: `SubHeader("How the typewriter reads the page")` and six lines in `ui` `ink2`, hairlines between |
| Widths | ≥ 1180dp: gutter 112 + editor up to 664 + 48 + aside 280 inside 1200dp. 840–1179dp: gutter 112 + editor up to 700, centered. 720–839dp: gutters 40, gutter 112, editor fills |

Aside lines (approved copy): "A blank line starts a new block." · "Each story is a headline, its source, its text and its link." · "The ranks stay in place. Whichever story is first is the lead." · "Alt ↑ Alt ↓ move the story you’re in." (keycaps) · "Tasks start with [ ] when open and [x] when done." · "It saves a second after you stop typing. Esc saves and goes back to the front page." (keycap).

Line roles (4.2):

| Role | Style |
|---|---|
| Edition name (first line) | `typewriterName` (44sp) |
| Date | `meta` `ink2` |
| `SAMPLE EDITION` | `stamp` in `sig` |
| Section line (Briefing, Calendar, Tasks) | `section` (uppercase as typed) |
| Briefing | `briefing` |
| Headline | By its rank slot: `lead` 34sp, `secondary` 23sp, `note` 19sp (Compact sizes at every width) |
| Source, link | `meta` `ink2` |
| Deck | `reading` |
| Event title / time | `reading` / `time` |
| Task | `reading`; the `[ ]` or `[x]` marker in `ink2`; a done task's text in `ink2` |

#### Wireframe (Expanded, ≥ 1180dp)

```text
+------------------------------------------------------------------------------------------------------+
| <-  Typewriter                       ✓ Saved.                        [Discard changes]   [Done]      |
+------------------------------------------------------------------------------------------------------+
|              |  Matutine                                (44sp)  |   How the typewriter reads the page  |
|              |  Wednesday, 2 December 2026                      |   ---------------------------------  |
|              |  SAMPLE EDITION                                  |   A blank line starts a new block.   |
|              |                                                  |   ---------------------------------  |
|              |  BRIEFING                                        |   Each story is a headline, its      |
|              |  Central banks held rates and signalled ...      |   source, its text and its link.     |
|              |                                                  |   ---------------------------------  |
|         Lead | #Central banks signal a longer pause on rates#   |   The ranks stay in place. ...       |
|              | #Sample Wire                                  #  |   ---------------------------------  |
|              | #Deck text ...                                #  |   [Alt Up] [Alt Down] move the story |
|              | #https://example.com/sample/lead              #  |   you're in.                         |
|              |                                                  |                                      |
|    Secondary |  Tech firms outline cautious hiring plans        |                                      |
+------------------------------------------------------------------------------------------------------+
   gutter 112     editor up to 664 (# = glide wash under the caret's block)   48     aside 280
```

#### Hierarchy changes (/distill)

1. The monospace wall becomes the page in its own type, so editing looks like the result.
2. The margin names each story's rank; the reader sees what a move will do.
3. Discard and Done move from under the text into the bar, with Done as the one filled button.
4. Save state moves into the bar, styled like every other status: chrome face, `sig` for failure, with Try again.
5. The editor gets a measure (700dp) instead of the window's width.

#### UX reasoning

- **Fitts's law.** Done and Discard are in the bar, always in view; Esc and Ctrl S make them zero-distance for the keyboard user this screen is for.
- **Hick's law.** Two buttons; everything else is typing.
- **Miller's law.** The aside holds six rules, the whole format.
- **Gestalt.** Similarity: each line's type tells its role, the same way the front page does. Proximity: blank lines separate blocks, as the transcript format already requires. Continuity: the glide wash moves with the caret from block to block.

#### State checklist

| State | Design |
|---|---|
| **Loading skeleton** | Not needed: the typewriter opens only from a `Ready` edition with the transcript already rendered |
| **Empty** | All text deleted: the editor shows a blank sheet with the caret; the gutter is empty; saving an empty transcript follows today's `apply` behaviour |
| **Populated** | As the wireframe |
| **Error** | Failed save: status shows the error and Try again; Esc and Done stay on the typewriter until a save works (unchanged) |
| **Saved** | "Saved." in the bar, fading after 2.2s |

### 4.5 S5 Desktop tray

- **File:** `app/desktopApp/src/main/kotlin/hu/toliver/matutine/main.kt`, `MatutineTrayIcon.kt`.
- Menu items unchanged: Open, Generate today's edition, Quit. The OS draws the menu.
- Icon: `Tray(icon = rememberVectorPainter(MatutineIcons.Mark))`, the M mark (D11) drawn for 22px. The AWT bitmap is removed.
- States: none of its own. Generate behaves as today (escape the typewriter, generate, show the edition).

### 4.6 S6 Admin (web)

- **Files:** `admin/AdminScreen.kt` (rebuilt), `app/webApp/.../ServerAdminModel.kt` (`loading` state), `app/webApp/.../main.kt` (pass `topics`, `loading`).
- **Caller:** `ServerPaperApp` (`WebPaperScreen.Admin`). **Mode:** Operate.
- Same shell, footer, index and keys as Settings. Bar title "Admin".

#### Groups

| # | Group | Contents (current callbacks) |
|---|---|---|
| 1 | Sources | News: one `SourceRow` per `feedUrls` entry (name = host, meta = address); opening a row shows the address as an `AppTextField` (`onFeedUrlChange(i)`, Done → `onSaveFeed(i)`) and [Remove] (`onRemoveFeed(i)`) with Undo. "Add a feed" `AddField`: `onAddFeed()`, `onFeedUrlChange(last, text)`, `onSaveFeed(last)`. Undo re-adds through the same path, at the end of the list. Calendars: "Calendar link" field (`onCalendarUrlChange`, `onSaveCalendar`) and a CalDAV `DataCard` (URL, Username, Password, Done → `onSaveCalDav`). Errors: "That feed didn't load.", "That calendar link didn't open." |
| 2 | Morning edition | Generation time (error "Use a time like 07:00."), Timezone |
| 3 | Briefing | AI provider (read-only field), Gemini key (password) with the help line |
| 4 | Shared token | Field "Token" (password; today it is plain text) |
| 5 | Interests | `ChipSummaryRow(topics)` → `onOpenInterests` |

Footer: [Return to the edition] (`onBack`), [Generate today's edition] (`onGenerate`). While `generating`: the button is busy with its label unchanged, and the footer note reads "Setting today's edition." (today the label itself changes).

#### Wireframes

Compact:

```text
+--------------------------------------------+
| <-  Admin                                  |
+--------------------------------------------+
| Sources                                    |
| News                                       |
| (BB) feeds.bbci.co.uk                   >  |
| Add a feed                                 |
| [ Feed or website address        ]  (+)    |
| Calendars                                  |
| Calendar link [                          ] |
| +----------------------------------------+ |
| | URL / Username / Password              | |
| +----------------------------------------+ |
| ------------------------------------------ |
| Morning edition                            |
| Generation time [ 07:00 ]                  |
| Timezone [ Europe/Budapest ]               |
| ------------------------------------------ |
| Briefing ... Shared token ... Interests    |
+--------------------------------------------+
| Setting today's edition.                   |  note only while generating
| [ (o) Generate today's edition           ] |
+--------------------------------------------+
```

Expanded: Settings' master-detail layout with the five groups in the index.

#### Hierarchy changes, reasoning

The same changes as Settings (§4.2), plus: the multi-feed list becomes rows with a single add field instead of a stack of editable fields; the token field is masked; Generate keeps its label while busy. Fitts, Hick, Miller and Gestalt reasoning as §4.2; five groups.

#### State checklist

| State | Design |
|---|---|
| **Loading skeleton** | While `loading` (the GET in flight): each group shows `SkeletonBlock`s shaped as label and field; the footer is disabled. Today the defaults show until the GET returns |
| **Empty** | No feeds: the empty `DataCard` line; no topics: "No topics yet" |
| **Populated** | As the wireframes |
| **Error** | Inline field errors (exact strings, including the Admin CalDAV string "That calendar link didn't open."); a failed generate stays on Admin with the busy state cleared |

### 4.7 S7 Token gate (HTML)

- **Files:** `app/webApp/src/webMain/resources/index.html`, `styles.css`, new `tokens.css` (generated values, see 2.7).
- **Mode:** Operate. One field.
- Markup, ids, script, `sessionStorage` key and requests are unchanged. Only styling and two wrapper elements change.

```text
Compact                                   Expanded
+------------------------------+          +------------------------------------------------+
|                              |          |                                                |
|  Matutine                    |          |              Matutine                          |
|                              |          |              Token                             |
|  Token                       |          |              [                         ]       |
|  [                         ] |          |              ! That token doesn't match.       |
|  ! That token doesn't match. |          |              [Continue]                        |
|  [        Continue         ] |          |                                                |
+------------------------------+          +------------------------------------------------+
  16px gutters, full width                  centered column, 400px, vertically centered
```

| Part | Spec |
|---|---|
| Ground | `var(--bg)`; `prefers-color-scheme: dark` switches to the dark tokens |
| Title | "Matutine" in Newsreader 600, 22px, `--ink` (the bar title role); decorative, `aria-hidden` |
| Label | "Token" in Schibsted Grotesk 500, 14px |
| Field | 48px tall below 840px width, 42px above; `--field` fill, 1px `--border`, 12px radius, 16px text, `caret-color: var(--sig)`; focus: `--ink` edge and 1px inner ring |
| Error | `--sig`, alert icon (inline SVG), 14px 500; `role="alert"` (exists) |
| Button | Continue: pill, `--ink` fill, `--bg` label, 600, full width below 840px |
| Focus | `:focus-visible` 2px `--sig` outline, 2px offset |
| Selection | `::selection { background: var(--sel); color: var(--ink) }` |
| Fonts | `@font-face` for the two families from the same TTF files as Compose |

States: boot (spinner, gate hidden) · gate empty, focused · 401 error, value kept · other failure (error cleared) · success (gate hidden).

### 4.8 S8 Web boot spinner

A 24px `BusySpinner` equivalent in CSS: `--rule` track, `--ink2` arc, 1.1s rotation, centered on `--bg`. `prefers-reduced-motion`: a static arc. No text.

### 4.9 S9 OpeningPaperChrome (web Compose)

`EmptyStateView(kind = Full, message = "Reload this page to enter a token.")` centered in the viewport on `bg`, inside `MatutineTheme(ThemeMode.System)`. No button (unchanged behaviour). The line now centers vertically.

### 4.10 S10 Android notification

- Small icon: new `app/androidApp/src/main/res/drawable/ic_stat_matutine.xml`, the M mark as a single-colour vector (white on transparent, as Android requires).
- `setColor(0xFFBA3B14)` (light `sig`); Android tints it for dark shades.
- Title "Matutine" and body text unchanged; content intent unchanged.

### 4.11 S11 Desktop window

- `Window(title = "Matutine", state = rememberWindowState(size = DpSize(1280.dp, 860.dp), position = WindowPosition(Alignment.Center)), icon = rememberVectorPainter(MatutineIcons.Mark))`, and `window.minimumSize = Dimension(720, 560)` in a `LaunchedEffect`.
- Close behaviour unchanged: save an open typewriter, then hide to the tray when one exists, otherwise quit.

### 4.12 Android shell and launcher (not a screen)

- `MainActivity`: `enableEdgeToEdge()` with status-bar icon colour following the theme (dark icons on Frost light, light icons on dark).
- Launcher: adaptive icon with `bg` background, the M mark in `ink` with a 2dp-scaled `sig` line, and a `<monochrome>` layer for themed icons. Replaces the Compose template art in `app/androidApp/src/main/res/`.

## 5. Copy register

### 5.1 Kept exactly

Every string in `app-ui-inventory.md` §6, plus: Settings, Admin, Typewriter, Interests, Today's morning edition, Remove, Add another, Continue, Token, Server address, Gemini key, Notification time, Notification text, Generation time, Timezone, AI provider, Open, Generate today's edition (tray), Quit.

### 5.2 New, approved in rounds two and three

| Where | Strings |
|---|---|
| Bar and commands | "Type a command", "More actions" (accessibility label), "Keys", "Show every key", "Next or previous story", "Open the story", "Add a task", "Close or go back", "Go to a section", "Back", "Interests", "Sources", "Theme: Dark", "Theme: Light", "Theme: Follow system", "Open: …", "Mark done: …", "Mark not done: …", "Add a task: “…”", "Go to: …", "Add a feed: “…”", "Add topic: …", "Remove topic: …", "Add a topic: “…”", "Press" (tooltip) |
| Front page | "Add a task" (task field label) |
| Settings groups and fields | "Server", "Sources", "Briefing", "Interests", "Notification", "Appearance", "Theme", "Layout", "Follow system", "Light", "Dark", "No topics yet" |
| Sources | "News", "Calendars", "Add a feed", "Feed or website address", "Reading the feed.", "New. It joins the next edition.", "No feeds yet. The front page shows the sample edition until you add one.", "Add a calendar link", "An .ics address", "Add a CalDAV account", "Add account", "Cancel", "Phone calendar", "Reads the calendars on this phone.", "No calendars yet.", "Removed {name}.", "Undo", "Name", "Address", "URL", "Username", "Password" |
| Sources, Epic 9 | "Weight sets how many stories a source may bring to the page. Your topics still decide the order.", "Weight", "Less", "Normal", "More", "Up to 2 stories.", "Up to 5 stories.", "Up to 10 stories.", "1 story today", "{n} stories today", "No story today", "{n} events today", "Use this source", "Paused. It isn’t read for the next edition.", "Try again", "Calendar link", "CalDAV" |
| Briefing | "Without a key, the briefing is assembled from headlines." |
| Interests | "Add your own topic", "Each line counts like a topic until you remove it.", "Remove this line", "Topics apply from the next edition.", "With these topics", "The next edition would lead with", "Then", "Matches “…”", "No story today matches …", "Pick a topic to see which of today’s stories the next edition would lead with.", "None of today’s stories match these topics." |
| Typewriter | "Done", "Discard changes", "Lead", "Secondary", "Note", "How the typewriter reads the page" and its six lines |

### 5.3 New in this spec (needs the owner's OK in review)

| String | Where | Why |
|---|---|---|
| "Morning edition" | Admin group | Groups generation time and timezone; a glossary term |
| "Shared token" (group) and "Token" (field) | Admin | The field was "Shared token"; the group now carries that name |
| "Save account" | Settings, saved CalDAV row | Saving edits to the existing account |
| "Expanded", "Collapsed" | Source rows (state descriptions) | Screen readers need the row state |
| "Day line {n}" | Interests (field label for assistive tech) | Day-line fields have no visible label |

### 5.4 Not used in the app

"The typewriter is on Desktop only." and "Android reads the paper. On the web, light edit changes one line at a time." were prototype-only: the route does not exist on Android or web, so nothing shows them.

## 6. Keyboard map

Pointer platforms only (Desktop at any width; web at Expanded). `/`, Ctrl K and `?` need the command field, so they work only at Expanded.

| Key | Front page | Settings, Admin | Interests | Typewriter |
|---|---|---|---|---|
| `/` or Ctrl K | Type a command | Type a command | Type a command | Types the character |
| `?` | Show every key | Show every key | Show every key | Types the character |
| J, K | Next or previous story | — | — | — |
| Enter | Open the story (web: edit its headline) | Open the row | Toggle the topic | New line |
| A | Add a task | — | — | — |
| `,` | Settings (web: Admin) | — | — | — |
| T | Typewriter (Desktop) | — | — | — |
| 1–n | — | Go to a section | — | — |
| Ctrl Enter | — | Generate today's edition | Generate today's edition | — |
| Alt ↑, Alt ↓ | — | — | — | Move the story you're in |
| Ctrl S | — | — | — | Save now |
| Ctrl Z, Ctrl Shift Z | — | Undo a removal (while its Undo bar shows) | — | Undo, redo |
| Esc | Close a popover, clear the cursor | Return to the edition (Admin: same) | Back | Save and return |

New edition now has no single key (it is costly and not undoable). Tab order follows reading order on every screen; the bar comes first, the footer last.

## 7. Accessibility requirements

| Area | Requirement | Check |
|---|---|---|
| Contrast | Every text and UI pair in `DESIGN.md` passes; the `ContrastTest` fails the build otherwise | 1.2, 8.2 |
| Targets | 48dp on Android and web below Expanded; 40dp controls on Desktop and Expanded web; checkbox, chip remove and icon buttons included | 8.2 |
| Focus | Visible 2dp `sig` ring on keyboard focus for every control; focus never lands on decoration (keycaps, the glide wash, skeletons) | 8.2 |
| Order | Assistive and Tab order follow reading order, including the two-column stories and the rail | 3.4, 8.2 |
| Names | Every icon-only button has a label; chips are checkboxes; segments and pills are radio groups; the switch is a switch; headings are headings | each story |
| Live regions | Status line text, "Saved.", notices, Undo bars, typewriter status, command list active row | each story |
| Motion | `prefersReducedMotion()` turns off the sweep, the glide, the check draw, fades and the skeleton pulse | 1.5, 8.2 |
| Text size | Layouts hold at 200% font scale: headlines wrap, the bar title truncates with an ellipsis, buttons grow taller, nothing clips | 8.2 |
| Colour | No information by colour alone (icons and words accompany every state) | 8.2 |
| Web | The token gate works with keyboard only and a screen reader; `lang="en"` stays | 2.7, 8.2 |

## 8. Audit traceability

Each pain point in `app-ui-inventory.md` and where this spec resolves it.

| Pain point | Resolution | Story |
|---|---|---|
| The paper stretches to the window; no measure | 720 / 1200dp containers, `readingMeasure` | 2.1, 3.4 |
| Wide margin and column gap not implemented | Gutters 16 / 40 / 48, gaps 40 and 64 | 2.1, 3.4 |
| Wide type scale never selected | `MatutineType` per width class | 1.3, 3.4 |
| Chrome is a loose row of text buttons | `AppBar` with grouped actions | 2.1, 3.1 |
| `VerticalDivider` height bug | Rail set apart by space, no vertical rule | 3.5 |
| Task checkbox 16dp, short rows on Desktop and web | `CheckRow` with `controlHeight` | 3.5 |
| Unlabeled square task field | `AddField("Add a task")` | 3.5 |
| Loading and errors drop the masthead and switch grounds | Skeleton with masthead shape; one ground; Settings in the bar | 3.3 |
| Light edit has no resting affordance | Hover tint and text cursor | 3.7 |
| Web interests prompt is dead | Opens Admin (D16) | 3.7 |
| Actions scroll away | Pinned bar | 3.1 |
| Settings: one full-bleed column, flat hierarchy | Groups, index, 640dp form, four text roles | 6.1 |
| Three copies of the field | `AppTextField` | 1.11, 6.1 |
| Field edges `ink`, no focus ring | `border` edge, ink focus ring | 1.11 |
| "Selected" rows without a radio | `RadioPills` | 1.12, 6.1 |
| Interests row easy to miss | `ChipSummaryRow` | 6.3 |
| Generate after a long scroll | Pinned footer | 6.1 |
| Interests: questions look like chip labels; no save confirmation | Question headings, autosave with "Saved." | 5.1 |
| Typewriter: window-wide mono, hidden Discard, chrome-less errors | Styled sheet, bar actions, status styles | 4.1, 4.2 |
| Admin: long flat form, plain token, label changes while busy | Groups, password field, stable busy label | 7.1 |
| Token gate is a second design system | Shared tokens, fonts, radii, focus | 2.7 |
| Boot spinner colours match nothing | Tokenised spinner | 2.7 |
| `OpeningPaperChrome` not centered | `EmptyStateView(Full)` | 2.8 |
| Notification and launcher use template art | The M mark | 2.6 |
| Desktop window has no default size | 1280 × 860, minimum 720 × 560 | 2.5 |
| Theme and layout pickers are no-ops | Real theme modes; single-option layout hidden | 1.8, 6.1 |
