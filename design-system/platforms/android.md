# Android

Jetpack Compose. `app-android/` — **the tree is empty; nothing is built.**

This file exists so the second platform starts from the contract instead of from a screenshot of
the first one.

## When it starts

1. Mirror `foundations.md` in exactly one file — `Theme.kt` — the way
   `app-ios/Bookclub/BookclubTheme.swift` does. Same numbers, Compose naming. Colour roles map
   almost one-to-one onto Material 3's `ColorScheme`, so use it: `primary`, `onPrimary`,
   `primaryContainer`, `secondary`, `tertiary`, `error`, `surface`,
   `surfaceContainerLowest`, `onSurface`, `onSurfaceVariant`, `outlineVariant`.
2. Take the light and dark ramps from `foundations.md`, including the note that dark is derived
   rather than authored.
3. Build the components in `components.md` as composables with the same names minus the prefix.
4. Record every deviation in this file, in the same table shape `platforms/ios.md` uses.

## What does not carry over from iOS

- **Do not port SwiftUI code.** Match the geometry and states in `components.md`; write Compose.
- **Motion is the platform's.** The durations and curves in `foundations.md` are binding; the
  spring implementation is Compose's.
- **Assets have no `@2x` convention.** Density lives in the directory name. The generator already
  emits `drawable-mdpi` through `drawable-xxxhdpi` — it skips Android only because the project
  does not exist yet, so `swift assets/scripts/build-app-assets.swift` starts working the day the
  tree lands.
- **The icons and the brand fonts are still missing.** Compose will need the same substitutions,
  and they should be the same substitutions. See `PROVENANCE.md`.
- **No Material defaults by accident.** Material 3 supplies ripples, a centred `AlertDialog` and
  its own pill radii. This system presses with scale `.98` and no ripple, has no dialog (only a
  bottom sheet), and specifies its own radii. Override them deliberately in `Theme.kt`.
