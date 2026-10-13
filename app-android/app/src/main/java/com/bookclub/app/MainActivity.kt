package com.bookclub.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider
import androidx.core.app.NotificationManagerCompat
import com.bookclub.app.app.SessionViewModel
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.BookclubApp
import com.bookclub.app.ui.theme.BookclubTheme

class MainActivity : ComponentActivity() {
    private lateinit var sessionViewModel: SessionViewModel

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NotificationPermissionRequestCode && ::sessionViewModel.isInitialized) {
            // Permission acceptance/denial is the lifecycle boundary for the existing
            // account-scoped synchronizer. The first-launch prompt itself never grants
            // server consent.
            sessionViewModel.onAppResume(notificationsPermissionGranted())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dependencies = (application as BookclubApplication).dependencies
        sessionViewModel = ViewModelProvider(
            this,
            SessionViewModel.Factory(
                repository = dependencies.authRepository,
                productRepository = dependencies.productRepository,
                copy = dependencies.copy,
                preferences = dependencies.preferences,
                appIconManager = dependencies.appIconManager,
                profileImages = dependencies.profileImages,
                mutationIntents = dependencies.mutationIntentStore,
                pushTokenSynchronizer = dependencies.pushTokenSynchronizer,
            ),
        )[SessionViewModel::class.java]
        dependencies.apiClient.onSessionInvalidated = { requestToken ->
            sessionViewModel.invalidateSession(requestToken)
        }
        dependencies.apiClient.onMutationSucceeded = sessionViewModel::onAuthenticatedMutationSucceeded
        sessionViewModel.handleIntent(intent)

        setContent {
            val state by sessionViewModel.state.collectAsState()
            // Stable for the activity's life: a fresh instance per state change would re-run every
            // composable that takes `actions` (the whole screen) on each streak page / refresh.
            val actions = remember {
                BookclubActions(
                    navigate = sessionViewModel::navigate,
                    backToLanding = sessionViewModel::backToLanding,
                    updateName = sessionViewModel::updateName,
                    updateEmail = sessionViewModel::updateEmail,
                    updatePassword = sessionViewModel::updatePassword,
                    updateConfirmPassword = sessionViewModel::updateConfirmPassword,
                    togglePasswordVisibility = sessionViewModel::togglePasswordVisibility,
                    signIn = sessionViewModel::signIn,
                    createAccount = sessionViewModel::createAccount,
                    requestPasswordReset = sessionViewModel::requestPasswordReset,
                    resetPassword = sessionViewModel::resetPassword,
                    retryEmailVerification = sessionViewModel::retryEmailVerification,
                    selectTab = sessionViewModel::selectTab,
                    signOut = sessionViewModel::signOut,
                    setLanguage = sessionViewModel::setLanguage,
                    setAppearance = sessionViewModel::setAppearance,
                    loadProgressHistory = sessionViewModel::loadProgressHistory,
                    setAppIcon = sessionViewModel::setAppIcon,
                    openDetail = sessionViewModel::openDetail,
                    closeDetail = sessionViewModel::closeDetail,
                    showSheet = sessionViewModel::showSheet,
                    dismissSheet = sessionViewModel::dismissSheet,
                    dismissSheetKeepingSettingsDraft = sessionViewModel::dismissSheetKeepingSettingsDraft,
                    setNoteEditorDraftDirty = sessionViewModel::setNoteEditorDraftDirty,
                    dismissInvitationSheet = sessionViewModel::dismissInvitationSheet,
                    clearToast = sessionViewModel::clearToast,
                    clearAcceptedClubFeedback = sessionViewModel::clearAcceptedClubFeedback,
                    dismissFinishCelebration = sessionViewModel::dismissFinishCelebration,
                    loadProduct = sessionViewModel::loadProduct,
                    reconcileExpiredMutation = sessionViewModel::reconcileExpiredMutation,
                    dismissMutationReconciliation = sessionViewModel::dismissMutationReconciliation,
                    loadBadges = sessionViewModel::loadBadges,
                    badgeAwardDidAppear = sessionViewModel::badgeAwardDidAppear,
                    dismissBadgeAward = sessionViewModel::dismissBadgeAward,
                    dismissBadgeAwardBatch = { ids -> sessionViewModel.dismissBadgeAward(ids) },
                    advanceBadgeAward = sessionViewModel::advanceBadgeAward,
                    selectBadge = sessionViewModel::selectBadge,
                    closeBadgesDetail = sessionViewModel::closeBadgesDetail,
                    selectLibraryFilter = sessionViewModel::selectLibraryFilter,
                    setLibraryGrid = sessionViewModel::setLibraryGrid,
                    updateBookPage = { id, page, finish, readAt -> sessionViewModel.updateBookPage(id, page, finish, readAt) },
                    startOrResumeReading = sessionViewModel::startOrResumeReading,
                    transitionReading = sessionViewModel::transitionReading,
                    correctCompletion = sessionViewModel::correctCompletion,
                    setBookRating = sessionViewModel::setBookRating,
                    loadUserBookAnnotations = sessionViewModel::loadUserBookAnnotations,
                    setBookNotes = sessionViewModel::setBookNotes,
                    setBookNotesAudience = sessionViewModel::setBookNotesAudience,
                    addBookReview = sessionViewModel::addBookReview,
                    updateBookReviewText = sessionViewModel::updateBookReviewText,
                    setBookNoteSharedWithCommunity = sessionViewModel::setBookNoteSharedWithCommunity,
                    loadCommunityNotes = sessionViewModel::loadCommunityNotes,
                    loadCommunityNotesPage = sessionViewModel::loadCommunityNotesPage,
                    resetCommunityNotesSheet = sessionViewModel::resetCommunityNotesSheet,
                    updateBookNoteAudience = sessionViewModel::updateBookNoteAudience,
                    updateBookNoteAudienceAndSharing = sessionViewModel::updateBookNoteAudienceAndSharing,
                    loadAnnotationAudienceOptions = sessionViewModel::loadAnnotationAudienceOptions,
                    clearBookOperationError = sessionViewModel::clearBookOperationError,
                    deleteBookNote = sessionViewModel::deleteBookNote,
                    saveBookReaction = sessionViewModel::saveBookReaction,
                    deleteBookReaction = sessionViewModel::deleteBookReaction,
                    hideBookReactionFromClub = sessionViewModel::hideBookReactionFromClub,
                    loadUserBookReactions = sessionViewModel::loadUserBookReactions,
                    loadClubBookReactions = sessionViewModel::loadClubBookReactions,
                    savePageReaction = sessionViewModel::savePageReaction,
                    deletePageReaction = sessionViewModel::deletePageReaction,
                    updatePageReactionAudience = sessionViewModel::updatePageReactionAudience,
                    hidePageReactionFromClub = sessionViewModel::hidePageReactionFromClub,
                    loadPageReactionMedia = sessionViewModel::loadPageReactionMedia,
                    removeBook = sessionViewModel::removeBook,
                    addClubBookToLibrary = sessionViewModel::addClubBookToLibrary,
                    deleteReading = sessionViewModel::deleteReading,
                    confirmImportedReadingRecord = sessionViewModel::confirmImportedReadingRecord,
                    startNameEdit = sessionViewModel::startNameEdit,
                    updateDraftName = sessionViewModel::updateDraftName,
                    saveName = sessionViewModel::saveName,
                    selectProfileImage = sessionViewModel::selectProfileImage,
                    removeProfileImage = sessionViewModel::removeProfileImage,
                    sendVerificationEmail = sessionViewModel::sendVerificationEmail,
                    resendEmailVerification = sessionViewModel::resendEmailVerification,
                    startPasswordChange = sessionViewModel::startPasswordChange,
                    sendAccountPasswordReset = sessionViewModel::sendAccountPasswordReset,
                    startDeleteAccount = sessionViewModel::startDeleteAccount,
                    updateDeletePassword = sessionViewModel::updateDeletePassword,
                    toggleDeletePasswordVisibility = sessionViewModel::toggleDeletePasswordVisibility,
                    confirmDeleteAccount = sessionViewModel::confirmDeleteAccount,
                    enableNotifications = sessionViewModel::enableNotifications,
                    disableNotifications = sessionViewModel::disableNotifications,
                    setStreakReminder = sessionViewModel::setStreakReminder,
                    setNewClubBookNotifications = sessionViewModel::setNewClubBookNotifications,
                    setMilestoneNotifications = sessionViewModel::setMilestoneNotifications,
                    showStreakMonth = sessionViewModel::showStreakMonth,
                    retryStreak = sessionViewModel::retryStreak,
                    logStreakDay = sessionViewModel::logStreakDay,
                    setStreakReminderHour = sessionViewModel::setStreakReminderHour,
                    acknowledgeChangelog = sessionViewModel::acknowledgeChangelog,
                    updateSearchTerm = sessionViewModel::updateSearchTerm,
                    submitSearch = sessionViewModel::submitSearch,
                    loadMoreSearch = sessionViewModel::loadMoreSearch,
                    addSearchBook = sessionViewModel::addSearchBook,
                    openSearchDetail = sessionViewModel::openSearchDetail,
                    openAuthorBooks = sessionViewModel::openAuthorBooks,
                    loadMoreAuthorBooks = sessionViewModel::loadMoreAuthorBooks,
                    loadClub = sessionViewModel::loadClub,
                    updateCreateClubName = sessionViewModel::updateCreateClubName,
                    updateCreateClubDescription = sessionViewModel::updateCreateClubDescription,
                    selectCreateClubImage = sessionViewModel::selectCreateClubImage,
                    removeCreateClubImage = sessionViewModel::removeCreateClubImage,
                    selectClubSettingsImage = sessionViewModel::selectClubSettingsImage,
                    removeClubSettingsImage = sessionViewModel::removeClubSettingsImage,
                    updateClubSettingsDraft = sessionViewModel::updateClubSettingsDraft,
                    setCreateClubAllowsReadingImport = sessionViewModel::setCreateClubAllowsReadingImport,
                    setCreateClubReadingRules = sessionViewModel::setCreateClubReadingRules,
                    createClub = sessionViewModel::createClub,
                    updateInvitationToken = sessionViewModel::updateInvitationToken,
                    acceptInvitation = sessionViewModel::acceptInvitation,
                    issueInvitation = sessionViewModel::issueInvitation,
                    loadInvitations = sessionViewModel::loadInvitations,
                    revokeInvitation = sessionViewModel::revokeInvitation,
                    loadSharedClubBook = sessionViewModel::loadSharedClubBook,
                    loadSharedReadingRounds = sessionViewModel::loadSharedReadingRounds,
                    createSharedReadingRound = sessionViewModel::createSharedReadingRound,
                    createSharedReadingPoll = sessionViewModel::createSharedReadingPoll,
                    castSharedReadingPollVote = sessionViewModel::castSharedReadingPollVote,
                    cancelSharedReadingPoll = sessionViewModel::cancelSharedReadingPoll,
                    patchSharedReadingRound = sessionViewModel::patchSharedReadingRound,
                    sharedReadingRoundAction = sessionViewModel::sharedReadingRoundAction,
                    selectPendingClubReading = sessionViewModel::selectPendingClubReading,
                    activateClubReading = sessionViewModel::activateClubReading,
                    createClubReading = sessionViewModel::createClubReading,
                    withdrawClubReading = { clubId, readingId ->
                        sessionViewModel.withdrawClubReading(clubId, readingId)
                    },
                    changeMembership = sessionViewModel::changeMembership,
                    removeMembership = sessionViewModel::removeMembership,
                    updateClubSettings = sessionViewModel::updateClubSettings,
                    closeOrReopenClub = { clubId, reopen ->
                        sessionViewModel.closeOrReopenClub(clubId, reopen)
                    },
                    leaveClub = { clubId -> sessionViewModel.leaveClub(clubId) },
                    deleteClub = sessionViewModel::deleteClub,
                    addClubBook = sessionViewModel::addClubBook,
                    addPastReadClubBook = sessionViewModel::addPastReadClubBook,
                    addPastReadClubBookWithDraft = sessionViewModel::addPastReadClubBookWithDraft,
                    loadPastReadReviews = sessionViewModel::loadPastReadReviews,
                    resolvePastReadReview = sessionViewModel::resolvePastReadReview,
                    confirmPastReadImport = sessionViewModel::confirmPastReadImport,
                    updateClubBookSearchTerm = sessionViewModel::updateClubBookSearchTerm,
                    submitClubBookSearch = sessionViewModel::submitClubBookSearch,
                    mutateClubBook = { clubId, clubBookId, mutation ->
                        sessionViewModel.mutateClubBook(clubId, clubBookId, mutation)
                    },
                    finishClubBook = sessionViewModel::finishClubBook,
                    extendClubBookGrace = sessionViewModel::extendClubBookGrace,
                    deleteClubBook = { clubId, clubBookId ->
                        sessionViewModel.deleteClubBook(clubId, clubBookId)
                    },
                    previewOwnershipTransfer = sessionViewModel::previewOwnershipTransfer,
                    transferOwnership = { clubId, candidateId ->
                        sessionViewModel.transferOwnership(clubId, candidateId)
                    },
                    reportSafetyConcern = sessionViewModel::reportSafetyConcern,
                    submitSafetyReport = sessionViewModel::submitSafetyReport,
                    clearSafetyReportError = sessionViewModel::clearSafetyReportError,
                )
            }
            BookclubTheme(darkTheme = state.appearance == BookclubAppearance.Dark) {
                BookclubApp(
                    state = state,
                    copy = dependencies.copy,
                    legalAccess = LegalAccessConfiguration.fromBuildConfig,
                    actions = actions,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sessionViewModel.handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (::sessionViewModel.isInitialized) {
            val promptRequested = requestFirstLaunchNotificationPermission()
            if (!promptRequested) {
                sessionViewModel.onAppResume(notificationsPermissionGranted())
            }
        }
    }

    private fun requestFirstLaunchNotificationPermission(): Boolean {
        val dependencies = (application as BookclubApplication).dependencies
        return when (
            firstLaunchNotificationPermissionAction(
                apiLevel = Build.VERSION.SDK_INT,
                postNotificationsPermissionGranted = postNotificationsPermissionGranted(),
                promptAttempted = dependencies.preferences.notificationPermissionPromptV1Attempted(),
                claimPrompt = dependencies.preferences::claimNotificationPermissionPromptV1,
                requestPermission = { requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NotificationPermissionRequestCode,
                ) },
            )
        ) {
            FirstLaunchNotificationPermissionAction.Requested -> true
            FirstLaunchNotificationPermissionAction.AlreadyCompleted,
            FirstLaunchNotificationPermissionAction.RecordedOnly,
            FirstLaunchNotificationPermissionAction.NotRecorded -> false
        }
    }

    private fun postNotificationsPermissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun notificationsPermissionGranted(): Boolean =
        notificationsPermissionGranted(
            apiLevel = Build.VERSION.SDK_INT,
            postNotificationsPermissionGranted =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
            notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled(),
        )

    private companion object {
        const val NotificationPermissionRequestCode = 1201
    }
}

/** Pure permission policy so API-level and channel-disabled cases can be unit-tested. */
internal fun notificationsPermissionGranted(
    apiLevel: Int,
    postNotificationsPermissionGranted: Boolean,
    notificationsEnabled: Boolean,
): Boolean = notificationsEnabled &&
    (apiLevel < Build.VERSION_CODES.TIRAMISU || postNotificationsPermissionGranted)

internal enum class FirstLaunchNotificationPermissionAction {
    AlreadyCompleted,
    RecordedOnly,
    Requested,
    NotRecorded,
}

/**
 * Pure first-launch policy. Recording happens before the callback that launches the
 * native dialog; API 26–32 deterministically record eligibility without requesting a
 * runtime permission that those releases do not expose.
 */
internal fun firstLaunchNotificationPermissionAction(
    apiLevel: Int,
    postNotificationsPermissionGranted: Boolean,
    promptAttempted: Boolean,
    claimPrompt: () -> Boolean,
    requestPermission: () -> Unit,
): FirstLaunchNotificationPermissionAction {
    if (promptAttempted) return FirstLaunchNotificationPermissionAction.AlreadyCompleted
    if (!claimPrompt()) return FirstLaunchNotificationPermissionAction.NotRecorded
    if (apiLevel < Build.VERSION_CODES.TIRAMISU || postNotificationsPermissionGranted) {
        return FirstLaunchNotificationPermissionAction.RecordedOnly
    }
    requestPermission()
    return FirstLaunchNotificationPermissionAction.Requested
}
