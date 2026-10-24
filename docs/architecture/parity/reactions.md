# Reactions (iOS and Android)

iOS `app-ios/Bookclub/Features/Reactions/` and Android `feature/reactions`. One component per file, with the same name on both platforms wherever the platform allows it; behavior, copy, layout, animation and accessibility unchanged by the parity pass.

## Layout

| Slot | iOS | Android |
| --- | --- | --- |
| Screen | `ReactionsView` | `ReactionsScreen` |
| State and actions | `State/ReactionsModel` (`@Observable`; the view owns it as `@State`, containers take it as `let`/`@Bindable`) and `State/PageReactionComposerModel` | `state/ReactionsController`, `PageReactionsController`, `PageReactionAudienceController`, `PageReactionMutationWriter` |
| Components | `Components/` | `components/` |
| Composer | `Composer/` | `composer/` |
| Models and display helpers | `Models/` (`ReactionProjection`, `ReactionsFeedLogic`, composer enums, `PageReactionComposerSeed`, `PageReactionComposerMedia`, API types) | `models/` (presentations, media decoding and import, composer step, audience and seed) |

iOS sheets and Android dialogs are paired by role: `*Sheet` <-> `*Dialog`.

## Props

Leaves take pre-localized values plus closures on iOS and `copy`, `language` plus lambdas on Android. The containers (`ReactionsControlsItem`, `ReactionsFeedItems`) take the iOS `ReactionsModel`; the Android equivalents are `LazyListScope` extension functions that receive the same values from `ReactionsScreen` and the controller. Identical prop lists are not possible: Android reads state from the controller and calls `BookclubActions`; iOS binds to the model.

## Component parity

```parity
ios: Features/Reactions
android: feature/reactions
ReactionsView <-> ReactionsScreen
ReactionsJumpSheet <-> ReactionsJumpDialog
ReactionsClubPickerSheet <-> ReactionsClubPickerDialog
ReactionAudienceSheet <-> ReactionAudienceDialog
PageReactionComposerSheet <-> PageReactionComposerDialog
PageReactionPersonalizedClubPicker <-> PageReactionPersonalizedClubPickerDialog
PageReactionComposerContentSummary <-> PageReactionDraftSummary
ios-only: PageReactionComposerEmojiPicker - single emoji slot palette replacing media pickers; Android port pending (2.5C)
ios-only: PageReactionComposerToolButtons - iOS wraps the emoji slot button under the text field; Android port pending (2.5C)
android-only: PageReactionPickedMediaPreview - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
PageReactionComposerReviewSection <-> PageReactionReviewCard
MergedReactionSectionHeader <-> MergedReactionSectionHeader
PageReactionComposerAudienceChoice <-> PageReactionComposerAudienceChoice
PageReactionComposerAudienceStep <-> PageReactionComposerAudienceStep
PageReactionComposerBackButton <-> PageReactionComposerBackButton
PageReactionComposerCloseButton <-> PageReactionComposerCloseButton
PageReactionComposerComposeStep <-> PageReactionComposerComposeStep
PageReactionComposerFooter <-> PageReactionComposerFooter
PageReactionComposerHeader <-> PageReactionComposerHeader
android-only: PageReactionComposerMediaPill - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
PageReactionComposerPagesStep <-> PageReactionComposerPagesStep
PageReactionComposerReviewStep <-> PageReactionComposerReviewStep
PageReactionComposerStepCounter <-> PageReactionComposerStepCounter
PageReactionDeleteDialog <-> PageReactionDeleteDialog
android-only: PageReactionMediaView - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
PageReactionNumberField <-> PageReactionNumberField
PageReactionRowItems <-> PageReactionRowItems
PageReactionRowView <-> PageReactionRowView
ReactionGlyph <-> ReactionGlyph
android-only: ReactionRow - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
android-only: ReactionRowItems - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
ReactionScopeTab <-> ReactionScopeTab
ReactionSparkleBurst <-> ReactionSparkleBurst
ReactionsAddAction <-> ReactionsAddAction
ReactionsControlsBar <-> ReactionsControlsBar
ReactionsControlsItem <-> ReactionsControlsItem
android-only: ReactionsDeleteDialog - Android port pending (2.5C): iOS 2.5B removed Notes and media; see reviews-reactions.md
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
ios-only: ReactionsSheets - SwiftUI presenter modifier (.sheet on the host view); Compose shows the Jump, Club picker, audience and composer dialogs through ReactionsDialogs hosted by ReactionsScreen, so there is no host-view modifier to pair
ios-only: ReactionsReportSheets - SwiftUI presenter modifier for the two safety report sheets; Compose reports through BookclubActions.reportSafetyConcern with no sheet of its own
ios-only: ReactionsUtilityLayout - SwiftUI custom Layout (side by side, stacked at accessibility sizes); Compose measures the same breakpoint with BoxWithConstraints inside ReactionsControlsBar
ios-only: PageReactionComposerReviewContentSection - iOS wraps the content summary in a slot section; Android PageReactionReviewCard carries the same Edit action directly
android-only: ReactionsDialogs - Compose host that shows the Jump, Club picker, audience and delete dialogs from controller state; iOS attaches them as modifiers on ReactionsView
android-only: PageReactionAudienceDialog - iOS reuses one ReactionAudienceSheet for legacy rows and page reactions; Compose keeps a separate dialog for page reactions
android-only: AudienceChoice - Compose radio row used by ReactionAudienceDialog; iOS renders the choices inside ReactionAudienceSheet
android-only: PageReactionAudienceChoice - Compose radio row used by PageReactionAudienceDialog; same reason
android-only: ClubReactionsCard - Compose artwork card with a capsule label shared by the book-screen Reactions links (UserBook and Clubs vault); iOS draws that artwork inside each link component
android-only: StaticClubReactionLabel - Compose label with graphicsLayer shadow used by ClubReactionsCard; iOS uses SwiftUI shadow modifiers inline
android-only: ReactionActionButton - Compose circular press target with a painted disc for row actions; iOS uses a styled Button inside ReactionRow
android-only: PageReactionContentView - Compose switch over text, emoji and media content; iOS keeps it inside PageReactionRowView
android-only: PageReactionMediaMessage - Compose column with progress, message and retry for media states; iOS draws the same states inside PageReactionMediaView
android-only: PageReactionMediaDrawableView - Compose AndroidView host for animated drawables; SwiftUI shows GIFs through the native image view
android-only: PageReactionDraftMediaSummary - Compose media row of the review summary; iOS draws media inside PageReactionComposerContentSummary
android-only: PageReactionComposerFrame - Compose Dialog and ModalBottomSheet chrome; iOS uses the .bookclubSheet modifier
android-only: PageReactionComposerBody - Compose step switch split out of the Dialog; iOS keeps the switch in PageReactionComposerSheet
```

## Verification

- Throwaway before/after snapshots of the Reactions page (en-US/pt-BR, light/dark; yours and club scope, with and without reactions, expanded and collapsed sections, loading, empty) and of the page reaction composer steps on both platforms were compared with the pre-change captures.
- Sheets, dialogs, menus and the report flow are not reachable statically; they were checked by comparing attachment points, bindings, identifiers and labels with the original code.

## Known size exceptions

See `scripts/architecture/file_size_baseline.json`; `ReactionsScreen.kt` stays above the soft limit.
