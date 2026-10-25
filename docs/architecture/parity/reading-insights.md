# ReadingInsights parity contract (iOS authoritative, Phase 2.12)

Android implementation is **pending Phase 2.13**. Every shared file below must have the same
stem, component/type, public input names, responsibilities and folder slot. Services/stores
use native concurrency; leaves receive values and callbacks. No visual-only acceptance.

| iOS source | Required Android source | Status |
| --- | --- | --- |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsGoalsSection.swift` | `feature/readinginsights/components/AdvancedStatsGoalsSection.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsMonthlySection.swift` | `feature/readinginsights/components/AdvancedStatsMonthlySection.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsRangeSheet.swift` | `feature/readinginsights/components/AdvancedStatsRangeSheet.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsRatingsSection.swift` | `feature/readinginsights/components/AdvancedStatsRatingsSection.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/AdvancedStatsSummaryCard.swift` | `feature/readinginsights/components/AdvancedStatsSummaryCard.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/ReadingInsightRankSection.swift` | `feature/readinginsights/components/ReadingInsightRankSection.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaShareCard.swift` | `feature/readinginsights/components/RetrospectivaShareCard.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaShareSection.swift` | `feature/readinginsights/components/RetrospectivaShareSection.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaShareSheet.swift` | Native Android system share `ACTION_SEND` adapter | iOS-only UIKit adapter |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaStoryPage.swift` | `feature/readinginsights/components/RetrospectivaStoryPage.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Components/RetrospectivaYearPicker.swift` | `feature/readinginsights/components/RetrospectivaYearPicker.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Models/ReadingInsightsSnapshot.swift` | `feature/readinginsights/models/ReadingInsightsSnapshot.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Services/ReadingInsightsService.swift` | `feature/readinginsights/services/ReadingInsightsService.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Store/ReadingInsightsStore.swift` | `feature/readinginsights/store/ReadingInsightsStore.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Views/AdvancedStatsView.swift` | `feature/readinginsights/views/AdvancedStatsView.kt` | pending |
| `app-ios/Bookclub/Features/ReadingInsights/Views/RetrospectivaView.swift` | `feature/readinginsights/views/RetrospectivaView.kt` | pending |

```parity
ios: Features/ReadingInsights
android: feature/readinginsights
pending: AdvancedStatsGoalsSection <-> AdvancedStatsGoalsSection - Phase 2.13 Android implementation pending
pending: AdvancedStatsMonthlySection <-> AdvancedStatsMonthlySection - Phase 2.13 Android implementation pending
pending: AdvancedStatsRangeSheet <-> AdvancedStatsRangeSheet - Phase 2.13 Android implementation pending
pending: AdvancedStatsRatingsSection <-> AdvancedStatsRatingsSection - Phase 2.13 Android implementation pending
pending: AdvancedStatsSummaryCard <-> AdvancedStatsSummaryCard - Phase 2.13 Android implementation pending
pending: ReadingInsightRankSection <-> ReadingInsightRankSection - Phase 2.13 Android implementation pending
pending: RetrospectivaShareCard <-> RetrospectivaShareCard - Phase 2.13 Android implementation pending
pending: RetrospectivaShareSection <-> RetrospectivaShareSection - Phase 2.13 Android implementation pending
ios-only: RetrospectivaShareSheet - UIKit UIActivityViewController; Android uses the system ACTION_SEND sheet
pending: RetrospectivaStoryPage <-> RetrospectivaStoryPage - Phase 2.13 Android implementation pending
pending: RetrospectivaYearPicker <-> RetrospectivaYearPicker - Phase 2.13 Android implementation pending
pending: ReadingInsightsSnapshot <-> ReadingInsightsSnapshot - Phase 2.13 Android implementation pending
pending: ReadingInsightsService <-> ReadingInsightsService - Phase 2.13 Android implementation pending
pending: ReadingInsightsStore <-> ReadingInsightsStore - Phase 2.13 Android implementation pending
pending: AdvancedStatsView <-> AdvancedStatsView - Phase 2.13 Android implementation pending
pending: RetrospectivaView <-> RetrospectivaView - Phase 2.13 Android implementation pending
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
No email/handle fallback. UIKit sheet is the only share adapter difference. Temp export removed
on dismissal/session exit. Android must match this exported identity-off card exactly.
The identity-off variant retains `stackLg` (40) outer spacing. An included nonempty name uses
`stackSm` (12) outer spacing so the actual name and final brand fit in the same fixed canvas;
the same nonempty-name predicate chooses the spacing and renders the name. Android mirrors
this variant after the iOS-first fix; public inputs, text roles, order and canvas stay unchanged.
The optional genre summary is one line and included name summary is at most two lines, with
native tail ellipsis. Both receive the actual full source text; no alternate identity is invented.

Validated identity-off reference: `_phase2-evidence/ios-perks/retrospectiva-identity-off-ios.png`
(outside Git worktree), 960×1200 pixels, en-US/dark, year2025, totals13/4200, Fiction. SHA-256:
`033ef71c5e1a1059568d81a31f6b2f090a44a58bbbe16a9468897bdc9c100b88`.
The preview/export canvas uses fixed large text size and the current color scheme equally.

Final identity contract supersedes preparation-only field/tag proposals: the actual switch is
`retrospectiva.share.include-identity`, labeled by `retrospectivaShareIncludeIdentity`. It uses
an actual nonempty trimmed AuthUser.name only. No editable identity field or extra identity-label
copy key exists. Name is absent from preview/export until explicit opt-in.
