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
            BookclubTheme(darkTheme = state.appearance == BookclubAppearance.Dark) {
                BookclubApp(
                    state = state,
                    copy = dependencies.copy,
                    legalAccess = LegalAccessConfiguration.fromBuildConfig,
                    actions = BookclubActions(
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
                        selectTab = sessionViewModel::selectTab,
                        signOut = sessionViewModel::signOut,
                        setLanguage = sessionViewModel::setLanguage,
                        setAppearance = sessionViewModel::setAppearance,
                        setAppIcon = sessionViewModel::setAppIcon,
                        openDetail = sessionViewModel::openDetail,
                        closeDetail = sessionViewModel::closeDetail,
                        showSheet = sessionViewModel::showSheet,
                        dismissSheet = sessionViewModel::dismissSheet,
                        dismissInvitationSheet = sessionViewModel::dismissInvitationSheet,
                        clearToast = sessionViewModel::clearToast,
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
                        updateBookPage = sessionViewModel::updateBookPage,
                        startOrResumeReading = sessionViewModel::startOrResumeReading,
                        transitionReading = sessionViewModel::transitionReading,
                        correctCompletion = sessionViewModel::correctCompletion,
                        setBookRating = sessionViewModel::setBookRating,
                        setBookNotes = sessionViewModel::setBookNotes,
                        setBookNotesAudience = sessionViewModel::setBookNotesAudience,
                        updateBookNoteAudience = sessionViewModel::updateBookNoteAudience,
                        loadAnnotationAudienceOptions = sessionViewModel::loadAnnotationAudienceOptions,
                        deleteBookNote = sessionViewModel::deleteBookNote,
                        removeBook = sessionViewModel::removeBook,
                        addClubBookToLibrary = sessionViewModel::addClubBookToLibrary,
                        deleteReading = sessionViewModel::deleteReading,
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
                        setStreakReminderHour = sessionViewModel::setStreakReminderHour,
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
                        setCreateClubPolicies = sessionViewModel::setCreateClubPolicies,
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
                        updateClubBookSearchTerm = sessionViewModel::updateClubBookSearchTerm,
                        submitClubBookSearch = sessionViewModel::submitClubBookSearch,
                        mutateClubBook = { clubId, clubBookId, mutation ->
                            sessionViewModel.mutateClubBook(clubId, clubBookId, mutation)
                        },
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
                    ),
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
            sessionViewModel.onAppResume(notificationsPermissionGranted())
        }
    }

    private fun notificationsPermissionGranted(): Boolean =
        notificationsPermissionGranted(
            apiLevel = Build.VERSION.SDK_INT,
            postNotificationsPermissionGranted =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
            notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled(),
        )
}

/** Pure permission policy so API-level and channel-disabled cases can be unit-tested. */
internal fun notificationsPermissionGranted(
    apiLevel: Int,
    postNotificationsPermissionGranted: Boolean,
    notificationsEnabled: Boolean,
): Boolean = notificationsEnabled &&
    (apiLevel < Build.VERSION_CODES.TIRAMISU || postNotificationsPermissionGranted)
