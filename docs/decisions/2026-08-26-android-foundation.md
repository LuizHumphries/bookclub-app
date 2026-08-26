# Android foundation follows the live iOS product

- Status: accepted
- Date: 2026-08-26

## Decision

Build Android as a native Kotlin/Jetpack Compose application. The current iOS implementation is
the product authority; shared documents and fixtures are reviewable projections of iOS, not a
third product specification. The committed OpenAPI snapshot remains the sole transport authority.

Pin the foundation to AGP 9.2, Gradle 9.4.1, built-in Kotlin with the Kotlin Compose/serialization
plugins, JDK 17, compile/target SDK 37, min SDK 26, Compose BOM 2026.08.00, OkHttp 5.3, and Firebase
BoM 34.17. Android keeps runtime code native and shares only generated product copy, acceptance
fixtures, push envelopes, and the OpenAPI artifact.

Use one handwritten `OperationId` registry and one OkHttp transport boundary. A parity test and
root audit compare operation IDs, methods, paths, exact success statuses, empty-body semantics, and
known error codes with OpenAPI. Session and FCM tokens use Android Keystore-backed AES/GCM
ciphertext storage; a protected-store refusal may fall back to memory for the current launch but
never to plaintext preferences.

Use the Firebase Messaging Android SDK for delivery. Keep device-token upload disabled until a
versioned registration operation exists. Inngest remains server-only and calls FCM HTTP v1 with
server-held credentials.

## Why

Native presentation preserves Android navigation, accessibility, permission, keyboard, sheet,
picker, and notification behavior without forking product decisions. Generated copy eliminates a
large manual translation drift surface. Structured behavior scenarios and deterministic visual
fixtures make the live iOS product inspectable without pretending prose is more authoritative than
the views. A hand-maintained transport registry is small enough for the current 58 operations and
keeps response/body edge cases explicit; automated comparison prevents silent drift.

## Consequences

- Android can be bootstrapped and reviewed against concrete iOS evidence now.
- A clean checkout builds without Firebase credentials; local Firebase activation uses an
  untracked `app/google-services.json`.
- The foundation is not itself full feature parity. Each screen-matrix row requires its Compose
  implementation, state/transport tests, and an approved Android visual reference before the app
  can be called 1:1.
- The first five Android screenshot references were reviewed against the iOS invariants and are
  committed. CI now validates them and uploads a failure report only when comparison fails.
- Adding push registration requires an OpenAPI change and backend/Inngest work before enabling the
  mobile synchronizer.
