# Club members and ownership controller (Android)

`SessionViewModel` delegates `changeMembership`, `removeMembership`, `previewOwnershipTransfer`, `transferOwnership` and the transfer-confirmation failure dismissal to `feature/clubs/ClubMembersController`.

- Moved verbatim with the same private member names. The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- Sheet, club state, mutation and failure helpers, projection install, membership publish and replace and the accepted-mutation refresh reach the controller through `ClubMembersHost`.
- Four ViewModel delegates gained explicit `Unit` return types to break Kotlin type-inference cycles. No behavior effect.
- verify_split against `HEAD` (`--ignore-visibility`): 4 removed (those retyped delegate lines); added lines are only constructor, delegate and wiring declarations.
