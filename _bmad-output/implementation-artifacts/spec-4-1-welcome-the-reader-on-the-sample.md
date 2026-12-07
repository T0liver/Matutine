---
title: '4-1 Welcome the reader on the sample'
type: 'feature'
created: '2026-12-07'
status: 'ready-for-dev'
route: 'dispatch'
review_loop_iteration: 0
story_key: '4-1-welcome-the-reader-on-the-sample'
context:
  - _bmad-output/implementation-artifacts/spec-1-1-open-the-sample-front-page.md
  - _bmad-output/implementation-artifacts/spec-1-4-build-the-sample-from-bundled-sources.md
  - _bmad-output/implementation-artifacts/spec-1-5-generate-today-s-edition-from-a-feed.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** A fresh install opens on today's sample edition, and that page never says what the sample is or what to do next. Settings has "Generate today's edition", but with no feed saved the sample stays and the page says "That feed didn't load." A new reader can follow that button and learn nothing.

**Approach:** Keep the sample as the first screen. When the edition is a sample, the paper itself carries a welcome: what this page is, what to do, and what can wait. The welcome is a block in the edition document (`EditionTranscript`), the same text the front page draws. Its one action opens Sources so the reader can add a feed. A real morning edition has no welcome block.

## Boundaries & Constraints

**Always:** The opening sentence is "This is a sample. Add a feed to make today's paper." The rest of the copy is the Welcome block below, in that order. The block sits after the `SAMPLE EDITION` stamp and before Briefing. `EditionTranscript.render` inserts it only when `isSample` is true. `apply` ignores the block: editing or deleting it does not clear `isSample`, does not change the briefing, and the next render restores the canonical copy. The front page draws that same copy. "Add a feed" is one control and calls the existing Sources open (`SettingsNavigationState.openSources` on Android and Desktop; Admin, where a feed is added, on the web). The control meets the existing target size: 48dp on Android, at least 40px on Desktop and web. The welcome leaves when a generate succeeds and the morning edition is no longer a sample. While generation runs, the sample, including the welcome, stays readable under "Setting today's edition."

**Never:** A separate welcome screen, a forced pass through Settings, or a tour of Interests, the notification time, the theme, or a Gemini key. Do not change the bundled stories, events, or briefing. Do not write the welcome into `sources.json` or into a non-sample edition. Do not change when generate succeeds or fails.

## Welcome copy

Welcome

This is a sample. Add a feed to make today's paper.

The stories, the events, and the briefing on this page are examples. They stay until a feed of yours loads.

What to do

Add one news feed. A site you already read is enough.

Then choose Generate today's edition. This sample leaves when that feed loads.

If the page says "That feed didn't load.", the address was not an RSS or Atom document, and this sample stays.

Worth knowing

A calendar is optional. Interests and a briefing key can wait. They change which story leads and how the briefing is written. They are not required for the first paper.

## I/O & Edge-Case Matrix

| Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----------|--------------|---------------------------|----------------|
| Fresh install | No source list, sample loads | Front page is the sample, stamp still present, welcome block present with the copy above and one "Add a feed" control | N/A |
| Add a feed | Sample on screen, one RSS or Atom URL saved, generate not run | Welcome stays. Sample stories stay. | N/A |
| Generate succeeds | Saved feed parses | Morning edition replaces the sample. Welcome and `SAMPLE EDITION` are gone. | N/A |
| Generate with no feed | Sample on screen, no source list | Sample and welcome stay. | "That feed didn't load." |
| Typewriter | Sample open on Desktop | The document shows the Welcome block after the stamp and before Briefing. Saving after an edit to that block restores the canonical copy and keeps `isSample`. | N/A |
| Real edition | `isSample` false, including one opened in the typewriter | No Welcome heading and none of the welcome sentences. | N/A |

</frozen-after-approval>

## Code Map

- `core/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionTranscript.kt` — Insert the Welcome block on render when `isSample`. Parse must skip it so `apply` cannot store it.
- `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionCopy.kt` — Hold the canonical sentences, including the opening line.
- `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionScreen.kt` — Draw the block on the sample paper, after the masthead and before the briefing. One "Add a feed" control.
- `app/shared/src/commonMain/kotlin/hu/toliver/matutine/MatutineApp.kt` — `openSources()` already jumps Settings to Sources. Bind the control to that. On the web, bind it to Admin.
- `core/src/commonMain/kotlin/hu/toliver/matutine/edition/SampleGenerator.kt` — Do not add welcome text to the briefing or the fixtures.
- `core/src/commonTest/kotlin/hu/toliver/matutine/edition/EditionTranscript` tests, and the shared edition tests that already cover the sample and a generated edition — Cover the matrix rows for render, apply, and a non-sample transcript.

## Tasks & Acceptance

**Execution:**
- [x] `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionCopy.kt` -- Add the welcome sentences as constants.
- [x] `core/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionTranscript.kt` -- Render the Welcome block for a sample only, and ignore it in `apply`.
- [x] `app/shared/src/commonMain/kotlin/hu/toliver/matutine/edition/EditionScreen.kt` -- Draw the welcome on a sample paper, with one "Add a feed" control.
- [x] `app/shared/src/commonMain/kotlin/hu/toliver/matutine/MatutineApp.kt` -- Open Sources from that control on Android and Desktop, and Admin on the web.
- [x] Tests for the matrix -- A sample transcript contains the welcome; a real edition's transcript does not; `apply` restores the canonical welcome and keeps `isSample`.

**Acceptance Criteria:**
- Given a fresh install, when the sample front page is shown, then the reader sees "This is a sample. Add a feed to make today's paper." followed by the What to do and Worth knowing copy, and the sample stories are still on the page.
- Given that welcome, when the reader activates "Add a feed", then Settings opens on Sources (Admin on the web).
- Given a sample, when generate succeeds, then the welcome is gone with the sample stamp.
- Given a sample, when generate fails because no feed loads, then the welcome stays with the sample.
- Given the sample open in the typewriter, when the document is shown, then the Welcome block is in the document after `SAMPLE EDITION` and before Briefing, and a save does not carry that block onto a later real edition.
