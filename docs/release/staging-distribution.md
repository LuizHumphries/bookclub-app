# Private staging distribution

This recipe covers the current private staging lane for friend and internal testing. It does not
configure production. The checked-in release configurations currently use
`https://bookclub-api-staging.vercel.app`.

## Shared staging identity

| Platform | Application ID | Version for the next update |
|---|---|---|
| iOS | `com.bookclub.app.staging` | `0.1.0 (7)` |
| Android | `com.bookclub.app.staging` | `0.1.0 (7)` |

Keep the prior store build available until the new build has been installed and exercised.

## iOS

The shared `Bookclub` scheme archives the `Staging` configuration. The staging archive uses:

- Team `NVK6CA65GX`;
- signing identity `Apple Distribution`;
- provisioning profile `Bookclub Staging App Store`;
- bundle identifier `com.bookclub.app.staging`.

Install the matching profile in Xcode before archiving. Run from `app-ios/`:

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphoneos \
  -destination 'generic/platform=iOS' \
  -archivePath /private/tmp/bookclub-ios-staging-build-7.xcarchive \
  CURRENT_PROJECT_VERSION=7 MARKETING_VERSION=0.1.0 archive
```

For local export, use an export-options plist with these values:

```text
destination = export
method = app-store-connect
signingStyle = manual
teamID = NVK6CA65GX
provisioningProfiles[com.bookclub.app.staging] = Bookclub Staging App Store
```

```sh
xcodebuild -exportArchive \
  -archivePath /private/tmp/bookclub-ios-staging-build-7.xcarchive \
  -exportPath /private/tmp/bookclub-ios-staging-export-7 \
  -exportOptionsPlist /private/tmp/bookclub-ios-staging-build-7-export.plist
```

Xcode 26 also supports `destination = upload` with `method = app-store-connect`. Use that only
after the archive and local export have been reviewed. `-allowProvisioningUpdates` may use the
developer account saved in Xcode; no credentials belong in this repository.

## Android

Use JDK 17 and Android SDK 37. Staging is release-like, optimized, shrunk, non-debuggable, and
must use an upload keystore outside the repository. Supply these environment variables without
printing their values:

```text
BOOKCLUB_ANDROID_UPLOAD_STORE_FILE
BOOKCLUB_ANDROID_UPLOAD_STORE_PASSWORD
BOOKCLUB_ANDROID_UPLOAD_KEY_ALIAS
BOOKCLUB_ANDROID_UPLOAD_KEY_PASSWORD
```

From `app-android/`, the packaging commands are:

```sh
./gradlew assembleStaging bundleStaging
```

The signed outputs are `app/build/outputs/apk/staging/app-staging.apk` and
`app/build/outputs/bundle/staging/app-staging.aab`. Never commit the keystore, Firebase client
configuration, or any password. The current local Keychain-backed build helper is prepared at
`/private/tmp/bookclub-android-build7-staging.swift`.

## Store handoff

Review the signed artifacts and install the update through the existing private testing tracks
before changing audience or expiring the previous build. Store console authentication, tester
groups, legal metadata, and production configuration are operator-owned release steps; do not
encode them as repository secrets or infer them from a local build.

## Google Play listing identity

The installed staging binary already carries the repository-controlled identity:

- application ID `com.bookclub.app.staging`;
- application and launcher-alias label `Bookclub`;
- the Nookling A1 adaptive launcher icon as the default branded icon.

Google Play's Store Listing identity is a separate operator-owned boundary. Before sharing the
internal-test link, open the Play Console app whose package is `com.bookclub.app.staging`, set the
store listing name to `Bookclub`, and upload
[`assets/brand/app-icon-nookling-a1-google-play.png`](../../assets/brand/app-icon-nookling-a1-google-play.png),
the approved 512 × 512, 32-bit PNG with alpha for the Bookclub app icon. Upload the PNG listing
asset itself; the Android adaptive-icon XML is only for the installed launcher and is not a Play
Store listing asset. Save/publish the listing, then upload and roll out the current `app-staging.aab`
to the internal-testing track. Listing assets are shown across test tracks, so this Play Console
update is required even though no manifest/resource code change is needed.
