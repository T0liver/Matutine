# Current theme audit

Audit date: 2026-12-02. This describes the theme as implemented. `DESIGN.md` is the written Newsprint spine (`_bmad-output/planning-artifacts/ux-designs/ux-Matutine-2026-11-07/DESIGN.md`). Where the code and that spine differ, both are recorded.

The PRD (`prd.md` FR-4) says the redesign may replace theme, palette, type, elevation, and motion. It still requires WCAG 2.2 AA for text and controls on all three clients, English only, Android touch targets of at least 48dp, and Desktop/web chrome controls of at least 40px.

## 1. Theme entry

**File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/theme/MatutineTheme.kt`

```kotlin
fun MatutineTheme(
    editionColors: MatutineEditionColors = MatutineEditionColors.newsprint(),
    content: @Composable () -> Unit,
)
```

Call sites:

- `MatutineApp` passes `resolveEditionTheme(viewModel.editionTheme)`.
- `ServerPaperApp` calls `MatutineTheme { }` with the default, so the web paper always uses Newsprint even if the server settings contain another theme id.

What `MatutineTheme` actually installs:

| Slot | Set? | Value |
|---|---|---|
| `MaterialTheme.colorScheme` | Partial light scheme only | Mapped from `editionColors` (table below) |
| `MaterialTheme.typography` | No | Material 3 defaults |
| `MaterialTheme.shapes` | No | Material 3 defaults. Screens then override corners locally |
| `LocalMatutineEditionColors` | Yes | The `editionColors` argument |
| `LocalMatutineEditionTypography` | Yes | `rememberMatutineEditionTypography(compactMasthead = true)` always |
| `LocalContentColor` | Yes | `editionColors.ink` |
| Dark color scheme | No | `darkColorScheme` is never built. No system-dark branch |

The content sits in a `Box(Modifier.fillMaxSize())`. No window inset beyond what each screen adds with `safeContentPadding()`.

**Color scheme mapping** (`lightColorScheme` in `MatutineTheme.kt`):

| Material role | Token |
|---|---|
| `primary` | `editionColors.accent` |
| `onPrimary` | `editionColors.paper` |
| `secondary` | `editionColors.inkSecondary` |
| `onSecondary` | `editionColors.paper` |
| `background`, `surface` | `editionColors.paper` |
| `onBackground`, `onSurface` | `editionColors.ink` |
| `onSurfaceVariant` | `editionColors.inkSecondary` |
| `error` | `editionColors.error` |
| `onError` | `editionColors.paper` |

Unspecified Material roles (surfaceVariant, outline, primaryContainer, and the rest) stay at Material 3 light defaults. That includes the template purple container. Most product UI never reads those roles because screens pass explicit colors. A new Material component dropped in without overrides would pick up the defaults.

`DESIGN.md` `{colors.on-accent}` is `#FFFFFF`. The code never defines that token. Buttons put paper (`#F6F1E6`) on ink, not white on accent. Accent is not used as a button fill.

## 2. Color tokens

### 2.1 `NewsprintColors`

**File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/theme/NewsprintColors.kt`

| Token | Hex | `DESIGN.md` name | Used for |
|---|---|---|---|
| `paper` | `#F6F1E6` | `colors.paper` | Edition canvas, button label on ink, field text-on-ink |
| `ink` | `#1A1612` | `colors.ink` | Text, primary button fill, borders on chrome fields, checkbox |
| `inkSecondary` | `#4E4942` | `colors.ink-secondary` | Meta style default, "Selected" label |
| `rule` | `#C9C1B4` | `colors.rule` | Hairlines, settings divider. Not text |
| `accent` | `#7A2424` | `colors.accent` | Masthead underline, `SAMPLE EDITION` |
| `error` | `#8B1E1E` | `colors.error` | Field errors, notices, typewriter error |
| `chrome` | `#EFEBE3` | `colors.chrome` | Settings, Admin, Interests, token-gate CSS, error screens |
| `field` | `#FFFCF6` | `colors.field` | Chrome text fields, unselected interest chips |

`DESIGN.md` contrast notes (ink on paper ~16:1, ink-secondary ~7.9:1, accent ~8.9:1, error ~8.1:1) are claims in that spine. This audit did not remeasure them.

### 2.2 `MatutineEditionColors`

**File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/theme/MatutineEditionColors.kt`

Data class fields: `paper`, `ink`, `inkSecondary`, `rule`, `accent`, `error`.

`newsprint()` copies those six from `NewsprintColors`. **`chrome` and `field` are not on the edition palette.** Settings, Admin, and Interests always paint `NewsprintColors.chrome` and `NewsprintColors.field`, not `EditionThemeColors.current`. A future theme that only replaces `MatutineEditionColors` would restyle the paper and leave the chrome screens on Newsprint.

`EditionThemeColors.current` is a composable getter over `LocalMatutineEditionColors`.

### 2.3 Theme resolution (one theme)

**File:** `MatutineEditionColors.kt` `resolveEditionTheme`.

```kotlin
fun resolveEditionTheme(themeId: String): MatutineEditionColors = when (themeId.trim().lowercase()) {
    DEFAULT_EDITION_THEME -> MatutineEditionColors.newsprint()
    else -> MatutineEditionColors.newsprint()
}
```

`DEFAULT_EDITION_THEME` is `"newsprint"` (`core/src/commonMain/kotlin/hu/toliver/matutine/edition/ReaderSettings.kt`). `EDITION_THEME_OPTIONS` contains only `"newsprint"` to `"Newsprint"`. Android Settings still shows a Theme picker. Every id, including unknown ones, resolves to Newsprint. `DESIGN.md` says other themes are named in settings and are not palettes yet. That matches the code.

`editionForceSingleColumnForLayout` in `EditionLayout.kt` has the same shape: `"newsprint"` and the `else` branch both call `editionForceSingleColumn()`. `EDITION_LAYOUT_OPTIONS` is only `"newsprint"` to `"Newsprint columns"`. The Layout picker does not change layout.

### 2.4 Hardcoded colors outside the token objects

Search of `**/*.kt` for `Color(0x` found **only** `NewsprintColors.kt`. No other Compose `Color(0x...)`.

Other color literals:

| Location | Literal | Notes |
|---|---|---|
| `app/webApp/src/webMain/resources/styles.css` | `#efebe3`, `#1a1612`, `#fffcf6`, `#8b1e1e`, `#f6f1e6` | Token-gate CSS duplicates Newsprint hex. Radius and type do not match Compose |
| `styles.css` boot spinner | `#ccc`, `#333` | Not Newsprint |
| `index.html` SVG | `stroke="#ccc"`, `stroke="#333"` | Same spinner |
| `MatutineTrayIcon.kt` | `java.awt.Color(26, 26, 26)`, `java.awt.Color(245, 241, 232)` | Near ink/paper, not the tokens (`26,22,18` and `246,241,230` would match) |
| Android launcher vectors | `#6075f2`, `#6b57ff`, gradient | Compose Multiplatform template. Not referenced by the edition |
| Android notification | `android.R.drawable.ic_dialog_info` | Platform icon, no tint token |

`styles.css` also sets `font-family: "Source Serif 4", Georgia, "Times New Roman", serif` on `html, body`. The gate does not load the embedded Source Serif file. Compose embeds the font; the HTML gate relies on an installed family or the Georgia fallback. The Continue button switches to `system-ui`.

## 3. Typography

**File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/theme/MatutineEditionTypography.kt`

**Fonts** (Compose resources, `publicResClass = true` in `app/shared/build.gradle.kts`):

| File | Family in code | Weight loaded |
|---|---|---|
| `app/shared/src/commonMain/composeResources/font/newsreader_medium.ttf` | Newsreader | Medium only |
| `app/shared/src/commonMain/composeResources/font/source_serif4_regular.ttf` | Source Serif 4 | The same Regular file is registered twice, as `Normal` and as `SemiBold` |
| `app/shared/src/commonMain/composeResources/font/ibm_plex_mono_regular.ttf` | IBM Plex Mono | Normal |

There is no bold or italic face. Kicker "SemiBold" is the Regular file with `FontWeight.SemiBold`, so the renderer synthesizes or falls back. `DESIGN.md` asks for kicker weight 600.

`rememberMatutineEditionTypography(compactMasthead: Boolean = true)`:

| Style | Family | Size when `compactMasthead = true` (always, today) | Size when false (defined, never requested) | Line height | Tracking | Color baked into the style |
|---|---|---|---|---|---|---|
| `masthead` | Newsreader Medium | 32.sp | 40.sp | size × 1.05 | -0.02em | `NewsprintColors.ink` |
| `mastheadCompact` | Newsreader Medium | 32.sp | 32.sp | 33.6.sp | -0.02em | ink |
| `lead` | Newsreader Medium | 28.sp | 34.sp | size × 1.15 | -0.015em | ink |
| `leadCompact` | Newsreader Medium | 28.sp | 28.sp | 32.2.sp | none | ink |
| `story` | Newsreader Medium | 22.sp | same | 27.5.sp | none | ink |
| `note` | Newsreader Medium | 18.sp | same | 23.4.sp | none | ink |
| `briefing` | Source Serif | 18.sp | same | 26.1.sp | none | ink |
| `body` | Source Serif | 16.sp | same | 23.2.sp | none | ink |
| `meta` | Source Serif | 13.sp | same | 17.55.sp | none | `inkSecondary` |
| `kicker` | Source Serif SemiBold | 12.sp | same | 15.6.sp | 0.08em | `inkSecondary` |
| `typewriter` | IBM Plex Mono | 16.sp | same | 24.8.sp | none | ink |

`MatutineTheme` always passes `compactMasthead = true`. Wide layout still uses `typography.masthead` (32.sp, not 40) and `typography.leadCompact` for the lead story (`EditionScreen.StoryRow`). The 40.sp / 34.sp styles exist and are unused.

`DESIGN.md` also defines `typography.chrome-body` (Source Serif 16 / 400 / 1.4). There is no such style. Chrome uses `body` or `story`.

**Inline `TextStyle(...)`:** the only `TextStyle(` constructors are inside `MatutineEditionTypography.kt`. Everywhere else uses a style from `LocalMatutineEditionTypography` plus `.copy(color = ...)`, `.copy(textDecoration = TextDecoration.LineThrough)`, or both.

**Color copies fight the theme.** Styles bake `NewsprintColors.ink`, not `editionColors.ink`. Call sites then `.copy(color = EditionThemeColors.current.ink)` in some places and `.copy(color = NewsprintColors.ink)` in Settings, Admin, and Interests. Masthead `Text` uses `typography.masthead` **without** a color copy, so the name stays Newsprint ink even if `editionColors` changed. Meta and kicker stay `inkSecondary` from the style. Because resolution always returns Newsprint, this is invisible today and will be wrong the moment a second palette is added.

`StoryRankSizes` (`app/shared/.../edition/StoryRankSizes.kt`) duplicates the compact sizes as integers 28 / 22 / 18. `StoryRow` does not read it. It selects `leadCompact`, `story`, or `note`.

Material `Typography` is never passed to `MaterialTheme`. `Button` and `OutlinedTextField` still carry Material default label styles; the screens override the visible label with an inner `Text(style = typography.body)`.

## 4. Shape

No `Shapes` object. No `MaterialTheme(shapes = ...)`.

| Surface | Corner | Where |
|---|---|---|
| Edition, masthead, stories, checkbox, task field | `RoundedCornerShape(0.dp)` or no clip | `EditionScreen.kt` |
| Chrome buttons and chrome fields | `RoundedCornerShape(4.dp)` | Settings, Admin, Interests, sample-retry button |
| Typewriter Discard | `RoundedCornerShape(4.dp)` | `TypewriterScreen.kt` |
| Interest chips | `RoundedCornerShape(4.dp)` | `InterestsScreen.kt` |
| Token gate input and button | `border-radius: 2px` | `styles.css` |
| Tray bitmap | AWT round rect radius 4 inside 22px | `MatutineTrayIcon.kt` |

`DESIGN.md` `rounded.md` (8) and `rounded.full` are unused. `rounded.sm` is 4px. The token gate uses 2px, so it does not match `rounded.sm`.

Edition is flat. No `shadow`, `elevation`, or scrim in the product screens. `DESIGN.md` allows Material elevation only on a dialog that confirms leaving a dirty chrome form. That dialog does not exist.

## 5. Spacing and hardcoded `.dp`

There is no spacing token object in code. `DESIGN.md` scale is 4, 8, 12, 16, 24, 40, plus `margin-compact` 16, `margin-wide` 48, `column-gap` 24.

Every padding and size below is a literal `.dp` at the call site.

**Edition** (`EditionScreen.kt`)

| Value | Use |
|---|---|
| 24.dp | Padding on sample-failure and other-error |
| 16.dp | Page padding, section spacing, chrome-button spacing, wide column gap, retry spacer |
| 12.dp | Space around story hairlines |
| 8.dp | Masthead stack, block stacks, extra spacer before the body, event gaps, task block |
| 4.dp | Story headline-to-deck stack, task row vertical padding, button shape |
| 2.dp | Accent underline stroke, event title-to-time stack |
| 1.dp | Rules, checkbox border, wide column divider |
| 0.dp | Task field corners, checkbox corners, story column spacing |

**Constants** (`EditionLayout.kt`): `EditionWideLayoutMinWidth = 960.dp`, `EditionRailWidth = 280.dp`.

**Chrome screens** (Settings, Admin, Interests): page `padding(24.dp)`, `spacedBy(16.dp)` or `8.dp`, borders `1.dp`, corners `4.dp`, chip horizontal `padding(16.dp)`.

**Typewriter:** page `16.dp`, spacers `8.dp` and `12.dp`, Discard `height(40.dp)`, border `1.dp`, horizontal padding `16.dp`.

**Controls:** `chromeControlMinHeight()` returns `48.dp` on Android and `40` density-independent pixels elsewhere (`ChromeControls.kt`). Buttons also set `heightIn(min = controlHeight)`.

**Not implemented from `DESIGN.md`:** wide page margin 48, column gap 24, spacing step 40 between masthead / briefing / blocks. Wide and compact both use 16.dp page padding and 16.dp gaps. Block separation is 16.dp, not 40.

**Task checkbox** is `size(16.dp)`. `DESIGN.md` asks for 16px, so the size matches. The hit target matches the 48dp rule only on Android, because only then the row adds `minimumInteractiveComponentSize()`.

**Field borders vs the spine.** `DESIGN.md` text fields: 1px `rule` border, 2px ink focus outline with 2px offset. Compose chrome fields set **both** `focusedBorderColor` and `unfocusedBorderColor` to `NewsprintColors.ink`. The paper task field uses `rule` unfocused and `ink` focused, and square corners. The HTML gate uses a 1px ink border always.

## 6. Icons

There is no icon set and no `androidx.compose.material.icons` import.

| Mark | Implementation | Inconsistent with |
|---|---|---|
| Task complete | 16.dp square, ink border, ink fill when completed. No check glyph | A check would be a new symbol; today the fill is the only state |
| Interest selected | Chip fills ink. No check icon | Same |
| Theme/layout selected | The word "Selected" | No radio |
| Tray | Hand-drawn 22px bitmap, AWT colors | Newsprint tokens and the launcher |
| Launcher | Template Compose hexagon, blue/violet | Newsprint |
| Notification | `android.R.drawable.ic_dialog_info` | Launcher and tray |
| Web boot | SVG circles `#ccc` / `#333` | Compose `CircularProgressIndicator`, which uses `EditionThemeColors.current.ink` |
| Stories | No thumbnail, no link icon. The whole block is clickable | `DESIGN.md` says story links stay ink. The headline is not underlined |

## 7. Platform differences

Source sets that contain UI, and the flags that change it. There is no `iosMain`.

### 7.1 Adaptive layout

`WindowSizeClass` / `calculateWindowSizeClass`: **not used**.

The only breakpoint is local to the edition:

- `usesWideEditionLayout(contentWidth, forceSingleColumn)` is true when width `>= 960.dp` and force is false.
- Measured with `BoxWithConstraints` inside `EditionScreen`, after `safeContentPadding()`, so the compared width is the content box, not the window.
- Android forces the single column (`app/shared/src/androidMain/kotlin/hu/toliver/matutine/edition/EditionPlatform.android.kt`). A tablet or a resized desktop emulator of the Android app stays one column.
- Desktop (`EditionPlatform.jvm.kt`), `js`, and `wasmJs` do not force it. At `>= 960.dp` they show two story columns plus a 280.dp rail.
- Settings, Admin, Interests, the typewriter, and the HTML token gate have **no breakpoint**. They are a single full-width column at every width.

`editionForceSingleColumn()` also selects the 48.dp vs 40px control height and whether story and task rows add `minimumInteractiveComponentSize()`.

### 7.2 `expect` / `actual` that changes the UI

| Expect | Android | Desktop JVM | js | wasmJs |
|---|---|---|---|---|
| `editionForceSingleColumn` | `true` | `false` | `false` | `false` |
| `showsTypewriter` | `false` | `true` | `false` | `false` |
| `showsAndroidPaperCustomization` | `true` (theme, layout, notification text) | `false` | `false` | `false` |
| `showsNotificationTimeRow` | `true` | `false` | `false` | `false` |
| `showsServerLinkSettings` | `true` | `true` | `false` | `false` |
| `onNotificationTimeSaved` | reschedules the Android notification | `Unit` | `Unit` | `Unit` |
| `calendarPermissionIsOff` / `openCalendarPermissionSettings` | real calendar permission | no-ops, always false | no-ops | no-ops |
| `writesDeviceCalendarSnapshot` | `true` | `false` | `false` | `false` |
| `openUrl` | Android intent | JVM desktop browse | `window.open` | `window.open` |

Files live under `app/shared/src/{commonMain,androidMain,jvmMain,jsMain,wasmJsMain}/kotlin/hu/toliver/matutine/`. Web-only expects (`consumeMatutineBootstrap`, `readStoredBearerToken`, `fetchCurrentEdition`, `apiGet` / `apiPut` / `apiPost`) live in `app/webApp` and do not draw.

### 7.3 What each client actually mounts

| Client | Root | Theme | Screens |
|---|---|---|---|
| Android `MainActivity` | `MatutineApp(androidDataRoot)` | `resolveEditionTheme` | Edition, Settings, Interests. Edge-to-edge. Manifest theme `@android:style/Theme.Material.Light.NoActionBar` (`AndroidManifest.xml`). `usesCleartextTraffic="true"` so LAN `http` works |
| Desktop `main` | `Window` → `MatutineApp(desktopDataRoot())` | same | Edition, Settings, Interests, Typewriter. Tray when `isTraySupported`. No default window size |
| Web `main` | `ComposeViewport` → `ServerPaperApp` | default Newsprint, ignores server theme id | HTML gate first, then Edition, Admin, Interests. Light edit on. `readOnly = true` so Settings / Typewriter / New edition now are absent. Tasks stay editable |

### 7.4 Web is two style systems

1. Compose tree, tokens above, once `webApp.js` loads.
2. `index.html` + `styles.css` for the boot spinner and the token gate, with copied hex, 2px radii, and a system-ui button.

The server packages the **wasmJs** production distribution (`server/build.gradle.kts` copies `app/webApp/dist/wasmJs/productionExecutable` into resources `web/`). The `js` target builds and runs, and it is not what Docker serves.

### 7.5 Density and windows

- Desktop `Window` does not set width or height (`app/desktopApp/src/main/kotlin/hu/toliver/matutine/main.kt`).
- Web viewport meta is `width=device-width, initial-scale=1` (`index.html`). `html, body` are `overflow: hidden`. The Compose edition scrolls inside the viewport.
- No desktop scrollbar styling, no custom cursor, no window min size that would protect the 280.dp rail. Below 960.dp the rail disappears and the page becomes one column, which is the intended reflow.

## 8. Implications for a new theme

A redesign can replace `MatutineTheme`, the token objects, and the call-site colors. To keep today's behavior working while the look changes:

- Keep feeding edition colors through something `EditionScreen` can read. It currently branches on `EditionThemeColors.current` for the paper, ink, accent, error, and rule, and on `NewsprintColors` for chrome screens.
- Do not assume Material `colorScheme` restyles the product. Screens pass colors into `Button`, `OutlinedTextField`, and `Text` themselves.
- Do not assume the Theme picker in Android Settings does anything until `resolveEditionTheme` and `EDITION_THEME_OPTIONS` grow a second palette. Same for layout and `editionForceSingleColumnForLayout`.
- Typography colors are hardcoded inside `TextStyle`. A palette swap has to rebuild those styles or stop baking color into them.
- The HTML gate will not pick up Compose theme changes. It needs its own pass, or it needs to move into Compose.
- Android must stay single-column unless the product decision that `editionForceSingleColumn()` is always true is reversed. The PRD says Android settings can choose another layout; the code does not honor a second layout yet.
- Control minimums to preserve: 48.dp on Android, 40px on Desktop and web (`chromeControlMinHeight`).
