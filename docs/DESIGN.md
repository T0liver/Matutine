---
name: Matutine
description: First Light. A personal morning newspaper on cool white paper, with one warm signal and keys in the bar.
status: final
updated: 2026-12-02
reference: _bmad-output/ui-audit/design-variants-preview-3.html (variant E, preset Frost)
colors:
  # Light theme. Every value is normative; the prototype's generator produced them.
  bg: "#F6FAFD"
  surface-low: "#F0F4F9"
  surf: "#E9EEF5"
  field: "#FDFEFF"
  pop: "#FDFEFF"
  key: "#E0E7EE"
  press: "#DDE4EA"
  glide: "#E2EDFA"
  rule: "#DBE0E7"
  border: "#7A8188"
  ink: "#13181D"
  ink2: "#525960"
  sig: "#BA3B14"
  onsig: "#FFFBF9"
  sel: "#FCCABD"
  # Dark theme
  bg-dark: "#0D1115"
  surface-lowest-dark: "#090D10"
  press-dark: "#23282E"
  field-dark: "#121519"
  surf-dark: "#181C21"
  pop-dark: "#1E2227"
  key-dark: "#23282E"
  glide-dark: "#222B35"
  rule-dark: "#2C3136"
  border-dark: "#6C7279"
  ink-dark: "#EAEDF1"
  ink2-dark: "#AFB5BB"
  sig-dark: "#EE6B47"
  onsig-dark: "#280C05"
  sel-dark: "#5C2E22"
typography:
  masthead:
    fontFamily: "Newsreader, Georgia, serif"
    fontSize: "56sp / 76sp / 96sp"
    fontWeight: 600
    lineHeight: "52sp / 70sp / 88sp"
    letterSpacing: "-0.03em"
  lead:
    fontFamily: "Newsreader, Georgia, serif"
    fontSize: "34sp / 34sp / 52sp"
    fontWeight: 600
    lineHeight: "36sp / 36sp / 56sp"
    letterSpacing: "-0.02em"
  secondary:
    fontFamily: "Newsreader, Georgia, serif"
    fontSize: "23sp / 23sp / 26sp"
    fontWeight: 500
    lineHeight: "28sp / 28sp / 30sp"
    letterSpacing: "-0.01em"
  note:
    fontFamily: "Newsreader, Georgia, serif"
    fontSize: "19sp"
    fontWeight: 500
    lineHeight: "24sp"
  title:
    fontFamily: "Newsreader, Georgia, serif"
    fontSize: "24sp"
    fontWeight: 600
    lineHeight: "28sp"
    letterSpacing: "-0.01em"
  briefing:
    fontFamily: "Source Serif 4, Georgia, serif"
    fontSize: "19sp / 19sp / 21sp"
    fontWeight: 400
    lineHeight: "30sp / 30sp / 32sp"
  reading:
    fontFamily: "Source Serif 4, Georgia, serif"
    fontSize: "17sp"
    fontWeight: 400
    lineHeight: "26sp"
  section:
    fontFamily: "Schibsted Grotesk, system-ui, sans-serif"
    fontSize: "13sp"
    fontWeight: 600
    lineHeight: "16sp"
    letterSpacing: "0.07em"
  control:
    fontFamily: "Schibsted Grotesk, system-ui, sans-serif"
    fontSize: "15sp"
    fontWeight: 500
    lineHeight: "20sp"
  meta:
    fontFamily: "Schibsted Grotesk, system-ui, sans-serif"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: "20sp"
  key:
    fontFamily: "Schibsted Grotesk, system-ui, sans-serif"
    fontSize: "12sp"
    fontWeight: 600
    lineHeight: "16sp"
rounded:
  xs: "6dp"
  sm: "12dp"
  md: "16dp"
  lg: "20dp"
  full: "999dp"
spacing:
  "1": "4dp"
  "2": "8dp"
  "3": "12dp"
  "4": "16dp"
  "5": "20dp"
  "6": "24dp"
  "8": "32dp"
  "10": "40dp"
  "12": "48dp"
  "16": "64dp"
  "20": "80dp"
components:
  button-primary:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.bg}"
    typography: "{typography.control}"
    rounded: "{rounded.full}"
    padding: "0 16dp"
    height: "48dp touch / 40dp pointer"
  button-secondary:
    backgroundColor: "transparent"
    textColor: "{colors.ink}"
    typography: "{typography.control}"
    rounded: "{rounded.full}"
    padding: "0 16dp"
    height: "48dp touch / 40dp pointer"
  button-quiet-hover:
    backgroundColor: "{colors.surf}"
    textColor: "{colors.ink}"
    rounded: "{rounded.full}"
  text-field:
    backgroundColor: "{colors.field}"
    textColor: "{colors.ink}"
    rounded: "{rounded.sm}"
    padding: "0 14dp"
    height: "48dp touch / 42dp pointer"
  chip-topic:
    backgroundColor: "transparent"
    textColor: "{colors.ink}"
    rounded: "{rounded.full}"
    height: "48dp touch / 40dp pointer"
  chip-topic-selected:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.bg}"
    rounded: "{rounded.full}"
  chip-own-topic:
    backgroundColor: "{colors.glide}"
    textColor: "{colors.ink}"
    rounded: "{rounded.full}"
  segment-track:
    backgroundColor: "{colors.surf}"
    rounded: "{rounded.full}"
  segment-selected:
    backgroundColor: "{colors.field}"
    textColor: "{colors.ink}"
    rounded: "{rounded.full}"
  data-card:
    backgroundColor: "{colors.surf}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "20dp"
  popover:
    backgroundColor: "{colors.pop}"
    textColor: "{colors.ink}"
    rounded: "{rounded.lg}"
    padding: "6dp"
  tooltip:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.bg}"
    typography: "{typography.key}"
    rounded: "{rounded.sm}"
    padding: "6dp 10dp"
  keycap:
    backgroundColor: "{colors.key}"
    textColor: "{colors.ink2}"
    typography: "{typography.key}"
    rounded: "{rounded.xs}"
    height: "24dp"
---

# Design System: Matutine

This file is the single source of truth for how Matutine looks. Cursor and Claude Code agents read it before any UI edit. The component APIs, the screen blueprints and the build order live in `_bmad-output/planning-artifacts/ux-redesign-spec.md` and `_bmad-output/planning-artifacts/ux-redesign-epics.md`. Where this file and the prototype disagree, this file wins. Where this file and `PRODUCT.md` disagree on behavior, `PRODUCT.md` wins.

## Overview

**Creative North Star: "First Light"**

Matutine is read at the first light of the day: one finished front page, held still, read top to bottom. The paper is a cool white with a breath of blue, like a window just after sunrise. Ink is near-black with the same cool cast. One warm colour, a bright vermilion called the signal, appears only where the page needs the reader to look: the line under the masthead while the edition is being set, the SAMPLE EDITION stamp, an error, the focus ring and the caret. Everything else is type, space and hairlines.

The page is a newspaper, not a feed or a dashboard. Rank shows as size and position: the lead is the largest headline and comes first, secondary stories are smaller, notes are smaller still. Nothing is a card. The chrome around the paper (the bar, Settings, Interests, the typewriter) is soft and round: pill buttons, 12dp fields, a command field in the bar, keys shown on request. It stays quiet so the paper leads.

The front page is a **Read** surface: comprehension and measure first. Settings, Interests, Admin and the typewriter are **Operate** surfaces: scanability, predictable structure and keyboard reach first. The brand shows in precise details: the gliding cursor wash, the drawn check, the masthead status line, the themed caret and selection.

**Key Characteristics:**

- Cool white paper (`bg` #F6FAFD), near-black ink (`ink` #13181D), one warm signal (`sig` #BA3B14). Dark mirrors it before the lights are on (`bg-dark` #0D1115, `sig-dark` #EE6B47).
- Three faces, each with one job: Newsreader for headlines and titles, Source Serif 4 for reading, Schibsted Grotesk for controls and metadata. No monospace.
- Rank by type size and order only. No cards, thumbnails, badges, avatars or colour per rank.
- Flat by default. One shadow for things that float above the page, one small lift for the selected segment. Never a border and a shadow together.
- Pill controls, 12dp fields, 16dp panels, 20dp popovers.
- One authored motion: the 340ms glide of the cursor wash. Everything else is a quick state change.
- Keys in the bar on Desktop and web: `/` or Ctrl K for a command, `?` for every key, hints that appear after the first key press and hide on pointer use.

**Stack.** Compose Multiplatform 1.12.2, Material 3 1.12.0-alpha03, targets Android, Desktop JVM, `js` and `wasmJs`. Theme code lives in `app/shared/src/commonMain/kotlin/hu/toliver/matutine/ui/theme/`, shared primitives in `.../ui/components/`, icons in `.../ui/icons/`. Fonts live in `app/shared/src/commonMain/composeResources/font/`.

## Colors

A cool, high-key paper with near-black ink and a single warm signal. The palette has one accent on purpose.

### Semantic tokens

Components read these tokens from `MatutineTheme.colors` (a `MatutineColors` data class provided through `LocalMatutineColors`). They do not read `MaterialTheme.colorScheme` directly, and they never hold a hex literal.

| Token | Light | Dark | Name and role |
|---|---|---|---|
| `bg` | #F6FAFD | #0D1115 | **Window paper.** The page behind everything: front page, Settings, Interests, typewriter, Admin, token gate. One ground for paper and chrome alike. |
| `surfaceLow` | #F0F4F9 | #121519 | **Ramp step.** Fills Material 3 `surfaceContainerLow`; no component reads it. In dark it equals `field`. |
| `surfaceLowest` | #FDFEFF | #090D10 | **Ramp step.** Fills Material 3 `surfaceContainerLowest`; no component reads it. In light it equals `field`. |
| `surf` | #E9EEF5 | #181C21 | **Tinted surface.** Hover fills, the command field at rest, segment tracks, `DataCard` panels, skeleton blocks, the undo bar. |
| `field` | #FDFEFF | #121519 | **Field white.** Text field fill, the selected segment, the selected radio pill. |
| `pop` | #FDFEFF | #1E2227 | **Popover.** Command list, menus, the bottom sheet. Always with `elevation.pop`. |
| `key` | #E0E7EE | #23282E | **Keycap.** Keyboard hints. |
| `press` | #DDE4EA | #23282E | **Pressed tint.** The pointer pressed state for buttons, chips and rows. Fills Material 3 `surfaceContainerHighest`. In dark it equals `key`. |
| `glide` | #E2EDFA | #222B35 | **First-light wash.** The cursor wash on the front page and in the typewriter, the active row in the command list, own-topic chips, source monograms. The blue-white tint is the palette's identity. |
| `rule` | #DBE0E7 | #2C3136 | **Hairline.** Dividers between stories, events, settings groups and source rows, and the docked bar's bottom edge. Never text. Never a control edge. |
| `border` | #7A8188 | #6C7279 | **Control edge.** Field, line-button, chip, checkbox and switch outlines. Clears 3:1 on paper and fields. |
| `ink` | #13181D | #EAEDF1 | **Ink.** All primary text, the filled button, the selected chip, the checked box, the switch when on, the 2dp masthead and story rules. |
| `ink2` | #525960 | #AFB5BB | **Second ink.** Metadata, source lines, help text, placeholders, inactive segments, keycap labels, the date line. |
| `sig` | #BA3B14 | #EE6B47 | **Signal.** The status line while generating, the SAMPLE EDITION stamp, error text and icons, the notice border, the focus ring, the text caret. |
| `onSig` | #FFFBF9 | #280C05 | **On signal.** Text on a signal fill. Reserved; no component fills with the signal today. |
| `sel` | #FCCABD | #5C2E22 | **Selection.** Text selection background, under `ink` text. |
| `shade` | rgba(38,47,56,.12) | rgba(0,0,0,.50) | **Shadow colour.** Only inside `elevation.pop` and `elevation.lift`. |
| `scrim` | `ink` at 32% | #000000 at 60% | **Scrim.** Behind the bottom sheet only. |

Light `sig` is #BA3B14, one step deeper than the prototype's first Frost value (#C0401C). The deeper value keeps signal text at AA on the `glide` wash, which the typewriter needs. The prototype generator was updated to produce the same value.

### Compose `ColorScheme` mapping

`MatutineTheme` builds `lightColorScheme(...)` and `darkColorScheme(...)` from the tokens, so that any Material 3 component, the ripple, the text-field cursor and selection all resolve to the palette. No Material role keeps its template default. The surface-container ramp is monotonic in both themes.

| Material 3 role | Light | Dark | What reads it |
|---|---|---|---|
| `primary` | `ink` #13181D | `ink` #EAEDF1 | Filled button, checked checkbox, selected chip, switch on |
| `onPrimary` | `bg` #F6FAFD | `bg` #0D1115 | Label on the filled button and the selected chip |
| `primaryContainer` | `glide` #E2EDFA | `glide` #222B35 | Cursor wash, active command row |
| `onPrimaryContainer` | `ink` | `ink` | Text on the wash |
| `secondary` | `ink2` #525960 | `ink2` #AFB5BB | Secondary text and icons |
| `onSecondary` | `bg` | `bg` | Reserved |
| `secondaryContainer` | `surf` #E9EEF5 | `surf` #181C21 | Segment track |
| `onSecondaryContainer` | `ink` | `ink` | Text on the track |
| `tertiary` | `sig` #BA3B14 | `sig` #EE6B47 | Signal: status line, stamp, focus ring, caret |
| `onTertiary` | `onSig` #FFFBF9 | `onSig` #280C05 | Reserved |
| `tertiaryContainer` | `sel` #FCCABD | `sel` #5C2E22 | Selection background |
| `onTertiaryContainer` | `ink` | `ink` | Selected text |
| `error` | `sig` #BA3B14 | `sig` #EE6B47 | Error text, icons, the notice border |
| `onError` | `onSig` | `onSig` | Reserved |
| `errorContainer` | `sel` #FCCABD | `sel` #5C2E22 | Reserved |
| `onErrorContainer` | `ink` | `ink` | Reserved |
| `background` | `bg` | `bg` | Window |
| `onBackground` | `ink` | `ink` | Text |
| `surface` | `bg` #F6FAFD | `bg` #0D1115 | Page and bar |
| `onSurface` | `ink` | `ink` | Text |
| `surfaceVariant` | `surf` | `surf` | Tinted surface |
| `onSurfaceVariant` | `ink2` | `ink2` | Metadata, placeholders, inactive icons |
| `surfaceContainerLowest` | `surfaceLowest` #FDFEFF | `surfaceLowest` #090D10 | Light: equals `field`. Dark: ramp only |
| `surfaceContainerLow` | `surfaceLow` #F0F4F9 | `surfaceLow` #121519 | Light: ramp only. Dark: equals `field` |
| `surfaceContainer` | `surf` #E9EEF5 | `surf` #181C21 | Hover, command field, DataCard, skeleton |
| `surfaceContainerHigh` | `key` #E0E7EE | `pop` #1E2227 | Light: keycap. Dark: popovers |
| `surfaceContainerHighest` | `press` #DDE4EA | `press` #23282E | Pressed tint (dark: also the keycap) |
| `surfaceTint` | `bg` | `bg` | Set equal to the surface so tonal elevation adds nothing |
| `outline` | `border` #7A8188 | `border` #6C7279 | Control edges |
| `outlineVariant` | `rule` #DBE0E7 | `rule` #2C3136 | Hairlines |
| `inverseSurface` | `ink` | `ink` | Tooltip fill |
| `inverseOnSurface` | `bg` | `bg` | Tooltip text |
| `inversePrimary` | `glide` | `glide` | Reserved |
| `scrim` | `scrim` | `scrim` | Bottom sheet scrim |

Because `field` and `pop` sit on different ramp steps in light and dark, components read `MatutineTheme.colors.field` and `.pop`, not a Material role. The Material mapping exists for Material components and platform defaults. It is not the API.

### Status colours

Matutine has one status colour. This is a decision, not a gap.

| Status | Treatment |
|---|---|
| Error | `sig` text with the alert icon. A notice adds a 1dp `sig` border. Error copy always names the problem ("That feed didn't load."). |
| Success | `ink2` "Saved." with an `ink` check icon. It fades after 2.2s. No green. |
| In progress | The masthead status line sweeps in `sig` on a `rule` track, with the sentence "Setting today's edition." Row-level progress is a 16dp spinner in `ink2`. No yellow. |
| Paused or off | `ink2` text ("Paused. It isn’t read for the next edition."). No grey fill. |
| Information | `ink2` help text. No blue. |

Colour is never the only cue: errors carry an icon and a sentence, success carries a check and a word, the selected chip carries a check glyph, and the checked task carries a drawn check and a strike.

### Verified contrast pairs

Computed with the WCAG 2.2 formula from the hex values above. Text pairs need 4.5:1 and control edges need 3:1. Hairlines are decorative and exempt, which is why `rule` is never text and never a control edge. Story 1.2 adds a common test that recomputes this table.

| Pair | Use | Light | Dark |
|---|---|---|---|
| `ink` on `bg` | Body text | 17.02 | 16.14 |
| `ink` on `surf` | Text on a tinted surface | 15.32 | 14.58 |
| `ink` on `field` | Field text | 17.68 | 15.59 |
| `ink` on `pop` | Menu text | 17.68 | 13.62 |
| `ink` on `glide` | Text under the wash | 15.07 | 12.21 |
| `ink` on `sel` | Selected text | 12.18 | 9.57 |
| `bg` on `ink` | Filled button label | 17.02 | 16.14 |
| `ink2` on `bg` | Metadata | 6.77 | 9.16 |
| `ink2` on `surf` | Metadata on a tinted surface | 6.09 | 8.27 |
| `ink2` on `field` | Placeholder | 7.03 | 8.85 |
| `ink2` on `pop` | Menu hint | 7.03 | 7.73 |
| `ink2` on `glide` | Metadata under the wash | 6.00 | 6.93 |
| `ink2` on `key` | Keycap label | 5.69 | 7.18 |
| `sig` on `bg` | Error and stamp on paper | 5.37 | 6.16 |
| `sig` on `surf` | Error on a hovered row | 4.84 | 5.57 |
| `sig` on `field` | Error inside a field area | 5.59 | 5.95 |
| `sig` on `glide` | Stamp under the typewriter wash | 4.76 | 4.66 |
| `sig` on `key` | Reserved | 4.52 | 4.83 |
| `onSig` on `sig` | Reserved signal fill | 5.48 | 5.96 |
| `border` on `bg` | Control edge on paper (UI, 3:1) | 3.76 | 3.90 |
| `border` on `field` | Field edge (UI, 3:1) | 3.91 | 3.77 |
| `border` on `surf` | Edge on a tinted surface (UI, 3:1) | 3.38 | 3.52 |
| `sig` on `bg` | Focus ring (UI, 3:1) | 5.37 | 6.16 |
| `rule` on `bg` | Hairline (decorative) | 1.26 | 1.44 |

Signal text never sits on `press` (4.39:1 in light).

### Named rules

**The One Signal Rule.** The signal covers at most 5% of any screen, and only for the six jobs listed under `sig`. It is never decoration, a link colour, a selected state or a button fill. Its rarity is the point.

**The Ink Button Rule.** Each screen has at most one filled (ink) button: Generate today's edition, Done, or Try again. Everything else is a line or quiet button. On Settings, "Add account" is a line button, because the footer's Generate is the filled one.

**The One Ground Rule.** Paper and chrome share the same `bg`. Chrome is set apart by type and controls, not by a second background.

**The No Literal Rule.** No `Color(0x...)` outside `ui/theme/MatutineColors.kt`. The web token gate reads the same values as CSS custom properties generated from that file.

## Typography

**Display font:** Newsreader (fallback Georgia, serif)
**Reading font:** Source Serif 4 (fallback Georgia, serif)
**Interface font:** Schibsted Grotesk (fallback the platform sans)

**Character.** Newsreader gives the page a newspaper's voice: confident, slightly condensed, with crisp serifs at display sizes. Source Serif 4 is calm for long reading. Schibsted Grotesk is a newsroom grotesk with open apertures and true weights for small labels and keys. Each face has exactly one job, so the reader can tell a headline, a paragraph and a control apart before reading a word.

### Font setup (Compose resources)

Add these files to `app/shared/src/commonMain/composeResources/font/`. All three families are under the SIL Open Font License; add each family's `OFL.txt` to `app/shared/src/commonMain/composeResources/files/licenses/`.

| File | Family | Weight | Status |
|---|---|---|---|
| `newsreader_medium.ttf` | Newsreader | 500 | Exists |
| `newsreader_semibold.ttf` | Newsreader | 600 | Add (static instance) |
| `source_serif4_regular.ttf` | Source Serif 4 | 400 | Exists. Remove the second registration as SemiBold, which synthesizes a fake bold |
| `schibsted_grotesk_regular.ttf` | Schibsted Grotesk | 400 | Add |
| `schibsted_grotesk_medium.ttf` | Schibsted Grotesk | 500 | Add |
| `schibsted_grotesk_semibold.ttf` | Schibsted Grotesk | 600 | Add |
| `ibm_plex_mono_regular.ttf` | IBM Plex Mono | 400 | No role uses it after the typewriter story. Delete it in the cleanup story |

```kotlin
// ui/theme/MatutineFonts.kt
@Composable fun newsreader() = FontFamily(
    Font(Res.font.newsreader_medium, FontWeight.Medium),
    Font(Res.font.newsreader_semibold, FontWeight.SemiBold),
)
@Composable fun sourceSerif() = FontFamily(Font(Res.font.source_serif4_regular, FontWeight.Normal))
@Composable fun schibstedGrotesk() = FontFamily(
    Font(Res.font.schibsted_grotesk_regular, FontWeight.Normal),
    Font(Res.font.schibsted_grotesk_medium, FontWeight.Medium),
    Font(Res.font.schibsted_grotesk_semibold, FontWeight.SemiBold),
)
```

- Use static files, not variable fonts, so Android, Skia (Desktop) and the web render the same weights.
- On `wasmJs` and `js`, Compose resource fonts load asynchronously. Preload the three families before the first frame (`preloadFont` in Compose resources) so the page does not reflow from the fallback. The font spike in Story 1.1 confirms the API on 1.12.2.
- The HTML token gate loads the same TTF files through `@font-face`. The web build copies them into the served bundle (Story 2.6).
- Request tabular figures for times and counts with `fontFeatureSettings = "tnum"`. The font spike confirms Schibsted Grotesk supports `tnum`. If it does not, the event time column has a fixed width so times still align.
- Never bake a colour into a `TextStyle`. Colour comes from the component, so the dark theme and any future palette apply everywhere.

### Hierarchy (mapped to Material 3 `Typography`)

`MatutineTheme` builds a Material 3 `Typography` and a `MatutineType` object for the current width class (see Layout). Sizes are in sp and scale with the platform's font scale. Three values mean Compact / Medium / Expanded.

| M3 slot | Role | Face, weight | Size (sp) | Line height (sp) | Tracking | Where |
|---|---|---|---|---|---|---|
| `displayLarge` | Masthead | Newsreader 600 | 56 / 76 / 96 | 52 / 70 / 88 | -0.03em | Edition name on the front page |
| `displayMedium` | Lead headline | Newsreader 600 | 34 / 34 / 52 | 36 / 36 / 56 | -0.02em | The lead story. At most one per page |
| `displaySmall` | Typewriter name | Newsreader 600 | 44 | 48 | -0.03em | The first line of the typewriter |
| `headlineLarge` | Secondary headline | Newsreader 500 | 23 / 23 / 26 | 28 / 28 / 30 | -0.01em | Secondary stories |
| `headlineMedium` | Title | Newsreader 600 | 24 | 28 | -0.01em | Settings group titles, Interests questions, empty-state titles |
| `headlineSmall` | Bar title | Newsreader 600 | 22 | 28 | -0.01em | Screen title in the bar, the docked edition name |
| `titleLarge` | Note headline | Newsreader 500 | 19 | 24 | 0 | Note stories |
| `titleMedium` | Sub-heading | Schibsted Grotesk 600 | 16 | 22 | 0 | "News", "Calendars", "With these topics", "Keys" |
| `titleSmall` | Section label | Schibsted Grotesk 600, uppercase | 13 | 16 | +0.07em | Briefing, Calendar, Tasks |
| `bodyLarge` | Briefing | Source Serif 4 400 | 19 / 19 / 21 | 30 / 30 / 32 | 0 | The briefing paragraph |
| `bodyMedium` | Reading | Source Serif 4 400 | 17 | 26 | 0 | Story decks, events, tasks, the task field |
| `bodySmall` | Interface text | Schibsted Grotesk 400 | 15 | 22 | 0 | Help text, empty lines, notices, the status sentence |
| `labelLarge` | Control | Schibsted Grotesk 500 (600 on the filled button) | 15 | 20 | 0 | Buttons, chips, segments, menu items |
| `labelMedium` | Meta | Schibsted Grotesk 500 | 14 | 20 | 0 | Field labels, source lines, the date line, row metadata |
| `labelSmall` | Key | Schibsted Grotesk 600 | 12 | 16 | 0 | Keycaps, tooltips |

Matutine roles outside the Material slots, in `MatutineType`:

| Role | Face, weight | Size / line height (sp) | Where |
|---|---|---|---|
| `deckLead` | Source Serif 4 400 | 18 / 28, Expanded 21 / 32 | The lead story's deck |
| `rowTitle` | Schibsted Grotesk 500 | 16 / 22 | Source and calendar row names |
| `input` | Schibsted Grotesk 400 | 16 / 24 | Text typed in settings fields and the command field |
| `time` | Schibsted Grotesk 600, `tnum` | 15 / 20 | Event times |
| `stamp` | Schibsted Grotesk 600, +0.08em | 12 / 16 | SAMPLE EDITION |

The typewriter uses the page's own roles at the Compact headline sizes (lead 34, secondary 23, note 19), so every line stays at reading size while it is edited. Its first line uses `displaySmall`.

### Named rules

**The Measure Rule.** Prose never runs wider than 65ch of its own style: the briefing, story decks, help text and notices. In Compose, `Modifier.readingMeasure(style)` caps the width at 65 times the advance of "0" in that style, measured with `rememberTextMeasurer()`. Headlines balance (`LineBreak.Heading`); prose wraps with `LineBreak.Paragraph`.

**The One Job Rule.** Each face does one job. A control is never set in a serif, a headline is never set in the grotesk, and nothing is set in monospace.

**The Label Is The Heading Rule.** Briefing, Calendar and Tasks are the section headings themselves, set in `titleSmall`. Nothing sits above a heading as an eyebrow or kicker.

## Layout

The spatial model is a newspaper page inside a soft app shell. The page has a measure, columns and hairlines. The shell has a bar and, on some screens, a footer. Space does the grouping; containers are rare.

### Spacing (4dp grid)

Every padding, gap and offset is a multiple of 4dp, taken from `MatutineSpacing`. Line heights are tuned to each face and are not forced onto the grid.

| Token | dp | Typical use |
|---|---|---|
| `s1` | 4 | Icon-to-label inside a chip, keycap gap |
| `s2` | 8 | Between buttons in a row, chip gap, label-to-field |
| `s3` | 12 | Masthead to date line, icon-to-label in a button |
| `s4` | 16 | Compact gutter, field-to-field, padding in a row |
| `s5` | 20 | Story top padding, `DataCard` padding |
| `s6` | 24 | Story bottom padding, footer padding |
| `s8` | 32 | Between front-page sections, top of a settings group |
| `s10` | 40 | Medium gutter, gap between story columns |
| `s12` | 48 | Expanded gutter, gap between the typewriter sheet and its aside |
| `s16` | 64 | Gap between main column and rail, settings index and form, Interests form and preview |
| `s20` | 80 | Bottom padding at the end of the front page |

Rhythm: tight inside a group (4–12), generous between groups (32–64). There is always more space above a heading than below it: 32 above a section label and 16 below it, 32 above a group title and 16 below it.

### Width classes

`WidthClass` is computed once by `MatutineTheme` from the window's width in dp (`LocalWindowInfo.containerSize`) and provided through `LocalWidthClass`. It is the same rule on every platform. It is not the platform: an Android tablet in landscape gets Expanded, and a narrow desktop window gets Compact.

| Class | Window width | Typical device |
|---|---|---|
| Compact | < 600dp | Phone, narrow browser |
| Medium | 600–839dp | Small tablet, foldable, half-width desktop window |
| Expanded | ≥ 840dp | Desktop window, browser, large tablet |
| Expanded, wide | ≥ 1180dp | Widens the front-page rail to 340dp and adds the typewriter's reference aside |

Control height follows the input, not the width: **48dp on Android at every width**, 48dp on the web below Expanded (a phone browser is a touch device), and 40dp on Desktop and on the web at Expanded. Every touch target on Android is at least 48dp even when its visible mark is smaller (the 22dp checkbox, the 36dp segment).

### Navigation model

Matutine has two places, not a set of destinations: the front page, and the chrome that changes it (Settings and its Interests screen, Admin and its Interests screen on the web, and the typewriter on Desktop). There is no archive, second page or day switcher (PRD). So there is **no bottom navigation bar and no navigation rail** at any width. A two-item bar would cost a permanent 80dp strip on every phone for one tap that the top bar already offers (Hick's law with one choice; Material reserves navigation bars for three to five destinations). Navigation stays exactly the current `MatutineScreen` and `WebPaperScreen` transitions.

What fills those roles instead:

| Requested pattern | Matutine equivalent |
|---|---|
| Bottom navigation (Compact) | The top bar: the Settings button and the More button, both within thumb reach of the top edge. On Android, system back follows the existing Return and Back transitions (Story 2.4) |
| Bottom sheet for secondary actions (Compact) | The More button opens a bottom sheet with New edition now and Interests (Android). The web bar holds only Admin, so it has no More button |
| Navigation rail (Medium) | None. The bar keeps the Settings button; More opens an anchored menu instead of a sheet |
| Persistent collapsible sidebar (Expanded) | Each screen's own side column: the front page's Calendar and Tasks rail, the Settings section index, the Interests preview, the typewriter aside. Each collapses into the single column below 840dp (the aside below 1180dp) |
| Master-detail split pane (Expanded) | Settings: section index (master) and the form (detail), with number keys to jump. Interests: the form and a live preview of the next edition's lead |

### The shell at each width

| | Compact (< 600) | Medium (600–839) | Expanded (≥ 840) |
|---|---|---|---|
| Bar height | 56dp | 56dp | 64dp |
| Bar content | Edition name (only once docked), Settings, More | Same, with more padding | Three zones: edition name (docked) · command field (max 380dp) · Typewriter, New edition now, Settings |
| Secondary actions | Bottom sheet | Anchored menu | Inline in the bar, plus the command list |
| Gutter | 16dp | 40dp | 48dp |
| Content max width | Full width | 720dp, centered | 1200dp, centered |
| Footer actions (Settings, Interests, Admin) | The primary action only, full width; Return is the bar's back button | One row, aligned to the end | One row, aligned to the end |
| Keys | None | Desktop only: the screen's keys, without the command field | `/` or Ctrl K, `?`, the screen's keys, tooltips "Press X" (Desktop and web) |
| Pointer states | Pressed only | Pressed only | Hover tint, pressed tint, focus ring |

### Screen structures

| Screen | Compact | Medium | Expanded |
|---|---|---|---|
| Front page | One column: masthead, status line, notices, extras, briefing, lead, other stories, Calendar, Tasks | One centered column of stories (720dp); Calendar and Tasks side by side below them (two equal columns, 40dp gap) when the column is at least 600dp | Masthead and status line span the page. Then a main column (fills) and a rail (300dp; 340dp at ≥ 1180dp), 64dp apart. The lead spans the main column; when the main column is at least 600dp, the other stories split into two columns (40dp gap), read down the left column then the right. The rail holds Calendar then Tasks and stays in view while the stories scroll, when it is shorter than the window |
| Settings | Groups stacked, no index | One centered column, 640dp | Section index (210dp, stays in view) and form (640dp), 64dp apart, centered in the 1200dp container |
| Interests | Questions, then the preview | Same, centered 640dp | Form (640dp) and preview (320dp, stays in view), 64dp apart |
| Typewriter | Not reached (Desktop only, and the window's minimum width is 720dp) | 40dp gutters, the 112dp rank gutter, the editor fills | The 112dp rank gutter and the editor (up to 700dp), centered. At ≥ 1180dp, a 280dp aside 48dp to the right, all inside the 1200dp container |
| Admin (web) | As Settings, Compact | As Settings, Medium | As Settings, Expanded |
| Token gate (web) | One column, 16dp gutter | Centered 400dp column | Centered 400dp column |

Assistive-technology and focus order always follows reading order: masthead, sample stamp, status, briefing, stories in rank order, Calendar, Tasks. A visual rail or column never changes it.

### Insets and windows

- Android draws edge to edge. The bar pads for `WindowInsets.statusBars`, the footer and the bottom sheet pad for `WindowInsets.navigationBars`, and focused fields near the bottom use `imePadding()`.
- Desktop opens at 1280 × 860dp, centered, with a minimum of 720 × 560dp. Closing still saves the typewriter first, then hides to the tray when one exists.
- The web page keeps `width=device-width, initial-scale=1` and scrolls inside the Compose viewport.

## Elevation & Depth

Matutine is flat. Depth comes from tone (`bg`, `surf`, `field`) and hairlines. Shadows exist only for things that float above the page and for the selected segment, so a shadow always means "this is above the page" or "this one is chosen".

### Shadow vocabulary

| Token | Compose | Prototype CSS | Use |
|---|---|---|---|
| `elevation.none` | none | none | Everything by default: bar, page, rows, fields, buttons, `DataCard`, notices |
| `elevation.lift` | `Modifier.shadow(2.dp, shape, ambientColor = shade, spotColor = shade)` | `0 1px 2px shade, 0 3px 10px -3px shade` | The selected segment and the selected radio pill only |
| `elevation.pop` | `Modifier.shadow(16.dp, shape, ambientColor = shade, spotColor = shade)` | `0 2px 6px shade, 0 22px 48px -10px shade` | Command list, menus, the bottom sheet |

### Border or shadow, never both

| Edge | Width, colour | Where |
|---|---|---|
| Hairline | 1dp `rule` | Between stories, events, settings groups and source rows; the docked bar's bottom edge |
| Control edge | 1dp `border` | Text fields at rest, line buttons, topic chips at rest, the checkbox, the switch track |
| Focused field | 1dp `ink` plus 1dp `ink` inner ring (2dp total) | A focused text field or command field |
| Page rule | 2dp `ink` | Under the masthead, above the stories |
| Notice | 1dp `sig` | The "That feed didn't load." notice |
| Focus ring | 2dp `sig`, 2dp outside the shape | Any keyboard-focused control on Desktop and web |

A surface with `elevation.pop` has no border. A bordered surface has no shadow. A tinted surface (`surf`, `glide`) has neither.

**The Flat Paper Rule.** Nothing on the front page has a shadow. Stories, the rail, the briefing and the tasks sit on the paper. Only the command list and menus float.

### Layer order

Content 0 · bar 5 · popovers (command list, menus) 30 · tooltip 40 · bottom sheet and scrim 50. Popovers use `Popup`, so the order holds across the bar and the page.

## Shapes

Soft and round in the chrome, square on the paper. Small controls are pills. Containers have moderate corners. The page itself (rules, columns, the masthead) is square.

| Token | dp | `RoundedCornerShape` | Use |
|---|---|---|---|
| `xs` | 6 | `RoundedCornerShape(6.dp)` | Keycaps, the task checkbox |
| `sm` | 12 | `RoundedCornerShape(12.dp)` | Text fields, the tooltip, menu items and command rows |
| `md` | 16 | `RoundedCornerShape(16.dp)` | `DataCard`, the notice, the cursor wash, row hover, the undo bar |
| `lg` | 20 | `RoundedCornerShape(20.dp)` | Command list, menus, the bottom sheet's top corners |
| `full` | pill | `RoundedCornerShape(50)` / `CircleShape` | Buttons, chips, segments, switches, the command field, icon buttons, monograms |

Material 3 `Shapes`: `extraSmall` = `xs`, `small` = `sm`, `medium` = `md`, `large` = `lg`, `extraLarge` = `lg`. No corner above 20dp, and pills only for controls up to 48dp tall.

## Components

The API, parameters and states of each primitive are in `ux-redesign-spec.md` §2. This section fixes how they look.

### Buttons

- **Shape:** pill (`full`). Height 48dp on touch, 40dp on pointer. Horizontal padding 16dp, 8dp between an icon and its label. Icons are 20dp.
- **Primary (`PrimaryButton`):** `ink` fill, `bg` label in `labelLarge` at 600. One per screen.
- **Secondary (`SecondaryButton`):** transparent, 1dp `border` edge, `ink` label.
- **Quiet (`QuietButton`):** transparent, no edge, `ink` label. Hover and press fill with `surf`.
- **Icon (`AppIconButton`):** 48dp circle, 20dp icon in `ink`, hover `surf`. Always has a content description.
- **Busy:** the label stays the same and the icon spins (1.1s linear). The width never changes. The button ignores repeat presses while busy.
- **Disabled:** `ink2` label; the primary button keeps a `rule` fill, the secondary a 1dp `rule` edge, the quiet button neither.
- **Hover (pointer):** 150ms colour change. The filled button mixes 14% `bg` into `ink`.

### Text fields

- **Style (`AppTextField`):** label above in `labelMedium`, `field` fill, 1dp `border`, 12dp corners, `input` text, `ink2` placeholder, `sig` caret. Height 48dp on touch, 42dp on pointer.
- **Focus:** the border turns `ink` and gains a 1dp inner ring.
- **Error:** an alert icon and the sentence below the field in `sig` `labelMedium` (14sp, 500). The previous saved value stays until a new one succeeds.
- **Password:** masked, with no reveal control (matches today).
- **Add field (`AddField`):** a field and a 48dp (pointer 40dp) round `+` button, 8dp apart. Enter adds.

### Chips and choices

- **Topic chip (`ToggleChip`):** pill, 1dp `border`, plus icon and label. Selected: `ink` fill, `bg` label, check icon. Role is checkbox.
- **Own-topic chip (`RemovableChip`):** pill on `glide`, no edge, with a 40dp (pointer 32dp) round remove button.
- **Summary chip:** small pill on `surf` (`labelMedium`); own topics on `glide`.
- **Segmented choice (`SegmentedChoice`):** `surf` track with 3dp padding. Options are 36dp pills in `ink2`. The selected option is `field` with `elevation.lift` and an `ink` 600 label. On phones it fills the width with 44dp options. Role is radio group.
- **Radio pills (`RadioPills`):** same track, options with a radio dot (18dp ring, 9dp `ink` dot when on).
- **Switch (`AppSwitch`):** 44 × 26dp track with a 1.5dp `border` edge and `field` fill; the thumb is `border`. On: `ink` track, `bg` thumb, 200ms slide (`motion.standard`).
- **Checkbox (in `CheckRow`):** 22dp, 1.5dp `border`, 6dp corners. Checked: `ink` fill with a check drawn in `bg` over 280ms. The task text strikes through in `ink2`.

### Containers

- **`DataCard`:** `surf` fill, 16dp corners, 20dp padding, no edge, no shadow. Used for the Interests preview, the CalDAV account form and the empty source line. Never inside another `DataCard`, never around a story, never used to make equal tiles.
- **Rows (`SourceRow`, `CheckRow`, settings rows):** separated by `rule` hairlines, no background. Hover fills a 16dp-corner `surf` shape that bleeds 8dp past the text on each side.
- **Popovers:** `pop` fill, 20dp corners, 6dp padding, `elevation.pop`. Items are 44dp (touch 48dp) with 12dp corners; the active item is `glide`.
- **Bottom sheet:** `pop` fill, 20dp top corners, a 32 × 4dp handle in `border`, `scrim` behind. Items are 56dp rows with a 20dp icon.

### Navigation chrome

- **Bar:** `bg`, no shadow. On the front page the edition name docks into the bar (fade and rise, 300ms) once the masthead scrolls past 70dp, and a `rule` hairline appears. On other screens the bar is always docked: back button, then the title in `headlineSmall`.
- **Command field (Expanded):** 44dp pill on `surf`, placeholder "Type a command", a `/` keycap at the end. Open: `field` fill, 1dp `ink` edge and inner ring, `Esc` keycap, the command list below (max 6 rows). It runs actions; it is not a search box.
- **Key hints:** keycaps on `key`, `labelSmall` in `ink2`, 24dp tall. They appear after the first key press and hide on pointer use. Tooltips read "Press X" in `inverseSurface` after 400ms of hover, or at once on keyboard focus.

### Front-page signatures

- **Masthead:** the edition name in `displayLarge`, the date line in `labelMedium` `ink2`, the SAMPLE EDITION stamp as a 1dp `sig` outline pill with `stamp` text. At Expanded the date and stamp sit at the right, aligned to the name's baseline area.
- **Status line:** a 2dp line under the masthead. At rest `ink`. While generating, a `rule` track with a `sig` segment sweeping across (1.15s, eased, looping), and "Setting today's edition." below it in `bodySmall` 500. When the edition lands, it flashes `sig` for 1.1s, then returns to `ink`.
- **Story:** headline in its rank's role, source line in `labelMedium` `ink2`, deck in `bodyMedium` (`deckLead` for the lead). Stories after the lead are separated by `rule` hairlines. The headline is the link: an underline draws in from the left on hover and when the story has the cursor (350ms). No card, no shadow, no thumbnail.
- **Cursor wash (`GlideHighlight`):** a `glide` shape with 16dp corners that bleeds 20dp past the story on each side. It glides between stories (J / K) in 340ms.
- **Notice:** 1dp `sig` edge, 16dp corners, alert icon, the sentence, and a quiet underlined action (Settings).

### Motion

| Token | Value | Use |
|---|---|---|
| `motion.fast` | 150ms, `FastOutSlowInEasing` | Hover and colour changes |
| `motion.standard` | 200ms, `EaseOut` (0.16, 1, 0.3, 1) | Popover and sheet entrance (fade and 4dp rise), the docking name |
| `motion.glide` | 340ms, `CubicBezierEasing(0.16f, 1f, 0.3f, 1f)` | The cursor wash, the typewriter story move. The authored moment |
| `motion.check` | 280ms, `CubicBezierEasing(0.65f, 0f, 0.35f, 1f)` | The drawn check |
| `motion.sweep` | 1150ms loop, `CubicBezierEasing(0.45f, 0f, 0.2f, 1f)` | The status line while generating |

Motion starts from a visible default; nothing fades in on load. When the platform asks for reduced motion (`prefersReducedMotion()`: Android animator scale 0, web `prefers-reduced-motion`), durations drop to zero, the sweep becomes a static `sig` segment, and the wash jumps instead of gliding.

### Browser and platform surfaces

- Text selection: `LocalTextSelectionColors(handleColor = sig, backgroundColor = sel)`.
- Caret: `cursorBrush = SolidColor(sig)` in every text field and in the typewriter.
- Scrollbars on Desktop: `LocalScrollbarStyle` with an 8dp thumb in `border`, `rule` on hover-out, 4dp corners. Phones show none.
- Ripple on Android: `ink` at 10% for pressed states. Desktop and web use the hover and pressed tints and no ripple.
- Focus ring: 2dp `sig`, 2dp outside the control's shape, shown only for keyboard focus (`LocalInputModeManager.current.inputMode == InputMode.Keyboard`).

### Icons

Authored `ImageVector`s in `ui/icons/MatutineIcons.kt`, drawn on a 24dp grid with a 1.75dp round-capped stroke (paths adapted from Lucide, ISC licence). The set: Sliders, Refresh, Keyboard, More, Check, Plus, Back, Chevron, Alert, Sun, Moon, Monitor, Open, Circle, CheckCircle, Close, Trash, Calendar, Phone, Up, Down, Tag, Rss. No Material icons dependency, no emoji, no Unicode glyphs as icons. Keycap arrows use Up and Down.

## Do's and Don'ts

### Do:

- **Do** keep the reader's topics as the only visible source of importance. Rank is drawn by type size and order; the client never re-sorts stories.
- **Do** cap prose at 65ch (`Modifier.readingMeasure`), and center the page at 720dp (Medium) and 1200dp (Expanded).
- **Do** use one filled ink button per screen, and line or quiet buttons for everything else.
- **Do** keep the signal to its six jobs: status line, stamp, error, notice border, focus ring, caret.
- **Do** give every error a sentence that names the problem, in the exact strings from the PRD and the view models, with the alert icon.
- **Do** use Undo instead of a confirmation dialog: Remove shows "Removed Dev Wire." with Undo for 8 seconds.
- **Do** show saving inline: "Saved." beside the group or question that changed, never a toast.
- **Do** keep 48dp touch targets on Android, and 40dp controls on Desktop and Expanded web.
- **Do** theme the surfaces nobody draws: selection, caret, scrollbars, focus ring, tabular figures.
- **Do** keep reading and focus order identical to the visual reading order at every width.
- **Do** read every colour from `MatutineTheme.colors`, every size from `MatutineSpacing` and `MatutineShapes`, and every text style from `MatutineTheme.type`.

### Don't:

- **Don't** use gradients of any kind: no gradient text, no gradient fills, no glow halos.
- **Don't** put a card inside a card, wrap stories in cards, or lay out equal tiles of icon, heading and text.
- **Don't** put a border and a shadow on the same surface, or a shadow on anything that sits on the page.
- **Don't** add a bar down one side of a box (side-stripe borders), in any colour or state.
- **Don't** put an eyebrow, kicker or section number above a heading.
- **Don't** use glass, blur or translucency as decoration.
- **Don't** use emoji or Unicode characters as icons, or mix icon sets.
- **Don't** use monospace. The typewriter is set in the page's own type.
- **Don't** add a bottom navigation bar, navigation rail or drawer. There are two places, and the bar reaches both.
- **Don't** show rank with colour, badges, numbers, thumbnails or containers.
- **Don't** open a modal where Undo works, or a dialog to confirm leaving a form (forms save as they go).
- **Don't** hide a control behind hover alone. Key hints are an addition; every action also has a visible control or a command.
- **Don't** let a busy button change its label or width.
- **Don't** let Material 3 defaults leak: no template purple, no tonal elevation tint, no `TopAppBar` shadow, no default ripple colour.
- **Don't** use a shimmer on loading placeholders. Skeleton blocks are flat `surf` with a slow opacity pulse (1.6s), static under reduced motion.
- **Don't** use "feed", "issue", "digest" or "article" for the edition or a story. "Feed" names an RSS or Atom source only.
