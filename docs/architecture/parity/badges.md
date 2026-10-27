# Badges source parity

The current iOS `Features/Badges` source is authoritative. Android now mirrors all twenty-five source files, including the actual Views, Components, Models, Services and State slots. The verified BadgesStore/BadgeService retain their account-scoped collection, queued award and durable seen-acknowledgement ownership. The old BadgesScreen/whole-app product projection/action bundle are retired, without a UI facade over that projection.

## Public UI contracts

| Type | Matching product inputs |
| --- | --- |
| `BadgesView` | `store` |
| `BadgeCollection` | `store`, `copy`, `dynamicTypeSize` (native font-scale value) |
| `BookclubAchievementTile` | `item`, `familyProgress`, `copy`, `focusOnAppear`, `onTap`; native modifier carries the parent grid constraint |
| `BookclubAchievementMedallion` | `item`, `copy`, `size`, optional `familyProgress`, `animatesOnAppear`, `continuouslyRotates`, `isInteractive` |
| `BadgeDetailSheet` | `item`, `familyProgress`, `copy` |
| `BadgeAwardModal` | `items`, `copy`, `animatesEntrance`, optional `onPageAppeared`, `onDone`, `onViewAll`; same single-item compatibility initializer |
| `BadgeAwardPage` | `item`, `copy`, `animatesEntrance` |
| `BadgeEntrance` | `itemID`, `animatesEntrance`, `onSparklesChanged`, `content` slot |
| `BadgeAwardSparkles` | `isVisible` |
| `BadgesFailureState`, `BadgesEmptyState`, `BadgesSessionLostState` | `copy` plus `retry` for the failure state only |
| `BadgesLoadingState`, `BadgeCollectionCounter`, `BadgeDecorativePreview` | `label`; `earned`, `total`, `accessibilityLabel`; `size` |

Collection grouping and canonical-family order live in the actual model concerns. Known families appear in product order; aliases coalesce while preserving item order, and unknown families remain visible after known groups in first-seen order. Collection count comes from the same Store, and loaded revalidation failure keeps rows with generic failure copy and an explicit retry. Empty and session-lost states intentionally have no action. Selection opens one local detail presentation and clears on route disappearance/dismissal; its prior tile is the native focus-return target. Every entry point opens the same destination and does not infer an initially selected badge from a route source.

The actual artwork, private shine/rendering and award pager helpers are folded into their source-owned files. The former public Native BadgeTile/BadgeMedallion/BadgeAwardDialog variants are replaced by the source names and contracts. Home reads the same BadgesStore and invokes the source medallion type; it has no private award or collection state.

## Required native mappings

- Compose observations, content slots and modifiers represent Observation, ViewBuilder and view constraints. Root supplies the selected language/catalog, authoritative AuthService, dismiss and task scope through native environments. Public components consume BookclubCopy rather than whole-app state.
- Native Material sheet/Dialog/pager/content measurement replace Swift presentation, TabView and PreferenceKeys. PreferenceKey structs are framework wiring and are not simulated as unused Kotlin product types. Animated card and fixed scrim remain separate layers; displayed award IDs stay tied to the presented batch, and the verified Store controls queue advancement/acknowledgement.
- Native lifecycle and animator-duration handling replace scenePhase/Reduce Motion; spline decay/VelocityTracker supplies predicted drag velocity for medallion spin intent and the same haptic threshold. Dismissal work uses the retained native task scope, captures the authoritative account/session, and checks it before delayed callbacks. Animation work stays composition-cancellable. No new session owner is introduced.
- Dynamic type maps to native font scale, preserving the same column thresholds and stacking responsibility. The native tile focus requester is the accessibility-focus adapter; final TalkBack/focus-return proof remains required. Material Refresh/WorkspacePremium/PersonOff map the corresponding refresh/seal/session-lost SF glyphs. Resource IDs map the same source asset identity set. The only extra source file is the native immutable copy/date formatter adapter.

## Verification limits

Store/service tests were verified separately before this UI migration; their green result does not prove the new layout, paging, focus return or motion. The existing grouping/copy/art cases follow the canonical source helpers, and the integrated compiler/native Badge flows remain the UI gates. There are no new screenshot/golden claims in this manifest. The pairing checker below validates file inventory, not public-input equivalence or runtime semantics.

```parity
ios: Features/Badges
android: feature/badges
BadgeAssetCatalog <-> BadgeAssetCatalog
BadgeAwardModal <-> BadgeAwardModal
BadgeAwardPage <-> BadgeAwardPage
BadgeAwardSparkles <-> BadgeAwardSparkles
BadgeCollection <-> BadgeCollection
BadgeCollectionCounter <-> BadgeCollectionCounter
BadgeCollectionHelpers <-> BadgeCollectionHelpers
BadgeDecorativePreview <-> BadgeDecorativePreview
BadgeDetailSheet <-> BadgeDetailSheet
BadgeDisplayState+Presentation <-> BadgeDisplayState+Presentation
BadgeEntrance <-> BadgeEntrance
BadgeGrouping <-> BadgeGrouping
BadgeMedallion <-> BadgeMedallion
BadgeModels <-> BadgeModels
BadgeService <-> BadgeService
BadgeTile <-> BadgeTile
BadgesEmptyState <-> BadgesEmptyState
BadgesFailureState <-> BadgesFailureState
BadgesLoadState <-> BadgesLoadState
BadgesLoadingState <-> BadgesLoadingState
BadgesSessionLostState <-> BadgesSessionLostState
BadgesStore <-> BadgesStore
BadgesStore+Publishing <-> BadgesStore+Publishing
BadgesStore+Seen <-> BadgesStore+Seen
BadgesView <-> BadgesView
android-only: BadgePresentation - native immutable catalog/date/art-treatment formatting; no feature state or presentation owner
```

The collection counter clears its child text semantics and supplies the source's one earned/total label. Home's feature button supplies its full source accessibility label as content description with a preserved native button action, rather than as an action hint. The collection-summary counter/spinner align on the first-text-baseline equivalent; native TalkBack/focus/motion proof remains part of the final UI gate.


## Shell dismissal callbacks

Award View all replaces the native path with the single Badges destination after the visible batch exits, matching AppShellView.dismissBadgeAward. Back returns to the source tab root rather than the old book/Club route. The native dismissal worker observes resumed state explicitly: a retained exit task that finishes while the Activity is paused must advance the queue and honor View all after resume. Existing account/session callback fences and the exact presented-ID batch remain in place. Native full-BookclubApp tests cover both callbacks through actual server badge/seen responses and the Activity lifecycle; execution and controlled regression proof are pending the final artifact.

The award waits for open feature dialogs and sheets to close before appearing or acknowledging the badge. Android registers those presentations with the native presentation gate; iOS checks the presented controller.
