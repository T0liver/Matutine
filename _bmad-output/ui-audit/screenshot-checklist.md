# Screenshot checklist

Audit date: 2026-12-02. Capture the running app. Do not restyle it first. Save files in `_bmad-output/ui-audit/screenshots/` using the names below. Create that folder if it is missing (this audit created it empty).

The inventory of states is `app-ui-inventory.md`. This file is the shot list and the commands.

## 1. Window sizes

| Name | Pixels | Why |
|---|---|---|
| Mobile | **390 × 844** | Compact. Below the 960.dp edition breakpoint, so Desktop and web render the single column. Also the phone frame for Android |
| Desktop / Web expanded | **1440 × 900** | Above 960.dp. Desktop and web use the two-column paper plus the 280.dp rail. Settings, Admin, Interests, and the token gate do **not** reflow at this width; shoot them anyway so the stretch is visible |

Android is **always** one column, including a window wider than 960.dp (`editionForceSingleColumn()`). Shoot Android at 390 × 844 only. A second Android width does not show a different edition layout.

Desktop `Window` does not set a size. After `./gradlew :app:desktopApp:run`, resize the OS window to the pixel size before shooting. Web: set the browser viewport to the same pixels (device mode or a window resize). Do not zoom the browser.

Suffix every file `-mobile` or `-desktop`. Web shots that are the browser client use `-desktop` at 1440 × 900 and `-mobile` at 390 × 844. Android shots use `-mobile` only.

## 2. How to run

Commands are from the repo root. JDK 17 or newer. No mock flag and no test account exist. First launch with an empty store **is** the populated sample (masthead Matutine, `SAMPLE EDITION`, three stories, two events, no tasks).

### 2.1 Desktop (JVM)

```bash
./gradlew :app:desktopApp:run
```

Hot reload, optional, not required for screenshots:

```bash
./gradlew :app:desktopApp:hotRun --auto
```

Data directory is `~/.local/share/Matutine` (`desktopDataRoot()` in `app/shared/src/jvmMain/kotlin/hu/toliver/matutine/store/FileEditionStore.jvm.kt`). If this machine has already generated a paper, the window will **not** show the sample. To shoot the first-run sample, quit the app and move that directory aside:

```bash
mv ~/.local/share/Matutine ~/.local/share/Matutine.bak-$(date +%Y%m%d)
```

Start the app again. There is no `--sample` flag.

No login. Settings is the text button on the paper. Typewriter is the text button next to it (Desktop only).

### 2.2 Web (the judge path — this is the one that shows the paper)

The token gate calls `GET /editions/current` on the same origin. That exists when the Ktor server is serving the page. Docker is the path in `README.md`.

```bash
docker build -f server/Dockerfile -t matutine-server .
docker run --rm -p 8080:8080 -v matutine-data:/data matutine-server
```

Then open `http://127.0.0.1:8080/`.

Token, when `MATUTINE_TOKEN` is unset: `matutine-demo`. Type it and press **Continue**. Wrong token copy is **That token doesn't match.**

A named volume keeps the paper. For a clean sample, use a fresh volume name:

```bash
docker run --rm -p 8080:8080 -v matutine-screenshots:/data matutine-server
```

Do not set `MATUTINE_TOKEN` if you want `matutine-demo`. Optional env vars, not needed for screenshots: `MATUTINE_DATA`, `MATUTINE_TIMEZONE`, `MATUTINE_GENERATION_TIME`, `MATUTINE_GEMINI_KEY`.

The image serves the **wasmJs** production bundle (`server/build.gradle.kts`). iOS is not a target.

Standalone Compose dev servers do **not** host the API. They are useful only for the gate and the empty Compose fallback:

```bash
./gradlew :app:webApp:wasmJsBrowserDevelopmentRun
```

```bash
./gradlew :app:webApp:jsBrowserDevelopmentRun
```

`README.md` marks both "server-hosted later". Continue on that origin cannot load an edition. Use Docker for every web shot of the paper, Admin, and Interests.

JVM server without Docker (also in the README, not the judge path). It still needs the wasm distribution task, which `processResources` depends on:

```bash
./gradlew :server:run
```

Then open `http://127.0.0.1:8080/` and use `matutine-demo`.

### 2.3 Android

iOS: no module, no simulator target, no command. Do not shoot an iOS frame.

SDK on this machine: `~/Android/Sdk`. Virtual device name: `Medium_Phone` (see `AGENTS.md`).

```bash
export ANDROID_HOME=~/Android/Sdk
adb devices
./gradlew :app:androidApp:installDebug
```

Launch **Matutine** (`applicationId` `hu.toliver.matutine`). First launch shows the sample. To return to the sample later, clear the app's storage (the files live in `context.filesDir`). There is no seed flag.

Android Studio run configuration **androidApp** is the same install. `assembleDebug` builds an APK without installing:

```bash
./gradlew :app:androidApp:assembleDebug
```

Shot Android at 390 × 844 (the phone emulator). Grant or deny calendar and notification permissions only for the edge shots in §4.

### 2.4 What you do not need

- No AI key. The sample briefing is extractive and ends with "Summary assembled from headlines."
- No Interests answers for the sample.
- No RSS URL for the sample. A real feed is only required for the "own edition" shot.

## 3. Must-capture core flows

Ten shots. Each one is a different layout or a different client. The matching width of a screen that looks the same except for stretch is in §4. Check the box when the file is in `_bmad-output/ui-audit/screenshots/`.

| | File | Size | Client | How to reach it |
|---|---|---|---|---|
| [ ] | `01-edition-sample-mobile.png` | 390 × 844 | Desktop window, or web after `matutine-demo` | Cold start, empty data dir or a fresh Docker volume. Frame the masthead, `SAMPLE EDITION`, briefing, and the lead. Android at this size is the same single column, so one of these is enough |
| [ ] | `01-edition-sample-desktop.png` | 1440 × 900 | Desktop or web | Same sample. Must show two story columns and the calendar/tasks rail. Android cannot produce this frame |
| [ ] | `03-settings-mobile.png` | 390 × 844 | **Android** | Edition → Settings. The only client with notification time, notification text, Theme, and Layout. Frame the top. Add `03-settings-mobile-bottom.png` only if Generate is off-screen |
| [ ] | `03-settings-desktop.png` | 1440 × 900 | Desktop | Edition → Settings. No notification, theme, or layout rows. This is the full-bleed stretch |
| [ ] | `04-interests-desktop.png` | 1440 × 900 | Desktop | Settings → Interests. Select **Technology** and **Video games** so selected and resting chips are both visible |
| [ ] | `05-typewriter-desktop.png` | 1440 × 900 | Desktop only | Edition → Typewriter, before editing, so the transcript matches the sample |
| [ ] | `06-token-gate-desktop.png` | 1440 × 900 | Web `http://127.0.0.1:8080/` | Before Continue. Empty field. Private window, or clear `sessionStorage` key `matutine.bearerToken` |
| [ ] | `07-web-edition-desktop.png` | 1440 × 900 | Web after Continue | Sample paper whose only chrome button is **Admin** |
| [ ] | `07-web-edition-mobile.png` | 390 × 844 | Web | Same paper, single column, Admin button |
| [ ] | `08-admin-desktop.png` | 1440 × 900 | Web | Admin. Top of the form: title, feeds, calendar |

`01` and `07` differ on purpose. Desktop chrome is Settings, Typewriter, and New edition now. Web chrome is Admin, and the blocks are light-editable.

## 4. Secondary and edge states

Shoot these after the core set. Same sizes. Skip a row only if the steps cannot be done on that client, and leave the box unchecked with a note.

### Same screens, the other width

| | File | Size | How |
|---|---|---|---|
| [ ] | `02-edition-sample-tasks-mobile.png` | 390 × 844 | Bottom of the sample. Two events, **No tasks yet.**, empty add field |
| [ ] | `02-edition-sample-tasks-desktop.png` | 1440 × 900 | That block inside the right rail |
| [ ] | `04-interests-mobile.png` | 390 × 844 | Same Interests screen as `04-interests-desktop.png` |
| [ ] | `06-token-gate-mobile.png` | 390 × 844 | Same empty gate as `06-token-gate-desktop.png` |
| [ ] | `08-admin-mobile.png` | 390 × 844 | Same Admin form as `08-admin-desktop.png` |

### Edition states

| | File | Size | How |
|---|---|---|---|
| [ ] | `09-edition-task-checked-mobile.png` | 390 × 844 | On the sample, type a task, IME Done, then check it. Expect a filled 16px square, strike-through, and **Saved.** |
| [ ] | `09-edition-task-checked-desktop.png` | 1440 × 900 | Same, in the rail |
| [ ] | `10-edition-generating-desktop.png` | 1440 × 900 | Settings → type a feed URL that will not parse, for example `https://example.com/not-a-feed`, then **Generate today's edition**. The paper stays and shows **Setting today's edition.** then an error notice. If the notice is fast, the follow-up shot is `11` |
| [ ] | `11-edition-feed-error-desktop.png` | 1440 × 900 | After that generate fails. Notice **That feed didn't load.** Sample content still on the page |
| [ ] | `12-edition-no-topics-desktop.png` | 1440 × 900 | Harder. Requires a non-sample edition with empty topics. Settings → a real RSS URL → Generate, with Interests left empty. The line **What do you want to read about?** replaces `SAMPLE EDITION`. If generate cannot reach a feed, skip and note it |
| [ ] | `13-edition-light-edit-desktop.png` | 1440 × 900 | Web paper. Click the briefing so the underline caret is visible. Do not need to save |
| [ ] | `14-edition-light-edit-error-desktop.png` | 1440 × 900 | Web. Stop the server after the paper is open (`docker stop` is not possible with `--rm` without killing the container). Edit a line and blur. Expect **Couldn't save. Your text is still here.** and **Discard**. Alternative: shoot only if you can interrupt the PUT |
| [ ] | `15-typewriter-saved-desktop.png` | 1440 × 900 | Desktop typewriter. Change one word, wait 1 second. **Saved.** under the field |
| [ ] | `16-typewriter-error-desktop.png` | 1440 × 900 | Desktop, only if save can be forced to fail (disk full or a read-only data dir). Copy is **Couldn't save. Your text is still here.** Optional |
| [ ] | `17-calendar-permission-mobile.png` | 390 × 844 Android | Deny calendar permission. This line is hidden on the sample (`showsCalendarPermissionOff` requires a non-sample edition). Reach a generated edition first, then deny permission and reopen. Copy: **Calendar permission is off.** |
| [ ] | `18-notification-mobile.png` | 390 × 844 Android | System shade. Title **Matutine**, body **Today's edition is ready.** The notification is posted by the worker, not by a button. Optional if it is not scheduled yet. Settings can change the body before the next post |

`Loading`, `The sample edition didn't load.`, and `Couldn't load the edition.` are real composables (`EditionScreen`) and are not reachable without breaking the bundled sample or the store. Do not fake them in code. If a load spinner appears during a cold start, grab `19-edition-loading-mobile.png`. Otherwise leave it.

`MissingMorning` (masthead with a blank date) appears when the server has no morning edition or the phone cannot use a bad token as a paper. Optional: on Android Settings, save server `http://127.0.0.1:8080` and token `wrong`, then Generate. You may get **That token doesn't match.** or the missing-morning page. Name that shot `20-edition-missing-morning-mobile.png` only if you actually see it.

### Chrome forms

| | File | Size | How |
|---|---|---|---|
| [ ] | `21-settings-server-error-desktop.png` | 1440 × 900 | Desktop Settings. Server address `not a url`, **Save server**. **Use an http or https address.** |
| [ ] | `22-settings-feed-error-desktop.png` | 1440 × 900 | Feed field `https://example.com/not-a-feed`, IME Done. **That feed didn't load.** |
| [ ] | `23-settings-calendar-error-desktop.png` | 1440 × 900 | Calendar field the same kind of bad URL, IME Done. **That calendar link didn't open.** |
| [ ] | `24-settings-caldav-desktop.png` | 1440 × 900 | Scroll so URL, Username, and Password (masked) are visible |
| [ ] | `25-settings-notification-error-mobile.png` | 390 × 844 Android | Notification time `abc`, IME Done. **Use a time like 07:00.** |
| [ ] | `26-settings-theme-layout-mobile.png` | 390 × 844 Android | Theme and Layout rows. Only **Newsprint** / **Newsprint columns**, one of them reading **Selected** |
| [ ] | `27-settings-server-linked-mobile.png` | 390 × 844 Android or Desktop | Save server `http://127.0.0.1:8080` and token `matutine-demo` while Docker is up. Reopen Settings. Feed, Calendar, CalDAV, Gemini, and Interests are gone. **Forget server** is present |
| [ ] | `28-token-gate-error-desktop.png` | 1440 × 900 | Web gate. Type `wrong`, Continue. **That token doesn't match.** Field still shows `wrong` |
| [ ] | `28-token-gate-error-mobile.png` | 390 × 844 | Same |
| [ ] | `29-admin-feeds-desktop.png` | 1440 × 900 | Web Admin. **Add another** so two feed rows and **Remove** are visible |
| [ ] | `30-admin-generating-desktop.png` | 1440 × 900 | Web Admin. Click **Generate today's edition** and shoot the disabled button reading **Setting today's edition.** if you can catch it |
| [ ] | `31-interests-web-desktop.png` | 1440 × 900 | Web Admin → Interests. Back returns to Admin, not to the paper. Same component as Desktop Interests |
| [ ] | `32-web-boot-desktop.png` | 1440 × 900 | Optional. The `#matutine-boot` spinner is brief. Reload `http://127.0.0.1:8080/` with a stored token and grab it if it stays up |
| [ ] | `33-opening-paper-chrome-desktop.png` | 1440 × 900 | Optional. `./gradlew :app:webApp:wasmJsBrowserDevelopmentRun` with no bootstrap edition. Copy: **Reload this page to enter a token.** |

### Desktop chrome that is not a Compose screen

| | File | Size | How |
|---|---|---|---|
| [ ] | `34-tray-menu-desktop.png` | native | Desktop with a tray. Open the menu so **Open**, **Generate today's edition**, and **Quit** are visible. This is the OS menu. Crop includes the 22px icon if the platform shows it |

### Do not shoot

- iOS. No target.
- A second Android width expecting two columns. The layout will not change.
- A second theme. The picker has one palette and `resolveEditionTheme` returns Newsprint for every id.
- Dialogs, bottom sheets, drawers, or a bottom bar. They are not in the app.

## 5. Naming

Pattern: `NN-surface-state-size.png`

- `NN` is the number in the tables above, two digits.
- `size` is `mobile` (390 × 844) or `desktop` (1440 × 900).
- Extra scroll positions add a suffix: `-bottom`, `-top`.
- Put files only in `_bmad-output/ui-audit/screenshots/`.
- PNG, not JPEG. Do not include the OS window title bar in the web shots. Include it in the Desktop shots so the title **Matutine** and the tray behavior are visible, and say so in the filename only by using the `desktop` suffix.

Suggested capture order: clean data → `01` `02` on Desktop at both sizes → `05` typewriter → `03` `04` settings and interests → Android `03` and `26` → Docker web `06` `07` `08` `28` `13`. Edge errors after the clean set, because a failed generate writes nothing but a bad **Save server** or a saved feed URL changes the next launch.
