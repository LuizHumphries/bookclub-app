# Community notes parity manifest (iOS)

Anonymous "Notes from readers" for a book live in `app-ios/Bookclub/Features/CommunityNotes/`.
Type names are unchanged from the pre-split `CommunityNotes.swift`. Types that were `private`
(`BookCommunityServicesKey`) are internal only where their file needs it. Closure props end in `()`.

## Models, state

| Type | File |
| --- | --- |
| `CommunityNote`, `CommunityNotesPage` | `Models/<Type>.swift` (moved earlier with Search) |
| `BookCommunityServices`, environment key and `bookCommunityServices` value | `Models/BookCommunityServices.swift` |
| `CommunityShareRules`, `UserBookAnnotationVisibility.isSharable` | `Models/CommunityShareRules.swift` |
| `SafetyReportTarget: Identifiable` | `Models/SafetyReportTarget+Identifiable.swift` |
| `CommunityNotesModel` | `State/CommunityNotesModel.swift` |

## UI components

| Type | File | Props |
| --- | --- | --- |
| `BookCommunityNotesSection` | `BookCommunityNotesSection.swift` | `bookID` |
| `CommunityNotesSection` | `CommunityNotesSection.swift` | `services` (owns models, tab and sheet state) |
| `CommunityNotesInlineContent` (new) | `Components/` | `noteModel`, `reviewModel`, `tab`, `inlineCount`, `copy`, `onSeeMore()`, `onOpenReview(note)`, `onReport(note)` |
| `CommunityNoteRow` (new) | `Components/` | `note`, `isFull`, `copy`, `onOpenReview(note)`, `onReport(note)` |
| `CommunityNotesKindPicker` (new) | `Components/` | `tab`, `copy` |
| `CommunityNotesPager` (new) | `Components/` | `page`, `pageCount`, `isLoading`, `copy`, `onPrevious()`, `onNext()` |
| `CommunityNotesSeeMoreButton` (new) | `Components/` | `copy`, `action()` |
| `CommunityNotesAllSheet` (new) | `Components/` | `model`, `tab`, `copy`, `onDone()`, `onOpenReview(note)`, `onReport(note)` |
| `CommunityNotesReviewSheet` (new) | `Components/` | `note`, `copy`, `onDone()`, `onReport(note)` |

The report and review sheets stay attached by `CommunityNotesSection` so a report presents from
whichever sheet is on top.

## Verification

Before/after snapshots (en-US and pt-BR, light and dark; PNG plus accessibility dump) of the inline
notes and reviews, empty, error, the all-notes sheet (notes and reviews) and the opened review
sheet were byte identical.

## iOS and Android differences noticed (not fixed)

- Not compared line by line with Android `CommunityNotesSection.kt` in this pass.
