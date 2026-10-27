# Community Notes parity

The iOS implementation in `Features/CommunityNotes` defines the Android implementation in
`feature/communitynotes`. Both show anonymous Reviews only. Neither response model contains
an author, avatar, or Club identity.

`BookCommunityNotesSection(bookID)` reads the optional `BookCommunityServices` pair from the
native environment and renders nothing without it. `CommunityNotesSection(bookID, services)`
owns the book's `CommunityNotesModel`, selected full Review, report target, and all-Reviews
sheet. It fetches five Reviews for the preview and opens the sheet from that cached page;
opening the sheet does not issue another GET.

| Component | Public inputs on both platforms |
| --- | --- |
| BookCommunityNotesSection | bookID |
| CommunityNotesSection | bookID, services |
| CommunityNotesInlineContent | model, inlineCount, copy, onSeeMore, onOpenReview, onReport |
| CommunityNoteRow | note, isFull, copy, onOpenReview, onReport |
| CommunityNotesAllSheet | model, copy, onDone, onOpenReview, onReport |
| CommunityNotesReviewSheet | note, copy, onDone, onReport |
| CommunityNotesPager | page, pageCount, isLoading, copy, onPrevious, onNext |
| CommunityNotesSeeMoreButton | copy, action |

The model owns independent preview and sheet projections, stale-response generations, deduplication,
five-item pagination, the 1,000-page endpoint cap, shrinking-total clamping, and terminal NOT_FOUND
handling. A failed sheet request preserves the last successful page. Resetting the sheet invalidates
an older in-flight page. The former global Controller, app-state map, and app-wide actions are removed.

The six components live in `Components` / `components`. Both platforms use the same preview count,
Unicode scalar truncation, fade metric, copy, tags, report visibility, and actual-content-fit pager
fallback. Full Reviews provide text selection and omit the list report button.

Native adaptations are limited to presentation and state lifetime: Compose Dialog windows stack
directly; SwiftUI attaches child sheets to the top presenter. Android's per-navigation-entry
ViewModelStore retains the model while a child destination is pushed. A per-sheet native dismissal
preference implements SwiftUI's interactive-dismissal lock while a report is submitting.

```parity
ios: Features/CommunityNotes
android: feature/communitynotes
BookCommunityNotesSection <-> BookCommunityNotesSection
CommunityNotesSection <-> CommunityNotesSection
CommunityNotesInlineContent <-> CommunityNotesInlineContent
CommunityNoteRow <-> CommunityNoteRow
CommunityNotesSeeMoreButton <-> CommunityNotesSeeMoreButton
CommunityNotesAllSheet <-> CommunityNotesAllSheet
CommunityNotesPager <-> CommunityNotesPager
CommunityNotesReviewSheet <-> CommunityNotesReviewSheet
CommunityNotesModel <-> CommunityNotesModel
CommunityNote <-> CommunityNote
CommunityNotesPage <-> CommunityNotesPage
BookCommunityServices <-> BookCommunityServices
SafetyReportTarget+Identifiable <-> SafetyReportTarget+Identifiable
```

Owner tests cover held stale replies, sheet reset without another fetch, deduplication, paging
coalescence, smaller totals, endpoint limits, and terminal NOT_FOUND. Integrated build and native
screen verification remain required before release; a source pairing count is not behavioral proof.
