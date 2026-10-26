package com.bookclub.app.app

import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.ClubSettingsDraft
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.userbook.models.ReviewSaveResult
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.reactions.PageReactionAudienceUpdateRequest
import com.bookclub.app.core.product.reactions.PageReactionCreateRequest
import com.bookclub.app.core.product.reactions.PageReactionHideRequest
import com.bookclub.app.core.product.reactions.PageReactionMutationRequest
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.clubs.PastReadImportDraft
import com.bookclub.app.core.product.ProgressHistory
import com.bookclub.app.core.product.reactions.ReactionKind
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.core.product.streak.ActivityDayReason
import com.bookclub.app.core.product.safety.SafetyReportReason
import com.bookclub.app.core.product.safety.SafetyReportTarget

data class BookclubActions(
    val navigate: (AppRoute) -> Unit = {},
    val backToLanding: () -> Unit = {},
    val updateName: (String) -> Unit = {},
    val updateEmail: (String) -> Unit = {},
    val updatePassword: (String) -> Unit = {},
    val updateConfirmPassword: (String) -> Unit = {},
    val togglePasswordVisibility: () -> Unit = {},
    val signIn: () -> Unit = {},
    val createAccount: () -> Unit = {},
    val loadCurrentTermsPolicy: (ProductLanguage, Boolean) -> Unit = { _, _ -> },
    val setTermsAcceptance: (Boolean) -> Unit = {},
    val requestPasswordReset: () -> Unit = {},
    val resetPassword: () -> Unit = {},
    val retryEmailVerification: () -> Unit = {},
    val selectTab: (AppTab) -> Unit = {},
    val signOut: () -> Unit = {},
    val retryAgeLoad: () -> Unit = {},
    val selectBirthMonth: (Int?) -> Unit = {},
    val selectBirthYear: (Int?) -> Unit = {},
    val submitBirthDate: () -> Unit = {},
    val selectSignUpBirthMonth: (Int?) -> Unit = {},
    val selectSignUpBirthYear: (Int?) -> Unit = {},
    val completeBirthStep: () -> Unit = {},
    val setLanguage: (ProductLanguage) -> Unit = {},
    val setAppearance: (BookclubAppearance) -> Unit = {},
    val loadProgressHistory: suspend (String, ProgressHistorySort, Int) -> ProgressHistory = { _, _, _ -> ProgressHistory() },
    val setAppIcon: (BookclubAppIcon) -> Unit = {},
    val openDetail: (AppRoute) -> Unit = {},
    val closeDetail: () -> Unit = {},
    val showSheet: (ProductSheet) -> Unit = {},
    val dismissSheet: () -> Unit = {},
    val dismissSheetKeepingSettingsDraft: () -> Unit = {},
    val dismissInvitationSheet: (Long) -> Unit = {},
    val clearToast: () -> Unit = {},
    val clearAcceptedClubFeedback: () -> Unit = {},
    val dismissFinishCelebration: () -> Unit = {},
    val loadProduct: (Boolean) -> Unit = {},
    val reconcileExpiredMutation: () -> Unit = {},
    val dismissMutationReconciliation: () -> Unit = {},
    val loadBadges: (Boolean) -> Unit = {},
    val badgeAwardDidAppear: (String) -> Unit = {},
    val dismissBadgeAward: () -> Unit = {},
    val dismissBadgeAwardBatch: (List<String>) -> Unit = {},
    val advanceBadgeAward: () -> Unit = {},
    val selectBadge: (String) -> Unit = {},
    val closeBadgesDetail: () -> Unit = {},
    val selectLibraryFilter: (LibraryFilter) -> Unit = {},
    val setLibraryGrid: (Boolean) -> Unit = {},
    val updateBookPage: (String, Int, Boolean, PartialDate?) -> Unit = { _, _, _, _ -> },
    val startOrResumeReading: (String) -> Unit = {},
    val transitionReading: (String, ReadingTransition) -> Unit = { _, _ -> },
    val correctCompletion: (String) -> Unit = {},
    val setBookRating: (String, Double?) -> Unit = { _, _ -> },
    val loadUserBookAnnotations: (String, Boolean) -> Unit = { _, _ -> },
    val saveBookReview: (String, String?, String, Boolean, (ReviewSaveResult) -> Unit) -> Unit = { _, _, _, _, _ -> },
    val deleteBookReview: (String, String) -> Unit = { _, _ -> },
    val loadCommunityNotes: (String, String?) -> Unit = { _, _ -> },
    val loadCommunityNotesPage: (String, Int, String?) -> Unit = { _, _, _ -> },
    val resetCommunityNotesSheet: (String, String?) -> Unit = { _, _ -> },
    val updateBookNoteAudience: (String, String, UserBookAnnotationAudience) -> Unit = { _, _, _ -> },
    val loadAnnotationAudienceOptions: (String, Boolean) -> Unit = { _, _ -> },
    val clearBookOperationError: (String) -> Unit = {},
    val saveBookReaction: (String, ReactionKind, Int?, String?, String?, UserBookAnnotationAudience) -> Unit =
        { _, _, _, _, _, _ -> },
    val deleteBookReaction: (String, String) -> Unit = { _, _ -> },
    val hideBookReactionFromClub: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    val loadUserBookReactions: (String, Boolean) -> Unit = { _, _ -> },
    val loadClubBookReactions: (String, String, Boolean) -> Unit = { _, _, _ -> },
    val savePageReaction: (PageReactionCreateRequest) -> Unit = {},
    val deletePageReaction: (PageReactionMutationRequest) -> Unit = {},
    val updatePageReactionAudience: (PageReactionAudienceUpdateRequest) -> Unit = {},
    val hidePageReactionFromClub: (PageReactionHideRequest) -> Unit = {},
    val removeBook: (String) -> Unit = {},
    val addClubBookToLibrary: (String, String) -> Unit = { _, _ -> },
    val deleteReading: (String, String) -> Unit = { _, _ -> },
    val confirmImportedReadingRecord: (String) -> Unit = {},
    val resendEmailVerification: () -> Unit = {},
    val showStreakMonth: (Int) -> Unit = {},
    val retryStreak: () -> Unit = {},
    val setBookPlannedYear: (String, Int?) -> Unit = { _, _ -> },
    val setPlannedYear: suspend (Int?, String) -> LibraryBook? = { _, _ -> null },
    val logStreakDay: (String, Int, com.bookclub.app.core.product.PartialDate?, (Result<com.bookclub.app.core.product.streak.ActivityDayReason?>) -> Unit) -> Unit = { _, _, _, _ -> },
    val updateSearchTerm: (String) -> Unit = {},
    val submitSearch: () -> Unit = {},
    val loadMoreSearch: () -> Unit = {},
    val addSearchBook: (String) -> Unit = {},
    val openSearchDetail: (String) -> Unit = {},
    val openAuthorBooks: (String) -> Unit = {},
    val loadMoreAuthorBooks: () -> Unit = {},
    val loadClub: (String, Boolean) -> Unit = { _, _ -> },
    val updateCreateClubName: (String) -> Unit = {},
    val updateCreateClubDescription: (String) -> Unit = {},
    val setCreateClubAvatarPreset: (String?) -> Unit = {},
    val updateClubSettingsDraft: (ClubSettingsDraft) -> Unit = {},
    val setCreateClubAllowsReadingImport: (Boolean) -> Unit = {},
    val setCreateClubReadingRules: (String, Int, String) -> Unit = { _, _, _ -> },
    val createClub: () -> Unit = {},
    val updateInvitationToken: (String) -> Unit = {},
    val acceptInvitation: (String?) -> Unit = {},
    val issueInvitation: (String) -> Unit = {},
    val loadInvitations: (String) -> Unit = {},
    val revokeInvitation: (String, String) -> Unit = { _, _ -> },
    val loadSharedClubBook: (String, String) -> Unit = { _, _ -> },
    val loadSharedReadingRounds: (String) -> Unit = {},
    val createSharedReadingRound: (String, String, String?, Int?) -> Unit = { _, _, _, _ -> },
    val createSharedReadingPoll: (String, List<String>) -> Unit = { _, _ -> },
    val castSharedReadingPollVote: (String, String, String) -> Unit = { _, _, _ -> },
    val cancelSharedReadingPoll: (String, String) -> Unit = { _, _ -> },
    val patchSharedReadingRound: (String, String, String, Int) -> Unit = { _, _, _, _ -> },
    val sharedReadingRoundAction: (String, String, String, Int?) -> Unit = { _, _, _, _ -> },
    val selectPendingClubReading: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    val activateClubReading: (String, String) -> Unit = { _, _ -> },
    val createClubReading: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    val withdrawClubReading: (String, String) -> Unit = { _, _ -> },
    val changeMembership: (String, String, MembershipMutation) -> Unit = { _, _, _ -> },
    val removeMembership: (String, String) -> Unit = { _, _ -> },
    val updateClubSettings: (String, String?, String?, String?, Boolean?, String, Int, String, Boolean, Boolean, Boolean) -> Unit =
        { _, _, _, _, _, _, _, _, _, _, _ -> },
    val closeOrReopenClub: (String, Boolean) -> Unit = { _, _ -> },
    val leaveClub: (String) -> Unit = {},
    val deleteClub: (String) -> Unit = {},
    val addClubBook: (String, String) -> Unit = { _, _ -> },
    val addPastReadClubBook: (String, String) -> Unit = { _, _ -> },
    val addPastReadClubBookWithDraft: (String, String, PastReadImportDraft) -> Unit = { _, _, _ -> },
    val loadPastReadReviews: (String, Boolean) -> Unit = { _, _ -> },
    val resolvePastReadReview: (String, String, String) -> Unit = { _, _, _ -> },
    val confirmPastReadImport: (String, String) -> Unit = { _, _ -> },
    val updateClubBookSearchTerm: (String) -> Unit = {},
    val submitClubBookSearch: () -> Unit = {},
    val mutateClubBook: (String, String, ClubBookMutation) -> Unit = { _, _, _ -> },
    val finishClubBook: (String, String) -> Unit = { _, _ -> },
    val extendClubBookGrace: (String, String) -> Unit = { _, _ -> },
    val deleteClubBook: (String, String) -> Unit = { _, _ -> },
    val previewOwnershipTransfer: (String, String) -> Unit = { _, _ -> },
    val transferOwnership: (String, String) -> Unit = { _, _ -> },
    val reportSafetyConcern: (com.bookclub.app.core.product.safety.SafetyReportTarget) -> Unit = {},
    val submitSafetyReport: (com.bookclub.app.core.product.safety.SafetyReportTarget, Long, com.bookclub.app.core.product.safety.SafetyReportReason, String?, String) -> Unit = { _, _, _, _, _ -> },
    val clearSafetyReportError: () -> Unit = {},
)
