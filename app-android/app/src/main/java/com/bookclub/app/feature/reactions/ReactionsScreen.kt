package com.bookclub.app.feature.reactions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.ui.components.BookclubLazyPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun ReactionsScreen(
    route: ReactionsRoute,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    initialExpandedSectionIds: Set<String> = emptySet(),
) {
    val language = state.language
    val viewer = state.session as? SessionState.Authenticated
    val viewerName = viewer?.user?.displayName
    val viewerImage = viewer?.user?.image
    val entry = route.userBookId?.let { id -> state.product.library.entries.firstOrNull { it.id == id } }
    val routeClubId = route.clubId
    val routeClubBookId = route.clubBookId
    val audienceOptions = route.userBookId?.let {
        state.product.library.annotationAudienceOptions[it].orEmpty()
    }.orEmpty()
    val audienceOptionsLoading = route.userBookId?.let {
        it in state.product.library.annotationAudienceLoadingIds
    } == true
    val audienceOptionsLoaded = route.userBookId?.let {
        it in state.reactions.audienceOptionsLoadedIds
    } ?: true
    val audienceOptionsError = route.userBookId?.let {
        state.reactions.audienceOptionsErrors[it]
    }
    val allClubSummaries = state.product.clubs.summaries.values.toList()
    var selectedClub by remember(route) { mutableStateOf<ClubBookAudienceOption?>(null) }
    var scope by remember(route) {
        mutableStateOf(
            if (route.initialScope == ReactionsScope.Club && route.hasClubScope) {
                ReactionsScope.Club
            } else if (route.initialScope == ReactionsScope.Yours && route.hasPersonalScope) {
                ReactionsScope.Yours
            } else if (route.hasPersonalScope) {
                ReactionsScope.Yours
            } else {
                ReactionsScope.Club
            },
        )
    }
    var sort by remember(route) { mutableStateOf(ReactionsSort.BookOrder) }
    var privacyFilter by remember(route) { mutableStateOf(ReactionsPrivacyFilter.All) }
    var exactPage by remember(route) { mutableStateOf<Int?>(null) }
    var expandedGroups by remember(route, initialExpandedSectionIds) {
        mutableStateOf(initialExpandedSectionIds)
    }
    var filterMenuOpen by remember(route) { mutableStateOf(false) }
    var sortMenuOpen by remember(route) { mutableStateOf(false) }
    var jumpDialogOpen by remember(route) { mutableStateOf(false) }
    var jumpValue by remember(route) { mutableStateOf("") }
    var clubPickerOpen by remember(route) { mutableStateOf(false) }
    var audienceAnnotationID by remember(route) { mutableStateOf<String?>(null) }
    var deleteTarget by remember(route) { mutableStateOf<ReactionProjection?>(null) }
    val composer = remember(route) { ReactionsSubmissionState() }
    val pageComposer = remember(route) { ReactionsSubmissionState() }
    var firstReactionSparkleTrigger by remember(route) { mutableIntStateOf(0) }
    var pageAudienceTarget by remember(route) { mutableStateOf<PageReactionRow?>(null) }
    var pageDeleteTarget by remember(route) { mutableStateOf<PageReactionRow?>(null) }

    val activeClubId = selectedClub?.clubId ?: routeClubId
    val activeClubBookId = selectedClub?.clubBookId ?: routeClubBookId
    val clubKey = if (activeClubId != null && activeClubBookId != null) {
        "$activeClubId:$activeClubBookId"
    } else {
        null
    }
    val clubSnapshot = activeClubId?.let { state.product.clubs.snapshots[it] }
    val viewerMembershipId = clubSnapshot?.club?.viewerMembership?.id
    val sharedEntries = clubKey?.let { state.product.clubs.sharedEntries[it] }
    val sharedError = clubKey?.let { state.product.clubs.sharedErrors[it] }
    val sharedAnnotations = sharedEntries.orEmpty().flatMap { it.annotations }
    val pageOwnerRows = route.userBookId?.let { userBookId ->
        state.reactions.ownerRows[userBookId].orEmpty().map(APIUserBookPageReaction::toPageReactionRow)
    }.orEmpty()
    val pageClubRows = clubKey?.let { key ->
        state.reactions.clubRows[key].orEmpty().map {
            it.toPageReactionRow(viewerMembershipId)
        }
    }.orEmpty()
    val explicitClubBook = clubSnapshot?.books?.firstOrNull { it.id == routeClubBookId }
    val personalRows = personalReactionRows(entry, privacyFilter)
    val personalByID = entry?.noteAnnotations.orEmpty().associateBy { it.annotationId }
    val clubRows = clubReactionRows(
        userBookId = route.userBookId,
        entry = entry,
        activeClubId = activeClubId,
        activeClubBookId = activeClubBookId,
        clubSnapshot = clubSnapshot,
        sharedAnnotations = sharedAnnotations,
        personalByID = personalByID,
    )
    val rows = if (scope == ReactionsScope.Yours) personalRows else clubRows
    val groups = com.bookclub.app.core.product.reactions.groupedReactions(rows, sort)
    val pageRows = pageReactionRowsForPrivacy(
        if (scope == ReactionsScope.Yours) pageOwnerRows else pageClubRows,
        if (scope == ReactionsScope.Yours) privacyFilter else ReactionsPrivacyFilter.Shared,
    )
    val mergedSections = mergedReactionSections(groups, pageRows, sort)
    val displayedSections = exactPage?.let { page ->
        mergedReactionSectionsOnPage(page, mergedSections)
    } ?: mergedSections
    val displayedGroups = displayedSections.filter { it.legacyRows.isNotEmpty() }
        .map { ReactionGroup(it.page, it.legacyRows) }
    val totalPages = reactionsTotalPages(
        entry = entry,
        sharedAnnotations = sharedAnnotations,
        clubSnapshot = clubSnapshot,
        activeClubBookId = activeClubBookId,
    )
    val isLoadingPersonal = route.hasPersonalScope && entry != null &&
        !entry.notesLoaded && !entry.notesLoadFailed ||
        route.userBookId?.let { it in state.reactions.ownerLoadingIds } == true
    val isLoadingClub = scope == ReactionsScope.Club && activeClubId != null && activeClubBookId != null &&
        (sharedEntries == null && sharedError == null || clubKey in state.reactions.clubLoadingKeys)
    // A membership alone is not a Club reactions context. The tab is available only for an
    // explicit ClubBook route or for an audience target that was loaded for this edition.
    val validSelectedClubContext = validSelectedClubContext(
        selectedClub = selectedClub,
        audienceOptions = audienceOptions,
        snapshots = state.product.clubs.snapshots,
        entry = entry,
    )
    val validExplicitClubContext = validExplicitClubContext(
        hasClubScope = route.hasClubScope,
        clubSnapshot = clubSnapshot,
        explicitClubBook = explicitClubBook,
        entry = entry,
    )
    // SessionViewModel only emits eligible options after matching source/external edition
    // validation. Their presence is therefore the loaded identity signal, not book UUID equality.
    val hasLoadedMatchingAudienceTarget = audienceOptions.isNotEmpty()
    // An explicit ClubBook route is authoritative: unrelated audience options must not make a
    // stale or mismatched explicit route look valid. Selector state is only meaningful for the
    // non-explicit route where the reader chose an eligible target in this screen.
    val hasClubChoice = hasClubReactionsChoice(
        hasExplicitClubRoute = route.hasClubScope,
        validExplicitContext = validExplicitClubContext,
        hasSelectedTarget = selectedClub != null,
        validSelectedTarget = validSelectedClubContext,
        hasLoadedTarget = hasLoadedMatchingAudienceTarget,
    )
    val hasBothScopes = route.hasPersonalScope && hasClubChoice
    val loading = if (scope == ReactionsScope.Yours) isLoadingPersonal else isLoadingClub
    val isSavingReaction = route.userBookId?.let { it in state.product.library.mutatingIds } == true
    val composerError = route.userBookId?.let { state.product.library.operationErrors[it] }
    val composerRecords = listOfNotNull(entry?.currentRecord) + entry?.previousReadings.orEmpty()
    // Keep the target projection aligned with the visible scope. A Reactions route can carry
    // both the personal book and the selected ClubBook; sending both IDs would make the typed
    // target prefer the owner endpoint even while the Club tab is visible.
    val pageReactionTarget = if (scope == ReactionsScope.Yours) {
        PageReactionTarget(userBookId = route.userBookId)
    } else {
        PageReactionTarget(clubId = activeClubId, clubBookId = activeClubBookId)
    }
    val reactionBookPageCount = entry?.pageCount
        ?: activeClubId?.let { clubId ->
            state.product.clubs.snapshots[clubId]?.books
                ?.firstOrNull { it.id == activeClubBookId }?.book?.pageCount
        }
        ?: 0
    val pageReactionKey = pageReactionTarget.key
    val isSavingPageReaction = pageReactionKey in state.reactions.mutatingKeys
    val pageReactionError = state.reactions.mutationErrors[pageReactionKey]
        ?: route.userBookId?.let { state.product.library.operationErrors[it] }
    val pageFeedError = if (scope == ReactionsScope.Yours) {
        route.userBookId?.let { state.reactions.ownerErrors[it] }
    } else {
        clubKey?.let { state.reactions.clubErrors[it] }
    }

    LaunchedEffect(state.product.toast) {
        if (state.product.toast == copy.text("reactionsFirstSaved", language)) {
            firstReactionSparkleTrigger += 1
        }
    }

    ReactionsLoadEffects(
        userBookId = route.userBookId,
        scope = scope,
        activeClubId = activeClubId,
        activeClubBookId = activeClubBookId,
        actions = actions,
    )
    ReactionsScopeFallbackEffect(
        hasClubChoice = hasClubChoice,
        userBookId = route.userBookId,
        scope = scope,
        hasPersonalScope = route.hasPersonalScope,
        onFallbackToYours = {
            scope = ReactionsScope.Yours
            exactPage = null
        },
    )
    ReactionComposerSubmissionEffects(
        composer = composer,
        isSaving = isSavingReaction,
        error = composerError,
        onSaved = {
            exactPage = null
            privacyFilter = ReactionsPrivacyFilter.All
            if (route.hasPersonalScope) scope = ReactionsScope.Yours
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

    fun chooseScope(next: ReactionsScope) {
        exactPage = null
        expandedGroups = emptySet()
        if (next == ReactionsScope.Club && !route.hasClubScope) {
            when (audienceOptions.size) {
                0 -> Unit
                1 -> {
                    selectedClub = audienceOptions.first()
                    scope = ReactionsScope.Club
                }
                else -> clubPickerOpen = true
            }
            return
        }
        scope = next
    }

    BookclubLazyPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.Reactions,
        topPadding = BookclubSpace.stackSm,
        itemSpacing = BookclubSpace.zero,
    ) {
        val bookTitle = entry?.book?.title
            ?: activeClubId?.let { id -> state.product.clubs.snapshots[id]?.books?.firstOrNull { it.id == activeClubBookId }?.book?.title }
            ?: copy.text("reactionsBookLoading", language)
        val clubIdentity = if (hasClubChoice) {
            activeClubId?.let { id ->
                state.product.clubs.snapshots[id]?.club?.visibleName
            } ?: selectedClub?.clubName ?: copy.text("reactionsClub", language)
        } else {
            null
        }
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
                jumpValue = exactPage?.toString().orEmpty()
                jumpDialogOpen = true
            },
            addEnabled = reactionBookPageCount > 0 && !isSavingPageReaction,
            sparkleTrigger = firstReactionSparkleTrigger,
            onBack = actions.closeDetail,
            onChooseScope = { chooseScope(it) },
            onAdd = {
                route.userBookId?.let { userBookID ->
                    actions.clearBookOperationError(userBookID)
                    actions.loadAnnotationAudienceOptions(userBookID, false)
                }
                pageComposer.submissionStarted = false
                pageComposer.open = true
            },
        )

        reactionsErrorItems(
            copy = copy,
            language = language,
            scope = scope,
            userBookId = route.userBookId,
            sharedError = sharedError,
            ownerActionsFailed = entry?.notesLoadFailed == true,
            personalError = route.userBookId?.let { state.product.library.operationErrors[it] },
            pageFeedError = pageFeedError,
            pageFeedErrorKey = pageReactionTarget.key,
            onRetryOwnerActions = { actions.openDetail(AppRoute.Reactions(route)) },
            onRetryFeed = {
                if (scope == ReactionsScope.Yours) {
                    route.userBookId?.let { actions.loadUserBookReactions(it, true) }
                } else if (activeClubId != null && activeClubBookId != null) {
                    actions.loadClubBookReactions(activeClubId, activeClubBookId, true)
                }
            },
        )

        reactionsFeedItems(
            copy = copy,
            language = language,
            scope = scope,
            loading = loading,
            hasRows = rows.isNotEmpty() || pageRows.isNotEmpty(),
            exactPage = exactPage,
            displayedSections = displayedSections,
            expandedGroups = expandedGroups,
            onToggleSection = { sectionId, expanded ->
                expandedGroups = if (expanded) {
                    expandedGroups - sectionId
                } else {
                    expandedGroups + sectionId
                }
            },
            onShowAll = { exactPage = null },
            actions = actions,
            userBookId = route.userBookId,
            activeClubId = activeClubId,
            activeClubBookId = activeClubBookId,
            viewerMembershipId = viewerMembershipId,
            viewerName = viewerName,
            viewerImage = viewerImage,
            pageReactionTarget = pageReactionTarget,
            onAudience = { audienceAnnotationID = it.annotationId },
            onDelete = { deleteTarget = it },
            onPageDelete = { pageDeleteTarget = it },
            onPageAudience = { pageAudienceTarget = it },
        )
    }

    if (pageComposer.open && (pageReactionTarget.isOwner || pageReactionTarget.isClub)) {
        PageReactionComposerDialog(
            pageCount = reactionBookPageCount,
            audienceOptions = audienceOptions,
            audienceOptionsLoading = audienceOptionsLoading,
            audienceOptionsLoaded = audienceOptionsLoaded,
            audienceOptionsError = audienceOptionsError,
            onRetryAudience = {
                route.userBookId?.let { actions.loadAnnotationAudienceOptions(it, true) }
            },
            errorMessage = pageReactionError,
            isSaving = isSavingPageReaction,
            copy = copy,
            language = language,
            onDismiss = {
                if (!isSavingPageReaction) {
                    pageComposer.observedSaving = false
                    pageComposer.open = false
                }
            },
            onPublish = { page, content, visibility, clubBookIds ->
                pageComposer.submissionStarted = true
                pageComposer.observedSaving = false
                actions.savePageReaction(
                    PageReactionCreateRequest(
                        target = pageReactionTarget,
                        bookPage = page,
                        bookPageEnd = null,
                        content = content,
                        visibility = visibility,
                        clubBookIds = clubBookIds,
                    )
                )
            },
        )
    }

    if (clubPickerOpen) {
        ReactionsClubPickerDialog(
            options = audienceOptions,
            selected = selectedClub,
            copy = copy,
            language = language,
            onDismiss = { clubPickerOpen = false },
            onSelect = { option ->
                selectedClub = option
                scope = ReactionsScope.Club
                exactPage = null
                expandedGroups = emptySet()
                clubPickerOpen = false
            },
        )
    }

    audienceAnnotationID?.let { annotationID ->
        val annotation = entry?.noteAnnotations?.firstOrNull { it.annotationId == annotationID }
        ReactionAudienceDialog(
            annotation = annotation,
            options = audienceOptions,
            isLoading = audienceOptionsLoading,
            copy = copy,
            language = language,
            onDismiss = { audienceAnnotationID = null },
            onApply = { audience ->
                route.userBookId?.let { actions.updateBookNoteAudience(it, annotationID, audience) }
                audienceAnnotationID = null
            },
        )
    }

    pageAudienceTarget?.let { row ->
        PageReactionAudienceDialog(
            row = row,
            options = audienceOptions,
            allClubs = allClubSummaries,
            isLoading = audienceOptionsLoading,
            isSaving = isSavingPageReaction,
            copy = copy,
            language = language,
            onDismiss = { pageAudienceTarget = null },
            onApply = { visibility, clubBookIds ->
                route.userBookId?.let { userBookId ->
                    actions.updatePageReactionAudience(
                        PageReactionAudienceUpdateRequest(
                            target = PageReactionTarget(userBookId = userBookId),
                            bookPage = row.bookPage,
                            reactionId = row.reactionId,
                            visibility = visibility,
                            clubBookIds = clubBookIds,
                        )
                    )
                }
                pageAudienceTarget = null
            },
        )
    }

    deleteTarget?.let { row ->
        ReactionsDeleteDialog(
            copy = copy,
            language = language,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                if (route.userBookId != null) actions.deleteBookReaction(route.userBookId, row.annotationId)
                deleteTarget = null
            },
        )
    }

    pageDeleteTarget?.let { row ->
        PageReactionDeleteDialog(
            isSaving = isSavingPageReaction,
            copy = copy,
            language = language,
            onDismiss = { pageDeleteTarget = null },
            onConfirm = {
                actions.deletePageReaction(
                    PageReactionMutationRequest(
                        target = pageReactionTarget,
                        bookPage = row.bookPage,
                        reactionId = row.reactionId,
                    )
                )
                pageDeleteTarget = null
            },
        )
    }

    if (jumpDialogOpen) {
        ReactionsJumpDialog(
            value = jumpValue,
            onValueChange = { jumpValue = it },
            hasExactPage = exactPage != null,
            copy = copy,
            language = language,
            onDismiss = { jumpDialogOpen = false },
            onShowAll = {
                exactPage = null
                jumpDialogOpen = false
            },
            onJump = {
                val parsed = jumpValue.toIntOrNull()
                if (parsed != null && parsed in 0..totalPages) {
                    exactPage = parsed
                    jumpDialogOpen = false
                }
            },
        )
    }
}
