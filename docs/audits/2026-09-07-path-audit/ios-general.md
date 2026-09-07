# iOS signed-in general path audit

Date: 2026-09-07<br>
Scope: signed-in non-Club paths owned by the iOS app: Home, Library, Search, personal-book detail and reading history, Account, Badges, session-owned loading, and their typed API clients.<br>
Method: source inspection against the current iOS implementation, the active OpenAPI snapshot, `CONTEXT.md`, and the signed-in screen matrix. No production requests or mutations were made.

The current iOS code is the product-behavior authority. The active transport source is [`contracts/current/bookclub-api-v1.openapi.json`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json), currently linked to snapshot `0aecccb83814d320ccd9031ef8013b81ddd888db`. The Club domain is covered separately. Authentication registration, email links, and transport-security review remain outside this report. The pre-existing dirty files were left unchanged: `app-ios/Bookclub/ClubsView.swift`, Android `SessionViewModel.kt`, and Android `ClubBookSearchRequestGateTest.kt`.

## Findings

### P1 — Whole-library loads silently truncate after 1,000 items

`UserBookService.listUserBooks` and `listReadingRecords` promise complete collections, but both call `allPages` with a default `pageLimit` of 10 ([`UserBookService.swift:199-209`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:199)). The loop stops when `page` reaches that limit and returns the collected prefix even when the last response still says `hasNextPage` ([`UserBookService.swift:220-243`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:220)). The contract allows page numbers up to `9007199254740991` and 100 items per page ([OpenAPI:5883-5912](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:5883), [OpenAPI:10488-10538](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:10488)).

Scenario: a reader has 1,001 user books or reading records. Home and Library receive only the first 1,000, while `reload()` treats the partial result as a successful domain load ([`LibraryModels.swift:448-524`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:448)). The missing rows affect counts, filters, progress, and duplicate detection. A malformed response with a permanently true `hasNextPage` is also reported as success after silently dropping data.

Fix: follow `hasNextPage` until completion, with a defensive repeated-page/no-progress guard. If the guard fires, preserve the previous projection and expose the same recoverable load failure instead of returning a successful prefix.

Acceptance: fixtures with 1,001 books and 1,001 records produce 11 requests and all rows; a response that keeps `hasNextPage` true without a valid advancing page produces a recoverable failure; no successful load claims completeness while `hasNextPage` remains true.

### P1 — Saving a page for an unopened book is a two-command operation without durable phase state

`LibraryStore.setPage` first creates a reading record and then posts progress ([`LibraryModels.swift:600-612`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:600)). The service creates a new mutation ID independently for `startReading` and `setPage` ([`UserBookService.swift:295-312`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:295)). The page sheet dismisses after the async closure returns even when its presenter recorded an error ([`UserBookView.swift:787-801`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift:787), [`UserBookView.swift:1001-1009`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift:1001)).

Scenario: the create request commits, then the progress request times out or fails. The server now has a reading record, but the local entry is still unopened because the store applies state only after progress succeeds. Reopening the sheet retries the logical action as a new create, which can create another pass or collide with an existing one, and the desired page is lost from the reader's view.

Fix: retain the returned or replayed reading record immediately and persist the pending phase and its mutation ID until the outcome is known. Retry an ambiguous create with the same ID, then retry progress with its same ID and payload. Reconcile the create replay before issuing another create; apply the returned server representation before any refresh or toast. The finishing transition must follow the same rule when page save is followed by complete.

Acceptance: when create succeeds and progress loses its response, retry sends no second create, reuses the same progress ID and page, and leaves exactly one record at the requested page. When create itself is ambiguous, replaying its ID recovers the record before progress is sent. A new explicit user action receives a new ID.

### P1 — Personal mutation retries generate a fresh ID for the same logical intent

The service creates `UUID()` values inside every personal write, including rating, notes, user-book deletion, reading-record deletion, start, progress, and state transitions ([`UserBookService.swift:249-324`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:249)). Search add does the same inside its task ([`BookSearch.swift:438-450`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:438)). The shared rule requires the caller to retain the mutation ID and reuse the same ID and semantic payload for a connectivity retry ([`CONTEXT.md:340-364`](/Users/lgfrota/Projects/Personal/bookclub-app/CONTEXT.md:340)). The visible retry paths only catch the error and allow another action ([`UserBookView.swift:804-827`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift:804), [`BookSearch.swift:448-450`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:448)).

Scenario: a PATCH, POST, or DELETE commits but the response is lost. The reader sees a failure, then taps again or reopens the book. The app submits a new command rather than an idempotent replay. Creates can be interpreted as a second intent, while transitions and deletes can surface avoidable conflict or not-found errors; either way, the UI cannot distinguish an accepted mutation from a failed one.

Fix: move mutation-ID creation to the intent owner, retain ID plus payload and phase through an ambiguous connectivity failure, and provide a deliberate retry that reuses them. Generate a new ID only for a new tap with changed intent. Apply a successful response before refreshing dependent collections.

Acceptance: a mock that commits a command and then throws a transport error observes exactly one semantic command when the user retries, with identical ID and payload. A new rating, note body, transition, delete, or search add receives a different ID. Retry must not silently repost a destructive command after a confirmed success.

### P1 — Reading-history deletion applies the result to a stale array index

`LibraryStore.deleteReadingRecord` finds and stores an array index before awaiting the DELETE request, then mutates `books[index]` after the await ([`LibraryModels.swift:931-947`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:931)). `LibraryStore.reload()` can replace the joined collection while that request is suspended ([`LibraryModels.swift:448-511`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:448)).

Scenario: delete a historical record while a refresh, insert, or reorder changes `books`. The old index can now identify a different book. After the server confirms deletion, the client removes the target record from the wrong projection and may recompute that other book's current record from its history. The error persists until a later authoritative reload.

Fix: capture the target record ID and user-book ID, then re-find the book by stable identity after the await. If the target is no longer present, do not mutate another entry; let the next reconciliation establish the projection.

Acceptance: gate DELETE, reorder or reload the store, release DELETE, and assert that only the target record disappears. The other book's current record, history, and ordering remain unchanged.

### P1 — A future search source makes the whole result page fail to decode

`BookSearchItem.Source` is a closed raw-value enum with only `google_books` and `manual` ([`BookSearch.swift:79-82`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:79)). Decoding requires that enum for every row ([`BookSearch.swift:178-182`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:178)). A decode failure is caught as a search failure and replaces the visible result set ([`BookSearch.swift:477-493`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:477)). The product contract requires unknown enum values to remain readable and to fail closed for mutations ([screen matrix:34-45](/Users/lgfrota/Projects/Personal/bookclub-app/docs/product/screen-matrix.md:34)).

Scenario: the server adds a provider or catalogue source and one response row contains the new value. The entire page fails even though the other rows are usable. This blocks search during a compatible server rollout and removes the user's existing results.

Fix: preserve the raw value as `Source.unknown(String)`, render the row's readable fields, and make `isAddable` false for unknown sources. Keep the add action disabled or give the same recoverable unsupported-source message without sending a mutation.

Acceptance: a fixture containing a future source decodes alongside known rows, the row remains visible, its add action is unavailable, and known Google/manual behavior is unchanged.

## Request and path coverage

Counts below are per foreground operation and exclude automatic URL-session internals. Shared `LibraryStore` loading is coalesced when multiple views arrive during one load.

| Surface or action | Current request shape | Coverage note |
| --- | --- | --- |
| Signed-in launch | `GET /v1/auth/me`: 1 when a token exists | Session restoration and access-loss behavior were inspected only at the boundary owned by the parent auth/transport review. |
| Home first load | `listUserBooks`: 1–10 pages; `listReadingRecords`: 1–10 pages; `listClubs`: 1 plus the Club summary fan-out; `getBadges`: 1 when the Home badge preview loads | The 10-page cap is finding 1. Club fan-out is recorded for request accounting but its domain review is separate. |
| Library first load or pull-to-refresh | Same three library domains as Home; cached store load can be 0 | Refresh keeps prior rows while requests are in flight; a successful partial personal result is still vulnerable to finding 1. |
| Search | 1 `GET /v1/books/search` for page 1 per submitted query, 1 per requested additional page; 1 `POST /v1/user-books` per add attempt | Page limit is 20 in the iOS client. Search add is included in finding 3. |
| Personal book detail | 0 extra if the store has notes; otherwise 1 `GET /v1/user-books/{id}` | Rating or notes: 1 PATCH. Start on an existing record: 1 transition POST. Delete user book: 1 DELETE. |
| Page save | Existing record: 1 progress POST. Unopened record: 1 create-reading-record POST + 1 progress POST. Finish from page save: an additional complete POST | The two-step and retry behavior is finding 2; mutation-ID ownership is finding 3. |
| Reading history | 1 DELETE per record deletion | The request body includes `clientMutationId`; local application after the await is finding 4. |
| Account | Profile name/image: 1 PATCH; verification or reset request: 1 POST; sign-out: 1 POST; delete account: 1 DELETE | Profile, badges, and local session behavior did not produce an additional independent finding in this scope. |
| Badges | 1 `GET /v1/badges`, coalesced by `BadgesStore` | Read-only; the store retains its catalogue on refresh failure and clears it on session loss. |

## Existing coverage and limits

The existing iOS tests cover basic authenticated DELETE request construction and mutation-ID presence ([`BookclubTests.swift:2100-2135`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:2100)), note-save failure preservation ([`BookclubTests.swift:2281-2310`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:2281)), reading-history and reread state behavior ([`BookclubTests.swift:2054-2098`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:2054)), and search flows in the search test block ([`BookclubTests.swift:1633-1809`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:1633)). I found no coverage for a collection beyond 10 pages, create-success/progress-failure recovery, same-ID connectivity replay, a reload/delete race, or a future `BookSearchItem.Source`.

No tests or production files were added for this audit. The report was checked with `git diff --check`; no live API calls, credentials, tokens, or deployment actions were used.
