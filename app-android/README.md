# Bookclub Android

Native Kotlin/Jetpack Compose foundation derived from the current iOS implementation.

This foundation includes the pinned build, iOS-mirrored theme/components, generated bilingual copy
catalog, full OpenAPI operation registry, typed OkHttp transport, Android-Keystore credential store,
strict app-link parser, Firebase Messaging token/payload boundary, route inventory, unit tests, and
Compose screenshot previews. It is not yet the full implementation of every screen in
`docs/product/screen-matrix.md`; those rows are the completion checklist.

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

## Firebase

The Firebase Messaging SDK is compiled through the Firebase BoM. To activate a local Firebase app,
place the appropriate untracked `google-services.json` in `app/`; the Google Services plugin is
applied only when that file exists. Never commit it.

FCM registration tokens are encrypted with an Android Keystore key and marked pending. No token is
sent to the API because the committed OpenAPI snapshot has no registration operation. Inngest stays
on the backend and calls FCM HTTP v1; there is deliberately no Inngest mobile dependency.

## Product parity

Start with `../docs/product/README.md` and `../docs/product/screen-matrix.md`. Shared copy and
behavior fixtures are exposed to the app/test source sets from `../fixtures/product/`; do not copy
and fork them. Android-specific native substitutions are in
`../design-system/platforms/android.md`.

The five reviewed Compose references are committed under
`app/src/screenshotTestDebug/reference/`. Use `updateDebugScreenshotTest` only when intentionally
recording a reviewed product-baseline change; CI uses `validateDebugScreenshotTest`.
