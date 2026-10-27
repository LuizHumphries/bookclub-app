package com.bookclub.app.feature.reactions.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBookAnnotation
import com.bookclub.app.feature.reactions.models.APIPageReaction
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.core.product.reactions.ReactionsRoute
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.reactions.ReactionsSort
import com.bookclub.app.core.product.reactions.toPageReactionRow
import com.bookclub.app.core.product.reactions.toClubPageReactionRow
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.reactions.models.ReactionsFeedSection
import com.bookclub.app.feature.reactions.models.orderedReactionsFeedSections
import com.bookclub.app.feature.reactions.models.reactionsTotalPages
import com.bookclub.app.ui.theme.BookclubToastCenter

/**
 * State and actions for one Reactions route, corresponding to iOS ReactionsModel.
 *
 * Compose snapshot state is the Android observation adapter. A model is retained by the
 * navigation entry, so feed data, filters, and presentation state belong to this route rather
 * than an app-wide map keyed by UserBook or ClubBook identifiers.
 */
internal class ReactionsModel(
    val route: ReactionsRoute,
    val libraryStore: LibraryStore,
    val service: ClubService,
    val viewerName: String?,
    val viewerPreset: String?,
    initialClubSnapshot: ClubSnapshot? = null,
    initialClubAnnotations: List<APIClubBookAnnotation> = emptyList(),
    initialClubPageReactions: List<APIPageReaction> = emptyList(),
    initialExpandedSectionIDs: Set<String> = emptySet(),
    val loadInitialClubData: Boolean = true,
) {
    private val initialScope: ReactionsScope = when {
        route.initialScope == ReactionsScope.Yours && route.hasPersonalScope -> ReactionsScope.Yours
        route.initialScope == ReactionsScope.Club && route.hasClubScope -> ReactionsScope.Club
        route.hasPersonalScope -> ReactionsScope.Yours
        else -> ReactionsScope.Club
    }

    var scope by mutableStateOf(initialScope)
    var sort by mutableStateOf(ReactionsSort.BookOrder)
    var privacyFilter by mutableStateOf(ReactionsPrivacyFilter.All)
    var clubOptions by mutableStateOf<List<ClubBookAudienceOption>>(emptyList())
    var selectedClub by mutableStateOf<ClubBookAudienceOption?>(null)
    var clubSnapshot by mutableStateOf(initialClubSnapshot)
    var clubAnnotations by mutableStateOf(initialClubAnnotations)
    var pageReactions by mutableStateOf<List<APIPageReaction>>(emptyList())
    var clubPageReactions by mutableStateOf(initialClubPageReactions)
    var ownerPageReactionsLoaded by mutableStateOf(false)
    var pageReactionsLoadFailed by mutableStateOf(false)
    var isLoadingOwnerPageReactions by mutableStateOf(false)
    var isLoadingClub by mutableStateOf(false)
    var ownerError by mutableStateOf<String?>(null)
    var clubError by mutableStateOf<String?>(null)
    var ownerLoadGeneration by mutableStateOf(0L)
    var clubLoadGeneration by mutableStateOf(0L)
    var audienceLoadGeneration by mutableStateOf(0L)
    var mutatingKeys by mutableStateOf<Set<String>>(emptySet())
    var mutationErrors by mutableStateOf<Map<String, String>>(emptyMap())
    var isLoading by mutableStateOf(true)
    var loadError by mutableStateOf<String?>(null)
    var ownerActionsLoadFailed by mutableStateOf(false)
    var expandedGroups by mutableStateOf(initialExpandedSectionIDs)
    var exactPage by mutableStateOf<Long?>(null)
    var filterMenuOpen by mutableStateOf(false)
    var sortMenuOpen by mutableStateOf(false)
    var jumpDialogOpen by mutableStateOf(false)
    var clubPickerOpen by mutableStateOf(false)
    internal val composer = ReactionsSubmissionState()
    var firstReactionSparkleTrigger by mutableStateOf(0)
    var pageAudienceTarget by mutableStateOf<PageReactionRow?>(null)
    var pageDeleteTarget by mutableStateOf<PageReactionRow?>(null)
    var pageReactionReportTarget by mutableStateOf<SafetyReportTarget?>(null)
    var pageReactionSaveError by mutableStateOf<String?>(null)
    var isAudienceOptionsLoaded by mutableStateOf(false)
    var isLoadingAudienceOptions by mutableStateOf(false)
    var audienceOptionsError by mutableStateOf<String?>(null)
    var isWorking by mutableStateOf(false)
    var pageReactionMutationError by mutableStateOf<String?>(null)
    var firstReactionCelebrated by mutableStateOf(false)

    internal var copy: BookclubCopy? = null
        private set
    private var toasts: BookclubToastCenter? = null
    private var dismiss: () -> Unit = {}

    internal fun bind(
        copy: BookclubCopy,
        toasts: BookclubToastCenter,
        dismiss: () -> Unit,
    ) {
        this.copy = copy
        this.toasts = toasts
        this.dismiss = dismiss
    }

    val entry get() = route.userBookId?.let(libraryStore::book)
    val activeClubID: String? get() = route.clubId ?: selectedClub?.clubID
    val activeClubBookID: String? get() = route.clubBookId ?: selectedClub?.clubBookID
    val activeClubBook: APIClubBook?
        get() = activeClubID?.let { clubID ->
            clubSnapshot?.takeIf { it.club.id == clubID }?.books
                ?.firstOrNull { it.id == activeClubBookID }
        }
    val book: com.bookclub.app.feature.userbook.models.APIBook?
        get() = entry?.book ?: activeClubBook?.book
    val hasPersonalScope: Boolean get() = route.hasPersonalScope
    val hasExplicitClubScope: Boolean get() = route.hasClubScope
    val hasBothScopes: Boolean get() = route.hasPersonalScope && hasClubScope
    val isShowingJump: Boolean get() = jumpDialogOpen
    val isShowingClubPicker: Boolean get() = clubPickerOpen
    val isShowingAudiencePicker: Boolean get() = pageAudienceTarget != null
    val isShowingReactionComposer: Boolean get() = composer.open

    val hasClubScope: Boolean
        get() {
            val personalBook = entry?.book
            return if (route.hasClubScope) {
                clubSnapshot?.let { snapshot ->
                    snapshot.club.id == route.clubId && snapshot.books.any {
                        it.id == route.clubBookId && (personalBook == null ||
                            com.bookclub.app.feature.reactions.models.matchingEdition(personalBook, it.book))
                    }
                } ?: true
            } else selectedClub?.let { selected ->
                val eligible = clubOptions.any {
                    it.clubID == selected.clubID && it.clubBookID == selected.clubBookID
                }
                val snapshot = clubSnapshot?.takeIf { it.club.id == selected.clubID }
                eligible && (snapshot == null || snapshot.books.firstOrNull { it.id == selected.clubBookID }
                    ?.let { book ->
                        personalBook == null ||
                            com.bookclub.app.feature.reactions.models.matchingEdition(personalBook, book.book)
                    } == true)
            }
                ?: false
        }

    val activeClubSnapshot: ClubSnapshot? get() = clubSnapshot
    val activeClubAnnotations: List<APIClubBookAnnotation> get() = clubAnnotations
    val clubName: String? get() = clubSnapshot?.club?.visibleName(text("clubRestrictedFallback")) ?: selectedClub?.clubName
    val ownerActionsError: String? get() = if (ownerActionsLoadFailed) {
        text("reactionsLoadFailed")
    } else null

    val visiblePageReactions: List<com.bookclub.app.core.product.reactions.PageReactionRow>
        get() = orderedReactionsFeedSections(
            pageReactions = if (scope == ReactionsScope.Yours) {
                pageReactions.map { it.toPageReactionRow() }
            } else {
                clubPageReactions.map { it.toClubPageReactionRow(clubSnapshot?.club?.viewerMembership?.id) }
            },
            exactPage = exactPage,
            privacyFilter = privacyFilter,
            scope = scope,
            sort = sort,
        ).flatMap(ReactionsFeedSection::pageRows)

    val feedSections: List<ReactionsFeedSection>
        get() = orderedReactionsFeedSections(
            pageReactions = if (scope == ReactionsScope.Yours) {
                pageReactions.map { it.toPageReactionRow() }
            } else {
                clubPageReactions.map { it.toClubPageReactionRow(clubSnapshot?.club?.viewerMembership?.id) }
            },
            exactPage = exactPage,
            privacyFilter = privacyFilter,
            scope = scope,
            sort = sort,
        )

    val totalPages: Long
        get() = reactionsTotalPages(
            entry = entry,
            sharedAnnotations = clubAnnotations,
            clubSnapshot = clubSnapshot,
            activeClubBookId = activeClubBookID,
        )

    val shouldCelebrateFirstOwnerReaction: Boolean
        get() = com.bookclub.app.feature.reactions.models.shouldCelebrateFirstReaction(
            hasPersonalBook = route.userBookId != null,
            ownerAnnotationsLoaded = entry?.userBook?.annotations != null,
            ownerPageReactionsLoaded = ownerPageReactionsLoaded,
            hasExistingReaction = entry?.noteAnnotations.orEmpty().any { it.reaction != null } || pageReactions.isNotEmpty(),
            alreadyCelebrated = firstReactionCelebrated,
        )

    val hasClubChoice: Boolean
        get() = com.bookclub.app.core.product.reactions.hasClubReactionsChoice(
            hasExplicitClubRoute = route.hasClubScope,
            validExplicitContext = hasClubScope,
            hasSelectedTarget = selectedClub != null,
            validSelectedTarget = selectedClub != null && hasClubScope,
            hasLoadedTarget = clubOptions.isNotEmpty(),
        )

    val pageReactionTarget: com.bookclub.app.core.product.reactions.PageReactionTarget
        get() = if (scope == ReactionsScope.Yours) {
            com.bookclub.app.core.product.reactions.PageReactionTarget(userBookId = route.userBookId)
        } else {
            com.bookclub.app.core.product.reactions.PageReactionTarget(clubId = activeClubID, clubBookId = activeClubBookID)
        }

    val pageCount: Long
        get() = entry?.pageCount ?: activeClubBook?.book?.pageCount?.toLong() ?: 0L
    val pageReactionKey: String get() = pageReactionTarget.key

    fun leave() = dismiss()

    fun beginPageReactionReport(target: SafetyReportTarget) {
        if (target is SafetyReportTarget.PageReaction) pageReactionReportTarget = target
    }

    fun clearPageReactionReport() {
        pageReactionReportTarget = null
    }

    suspend fun selectScope(value: ReactionsScope) {
        if (value == scope) return
        if (value == ReactionsScope.Club && !route.hasClubScope) {
            when (clubOptions.size) {
                0 -> return
                1 -> {
                    selectedClub = clubOptions.first()
                    clubSnapshot = null
                    clubAnnotations = emptyList()
                    clubPageReactions = emptyList()
                    scope = ReactionsScope.Club
                    exactPage = null
                    expandedGroups = emptySet()
                    loadClub()
                }
                else -> clubPickerOpen = true
            }
        } else {
            scope = value
            exactPage = null
            expandedGroups = emptySet()
        }
    }

    suspend fun selectClub(option: ClubBookAudienceOption) {
        selectedClub = option
        clubSnapshot = null
        clubAnnotations = emptyList()
        clubPageReactions = emptyList()
        scope = ReactionsScope.Club
        exactPage = null
        expandedGroups = emptySet()
        clubPickerOpen = false
        loadClub(option.clubID, option.clubBookID)
    }

    fun toggle(section: ReactionsFeedSection) {
        expandedGroups = if (section.id in expandedGroups) expandedGroups - section.id
        else expandedGroups + section.id
    }

    suspend fun openComposer() {
        if (book == null) return
        pageReactionSaveError = null
        composer.open = true
        composer.submissionStarted = false
        composer.observedSaving = false
        loadAudienceOptions(force = true)
    }

    suspend fun beginAudienceEdit(target: PageReactionRow) {
        if (route.userBookId == null) return
        pageAudienceTarget = target
        isLoadingAudienceOptions = true
        loadAudienceOptions(force = true)
    }

    fun requestDelete(target: PageReactionRow) {
        val isViewer = scope == ReactionsScope.Yours || target.isViewer
        if (!isViewer || isWorking) return
        pageDeleteTarget = target
    }

    fun clearPageReactionError() {
        pageReactionSaveError = null
        pageReactionMutationError = null
    }

    fun showToast(key: String, error: Boolean = false) {
        toasts?.show(text(key), isError = error)
    }

    fun text(key: String): String = checkNotNull(copy) {
        "ReactionsModel.bind must run before an action"
    }.text(key)

}
