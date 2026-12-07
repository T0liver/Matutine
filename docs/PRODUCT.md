# Product

<!-- impeccable:product-schema 1 -->

## Platform

adaptive

## Users

- **Tom** is the primary user. Tom reads a personal morning newspaper on the phone, and edits it on the desktop like a page rather than a form. With a server running, Tom also reads and lightly edits it in the browser.
- **Sam** is a KotlinConf 2027 contest judge. Sam has a few minutes, no prior context, no account and no AI key, and must see a finished front page from a fresh clone.
- Non-users: no second person (no sharing, multi-user editing or accounts), no iOS user, no team or newsroom, and no public-internet audience. Server reach is the LAN.

## Product Purpose

Matutine is a personal morning newspaper. One person opens today's front page and sees the shape of the day: a short briefing, stories ranked by the topics they named, today's events, and their tasks. It is a newspaper, not a chat. It is also a Kotlin Multiplatform (Compose) contest entry. Android and Desktop work with no server. A LAN server generates the paper on a clock, and a web client reads and lightly edits that same edition. Success is that the front page finishes even when a feed fails or no model key exists.

## Positioning

Rank follows only the topics the reader named, and the paper keeps no second, hidden idea of what matters. One finished front page per day, readable on phone, desktop and browser, with a desktop typewriter that edits the whole page. It is not a feed reader, a chat assistant or an archive.

## Operating Context

- Morning use, usually after a local notification ("Today's edition is ready.").
- Android is the phone client. Desktop (Linux, Windows, macOS) has a tray and a typewriter editor. The web client is Compose for Web served by the LAN server behind a shared-token gate.
- Inputs are RSS/Atom feeds, ICS and CalDAV calendars, the phone's calendar, and an in-app task list. Briefing text comes from a Gemini key when present, otherwise from an extractive summary.

## Capabilities and Constraints

- Glossary terms are fixed: Edition, Day key, Morning edition, Extra, Front page, Briefing, Story, Rank (lead, secondary, note), Importance, Topic, Interests, Source list, Sample edition, Typewriter, Light edit, Regenerate, Task, Shared token, Chrome. Do not substitute "feed", "issue", "digest" or "article".
- The front page shows only today's morning edition. There is no archive and no control that changes the day.
- Rank is stored by the generator, and clients never re-rank. A layout change does not change rank.
- User edits and task completion survive Regenerate. The morning run only inserts an edition when none exists.
- Light edit exists on web only. The typewriter exists on Desktop only. Android does not edit text.
- Clients talk only to a repository (local or HTTP). Storage, generation and sync follow the architecture spine. A redesign must not change them.
- Visual treatment is open for the current redesign: theme, layout, elevation, cards, depth, logos, thumbnails, avatars, badges and motion. The previous `EXPERIENCE.md` and `DESIGN.md` under `_bmad-output/planning-artifacts/ux-designs/` record the old look and do not bind it. Not yet decided: how rank is shown.

## Brand Commitments

- The name is Matutine.
- The product is a morning newspaper.
- Fixed user-facing lines to keep: `SAMPLE EDITION`, "Summary assembled from headlines.", and the error and empty-state strings written in the PRD journeys. Examples are "Couldn't save. Your text is still here." and "That token doesn't match."

## Evidence on Hand

- Sample edition fixtures are bundled in the app (`app/shared`).
- Existing screens and a UI audit are in `_bmad-output/ui-audit/` (inventory, navigation map, current theme audit, screenshots).
- Bundled fonts: Newsreader, Source Serif 4 and IBM Plex Mono.
- There are no testimonials, customers, benchmarks or published usage numbers. Do not invent any.

## Product Principles

1. It is a newspaper, not a chat or a feed. It has one finished front page per day.
2. The reader's named topics are the only source of importance.
3. The page always completes: with no account, no AI key, or a failed feed.
4. The reader's edits are the reader's. Regeneration never removes them.
5. One product identity across Android, Desktop and web. The platform may change how it is used, but not what it is.

## Accessibility & Inclusion

No product-specific requirement beyond the PRD. Aim for WCAG AA contrast, 48dp touch targets on Android, and keyboard operation on Desktop and web.
