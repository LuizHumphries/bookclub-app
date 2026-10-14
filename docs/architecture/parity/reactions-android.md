# Reactions (Android)

Android counterpart of the iOS `Features/Reactions/{Components,Composer}` layout. Package `com.bookclub.app.feature.reactions` (one composable per file, named after it; behavior, copy, layout and accessibility unchanged).

| Area | Files |
| --- | --- |
| Screen | `ReactionsScreen.kt` (thin state owner and composition), `ReactionsFeedLogic.kt` (row projection, total pages, club context validation; iOS `ReactionsFeedLogic.swift`), `ReactionsEffects.kt`, `ReactionsSubmissionState.kt`, `ReactionsControlsItem.kt`, `ReactionsErrorItems.kt`, `ReactionsFeedItems.kt`, `ReactionRowItems.kt`, `PageReactionRowItems.kt`, `ReactionsHeader.kt`, `ReactionsControlsBar.kt`, `ReactionsAddAction.kt` |
| States and dialogs | `ReactionsEmptyState.kt`, `ReactionsExactPageEmptyState.kt`, `ReactionsLoadingState.kt`, `ReactionsClubPickerDialog.kt`, `ReactionsJumpDialog.kt`, `ReactionsDeleteDialog.kt`, `PageReactionDeleteDialog.kt`, `ReactionAudienceDialog.kt`, `PageReactionAudienceDialog.kt`; shared `ui/components/BookclubRetryNotice.kt` |
| Pickers and rows | `ReactionsPrivacyControl`, `ReactionsSortControl`, `ReactionsJumpControl`, `ReactionRow.kt`, `PageReactionRowView.kt`, `PageReactionMediaView.kt`, `MergedReactionSectionHeader.kt` |
| Composer | `PageReactionComposerDialog.kt` (step state owner), per-step and per-leaf files, `PageReactionComposerPresentation.kt` |
| Non-UI | `ReactionPresentation.kt`, `PageReactionMediaImport.kt`, `PageReactionMediaDecoding.kt`, `PageReactionAnimatedDrawable.kt`, `PageReactionRowPresentation.kt`, `PageReactionsController.kt` |

## Known size exceptions
- `PageReactionComposerDialog.kt` remains baselined until its sections are extracted.

## Android vs iOS differences (recorded, not fixed)
- iOS splits the composer into Body/Media/Review/Steps files; Android keeps the step host in `PageReactionComposerDialog.kt`.
