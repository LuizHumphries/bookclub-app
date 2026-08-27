# Bookclub iOS

Native Swift/SwiftUI iOS client foundation for Bookclub.

## Run in Xcode

1. Open `Bookclub.xcodeproj` in Xcode.
2. Select the `Bookclub` scheme and an installed iOS Simulator.
3. Run with `⌘R`.

The shared `Bookclub` scheme launches and tests with Debug, which points to the
shared staging API. All three checked-in configurations currently point to
staging. Change only `Config/Debug.xcconfig` for a local API session and do not
commit an unintended origin. Release must not be distributed until the production
API origin and signing settings are decided.

The scheme's Archive action uses the `Staging` configuration and the App Store
profile for `com.bookclub.app.staging`. Follow the complete TestFlight checklist
in `../docs/release/staging-distribution.md`; do not archive or distribute the
`Release` configuration.

## Command-line checks

From this directory:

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

The project targets iOS 17 or newer. Account auth uses native `URLSession`,
stores the bearer session in Keychain, and restores the session through
`GET /v1/auth/me` on launch.

The live iOS views are the product source of truth. The Android parity inventory,
shared behavior fixtures, copy catalog, and visual-baseline procedure are under
`../docs/product/` and `../fixtures/product/`.

For sign-in testing, run the app from Xcode or use a normally signed simulator
build. `CODE_SIGNING_ALLOWED=NO` is suitable for compile/test checks only; an
unsigned app cannot access the simulator Keychain.
