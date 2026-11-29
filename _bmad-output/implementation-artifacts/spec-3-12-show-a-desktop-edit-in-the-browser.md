---
title: 'Show a desktop edit in the browser'
type: 'feature'
created: '2026-11-29'
status: 'done'
route: 'oneshot'
story_key: '3-12-show-a-desktop-edit-in-the-browser'
review_loop_iteration: 0
context:
  - _bmad-output/implementation-artifacts/epic-3-context.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** A typewriter save and the next web load are proven apart. Nothing yet shows that the web client's load of today's server morning edition is that saved change.

**Approach:** One test writes through the desktop typewriter save and reads through the web client's next load. Change product code only if that load does not show the saved change. Desktop still does not upload local editions or the source list, and it still does not insert a morning edition. Do not add a Desktop morning notification. Do not redesign the README.

</frozen-after-approval>

## Implementation Notes

- Join in `server/src/test/kotlin/hu/toliver/matutine/ApplicationTest.kt`. `:server` already depends on `:core`. Do not add a Gradle dependency. Do not add a `webApp` test source set.
- Seed today's morning edition the same way as `webSavedLineIsWhatThePhoneRemoteRepositoryReturns` (`ApplicationTest.kt` lines 210–231): `DataDirectoryStore`, `store.saveMorningEdition(morning)`, `installTestDocuments("matutine-demo", store)`, `module()`. Leave that phone test as the other join. The morning document already exists before the typewriter save.
- Typewriter save: `RemoteEditionRepository.updateMorningEdition` (`core/src/commonMain/kotlin/hu/toliver/matutine/edition/RemoteEditionRepository.kt` lines 133 and 137–149) with `writesEditions = true` (desktop; `showsTypewriter()` is true). That PUTs `/editions/by-id` with `encodeEdition`. `EditionViewModel.saveTypewriter` (`app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionViewModel.kt` lines 398–433) reaches that method through `saveEdition` (lines 471–476). `EditionViewModel` is not required on this classpath. Change the briefing to `Typed on the desktop.`, the field the alone test already uses. Do not also write an extra. The web paper loads the morning edition.
- Reuse `RecordingTransport(client)`, `CountingEditionStore`, and `CountingLocalRepository` (lines 972–1057). `ServerLink` token `matutine-demo`. The transport forwards the PUT to the Ktor test client.
- Leave `RemoteEditionRepositoryTest.typewriterSavePutsTheServerEditionAndDoesNotWriteLocally` (`core/src/commonTest/kotlin/hu/toliver/matutine/edition/RemoteEditionRepositoryTest.kt` lines 186–215) as the write-only proof. Its transport is scripted and never hits the server.
- Web load: `fetchCurrentEdition` (`app/webApp/src/jsMain/kotlin/hu/toliver/matutine/EditionFetch.js.kt` lines 8–15) GETs `/editions/current` with `Authorization: Bearer`, and `main.kt` lines 92–95 calls `decodeEdition` on that body. `fetchCurrentEdition` is not on this classpath. The joined read is `client.get("/editions/current")` with bearer `matutine-demo` and `decodeEdition`, the same GET `existingMorning_isReturnedUnchanged` (lines 379–407) and the reload in `putEditionById_persistsLightEdit` (lines 201–206) already use. Leave those tests as the load-only proofs.
- Assert the decoded GET body equals the edition `updateMorningEdition` returned, the briefing is `Typed on the desktop.`, and the id is still the seeded morning id. Assert the desktop store's morning, source-list, and calendar-snapshot write counts stay 0. Assert the transport saw only `PUT /editions/by-id`. Assert local generate and extra counts stay 0. Assert `sourceNotes` contain neither `server` nor `device`. A test-local store and local repository stay the private fakes already in this file. Do not promote them to product code.
- Do not change routes, `WebEditionModel`, `MatutineApp`, `writesEditions`, the README, or notification code unless the joined GET returns a different briefing. Then fix only the path that dropped the line. Do not start the emulator.
- Verify with `:server:test --tests hu.toliver.matutine.ApplicationTest.typewriterSaveIsWhatTheWebClientLoadsNext` and `:core:jvmTest --tests hu.toliver.matutine.edition.RemoteEditionRepositoryTest.typewriterSavePutsTheServerEditionAndDoesNotWriteLocally`.
- Added `typewriterSaveIsWhatTheWebClientLoadsNext` in `ApplicationTest.kt`. `updateMorningEdition` with `writesEditions = true` returned briefing `Typed on the desktop.`, and `GET /editions/current` decoded to that same edition, still on the seeded morning id, at revision 5. Desktop store write counts stayed 0, the transport recorded only `PUT /editions/by-id`, and local generate and extra counts stayed 0. Product code was not changed. Both verification tests passed.

## Review Triage Log

- false — The test writes `morning.copy(briefing = ...)` and skips `EditionTranscript.apply`. `saveTypewriter` reaches `updateMorningEdition` after the transcript, and `EditionTypewriterStateTest.saveRewritesTheEditionAndKeepsTheDayKey` already covers that parse. The alone test sends the same `copy(briefing = "Typed on the desktop.")`. This join is the repository write plus the web GET.
- false — The GET status is unchecked, so a non-200 body could pass `webPaperGate`. `GET /editions/current` answers with `encodeEdition` at the default 200. The other bodies are `unauthorized` or an error message, and those do not decode as the saved edition.
- false — Equality with the PUT response leaves the seeded event, date line, role, and day key unchecked against the original morning. `updateMorningEdition` stores `edition.copy(revision = stored.revision + 1)`, so that response still has those fields. `assertEquals(saved, loaded)` requires the GET to return them.
- low — Spec citations for `existingMorning_isReturnedUnchanged` and the test fakes pointed at the pre-insertion lines. Patched: those notes now say lines 379–407 and 972–1057.
- false — The empty desktop store never holds a local morning or source list, so an upload of an existing local document is untested. `writeEdition` does not read the store. Any local save increments the write counters, and the transport recorded only `PUT /editions/by-id`. Link save leaving local files untouched is `savingAServerLinkDoesNotTouchLocalDocuments`.
- false — The `sourceNotes` scan is case-sensitive, so `Desktop`, `Server`, or `browser` would pass. The morning uses the default empty list, the save keeps it, and equality requires the loaded notes to stay empty. Those words fail that equality. The scan matches `readShowsTheServerEditionAndDoesNotWriteTheLocalStore`.
