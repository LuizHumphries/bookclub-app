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

## iOS and Android differences noticed (not fixed)

- Not compared line by line with the Android what's-new surface in this pass.
- `WhatIsNewModalView` and `WhatIsNewPage` each keep a private `stage(_:)` helper (one returns a
  non-optional `Animation`, the other an optional one); left as is to avoid any behavior change.
