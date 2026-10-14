# Community notes (Android)

Package `com.bookclub.app.feature.communitynotes`; one composable per file, the section was split further to match iOS; see `community-notes.md` for the pairing.

| Composable | File |
| --- | --- |
| `CommunityNotesSection` | `CommunityNotesSection.kt` |
| `CommunityNotesInlineContent` | `CommunityNotesInlineContent.kt` |
| `CommunityNotesKindPicker` (was `CommunityKindTabs`) | `CommunityNotesKindPicker.kt` |
| `CommunityNotesSeeMoreButton` | `CommunityNotesSeeMoreButton.kt` |
| `CommunityNotesAllSheet` | `CommunityNotesAllSheet.kt` |
| `CommunityNotesPager` | `CommunityNotesPager.kt` |
| `CommunityNotesReviewSheet` | `CommunityNotesReviewSheet.kt` |
| `CommunityNoteRow` | `CommunityNoteRow.kt` |
| `ShareWithCommunityToggle` | `ShareWithCommunityToggle.kt` |
| preview constants, `bottomFade` | `CommunityNotesPresentation.kt` |

`CommunityNotesSection` (about 220 lines) still owns the list state; no behavior, copy, layout or accessibility change.
