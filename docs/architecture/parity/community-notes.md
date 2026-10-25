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

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are
file stems. Android `CommunityNotesSection.kt` used to inline the whole section; it now matches
the iOS split and the leaves carry the iOS names and prop names.

| iOS | Android | Props (iOS / Android) |
| --- | --- | --- |
| `CommunityNotesSection` | `CommunityNotesSection` | `bookID`, `services` / `bookId`, `state`, `copy`, `actions`, `allowsReport` |
| `CommunityNotesInlineContent` | `CommunityNotesInlineContent` | `noteModel`, `reviewModel`, `tab`, `inlineCount`, `copy`, `onSeeMore()`, `onOpenReview`, `onReport`; Android adds `bookId`, `language`, `actions`, `allowsReport`, `onTabChange` |
| `CommunityNoteRow` | `CommunityNoteRow` | `note`, `isFull`, `copy`, `onOpenReview`, `onReport`; Android adds `language`, `allowsReport` |
| `CommunityNotesKindPicker` | `CommunityNotesKindPicker` | `tab`, `copy`; Android adds `language`, `onSelect` |
| `CommunityNotesSeeMoreButton` | `CommunityNotesSeeMoreButton` | `copy`, `action()`; Android adds `language` |
| `CommunityNotesAllSheet` | `CommunityNotesAllSheet` | `model`, `tab`, `copy`, `onDone()`, `onOpenReview`, `onReport`; Android adds `bookId`, `language`, `actions`, `allowsReport`, `onTabChange` |
| `CommunityNotesPager` | `CommunityNotesPager` | `page`, `pageCount`, `isLoading`, `copy`, `onPrevious()`, `onNext()`; Android adds `language` |
| `CommunityNotesReviewSheet` | `CommunityNotesReviewSheet` | `note`, `copy`, `onDone()`, `onReport`; Android adds `language` |
| `CommunityNotesModel` | `CommunityNotesController` | state holders (iOS `@Observable` model, Android controller behind `SessionViewModel`) |

```parity
ios: Features/CommunityNotes
android: feature/communitynotes
CommunityNotesSection <-> CommunityNotesSection
CommunityNotesInlineContent <-> CommunityNotesInlineContent
CommunityNoteRow <-> CommunityNoteRow
android-only: CommunityNotesKindPicker - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
CommunityNotesSeeMoreButton <-> CommunityNotesSeeMoreButton
CommunityNotesAllSheet <-> CommunityNotesAllSheet
CommunityNotesPager <-> CommunityNotesPager
CommunityNotesReviewSheet <-> CommunityNotesReviewSheet
CommunityNotesModel <-> CommunityNotesController
ios-only: BookCommunityNotesSection - reads the services from the SwiftUI environment; Android passes state and actions
android-only: CommunityNotesPresentation - preview counts and the bottom-fade modifier; iOS keeps the counts as statics on the section and fades with a mask
android-only: ShareWithCommunityToggle - iOS draws the share control inside UserBook's UserBookNoteAudienceEditor
```

Differences that stay by design:

- iOS hands reporting up as `onReport` and presents `SafetyReportSheet` from the section; Android
  has no report sheet here, the section forwards to `actions.reportSafetyConcern`.
- The iOS models own their load calls; Android leaves are stateless and call `actions`.
- iOS `CommunityNotesPager` is a `ViewThatFits`; Android always stacks the label above the buttons.
- Android shows the sheets only while the inline content shows notes (kept from the old inline
  code); iOS owns them unconditionally.

Android verification: before/after captures (`captureToImage` plus `printToString`; en-US and
pt-BR, light and dark; idle, not found, failed, empty, inline notes, inline reviews, opened review
sheet, all-notes sheet, next page) were byte identical. iOS was not changed.
