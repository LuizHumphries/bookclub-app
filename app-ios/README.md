# Bookclub iOS

Native Swift/SwiftUI iOS client foundation for Bookclub.

## Run in Xcode

1. Open `Bookclub.xcodeproj` in Xcode.
2. Select the `Bookclub` scheme and an installed iOS Simulator.
3. Run with `⌘R`.

The shared `Bookclub` scheme runs with the Staging configuration and points to
the shared staging API. Debug points to `http://localhost:3000` and allows local
networking for development. Release currently uses staging until the production
API origin is decided; do not distribute a Release build yet.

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

For sign-in testing, run the app from Xcode or use a normally signed simulator
build. `CODE_SIGNING_ALLOWED=NO` is suitable for compile/test checks only; an
unsigned app cannot access the simulator Keychain.
