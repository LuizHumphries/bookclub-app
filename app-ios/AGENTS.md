# Bookclub iOS

The iOS client is a native Swift and SwiftUI application. Do not introduce
React Native, JavaScript, or a cross-platform UI runtime.

## Build and test

Run these commands from `app-ios/`:

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build

xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build-for-testing
```

Open `Bookclub.xcodeproj` in Xcode to run the app on an installed simulator or
physical device. The shared `Bookclub` scheme runs against the staging API.
Debug uses `http://localhost:3000`; Staging uses the shared staging API origin.
Release must not be distributed until the production API origin and signing
settings are decided.

Keep API access behind a typed transport boundary. Store authentication tokens
in Keychain, redact auth and invitation link tokens from logs, and keep local
HTTP exceptions limited to Debug.

## Design

`design-system/` at the repo root governs every pixel of this app. Read
`design-system/CLAUDE.md` and the token mapping in
`design-system/INTEGRATION.md` before touching UI.

`BookclubTheme.swift` is the only file allowed to hold a colour, radius,
spacing, shadow or type size. Everything else resolves them from
`BookclubColor` / `BookclubSpace` / `BookclubRadius` / `BookclubShadow` /
`BookclubMotion` / `BookclubTextStyle`, and composes the components already
there (`BookclubButtonStyle`, `BookclubCard`, `BookclubField`,
`BookclubNotice`, `BookclubAuthScrollView`, `BookclubPatternBackground`,
`BookclubBrandTile`). If a screen needs something that does not exist, check
`design-system/components/` for the reference component and port it — do not
invent one.

The reader's own collection is a **library** (`biblioteca`). Never "shelf" or
"estante", in code, copy or docs — this deliberately overrides the design
system's fixed vocabulary and is recorded in `design-system/INTEGRATION.md`.
Club, Hype, Discuss, Share, Sprint and Story keep the DS spelling.

Every user-facing string lives in `BookclubCopy` in `AppSettings.swift`, in
both languages. No literal copy in a view.

The brand artwork lives in `Resources/Assets.xcassets/BrandMark.imageset`.
`BookclubBrandTile` renders it when present and falls back to a wordmark tile
when the set is empty, so the app builds either way.

Two substitutions remain and are tracked in `design-system/INTEGRATION.md`:
Montserrat and Be Vietnam Pro are not bundled (every style falls back to the
system face at the right size and weight), and icons are SF Symbols rather
than Lucide. Fix either one in its own change.

The session token goes through `ResilientTokenStore`, which wraps the keychain: if
the keychain refuses the write, the token stays in memory for that launch and
`AuthService.sessionIsMemoryOnly` turns on so the account tab can say the session
will not survive a relaunch. It is never written anywhere else. `Bookclub.entitlements`
declares the `keychain-access-groups` the device build needs.

`AppShellView` is the authenticated shell: one `BookclubTabBar` over Home and
Account, and no navigation stack. The auth flow keeps its own `NavigationStack`
in `ContentView`. Sign-out happens on the first tap because logging back in
undoes it; deletion asks for the current password in a sheet, because the API
demands it and nothing undoes it.

Language is derived from the reader's region and is never picked in the UI —
`AppSettings.language` is read-only and refreshed through `RegionProviding`.
There is no settings screen.
