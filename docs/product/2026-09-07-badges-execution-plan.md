# Badges execution plan

This plan covers an iOS-first Badges feature followed by Android parity. It is an
execution document only; this change does not implement the feature, alter artwork,
sync a contract, or expose a route. The future implementation is owned by one
`gpt-5.6-luna` worker at `max` reasoning. The worker completes the coupled iOS
implementation, runs its own phase checks, then ports the validated behavior to
Android and sends the final report directly to the user. The user decides whether to
seek any external review and owns the commit. Luna does not commit, stage, push, or
publish.

## Authority and current evidence

Follow `AGENTS.md`, the UI/copy/navigation sections of `CONTEXT.md`, both platform
`AGENTS.md` files, `docs/product/README.md`, and the affected `screen-matrix.md`
rows. Current iOS behavior remains authoritative. The canonical visual contract is
`design-system/design-tokens.json`; `BookclubTheme.swift` and Android
`ui/theme/Theme.kt` are runtime mirrors. The design proposal names
`BookclubAchievementMedallion`, `BookclubAchievementTile`, and
`BookclubAchievementPreview`, but marks them future. The new compact collection
deliberately evolves that proposal within this feature; it does not authorize a
broader Home, Account, or design-system redesign.

## Required skills

The future worker must read the targeted guidance from
`/Users/lgfrota/.agents/skills/design-taste-frontend/SKILL.md`,
`/Users/lgfrota/.agents/skills/imagegen-frontend-mobile/SKILL.md`,
`/Users/lgfrota/.agents/skills/high-end-visual-design/SKILL.md`, and the mandatory
`/Users/lgfrota/Projects/Personal/bookclub-app/.agents/skills/bookclub-design/SKILL.md`.
Use the first three for layout, readability, restraint, depth, motion, and
accessibility judgment only. The image skill is visual guidance: do not invoke
imagegen, create mockups, or generate/replace artwork. The supplied-artwork
restriction overrides its screen-first rules; native Bookclub tokens and platform
conventions remain binding.

The adjacent backend checkout is clean at `0aecccb83814d320ccd9031ef8013b81ddd888db`
and defines `GET /v1/badges` (`getBadges`) in
`../bookclub-api/openapi/v1/openapi.json:4128`. Its authenticated 200 response has
`items` and `families`, with required item fields `id`, `family`, `title`,
`description`, nullable positive `threshold`, and nullable RFC 3339 `earnedAt`; the
family fields are `family`, nullable `current`, `nextThreshold`, and `nextBadgeId`
(`openapi.json:4142-4272`). There is no pagination or award mutation. The app snapshot
at `contracts/bookclub-api-v1.openapi.json` has no badge operation or schema. The
adjacent checkout is only a candidate; it does not prove Staging deployed it.

First identify the deployed/approved revision containing `getBadges`, record its full
revision and deployment status, and sync only that revision using `contracts/README.md`.
The app snapshot is
pinned to backend `953b94682290f0eb510c8f1a1d64cb5bafc79ae0`; inspect the whole
contract diff before syncing. The candidate adds `getBadges`, but also changes the
existing `/v1/auth/email-verification`, `/v1/auth/password-reset/confirm`, and
`/v1/auth/sign-up` path definitions; inspect those field diffs and adapt affected
clients/tests or record why they are unaffected. Do not
move to `main`, `latest`, or an invented ref, and do not fabricate an endpoint path
or schema. If the exact revision is unavailable, keep the route unexposed in
production and build the view against an injected deterministic preview/test
service so layout and accessibility work can proceed. Report the API blocker
precisely; do not add backend code, awarding, polling, push, or notifications to
this feature.

The source catalogue contains 38 immutable 1254² RGBA PNG masters keyed by persisted
IDs in `assets/illustration/badges/README.md:3-63`: seven first events, twelve library
milestones, twelve reading milestones, and seven duration badges. Backend order is
authoritative; filenames are identifiers, not evidence for criteria.

## Product and visual contract

Add a Badges entry inside the existing Account Profile group immediately after its
profile fields, before Security. Preserve all existing Account groups, rows, and
order. Append one Home Badges card after Reading now and Your club; preserve the four
stats and current Home content. Show up to three earned badges ordered by `earnedAt`
descending, then catalogue order, then ID, with View all. A successfully loaded
nonempty catalogue with no earned badges is a zero-earned state and may show up to
three locked previews with explicit copy. A successful response with an empty `items`
catalogue is an honest empty/unavailable collection state and
must not invent 38/default locked items. Loading, failure, and unknown network state
must never be presented as zero earned. Home loading/retry is independent of the
existing Home projection.

Both entry points push the same Badges destination through the shell’s shared
`NavigationStack` path. A Home preview pushes with that badge selected and expanded;
View all and Account push the collection collapsed. Keep the source tab selected,
preserve its back/scroll context, and retain the five tabs in the current order.
Pressing any tab, including the selected tab, still clears the pushed path and returns
to that tab’s root. A badge route is not a sixth tab.

The destination groups returned items in authoritative family/catalogue order and
derives totals from the complete response. It must not permanently hard-code “38”; a
fixture/resource audit must prove every item has an asset or safe placeholder. There
is no search, filter, social economy, leaderboard, claiming action, or award animation.

The collection starts as a compact icon-forward grid. Trial five columns first, with
the canonical 20pt/dp page inset and 8pt/dp grid gap: available widths are 353pt at
393pt (`(353 - 32) / 5 = 64.2`), 320pt at 360pt (`57.6`), and 280pt at 320pt
(`49.6`). The 48pt/dp artwork trial therefore fits each width, while the full iOS
44pt and Android 48dp hit targets remain independent of the painted artwork. Keep
interactive labels at the 14pt/sp `labelBold` minimum. Evaluate 320, 360, 393, and
430 widths, Portuguese long names, and large text before committing tokenized
breakpoints. If five columns make names or state unreadable, use four or three; do
not shrink labels, silently truncate critical information, or force five columns.
At accessibility text, use one or two columns as needed and preserve full names,
state, and criterion in VoiceOver/TalkBack content descriptions.

Tapping a tile inserts exactly one full-width expanded detail card directly below
the selected row. Do not enlarge every tile and do not substitute a modal. A second
tap closes the card; tapping another tile moves the selection and keeps the scroll
anchor stable. The left/leading column contains the full name, earned/locked state,
the API description (“how to acquire”), and only real criterion/progress/date data.
The right/trailing column reuses the existing round medallion presentation at a
moderate candidate size of 112–128pt/dp, exposed as a token. At narrow widths or
large text, copy comes first and artwork follows. Include a clear close action,
selected semantics, focus movement to the expanded detail, and focus return to the
originating tile. Never clip the last row or tab bar, and do not force a full scroll
reset when expansion changes height.

Use Fraunces display/headline roles, Plus Jakarta Sans body/control roles, the cobalt
palette, native SF Symbols, and native Material/vector substitutions.
Resolve all colors, type, spacing, radii, shadows, icon sizes, animation durations,
grid dimensions, and expansion geometry through the canonical token contract and
both theme mirrors. Use the approved `achievements` backdrop only as the optional
static decorative layer governed by the existing 30%/40% fade, title-safe zone,
perceived-opacity, and accessibility-hidden rules. Do not import the web skills’
font/icon/layout defaults, giant whitespace, nested bezels, or novelty patterns;
native Bookclub tokens and platform guidance win.

On expansion, run one bounded full vertical-axis coin turn on the selected medallion,
settling front-facing and readable. The motion must visibly rotate rather than pulse.
Use the existing supplied texture for both faces if a two-face render is needed; do
not create a back illustration. Provide a localized Replay control only if the final
trial shows it is useful, and keep it local to the selected card. Do not use an
endless loop. Respect Reduce Motion and Android animator scale zero by showing the
front-facing final state immediately; stop when the view is offscreen/backgrounded,
and avoid animating Home or every grid tile. Keep locked art grayscale/lowered chroma
at runtime while retaining normal-contrast text and an explicit lock glyph/state;
lowered chroma alone is insufficient.

## Data, localization, and asset seam

After the contract gate, add typed models and a read-only `BadgeService` through the
existing `APIClient`/contract operation. A session-owned `BadgesStore` is injected by
the shell and is the single source for Home and the pushed collection. It must
distinguish initial/loading, successful empty, populated, refreshing, recoverable
failure, and session loss; preserve the last valid snapshot during refresh; cancel
or fence stale account requests; clear selection and data on logout; and coalesce
refreshes on visible/foreground transitions or confirmed relevant actions. There is
no polling or offline award state. A current authenticated response is authoritative.

Preserve API field and award semantics while localizing known title/criterion strings
through `BookclubCopy`. `earnedAt` is the durable first-award time and may be shown
as an earned date; “data” in this feature means badge information and acquisition
criteria, not an invented date. The backend rules in
`../bookclub-api/CONTEXT.md:9-49` and `docs/apps/CONTEXT.md` must be encoded as
display semantics, never reimplemented as a frontend award engine:

- First-event `families.current` is the number of earned first-event badges, not
  progress toward each first-event item.
- Library and reading `current` values are distinct lifetime edition counts.
  Progress for a milestone tile may use the matching family current and that item’s
  threshold only where the server supplies a meaningful monotonic criterion.
- Duration has all progress fields null. Never render a duration ring, countdown,
  or fabricated current value. Preserve the exact ranges: `<1`, `1–<2`, `2–<7`,
  `7–<30`, `>100–≤200`, `>200–≤365`, and `>365` elapsed days; 30–100 earns none.
- Awards are prospective, durable, and server-evaluated. Do not backfill from the
  current LibraryStore, infer qualification from filenames, or claim/award locally.
  Existing UserBook reuse, automatic Club inclusion, repeated completion, historical
  duration records, and post-completion corrections must not be presented as new
  awards. Preserve the backend’s distinct-edition and active-Club-completion rules.

Add stable-ID `BookclubCopy` mappings for all 38 known definitions in English and
Portuguese, preserving the backend criterion meaning and explaining prospective
enrollment/no-backfill gently where product copy needs it. Regenerate
`fixtures/product/copy-catalog.json`; never hand-edit that generated file. Detect and
report newly returned definitions without a localized mapping rather than dropping,
crashing, or silently translating them incorrectly. Unknown IDs retain safe API
title/description and use the existing native placeholder; they must not receive
invented art or criteria.

Extend `assets/scripts/build-app-assets.swift` narrowly so iOS imagesets and Android
`drawable-nodpi` (or the documented equivalent) receive byte-for-byte copies of the
existing masters plus resource metadata. Do not resize, crop, recolor, re-encode,
redraw, replace, or add badge/back-face artwork. Do not run a broad generator that
rewrites unrelated supplied artwork/product assets. Hash every packaged master
against `assets/illustration/badges/*.png` and inspect the diff. Reviewed deterministic
Home/Account/Badges screenshot references are UI test evidence and may be recorded
after visual review; they do not authorize artwork changes.

## Implementation phases and owned files

**Phase 0 — inventory and contract gate.** Inspect the current iOS/Android shell,
Home/Account, transport, tests, themes, copy, fixtures, parity scripts, and asset
output. Record the approved backend revision and response fixture, or the
blocked-production/preview seam; inspect the whole contract diff and confirm all 38
asset IDs without editing them. Exit when this provenance and decision are recorded.

**Phase 1 — contract, resources, and tokens.** Sync only the identified OpenAPI
revision, then add typed transport models/registry. Add compact-grid, expanded-card,
medallion, selection, and bounded-turn tokens to `design-system/design-tokens.json`
and both theme mirrors; update component/platform mappings. Add the narrow resource
loop and deterministic catalogue fixture, then run layout trials before locking
five columns or fallbacks. Exit with synced mirrors, byte-checked resources, and a
chosen responsive rule.

**Phase 2 — iOS behavior first.** In `AppShellView.swift`, add one pushed Badges route
and shared store injection; keep Home and Account additions in `HomeView.swift` and
`AccountTabView.swift`/`ProfileGroup`. Add narrow `BadgesView`, `BadgesStore`,
`BadgeService`, models, components, and fixtures; register every Swift file in the
hand-authored project. Add `BookclubCopy` mappings and regenerate its catalog. Exit
after iOS verifies routes, focus/anchoring, state handling, session fencing, motion,
and the listed fixtures.

**Phase 3 — product artifacts and iOS self-verification.** Update the Home, Account,
and Badges rows in `screen-matrix.md`, behavior/loading scenarios, and baseline docs.
Update `check_product_parity.py:295,442-447`: retain the five-tab/pushed-route guard,
change achievement status/backdrop from future to implemented, and assert the compact
grid/expanded detail. Exit when iOS artifacts and parity checks agree; do not delete
checks to make the audit pass.

**Phase 4 — Android parity.** Port the validated behavior through
`ui/SignedInApp.kt`, Home/Account screens, `SessionViewModel.kt`, product/network
models, and focused Badges files. Keep `Theme.kt` synchronized, record native
substitutions, use 48dp targets and TalkBack semantics, and preserve all state/order/
motion rules. Exit after Android matches the iOS scenarios and retains five tabs;
do not copy SwiftUI structure mechanically.

**Phase 5 — final verification and handoff.** Run affected tests/checks, inspect
resource hashes, `git diff --check`, and all product artifacts, then leave the
worktree uncommitted. Record unavailable simulator/device checks; never claim a skip
passed. Exit with the direct-to-user final report.

## Acceptance and validation

Meaningful fixtures must cover known 38-item ordering, duplicate/unknown/missing
IDs, missing art placeholder, null versus populated family progress, zero earned,
partially earned, all earned, deterministic earned dates, refresh preserving the
previous snapshot, stale-session responses, and logout clearing the store. UI
scenarios must cover both entrances, selected Home preview expansion, collapsed View
all/Account navigation, back behavior and source-tab retention, active-tab reset,
same-tile close, switching selection, first/last row expansion, no clipping, 320/360/
393/430 widths, English/Portuguese long names, light/dark, large text, VoiceOver and
TalkBack. Exercise normal motion, Reduce Motion/animator scale zero, offscreen or
background cancellation, and the bounded replay/final front-facing state.

From the repository root, run `scripts/parity/check-product-parity.sh` and
`git diff --check`. If the OpenAPI snapshot was intentionally synchronized, also run
`scripts/contracts/check-bookclub-api.sh` and inspect its diff. From `app-ios/`, run:

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Staging \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Staging \
  -sdk iphonesimulator \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
```

Use an installed equivalent when that simulator is unavailable and record it. From
`app-android/`, with JDK 17 and SDK 37, run:

```sh
./gradlew lintDebug testDebugUnitTest assembleDebug
./gradlew validateDebugScreenshotTest
```

Run `connectedDebugAndroidTest` only when a connected device/emulator is available.
Record screenshot references only after visual review. Hash the 38 packaged files
against the immutable masters, confirm no supplied artwork/product asset changed,
and confirm no credentials, tokens, signing, release, or push configuration entered
the diff.

The full implementation is done only when an approved, synchronized, usable contract
supports functional production paths on both iOS and Android; Home/Account additions
preserve existing content and order; Badges remains one shared pushed route; all
catalogue items and supplied masters are safely handled; localization, accessibility,
adaptive layout, loading/error/session states, and bounded motion pass; design tokens
and mirrors agree; fixtures and parity checks are updated; and checks pass or are
recorded unavailable. A preview-only seam is partial progress with an API blocker,
never completion. Do not expose a fabricated route or claim production data.

## Ready-to-paste implementation prompt

> Read `docs/product/2026-09-07-badges-execution-plan.md`, its authority files, and
> the Required skills section. Apply all four skills within the artwork restrictions.
> You are the single `gpt-5.6-luna` implementation worker at
> `max` reasoning. Execute the phases in order: verify the exact deployed/approved
> `getBadges` contract before syncing; keep a deterministic preview seam and the
> production route unexposed if that gate is blocked; implement iOS first; run its
> review and checks; then port the validated behavior to Android. Use the canonical
> design tokens and both theme mirrors, preserve five tabs and current Home/Account
> order, package only byte-identical supplied badge masters, and implement the
> compact-grid/one-expanded-card interaction, server-authoritative data semantics,
> stable-ID localization, accessibility, adaptive widths, and bounded vertical-axis
> medallion turn specified here. Do not invent endpoints, criteria, awards, dates,
> assets, back artwork, or notification behavior. Do not delegate recursively. Do
> not stage, commit, push, or modify credentials/release configuration. At each
> phase boundary run the self-check exit criteria; send the final files, evidence,
> checks, and blockers directly to the user. Finish uncommitted so the user can
> decide on any optional external review and commit.
