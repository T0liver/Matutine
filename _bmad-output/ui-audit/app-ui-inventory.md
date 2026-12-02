# Matutine UI inventory

Audit date: 2026-12-02. Source of truth is the Kotlin and HTML listed below. Product intent is taken from the BMAD PRD and the project brief. No source, theme, layout, or business logic was changed for this audit.

## 1. Product

**Matutine** is a personal morning newspaper. One person opens today's front page and sees the day: a short briefing, stories ranked by topics they named, today's events, and their tasks. It is a newspaper. It is not a chat. The look is explicitly open for a redesign; working behavior is not.

Sources:

- `_bmad-output/planning-artifacts/prds/prd-Matutine-2026-11-07/prd.md` (requirements contract; updated 2026-12-02). Section 4.1 FR-4 says visual treatment is decided in a later design session and is not a PRD requirement. Empty copy, section labels, and the sample line text are requirements.
- `_bmad-output/planning-artifacts/ux-designs/ux-Matutine-2026-11-07/DESIGN.md` and `EXPERIENCE.md` record the **current** Newsprint presentation. The PRD says those spines do not constrain the redesign.
- `docs/project-brief.md` — contest entry (KotlinConf 2027), Android + Desktop as the guaranteed pair, optional LAN server, web client.

**Target users** (PRD §2). Two named roles, not researched market personas:

| Role | Who | What they need from the UI |
|---|---|---|
| Sam | Contest judge, a few minutes, no account, no AI key | A finished front page on first launch (UJ-1) |
| O | The person who reads the paper in the morning and edits it | Read on the phone, edit on the desktop typewriter, lightly edit in the browser, point Android/Desktop at a LAN server (UJ-2 through UJ-7) |

Non-users for v1: a second person (no accounts, no sharing), an iOS user, a team or public-internet audience. Server reach is the LAN.

**Primary value proposition.** Open one front page and know the shape of today before leaving the page. Rank follows topics the reader named. A model key improves the briefing and is not required for the page to exist. Android and Desktop work with no server. Once a server is running, phone, desktop, and browser read and edit the same morning edition.

**Glossary the redesign must keep** (PRD §3). Edition, front page, briefing, story, rank (lead / secondary / note), topic, interests, sample edition, typewriter (Desktop only), light edit (web only), chrome (Settings, Admin, Interests, token gate, buttons, fields — not the paper), shared token (no accounts).

**Platforms that exist in this repo**

| Client | Module | UI stack |
|---|---|---|
| Android | `app/androidApp` | Compose, `MainActivity.setContent` |
| Desktop JVM | `app/desktopApp` | Compose Desktop `Window` + system tray |
| Web | `app/webApp` | Compose (`wasmJs` and `js`) plus an HTML/CSS token gate |
| Server | `server` | Ktor. No product UI of its own. Serves the web distribution and the JSON API |

There is **no iOS source set**, no Xcode project, and no iOS run task. `docs/project-brief.md` §2 and the README both say not to claim iOS.

## 2. What is not in the UI

Confirmed by search of `app/**/*.kt`:

- No `AlertDialog`, `ModalBottomSheet`, `DropdownMenu`, `Scaffold`, `NavigationBar`, `ModalNavigationDrawer`, or `TopAppBar`.
- No Jetpack Navigation / Compose Navigation routes, no deep-link URIs.
- No `WindowSizeClass`.
- No Material icon set (`Icons.`). The only drawn marks are a 16dp task square, a hand-drawn desktop tray bitmap, the default Compose Multiplatform launcher vector, and an HTML boot spinner.
- No dependency-injection framework (no Koin, Hilt, or Dagger). Screens receive callbacks. State holders are constructed in composition. See `navigation-map.md`.

## 3. Screen index

Every user-facing surface. Private composables that are only layout pieces of a screen are listed again in §4.

| ID | Surface | Entry | Where it appears |
|---|---|---|---|
| S1 | Front page (Edition) | `EditionScreen` | Android, Desktop, Web |
| S2 | Settings | `SettingsScreen` | Android, Desktop. Not on web |
| S3 | Interests | `InterestsScreen` | Android, Desktop (from Edition or Settings). Web (from Admin only) |
| S4 | Typewriter | `TypewriterScreen` | Desktop only. Replaces the front page in the same window |
| S5 | System tray menu | `Tray` in `app/desktopApp/.../main.kt` | Desktop, when the OS supports a tray |
| S6 | Admin | `AdminScreen` | Web only, after a valid token |
| S7 | Token gate | HTML form `#matutine-token-gate` | Browser, before Compose loads |
| S8 | Web boot spinner | HTML `#matutine-boot` | Browser, while the token is checked |
| S9 | Empty Compose chrome | `OpeningPaperChrome` | Web Compose, only if the paper never decoded |
| S10 | Android notification | `postEditionReadyNotification` | System notification, not a Compose screen |
| S11 | Desktop window close | `Window.onCloseRequest` | Hides to tray when a tray exists; otherwise quits. If the typewriter is open, it saves first |

There is no login screen on Android or Desktop. There is no archive, no second page, no day picker, and no chat box.

---

## 4. Screens

### S1 — Front page

- **File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionScreen.kt`
- **Entry:** `fun EditionScreen(...)`
- **Callers:** `MatutineApp` (`app/shared/src/commonMain/kotlin/hu/toliver/matutine/MatutineApp.kt`) and `ServerPaperApp` (`app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt`)

**User goal.** Read today's morning edition: masthead, optional `SAMPLE EDITION` line, briefing, ranked stories, calendar, tasks. Check or add a task without leaving the page. On Desktop, open the typewriter or create an extra. On the web, edit lines in place and open Admin.

**Primary actions**

- Android / Desktop: **Settings**, **New edition now**. Desktop also **Typewriter**.
- Web (`readOnly = true`, `tasksReadOnly = false`): **Admin** only in the chrome row. Tasks still toggle and the add line remains. Every text block is a `LightEditLine`.
- Story click (when light edit is off and `sourceUrl` is not blank) calls `openUrl` (`app/shared/src/commonMain/kotlin/hu/toliver/matutine/browser/OpenUrl.kt`).
- **What do you want to read about?** opens Interests when the edition is not a sample and topics are empty. Hidden on web because `onOpenInterests` is a no-op and the line is still shown when `showNoTopicLine` is true — the web call passes `showNoTopicLine = !paper.isSample && adminTopics.isEmpty()` but `onOpenInterests = {}`. The line is therefore visible and does nothing on the web. Interests on the web is reached from Admin.

**Secondary actions**

- Same-day extra buttons, one per extra, label from `sameDayExtraLabel` (first story headline, or `"Extra"`).
- When the open edition role is `extra`: **Today's morning edition**.
- Task row toggle. Task add field confirms on IME Done (`TaskAddLine` has no label and no placeholder).
- Calendar permission line **Calendar permission is off.** (Android, non-sample, permission off) calls `openCalendarPermissionSettings`.
- Light-edit error row: message plus **Discard**.

**UI states** (`EditionUiState` in `EditionViewModel.kt`)

| State | What renders | Reachable how |
|---|---|---|
| `Loading` | Centered `CircularProgressIndicator` on paper. No masthead | Cold start, and `retrySample()` |
| `SampleLoadFailed` | Chrome ground, body copy **"The sample edition didn't load."**, filled button **Try again** | Bundled sample feeds fail to parse (`error("sample_load_failed")` in `SampleGenerator`) |
| `MissingMorning` | Paper, **Settings** (unless `readOnly`), masthead name "Matutine" with an empty date, optional **"Setting today's edition."**, optional error notice | Server path when the morning edition is missing (`MORNING_EDITION_NOT_READY`), or load failure whose message is the server-copy or token-mismatch string |
| `OtherError` | Chrome ground, the message only. Default fallback copy **"Couldn't load the edition."** | Any other load failure |
| `Ready` | Full paper. Sub-states below | First launch (sample), after generate, after task edit |

`Ready` sub-states, all inside the same scroll column:

- `generating == true` — body line **"Setting today's edition."** The previous paper stays on screen.
- `notice` not blank — error-colored body line. Known strings: **"That feed didn't load."**, **"That calendar link didn't open."**, **"That CalDAV calendar didn't load."**, **"Couldn't reach the server. Showing the copy on this device."**, **"That token doesn't match."**
- `edition.sourceNotes` — each note in error color (source failures that still produced a page).
- `edition.isSample` — kicker **SAMPLE EDITION** in accent.
- `taskSaved` — meta line **Saved.** under the task block.
- Empty lists, exact copy from `EditionCopy`: **"No stories yet."**, **"No events today."**, **"No tasks yet."** (add line stays unless `tasksReadOnly`). The bundled sample has three stories, two events, and **zero tasks**, so the default first-run page shows stories, events, and "No tasks yet." plus the add field.
- `calendarPermissionOff` — text button **"Calendar permission is off."** above the events. Android only in practice (`showsCalendarPermissionOff` is false for a sample).
- Light edit active: the clicked string becomes a `BasicTextField` with a 1px ink underline. Blur commits. Status row shows **Saved.** or **"Couldn't save. Your text is still here."** plus **Discard**.
- Wide vs single column (see layout).

**Sample fixture** (`core/src/commonMain/kotlin/hu/toliver/matutine/edition/BundledSources.kt`, assembled by `SampleGenerator.forDay`):

- Masthead name **Matutine**, date line from today's civil date.
- Lead: "Central banks signal a longer pause on rates" / Sample Wire.
- Secondary: "Tech firms outline cautious hiring plans" / Sample Herald.
- Note: "Brief: Transit upgrades set for weekend" / City Desk.
- Events: "Team standup", "Lunch with Alex".
- Briefing is the extractive summary and ends with **"Summary assembled from headlines."**
- Headline click opens `https://example.com/sample/lead` (and the secondary / note URLs) in the platform browser.

**Layout**

Root is `BoxWithConstraints` → full-size `Column` with `verticalScroll`, paper background, `safeContentPadding()`, `padding(horizontal = 16.dp, vertical = 16.dp)`, `spacedBy(16.dp)`.

Breakpoint (`app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionLayout.kt`):

- Wide when `maxWidth >= 960.dp` **and** `editionForceSingleColumnForLayout` is false.
- Android `actual fun editionForceSingleColumn(): Boolean = true` (`EditionPlatform.android.kt`). Phone and tablet Android stay one column even above 960dp.
- Desktop, `js`, and `wasmJs` return false, so a wide window uses the broadsheet.
- `editionForceSingleColumnForLayout` switches on layout id and both branches call `editionForceSingleColumn()`. The Settings "Layout" picker does not change the layout. The only option is `"newsprint"` / "Newsprint columns" (`core/.../ReaderSettings.kt`).

Single column order: chrome buttons, extra links, masthead, status lines, sample or interests prompt, briefing, stories, calendar, tasks.

Wide (`WideEditionBody`): same chrome and masthead full width, then a `Row`: weighted story column (briefing + two story columns split by `storiesForTwoColumns`) | `VerticalDivider` | fixed `280.dp` rail (calendar, then tasks). Page padding stays **16.dp**. `DESIGN.md` specifies a 48px wide margin and a 24px column gap. The code uses 16.dp for both the page inset and the column gap.

**Pain points**

- The paper stretches to the window. There is no max measure. On a 1440px desktop the story columns become very wide lines.
- Wide margin and column gap from `DESIGN.md` (48 / 24) are not implemented. Compact and wide both use 16.dp.
- `MatutineTheme` always calls `rememberMatutineEditionTypography(compactMasthead = true)`, so the 40sp masthead and 34sp lead styles are never selected. Stories use `leadCompact` / `story` / `note` even in the wide layout. Rank is still visible; the wide type scale from `DESIGN.md` is not.
- Chrome is a loose `Row` of `TextButton`s sitting on the paper. No app bar, no grouping, no icon. "New edition now" has the same weight as Settings.
- `VerticalDivider(Modifier.fillMaxHeight())` sits inside a vertically scrolling column. The rule's height does not follow the story column.
- Task checkbox is 16.dp with no `minimumInteractiveComponentSize` of its own. The row gets the 48dp minimum only when `editionForceSingleColumn()` is true (Android). Desktop and web task rows are short.
- Task add field is an unlabeled `OutlinedTextField` with square corners (`RoundedCornerShape(0.dp)`), while chrome fields use 4.dp.
- Loading, sample-failure, and other-error are full-screen and drop the masthead (sample-failure and other-error also switch to chrome gray). Empty morning keeps a masthead with a blank date.
- Light edit has no resting affordance. The underline appears only while the field is focused.
- Interests prompt on the web is a dead control (see primary actions).
- Entire page scrolls, including the chrome buttons, so the actions leave the viewport.

**Private pieces in this file** (not separate screens): `LoadingEdition`, `SampleLoadError`, `OtherError`, `EmptyFrontPage`, `EditionContent`, `WideEditionBody`, `LightEditStatusRow`, `Masthead`, `BriefingBlock`, `StoryBlock`, `StoryBlockTwoColumns`, `StoryColumn`, `StoryRow`, `CalendarBlock`, `TaskBlock`, `TaskAddLine`, `TaskRow`, `SectionLabel`, `HairlineDivider`.

---

### S2 — Settings

- **File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/settings/SettingsScreen.kt`
- **Entry:** `fun SettingsScreen(...)`
- **Caller:** `MatutineApp` when `MatutineScreen.Settings`.

**User goal.** Point the local paper at sources, or point the device at the LAN server, then generate. On Android, also set the notification and the (currently single) theme and layout.

**Actions**

- **Save server** / **Forget server** (Forget only when a link is already stored).
- Feed, calendar, and CalDAV save on IME Done. There is no separate Save button for those fields. Errors render under the field.
- Gemini key saves on IME Done. No visible confirmation.
- **Interests** row (a full-width clickable `Row`, not a button).
- **Generate today's edition** — calls `viewModel.generate()` and immediately navigates back to the Edition. Progress is the line on the paper, not a control on this screen.
- **Return to the edition**.

**What is on screen, by platform** (`phoneSettingsVisibility` plus `expect` flags wired in `MatutineApp`)

| Block | Android | Desktop | Hidden when a server link is saved (Android and Desktop) |
|---|---|---|---|
| Server address + token | yes | yes | stays; Forget appears |
| Feed, Calendar, CalDAV | yes | yes | hidden (`showSources = false`) |
| Gemini key | yes | yes | hidden |
| Notification time | yes | no | stays (Android) |
| Notification text | yes | no | stays (Android) |
| Theme picker | yes | no | stays (Android) |
| Layout picker | yes | no | stays (Android) |
| Interests | yes | yes | hidden |
| Generate + Return | yes | yes | stay |

Web does not mount this screen. Web configuration is Admin (S6).

**States**

- One scrolling form. No loading state. Fields are prefilled from `EditionViewModel` init.
- Field errors, exact strings from the view model:
  - Server: **"Use an http or https address."** (`SERVER_ADDRESS_NEEDS_HTTP`)
  - Feed: **"That feed didn't load."**
  - Calendar: **"That calendar link didn't open."**
  - CalDAV: **"That CalDAV calendar didn't load."**
  - Notification time: **"Use a time like 07:00."**
- Theme and layout rows show the word **Selected** on the active id and an empty string on the others. There is one option each: **Newsprint**, **Newsprint columns**.
- Passwords (token, CalDAV password, Gemini key) use `PasswordVisualTransformation`.
- No dirty-state dialog. Back and Generate leave immediately. Generate also persists dirty feed / calendar / CalDAV / Gemini from the view model before generating.

**Layout.** `Column` + `verticalScroll` + `fillMaxSize` + chrome background + `safeContentPadding()` + `padding(24.dp)` + `spacedBy(16.dp)`. Title "Settings" uses `typography.story`. Every control is `fillMaxWidth()`. No max width, no two-column form, no section headers beyond the field labels.

**Pain points**

- On a 1440px desktop the form is one full-bleed column of fields. Labels, errors, and buttons share the same 16sp body style, so hierarchy is flat.
- Feed uses the shared `newsprintField`. Calendar and notification fields duplicate that `OutlinedTextField` inline (comment in the feed block: an inline field at the feed call site crashes Android text layout). Three copies of the same color block.
- Unfocused chrome fields use an **ink** border. `DESIGN.md` specifies a **rule** border and a 2px ink focus ring. The task field on the paper is the one that uses the rule color.
- Preference rows have no radio glyph. Unselected rows end with a blank `Text`.
- "Interests" is easy to miss between the form and the divider.
- Server, sources, notification, and appearance are not grouped. The primary Generate button sits after a long scroll.
- `heightIn(min = controlHeight)` on the section `Column`s does not make the fields taller; the fields set their own min height again.

**Private pieces:** `PreferencePicker`, `newsprintField`.

---

### S3 — Interests

- **File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/settings/InterestsScreen.kt`
- **Entry:** `fun InterestsScreen(topics, onSave, onBack)`
- **Callers:** `MatutineApp` (`MatutineScreen.Interests`) and web `ServerPaperApp` (`WebPaperScreen.Interests`).

**User goal.** Name what the page should treat as important. Two questions, exact copy:

1. **"What do you want to read about?"**
2. **"What should the page notice about your day?"**

**Actions**

- Toggle premade chips (`InterestChoices`): Video games, Technology, Biology, Finance, Science, Sports, World news, Culture, Health, Local. Role is checkbox. Selected = ink fill / paper label. Resting = field fill / ink border.
- One free line for a custom topic (first question).
- One or more day lines (second question). **Add another** appends an empty line.
- **Save** calls `onSave(topicsFromInterests(...))`. Parent pops only when save returns true (`EditionViewModel.saveTopics` / `ServerAdminModel.saveTopics`).
- **Back** discards the draft (state is local `remember`; the parent topics are not written).

**States.** Single form. No loading, empty, or error UI. An empty save is allowed (the no-topic line then remains on the front page). Chips rehydrate from saved topics via `draftFromTopics`: known names become chips, the first unknown string becomes the free line, the rest become day lines.

**Layout.** Same chrome column as Settings: scroll, 24.dp padding, 16.dp gaps, full width. Chips are a `FlowRow` with 8.dp gaps. Chip height is `chromeControlMinHeight()` (48.dp on Android, 40px-equivalent elsewhere) plus 16.dp horizontal padding.

**Pain points**

- Full-bleed on desktop. The chip wrap and the stacked buttons do not pick up a readable measure.
- The two questions use the same body style as the chip labels. Nothing marks question 1 vs question 2 except the sentence.
- The free line and the day lines are unlabeled fields.
- No confirmation that Save worked. The screen just closes.

**Private piece:** `TopicLine`.

---

### S4 — Typewriter

- **File:** `app/desktopApp/src/main/kotlin/hu/toliver/matutine/TypewriterScreen.kt`
- **Entry:** `fun TypewriterScreen(pane: TypewriterPane)`
- **Model:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/TypewriterPane.kt`
- **Shown only when** `showsTypewriter()` is true (`TypewriterAccess.jvm.kt` = true; Android, js, wasmJs = false) and the edition state is `Ready`.

**User goal.** Rewrite the whole edition as one mono document (masthead, sample line, briefing, stories, calendar, tasks). `EditionTranscript.render` / `apply` is the format. Pause of 1000ms saves. Escape saves and, on success, returns to the front page. Close-window also saves first (`WindowFlush` in `MatutineApp`).

**Actions.** Type. **Discard** restores the last saved transcript (`viewModel.discardTypewriter()`). Escape / window close call `escapeTypewriter`. There is no toolbar, no formatting, no rank styling.

**States**

- Editing, paper ground, IBM Plex Mono 16sp, ink caret.
- `saved == true` — mono line **Saved.**
- `error` — mono line in error color. The only string the view model sets is **"Couldn't save. Your text is still here."** Escape does not close when save returns false.
- First composition skips the pause-save (`primed` flag) so opening does not immediately write.

**Layout.** `Column` filling the window, `padding(16.dp)`. `BasicTextField` has `weight(1f)`. Discard is a hand-built `Box` of `height(40.dp)`, 1.dp ink border, 4.dp corners, horizontal 16.dp padding. Not a Material button. The field has no max width.

**Pain points**

- A 1440px window is one mono column edge to edge. Line length is the window.
- Discard is easy to miss under the text. No visible "back" other than Escape.
- Save and error share the typewriter face, so a failure does not look like the chrome error style used everywhere else.
- The transcript format is the editing UI. A redesign that replaces this screen still has to round-trip `EditionTranscript` or replace that contract in code (out of scope for a visual pass unless the designer and the engineer agree).

---

### S5 — Desktop tray

- **File:** `app/desktopApp/src/main/kotlin/hu/toliver/matutine/main.kt`
- **Icon:** `rememberMatutineTrayIcon()` in `MatutineTrayIcon.kt` — 22×22 AWT bitmap, near-black rounded square (`java.awt.Color(26, 26, 26)`) and cream rules (`245, 241, 232`). Not the Newsprint tokens (`#1A1612` / `#F6F1E6` are close but not the same).
- **Menu items (OS menu, not Compose):** **Open**, **Generate today's edition**, **Quit**.
- **Behavior.** Open shows the window and, if the typewriter is up, escapes it back to the Edition. Generate escapes the typewriter if needed, calls `viewModel.generate()`, and shows the Edition. Close hides the window when a tray exists.
- No custom panel. `DESIGN.md` says the tray stays the OS menu.

---

### S6 — Admin (web)

- **File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/admin/AdminScreen.kt`
- **Entry:** `fun AdminScreen(...)`
- **Caller:** `ServerPaperApp` when `WebPaperScreen.Admin`. State holder: `ServerAdminModel` (`app/webApp/src/webMain/kotlin/hu/toliver/matutine/ServerAdminModel.kt`). Loaded in `LaunchedEffect` when the screen opens.

**User goal.** Configure the server's paper: feeds (more than one), calendar, CalDAV, generation time, timezone, AI provider (read-only text, default `gemini`), Gemini key, shared token, interests, then generate.

**Actions**

- Per feed: edit, **Remove**. **Add another** appends a row. Feed save is IME Done on a row (`onSaveFeed`).
- Calendar, CalDAV, generation time, timezone, Gemini key, shared token: save on IME Done via the matching `admin.save*` (each launches a coroutine in `main.kt`).
- **Interests** navigates to S3. Back from Interests returns to Admin.
- **Generate today's edition**. While `generating`, the button is disabled and the label becomes **"Setting today's edition."** Success replaces the web edition and returns to the paper. Failure stays on Admin (`generateEdition()` returns null).
- **Return to the edition.**

**States**

- Scroll form, same chrome ground as Settings.
- Errors under the relevant block: feed **"That feed didn't load."**, calendar **"That calendar link didn't open."**, CalDAV the same calendar string **"That calendar link didn't open."** (`ServerAdminModel.saveCalDav` assigns `CALENDAR_LINK_DIDNT_OPEN`, not `CALDAV_DIDNT_LOAD`). Generation time: **"Use a time like 07:00."** Device Settings uses **"That CalDAV calendar didn't load."** for its CalDAV field. The two screens do not share that string. (set inside `ServerAdminModel`).
- AI provider is text, not a control.
- No loading placeholder while `admin.load()` is in flight. Fields show defaults until the GET returns.

**Layout.** Identical skeleton to Settings: scroll column, 24.dp padding, 16.dp gaps, full width. Feed rows are a `Row` of weighted field + **Remove**.

**Pain points**

- Same full-bleed form problem as Settings, and this screen is longer (multi-feed, timezone, token, provider).
- `adminField` is a third copy of the newsprint text field.
- Remove sits beside a full-width field with no confirmation.
- Shared token is a plain text field (`KeyboardType.Text`), not a password field, unlike the device Settings token.
- Generate's in-progress label replaces the button text, so the control changes width/copy while disabled.

**Private pieces:** `feedList`, `labeledField`, `adminField`.

---

### S7 — Token gate (HTML, not Compose)

- **Markup:** `app/webApp/src/webMain/resources/index.html` (`#matutine-token-gate`, hidden until JS shows it)
- **Styles:** `app/webApp/src/webMain/resources/styles.css` (`.matutine-token-*`)
- **Script:** inline in `index.html`. Session key `matutine.bearerToken`.

**User goal.** Enter the shared LAN token. Submit **Continue**. A 200 from `GET /editions/current` stores the token, writes the edition JSON into `#matutine-bootstrap-edition`, and loads `webApp.js`.

**States**

- Boot spinner visible, gate hidden (initial, and while a stored token is checked).
- Gate visible, empty field, focused.
- **401:** paragraph **"That token doesn't match."** The typed value stays. Gate stays. Compose does not load.
- Other non-OK: error paragraph cleared, gate stays.
- Success: gate hidden, Compose mounts with the edition already decoded.

**Layout.** Section is `width: 100%`, `padding: 24px`, chrome background `#efebe3`. Form is a column, `gap: 16px`, `max-width: 100%`, `margin: 0`. The form is **not centered** and has no max measure. Input `min-height: 40px`, `border-radius: 2px` (Compose chrome uses 4.dp). Button is `system-ui` 600, radius 2px, ink fill. Label is 1rem serif.

**Pain points**

- This is a second design system: raw CSS, 2px radii, system-ui button, Georgia fallback, colors copied as hex rather than shared tokens.
- On a wide browser the label, field, and button sit in the top-left and the field stretches across the viewport.
- No masthead, which matches `DESIGN.md`, but the boot spinner uses `#ccc` / `#333`, which match neither Newsprint nor the Compose progress indicator.

---

### S8 — Web boot spinner

- **File:** `index.html` `#matutine-boot` plus `.matutine-boot` in `styles.css`.
- Centered 40×40 SVG spinner. Two circles, `#ccc` track and `#333` arc, CSS-free SMIL rotate.
- Shown until `hideBoot()` on gate or on successful paper load.

---

### S9 — OpeningPaperChrome

- **File:** `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt`, `private fun OpeningPaperChrome()`
- Full-size chrome `Box`. If `readStoredBearerToken()` is null or blank, one line: **"Reload this page to enter a token."**
- Reached when Compose starts without a decoded edition (direct `wasmJsBrowserDevelopmentRun` / `jsBrowserDevelopmentRun`, or a bootstrap that did not include an edition). The HTML gate normally prevents this on the server-hosted page.
- No button, no input, no masthead. The sentence is not vertically centered.

---

### S10 — Android notification

- **File:** `app/androidApp/src/main/kotlin/hu/toliver/matutine/EditionNotifications.kt`
- System notification, channel `matutine-edition-ready`.
- Title **Matutine** (`EDITION_NOTIFICATION_TITLE`). Body defaults to **"Today's edition is ready."** and can be replaced in Android Settings.
- Small icon is `android.R.drawable.ic_dialog_info`, not a Matutine mark.
- Content intent opens `MainActivity` with `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP`. No extras. The activity always starts on the Edition screen.
- Not posted when notifications are disabled or `POST_NOTIFICATIONS` is denied. The app still opens on the edition (PRD UJ-2).

---

### S11 — Window chrome (Desktop)

- **File:** `app/desktopApp/src/main/kotlin/hu/toliver/matutine/main.kt`
- `Window(title = "Matutine")`. No `state` / default size is set, so the OS picks the size.
- Close: save the typewriter if it is open, then hide when a tray exists, otherwise `exitApplication()`.

---

## 5. Reusable custom UI

These are the components a redesign should treat as the kit. Material 3 `Button`, `OutlinedButton`, `TextButton`, `OutlinedTextField`, `Text`, and `CircularProgressIndicator` are used raw, with colors passed at each call site.

| Component | File | Role |
|---|---|---|
| `MatutineTheme` | `app/shared/.../theme/MatutineTheme.kt` | Wraps every Compose tree. Provides `MaterialTheme` color scheme, edition colors, edition typography |
| `LightEditLine` | `app/shared/.../edition/LightEditLine.kt` | Public. Resting `Text` that becomes an underlined `BasicTextField` on click. Used for masthead, date, briefing, story headline/source/deck, event title/time. Not used for tasks |
| `LightEditHooks` | `EditionScreen.kt` | Data bag: `saved`, `error`, `resetKey`, `onCommit`, `onDiscard` |
| `chromeControlMinHeight()` | `app/shared/.../edition/ChromeControls.kt` | 48.dp when `editionForceSingleColumn()` (Android). Otherwise `40` converted through `LocalDensity` (40px target on Desktop and web) |
| `newsprintField` | `SettingsScreen.kt` (private) | Chrome `OutlinedTextField`, 4.dp corners, field fill, ink border |
| `adminField` / `labeledField` / `feedList` | `AdminScreen.kt` (private) | Same field, plus a multi-feed row |
| `PreferencePicker` | `SettingsScreen.kt` (private) | Label + full-width rows + "Selected" |
| `TopicLine` | `InterestsScreen.kt` (private) | Single-line chrome field, no error state |
| `TaskAddLine` / `TaskRow` | `EditionScreen.kt` (private) | Paper-colored square field; 16.dp ink checkbox; strike-through when completed |
| `Masthead` | `EditionScreen.kt` (private) | Name, 2.dp accent underline drawn behind the name, date, 1.dp ink rule |
| `SectionLabel` | `EditionScreen.kt` (private) | `label.uppercase()` in kicker style. Callers pass "Briefing", "Calendar", "Tasks" |
| `HairlineDivider` | `EditionScreen.kt` (private) | 1.dp `HorizontalDivider` in `EditionThemeColors.current.rule` |
| `TypewriterScreen` | desktop only | Full-window mono editor |
| `rememberMatutineTrayIcon` | desktop only | 22px painter |
| Token-gate form | `index.html` + `styles.css` | The web auth surface. Not shared with Compose |

`App` in `app/shared/src/commonMain/kotlin/hu/toliver/matutine/App.kt` is a preview wrapper: `MatutineApp(dataRoot = ".")`. Android `AppAndroidPreview` calls it. It is not a product screen.

Launcher art (`app/androidApp/src/main/res/drawable-v24/ic_launcher_foreground.xml` and `app/shared/src/commonMain/composeResources/drawable/compose-multiplatform.xml`) is the Compose Multiplatform template mark (blue/violet `#6075f2` / `#6b57ff`). It is not used inside the edition.

## 6. Cross-screen UX notes for the redesign

Preserving behavior matters more than preserving these pixels. The PRD already unbound the look. The following are facts about the current UI that a redesign will otherwise rediscover:

1. **One edition fills the view.** No archive grid, no day control. Extras are extra text buttons on the same page.
2. **Chrome and paper are different grounds.** Paper `#F6F1E6` for the edition and the typewriter. Chrome `#EFEBE3` for Settings, Admin, Interests, token gate, sample-load error, and other-error. The empty morning page stays on paper.
3. **Rank is type size only.** Lead / secondary / note. No thumbnail, badge, or card. Clients do not re-rank.
4. **Android is a forced single column.** Desktop and web reflow at 960.dp. Settings and Admin never reflow.
5. **Theme and layout pickers are single-option and currently no-ops visually.** `resolveEditionTheme` returns Newsprint for every id. See `current-theme-audit.md`.
6. **Copy that must stay exact** if the redesign keeps the current strings (PRD FR-4 and the view models): `SAMPLE EDITION`, "No stories yet.", "No events today.", "No tasks yet.", "The sample edition didn't load.", "What do you want to read about?", "What should the page notice about your day?", "Setting today's edition.", "Calendar permission is off.", "Saved.", "Couldn't save. Your text is still here.", "That feed didn't load.", "That calendar link didn't open.", "That CalDAV calendar didn't load.", "That token doesn't match.", "Couldn't reach the server. Showing the copy on this device.", "Use an http or https address.", "Use a time like 07:00.", "Today's edition is ready.", section labels Briefing / Calendar / Tasks, buttons Try again, Generate today's edition, Return to the edition, New edition now, Discard, Add another, Save, Forget server, Save server.
