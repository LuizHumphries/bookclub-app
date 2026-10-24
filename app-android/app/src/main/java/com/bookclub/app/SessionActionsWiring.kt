package com.bookclub.app

import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.SessionViewModel

/**
 * Wires every UI callback to the [SessionViewModel], one cohesive group per product area.
 * [BookclubActions] stays a single flat holder so screens keep `actions.x` call sites.
 */
internal fun SessionViewModel.bookclubActions(): BookclubActions = BookclubActions()
    .withShellActions(this)
    .withLibraryActions(this)
    .withReactionActions(this)
    .withClubActions(this)
    .withAchievementActions(this)

/** App shell, navigation, auth, account, notifications and search-independent settings. */
private fun BookclubActions.withShellActions(vm: SessionViewModel): BookclubActions = copy(
        navigate = vm::navigate,
        backToLanding = vm::backToLanding,
        updateName = vm::updateName,
        updateEmail = vm::updateEmail,
        updatePassword = vm::updatePassword,
        updateConfirmPassword = vm::updateConfirmPassword,
        togglePasswordVisibility = vm::togglePasswordVisibility,
        signIn = vm::signIn,
        createAccount = vm::createAccount,
        loadCurrentTermsPolicy = vm::loadCurrentTermsPolicy,
        setTermsAcceptance = vm::setTermsAcceptance,
        requestPasswordReset = vm::requestPasswordReset,
        resetPassword = vm::resetPassword,
        retryEmailVerification = vm::retryEmailVerification,
        selectTab = vm::selectTab,
        signOut = vm::signOut,
        retryAgeLoad = vm::retryAgeLoad,
        selectBirthMonth = vm::selectBirthMonth,
        selectBirthYear = vm::selectBirthYear,
        submitBirthDate = vm::submitBirthDate,
        selectSignUpBirthMonth = vm::selectSignUpBirthMonth,
        selectSignUpBirthYear = vm::selectSignUpBirthYear,
        completeBirthStep = vm::completeBirthStep,
        setLanguage = vm::setLanguage,
        setAppearance = vm::setAppearance,
        setAppIcon = vm::setAppIcon,
        openDetail = vm::openDetail,
        closeDetail = vm::closeDetail,
        showSheet = vm::showSheet,
        dismissSheet = vm::dismissSheet,
        dismissSheetKeepingSettingsDraft = vm::dismissSheetKeepingSettingsDraft,
        clearToast = vm::clearToast,
        dismissFinishCelebration = vm::dismissFinishCelebration,
        reconcileExpiredMutation = vm::reconcileExpiredMutation,
        dismissMutationReconciliation = vm::dismissMutationReconciliation,
        badgeAwardDidAppear = vm::badgeAwardDidAppear,
        correctCompletion = vm::correctCompletion,
        startNameEdit = vm::startNameEdit,
        updateDraftName = vm::updateDraftName,
        saveName = vm::saveName,
        selectProfileImage = vm::selectProfileImage,
        removeProfileImage = vm::removeProfileImage,
        sendVerificationEmail = vm::sendVerificationEmail,
        resendEmailVerification = vm::resendEmailVerification,
        startPasswordChange = vm::startPasswordChange,
        sendAccountPasswordReset = vm::sendAccountPasswordReset,
        startDeleteAccount = vm::startDeleteAccount,
        updateDeletePassword = vm::updateDeletePassword,
        toggleDeletePasswordVisibility = vm::toggleDeletePasswordVisibility,
        confirmDeleteAccount = vm::confirmDeleteAccount,
        loadAccountExportStatus = vm::loadAccountExportStatus,
        requestAccountExport = vm::requestAccountExport,
        refreshAccountExportStatus = vm::refreshAccountExportStatus,
        enableNotifications = vm::enableNotifications,
        disableNotifications = vm::disableNotifications,
        setMilestoneNotifications = vm::setMilestoneNotifications,
        acknowledgeChangelog = vm::acknowledgeChangelog,
)

/** Library, personal reading, books, notes and search. */
private fun BookclubActions.withLibraryActions(vm: SessionViewModel): BookclubActions = copy(
        loadProgressHistory = vm::loadProgressHistory,
        setNoteEditorDraftDirty = vm::setNoteEditorDraftDirty,
        loadProduct = vm::loadProduct,
        selectLibraryFilter = vm::selectLibraryFilter,
        setLibraryGrid = vm::setLibraryGrid,
        updateBookPage = { id, page, finish, readAt -> vm.updateBookPage(id, page, finish, readAt) },
        startOrResumeReading = vm::startOrResumeReading,
        transitionReading = vm::transitionReading,
        setBookRating = vm::setBookRating,
        loadUserBookAnnotations = vm::loadUserBookAnnotations,
        setBookNotes = vm::setBookNotes,
        setBookNotesAudience = vm::setBookNotesAudience,
        addBookReview = vm::addBookReview,
        updateBookReviewText = vm::updateBookReviewText,
        setBookNoteSharedWithCommunity = vm::setBookNoteSharedWithCommunity,
        loadCommunityNotes = vm::loadCommunityNotes,
        loadCommunityNotesPage = vm::loadCommunityNotesPage,
        resetCommunityNotesSheet = vm::resetCommunityNotesSheet,
        updateBookNoteAudience = vm::updateBookNoteAudience,
        updateBookNoteAudienceAndSharing = vm::updateBookNoteAudienceAndSharing,
        loadAnnotationAudienceOptions = vm::loadAnnotationAudienceOptions,
        clearBookOperationError = vm::clearBookOperationError,
        deleteBookNote = vm::deleteBookNote,
        removeBook = vm::removeBook,
        deleteReading = vm::deleteReading,
        confirmImportedReadingRecord = vm::confirmImportedReadingRecord,
        updateSearchTerm = vm::updateSearchTerm,
        submitSearch = vm::submitSearch,
        loadMoreSearch = vm::loadMoreSearch,
        addSearchBook = vm::addSearchBook,
        openSearchDetail = vm::openSearchDetail,
        openAuthorBooks = vm::openAuthorBooks,
        loadMoreAuthorBooks = vm::loadMoreAuthorBooks,
        sharedReadingRoundAction = vm::sharedReadingRoundAction,
)

/** Book and page reactions. */
private fun BookclubActions.withReactionActions(vm: SessionViewModel): BookclubActions = copy(
        saveBookReaction = vm::saveBookReaction,
        deleteBookReaction = vm::deleteBookReaction,
        hideBookReactionFromClub = vm::hideBookReactionFromClub,
        loadUserBookReactions = vm::loadUserBookReactions,
        loadClubBookReactions = vm::loadClubBookReactions,
        savePageReaction = vm::savePageReaction,
        deletePageReaction = vm::deletePageReaction,
        updatePageReactionAudience = vm::updatePageReactionAudience,
        hidePageReactionFromClub = vm::hidePageReactionFromClub,
        loadPageReactionMedia = vm::loadPageReactionMedia,
)

/** Clubs, invitations, shared reading, memberships, past reads and safety reports. */
private fun BookclubActions.withClubActions(vm: SessionViewModel): BookclubActions = copy(
        dismissInvitationSheet = vm::dismissInvitationSheet,
        clearAcceptedClubFeedback = vm::clearAcceptedClubFeedback,
        addClubBookToLibrary = vm::addClubBookToLibrary,
        setNewClubBookNotifications = vm::setNewClubBookNotifications,
        loadClub = vm::loadClub,
        updateCreateClubName = vm::updateCreateClubName,
        updateCreateClubDescription = vm::updateCreateClubDescription,
        selectCreateClubImage = vm::selectCreateClubImage,
        removeCreateClubImage = vm::removeCreateClubImage,
        selectClubSettingsImage = vm::selectClubSettingsImage,
        removeClubSettingsImage = vm::removeClubSettingsImage,
        updateClubSettingsDraft = vm::updateClubSettingsDraft,
        setCreateClubAllowsReadingImport = vm::setCreateClubAllowsReadingImport,
        setCreateClubReadingRules = vm::setCreateClubReadingRules,
        createClub = vm::createClub,
        updateInvitationToken = vm::updateInvitationToken,
        acceptInvitation = vm::acceptInvitation,
        issueInvitation = vm::issueInvitation,
        loadInvitations = vm::loadInvitations,
        revokeInvitation = vm::revokeInvitation,
        loadSharedClubBook = vm::loadSharedClubBook,
        loadSharedReadingRounds = vm::loadSharedReadingRounds,
        createSharedReadingRound = vm::createSharedReadingRound,
        createSharedReadingPoll = vm::createSharedReadingPoll,
        castSharedReadingPollVote = vm::castSharedReadingPollVote,
        cancelSharedReadingPoll = vm::cancelSharedReadingPoll,
        patchSharedReadingRound = vm::patchSharedReadingRound,
        selectPendingClubReading = vm::selectPendingClubReading,
        activateClubReading = vm::activateClubReading,
        createClubReading = vm::createClubReading,
        withdrawClubReading = { clubId, readingId ->
            vm.withdrawClubReading(clubId, readingId)
        },
        changeMembership = vm::changeMembership,
        removeMembership = vm::removeMembership,
        updateClubSettings = vm::updateClubSettings,
        closeOrReopenClub = { clubId, reopen ->
            vm.closeOrReopenClub(clubId, reopen)
        },
        leaveClub = { clubId -> vm.leaveClub(clubId) },
        deleteClub = vm::deleteClub,
        addClubBook = vm::addClubBook,
        addPastReadClubBook = vm::addPastReadClubBook,
        addPastReadClubBookWithDraft = vm::addPastReadClubBookWithDraft,
        loadPastReadReviews = vm::loadPastReadReviews,
        resolvePastReadReview = vm::resolvePastReadReview,
        confirmPastReadImport = vm::confirmPastReadImport,
        updateClubBookSearchTerm = vm::updateClubBookSearchTerm,
        submitClubBookSearch = vm::submitClubBookSearch,
        mutateClubBook = { clubId, clubBookId, mutation ->
            vm.mutateClubBook(clubId, clubBookId, mutation)
        },
        finishClubBook = vm::finishClubBook,
        extendClubBookGrace = vm::extendClubBookGrace,
        deleteClubBook = { clubId, clubBookId ->
            vm.deleteClubBook(clubId, clubBookId)
        },
        previewOwnershipTransfer = vm::previewOwnershipTransfer,
        transferOwnership = { clubId, candidateId ->
            vm.transferOwnership(clubId, candidateId)
        },
        reportSafetyConcern = vm::reportSafetyConcern,
        submitSafetyReport = vm::submitSafetyReport,
        clearSafetyReportError = vm::clearSafetyReportError,
)

/** Badges and the Home streak calendar. */
private fun BookclubActions.withAchievementActions(vm: SessionViewModel): BookclubActions = copy(
        loadBadges = vm::loadBadges,
        dismissBadgeAward = vm::dismissBadgeAward,
        dismissBadgeAwardBatch = { ids -> vm.dismissBadgeAward(ids) },
        advanceBadgeAward = vm::advanceBadgeAward,
        selectBadge = vm::selectBadge,
        closeBadgesDetail = vm::closeBadgesDetail,
        setStreakReminder = vm::setStreakReminder,
        showStreakMonth = vm::showStreakMonth,
        retryStreak = vm::retryStreak,
        logStreakDay = vm::logStreakDay,
        setStreakReminderHour = vm::setStreakReminderHour,
)
