# OpenAPI operation accounting — 2026-09-22

This table accounts for every operation in the committed
[versioned v1 OpenAPI contract](../../../contracts/bookclub-api-v1.openapi.json). It is
transport/source accounting, not native execution evidence. The snapshot has
**113 unique operation IDs across 90 paths**. A listed source file means that
the platform has a caller, service, or transport model for that operation; it
does not mean the native tour invoked it. Native test evidence is in
[`behavior-test-evidence.md`](behavior-test-evidence.md), and the screen/runtime
ledger remains in [`full-coverage.md`](full-coverage.md).

Success values are the contract's explicit 2xx statuses. Empty-body operations
are still listed with their status because a generic “any 2xx” client rule is
not sufficient. The `Behavior/audit anchor` column links operation families to
the relevant scenario IDs; a dash means the operation has no current mobile UI
scenario.

Android caller cells were checked from the `OperationId` constant to its
repository/helper use. 103 constants have concrete main-source references;
the ten registry-only entries are called out as exact no-UI boundaries. iOS
caller cells use literal route call sites where available and name the dynamic
transport method or state-machine boundary for paths assembled from enum/action
values. A source caller is not a claim that the route executed in a native
tour.

## Authentication and catalogue

| # | Operation | Method and path | Success | iOS source/caller | Android source/caller | Behavior/audit anchor |
| ---: | --- | --- | --- | --- | --- | --- |
| 1 | `deleteAccount` | `DELETE /v1/auth/account` | 204 | `app-ios/Bookclub/AuthService.swift:233` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:196` | `auth.delete.requires-password`, `sheet.delete-account` |
| 2 | `updateAccount` | `PATCH /v1/auth/account` | 200 | `app-ios/Bookclub/AuthService.swift:300` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:175` | `auth.profile.atomic-image-update`, `tab.account` |
| 3 | `requestEmailVerification` | `POST /v1/auth/email-verification` | 202 | `app-ios/Bookclub/AuthService.swift:266` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:184` | `auth.email-instructions`, `auth.verify-link` |
| 4 | `confirmEmailVerification` | `POST /v1/auth/email-verification/confirm` | 204 | `app-ios/Bookclub/AuthService.swift:273` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:214` | `auth.verify-link` |
| 5 | `resendEmailVerification` | `POST /v1/auth/email-verification/resend` | 202 | `app-ios/Bookclub/AuthService.swift:256` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:189` | `auth.email-instructions`, `auth.sign-in.email-not-verified` |
| 6 | `getSession` | `GET /v1/auth/me` | 200 | `app-ios/Bookclub/AuthService.swift:368` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:93`; `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:159` | `auth.restore.valid-session`, `auth.restore.expired-session` |
| 7 | `requestPasswordReset` | `POST /v1/auth/password-reset` | 202 | `app-ios/Bookclub/AuthService.swift:246` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:208` | `auth.password-reset.non-enumerating`, `auth.reset-request` |
| 8 | `resetPassword` | `POST /v1/auth/password-reset/confirm` | 204 | `app-ios/Bookclub/AuthService.swift:281` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:225` | `auth.reset-link` |
| 9 | `signIn` | `POST /v1/auth/sign-in` | 200 | `app-ios/Bookclub/AuthService.swift:161` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:110` | `auth.sign-in.validation`, `auth.sign-in.email-not-verified` |
| 10 | `signOut` | `POST /v1/auth/sign-out` | 200 | `app-ios/Bookclub/AuthService.swift:198` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:139` | `auth.sign-out.local-convergence` |
| 11 | `signUp` | `POST /v1/auth/sign-up` | 202 | `app-ios/Bookclub/AuthService.swift:179` | `app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:126` | `auth.registration.mailbox-setup`, `auth.create-account` |
| 12 | `getBadges` | `GET /v1/badges` | 200 | `app-ios/Bookclub/Badges.swift:191` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:43` | `badges.entry-points-and-shared-route`, `badges.catalogue-order-selection-and-adaptive-layout` |
| 13 | `markBadgeSeen` | `POST /v1/badges/{badgeId}/seen` | 200 | `app-ios/Bookclub/Badges.swift:200` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:69` | `badges.server-states-and-session-fencing`, `badges.server-confirmed-award-celebration` |
| 14 | `searchBooks` | `GET /v1/books/search` | 200 | `app-ios/Bookclub/BookSearch.swift:246` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:419` | `tab.search`, `search.serialized-add-handoff`, `search.author-books-drawer` |
| 15 | `getBook` | `GET /v1/books/{id}` | 200 | No direct `GET /v1/books/{id}` caller; `BookSearch.swift:246` uses the search projection | No Android caller; `OperationId.kt:52` registry entry only | `search.detail-tab-exit`, `club.shared-reading-member-selection` |

## Clubs, books, membership, and past reads

| # | Operation | Method and path | Success | iOS source/caller | Android source/caller | Behavior/audit anchor |
| ---: | --- | --- | --- | --- | --- | --- |
| 16 | `acceptClubInvitation` | `POST /v1/club-invitations/{token}/accept` | 200, 201 | `app-ios/Bookclub/ClubContractTransport.swift:922`; coordinator `ClubsView.swift:2462` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1226` | `club.invite-auth-handoff-once`, `club.invite-accepted-overlay` |
| 17 | `createClub` | `POST /v1/clubs` | 201 | `app-ios/Bookclub/ClubsView.swift:1967` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:635` | `club.create.limit-error`, `clubs.create.loaded-limit-sheet` |
| 18 | `listClubs` | `GET /v1/clubs` | 200 | `app-ios/Bookclub/ClubsView.swift:1438` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:511` | `tab.clubs`, `navigation.club-selects-clubs-tab` |
| 19 | `getClub` | `GET /v1/clubs/{clubId}` | 200 | `app-ios/Bookclub/ClubsView.swift:2017` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:522` | `club.detail`, `club.closed-read-only` |
| 20 | `updateClub` | `PATCH /v1/clubs/{clubId}` | 200 | `app-ios/Bookclub/ClubsView.swift:1997` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:665` | `club.detail.server-action-gating`, `sheet.club-settings` |
| 21 | `deleteClub` | `DELETE /v1/clubs/{clubId}` | 204 | `app-ios/Bookclub/ClubsView.swift:2519` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:681` | `sheet.club-delete`, `club.lifecycle-returned-projection-first` |
| 22 | `closeClub` | `POST /v1/clubs/{clubId}/close` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:986` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:688` | `club.closed-read-only`, `sheet.club-close` |
| 23 | `listClubBooks` | `GET /v1/clubs/{clubId}/club-books` | 200 | `app-ios/Bookclub/ClubsView.swift:2049` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:743` | `club.detail.book-collection-default-list`, `club.detail.book-collection-density` |
| 24 | `createClubBook` | `POST /v1/clubs/{clubId}/club-books` | 200, 201 | `app-ios/Bookclub/ClubsView.swift:2398` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:768` | `club.book-capacity`, `sheet.club-book-picker` |
| 25 | `deleteClubBook` | `DELETE /v1/clubs/{clubId}/club-books/{clubBookId}` | 204 | `app-ios/Bookclub/ClubContractTransport.swift:1112` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:862` | `club.book-delete-only-without-history`, `club.book-ambiguous-retry-id` |
| 26 | `listClubBookAnnotations` | `GET /v1/clubs/{clubId}/club-books/{clubBookId}/annotations` | 200 | `app-ios/Bookclub/ClubsView.swift:2168` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:922` | `club.vault-shared-viewer-notes-use-common-feed`, `club.safety-report.entry-and-payload` |
| 27 | `archiveClubBook` | `POST /v1/clubs/{clubId}/club-books/{clubBookId}/archive` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1086` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:852`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1321-1323` | `club.book-ambiguous-retry-id`, `sheet.book-management` |
| 28 | `finishClubBook` | `POST /v1/clubs/{clubId}/club-books/{clubBookId}/finish` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1232` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:834` | `club.vault-reading-actions`, `sheet.book-management` |
| 29 | `extendClubBookGrace` | `POST /v1/clubs/{clubId}/club-books/{clubBookId}/grace` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1245` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:844` | `club.vault-reading-actions`, `sheet.book-management` |
| 30 | `listClubBookPageReactions` | `GET /v1/clubs/{clubId}/club-books/{clubBookId}/pages/{bookPage}/reactions` | 200 | `app-ios/Bookclub/ClubsView.swift:2302` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:277` | `reactions.page-grouping-and-scope`, `club.vault-reactions-card` |
| 31 | `createClubBookPageReaction` | `POST /v1/clubs/{clubId}/club-books/{clubBookId}/pages/{bookPage}/reactions` | 200, 201 | `app-ios/Bookclub/ClubsView.swift:2272` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:330` | `reactions.composer-contract`, `reactions.privacy-and-safety-actions` |
| 32 | `updateClubBookPageReaction` | `PATCH /v1/clubs/{clubId}/club-books/{clubBookId}/pages/{bookPage}/reactions/{reactionId}` | 200 | `app-ios/Bookclub/ClubsView.swift:2352` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:375` | `reactions.privacy-and-safety-actions` |
| 33 | `deleteClubBookPageReaction` | `DELETE /v1/clubs/{clubId}/club-books/{clubBookId}/pages/{bookPage}/reactions/{reactionId}` | 204 | `app-ios/Bookclub/ClubsView.swift:2375` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:399` | `reactions.privacy-and-safety-actions` |
| 34 | `getClubBookPageReactionMedia` | `GET /v1/clubs/{clubId}/club-books/{clubBookId}/pages/{bookPage}/reactions/{reactionId}/media` | 200 | `app-ios/Bookclub/ClubsView.swift:2390` | `app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:217`; `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:422` | `reactions.composer-contract` |
| 35 | `listClubBookReactions` | `GET /v1/clubs/{clubId}/club-books/{clubBookId}/reactions` | 200 | `app-ios/Bookclub/ClubsView.swift:2220` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:263` | `club.vault-reactions-card`, `reactions.page-grouping-and-scope` |
| 36 | `listClubBookShared` | `GET /v1/clubs/{clubId}/club-books/{clubBookId}/shared` | 200 | `app-ios/Bookclub/ClubsView.swift:2089` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:872` | `club.vault-average-includes-viewer`, `club.vault-reading-actions` |
| 37 | `unarchiveClubBook` | `POST /v1/clubs/{clubId}/club-books/{clubBookId}/unarchive` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1099` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:852`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1321-1323` | `sheet.book-management` |
| 38 | `getClubImage` | `GET /v1/clubs/{clubId}/image` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:831` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:529` | `club.image-original-bytes-and-authenticated-fallback` |
| 39 | `createClubInvitation` | `POST /v1/clubs/{clubId}/invitations` | 200, 201 | `app-ios/Bookclub/ClubContractTransport.swift:882` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1174` | `club.invitation-issue-capability`, `sheet.club-invite` |
| 40 | `listClubInvitations` | `GET /v1/clubs/{clubId}/invitations` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:899` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1188` | `club.invitation-list-preserves-rows-on-error`, `club.invitations` |
| 41 | `revokeClubInvitation` | `POST /v1/clubs/{clubId}/invitations/{invitationId}/revoke` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:941` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1219` | `club.invitation-revoke-exact-open`, `sheet.invite-revoke` |
| 42 | `getClubLeaderboard` | `GET /v1/clubs/{clubId}/leaderboard` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:818` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:538` | `club.leaderboard-all-book-filters` |
| 43 | `leaveClub` | `POST /v1/clubs/{clubId}/leave` | 204 | `app-ios/Bookclub/ClubContractTransport.swift:1067` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:703` | `club.leave-owner-transfer-required`, `club.leave-success-order`, `sheet.club-leave` |
| 44 | `listClubMemberships` | `GET /v1/clubs/{clubId}/memberships` | 200 | `app-ios/Bookclub/ClubsView.swift:2026` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:709` | `sheet.member-actions`, `club.member-block-confirmed-unblock-immediate` |
| 45 | `blockClubMembership` | `POST /v1/clubs/{clubId}/memberships/{membershipId}/block` | 200 | `app-ios/Bookclub/ClubsView.swift:2578` via `MembershipAction.block` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:716`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1314-1318` | `club.member-block-confirmed-unblock-immediate`, `sheet.member-confirm` |
| 46 | `demoteClubMembership` | `POST /v1/clubs/{clubId}/memberships/{membershipId}/demote` | 200 | `app-ios/Bookclub/ClubsView.swift:2578` via `MembershipAction.demote` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:716`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1314-1318` | `sheet.member-actions` |
| 47 | `promoteClubMembership` | `POST /v1/clubs/{clubId}/memberships/{membershipId}/promote` | 200 | `app-ios/Bookclub/ClubsView.swift:2578` via `MembershipAction.promote` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:716`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1314-1318` | `sheet.member-actions` |
| 48 | `removeClubMembership` | `POST /v1/clubs/{clubId}/memberships/{membershipId}/remove` | 204 | `app-ios/Bookclub/ClubsView.swift:2564` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:729` | `sheet.member-actions`, `club.member-block-confirmed-unblock-immediate` |
| 49 | `unblockClubMembership` | `POST /v1/clubs/{clubId}/memberships/{membershipId}/unblock` | 200 | `app-ios/Bookclub/ClubsView.swift:2578` via `MembershipAction.unblock` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:716`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1314-1318` | `club.member-block-confirmed-unblock-immediate` |
| 50 | `transferClubOwnership` | `POST /v1/clubs/{clubId}/ownership-transfer` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1025` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1244` | `club.transfer-preview-identity-fence`, `sheet.transfer-confirm` |
| 51 | `previewClubOwnershipTransfer` | `POST /v1/clubs/{clubId}/ownership-transfer/preview` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1006` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1234` | `club.transfer-preview-identity-fence` |
| 52 | `listPastReadReviews` | `GET /v1/clubs/{clubId}/past-read-reviews` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1173` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:98` | `sheet.club-past-read-review`, `club.past-read-picker-batch-add` |
| 53 | `resolvePastReadReview` | `POST /v1/clubs/{clubId}/past-read-reviews/{clubBookId}` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1210` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:820` | `sheet.club-past-read-review` |
| 54 | `createPastReadClubBook` | `POST /v1/clubs/{clubId}/past-reads` | 200, 201 | `app-ios/Bookclub/ClubContractTransport.swift:1138` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:786` | `club.past-read-picker-batch-add`, `sheet.book-management` |
| 55 | `listClubReadings` | `GET /v1/clubs/{clubId}/readings` | 200 | `app-ios/Bookclub/ClubsView.swift:2477` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:930` | `club.active-reader-one-book`, `reading.club-tape-eligibility` |
| 56 | `createClubReading` | `POST /v1/clubs/{clubId}/readings` | 201 | `app-ios/Bookclub/ClubsView.swift:2594` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:941` | `club.start-reading-one-valid-move`, `club.active-reader-one-book` |
| 57 | `getClubReading` | `GET /v1/clubs/{clubId}/readings/{readingId}` | 200 | No direct `GET /v1/clubs/{clubId}/readings/{readingId}` caller; list projection at `ClubsView.swift:2477` | No Android caller; `OperationId.kt:57` registry entry only | `club.active-reader-one-book`, `reading.club-tape-eligibility` |
| 58 | `activateClubReading` | `POST /v1/clubs/{clubId}/readings/{readingId}/activate` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1801` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:972` | `club.start-reading-one-valid-move` |
| 59 | `selectPendingClubReading` | `POST /v1/clubs/{clubId}/readings/{readingId}/select` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1778` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:958` | `club.shared-reading-member-selection`, `club.shared-reading-selection-converges` |
| 60 | `withdrawClubReading` | `POST /v1/clubs/{clubId}/readings/{readingId}/withdraw` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1258` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1167` | `club.withdraw-preserves-personal-reading`, `sheet.reading-withdrawal` |
| 61 | `reopenClub` | `POST /v1/clubs/{clubId}/reopen` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:994` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:696` | `sheet.home-club-reopen`, `club.lifecycle-returned-projection-first` |

## Shared reading and platform operations

| # | Operation | Method and path | Success | iOS source/caller | Android source/caller | Behavior/audit anchor |
| ---: | --- | --- | --- | --- | --- | --- |
| 62 | `listSharedReadingPolls` | `GET /v1/clubs/{clubId}/shared-reading-polls` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1492` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1021` | `club.shared-reading-poll-contract`, `club.detail.shared-reading-next-book-decision` |
| 63 | `createSharedReadingPoll` | `POST /v1/clubs/{clubId}/shared-reading-polls` | 201 | `app-ios/Bookclub/ClubContractTransport.swift:1540` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1054` | `club.shared-reading-poll-preview`, `sheet.shared-reading-poll` |
| 64 | `getSharedReadingPoll` | `GET /v1/clubs/{clubId}/shared-reading-polls/{pollId}` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1517` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1043` | `club.shared-reading-poll-contract` |
| 65 | `cancelSharedReadingPoll` | `POST /v1/clubs/{clubId}/shared-reading-polls/{pollId}/cancel` | 204 | `app-ios/Bookclub/ClubContractTransport.swift:1586` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1082` | `club.shared-reading-poll-contract` |
| 66 | `castSharedReadingPollVote` | `POST /v1/clubs/{clubId}/shared-reading-polls/{pollId}/vote` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1564` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1069` | `club.shared-reading-poll-contract`, `club.shared-reading-selection-converges` |
| 67 | `listSharedReadingRounds` | `GET /v1/clubs/{clubId}/shared-reading-rounds` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1601` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:986` | `club.shared-reading-scheduled-start-eligibility`, `club.shared-reading-selection-converges` |
| 68 | `createSharedReadingRound` | `POST /v1/clubs/{clubId}/shared-reading-rounds` | 201 | `app-ios/Bookclub/ClubContractTransport.swift:1629` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1094` | `club.rules.atomic-shared-reading-create`, `club.shared-reading-manual-selection-and-duration` |
| 69 | `getSharedReadingRound` | `GET /v1/clubs/{clubId}/shared-reading-rounds/{roundId}` | 200 | No direct GET caller; round projection is loaded by `listSharedReadingRounds` at `ClubContractTransport.swift:1601` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1106` | `club.shared-reading-scheduled-start-eligibility` |
| 70 | `patchSharedReadingRound` | `PATCH /v1/clubs/{clubId}/shared-reading-rounds/{roundId}` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1657` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1118` | `club.shared-reading-update-error`, `club.shared-reading-manual-selection-and-duration` |
| 71 | `cancelSharedReadingRound` | `POST /v1/clubs/{clubId}/shared-reading-rounds/{roundId}/cancel` | 204 | `app-ios/Bookclub/ClubContractTransport.swift:1714` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1141` | `club.shared-reading-update-error` |
| 72 | `extendSharedReadingRound` | `POST /v1/clubs/{clubId}/shared-reading-rounds/{roundId}/extend` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1745` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1153` | `club.shared-reading-manual-selection-and-duration` |
| 73 | `finalizeSharedReadingRound` | `POST /v1/clubs/{clubId}/shared-reading-rounds/{roundId}/finalize` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1682` via `SharedReadingRoundAction.finalize` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1150` | `club.shared-reading-completion-feedback` |
| 74 | `startSharedReadingRound` | `POST /v1/clubs/{clubId}/shared-reading-rounds/{roundId}/start` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:1682` via `SharedReadingRoundAction.start` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1147` | `club.shared-reading-scheduled-start-eligibility` |
| 75 | `getEngagementSettings` | `GET /v1/engagement-settings` | 200 | `app-ios/Bookclub/PushNotifications.swift:682` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:46` | `engagement.changelog-show-once`, `push.account-master-gates-categories` |
| 76 | `updateEngagementSettings` | `PATCH /v1/engagement-settings` | 200 | `app-ios/Bookclub/PushNotifications.swift:719` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:56` | `engagement.changelog-show-once`, `push.account-master-gates-categories` |
| 77 | `getHealth` | `GET /v1/health` | 200 | No mobile caller; local/server liveness boundary | No mobile caller; `OperationId.kt:58` registry entry; server/local boundary | — |
| 78 | `listModerationReports` | `GET /v1/moderation/reports` | 200 | No mobile caller; operator/server moderation surface | No mobile caller; `OperationId.kt:76` registry entry; operator/server moderation surface | — |
| 79 | `getModerationReport` | `GET /v1/moderation/reports/{reportId}` | 200 | No mobile caller; operator/server moderation surface | No mobile caller; `OperationId.kt:59` registry entry; operator/server moderation surface | — |
| 80 | `closeModerationReport` | `PATCH /v1/moderation/reports/{reportId}` | 200 | No mobile caller; operator/server moderation surface | No mobile caller; `OperationId.kt:40` registry entry; operator/server moderation surface | — |
| 81 | `setModerationReportRestriction` | `PUT /v1/moderation/reports/{reportId}/restriction` | 200 | No mobile caller; operator/server moderation surface | No mobile caller; `OperationId.kt:98` registry entry; operator/server moderation surface | — |
| 82 | `setModerationUserSuspension` | `PUT /v1/moderation/users/{userId}/suspension` | 200 | No mobile caller; operator/server moderation surface | No mobile caller; `OperationId.kt:99` registry entry; operator/server moderation surface | — |
| 83 | `upsertPushInstallation` | `PUT /v1/push-installations/current` | 204 | `app-ios/Bookclub/PushNotifications.swift:335` | `app-android/app/src/main/java/com/bookclub/app/core/push/PushTokenSynchronizer.kt:286` | `push.token-protected-and-deferred-after-contract`, `push.inngest-server-only` |
| 84 | `deletePushInstallation` | `DELETE /v1/push-installations/current` | 204 | `app-ios/Bookclub/PushNotifications.swift:421` | `app-android/app/src/main/java/com/bookclub/app/core/push/PushTokenSynchronizer.kt:342` | `push.account-master-gates-categories` |

## Reading, safety, and personal-library operations

| # | Operation | Method and path | Success | iOS source/caller | Android source/caller | Behavior/audit anchor |
| ---: | --- | --- | --- | --- | --- | --- |
| 85 | `listReadingRecords` | `GET /v1/reading-records` | 200 | `app-ios/Bookclub/UserBookService.swift:645` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:81` | `reading.history-preserved-on-reread`, `reading.progress-stable-during-save` |
| 86 | `getReadingRecord` | `GET /v1/reading-records/{readingRecordId}` | 200 | `app-ios/Bookclub/UserBookService.swift:990` | No Android caller; `OperationId.kt:60` registry entry only | `reading.history-preserved-on-reread` |
| 87 | `deleteReadingRecord` | `DELETE /v1/reading-records/{readingRecordId}` | 204 | `app-ios/Bookclub/UserBookService.swift:990` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:495` | `reading.delete-history-eligibility`, `personal-reading.correction-recovery` |
| 88 | `abandonReadingRecord` | `POST /v1/reading-records/{readingRecordId}/abandon` | 200 | `app-ios/Bookclub/UserBookService.swift:1034` via `ReadingTransition.abandon` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:485`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1306-1311` | `reading.completion-feedback`, `personal-reading.correction-recovery` |
| 89 | `completeReadingRecord` | `POST /v1/reading-records/{readingRecordId}/complete` | 200 | `app-ios/Bookclub/UserBookService.swift:1034` via `ReadingTransition.complete` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:485`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1306-1311` | `reading.completion-feedback`, `reading.progress-stable-during-save` |
| 90 | `confirmImportedReadingRecord` | `POST /v1/reading-records/{readingRecordId}/confirm-import` | 200 | `app-ios/Bookclub/UserBookService.swift:1000` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:504` | `club.past-read-picker-batch-add`, `sheet.club-past-read-review` |
| 91 | `pauseReadingRecord` | `POST /v1/reading-records/{readingRecordId}/pause` | 200 | `app-ios/Bookclub/UserBookService.swift:1034` via `ReadingTransition.pause` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:485`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1306-1311` | `reading.club-tape-eligibility`, `reading.progress-stable-during-save` |
| 92 | `recordReadingProgress` | `POST /v1/reading-records/{readingRecordId}/progress` | 200 | `app-ios/Bookclub/UserBookService.swift:1022` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:475` | `reading.progress-stable-during-save`, `reading.progress.absolute` |
| 93 | `resetReadingRecord` | `POST /v1/reading-records/{readingRecordId}/reset` | 200 | `app-ios/Bookclub/UserBookService.swift:1034` via `ReadingTransition.reset` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:485`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1306-1311` | `personal-reading.correction-recovery`, `reading.history-preserved-on-reread` |
| 94 | `resumeReadingRecord` | `POST /v1/reading-records/{readingRecordId}/resume` | 200 | `app-ios/Bookclub/UserBookService.swift:1034` via `ReadingTransition.resume` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:485`; `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:1306-1311` | `reading.club-tape-eligibility`, `reading.progress-stable-during-save` |
| 95 | `getReadingStats` | `GET /v1/reading-stats` | 200 | No API caller; Home statistics are derived from loaded reading state | No mobile caller; `OperationId.kt:64` registry entry; server/local boundary | — |
| 96 | `createSafetyReport` | `POST /v1/safety/reports` | 201 | `app-ios/Bookclub/ClubContractTransport.swift:851` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:551` | `club.safety-report.entry-and-payload`, `club.safety-report.lifecycle-and-errors` |
| 97 | `getSafetyReport` | `GET /v1/safety/reports/{reportId}` | 200 | `app-ios/Bookclub/ClubContractTransport.swift:868` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:580` | `club.safety-report.lifecycle-and-errors` |
| 98 | `listUserBooks` | `GET /v1/user-books` | 200 | `app-ios/Bookclub/UserBookService.swift:639` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:75` | `tab.library`, `library.partial-domain-load` |
| 99 | `createUserBook` | `POST /v1/user-books` | 200, 201 | `app-ios/Bookclub/BookSearch.swift:261` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:429` | `search.serialized-add-handoff`, `tab.library` |
| 100 | `getUserBook` | `GET /v1/user-books/{userBookId}` | 200 | `app-ios/Bookclub/UserBookService.swift:650` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:188` | `library.notes.detail-before-edit`, `book.personal` |
| 101 | `updateUserBook` | `PATCH /v1/user-books/{userBookId}` | 200 | `app-ios/Bookclub/UserBookService.swift:699` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:448` | `book.personal`, `library.mutation-refreshes-clubs` |
| 102 | `deleteUserBook` | `DELETE /v1/user-books/{userBookId}` | 204 | `app-ios/Bookclub/UserBookService.swift:982` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:455` | `reading.delete-history-eligibility`, `book.personal` |
| 103 | `createUserBookAnnotation` | `POST /v1/user-books/{userBookId}/annotations` | 200, 201 | `app-ios/Bookclub/UserBookService.swift:879` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:334` | `library.notes.detail-before-edit`, `reading.note-audience` |
| 104 | `listUserBookAnnotations` | `GET /v1/user-books/{userBookId}/annotations` | 200 | `app-ios/Bookclub/UserBookService.swift:712` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:196` | `library.notes.detail-before-edit`, `reading.note-audience` |
| 105 | `updateUserBookAnnotation` | `PATCH /v1/user-books/{userBookId}/annotations/{annotationId}` | 200 | `app-ios/Bookclub/UserBookService.swift:959` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:386` | `reading.note-audience` |
| 106 | `deleteUserBookAnnotation` | `DELETE /v1/user-books/{userBookId}/annotations/{annotationId}` | 204 | `app-ios/Bookclub/UserBookService.swift:974` | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:412` | `reading.note-deletion-confirmation`, `reading.note-deletion-failure` |
| 107 | `listUserBookPageReactions` | `GET /v1/user-books/{userBookId}/pages/{bookPage}/reactions` | 200 | `app-ios/Bookclub/UserBookService.swift:726` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:251` | `reactions.page-grouping-and-scope`, `reactions.merged-collapsed-accordion-and-owned-surface` |
| 108 | `createUserBookPageReaction` | `POST /v1/user-books/{userBookId}/pages/{bookPage}/reactions` | 200, 201 | `app-ios/Bookclub/UserBookService.swift:789` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:297` | `reactions.composer-contract`, `reactions.first-post-celebration` |
| 109 | `updateUserBookPageReaction` | `PATCH /v1/user-books/{userBookId}/pages/{bookPage}/reactions/{reactionId}` | 200 | `app-ios/Bookclub/UserBookService.swift:825` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:356` | `reactions.privacy-and-safety-actions` |
| 110 | `deleteUserBookPageReaction` | `DELETE /v1/user-books/{userBookId}/pages/{bookPage}/reactions/{reactionId}` | 204 | `app-ios/Bookclub/UserBookService.swift:842` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:387` | `reactions.privacy-and-safety-actions` |
| 111 | `getUserBookPageReactionMedia` | `GET /v1/user-books/{userBookId}/pages/{bookPage}/reactions/{reactionId}/media` | 200 | `app-ios/Bookclub/UserBookService.swift:852` | `app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:216`; `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:412` | `reactions.composer-contract` |
| 112 | `listUserBookReactions` | `GET /v1/user-books/{userBookId}/reactions` | 200 | `app-ios/Bookclub/UserBookService.swift:720` | `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:238` | `reactions.page-grouping-and-scope`, `reactions.merged-collapsed-accordion-and-owned-surface` |
| 113 | `createReadingRecord` | `POST /v1/user-books/{userBookId}/reading-records` | 201 | `UserBookService.swift:1013` (`startReading`) | `app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:462` | `reading.history-preserved-on-reread`, `club.start-reading-one-valid-move` |

## Boundary and evidence rules

The five moderation operations are server/operator surfaces. They are present
in the contract and may be represented in Android's operation registry, but no
current mobile screen or native caller consumes them. `getHealth` is a liveness
endpoint used by local fixture/API checks, not an app feature. `getReadingStats`
is similarly not a mobile API consumer: the current Home/completion projections
derive their displayed statistics from loaded reading state. These boundaries
are recorded explicitly so an enum entry or generic fixture route is not counted
as a UI path.

The historical stateful-v2 fixture probe passed **23 readback checks**; its
embedded custom validator is not the current schema-validation authority. The
focused stateful-v3 probe recorded **20 focused checks: 18 successful JSON
readbacks and 2 expected status negatives**, with the same limitation.
The trustworthy current-contract evidence is separate AJV 2020 validation against
`contracts/bookclub-api-v1.openapi.json`: 16 read-only GET fanout responses
validated on the promoted local fixture and four deliberately malformed samples
rejected. These checks are fixture evidence, not native runtime evidence. The
probe limits and readback semantics remain in the temporary handoffs under
`/private/tmp/bookclub-qa-20260922/`.

Known external prerequisites are tracked separately from local executable gaps:
the native tours require their simulator/emulator, local API process, and
platform-specific control preset; valid email-link completion requires a test
mailbox or injected token; public legal URLs require reviewed HTTPS values;
commercial capacity and Google Books attribution/paid-use review require a
product/backend decision. None of those prerequisites is evidence that the
corresponding mobile path passed.
