# Club invitations controller (Android)

`SessionViewModel` delegates the invitation token field, accepting an invitation, and issuing, loading and revoking club invitations to `feature/clubs/InvitationsController`.

- Moved verbatim with the same private member names; `invitationLoadGenerations` moved with it. The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- Sheet, product-load, club-load, club mutation and projection helpers, plus the ViewModel-owned `pendingInvitationToken`, `clubRemovalGenerations` and `invitationAuthenticationHandoffs`, reach the controller through `InvitationsHost`.
- Four ViewModel delegates (`loadClub`, `setClubMutation`, `setClubFailure`, `clubRemovalGenerations`) gained explicit `Unit` / property types to break Kotlin type-inference cycles between host objects. No behavior effect.
- verify_split against `HEAD` (`--ignore-visibility`): 4 removed (those retyped delegate lines); added lines are only constructor, delegate and wiring declarations.
