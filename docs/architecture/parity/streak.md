# Streak parity manifest (iOS)

iOS Streak lives in `app-ios/Bookclub/Features/Streak/`. Type names and public APIs are unchanged
from the pre-split `Streak.swift`, `StreakViews.swift` and `StreakDayLog.swift`. Three pieces of the
day log sheet were extracted into stateless views. Closure props end in `()`.

## Models, service and store

| Type | File |
| --- | --- |
| `FlameTier` | `Models/FlameTier.swift` (colour mapping in `Components/FlameTier+Color.swift`) |
| `ReadingStreakStats`, `ReadingCalendarBook`, `ReadingCalendarDay`, `ReadingCalendarResponse` | `Models/<Type>.swift` |
| `CalendarDay`, `CalendarMonth` | `Models/<Type>.swift` |
| `StreakFetching`, `StreakService` | `Services/StreakService.swift` |
| `StreakStore` | `Store/StreakStore.swift` |

## UI components

| Type | File | Props |
| --- | --- | --- |
| `StreakCalendarSection` | `StreakCalendarSection.swift` | `store`, `copy`, `language`, `onSelectDay()` (owns the info-sheet flag) |
| `StreakCalendarCard` | `Components/StreakCalendarCard.swift` | `store` (month navigation and loading), `copy`, `language`, `onSelectDay()` |
| `StreakDayCell` | `Components/StreakDayCell.swift` | `day`, `record`, `isToday`, `isFuture`, `copy`, `locale`, `onSelect()` |
| `StreakMonthSummaryBlock` | `Components/StreakMonthSummaryBlock.swift` | `copy`, `streakDays`, `tier`, `readingDays`, `pages`, `isLoading`, `isHidden` |
| `StreakFrame` | `Components/StreakFrame.swift` | `tier`, `cornerRadius` |
| `StreakBadgeArt`, `ReadingVolumeMarkerImage` | `Components/` | `id` / `marker` |
| `StreakInfoSheet` | `Components/StreakInfoSheet.swift` | `copy` |
| `StreakDayLogSheet` | `DayLog/StreakDayLogSheet.swift` | `model`, `copy`, `dateLabel` |
| `StreakDayLogBookRow` | `DayLog/StreakDayLogBookRow.swift` | `book`, `isSelected`, `onSelect()` |
| `StreakDayLogPagesStepper` | `DayLog/StreakDayLogPagesStepper.swift` | `copy`, `book`, `input` (binding), `errorText` |
| `StreakDayLogPreviewCard` | `DayLog/StreakDayLogPreviewCard.swift` | `copy`, `from`, `to` |

Streak statistics and calendar reads wait for the shared account-timezone synchronizer before
requesting date-based data. Authenticated launch/resume and system timezone changes refresh the
profile-local day first; a failed or canceled timezone refresh does not fall back to a device-local
calendar request.

Day log logic types (`StreakDayLogModel`, `StreakDayKind`, `StreakDayLogMode`, `StreakDayLogValidation`,
`ActivityDayReason`, `StreakDayLogInFlight`, `StreakDayLogClock`, `streakDayLabel`) each have their own file in `DayLog/`.

## iOS and Android differences noticed (not fixed)

- Android's streak calendar and day log files were reorganised by a separate change; this pass did
  not compare their layout or behaviour with iOS.
- `StreakCalendarCard` still takes the `StreakStore` because it drives month paging and loading
  itself. Making it fully value-driven would change when fetches happen, so it was left alone.

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are file
stems; `streak-android.md` lists the Android composables per file.

```parity
ios: Features/Streak
android: feature/streak
StreakCalendarSection <-> StreakCalendarSection
StreakCalendarCard <-> StreakCalendarCard
StreakFrame <-> StreakFrame
StreakDayCell <-> StreakDayCell
StreakMonthSummaryBlock <-> StreakMonthSummaryBlock
StreakInfoSheet <-> StreakInfoSheet
StreakBadgeArt <-> StreakBadgeArt
ReadingVolumeMarkerImage <-> ReadingVolumeMarkerImage
StreakDayLogSheet <-> StreakDayLogSheet
StreakDayLogBookRow <-> StreakDayLogBookRow
StreakDayLogPagesStepper <-> StreakDayLogPagesStepper
StreakDayLogPreviewCard <-> StreakDayLogPreviewCard
StreakDayLogClock <-> StreakDayLogClock
StreakDayLogMode <-> StreakDayLogMode
StreakDayLogValidation <-> StreakDayLogValidation
StreakDayKind <-> StreakDayKind
streakDayLabel <-> StreakDayLabel
StreakStore <-> StreakController
ios-only: StreakDayLogModel - Android keeps the sheet state in StreakDayLogSheet (remember) and DayLogPhase
ios-only: StreakDayLogInFlight - Android serializes saves through the session store, not a per-book guard
ios-only: ActivityDayReason - Android defines the enum in core/product/streak, outside the feature package
android-only: DayLogPhase - Compose sheet phase enum; iOS derives the phase from StreakDayLogModel
android-only: StreakPresentation - Android month and tier formatting helpers; iOS keeps them on the store and copy
android-only: StreakDayLogPresentation - Android day-log copy and preview helpers; iOS keeps them in StreakDayLogModel
```
