# ReadingInsights parity contract (iOS authoritative, Phase 2.13)

Every shared file below has the same stem, component/type, public input names, responsibilities
and folder slot. Services/stores use native concurrency; leaves receive values and callbacks.
No visual-only acceptance.

| iOS source | Required Android source | Status |
| --- | --- | --- |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsGoalsSection.swift` | `feature/readinginsights/components/AdvancedStatsGoalsSection.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsMonthlySection.swift` | `feature/readinginsights/components/AdvancedStatsMonthlySection.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsRangeSheet.swift` | `feature/readinginsights/components/AdvancedStatsRangeSheet.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsRatingsSection.swift` | `feature/readinginsights/components/AdvancedStatsRatingsSection.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsSummaryCard.swift` | `feature/readinginsights/components/AdvancedStatsSummaryCard.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/ReadingInsightRankSection.swift` | `feature/readinginsights/components/ReadingInsightRankSection.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaShareCard.swift` | `feature/readinginsights/components/RetrospectivaShareCard.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaShareSection.swift` | `feature/readinginsights/components/RetrospectivaShareSection.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaShareSheet.swift` | Android `ACTION_SEND` / Sharesheet adapter | platform adapter |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaStoryPage.swift` | `feature/readinginsights/components/RetrospectivaStoryPage.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaYearPicker.swift` | `feature/readinginsights/components/RetrospectivaYearPicker.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Models/ReadingInsightsSnapshot.swift` | `feature/readinginsights/models/ReadingInsightsSnapshot.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Services/ReadingInsightsService.swift` | `feature/readinginsights/services/ReadingInsightsService.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Store/ReadingInsightsStore.swift` | `feature/readinginsights/store/ReadingInsightsStore.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Views/AdvancedStatsView.swift` | `feature/readinginsights/views/AdvancedStatsView.kt` | paired |
| `app-ios/Bookclub/Features/ReadingInsights/Views/RetrospectivaView.swift` | `feature/readinginsights/views/RetrospectivaView.kt` | paired |

```parity
ios: Features/ReadingInsights
android: feature/readinginsights
AdvancedStatsGoalsSection <-> AdvancedStatsGoalsSection
AdvancedStatsMonthlySection <-> AdvancedStatsMonthlySection
AdvancedStatsRangeSheet <-> AdvancedStatsRangeSheet
AdvancedStatsRatingsSection <-> AdvancedStatsRatingsSection
AdvancedStatsSummaryCard <-> AdvancedStatsSummaryCard
ReadingInsightRankSection <-> ReadingInsightRankSection
RetrospectivaShareCard <-> RetrospectivaShareCard
RetrospectivaShareSection <-> RetrospectivaShareSection
RetrospectivaStoryPage <-> RetrospectivaStoryPage
RetrospectivaYearPicker <-> RetrospectivaYearPicker
ReadingInsightsSnapshot <-> ReadingInsightsSnapshot
ReadingInsightsService <-> ReadingInsightsService
ReadingInsightsStore <-> ReadingInsightsStore
AdvancedStatsView <-> AdvancedStatsView
RetrospectivaView <-> RetrospectivaView
ios-only: RetrospectivaShareSheet - UIKit UIActivityViewController; Android launches the system ACTION_SEND chooser
android-only: RetrospectivaShareRenderer - Compose card rasterization, temporary PNG/FileProvider URI and Android intent adapter
```

## Public component inputs (exact names and order)

```swift
// Components/AdvancedStatsGoalsSection.swift
let items: [ReadingInsightGoal]
let copy: BookclubCopy
// Components/AdvancedStatsMonthlySection.swift
let items: [ReadingInsightMonth]
let copy: BookclubCopy
// Components/AdvancedStatsRangeSheet.swift
let range: ReadingInsightsRange
let copy: BookclubCopy
let onApply: (ReadingInsightsRange) -> Void
let onCancel: () -> Void
// Components/AdvancedStatsRatingsSection.swift
let items: [ReadingInsightRating]
let copy: BookclubCopy
// Components/AdvancedStatsSummaryCard.swift
let snapshot: AdvancedStatsSnapshot
let copy: BookclubCopy
// Components/ReadingInsightRankSection.swift
let title: String
let items: [ReadingInsightRank]
let emptyText: String
let copy: BookclubCopy
let identifier: String
// Components/RetrospectivaShareCard.swift
let snapshot: RetrospectivaSnapshot
let identity: String?
let copy: BookclubCopy
// Components/RetrospectivaShareSection.swift
let snapshot: RetrospectivaSnapshot
let includeIdentity: Bool
let identity: String?
let isRendering: Bool
let shareFailed: Bool
let copy: BookclubCopy
let onIncludeIdentityChange: (Bool) -> Void
let onShare: () -> Void
// Components/RetrospectivaShareSheet.swift
let url: URL
let onFinished: () -> Void
// Components/RetrospectivaStoryPage.swift
let kind: RetrospectivaStoryPageKind
let snapshot: RetrospectivaSnapshot
let copy: BookclubCopy
// Components/RetrospectivaYearPicker.swift
let years: [Int]
let selectedYear: Int?
let copy: BookclubCopy
let onSelect: (Int) -> Void
// Views/AdvancedStatsView.swift
let store: ReadingInsightsStore
// Views/RetrospectivaView.swift
let store: ReadingInsightsStore
let shareIdentity: String?
```

## Observable behavior

Library action follows the title controls, before shelf content, including empty libraries.
Stats order: range, summary, monthly, genres, authors, ratings, goal history. Retain last same-session
content on transient failure; initial loading is a labeled skeleton and initial failure retries.
Retrospectiva year picker precedes seven paged variants: totals, goal, books, genres, authors,
activity, clubs. Native page swipe and explicit previous/position/next controls agree. Fetch
ungated unlocked years even after lapse; members may intentionally choose 2000 through the
account-local current year. Server owns locks; only explicitly opened year GET may unlock.
Share section follows the story. One 320×400 logical canvas is used for preview/export at 3×
(960×1200 PNG). Identity omitted by default; optional actual nonempty AuthUser.name only.
No email/handle fallback. UIKit and ACTION_SEND are native share adapters; Android uses a private
FileProvider URI with a narrow read grant and delayed temp-file cleanup for recipient access; iOS
cleans its temporary file on sheet dismissal or view disappearance.
The identity-off variant retains `stackLg` (40) outer spacing. An included nonempty name uses
`stackSm` (12) outer spacing so the actual name and final brand fit in the same fixed canvas;
the same nonempty-name predicate chooses the spacing and renders the name. Android mirrors
this iOS-first variant; public inputs, text roles, order and canvas stay unchanged. The optional
genre summary is one line and included name summary is at most two lines, with native tail ellipsis.
Both receive the actual full source text; no alternate identity is invented. The card content and
export dimensions match exactly.

Validated identity-off reference: `_phase2-evidence/ios-perks/retrospectiva-identity-off-ios.png`
(outside Git worktree), 960×1200 pixels, en-US/dark, year2025, totals13/4200, Fiction. SHA-256:
`033ef71c5e1a1059568d81a31f6b2f090a44a58bbbe16a9468897bdc9c100b88`.
The preview/export canvas uses fixed large text size and the current color scheme equally. Android
uses ComposeView rasterization and a native FileProvider; iOS uses SwiftUI ImageRenderer and the
UIKit activity sheet. Android’s intrinsic stack measurement preserves SwiftUI’s fixed-canvas
overflow behavior instead of clamping full content inside its padded viewport. Android registers
the shared Plus Jakarta Sans 400/500/700 variable-font weights with explicit `wght` axis values so
Compose renders the shared type roles at their declared weights.

Store lifecycle tests pair
`app-ios/BookclubTests/ReadingInsightsTests/ReadingInsightsStoreTests.swift` with
`app-android/app/src/test/java/com/bookclub/app/feature/readinginsights/ReadingInsightsStoreTests.kt`.
The Android-specific
`app-android/app/src/androidTest/java/com/bookclub/app/feature/readinginsights/ShareFileProviderAndroidRuntimeTest.kt`
checks the production send intent's read grant from a separate local app UID.

SwiftUI `LabeledContent` rows map to the shared Android `InsightValue` row. It exposes one
merged accessibility value in label-then-value order using the same localized label/value text,
while leaving the two visible text styles and layout unchanged.

Final identity contract supersedes preparation-only field/tag proposals: the actual switch is
`retrospectiva.share.include-identity`, labeled by `retrospectivaShareIncludeIdentity`. It uses
an actual nonempty trimmed AuthUser.name only. No editable identity field or extra identity-label
copy key exists. Name is absent from preview/export until explicit opt-in.

## Follow-up parity repairs

Android range drafts initialize once per sheet presentation, matching iOS `@State`; a new server
range cannot replace an unsaved selection. Visible start/end values and accessibility state use
the selected app locale; ISO dates remain the transport representation. The native sheet title
is centered with the existing inline-title type role. Calendar popover/dialog mechanics remain
platform adapters, not permission to display unlocalized dates.

Notice/retry pairs use the same inner `stackSm` spacing on both clients. Retrospectiva book
label/title blocks and explicit page controls center vertically like SwiftUI's `HStack` defaults.
Shared cards render the same explicit shadow color/radius/y tokens rather than an elevation
approximation. The paired Stats flow asserts the localized date field before applying its range.


## Shell capability observers

The native shell filters every unavailable perk destination from the complete path when capabilities or unlocked-year availability changes, matching AppShellPerksLifecycle. It preserves unrelated destinations and retains Retrospectiva whenever an unlocked year still permits access after lapse; it removes that route only when canOpenRetrospectiva becomes false. This is one policy across visible and buried entries, rather than a delayed pop after returning to an invalid screen. The full rendered-root regression uses actual entitlement/year HTTP refreshes; final artifact execution remains pending.
