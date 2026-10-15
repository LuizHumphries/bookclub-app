# Streak and Home streak (Android)

Android counterpart of the Streak/Home componentization. Package `com.bookclub.app.feature.streak`.

| Composable | File | Notes |
| --- | --- | --- |
| `StreakCalendarSection` | `feature/streak/StreakCalendarSection.kt` | Home section (moved from `feature/home/HomeStreakSection.kt`) |
| `StreakCalendarCard` | `feature/streak/StreakCalendarCard.kt` | Calendar card (+ private `MonthButton`, `StreakDivider`, `StreakHistoryUnavailable`) |
| `StreakFrame` | `feature/streak/StreakFrame.kt` | Tier-coloured frame slot |
| `StreakDayCell` | `feature/streak/StreakDayCell.kt` | One grid day |
| `StreakMonthSummaryBlock` | `feature/streak/StreakMonthSummaryBlock.kt` | Month totals (+ divider and stat leaves) |
| `StreakInfoSheet` | `feature/streak/StreakInfoSheet.kt` | Explainer sheet |
| `StreakBadgeArt`, `ReadingVolumeMarkerImage` | same-named files | Art leaves |
| `StreakDayLogSheet` | `feature/streak/StreakDayLogSheet.kt` | Owns sheet state (`selectedId`, `input`, `mode`, `phase`, `verdict`) |
| `StreakDayLogBookRow` | `feature/streak/StreakDayLogBookRow.kt` | Stateless radio row (iOS `bookRow`) |
| `StreakDayLogPagesStepper` | `feature/streak/StreakDayLogPagesStepper.kt` | Value, slider, jump buttons, error (iOS `pagesReadStepper`) |
| `StreakDayLogPreviewCard` | `feature/streak/StreakDayLogPreviewCard.kt` | From/to preview (iOS `previewCard`) |
| `ScaleToFitText` | `ui/components/ScaleToFitText.kt` | Promoted design-system helper |

Day-log leaves: `StreakDayLogClock`, `StreakDayLogMode`, `StreakDayLabel`.

Non-UI: `StreakPresentation.kt`, `StreakDayLogPresentation.kt`, `StreakDayLogValidation.kt`, `StreakDayKind.kt`, `DayLogPhase.kt`.

## Android vs iOS differences (recorded, not fixed)
- iOS keeps Home and Streak views in flat files; Android now has a dedicated `feature/streak` package.
- Android day-log sheet is a Material `ModalBottomSheet` with a slider; iOS uses a stepper-style control.
