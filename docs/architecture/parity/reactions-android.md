# Reactions (Android)

Android counterpart of the iOS `Features/Reactions/{Components,Composer}` layout. Package `com.bookclub.app.feature.reactions` (one composable per file, named after it; behavior, copy, layout and accessibility unchanged).

| Area | Files |
| --- | --- |
| Screen | `ReactionsScreen.kt` (state owner and dialogs), `ReactionsHeader.kt`, `ReactionsControlsBar.kt`, `ReactionsAddAction.kt` |
| Pickers and rows | `ReactionsPrivacyControl`, `ReactionsSortControl`, `ReactionsJumpControl`, `ReactionRow.kt`, `PageReactionRowView.kt`, `PageReactionMediaView.kt`, `MergedReactionSectionHeader.kt` |
| Composer | `PageReactionComposerDialog.kt` (step state owner), per-step and per-leaf files, `PageReactionComposerPresentation.kt` |
| Non-UI | `ReactionPresentation.kt`, `PageReactionMediaImport.kt`, `PageReactionMediaDecoding.kt`, `PageReactionAnimatedDrawable.kt`, `PageReactionRowPresentation.kt`, `PageReactionsController.kt` |

## Known size exceptions
- `ReactionsScreen.kt` and `PageReactionComposerDialog.kt` remain baselined: the remaining bodies are dense state-coupled dialog hosting that cannot be split without hoisting state (a logic change).

## Android vs iOS differences (recorded, not fixed)
- iOS splits the composer into Body/Media/Review/Steps files; Android keeps the step host in `PageReactionComposerDialog.kt`.
