# Bookclub staging test release — 2026-09-06

This record covers the current staging test release from repository HEAD
`0b18919`, with the Android version-code change applied in
`app-android/app/build.gradle.kts`.

## Android

The staging package is `com.bookclub.app.staging`, user-facing version
`0.1.0-staging (2)`. Both release-like staging artifacts were built and signed
with the existing permanent upload key; the key and passwords remain outside
the repository.

- APK: [`app-android/app/build/outputs/apk/staging/app-staging.apk`](../../app-android/app/build/outputs/apk/staging/app-staging.apk)
  - SHA-256: `6f973cad6f958de28f907b4c71ab6859e0a73520900bccaf7ab214b3050ac945`
- AAB: [`app-android/app/build/outputs/bundle/staging/app-staging.aab`](../../app-android/app/build/outputs/bundle/staging/app-staging.aab)
  - SHA-256: `d810e4b80dda35547ab5121a975c8f6c4cd27bace0cd904db8a31ac00fe899fe`
- Upload certificate SHA-256: `02:C5:8D:83:D3:10:2E:12:0B:E4:EB:77:9F:43:50:E5:81:71:FE:21:AF:C7:73:12:56:F3:F5:05:6A:CA:37:0D`

The required lint, screenshot validation, debug assembly, staging assembly, and
staging bundle tasks passed. The unit-test XML under
`app-android/app/build/test-results/testDebugUnitTest/` records 73 tests with
zero failures, errors, or skips. Pixel_8 API 37 runtime testing passed 2/2;
the report is at
`app-android/app/build/outputs/androidTest-results/connected/debug/TEST-Pixel_8(AVD) - 17-_app-.xml`.
Lint reports are at `app-android/app/build/reports/lint-results-debug.html`
and `app-android/app/build/reports/lint-results-staging.html`.

The APK is available for direct tester installation. Google Play identity
verification is still pending, so Play Console Create app remains disabled;
there is no Play app record and no Play upload.

## iOS and publication status

iOS `0.1.0 (2)` simulator build and tests passed: 306 tests, with zero failures
or skips. The result bundle is
`/Users/lgfrota/Library/Developer/XcodeBuildMCP/workspaces/bookclub-app-09cd727663cc/result-bundles/test_sim_2026-09-07T00-55-14-502Z_pid41956_4912b1ee.xcresult`.

The device archive succeeded. The archive is at
`/private/tmp/bookclub-ios-beta-build-2-fresh-20260906.xcarchive`; its log ends
with `ARCHIVE SUCCEEDED` at
`/private/tmp/bookclub-ios-build-2-fresh-20260906-archive.log`. Archive metadata
was verified as version `0.1.0 (2)`, bundle ID `com.bookclub.app.staging`, team
`NVK6CA65GX`, staging API origin, and
`ITSAppUsesNonExemptEncryption=false`. `codesign --verify --deep --strict`
passed with system trust. The archive is imported into Xcode Organizer, and
Xcode reports the upload to Apple complete for build 2 at 22:14 BRT on
September 6. Apple processing completed, and build 2 was submitted through Add
Group to Friends with PT-BR What to Test notes including report instructions.
The Apple UI immediately showed the build as Approved with a 90-day expiry.
Build ID: `79905528-c88b-4000-86f3-8a9b7f1de3f1`. The configured groups are
Internal Testing and Friends. The existing Friends link is
<https://testflight.apple.com/join/wV8DJXBk> (capacity 20, currently 0 testers).
Apple browser sign-in is active. The configured signing identity uses the
existing `Bookclub Staging App Store` provisioning profile.

Privacy and Terms URLs remain empty. Support remains
`bookclub.global.contact@gmail.com`; the backend legal pages are still drafts,
and no legal declarations changed in this release. The existing signing key is
unchanged, and all signing secrets remain outside Git.
