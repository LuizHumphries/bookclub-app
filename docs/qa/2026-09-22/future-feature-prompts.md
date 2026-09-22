# Future-feature prompts

These are bounded Luna prompts for later work identified by the current product
and transport audit. They are not a roadmap commitment and do not describe
features that exist today. Each prompt starts with the current evidence and
requires a contract and product decision before implementation.

## Common Luna execution preamble

> Use Luna at `xhigh` reasoning for implementation work. Read the root
> `AGENTS.md`, the task-scoped sections of `CONTEXT.md`, `docs/product/README.md`,
> the relevant iOS source/tests, and the Android parity guidance before editing.
> `contracts/bookclub-api-v1.openapi.json` is the transport authority; historical
> `contracts/snapshots/` files are reference material only. Current iOS is the
> product-behavior authority. Preserve unrelated dirty work and edit only
> files in the selected prompt's scope. Do not add credentials, store keys,
> bearer tokens, receipt payloads, or real account data. Start iOS-first for
> user-visible behavior, regenerate the copy catalog when copy changes, then
> mirror Android. Run focused contract/unit checks and required native
> English/Portuguese spot-checks; report exact checks and unresolved external
> prerequisites. A mock or fixture response is not proof of a production
> backend invariant.

## 1. Paid owner-capacity membership

Current evidence: the API policy defines two Open owned Clubs, two total User
Memberships, five Membership seats per Club, and four available Club Books
(`bookclub-api/src/modules/v1/clubs/clubs.policy.ts:14-22`). The backend context
describes `Pro` as a possible paid extension whose capacity belongs
commercially to the Owner, while the OpenAPI contract and both clients have no
purchase or entitlement operations. The detailed readiness gate is in
[`membership-readiness.md`](membership-readiness.md).

> Proposal phase only: do not implement purchase UI, store adapters, or test
> entitlements until the product, store, and rights gates in
> `membership-readiness.md` are approved. First produce the versioned backend
> contract for store transaction verification, account linking, entitlement and
> capability projection, same-store restore, server-authoritative cross-platform
> access refresh, lifecycle notifications, idempotency, Google acknowledgement
> after verification/grant, and downgrade/ownership rules. Keep the server
> authoritative and preserve current Owner transfer, Invitation, seat,
> Closed-Club, Past-Read, account-deletion, and manage-subscription semantics.
> Then split implementation into a backend contract/state-machine phase, an
> iOS StoreKit phase, and an Android Play Billing phase; Apple Pay is a separate
> rail and must not be substituted for a digital App Store unlock. Add contract,
> account-switch, same-store restore, purchase pending/cancel, network
> ambiguity, duplicate/out-of-order event, renewal/grace/hold/expiry/refund/
> revoke, downgrade, accessibility, and English/Portuguese native tests. Do
> not add client-only entitlements, guessed limits, real billing credentials,
> or a Google Books paid flow before the rights/attribution review passes.

## 2. Owner planning reminders and calendar

Current evidence: authenticated engagement settings and optional push-installation
operations exist in the current product context, while the audit lists owner
planning reminders, calendar, and agenda prompts as later ideas. There is no
calendar or agenda operation in the checked-in OpenAPI contract, and the current
clients do not expose an owner planning surface.

> Before implementing owner planning, decide whether the first version is
> device-local reminders, server-scheduled push, or a combination. Define the
> owner/admin permissions, Club timezone versus reader timezone, recurrence,
> quiet hours, opt-in and notification authorization, edit/delete behavior,
> account switching, Closed-Club behavior, and deletion/retention. Add only
> the required versioned operations and idempotent mutation semantics; do not
> infer a calendar integration from engagement settings. Start iOS-first from
> the current Club and Account navigation, update the copy catalog and product
> scenarios, then mirror Android. Test timezone/DST changes, offline edits,
> duplicate reminders, denied notification permission, sign-out/account
> switch, Club close/reopen, accessibility, and English/Portuguese copy. Keep
> scheduling infrastructure server-side only when the contract and privacy
> review explicitly require it.

## 3. Reading insights and export

Current evidence: the contract exposes a reading-stats operation, but the
current operation accounting records no direct native feature caller for it;
the product already has personal Reading Records, Progress Entries, badges,
Club Activity, and privacy boundaries. There is no current export surface or
export operation.

> Define the reader problem and the minimum metrics before adding an insights
> screen or export. Specify whether metrics are personal-only, how Club data is
> aggregated, which dates/timezones and deleted-account effects apply, and
> whether export is a user-readable file or an API projection. Reconcile the
> existing reading-stats operation with the versioned contract instead of
> creating a parallel endpoint, and add a new export operation only if the
> current response cannot support the approved format. Preserve the separation
> between personal Reading Records, Club Tracking, badges, reactions, and
> restricted content. Implement iOS-first with explicit loading/empty/error
> states, then Android parity. Add deterministic fixtures for rereads,
> historical completions, resets, deleted UserBooks, Club departure,
> restricted content, timezone boundaries, account deletion, large exports,
> cancellation, and localized accessibility labels. Do not expose another
> Member's private notes, ratings, full progress history, or deleted data.

## 4. Club recap

Current evidence: Clubs already have Club Books, Club Readings, Shared Reading
Rounds, polls, Past Reads, outcomes, and member-level visibility. The current
contract and clients do not expose a distinct recap operation or recap screen;
the audit lists a Club recap as a later idea.

> Define what a Club recap is before implementing it: a live projection or an
> immutable event snapshot, its audience, retention, date range, included
> books/rounds/outcomes, and behavior after Membership departure or Club
> deletion. Keep Member visibility and restricted-content rules identical to
> current Club projections; never infer a recap from private UserBook data.
> Add a versioned read operation and only the necessary server snapshot model,
> with pagination and explicit empty/error states. Implement iOS-first from
> the current Club surface, update behavior scenarios and the copy catalog,
> then mirror Android. Test closed and reopened Clubs, unfinished and
> finalized rounds, Past Reads, no members, departed members, blocked members,
> restricted profiles/content, pagination, stale refresh, deletion, and
> English/Portuguese accessibility. Do not call a concatenated activity feed a
> recap without a recorded product decision about its semantics.

## 5. Discovery, chat, and AI safety gate

Current evidence: Clubs are private and undiscoverable, current product policy
has no public directory, chat, or AI feature, and the audit explicitly defers
those ideas until retention, privacy, and moderation behavior are reliable.
The API already has safety reports and operator moderation operations, but that
does not establish a public social feature.

> Treat public discovery, chat, and AI as separate proposals. For the selected
> proposal, first define audience, indexing, block/report/moderation,
> restricted-content handling, deletion, retention, age/safety boundaries,
> abuse rate limits, and whether any model provider receives user content.
> Produce a threat model, privacy review, server-authoritative contract, and
> operator workflow before adding UI. Reuse stable error codes and existing
> safety-report semantics only where the new operation has the same meaning;
> do not broaden private Club projections into public data by default. Build
> the smallest iOS-first vertical slice, then Android parity, with audit-safe
> telemetry, offline/error states, accessibility, and English/Portuguese
> copy. Do not ship public search, chat, or AI-generated content merely because
> a generic list or text endpoint is convenient.

## Execution order and dependencies

The prompts are grouped by dependency, while unrelated work may proceed
independently:

| Group | Prompts | Dependency |
| --- | --- | --- |
| Paid-capacity proposal | 1 | Stop at product, rights, and versioned-contract decisions until owner capacity, payer, lifecycle, and store prerequisites are approved. |
| Independent later features | 2, 3, 4 | These proposals can proceed from their own product/data decisions; none intrinsically requires a subscription. |
| Privacy and moderation gate | 5 | Keep discovery, chat, and AI behind explicit privacy, safety, moderation, and retention decisions. |
| Current Android fix pack | [`luna-prompts.md`](luna-prompts.md#17-preserve-android-club-settings-drafts-across-nested-rules) | Keep this confirmed product fix in the scoped fix pack; it is not a later-feature proposal. |

Prompt 1 is a rights/review and product-contract gate for future billing; it
does not block reminders, insights/export, or Club recap proposals in this
pack. The existing local file
`docs/plans/maestro-luna-implementation-prompt.md` remains the separate future
native-tour plan outside this pack.

## Ordering and stop conditions

Paid membership has the heaviest store and capacity prerequisites, but the
other later features do not intrinsically depend on a subscription. Planning
reminders can follow the existing engagement/push boundary, while
insights/export and Club recap need their data-retention and visibility
decisions before UI work. Discovery, chat, and AI remain last until privacy and
moderation are designed. A prompt stops at the decision/contract stage when
its product owner, rights review, or server capability contract is missing; a
fixture or mock response is not a substitute for that decision.
