# Bookclub iOS

This is a native Swift/SwiftUI app. Do not introduce a cross-platform UI runtime.

The current views, view models, services, and tests under `Bookclub/` and `BookclubTests/` are the
product-behavior source of truth. The canonical cross-platform visual-token and component contract
is `../design-system/design-tokens.json`; `BookclubTheme.swift` is its iOS runtime mirror. Before changing product behavior, read the relevant
sections of root `CONTEXT.md`, the affected files, `docs/product/README.md`, and the affected rows in
`docs/product/screen-matrix.md`. A deliberate
product change begins here, then updates the product fixtures, design mirror, and Android parity.

OpenAPI remains the transport source of truth. Do not change iOS to match stale prose.

## Build and test

Run commands from `app-ios/`:

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build

xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
```

For a requested build, run, or verification task, you may boot a suitable
installed iOS Simulator and use it for the requested checks. This authorizes
local simulator use only; distribution, signing changes, and production
release work remain subject to the boundaries below.

The shared scheme runs Debug, which always uses the local API (`http://localhost:3000`); the Staging
and Release configurations use the staging API. Release still uses staging and must not be distributed until production origin,
signing, and release Firebase configuration are explicitly decided.

The scheme's Archive action intentionally uses `Staging`, whose bundle ID is
`com.bookclub.app.staging` and whose manual profile is `Bookclub Staging App Store`. Preserve that
boundary until production distribution is explicitly configured. The account-owner workflow is in
`../docs/release/staging-distribution.md`.

## Product and navigation

- `ContentView` owns the launch/session/auth gate and auth links.
- `AppShellView` owns one `NavigationStack`, five tabs (Home, Library, Clubs, Search, Account),
  shared pushed routes, invitation presentation, and global success toasts.
- A Club route belongs to the Clubs tab; a personal book stays over its originating tab.
- Clubs have two entry paths: create and invite link. There is no directory or public Club search.
- Search is for books only.
- `LibraryStore` is the shared session projection read by Home, Library, Search, personal books,
  and Club connections.

Every user-facing string lives in `BookclubCopy` in `Core/Copy/BookclubCopy*.swift`, with English and
Portuguese variants. Do not put literal product copy in a view. The generated cross-platform copy
catalog is `fixtures/product/copy-catalog.json`; regenerate it with
`scripts/parity/export-ios-copy.swift` after changing `BookclubCopy`.

## Visible implementation

`BookclubTheme.swift` is the only iOS file that may define a color, radius, spacing, shadow,
duration, icon size, or type size at runtime; it must mirror the approved values in
`../design-system/design-tokens.json`. Views resolve through its tokens and shared components.
The human-readable files in `../design-system/` explain the shared contract and platform mapping;
when behavior differs, iOS wins, and when a visual token changes, update the JSON and both runtime
mirrors together.

Primary actions are solid cobalt. The fixed cobalt-to-sunset gradient belongs only to Hype.
Fraunces is display/headline type; Plus Jakarta Sans is body/control type. Both variable fonts are
bundled. SF Symbols are the recorded iOS icon substitution. Assets come from root `/assets` and
are emitted with `swift assets/scripts/build-app-assets.swift`; do not hand-edit generated PNGs.

Use native sheets, `Menu`, and `confirmationDialog`. Attach a confirmation dialog once, near its
trigger. Preserve Dynamic Type, VoiceOver labels and values, 44pt hit areas, and Reduce Motion.

## Auth, profile, and persistence

- The bearer session token goes through `ResilientTokenStore` and Keychain. Its memory-only
  fallback is visible in Account and never written elsewhere.
- Never log bearer, auth-link, invitation, or future FCM registration tokens.
- Account name and image reference update through the authenticated account update operation.
  A selected image is normalized locally only after the server patch succeeds.
- Password change sends the verified account a reset link; deletion requires the current password.
- Language is English or Portuguese and begins from region/locale fallback until the reader makes
  a choice. Appearance is the explicitly selected light or dark theme, matching `AppTheme`.
- Profile thumbnails live with file protection; `UserDefaults` stores only ordinary preferences.

## Transport

Feature code calls typed services; only `APIClient` assembles HTTP requests. Every operation must
remain traceable to the versioned OpenAPI operation ID. Preserve case-sensitive JSON enums,
unknown error codes, JSON bodies on DELETE, empty 202/204 responses, and the API's
`Set-Auth-Token` response header. A new mutation attempt gets a new `clientMutationId`; a retry of
the same logical attempt keeps it.

Every new `.swift` source file must be added to the hand-authored Xcode project. Asset-catalog
folders are folder references and do not need project-file entries.

For future user-visible behavior changes, run the affected Maestro regression
flows and both platform smoke jobs when the behavior is shared. Every repaired
user journey adds or updates a Maestro regression flow. Documentation-only and
unrelated repository edits do not require a full smoke run.

## Structure

Features live under `Bookclub/Features/<Feature>/` and mirror the Android packages; see
`../docs/architecture/README.md` for the map and the 600-line limit.

- A view composes small subviews and takes values plus closures; state lives in the feature's model.
  Reusable, feature-agnostic views go in `Core/Components/`.
- Split large types with `Type+Concern.swift` extension files, not new abstractions.
- Tests live in `BookclubTests/<Feature>/`, one XCTestCase class per source file or feature slice.
  Add every new class to the `-only-testing:` list in `.github/workflows/native-parity.yml`.
- After adding, moving, or deleting Swift files run `ruby scripts/architecture/sync_xcodeproj.rb`
  (this replaces the manual project-file step above).
- Moving code: verbatim only, then `scripts/architecture/verify_split.py`; see
  `../docs/architecture/refactor-playbook.md`.
