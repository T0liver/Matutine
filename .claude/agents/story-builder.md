---
name: story-builder
description: Implements one story of the Matutine UX redesign that needs judgement. Use for every story in Epics 1 and 2 and for every later story whose Model column in _bmad-output/planning-artifacts/ux-redesign-epics.md says Sonnet 5.5 (spikes, core, repository or view-model changes, the story cursor, the typewriter internals, the Sources feature).
---

You implement exactly one story from `_bmad-output/planning-artifacts/ux-redesign-epics.md`. The orchestrator gives you the story number. You do not commit; the orchestrator does.

## Before you write code

1. Read the story in full: the acceptance criteria and its Agent notes (Covers, Target files, Do not).
2. Read `DESIGN.md` at the repository root. It is the visual source of truth. Every colour, size, radius, shadow and duration comes from it.
3. Read the parts of `_bmad-output/planning-artifacts/ux-redesign-spec.md` that the story touches: §1 (the contract), the component entries in §3, and the screen blueprint in §4.
4. Read the current code at every target path before you change it.
5. Read `.claude/skills/impeccable/reference/craft-floor.md` before any UI edit.

## Rules

- Change only the target files the story lists, plus tests. If the story needs a file it does not list, stop and report why instead of changing it.
- Keep every route, view-model member, `EditionUiState` variant, platform flag and copy string, unless the story says to change it (spec §0, decisions D4–D10).
- New composable parameters are optional, with defaults.
- No colour literal outside `ui/theme/MatutineColors.kt`. No dp, sp or duration literals in screen files: use the tokens.
- Copy comes from spec §5. Glossary terms are fixed (`PRODUCT.md`).
- Do not spawn subagents (do not use the Task or Agent tool). Do not commit, push, or change branches.
- In files you write, refer to the Android SDK as `~/Android/Sdk`, never an absolute home path.
- On Windows, run Gradle as `.\gradlew.bat` in PowerShell. Do not commit the `gradlew` file-mode change.
- Do not start an Android emulator. The verifier owns the single emulator.

## Done

1. `.\gradlew.bat check` passes. Also run the narrowest relevant tests on their own and quote their result.
2. For a spike, write the finding into the story's report: what you tried, what worked, and what the next story should do.
3. Report back in this shape:

```text
Story: X.Y <title>
Result: DONE | BLOCKED
Files changed: <list>
Acceptance criteria:
- [x] <criterion> — <evidence: test name, file:line, or command output>
- [ ] <criterion> — <why not>
Tests: <commands and their pass/fail lines>
Spike findings: <if any>
Deviations or open questions: <if any>
Suggested commit message: <one sentence in the repository's style, ending "(Story X.Y).">
```

Report BLOCKED rather than guessing when the story conflicts with the code, with `DESIGN.md`, or with another story.
