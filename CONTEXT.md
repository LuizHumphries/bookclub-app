# Bookclub Apps

This document records current client context for the Bookclub application repository.
Use the task map below to find relevant product, transport, and platform constraints.
The versioned OpenAPI contract remains authoritative for transport.

## Task-scoped reading

Read only the sections and authoritative files that the task touches, then
follow the nested platform guidance. Use these routes as a starting point:

- UI, copy, navigation, or product behavior: `Sources of truth`, the relevant
  domain/API section, `docs/product/README.md`, the affected
  `docs/product/screen-matrix.md` rows, current iOS implementation and tests,
  then Android parity files when porting the outcome.
- API or transport: `Sources of truth`, `Contract integration rules`, the
  affected `API surface` subsection, `Authentication and secrets` when auth is
  involved, the OpenAPI snapshot, and the platform transport files.
- Authentication, persistence, or mutation state: `Authentication and secrets`,
  `Idempotency, retry, and mutation state`, `Client state and offline boundary`,
  and the affected platform files.
- PageReaction or reactions product/transport work: `PageReaction and reactions`,
  `API surface > Page reactions`, `docs/product/screen-matrix.md` rows
  `book.personal`, `club.vault`, and `book.reactions`, the current iOS reactions
  views/services and tests, then the Android parity files.
- Release or signing: `Backend environments`, `Authentication app links`,
  `Decisions still required`, and the platform release guidance.

The full document remains useful for cross-cutting changes and initial repository
orientation; it is not a prerequisite for every task.

## Mission

Build first-class clients for the same Bookclub product. The current bootstrap
scope is the two native applications:

- `app-ios/`: Swift and SwiftUI;
- `app-android/`: Kotlin and Jetpack Compose.

A future `app-web/` will live in the same repository when its implementation
begins. The applications share product language, API contracts, acceptance
criteria, and test fixtures. They do not share runtime UI or domain source code
by default. Their corresponding feature files, components, types, responsibilities,
props and variants, folder slots, testTags, copy keys, observable behavior, layout,
order, and state must match. The current iOS implementation is authoritative; do not
weaken or simplify iOS to fit an Android port. Allow only differences required by
SwiftUI, Kotlin, Compose, or the platform stack, and document each in the feature's
parity manifest.

The first release supports the implemented backend MVP: authentication,
personal libraries, reading records and progress, private clubs, club books,
invitations, memberships, member-level club readings, safety reports, and
restricted-content projections.

## Sources of truth

Use these sources in descending order when they disagree:

1. The OpenAPI snapshot committed to the application repository at
   `contracts/bookclub-api-v1.openapi.json` is the exact transport contract for
   that application revision.
2. The checked-in upstream contract at
   [`openapi/v1/openapi.json`](https://github.com/LuizHumphries/bookclub-api/blob/main/openapi/v1/openapi.json)
   is the next contract available for synchronization.
3. The backend's canonical
   [`CONTEXT.md`](https://github.com/LuizHumphries/bookclub-api/blob/main/CONTEXT.md)
   defines domain language and invariants.
4. The backend's
   [`docs/`](https://github.com/LuizHumphries/bookclub-api/tree/main/docs)
   directory records implemented architecture and accepted decisions.
5. This document explains client consequences and bootstrap sequencing.

For client product behavior, the current views under `app-ios/Bookclub/` are authoritative.
`docs/product/`, `fixtures/product/`, and Android mirror that implementation. For cross-platform
visual values and component contracts, the approved
[`design-system/design-tokens.json`](design-system/design-tokens.json) is the single source of
truth; `BookclubTheme.swift` and Android `Theme.kt` are runtime mirrors, while the surrounding
design-system docs explain the contract. When a behavior artifact differs from current iOS,
bring the artifact into parity; do not change iOS merely to satisfy stale documentation. A
deliberate visual-token change updates the JSON and both platform mirrors together. OpenAPI remains
authoritative for what the clients may send and receive.

The backend repository is
[`LuizHumphries/bookclub-api`](https://github.com/LuizHumphries/bookclub-api).
When the API contract changes, synchronize the OpenAPI snapshot first, inspect
its diff, update every affected client or record why one is unaffected, and
land the contract and client adaptations together.


For this app revision, the snapshot is a surgical Past Reads, personal
import-review and community-notes pagination extension based on backend commit
`896645feb407821f97015ebb0ea4c113df000cfc` (snapshot SHA-256
`bf4ae7ae4db928e8f716d1dd3400bc7a66730bdc087bdf037767c6b09f11ae37`). Its
source is the committed backend artifact at
`/Users/lgfrota/Projects/Personal/bookclub-api/openapi/v1/openapi.json`; it
preserves the existing PageReaction and local authentication extensions,
synchronizes the Past Reads operations, ClubBook projections, imported-reading
fields and affected error catalog, and adds the community notes page `total`.
Unrelated backend additions remain out of this client snapshot.
See `contracts/README.md` for the complete provenance record and offline check.

Do not generate client code from the protected runtime documentation endpoint.
The application repository consumes the checked-in upstream artifact. The runtime
documentation password is operational infrastructure and never belongs in a
client app, build setting, test fixture, or CI secret.

## Recommended repository

Use one repository named `bookclub-app`:

```text
bookclub-app/
├── AGENTS.md
├── CONTEXT.md
├── README.md
├── contracts/
│   └── bookclub-api-v1.openapi.json
├── docs/
│   ├── decisions/
│   └── product/
├── fixtures/
│   └── api/
├── app-ios/
│   ├── AGENTS.md
│   └── ... Xcode project and Swift sources
├── app-android/
│   ├── AGENTS.md
│   └── ... Gradle project and Kotlin sources
└── app-web/                         # added when web implementation begins
    ├── AGENTS.md
    └── ... web project and sources
```

Keep platform build systems rooted in their application folders. A normal iOS
change should not require Gradle, and a normal Android change should not require
Xcode. A normal web change should not require either native toolchain. Root
automation may coordinate contract synchronization, fixture checks, and the
independent application checks.

Use shared JSON fixtures only for real cross-application contracts. Add shared
runtime code only when at least two current consumers can use the same artifact
without introducing a bridging architecture or toolchain.

### Codex discovery contract

The root `AGENTS.md` should keep this discovery behavior:

```md
# Bookclub Apps

Before changing product behavior, API integration, authentication, persistence,
or navigation, read the relevant sections of `CONTEXT.md`, the affected source
files, and the relevant platform's `AGENTS.md`. Use `CONTEXT.md`'s task-scoped
reading map to choose sections.

The versioned OpenAPI file in `contracts/` is the transport source of truth.
The current iOS implementation in `app-ios/Bookclub/` is the product source of
truth for user-visible behavior, layout, copy, navigation, and state handling.
Documentation and Android mirror iOS. The approved
`design-system/design-tokens.json` is the cross-platform visual-token and
component contract; platform theme files mirror it. Keep platform build and
test commands inside their respective app directories. Never commit
credentials, bearer tokens, invitation tokens, authentication-link tokens, FCM
registration tokens, or Firebase service-account material.
```

Add platform-specific commands and conventions to each nested `AGENTS.md` after
the projects exist. Keep changing tool versions, file layouts, and build commands
there instead of caching them in this product document.

## Backend environments

| Environment | API origin | Purpose |
|---|---|---|
| Local iOS Simulator | `http://localhost:3000` | Local backend development |
| Local Android emulator | `http://10.0.2.2:3000` | Android emulator access to the host |
| Local physical device | Developer machine's reachable LAN origin | Device-only development |
| Staging | `https://bookclub-api-staging.vercel.app` | Shared integration and manual QA |
| Production | Not published yet | Define before release |

All application routes are under `/v1`. Release builds use HTTPS. Any iOS App
Transport Security or Android cleartext exception needed for local HTTP belongs
only in a debug configuration. Keep the base URL environment-configurable and
non-secret; never scatter literal origins through feature code.

The API accepts and returns JSON except for intentionally empty success bodies.
Domain resource identifiers are UUID strings. Better Auth user identifiers are
opaque strings and must not be parsed as UUIDs. Timestamps are ISO 8601/RFC 3339
strings; send UTC values with a `Z` suffix. A Book's `publishedDate` is provider
metadata of up to ten characters, not a guaranteed full date.

## Contract integration rules

Create one transport boundary per application. Feature code calls typed API
operations and does not assemble URLs, authorization headers, or JSON directly.
Whether types are generated or handwritten is a bootstrap decision, but every
request and response must remain traceable to an OpenAPI operation ID.

Run a small generation spike before committing to a generator. The current
OpenAPI document contains many inline schemas, so evaluate the readability of
its Swift and Kotlin output. If either platform uses handwritten models, add
decoding tests against shared response fixtures and review every OpenAPI diff.

Transport behavior must cover these cases:

- send `Accept: application/json`;
- send `Content-Type: application/json` whenever a JSON body is present;
- accept `200`, `201`, `202`, and `204` according to the operation contract;
- decode no body for `202` or `204` operations documented as empty;
- support JSON request bodies on `DELETE` operations;
- decode the standard error envelope before using HTTP status as a fallback;
- retry only according to the idempotency and connectivity rules below;
- treat JSON enum raw values as case-sensitive contract values;
- preserve unknown server error codes as an `unknown` client case instead of
  failing error decoding;
- honor a documented `Retry-After` response header for rate-limited resend
  requests, using the existing safe cooldown fallback only when the header is absent;
- never branch on a human-readable error `message`.
- keep PageReaction content as a lossless tagged union: request media uses a
  base64 data URL and response media uses its managed `mediaUrl`, MIME type,
  byte size, alt text, and optional caption;
- send PageReaction media only through the authenticated, operation-bound binary
  GET helper, validating its relative route, supported MIME type, 1 MB body
  bound, and the session again after the body is read;
- follow every PageReaction list page, reject page echo/duplicate/non-progressing
  responses, and use the exact operation success statuses from OpenAPI.

The shared API error shape is:

```json
{
  "code": "UNAUTHORIZED",
  "message": "Authentication is required."
}
```

`code` is stable behavior input. `message` is safe display or diagnostic text,
but product copy may replace it. The published codes are:

```text
BAD_GATEWAY
BAD_REQUEST
CLUB_BOOK_IN_USE
CLUB_BOOK_LIMIT_REACHED
CLUB_BOOK_NOT_AVAILABLE
CLUB_BOOK_NOT_FOUND
CLUB_CAPACITY_REACHED
CLUB_CLOSED
CLUB_NOT_CLOSED
CLUB_OWNERSHIP_TRANSFER_REQUIRED
CLUB_READING_ALREADY_EXISTS
CLUB_READING_NOT_ACTIVE
CLUB_READING_NOT_FOUND
DATABASE_BAD_CONNECTION
EMAIL_ALREADY_VERIFIED
FORBIDDEN
IDEMPOTENCY_KEY_REUSED
INTERNAL_SERVER_ERROR
INVALID_BODY
INVALID_EMAIL_OR_PASSWORD
INVALID_PARAMS
INVALID_PASSWORD
INVALID_QUERY
INVALID_READING_RECORD_TRANSITION
INVALID_TOKEN
INVITATION_ALREADY_ACCEPTED
INVITATION_EXPIRED
INVITATION_NOT_FOUND
INVITATION_REVOKED
MEMBERSHIP_ALREADY_EXISTS
MEMBERSHIP_NOT_ACTIVE
MEMBERSHIP_NOT_BLOCKED
MEMBERSHIP_NOT_FOUND
MEMBERSHIP_ROLE_CONFLICT
NOT_FOUND
OWNERSHIP_TRANSFER_REQUIRED
PAGE_COUNT_EXCEEDED
PASSWORD_TOO_LONG
PASSWORD_TOO_SHORT
READING_RECORD_CONNECTED
TOKEN_EXPIRED
UNAUTHORIZED
UNPROCESSABLE_ENTITY
USER_ALREADY_EXISTS_USE_ANOTHER_EMAIL
USER_BOOK_CONNECTED
USER_CLUB_LIMIT_REACHED
```

The client should model the known codes plus an unknown raw string so a newly
deployed backend code cannot make the entire error response undecodable.

## Authentication and secrets

The API uses Better Auth sessions exposed to native clients as bearer tokens.

1. `POST /v1/auth/sign-up` returns an empty `202` and creates no authenticated
   session. A new account receives a signed email-verification link; a duplicate
   signup for an unverified account removes the unproven credential and sends a
   mailbox-controlled password-reset link instead. After the appropriate
   confirmation, the reader signs in. `POST /v1/auth/sign-in` returns safe user
   JSON.
2. The session token is returned in the `set-auth-token` response header. It is
   intentionally absent from the JSON body. Header lookup is case-insensitive.
3. Store the token in iOS Keychain or Android's platform-protected credential
   storage. Never store it in plain preferences, app logs, analytics, fixtures,
   screenshots, crash metadata, or source control.
4. Send it on protected calls as `Authorization: Bearer <token>`.
5. On app launch, load the token and call `GET /v1/auth/me`. A `200` restores the
   authenticated session; a `401` clears the local token and returns to auth.
6. Signing out `this` session clears the current device token after success.
   Signing out `all` sessions also clears it after success.
7. A successful password reset revokes every session. Clear any local token.
8. Account deletion requires the current password. It can fail while the user
   still owns Clubs; ownership must be transferred or those Clubs deleted.

Every authenticated request uses the shared session invalidation path. A `401`
received for the bearer that is still current clears the protected token,
authenticated user, and session-owned projections, then returns the app to the
signed-out presentation. Requests started with an older bearer are cancelled
before their late `401` or success can affect a newer login. Public sign-in
failures and ordinary `403` permission errors remain local failures. The
invitation coordinator may preserve a pending invite while this expiry path
hands the reader through sign-in; session-expired copy stays neutral because
the API does not distinguish suspension from other invalid sessions.

The session response exposes the session `id` and `expiresAt`, but never the
token. Do not implement a refresh-token flow unless the backend adds one to the
published contract.

The API, not the mobile apps, owns Google Books and email provider credentials.
Native apps call `/v1/books/search`; they never ship a Google Books API key.

### Authentication app links

The backend's `AUTH_CLIENT_URL` is the browser/app action base. It adds one of
these routes and a secret `token` query value:

```text
<AUTH_CLIENT_URL>/password-reset?token=...
<AUTH_CLIENT_URL>/verify-email?token=...
```

Local development may use a custom scheme such as `bookclub://auth/`, producing
`bookclub://auth/password-reset?token=...` and
`bookclub://auth/verify-email?token=...`. Staging and production use HTTPS. A
browser GET renders a no-store confirmation form and never consumes a token;
the same-origin form POST calls the existing Better Auth service operation.
This makes Outlook and no-app fallbacks work before native Universal Links are
available. Both apps must route the same two paths when Associated Domains are
enabled later.

Staging and production require `APPLE_TEAM_ID` from their runtime environment.
The API combines it with the current iOS bundle identifiers and publishes
`/auth/*` plus `/invite` paths from
`/.well-known/apple-app-site-association`. Development and test may omit it;
those local environments return 404 for the association resource.

Android App Links use the API's `/.well-known/assetlinks.json` endpoint. The
backend intentionally returns 404 until the paired runtime values
`ANDROID_APP_PACKAGE` and `ANDROID_APP_SHA256_CERT_FINGERPRINTS` are set. The
fingerprint must be the complete Play **app-signing** certificate fingerprint,
not the upload key; never deploy a placeholder. The endpoint then generates the
JSON association response over HTTPS.

The reset screen sends the token with `newPassword` and `confirmPassword` to
`POST /v1/auth/password-reset/confirm`. The verification route sends the token
to `POST /v1/auth/email-verification/confirm`. Redact these URLs and tokens from
logs, analytics, pasteboard history, and persisted navigation state. Show an
expired/invalid-link state for `INVALID_TOKEN` and `TOKEN_EXPIRED`.

## Idempotency, retry, and mutation state

Almost every unsafe domain command includes a JSON `clientMutationId`, a trimmed
string from 1 to 255 characters. Generate a UUID for each distinct user intent.

- Persist the mutation ID with the pending command until the outcome is known.
- A connectivity retry of the same intent reuses the same ID and identical
  semantic payload.
- A new tap representing a new intent receives a new ID.
- Never reuse one ID with a changed payload; the API returns
  `IDEMPOTENCY_KEY_REUSED`.
- Do not intentionally reuse an ID after three days. The server's semantic
  idempotency record may expire after that window.
- A replay returns current semantic state rather than a stored byte-for-byte
  response. If the affected resource was later deleted, replay may return the
  normal not-found result and never recreates it.
- Creation-style operations may return `201` for first execution and `200` for
  replay or reuse. Treat every success status documented for the operation as
  success.

Automatic retries are appropriate only for transport failures where no response
was received, using the same mutation ID. Do not blindly retry authentication,
validation, authorization, conflict, or state-transition failures. Keep
destructive actions explicit and recoverable in UI state even though the server
deduplicates them.

## Domain model and client consequences

### Book and UserBook

A `Book` is a shared snapshot of one provider edition. It contains bibliographic
metadata and a required positive page count. It contains no user intent or
progress. Google Books is the only client-selectable provider in the current
contract; the API may internally expose `manual` on existing Book responses.

A `UserBook` is one user's ownership root for one Book. It owns private rating,
audience-controlled annotations, and every ReadingRecord for that user and Book.
Rating is nullable, ranges from `0` through `5`, and moves in `0.5` steps. Each
text annotation has a stable `annotationId`; the personal-book UI presents its
annotations in server order while mutations address one annotation by ID. An
annotation defaults to `all_clubs`, which is dynamically visible in every
eligible current or future Club where its author is an active member and the
same Book/edition is present. `private` is owner-only, while `club` uses the
explicit `clubBookIds` audience selected by the owner.

Creating a UserBook may reuse the existing ownership root and return `200`, or
create it and return `201`. Deleting it is a hard delete of the UserBook and all
personal reading data, never the shared Book. Deletion is rejected while a
related ClubReading remains connected.

Book search results are provider projections and may have optional metadata.
`averageRating` is not a user rating and has a wider provider representation in
search results than in persisted Book responses. Follow the OpenAPI union
exactly instead of assuming one numeric JSON type.

### PageReaction and reactions

A `PageReaction` is a typed, page-attached reaction owned by a UserBook or shown
through a ClubBook projection. It is independent of `ReadingRecord`: a reaction
stores its starting `bookPage` and optional immutable `bookPageEnd`, and an
update/delete/media request keeps using that original starting page even when a
range covers several pages. A single-page request omits or sends `null` for
`bookPageEnd`; a range remains one value rather than expanding into rows.

Content is a tagged union of text, one emoji value, image, and GIF. Text and
optional media captions are limited to 280 Unicode code points. Image/GIF input
requires a base64 data URL, required alt text of at most 300 code points, one of
JPEG/PNG/WebP/GIF, and at most 1,000,000 decoded bytes; a GIF uses `image/gif`.
Response media carries a protected managed URL plus MIME type and byte size.
`all_clubs` means every eligible joined Club containing this Book edition, not public visibility;
`private` is owner-only and `club` requires explicit nonempty `clubBookIds`.

Owner and Club feeds expose complete page chains with stable reaction IDs. Unknown
content kinds and `contentRestricted`/`profileRestricted` projections fail closed
for presentation and mutation while preserving the restriction flags. Legacy
annotation reads remain available for Notes and their existing filters/sort/jump
behavior; they are not a PageReaction relationship.

### ReadingRecord and ProgressEntry

A `ReadingRecord` is one reading or rereading cycle of one UserBook. Its status
is exactly `reading`, `paused`, `completed`, or `abandoned`. Completed and
abandoned records are final. Rereading creates another record; it does not reset
or overwrite history.

Each record snapshots the Book's positive page count as `totalPagesSnapshot`.
Its `currentPage` is an absolute page, not a delta. Posting progress at a higher,
equal, or lower page creates a normal chronological ProgressEntry and makes that
page current. Never send `+10`; send the resulting absolute page.

A live record starts at page zero with a page-zero ProgressEntry. A historical
record is immediately completed at the total page snapshot and may have a
user-declared completion date. It does not invent a start date or intermediate
history.

Completion advances to the final page when necessary. Pause/resume apply only
to valid live transitions. Abandon is final. Reset applies only to reading or
paused records: it creates a fresh personal record at page zero, moves active
ClubReadings to it, and deletes the old record. The reset response therefore
has a new ReadingRecord ID; replace local identity instead of mutating the old
model in place.

### Reading Calendar and Flame Tier

The **Reading Calendar** is the Home month grid from `getReadingCalendar`, with a
book mark on each day the User advanced a book, previous/next month paging, and
future days inert. It shows the same days the streak counts. An entry counts on
the server date in the User's timezone (its insertion day), except that an
accepted claimed past day (day precision, before today, within 7 days, and
adjacent to an existing active day) counts as that claimed day instead; any
other claimed date never moves the day (see the API's streak and reading-dates
conventions for the exact rule).

The **Flame Tier** (`none`, `ember`, `flame`, `blaze`, `inferno`, `legend`) is
computed by the API from the current streak (0, 1-2, 3-6, 7-29, 30-99, 100+).
Clients render the returned `flameTier` for the live Home and calendar tier and never hold its thresholds; only the badge-medallion art maps milestone days to a tier locally (`StreakBadgeArt.tier`, `BookclubFlameTiers.tierForMilestone`). Streak copy
and notifications never threaten loss or shame; flames are allowed, confetti
loops, points, rankings, and other people's streaks beside yours are not
(the API repo docs/conventions/streak.md). The milestone notification toggle lives with the other
notification settings in Account.

### Club, Membership, and ClubBook

A `Club` is private and undiscoverable. A user sees a Club only through a current
Membership. States are `open` and `closed`. A closed Club is reversible but
read-only; closing preserves active ClubReadings and their personal
ReadingRecord connections. Personal reading actions may continue changing Club
progress and outcomes while the Club is closed, and reopening keeps those same
ClubReadings.

Membership roles are `owner`, `admin`, and `member`; states are `active` and
`blocked`. The API returns viewer-specific `availableActions` for Clubs and
Memberships. Use those arrays to enable commands instead of duplicating the
authorization matrix in UI code. A command can still lose a race, so handle its
server rejection.

A Club has exactly one Owner. The Owner transfers ownership before leaving and
cannot be blocked. Permanent Membership departure deletes that member's
Club-scoped readings and history. It does not automatically delete meaningful
personal UserBook or ReadingRecord data.

A `ClubBook` registers a shared Book in the Club collection. Its state is
`available`, `archived`, or terminal `past_read`. Archiving removes it from
future starts while preserving existing ClubReadings. Finishing a current book
moves it to Past Reads; unresolved club readings become `not_read`, while
personal ReadingRecords remain unchanged. Past Reads cannot be started,
imported, resumed, withdrawn, or reopened, and deleting a Past Read removes the
club entry while preserving personal history.

Current free-policy limits are returned by relevant responses and should be
displayed from server policy values where available:

- at most five Open Clubs owned by one user;
- at most ten total Memberships per user;
- at most five Membership seats per Club, including Owner and blocked seats;
- at most four available ClubBooks per Club; archived and Past Read books do
  not consume available capacity.

These are backend policies, not client validation constants. The server remains
authoritative.

Adding a Past Read is a manager-owned historical event. The request records
whether all active members read the book or which active memberships did not;
an optional `readOn` is the historical completion date and remains unknown when
omitted. Existing completed personal history is reused by default, while
explicit `rereadMembershipIds` starts a new cycle for those members. The
backend, not either native client, creates personal completed records.

Joining a Club may create completed personal imports for its Past Reads. A new
import has `confirmationPending: true`: it counts as completed immediately but
does not count toward completion badges until the signed-in owner confirms it.
Existing confirmed completions are reused without a review. Pending entries are
reviewed through the Club's self-scoped `past-read-reviews` projection or, after
the Club shelf entry is gone, through owner-only reading-record confirmation;
rejecting a review keeps the UserBook, existing personal history, and Club shelf
intact. `pastReadAt` is the shelf-entry timestamp, never the historical
completion date.

### Club images

Club artwork is selected as an original JPEG, PNG, GIF, WebP, HEIC, or HEIF
image data URL. The decoded selection must be at most 3,000,000 bytes; preserve
the original bytes, format, and dimensions when sending `createClub` or
`updateClub`. The API replaces stored data URLs in Club projections with a
compact reference such as `/v1/clubs/{clubId}/image?v={updatedAt}`. Load that
reference with authenticated `getClubImage`, which returns the unchanged
original data URL for a current Member. A failed optional image load keeps the
Club readable with its initials/fallback; never pass a managed Club reference
to an unauthenticated image loader.

### Invitation and ClubReading

A Club Invitation is a single-use, seven-day link. Only the issue response or an
idempotent replay of that issue returns its raw token. Invitation list responses
never contain the token. Treat it as a secret when constructing a share link.
Invitations do not reserve Club capacity and can close as `accepted`, `revoked`,
`capacity_rejected`, or `creator_blocked`; `expired` is derived from time.

A `ClubReading` is one Membership using one ClubBook in one Club context. The
member explicitly chooses either `start_new` or `import_existing`; the server
never guesses a ReadingRecord. One Membership can create at most one ClubReading
for a ClubBook. Starting or importing a currently-reading record pauses the
currently-reading records connected to the Member's other active ClubReadings in
the same Club; notes, ratings, and page history remain unchanged.

ClubReading responses expose Club-owned tracking, not another user's private
ReadingRecord ID, notes, rating, or full progress history. `trackedPages` is the
unique page coverage recorded for that Club context. Imports use the selected
ReadingRecord's full page history; there is no Club-local baseline or import
policy snapshot. Outcomes are
`read`, `abandoned`, or `withdrawn`; `null` means active. Withdrawing ends only
the Club context and leaves the personal ReadingRecord unchanged.

`GET /v1/clubs/{clubId}/club-books/{clubBookId}/shared` returns the other active
participating Members' public User profile, UserBook rating, and Club-scoped
`trackedPages`. Public note text is loaded separately from the paginated
`GET /v1/clubs/{clubId}/club-books/{clubBookId}/annotations` projection. Clients
join annotations by Membership, preserve annotation order and IDs, exclude the
viewer, and retain an annotation author even when shared metadata has no matching
rating or progress row.

Club, roster, leaderboard, and shared-vault projections may carry an optional
`isRestricted` flag on a Club or public profile, and shared-vault entries may
carry `notesRestricted`. Missing flags mean unrestricted. When a restriction is
present, clients use localized neutral placeholders and notices, suppress the
masked name/image/description/notes, and discard stale cached identity or
artwork from the affected projection. Shared ratings and tracked pages remain
visible when supplied, and the viewer's own personal notes and editing remain
private. Club settings show placeholders for masked name/description/image;
saving rules must not submit those placeholders or empty replacements unless
the reader explicitly edits the masked field.

### Safety reports

`createSafetyReport` accepts one of the typed targets `shared_note` (Club ID,
ClubBook ID, Membership ID, and annotation ID), `page_reaction` (Club ID,
ClubBook ID, Membership ID, and reaction ID), `member_profile` (Club ID and
Membership ID), or `club_details` (Club ID). It accepts one of the contract reasons
`harassment`, `hate`, `sexual_content`, `threats`, `privacy`, `spam`, or
`other`, plus an optional explanation of at most 1,000 characters and a
`clientMutationId`. The client sends only these identifiers; the server
captures evidence, so clients never copy note text or private UserBook IDs into
the request.

The native report sheet is shared by Club overflow, member actions, and visible
shared-note/PageReaction entry points. It requires a reason, prevents duplicate submission,
keeps the draft on failure, and retries an ambiguous connectivity attempt with
the same ID and unchanged payload. Editing a failed draft creates a new ID.
Success keeps the receipt in memory for its reference, copy, support, and Done
confirmation; there is no report history or background status polling. The
documented `201` create and `200` receipt responses are strict, including the
required nullable `closedAt` field. Validation, unavailable-target, conflict,
rate-limit, and transport failures remain recoverable UI states.

New Clubs default to allowing past-reading imports. `allowsReadingImport` is the
single Club setting for this behavior and is sent atomically on create/update.
When it is false, reading setup offers only a fresh start; no import or point
policy snapshots are stored on ClubReading or SharedReadingRound. The MVP does
not calculate scores or balances.

## API surface

The operation ID is the durable name to use in client code, logs, and contract
tests. Body summaries below are orientation; exact required fields, nullability,
formats, responses, and errors come from OpenAPI.

### Health and authentication

| Operation ID | Request | Authentication | Success |
|---|---|---|---|
| `getHealth` | `GET /v1/health` | Public | `200` |
| `signUp` | `POST /v1/auth/sign-up` with `name`, `email`, `password`, `confirmPassword` | Public | `202`, empty; new account mailbox verification or duplicate-unverified mailbox password reset, then sign-in |
| `signIn` | `POST /v1/auth/sign-in` with `email`, `password` | Public | `200` plus `set-auth-token`; `401 INVALID_EMAIL_OR_PASSWORD` is generic, while only decoded `403 EMAIL_NOT_VERIFIED` enters the signed-out verification recovery flow |
| `getSession` | `GET /v1/auth/me` | Bearer | `200` |
| `updateAccount` | `PATCH /v1/auth/account` with `name` and/or `image` | Bearer | `200` with the updated safe user |
| `requestEmailVerification` | `POST /v1/auth/email-verification` | Bearer | `202`, empty |
| `resendEmailVerification` | `POST /v1/auth/email-verification/resend` with `email` | Public | `202`, empty; `429` supplies `Retry-After` when rate limited |
| `confirmEmailVerification` | `POST /v1/auth/email-verification/confirm` with `token` | Public | `204`, empty |
| `requestPasswordReset` | `POST /v1/auth/password-reset` with `email` | Public | `202`, empty and non-enumerating |
| `resetPassword` | `POST /v1/auth/password-reset/confirm` with token and confirmed new password | Public | `204`, empty |
| `signOut` | `POST /v1/auth/sign-out` with `session: "this" | "all"` | Bearer | `200`, empty |
| `deleteAccount` | `DELETE /v1/auth/account` with `password` | Bearer | `204`, empty |

### Books and personal library

| Operation ID | Request | Key response behavior |
|---|---|---|
| `searchBooks` | `GET /v1/books/search?query=...&page=1&limit=10` | Page result; search limit max `40` |
| `getBook` | `GET /v1/books/{id}` | Persisted Book snapshot |
| `listUserBooks` | `GET /v1/user-books?page=1&limit=20` | Page result; limit max `100`; summaries omit annotations |
| `createUserBook` | `POST /v1/user-books` with Google source, external ID, mutation ID | `201` created or `200` reused |
| `getUserBook` | `GET /v1/user-books/{userBookId}` | UserBook with nested Book; annotations load separately |
| `createUserBookAnnotation` | `POST /v1/user-books/{userBookId}/annotations` with text, optional `all_clubs`/`private`/`club` audience, and mutation ID | Created or replayed annotation; omitted audience defaults to `all_clubs`; `201` or `200` |
| `listUserBookAnnotations` | `GET /v1/user-books/{userBookId}/annotations?page=1&limit=100` | Complete owner annotation page chain |
| `updateUserBookAnnotation` | `PATCH /v1/user-books/{userBookId}/annotations/{annotationId}` with fields and mutation ID | Updated annotation |
| `deleteUserBookAnnotation` | `DELETE /v1/user-books/{userBookId}/annotations/{annotationId}` with mutation ID body | `204`, hard delete of that annotation |
| `updateUserBook` | `PATCH /v1/user-books/{userBookId}` with rating and mutation ID | Updated UserBook |
| `deleteUserBook` | `DELETE /v1/user-books/{userBookId}` with mutation ID body | `204`, hard delete |

Page responses use `items`, one-based `page`, requested `limit`, and
`hasNextPage`. Book search follows the same shape with a smaller limit.

### Page reactions

| Operation ID | Request | Key response behavior |
|---|---|---|
| `listUserBookReactions` | `GET /v1/user-books/{userBookId}/reactions?page=1&limit=100` | Complete owner PageReaction chain |
| `listUserBookPageReactions` | `GET /v1/user-books/{userBookId}/pages/{bookPage}/reactions?page=1&limit=100` | Complete owner chain for reactions whose range contains the requested page |
| `createUserBookPageReaction` | `POST .../pages/{bookPage}/reactions` with content, optional range end, visibility, ClubBook IDs, and mutation ID | `200` replay or `201` created owner projection |
| `updateUserBookPageReaction` | `PATCH .../pages/{bookPage}/reactions/{reactionId}` with supplied fields and mutation ID | `200`; original start page remains part of the route |
| `deleteUserBookPageReaction` | `DELETE .../pages/{bookPage}/reactions/{reactionId}` with mutation ID body | `204`, empty |
| `getUserBookPageReactionMedia` | `GET .../pages/{bookPage}/reactions/{reactionId}/media` | `200` protected JPEG/PNG/WebP/GIF bytes |
| `listClubBookReactions` | `GET /v1/clubs/{clubId}/club-books/{clubBookId}/reactions?page=1&limit=100` | Complete public ClubBook chain with author/restriction projection |
| `listClubBookPageReactions` | `GET .../club-books/{clubBookId}/pages/{bookPage}/reactions?page=1&limit=100` | Complete public chain for reactions whose range contains the requested page |
| `createClubBookPageReaction` | `POST .../club-books/{clubBookId}/pages/{bookPage}/reactions` with the same audience/content body | `200` replay or `201` Club-shaped reaction DTO; authoritative shared-feed reload determines public eligibility |
| `updateClubBookPageReaction` | `PATCH .../club-books/{clubBookId}/pages/{bookPage}/reactions/{reactionId}` with supplied fields and mutation ID | `200`; original start page remains part of the route |
| `deleteClubBookPageReaction` | `DELETE .../club-books/{clubBookId}/pages/{bookPage}/reactions/{reactionId}` with mutation ID body | `204`, empty |
| `getClubBookPageReactionMedia` | `GET .../club-books/{clubBookId}/pages/{bookPage}/reactions/{reactionId}/media` | `200` protected JPEG/PNG/WebP/GIF bytes |

All PageReaction list calls use the complete `items`/`page`/`limit`/`hasNextPage`
chain. Client media loaders must not receive the managed URL directly; the
authenticated API transport owns the request and session-generation fence.

### Reading records

| Operation ID | Request | Key response behavior |
|---|---|---|
| `createReadingRecord` | `POST /v1/user-books/{userBookId}/reading-records` with `entryMode`, optional declared date, mutation ID | New live or historical record |
| `listReadingRecords` | `GET /v1/reading-records` with optional paired `source` and `externalId`, plus page and limit | Page result |
| `getReadingRecord` | `GET /v1/reading-records/{readingRecordId}` | Record plus chronological progress entries |
| `recordReadingProgress` | `POST .../{readingRecordId}/progress` with absolute `page` and mutation ID | Updated record |
| `pauseReadingRecord` | `POST .../{readingRecordId}/pause` with mutation ID | Updated record |
| `resumeReadingRecord` | `POST .../{readingRecordId}/resume` with mutation ID | Updated record |
| `completeReadingRecord` | `POST .../{readingRecordId}/complete` with mutation ID | Completed record |
| `abandonReadingRecord` | `POST .../{readingRecordId}/abandon` with mutation ID | Abandoned record |
| `resetReadingRecord` | `POST .../{readingRecordId}/reset` with mutation ID | Fresh replacement record |
| `deleteReadingRecord` | `DELETE /v1/reading-records/{readingRecordId}` with mutation ID body | `204` |
| `confirmImportedReadingRecord` | `POST /v1/reading-records/{readingRecordId}/confirm-import` with mutation ID | Confirmed imported record |

For `listReadingRecords`, `source` and `externalId` must either both be present
or both be absent. Clients send back the `source` the API gave a book
(`google_books | open_library`; `manual` rows are not addable) on `createUserBook`,
`createClubBook` and `createPastReadClubBook`, and never hard-code it. Where
provider results show, the book source line “Dados: Google Books” / “Dados: Open
Library” credits the provider (search results end, one line per source present,
and book detail).

### Clubs and collection

| Operation ID | Request | Key response behavior |
|---|---|---|
| `listClubs` | `GET /v1/clubs` | Current Membership Clubs |
| `createClub` | `POST /v1/clubs` with name, optional description/image, mutation ID | New Club and Owner Membership |
| `getClubImage` | `GET /v1/clubs/{clubId}/image` with bearer authentication | Original Club image data URL for a current Member |
| `getClub` | `GET /v1/clubs/{clubId}` | Club, viewer Membership, available actions |
| `updateClub` | `PATCH /v1/clubs/{clubId}` with changed fields, including nullable image, and mutation ID | Updated Club |
| `closeClub` | `POST /v1/clubs/{clubId}/close` with mutation ID | Closed Club |
| `reopenClub` | `POST /v1/clubs/{clubId}/reopen` with mutation ID | Open Club |
| `deleteClub` | `DELETE /v1/clubs/{clubId}` with mutation ID body | `204`, permanent |
| `listClubBooks` | `GET /v1/clubs/{clubId}/club-books` | Available, archived, and Past Read entries plus capacity and shelf timestamps |
| `createClubBook` | `POST /v1/clubs/{clubId}/club-books` with Google identity and mutation ID | `201` created or `200` reused; consumes available capacity |
| `createPastReadClubBook` | `POST /v1/clubs/{clubId}/past-reads` with Google identity, member completion, optional historical `readOn`, optional reread memberships, and mutation ID | `201` created or `200` reused; adds a terminal Past Read without consuming capacity and creates/reuses personal completions server-side |
| `listPastReadReviews` | `GET /v1/clubs/{clubId}/past-read-reviews?page=1&limit=100` | Signed-in member's paginated pending-import reviews; exposes only that member's `readingRecordId` |
| `resolvePastReadReview` | `POST /v1/clubs/{clubId}/past-read-reviews/{clubBookId}` with `outcome` (`read` or `not_read`) and mutation ID | Confirms or rejects that member's automatic completion |
| `finishClubBook` | `POST .../club-books/{clubBookId}/finish` with mutation ID | `200` terminal Past Read; unresolved club readings become `not_read` |
| `extendClubBookGrace` | `POST .../club-books/{clubBookId}/grace` with mutation ID | `200` current Free Choice entry with a seven-day grace deadline |
| `archiveClubBook` | `POST .../club-books/{clubBookId}/archive` with mutation ID | Archived entry |
| `unarchiveClubBook` | `POST .../club-books/{clubBookId}/unarchive` with mutation ID | Available entry; Past Reads are not reopenable |
| `deleteClubBook` | `DELETE .../club-books/{clubBookId}` with mutation ID body | `204`; Past Read deletion preserves personal history |
| `listClubBookShared` | `GET .../club-books/{clubBookId}/shared` | Other active participating Members' rating and tracked pages; notes load separately |
| `listClubBookAnnotations` | `GET .../club-books/{clubBookId}/annotations?page=1&limit=100` | Complete public annotation page chain with stable IDs and restriction metadata |

### Invitations and memberships

| Operation ID | Request | Key response behavior |
|---|---|---|
| `createClubInvitation` | `POST /v1/clubs/{clubId}/invitations` with mutation ID | Invitation, one-time raw token, and nullable HTTPS `shareUrl` |
| `listClubInvitations` | `GET /v1/clubs/{clubId}/invitations` | Metadata without raw tokens |
| `acceptClubInvitation` | `POST /v1/club-invitations/{token}/accept` with mutation ID | Joined Club projection |
| `revokeClubInvitation` | `POST .../invitations/{invitationId}/revoke` with mutation ID | Revoked Invitation |
| `listClubMemberships` | `GET /v1/clubs/{clubId}/memberships` | Roster, available actions, capacity |
| `blockClubMembership` | `POST .../memberships/{membershipId}/block` with mutation ID | Blocked Membership |
| `unblockClubMembership` | `POST .../memberships/{membershipId}/unblock` with mutation ID | Active Membership |
| `removeClubMembership` | `POST .../memberships/{membershipId}/remove` with mutation ID | `204`, permanent |
| `promoteClubMembership` | `POST .../memberships/{membershipId}/promote` with mutation ID | Admin Membership |
| `demoteClubMembership` | `POST .../memberships/{membershipId}/demote` with mutation ID | Member Membership |
| `leaveClub` | `POST /v1/clubs/{clubId}/leave` with mutation ID | `204`, permanent |
| `previewClubOwnershipTransfer` | `POST .../ownership-transfer/preview` with candidate Membership ID | Eligibility and capacity; read-only |
| `transferClubOwnership` | `POST .../ownership-transfer` with candidate and mutation IDs | Updated Club and both Memberships |

### Safety reports

| Operation ID | Request | Authentication | Success |
|---|---|---|---|
| `createSafetyReport` | `POST /v1/safety/reports` with a typed target, contract reason, optional explanation, and mutation ID | Bearer | `201` with the report receipt |
| `getSafetyReport` | `GET /v1/safety/reports/{reportId}` | Bearer | `200` with the report receipt |

Receipt fields are `reportId`, `status`, `submittedAt`, nullable `closedAt`,
and `expiresAt`; `closedAt` is required in the JSON shape even when its value is
`null`. Clients keep a successful receipt only for the confirmation surface and
do not poll for status.

Membership action raw values are `block`, `unblock`, `remove`, `promote`,
`demote`, `transfer_ownership`, and `leave_club`.

### Club readings

| Operation ID | Request | Key response behavior |
|---|---|---|
| `listClubReadings` | `GET /v1/clubs/{clubId}/readings` | Club-visible tracking projections |
| `createClubReading` | `POST /v1/clubs/{clubId}/readings` using one selection shape below | Started ClubReading |
| `getClubReading` | `GET /v1/clubs/{clubId}/readings/{readingId}` | Club tracking projection |
| `withdrawClubReading` | `POST .../readings/{readingId}/withdraw` with mutation ID | Withdrawn ClubReading |

Start a fresh record:

```json
{
  "selection": "start_new",
  "clubBookId": "UUID",
  "clientMutationId": "UUID"
}
```

Import an explicitly chosen eligible record:

```json
{
  "selection": "import_existing",
  "clubBookId": "UUID",
  "readingRecordId": "UUID",
  "clientMutationId": "UUID"
}
```

## Client state and offline boundary

The current API has page-number pagination. It does not publish delta sync,
ETags, WebSockets, push events, or an offline conflict protocol. Treat the
server as authoritative.

Local persistence may cache successfully decoded projections for launch and
read-only offline display. Mark cached state, refetch on app resume and after
mutations, and avoid inventing cross-device merge semantics. Pending idempotent
commands may be retained for deliberate retry, but do not silently queue
state-transition or destructive commands indefinitely.

After a successful mutation, use the returned representation when available,
then refresh affected collections whose membership, capacity, available actions,
or Club tracking may have changed. Avoid calculating authorization or capacity
solely from stale local state.

## Decisions still required

Record these in `docs/decisions/` as they are made:

- final application repository and product naming;
- production API origin;
- verified HTTPS domain and exact universal/app-link association;
- final public legal URLs, Terms acceptance requirements, and privacy declarations;
- local cache scope and whether pending connectivity retries survive restarts;
- analytics/crash provider and its token-redaction policy;
- signing owners, release lanes, store ownership, and the store-upload release step.

The implemented native baseline is recorded in `docs/decisions/2026-08-26-android-foundation.md`:
`com.bookclub.app`, Android API 26 minimum, Compose, a handwritten operation-ID-traceable
transport boundary, Android Keystore-protected credentials, Firebase Cloud Messaging, and
GitHub Actions. Inngest remains server-side and delivers through FCM; mobile clients never carry
an Inngest event key.

Public Club discovery, numerical Club points, chat, a paid plan, and automatic cross-device
offline sync are not implemented backend capabilities. Shared Reading rounds, common deadlines,
and advisory next-book polls are implemented and versioned in the pinned OpenAPI snapshot.
Push delivery is active in both native clients. On the first eligible foreground launch of the
current app version, each installation makes one native notification-permission attempt: iOS
queries its native authorization state and Android requests `POST_NOTIFICATIONS` only on API 33+
when it is not already granted. A versioned device-local v1 attempted marker is written before
the request, existing OS decisions are recorded without a repeated dialog, and older Android
versions record completion without a runtime prompt. This launch flow never enables account
preferences by itself; authenticated installation registration remains opt-in through the Account
toggle and is synchronized only after consent and a granted system notification state.
