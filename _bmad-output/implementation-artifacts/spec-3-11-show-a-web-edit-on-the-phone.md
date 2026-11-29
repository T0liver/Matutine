---
title: 'Show a web edit on the phone'
type: 'feature'
created: '2026-11-29'
status: 'done'
route: 'oneshot'
story_key: '3-11-show-a-web-edit-on-the-phone'
review_loop_iteration: 0
context:
  - _bmad-output/implementation-artifacts/epic-3-context.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** A line saved by the web edition save and the next phone load are proven apart. Nothing yet shows that the phone's remote repository returns that saved line.

**Approach:** One test writes the line through the web edition save and reads it through the phone's remote repository. Change product code only if that read does not return the saved line. The phone still does not upload local editions, the source list, or the calendar snapshot, and it still does not insert a morning edition. An unreachable server still shows "Couldn't reach the server. Showing the copy on this device."

</frozen-after-approval>

## Implementation Notes

- Join in `server/src/test/kotlin/hu/toliver/matutine/ApplicationTest.kt`. `:server` already depends on `:core`, so the test can PUT through the real route and then call `RemoteEditionRepository`. Do not add a Gradle dependency. Do not add a `webApp` test source set. `WebEditionModel` (`app/webApp/src/webMain/kotlin/hu/toliver/matutine/WebEditionModel.kt` `commit` / `putEdition`, lines 38–45 and 79–109) is not on this classpath; its save is `PUT /editions/by-id` with `Authorization: Bearer` and `encodeEdition` of the edition after the line change.
- Reuse the fixture in `putEditionById_persistsLightEdit` (lines 158–199): today's morning edition, event title changed to `Daily sync`, bearer `matutine-demo`, `installTestDocuments` + `module()`. Leave that test as the write-only proof. The new test performs that same PUT, then reads.
- Phone read: `RemoteEditionRepository.loadCurrentMorningEdition` (`core/src/commonMain/kotlin/hu/toliver/matutine/edition/RemoteEditionRepository.kt` lines 36–54) GETs `/editions/current`. Construct it with `writesEditions = false` (the phone; Android `showsTypewriter()` is false). `ServerLink` token `matutine-demo`. `today` can stay the default. A test-local `RemoteEditionTransport` forwards `exchange` to the Ktor test client and records `method` and `path`.
- Assert the loaded edition's first event title is `Daily sync`, `consumeLoadNotice()` is null, and `sourceNotes` contain neither `server` nor `device`. Assert the phone store's morning, source-list, and calendar-snapshot write counts stay 0. Assert the transport saw only `GET /editions/current` (no PUT and no POST). Assert the server morning id is still the seeded id. A test-local `EditionStore` and `EditionRepository` stay private to this test file; the local repository records `generateToday` and `newEditionNow` and holds no Gemini key. Do not promote those fakes to product code.
- Unreachable server stays `RemoteEditionRepositoryTest.offlineOpenShowsTheStoredEditionAndDoesNotUpload` (`core/src/commonTest/kotlin/hu/toliver/matutine/edition/RemoteEditionRepositoryTest.kt` lines 75–91) and `SERVER_COPY_ON_DEVICE` in `ServerLink.kt`. Do not change that test or that sentence.
- Do not start the emulator. Do not put an AI key on the phone. Do not change routes, `WebEditionModel`, `MatutineApp`, or `writesEditions` unless the joined read returns a different line. Then fix only the path that dropped the line.
- Verify with `:server:test --tests hu.toliver.matutine.ApplicationTest.webSavedLineIsWhatThePhoneRemoteRepositoryReturns` and `:core:jvmTest --tests hu.toliver.matutine.edition.RemoteEditionRepositoryTest.offlineOpenShowsTheStoredEditionAndDoesNotUpload`.
- Added `webSavedLineIsWhatThePhoneRemoteRepositoryReturns` in `ApplicationTest.kt`. The PUT returned 200 and `loadCurrentMorningEdition` returned event title `Daily sync` with the seeded morning id. Phone store write counts stayed 0, the transport recorded only `GET /editions/current`, and local generate and extra counts stayed 0. `savedGeminiKey()` is empty. Product code was not changed. Both verification tests passed.
- The phone load is asserted equal to the decoded PUT body, so the returned edition is the document the web save keeps.

## Review Triage Log

- low — The test checked the event title and id and left the rest of the saved edition unchecked. Patched: `loadCurrentMorningEdition` must equal `decodeEdition` of the PUT body. That locks the time, briefing, date line, revision, and empty source notes.
- low — The `sourceNotes` scan is case-sensitive and an empty list passes it. Same patch: equality with the saved edition requires the notes to stay empty. The scan stays, matching `readShowsTheServerEditionAndDoesNotWriteTheLocalStore`.
- false — `savedGeminiKey()` does not show that a device key is dropped. `RemoteEditionRepository.savedGeminiKey` returns `""` and does not read the local repository. `remoteSettingsStayOnTheDeviceAndTheKeyIsNotSent` already covers a key that is not sent. This fake holds no key, as the spec requires.
- false — Uncounted store writes and an empty phone morning miss a phone that already has a paper. The 200 path in `loadCurrentMorningEdition` does not read or write the store. Those other writes are not on this path. The stored-copy path is `offlineOpenShowsTheStoredEditionAndDoesNotUpload`.
- false — The PUT omits `Content-Type`, and the transport omits `Accept` and `ServerLink.baseUrl`. `PUT /editions/by-id` uses `receiveText` and `respondText`, so those headers do not change the stored line. `putEditionById_persistsLightEdit` also omits `Content-Type`. The test client is already bound to the application. A wrong bearer cannot return `Daily sync`.
- false — `EditionViewModel.load` also GETs `/editions` for extras. This story reads through `RemoteEditionRepository.loadCurrentMorningEdition`. The extras call does not replace the morning line. The spec requires that one GET.
- false — The spec and sprint status were still `in-progress` after the notes said the tests passed. Review runs before this step sets the spec to `done` and the sprint status to `review`.
