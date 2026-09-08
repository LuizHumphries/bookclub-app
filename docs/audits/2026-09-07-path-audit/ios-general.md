# iOS general-path audit — 2026-09-07

Baseline: the audit source baseline is `d9fabc0ad0bf90e1689f6801d1de658e098e945c` (`ajuste`). The current checkout is `0282c5631ef32a1dbfa6197cf2edb3b825e296ab` (`path`); its audit artifact is the only change owned here. The pre-existing search-gating changes in iOS `ClubsView.swift` and the Android session/test files were committed by another task and are not attributed to this audit.

Scope: signed-in, non-club iOS paths owned by Home, Library, Search, Account profile, Badges, and personal-book detail. Auth-only scenarios owned by the separate verification worker are excluded: cold-start silent restore failure, duplicate keyboard submission, copy mismatch, and the historical/current Resend retry case. Club paths are covered by the sibling club audit.

The review used the current iOS implementation as the behavior authority, `contracts/current/bookclub-api-v1.openapi.json` as the transport authority, the relevant product matrix rows, the repository idempotency/offline rules, and a read-only inspection of the sibling backend. No live API requests or `xcodebuild` session were started for this audit.

## Findings

### P2 — Reading-record history silently truncates after 1,000 records

Evidence: [`UserBookService.swift:199-243`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:199) documents a whole-library load, requests `limit=100`, and stops when `page <= pageLimit`; both public methods default `pageLimit` to `10`. If page 10 still returns `hasNextPage`, the method returns the first 1,000 items as a successful result. The active contract permits page numbers up to `9007199254740991`, limits up to 100, and requires the caller to interpret `hasNextPage` ([`contracts/current/bookclub-api-v1.openapi.json:5883-5912`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:5883), [`6172-6190`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:6172), [`10888-10904`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:10888)). `LibraryStore.reload` joins the returned arrays as if they were authoritative ([`LibraryModels.swift:500-510`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:500)).

The sibling backend currently caps a user's UserBooks at 500 ([`user-books.repository.ts:30,114-120`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/user-books/user-books.repository.ts:30)), so the user-book half of this helper is not a current normal-account failure. Reading records have no equivalent count cap; the backend explicitly allows concurrent records for one UserBook ([`reading-records.repository.ts:127-216`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/reading-records/reading-records.repository.ts:127), [`reading-records.endpoint.test.ts:58-75`](/Users/lgfrota/Projects/Personal/bookclub-api/tests/modules/reading-records/reading-records.endpoint.test.ts:58)).

Scenario: a reader accumulates 1,001 or more reading records over repeated passes. Home and Library omit later history without a load error, while the product matrix promises complete chronological history.

Impact: history, counts, and any current-record choice derived from the truncated array can be incomplete. A user cannot distinguish truncation from a complete response.

Fix: follow `hasNextPage` until false, while validating forward progress and retaining a deliberate safety guard. If the guard trips, surface a recoverable load failure and preserve the last valid snapshot; do not return a partial success.

Acceptance: a fixture with 1,001+ reading records produces a complete history; a malformed response that never advances or never clears `hasNextPage` becomes a recoverable failure with no silent truncation; current user-book fixtures remain complete within the backend's 500-item cap.

### P1 — First page save can create an orphaned server reading record

Evidence: [`LibraryModels.swift:600-612`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:600) starts an unopened book with `createReadingRecord`, then posts progress, but publishes only the second response. The service creates a new mutation ID inside each call ([`UserBookService.swift:297-312`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:297)). The API defines these as two separate unsafe commands ([`contracts/current/bookclub-api-v1.openapi.json:9540-9575`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:9540), [`12601-12630`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:12601)).

Scenario: the create request commits, but the progress request fails or loses its response. The server has a reading record, while the local `LibraryBook` still has `record == nil`. Reopening the page sheet repeats create with a new ID. The backend inserts a fresh record for each distinct create intent ([`reading-records.repository.ts:164-202`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/reading-records/reading-records.repository.ts:164)), and its endpoint tests explicitly allow concurrent records for one UserBook ([`reading-records.endpoint.test.ts:58-75`](/Users/lgfrota/Projects/Personal/bookclub-api/tests/modules/reading-records/reading-records.endpoint.test.ts:58)), so the retry can create a second pass before the requested page is applied.

Impact: a normal connectivity interruption can create duplicate history or leave the reader in want-to-read locally.

Fix: make the first-start intent caller-owned. Persist the create mutation ID and install the returned record in the store before posting progress; persist the progress mutation ID until its outcome is known. Retry each command with the same ID and payload, and reconcile the returned record before allowing another create.

Acceptance: when create succeeds and progress fails, the local entry retains the created record; retry sends no second create and eventually applies the requested page. When create is ambiguous, retry reuses its ID. A failed progress retry leaves the current record visible and does not duplicate history.

### P2 — Reading deletion applies its local result through a stale array index

Evidence: [`LibraryModels.swift:931-947`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:931) finds and stores an array index before awaiting `DELETE /v1/reading-records/{id}`, then indexes `books` again after the await. Reloads can replace, reorder, or shorten `books` during that suspension ([`LibraryModels.swift:449-510`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:449)).

Scenario: delete a historical record while a refresh completes. If the refreshed array is shorter, `books[index]` can trap after the server deletion. If the old index now refers to another book, the UUID guard prevents that other book's current record from being replaced, but the target record may remain stale locally until another refresh reconciles it.

Impact: a refresh/delete interleaving can crash the app or leave the deleted history row in the target projection. A wrong-book current-record mutation is not the primary impact because the record-ID comparison guards it.

Fix: after the await, locate the owning entry by `recordID` again, or capture the stable `userBookId` before the request and re-find by that ID. Apply the history removal only when the record identity still matches.

Acceptance: gate the DELETE, complete a reload that removes or reorders rows, then release DELETE; no out-of-bounds access occurs, and the target record is removed if its owning book remains present. A record that disappeared during reconciliation produces no unrelated local mutation.

### P1 — Retryable personal and Search mutations generate a new ID for the same intent

Evidence: every `UserBookService` unsafe method generates `UUID()` inside the transport call: rating and notes ([`UserBookService.swift:249-275`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:249)), user-book and reading deletion ([`277-291`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:277)), start and page ([`297-312`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:297)), and status transitions ([`318-324`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:318)). Search does the same in `add`, while explicitly describing it as a fresh ID per attempt ([`BookSearch.swift:420-450`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:420)).

This conflicts with the repository rule: persist the mutation ID until the outcome is known, reuse it for a connectivity retry, and create a new ID only for a new tap ([`CONTEXT.md:340-364`](/Users/lgfrota/Projects/Personal/bookclub-app/CONTEXT.md:340), [`app-ios/AGENTS.md:91-95`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/AGENTS.md:91)). The contract requires mutation IDs for create, update, delete, progress, and transitions and exposes `IDEMPOTENCY_KEY_REUSED` ([`contracts/current/bookclub-api-v1.openapi.json:6479-6510`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:6479), [`8241-8283`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:8241), [`11995-12016`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/current/bookclub-api-v1.openapi.json:11995)).

Scenario: a command commits at the server and the response is lost. A second tap/retry calls the same semantic operation with a new mutation ID. This is most damaging for `startReading`, reading transitions, progress, and delete; Search add and repeated PATCHes also lose exact replay semantics.

Impact: a committed `startReading` can become a second pass, and a retried progress command can create duplicate progress history before the client reconciles the first result; a transition can return a state error after the first command committed; a delete can return not-found while the local projection still needs reconciliation; and an old notes/rating payload can overwrite a newer server edit. Search add does not duplicate a UserBook: the backend's unique owner/book key returns the existing row. It still lacks exact replay identity, as do the personal-book actions that retain only transient screen state.

Fix: move mutation-ID generation to the intent/coordinator layer, retain the ID and exact payload through success or a classified non-retryable error, and expose a deliberate connectivity retry using the same ID. Keep a new UUID for an explicitly new action.

Acceptance: response-less transport failure followed by retry sends identical JSON and the same ID exactly twice; the server projection contains one logical mutation. A changed payload or new tap receives a new ID. Tests cover Search add, start, page, transition, notes/rating, and both delete operations.

### P2 — Search old requests can overwrite error and first-page loading state for a newer generation

Evidence: `loadMore` captures `query` and checks `submittedTerm` only before appending a successful page; its `catch` writes `errorMessage` without checking `searchGeneration` ([`BookSearch.swift:389-417`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:389)). The first-page `run` success is generation-fenced, but its `catch` writes `submittedTerm`, `results`, and `errorMessage` after checking only task cancellation, and its unconditional `defer { isSearching = false }` is outside the generation check ([`BookSearch.swift:454-493`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:454)). Because the service request can remain suspended after the task is cancelled, these old completions can still run on the main actor.

Scenario: load page 2 for `foo`, change the query to `bar`, and let the old `foo` page-2 request fail after `bar` has results. The old catch publishes the `foo` error over the `bar` screen. Similarly, if an old `foo` first-page request fails after the new `bar` request starts, its catch can restore `foo` as the submitted term, clear the new results, and publish the old error; if it succeeds or fails after `bar` starts, its defer can clear `isSearching` while `bar` is still loading. The existing success guard prevents stale first-page result publication, but not these catch/defer writes.

Impact: a current Search screen can show an error for a previous query, replace the current first-page state after a stale failure, or hide the current first-page loading state. The stale page contents themselves are fenced on successful completion.

Fix: associate error and phase writes with the request generation (or a per-request token) and ignore stale `catch`/`defer` completions just as stale result completions are ignored.

Acceptance: gate old page and first-page requests, submit a replacement query, then release the old success/failure in both orders; the new query's submitted term, results, `isSearching`, and `errorMessage` remain unchanged by the old request, while current-generation errors still remain retryable.

### P2 — Page-save failure dismisses the form and loses the pending target

Evidence: both personal-book and Home presenters swallow save errors into an inline message ([`UserBookView.swift:787-802`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift:787), [`HomeView.swift:476-490`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/HomeView.swift:476)), but `BookPageSheet` receives a `Void` outcome and dismisses after every completion, including failure ([`UserBookView.swift:915-1009`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift:915)). This applies to existing-record page saves, first-start two-step saves, and finish actions.

Scenario: the progress request fails or has an ambiguous transport outcome. The sheet closes, the attempted page/finish choice is discarded, and the presenter shows a generic error behind it. The reader must reopen the sheet and enter the target again; that retry also reaches the fresh-ID problem above.

Impact: every page-save failure requires repeated input and provides no direct retry target. An ambiguous first-start save can compound the orphan-record issue.

Fix: return a save outcome to the sheet and keep it open for recoverable transport failures, preserving the page and finish choice with a Retry action. Dismiss only after confirmed success. If dismissal-on-failure remains the product decision, preserve the target in presenter state and expose a direct retry action there. The matrix currently documents dismissal on failure, so this is also a recovery-contract decision.

Acceptance: a failed existing-record save leaves the entered page in the sheet and allows retry; a failed first-start save preserves the created record/intent; a successful save dismisses exactly once; cancellation still makes no request.

## Hardening

### P3 — A future `BookSearchItem.Source` value would make the entire search page undecodable

Evidence: [`BookSearch.swift:79-82`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:79) declares a closed raw enum, and [`181-182`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:181) decodes it strictly. The product matrix requires unknown enums to preserve their raw value and keep readable content while failing closed for mutations ([`docs/product/screen-matrix.md:34-45`](/Users/lgfrota/Projects/Personal/bookclub-app/docs/product/screen-matrix.md:34)); `ReadingStatus` and `BadgeFamily` already implement that pattern ([`UserBookService.swift:70-85`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:70), [`Badges.swift:4-38`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/Badges.swift:4)).

The active schema currently exposes `google_books` and `manual`, so this is not a current-schema defect. If another source is added, one unknown row would fail the whole Search response instead of preserving known rows and making the unknown row non-addable.

Fix: use an unknown-raw case, preserve the wire value, and keep `isAddable` restricted to `google_books` with a usable external ID.

Acceptance: a fixture containing one future source and one Google row decodes and renders both; the future row has no add action, while the Google row remains addable.

## Path and request coverage

Counts below are successful logical requests per user action; pagination expands collection GETs. Auth restoration, sign-in, sign-out, deletion, verification, and password-reset requests are excluded per scope. Club fan-out is excluded because it belongs to the club audit.

| Path | Requests observed from current iOS code |
| --- | --- |
| Home first load | `listUserBooks`: 1–5 pages for the current 500-item backend cap; `listReadingRecords`: 1–10 pages today because of the client cap; Home and Account/Badges share one session `getBadges` request through `BadgesStore`, then refresh only when explicitly requested. |
| Library first load / refresh | The same two personal collection paginations, launched together by `LibraryStore.reload`; a later retry repeats failed domains. |
| Search | One `searchBooks` request for page 1 per submitted query or cache miss; one additional request per explicit “load more”, with the contract allowing pages 1–5 and limits up to 40. One `createUserBook` POST per add attempt. |
| Personal book detail | Usually no extra book GET after the library projection. One `getUserBook` GET when notes are absent. Rating or notes: one PATCH. Existing-record page save: one progress POST; first save: create-record POST plus progress POST; finishing adds one transition POST. Status actions: one transition POST. Reading-history delete: one DELETE. Removing the user book: one DELETE. |
| Account profile | Name or image change: one authenticated account PATCH; local image persistence occurs only after that succeeds. Other auth-owned operations are excluded. |
| Badges | One authenticated `getBadges` GET for the shared store; concurrent callers coalesce while a request is in flight, and refresh failure preserves the last valid catalogue. |

## Coverage and limits

Existing tests verify Search add serialization and library identity matching ([`BookclubTests.swift:1682-1809`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:1682)), basic reading deletion transport and history behavior ([`2100-2135`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:2100)), note stale-confirmation handling ([`2263-2310`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:2263)), reload-generation fencing ([`2716-2847`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:2716)), and robust unknown badge families/refresh behavior ([`10125-10194`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/BookclubTests/BookclubTests.swift:10125)). The backend also verifies that one UserBook may have concurrent reading records ([`reading-records.endpoint.test.ts:58-75`](/Users/lgfrota/Projects/Personal/bookclub-api/tests/modules/reading-records/reading-records.endpoint.test.ts:58)). They do not cover more than ten reading-record pages, create-success/progress-failure recovery, stale-index deletion after a reload, page-sheet failure recovery, same-ID connectivity retry for general mutations, stale Search loading/error completion, or unknown Search sources.

No production code or test file was edited. Validation for this report was static source/contract/test inspection and repository status inspection. Backend inspection confirms that distinct create mutation IDs can create concurrent personal reading records, so the first-start retry risk is current rather than speculative. The future Search source issue remains hardening until the active contract adds another source.
