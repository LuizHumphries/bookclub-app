package com.bookclub.app.feature.reactions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClubBookAnnotation
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import com.bookclub.app.feature.clubs.vault.SafetyReportSheet
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.feature.reactions.components.ReactionsDialogs
import com.bookclub.app.feature.reactions.components.reactionsControlsItem
import com.bookclub.app.feature.reactions.components.reactionsErrorItems
import com.bookclub.app.feature.reactions.components.reactionsFeedItems
import com.bookclub.app.feature.reactions.models.APIPageReaction
import com.bookclub.app.feature.reactions.state.PageReactionComposerSubmissionEffects
import com.bookclub.app.feature.reactions.state.ReactionsScopeFallbackEffect
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.reactions.state.ReactionsModel
import com.bookclub.app.feature.reactions.state.load
import com.bookclub.app.feature.reactions.state.loadAudienceOptions
import com.bookclub.app.feature.reactions.state.loadClub
import com.bookclub.app.feature.reactions.state.loadOwnerPageReactions
import com.bookclub.app.feature.reactions.state.savePageReaction
import com.bookclub.app.feature.reactions.state.deletePageReaction
import com.bookclub.app.feature.reactions.state.hidePageReactionFromClub
import com.bookclub.app.feature.reactions.state.updatePageReactionAudience
import com.bookclub.app.ui.LocalBookclubSheetDismissAllowed
import com.bookclub.app.ui.LocalBookclubToasts
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.rememberBookclubRouteState
import com.bookclub.app.ui.components.BookclubLazyPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.launch

@Composable
fun ReactionsView(
    route: ReactionsRoute,
    store: LibraryStore,
    service: ClubService,
    viewerName: String? = null,
    viewerPreset: String? = null,
    initialClubSnapshot: ClubSnapshot? = null,
    initialClubAnnotations: List<APIClubBookAnnotation> = emptyList(),
    initialClubPageReactions: List<APIPageReaction> = emptyList(),
    initialExpandedSectionIDs: Set<String> = emptySet(),
    loadInitialClubData: Boolean = true,
) {
    val copy: ProductCopy = LocalProductCopy.current
    val modelCopy = copy.bookclubCopy(LocalAppSettings.current.language)
    val language: ProductLanguage = LocalProductLanguage.current
    val toasts = LocalBookclubToasts.current
    val dismiss = LocalDismiss.current
    val libraryState by store.state.collectAsState()
    val entry = route.userBookId?.let { id -> libraryState.books.firstOrNull { it.id == id } }
    val routeStateKey = "reactions:${route.userBookId.orEmpty()}:${route.clubId.orEmpty()}:${route.clubBookId.orEmpty()}:${route.initialScope}"
    val model = rememberBookclubRouteState(routeStateKey) {
        ReactionsModel(
            route = route,
            libraryStore = store,
            service = service,
            viewerName = viewerName,
            viewerPreset = viewerPreset,
            initialClubSnapshot = initialClubSnapshot,
            initialClubAnnotations = initialClubAnnotations,
            initialClubPageReactions = initialClubPageReactions,
            initialExpandedSectionIDs = initialExpandedSectionIDs,
            loadInitialClubData = loadInitialClubData,
        )
    }
    model.bind(modelCopy, toasts, dismiss)
    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(model) { model.load(loadInitialClubData = model.loadInitialClubData) }
    var selectedClub by model::selectedClub
    var scope by model::scope
    var sort by model::sort
    var privacyFilter by model::privacyFilter
    var exactPage by model::exactPage
    var expandedGroups by model::expandedGroups
    var filterMenuOpen by model::filterMenuOpen
    var sortMenuOpen by model::sortMenuOpen
    var jumpDialogOpen by model::jumpDialogOpen
    var clubPickerOpen by model::clubPickerOpen
    var firstReactionSparkleTrigger by model::firstReactionSparkleTrigger
    var pageAudienceTarget by model::pageAudienceTarget
    var pageDeleteTarget by model::pageDeleteTarget
    val pageComposer = model.composer

    val audienceOptions = model.clubOptions
    val audienceOptionsLoading = model.isLoadingAudienceOptions
    val audienceOptionsLoaded = model.isAudienceOptionsLoaded
    val audienceOptionsError = model.audienceOptionsError
    val allClubSummaries = libraryState.clubs
    val activeClubId = model.activeClubID
    val activeClubBookId = model.activeClubBookID
    val clubSnapshot = model.clubSnapshot
    val viewerMembershipId = clubSnapshot?.club?.viewerMembership?.id
    val sharedAnnotations = model.clubAnnotations
    val pageOwnerRows = model.pageReactions.map(APIPageReaction::toPageReactionRow)
    val pageClubRows = model.clubPageReactions.map { it.toClubPageReactionRow(viewerMembershipId) }
    val pageRows = pageReactionRowsForPrivacy(
        if (scope == ReactionsScope.Yours) pageOwnerRows else pageClubRows,
        if (scope == ReactionsScope.Yours) privacyFilter else ReactionsPrivacyFilter.Shared,
    )
    val displayedSections = model.feedSections
    val totalPages = model.totalPages
    val isLoadingPersonal = route.hasPersonalScope && entry != null &&
        (!entry.notesLoaded && !model.ownerActionsLoadFailed || model.isLoadingOwnerPageReactions)
    val isLoadingClub = scope == ReactionsScope.Club && activeClubId != null && activeClubBookId != null && model.isLoadingClub
    // A membership alone is not a Club reactions context. The tab is available only for an
    // explicit ClubBook route or for an audience target that was loaded for this edition.
    val hasClubChoice = model.hasClubChoice
    val hasBothScopes = route.hasPersonalScope && hasClubChoice
    val loading = if (scope == ReactionsScope.Yours) isLoadingPersonal else isLoadingClub
    // Keep the target projection aligned with the visible scope. A Reactions route can carry
    // both the personal book and the selected ClubBook; sending both IDs would make the typed
    // target prefer the owner endpoint even while the Club tab is visible.
    val pageReactionTarget = model.pageReactionTarget
    val reactionBookPageCount = model.pageCount
    val pageReactionKey = model.pageReactionKey
    val isSavingPageReaction = pageReactionKey in model.mutatingKeys
    val pageReactionError = model.mutationErrors[pageReactionKey] ?: model.pageReactionMutationError
    val pageFeedError = if (scope == ReactionsScope.Yours) {
        model.ownerError
    } else {
        model.clubError
    }
    ReactionsScopeFallbackEffect(
        hasClubChoice = hasClubChoice,
        userBookId = route.userBookId,
        scope = scope,
        hasPersonalScope = route.hasPersonalScope,
        onFallbackToYours = {
            coroutineScope.launch { model.selectScope(ReactionsScope.Yours) }
        },
    )
    PageReactionComposerSubmissionEffects(
        composer = pageComposer,
        isSaving = isSavingPageReaction,
        error = pageReactionError,
        onSaved = {
            exactPage = null
            privacyFilter = ReactionsPrivacyFilter.All
            if (route.hasPersonalScope) scope = ReactionsScope.Yours
        },
    )

    fun chooseScope(next: ReactionsScope) { coroutineScope.launch { model.selectScope(next) } }

    BookclubLazyPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.Reactions,
        topPadding = BookclubSpace.stackSm,
        itemSpacing = BookclubSpace.zero,
    ) {
        val bookTitle = entry?.book?.title
            ?: model.activeClubBook?.book?.title
            ?: copy.text("reactionsBookLoading", language)
        val clubIdentity = if (hasClubChoice) model.clubName ?: selectedClub?.clubName ?: copy.text("reactionsClub", language) else null
        reactionsControlsItem(
            copy = copy,
            language = language,
            bookTitle = bookTitle,
            clubIdentity = clubIdentity,
            hasBothScopes = hasBothScopes,
            scope = scope,
            privacyFilter = privacyFilter,
            hasPersonalScope = route.hasPersonalScope,
            showAddAction = route.hasPersonalScope || route.hasClubScope,
            filterMenuOpen = filterMenuOpen,
            onFilterMenuChange = { filterMenuOpen = it },
            onFilter = {
                privacyFilter = it
                exactPage = null
                filterMenuOpen = false
            },
            sort = sort,
            sortMenuOpen = sortMenuOpen,
            onSortMenuChange = { sortMenuOpen = it },
            onSort = {
                sort = it
                expandedGroups = emptySet()
            },
            loading = loading,
            onJump = {
                jumpDialogOpen = true
            },
            addEnabled = reactionBookPageCount > 0 && !isSavingPageReaction,
            sparkleTrigger = firstReactionSparkleTrigger,
            onBack = model::leave,
            onChooseScope = { chooseScope(it) },
            onAdd = { coroutineScope.launch { model.openComposer() } },
        )

        reactionsErrorItems(
            copy = copy,
            language = language,
            scope = scope,
            userBookId = route.userBookId,
            sharedError = model.clubError,
            ownerActionsFailed = model.ownerActionsLoadFailed,
            personalError = model.ownerError,
            pageFeedError = pageFeedError,
            pageFeedErrorKey = pageReactionTarget.key,
            onRetryOwnerActions = { coroutineScope.launch { model.load(loadInitialClubData = false) } },
            onRetryFeed = {
                if (scope == ReactionsScope.Yours) {
                    coroutineScope.launch { model.load(loadInitialClubData = false) }
                } else if (activeClubId != null && activeClubBookId != null) {
                    coroutineScope.launch { model.loadClub(activeClubId, activeClubBookId, force = true) }
                }
            },
        )

        reactionsFeedItems(
            copy = copy,
            language = language,
            scope = scope,
            loading = loading,
            hasRows = pageRows.isNotEmpty(),
            exactPage = exactPage,
            displayedSections = displayedSections,
            expandedGroups = expandedGroups,
            onToggleSection = { sectionId, _ ->
                displayedSections.firstOrNull { it.id == sectionId }?.let(model::toggle)
            },
            onShowAll = { exactPage = null },
            onHide = { request -> coroutineScope.launch { model.hidePageReactionFromClub(request) } },
            onReport = model::beginPageReactionReport,
            activeClubId = activeClubId,
            activeClubBookId = activeClubBookId,
            viewerMembershipId = viewerMembershipId,
            viewerName = viewerName,
            viewerAvatarPreset = viewerPreset,
            pageReactionTarget = pageReactionTarget,
            onPageDelete = model::requestDelete,
            onPageAudience = { row -> coroutineScope.launch { model.beginAudienceEdit(row) } },
        )
    }

    ReactionsDialogs(
        userBookId = route.userBookId,
        pageComposer = pageComposer,
        pageReactionTarget = pageReactionTarget,
        reactionBookPageCount = reactionBookPageCount,
        audienceOptions = audienceOptions,
        audienceOptionsLoading = audienceOptionsLoading,
        audienceOptionsLoaded = audienceOptionsLoaded,
        audienceOptionsError = audienceOptionsError,
        allClubSummaries = allClubSummaries,
        pageReactionError = pageReactionError,
        isSavingPageReaction = isSavingPageReaction,
        selectedClub = selectedClub,
        clubPickerOpen = clubPickerOpen,
        pageAudienceTarget = pageAudienceTarget,
        pageDeleteTarget = pageDeleteTarget,
        jumpDialogOpen = jumpDialogOpen,
        exactPage = exactPage,
        totalPages = totalPages,
        copy = copy,
        language = language,
        onRetryAudience = { coroutineScope.launch { model.loadAudienceOptions(force = true) } },
        onPublish = { request -> coroutineScope.launch { model.savePageReaction(request) } },
        onUpdateAudience = { request -> coroutineScope.launch { model.updatePageReactionAudience(request) } },
        onDelete = { request -> coroutineScope.launch { model.deletePageReaction(request) } },
        onClubPickerOpenChange = { clubPickerOpen = it },
        onClubSelected = { option -> coroutineScope.launch { model.selectClub(option) } },
        onPageAudienceTargetChange = { pageAudienceTarget = it },
        onPageDeleteTargetChange = { pageDeleteTarget = it },
        onJumpDialogOpenChange = { jumpDialogOpen = it },
        onExactPageChange = { exactPage = it },
    )

    model.pageReactionReportTarget?.let { target ->
        ReactionsSafetyReportSheet(
            target = target,
            service = service,
            dismiss = model::clearPageReactionReport,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReactionsSafetyReportSheet(
    target: SafetyReportTarget,
    service: ClubService,
    dismiss: () -> Unit,
) {
    val dismissAllowed = remember { mutableStateOf(true) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { dismissAllowed.value },
    )
    ModalBottomSheet(
        onDismissRequest = { if (dismissAllowed.value) dismiss() },
        sheetState = sheetState,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("safety-report.sheet"),
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(
            LocalDismiss provides dismiss,
            LocalBookclubSheetDismissAllowed provides dismissAllowed,
        ) {
            SafetyReportSheet(target, service.contractService)
        }
    }
}
