# Android product mirror

Android is a native Kotlin/Jetpack Compose port of the current SwiftUI product. The iOS views,
models, services, and tests under `app-ios/` are authoritative for observable product behavior.
OpenAPI is authoritative only for transport. This file records Android-native substitutions and
the implementation status; it cannot redefine an iOS decision.

## Source map

| Concern | Android implementation |
| --- | --- |
| Application dependencies | `app-android/app/src/main/java/com/bookclub/app/BookclubApplication.kt` |
| Activity and intent delivery | `app-android/app/src/main/java/com/bookclub/app/MainActivity.kt` |
| Session/auth/link state | `app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt` |
| Route inventory and app-link parser | `app-android/app/src/main/java/com/bookclub/app/app/` |
| Product copy | generated `fixtures/product/copy-catalog.json`, loaded by `ProductCopy.kt` |
| Theme values | `app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt` |
| Shared Compose primitives | `app-android/app/src/main/java/com/bookclub/app/ui/components/` |
| Current app surfaces | `app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt` |
| HTTP registry/client | `app-android/app/src/main/java/com/bookclub/app/core/network/` |
| Protected credentials | `app-android/app/src/main/java/com/bookclub/app/core/security/` |
| Firebase receive/token boundary | `app-android/app/src/main/java/com/bookclub/app/core/push/` |
| Screenshot previews | `app-android/app/src/screenshotTest/` |

## Current parity status

The executable foundation covers launch/session restoration, account landing, sign in, account
creation, password-reset request and link, email-verification link, the five-tab signed-in shell,
basic empty roots, language/light–dark choices, strict app links, FCM notification routing, and
transport/security primitives.

It is not yet a 1:1 implementation of the entire matrix. Home data/stats, Library data/filters,
search/results, full Account groups, personal-book state, and Club creation/detail/vault/member/
invitation flows still need Compose feature implementations. `docs/product/screen-matrix.md` is the
completion checklist, and `fixtures/product/behavior-scenarios.json` contains the acceptance
outcomes. A route enum or placeholder title does not count as parity for a row.

## Theme mirror

`Theme.kt` is Android's only literal source for visible token values. Its light/dark semantic
palette, stable content accents, rating ramp, type sizes, spacing, radii, icon sizes, motion, and
shadows mirror `BookclubTheme.swift`. All feature Composables resolve values through that file.

- Fraunces Variable maps to iOS Fraunces display/headline roles.
- Plus Jakarta Sans Variable maps to every body/label/input role.
- Android uses a 48dp interactive minimum, which is the native-accessibility increase over iOS's
  44pt minimum; visual chip geometry remains 36dp inside that target.
- The hype gradient retains bottom-leading to top-trailing direction and its fixed cobalt/sunset
  colors in both appearances.
- Repeating and bounded Compose animations must honor the system animator-duration scale. A
  future Club-tape implementation must also stop under Remove Animations and render inactive
  eligible states at `0.45` saturation.

## Native substitutions

| iOS presentation | Android substitution | Invariant |
| --- | --- | --- |
| SF Symbols | Material Icons/vector assets with the closest semantic glyph | Meaning, selected state, localized content description, and target size. |
| `NavigationStack` back control | Predictive/system back plus Material back glyph | Same route exit and unsaved-work rule. |
| `TabView`-style custom inset bar | Custom Compose solid bar with active tonal capsule | Five items, exact order, tab/path reset rules, labels, and selected meaning. |
| `sheet` | Material modal bottom sheet or full-screen dialog according to content height | Same decision, state lifetime, dismissal, action order, and retry ownership. |
| `confirmationDialog` / destructive menu role | Material alert dialog/menu with error-semantic action | Same named consequences and cancel/no-request behavior. |
| `Menu` | Material dropdown/overflow menu | Server-gated items, order, and destructive semantics. |
| `ShareLink` / activity sheet | Android Sharesheet intent | Only the server-provided invitation share value crosses the boundary. |
| Photos picker | Android system Photo Picker | Same normalization, size validation, and server-first commit behavior. |
| Keychain | Android Keystore AES/GCM key plus private ciphertext preferences | Bearer/FCM tokens never appear in plaintext preferences or logs. |
| Dynamic Type | scalable `sp` typography and wrapping Compose layouts | No clipping at supported accessibility scales; information order unchanged. |
| Reduce Motion | system animator-duration accessibility setting | Final state remains; repeating/bounce/celebration motion stops. |

Startup uses a platform XML theme before Compose owns the frame. Notification small icons
temporarily use a system monochrome information glyph because the repository has no approved
monochrome notification master; this substitution must be replaced when that asset exists.

## Navigation and link security

Android declares only the custom/HTTPS link families used by iOS. `AppLinkParser` then rejects
unexpected origins, ports, paths, fragments, extra query items, and malformed invitation tokens.
Tokens stay in memory and never enter saved state, analytics, screenshots, or logs. Auth links take
presentation priority over the signed-in shell. Invite links are held until authentication and
then route through Clubs. Notification destinations follow the same signed-in gate.

## Firebase and Inngest

Firebase Cloud Messaging is the Android receive SDK. `BookclubMessagingService` stores token
rotation through protected credentials, parses only the versioned allowlist in
`fixtures/product/push-events.json`, and builds a native notification only when FCM supplies both
title and body. Foreground notifications route through namespaced intent extras; a system-tray tap
after background delivery revalidates the original raw FCM data envelope while ignoring only
Firebase-reserved metadata. It never treats an arbitrary URL from notification data as navigation.

The OpenAPI snapshot has no register/unregister-device operation. `PushTokenSynchronizer` therefore
marks tokens pending but cannot transmit them. This is an intentional block, not an endpoint TODO
whose URL may be guessed. Inngest runs on trusted backend infrastructure only; a durable function
may react to a domain event and call FCM HTTP v1 with server credentials. The Android binary has no
Inngest SDK/event key or Firebase service-account material.

`POST_NOTIFICATIONS` is declared, but the Android 13+ runtime prompt is intentionally inactive
while device registration and server delivery are unavailable. Its user-visible timing must be
reviewed as an iOS-led product decision when those transport operations land; the app must not ask
for a permission that cannot yet produce notifications.

## Verification

From `app-android/` with JDK 17 and Android SDK 37.0:

```sh
./gradlew lintDebug testDebugUnitTest assembleDebug
./gradlew validateDebugScreenshotTest
```

The first command checks compilation, lint, transport, copy, deep-link, and push unit tests. The
second compares five reviewed deterministic references, including Portuguese/dark mode at 200%
text. Use `updateDebugScreenshotTest` only to record an intentional, visually reviewed baseline
change; CI never updates references.

From the repository root, `scripts/parity/check-product-parity.sh` regenerates iOS copy and checks
OpenAPI operations/error codes, iOS evidence, semantic palette values, push routes, and baseline
inventory against Android.
