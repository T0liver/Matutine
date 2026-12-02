---
status: final
stepsCompleted: [1, 2, 3, 4]
workflowType: epics
scope: ux-redesign
date: 2026-12-02
inputDocuments:
  - DESIGN.md
  - PRODUCT.md
  - _bmad-output/planning-artifacts/ux-redesign-spec.md
  - _bmad-output/planning-artifacts/prds/prd-Matutine-2026-11-07/prd.md
  - _bmad-output/planning-artifacts/epics.md
  - _bmad-output/ui-audit/app-ui-inventory.md
  - _bmad-output/ui-audit/navigation-map.md
  - _bmad-output/ui-audit/current-theme-audit.md
  - _bmad-output/ui-audit/design-variants-preview-3.html
---

# Matutine - UX Redesign Epic Breakdown

## Overview

This document breaks the First Light redesign (variant E, Frost palette) into small, sequential stories. It follows `DESIGN.md` (the look) and `ux-redesign-spec.md` (components, screens and the contract). Epics 1 to 8 are the redesign and end with the final polish and accessibility story. Epic 9 is the multi-source feature designed in round three; it follows the redesign and has its own closing check.

The redesign changes presentation. It keeps every route, view-model member, `EditionUiState` variant, platform flag, copy string, storage format, generation rule and sync path, except for the decisions marked **behaviour** in spec §0 (D4–D10). Each of those sits in its own story so it can be reviewed or dropped alone.

**Paths.** Unless a path starts with a module (`core/`, `server/`, `app/androidApp/`, `app/desktopApp/`, `app/webApp/`), it is relative to `app/shared/src/commonMain/kotlin/hu/toliver/matutine/`.

**Definition of done for every story:**

- `./gradlew check` passes, and the app runs on every platform the story touches.
- No colour literal outside `ui/theme/MatutineColors.kt`; no dp, sp or duration literal in a screen file outside the tokens (`grep` check in review).
- No route, view-model member, `EditionUiState` variant or copy string changes, unless the story says so.
- Every UI story is checked in light and dark at Compact, Medium and Expanded on each platform it touches. Android uses the emulator: follow `.cursor/skills/verify-android-emulator/SKILL.md` (SDK `~/Android/Sdk`, device `Medium_Phone`; inside IntelliJ, use the IDE's run configuration through its MCP server and do not start a second emulator). Desktop is checked at 1440 × 1000 and 720 × 800. The web is checked at 1440, 768 and 390px wide.
- Committed files write `~/Android/Sdk`, never an absolute home-directory path.

**Models.** Each story names the model it is written for. Sonnet 5.5 runs Epics 1 and 2 and every story that needs judgement: spikes, core or view-model changes, and the final verification. Composer 2.5 runs the screen stories that assemble finished components against this spec.

## Requirements Inventory

### Redesign requirements

RD1: Every colour comes from the Frost tokens in `DESIGN.md` through `MatutineTheme.colors`, in light and dark, with the Material 3 `ColorScheme` filled from the same tokens.

RD2: Every text style comes from `MatutineType`, which follows `DESIGN.md` §Typography per width class, using Newsreader, Source Serif 4 and Schibsted Grotesk.

RD3: Spacing, radii, elevation and motion use the `DESIGN.md` tokens: a 4dp grid, five radii, two shadows, never a border and a shadow together, one authored motion.

RD4: Layout adapts by width class (Compact < 600, Medium 600–839, Expanded ≥ 840) on every platform, with the gutters, containers (720dp, 1200dp) and side columns in spec §4.

RD5: The shell has a pinned top bar, a bottom sheet (Compact) or anchored menu (Medium) for secondary actions, and a pinned footer on chrome screens. There is no bottom navigation bar, rail or drawer (D1, D2).

RD6: Pointer platforms get the key layer, the command field, key hints and tooltips (spec §6).

RD7: Shared components in `ui/components` replace every private field, button and row (spec §3).

RD8: Each screen in `app-ui-inventory.md` (S1–S11) follows its blueprint in spec §4, with every state in its state checklist.

RD9: Front-page rank is shown by type size and order only; the client never re-sorts.

RD10: The mark (D11) replaces the template launcher, tray, window and notification art.

RD11: The web token gate and boot spinner use the same tokens and fonts as Compose.

### Non-functional requirements

NFR1: WCAG 2.2 AA in light and dark on all three clients (the contrast pairs in `DESIGN.md`, enforced by a test).

NFR2: Touch targets of 48dp on Android and on the web below Expanded; 40dp controls on Desktop and Expanded web.

NFR3: Keyboard operation with a visible focus ring on Desktop and web; assistive and focus order follow reading order.

NFR4: Reduced motion turns every animation into a state change.

NFR5: Layouts hold at 200% font scale.

NFR6: English only; glossary terms fixed (`PRODUCT.md`).

### Additional requirements

AR1: Routes (`MatutineScreen`, `WebPaperScreen`, the HTML gate) keep their values and transitions (spec §1.1).

AR2: View-model state and `EditionUiState` stay as they are; additions are additive and listed in spec §1.4.

AR3: Storage, generation and sync do not change outside D5, D7, D8 and Epic 9, each in its own story.

AR4: Copy in `app-ui-inventory.md` §6 stays exact; new copy is listed in spec §5.

AR5: Font files are OFL static instances with licence files; icons are Lucide-derived with the ISC notice.

### Requirement coverage map

| Requirement | Stories |
|---|---|
| RD1 | 1.2, 1.7, 2.7 |
| RD2 | 1.1, 1.3, 1.7, 2.8 |
| RD3 | 1.4, 1.5, 1.13 |
| RD4 | 1.6, 2.1, 3.1, 3.4, 3.5, 4.1, 5.1, 6.1, 7.1 |
| RD5 | 2.1, 2.2, 3.1, 6.1 |
| RD6 | 1.10, 2.3, 3.6, 4.1, 6.3 |
| RD7 | 1.9–1.14, 2.1–2.3 |
| RD8 | Epics 3–7 |
| RD9 | 3.4, 4.2, 4.4 |
| RD10 | 2.5, 2.6 |
| RD11 | 2.7, 2.8 |
| NFR1 | 1.2, 8.2 |
| NFR2 | 1.6, 1.10–1.12, 8.2 |
| NFR3 | 1.10, 2.3, 3.6, 8.2 |
| NFR4 | 1.5, 8.2 |
| NFR5 | 8.2 |
| NFR6 | every story |
| AR1 | 2.4, 3.1, 8.2 |
| AR2 | every screen story |
| AR3 | 1.8, 4.4, 5.3, Epic 9 |
| AR4 | every UI story |
| AR5 | 1.1, 1.9 |

## Epic List

| Epic | Goal | Stories | Model |
|---|---|---|---|
| 1 | Theme tokens, typography and the core component library (`ui/theme`, `ui/icons`, `ui/components`) | 1.1–1.14 | Sonnet 5.5 |
| 2 | The adaptive navigation shell and multi-platform window handling | 2.1–2.8 | Sonnet 5.5 |
| 3 | The front page, the highest-impact surface | 3.1–3.7 | Composer 2.5, Sonnet 5.5 for 3.6 |
| 4 | The desktop typewriter | 4.1–4.5 | Composer 2.5 for 4.1, Sonnet 5.5 for 4.2–4.5 |
| 5 | Interests | 5.1–5.3 | Composer 2.5, Sonnet 5.5 for 5.3 |
| 6 | Settings and Sources | 6.1–6.3 | Composer 2.5, Sonnet 5.5 for 6.2 |
| 7 | Web Admin | 7.1–7.2 | Composer 2.5 |
| 8 | Cleanup, final polish and accessibility verification | 8.1–8.2 | Composer 2.5 for 8.1, Sonnet 5.5 for 8.2 |
| 9 | Follow-on feature: sources with weight, name and pause | 9.1–9.5 | Sonnet 5.5, Composer 2.5 for 9.4 |

## Epic 1: Theme tokens, typography and the core component library

The new theme and every shared primitive, built and previewed before any screen changes. When this epic ends, the app still looks like today except that the compatibility shim already paints the old screens in Frost.

### Story 1.1: Add the fonts and run the font spike

As a developer,
I want the three type families as Compose resources,
So that every platform renders the same weights.

**Acceptance Criteria:**

**Given** the font folder has Newsreader Medium, Source Serif 4 Regular and IBM Plex Mono
**When** this story is done
**Then** `newsreader_semibold.ttf`, `schibsted_grotesk_regular.ttf`, `schibsted_grotesk_medium.ttf` and `schibsted_grotesk_semibold.ttf` (static OFL instances) are in `composeResources/font/`
**And** each family's `OFL.txt` is in `composeResources/files/licenses/`
**And** `ui/theme/MatutineFonts.kt` exposes `newsreader()`, `sourceSerif()` and `schibstedGrotesk()` as in `DESIGN.md`, and Source Serif is registered once, at Normal weight
**And** a spike note in the story records whether Schibsted Grotesk applies `fontFeatureSettings = "tnum"` on Android, Desktop and wasm, and which preload API Compose resources 1.12.2 offers on the web
**And** IBM Plex Mono stays in place (8.1 removes it)

**Agent notes:**

- Covers: RD2, AR5.
- Model: Sonnet 5.5.
- Target files: `app/shared/src/commonMain/composeResources/font/*`, `app/shared/src/commonMain/composeResources/files/licenses/*`, `ui/theme/MatutineFonts.kt`.
- Do not: change `theme/MatutineEditionTypography.kt` or any screen. Do not use variable fonts.

### Story 1.2: Define the Frost colour tokens and the contrast test

As a reader,
I want every colour pair to be readable in light and dark,
So that the page passes WCAG AA wherever I read it.

**Acceptance Criteria:**

**Given** the token table in `DESIGN.md` §Colors
**When** `ui/theme/MatutineColors.kt` is added
**Then** `FrostLight` and `FrostDark` hold exactly those values, including `press`, `shade` and `scrim`
**And** `toColorScheme()` fills every Material 3 role as in the `DESIGN.md` mapping table, with `surfaceTint` equal to the surface
**And** `contrastRatio()` implements the WCAG 2.2 formula
**And** `ContrastTest` in `app/shared/src/commonTest/.../ui/theme/` asserts every row of the verified-pairs table (text ≥ 4.5, UI ≥ 3.0) for both themes and fails on any regression
**And** the test also asserts that `sig` on `press` is below 4.5 in light, so the rule "signal never sits on press" stays documented

**Agent notes:**

- Covers: RD1, NFR1, D13.
- Model: Sonnet 5.5.
- Target files: `ui/theme/MatutineColors.kt`, `app/shared/src/commonTest/kotlin/hu/toliver/matutine/ui/theme/ContrastTest.kt`.
- Do not: wire it into `MatutineTheme` yet (1.7). Do not touch `theme/NewsprintColors.kt`.

### Story 1.3: Build the type scale per width class

As a reader,
I want headline sizes that grow with the window,
So that rank reads at a glance on a phone and on a desktop.

**Acceptance Criteria:**

**Given** the hierarchy tables in `DESIGN.md` §Typography
**When** `ui/theme/MatutineType.kt` is added
**Then** `rememberMatutineType(widthClass)` returns every role with the listed face, weight, size, line height and tracking for Compact, Medium and Expanded
**And** `toTypography()` maps the roles to the fifteen Material 3 slots as listed
**And** no `TextStyle` carries a colour
**And** headline roles use `LineBreak.Heading`, prose roles `LineBreak.Paragraph`, and `time` sets `fontFeatureSettings = "tnum"`
**And** the masthead is 56 / 76 / 96sp (D12)
**And** a common test checks the lead, secondary and note sizes per class and that lead > secondary > note in every class

**Agent notes:**

- Covers: RD2, RD9, D12.
- Model: Sonnet 5.5.
- Target files: `ui/theme/MatutineType.kt`, `app/shared/src/commonTest/kotlin/hu/toliver/matutine/ui/theme/MatutineTypeTest.kt`.
- Do not: change `edition/StoryRankSizes.kt` (8.1 deletes it).

### Story 1.4: Add the spacing, shape and elevation tokens

As a developer,
I want one source for every gap, corner and shadow,
So that screens never carry their own numbers.

**Acceptance Criteria:**

**Given** `DESIGN.md` §Layout, §Elevation & Depth and §Shapes
**When** the token files are added
**Then** `Space` has s1–s20 on the 4dp grid, and `MatutineShapes` has xs 6, sm 12, md 16, lg 20 and full, with the Material 3 `Shapes` built from them
**And** `Modifier.lift(shape)` and `Modifier.pop(shape)` draw the two shadows with `shade`, and nothing else in the codebase calls `Modifier.shadow`
**And** `controlHeight()`, `fieldHeight()`, `gutter()` and `contentMaxWidth()` return the values in spec §2 for a given width class and input kind

**Agent notes:**

- Covers: RD3, RD4.
- Model: Sonnet 5.5.
- Target files: `ui/theme/MatutineSpacing.kt`, `ui/theme/MatutineShapes.kt`, `ui/theme/MatutineElevation.kt`.
- Do not: remove `edition/ChromeControls.kt` (8.1).

### Story 1.5: Add the motion tokens and reduced motion

As a reader who turns animations off,
I want the app to honour that setting,
So that nothing moves when I asked it not to.

**Acceptance Criteria:**

**Given** `DESIGN.md` §Motion
**When** `ui/theme/MatutineMotion.kt` is added
**Then** `fast`, `standard`, `glide`, `check` and `sweep` have the listed durations and easings
**And** `expect fun prefersReducedMotion(): Boolean` has actuals: Android reads `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`, js and wasmJs read `matchMedia("(prefers-reduced-motion: reduce)")`, Desktop returns false
**And** the motion helpers return `snap()` while `LocalReducedMotion` is true
**And** a test covers the snap path

**Agent notes:**

- Covers: RD3, NFR4.
- Model: Sonnet 5.5.
- Target files: `ui/theme/MatutineMotion.kt`, `app/shared/src/{androidMain,jvmMain,jsMain,wasmJsMain}/kotlin/hu/toliver/matutine/ui/theme/ReducedMotion.*.kt`.
- Do not: animate anything on a screen yet.

### Story 1.6: Detect the width class and input kind

As a reader on any device,
I want the layout to follow my window, not my platform,
So that a tablet gets the broadsheet and a narrow window gets one column.

**Acceptance Criteria:**

**Given** a window of any size on any platform
**When** `rememberWidthClass()` reads the window width in dp
**Then** it returns Compact below 600, Medium from 600 to 839 and Expanded from 840, and `isWide` is true from 1180
**And** a spike note records that `LocalWindowInfo.current.containerSize` reports the window (Android, Desktop) or the canvas (web) on 1.12.2; if it does not, the root uses `BoxWithConstraints` instead
**And** `InputKind` is `Touch` on Android, `Pointer` on Desktop, and on the web `Pointer` at Expanded and `Touch` below
**And** `Modifier.readingMeasure(style)`, `focusRing(shape)`, `hoverTint(shape, interactionSource)` and `minTouchTarget()` exist as in spec §3.1, and the focus ring shows only in keyboard input mode
**And** tests cover the width thresholds and the measure arithmetic

**Agent notes:**

- Covers: RD4, NFR2, NFR3.
- Model: Sonnet 5.5.
- Target files: `ui/theme/WidthClass.kt`, `ui/theme/Modifiers.kt`, tests in `app/shared/src/commonTest/kotlin/hu/toliver/matutine/ui/theme/`.
- Do not: change `edition/EditionLayout.kt` yet (3.1).

### Story 1.7: Rebuild MatutineTheme with a compatibility shim

As a reader,
I want the whole app in the Frost palette at once,
So that old and new screens never mix two looks.

**Acceptance Criteria:**

**Given** the tokens from 1.2–1.6
**When** `ui/theme/MatutineTheme.kt` is added and `theme/MatutineTheme.kt` delegates to it
**Then** `MatutineTheme(mode)` provides the colours, type, `LocalWidthClass`, `LocalInputKind`, `LocalReducedMotion`, Material 3 `ColorScheme`, `Typography` and `Shapes`
**And** it provides `LocalTextSelectionColors(handleColor = sig, backgroundColor = sel)`, `LocalContentColor = ink`, an `ink` ripple at 10% on Android, and on Desktop a `LocalScrollbarStyle` with an 8dp `border` thumb
**And** the old `EditionThemeColors` and `LocalMatutineEditionTypography` are filled from Frost (paper = bg, ink = ink, inkSecondary = ink2, rule = rule, accent = sig, error = sig) so unmigrated screens render in Frost
**And** with `mode = System`, the app follows the system dark setting on Android, Desktop and web
**And** every existing screen still builds and runs with no call-site change

**Agent notes:**

- Covers: RD1, RD2.
- Model: Sonnet 5.5.
- Target files: `ui/theme/MatutineTheme.kt`, `theme/MatutineTheme.kt`, `theme/MatutineEditionColors.kt`, `app/shared/src/{androidMain,jvmMain,jsMain,wasmJsMain}/kotlin/hu/toliver/matutine/ui/theme/PlatformChrome.*.kt`.
- Do not: read the saved theme id yet (2.4). Do not delete old theme files (8.1).

### Story 1.8: Offer Follow system, Light and Dark

As O,
I want to choose the theme,
So that the paper matches my room in the morning.

**Acceptance Criteria:**

**Given** `core` `ReaderSettings` lists one theme, `newsprint`
**When** this story is done
**Then** `EDITION_THEME_OPTIONS` is `system` "Follow system", `light` "Light", `dark` "Dark", and `DEFAULT_EDITION_THEME` is `system`
**And** a stored `newsprint`, an unknown id or a missing id reads as `system`, and nothing rewrites the stored value until the reader picks a theme
**And** `ThemeMode.fromId` maps the ids
**And** `resolveEditionTheme` no longer forces Newsprint
**And** core tests cover the mapping and the fallback

**Agent notes:**

- Covers: D5 (**behaviour**: stored value set), AR3.
- Model: Sonnet 5.5.
- Target files: `core/src/commonMain/kotlin/hu/toliver/matutine/edition/ReaderSettings.kt`, `ui/theme/MatutineTheme.kt`, `theme/MatutineEditionColors.kt`, core tests.
- Do not: change the layout options. Do not add the picker to Desktop yet (6.1).

### Story 1.9: Draw the icon set

As a reader,
I want one consistent set of icons,
So that controls are recognisable without emoji or template glyphs.

**Acceptance Criteria:**

**Given** the icon list in `DESIGN.md` §Icons
**When** `ui/icons/MatutineIcons.kt` is added
**Then** each icon is an `ImageVector` on a 24dp grid with a 1.75dp round-capped stroke, coloured by `LocalContentColor`
**And** `MatutineIcons.Mark` draws the Newsreader-style "M" with a signal line under it (D11), with a single-colour variant for system surfaces
**And** `files/licenses/lucide-ISC.txt` carries the ISC notice
**And** no Material icons dependency is added

**Agent notes:**

- Covers: RD7, RD10, AR5.
- Model: Sonnet 5.5.
- Target files: `ui/icons/MatutineIcons.kt`, `app/shared/src/commonMain/composeResources/files/licenses/lucide-ISC.txt`.
- Do not: replace any screen icon yet.

### Story 1.10: Build buttons, key hints and shortcut tooltips

As a reader using touch or keyboard,
I want buttons that look the same everywhere and show their keys,
So that I can act quickly with either.

**Acceptance Criteria:**

**Given** spec §3.3
**When** `ui/components/Buttons.kt`, `KeyHint.kt` and `ShortcutTooltip.kt` are added
**Then** `PrimaryButton`, `SecondaryButton`, `QuietButton` and `AppIconButton` match the table in spec §3.3 for rest, hover, pressed, focus, disabled and busy
**And** a busy button keeps its label and width, shows the spinner and ignores presses
**And** heights follow `controlHeight()` and every touch target is at least 48dp
**And** `KeyHint` shows only while `LocalKeyHints` is visible (or `alwaysVisible`) and is hidden from assistive tech
**And** `ShortcutTooltip` shows "Press" and the keycaps after 400ms of hover or at once on keyboard focus, on pointer only, and the story records whether Material 3 `TooltipBox` or a `Popup` was used
**And** `AppIconButton` requires a non-empty content description

**Agent notes:**

- Covers: RD6, RD7, NFR2, NFR3.
- Model: Sonnet 5.5.
- Target files: `ui/components/Buttons.kt`, `ui/components/KeyHint.kt`, `ui/components/ShortcutTooltip.kt`, `ui/components/BusySpinner.kt`.
- Do not: replace buttons on screens yet.

### Story 1.11: Build the text fields

As a reader filling in Settings,
I want labelled fields with clear errors,
So that I know what to type and what went wrong.

**Acceptance Criteria:**

**Given** spec §3.4
**When** `ui/components/AppTextField.kt` and `AddField.kt` are added
**Then** `AppTextField` is a top-level composable on `BasicTextField` with the label, field, focus, error, help, password and read-only treatments in the spec table, and a `sig` caret
**And** an error shows the alert icon and the sentence under the field and sets `semantics { error(message) }`
**And** `AddField` clears only when `onAdd` returns true, ignores blank text, and shows the spinner while `busy`
**And** fields are 48dp on touch and 42dp on pointer
**And** on Android, a field inside a scrolling column does not reproduce the text-layout crash recorded in `SettingsScreen.kt` (tested on the emulator)

**Agent notes:**

- Covers: RD7, NFR2.
- Model: Sonnet 5.5.
- Target files: `ui/components/AppTextField.kt`, `ui/components/AddField.kt`.
- Do not: replace `newsprintField`, `adminField` or `TopicLine` yet.

### Story 1.12: Build the selection controls

As a reader,
I want chips, checkboxes, segments and switches that say what they are,
So that choices are clear to me and to a screen reader.

**Acceptance Criteria:**

**Given** spec §3.4
**When** `ui/components/CheckRow.kt`, `Chips.kt`, `SegmentedChoice.kt`, `RadioPills.kt` and `AppSwitch.kt` are added
**Then** each matches its spec, including the drawn check (280ms), the selected chip's check icon, the selected segment's `field` fill with `elevation.lift`, and the switch's 200ms slide
**And** roles are checkbox (`CheckRow`, `ToggleChip`), radio group (`SegmentedChoice`, `RadioPills`) and switch (`AppSwitch`)
**And** `RadioPills` draws nothing when there are fewer than two options (D14)
**And** `ChipSummaryRow` is one focus stop that lists its topics in its description
**And** arrow keys move the selection in segments and radio pills on pointer platforms

**Agent notes:**

- Covers: RD7, NFR2, NFR3.
- Model: Sonnet 5.5.
- Target files: `ui/components/CheckRow.kt`, `ui/components/Chips.kt`, `ui/components/SegmentedChoice.kt`, `ui/components/RadioPills.kt`, `ui/components/AppSwitch.kt`.
- Do not: replace task rows or the Interests chips yet.

### Story 1.13: Build the structure and feedback components

As a reader,
I want headings, empty states, notices and "Saved." to look the same everywhere,
So that I learn them once.

**Acceptance Criteria:**

**Given** spec §3.5
**When** the components are added
**Then** `SectionHeader`, `GroupHeader` and `SubHeader` set heading semantics and the spacing in the spec
**And** `DataCard` has `surf`, 16dp corners, 20dp padding, no edge and no shadow
**And** `EmptyStateView` has Inline and Full kinds, and `Tone.Error` announces assertively
**And** `Notice`, `UndoNotice` (8s, pauses on hover or focus) and `SavedIndicator` (fades after 2.2s, keyed on an event) announce politely
**And** `SkeletonBlock` pulses over 1.6s with no shimmer, and is static under reduced motion
**And** `Hairline` is 1dp `rule`

**Agent notes:**

- Covers: RD3, RD7.
- Model: Sonnet 5.5.
- Target files: `ui/components/Headers.kt`, `ui/components/DataCard.kt`, `ui/components/Hairline.kt`, `ui/components/EmptyStateView.kt`, `ui/components/Notice.kt`, `ui/components/UndoNotice.kt`, `ui/components/SavedIndicator.kt`, `ui/components/Skeleton.kt`.
- Do not: put a `Notice` inside a `DataCard`, or a `DataCard` inside a `DataCard`, anywhere.

### Story 1.14: Add a component gallery

As a developer or reviewer,
I want every component in one window, in both themes and three widths,
So that I can check them before screens use them.

**Acceptance Criteria:**

**Given** the components from 1.9–1.13
**When** `ui/components/gallery/ComponentGallery.kt` and a desktop dev entry are added
**Then** a Gradle task (`:app:desktopApp:runGallery`) opens a window with every component in every state, a light/dark toggle and a width-class toggle
**And** the gallery is not reachable from the shipped app
**And** screenshots of the gallery in light and dark are attached to the story

**Agent notes:**

- Covers: RD7.
- Model: Sonnet 5.5.
- Target files: `ui/components/gallery/ComponentGallery.kt`, `app/desktopApp/src/main/kotlin/hu/toliver/matutine/GalleryMain.kt`, `app/desktopApp/build.gradle.kts`.
- Do not: add a screenshot-testing dependency.

## Epic 2: Adaptive navigation shell and multi-platform window handling

The frame every screen sits in, the keyboard layer, and each platform's window, icon and first paint.

### Story 2.1: Build the shell, the bar and the footer

As a reader on any device,
I want the bar and the main action always in view,
So that I never scroll to find them.

**Acceptance Criteria:**

**Given** spec §3.6
**When** `AdaptiveAppShell`, `AppBar`, `FooterBar` and `stickyInScroll` are added
**Then** the shell pins the bar (status-bar insets) and the footer (navigation-bar insets, `imePadding`), scrolls the content, centers it at 720dp (Medium) or 1200dp (Expanded) and applies the 16 / 40 / 48dp gutters
**And** the bar is 56dp (Compact, Medium) or 64dp (Expanded), flat on `bg`, with the `Mark` and `Back` starts, the docked hairline and the 300ms docking fade
**And** the footer follows spec §3.6: Compact shows the note and the full-width primary only; Medium and Expanded show note, secondary and primary in one row
**And** `stickyInScroll` keeps a shorter side column in view and stops at the end of its row
**And** there is no bottom navigation bar, rail or drawer (D1)
**And** the gallery shows the shell at the three widths

**Agent notes:**

- Covers: RD4, RD5, D1.
- Model: Sonnet 5.5.
- Target files: `ui/components/shell/AdaptiveAppShell.kt`, `ui/components/shell/AppBar.kt`, `ui/components/shell/FooterBar.kt`, `ui/components/shell/StickyInScroll.kt`.
- Do not: move a screen onto the shell yet (Epics 3–7).

### Story 2.2: Open secondary actions in a sheet or a menu

As a phone reader,
I want secondary actions in a bottom sheet,
So that they are in reach of my thumb and out of the way.

**Acceptance Criteria:**

**Given** spec §3.6 `MoreActions`
**When** it is added
**Then** Compact opens a Material 3 `ModalBottomSheet` themed with `pop`, 20dp top corners, the `border` handle and `scrim`, with 56dp rows
**And** Medium opens a `DropdownMenu` anchored to the button, themed with `pop`, 20dp corners, `elevation.pop` and no border
**And** focus moves into the surface on open and returns to the button on close; back, scrim tap and drag close the sheet
**And** the button is labelled "More actions" and is hidden when there are no actions (D2)

**Agent notes:**

- Covers: RD5, D2.
- Model: Sonnet 5.5.
- Target files: `ui/components/shell/MoreActions.kt`.
- Do not: add actions to it here.

### Story 2.3: Add the key layer and the command field

As O at the desktop,
I want to type a command or press a key,
So that I never reach for the mouse to run the paper.

**Acceptance Criteria:**

**Given** spec §3.6 `KeyLayer`, `CommandField`, `CommandList` and spec §6
**When** they are added
**Then** the key layer runs on pointer input only, ignores single-character keys while a text field has focus, and always passes Escape and Ctrl or Alt chords
**And** key hints appear after the first shortcut and hide on pointer movement over 8dp or any press
**And** at Expanded, `/` and Ctrl K focus the command field, and `?` opens the list in keys mode with the screen's key table
**And** the field reads "Type a command"; the list shows up to six rows, matches every word of the query against label and aliases, and runs on Enter or click
**And** Up and Down move the active row (`glide`), Esc closes and clears, and the active row is announced
**And** the command field never searches the edition's text

**Agent notes:**

- Covers: RD6, NFR3.
- Model: Sonnet 5.5.
- Target files: `ui/components/shell/KeyLayer.kt`, `ui/components/shell/CommandField.kt`, `ui/components/shell/CommandList.kt`.
- Do not: define screen commands here (each screen story does).

### Story 2.4: Wire the theme setting and Android back

As O,
I want the theme I pick to apply everywhere and the back gesture to go back,
So that the app behaves like the rest of my phone.

**Acceptance Criteria:**

**Given** `MatutineApp` and `ServerPaperApp`
**When** this story is done
**Then** `MatutineApp` wraps its tree in `MatutineTheme(ThemeMode.fromId(viewModel.editionTheme))`, and `ServerPaperApp` uses `ThemeMode.System`
**And** `expect fun PlatformBackHandler(enabled, onBack)` exists, with the Android actual on `androidx.activity.compose.BackHandler` and no-op actuals elsewhere
**And** on Android, back from Settings calls the same code as Return to the edition, and back from Interests calls the same code as its Back (to Settings or the front page by `returnToSettings`); back from the front page closes the app as today (D4)
**And** no `MatutineScreen` or `WebPaperScreen` value or transition changes

**Agent notes:**

- Covers: AR1, D4 (**behaviour**).
- Model: Sonnet 5.5.
- Target files: `MatutineApp.kt`, `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt`, `ui/components/shell/PlatformBackHandler.kt` plus actuals in `app/shared/src/{androidMain,jvmMain,jsMain,wasmJsMain}/`.
- Do not: add a back stack or a navigation library. Do not handle back in the typewriter (Desktop only).

### Story 2.5: Size the desktop window and draw the mark

As O on the desktop,
I want the window to open at a reading size with the Matutine mark,
So that the app starts ready to read and is easy to find in the tray.

**Acceptance Criteria:**

**Given** `app/desktopApp/.../main.kt`
**When** this story is done
**Then** the window opens at 1280 × 860dp, centered, with a minimum of 720 × 560
**And** the window icon and the tray icon use `MatutineIcons.Mark` through `rememberVectorPainter`, and the AWT tray bitmap is removed
**And** the tray menu items, the close-to-tray behaviour and the typewriter save on close are unchanged

**Agent notes:**

- Covers: RD10, D11.
- Model: Sonnet 5.5.
- Target files: `app/desktopApp/src/main/kotlin/hu/toliver/matutine/main.kt`, `app/desktopApp/src/main/kotlin/hu/toliver/matutine/MatutineTrayIcon.kt`.
- Do not: change the tray actions or their order.

### Story 2.6: Draw Android edge to edge with the mark

As O on the phone,
I want the paper to reach the screen edges and the app to carry its own mark,
So that it looks like one product from the launcher to the page.

**Acceptance Criteria:**

**Given** `MainActivity` and the template launcher art
**When** this story is done
**Then** `MainActivity` calls `enableEdgeToEdge()`, with dark status-bar icons on the light theme and light icons on dark
**And** the adaptive launcher icon uses `bg` behind the M mark in `ink` with the `sig` line, plus a `monochrome` layer
**And** the notification uses `ic_stat_matutine` (single-colour vector) and `setColor` with light `sig`; title, body and content intent are unchanged
**And** the result is checked on the `Medium_Phone` emulator per the Android emulator skill

**Agent notes:**

- Covers: RD10, D11.
- Model: Sonnet 5.5.
- Target files: `app/androidApp/src/main/kotlin/hu/toliver/matutine/MainActivity.kt`, `app/androidApp/src/main/kotlin/hu/toliver/matutine/EditionNotifications.kt`, `app/androidApp/src/main/res/drawable/ic_stat_matutine.xml`, `app/androidApp/src/main/res/drawable/ic_launcher_foreground.xml`, `app/androidApp/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `app/androidApp/src/main/res/values/ic_launcher_background.xml`.
- Do not: change the notification channel, schedule or intent flags.

### Story 2.7: Restyle the web token gate and boot spinner

As O in the browser,
I want the token gate to look like the paper,
So that the web client does not feel like a second product.

**Acceptance Criteria:**

**Given** `index.html` and `styles.css` with copied hex values and 2px radii
**When** this story is done
**Then** a `tokens.css` defines the Frost light and dark values as CSS custom properties, and a JVM test in `app/shared` fails if any value differs from `MatutineColors`
**And** the gate follows spec §4.7: centered 400px column, "Matutine" title, "Token" label, 12px-radius field, pill "Continue", the alert icon with "That token doesn't match.", 48px controls below 840px and 42px above, `:focus-visible` ring and themed `::selection` and caret
**And** `@font-face` loads Newsreader and Schibsted Grotesk from the same TTF files, copied into the web bundle by the build
**And** `prefers-color-scheme: dark` switches the tokens, and `prefers-reduced-motion` stops the spinner
**And** element ids, the script, the `sessionStorage` key and every request are unchanged

**Agent notes:**

- Covers: RD11, NFR1.
- Model: Sonnet 5.5.
- Target files: `app/webApp/src/webMain/resources/index.html`, `app/webApp/src/webMain/resources/styles.css`, `app/webApp/src/webMain/resources/tokens.css`, `app/webApp/build.gradle.kts`, `app/shared/src/jvmTest/kotlin/hu/toliver/matutine/ui/theme/WebTokensTest.kt`.
- Do not: change the gate's logic or copy.

### Story 2.8: Preload fonts on the web and center the opening state

As O in the browser,
I want the paper to appear in its own type at once,
So that the page does not jump from a fallback font.

**Acceptance Criteria:**

**Given** the preload finding from 1.1
**When** this story is done
**Then** the web entry preloads the three families before the first Compose frame
**And** `OpeningPaperChrome` renders `EmptyStateView(kind = Full, message = "Reload this page to enter a token.")`, centered vertically, inside `MatutineTheme(ThemeMode.System)`
**And** nothing else in `ServerPaperApp` changes

**Agent notes:**

- Covers: RD2, RD11.
- Model: Sonnet 5.5.
- Target files: `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt`.
- Do not: add a button to `OpeningPaperChrome`.

## Epic 3: The front page

The highest-impact surface: what Sam sees first and O reads every morning.

### Story 3.1: Put the front page on the shell

As a reader,
I want the front page's actions in a pinned bar,
So that Settings and New edition now never scroll away.

**Acceptance Criteria:**

**Given** `EditionScreen` with chrome buttons inside its scroll column
**When** it is rebuilt on `AdaptiveAppShell`
**Then** the bar follows the "Bar per width class" table in spec §4.1 for Android, Desktop and web
**And** More holds New edition now (busy while `generating`), Typewriter (Desktop at Medium) and Interests when the new `menuShowsInterests` is true; `MatutineApp` passes `!serverConfigured`
**And** the edition name docks into the bar after 70dp of scroll, with the hairline
**And** the width class decides the layout on every platform, including Android (D3); `editionForceSingleColumnForLayout` still compiles and is no longer what picks columns
**And** every `EditionScreen` parameter keeps its meaning, and the contract table in spec §4.1 holds

**Agent notes:**

- Covers: RD4, RD5, AR1, AR2, D3.
- Model: Composer 2.5.
- Target files: `edition/EditionScreen.kt`, `edition/EditionLayout.kt`, `MatutineApp.kt`.
- Do not: restyle the masthead, stories or rail yet (3.2–3.5).

### Story 3.2: Set the masthead, status line, notices and edition switcher

As a reader,
I want the top of the page to tell me what this edition is and whether it is being set,
So that I know the state of the paper before reading it.

**Acceptance Criteria:**

**Given** the front page on the shell
**When** `Masthead`, `StatusLine` and `EditionSwitcher` are added in `ui/components/paper/` and used
**Then** the masthead shows the name (56 / 76 / 96sp), the date (not drawn when blank) and the `SAMPLE EDITION` stamp as in spec §3.7
**And** the status line is `ink` at rest, sweeps `sig` with "Setting today's edition." while `generating`, and flashes `sig` for 1.1s when it ends
**And** a `notice` shows as a `Notice` with the exact string and a Settings action (Admin on web); `sourceNotes` show as `sig` lines with the alert icon
**And** the switcher shows "Today's morning edition" and one pill per extra when extras exist, selects the open one, and calls `onOpenMorning` or `onOpenExtra`
**And** the no-topic line is a quiet underlined button that calls `onOpenInterests`

**Agent notes:**

- Covers: RD8, AR4.
- Model: Composer 2.5.
- Target files: `ui/components/paper/Masthead.kt`, `ui/components/paper/StatusLine.kt`, `ui/components/paper/EditionSwitcher.kt`, `edition/EditionScreen.kt`.
- Do not: change `sameDayExtraLabel` or the extras state.

### Story 3.3: Design the loading and non-ready states

As a reader,
I want every state of the front page to look like Matutine,
So that waiting and failing never feel broken.

**Acceptance Criteria:**

**Given** `EditionUiState.Loading`, `SampleLoadFailed`, `MissingMorning` and `OtherError`
**When** `edition/EditionStates.kt` is added
**Then** `Loading` shows the skeleton in spec §4.1 on `bg`, with the bar showing Settings only
**And** `SampleLoadFailed` shows a Full error `EmptyStateView` with "The sample edition didn't load." and `PrimaryButton("Try again")` calling `onRetrySample`
**And** `OtherError` shows a Full error `EmptyStateView` with the message (default "Couldn't load the edition.") and Settings in the bar
**And** `MissingMorning` shows the masthead without a date, the status line and the notice, and nothing else
**And** no state switches to a second background colour

**Agent notes:**

- Covers: RD8, AR2.
- Model: Composer 2.5.
- Target files: `edition/EditionStates.kt`, `edition/EditionScreen.kt`.
- Do not: change when the view model enters these states.

### Story 3.4: Set the briefing and the stories by rank

As a reader,
I want the lead to be the biggest story and the rest to follow in rank order,
So that I see what matters without reading every headline.

**Acceptance Criteria:**

**Given** a `Ready` edition
**When** `StoryBlock` is added in `ui/components/paper/` and used
**Then** the briefing uses `SectionHeader("Briefing")` and `briefing` type within 65ch
**And** stories start under a 2dp `ink` rule; the lead spans the main column; stories after it are separated by hairlines and use the rank styles in spec §3.7
**And** at Expanded the rest split into two columns via `storiesForTwoColumns` when the main column is at least 600dp, with the 300 / 340dp rail rule in spec §4.1
**And** the client never re-sorts; reading and focus order are rank order (left column, then right)
**And** a headline with a URL is the link: underline on hover, hand cursor, `onClickLabel` "Open the story", `openUrl` unchanged
**And** an empty list shows "No stories yet."

**Agent notes:**

- Covers: RD8, RD9, NFR3.
- Model: Composer 2.5.
- Target files: `ui/components/paper/StoryBlock.kt`, `edition/EditionScreen.kt`, `edition/EditionLayout.kt`.
- Do not: add thumbnails, cards, badges or rank colours.

### Story 3.5: Set the calendar and the tasks

As a reader,
I want today's events and my tasks beside or under the stories,
So that I see the shape of the day in one place.

**Acceptance Criteria:**

**Given** the front page with stories
**When** `EventRow` is added and the tasks use `CheckRow` and `AddField`
**Then** Calendar and Tasks sit in the rail at Expanded (kept in view with `stickyInScroll`), two-up at Medium when the column is at least 600dp, and stacked at Compact
**And** event times use the `time` style with tabular figures in a 56dp column, with hairlines between rows; empty shows "No events today."
**And** "Calendar permission is off." shows as a quiet button with a chevron when `calendarPermissionOff`, calling `onOpenCalendarPermission`
**And** tasks are `CheckRow`s calling `onToggleTask(index)`; the add field is labelled "Add a task" and calls `onAddTask`; both are hidden or disabled per `tasksReadOnly` as today; empty shows "No tasks yet."
**And** `taskSaved` shows a `SavedIndicator` in the Tasks header
**And** the `VerticalDivider` is gone

**Agent notes:**

- Covers: RD8, NFR2.
- Model: Composer 2.5.
- Target files: `ui/components/paper/EventRow.kt`, `edition/EditionScreen.kt`.
- Do not: change task persistence or rollback.

### Story 3.6: Add the story cursor and the front-page keys

As O at the desktop,
I want to move through stories with J and K and open one with Enter,
So that I can read the paper from the keyboard.

**Acceptance Criteria:**

**Given** the front page at Expanded on a pointer platform
**When** `GlideHighlight` and the front-page key and command lists are added
**Then** J and K move a cursor through stories in rank order, the `glide` wash moves on `motion.glide` (jumps under reduced motion), and the cursor's story scrolls into view
**And** Enter opens the story with the cursor; Esc clears it; A focuses Add a task; `,` opens Settings; T opens the typewriter on Desktop
**And** the command list offers the commands in spec §4.1, including the dynamic Open, Mark done or Mark not done, and Add a task rows; Sources opens Settings (6.2 adds the jump to the group)
**And** the bar buttons show their key hints and "Press" tooltips
**And** none of this exists on touch

**Agent notes:**

- Covers: RD6, NFR3.
- Model: Sonnet 5.5 (focus, scroll and bounds work across the two-column layout).
- Target files: `ui/components/paper/GlideHighlight.kt`, `edition/EditionScreen.kt`, `edition/EditionCommands.kt`.
- Do not: give New edition now a single key.

### Story 3.7: Restyle light edit and the web front page

As O in the browser,
I want to see what I can edit and get to Admin from the paper,
So that light edit and the no-topic line both work.

**Acceptance Criteria:**

**Given** the web front page with `LightEditHooks`
**When** `LightEditLine` is restyled
**Then** an editable line shows a `surf` tint and the text cursor on hover, and while editing a `field` fill with the ink edge and a `sig` caret; blur still commits
**And** the status row shows `SavedIndicator`, or "Couldn't save. Your text is still here." with the alert icon and Discard
**And** the bar shows Admin (`,` on pointer), and the command list offers Admin, Add a task, Mark done and Add a task: "…" (no Open on web)
**And** "What do you want to read about?" calls `onOpenAdmin` on the web (D16)
**And** `WebEditionModel` and every request are unchanged

**Agent notes:**

- Covers: RD8, D16.
- Model: Composer 2.5.
- Target files: `edition/LightEditLine.kt`, `edition/EditionScreen.kt`, `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt`.
- Do not: make tasks light-edit fields.

## Epic 4: The desktop typewriter

The page as one document, set in its own type, with ranks in the margin.

### Story 4.1: Put the typewriter in its new frame

As O at the desktop,
I want Done, Discard changes and the save state in the bar,
So that I can see whether my text is saved and leave without hunting.

**Acceptance Criteria:**

**Given** `TypewriterScreen` as a full-window mono field
**When** it is rebuilt on `AdaptiveAppShell`
**Then** the bar has Back ("Done", Esc), the title "Typewriter", the status in the center, and [Discard changes] (secondary) and [Done] (primary) at the end
**And** the status shows "Saved." after a save, and on failure the alert icon, "Couldn't save. Your text is still here." in `sig` and Try again, which calls the new `onSaveNow`
**And** the sheet has the 112dp rank gutter (empty until 4.2) and the editor, with the widths in spec §4.4; at 1180dp and wider the aside shows the six approved lines with keycaps
**And** the editor uses `reading` type (no monospace) with a `sig` caret
**And** Ctrl S calls `onSaveNow`; Esc and Done call `onEscape` and still stay open when the save fails; window close still saves first
**And** `TypewriterPane` gains `onSaveNow` (default `onPause`) and `canDiscard` (default true), and Discard changes is disabled when `canDiscard` is false

**Agent notes:**

- Covers: RD4, RD6, RD8.
- Model: Composer 2.5.
- Target files: `app/desktopApp/src/main/kotlin/hu/toliver/matutine/TypewriterScreen.kt`, `edition/TypewriterPane.kt`, `MatutineApp.kt`.
- Do not: change `EditionTranscript`, the pause length or the escape logic.

### Story 4.2: Style each line by its role and show the ranks

As O at the desktop,
I want each line to look like its place on the page,
So that editing the document feels like editing the paper.

**Acceptance Criteria:**

**Given** the typewriter frame from 4.1
**When** `edition/TypewriterLines.kt` is added
**Then** a spike (recorded in the story) confirms that a `VisualTransformation` with per-line `SpanStyle` font sizes and `ParagraphStyle` line heights keeps offsets, caret and selection correct in `BasicTextField` on Desktop; if it does not, the story stops and reports
**And** each line takes the style in the spec §4.4 line-role table, using the same block rules as `EditionTranscript`
**And** headlines take their size from the edition's rank slots (`TypewriterPane.ranks`), and the gutter shows "Lead", "Secondary" or "Note" at each headline's top, read from `TextLayoutResult`
**And** the `glide` wash sits behind the block that holds the caret and moves on `motion.glide`
**And** the saved text is byte-for-byte what the plain field would have saved

**Agent notes:**

- Covers: RD8, RD9.
- Model: Sonnet 5.5.
- Target files: `edition/TypewriterLines.kt`, `edition/TypewriterPane.kt`, `app/desktopApp/src/main/kotlin/hu/toliver/matutine/TypewriterScreen.kt`, tests in `app/shared/src/commonTest/`.
- Do not: change `EditionTranscript.render` or `apply`.

### Story 4.3: Move stories with Alt arrows

As O at the desktop,
I want to move the story I'm in up or down,
So that I can change which story leads without cutting and pasting.

**Acceptance Criteria:**

**Given** the styled typewriter
**When** O presses Alt ↑ or Alt ↓ with the caret in a story block
**Then** the block swaps with the story above or below, the caret stays at the same place in the moved block, and both blocks glide to their new places over 340ms (no animation under reduced motion)
**And** a move is one undo step; Ctrl Z and Ctrl Shift Z undo and redo typing, moves and discards, with a 200-step history
**And** a move at the first or last story does nothing
**And** the pause save runs after a move as after typing

**Agent notes:**

- Covers: RD6.
- Model: Sonnet 5.5.
- Target files: `edition/TypewriterLines.kt`, `app/desktopApp/src/main/kotlin/hu/toliver/matutine/TypewriterScreen.kt`, tests.
- Do not: move non-story blocks.

### Story 4.4: Keep the rank slots when the typewriter saves

As O at the desktop,
I want a save to keep the page's ranks in order,
So that moving or editing stories never demotes them all to notes.

**Acceptance Criteria:**

**Given** an edition whose stories have ranks (for example lead, secondary, secondary, secondary, note)
**When** a typewriter save applies a transcript with the same number of stories
**Then** the stories take the edition's rank slots in order: the first story gets the first slot, and so on
**And** with more stories than slots, the extra stories are notes; with fewer, the slots are used in order from the top
**And** at most one story is the lead
**And** user edits still survive Regenerate, and nothing else in the edition changes
**And** core tests cover equal, more and fewer stories (D8)

**Agent notes:**

- Covers: RD9, AR3, D8 (**behaviour**, core).
- Model: Sonnet 5.5.
- Target files: `core/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionTranscript.kt`, core tests.
- Do not: re-rank by topics in the client. Do not change the transcript format.

### Story 4.5: Discard changes back to the opening text

As O at the desktop,
I want Discard changes to put the page back as it was when I opened the typewriter,
So that I can try an edit and take it back.

**Acceptance Criteria:**

**Given** the typewriter opened from an edition
**When** O presses Discard changes
**Then** the text returns to the transcript from when the typewriter opened, and that text is saved through the existing save path
**And** an in-flight save cannot overwrite the discard (the existing generation bump stays)
**And** `canDiscard` is false while the text equals the opening text
**And** Ctrl Z undoes the discard
**And** view-model tests cover discard after several saves (D9)

**Agent notes:**

- Covers: D9 (**behaviour**).
- Model: Sonnet 5.5.
- Target files: `edition/EditionViewModel.kt`, `MatutineApp.kt`, `app/shared/src/commonTest/kotlin/hu/toliver/matutine/edition/EditionViewModelTest.kt`.
- Do not: rename `discardTypewriter()`.

## Epic 5: Interests

The reader's topics, the only source of importance.

### Story 5.1: Rebuild Interests with chips and saving as you go

As O,
I want to pick topics and see them saved as I go,
So that Back never loses what I chose.

**Acceptance Criteria:**

**Given** `InterestsScreen` with a Save button
**When** it is rebuilt on `AdaptiveAppShell` per spec §4.3
**Then** both questions are `GroupHeader`s with their exact wording, the ten choices are `ToggleChip`s, the own topic is a `RemovableChip` with "Add your own topic", and each day line is a field with "Remove this line"
**And** with the new `onSaveDraft` provided, each change saves through it, "Saved." shows beside the changed question, and a failure shows "Couldn't save. Your text is still here." and keeps the draft (D6)
**And** Back calls `onBack` without discarding saved changes; with `onSaveDraft` null the old Save button and `onSave` path remain
**And** the saved list still comes from `topicsFromInterests` and rehydrates through `draftFromTopics`, so one own topic is kept until 5.3
**And** the layout is the 640dp form at Medium and Expanded and the single column at Compact, with the footer note "Topics apply from the next edition."
**And** `MatutineApp` and `ServerPaperApp` pass `onSaveDraft`

**Agent notes:**

- Covers: RD8, D6 (**behaviour**).
- Model: Composer 2.5.
- Target files: `settings/InterestsScreen.kt`, `MatutineApp.kt`, `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt`.
- Do not: change `EditionViewModel.saveTopics` or `ServerAdminModel.saveTopics`.

### Story 5.2: Preview the next lead and generate from Interests

As O,
I want to see which story my topics would lead with,
So that I know what a change will do before I generate.

**Acceptance Criteria:**

**Given** the rebuilt Interests screen
**When** the preview and footer are added
**Then** `core` gains a public `topicMatches(headline, text, topics): List<String>` that uses the generator's `topicFit`, with tests that it agrees with `topicFit`
**And** the preview `DataCard` shows the texts and order in spec §4.3, from the new `previewStories` parameter, and is hidden when that list is empty
**And** at Expanded the preview is a 320dp column kept in view; below Expanded it follows the questions
**And** with the new `onGenerate` provided, the footer shows Generate today's edition (Ctrl Enter); `MatutineApp` passes `{ viewModel.generate(); screen = Edition }`, and the web passes the Admin generate path
**And** the preview ranks nothing and stores nothing

**Agent notes:**

- Covers: RD8.
- Model: Composer 2.5.
- Target files: `core/src/commonMain/kotlin/hu/toliver/matutine/edition/TopicMatch.kt`, `settings/InterestsScreen.kt`, `MatutineApp.kt`, `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt`, core tests.
- Do not: change `topicFit` or the generator.

### Story 5.3: Store own topics and day lines apart

As O,
I want several own topics and my day lines kept as I wrote them,
So that the screen never guesses which is which.

**Acceptance Criteria:**

**Given** topics stored as one flat list
**When** `ReaderSettings` gains `dayLines: List<String>` (a marked subset of `topics`)
**Then** `topics` stays the full list the generator reads, so generation is unchanged
**And** `draftFromTopics(topics, dayLines)` puts known names on chips, `dayLines` in the day lines and the rest in own topics, and the screen allows many own topics
**And** a stored settings file without `dayLines` reads with today's guess, and is written in the new shape on the next save
**And** the server's settings document carries `dayLines` with the same default, and the web Admin path reads and writes it
**And** an architecture-spine check is recorded before the change (storage and sync), and the open question "should day lines clear each morning?" is answered by the owner or left as "kept until removed" (D7)

**Agent notes:**

- Covers: AR3, D7 (**behaviour**, core and server).
- Model: Sonnet 5.5.
- Target files: `core/src/commonMain/kotlin/hu/toliver/matutine/edition/ReaderSettings.kt`, `core/.../edition/EditionRepository.kt`, `server/src/main/kotlin/hu/toliver/matutine/ServerRoutes.kt`, `settings/InterestsScreen.kt`, `edition/EditionViewModel.kt`, `app/webApp/src/webMain/kotlin/hu/toliver/matutine/ServerAdminModel.kt`, tests.
- Do not: change how topics rank stories.

## Epic 6: Settings and Sources

### Story 6.1: Group Settings and pin Generate

As O,
I want Settings in named groups with Generate always in view,
So that I find a setting quickly and generate when I'm done.

**Acceptance Criteria:**

**Given** `SettingsScreen` as one flat column
**When** it is rebuilt on `AdaptiveAppShell` per spec §4.2
**Then** the visible groups follow the group table (Server, Sources, Briefing, Interests, Notification, Appearance), hidden per platform and per `phoneSettingsVisibility` as today, numbered 1 to n in display order
**And** at Expanded, a 210dp index (kept in view, active group on `glide`) sits 64dp from the 640dp form; below Expanded the groups stack
**And** the footer shows Return to the edition and Generate today's edition (Compact: Generate only, full width), calling `onBack` and `onGenerate`
**And** every field uses `AppTextField` with its existing label, error string and save-on-Done behaviour; Gemini key shows the help line and "Saved." after Done
**And** Appearance shows Theme as `RadioPills` (Follow system, Light, Dark) on Android and Desktop through the new `showsThemePicker()`; Layout is hidden while it has one option (D14)
**And** keys 1–n, Ctrl Enter and Esc work on pointer, and the bar buttons show tooltips
**And** the Sources group still shows the single feed, calendar and CalDAV fields (6.2 replaces them)

**Agent notes:**

- Covers: RD4, RD5, RD8, D5 (Desktop half), D14.
- Model: Composer 2.5.
- Target files: `settings/SettingsScreen.kt`, `settings/ServerLinkSettings.kt`, `MatutineApp.kt`, `expect`/`actual` `showsThemePicker` in `app/shared/src/{commonMain,androidMain,jvmMain,jsMain,wasmJsMain}/`.
- Do not: change any `EditionViewModel` save function.

### Story 6.2: List many feeds and calendar links

As O,
I want to add and remove feeds and calendar links one by one,
So that my paper reads every source I follow.

**Acceptance Criteria:**

**Given** `savedFeedUrls()` and `savedCalendarUrls()` return lists, `LocalEditionRepository.saveFeedUrls` exists, and the screen shows one field each
**When** this story is done
**Then** `EditionRepository` declares `saveFeedUrls(urls)` and `saveCalendarUrls(urls)`, implemented in the local and remote repositories
**And** `EditionViewModel` gains `feedUrls`, `calendarUrls`, `addFeed(url)`, `removeFeed(index)`, `restoreFeed(index, url)` and the calendar equivalents; `addFeed` validates through the same read as `saveFeedUrl` and reports "That feed didn't load."; `addCalendar` reports "That calendar link didn't open."; existing members keep working
**And** the Sources group follows spec §4.2.1: `SourceRow`s, the add fields with spinners, Remove with an 8s Undo, the empty texts, the phone calendar row with the permission line (D15), and the CalDAV `DataCard` (one account, no Remove)
**And** `MatutineApp` keeps a remembered `settingsSection`; the front page's Sources command and its notice action open Settings at the Sources group
**And** Settings commands add "Go to: {source}" and "Add a feed: “…”"
**And** repository and view-model tests cover add, remove, restore and a failing add

**Agent notes:**

- Covers: RD8, AR2, AR3, D15.
- Model: Sonnet 5.5 (repository interface and view-model state).
- Target files: `core/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionRepository.kt`, `core/.../edition/RemoteEditionRepository.kt`, `edition/EditionViewModel.kt`, `settings/SettingsScreen.kt`, `settings/SourcesGroup.kt`, `ui/components/paper/SourceRow.kt`, `ui/components/paper/Monogram.kt`, `MatutineApp.kt`, `edition/EditionCommands.kt`, tests.
- Do not: add weight, name, pause or per-source status (Epic 9). Do not change the generator.

### Story 6.3: Summarise interests in Settings

As O,
I want to see my topics in Settings,
So that I know what the paper follows before I open Interests.

**Acceptance Criteria:**

**Given** the Interests group with a plain row
**When** `ChipSummaryRow` replaces it
**Then** it shows up to six saved topics as summary chips (own topics and day lines on `glide`), then "+n", then a chevron, or "No topics yet"
**And** it calls `onOpenInterests` and is one focus stop whose description lists the topics
**And** `SettingsScreen` gains `topics`, passed by `MatutineApp`
**And** "Saved." shows in the group header when the reader returns from Interests after a change

**Agent notes:**

- Covers: RD8.
- Model: Composer 2.5.
- Target files: `settings/SettingsScreen.kt`, `MatutineApp.kt`.
- Do not: edit topics from this row.

## Epic 7: Web Admin

### Story 7.1: Group Admin and show its loading state

As O in the browser,
I want Admin in the same groups and footer as Settings,
So that configuring the server feels like configuring the phone.

**Acceptance Criteria:**

**Given** `AdminScreen` as one flat column
**When** it is rebuilt per spec §4.6
**Then** it has the groups Sources, Morning edition, Briefing, Shared token and Interests, with the index at Expanded and the footer
**And** AI provider is a read-only field; the token field is masked and labelled "Token"
**And** while `generating`, Generate keeps its label and shows the spinner, and the footer note reads "Setting today's edition."
**And** `ServerAdminModel` exposes `loading` while the first GET runs, and the screen shows skeleton fields until it ends
**And** the Interests group shows `ChipSummaryRow(topics)` from the new `topics` parameter
**And** every Admin callback and error string, including "That calendar link didn't open." for CalDAV, is unchanged

**Agent notes:**

- Covers: RD8.
- Model: Composer 2.5.
- Target files: `admin/AdminScreen.kt`, `app/webApp/src/webMain/kotlin/hu/toliver/matutine/ServerAdminModel.kt`, `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt`.
- Do not: change any server request.

### Story 7.2: List the server's feeds as rows

As O in the browser,
I want the server's feeds as the same rows as on the phone,
So that adding and removing a feed works the same way everywhere.

**Acceptance Criteria:**

**Given** Admin's stack of editable feed fields
**When** the Sources group uses `SourceRow` and `AddField`
**Then** each feed is a row (name = host, meta = address) that opens to its address field (`onFeedUrlChange`, Done → `onSaveFeed`) and Remove (`onRemoveFeed`)
**And** Remove shows the Undo bar; Undo re-adds the address through `onAddFeed`, `onFeedUrlChange` and `onSaveFeed`, at the end of the list
**And** "Add a feed" uses the same add path and shows "That feed didn't load." under the field on failure
**And** the calendar link field and the CalDAV `DataCard` keep their current callbacks

**Agent notes:**

- Covers: RD8.
- Model: Composer 2.5.
- Target files: `admin/AdminScreen.kt`.
- Do not: change `ServerAdminModel`'s feed functions.

## Epic 8: Cleanup, final polish and accessibility verification

### Story 8.1: Remove the old theme and dead code

As a developer,
I want one theme and no unused files,
So that no one builds on the old look by mistake.

**Acceptance Criteria:**

**Given** every screen is on the new components
**When** this story is done
**Then** `theme/NewsprintColors.kt`, `theme/MatutineEditionTypography.kt`, `theme/MatutineEditionColors.kt`, the old `theme/MatutineTheme.kt` shim, `edition/StoryRankSizes.kt`, `edition/ChromeControls.kt`, `newsprintField`, `adminField`, `labeledField`, `PreferencePicker`, `TopicLine`, `ibm_plex_mono_regular.ttf` and the unused template drawable are deleted
**And** parameters kept only for compatibility are removed once no caller uses them, and callers are updated in the same change
**And** a `grep` for `Color(0x` outside `ui/theme/MatutineColors.kt` returns nothing
**And** `./gradlew check` passes and every platform runs

**Agent notes:**

- Covers: RD1, RD7.
- Model: Composer 2.5.
- Target files: the files listed above and their callers.
- Do not: change behaviour.

### Story 8.2: Polish and verify the whole redesign

As Sam and as O,
I want every screen finished and usable by keyboard and screen reader,
So that the entry is accessible and holds together on all three clients.

**Acceptance Criteria:**

**Given** Epics 1–8.1 are done
**When** an impeccable `/polish` pass and an accessibility audit run over every screen in spec §4
**Then** each screen is captured in light and dark at Compact, Medium and Expanded on Android (the `Medium_Phone` emulator, per `.cursor/skills/verify-android-emulator/SKILL.md`, SDK `~/Android/Sdk`), Desktop and the web, and checked against its blueprint and state checklist
**And** the `DESIGN.md` Don'ts are confirmed absent: no gradients, nested cards, border-plus-shadow, side stripes, eyebrows, emoji icons or monospace
**And** TalkBack on Android and keyboard only on Desktop and web complete the main flows: read the front page, check and add a task, change topics, add and remove a feed, generate, edit in the typewriter (Desktop), light edit (web), and the token gate
**And** focus order equals reading order on every screen, including the two story columns and the rail, and every focusable control shows the ring
**And** `ContrastTest` and `WebTokensTest` pass; targets measure at least 48dp on Android
**And** at 200% font scale nothing clips or overlaps, and with reduced motion on nothing animates
**And** every string matches spec §5 and the glossary
**And** every fault found is fixed in this story or logged as a new story with a reason

**Agent notes:**

- Covers: NFR1–NFR6, AR1, AR4.
- Model: Sonnet 5.5.
- Target files: any screen or component file needing a fix; `_bmad-output/ui-audit/screenshots/redesign/` for captures; a short report at `_bmad-output/ui-audit/redesign-verification.md`.
- Do not: change behaviour while polishing. Do not start a second emulator while IntelliJ is driving one.

## Epic 9: Sources with weight, name and pause (follow-on feature)

Designed in round three and built after the redesign. Weight is room on the page, not importance (D10). Rank still comes only from the reader's topics.

### Story 9.1: Check the architecture and store source entries

As O,
I want each source to keep a name, a weight and an on/off switch,
So that I can shape how much each source brings.

**Acceptance Criteria:**

**Given** `SourceList.feeds` and `calendars` as plain strings
**When** the architecture spine is checked and recorded, and `SourceList` becomes entries `(address, name, weight = Normal, on = true)`
**Then** a stored list of strings reads as entries with defaults, and is written in the new shape on the next save
**And** CalDAV can be cleared, so its row can offer Remove
**And** the repository and view-model functions from 6.2 keep working on addresses
**And** core tests cover the migration both ways

**Agent notes:**

- Covers: D10 (**behaviour**, core storage).
- Model: Sonnet 5.5.
- Target files: `core/src/commonMain/kotlin/hu/toliver/matutine/edition/` (source list model, repository), core tests.
- Do not: change ranking yet.

### Story 9.2: Cap stories per source and break ties by date

As O,
I want a busy feed unable to crowd out the others,
So that the page reflects every source I follow.

**Acceptance Criteria:**

**Given** source entries with weights
**When** the generator builds an edition
**Then** each source contributes at most 2 (Less), 5 (Normal) or 10 (More) stories, chosen by topic fit
**And** paused sources are not read; a failing source produces "That feed didn't load." in `sourceNotes` and the page still completes
**And** equal topic fit is broken by the newer published date (`FeedItem` gains the item's date), then by source order
**And** weight never changes a story's rank; core tests prove that rank is the same with any weights when caps are not reached

**Agent notes:**

- Covers: D10, PRD principle 2.
- Model: Sonnet 5.5.
- Target files: `core/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionGenerator.kt`, `core/.../edition/FeedDocuments.kt`, core tests.
- Do not: add any importance signal other than topics.

### Story 9.3: Serve source entries to the web Admin

As O in the browser,
I want the server's sources to have the same names, weights and switches,
So that the server paper behaves like the phone's.

**Acceptance Criteria:**

**Given** `GET /sources` and `PUT /sources` with plain lists
**When** they carry source entries
**Then** an old client's plain list still reads, and the server writes entries
**And** `ServerAdminModel` reads and writes entries
**And** server tests cover both shapes

**Agent notes:**

- Covers: D10.
- Model: Sonnet 5.5.
- Target files: `server/src/main/kotlin/hu/toliver/matutine/ServerRoutes.kt`, `app/webApp/src/webMain/kotlin/hu/toliver/matutine/ServerAdminModel.kt`, server tests.
- Do not: change authentication.

### Story 9.4: Show weight, name, pause and status in Sources

As O,
I want to set each source's weight, rename it and pause it,
So that I can tune the paper without removing sources.

**Acceptance Criteria:**

**Given** source entries from 9.1–9.3
**When** the Sources group (Settings and Admin) is extended
**Then** it shows the help line, and each feed row shows its weight segment (in the row on pointer, inside the opened row on touch, with the "Up to n stories." help), its Name field, "Use this source" (`AppSwitch`) and Try again on failure
**And** row meta shows "{n} stories today", "1 story today", "No story today", "Paused. It isn’t read for the next edition.", "Reading the feed." or the error, from the edition and `sourceNotes`
**And** CalDAV rows offer Remove with Undo
**And** every string matches spec §5.2

**Agent notes:**

- Covers: D10, RD8.
- Model: Composer 2.5.
- Target files: `settings/SourcesGroup.kt`, `admin/AdminScreen.kt`, `ui/components/paper/SourceRow.kt`, `edition/EditionViewModel.kt` (additive setters).
- Do not: show weight as rank.

### Story 9.5: Verify the Sources feature

As O,
I want the Sources feature checked like the rest of the redesign,
So that it holds the same standard.

**Acceptance Criteria:**

**Given** 9.1–9.4
**When** the 8.2 checks are run for Sources and the front page
**Then** they pass on all three clients in both themes, and the front page completes with one failing and one paused source

**Agent notes:**

- Covers: NFR1–NFR5, D10.
- Model: Sonnet 5.5.
- Target files: fixes as needed; append to `_bmad-output/ui-audit/redesign-verification.md`.
- Do not: widen the feature.

## Execution order

Run the stories one at a time, in this order. Each story starts from the previous one merged. Stories marked "gate" wait for the owner's yes on the decision in spec §0.

| # | Story | Model | Gate |
|---|---|---|---|
| 1 | 1.1 Add the fonts and run the font spike | Sonnet 5.5 | |
| 2 | 1.2 Define the Frost colour tokens and the contrast test | Sonnet 5.5 | |
| 3 | 1.3 Build the type scale per width class | Sonnet 5.5 | |
| 4 | 1.4 Add the spacing, shape and elevation tokens | Sonnet 5.5 | |
| 5 | 1.5 Add the motion tokens and reduced motion | Sonnet 5.5 | |
| 6 | 1.6 Detect the width class and input kind | Sonnet 5.5 | |
| 7 | 1.7 Rebuild MatutineTheme with a compatibility shim | Sonnet 5.5 | |
| 8 | 1.8 Offer Follow system, Light and Dark | Sonnet 5.5 | D5 |
| 9 | 1.9 Draw the icon set | Sonnet 5.5 | D11 |
| 10 | 1.10 Build buttons, key hints and shortcut tooltips | Sonnet 5.5 | |
| 11 | 1.11 Build the text fields | Sonnet 5.5 | |
| 12 | 1.12 Build the selection controls | Sonnet 5.5 | |
| 13 | 1.13 Build the structure and feedback components | Sonnet 5.5 | |
| 14 | 1.14 Add a component gallery | Sonnet 5.5 | |
| 15 | 2.1 Build the shell, the bar and the footer | Sonnet 5.5 | D1 |
| 16 | 2.2 Open secondary actions in a sheet or a menu | Sonnet 5.5 | |
| 17 | 2.3 Add the key layer and the command field | Sonnet 5.5 | |
| 18 | 2.4 Wire the theme setting and Android back | Sonnet 5.5 | D4 |
| 19 | 2.5 Size the desktop window and draw the mark | Sonnet 5.5 | |
| 20 | 2.6 Draw Android edge to edge with the mark | Sonnet 5.5 | |
| 21 | 2.7 Restyle the web token gate and boot spinner | Sonnet 5.5 | |
| 22 | 2.8 Preload fonts on the web and center the opening state | Sonnet 5.5 | |
| 23 | 3.1 Put the front page on the shell | Composer 2.5 | D3 |
| 24 | 3.2 Set the masthead, status line, notices and edition switcher | Composer 2.5 | |
| 25 | 3.3 Design the loading and non-ready states | Composer 2.5 | |
| 26 | 3.4 Set the briefing and the stories by rank | Composer 2.5 | |
| 27 | 3.5 Set the calendar and the tasks | Composer 2.5 | |
| 28 | 3.6 Add the story cursor and the front-page keys | Sonnet 5.5 | |
| 29 | 3.7 Restyle light edit and the web front page | Composer 2.5 | D16 |
| 30 | 4.1 Put the typewriter in its new frame | Composer 2.5 | |
| 31 | 4.2 Style each line by its role and show the ranks | Sonnet 5.5 | |
| 32 | 4.3 Move stories with Alt arrows | Sonnet 5.5 | |
| 33 | 4.4 Keep the rank slots when the typewriter saves | Sonnet 5.5 | D8 |
| 34 | 4.5 Discard changes back to the opening text | Sonnet 5.5 | D9 |
| 35 | 5.1 Rebuild Interests with chips and saving as you go | Composer 2.5 | D6 |
| 36 | 5.2 Preview the next lead and generate from Interests | Composer 2.5 | |
| 37 | 5.3 Store own topics and day lines apart | Sonnet 5.5 | D7 |
| 38 | 6.1 Group Settings and pin Generate | Composer 2.5 | D14 |
| 39 | 6.2 List many feeds and calendar links | Sonnet 5.5 | D15 |
| 40 | 6.3 Summarise interests in Settings | Composer 2.5 | |
| 41 | 7.1 Group Admin and show its loading state | Composer 2.5 | |
| 42 | 7.2 List the server's feeds as rows | Composer 2.5 | |
| 43 | 8.1 Remove the old theme and dead code | Composer 2.5 | |
| 44 | 8.2 Polish and verify the whole redesign | Sonnet 5.5 | |
| 45 | 9.1 Check the architecture and store source entries | Sonnet 5.5 | D10 |
| 46 | 9.2 Cap stories per source and break ties by date | Sonnet 5.5 | D10 |
| 47 | 9.3 Serve source entries to the web Admin | Sonnet 5.5 | |
| 48 | 9.4 Show weight, name, pause and status in Sources | Composer 2.5 | |
| 49 | 9.5 Verify the Sources feature | Sonnet 5.5 | |

A gated story that the owner declines is skipped; later stories do not depend on a declined behaviour change, except 5.3 (needed for many own topics) and Epic 9 (needs 6.2).
