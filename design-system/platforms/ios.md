# iOS product mirror

The current SwiftUI implementation under `app-ios/Bookclub/` is the source of truth for the
Bookclub product. This document is an index for people porting it; it does not overrule a view.
The exhaustive route, state, action, permission, and modal inventory lives in
`docs/product/screen-matrix.md`.

## Source map

| Concern | Canonical iOS implementation |
| --- | --- |
| App lifecycle and dependency construction | `BookclubApp.swift` |
| Session restoration and auth gate | `ContentView.swift`, `AuthSession.swift` |
| Tabs and navigation paths | `AppShellView.swift` |
| Product copy, language, and theme settings | `AppSettings.swift` (`BookclubCopy`) |
| Tokens and shared components | `BookclubTheme.swift` |
| Home | `HomeView.swift` |
| Library and search | `LibraryView.swift`, `SearchView.swift`, `LibraryModels.swift` |
| Personal book and reading records | `UserBookView.swift` |
| Clubs, invitations, members, readings, and vault | `ClubsView.swift` |
| Account and destructive account actions | `AccountView.swift` |
| HTTP semantics | `APIClient.swift`, `APIModels.swift`, `APIContract.swift` |
| Secure bearer token | `KeychainTokenStore.swift` |
| Runtime environment and app-link host | `AppConfiguration.swift` |

When two sources appear to disagree, use this order:

1. The rendered/stateful behavior in the current iOS view and its model/service.
2. The iOS tests that exercise that behavior.
3. The versioned OpenAPI contract for transport shapes and operation IDs.
4. `docs/product/` and this design mirror.

Documentation and Android are defects when they disagree with steps 1–3.

## Theme mirror

`BookclubTheme.swift` contains every user-visible primitive in one place. Android mirrors the
rendered values, including both color schemes.

| Primitive | Swift symbol |
| --- | --- |
| Semantic colors and fixed brand gradient | `BookclubColor`, `LinearGradient.bookclubHype` |
| Stable content accents | `BookclubAccent` |
| Inactive Club-tape saturation | `BookclubEmphasis.clubTapeInactiveSaturation` = `0.45` |
| Five-rung rating colors | `BookclubGrade` |
| Spacing, sizes, radii, and icon sizes | `BookclubSpace`, `BookclubRadius`, `BookclubIcon` |
| Typography | `BookclubTextStyle`; Fraunces for display/headlines and Plus Jakarta Sans elsewhere |
| Motion | `BookclubMotion` |
| Shadows | `BookclubShadow` |

The exact values are copied into `design-system/foundations.md`. New visible constants belong in
`BookclubTheme.swift` first, then in this mirror and Android's one theme file.

## Navigation

The signed-out gate owns launch, account landing, sign in, create account, password reset request,
email verification, and inbound auth-link confirmation. A restored bearer token bypasses the
landing flow only after the current-user request succeeds.

The signed-in shell has five tabs in this exact order:

1. Home
2. Library
3. Clubs
4. Search
5. Account

Each tab owns a `NavigationStack` path. The shared pushed routes are personal book, create club,
club detail, club book vault, and club invitations. Opening a club selects the Clubs tab before
pushing it. Opening a personal book keeps the originating tab. Re-selecting a tab returns that tab
to its root.

Supported inbound links are:

- `bookclub://auth/verify-email?token=…`
- `bookclub://auth/password-reset?token=…`
- `bookclub://invite?token=…`
- HTTPS equivalents on the configured API-link host at `/verify-email`,
  `/auth/verify-email`, `/password-reset`, `/auth/password-reset`, and `/invite`.

Only the `token` query item is accepted. Invitation tokens are URL-safe and 32–256 characters.
Auth links are consumed by the signed-out gate; invite links are queued until a signed-in shell can
present them.

## State and persistence

- The bearer token is the only credential persisted in Keychain. It is never logged.
- Language and appearance are user defaults. Copy is English or Portuguese; locale variants fall
  back through the app's language resolver.
- `LibraryStore` is the local projection of user books, reading records, and Club connections.
  Initial load is distinct from refresh so the first frame is a skeleton, never a false empty state.
- Image caching is in-memory because the API has no invalidation contract for image URLs.
- Club mutations are deduplicated by semantic action/target key; a duplicate within 1.2 seconds is
  silently dropped.
- Optimistic UI is used only where the model/service can restore the prior value after a failed
  request. Server errors are normalized through `APIClientError`.

## Current behavior that ports must preserve

- Library filters are All, Reading, Paused, Want to read, and Finished. “Reading” means exactly a
  live `reading` record; paused is not folded into it.
- Personal reading history is chronological and shows month/year, state, duration, and pages. An
  unconnected record can be deleted only after a native confirmation dialog.
- Every eligible personal Club book carries the Club reading tape. Matching uses catalogue ID or
  provider ID and includes open, paused, resolved, and Club-origin pre-reading states. Only a
  personal `reading` record animates at full saturation. Other eligible states are static at 45%
  saturation; Reduce Motion always stops the tape.
- Starting a Club reading exposes exactly one valid move based on the personal record: use an open
  reading or start a fresh one. It reloads the personal shelf because the server can pause other
  records as a side effect.
- A member contributes to one active-reader count at a time: their most recently started open Club
  reading. The most-active book and leaderboard rows derive from the same projection. Leaderboard
  filter chips are independent: All books is followed by every ClubBook in collection order, even
  when a book currently has no reader. Selecting a book with no active reader keeps the normal card
  without an explanatory message and shows every active member at zero pages with `0` beside every
  avatar. The first row gets no winner artwork, gold treatment, or emphasized rank while the rows are
  placeholders.
- Terminal ClubReading outcomes are presented exactly as `read`, `abandoned`, or `withdrawn`; a
  resolved reading never exposes a second Club use for the same ClubBook.
- Club roles and server-provided available actions gate management UI. Do not reconstruct
  permissions from labels or local guesses.
- Blocking and removing are confirmed; unblocking is immediate. Blocking can withdraw readings and
  close invitations, so its confirmation copy names those effects.
- Open Club books can be managed in the vault. A viewer-owned book uses the same personal progress
  editor as the personal-book screen; private reading state and shared Club verdicts remain separate.
- The vault average includes the viewer's own rating even though the shared-viewer endpoint omits it.
- Club invitations do not reserve member capacity. Capacity is enforced when an invitation is
  accepted.
- Closed Clubs are read-only. Actions that mutate membership, books, invitations, or readings are
  absent rather than merely disabled when iOS omits them. Closing preserves active ClubReadings,
  their personal ReadingRecord links, pages, notes, and outcomes; reopening exposes those same rows.
- Home statistics are computed locally from the loaded library because the OpenAPI contract has no
  statistics or achievement endpoint.
- There are no product-screen entrance animations. Skeleton shimmer, the active Club tape, the
  explicit finish celebration, and the native Club books sheet transition are the bounded motion
  exceptions, all honoring Reduce Motion. The cover-led drawer button appears only for two or more
  books; zero uses the composed empty card and one preserves the existing full row.

## Native presentation

iOS uses platform-native `Menu`, `confirmationDialog`, navigation bars, keyboard behavior,
share/activity presentation, and sheets. A confirmation dialog is attached to the triggering
control or its single enclosing container; never attach the same state flag to every row in a
`ForEach`. Destructive menu rows use `role: .destructive`.

Android should reproduce the decision and information hierarchy with Material-native equivalents;
it should not imitate an iOS arrow, grabber, back glyph, or SF Symbol shape. The behavior, ordering,
copy, semantic color, visible state, and accessibility meaning remain 1:1.

SF Symbols are the only current icon substitution. Android uses one coherent Material/vector icon
family with the closest semantic glyph and records any non-obvious substitution in
`design-system/platforms/android.md`.

## Accessibility

- Dynamic Type is applied through `UIFontMetrics`; layouts wrap rather than clip.
- Every icon-only action has a localized accessibility label and a hit target of at least 44pt.
- Rating readouts are exposed as one value, not five focus stops. Rating controls keep five large
  targets.
- Color never carries a state alone; text, shape, or symbol repeats it.
- Reduce Motion removes repeating, matched-geometry, bounce, and celebration animation while
  preserving the final state.
- Skeletons are not announced as content. Loading, errors, and successful mutation feedback use
  meaningful text.

## Build and verification

The project is `app-ios/Bookclub.xcodeproj`, scheme `Bookclub`, minimum iOS 17. Bundle identifiers
are `com.bookclub.app.debug`, `com.bookclub.app.staging`, and `com.bookclub.app`.

Run build and tests from `app-ios/` (or through the configured Xcode runner). Product parity tests
and deterministic visual fixtures are described in `docs/product/visual-baselines.md`. Do not use
a real signed-in account to record committed baselines.
