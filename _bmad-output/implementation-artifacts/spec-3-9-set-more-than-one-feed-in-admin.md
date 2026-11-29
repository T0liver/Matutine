---
title: 'Set more than one feed in Admin'
type: 'feature'
created: '2026-11-29'
status: 'done'
route: 'oneshot'
story_key: '3-9-set-more-than-one-feed-in-admin'
review_loop_iteration: 0
context:
  - _bmad-output/implementation-artifacts/epic-3-context.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Admin and `PUT /sources` keep only the first feed URL, so a second feed never stays in the source list. The generator already reads every URL that is stored.

**Approach:** Admin can add a second feed and remove one, and the server stores that full list. A URL that does not load shows "That feed didn't load." and leaves the saved list unchanged. The ICS URL and the CalDAV account stay. An empty feed list stays empty and does not fall back to the sample.

</frozen-after-approval>

## Implementation Notes

- `LocalEditionRepository.saveFeedUrls` writes the trimmed non-blank list, skips URLs already stored, and writes `feeds: []` only when the document already exists. `saveFeedUrl` is unchanged.
- `PUT /sources` saves that full feed list, then the first calendar URL when one is present. Empty calendars leave the stored ICS URLs in place. CalDAV is still `PUT /caldav`.
- Admin is one field per URL, with "Add another" and "Remove". Done saves the list. Remove saves the remaining non-blank URLs. A failed save keeps the typed rows and sets "That feed didn't load."
- A calendar save sends `feedBaseline`, so it does not collapse feeds. Feed and calendar saves wait until `GET /sources` returns 200 or 404, and a second feed save waits until the first finishes, so an early Done cannot write `feeds: []` over a list that has not loaded. Phone and desktop still call `saveFeedUrl`.
- Verified with `:core:jvmTest` `saveFeedUrls_keepsEveryUrlTheCalendarAndSkipsTheSampleWhenEmpty`, `:server:test` for the two-feed, bad-second-feed, empty-list, existing bad-feed, and create-list cases, and `:app:webApp:compileKotlinJs` plus `:app:webApp:compileKotlinWasmJs`.
- Admin shows one feed field per URL. "Add another" appends an empty row. Remove on a row drops it and saves the remaining non-blank URLs. Keyboard Done on a feed field saves the whole list. A failed save leaves the typed rows on screen and does not change the baseline.
- Blank rows are dropped. They are not a load error. Order is kept. URLs already in the stored list are not fetched again. Each new URL is read and parsed the same way as `saveFeedUrl`. The first failure returns 400 with `FEED_DIDNT_LOAD` and writes nothing.
- An empty non-blank result is written as `feeds: []` on the source-list document. That document stays present, so the generator does not build the sample.
- A feed save sends the desired feeds and empty calendars, and the server keeps the stored ICS URLs. A calendar save sends the full feed list plus the ICS URL, so it does not collapse feeds. CalDAV stays on its own route.
- `saveFeedUrl` stays a one-URL replace for the phone and desktop. The multi-feed write is a new method on `LocalEditionRepository` only. `ServerRuntime.repository()` already returns that type. Do not add the method to `EditionRepository`.
- Do not change `SettingsScreen`, `EditionViewModel` source fields, or `MatutineApp`. Do not add a Settings screen or Todoist.
- `server/src/main/kotlin/hu/toliver/matutine/ServerRoutes.kt` lines 71–104 — `PUT /sources` keeps `feeds.firstOrNull()` and `calendars.firstOrNull()`.
- `core/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionRepository.kt` — `saveFeedUrl` lines 152–170 replaces `feeds` with one URL and keeps calendars. The generator reads `list.feeds` around lines 246–252 and 298–302. A present list, including an empty one, does not call the sample (lines 55–57).
- `app/webApp/src/webMain/kotlin/hu/toliver/matutine/ServerAdminModel.kt` — one `feedUrl` string; `saveFeed` lines 145–156; `saveCalendar` lines 158–162 resends that one feed; `generateEdition` lines 255–260 saves a dirty feed first.
- `app/shared/src/commonMain/kotlin/hu/toliver/matutine/admin/AdminScreen.kt` line 89 — one "Feed" field. The only caller is `app/webApp/src/webMain/kotlin/hu/toliver/matutine/main.kt` line 129.
- `FEED_DIDNT_LOAD` is `core/src/commonMain/kotlin/hu/toliver/matutine/edition/FeedDocuments.kt` line 9.
- Extend `server/src/test/kotlin/hu/toliver/matutine/ApplicationTest.kt` (`badFeed_keepsThePreviousSourceList`, `putSources_createsTheListWhenAbsent`). Repository coverage is in `core/src/commonTest/kotlin/hu/toliver/matutine/edition/LocalEditionRepositoryTest.kt` (`saveFeedUrl_replacesFeedsAndKeepsTheCalendar`, `emptyOrPresentSourceList_doesNotUseBundledSample`, `generate_mixedFeeds_omitsTheFailureAndNotesIt`). Leave `EditionGenerateStateTest` on the single-URL phone path.

## Review Triage Log

- high — A Done or calendar save before `GET /sources` returns could PUT `feeds: []` and clear a stored list. Patched: saves run only after status 200 or 404.
- medium — Generate still builds an edition after a feed URL fails. Deferred. `generateEdition` already ignored a failed `saveFeed` when there was one field. The stored list stays unchanged.
- low — One error marks every feed field. Not fixed. The page shows the required sentence once. Naming the bad URL would be a new response.
- low — The same URL can be stored twice. Not fixed. The list keeps order and does not drop repeats. The generator already reads every stored URL.
- medium — Two Remove clicks could overlap and the later response could put a URL back. Patched: a second feed save is ignored while one is in flight.
- false — Done on a blank Admin when no source document exists leaves the sample in place. That is the absent-list rule. The blank row is the typing field, and the page does not say an empty list was saved.
- low — Feed rows have no key and every button says Remove. Not fixed. One person adding a second feed rarely hits the focus jump, and unique labels are more than a simple correction.
- low — `ServerAdminModel` has no tests for the load guard. Deferred. `webApp` has no test source set. Repository and server tests cover the stored list.
