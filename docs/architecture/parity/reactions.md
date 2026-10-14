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

## Composer (`Composer/`)

`PageReactionComposerSheet` keeps its struct declaration, props and seed. It is the state holder for the four-step flow (audience, pages, compose, review); the step content and chrome are stateless components with value and closure props.

| Host file | Contents |
| --- | --- |
| `PageReactionComposerSheet.swift` | Props, `@State`, init, validation and `content` derivation |
| `+Body.swift` | Thin `body` (header, notices, step switch, footer inset, change handlers, importer, picker sheet), advance/publish and audience selection |
| `+Steps.swift` | Maps host state to `audienceStep`, `pagesStep`, `composeStep` |
| `+Review.swift` | `reviewStep` and the audience summary |
| `+Media.swift` | GIF import, photo loading (generation guard) and media removal applied to the draft state |

| Component (`Composer/Components/`) | Props |
| --- | --- |
| `PageReactionComposerHeader` | `title`, `progressLabel`, `showsBack`, `isAccessibilitySize`, `backLabel`, `dismissLabel`, `onBack`, `onDismiss` |
| `PageReactionComposerBackButton` / `PageReactionComposerCloseButton` | `label`, `onBack` / `onDismiss` |
| `PageReactionComposerStepCounter` | `label` |
| `PageReactionComposerFooter` | `label`, `identifier`, `isLoading`, `isEnabled`, `onTap` |
| `PageReactionComposerAudienceStep` | `copy`, `audience`, `hasAudienceOptions`, `audienceOptionsLoading`, `audienceOptionsLoaded`, `audienceOptionsError`, `selectedClubNames`, `onSelect`, `onRetryAudience` |
| `PageReactionComposerAudienceChoice` | `title`, `detail`, `icon`, `accent`, `identifier`, `isSelected`, `onTap` |
| `PageReactionComposerPagesStep` | `copy`, `pageCount`, `isInvalid`, `startPage` binding |
| `PageReactionComposerComposeStep` | `copy`, `mediaData`, `isAnimatedMedia`, `isLoadingMedia`, `text`, `altText`, `photoItem` bindings, `focusedField`, `onAddGIF`, `onRemoveMedia` |
| `PageReactionComposerToolButtons` | `copy`, `photoItem` binding, `onAddGIF` |
| `PageReactionComposerMediaPill` | `title`, `icon`, `accent` |
| `PageReactionComposerMediaPreview` | `data`, `isAnimated`, `accessibilityText`, `removeLabel`, `onRemove` |
| `PageReactionComposerReviewStep` | `copy`, `audienceSummary`, `pageSummary`, `content`, `mediaData`, `isAnimatedMedia`, `onEdit` |
| `PageReactionComposerReviewSection` | `title`, `value`, `editLabel`, `onEdit` |
| `PageReactionComposerReviewContentSection` | `title`, `editLabel`, `onEdit`, `summary` slot |
| `PageReactionComposerContentSummary` | `copy`, `content`, `mediaData`, `isAnimatedMedia` |

`PageReactionComposerMedia` (non-UI) holds the scalar limit, single-emoji detection, MIME sniffing and photo normalization that were methods on the sheet. `PageReactionComposerField` replaces the nested `Field` enum (a `typealias` remains on the sheet). The unused private `contentAccessibilitySummary` helper was dropped. `focusedField` stays a host `@FocusState` and is passed as a binding.

## Verification

- Throwaway before/after snapshot test of `ReactionsView` (en-US/pt-BR, light/dark, PNG plus accessibility dump; yours, empty, no viewer, club only, both scopes, expanded sections, unloaded annotations; 64 captures): byte-identical and deterministic.
- Throwaway before/after snapshot test of `PageReactionComposerSheet` (en-US/pt-BR, light/dark, PNG plus accessibility dump; audience states including loading, error, empty and personalized, pages empty/invalid/valid, compose empty/text/media, review text/emoji/media/saving, accessibility text size; 152 captures): byte-identical and deterministic.
- Full `xcodebuild test` matches the known baseline.

## iOS/Android differences

None introduced.
