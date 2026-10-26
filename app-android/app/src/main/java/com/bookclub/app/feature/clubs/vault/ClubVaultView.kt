package com.bookclub.app.feature.clubs.vault

import androidx.compose.runtime.*
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.copy.*
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.books.management.*
import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.books.management.state.ClubBookManagementCoordinator
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.*
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.models.*
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.state.ClubReadingWithdrawalCoordinator
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.*
import java.util.UUID

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import com.bookclub.app.feature.clubs.vault.components.*

import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** Compose state storage for SwiftUI's view fields and its concern extensions. */
internal class ClubVaultViewState(val clubID: String, val clubBookID: String, val store: LibraryStore,
    val service: ClubService, val bookSearchService: BookSearchService, var copy: BookclubCopy,
    val toasts: BookclubToastCenter, val dismiss: () -> Unit, val scope: CoroutineScope, val authService: AuthService,
    initialSharedEntries: List<APIClubBookShared>?) {
    private val initialAccountID = authService.currentUser?.id
    private val initialSessionGeneration = authService.sessionGeneration
    fun isCurrentSession(): Boolean = initialAccountID != null && authService.currentUser?.id == initialAccountID && authService.sessionGeneration == initialSessionGeneration
    fun ensureCurrentSession() { if (!isCurrentSession()) throw CancellationException("Club vault session changed") }
    var clubSnapshot by mutableStateOf(service.snapshot(clubID))
    var book by mutableStateOf(clubSnapshot?.books?.firstOrNull { it.id == clubBookID })
    var entries by mutableStateOf(initialSharedEntries.orEmpty())
    var isInitialLoad by mutableStateOf(initialSharedEntries == null)
    var loadError by mutableStateOf<String?>(null)
    var vaultError by mutableStateOf<String?>(null)
    var pageError by mutableStateOf<String?>(null)
    var isShowingSafetyReport by mutableStateOf(false)
    var safetyReportAnnotation by mutableStateOf<APIClubBookAnnotation?>(null)
    var isEditingPage by mutableStateOf(false)
    var isShowingAllEntries by mutableStateOf(false)
    var openedReview by mutableStateOf<OpenedClubReview?>(null)
    var allEntriesPage by mutableStateOf(1)
    var isPersonalMutationInFlight by mutableStateOf(false)
    var personalMutationError by mutableStateOf<String?>(null)
    var withdrawalCoordinator by mutableStateOf<ClubReadingWithdrawalCoordinator?>(null)
    var isShowingWithdrawal by mutableStateOf(false)
    var managementCoordinator by mutableStateOf<ClubBookManagementCoordinator?>(null)
    var isShowingBookManagement by mutableStateOf(false)
    var isAddingToLibrary by mutableStateOf(false)
    var addToLibraryError by mutableStateOf<String?>(null)
    var addToLibraryMutationID: String? = null
    var isShowingFinishConfirmation by mutableStateOf(false)
    var isShowingGraceConfirmation by mutableStateOf(false)
    var isShelfMutationInFlight by mutableStateOf(false)
    var shelfMutationError by mutableStateOf<String?>(null)
    var finishMutationID: String? = null
    var graceMutationID: String? = null
    var loadGeneration = 0L
    var lastClubDataRefreshRevision = 0L
    val accessibilityFocus = mutableStateOf<ClubVaultAccessibilityFocus?>(null)
    val localBook: LibraryBook? get() = book?.let { target -> store.books.firstOrNull {
        (it.book.source == target.book.source && it.book.id == target.book.id) ||
            (it.book.source == target.book.source && it.book.externalId != null && it.book.externalId == target.book.externalId)
    } }
    val viewerActiveReading get() = if (isInitialLoad || book?.state == "past_read") null else clubSnapshot?.viewerActiveReading(clubBookID)
    val canManageClubBooks get() = ClubBookManagementCapability.canManage(clubSnapshot)
    val isSharedReadingBook get() = clubSnapshot?.club?.readingMode == "shared_reading"
    private val viewerPendingReading: APIClubReading? get() {
        if (isInitialLoad || book == null || book?.state == "past_read") return null
        val snapshot = clubSnapshot ?: return null
        val viewer = snapshot.club.viewerMembership ?: return null
        if (snapshot.club.state != ClubState.Open || viewer.state != "active") return null
        val roster = snapshot.memberships.firstOrNull { it.id == viewer.id } ?: return null
        if (roster.state != "active" || roster.role != viewer.role) return null
        return snapshot.readings.firstOrNull { it.clubBookId == clubBookID && it.clubMembershipId == viewer.id && it.lifecycle == "pending" && it.outcome == null }
    }
    val needsSharedReadingSelection get() = isSharedReadingBook && viewerPendingReading != null
    val needsLibraryHydration get() = viewerActiveReading != null && localBook?.record == null
    val libraryProjectionUnavailable get() = localBook == null && (store.isInitialLoad || store.isLoading || store.loadFailed)
    val managementIsWorking get() = managementCoordinator?.isWorking == true || isShelfMutationInFlight
    val viewerMembershipID get() = clubSnapshot?.club?.viewerMembership?.id
    val reviewEntries get() = entries.filter { entry -> entry.annotations.any { it.isReview && !it.notesRestricted && it.text != null } }
    fun reportAnnotation(annotation: APIClubBookAnnotation) { safetyReportAnnotation = annotation; isShowingSafetyReport = true }
}

@Composable
internal fun ClubVaultView(clubID: String, clubBookID: String, store: LibraryStore, service: ClubService,
    bookSearchService: BookSearchService, initialSharedEntries: List<APIClubBookShared>? = null) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val toasts = LocalBookclubToasts.current
    val dismiss = LocalDismiss.current
    val scope = LocalBookclubTaskScope.current
    val authService = LocalAuthService.current
    val view = rememberBookclubRouteState("club-vault:$clubID:$clubBookID") { ClubVaultViewState(clubID, clubBookID, store, service, bookSearchService, copy, toasts, dismiss, scope, authService, initialSharedEntries) }
    view.copy = copy
    val library by store.state.collectAsState()
    LaunchedEffect(clubBookID) { view.load() }
    LaunchedEffect(library.clubDataRevision) { view.adoptClubDataRevision() }
    LaunchedEffect(view.withdrawalCoordinator?.phase) { view.handleWithdrawalPhase(view.withdrawalCoordinator?.phase) }
    LaunchedEffect(view.managementCoordinator?.phase) { view.handleManagementPhase(view.managementCoordinator?.phase) }
    ClubVaultPersonalSheets(view.localBook, copy, vaultBinding({ view.isEditingPage }) { view.isEditingPage = it },
        { entry, page, finish, readAt -> view.savePage(page, readAt, finish, entry.id) }) {
        ClubVaultEntrySheets(clubID, clubBookID, service, copy, view.reviewEntries, view.viewerMembershipID,
            view.localBook?.rating, view.viewerActiveReading?.trackedPages, view.safetyReportAnnotation,
            vaultBinding({ view.isShowingSafetyReport }) { view.isShowingSafetyReport = it }, vaultBinding({ view.isShowingAllEntries }) { view.isShowingAllEntries = it },
            vaultBinding({ view.openedReview }) { view.openedReview = it }, vaultBinding({ view.allEntriesPage }) { view.allEntriesPage = it }, view::reportAnnotation) {
            ClubVaultCoordinatorSheets(view.book, view.clubSnapshot?.club, copy,
                vaultBinding({ view.withdrawalCoordinator }) { view.withdrawalCoordinator = it }, vaultBinding({ view.isShowingWithdrawal }) { view.isShowingWithdrawal = it },
                vaultBinding({ view.managementCoordinator }) { view.managementCoordinator = it }, vaultBinding({ view.isShowingBookManagement }) { view.isShowingBookManagement = it }) {
                ClubVaultConfirmations(copy, vaultBinding({ view.isShowingFinishConfirmation }) { view.isShowingFinishConfirmation = it },
                    vaultBinding({ view.isShowingGraceConfirmation }) { view.isShowingGraceConfirmation = it },
                    { scope.launch { view.finishClubBook() } }, { scope.launch { view.extendClubBookGrace() } }) {
                    androidx.compose.material3.Scaffold(topBar = { ClubVaultToolbar(view.book, view.canManageClubBooks, copy, view.isSharedReadingBook, view.managementIsWorking,
                        { view.isShowingFinishConfirmation = true }, { view.isShowingGraceConfirmation = true }, view::beginArchive, view::beginUnarchive, view::beginDelete) }) { insets ->
                        Box(Modifier.padding(insets)) {
                            BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None, topPadding = BookclubSpace.stackSm,
                                isRefreshing = false, onRefresh = { scope.launch { view.load() } }) {
                                val book = view.book
                                when {
                                    book != null -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
                                        ClubVaultBookHeader(book, copy, view.accessibilityFocus)
                                        view.shelfMutationError?.let { BookclubNotice(it, true) }
                                        ClubVaultReaderActions(clubID, book, view.localBook, copy, view.needsSharedReadingSelection,
                                            view.libraryProjectionUnavailable, store.isInitialLoad || store.isLoading, store.isLoading, view.needsLibraryHydration,
                                            view.isAddingToLibrary, view.addToLibraryError, view.pageError, view.accessibilityFocus,
                                            { scope.launch { store.reload() } }, { view.pageError = null; view.isEditingPage = true }, { scope.launch { view.addToLibrary(book) } })
                                        view.personalMutationError?.let { BookclubNotice(it, true) }
                                        view.localBook?.let { entry -> ClubVaultPersonalRating(entry.rating, view.isPersonalMutationInFlight, copy) { view.saveRating(it, entry.id) } }
                                        if (view.viewerActiveReading != null) ClubReadingWithdrawalAction(book.book.title, copy, view::beginWithdrawal)
                                        if (view.isInitialLoad || view.vaultError == null || view.entries.isNotEmpty()) ClubVaultVerdictSection(view.isInitialLoad, ClubVaultVerdicts(view.entries, view.localBook?.rating), copy)
                                        ClubVaultNotesSection(copy, view.isInitialLoad, view.vaultError, view.entries.isNotEmpty(), view.reviewEntries, view.viewerMembershipID,
                                            view.localBook?.rating, view.viewerActiveReading?.trackedPages, { view.allEntriesPage = 1; view.isShowingAllEntries = true }, view::reportAnnotation)
                                        ClubVaultReactionsLink(clubID, clubBookID, view.localBook?.id, copy)
                                    }
                                    view.loadError != null -> ClubVaultLoadError(copy, view.loadError!!) { scope.launch { view.load() } }
                                    else -> ClubVaultLoadingState(copy.text("clubVaultLoading"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
internal fun <T> vaultBinding(read: () -> T, write: (T) -> Unit): MutableState<T> = object : MutableState<T> {
    override var value: T get() = read(); set(value) = write(value)
    override fun component1(): T = value
    override fun component2(): (T) -> Unit = write
}
