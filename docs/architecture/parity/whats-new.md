# What's new parity manifest (iOS)

The six-step release tour lives in `app-ios/Bookclub/Features/WhatsNew/`. Type names are unchanged
from the pre-split `WhatIsNew.swift`. `WhatIsNewStep`, `WhatIsNewPage` (was `private`) and
`EntranceRise` are internal because they live in their own files; `TrailingGlyph` is renamed
`WhatIsNewTrailingGlyph` (it was a file-private helper). Closure props end in `()`.

## Models, state

| Type | File |
| --- | --- |
| `WhatIsNewStep` (titles, bodies, artwork names) | `Models/WhatIsNewStep.swift` |
| `ChangelogPresentation` | `Models/ChangelogPresentation.swift` (moved with Push) |
| `ChangelogPresentationState`, `ChangelogPresentationGate` | `State/` (moved with Push) |

## UI components

| Type | File | Props |
| --- | --- | --- |
| `WhatIsNewModalView` | `WhatIsNewModalView.swift` | `copy`, `language`, `step` (binding), `isAcknowledging`, `errorMessage`, `onAcknowledge()`; owns `hasEntered` and the step navigation |
| `WhatIsNewPage` | `Components/WhatIsNewPage.swift` | `step`, `copy`, `language`, `width`, `hasEntered`, `reduceMotion` |
| `WhatIsNewFooter` (new) | `Components/WhatIsNewFooter.swift` | `page`, `copy`, `width`, `isAcknowledging`, `errorMessage`, `onRetreat()`, `onAdvance()` |
| `WhatIsNewTrailingGlyph` | `Components/` | `name` |
| `EntranceRise` (view modifier) | `Components/EntranceRise.swift` | `shown`, `animation` |

## Verification

Before/after snapshots (en-US and pt-BR, light and dark; PNG plus accessibility dump) of all six
steps, the acknowledging state, the error state and a 320x568 size were byte identical.

## Component pairing (iOS <-> Android)

Android lives in `app-android/app/src/main/java/com/bookclub/app/feature/whatsnew/` (moved out
of `ui/WhatIsNew.kt`, one file per component). Screens pair `<Name>View` with `<Name>Screen`.

| iOS | Android | Props / slots |
| --- | --- | --- |
| `WhatIsNewModalView` | `WhatIsNewModalScreen` | `copy`, `language`, `step`, `isAcknowledging`, `errorMessage`, `onAcknowledge()` (Android also takes `onStepChanged()` in place of the `step` binding) |
| `WhatIsNewPage` | `WhatIsNewPage` | `step`, `copy`, `language`, entrance (`hasEntered` / `stage()`); Android also takes `errorMessage` |
| `WhatIsNewFooter` | `WhatIsNewFooter` | `page`, `copy`, `isAcknowledging`, `onRetreat()`, `onAdvance()`; entrance as above |
| `EntranceRise` | `EntranceRise` | `shown` + `animation` / `stage` |
| `WhatIsNewStep` | `WhatIsNewStep` | six cases, title, body, artwork |

Platform-only: iOS `WhatIsNewTrailingGlyph` (Android `BookclubButton` owns the trailing icon
well); Android `WhatIsNewEntrance` (Compose has no implicit animations, so one linear progress
value drives every stage where iOS flips `hasEntered`).

```parity
ios: Features/WhatsNew
android: feature/whatsnew
WhatIsNewModalView <-> WhatIsNewModalScreen
WhatIsNewPage <-> WhatIsNewPage
WhatIsNewFooter <-> WhatIsNewFooter
EntranceRise <-> EntranceRise
WhatIsNewStep <-> WhatIsNewStep
ios-only: WhatIsNewTrailingGlyph - Android BookclubButton renders the trailing icon well itself
android-only: WhatIsNewEntrance - Compose has no implicit animations; one linear progress value drives the stages
```

## Differences not aligned

- The iOS modal pages with a `TabView`; Android swipes with `detectHorizontalDragGestures` over
  one page. Aligning would change gesture behaviour.
- iOS shows `errorMessage` in the footer, Android in the page copy column; moving it would change
  layout on one platform.
- `ChangelogPresentation*` (iOS `Models/` and `State/`) has no Android file in this package; the
  Android pending-marker logic lives in the session layer.
- `WhatIsNewModalView` and `WhatIsNewPage` each keep a private `stage(_:)` helper (one returns a
  non-optional `Animation`, the other an optional one); left as is to avoid any behavior change.

## Verification

iOS was not changed. Android before/after captures (`captureToImage` plus `printToString`; en-US
and pt-BR, light and dark; all six steps, acknowledging on first and last step, error on first
and last) were byte identical.
