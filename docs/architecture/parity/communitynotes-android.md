# Community notes (Android)

Package `com.bookclub.app.feature.communitynotes`; one composable per file, verbatim move (verify_split: 0 removed, 0 added).

| Composable | File |
| --- | --- |
| `CommunityNotesSection` | `CommunityNotesSection.kt` |
| `CommunityKindTabs` | `CommunityKindTabs.kt` |
| `CommunityNoteRow` | `CommunityNoteRow.kt` |
| `ShareWithCommunityToggle` | `ShareWithCommunityToggle.kt` |
| preview constants, `bottomFade` | `CommunityNotesPresentation.kt` |

`CommunityNotesSection` (about 220 lines) still owns the list state; no behavior, copy, layout or accessibility change.
