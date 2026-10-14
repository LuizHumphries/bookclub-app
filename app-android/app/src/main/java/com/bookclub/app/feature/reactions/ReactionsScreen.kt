package com.bookclub.app.feature.reactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.APIUserBookPageReaction
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.PageReactionAudienceUpdateRequest
import com.bookclub.app.core.product.PageReactionCreateRequest
import com.bookclub.app.core.product.PageReactionHideRequest
import com.bookclub.app.core.product.PageReactionMutationRequest
import com.bookclub.app.core.product.PageReactionRow
import com.bookclub.app.core.product.PageReactionTarget
import com.bookclub.app.core.product.ReactionGroup
import com.bookclub.app.core.product.ReactionProjection
import com.bookclub.app.core.product.ReactionsPrivacyFilter
import com.bookclub.app.core.product.ReactionsRoute
import com.bookclub.app.core.product.ReactionsScope
import com.bookclub.app.core.product.ReactionsSort
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.core.product.UserBookAnnotationVisibility
import com.bookclub.app.core.product.hasClubReactionsChoice
import com.bookclub.app.core.product.mergedReactionSectionRows
import com.bookclub.app.core.product.mergedReactionSections
import com.bookclub.app.core.product.mergedReactionSectionsOnPage
import com.bookclub.app.core.product.pageReactionRowsForPrivacy
import com.bookclub.app.core.product.toPageReactionRow
import com.bookclub.app.feature.clubs.displayName
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubLazyPage
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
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
    var composerOpen by remember(route) { mutableStateOf(false) }
    var composerSubmissionStarted by remember(route) { mutableStateOf(false) }
    var composerObservedSaving by remember(route) { mutableStateOf(false) }
    var pageComposerOpen by remember(route) { mutableStateOf(false) }
    var pageComposerSubmissionStarted by remember(route) { mutableStateOf(false) }
    var pageComposerObservedSaving by remember(route) { mutableStateOf(false) }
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
    fun matchingEdition(first: com.bookclub.app.core.product.CatalogBook, second: com.bookclub.app.core.product.CatalogBook): Boolean =
        first.source.equals(second.source, ignoreCase = true) &&
            (first.id == second.id ||
                (!first.externalId.isNullOrBlank() && first.externalId == second.externalId))
    val personalRows = entry?.let { row ->
        com.bookclub.app.core.product.reactionProjections(row.noteAnnotations)
    }.orEmpty().filter { row ->
        when (privacyFilter) {
            ReactionsPrivacyFilter.All -> true
            ReactionsPrivacyFilter.Shared -> row.audience?.visibility in setOf(
                UserBookAnnotationVisibility.AllClubs,
                UserBookAnnotationVisibility.Club,
            )
            ReactionsPrivacyFilter.Private -> row.audience?.visibility == UserBookAnnotationVisibility.Private
        }
    }
    val personalByID = entry?.noteAnnotations.orEmpty().associateBy { it.annotationId }
    val clubRows = if (activeClubId != null && activeClubBookId != null) {
        com.bookclub.app.core.product.reactionProjections(
            annotations = sharedAnnotations,
            personalById = personalByID,
            viewerMembershipId = clubSnapshot?.club?.viewerMembership?.id,
        )
            // Once the personal annotation collection has loaded, it is the local
            // authority for the viewer's accepted mutation. A stale Club response
            // must not resurrect a reaction that was deleted or hidden locally.
            .filterNot { row ->
                if (!row.isViewer || route.userBookId == null || entry?.userBook?.annotations == null) {
                    false
                } else {
                    val personal = personalByID[row.annotationId]
                    val audience = personal?.audience
                    personal == null || personal.reaction == null || when (audience?.visibility) {
                        UserBookAnnotationVisibility.AllClubs -> true
                        UserBookAnnotationVisibility.Club -> activeClubBookId in audience.canonicalClubBookIds
                        UserBookAnnotationVisibility.Private,
                        UserBookAnnotationVisibility.Unknown,
                        null -> false
                    }.not()
                }
            }
    } else {
        emptyList()
    }
    val rows = if (scope == ReactionsScope.Yours) personalRows else clubRows
    val groups = com.bookclub.app.core.product.groupedReactions(rows, sort)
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
    val totalPages = maxOf(
        1,
        entry?.noteAnnotations.orEmpty().mapNotNull { it.totalPagesSnapshot }.maxOrNull() ?: 0,
        sharedAnnotations.mapNotNull { it.totalPagesSnapshot }.maxOrNull() ?: 0,
        entry?.pageCount ?: 0,
        activeClubId?.let { clubID ->
            state.product.clubs.snapshots[clubID]?.books
                ?.firstOrNull { it.id == activeClubBookId }?.book?.pageCount
        } ?: 0,
    )
    val isLoadingPersonal = route.hasPersonalScope && entry != null &&
        !entry.notesLoaded && !entry.notesLoadFailed ||
        route.userBookId?.let { it in state.reactions.ownerLoadingIds } == true
    val isLoadingClub = scope == ReactionsScope.Club && activeClubId != null && activeClubBookId != null &&
        (sharedEntries == null && sharedError == null || clubKey in state.reactions.clubLoadingKeys)
    // A membership alone is not a Club reactions context. The tab is available only for an
    // explicit ClubBook route or for an audience target that was loaded for this edition.
    val validSelectedClubContext = selectedClub?.let { choice ->
        val remainsEligible = audienceOptions.any { option ->
            option.clubId == choice.clubId && option.clubBookId == choice.clubBookId
        }
        if (!remainsEligible) {
            false
        } else {
            val selectedSnapshot = state.product.clubs.snapshots[choice.clubId]
            // Keep a newly selected option stable while its authoritative Club snapshot loads.
            selectedSnapshot == null || (
                selectedSnapshot.club.id == choice.clubId &&
                    selectedSnapshot.books.firstOrNull { it.id == choice.clubBookId }
                        ?.let { clubBook -> entry == null || matchingEdition(entry.book, clubBook.book) }
                    == true
                )
        }
    } ?: false
    val validExplicitClubContext = route.hasClubScope &&
        // Keep an explicit ClubBook route stable while its snapshot is loading. Once the
        // authoritative books arrive, a missing/mismatched edition invalidates the Club tab.
        (clubSnapshot == null || (explicitClubBook != null &&
            (entry == null || matchingEdition(entry.book, explicitClubBook.book))))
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

    LaunchedEffect(route.userBookId) {
        route.userBookId?.let {
            actions.loadAnnotationAudienceOptions(it, false)
            actions.loadUserBookReactions(it, false)
        }
    }
    LaunchedEffect(scope, activeClubId, activeClubBookId) {
        if (scope == ReactionsScope.Club && activeClubId != null && activeClubBookId != null) {
            actions.loadClub(activeClubId, false)
            actions.loadSharedClubBook(activeClubId, activeClubBookId)
            actions.loadClubBookReactions(activeClubId, activeClubBookId, false)
        }
    }

    LaunchedEffect(hasClubChoice, route.userBookId) {
        if (!hasClubChoice && scope == ReactionsScope.Club && route.hasPersonalScope) {
            scope = ReactionsScope.Yours
            exactPage = null
        }
    }

    LaunchedEffect(composerOpen, isSavingReaction, composerError) {
        if (!composerOpen || !composerSubmissionStarted || isSavingReaction) return@LaunchedEffect
        if (composerObservedSaving) {
            composerSubmissionStarted = false
            composerObservedSaving = false
            if (composerError == null) {
                composerOpen = false
                exactPage = null
                privacyFilter = ReactionsPrivacyFilter.All
                if (route.hasPersonalScope) scope = ReactionsScope.Yours
            }
        }
    }

    LaunchedEffect(composerOpen, composerSubmissionStarted, isSavingReaction) {
        if (composerOpen && composerSubmissionStarted && isSavingReaction) {
            composerObservedSaving = true
        }
    }

    LaunchedEffect(pageComposerOpen, pageComposerSubmissionStarted, isSavingPageReaction, pageReactionError) {
        if (pageComposerOpen && pageComposerSubmissionStarted && isSavingPageReaction) {
            pageComposerObservedSaving = true
        } else if (pageComposerOpen && pageComposerSubmissionStarted && pageComposerObservedSaving &&
            !isSavingPageReaction
        ) {
            pageComposerSubmissionStarted = false
            pageComposerObservedSaving = false
            if (pageReactionError == null) {
                pageComposerOpen = false
                exactPage = null
                privacyFilter = ReactionsPrivacyFilter.All
                if (route.hasPersonalScope) scope = ReactionsScope.Yours
            }
        }
    }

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
        item(key = "reactions-controls") {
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
            ReactionsHeader(
                copy = copy,
                language = language,
                bookTitle = bookTitle,
                clubIdentity = clubIdentity,
                hasBothScopes = hasBothScopes,
                scope = scope,
                onBack = actions.closeDetail,
                onChooseScope = { chooseScope(it) },
            )
            ReactionsControlsBar(
                copy = copy,
                language = language,
                scope = scope,
                privacyFilter = privacyFilter,
                hasPersonalScope = route.hasPersonalScope,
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
            )
            if (route.hasPersonalScope || route.hasClubScope) {
                ReactionsAddAction(
                    copy = copy,
                    language = language,
                    enabled = reactionBookPageCount > 0 && !isSavingPageReaction,
                    sparkleTrigger = firstReactionSparkleTrigger,
                    onAdd = {
                        route.userBookId?.let { userBookID ->
                            actions.clearBookOperationError(userBookID)
                            actions.loadAnnotationAudienceOptions(userBookID, false)
                        }
                        pageComposerSubmissionStarted = false
                        pageComposerOpen = true
                    },
                )
            }
        }

        sharedError?.let { error ->
            if (scope == ReactionsScope.Club) {
                item(key = "reactions-club-error") {
                    BookclubNotice(
                        text = error,
                        isError = true,
                        modifier = Modifier.padding(top = BookclubSpace.stackSm),
                    )
                }
            }
        }
        if (scope == ReactionsScope.Club && entry?.notesLoadFailed == true) {
            item(key = "reactions-owner-actions-error-${route.userBookId}") {
                Column(
                    modifier = Modifier.padding(top = BookclubSpace.stackSm),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                ) {
                    BookclubNotice(
                        text = copy.text("reactionsLoadFailed", language),
                        isError = true,
                    )
                    BookclubTextButton(
                        label = copy.text("libraryRetry", language),
                        onClick = {
                            actions.openDetail(AppRoute.Reactions(route))
                        },
                    )
                }
            }
        }
        if (scope == ReactionsScope.Yours) {
            route.userBookId?.let { userBookID ->
                state.product.library.operationErrors[userBookID]?.let { error ->
                    item(key = "reactions-personal-error-$userBookID") {
                        BookclubNotice(
                            text = error,
                            isError = true,
                            modifier = Modifier.padding(top = BookclubSpace.stackSm),
                        )
                    }
                }
            }
        }
        pageFeedError?.let { error ->
            item(key = "page-reactions-feed-error-${pageReactionTarget.key}") {
                Column(
                    modifier = Modifier.padding(top = BookclubSpace.stackSm),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                ) {
                    BookclubNotice(text = error, isError = true)
                    BookclubTextButton(
                        label = copy.text("libraryRetry", language),
                        onClick = {
                            if (scope == ReactionsScope.Yours) {
                                route.userBookId?.let { actions.loadUserBookReactions(it, true) }
                            } else if (activeClubId != null && activeClubBookId != null) {
                                actions.loadClubBookReactions(activeClubId, activeClubBookId, true)
                            }
                        },
                    )
                }
            }
        }

        when {
            loading && rows.isEmpty() && pageRows.isEmpty() -> item(key = "reactions-loading") {
                ReactionsLoadingState(
                    label = copy.text("reactionsLoading", language),
                    isClub = scope == ReactionsScope.Club,
                    modifier = Modifier.padding(top = BookclubSpace.pageSection),
                )
            }
            exactPage != null && displayedSections.isEmpty() -> {
                item(key = "reactions-exact-page-empty") {
                    BookclubEmptyState(
                        title = copy.text(
                            "reactionsEmptyTitle",
                            language,
                        ),
                        body = copy.text(
                            "reactionsNoPage",
                            language,
                            parameters = mapOf("page" to exactPage.toString()),
                        ),
                        icon = Icons.Outlined.Groups,
                        modifier = Modifier.padding(top = BookclubSpace.pageSection),
                        accent = BookclubThemeValues.accents.amber,
                        action = copy.text("reactionsShowAll", language),
                        onAction = { exactPage = null },
                        actionVariant = BookclubButtonVariant.Text,
                    )
                }
            }
            displayedSections.isEmpty() -> item(key = "reactions-empty") {
                // intentionally no CTA: Add reaction is already the primary action above the feed when this route permits it.
                BookclubEmptyState(
                    title = copy.text("reactionsEmptyTitle", language),
                    body = copy.text(
                        if (scope == ReactionsScope.Club) "reactionsClubEmptyBody" else "reactionsYoursEmptyBody",
                        language,
                    ),
                    icon = Icons.Outlined.Groups,
                    modifier = Modifier.padding(top = BookclubSpace.pageSection),
                    accent = BookclubThemeValues.accents.amber,
                )
            }
            else -> {
                // Keep legacy annotations and PageReactions in one canonical section order. A
                // page range remains a single section, while an exact-page PageReaction shares
                // one collapsed accordion with the legacy group for that page.
                displayedSections.forEachIndexed { sectionIndex, section ->
                    val expanded = section.id in expandedGroups
                    val visibleRows = mergedReactionSectionRows(section, expanded)
                    item(key = "reactions-header-${section.id}") {
                        MergedReactionSectionHeader(
                            section = section,
                            expanded = expanded,
                            copy = copy,
                            language = language,
                            modifier = Modifier.padding(
                                top = if (sectionIndex == 0) BookclubSpace.fieldGroup else BookclubSpace.zero,
                            ),
                            onToggle = {
                                expandedGroups = if (expanded) {
                                    expandedGroups - section.id
                                } else {
                                    expandedGroups + section.id
                                }
                            },
                        )
                    }
                    if (expanded) {
                        items(visibleRows.legacyRows, key = { row -> "reactions-row-${section.id}-${row.annotationId}" }) { row ->
                            ReactionRow(
                                row = row,
                                scope = scope,
                                copy = copy,
                                language = language,
                                onAudience = { audienceAnnotationID = row.annotationId },
                                onDelete = { deleteTarget = row },
                                onHide = {
                                    if (route.userBookId != null && activeClubId != null && activeClubBookId != null && row.isViewer) {
                                        actions.hideBookReactionFromClub(
                                            route.userBookId,
                                            row.annotationId,
                                            activeClubId,
                                            activeClubBookId,
                                        )
                                    }
                                },
                                onReport = {
                                    if (activeClubId != null && activeClubBookId != null && !row.isViewer && row.viewerIdentityKnown) {
                                        row.membershipId?.let { membershipId ->
                                            actions.reportSafetyConcern(
                                                SafetyReportTarget.SharedNote(
                                                    clubId = activeClubId,
                                                    clubBookId = activeClubBookId,
                                                    membershipId = membershipId,
                                                    annotationId = row.annotationId,
                                                ),
                                            )
                                        }
                                    }
                                },
                                canMutateViewer = route.userBookId != null,
                                viewerIdentityKnown = viewerMembershipId != null,
                                viewerName = viewerName,
                                viewerImage = viewerImage,
                            )
                        }
                        items(visibleRows.pageRows, key = { row -> "page-reaction-row-${row.reactionId}" }) { row ->
                            PageReactionRowView(
                                row = row,
                                scope = scope,
                                copy = copy,
                                language = language,
                                onDelete = { pageDeleteTarget = row },
                                onAudience = { pageAudienceTarget = row },
                                mediaSource = pageReactionMediaSource(
                                    row = row,
                                    target = pageReactionTarget,
                                    loadMedia = actions.loadPageReactionMedia,
                                ),
                                onHide = if (scope == ReactionsScope.Club && row.isViewer && row.membershipId != null) {
                                    {
                                        actions.hidePageReactionFromClub(
                                            PageReactionHideRequest(
                                                target = PageReactionTarget(
                                                    clubId = activeClubId,
                                                    clubBookId = activeClubBookId,
                                                ),
                                                bookPage = row.bookPage,
                                                reactionId = row.reactionId,
                                            )
                                        )
                                    }
                                } else {
                                    null
                                },
                                onReport = {
                                    val clubId = activeClubId ?: return@PageReactionRowView
                                    val clubBookId = activeClubBookId ?: return@PageReactionRowView
                                    val membershipId = row.membershipId ?: return@PageReactionRowView
                                    if (viewerMembershipId != null && !row.isViewer && !row.profileRestricted &&
                                        !row.contentRestricted && row.content != null
                                    ) {
                                        actions.reportSafetyConcern(
                                            SafetyReportTarget.PageReaction(
                                                clubId = clubId,
                                                clubBookId = clubBookId,
                                                membershipId = membershipId,
                                                reactionId = row.reactionId,
                                            ),
                                        )
                                    }
                                },
                                canMutateViewer = pageReactionTarget.isOwner ||
                                    (scope == ReactionsScope.Club && viewerMembershipId != null && row.isViewer && row.membershipId != null),
                                viewerIdentityKnown = viewerMembershipId != null,
                                viewerName = viewerName,
                                viewerImage = viewerImage,
                            )
                        }
                    }
                }
                if (exactPage != null) {
                    item(key = "reactions-show-all") {
                        ReactionsShowAllAction(
                            label = copy.text("reactionsShowAll", language),
                            onClick = { exactPage = null },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = BookclubSpace.stackSm),
                        )
                    }
                }
            }
        }
    }

    if (pageComposerOpen && (pageReactionTarget.isOwner || pageReactionTarget.isClub)) {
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
                    pageComposerObservedSaving = false
                    pageComposerOpen = false
                }
            },
            onPublish = { page, content, visibility, clubBookIds ->
                pageComposerSubmissionStarted = true
                pageComposerObservedSaving = false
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
        AlertDialog(
            onDismissRequest = { clubPickerOpen = false },
            title = { Text(copy.text("reactionsChooseClub", language)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    audienceOptions.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = BookclubSpace.minimumTouchTarget)
                                .clickable {
                                    selectedClub = option
                                    scope = ReactionsScope.Club
                                    exactPage = null
                                    expandedGroups = emptySet()
                                    clubPickerOpen = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selectedClub == option, onClick = null)
                            Text(option.clubName, style = BookclubThemeValues.type.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { clubPickerOpen = false }) { Text(copy.text("bookCancel", language)) }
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
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(copy.text("reactionsDeleteTitle", language)) },
            text = { Text(copy.text("reactionsDeleteBody", language)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (route.userBookId != null) actions.deleteBookReaction(route.userBookId, row.annotationId)
                        deleteTarget = null
                    },
                ) { Text(copy.text("reactionsDeleteAction", language), color = BookclubThemeValues.colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(copy.text("bookCancel", language)) }
            },
        )
    }

    pageDeleteTarget?.let { row ->
        AlertDialog(
            onDismissRequest = { if (!isSavingPageReaction) pageDeleteTarget = null },
            title = { Text(copy.text("reactionsDeleteTitle", language)) },
            text = { Text(copy.text("reactionsDeleteBody", language)) },
            confirmButton = {
                TextButton(
                    enabled = !isSavingPageReaction,
                    onClick = {
                        actions.deletePageReaction(
                            PageReactionMutationRequest(
                                target = pageReactionTarget,
                                bookPage = row.bookPage,
                                reactionId = row.reactionId,
                            )
                        )
                        pageDeleteTarget = null
                    },
                ) { Text(copy.text("reactionsDeleteAction", language), color = BookclubThemeValues.colors.error) }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingPageReaction,
                    onClick = { pageDeleteTarget = null },
                ) { Text(copy.text("bookCancel", language)) }
            },
        )
    }

    if (jumpDialogOpen) {
        AlertDialog(
            onDismissRequest = { jumpDialogOpen = false },
            title = { Text(copy.text("reactionsJumpToPage", language)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    OutlinedTextField(
                        value = jumpValue,
                        onValueChange = { value -> jumpValue = value.filter(Char::isDigit).take(6) },
                        label = { Text(copy.text("reactionsPagePlaceholder", language)) },
                        singleLine = true,
                    )
                    if (exactPage != null) {
                        ReactionsShowAllAction(
                            label = copy.text("reactionsShowAll", language),
                            onClick = {
                                exactPage = null
                                jumpDialogOpen = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = jumpValue.toIntOrNull()
                        if (parsed != null && parsed in 0..totalPages) {
                            exactPage = parsed
                            jumpDialogOpen = false
                        }
                    },
                ) { Text(copy.text("reactionsJump", language)) }
            },
            dismissButton = {
                TextButton(onClick = { jumpDialogOpen = false }) { Text(copy.text("bookCancel", language)) }
            },
        )
    }
}
