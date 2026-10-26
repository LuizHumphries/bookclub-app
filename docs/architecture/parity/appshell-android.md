# Native app shell and lifecycle adapters

Current iOS `App/AppShellView.swift` and its Body, Tabs, Navigation and Perks concerns are the product authority. Android `app/BookclubApp.kt`, `SignedInApp.kt` and the Activity/session wiring supply the Compose and Android lifecycle boundaries. This document supersedes the earlier verbatim-split inventory; it does not claim whole-repository source equivalence.

Signed-in Library, Account, Clubs, Home, Streak, Goal, Search, personal-book, Reactions, Badges and Community Notes use their canonical typed feature owners and corresponding feature files. The session constructs shared services/owners and translates accepted shell events. `BookclubActions` remains a root/auth/presentation callback adapter; it is not the removed whole-app Library/Clubs/Account state API. The separate signed-out and age-entry adapter migration is outside this signed-in host change.

## Source behavior preserved at the native boundary

- A successful Search addition inserts the returned personal book into LibraryStore, consumes the one-use handoff, selects Search and opens that personal book. A second addition remains possible.
- Initial authenticated reading loads await Streak before Goal so the account-local profile date selects the goal year. Foreground and device-zone events run settings, Streak and Goal in order, with capability and unlocked-year refreshes alongside them. Ordinary preparation failures stay recoverable through their owning stores.
- The root invitation sheet shows the accepted-Club toast and navigates only inside the captured account/session and invitation fences. The manual Clubs entry view retains its own matching feedback.
- Badge dismissal advances only after its native exit completes and the Activity is active. Resuming an exit completed in the background rechecks the continuation. View-all replaces the navigation path with the Badges destination.
- Perk revocation filters every unavailable Stats/Import/Retrospectiva destination from the complete path. Previously unlocked Retrospectiva years remain available after membership lapse.
- Badge-affecting Club commands refresh Streak for the selected Home root, including when a child route covers that retained root. Other preexisting Streak-affecting mutation refreshes retain their scope. No activity or awards are synthesized locally.
- Failed sign-out retains the account binding. Confirmed loss clears the account-scoped feature owners/journals; stale route and session callbacks cannot publish into a replacement account.

## Required native mechanisms

Android Activity lifecycle and timezone broadcasts map SwiftUI scene phase and system timezone notifications. Compose observation maps Swift Observation; the navigation-entry ViewModelStore/saveable-state registry retains the source view lifetime across pushes. SharedTransitionLayout maps Namespace-driven cover transitions. The window-readiness probe and deferred modal-exit continuation adapt native Dialog/window attachment and accessibility animation settings. These mechanisms preserve the source decisions rather than introducing alternate product behavior.

Feature manifests describe corresponding source files and public inputs. Static inventories do not prove runtime navigation or presentation. The real-root navigation instrumentation exercises accepted Search, invitation, badge, perk and mutation events through real feature owners and HTTP transport; final candidate/device outcomes must be reported separately from this source contract.
