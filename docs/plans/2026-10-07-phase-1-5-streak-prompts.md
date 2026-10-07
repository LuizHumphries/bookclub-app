# Phase 1.5 prompts: Home streak (2026-10-07)

Owner scope (2026-10-06): the Home page shows (a) a calendar of readings with a book mark on read days, (b) the streak flame number beside the section header, (c) a calendar border that moves toward fire as the streak grows, (d) streak badges, (e) streak notifications and their settings. Runs after Phase 1 sign-off and before billing (13-20, still frozen).

## Decisions (do not re-litigate)

- **Insertion-date streaks.** The calendar, flame number and tiers use the same canonical rows as the streak: `personal_reading_activity_days` (ADR 0012: streaks use the server insertion date in the User's timezone, never a user-claimed read date, so a backdated entry cannot create or extend a streak). A day with a user-claimed past read date does not appear on the calendar.
- **Streak math stays in the API.** `calculateStreakSummary` in `engagement.policy.ts` is the only implementation. The tier is computed there too, so both apps render what the API says and thresholds live in one place.
- **Owner overrides the old design-system line** ("no flame counters, streak-loss threats", `DESIGN-SYSTEM-PROPOSAL.md` ~192, `interface-system-2026-09-03/README.md` ~81). Flames and tiers are now allowed. Still forbidden: copy or notifications that threaten loss or shame ("you will lose your streak"), confetti loops, coins/points, ranking effects, other people's streaks beside yours. Update both documents in prompt 1.5.5.
- **Notifications are opt-in settings, calm copy.** Daily reminder already exists (`streakReminderEnabled`, `streakReminderLocalHour`). Add only a milestone-notification toggle; no "streak at risk" push.
- Tier thresholds below are a **proposal for the owner to confirm or edit before 1.5.1 starts**: none 0, ember 1-2, flame 3-6, blaze 7-29, inferno 30-99, legend 100+. Streak badge milestones (proposal): 3, 7, 30, 100, 365 days.

## Process rules (apply to every prompt)

- Branch from updated `origin/dev`, push, open the PR with `--base dev`, do not merge. No CI runs (quota): local verification and Codex review are the gate.
- **Time budget** per prompt is stated below. Check `date` at start and before every long step. At the cap stop, clean up devices/servers, report what is done and what is not.
- **Verification is targeted.** Run unit tests for what you touched and only the Maestro flows you added or changed (`MAESTRO_FLOW=...`, `scripts/maestro/select-flows.sh`). Never run the full Maestro regression; one iOS and one Android device, in parallel. Skip ParityGolden (the owner re-records it on CI-equivalent macOS).
- Debug builds target the local API/fixtures, never staging. Do not touch the owner's uncommitted files.
- Use the Sonnet and Luna shared preambles from `docs/plans/2026-09-30-feature-prompts-v2.md` (branch `docs/feature-prompts-v2`) for repository rules, copy catalog regeneration, contract sync and fixtures.
- Hand back: files changed, commands run with outcomes, deviations, open questions.

## Run order

1.5.1 -> 1.5.2 -> (contract sync) -> 1.5.3 and 1.5.4 in parallel -> 1.5.5.

---

## 1.5.1 API reading calendar and streak tier (Luna, bookclub-api, 90 min)

> **Premises to verify.** `personal_reading_activity_days` has one row per User-local date with positive advancement and survives ReadingRecord reset and UserBook deletion (ADR 0005). `GET /v1/reading-stats` returns `currentStreak`, `longestStreak`, `activeDays`. Determine whether activity rows record which UserBook advanced; if they do not, report it: the calendar needs one book per read day.
>
> **Build.** (1) `GET /v1/reading-calendar?from=YYYY-MM-DD&to=YYYY-MM-DD` (max 62-day window, default current month in the User's timezone): `{ days: [{ date, books: [{ bookId, title, coverUrl }] }] }`, only days with activity, at most 3 books per day plus `moreCount`. Books the user has since deleted are omitted from `books` but the day still appears. (2) Add `flameTier` (`none|ember|flame|blaze|inferno|legend`) to the streak summary in `reading-stats`, derived in `engagement.policy.ts` from the confirmed thresholds, as an optional additive field. (3) Tests: tier boundaries, a backdated entry adds no calendar day and no streak (ADR 0012 invariant), timezone edges, window validation, deleted-book day, reset keeps days. (4) OpenAPI diff is additive only; update `docs/` and the engagement module `AGENTS.md`.

## 1.5.2 API streak badges and milestone notifications (Luna, bookclub-api, 90 min)

> **Premises to verify.** Badge catalogue rule (per the owner): every earnable badge is listed including locked ones; unique-while-acquirable badges appear to everyone while acquirable and afterwards only to holders. Badges are active-filtered. Delivery runs through Inngest v4 with Firebase (ADR 0005).
>
> **Build.** (1) Streak badges at the confirmed milestones, awarded from `longestStreak`/`currentStreak` when a progress advancement crosses a milestone, idempotent, never retroactively inflated by backdated dates. (2) `milestoneNotificationEnabled` (default true) in engagement settings via migration and trigger/backfill like the existing settings, exposed on `GET/PATCH /v1/engagement-settings`. (3) On earning a streak badge, send one calm push (no loss language) through the existing delivery path, only when the setting is on and an installation exists; failures never roll back the progress mutation. (4) Tests: award once, no award on backdated entry, setting off sends nothing, catalogue lists locked streak badges, migration backfill. (5) Update `docs/architecture/privacy-data-inventory.md` only if data categories change.

## 1.5.3 iOS Home streak (Sonnet, bookclub-app, 90 min)

> **Contract sync first** from the committed 1.5.1/1.5.2 API SHA (see preamble). **Premises to verify.** `HomeView.swift` has the section header for reading and a stats row that today invents nothing (comment ~839); `engagementSettings` and the streak reminder row exist in `AccountTabView.swift`.
>
> **Build.** (a) A month calendar on Home from `/v1/reading-calendar`: read days carry a small book mark (cover thumbnail when one book, stacked/count when several), today outlined, previous/next month, future days inert. (b) The flame icon and `currentStreak` number beside the section header; hidden when 0 (no empty-state flame, no zero shaming). (c) The calendar border driven by `flameTier` from the API: colour and texture per tier from tokens in `design-tokens.json` mirrored in `BookclubTheme.swift` and Android `Theme.kt`; respect Reduce Motion (no animation required) and dark mode. (d) Streak badges appear in the existing badge surfaces with locked ones visible. (e) Account notification settings: add the milestone toggle beside the existing reminder rows. Copy in `BookclubCopy` EN and PT-BR. Dynamic Type extremes, VoiceOver labels ("7 day streak", per-day "read 2 books"). Fixture routes for the new endpoint; Maestro flow `home.streak-calendar`; update `screen-matrix.md`.

## 1.5.4 Android Home streak parity (Sonnet, bookclub-app, 90 min)

> Same behaviour, tokens and copy as 1.5.3, matching iOS exactly (Compose). Update `OperationId.kt`/`KnownValues` mechanically for the contract, screenshot goldens only for screens you changed (inspect diffs first), flow `home.streak-calendar` shared with iOS. Dialogs and sheets do not expose testTags as resource ids on Android; drive them by visible text as the existing flows do.

## 1.5.5 Docs and scoped validation (Sonnet, both repos, 45 min)

> (1) Update the old design-system lines above, `CONTEXT.md` terms (Flame Tier, Reading Calendar) and an ADR recording tiers, thresholds, insertion-date rule and "no loss language". (2) Scoped validation: run only `home.streak-calendar`, `account` settings flows touched, and the Phase 1 flows that share Home, one device per platform in parallel; write `docs/qa/2026-10-07/phase1-5-validation.md` with exact results and unverified items. Fix nothing silently.

## Open owner inputs

1. Confirm or edit tier thresholds and badge milestones above.
2. Calendar scope: current month with paging (proposed) or rolling 5 weeks.
3. Milestone push wording (PT-BR and EN) approval before 1.5.2 ships to staging.
