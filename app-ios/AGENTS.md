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
