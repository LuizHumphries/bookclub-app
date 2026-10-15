# Bookclub Android

This is a native Kotlin/Jetpack Compose application. The current iOS implementation under
`../app-ios/Bookclub/` is the product-behavior source of truth; the canonical cross-platform
visual-token and component contract is `../design-system/design-tokens.json`, and Android
reproduces the observable behavior with Compose-native presentation.

Before behavior/UI/navigation/auth/persistence work, read the relevant sections of root `CONTEXT.md`,
the affected source files, `../docs/product/README.md`, the affected `screen-matrix.md` rows and
behavior scenarios, and `../design-system/platforms/android.md`. OpenAPI is authoritative for HTTP
transport only.

## Build and test

Run from `app-android/` with JDK 17 and Android SDK 37.0 installed:

```sh
./gradlew lintDebug testDebugUnitTest assembleDebug
```

With an emulator or physical device connected, run the Android-runtime regression tests:

```sh
./gradlew connectedDebugAndroidTest
```

Staging packaging is a distribution boundary. It inherits the release optimizer/shrinker and must
never fall back to debug signing. `assembleStaging` and `bundleStaging` require the four
`BOOKCLUB_ANDROID_UPLOAD_*` environment variables and a keystore outside the repository; follow
`../docs/release/staging-distribution.md`. CI uses an ephemeral key only to prove the release-like
variant builds and never publishes that artifact.

The namespace/application ID is `com.bookclub.app`; Debug and Staging append `.debug` and
`.staging`. Minimum SDK is 26. Compile/target SDK is 37. Keep Gradle commands inside this folder.

## Product parity

- A deliberate product change begins in iOS, then updates shared fixtures and this app.
- `ui/theme/Theme.kt` is Android's only runtime literal source for colors, spacing, radii, shadows,
  durations, icon sizes, and type sizes. It mirrors the values in
  `../design-system/design-tokens.json` and the iOS `BookclubTheme.swift` runtime mirror.
- Product strings come from the generated `fixtures/product/copy-catalog.json` asset. Do not put
  visible product copy in a Composable.
- Record Material/SF Symbol/native primitive substitutions in
  `../design-system/platforms/android.md`; do not reinterpret state, actions, order, or meaning.
- Preserve TalkBack semantics, font scaling, 48dp Android touch targets (never smaller than iOS's
  44pt target), dark mode, and system animator-duration accessibility settings.

## Transport and secrets

`OperationId.kt` must contain exactly the operation IDs/paths/success statuses in the committed
OpenAPI snapshot. `ApiClient` alone builds URLs/headers/JSON requests. Preserve strict documented
success statuses, empty 202/204 bodies, JSON DELETE bodies, unknown error codes, and
`Set-Auth-Token` capture.

Bearer and FCM tokens use `AndroidKeystoreCredentialStore`. Never log or store bearer, auth-link,
invitation, or FCM tokens in DataStore/SharedPreferences plaintext. Do not commit
`google-services.json`, signing keys, Firebase service accounts, or Inngest keys.

Firebase Messaging is the mobile push SDK. Inngest is server-only: it handles backend events and
calls FCM with server credentials. Push-installation and engagement operations exist in the
versioned OpenAPI contract. Upload the Firebase installation ID only after explicit user consent
and a granted Android notification state; synchronize it through `PushTokenSynchronizer`, which
serializes account-scoped upsert/delete mutations and bounds mutation retries. Never invent an
endpoint or place bearer/FCM tokens in push data.

For future user-visible behavior changes, run the affected Maestro regression
flows and both platform smoke jobs when the behavior is shared. Every repaired
user journey adds or updates a Maestro regression flow. Documentation-only and
unrelated repository edits do not require a full smoke run.

## Structure

Feature packages live under `com.bookclub.app.feature.<name>` (directory equals package) and mirror the
iOS feature folders; see `../docs/architecture/README.md` for the map and the 600-line limit.

- `SessionViewModel` is a session facade. Do not add feature logic to it; put it in that feature's
  `*Controller` (in `feature/<name>/`) and delegate with a one-line function.
- A screen composes components and forwards events; one composable per file when it is reused or
  longer than about 150 lines. Shared, feature-agnostic composables go in `ui/components/`.
- Moving code: verbatim only, then `scripts/architecture/verify_split.py`; see
  `../docs/architecture/refactor-playbook.md`.
