# Reactions (Android)

Android counterpart of the iOS `Features/Reactions/{Components,Composer}` layout. Package `com.bookclub.app.feature.reactions` (one composable per file, named after it; behavior, copy, layout and accessibility unchanged).

| Area | Files |
| --- | --- |
| Screen | `ReactionsScreen.kt` (thin state owner and composition), `ReactionsDialogs.kt` (dialog layer; state stays in the screen), `ReactionsFeedLogic.kt` (row projection, total pages, club context validation; iOS `ReactionsFeedLogic.swift`), `ReactionsEffects.kt`, `ReactionsSubmissionState.kt`, `ReactionsControlsItem.kt`, `ReactionsErrorItems.kt`, `ReactionsFeedItems.kt`, `ReactionRowItems.kt`, `PageReactionRowItems.kt`, `ReactionsHeader.kt`, `ReactionsControlsBar.kt`, `ReactionsAddAction.kt` |
| States and dialogs | `ReactionsEmptyState.kt`, `ReactionsExactPageEmptyState.kt`, `ReactionsLoadingState.kt`, `ReactionsClubPickerDialog.kt`, `ReactionsJumpDialog.kt`, `ReactionsDeleteDialog.kt`, `PageReactionDeleteDialog.kt`, `ReactionAudienceDialog.kt`, `PageReactionAudienceDialog.kt`; shared `ui/components/BookclubRetryNotice.kt` |
| Pickers and rows | `ReactionsPrivacyControl`, `ReactionsSortControl`, `ReactionsJumpControl`, `ReactionRow.kt`, `PageReactionRowView.kt`, `PageReactionMediaView.kt`, `MergedReactionSectionHeader.kt` |
| Composer | `PageReactionComposerDialog.kt` (state, launchers, effects, composition); `PageReactionComposerFrame.kt`, `PageReactionComposerHeader.kt` (+ `BackButton`, `StepCounter`, `CloseButton`), `PageReactionComposerBody.kt`, `PageReactionComposerFooter.kt`; steps `PageReactionComposer{Audience,Pages,Compose,Review}Step.kt`; leaves `PageReactionComposerMediaPill.kt`, `PageReactionComposerAudienceChoice.kt`; `PageReactionComposerPresentation.kt` |
| Non-UI | `ReactionPresentation.kt`, `PageReactionMediaImport.kt`, `PageReactionMediaDecoding.kt`, `PageReactionAnimatedDrawable.kt`, `PageReactionRowPresentation.kt`, `PageReactionsController.kt`, `PageReactionAudienceController.kt`, `PageReactionMutationWriter.kt`, `PageReactionsControllers.kt` (composition root; save/delete, audience/hide, shared mutation writer) |

## Known size exceptions
None.

## Android vs iOS differences (recorded, not fixed)
- iOS has no `Frame`/`Body` composables (the sheet `body` composes `BookclubPage`, header and footer inset directly) and keeps state in `PageReactionComposerSheet`, while Android hoists it into `PageReactionComposerDialog.kt`. Header, BackButton, StepCounter, CloseButton, Footer, the four step views, AudienceChoice and MediaPill share names and props; iOS also has `ToolButtons`, `MediaPreview`, `ReviewSection`, `ReviewContentSection` and `ContentSummary`.
