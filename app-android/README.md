# Bookclub Android

Native Kotlin/Jetpack Compose foundation derived from the current iOS implementation.

The app implements the current iOS route and state matrix in native Compose: signed-out/auth-link
flows, the five-tab shell, Home, Library, Search, Account, personal books, and Club create/detail/
vault/member/invitation/lifecycle/transfer flows. It also includes the full OpenAPI registry, typed
OkHttp transport, Android-Keystore credential storage, strict app links, Firebase Messaging
token/payload boundaries, unit/runtime tests, and deterministic screenshot coverage.

## Requirements

- JDK 17
- Android SDK Platform 37.0
- Android SDK Build Tools 36.0.0

From this directory:

```sh
./gradlew lintDebug testDebugUnitTest assembleDebug
./gradlew validateDebugScreenshotTest
```

With an emulator or physical device connected:

```sh
./gradlew connectedDebugAndroidTest
```

The checked-in builds use `https://bookclub-api-staging.vercel.app`. Production is intentionally
not configured. Debug cleartext is not enabled by default; add a local-only network security setup
when actively using `http://10.0.2.2:3000`, then keep it out of release.
On Android 17 (API 37) the debug build also asks for the `ACCESS_LOCAL_NETWORK` runtime permission
at launch when `BOOKCLUB_DEBUG_API_BASE_URL` is a local/private host; allow it or local requests
fail with the generic connection error. This code and permission exist only in the debug source set.

## Staging distribution

The staging variant is release-like: it is optimized, shrunk, non-debuggable, and uses the
`com.bookclub.app.staging` application ID. Packaging an APK or AAB requires a permanent upload
keystore outside this repository through these environment variables:

```text
BOOKCLUB_ANDROID_UPLOAD_STORE_FILE
BOOKCLUB_ANDROID_UPLOAD_STORE_PASSWORD
BOOKCLUB_ANDROID_UPLOAD_KEY_ALIAS
BOOKCLUB_ANDROID_UPLOAD_KEY_PASSWORD
```

Without all four values, `assembleStaging` and `bundleStaging` fail intentionally instead of
producing an unsigned or debug-signed artifact. The exact key-generation, build, Google Play
Internal testing, and Android App Links steps are in `../docs/release/staging-distribution.md`.

## Firebase

The Firebase Messaging SDK is compiled through the Firebase BoM. To activate a local Firebase app,
place the appropriate untracked `google-services.json` in `app/src/staging/` for the staging
application ID (or in `app/` for a config that covers every configured variant); the Google
Services plugin is applied only when one of those files exists. Never commit it.

Firebase installation IDs are protected with an Android Keystore key and synchronized only after
explicit notification consent. Account-scoped upsert/delete intent and a bounded retry mutation
journal survive transient failures; FCM registration tokens are never sent to the API. The
OpenAPI contract contains the push-installation operations. Inngest stays on the backend and calls
FCM HTTP v1; there is deliberately no Inngest mobile dependency.

## Product parity

Start with `../docs/product/README.md` and `../docs/product/screen-matrix.md`. Shared copy and
behavior fixtures are exposed to the app/test source sets from `../fixtures/product/`; do not copy
and fork them. Android-specific native substitutions are in
`../design-system/platforms/android.md`.

The eight reviewed Compose references are committed under
`app/src/screenshotTestDebug/reference/`. Use `updateDebugScreenshotTest` only when intentionally
recording a reviewed product-baseline change; CI uses `validateDebugScreenshotTest`.
