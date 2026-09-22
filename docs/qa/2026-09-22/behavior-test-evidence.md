# Behavior test evidence — 2026-09-22

This document maps every one of the 122 entries in [`fixtures/product/behavior-scenarios.json`](../../../fixtures/product/behavior-scenarios.json) to the test nodes that actually executed in the recorded result files. A source reference, class name, fixture symbol, or related test is not counted as an executed test. An exact executed test proves that the test ran and passed or failed; it does not prove that a native UI route, every expectation in the scenario, or a backend write was exercised.

The mapping is test evidence only. Native route and state ledgers remain in progress in [`ios-tour.md`](ios-tour.md), [`android-tour.md`](android-tour.md), [`flow-audit.md`](flow-audit.md), and [`full-coverage.md`](full-coverage.md). Their runtime observations are not upgraded by this table.

The contract inventory in [`operation-accounting.md`](operation-accounting.md)
is a separate source audit of all 113 OpenAPI operations. Generic fixture
requests or schema probes are not native actions and do not add exact test
references to this mapping.

## Recorded result files

| Platform | Artifact | Executed cases | Result |
| --- | --- | ---: | --- |
| iOS | local `test-results tests --compact` extraction from `/Users/lgfrota/Library/Developer/XcodeBuildMCP/workspaces/bookclub-app-09cd727663cc/result-bundles/test_sim_2026-09-22T05-07-09-915Z_pid93268_eb3f370e.xcresult` | 461 | 455 passed, 6 failed; all 6 failures are `ParityGoldenTests` |
| Android | `app-android/app/build/test-results/testDebugUnitTest/TEST-*.xml` | 212 | 212 passed, 0 failures/errors/skips |

The iOS result-bundle path is machine-local historical evidence and is not
included in this pack; recapture it before relying on the command below.

The iOS extraction command was:

```text
xcrun xcresulttool get test-results tests --path /Users/lgfrota/Library/Developer/XcodeBuildMCP/workspaces/bookclub-app-09cd727663cc/result-bundles/test_sim_2026-09-22T05-07-09-915Z_pid93268_eb3f370e.xcresult --compact
```

### Mapping rules and totals

A reference is **exact** when its class and method match a test case in the result file. iOS method references are matched against the xcresult `nodeIdentifier`; Android method references are matched against the XML `classname` short name and `testcase name`. **Missing method** means the referenced test class executed but that method did not. **Related class** means only a class or source symbol matched. **No exact mapping** means no executed test node matched the reference. Scenario counts use the first applicable disposition in this order: exact, missing method, related class, no exact. Reference totals include every evidence reference in the fixture.

| Platform | Scenarios with exact test | Missing-method-only scenarios | Related-class-only scenarios | No-exact-only scenarios | Evidence refs: exact / missing / related / no-exact |
| --- | ---: | ---: | ---: | ---: | --- |
| iOS | 80 | 3 | 5 | 34 | 123 / 5 / 7 / 280 |
| Android | 13 | 0 | 9 | 100 | 25 / 0 / 10 / 169 |

The scenario columns are mutually exclusive by their primary disposition. A scenario can still contain an exact reference plus related source symbols or a failed golden alongside a passing test; the reference columns below preserve those details.

## Exact executed test mapping

| # | Behavior ID | iOS exact executed tests and result | Android exact executed tests and result |
| ---: | --- | --- | --- |
| 1 | `auth.registration.mailbox-setup` | Passed: `BookclubTests.testSignupAcceptedRetainsNormalizedEmailClearsPasswordsAndShowsNeutralCopy` | passed: `AuthRepositoryTest.treatsAcceptedSignupAsSignedOutUntilPasswordSetupAndSignin` |
| 2 | `library.notes.detail-before-edit` | Passed: `BookclubTests.testSummaryNotesRequireDetailAndSurviveLibraryReload` | — |
| 3 | `legal.public-access` | Passed: `BookclubTests.testLegalAccessUsesConfiguredPublicDestinations`<br>Passed: `BookclubTests.testLegalAccessRejectsMissingUnexpandedOrPrivateDestinations` | — |
| 4 | `legal.support-contact` | Passed: `BookclubTests.testLegalSupportRejectsInjectedRecipientsAndMessageHeaders` | — |
| 5 | `club.safety-report.entry-and-payload` | Passed: `BookclubTests.testSafetyReportTargetsEncodeOnlyTheirContractFields`<br>Passed: `BookclubTests.testSafetyReportDraftCancelDoesNotCreateASubmission` | — |
| 6 | `club.safety-report.lifecycle-and-errors` | Passed: `BookclubTests.testSafetyReportDraftRetriesSamePayloadAndRotatesOnlyAfterEditing`<br>Passed: `BookclubTests.testSafetyReportErrorsKeepDistinctLocalizedStatusMessages`<br>Passed: `BookclubTests.testSafetyReportReceiptRequiresClosedAtWhileAcceptingExplicitNull` | passed: `SafetyReportDraftTest.editsAreIgnoredAfterSubmissionAndReceipt`<br>passed: `SafetyReportDraftTest.cancelledSubmissionBecomesRetryableFailure`<br>passed: `SafetyReportErrorTest.mapsDocumentedStatusesWithoutSurfacingServerText`<br>passed: `SafetyReportErrorTest.transportAndMalformedBodyFailuresUseGenericCopyInPortuguese`<br>passed: `ProductRepositoryTest.safetyReportReceiptRejectsOmittedNullableClosedAt`<br>passed: `ProductRepositoryTest.safetyReportReceiptAcceptsExplicitNullClosedAt` |
| 7 | `club.restricted-projections-and-settings` | Passed: `BookclubTests.testRestrictedClubProjectionsRetireIdentityAndSharedNotes` | — |
| 8 | `auth.session.current-bearer-access-loss` | Passed: `BookclubTests.testAPIClientDiscardsLateUnauthorizedResponseAfterSessionReplacement`<br>Passed: `BookclubTests.testAPIClientDiscardsLateSuccessBeforeDecodingAfterSessionReplacement`<br>Passed: `BookclubTests.testActiveSceneClearsAnExpiredSessionDuringTheRefetch`<br>Passed: `BookclubTests.testInvitationAcceptanceUsesOneAuthenticationHandoffAndKeepsIntentOwnership` | passed: `ApiClientTest.notifiesSessionOwnerOnlyForCurrentAuthenticatedBearer`<br>passed: `ApiClientTest.doesNotNotifyForUnauthenticatedUnauthorizedResponse`<br>passed: `ApiClientTest.discardsLateUnauthorizedResponseAfterSessionReplacement`<br>passed: `ApiClientTest.discardsLateSuccessResponseAfterSessionReplacement` |
| 9 | `auth.restore.valid-session` | Passed: `BookclubTests.testAuthServiceCapturesTokenAndRestoresSession` | — |
| 10 | `auth.restore.expired-session` | Passed: `BookclubTests.testActiveSceneClearsAnExpiredSessionDuringTheRefetch` | — |
| 11 | `auth.storage.memory-only` | Passed: `BookclubTests.testSignInSurvivesAKeychainThatRefusesAndSaysTheSessionIsMemoryOnly` | — |
| 12 | `auth.sign-in.validation` | Passed: `BookclubTests.testSignInValidationRequiresEmailAndPassword`<br>Passed: `BookclubTests.testEditingAFieldClearsOnlyItsOwnError` | — |
| 13 | `auth.sign-in.email-not-verified` | Passed: `BookclubTests.testUnverifiedSignInUsesDedicatedFlowOnlyForTheDecodedCode`<br>Passed: `BookclubTests.testInvalidCredentialsAndOtherForbiddenSignInRemainOrdinaryFailures`<br>Passed: `BookclubTests.testVerificationResendUsesPreservedEmailAndAcceptedCopy`<br>Passed: `BookclubTests.testVerificationResendHonorsRetryAfter`<br>Passed: `BookclubTests.testSignupAndResendRequireTheContract202Status` | passed: `AuthRepositoryTest.preservesUnverifiedSignInCodeWithoutInstallingCredentials`<br>passed: `AuthRepositoryTest.invalidCredentialsAndOtherForbiddenCodesRemainOrdinaryFailures`<br>passed: `AuthRepositoryTest.resendsVerificationEmailWithoutBearerAndWithTheExplicitAddress`<br>passed: `AuthRepositoryTest.exposesResendRetryAfterFromRateLimitedResponse` |
| 14 | `auth.password-reset.non-enumerating` | — | — |
| 15 | `auth.link.replacement` | Passed: `BookclubTests.testPasswordResetIgnoresResultAfterTheResetScreenIsReplaced` | — |
| 16 | `auth.sign-out.local-convergence` | Passed: `BookclubTests.testSignOutStillClearsTheDeviceWhenTheSessionIsAlreadyGone`<br>Passed: `BookclubTests.testInvitationLifecycleHooksRetainRestorePendingAndExplicitlyClearSignOut` | — |
| 17 | `auth.delete.requires-password` | Passed: `BookclubTests.testDeleteAccountRefusesAnEmptyPasswordWithoutCallingTheServer` | — |
| 18 | `auth.profile.atomic-image-update` | Passed: `BookclubTests.testAuthServicePatchesNameAndImageAndRefreshesTheUser`<br>Passed: `BookclubTests.testProfileImageReferenceIsCompactAndPortable` | — |
| 19 | `settings.language.region-then-user` | Passed: `BookclubTests.testSettingsFallsBackToEnglishWhenRegionIsUnknown`<br>Passed: `BookclubTests.testChosenLanguageSurvivesTheRegionRefresh` | — |
| 20 | `settings.app-icon.single-choice` | Passed: `BookclubTests.testAppIconMapsBackFromItsAlternateName` | — |
| 21 | `navigation.club-selects-clubs-tab` | — | — |
| 22 | `navigation.book-preserves-origin-tab` | — | — |
| 23 | `navigation.departed-club-tombstone` | Passed: `BookclubTests.testDepartedClubReconcilesAuthoritativeRejoinAndInvitationCreatesNewIntent` | — |
| 24 | `library.initial-load-skeleton` | — | — |
| 25 | `home.club-card-lifecycle-state` | Passed: `BookclubTests.testHomeClubCardSeparatesClosedAndOpenNoBookStates` | — |
| 26 | `home.current-card-paging` | Passed: `BookclubTests.testHomeReadingProjectionPagesAllReadingThenPausedThenOneWantToRead` | passed: `HomeClubCardPresentationTest.homeReadingProjectionKeepsReadingGroupThenPausedThenOneWantToRead` |
| 27 | `home.reading-context-greeting` | Passed: `BookclubTests.testHomeGreetingUsesActiveReadingAndFallsBackForWantToRead` | passed: `HomeGreetingTest.resumesActiveReadingAndFallsBackForWantToRead` |
| 28 | `library.filter.reading-is-exact` | Passed: `BookclubTests.testLibraryPreferredFilterFollowsReadingPriority` | — |
| 29 | `library.initial-filter-priority` | Passed: `BookclubTests.testLibraryPreferredFilterFollowsReadingPriority` | — |
| 30 | `library.partial-domain-load` | Passed: `BookclubTests.testGlobalReloadAppliesClubsWhenLibraryDomainFails` | — |
| 31 | `search.serialized-add-handoff` | Passed: `BookclubTests.testSearchSerializesAddsUntilTheFirstBookIsHandedToShell` | — |
| 32 | `search.author-books-drawer` | Passed: `BookclubTests.testAuthorResultsMatchTheStructuredAuthorInsteadOfLooseSearchHits` | — |
| 33 | `search.detail-tab-exit` | Passed: `BookclubTests.testSelectingAnotherTabClearsSearchBookDetailRoute` | — |
| 34 | `navigation.active-tab-returns-root` | Passed: `BookclubTests.testSelectingCurrentTabReturnsToItsRoot` | — |
| 35 | `reading.progress-stable-during-save` | — | — |
| 36 | `reading.note-audience` | — | — |
| 37 | `reading.progress.absolute` | Passed: `BookclubTests.testBookPageJumpsUseTheOrderedOffsetsAndClampToBookBounds` | passed: `PersonalBookScreenTest.pageJumpsUseTheOrderedOffsetsAndClampToBookBounds` |
| 38 | `library.grid-card-geometry` | Passed: `ParityGoldenTests.testLibraryGridCoverSlotIgnoresRemoteImageAspectRatio`<br>Passed: `ParityGoldenTests.testLibraryGridCardsAlignAcrossOneAndTwoLineTitles` | — |
| 39 | `library.query-empty-and-date-range` | — | — |
| 40 | `library.status-label-and-progress-width` | — | — |
| 41 | `clubs.viewer-selection-copy` | — | — |
| 42 | `reading.progress-milestone-colors` | — | — |
| 43 | `reading.completion-feedback` | Passed: `BookclubTests.testCompletedBookActionsUseDistinctCopyInBothLanguages` | — |
| 44 | `reading.note-deletion-confirmation` | Passed: `BookclubTests.testNoteDeletionRemovesOnlyTheConfirmedOccurrence`<br>Passed: `BookclubTests.testNoteDeletionToastAnnouncesFailureAndResetsItsErrorToneAfterSuccess` | — |
| 45 | `reading.note-deletion-failure` | Passed: `BookclubTests.testNoteDeletionRejectsStaleConfirmationBeforeRequesting`<br>Passed: `BookclubTests.testNoteDeletionKeepsNotesOnFailureAndAppliesConfirmedSuccess` | — |
| 46 | `forms.consistent-label-and-field-spacing` | — | — |
| 47 | `reading.history-preserved-on-reread` | Passed: `BookclubTests.testReadAgainCreatesNewPassAndKeepsCompletedRecord`<br>Passed: `BookclubTests.testReadingHistoryKeepsEarlierPassesAndCalculatesDuration` | — |
| 48 | `reading.delete-history-eligibility` | Passed: `BookclubTests.testDeleteReadingRecordUsesAuthenticatedDeleteAndMutationID` | — |
| 49 | `reading.club-tape-eligibility` | Passed: `BookclubTests.testBookScreenClubConnectionIncludesPausedBookOutsideHomeFocus` | — |
| 50 | `club.vault-reactions-card` | Passed: `BookclubTests.testClubReactionsCardCopyAndStaticLabelContrast`<br>Failed: `ParityGoldenTests.testIOSClubVaultReactionsGoldenMatchesCurrentView` | — |
| 51 | `reactions.page-grouping-and-scope` | Passed: `BookclubTests.testPageReactionFeedMergesLegacyRangesAndAppliesPagePrivacyAndSort` | — |
| 52 | `reactions.composer-contract` | Passed: `ParityGoldenTests.testIOSReactionsComposerCurrentViewCandidates`<br>Failed: `ParityGoldenTests.testIOSReactionsComposerGoldensMatchCurrentViews`<br>Passed: `ParityGoldenTests.testIOSReactionComposerSheetPresentsLargeAndCanReopen` | — |
| 53 | `reactions.first-post-celebration` | Passed: `BookclubTests.testFirstReactionCelebrationRequiresLoadedPersonalFeedsAndIsOneShot`<br>Passed: `BookclubTests.testFirstReactionToastIsLocalized` | passed: `ReactionsModelsTest.firstReactionCelebrationRequiresLoadedPersonalFeedsAndIsOneShot` |
| 54 | `reactions.privacy-and-safety-actions` | Passed: `BookclubTests.testReactionAudienceHideBranchesAreExplicitAndFailClosed` | — |
| 55 | `reading.club-tape-motion` | Passed: `BookclubTests.testClubTapeMotionAndEmphasisFollowReadingState` | — |
| 56 | `club.invite-link-validation` | Passed: `BookclubTests.testAppDeepLinkRejectsHostileInvitationLinksAndUnrelatedQueries`<br>Passed: `BookclubTests.testManualInvitationRejectsContractInvalidTokensBeforeIntentOrPost` | — |
| 57 | `club.invite-intent-replacement` | Passed: `BookclubTests.testPendingInvitationCoordinatorReplacesDeduplicatesAndClearsInMemory`<br>Passed: `BookclubTests.testInvitationSheetDismissClearsRetryableFailureButNotReplacement` | — |
| 58 | `club.invite-auth-handoff-once` | Passed: `BookclubTests.testInvitationAcceptanceUsesOneAuthenticationHandoffAndKeepsIntentOwnership` | — |
| 59 | `club.invite-accepted-overlay` | Passed: `BookclubTests.testAcceptedClubRemainsVisibleAndRoutesWhenUnrelatedReloadsFail`<br>Passed: `BookclubTests.testAcceptedOverlaySurvivesFirstReconciliationAndRetiresOnLaterResponse` | — |
| 60 | `club.invitation-issue-capability` | Passed: `BookclubTests.testInvitationIssueCapabilityAllowsActiveOwnerWhenMembershipIsFull`<br>Passed: `BookclubTests.testInvitationIssueCapabilityRequiresActiveOwnerOrAdminInOpenClub` | — |
| 61 | `club.book-capacity` | Passed: `BookclubTests.testClubDetailSurfaceHidesAddAtCapacityButKeepsBookManagement`<br>Passed: `BookclubTests.testClubBookAddConflictUsesExplicitFullMessage`<br>Passed: `BookclubTests.testClubBookLimitCopyIsBilingualAndKeepsOperationalGuidanceSeparate` | passed: `ClubBookAddFailureTest.capacityConflictUsesFullMessage`<br>passed: `CopyCatalogTest.clubBookLimitExplanationCopyIsPresentAndBilingual` |
| 62 | `club.active-reader-one-book` | — | — |
| 63 | `club.rules.atomic-shared-reading-create` | — | — |
| 64 | `club.create.limit-error` | — | passed: `ClubErrorMappingTest.userClubLimitUsesNeutralLimitCopy` |
| 65 | `clubs.create.loaded-limit-sheet` | Passed: `BookclubTests.testClubsTabCreateAndEnterActionsUseFreeLimitAtTwoLoadedClubs` | — |
| 66 | `club.leaderboard-all-book-filters` | Passed: `BookclubTests.testClubLeaderboardOffersEveryClubBookAsFilter` | — |
| 67 | `club.detail.book-collection-density` | Passed: `BookclubTests.testClubBookCollectionCompactsOnlyMultiBookShelvesIntoADeck` | — |
| 68 | `club.detail.book-collection-default-list` | — | — |
| 69 | `loading.content-geometry-and-refresh` | Passed: `ParityGoldenTests.testIOSLoadingGoldensMatchCurrentViews` | — |
| 70 | `club.detail.shared-reading-selected-book` | Passed: `BookclubTests.testSharedReadingClubBooksPrioritizesAnActiveSelectionOverAPoll` | — |
| 71 | `club.detail.shared-reading-next-book-decision` | Passed: `BookclubTests.testSharedReadingClubBooksShowsRoleAppropriateEmptySelectionStates` | — |
| 72 | `club.shared-reading-poll-contract` | Passed: `BookclubTests.testSharedReadingPollTransportMatchesTheVersionedContract` | — |
| 73 | `club.shared-reading-poll-preview` | Passed: `BookclubTests.testSharedReadingPollPreviewUsesTheExactStableContractShortlist` | — |
| 74 | `club.detail.section-headers-and-collection-menu` | — | — |
| 75 | `club.detail.server-action-gating` | Passed: `BookclubTests.testClubDetailCapabilitiesUseIndependentServerActionsForDeleteEditAndLifecycle`<br>Passed: `BookclubTests.testClubDetailSurfaceFailsClosedForMissingOrInactiveViewerAndNonManagerBookControls` | — |
| 76 | `club.closed-read-only` | Passed: `BookclubTests.testClubReadOnlyFailsClosedForClosedAndUnknownStates`<br>Passed: `BookclubTests.testLifecycleCopyNamesClubAndExplainsReadOnlyPreservationInBothLanguages` | — |
| 77 | `club.start-reading-one-valid-move` | — | — |
| 78 | `club.shared-reading-random-preview` | Passed: `BookclubTests.testSharedReadingDrawLandsOnEveryPossibleWinner` | — |
| 79 | `club.shared-reading-manual-selection-and-duration` | — | — |
| 80 | `club.shared-reading-update-error` | — | — |
| 81 | `club.shared-reading-completion-feedback` | Passed: `BookclubTests.testSharedReadingCompletionCopyAndTransitionAreLocalized` | passed: `SharedReadingSelectionTest.sharedReadingCompletionOnlyAppearsForTheFinalizationTransition` |
| 82 | `club.shared-reading-scheduled-start-eligibility` | Passed: `BookclubTests.testSharedReadingStartActionIsAvailableForFutureScheduledRound` | passed: `SharedReadingSelectionTest.scheduledRoundStartIsAvailableBeforeItsScheduledTime` |
| 83 | `club.shared-reading-member-selection` | — | — |
| 84 | `club.shared-reading-selection-converges` | — | — |
| 85 | `club.vault-reading-actions` | Failed: `ParityGoldenTests.testIOSHomeClubStateGoldensMatchCurrentViews` | — |
| 86 | `library.mutation-refreshes-clubs` | — | — |
| 87 | `club.vault-missing-library-record-fails-closed` | — | — |
| 88 | `club.withdraw-preserves-personal-reading` | Passed: `BookclubTests.testWithdrawalCopyDistinguishesClubRemovalFromPersonalAbandonmentInBothLanguages` | — |
| 89 | `club.vault-average-includes-viewer` | — | — |
| 90 | `club.vault-shared-viewer-notes-use-common-feed` | — | — |
| 91 | `club.vault-personal-rating-and-note` | Passed: `BookclubTests.testClubVaultPersonalControlsUseContextualNoteAudienceAndSafeFallback` | passed: `PersonalBookScreenTest.clubVaultNoteDefaultsToCurrentEligibleClubBookOnly` |
| 92 | `club.member-block-confirmed-unblock-immediate` | — | — |
| 93 | `club.leave-owner-transfer-required` | Passed: `BookclubTests.testLeaveCoordinatorOwnershipRequiredRefreshesAndOnlyRoutesTransfer` | — |
| 94 | `club.leave-success-order` | Passed: `BookclubContractTests.testLeaveClubPostsStrictMutationWithBearerAnd204WithoutDecoding`<br>Passed: `BookclubTests.testLeaveCoordinator204CleanupOrderAndReloadFollowDismissal` | — |
| 95 | `club.lifecycle-returned-projection-first` | Passed: `BookclubTests.testLifecycleCloseInstallsReturnedClubBeforeOneRefreshLibraryReloadAndAnnouncement`<br>Passed: `BookclubTests.testLifecycleRefreshFailurePreservesReturnedClubAndRetryDoesNotRepeatMutation` | — |
| 96 | `club.book-delete-only-without-history` | Passed: `BookclubTests.testClubBookDeleteRemovesOnlyAfter204AndLeavesPersonalDataUntouched`<br>Passed: `BookclubTests.testClubBookInUseKeepsBookAndOffersArchiveWithoutWithdrawalCopy` | — |
| 97 | `club.book-ambiguous-retry-id` | Passed: `BookclubTests.testArchivePreservesClubReadingsAndUsesOneMutationIDOnAmbiguousRetry`<br>Passed: `BookclubTests.testNewClubBookActionGetsADifferentMutationID` | — |
| 98 | `club.past-read-picker-batch-add` | — | — |
| 99 | `club.invitation-list-preserves-rows-on-error` | Passed: `BookclubTests.testInvitationRefreshFailurePreservesRowsAndNeverBecomesEmpty`<br>Passed: `BookclubTests.testInvitationRefreshGenerationIgnoresStaleResponse` | — |
| 100 | `club.invitation-revoke-exact-open` | Passed: `BookclubTests.testInvitationCoordinatorOnlyAllowsExactOpenStatusToRevoke`<br>Passed: `BookclubTests.testInvitationRevokeUsesStableMutationIDAndReplacesOnlyReturnedRow` | — |
| 101 | `club.transfer-preview-identity-fence` | Passed: `BookclubTests.testOwnershipTransferLatePreviewACannotReplaceSelectedPreviewB`<br>Passed: `BookclubTests.testOwnershipTransferIneligibleNilAndUnknownReasonsNeverEnableConfirm` | — |
| 102 | `transport.success-status-is-operation-specific` | Passed: `BookclubContractTests.testInvitationIssueAndAcceptanceReject202DespiteValidResponseBodies`<br>Passed: `BookclubContractTests.testLeaveClubRejectsA204WithAResponseBody` | — |
| 103 | `transport.error-code-unknown-preserved` | Passed: `BookclubContractTests.testAPIClientPreservesUnknownErrorCodeFromTheStandardEnvelope` | — |
| 104 | `transport.mutation-id-lifetime` | Passed: `BookclubTests.testCreateInvitationReusesMutationIDAfterConnectivityRetry`<br>Passed: `BookclubTests.testOwnershipTransferCreatesMutationIDOnlyAtConfirmAndIgnoresDuplicateConfirm` | — |
| 105 | `transport.mutation-expiry-reconciliation` | — | — |
| 106 | `personal-reading.correction-recovery` | — | — |
| 107 | `transport.secret-redaction` | — | — |
| 108 | `push.account-master-gates-categories` | — | — |
| 109 | `push.first-launch-native-permission` | Passed: `PushNotificationsTests.testFirstLaunchPromptClaimsBeforeRequestForAllowAndDeny`<br>Passed: `PushNotificationsTests.testFirstLaunchPromptDoesNotRepeatAfterRelaunchOrDuplicateLaunch` | — |
| 110 | `push.token-protected-and-deferred-after-contract` | — | — |
| 111 | `push.notification-route-shared-parser` | — | — |
| 112 | `engagement.changelog-show-once` | Passed: `PushNotificationsTests.testChangelogPresentationGateWaitsForHigherPrioritySurfaces` | — |
| 113 | `push.inngest-server-only` | — | — |
| 114 | `badges.entry-points-and-shared-route` | — | — |
| 115 | `badges.catalogue-order-selection-and-adaptive-layout` | — | — |
| 116 | `badges.server-states-and-session-fencing` | — | — |
| 117 | `badges.copy-criteria-and-bounded-motion` | — | — |
| 118 | `badges.server-confirmed-award-celebration` | — | — |
| 119 | `club.image-original-bytes-and-authenticated-fallback` | Passed: `BookclubTests.testClubImageReferencePreservesOriginalPNGBytesAndDimensions`<br>Passed: `BookclubTests.testClubImageReferenceRejectsPayloadLargerThanThreeMegabytes`<br>Passed: `BookclubTests.testClubServiceCreateAndListSucceedWhenAuthenticatedImageHydrationFails` | — |
| 120 | `accessibility.reduce-motion-final-state` | — | — |
| 121 | `accessibility.rating-single-readout` | — | — |
| 122 | `reactions.merged-collapsed-accordion-and-owned-surface` | — | — |

## Separate non-exact and failed evidence lists

### No exact mapping

These IDs have no exact executed method for the named platform. Their fixture references may still point to source symbols or unexecuted/renamed tests.

**iOS (42 scenario rows):** `auth.password-reset.non-enumerating`, `navigation.club-selects-clubs-tab`, `navigation.book-preserves-origin-tab`, `library.initial-load-skeleton`, `reading.progress-stable-during-save`, `reading.note-audience`, `library.query-empty-and-date-range`, `library.status-label-and-progress-width`, `clubs.viewer-selection-copy`, `reading.progress-milestone-colors`, `forms.consistent-label-and-field-spacing`, `club.active-reader-one-book`, `club.rules.atomic-shared-reading-create`, `club.create.limit-error`, `club.detail.book-collection-default-list`, `club.detail.section-headers-and-collection-menu`, `club.start-reading-one-valid-move`, `club.shared-reading-manual-selection-and-duration`, `club.shared-reading-update-error`, `club.shared-reading-member-selection`, `club.shared-reading-selection-converges`, `library.mutation-refreshes-clubs`, `club.vault-missing-library-record-fails-closed`, `club.vault-average-includes-viewer`, `club.vault-shared-viewer-notes-use-common-feed`, `club.member-block-confirmed-unblock-immediate`, `club.past-read-picker-batch-add`, `transport.mutation-expiry-reconciliation`, `personal-reading.correction-recovery`, `transport.secret-redaction`, `push.account-master-gates-categories`, `push.token-protected-and-deferred-after-contract`, `push.notification-route-shared-parser`, `push.inngest-server-only`, `badges.entry-points-and-shared-route`, `badges.catalogue-order-selection-and-adaptive-layout`, `badges.server-states-and-session-fencing`, `badges.copy-criteria-and-bounded-motion`, `badges.server-confirmed-award-celebration`, `accessibility.reduce-motion-final-state`, `accessibility.rating-single-readout`, `reactions.merged-collapsed-accordion-and-owned-surface`

**Android (109 scenario rows):** `library.notes.detail-before-edit`, `legal.public-access`, `legal.support-contact`, `club.safety-report.entry-and-payload`, `club.restricted-projections-and-settings`, `auth.restore.valid-session`, `auth.restore.expired-session`, `auth.storage.memory-only`, `auth.sign-in.validation`, `auth.password-reset.non-enumerating`, `auth.link.replacement`, `auth.sign-out.local-convergence`, `auth.delete.requires-password`, `auth.profile.atomic-image-update`, `settings.language.region-then-user`, `settings.app-icon.single-choice`, `navigation.club-selects-clubs-tab`, `navigation.book-preserves-origin-tab`, `navigation.departed-club-tombstone`, `library.initial-load-skeleton`, `home.club-card-lifecycle-state`, `library.filter.reading-is-exact`, `library.initial-filter-priority`, `library.partial-domain-load`, `search.serialized-add-handoff`, `search.author-books-drawer`, `search.detail-tab-exit`, `navigation.active-tab-returns-root`, `reading.progress-stable-during-save`, `reading.note-audience`, `library.grid-card-geometry`, `library.query-empty-and-date-range`, `library.status-label-and-progress-width`, `clubs.viewer-selection-copy`, `reading.progress-milestone-colors`, `reading.completion-feedback`, `reading.note-deletion-confirmation`, `reading.note-deletion-failure`, `forms.consistent-label-and-field-spacing`, `reading.history-preserved-on-reread`, `reading.delete-history-eligibility`, `reading.club-tape-eligibility`, `club.vault-reactions-card`, `reactions.page-grouping-and-scope`, `reactions.composer-contract`, `reactions.privacy-and-safety-actions`, `reading.club-tape-motion`, `club.invite-link-validation`, `club.invite-intent-replacement`, `club.invite-auth-handoff-once`, `club.invite-accepted-overlay`, `club.invitation-issue-capability`, `club.active-reader-one-book`, `club.rules.atomic-shared-reading-create`, `clubs.create.loaded-limit-sheet`, `club.leaderboard-all-book-filters`, `club.detail.book-collection-density`, `club.detail.book-collection-default-list`, `loading.content-geometry-and-refresh`, `club.detail.shared-reading-selected-book`, `club.detail.shared-reading-next-book-decision`, `club.shared-reading-poll-contract`, `club.shared-reading-poll-preview`, `club.detail.section-headers-and-collection-menu`, `club.detail.server-action-gating`, `club.closed-read-only`, `club.start-reading-one-valid-move`, `club.shared-reading-random-preview`, `club.shared-reading-manual-selection-and-duration`, `club.shared-reading-update-error`, `club.shared-reading-member-selection`, `club.shared-reading-selection-converges`, `club.vault-reading-actions`, `library.mutation-refreshes-clubs`, `club.vault-missing-library-record-fails-closed`, `club.withdraw-preserves-personal-reading`, `club.vault-average-includes-viewer`, `club.vault-shared-viewer-notes-use-common-feed`, `club.member-block-confirmed-unblock-immediate`, `club.leave-owner-transfer-required`, `club.leave-success-order`, `club.lifecycle-returned-projection-first`, `club.book-delete-only-without-history`, `club.book-ambiguous-retry-id`, `club.past-read-picker-batch-add`, `club.invitation-list-preserves-rows-on-error`, `club.invitation-revoke-exact-open`, `club.transfer-preview-identity-fence`, `transport.success-status-is-operation-specific`, `transport.error-code-unknown-preserved`, `transport.mutation-id-lifetime`, `transport.mutation-expiry-reconciliation`, `personal-reading.correction-recovery`, `transport.secret-redaction`, `push.account-master-gates-categories`, `push.first-launch-native-permission`, `push.token-protected-and-deferred-after-contract`, `push.notification-route-shared-parser`, `engagement.changelog-show-once`, `push.inngest-server-only`, `badges.entry-points-and-shared-route`, `badges.catalogue-order-selection-and-adaptive-layout`, `badges.server-states-and-session-fencing`, `badges.copy-criteria-and-bounded-motion`, `badges.server-confirmed-award-celebration`, `club.image-original-bytes-and-authenticated-fallback`, `accessibility.reduce-motion-final-state`, `accessibility.rating-single-readout`, `reactions.merged-collapsed-accordion-and-owned-surface`
  - Android split: 48 rows have non-exact source/class references; 61 rows have no `androidEvidence` field.

### Missing method

These references name a method whose class ran but whose exact method was absent from the result file. This is evidence metadata drift or a stale method name, not a passing test.

**iOS (5 references):**
- `auth.password-reset.non-enumerating` — `BookclubTests.testPasswordResetUsesNonEnumeratingSuccessMessage`
- `reading.club-tape-eligibility` — `BookclubTests.testBookScreenClubConnectionIncludesClubOriginWantToReadByProviderIdentity`
- `club.create.limit-error` — `BookclubTests.testClubCreateLimitUsesAccountLimitCopyAndOtherFailuresStayGeneric`
- `club.shared-reading-update-error` — `BookclubTests.testSharedReadingUpdateErrorMessagePreservesServerReason`
- `club.shared-reading-update-error` — `BookclubTests.testSharedReadingUpdateErrorMessageFallsBackForBlankServerReason`

**Android:** none

### Related class or source symbol only

These references identify an executed class or source symbol without identifying an exact method. They are useful context but do not establish the scenario expectation.

**iOS (7 references):**
- `clubs.viewer-selection-copy` — `ParityGoldenTests`
- `reading.progress-milestone-colors` — `ParityGoldenTests`
- `reading.completion-feedback` — `ParityGoldenTests`
- `forms.consistent-label-and-field-spacing` — `ParityGoldenTests`
- `reactions.composer-contract` — `PageReactionTransportTests`
- `club.shared-reading-selection-converges` — `BookclubTests`
- `library.mutation-refreshes-clubs` — `LibraryClubRefreshTests`

**Android (10 references):**
- `auth.sign-in.email-not-verified` — `SessionViewModelAuthStateTest`
- `settings.app-icon.single-choice` — `AppIconManagerTest`
- `home.club-card-lifecycle-state` — `HomeClubCardPresentationTest`
- `library.initial-filter-priority` — `LibraryFilterPreferenceTest`
- `search.author-books-drawer` — `SearchBookAuthorTest`
- `navigation.active-tab-returns-root` — `NavigationStateTest`
- `reactions.page-grouping-and-scope` — `ReactionsModelsTest`
- `reactions.composer-contract` — `PageReactionServiceTest`
- `push.first-launch-native-permission` — `FirstLaunchNotificationPermissionTest`
- `engagement.changelog-show-once` — `ChangelogPresentationTest`

### Failed golden tests

The iOS result file contains six failed golden test cases. Three are exact references in the behavior fixture; the other three have no exact scenario reference. None is counted as a passed behavior test.

- **Failed:** `ParityGoldenTests/testIOSClubVaultPendingGoldenMatchesCurrentView()`
- **Failed:** `ParityGoldenTests/testIOSClubVaultReactionsGoldenMatchesCurrentView()`
- **Failed:** `ParityGoldenTests/testIOSHomeClubStateGoldensMatchCurrentViews()`
- **Failed:** `ParityGoldenTests/testIOSProductGoldensMatchCurrentViews()`
- **Failed:** `ParityGoldenTests/testIOSReactionsComposerGoldensMatchCurrentViews()`
- **Failed:** `ParityGoldenTests/testIOSReactionsGoldensMatchCurrentViews()`

Exact behavior rows that include a failed golden reference:

- `club.vault-reactions-card` — `ParityGoldenTests.testIOSClubVaultReactionsGoldenMatchesCurrentView`
- `reactions.composer-contract` — `ParityGoldenTests.testIOSReactionsComposerGoldensMatchCurrentViews`
- `club.vault-reading-actions` — `ParityGoldenTests.testIOSHomeClubStateGoldensMatchCurrentViews`

## Metadata references requiring reconciliation

These fixture names are intentionally shown as stale metadata. They are not aliases and were not counted as exact matches.

| Fixture reference or expectation | Current executed evidence | Semantic change |
| --- | --- | --- |
| `BookclubTests.testPasswordResetUsesNonEnumeratingSuccessMessage` | `BookclubTests.testPasswordResetRequestsLinkAndUsesNonEnumeratingSuccessMessage` (`BookclubTests.swift:2693`) | Method renamed; the non-enumerating success contract remains the tested behavior. |
| `BookclubTests.testClubCreateLimitUsesAccountLimitCopyAndOtherFailuresStayGeneric` | `BookclubTests.testClubCreateLimitAndOtherFailuresUseLocalizedCodeCopy` (`BookclubTests.swift:1742`) | Failure assertions now use localized API-code mapping rather than the older generic/server-prose wording. |
| `BookclubTests.testSharedReadingUpdateErrorMessagePreservesServerReason`; `...FallsBackForBlankServerReason` | `BookclubTests.testSharedReadingUpdateErrorMessageUsesLocalizedCodeCopy` (`:252`) and `...UsesLocalizedCodeCopyWhenServerReasonIsBlank` (`:270`) | Both paths now intentionally use localized code copy; raw server reason is not the expected UI text. |
| `BookclubTests.testBookScreenClubConnectionIncludesClubOriginWantToReadByProviderIdentity` | `BookclubTests.testBookScreenClubConnectionDoesNotTreatClubOriginWantToReadAsConnected` (`BookclubTests.swift:3884`) | Current behavior deliberately leaves a club-origin Want to Read book unconnected; the fixture expectation is reversed. |
| Changelog metadata saying four steps / about 76% | `PushNotificationsTests.testChangelogPresentationGateWaitsForHigherPrioritySurfaces` and related changelog tests | Current source/matrix describes five steps and 80%, including Dismiss and Done; stale copy must be reconciled before treating it as coverage. |

A targeted metadata reconciliation should validate fully qualified method names against the result node set; the existing parity checker only validates the first identifier at `scripts/parity/check_product_parity.py:1537`.

## Interpretation limits

- iOS exact methods are 123 executed references across 80 scenario rows; three of those references failed golden assertions. The result bundle still has 455 passing cases, but passing a transport, model, or golden test does not establish a native journey.
- Android exact methods are 25 executed references across 13 scenario rows. The 212 passing unit cases are valuable transport/model evidence, while the connected runtime ledger remains a separate, partial artifact.
- The parity checker at `scripts/parity/check_product_parity.py:1537` currently validates only the first identifier (`BookclubTests`) when checking some references. That check cannot replace this result-node comparison and can allow nonexistent fully qualified methods to pass metadata validation.
- The exact iOS result bundle is local to the audit machine. No credentials, bearer tokens, invitation tokens, authentication-link tokens, or request bodies are included here.
- The historical stateful-v2 probe passed 23 readback checks, and the focused
  stateful-v3 probe recorded 20 focused checks: 18 successful JSON readbacks and
  2 expected status negatives. Their embedded custom validators are not the
  current schema-validation authority. Separate AJV 2020 validation
  against `contracts/bookclub-api-v1.openapi.json` validated 16 read-only GET
  fanout responses and rejected four deliberately malformed samples. These
  fixture checks do not change the native totals above.
