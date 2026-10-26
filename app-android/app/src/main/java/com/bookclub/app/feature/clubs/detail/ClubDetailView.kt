package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.*
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.copy.*
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.lifecycle.*
import com.bookclub.app.feature.clubs.lifecycle.state.ClubLifecycleCoordinator
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.*
import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.state.ClubLeaveCoordinator
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state.*
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.sharedreading.models.*
import com.bookclub.app.feature.clubs.vault.models.isRetryableShelfMutationError
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.*
import java.util.UUID

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.bookclub.app.feature.clubs.detail.components.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** Storage adapter for SwiftUI's presentation fields and multifile view extensions. */
internal class ClubDetailViewState(val clubID: String, val store: LibraryStore, val service: ClubService,
    val bookSearchService: BookSearchService, val onOpenClubBook: (String) -> Unit, val onOpenMembers: () -> Unit,
    val onDeparted: () -> Unit, var copy: BookclubCopy, val authService: AuthService, val toasts: BookclubToastCenter,
    val dismiss: () -> Unit, val scope: CoroutineScope) {
    private val initialAccountID = authService.currentUser?.id
    private val initialSessionGeneration = authService.sessionGeneration
    fun isCurrentSession(): Boolean = initialAccountID != null && authService.currentUser?.id == initialAccountID && authService.sessionGeneration == initialSessionGeneration
    fun ensureCurrentSession() { if (!isCurrentSession()) throw CancellationException("Club presentation session changed") }
    val projection = ClubDetailProjection(service.snapshot(clubID))
    val lifecycle = ClubLifecycleCoordinator(club = projection.club,
        close = { ensureCurrentSession(); service.closeClub(clubID, it).also { ensureCurrentSession() } }, reopen = { ensureCurrentSession(); service.reopenClub(clubID, it).also { ensureCurrentSession() } }, fetch = { ensureCurrentSession(); service.club(clubID).also { ensureCurrentSession() } },
        refreshProjection = { ensureCurrentSession(); service.fetchSnapshot(clubID).also { ensureCurrentSession() } }, reloadLibrary = { ensureCurrentSession(); if (!store.reload()) throw ClubLifecycleCoordinatorError.LibraryRefreshFailed; ensureCurrentSession() },
        installReturnedClub = { ensureCurrentSession(); projection.applyReturnedClub(it); store.applyUpdatedClub(it) },
        installRefreshedSnapshot = { ensureCurrentSession(); projection.apply(service.store(it)) }, forgetAndDismiss = { ensureCurrentSession(); service.forgetSnapshot(clubID); store.removeClub(clubID) },
        announce = { if (isCurrentSession()) projection.recordLifecycleEvent(it) }, returnedClubInstalled = { if (isCurrentSession()) projection.recordLifecycleEvent(ClubLifecycleEvent.ReturnedClubInstalled(it)) })
    var isShowingBookPicker by mutableStateOf(false)
    var isShowingInvite by mutableStateOf(false)
    var isShowingSettings by mutableStateOf(false)
    var isShowingDelete by mutableStateOf(false)
    var isShowingClose by mutableStateOf(false)
    val closeSheetPresentationPolicy = ClubCloseSheetPresentationPolicy()
    var hasAppeared = false
    var readingSetupBook by mutableStateOf<APIClubBook?>(null)
    var resumingReadingID by mutableStateOf<String?>(null)
    var selectedMembership by mutableStateOf<APIClubMembership?>(null)
    var isShowingOwnershipTransfer by mutableStateOf(false)
    var ownershipTransferCoordinator by mutableStateOf<ClubOwnershipTransferCoordinator?>(null)
    var leaveCoordinator by mutableStateOf<ClubLeaveCoordinator?>(null)
    var isShowingLeave by mutableStateOf(false)
    var didExplicitlyCancelLeave = false
    var sharedReadingRounds by mutableStateOf<List<APISharedReadingRound>>(emptyList())
    var sharedReadingPolls by mutableStateOf<List<APISharedReadingPoll>>(emptyList())
    var participantSelectionRound by mutableStateOf<APISharedReadingRound?>(null)
    val pendingSelectionMutationIDs = mutableMapOf<String, String>()
    var hasLoadedSharedReading by mutableStateOf(false)
    var isLoadingSharedReading by mutableStateOf(false)
    var isSubmittingSharedReading by mutableStateOf(false)
    var sharedReadingErrorMessage by mutableStateOf<String?>(null)
    var sharedReadingLoadGeneration = 0L
    var sharedReadingSetupEntryMode by mutableStateOf<SharedReadingSetupEntryMode?>(null)
    var isShowingSharedReadingPollSetup by mutableStateOf(false)
    var isShowingAllClubBooks by mutableStateOf(false)
    var isShowingSafetyReport by mutableStateOf(false)
    var safetyReportTarget by mutableStateOf<SafetyReportTarget?>(null)
    var pendingSafetyReportTarget by mutableStateOf<SafetyReportTarget?>(null)
    var lastClubDataRefreshRevision = 0L
    var pastReadReviews by mutableStateOf<List<APIPastReadReview>>(emptyList())
    var isLoadingPastReadReviews by mutableStateOf(false)
    var pastReadReviewErrorMessage by mutableStateOf<String?>(null)
    var pastReadReviewLoadGeneration = 0L
    var isShowingPastReadReview by mutableStateOf(false)
    var resolvingPastReadReviewID by mutableStateOf<String?>(null)
    val pastReadReviewMutationIDs = mutableMapOf<String, String>()
    val club get() = projection.club
    val memberships get() = projection.memberships
    val membershipPolicy get() = projection.membershipPolicy
    val books get() = projection.books
    val readings get() = projection.readings
    val isSharedReadingMode get() = club?.readingMode == ClubReadingMode.SharedReading.rawValue
    val canManageSharedReading get() = surfaceCapabilities.allowsMutation(surfaceCapabilities.canManageSharedReading)
    val canVoteInSharedReadingPoll get() = surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading)
    val currentSharedReadingRound get() = sharedReadingRounds.firstOrNull { it.state == SharedReadingRoundState.Active }
        ?: sharedReadingRounds.firstOrNull { it.state == SharedReadingRoundState.Scheduled } ?: sharedReadingRounds.firstOrNull { !it.state.isKnown }
    val openSharedReadingPoll get() = sharedReadingPolls.firstOrNull { it.state == SharedReadingPollState.Open }
    val hasInlineClubBookCollection get() = if (isSharedReadingMode) currentSharedReadingRound != null else books.count { it.state != "past_read" } > 1
    val eligibleSharedReadingBooks get() = books.filter { book -> book.state == "available" && sharedReadingRounds.none { it.clubBookId == book.id } }
    val sharedReadingTaskID get() = "$clubID:${club?.readingMode ?: "loading"}"
    val pendingPastReadReviews get() = pastReadReviews.filter { it.pendingReview }
    val errorMessage get() = if (club != null) null else copy.text("clubLoadFailed").takeIf { lifecycle.phase in setOf(ClubLifecyclePhase.RetryableFailure, ClubLifecyclePhase.DeterministicFailure, ClubLifecyclePhase.AccessChanged, ClubLifecyclePhase.NotFound) }
    val surfaceCapabilities get() = ClubDetailSurfaceCapabilities.resolve(club, memberships, projection.clubBookPolicy,
        lifecycle.phase == ClubLifecyclePhase.Refreshing || ownershipTransferCoordinator?.isRefreshing == true)
    val ownershipTransferSnapshot get() = club?.let { ClubSnapshot(it, memberships, membershipPolicy, projection.clubBookPolicy, books = books, readings = readings) }
    val canViewReadingHistory get() = ClubAccess.canViewReadingHistory(club?.viewerMembership?.role)
    val canIssueInvitation get() = surfaceCapabilities.canInvite
}

@Composable
internal fun ClubDetailView(clubID: String, store: LibraryStore, service: ClubService, bookSearchService: BookSearchService,
    onOpenClubBook: (String) -> Unit, onOpenMembers: () -> Unit = {}, onDeparted: () -> Unit = {}) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val auth = LocalAuthService.current; val toasts = LocalBookclubToasts.current; val dismiss = LocalDismiss.current; val scope = LocalBookclubTaskScope.current
    val view = rememberBookclubRouteState("club-detail:$clubID") { ClubDetailViewState(clubID, store, service, bookSearchService, onOpenClubBook, onOpenMembers, onDeparted, copy, auth, toasts, dismiss, scope) }
    view.copy = copy
    val library by store.state.collectAsState()
    LaunchedEffect(clubID) { if (service.snapshot(clubID) == null) view.lifecycle.refresh() }
    LaunchedEffect(view.sharedReadingTaskID) { if (view.isSharedReadingMode) view.loadSharedReadingOverview() else view.resetSharedReadingOverview() }
    LaunchedEffect("$clubID:past-read-reviews") { view.loadPastReadReviews() }
    LaunchedEffect(view.projection.lifecycleEventRevision) { view.handleLifecycleEvent() }
    LaunchedEffect(view.lifecycle.phase) { view.handleLifecyclePhase(view.lifecycle.phase) }
    LaunchedEffect(library.clubDataRevision) { view.handleClubDataRevisionChange() }
    LaunchedEffect(view.sharedReadingRounds) { view.handleSharedReadingRoundsChange(view.sharedReadingRounds) }
    LaunchedEffect(view.isShowingClose) { view.handleCloseSheetPresentation(view.isShowingClose) }
    LaunchedEffect(view.leaveCoordinator?.phase) { view.handleLeavePhase(view.leaveCoordinator?.phase) }
    LaunchedEffect(view.isShowingLeave) { if (!view.isShowingLeave) view.handleLeaveSheetDismissed() }
    var wasShowingPastReadReview by remember { mutableStateOf(view.isShowingPastReadReview) }
    LaunchedEffect(view.isShowingPastReadReview) {
        val wasPresented = wasShowingPastReadReview; wasShowingPastReadReview = view.isShowingPastReadReview
        if (wasPresented && !view.isShowingPastReadReview) view.loadPastReadReviews()
    }
    LaunchedEffect(Unit) { view.handleAppear() }
    ClubDetailSheets(view) {
        Scaffold(topBar = { ClubDetailTopBar(clubID, view.club != null, copy, view.surfaceCapabilities, view.hasInlineClubBookCollection, view.isSharedReadingMode,
            view.lifecycle.phase == ClubLifecyclePhase.Refreshing, view.lifecycle.isWorking, view.canStartLeave, view.ownershipTransferCoordinator?.isRefreshing == true,
            view.leaveCoordinator?.isBlockingClubMutations == true, { view.isShowingAllClubBooks = true }, { view.isShowingInvite = true },
            { view.safetyReportTarget = SafetyReportTarget.ClubDetails(clubID); view.isShowingSafetyReport = true }, { view.isShowingBookPicker = true }, view::beginOwnershipTransfer,
            view::beginLeaveConfirmation, { view.isShowingSettings = true }, { scope.launch { view.lifecycle.reopen() } },
            { view.lifecycle.requestCloseConfirmation(); view.isShowingClose = view.lifecycle.phase == ClubLifecyclePhase.ConfirmingClose }, { view.isShowingDelete = true }) },
            bottomBar = { ClubDetailFloatingActions(copy, view.surfaceCapabilities, { view.isShowingInvite = true }, { view.isShowingBookPicker = true }) }) { insets ->
            Box(Modifier.padding(insets)) {
                BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.ClubDetail, topPadding = BookclubSpace.zero, bottomPadding = BookclubSpace.s1,
                    onRefresh = { scope.launch { view.refreshClubDetail() } }) {
                    val club = view.club
                    when {
                        club == null && view.errorMessage == null -> ClubDetailLoadingState(copy.text("clubLoading"))
                        club != null -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
                            ClubDetailHeader(club, copy, view.memberships.count { it.state == "active" }, view.books.size, ClubStatistics.pages(view.readings), ClubStatistics.days(club.createdAt),
                                view.pendingPastReadReviews.isNotEmpty(), view.pastReadReviewErrorMessage, view.isLoadingPastReadReviews,
                                { view.isShowingPastReadReview = true }, { scope.launch { view.loadPastReadReviews() } }, onOpenMembers, { view.isShowingAllClubBooks = true }) {
                                ClubLifecycleStatus(copy, view.projection.loadError, view.lifecycle.phase, view.lifecycle.failure, view.lifecycle.isWorking,
                                    { scope.launch { view.refreshClubDetail() } }, { scope.launch { view.lifecycle.retry() } })
                            }
                            ClubDetailSection(copy.text("clubBooksTitle")) {
                                val cap = view.surfaceCapabilities
                                ClubDetailBooksSection(club, view.books, view.readings, view.sharedReadingRounds, view.currentSharedReadingRound, view.openSharedReadingPoll, store, copy,
                                    if (view.isSharedReadingMode) cap.allowsMutation(cap.canAddClubBook || cap.canAddPastRead) else cap.canAddClubBook || cap.canAddPastRead,
                                    view.resumingReadingID == null && cap.allowsMutation(cap.canStartClubReading), view.canManageSharedReading, view.canVoteInSharedReadingPoll,
                                    view.hasLoadedSharedReading, view.isLoadingSharedReading, view.isSubmittingSharedReading, view.sharedReadingErrorMessage,
                                    { view.isShowingBookPicker = true }, onOpenClubBook, { view.readingSetupBook = it }, { scope.launch { view.resumeClubReading(it) } }, view::presentPendingParticipantSelection,
                                    { view.showSharedReadingSetup(SharedReadingSetupEntryMode.Manual) }, { view.showSharedReadingSetup(SharedReadingSetupEntryMode.Random) }, { view.isShowingSharedReadingPollSetup = true },
                                    { poll, id -> scope.launch { view.castSharedReadingPollVote(poll, id) } }, { scope.launch { view.cancelSharedReadingPoll(it) } }, { scope.launch { view.loadSharedReadingOverview() } },
                                    detailBinding({ view.isShowingAllClubBooks }) { view.isShowingAllClubBooks = it })
                            }
                            ClubDetailSection(copy.text("clubCompetitionTitle")) { ClubCompetition(view.books, view.readings, view.memberships, copy) }
                            ClubMembersSection(view.memberships, copy, view.surfaceCapabilities.allowsMutation(view.surfaceCapabilities.canManageMembers), view::canReportMembership, { view.selectedMembership = it })
                            if (view.canViewReadingHistory) ClubReadingsSection(view.readings, view.books, view.memberships, copy)
                        }
                        else -> ClubDetailErrorState(copy, view.errorMessage!!, view.lifecycle.phase == ClubLifecyclePhase.Refreshing) { scope.launch { view.lifecycle.refresh() } }
                    }
                }
            }
        }
    }
}
internal fun <T> detailBinding(read: () -> T, write: (T) -> Unit): MutableState<T> = object : MutableState<T> {
    override var value: T get() = read(); set(value) = write(value)
    override fun component1(): T = value
    override fun component2(): (T) -> Unit = write
}

@Composable
private fun ClubDetailSheets(view: ClubDetailViewState, content: @Composable () -> Unit) {
    ClubLeaveSheetModifier(view.club, view.copy, view.leaveCoordinator, detailBinding({ view.isShowingLeave }) { view.isShowingLeave = it },
        view::handleLeaveSheetDismissed, {
            view.didExplicitlyCancelLeave = true; view.leaveCoordinator?.cancel(); view.isShowingLeave = false; view.leaveCoordinator = null
        }) {
        val club = view.club
        if (club == null) content() else ClubBookSheets(view.clubID, view.service, view.bookSearchService, view.store, view.copy,
            view.books, view.projection.clubBookPolicy, view.surfaceCapabilities, club.allowsReadingImport == true, view.pendingPastReadReviews,
            view.isLoadingPastReadReviews, view.pastReadReviewErrorMessage, view.resolvingPastReadReviewID,
            detailBinding({ view.isShowingBookPicker }) { view.isShowingBookPicker = it },
            detailBinding({ view.isShowingPastReadReview }) { view.isShowingPastReadReview = it },
            detailBinding({ view.readingSetupBook }) { view.readingSetupBook = it },
            { view.lifecycle.refresh() }, view::adoptCreatedBook, { view.scope.launch { view.loadPastReadReviews() } },
            { review, outcome -> view.resolvePastReadReview(review, outcome) }, view::adoptStartedReading) {
            ClubSharedReadingSheets(club, view.books, view.eligibleSharedReadingBooks, view.store, view.isSubmittingSharedReading, view.sharedReadingErrorMessage,
                detailBinding({ view.sharedReadingSetupEntryMode }) { view.sharedReadingSetupEntryMode = it },
                detailBinding({ view.participantSelectionRound }) { view.participantSelectionRound = it },
                detailBinding({ view.isShowingSharedReadingPollSetup }) { view.isShowingSharedReadingPollSetup = it },
                { id, startsAt, duration -> view.createSharedReadingRound(id, startsAt, duration) },
                { reading, round, selection, recordID -> view.selectPendingClubReading(reading, round, selection, recordID) },
                { view.createSharedReadingPoll(it) }) {
                ClubMemberSheets(view.clubID, view.service, view.copy, view.surfaceCapabilities.allowsMutation(view.surfaceCapabilities.canManageMembers),
                    detailBinding({ view.selectedMembership }) { view.selectedMembership = it },
                    detailBinding({ view.isShowingSafetyReport }) { view.isShowingSafetyReport = it },
                    detailBinding({ view.safetyReportTarget }) { view.safetyReportTarget = it },
                    detailBinding({ view.pendingSafetyReportTarget }) { view.pendingSafetyReportTarget = it },
                    view::canReportMembership, { view.queueSafetyReport(SafetyReportTarget.MemberProfile(view.clubID, it.id)) }, view::applyMemberChange) {
                    ClubManagementSheets(club, view.service, view.copy, view.surfaceCapabilities, view.lifecycle, view.ownershipTransferCoordinator,
                        detailBinding({ view.isShowingInvite }) { view.isShowingInvite = it }, detailBinding({ view.isShowingSettings }) { view.isShowingSettings = it },
                        detailBinding({ view.isShowingClose }) { view.isShowingClose = it }, detailBinding({ view.isShowingDelete }) { view.isShowingDelete = it },
                        detailBinding({ view.isShowingOwnershipTransfer }) { view.isShowingOwnershipTransfer = it },
                        view::applySavedSettings, view::applyInvitationsClubUpdate, view::handleDeletedClub, { view.ownershipTransferCoordinator = null }, content)
                }
            }
        }
    }
}
