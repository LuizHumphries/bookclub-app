package com.bookclub.app.app

import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.clubs.ClubInvitation
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.clubs.ClubSummary
import com.bookclub.app.core.product.badges.BadgeDefinition
import com.bookclub.app.core.settings.EngagementSettings
import com.bookclub.app.core.product.clubs.IssuedClubInvitation
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.core.product.clubs.OwnershipTransferPreview
import com.bookclub.app.core.product.clubs.PastReadReview
import com.bookclub.app.core.product.catalog.SearchBook
import com.bookclub.app.core.product.clubs.SharedClubBookEntry
import com.bookclub.app.core.product.sharedreading.SharedReadingPoll
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.core.product.communitynotes.CommunityNote
import com.bookclub.app.core.product.safety.SafetyReportReceipt
import com.bookclub.app.core.product.safety.SafetyReportReason
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.badges.BadgeFamilyProgress
import com.bookclub.app.core.product.streak.ReadingCalendarDay
import com.bookclub.app.core.product.streak.ReadingStats

enum class BadgesLoadState { Idle, Loading, Loaded, Refreshing, Failed, SessionLost }

/** Free capacity policy: two Open owned Clubs and two total Memberships per user (server stays authoritative). */
internal const val FREE_OPEN_OWNED_CLUB_LIMIT = 2
internal const val FREE_TOTAL_MEMBERSHIP_LIMIT = 2

/** Open Clubs the reader owns; Closed Clubs do not consume the owned-Club limit. */
internal fun openOwnedClubCount(clubs: List<com.bookclub.app.core.product.clubs.Club>): Int = clubs.count {
    it.isOpen && it.viewerMembership?.role == "owner" && it.viewerMembership.state == "active"
}

/** Joining a Club (invitation) consumes a Membership: gated on the total Memberships the reader holds. */
internal fun isClubMembershipLimitReachedForFreeTier(clubs: List<com.bookclub.app.core.product.clubs.Club>): Boolean =
    clubs.size >= FREE_TOTAL_MEMBERSHIP_LIMIT

/** Creating a Club consumes an owned seat and a Membership: blocked by either limit. */
internal fun isClubCreationLimitReachedForFreeTier(clubs: List<com.bookclub.app.core.product.clubs.Club>): Boolean =
    openOwnedClubCount(clubs) >= FREE_OPEN_OWNED_CLUB_LIMIT || isClubMembershipLimitReachedForFreeTier(clubs)

enum class PastReadReviewsLoadState { Idle, Loading, Loaded, Refreshing, Failed }

/** Tracks badge awards already presented during the current authenticated session. */
internal class BadgeAwardTracker {
    private val presentedIds = mutableSetOf<String>()

    fun unseenAwards(items: List<BadgeDefinition>): List<BadgeDefinition> = items
        .distinctBy(BadgeDefinition::id)
        .filter { it.earnedAt != null && it.seenAt == null && it.id !in presentedIds }

    fun markPresented(id: String): Boolean {
        return presentedIds.add(id)
    }

    fun isPresented(id: String): Boolean = id in presentedIds

    fun presentedIds(items: List<BadgeDefinition>): Set<String> = items
        .map(BadgeDefinition::id)
        .filter(presentedIds::contains)
        .toSet()

    fun clear() {
        presentedIds.clear()
    }
}

data class BadgesUiState(
    val items: List<com.bookclub.app.core.product.badges.BadgeDefinition> = emptyList(),
    val families: List<com.bookclub.app.core.product.badges.BadgeFamilyProgress> = emptyList(),
    val state: BadgesLoadState = BadgesLoadState.Idle,
    val selectedId: String? = null,
    val errorMessage: String? = null,
    val awardQueue: List<com.bookclub.app.core.product.badges.BadgeDefinition> = emptyList(),
    val isAwardPresented: Boolean = false,
)

/**
 * Home streak surfaces. `stats` carries the server-owned streak and tier; the calendar holds the
 * visible month's activity days keyed by ISO date. A failed history load shows the unavailable
 * state (no marks, no streak number, neutral frame, retry) rather than inventing numbers.
 */
data class StreakUiState(
    val stats: com.bookclub.app.core.product.streak.ReadingStats? = null,
    /** First day of the visible month; null until the first stats/calendar load picks "today". */
    val visibleMonth: java.time.LocalDate? = null,
    val days: Map<String, com.bookclub.app.core.product.streak.ReadingCalendarDay> = emptyMap(),
    val isLoadingCalendar: Boolean = false,
    /** True while the reader deliberately sits on a month other than the profile's current one. */
    val paged: Boolean = false,
    /** The visible month's calendar could not be loaded (mirrors iOS `StreakStore.monthFailed`). */
    val monthFailed: Boolean = false,
    /** The reading stats (streak, tier) could not be loaded (mirrors iOS `StreakStore.statsFailed`). */
    val statsFailed: Boolean = false,
) {
    /** Streak or reading history could not be loaded; views show "unavailable", never zero or a stale tier. */
    val hasLoadFailure: Boolean get() = statsFailed || monthFailed

    /**
     * Like iOS, the calendar card needs stats (tier, reader's today); calendar data alone never shows it.
     * A failed history load still shows the section, in its unavailable state, so the streak is never
     * replaced by a misleading zero.
     */
    val showsCalendar: Boolean get() = visibleMonth != null && (stats != null || hasLoadFailure)

    /** The reader's local date as the API sees it; the device date until stats arrive. */
    val today: java.time.LocalDate
        get() = stats?.asOfDate?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
            ?: java.time.LocalDate.now()
}

data class AccountUiState(
    val message: String? = null,
    val messageIsError: Boolean = false,
    val isEditingName: Boolean = false,
    val draftName: String = "",
    val isUpdatingProfile: Boolean = false,
    val profileError: String? = null,
    val isSendingVerification: Boolean = false,
    val verificationMessage: String? = null,
    val isChangingPassword: Boolean = false,
    val isSendingResetLink: Boolean = false,
    val resetMessage: String? = null,
    val resetFailed: Boolean = false,
    val isConfirmingDelete: Boolean = false,
    val deletePassword: String = "",
    val deletePasswordVisible: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteError: String? = null,
    val localImagePath: String? = null,
    val sessionIsMemoryOnly: Boolean = false,
    val accountExportRequest: com.bookclub.app.core.product.accountexport.AccountExportRequest? = null,
    val isLoadingAccountExport: Boolean = false,
    val isRequestingAccountExport: Boolean = false,
    val accountExportNeedsStatusRefresh: Boolean = false,
    val accountExportError: AccountExportError? = null,
    val engagementSettings: EngagementSettings? = null,
    val isLoadingEngagementSettings: Boolean = false,
    val isUpdatingEngagementSettings: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val notificationsPermissionGranted: Boolean = true,
    val notificationsAvailable: Boolean = true,
    val notificationError: String? = null,
    val isChangelogDialogPresented: Boolean = false,
    val changelogAcknowledgementError: String? = null,
    val isChangelogAcknowledging: Boolean = false,
)

enum class AccountExportError {
    StatusUnavailable,
    RequestFailed,
}

data class LibraryUiState(
    val entries: List<LibraryEntry> = emptyList(),
    val clubs: List<Club> = emptyList(),
    val isInitialLoad: Boolean = true,
    val isLoading: Boolean = false,
    val libraryLoadFailed: Boolean = false,
    val clubsLoadFailed: Boolean = false,
    val filter: LibraryFilter = LibraryFilter.Reading,
    val showsGrid: Boolean = true,
    val mutatingIds: Set<String> = emptySet(),
    val operationErrors: Map<String, String> = emptyMap(),
    /** A ClubBook can be added directly from its vault before shared-reading setup. */
    val addingExternalBookId: String? = null,
    val externalBookAddError: String? = null,
    /** Books whose completion correction is still recoverable after DELETE or restart. */
    val pendingCompletionCorrectionIds: Set<String> = emptySet(),
    /** Current eligible ClubBook targets for each personal book's note audience editor. */
    val annotationAudienceOptions: Map<String, List<ClubBookAudienceOption>> = emptyMap(),
    val annotationAudienceLoadingIds: Set<String> = emptySet(),
    /** UserBook annotation detail requests that are still hydrating. */
    val notesLoadingIds: Set<String> = emptySet(),
    /** Books where creating a review hit REVIEW_ALREADY_EXISTS; the page offers to edit it. */
    val reviewConflictIds: Set<String> = emptySet(),
)

/**
 * Editable Club settings owned by the session rather than by one sheet subtree.
 *
 * The settings sheet can be replaced temporarily by the read-only Rules sheet or
 * the nested delete confirmation. Keeping this draft in the ViewModel preserves
 * the reader's in-progress values across those presentation identities.
 */
data class ClubSettingsDraft(
    val clubId: String,
    val name: String,
    val description: String,
    val nameWasEdited: Boolean,
    val descriptionWasEdited: Boolean,
    val allowsReadingImport: Boolean,
    val readingMode: String,
    val sharedReadingDurationDays: Int,
    val lateJoinPolicy: String,
)

data class AuthorBooksUiState(
    val author: String = "",
    val results: List<SearchBook> = emptyList(),
    val page: Int = 1,
    val hasNextPage: Boolean = false,
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
)

/** Paginated, anonymous "Notes from readers" for one book. */
data class CommunityNotesUiState(
    val notes: List<CommunityNote> = emptyList(),
    val phase: CommunityNotesPhase = CommunityNotesPhase.Idle,
    val hasNextPage: Boolean = false,
    /** Every shared note for the book; null when an older API does not send it. */
    val total: Long? = null,
    /** The page the "See more notes" sheet shows, five notes at a time; the inline preview stays on page one. */
    val sheetPage: Int = 1,
    val sheetNotes: List<CommunityNote> = emptyList(),
    val sheetHasNextPage: Boolean = false,
    val isLoadingSheet: Boolean = false,
    val sheetFailed: Boolean = false,
) {
    /** Pages of five. Without a total only the next page is known, so the count grows one at a time. */
    val sheetPageCount: Int
        get() = total?.let {
            ((it + COMMUNITY_NOTES_SHEET_PAGE_SIZE - 1) / COMMUNITY_NOTES_SHEET_PAGE_SIZE)
                .coerceIn(1L, COMMUNITY_NOTES_MAX_PAGE.toLong()).toInt()
        }
            ?: if (sheetHasNextPage) minOf(sheetPage + 1, COMMUNITY_NOTES_MAX_PAGE) else sheetPage
}

const val COMMUNITY_NOTES_SHEET_PAGE_SIZE = 5

/** The notes endpoint rejects `page` above 1,000, so the pager never advertises more. */
const val COMMUNITY_NOTES_MAX_PAGE = 1000

enum class CommunityNotesPhase { Idle, Loading, Loaded, Failed, NotFound }

data class SearchUiState(
    val term: String = "",
    val submittedTerm: String = "",
    val results: List<SearchBook> = emptyList(),
    val page: Int = 1,
    val hasNextPage: Boolean = false,
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val addingId: String? = null,
    val addedIds: Set<String> = emptySet(),
    val addErrorMessage: String? = null,
    val detailItemId: String? = null,
    val authorBooks: AuthorBooksUiState = AuthorBooksUiState(),
)

data class MutationReconciliationState(
    val operation: String,
    val target: String,
    val payload: String? = null,
)

data class ClubsUiState(
    val isLoadingList: Boolean = true,
    val listError: String? = null,
    /** One-shot feedback identity for the Club card published by invite acceptance. */
    val acceptedFeedbackClubId: String? = null,
    val acceptedFeedbackToken: Long = 0L,
    /** Complete list projections. These never stand in for a detail snapshot. */
    val summaries: Map<String, ClubSummary> = emptyMap(),
    val snapshots: Map<String, ClubSnapshot> = emptyMap(),
    val loadingClubIds: Set<String> = emptySet(),
    val detailErrors: Map<String, String> = emptyMap(),
    val acceptedMutationRefreshClubIds: Set<String> = emptySet(),
    val createName: String = "",
    val createDescription: String = "",
    val createImageReference: String? = null,
    val createAllowsReadingImport: Boolean = true,
    val createReadingMode: String = "shared_reading",
    val createSharedReadingDurationDays: Int = 30,
    val createLateJoinPolicy: String = "join_current",
    val isCreating: Boolean = false,
    val createError: String? = null,
    val bookPickerTerm: String = "",
    val bookPickerResults: List<SearchBook> = emptyList(),
    val bookPickerIsSearching: Boolean = false,
    val bookPickerHasSearched: Boolean = false,
    val bookPickerAddingId: String? = null,
    val bookPickerError: String? = null,
    val settingsDraft: ClubSettingsDraft? = null,
    val settingsImageReferences: Map<String, String?> = emptyMap(),
    val imageErrors: Map<String, String> = emptyMap(),
    val invitationToken: String = "",
    val invitationIsInbound: Boolean = false,
    val invitationIntentId: Long = 0L,
    val isAcceptingInvitation: Boolean = false,
    val invitationError: String? = null,
    val issuedInvitations: Map<String, IssuedClubInvitation> = emptyMap(),
    val invitationRows: Map<String, List<ClubInvitation>> = emptyMap(),
    val invitationLoadingClubIds: Set<String> = emptySet(),
    val invitationNotices: Map<String, String> = emptyMap(),
    val sharedEntries: Map<String, List<SharedClubBookEntry>> = emptyMap(),
    val sharedLoadingKeys: Set<String> = emptySet(),
    val sharedErrors: Map<String, String> = emptyMap(),
    val sharedReadingRounds: Map<String, List<SharedReadingRound>> = emptyMap(),
    val sharedReadingPolls: Map<String, List<SharedReadingPoll>> = emptyMap(),
    val sharedReadingLoadingClubIds: Set<String> = emptySet(),
    val sharedReadingErrors: Map<String, String> = emptyMap(),
    val pastReadReviews: Map<String, List<PastReadReview>> = emptyMap(),
    val pastReadReviewStates: Map<String, PastReadReviewsLoadState> = emptyMap(),
    val pastReadReviewErrors: Map<String, String> = emptyMap(),
    val pastReadReviewMutatingKeys: Set<String> = emptySet(),
    val transferPreviews: Map<String, OwnershipTransferPreview> = emptyMap(),
    val selectedTransferCandidate: String? = null,
    val safetyReportIsSubmitting: Boolean = false,
    val safetyReportError: String? = null,
    val safetyReportReceipt: SafetyReportReceipt? = null,
    val safetyReportPresentationId: Long = 0L,
    val isMutating: Boolean = false,
    val mutationMessage: String? = null,
    val mutationFailed: Boolean = false,
    val mutationErrorCode: String? = null,
    val departedClubIds: Set<String> = emptySet(),
)

sealed interface ProductSheet {
    data class Page(val userBookId: String) : ProductSheet
    data class NoteEditor(
        val userBookId: String,
        val clubId: String,
        val clubBookId: String,
        val kind: String = com.bookclub.app.core.product.userbook.AnnotationKind.NOTE,
        /** Set when editing the viewer's existing review; null composes a new annotation. */
        val editingAnnotationId: String? = null,
        val initialText: String = "",
    ) : ProductSheet
    data object EditName : ProductSheet
    data object ChangePassword : ProductSheet
    data object DeleteAccount : ProductSheet
    data object ClubLimit : ProductSheet
    data object EnterClub : ProductSheet
    data class AuthorBooks(val author: String) : ProductSheet
    data object ClubRulesInfo : ProductSheet
    data class ClubBooks(val clubId: String) : ProductSheet
    data class PastReadReviews(val clubId: String) : ProductSheet
    data class ClubReadingSetup(val clubId: String, val clubBookId: String) : ProductSheet
    data class ClubSettings(val clubId: String) : ProductSheet
    data class ClubDelete(val clubId: String) : ProductSheet
    data class ClubBookPicker(val clubId: String) : ProductSheet
    data class ClubInvite(val clubId: String) : ProductSheet
    data class ClubMemberActions(val clubId: String, val membershipId: String) : ProductSheet
    data class ClubMemberConfirm(
        val clubId: String,
        val membershipId: String,
        val action: String,
    ) : ProductSheet
    data class ClubLifecycle(val clubId: String, val action: String) : ProductSheet
    data class ClubLeave(val clubId: String) : ProductSheet
    data class ClubBookManagement(
        val clubId: String,
        val clubBookId: String,
        val intent: String,
    ) : ProductSheet
    data class ClubReadingWithdrawal(val clubId: String, val readingId: String) : ProductSheet
    data class InvitationRevoke(val clubId: String, val invitationId: String) : ProductSheet
    data class TransferConfirmation(val clubId: String, val candidateMembershipId: String) : ProductSheet
    data class SafetyReport(
        val target: SafetyReportTarget,
        val presentationId: Long,
        /** Optional seed used by deterministic previews; production entry points leave it empty. */
        val initialReason: SafetyReportReason? = null,
        val initialExplanation: String = "",
    ) : ProductSheet
    data class DeleteReading(val userBookId: String, val readingRecordId: String) : ProductSheet
    data class RemoveBook(val userBookId: String) : ProductSheet
}

data class ProductUiState(
    val account: AccountUiState = AccountUiState(),
    val library: LibraryUiState = LibraryUiState(),
    val search: SearchUiState = SearchUiState(),
    /** Keyed by book id, shared by the search detail and the personal book screen. */
    val communityNotes: Map<String, CommunityNotesUiState> = emptyMap(),
    val clubs: ClubsUiState = ClubsUiState(),
    val badges: BadgesUiState = BadgesUiState(),
    val streak: StreakUiState = StreakUiState(),
    val sheet: ProductSheet? = null,
    val sheetBackStack: List<ProductSheet> = emptyList(),
    val noteEditorDraftDirty: Boolean = false,
    val toast: String? = null,
    val finishCelebrationBookId: String? = null,
    val mutationReconciliation: MutationReconciliationState? = null,
)
