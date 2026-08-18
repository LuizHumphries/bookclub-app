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
**Debug also points at staging** — nothing listens on `localhost:3000` unless
you start the API yourself, and a Debug build aimed at a dead localhost fails
every request as "check your connection". Switch `API_BASE_URL` in
`Config/Debug.xcconfig` back to localhost while running `pnpm dev`, and switch
it back before committing. Release must not be distributed until the production
API origin and signing settings are decided.

Keep API access behind a typed transport boundary. Store authentication tokens
in Keychain, redact auth and invitation link tokens from logs, and keep local
HTTP exceptions limited to Debug.

## Design

`design-system/` at the repo root governs every pixel of this app. Read
`design-system/CLAUDE.md`, then `design-system/foundations.md` and the token
mapping in `design-system/platforms/ios.md`, before touching UI. That directory
is repo-owned: edit it directly when the system changes, and record the reason.

Primary buttons are **solid cobalt**. The Hype gradient belongs to the Hype
action alone (`BookclubButtonStyle.hype`) — a gradient CTA is the single fastest
way to make this app look generated. Screens stack against the leading edge: no
centred logo-over-title-over-subtitle blocks, no form fields wrapped in a
floating card, no uppercase tracked eyebrow labels.

`BookclubTheme.swift` is the only file allowed to hold a colour, radius,
spacing, shadow or type size. Everything else resolves them from
`BookclubColor` / `BookclubSpace` / `BookclubRadius` / `BookclubShadow` /
`BookclubMotion` / `BookclubTextStyle`, and composes the components already
there (`BookclubButtonStyle`, `BookclubCard`, `BookclubField`,
`BookclubNotice`, `BookclubAuthScrollView`, `BookclubPatternBackground`,
`BookclubHeroArtwork`, `BookclubAuthHeader`, `BookclubAvatar`,
`BookclubChip`). If a screen needs something that does not exist, check
`design-system/components.md` for its contract and build it there — do not
invent one in a screen.

The reader's own collection is a **library** (`biblioteca`). Never "shelf" or
"estante", in code, copy or docs — this deliberately overrides the design
system's fixed vocabulary and is recorded in `design-system/platforms/ios.md`.
Club, Hype, Discuss, Share, Sprint and Story keep the DS spelling.

Every user-facing string lives in `BookclubCopy` in `AppSettings.swift`, in
both languages. No literal copy in a view.

Every image in the app is generated from a master in `/assets` at the repo
root — `swift assets/scripts/build-app-assets.swift` re-emits the imagesets and
app icons. Never hand-drop a PNG into `Assets.xcassets`. `ReadingRoom` is the
one illustration: `BookclubHeroArtwork` shows it at full strength on the
landing, and `BookclubPatternBackground` drifts it behind the auth forms at 6%.
Product screens pass `showsPattern: false` — nothing loops except the auth
backdrop.

Two substitutions remain and are tracked in `design-system/platforms/ios.md`:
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

## Settings

`AppSettings` owns language, theme, app icon and profile photo; it is injected
through `@Environment` and every preference is edited in the Account tab
(`AccountTabView`). Nothing is configurable before sign-in: the landing, sign-in
and create-account screens deliberately have **no** language picker, because the
first language must come from the reader's region without asking.

- **Language** starts from the region (`RegionProviding`, resolved server-side
  from the request IP — never CoreLocation, never a geolocation vendor). Once
  the reader picks one, `hasChosenLanguage` freezes it and the region refresh
  stops overwriting it.
- **Theme** is `system` / `light` / `dark`. Dark is a deliberate deviation from
  the design system, which defines no dark ramp — it is recorded in
  `design-system/platforms/ios.md`. Implement it only through
  `BookclubColor.bookclub(light:dark:)`: every token carries both values, so
  the single `.preferredColorScheme` in `ContentView` repaints the whole app.
  Never branch on `colorScheme` in a view, and never let the Hype gradient
  change hue — it is brand identity, not a surface role.
- **App icon** switches through `UIApplication.setAlternateIconName`. Adding
  one means a new `*.appiconset`, a matching preview `imageset`, a case in
  `AppIcon`, and its name in `ASSETCATALOG_COMPILER_ALTERNATE_APPICON_NAMES`
  in all three app build configurations.
- **Profile photo** is device-local: the API has no profile or avatar
  endpoint, so `ProfileImageStore` writes a 512pt square JPEG into Application
  Support with `.completeFileProtection`. Never put it in `UserDefaults`. The
  UI says it does not sync; delete that copy the day the API grows an upload.

`Resources/Assets.xcassets` is a folder reference, so new imagesets and
appiconsets need no `pbxproj` edit — but every new `.swift` file does.
