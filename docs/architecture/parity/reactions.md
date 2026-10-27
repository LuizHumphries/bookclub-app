# Reactions (iOS and Android)

iOS `app-ios/Bookclub/Features/Reactions/` and Android `feature/reactions`. The view, route model,
domain model, and most leaf files are paired. The inventory below also records real source-shape
differences and stale Android duplicates explicitly; those are not approved platform exceptions.
Compose uses snapshot state and native dialogs/sheets, while SwiftUI uses Observation and sheet
modifiers.

## Layout

| Slot | iOS | Android |
| --- | --- | --- |
| Screen | `ReactionsView` | `ReactionsView` |
| State and actions | `State/ReactionsModel` (`@Observable`; the view owns it as `@State`, containers take it as `let`/`@Bindable`) | `state/ReactionsModel` (Compose snapshot observation adapter; retained by the native navigation entry) |
| Components | `Components/` | `components/` |
| Composer | `Composer/` | `composer/` |
| Models and display helpers | `Models/` (`ReactionsFeedLogic`, composer enums, `PageReactionComposerSeed`, API types) | `models/` (feed logic, composer step, audience, seed, and `APIPageReaction`) |

`ReactionsView` takes `route`, `store`, `service`, optional viewer identity, optional initial Club snapshot/feed data, expanded section IDs, and the initial Club-load switch on both platforms. Compose retains the model for the route lifetime and binds `BookclubCopy`, `BookclubToastCenter`, and native dismiss through composition locals.

The route model projects a restricted Club snapshot through the same localized `APIClub.visibleName(restrictedFallback:)` policy as Club detail. The header consumes that model value directly. Audience eligibility rejects a newly restricted detail even when the list summary was cached before restriction; raw names remain available to transport and authorized editing. Native rendering/share-payload proof is recorded with the integration evidence rather than inferred from the source inventory.

## Props

Paired feature leaves keep the same inputs and actions. Compose uses `LazyListScope` extensions to place the same controls/feed sections in the page; this is the list-building adapter for SwiftUI's view composition. The screen's local copy/environment values are adapted to the paired `BookclubCopy` model binding.

Reaction writes outlive navigation on both platforms. Android uses the session host task scope for publishing, audience changes, deletion, and hiding; view-only loading remains tied to the screen.

## Component parity

```parity
ios: Features/Reactions
android: feature/reactions
ReactionsView <-> ReactionsView
ReactionsModel <-> ReactionsModel
APIPageReaction <-> APIPageReaction
ReactionsJumpSheet <-> ReactionsJumpDialog
ReactionsClubPickerSheet <-> ReactionsClubPickerDialog
ReactionAudienceSheet <-> PageReactionAudienceDialog
PageReactionComposerSheet <-> PageReactionComposerDialog
PageReactionPersonalizedClubPicker <-> PageReactionPersonalizedClubPickerDialog
PageReactionComposerContentSummary <-> PageReactionDraftSummary
PageReactionComposerEmojiPicker <-> PageReactionComposerEmojiPicker
PageReactionComposerToolButtons <-> PageReactionComposerToolButtons
PageReactionComposerReviewSection <-> PageReactionReviewCard
MergedReactionSectionHeader <-> MergedReactionSectionHeader
PageReactionComposerAudienceChoice <-> PageReactionComposerAudienceChoice
PageReactionComposerAudienceStep <-> PageReactionComposerAudienceStep
PageReactionComposerBackButton <-> PageReactionComposerBackButton
PageReactionComposerCloseButton <-> PageReactionComposerCloseButton
PageReactionComposerComposeStep <-> PageReactionComposerComposeStep
PageReactionComposerFooter <-> PageReactionComposerFooter
PageReactionComposerHeader <-> PageReactionComposerHeader
PageReactionComposerPagesStep <-> PageReactionComposerPagesStep
PageReactionComposerReviewStep <-> PageReactionComposerReviewStep
PageReactionComposerStepCounter <-> PageReactionComposerStepCounter
PageReactionDeleteDialog <-> PageReactionDeleteDialog
PageReactionNumberField <-> PageReactionNumberField
PageReactionRowItems <-> PageReactionRowItems
PageReactionRowView <-> PageReactionRowView
ReactionGlyph <-> ReactionGlyph
ReactionScopeTab <-> ReactionScopeTab
ReactionSparkleBurst <-> ReactionSparkleBurst
ReactionsAddAction <-> ReactionsAddAction
ReactionsControlsBar <-> ReactionsControlsBar
ReactionsControlsItem <-> ReactionsControlsItem
ReactionsEmptyState <-> ReactionsEmptyState
ReactionsErrorItems <-> ReactionsErrorItems
ReactionsExactPageEmptyState <-> ReactionsExactPageEmptyState
ReactionsFeedItems <-> ReactionsFeedItems
ReactionsHeader <-> ReactionsHeader
ReactionsJumpControl <-> ReactionsJumpControl
ReactionsLoadingState <-> ReactionsLoadingState
ReactionsPrivacyControl <-> ReactionsPrivacyControl
ReactionsScopeSelector <-> ReactionsScopeSelector
ReactionsShowAllAction <-> ReactionsShowAllAction
ReactionsSortControl <-> ReactionsSortControl
ReactionsUtilityControl <-> ReactionsUtilityControl
ReactionsSheets <-> ReactionsDialogs
ReactionsReportSheets <-> ReactionsReportSheets
ios-only: ReactionsUtilityLayout - SwiftUI custom Layout (side by side, stacked at accessibility sizes); Compose measures the same breakpoint with BoxWithConstraints inside ReactionsControlsBar
ios-only: PageReactionComposerReviewContentSection - iOS wraps the content summary in a slot section; Android PageReactionReviewCard carries the same Edit action directly
android-only: AudienceChoice - stale unreferenced Android file; not a platform adapter and should be removed or reconciled
android-only: PageReactionAudienceChoice - Compose choice row extracted from the iOS ReactionAudienceSheet implementation; this is a source decomposition difference, not a Compose requirement
android-only: ClubReactionsCard - stale duplicate; the active shared Android component is feature/clubs/vault/ClubReactionsCard.kt, matching the iOS Clubs vault owner
android-only: StaticClubReactionLabel - stale duplicate used only by the stale Reactions ClubReactionsCard copy; not a platform adapter
android-only: ReactionActionButton - standalone Compose row-action component; iOS keeps equivalent button styling inline in ReactionRow, a source decomposition difference
android-only: PageReactionContentView - Compose content-kind switch; iOS keeps the same switch inline in PageReactionRowView, a source decomposition difference
android-only: PageReactionComposerFrame - Compose Dialog and ModalBottomSheet chrome; iOS uses the shared .bookclubSheet modifier, a native presentation adapter
android-only: PageReactionComposerBody - Compose step switch extracted from the Dialog; iOS keeps the switch in PageReactionComposerSheet, a source decomposition difference
```

## Verification

- The route-local model owns personal and Club feeds, filters, mutations, and report-sheet state. The Android API response model is one `APIPageReaction` for both endpoints, matching iOS; optional author/profile fields and omitted default arrays/flags follow the production serializer's nullable/default decoding, while page numbers and required identity/timestamp/visibility fields remain required.
- Compose's `ModalBottomSheet` and Dialog are native presentation adapters for the corresponding SwiftUI modifiers. `SafetyReportSheet` receives the typed target and Club contract service directly; the route model keeps presentation state. Android's `ReactionsReportSheets` owns page-reaction presentation. The iOS modifier also declares a shared-note branch, but its `reportAnnotation` and `isShowingReport` state have no current writer; shared ClubBook note reports are presented by Android's ClubVault route.
- Both clients enforce the same 200 Swift-character (grapheme-cluster) validation before sending. The API independently counts Unicode code points, so a composed sequence can pass client validation and receive `PAGE_REACTION_TOO_LONG` from the server. This is a common client/server contract mismatch; the Android client preserves the backend's 400 response rather than changing API or iOS behavior.

## Known size exceptions

See `scripts/architecture/file_size_baseline.json`; the migrated screen is `ReactionsView.kt`.
