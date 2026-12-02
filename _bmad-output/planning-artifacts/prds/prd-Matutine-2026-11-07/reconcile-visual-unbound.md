# Reconciliation: visual-unbound change signal

**Sources read:** `prd.md`, `addendum.md`  
**Signal date/context:** 2026-12-02 — design session owns look; lift agent-era visual bans; preserve behavior; architecture spine unchanged for storage, generation, sync.

---

## 1. What the change signal required

| # | Requirement |
|---|-------------|
| 1 | Look decided in a **new design session**; **do not pin the UI**; **no functionality removed**. |
| 2 | Product **remains a morning newspaper**; **big redesign allowed**. |
| 3 | **Lift bans** on logo, thumbnail, avatars, badge counts, cards, depth, flat page, Newsprint—no **element ban** or **design blocker** for agents. |
| 4 | **Lift rank drawing rules** (type-size-only, no color, no animation); **rank behavior unchanged**; owner leads clear rank treatment; **not a PRD blocker**. |
| 5 | **Keep working behavior**; **leave storage, generation, and sync alone**; explicitly lift Newsprint, flat page, card/depth bans. |

---

## 2. Where the PRD and addendum capture it

### Signal 1 — Design session, unpin UI, no functionality removed

| Capture | Location |
|---------|----------|
| Visual treatment not in requirements contract; design session decides theme, layout, elevation, motion, which elements appear | `prd.md` §0 |
| Leaving look unbound removes no working behavior | `prd.md` §0 |
| Journeys: layout/visual not pinned; `EXPERIENCE.md` / `DESIGN.md` do not constrain | `prd.md` §2.3 (intro), §2.3 UJ-1–UJ-7 paths unchanged |
| FR-4: presentation open; not a PRD requirement | `prd.md` FR-4 |
| Non-goal: pinned visual treatment | `prd.md` §5 (last bullet) |
| Precedence: PRD = what person can do; visual unbound; UX spines record prior presentation only | `addendum.md` § Precedence (item 1, 2026-12-02) |
| Conflict log: no functionality removed | `addendum.md` § Conflict log, Visual treatment row |

### Signal 2 — Newspaper; redesign allowed

| Capture | Location |
|---------|----------|
| “Personal morning newspaper”; look open for redesign | `prd.md` §1 Vision |
| FR-4: morning edition is a newspaper; visual treatment in design session | `prd.md` FR-4 |
| Success metrics: edition reads as newspaper; visual means belong to design session | `prd.md` §7 |
| Conflict log: remains morning newspaper, not a chat | `addendum.md` Visual treatment row |

### Signal 3 — Lift element bans (logo, thumbnail, avatars, badges, cards, depth, flat page, Newsprint)

| Capture | Location |
|---------|----------|
| Does not require or forbid theme, palette, type, elevation, card, logo, thumbnail, avatar, badge, motion | `prd.md` FR-4 consequences |
| Design session decides visual order, columns, chrome (FR-1); editor drawing (FR-15); web edit state (FR-16) | `prd.md` FR-1, FR-15, FR-16 |
| Unbound: theme, layout, elevation, cards, depth, logos, thumbnails, avatars, badges, motion, component choice | `addendum.md` Visual treatment row |
| Retired: Newsprint, flat page, card/depth ban, logo/thumbnail/avatar/badge ban, “UX spines win on what a person sees” | `addendum.md` Visual treatment row (“What lost”) |

### Signal 4 — Lift rank *drawing* rules; keep rank *behavior*

| Capture | Location |
|---------|----------|
| How rank is shown is open | `prd.md` §2.1 JTBD |
| Glossary **Rank**: stored importance; clients do not re-rank; how shown = design session | `prd.md` §3 |
| FR-2: generator ranks from topics; how rank is **drawn** = design session (no type-size/color/motion mandate) | `prd.md` FR-2 |
| Retired: type size only, no color, no rank motion as PRD requirements | `addendum.md` Importance row |
| Owner leads clear rank treatment; rules not PRD blockers | `addendum.md` Importance row (“Why”) |

### Signal 5 — Preserve behavior; storage / generation / sync untouched

| Capture | Location |
|---------|----------|
| Storage, generation, sync follow architecture spine | `prd.md` §0 |
| All functional FRs, journeys, regenerate/edit/task/calendar/sync paths retained | `prd.md` §2.3, §4, §6 |
| Architecture spine authority on storage, identity, sync, who generates | `addendum.md` § Precedence (item 2) |
| Explicit: storage, generation, sync unchanged; working behavior stays | `addendum.md` Visual treatment row |
| Mechanism section unchanged (repository, documents, revisions, `/data`, etc.) | `addendum.md` § Mechanism |

---

## 3. Gaps

### Functional behavior accidentally removed

**No gap.** User journeys, FR-1–FR-22 consequences, MVP scope, and success metrics still describe the same capabilities (sample edition, rank from topics, briefing fallback, tasks, typewriter, regenerate, server path, settings). The unbind edit removes visual mandates, not features.

### Visual rules still pinned

1. **Accessibility and minimum control size** — FR-4 still requires WCAG 2.2 AA for every shipped theme and fixed minimum touch/click targets (48dp Android, 40px desktop/web). These are legitimate NFRs, not the lifted element bans, but they still bound what the design session may ship without follow-up PRD edits.

2. **Structural front-page inventory** — FR-1 / glossary **Front page** still require masthead, briefing, ranked stories, calendar, tasks, and fixed section labels `"Briefing"`, `"Calendar"`, `"Tasks"`. That is intentional newspaper structure, not Newsprint/cards/depth; a maximal “zero layout pin” reading might still treat section labels as chrome locks.

3. **Exact product copy strings** — FR-4 and journeys pin strings such as `SAMPLE EDITION`, empty states, and error lines. Not visual element bans; unchanged by the signal.

4. **No residual PRD mandate** for Newsprint, flat-only layout, forbidden cards/depth, or forbidden logo/thumbnail/avatar/badge — confirmed absent from `prd.md` requirements text.

### Storage / generation / sync text

**No gap relative to the signal.** `prd.md` §0 and `addendum.md` precedence still place the architecture spine on storage, generation, and sync; the addendum states they are unchanged.

1. **Pre-existing product–spine tension (not introduced by unbind)** — FR-14 / addendum *Edits vs regenerate* still document PRD requirements (edits survive regenerate) ahead of spine “replace body” wording, with Open Question 1 open. That is functional sync semantics, not a visual-unbind regression; spine text was not rewritten in this update (consistent with signal item 5).

### UX spine authority (process)

5. **Functional assumptions still cite UX spines** — FR-14 and §9 assumptions index still say UX spines require edit-survival on regenerate, while visual authority from those spines was explicitly lifted. Implementers or design agents may still open `DESIGN.md` for non-visual work and re-encounter old presentation rules unless process treats spines as historical for look only.

---

## 4. Reconciliation verdict

The updated `prd.md` and `addendum.md` **substantively satisfy** all five signal items: visual treatment is delegated to a design session, element bans and rank drawing mandates are lifted in requirements text, newspaper identity and behavior are preserved, and architecture spine authority for storage, generation, and sync is reaffirmed.

Remaining items are **narrow**: accessibility/touch NFRs, structural/content copy pins, enduring regenerate/spine documentation tension, and mixed UX-spine citations for behavior vs look.