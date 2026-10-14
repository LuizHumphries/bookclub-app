# iOS Reactions componentization

Scope: `ReactionsView` in `app-ios/Bookclub/Features/Reactions/` split into stateless components with no behavior, copy, layout, animation or accessibility change. Android counterpart: `reactions-android.md`.

## Host files

| File | Contents |
| --- | --- |
| `ReactionsView.swift` | Route owner: `@State`, init, derived projections (rows, page reactions, feed sections, scope validity, club name) |
| `ReactionsView+Body.swift` | Thin `body` and the `ReactionsSheets`, `ReactionsReportSheets`, `ReactionsDeleteDialogs` wiring |
| `ReactionsView+Controls.swift` | Wiring of hero, privacy/sort/jump controls and the add button; feed `content`; scope selection; audience option loading |
| `ReactionsView+Actions.swift` | Audience edit, delete, hide, report, apply audience, save reaction, select club |
| `ReactionsView+Loading.swift` | Owner and Club loading (unchanged) |

Host members that were `private` (popover state removed from the host) stay internal so extensions compile; the inline sheet closures (apply audience, save reaction, select club) moved from the body into host actions unchanged.

## UI components (`Components/`)

| Component | Props |
| --- | --- |
| `ReactionsHeroStage` | `title`, `bookTitle`, `clubName`, `backLabel`, `onBack`, `scopeSelector` slot |
| `ReactionsScopeSelector` | `scope`, `yoursLabel`, `clubLabel`, `onSelect` |
| `ReactionsUtilityLabel` | `icon`, `title`, `showsDisclosure` |
| `ReactionsPrivacyControl` | `selection`, `copy`, `isEnabled`, `showsDisclosure`, `onSelect` (owns popover state) |
| `ReactionsSortControl` | `sort`, `copy`, `onSelect` (owns popover state) |
| `ReactionsJumpControl` | `label`, `isDisabled`, `onTap` |
| `ReactionAddButton` | `label`, `isDisabled`, `sparkleTrigger`, `onAdd` |
| `ReactionsSheets` (modifier) | sheet bindings, `copy`, `totalPages`, `exactPage`, `clubOptions`, audience state, `composerPageCount`, `composerSaveError`, `onJump`, `onShowAll`, `onSelectClub`, `onApplyAudience`, `onRetryAudience`, `onPublish` |
| `ReactionsReportSheets` (modifier) | report bindings, `noteTarget`, `pageReactionTarget`, `service` |
| `ReactionsDeleteDialogs` (modifier) | dialog bindings, `copy`, confirm/cancel closures |
| Existing: `ReactionsFeedView`, `ReactionsRowView`, `PageReactionRowView`, `PageReactionMediaView`, `ReactionSparkleBurst`, `ReactionsPickers`, `ReactionsStateViews` | unchanged |

## Verification

- Throwaway before/after snapshot test of `ReactionsView` (en-US/pt-BR, light/dark, PNG plus accessibility dump; yours, empty, no viewer, club only, both scopes, expanded sections, unloaded annotations; 64 captures): byte-identical and deterministic.
- Full `xcodebuild test` matches the known baseline.

## iOS/Android differences

None introduced.
