---
title: 'Sample calendar and the Android permission line'
type: 'bugfix'
created: '2026-11-21'
status: 'done'
route: 'oneshot'
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** On the sample edition, Android shows "Calendar permission is off." directly above the bundled events "Team standup" 9:00 and "Lunch with Alex" 12:30. Those events are the bundled sample calendar, not a device read, so a judge can read the sample calendar as failed. On SM-S916B, with `READ_CALENDAR` denied, the calendar block text is that sentence and then those two events. With permission granted, the sentence is absent and the events remain.

**Approach:** On a sample edition, do not show the permission sentence. On any other edition, keep showing it when calendar permission is off, and do not treat a denied read as a successful read of the user's calendar.

</frozen-after-approval>

## Implementation Notes

- Decision: the permission sentence is edition chrome, gated the same way as the no-topic line. `showsCalendarPermissionOff` is true only when the edition is not a sample and `READ_CALENDAR` is off. `CalendarBlock` and the device reader are unchanged.
- Sample events stay the bundled ICS lines from `BundledSources`. A denied device read still returns `Failed` and still does not write `calendar-snapshot.json`.
- Files: `EditionCopy.kt`, `MatutineApp.kt`, `EditionCopyTest.kt`.
- Red: `compileTestKotlinJvm` failed with unresolved `showsCalendarPermissionOff`. Green: `:app:shared:jvmTest --tests hu.toliver.matutine.edition.EditionCopyTest`.
- Phone SM-S916B, `READ_CALENDAR` denied, before: calendar block text was "Calendar permission is off." then "Team standup" / "9:00" / "Lunch with Alex" / "12:30". After installDebug, same denial, same events, and the permission sentence is absent. No screenshot. Emulator was not started.
- Did not generate a personal edition on the phone. The real-edition line is the `isSample = false` branch of the same function, and the device read path was not edited.
- After the denied-permission check, `READ_CALENDAR` was granted again on SM-S916B. It had been granted before this investigation.

## Review Triage Log

Blind Hunter only. Other review layers are not in this oneshot step.

- Call-site-only gate — false. The sentence is passed into `EditionScreen` from one Android caller, `MatutineApp`, and that caller uses `showsCalendarPermissionOff`. The web caller leaves `calendarPermissionOff` at its default `false`. No current caller puts the sentence on a sample edition.
- Helper test does not compose the calendar block, and no personal edition was generated on the phone — low, rejected. Compose coverage of this row was already out of the JVM suite. Users do not hit a missing test, and adding a Compose harness is more than a one-line correction. The `isSample = false` branch is the same boolean, and the denied-read path was not edited.
- A denied read still keeps `calendar-snapshot.json` — false. `recordDeviceCalendar` was not changed. A non-sample edition still shows "Calendar permission is off." when permission is denied, so stored rows are not presented as a fresh device read.
- A server-linked non-sample paper can still show the local permission sentence — false. That edition is not a sample, and the locked intent is to keep the sentence there. The remote repository still does not record a device read.
- Hiding the sample button removes the only grant control before "New edition now" — false. The same button is on the next non-sample edition, which is the edition that reads the device calendar. Putting it back on the sample would show the sentence this fix removes.
