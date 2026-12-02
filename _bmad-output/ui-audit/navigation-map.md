# Navigation and state map

Audit date: 2026-12-02. There is no navigation library. Graphs below are the `sealed interface` values and the HTML gate that sits in front of the web graph. A redesign should keep these transitions and the callbacks. It should not invent routes that the code does not have.

## 1. Graphs

### 1.1 Android and Desktop — `MatutineScreen`

**File:** `app/shared/src/commonMain/kotlin/hu/toliver/matutine/MatutineApp.kt`

```text
sealed interface MatutineScreen {
    data object Edition
    data object Settings
    data object Typewriter          // Desktop only; the branch is not taken when onOpenTypewriter is null
    data class Interests(val returnToSettings: Boolean)
}
```

Initial value: `Edition`.

```text
                    +------------------- tray Open -------------------+
                    |                                                 |
                    v                                                 |
+----------+  Settings   +----------+  Interests   +-----------+      |
| Edition  | ----------> | Settings | -----------> | Interests |      |
|          | <---------- |          | <----------- |           |      |
+----------+  Return /   +----------+   Back       +-----------+      |
     |  ^     Generate                                                |
     |  |         (Generate also calls viewModel.generate())          |
     |  +---------------- Interests (returnToSettings = false) -------+
     |                    from "What do you want to read about?"
     |
     |  Typewriter button (Desktop, Ready only)
     v
+------------+
| Typewriter |  Escape saves, then Edition
+------------+  Discard stays here and reloads the last saved text
     tray Generate: if typewriter is open, escape (save) then generate, then Edition
     tray Open: if typewriter is open, escape (save) then Edition; else Edition
```

`Interests.returnToSettings` is true when opened from Settings, false when opened from the front-page prompt. Save and Back both use that flag. Save returns only when `EditionViewModel.saveTopics` returns true.

Typewriter is not a separate window. `MatutineApp` swaps the composable. The Desktop `typewriter` lambda is `TypewriterScreen`. Android passes the default empty lambda and never sets `onOpenTypewriter`, because `showsTypewriter()` is false.

No back stack. There is no system-back handler in `MainActivity`. Android system back finishes the activity from whichever screen is showing. Desktop has no in-app back stack either. Escape is handled only inside `TypewriterScreen`.

### 1.2 Web — HTML gate, then `WebPaperScreen`

**Files:**

- `app/webApp/src/webMain/resources/index.html` (gate, before Compose)
- `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt` (`ServerPaperApp`)

```text
boot spinner
    |
    +-- sessionStorage "matutine.bearerToken" exists
    |       GET /editions/current
    |         200 -> write bootstrap token + edition JSON, load webApp.js
    |         else -> drop the stored token, show the gate
    |
    +-- no stored token -> show the gate

gate form Continue
    GET /editions/current  Authorization: Bearer <typed>
      401 -> show "That token doesn't match." Stay on the gate. Typed value kept.
      200 -> sessionStorage, bootstrap nodes, load webApp.js
      else -> clear the error, stay on the gate

Compose ServerPaperApp (only after webApp.js, and only paints the paper if an edition decoded)
    Edition --Admin--> Admin --Interests--> Interests
       ^                  |  ^                  |
       |                  |  +-------- Back ----+
       |                  +---- Save topics ----+  (on success)
       +---- Return ------+
       +---- Generate success (also replaces the in-memory edition)
```

`WebPaperScreen`: `Edition`, `Admin`, `Interests`. Initial: `Edition`.

If Compose starts with no edition (`paper == null`), it shows `OpeningPaperChrome` and stays there. No button navigates to the gate. The gate is HTML and only runs before `webApp.js` is injected.

Web Edition does not navigate to Settings, Typewriter, or Interests from the paper. `onOpenInterests` is `{}`. The no-topic line can still render (see inventory). Admin is the only chrome navigation control (`onOpenAdmin`).

### 1.3 What is not a destination

- No URI routes, no `navDeepLink`, no query parameters.
- Android notification intent opens `MainActivity` with `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP` and no extras (`EditionNotifications.kt`). Cold start and notification tap both land on `Edition`.
- Desktop tray is menu actions (`trayOpenRequest` / `trayGenerateRequest` integers), not routes.
- Same-day extras are **state inside Edition**, not screens. `openExtra(id)` swaps `Ready.edition`. `openMorning()` loads the morning edition back. The screen value stays `Edition`.
- Server HTTP routes are API, not UI. Listed in §4 so a redesign does not drop a call.

## 2. Guards

| Guard | Where | Effect |
|---|---|---|
| Web token | `index.html` `tryBearer` and the startup IIFE | Compose paper loads only after `GET /editions/current` returns 200. 401 copy is **"That token doesn't match."** (`TOKEN_DOES_NOT_MATCH` in `core/.../ServerLink.kt`). The Kotlin twin is `webPaperGate` (`app/shared/.../edition/WebPaperGate.kt`), used by `ServerPaperApp` if a token is already in hand |
| Web admin | none beyond the gate | Admin is a screen switch. It reuses the bearer already accepted. `ServerAdminModel` sends `Authorization: Bearer` on every API call |
| Android / Desktop login | none | First launch is the sample edition. No account |
| Server link | Settings fields, not a gate | Saving a non-http(s) address sets **"Use an http or https address."** and does not write the link. A stored link swaps the repository to `RemoteEditionRepository` by bumping `serverRevision` |
| Typewriter | `showsTypewriter() && ready != null` | Button hidden otherwise. Empty lambda on Android and on web |
| Paper customization | `showsAndroidPaperCustomization()` | Theme, layout, notification text passed as null off Android, and Settings omits those blocks |
| Notification time | `showsNotificationTimeRow()` | Android only |
| Sources / Gemini / Interests when a server is linked | `phoneSettingsVisibility(serverConfigured)` | `showSources`, `showGeminiKey`, `showInterests` become false. `offerForgetServer` becomes true. File: `app/shared/.../settings/ServerLinkSettings.kt` |
| Calendar permission row | `showsCalendarPermissionOff(isSample, permissionOff)` | Hidden on the sample and when permission is granted or the platform no-ops |
| Light edit | `lightEdit != null` | Web passes hooks. Android and Desktop pass null, so blocks are `Text` |
| Task edits on web | `readOnly = true`, `tasksReadOnly = false` | Hides Settings / Typewriter / New edition now. Keeps the task rows and the add line |
| Generate re-entry | `EditionViewModel.generate` | Returns immediately if `generating` is already true, or if state is not `Ready` or `MissingMorning` |

Forgotten server (`clearDeviceServerLink` + `serverRevision++`) rebuilds the view model on the local repository. The screen stays Settings.

## 3. How UI binds to behavior

No DI graph. Construction is inside `@Composable` `remember`.

### 3.1 Android and Desktop

`MatutineApp(dataRoot, trayOpenRequest, trayGenerateRequest, windowFlush, typewriter)`:

1. `FileEditionStore(dataRoot)`.
2. `LocalEditionRepository` with platform `expect` functions: `readFeedDocument`, `writesDeviceCalendarSnapshot`, `readDeviceCalendar`, `readCalDavCalendar`, `summarizeWithGemini`.
3. If `showsServerLinkSettings()` and `readDeviceServerLink(dataRoot)` is non-null: `RemoteEditionRepository(local, store, link, openRemoteTransport(link.baseUrl), writesEditions = showsTypewriter())`.
4. `EditionViewModel(repository)`.

`dataRoot`:

- Android: `androidDataRoot(context)` = `context.filesDir` (`FileEditionStore.android.kt`).
- Desktop: `desktopDataRoot()` = `~/.local/share/Matutine` (`FileEditionStore.jvm.kt`).

The view model is `remember(dataRoot, serverRevision)`. Saving or forgetting the server increments `serverRevision`, which creates a new view model and reloads.

**`EditionViewModel`** (`app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionViewModel.kt`) is a Compose state holder, not an AndroidX `ViewModel`. It owns `EditionUiState` plus the settings fields. Screens are stateless besides Interests' local draft and the task-add draft inside `TaskBlock`.

| UI callback | View model / app | Side effect the redesign must keep |
|---|---|---|
| Edition `onRetrySample` | `retrySample()` | Loading, then Ready or `SampleLoadFailed` |
| Edition `onOpenSettings` | set screen Settings | — |
| Edition `onOpenInterests` | set screen Interests(false) | — |
| Edition `onToggleTask` | `toggleTask(index)` | Writes the edition. Sets `taskSaved`. Rolls back the tasks if save fails |
| Edition `onAddTask` | `addTask(title)` | Ignores blank. Same persist path |
| Edition `onOpenCalendarPermission` | `openCalendarPermissionSettings()` | Android settings intent |
| Edition `onNewEditionNow` | `newEditionNow()` | Shows "Setting today's edition." Then reloads the morning edition and the extra list. Failure notice **"That feed didn't load."** |
| Edition `onOpenExtra` | `openExtra(id)` | Swaps the visible edition. Does not navigate |
| Edition `onOpenMorning` | `openMorning()` | Loads the morning edition back |
| Edition `onOpenTypewriter` | render transcript, set screen Typewriter | Desktop only |
| Settings feed/calendar/calDav/gemini/notification callbacks | matching `update*` / `save*` | Errors listed in the inventory. `saveNotificationTime` also calls `onNotificationTimeSaved()` (Android reschedule) |
| Settings theme/layout | `saveEditionTheme` / `saveEditionLayout` | Persists the id. Theme resolve still returns Newsprint. Layout still follows the platform flag |
| Settings `onGenerate` | `generate()` then screen = Edition | Sample or previous edition stays up while `generating` is true. Success replaces `Ready`. Feed/calendar failure can set a notice and return to the previous Ready or MissingMorning |
| Settings `onSaveServer` | `normalizeServerBaseUrl`, `writeDeviceServerLink`, `serverRevision++` | Invalid URL stays on Settings with the address error |
| Settings `onForgetServer` | `clearDeviceServerLink`, `serverRevision++` | Local repository again |
| Settings `onOpenInterests` | Interests(true) | — |
| Settings `onBack` | screen = Edition | — |
| Interests `onSave` | `saveTopics` | Pops only on success |
| Typewriter `onTextChange` | local `typewriterDraft` | — |
| Typewriter `onPause` (1s after change) | `saveTypewriter` | Applies `EditionTranscript`. Sets `typewriterSaved` or **"Couldn't save. Your text is still here."** |
| Typewriter `onDiscard` | `discardTypewriter()` | Bumps generation so an in-flight save cannot overwrite, clears the error, resets the text |
| Typewriter `onEscape` | `escapeTypewriter` | Closes only when save returns true |
| Window close | `windowFlush.saveOpenTypewriter` | Same save-then-hide path |

`rememberCalendarPermissionOff()` in `MatutineApp` re-reads `calendarPermissionIsOff()` on `ON_RESUME`, so returning from system settings updates the calendar line without a manual refresh.

Story open is not a callback. `StoryRow` calls `openUrl(story.sourceUrl)` directly when light edit is off.

### 3.2 Web

`ServerPaperApp` holds:

- `typedToken`, `edition`, `webEdition: WebEditionModel?`, `screen`, `admin: ServerAdminModel`, `adminTopics`.
- `WebEditionModel` (`app/webApp/src/webMain/kotlin/hu/toliver/matutine/WebEditionModel.kt`): in-memory edition, light-edit saved/error/resetKey, PUT `/editions/by-id` on commit, task toggle, and add. `discardLightEdit` restores the last confirmed edition. Save failure sets **"Couldn't save. Your text is still here."**
- `ServerAdminModel` (`ServerAdminModel.kt`): loads and saves server documents. Generate calls the server, and on success `main.kt` writes the new edition into both `edition` and `paperModel.replaceEdition`, then sets the screen to Edition.

| UI callback | Implementation |
|---|---|
| `onToggleTask` / `onAddTask` | `WebEditionModel.toggleTask` / `addTask` |
| `LightEditHooks.onCommit` | `WebEditionModel.commit` → `applyLightEdit` (`EditionLightEdit.kt`) → PUT |
| `LightEditHooks.onDiscard` | `discardLightEdit` |
| `onOpenAdmin` | `screen = Admin` |
| Admin field savers | `scope.launch { admin.saveFeed / saveCalendar / saveCalDav / saveGenerationTime / saveTimezone / saveGeminiKey / saveSharedToken }` |
| Admin `onAddFeed` / `onRemoveFeed` | `admin.addFeed` / `admin.removeFeed` (remove also persists) |
| Admin `onOpenInterests` | `screen = Interests` |
| Admin `onGenerate` | `admin.generateEdition()`; on non-null, replace edition and go to Edition |
| Admin `onBack` | Edition |
| Interests `onSave` | `admin.saveTopics`; on true, update `adminTopics` and return to Admin |
| Interests `onBack` | Admin |

Web Edition's unused callbacks are empty lambdas: `onRetrySample`, `onOpenSettings`, `onOpenInterests`. The web screen always passes `EditionUiState.Ready(paper)`. It never shows `Loading`, `SampleLoadFailed`, `MissingMorning`, or `OtherError`. Those states exist only on Android and Desktop. A failed web token never reaches them. A failed web save stays on the Ready paper and fills `LightEditHooks.error`.

### 3.3 Repository boundary (do not fold this into the view)

Screens never touch the filesystem or HTTP. They talk to `EditionViewModel` or, on the web, to `WebEditionModel` / `ServerAdminModel`.

`EditionRepository` (`core/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionRepository.kt`) is the local generator. `RemoteEditionRepository` (`core/.../RemoteEditionRepository.kt`) reads and writes the server and can fall back to the copy on the device. The edition screen does not show which one is active (PRD FR-1). A redesign should not add a "local vs server" badge unless the product decision changes. The server-copy failure is already a notice: **"Couldn't reach the server. Showing the copy on this device."**

## 4. Server API the web UI calls

Implemented in `server/src/main/kotlin/hu/toliver/matutine/ServerRoutes.kt` and `Application.kt`. All of these require `Authorization: Bearer <shared token>` except the static files.

| Call | Who |
|---|---|
| `GET /editions/current` | HTML gate and `fetchCurrentEdition` |
| `PUT /editions/by-id` | `WebEditionModel` light edit and task writes |
| `POST /editions/morning/regenerate` | `ServerAdminModel.generateEdition` — Admin **Generate today's edition** |
| `GET /settings`, `PUT /settings` | Admin load, topics, Gemini key |
| `GET /sources`, `PUT /sources` | Admin feeds and calendar URL |
| `GET /caldav`, `PUT /caldav` | Admin CalDAV. A non-200 sets **"That calendar link didn't open."** |
| `GET /process`, `PUT /process` | Admin generation time, timezone, and shared token (one `ServerProcessConfig` document) |

Static hosting: `staticResources("/", "web")` with default `index.html` (`Application.kt`). The Docker image and `./gradlew :server:run` serve that bundle. The bundle is the wasmJs production build, copied in `server/build.gradle.kts`.

Default token when `MATUTINE_TOKEN` is unset or blank: **`matutine-demo`** (`resolveSharedToken`). Data root defaults to `/data` (`MATUTINE_DATA`). Optional `MATUTINE_TIMEZONE`, `MATUTINE_GENERATION_TIME`, `MATUTINE_GEMINI_KEY`.

## 5. State the redesign can move and state it must not drop

Safe to restyle or re-layout, as long as the callback still fires:

- Every screen in the two graphs, the tray menu labels, the notification content intent, the token gate submit.
- Wide vs single-column **presentation**. Rank values are data (`StoryRank`). The client must not re-sort stories. `storiesForTwoColumns` only splits the already-ranked list for the wide layout (left column gets the first `(n+1)/2` items, then the right column).
- Empty copy and the sample line, if the product still uses those strings. They are asserted by the PRD, not by the theme.

Must keep working, independent of the new look:

- `EditionUiState` five variants and the `Ready` flags `generating`, `notice`, `taskSaved`, `sameDayExtras`.
- Task toggle and add write the edition and survive a later regenerate (the repository keeps user edits; the UI only calls `toggleTask` / `addTask` / typewriter save / light-edit commit).
- Typewriter text is `EditionTranscript`, not a form per field. Pause-save, Discard, and Escape-does-not-close-on-failure.
- Light edit commits on blur per `LightEditField` (masthead, date line, briefing, story headline, story source, story deck, event title, event time). Tasks are not light-edit fields. They use the checkbox and the add line.
- Platform flags in §3 of the theme audit. Hiding Typewriter on Android or showing Android notification rows on Desktop would be a behavior change.
- When a server link is saved, Settings hides sources, Gemini, and Interests and offers Forget server. The phone then shows the server's edition.
- Web tasks stay editable while the rest of the web chrome is the Admin path, not Settings.
- No second page, no day switcher, no chat field. The PRD forbids those as substitutes for the front page.

## 6. File index for an engineer wiring a new UI

| Concern | File |
|---|---|
| Android/Desktop graph and wiring | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/MatutineApp.kt` |
| Edition UI and every paper state | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionScreen.kt` |
| Edition state machine | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionViewModel.kt` |
| Settings form | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/settings/SettingsScreen.kt` |
| Interests form | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/settings/InterestsScreen.kt` |
| Which settings blocks exist | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/settings/ServerLinkSettings.kt` plus the `expect` files in §7 of `current-theme-audit.md` |
| Desktop shell, tray, window close | `app/desktopApp/src/main/kotlin/hu/toliver/matutine/main.kt` |
| Typewriter | `app/desktopApp/src/main/kotlin/hu/toliver/matutine/TypewriterScreen.kt`, `edition/TypewriterPane.kt`, `core/.../EditionTranscript.kt` |
| Android shell | `app/androidApp/src/main/kotlin/hu/toliver/matutine/MainActivity.kt` |
| Notification | `app/androidApp/src/main/kotlin/hu/toliver/matutine/EditionNotifications.kt` |
| Web shell and web graph | `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt` |
| Web edition writes | `app/webApp/src/webMain/kotlin/hu/toliver/matutine/WebEditionModel.kt` |
| Web admin writes | `app/webApp/src/webMain/kotlin/hu/toliver/matutine/ServerAdminModel.kt` |
| Admin form | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/admin/AdminScreen.kt` |
| Token gate | `app/webApp/src/webMain/resources/index.html`, `styles.css` |
| Light-edit fields | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionLightEdit.kt`, `LightEditLine.kt` |
| Breakpoint | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionLayout.kt` |
| Copy constants | `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionCopy.kt`, `core/.../EditionTranscript.kt`, `core/.../FeedDocuments.kt`, `core/.../ServerLink.kt` |
