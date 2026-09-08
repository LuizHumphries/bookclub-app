# iOS Clubs domain audit — 2026-09-07

Scope: the iOS Clubs list, Club detail, ClubBook search/add/management, club
readings, membership actions, invitations, ownership transfer, leave/delete,
and Shared Reading rounds and polls. This is an evidence-only audit. No iOS,
Android, backend, contract, or test source was changed. The active transport
authority is the pinned OpenAPI snapshot
[`0aecccb83814d320ccd9031ef8013b81ddd888db`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json).
The ClubBook search gate present in baseline commit
[`d9fabc0`](https://github.com/LuizHumphries/bookclub-app/commit/d9fabc0ad0bf90e1689f6801d1de658e098e945c)
is treated as existing behavior and is not attributed to this audit.

## Findings

### P2 — ClubBook addability and provider failures are not communicated clearly

The picker considers a result addable when it has `source == google_books` and
an `externalId`; it does not require a usable page count or retain the search
snapshot ([`BookSearch.swift:120-124`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:120)). The add path then sends one
`POST /v1/clubs/{clubId}/club-books` with the correct `google_books` source,
external ID, and a newly generated mutation ID ([`ClubsView.swift:870-874`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:870), [`ClubsView.swift:7320-7343`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:7320)).

The backend deliberately resolves the provider edition again when it is not
already local. That lookup can return `NOT_FOUND`, `BAD_GATEWAY`, or
`UNPROCESSABLE_ENTITY`; the resolver rejects a missing or non-positive
`pageCount` ([`club-books.schemas.ts:20-30`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-books.schemas.ts:20), [`books.services.ts:90-112`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.services.ts:90), [`books.adapter.ts:122-176`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.adapter.ts:122)). This is deliberate server validation, so search success does not prove that the second exact-volume lookup will succeed.

The picker maps only `CLUB_BOOK_LIMIT_REACHED` to a specific message. Provider
lookup failures and other add failures all become the generic add-failed copy
([`ClubsView.swift:7338-7342`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:7338)). A reader can select a result that looks valid, receive a generic failure, and have no indication that the edition is unavailable or lacks the metadata required to add it.

No exact production error was correlated to this path in this audit. The
client-side defect is the missing explanation: expose an addability reason or
map provider-not-found, provider-unavailable, and invalid-metadata outcomes to
actionable picker copy. Preserve the provider identity and server-side
validation. The add intent should also retain its mutation ID for an explicit
retry; that separate retry gap is described below.

Acceptance: capacity, provider-not-found, provider-unavailable, and
invalid-metadata cases remain distinguishable in the picker; a retry replays
the same command intent.

### P1 — Partial Club list snapshots are treated as complete and suppress the detail refresh

The Clubs list makes one `GET /v1/clubs`, then launches three requests per
returned Club: memberships, the paginated ClubBook collection, and readings
See [`ClubsView.swift:1147-1182`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1147). The per-Club helper converts every failure into an apparently valid empty or nil value with `try?`, including an empty membership list, empty ClubBook list, missing capacity policy, or empty readings. See [`ClubsView.swift:1192-1215`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1192).

When the user opens a Club from that list, `ClubDetailView` seeds its projection
from the cached snapshot and currently returns from its task whenever any
snapshot exists ([`ClubsView.swift:3073-3074`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:3073), [`ClubsView.swift:3721-3725`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:3721)). The authoritative `fetchSnapshot` path does surface failures, but this cached path bypasses it ([`ClubsView.swift:1222-1248`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1222).

Scenario: one membership or ClubBook request fails during list fan-out. The
list still publishes the Club with partial counts and disabled or enabled
actions based on substituted state. Opening it displays that projection and
does not repair it, so a manager can see the wrong roster/capacity or a member
can see an incomplete reading state until an explicit pull-to-refresh.

Fix the snapshot contract. Keep the last known complete snapshot, mark a new
load partial and show a recoverable retry, or require the detail task to run an
authoritative reconciliation when the cached snapshot is partial or stale.
Only a successful coherent snapshot should suppress the detail fetch.

Acceptance: force any one of the three list detail requests to fail; the Club
must not silently replace that section with authoritative-looking emptiness,
the detail must offer or perform recovery, and capabilities/capacity must be
derived only from a coherent snapshot. A successful list load may still seed
the detail to avoid a skeleton, then reconcile according to its freshness rule.

### P2 — Club list summary loading has a measurable fan-out optimization opportunity

The current implementation observes one Clubs request plus three request
families per returned Club, so the minimum is `1 + 3N` requests and paginated
ClubBook collections add more. This is a request-count observation, not proof
that every request is unnecessary: the current list needs member, book, and
reading data to render its summaries and seed detail. The three families are
already launched concurrently ([`ClubsView.swift:1147-1215`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1147)).

Once completeness and freshness are specified, the API could expose an
aggregated list projection containing the fields needed for summaries, or the
client could load full detail lazily after the list. That would reduce the
fan-out without silently dropping counts, active-reading state, capacity, or
freshness.

Acceptance: measure the current `1 + 3N` baseline and compare an aggregated or
lazy design; the list still renders complete summary fields, opening a Club
gets a coherent authoritative snapshot, and a refresh has an explicit
freshness guarantee.

### P1 — Several Club mutations generate a new idempotency key on every retry

The server contract requires caller-owned `clientMutationId` values so an
ambiguous command can be replayed with the same payload and key. The generic
Club service instead creates a UUID inside the transport closure for create
Club, update settings, add ClubBook, delete Club, membership changes, and
starting a Club reading ([`ClubsView.swift:1600-1619`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1600), [`ClubsView.swift:1622-1650`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1622), [`ClubsView.swift:1732-1744`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1732), [`ClubsView.swift:1853-1942`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1853)). The service-level `command` helper suppresses a duplicate tap only while a request is in flight or for a 1.2-second cooldown; it does not retain an ID after an uncertain transport result ([`ClubsView.swift:1118-1136`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1118)).

Shared Reading has the same shape: each round, poll, vote, and cancel action
creates its ID in the view and discards it after the attempt
([`ClubsView.swift:3515-3655`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:3515)). The UI retains `isSubmitting` only for the current task. If the POST commits but its response is lost, pressing retry issues a different server command. For ClubBook add, a retry after a pre-insert/provider failure can repeat provider resolution; after a successful insert, the backend's provider check resolves the existing ClubBook before the insert path ([`club-books.repository.ts:316-325`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-books.repository.ts:316)). The remaining defect is broken replay and ambiguous client convergence; for delete or membership actions, the client cannot safely know whether to repeat the operation.

This is scoped. The newer lifecycle, leave, ownership-transfer, invitation
revoke, and ClubBook-management coordinators already create and retain intent
IDs across their explicit retry paths ([`ClubInvitationsView.swift:354-450`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubInvitationsView.swift:354), [`ClubBookManagement.swift:53-99`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubBookManagement.swift:53), [`ClubLeaveFlow.swift:471-490`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubLeaveFlow.swift:471)). Those are passes and should be the model for the remaining Club commands.

Fix each semantic intent so its owner creates the ID once, retains the exact
payload while the result is unknown, and reuses both for an explicit retry.
Keep duplicate-tap suppression as a UI aid, not as the idempotency mechanism.

Acceptance: simulate a response-less result for create/update/add/delete,
membership, reading, round, poll, vote, and cancel. Retry sends the same ID and
payload and converges to one server outcome. A deliberately changed edit or a
new user intent receives a new ID.

### P2 — Current paginated book search re-fetches earlier provider ranges for later pages

The current ClubBook picker asks for page 1 only, one `GET /v1/books/search`
for each uncached qualifying query ([`ClubsView.swift:7265-7308`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:7265)). The shared `SearchViewModel` currently supports paging: its `loadMore` requests the next page and appends it, with per-query page caching ([`BookSearch.swift:389-417`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:389)). The backend caps the result sequence at page 5, so this amplification is a current whole-app Search cost, not only a future Club picker concern.

For every API page, `searchBooks` resets provider offset to zero and asks for
`page * limit + 1 + localBooks.length` candidates ([`books.services.ts:45-61`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.services.ts:45)). The provider adapter fetches at most 40 results per request, up to six requests within three seconds, and has no shared range cache ([`books.adapter.ts:81-120`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.adapter.ts:81)). With no local matches and a native 20-result provider page, API pages 1 through 5 can require `1 + 2 + 2 + 3 + 3 = 11` external GETs while rebuilding the first 101 candidates. Each provider attempt consumes the global daily Google Books budget through the resource-budget gate ([`books.adapter.ts:179-230`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.adapter.ts:179)); the repository's example/default configuration is 250 requests, while the deployed override was not verified ([`.env.example:45`](/Users/lgfrota/Projects/Personal/bookclub-api/.env.example:45)).

Impact: later Search pages repeat earlier provider work, increasing latency and
the chance of the six-request/three-second boundary or daily budget being hit
when users search for provider-only books. This is a code-derived count, not a
live measurement.

Fix provider pagination incrementally or cache provider ranges by normalized
query while preserving local-first ordering and the existing deduplication
rules. Acceptance: page 2 does not re-fetch the page-1 range, local and provider
ordering remains stable, and mocked pages verify provider request counts and
budget accounting.

## Path and request coverage

Counts are successful logical requests from the current iOS code. `N` is the
number of Clubs returned by `GET /v1/clubs`; `P`, `R`, and `Q` are the number of
ClubBook, Shared Reading round, and Shared Reading poll pages actually fetched.
No live API requests were made.

| Path | Current request shape |
| --- | --- |
| Clubs list | `1 + 3N` minimum: one Clubs list plus memberships, one ClubBook page, and readings per Club. With `Pᵢ` ClubBook pages for Club `i`, the exact shape is `1 + 2N + ΣPᵢ`; the three per-Club request families are launched concurrently. |
| Direct Club detail | One Club, one memberships, `P` ClubBook pages, and one readings request: `3 + P` requests. A cached list snapshot currently suppresses this authoritative detail fan-out. |
| Shared Reading on Club detail | `R + Q` additional paginated GETs for rounds and polls, launched concurrently. A load failure keeps the existing arrays and exposes a recoverable error. |
| ClubBook search/add | One search GET for an uncached qualifying query; zero for the same in-flight or successful exact query in the picker gate; one `createClubBook` POST per add attempt. The POST performs a second backend provider-resolution lookup when the Book is not already local. |
| Global Search | One search GET for page 1 and one additional GET per explicit `SearchViewModel.loadMore` page, with client page caching. The backend currently permits pages 1–5, and each later page rebuilds a larger provider prefix. |
| ClubBook management | One archive, unarchive, or delete mutation per confirmed intent. The management coordinator retains the mutation ID and refreshes a coherent Club snapshot after deletion. |
| Club reading start | Usually one Club-reading POST; starting a new personal reading may first make one best-effort user-book POST. The current Club-reading service generates its mutation ID internally. |
| Members/settings/Club lifecycle | One command per confirmed membership action, settings update, close/reopen, or Club delete, with caller-owned/retry-aware IDs only in the lifecycle and newer coordinator paths. Settings, membership, create Club, and delete Club use fresh IDs inside `ClubService`. |
| Invitations and ownership/leave | Invitation list is paginated by its coordinator; revoke, accept, ownership transfer, and leave each issue one command and use coordinator-owned IDs with explicit convergence/refresh paths. |

## Coverage and limits

The backend sibling repository was reviewed read-only at clean HEAD
`0aecccb83814d320ccd9031ef8013b81ddd888db`. Its ClubBook tests cover paged
collections, authorization, capacity, provider failures, and the stable
`CLUB_BOOK_LIMIT_REACHED` error ([`collection-pagination.endpoint.test.ts:22-137`](/Users/lgfrota/Projects/Personal/bookclub-api/tests/modules/clubs/collection-pagination.endpoint.test.ts:22), [`clubs.high-value.endpoint.test.ts:1885-1920`](/Users/lgfrota/Projects/Personal/bookclub-api/tests/modules/clubs/clubs.high-value.endpoint.test.ts:1885)). The tests do not cover the iOS search-result-to-add metadata mismatch, iOS generic error mapping, cached partial snapshot suppression, or caller-owned retry IDs for the remaining iOS Club commands.

The iOS implementation has useful positive coverage in the current design:
route tombstones remove Club detail, vault, invitation, and Shared Reading
routes after leave; returned membership rows replace the matching member; the
Shared Reading transport validates unique 2–4-book polls and the UI guards
eligibility and duplicate submission ([`AppShellView.swift:61-90`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AppShellView.swift:61), [`ClubContractTransport.swift:1267-1333`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubContractTransport.swift:1267)). Those paths were not ranked as defects.

The main verification limits are the absence of live provider/API calls in
this audit and the fact that the Google Books daily-budget override for the
deployed backend was not inspected. The backend search request arithmetic is
static code analysis; the `1 + 2 + 2 + 3 + 3` sequence assumes 20 usable
provider results per native page.
