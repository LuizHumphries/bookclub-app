# Bookclub iOS

Native Swift/SwiftUI iOS client foundation for Bookclub.

## Run in Xcode

1. Open `Bookclub.xcodeproj` in Xcode.
2. Select the `Bookclub` scheme and an installed iOS Simulator.
3. Run with `⌘R`.

The Debug configuration points to `http://localhost:3000` and allows local
networking for development. The Staging configuration points to the shared
staging API. Release currently uses staging until the production API origin is
decided; do not distribute a Release build yet.

## Command-line checks

From this directory:

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Debug -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build

xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Debug -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build-for-testing
```

The project targets iOS 17 or newer. Product screens, API transport, account
flows, and Keychain-backed session storage will be added in later steps.
