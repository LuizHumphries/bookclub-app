# User book / PersonalBook (iOS and Android)

iOS `app-ios/Bookclub/Features/UserBook/` and Android `feature/userbook`. One component per file with the same name on both platforms; behavior, copy, layout, animation and accessibility unchanged by the parity pass.

## Layout

| Slot | iOS | Android |
| --- | --- | --- |
| Screen | `UserBookView` | `UserBookScreen` |
| State and actions | `State/UserBookModel` (`@Observable`; the view owns it as `@State`, components take it as `@Bindable`) | `state/` controllers (`UserBookController`, `ReadingController`, notes, reactions, annotation writer, completion ledger) |
| Components | `Components/PersonalBook*` | `components/PersonalBook*` |
| Models and display helpers | `Models/` (`BookMenuAction`, `BookHistory`, `BookNotes`, API types) | `models/` (`BookMenuAction`, `BookHistory`, `BookNotes`) |
| Services | `Services/UserBookService*` | core/product |

Shared finish components live in the app-level component folders (`Bookclub/Components/BookclubFinish*`, `BookclubNookArtBackground` on iOS; `ui/components` on Android). Android `ClubVaultNoteSheet` moved to `feature/clubs/vault` to pair with iOS (see `clubs.md`).

## Props

Android leaves take the entry plus `copy`, `language` and actions; iOS leaves that are pure take pre-localized values plus closures, and the container components (`PersonalBookNoteRows`, `PersonalBookNotesCard`, `PersonalBookNotesSection`, `PersonalBookReviewPreview`, `PersonalBookAudienceChip`, `PersonalBookHeader`) take `entry`, `copy` and the `UserBookModel`. Identical prop lists are not possible: Android reads state from `BookclubUiState` and calls `BookclubActions`; iOS binds to the model.

Both platforms reconcile the account reading timezone before page-advance and completion writes.
The shared library mutation path covers Home, personal-book and Club-vault progress, including
historical `readAt` values. Partial dates and existing activity rows remain unchanged by timezone
updates; only future activity-day bucketing uses the new account zone.

## Component parity

```parity
ios: Features/UserBook
android: feature/userbook
UserBookView <-> UserBookScreen
ios-only: PersonalBookPlannedYearSection - planned-year menu on a Want-to-read book (testTag book.planned-year); Android port pending (2.11)
ios-only: ReviewEditorSheet - Review editor with 2,000-character counter and anonymous switch; Android port pending (2.5C)
ios-only: PersonalBookReviewSection - single Review section replacing Notes; Android port pending (2.5C)
ios-only: PersonalBookDeleteReviewDialog - destructive Review delete confirmation; Android port pending (2.5C)
android-only: BookNoteComposerSheet - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
BookPageSheet <-> BookPageSheet
android-only: PersonalBookAllNotesSheet - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
PersonalBookAnnotationFooter <-> PersonalBookAnnotationFooter
android-only: PersonalBookAudienceChip - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
PersonalBookBadges <-> PersonalBookBadges
PersonalBookCorrectCompletionDialog <-> PersonalBookCorrectCompletionDialog
android-only: PersonalBookDeleteNoteDialog - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
PersonalBookDeleteReadingDialog <-> PersonalBookDeleteReadingDialog
PersonalBookFinishedCard <-> PersonalBookFinishedCard
PersonalBookHeader <-> PersonalBookHeader
PersonalBookHistoryRow <-> PersonalBookHistoryRow
PersonalBookHistorySection <-> PersonalBookHistorySection
PersonalBookLoadingState <-> PersonalBookLoadingState
PersonalBookMenu <-> PersonalBookMenu
PersonalBookMissing <-> PersonalBookMissing
android-only: PersonalBookNoteCard - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
android-only: PersonalBookNoteRows - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
android-only: PersonalBookNotesCard - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
android-only: PersonalBookNotesSection - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
PersonalBookProgressCard <-> PersonalBookProgressCard
PersonalBookRatingSection <-> PersonalBookRatingSection
PersonalBookReactionsLink <-> PersonalBookReactionsLink
PersonalBookRemoveDialog <-> PersonalBookRemoveDialog
PersonalBookReviewEmpty <-> PersonalBookReviewEmpty
PersonalBookReviewPreview <-> PersonalBookReviewPreview
PersonalBookReviewSheet <-> PersonalBookReviewSheet
PersonalBookSummary <-> PersonalBookSummary
PersonalBookTopBar <-> PersonalBookTopBar
android-only: UserBookNoteAudienceEditor - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
ios-only: PersonalBookPendingImport - Android shows imported-reading confirmation inline in PersonalBookFinishedCard and the history row; iOS renders it as its own card above the progress panel
ios-only: PersonalBookSheets - SwiftUI presenter modifier (.sheet on the host view); Compose shows these through ProductSheet in sheets/BookSheet and local if-blocks in UserBookScreen, so there is no host-view modifier to pair
android-only: BookSheet - ProductSheet host: Compose shows book sheets (delete reading, remove) from AppState; iOS uses confirmationDialog modifiers
android-only: SheetColumn - Compose bottom-sheet column scaffold; iOS uses .bookclubSheet detents
android-only: PersonalBookSheetFrame - Nook ModalBottomSheet chrome shared by the Compose sheets; iOS uses the .bookclubSheet modifier
android-only: AnnotationKindTabs - Compose tab row; iOS uses a native segmented Picker inline in PersonalBookNotesSection
android-only: PersonalBookAudienceDialog - Compose Dialog with an effect-driven state holder; iOS presents UserBookNoteAudienceEditor as a .sheet
```

## Verification

- Throwaway before/after snapshots of the book screen (en-US/pt-BR, light/dark; reading with many/few/no/unloaded notes, completed, paused, want to read, abandoned, missing) on both platforms were compared with the pre-change captures.
- Sheets, dialogs and the Reviews tab are not reachable statically; they were checked by comparing attachment points, bindings, identifiers and labels with the original code.

## Known size exceptions

None.
