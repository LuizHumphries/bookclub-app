# iOS UserBook componentization

Scope: `UserBookView` in `app-ios/Bookclub/Features/UserBook/` split into stateless components with no behavior, copy, layout, animation or accessibility change. Android counterpart: `userbook-android.md` (`feature/userbook`).

## Host files

| File | Contents |
| --- | --- |
| `UserBookView.swift` | State holder and thin `body`: missing page or content, tasks, finish-celebration overlay, `sheets` |
| `UserBookView+Content.swift` | Page composition (`content`), header (top bar, actions menu with its dialogs, summary), pending imported readings, delete-reading action |
| `UserBookView+Overview.swift` | Cover (zoom source), badges vocabulary, finished panel and history section wiring, reading period/duration helpers |
| `UserBookView+Progress.swift` | Progress panel wiring, menu actions/labels/symbols, `performMenuAction`, rating section |
| `UserBookView+Notes.swift` | Notes and Reviews section wiring, review card, reactions link |
| `UserBookView+NoteRows.swift` | Note rows, audience chip wiring, delete-note dialog, notes loading |
| `UserBookView+Sheets.swift` | `sheets` group, composer, audience editor, review and all-notes sheets, `presentComposer` |
| `UserBookView+Saving.swift` | Unchanged (`run`, `save`, `saveNote`, audience picker) |

`BookMenuAction` moved from a nested type to a top-level enum next to `PersonalBookMenu`. `reduceMotion` stays private; the unused `noteFirstLineHeight` scaled metric moved into `PersonalBookNoteCard`.

## UI components (`Components/`)

Names marked (A) also exist on Android with the same role; (iOS) are iOS-only splits.

| Component | Props |
| --- | --- |
| `PersonalBookMissing` (A) | `isInitialLoad`, `backLabel`, `loadingLabel`, `failedText`, `onBack` |
| `PersonalBookTopBar` (iOS) | `backLabel`, `onBack`, `menu` slot |
| `PersonalBookMenu` (A) | `items` (`PersonalBookMenuItem`), `isWorking`, `moreLabel`, `removeLabel`, `onAction`, `onRemove` |
| `PersonalBookCorrectCompletionDialog` (A, modifier) | `isPresented`, `title`, `confirmLabel`, `cancelLabel`, `message`, `onConfirm` |
| `PersonalBookRemoveDialog` (iOS, modifier) | same as above |
| `PersonalBookDeleteReadingDialog` (iOS, modifier) | above plus `canConfirm` |
| `PersonalBookDeleteNoteDialog` (A, modifier) | above plus `canConfirm`, `onCancel` |
| `PersonalBookSummary` (A) | `title`, `author`, `publisher`, `detailsLabel`, `detailsRoute`, `cover` and `badges` slots |
| `PersonalBookBadges` (iOS) | `statusLabel`, `isProgress`, `category` |
| `PersonalBookPendingImport` (iOS) | `title`, `message`, `confirmLabel`, `rejectLabel`, `isWorking`, `onConfirm`, `onReject` |
| `PersonalBookProgressCard` (A) | `hasStarted`, `currentPage`, `pageCount`, `updatePrompt`, `startPrompt`, `pageOfText`, `isWorking`, `onOpen` |
| `PersonalBookFinishedCard` (iOS) | `title`, `durationText`, `editableHint`, `readAgainLabel`, `didNotFinishLabel`, `isWorking`, `onReadAgain`, `onDidNotFinish` |
| `PersonalBookHistorySection` (A) | `title`, `items` (`PersonalBookHistoryItem`), `onDelete` |
| `PersonalBookRatingSection` (A) | `title`, `rating`, `onChange` (nil while working) |
| `PersonalBookReactionsLink` (A) | `userBookID`, `title`, `seeAllLabel` |
| `PersonalBookNotesSection` (A) | `heading`, `notesTabLabel`, `reviewsTabLabel`, `selectedTab`, `notesCard` and `reviewCard` slots |
| `PersonalBookNotesCard` (A) | load state flags, labels, `onRetry`, `onCreate`, `onViewMore`, `rows` slot |
| `PersonalBookAnnotationFooter` (iOS) | `writeLabel`, `writeID`, `viewMoreLabel`, `viewMoreID`, `isEnabled`, `onWrite`, `onViewMore` |
| `PersonalBookNoteCard` (A) | `text`, `accent`, `deleteLabel`, `isWorking`, `onDelete`, `audienceChip` slot |
| `PersonalBookAudienceChip` (iOS) | `label`, `symbol`, `accent`, `isDisabled`, `changeLabel`, `accessibilityValue`, `identifier`, `onTap` |
| `PersonalBookReviewPreview` (A) | `text`, `accent`, `fullHeight`, `isWorking`, `editHint`, `deleteLabel`, `onEdit`, `onDelete`, `audienceChip` and `footer` slots |
| `PersonalBookReviewEmpty` (A) | `emptyText`, `createLabel`, `canWrite`, `onCreate` |
| `PersonalBookReviewSheet` (A) | `title`, `text`, `editLabel`, `doneLabel`, `onEdit`, `onDone` |
| `PersonalBookAllNotesSheet` (A) | `title`, `writeLabel`, `doneLabel`, `hasEntry`, `onWrite`, `onDone`, `presentations`, `rows` slot |
| `PersonalBookAllNotesPresentations` (iOS, modifier) | `isShowingAudience`, `audience` slot, `deleteDialog` |
| `PersonalBookSheets` (iOS, modifier) | sheet bindings, `page`, `audience`, `allNotes`, `review`, `composer` slots |
| Existing: `PersonalBookLoadingState`, `BookPageSheet`, `BookNoteComposerSheet`, `UserBookNoteAudienceEditor`, `BookclubFinishViews` | unchanged |

## Verification

- Throwaway before/after snapshot test of `UserBookView` (en-US/pt-BR, light/dark, PNG plus accessibility dump; reading with many/few/no/unloaded notes, completed, paused, want to read, abandoned, missing initial/failed; 80 captures): identical to the baseline. One baseline capture (want-to-read pt-BR light) is flaky between identical runs; the after run matches the other baseline byte for byte.
- Not reachable statically: the Reviews tab, sheets and dialogs. Those were checked by line-by-line comparison with the original (same attachment points, bindings, identifiers and labels).
- Full `xcodebuild test` matches the known baseline.

## iOS/Android differences

None introduced.
