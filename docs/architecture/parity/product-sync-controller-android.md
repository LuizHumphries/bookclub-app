# Product sync controller (Android)

`SessionViewModel` delegates `loadProduct` (with `productLoadJob`, `productHasLoaded`, `productLoadGeneration`), `requestMutationReconciliation`, `reconcileExpiredMutation`, `refreshExpiredMutationDomain` and `onAuthenticatedMutationSucceeded` to `app/ProductSyncController`.

- Moved verbatim with the same private member names. The ViewModel keeps one-line delegates and `by productSync::` properties, so the public API and the single `BookclubUiState` flow are unchanged.
- Library, badge, streak, past-read and club-removal helpers, the missing-club-snapshot check and the streak month cache reach the controller through `ProductSyncHost`.
- Several ViewModel delegates and host overrides (`loadStreak`, `loadSharedClubBook`, `onAuthenticatedMutationSucceeded`, `refreshClubProjectionsAfterLibraryMutation`, `loadProduct`) and the three delegated product-load properties gained explicit types to break Kotlin type-inference cycles. No behavior effect.
- verify_split against `HEAD` (`--ignore-visibility`): 7 removed (those retyped lines); added lines are only constructor, delegate and wiring declarations.
