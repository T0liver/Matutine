---
title: 'Check and add a task on the web paper'
type: 'feature'
created: '2026-11-29'
status: 'done'
route: 'oneshot'
story_key: '3-10-check-and-add-a-task-on-the-web-paper'
review_loop_iteration: 0
context:
  - _bmad-output/implementation-artifacts/epic-3-context.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** The web paper passes `readOnly = true` and empty task callbacks, so checking a task or adding one does not write the server edition. `readOnly` also hides Settings, so turning that flag off would reveal Settings.

**Approach:** Keep the web paper read-only for chrome, and enable only the checkbox and the add line. A check or a new task saves the whole edition through the existing `PUT /editions/by-id`. A reload shows that change. An empty list still says "No tasks yet." and keeps the add line. A failed save says "Couldn't save. Your text is still here." and leaves the change on the page.

</frozen-after-approval>

## Implementation Notes

- `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt` lines 111–127 — `EditionScreen` gets `onToggleTask = {}`, `onAddTask = {}`, and `readOnly = true`. `readOnly` hides Settings, Typewriter, and "New edition now" (`EditionScreen.kt` 272–297) and also the task checkbox and add line (`TaskBlock` 746–756 and `TaskRow` 812–819). Admin stays on the `onOpenAdmin` branch. Do not set `readOnly` to false.
- Add `tasksReadOnly: Boolean = readOnly` on `EditionScreen` and pass it into both `TaskBlock` call sites (single column ~384 and wide ~431). Default keeps Android and desktop unchanged. Web passes `tasksReadOnly = false` while `readOnly` stays true, and wires the two callbacks to `WebEditionModel`.
- `TaskBlock` already shows `EditionCopy.NO_TASKS` ("No tasks yet.") when `tasks` is empty, and the add line has no placeholder. Completed rows already use ink and a single strike (`TextDecoration.LineThrough`). Do not add a second "Saved." under the task list. The web confirmed line is `LightEditStatusRow` (`EditionScreen.kt` 444–464), driven by `lightEditSaved` / `lightEditError`.
- `WebEditionModel` (`app/webApp/src/webMain/kotlin/hu/toliver/matutine/WebEditionModel.kt`) already PUTs `encodeEdition` to `/editions/by-id` in `commit` (lines 32–49) and sets `EditionTranscript.SAVE_FAILED` ("Couldn't save. Your text is still here.") on a non-200. Reuse that request, the `saveGeneration` stale-response guard, and those two flags. Do not add a modal.
- `EditionTask` is `title` plus `completed` (`EditionModels.kt` 34–37). Mirror `EditionViewModel.toggleTask` / `addTask` (lines 379–396): flip `completed` at the index, append `EditionTask(title = trimmed)`, ignore a blank add. Apply that change to `edition` immediately so a failed save still shows it. Remember the last confirmed edition. Success (status 200) stores the decoded edition as both `edition` and the confirmed copy, clears the error, and sets `lightEditSaved`. Failure sets the error and does not clear `lightEditSaved`, so "Saved." stays the last confirmed line until the next success. `discardLightEdit` already bumps `saveGeneration` and `lightEditResetKey`; also put `edition` back to the confirmed copy so Discard undoes an unsaved task change. `replaceEdition` must update that confirmed copy too, or a later Discard restores a pre-generate paper.
- `PUT /editions/by-id` (`ServerRoutes.kt` 127–142) already writes the whole document, including `tasks`, through `updateMorningEdition` / `updateExtra`. Do not change the route. Last write wins. No merge screen and no revision number on the page.
- Do not change `EditionViewModel`, `MatutineApp`, `SettingsScreen`, the typewriter, Admin, CalDAV, or Todoist. Do not add `VTODO`. `webApp` has no test source set; do not add one. Phone and desktop task saves stay on `persistEdition`.
- Verify with `:app:webApp:compileKotlinJs` and `:app:webApp:compileKotlinWasmJs`. The repository already persists tasks in `updateMorningEdition_bumpsRevisionAndPersistsTasks`.
- `tasksReadOnly` defaults to `readOnly`, so phone and desktop task rows stay as they were. Web passes `readOnly = true` and `tasksReadOnly = false`.
- A check or add updates `edition` immediately and PUTs that document. Success stores the decoded edition as the confirmed copy and sets `lightEditSaved`. Failure sets `EditionTranscript.SAVE_FAILED` and does not clear `lightEditSaved`. `discardLightEdit` restores the confirmed copy. `commit` uses the same PUT, so an in-flight line edit is already on `edition` before a task save reads it. A no-op line edit clears the error only when `edition` is already the confirmed copy. `replaceEdition` also moves the confirmed copy, drops a stale error, and ignores an in-flight response.
- Blank titles are ignored. Toggle still unchecks. The task block does not grow a second "Saved." line.
- Compiled both web targets. On a local server the empty sample showed "No tasks yet." and the add line, with Admin and no Settings. A reloaded task row was a button. The browser tools could not deliver a canvas click or Enter into Compose, so the gesture itself was not driven end to end. `PUT /editions/by-id` already persists the task list.
- Saves wait for the one in flight, then send the latest edition, so an older body cannot be the last write. Discard and replace, while a save is in flight, send the confirmed or generated edition after that response. A cancelled coroutine is rethrown and does not show the save error.

## Review Triage Log

- medium — Overlapping full-document PUTs could let an older task list arrive last, so a reload showed that older list. Patched: one save at a time, then the latest edition.
- medium — Discard and generate only ignored the response, so the in-flight PUT still wrote. Patched with the same follow-up write.
- low — `catch (Throwable)` swallowed cancellation and could show the save error as the page went away. Patched: rethrow `CancellationException`. A 200 that fails to decode is not a path the server reaches; it returns the encoded edition.
- medium — No test for toggle, add, keep-on-failure, or the save queue. Deferred. `webApp` has no test source set.
- false — Web task rows have no checkbox role and skip the 40px target. The row is the existing phone control: an ink box and one strike. `editionForceSingleColumn()` is true only on Android. The 40px rule is for chrome.
- false — The add line commits only on Done, has no label, and clears a blank entry. That is the existing add line. Done is the phone gesture this story wires. A blank title is ignored.
- low — Wasm `apiPut` uses a synchronous XHR and freezes the page. Deferred. Light edit already called that function.
