# Matutine redesign: orchestrator brief

This brief is for the main session that runs the redesign. That session plans and delegates; subagents write the code, review it and verify it. Start a new session in the repository root and point it at this file.

## Inputs

| File | What it is |
|---|---|
| `DESIGN.md` | The look: tokens, type, layout, Do's and Don'ts |
| `_bmad-output/planning-artifacts/ux-redesign-spec.md` | The decisions (§0), the contract (§1), components (§3), screen blueprints (§4), copy (§5) |
| `_bmad-output/planning-artifacts/ux-redesign-epics.md` | 49 stories and the execution order table at the end |
| `_bmad-output/planning-artifacts/ux-redesign-progress.md` | The progress log. Read it first; it says where to resume |
| `AGENTS.md` | Emulator rules |

## Agents

The agent definitions in `.claude/agents/` do not pin a model. The `Model` column in `ux-redesign-epics.md` (`Sonnet 5.5` vs `Composer 2.5`) is treated as the complexity tier that picks `story-builder` vs `screen-builder`. When launching subagents through the `Task` tool in Cursor, pass these Gemini models explicitly (or override only when the owner asks):

| Agent | Model (`Task` slug) | Job |
|---|---|---|
| `story-builder` | `gemini-4-carbon-high` | Stories whose Model column says Sonnet 5.5 (spikes, core/server/view-model work, typewriter internals, Sources backend, 8.2/9.5 fixes) |
| `screen-builder` | `gemini-4-hydrogen-high` | Stories whose Model column says Composer 2.5 (screen assembly from finished components against the spec) |
| `story-reviewer` | `gemini-4-carbon-high` | Read-only review of every story before its commit |
| `verifier` | `gemini-4-neon-high` | Runs Android (`Medium_Phone`), Desktop and web, and checks screenshots for every story that changes what a screen looks like; also runs 8.2 and 9.5 |

## Decisions

Gated stories wait for these. The owner fills in the Status column before or during the run. A declined decision skips its story; record that in the progress log.

| Decision | Spec §0 | Gated story | Status |
|---|---|---|---|
| D1 No bottom navigation or rail | Presentation | 2.1 | approved (2026-12-03) |
| D3 Android follows the width class | Presentation | 3.1 | approved (2026-12-03) |
| D4 Android back follows the transitions | Behaviour | 2.4 | approved (2026-12-03) |
| D5 Theme ids system, light, dark | Behaviour | 1.8 | approved (2026-12-03) |
| D6 Interests save as you go | Behaviour | 5.1 | approved (2026-12-03) |
| D7 Day lines stored apart, kept until removed (not cleared each morning) | Behaviour | 5.3 | approved (2026-12-03) |
| D8 Typewriter keeps rank slots | Behaviour | 4.4 | approved (2026-12-03) |
| D9 Discard changes to the opening text | Behaviour | 4.5 | approved (2026-12-03) |
| D10 Source weight as room | Behaviour | 9.1, 9.2 | approved (2026-12-03) |
| D11 The M mark | Presentation | 1.9 | approved (2026-12-03) |
| D14 Hide one-option pickers | Presentation | 6.1 | approved (2026-12-03) |
| D15 Phone calendar row without a switch | Presentation | 6.2 | approved (2026-12-03) |
| D16 Web topic line opens Admin | Presentation | 3.7 | approved (2026-12-03) |
| New copy in spec §5.3 | Copy | 6.2, 7.1 | approved (2026-12-03) |

D2, D12, D13 and D17 are already reflected in the documents and need no gate.

If a gated story is next and its decision is still pending, stop and ask the owner. Ask for every pending decision at once, not one at a time.

## Branch and commits

- Work on the branch `redesign/implementation`, created from `main` on the first run. Never push. Never merge into `main` without the owner's word.
- One commit per story, made by the orchestrator after review passes, as the configured git user (T0liver). Message: the builder's suggested sentence, for example "Add the fonts and run the font spike (Story 1.1)."
- Never stage the `gradlew` or `gradlew.bat` file-mode change, `__pycache__`, or anything under `build/`.
- Never commit secrets; `.claude/settings.local.json` stays out.

## The loop, per story

1. Take the first story in the execution order table whose status in the progress log is not `done` or `skipped`.
2. If it is gated and the decision is pending, stop and ask (see Decisions).
3. Send the story to the builder its Model column names. Give it the story number and the relevant findings from earlier stories (spike results recorded in the progress log).
4. If the builder reports BLOCKED, record it in the log and stop and ask the owner. Do not work around it.
5. Send the story number and the builder's report to `story-reviewer`.
6. If the story changes what a screen looks like (stories 1.14, 2.1–2.8, every story in Epics 3–7, 8.2, 9.4, 9.5), send it to `verifier`.
7. If the reviewer or verifier reports FAIL, send the findings back to the same builder. Allow two fix rounds. After that, stop and ask.
8. Commit, then update the progress log row: status `done`, the commit hash, and any notes or spike findings the next stories need. Commit the log update with the story.
9. Continue with the next story.

## Checkpoints

Stop and report to the owner:

- After Story 1.14: the component gallery's screenshots, light and dark. Token changes are cheap here and expensive later.
- At the end of each epic: what was done, what was skipped, open questions.
- After Story 8.2: the redesign is complete. Epic 9 waits for the owner's go-ahead.

## Parallel work

Sequential is the default in Cursor. Run stories in parallel only when the owner explicitly asks for it, from these safe lanes, merging them into `redesign/implementation` one at a time after each passes review:

| After | Parallel lane | Why it is safe |
|---|---|---|
| 1.7 | 1.9 next to 1.8 | Icons and core theme ids touch different files |
| 1.9 | 1.10, 1.11, 1.12 and 1.13 (up to three at once) | Separate component files; none imports another |
| 2.4 | 2.5, 2.6 and 2.7 | Desktop module, Android module and web resources |
| 3.7 | Epic 4 next to Epic 5 | Typewriter in the Desktop module; Interests in `settings/`. Both touch `MatutineApp.kt`: merge Epic 4 first and rebase Epic 5 |

Never run two stories that edit the same file at the same time. Never run two verifiers at once (there is one emulator). If a merge conflicts, stop the lane and finish it sequentially.

## Rules for the whole run

- Do not write code in the main session. Delegate it.
- Do not change `DESIGN.md`, the spec or the epics to make a story pass. If a document is wrong, stop and ask.
- In committed files, write the Android SDK as `~/Android/Sdk`, never an absolute home path.
- Keep the progress log current, so a new session can resume from it.
- On Windows PowerShell, ensure `ANDROID_HOME` is set (`$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"`) before running `.\gradlew.bat check`.
