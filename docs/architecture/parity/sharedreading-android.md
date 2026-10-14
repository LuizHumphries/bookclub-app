# Shared reading (Android)

Package `com.bookclub.app.feature.sharedreading`; verbatim split of `SharedReadingScreen.kt`, `SharedReadingSelection.kt` and `ClubSharedReadingSections.kt` (verify_split: 0 removed, 0 added), one composable or presentation type per file, 43 files, largest `SharedReadingScreen.kt` (about 310 lines).

| Area | Files |
| --- | --- |
| Screen and dialogs | `SharedReadingScreen`, `SharedReadingCompletionDialog`, `SharedReadingScheduleDialog`, `SharedReadingParticipantSelectionSheet`, `SharedReadingLoadingState`, round cards and actions |
| Selection | `SharedReadingSelectionSheet`, `SharedReadingSetupDialog`, `SharedReadingManualPicker`, `SharedReadingRandomDraw`, `SharedReadingDrawStage`, `SharedReadingDurationPicker`, `DurationPreset`, `SelectionIcon` and friends |
| Club book sections | `SharedReadingClubBooksSection`, `SharedReadingSelectedBookCard`, `SharedReadingPollCard`, `SharedReadingWaitingCard`, poll setup dialog/content |
| Non-UI | `SharedReadingPresentation.kt`, `SharedReadingPollCandidates.kt`, `ClubSharedReadingPresentation.kt`, presentation types |

No behavior, copy, layout or accessibility change. The Literary backdrop parity assertion reads `feature/sharedreading/SharedReadingScreen.kt`.
