---
title: 'Contest: Android keeps-stopping dialog on the sample Settings path'
type: 'bugfix'
created: '2026-11-21'
status: 'done'
route: 'oneshot'
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** On 2026-11-18, after a cleared install and the sample front page, the phone showed the system dialog "A(z) Matutine alkalmazás állandóan leáll" (Matutine keeps stopping). O cancelled it. Logcat no longer held a stack, and a later start stayed on `MainActivity` with no fatal exception. The tap under test was Settings. That cancel may have been the whole event.

**Approach:** Recreate the path on the connected phone: install the debug APK, clear app data, open the sample, open Settings. Clear logcat first and keep the fatal stack if the dialog returns. Do not start the emulator. Do not screenshot the phone unless O allows that one shot. If the app does not crash, write that conclusion in this ticket and stop. If there is a crash, find the cause, fix it, and confirm the same path opens Settings without the dialog. Do not edit `sprint-status.yaml`, do not mark epics done, and do not commit unless O asks.

</frozen-after-approval>

## Implementation Notes

Code map for the reproduction. Do not re-search unless the stack points elsewhere.

- Package `hu.toliver.matutine`. Debug APK: `app/androidApp/build/outputs/apk/debug/androidApp-debug.apk` via `./gradlew :app:androidApp:assembleDebug`. Launcher: `hu.toliver.matutine.MainActivity`.
- Cleared install opens the sample automatically: `MatutineApp` starts on `MatutineScreen.Edition`; `EditionViewModel.load` mints the bundled sample when no morning file and no `sources.json`. Visible kicker: `SAMPLE EDITION`.
- Settings is a `TextButton` labeled `Settings` in `EditionContent` (`app` edition screen). `onOpenSettings` sets `screen = MatutineScreen.Settings`. No content description.
- First Settings composition uses state already loaded in `EditionViewModel`. No extra repository read on the tap. Calendar permission UI stays on the edition.
- Do not change `sprint-status.yaml`, epic done markers, or other `spec-contest-*.md` tickets.
- No UI test covers Edition → Settings. Related only: `PhoneSettingsVisibilityTest`, `DesktopServerLinkTest`.

Reproduced on SM-S916B (`R5CW22V910F`), cleared debug install, 2026-11-21. Sample kicker `SAMPLE EDITION` was on screen. Settings text bounds were `[79,210][239,272]`. Tapping that control killed the process.

Fatal stack: `NullPointerException: String.length()` at `AndroidParagraphIntrinsics.getMayHaveNewLine` (`ParagraphIntrinsics.android.kt:116`), reached from `TextStringSimpleNode.measure`. The window then showed the launcher.

Bisection on that phone: the server block, which uses `newsprintField`, measured. Removing only the inline feed `OutlinedTextField` stopped the crash. Putting that field back through `newsprintField` stopped it again, with the calendar field left inline. After the change, a cleared install opens Settings and a scroll shows Notification time `07:00`, Notification text `Today's edition is ready.`, Theme, Layout, and `Generate today's edition`, with no fatal exception.

Decision: keep the feed URL field on `newsprintField` in `SettingsScreen.kt`. Do not inline that `OutlinedTextField` again. No sprint-status edit.

Fatal excerpt, cleared install, before the fix:

```
E/AndroidRuntime: FATAL EXCEPTION: main
E/AndroidRuntime: Process: hu.toliver.matutine, PID: 29819
E/AndroidRuntime: java.lang.NullPointerException: Attempt to invoke virtual method 'int java.lang.String.length()' on a null object reference
E/AndroidRuntime:   at androidx.compose.ui.text.AndroidParagraphIntrinsics.getMayHaveNewLine$ui_text(ParagraphIntrinsics.android.kt:116)
E/AndroidRuntime:   at androidx.compose.foundation.text.modifiers.TextStringSimpleNode.measure-3p2s80s(TextStringSimpleNode.kt:392)
E/AndroidRuntime:   at androidx.compose.foundation.layout.ColumnMeasurePolicy.measure-3p2s80s(Column.kt:211)
W/ActivityTaskManager: Force finishing activity hu.toliver.matutine/.MainActivity
```

UI text after the fix, same path, then a scroll: `Settings`, `SAMPLE EDITION` was the page before the tap, then `Feed`, `Calendar`, `Notification time`, `07:00`, `Notification text`, `Today's edition is ready.`, `Theme`, `Newsprint`, `Selected`, `Layout`, `Newsprint columns`, `Generate today's edition`. Focus stayed on `MainActivity`. No fatal in the crash buffer.

## Review Triage Log

- The helper still passes a nullable string into paragraph layout — false. `feedUrl` is a non-null `String` (`""` on a cleared install). After this call moved into `newsprintField`, a cleared install measured Feed, Calendar, both notification fields, Theme, and Layout, and the process stayed up.
- Calendar and the notification fields still crash because they stay inline — false on the reproduced path. Those rows were on screen after the fix, including the default notification body. A notification body that contains a newline was not typed; that case is deferred.
- No Compose test covers Settings — deferred. `PhoneSettingsVisibilityTest` still does not compose this screen, and that was already true before this change.
- The feed field lost its label and save action — false. The old inline field also used a sibling `Text("Feed")` and saved only from IME Done. This change keeps that.
- The ticket dropped the fatal stack — fixed in the notes above. Status is `done` after review.
