package com.bookclub.app.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.QuestionMark
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Image as ImageIcon
import androidx.compose.material.icons.outlined.Movie as MovieIcon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.ClubSummary
import com.bookclub.app.core.product.APIClubBookPageReaction
import com.bookclub.app.core.product.APIUserBookPageReaction
import com.bookclub.app.core.product.PageReactionContentInput
import com.bookclub.app.core.product.PageReactionCreateRequest
import com.bookclub.app.core.product.PageReactionHideRequest
import com.bookclub.app.core.product.PageReactionMediaRequest
import com.bookclub.app.core.product.PageReactionMutationRequest
import com.bookclub.app.core.product.PageReactionAudienceUpdateRequest
import com.bookclub.app.core.product.PageReactionRow
import com.bookclub.app.core.product.PageReactionTarget
import com.bookclub.app.core.product.PageReactionVisibility
import com.bookclub.app.core.product.ReactionGroup
import com.bookclub.app.core.product.ReactionKind
import com.bookclub.app.core.product.ReactionProjection
import com.bookclub.app.core.product.ReactionsPrivacyFilter
import com.bookclub.app.core.product.ReactionsRoute
import com.bookclub.app.core.product.ReactionsScope
import com.bookclub.app.core.product.ReactionsSort
import com.bookclub.app.core.product.MergedReactionsSection
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.core.product.UserBookAnnotationVisibility
import com.bookclub.app.core.product.hasClubReactionsChoice
import com.bookclub.app.core.product.mergedReactionSections
import com.bookclub.app.core.product.mergedReactionSectionsOnPage
import com.bookclub.app.core.product.mergedReactionSectionRows
import com.bookclub.app.core.product.pageReactionRowsForPrivacy
import com.bookclub.app.core.product.toPageReactionRow
import com.bookclub.app.core.product.takeCodePoints
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubLazyPage
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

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
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = BookclubReactionsPageMetric.rowActionBox),
                ) {
                    BookclubIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = copy.text("backAction", language),
                        onClick = actions.closeDetail,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                    Text(
                        copy.text("reactionsTitle", language),
                        modifier = Modifier.align(Alignment.Center).semantics { heading() },
                        style = BookclubThemeValues.type.headlineLarge,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
                val bookTitle = entry?.book?.title
                    ?: activeClubId?.let { id -> state.product.clubs.snapshots[id]?.books?.firstOrNull { it.id == activeClubBookId }?.book?.title }
                    ?: copy.text("reactionsBookLoading", language)
                Text(
                    bookTitle,
                    modifier = Modifier.fillMaxWidth(),
                    style = BookclubThemeValues.type.bodyLarge,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                if (hasClubChoice) {
                    val clubIdentity = activeClubId?.let { id ->
                        state.product.clubs.snapshots[id]?.club?.visibleName
                    } ?: selectedClub?.clubName ?: copy.text("reactionsClub", language)
                    Text(
                        clubIdentity,
                        modifier = Modifier.fillMaxWidth(),
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
                if (hasBothScopes) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = BookclubSpace.stackSm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier
                                .wrapContentWidth(Alignment.CenterHorizontally)
                                .border(
                                    BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant),
                                    RoundedCornerShape(BookclubRadius.pill),
                                ),
                            shape = RoundedCornerShape(BookclubRadius.pill),
                            color = BookclubThemeValues.colors.surfaceContainerLowest,
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(BookclubSpace.micro),
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                            ) {
                                ReactionScopeTab(
                                    label = copy.text("reactionsYours", language),
                                    selected = scope == ReactionsScope.Yours,
                                    onClick = { chooseScope(ReactionsScope.Yours) },
                                )
                                ReactionScopeTab(
                                    label = copy.text("reactionsClub", language),
                                    selected = scope == ReactionsScope.Club,
                                    onClick = { chooseScope(ReactionsScope.Club) },
                                )
                            }
                        }
                    }
                }
            }
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .padding(top = BookclubSpace.fieldGroup),
            ) {
                val fontScale = LocalDensity.current.fontScale
                val stackControls = maxWidth <
                    BookclubReactionsPageMetric.minimumTextColumn * 2 + BookclubSpace.s6 ||
                    fontScale > 1f
                Column(Modifier.fillMaxWidth()) {
                    ReactionsPrivacyControl(
                        copy = copy,
                        language = language,
                        filter = if (scope == ReactionsScope.Club) ReactionsPrivacyFilter.Shared else privacyFilter,
                        enabled = scope == ReactionsScope.Yours && route.hasPersonalScope,
                        menuOpen = filterMenuOpen,
                        onMenuChange = { filterMenuOpen = it },
                        onFilter = {
                            privacyFilter = it
                            exactPage = null
                            filterMenuOpen = false
                        },
                    )
                    Spacer(Modifier.size(BookclubSpace.s1))
                    if (stackControls) {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                        ReactionsSortControl(
                            copy = copy,
                            language = language,
                            sort = sort,
                            menuOpen = sortMenuOpen,
                            onMenuChange = { sortMenuOpen = it },
                            onSort = {
                                sort = it
                                expandedGroups = emptySet()
                            },
                        )
                        ReactionsJumpControl(
                            label = copy.text("reactionsJumpToPage", language),
                            enabled = !loading,
                            onClick = {
                                jumpValue = exactPage?.toString().orEmpty()
                                jumpDialogOpen = true
                            },
                        )
                    }
                    } else {
                        Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        ) {
                            Box(Modifier.weight(1f)) {
                            ReactionsSortControl(
                                copy = copy,
                                language = language,
                                sort = sort,
                                menuOpen = sortMenuOpen,
                                onMenuChange = { sortMenuOpen = it },
                                onSort = {
                                    sort = it
                                    expandedGroups = emptySet()
                                },
                            )
                            }
                            Box(Modifier.weight(1f)) {
                            ReactionsJumpControl(
                                label = copy.text("reactionsJumpToPage", language),
                                enabled = !loading,
                                onClick = {
                                    jumpValue = exactPage?.toString().orEmpty()
                                    jumpDialogOpen = true
                                },
                            )
                            }
                        }
                    }
                }
            }
            if (route.hasPersonalScope || route.hasClubScope) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = BookclubSpace.fieldGroup),
                    contentAlignment = Alignment.Center,
                ) {
                    BookclubButton(
                        label = copy.text("reactionsAdd", language),
                        onClick = {
                            route.userBookId?.let { userBookID ->
                                actions.clearBookOperationError(userBookID)
                                actions.loadAnnotationAudienceOptions(userBookID, false)
                            }
                            pageComposerSubmissionStarted = false
                            pageComposerOpen = true
                        },
                        enabled = reactionBookPageCount > 0 && !isSavingPageReaction,
                        size = BookclubButtonSize.Medium,
                        leadingIcon = Icons.Outlined.Add,
                    )
                    ReactionSparkleBurst(
                        trigger = firstReactionSparkleTrigger,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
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

@Composable
private fun ReactionSparkleBurst(
    trigger: Int,
    modifier: Modifier = Modifier,
) {
    val animatorsEnabled = ValueAnimator.areAnimatorsEnabled()
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(trigger) {
        visible = false
        if (trigger == 0 || !animatorsEnabled) return@LaunchedEffect
        delay(BookclubMotion.badgeAwardSparklesDelayMillis.toLong())
        visible = true
        delay(BookclubMotion.burstMillis.toLong())
        visible = false
    }

    if (animatorsEnabled) {
        BadgeAwardSparkles(
            visible = visible,
            animate = true,
            modifier = modifier.clearAndSetSemantics { },
        )
    }
}

@Composable
private fun ReactionsShowAllAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BookclubTextButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun ReactionsPrivacyControl(
    copy: ProductCopy,
    language: ProductLanguage,
    filter: ReactionsPrivacyFilter,
    enabled: Boolean,
    menuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onFilter: (ReactionsPrivacyFilter) -> Unit,
) {
    Box {
        ReactionsUtilityControl(
            label = privacyLabel(filter, copy, language),
            icon = privacyIcon(filter),
            accent = privacyAccent(filter),
            enabled = enabled,
            readOnly = !enabled,
            onClick = { onMenuChange(true) },
        )
        if (enabled) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenuChange(false) }) {
                ReactionsPrivacyFilter.entries.forEach { option ->
                    BookclubDropdownMenuItem(
                        label = privacyLabel(option, copy, language),
                        icon = privacyIcon(option),
                        onClick = { onFilter(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReactionsSortControl(
    copy: ProductCopy,
    language: ProductLanguage,
    sort: ReactionsSort,
    menuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onSort: (ReactionsSort) -> Unit,
) {
    Box {
        ReactionsUtilityControl(
            label = if (sort == ReactionsSort.BookOrder) {
                copy.text("reactionsBookOrder", language)
            } else {
                copy.text("reactionsLatestFirst", language)
            },
            icon = Icons.Outlined.SwapVert,
            onClick = { onMenuChange(true) },
        )
        DropdownMenu(menuOpen, { onMenuChange(false) }) {
            BookclubDropdownMenuItem(
                label = copy.text("reactionsBookOrder", language),
                icon = Icons.Outlined.SwapVert,
                onClick = {
                    onSort(ReactionsSort.BookOrder)
                    onMenuChange(false)
                },
            )
            BookclubDropdownMenuItem(
                label = copy.text("reactionsLatestFirst", language),
                icon = Icons.Outlined.SwapVert,
                onClick = {
                    onSort(ReactionsSort.LatestFirst)
                    onMenuChange(false)
                },
            )
        }
    }
}

@Composable
private fun ReactionsJumpControl(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    ReactionsUtilityControl(
        label = label,
        icon = Icons.Outlined.Search,
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun ReactionsUtilityControl(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: BookclubAccent? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    onClick: () -> Unit,
) {
    val containerColor = accent?.fill ?: BookclubThemeValues.colors.surfaceContainerLow
    val contentColor = accent?.ink ?: BookclubThemeValues.colors.onSurfaceVariant
    val outlineColor = accent?.ink ?: BookclubThemeValues.colors.outlineVariant
    OutlinedButton(
        onClick = { if (!readOnly) onClick() },
        // Material's disabled OutlinedButton makes the entire row nearly disappear. A
        // read-only Club privacy value must remain visible for stable geometry and TalkBack.
        enabled = enabled || readOnly,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .then(if (readOnly) Modifier.semantics { disabled() } else Modifier),
        shape = RoundedCornerShape(BookclubRadius.pill),
        border = BorderStroke(BookclubRadius.hairline, outlineColor),
        contentPadding = PaddingValues(horizontal = BookclubSpace.s2),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.padding(end = BookclubSpace.stackSm).size(BookclubIconSize.medium),
        )
        Text(
            label,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Clip,
            style = BookclubThemeValues.type.labelSmall,
        )
        if (!readOnly) {
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
            )
        }
    }
}

@Composable
private fun ReactionScopeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .bookclubSelectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(BookclubRadius.pill),
        color = if (selected) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.surfaceContainerLowest,
        contentColor = if (selected) BookclubThemeValues.colors.onPrimary else BookclubThemeValues.colors.onSurface,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .padding(horizontal = BookclubSpace.s2),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = BookclubThemeValues.type.labelBold,
            )
        }
    }
}

@Composable
private fun MergedReactionSectionHeader(
    section: MergedReactionsSection,
    expanded: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
) {
    val title = when {
        section.page == null -> copy.text("reactionsWholeBook", language)
        section.pageEnd == null -> copy.text("reactionsPage", language, parameters = mapOf("page" to section.page.toString()))
        else -> copy.text(
            "reactionsPageRange",
            language,
            variant = 2,
            parameters = mapOf("start" to section.page.toString(), "end" to section.pageEnd.toString()),
        )
    }
    Column(modifier = modifier) {
        HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubReactionsPageMetric.groupHeaderMinHeight)
                .bookclubPress(role = Role.Button, onClick = onToggle)
                .semantics {
                    this.role = Role.Button
                    stateDescription = listOf(
                        reactionsCountLabel(section.count, copy, language),
                        copy.text("reactionsGroupAccessibility", language, variant = if (expanded) 1 else 2),
                    ).joinToString(", ")
                }
                .padding(vertical = BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    modifier = Modifier.semantics { heading() },
                    style = BookclubThemeValues.type.headlineLarge,
                )
                Text(
                    reactionsCountLabel(section.count, copy, language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier.size(BookclubReactionsPageMetric.rowActionBox),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
    }
}

private fun reactionsCountLabel(count: Int, copy: ProductCopy, language: ProductLanguage): String {
    val noun = copy.text(
        "reactionsCount",
        language,
        variant = if (count == 1) 1 else 2,
    )
    return "$count $noun"
}

@Composable
private fun ReactionRow(
    row: ReactionProjection,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
    onAudience: () -> Unit,
    onDelete: () -> Unit,
    onHide: () -> Unit,
    onReport: () -> Unit,
    canMutateViewer: Boolean,
    viewerIdentityKnown: Boolean,
    viewerName: String?,
    viewerImage: String?,
) {
    var menuOpen by remember(row.annotationId, scope) { mutableStateOf(false) }
    val viewerCanMutate = canMutateViewer &&
        (scope != ReactionsScope.Club || (row.isViewer && row.viewerIdentityKnown && row.audience != null))
    val authorName = when {
        scope == ReactionsScope.Yours -> copy.text("reactionsYou", language)
        row.profileRestricted -> copy.text("clubMemberRestrictedFallback", language)
        row.isViewer -> copy.text("reactionsYou", language)
        else -> row.authorName ?: copy.text("clubMemberFallback", language)
    }
    val isOwned = scope == ReactionsScope.Yours || row.isViewer
    val memberIdentityName = when {
        scope == ReactionsScope.Yours -> viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer && !row.profileRestricted -> row.authorName ?: viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer -> authorName
        else -> authorName
    }
    val accent = BookclubThemeValues.accents.forKey(memberIdentityName)
    val rowMinHeight = if (scope == ReactionsScope.Club) {
        BookclubReactionsPageMetric.clubRowMinHeight
    } else {
        BookclubReactionsPageMetric.yoursRowMinHeight
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowMinHeight)
            .padding(vertical = BookclubSpace.s1)
            .then(if (viewerCanMutate) Modifier.clickable { menuOpen = true } else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = reactionRowAccessibilityLabel(row, scope, authorName, copy, language)
                stateDescription = reactionRowAccessibilityValue(row, scope, copy, language)
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.messageFill, RoundedCornerShape(BookclubRadius.reactionMessage))
                .padding(BookclubReactionsPageMetric.messageCardInset),
            verticalArrangement = Arrangement.spacedBy(
                if (scope == ReactionsScope.Club) BookclubSpace.s1 else BookclubSpace.stackSm,
            ),
        ) {
            if (row.isViewer || scope == ReactionsScope.Yours) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        authorName,
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = accent.ink,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                    BookclubAvatar(
                        name = memberIdentityName,
                        localPath = null,
                        remoteReference = if (row.profileRestricted) null else if (row.isViewer || scope == ReactionsScope.Yours) viewerImage ?: row.authorImage else row.authorImage,
                        size = BookclubSpace.avatarDefault,
                    )
                }
            } else if (scope == ReactionsScope.Club) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookclubAvatar(
                        name = memberIdentityName,
                        localPath = null,
                        remoteReference = row.authorImage,
                        size = BookclubSpace.avatarDefault,
                    )
                    Text(
                        authorName,
                        modifier = Modifier.weight(1f).padding(start = BookclubSpace.stackSm),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = accent.ink,
                    )
                    if (viewerIdentityKnown && row.membershipId != null) {
                        ReactionActionButton(
                            icon = Icons.Outlined.Flag,
                            contentDescription = copy.text("reactionsReport", language),
                            onClick = onReport,
                            tint = accent.ink,
                            background = accent.messageFill,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubReactionsPageMetric.reactionGlyphBox),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                if (isOwned) Spacer(Modifier.weight(1f))
                Row(
                    modifier = if (isOwned) Modifier.wrapContentWidth(Alignment.End) else Modifier.weight(1f),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    ReactionGlyph(row.reaction)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        horizontalAlignment = if (isOwned) Alignment.End else Alignment.Start,
                    ) {
                        Text(
                            reactionName(row.reaction, copy, language),
                            style = BookclubThemeValues.type.headlineSmall,
                            color = accent.ink,
                            textAlign = if (isOwned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                        )
                        row.text?.takeIf(String::isNotBlank)?.let {
                            Text(
                                it,
                                style = BookclubThemeValues.type.bodyMedium,
                                color = accent.ink,
                                textAlign = if (isOwned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                            )
                        }
                    }
                }
            }
        }
        if (menuOpen) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuOpen = false },
            ) {
                if (scope == ReactionsScope.Yours && row.audience != null) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsChangePrivacy", language),
                        icon = audienceIcon(row.audience),
                        onClick = { menuOpen = false; onAudience() },
                    )
                }
                if (scope == ReactionsScope.Club && row.isViewer) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsHide", language),
                        icon = Icons.Outlined.VisibilityOff,
                        onClick = { menuOpen = false; onHide() },
                    )
                }
                BookclubDropdownMenuItem(
                    label = copy.text("reactionsDeleteAction", language),
                    icon = Icons.Outlined.Delete,
                    destructive = true,
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

@Composable
private fun ReactionActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = BookclubThemeValues.colors.onSurfaceVariant,
    background: androidx.compose.ui.graphics.Color,
) {
    Box(
        modifier = Modifier
            .size(BookclubReactionsPageMetric.rowActionBox)
            .bookclubPress(shape = CircleShape, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(BookclubReactionsPageMetric.rowActionPaint)
                .background(background, CircleShape),
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.medium),
            tint = tint,
        )
    }
}

@Composable
private fun ReactionGlyph(reaction: ReactionKind) {
    val accent = reactionAccent(reaction)
    Box(
        modifier = Modifier
            .size(BookclubReactionsPageMetric.reactionGlyphBox)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = reactionGlyph(reaction),
            contentDescription = null,
            modifier = Modifier.size(BookclubReactionsPageMetric.reactionGlyphMark),
            tint = accent.ink,
        )
    }
}

private fun reactionGlyph(reaction: ReactionKind): ImageVector = when (reaction) {
    ReactionKind.Excited -> Icons.Outlined.AutoAwesome
    ReactionKind.Moved -> Icons.Outlined.VolunteerActivism
    ReactionKind.Surprised -> Icons.Outlined.PriorityHigh
    ReactionKind.Confused -> Icons.Outlined.QuestionMark
    ReactionKind.Sad -> Icons.Outlined.Cloud
    is ReactionKind.Unknown -> Icons.Outlined.ChatBubbleOutline
}

@Composable
private fun reactionAccent(reaction: ReactionKind): BookclubAccent = when (reaction) {
    ReactionKind.Excited -> BookclubThemeValues.accents.amber
    ReactionKind.Moved -> BookclubThemeValues.accents.clay
    ReactionKind.Surprised -> BookclubThemeValues.accents.sunset
    ReactionKind.Confused -> BookclubThemeValues.accents.lagoon
    ReactionKind.Sad -> BookclubThemeValues.accents.cobalt
    is ReactionKind.Unknown -> BookclubAccent(
        fill = BookclubThemeValues.colors.surfaceContainerHigh,
        ink = BookclubThemeValues.colors.onSurfaceVariant,
    )
}

private fun reactionName(reaction: ReactionKind, copy: ProductCopy, language: ProductLanguage): String = when (reaction) {
    ReactionKind.Excited -> copy.text("reactionExcited", language)
    ReactionKind.Moved -> copy.text("reactionMoved", language)
    ReactionKind.Surprised -> copy.text("reactionSurprised", language)
    ReactionKind.Confused -> copy.text("reactionConfused", language)
    ReactionKind.Sad -> copy.text("reactionSad", language)
    is ReactionKind.Unknown -> copy.text("reactionUnknown", language)
}

private fun reactionRowAccessibilityLabel(
    row: ReactionProjection,
    scope: ReactionsScope,
    author: String,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val page = row.page?.let { copy.text("reactionsPage", language, parameters = mapOf("page" to it.toString())) }
        ?: copy.text("reactionsWholeBook", language)
    val visibleAuthor = if (scope == ReactionsScope.Club) author else copy.text("reactionsYou", language)
    return listOf(visibleAuthor, reactionName(row.reaction, copy, language), page).joinToString(", ")
}

private fun reactionRowAccessibilityValue(
    row: ReactionProjection,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val values = mutableListOf(
        copy.text(
            if (row.text.isNullOrBlank()) "reactionsCommentaryAbsent" else "reactionsCommentaryPresent",
            language,
        ),
    )
    if (scope == ReactionsScope.Club) {
        row.audience?.let { audience -> values += audienceLabel(audience, copy, language) }
    } else {
        row.audience?.let { audience -> values += audienceLabel(audience, copy, language) }
    }
    return values.joinToString(", ")
}

private fun audienceLabel(
    audience: UserBookAnnotationAudience,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> copy.text("bookNoteAudienceAllClubs", language)
    UserBookAnnotationVisibility.Club -> copy.text("bookNoteAudiencePerClub", language)
    UserBookAnnotationVisibility.Private,
    UserBookAnnotationVisibility.Unknown -> copy.text("bookNoteAudiencePrivate", language)
}

private fun audienceIcon(audience: UserBookAnnotationAudience) = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> Icons.Outlined.Public
    UserBookAnnotationVisibility.Club -> Icons.Outlined.Groups
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> Icons.Outlined.Lock
}

@Composable
private fun audienceAccent(audience: UserBookAnnotationAudience): BookclubAccent = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> BookclubThemeValues.accents.moss
    UserBookAnnotationVisibility.Club -> BookclubThemeValues.accents.amber
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> BookclubThemeValues.accents.cobalt
}

private fun privacyIcon(filter: ReactionsPrivacyFilter) = when (filter) {
    ReactionsPrivacyFilter.All -> Icons.Outlined.Public
    ReactionsPrivacyFilter.Shared -> Icons.Outlined.Groups
    ReactionsPrivacyFilter.Private -> Icons.Outlined.Lock
}

@Composable
private fun privacyAccent(filter: ReactionsPrivacyFilter): BookclubAccent? = when (filter) {
    ReactionsPrivacyFilter.All -> BookclubThemeValues.accents.amber
    ReactionsPrivacyFilter.Shared -> BookclubThemeValues.accents.moss
    ReactionsPrivacyFilter.Private -> BookclubThemeValues.accents.cobalt
}

private fun privacyLabel(filter: ReactionsPrivacyFilter, copy: ProductCopy, language: ProductLanguage): String = when (filter) {
    ReactionsPrivacyFilter.All -> copy.text("reactionsFilterAll", language)
    ReactionsPrivacyFilter.Shared -> copy.text("reactionsFilterShared", language)
    ReactionsPrivacyFilter.Private -> copy.text("reactionsFilterPrivate", language)
}

@Composable
private fun ReactionAudienceDialog(
    annotation: com.bookclub.app.core.product.UserBookAnnotation?,
    options: List<ClubBookAudienceOption>,
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onApply: (UserBookAnnotationAudience) -> Unit,
) {
    if (annotation == null) return
    var visibility by remember(annotation.annotationId) {
        mutableStateOf(annotation.audience?.visibility ?: UserBookAnnotationVisibility.Private)
    }
    var selectedIDs by remember(annotation.annotationId) {
        mutableStateOf(annotation.audience?.canonicalClubBookIds?.toSet().orEmpty())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("bookNoteAudienceTitle", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                AudienceChoice(
                    label = copy.text("bookNoteAudienceAllClubs", language),
                    selected = visibility == UserBookAnnotationVisibility.AllClubs,
                    onClick = { visibility = UserBookAnnotationVisibility.AllClubs },
                    icon = Icons.Outlined.Public,
                )
                AudienceChoice(
                    label = copy.text("bookNoteAudiencePrivate", language),
                    selected = visibility == UserBookAnnotationVisibility.Private,
                    onClick = { visibility = UserBookAnnotationVisibility.Private },
                    icon = Icons.Outlined.Lock,
                )
                AudienceChoice(
                    label = copy.text("bookNoteAudiencePerClub", language),
                    selected = visibility == UserBookAnnotationVisibility.Club,
                    onClick = { visibility = UserBookAnnotationVisibility.Club },
                    icon = Icons.Outlined.Groups,
                )
                if (visibility == UserBookAnnotationVisibility.Club) {
                    if (isLoading) {
                        Text(copy.text("bookNoteAudienceLoading", language), style = BookclubThemeValues.type.bodyMedium)
                    } else if (options.isEmpty()) {
                        Text(copy.text("bookNoteAudienceNoClubs", language), style = BookclubThemeValues.type.bodyMedium)
                    } else {
                        options.forEach { option ->
                            AudienceChoice(
                                label = option.clubName,
                                selected = option.clubBookId in selectedIDs,
                                onClick = {
                                    selectedIDs = if (option.clubBookId in selectedIDs) {
                                        selectedIDs - option.clubBookId
                                    } else {
                                        selectedIDs + option.clubBookId
                                    }
                                },
                                icon = Icons.Outlined.Groups,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLoading && (visibility != UserBookAnnotationVisibility.Club || selectedIDs.isNotEmpty()),
                onClick = {
                    val audience = when (visibility) {
                        UserBookAnnotationVisibility.AllClubs -> UserBookAnnotationAudience.AllClubs
                        UserBookAnnotationVisibility.Private -> UserBookAnnotationAudience.Private
                        UserBookAnnotationVisibility.Club -> UserBookAnnotationAudience.selectedClubs(selectedIDs.toList())
                        UserBookAnnotationVisibility.Unknown -> UserBookAnnotationAudience.Private
                    }
                    onApply(audience)
                },
            ) { Text(copy.text("bookNoteAudienceDone", language)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(copy.text("bookCancel", language)) } },
    )
}

@Composable
private fun AudienceChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(BookclubIconSize.medium))
        Text(label, modifier = Modifier.weight(1f).padding(start = BookclubSpace.stackSm), style = BookclubThemeValues.type.bodyMedium)
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
private fun ReactionsLoadingState(
    label: String,
    isClub: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.zero),
    ) {
        Text(
            label,
            modifier = Modifier.padding(bottom = BookclubSpace.stackSm),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        repeat(2) {
            HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubReactionsPageMetric.groupHeaderMinHeight)
                    .padding(vertical = BookclubSpace.stackSm),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                BookclubSkeletonLine(BookclubThemeValues.type.headlineLarge)
                BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
            }
            repeat(2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = if (isClub) BookclubReactionsPageMetric.clubRowMinHeight
                            else BookclubReactionsPageMetric.yoursRowMinHeight,
                        ),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    if (isClub) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(BookclubSpace.avatarDefault).background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape))
                            BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        Box(Modifier.size(BookclubReactionsPageMetric.reactionGlyphBox).background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        ) {
                            BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall)
                            BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageReactionRowView(
    row: PageReactionRow,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
    onDelete: () -> Unit,
    onAudience: () -> Unit,
    mediaSource: PageReactionMediaSource?,
    onHide: (() -> Unit)?,
    onReport: () -> Unit,
    canMutateViewer: Boolean,
    viewerIdentityKnown: Boolean,
    viewerName: String?,
    viewerImage: String?,
) {
    val authorName = when {
        scope == ReactionsScope.Yours -> copy.text("reactionsYou", language)
        row.profileRestricted || row.authorName.isNullOrBlank() -> copy.text("clubMemberRestrictedFallback", language)
        row.isViewer -> copy.text("reactionsYou", language)
        else -> row.authorName
    }
    val isOwned = scope == ReactionsScope.Yours || row.isViewer
    val memberIdentityName = when {
        scope == ReactionsScope.Yours -> viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer && !row.profileRestricted -> row.authorName ?: viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer -> authorName
        else -> authorName
    }
    val accent = BookclubThemeValues.accents.forKey(memberIdentityName)
    val canManage = canMutateViewer && isOwned && row.content != null && !row.contentRestricted &&
        (scope != ReactionsScope.Club || !row.profileRestricted)
    var menuOpen by remember(row.reactionId, scope) { mutableStateOf(false) }
    val pageLabel = if (row.bookPageEnd == null) {
        copy.text("reactionsPage", language, parameters = mapOf("page" to row.bookPage.toString()))
    } else {
        copy.text(
            "reactionsPageRange",
            language,
            variant = 2,
            parameters = mapOf("start" to row.bookPage.toString(), "end" to row.bookPageEnd.toString()),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (scope == ReactionsScope.Club) {
                BookclubReactionsPageMetric.clubRowMinHeight
            } else {
                BookclubReactionsPageMetric.yoursRowMinHeight
            })
            .padding(vertical = BookclubSpace.s1)
            .then(if (canManage) Modifier.clickable { menuOpen = true } else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = listOf(authorName, pageLabel).joinToString(", ")
                stateDescription = when {
                    row.contentRestricted -> copy.text("reactionsContentRestricted", language)
                    row.content == null -> copy.text("reactionsContentRestricted", language)
                    else -> pageLabel
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.messageFill, RoundedCornerShape(BookclubRadius.reactionMessage))
                .padding(BookclubReactionsPageMetric.messageCardInset),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            if (row.isViewer || scope == ReactionsScope.Yours) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        authorName,
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = accent.ink,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                    BookclubAvatar(
                        name = memberIdentityName,
                        localPath = null,
                        remoteReference = if (row.profileRestricted) null else if (row.isViewer || scope == ReactionsScope.Yours) viewerImage ?: row.authorImage else row.authorImage,
                        size = BookclubSpace.avatarDefault,
                    )
                }
            } else if (scope == ReactionsScope.Club) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BookclubAvatar(
                        name = memberIdentityName,
                        localPath = null,
                        remoteReference = row.authorImage,
                        size = BookclubSpace.avatarDefault,
                    )
                    Text(
                        authorName,
                        modifier = Modifier.weight(1f).padding(start = BookclubSpace.stackSm),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = accent.ink,
                    )
                    if (viewerIdentityKnown && row.membershipId != null && !row.profileRestricted && !row.contentRestricted && row.content != null) {
                        ReactionActionButton(
                            icon = Icons.Outlined.Flag,
                            contentDescription = copy.text("reactionsReport", language),
                            onClick = onReport,
                            tint = accent.ink,
                            background = accent.messageFill,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubReactionsPageMetric.reactionGlyphBox),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                if (isOwned) Spacer(Modifier.weight(1f))
                Column(
                    modifier = if (isOwned) Modifier.wrapContentWidth(Alignment.End) else Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                    horizontalAlignment = if (isOwned) Alignment.End else Alignment.Start,
                ) {
                    PageReactionContentView(
                        content = row.content,
                        restricted = row.contentRestricted,
                        mediaSource = mediaSource,
                        copy = copy,
                        language = language,
                        owned = isOwned,
                    )
                }
            }
        }
        if (menuOpen) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuOpen = false },
            ) {
                if (scope == ReactionsScope.Yours) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsChangePrivacy", language),
                        icon = pageReactionAudienceIcon(row.visibility),
                        onClick = { menuOpen = false; onAudience() },
                    )
                }
                if (scope == ReactionsScope.Club && onHide != null) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsHide", language),
                        icon = Icons.Outlined.VisibilityOff,
                        onClick = { menuOpen = false; onHide() },
                    )
                }
                BookclubDropdownMenuItem(
                    label = copy.text("reactionsDeleteAction", language),
                    icon = Icons.Outlined.Delete,
                    destructive = true,
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

private fun pageReactionMediaSource(
    row: PageReactionRow,
    target: PageReactionTarget,
    loadMedia: suspend (PageReactionMediaRequest) -> ByteArray?,
): PageReactionMediaSource? {
    val content = row.content as? com.bookclub.app.core.product.PageReactionContent.Media ?: return null
    return PageReactionMediaSource.Protected(
        target = PageReactionMediaTarget(
            targetKey = target.key,
            reactionId = row.reactionId,
        ),
        isGif = content.kind == com.bookclub.app.core.product.PageReactionContent.Media.Kind.Gif,
        load = {
            loadMedia(
                PageReactionMediaRequest(
                    target = target,
                    bookPage = row.bookPage,
                    reactionId = row.reactionId,
                )
            )
        },
    )
}

private fun pageReactionAudienceIcon(visibility: PageReactionVisibility): ImageVector = when (visibility) {
    PageReactionVisibility.AllClubs -> Icons.Outlined.Public
    PageReactionVisibility.Private -> Icons.Outlined.Lock
    PageReactionVisibility.Club -> Icons.Outlined.Groups
}

@Composable
private fun pageReactionAudienceAccent(visibility: PageReactionVisibility): BookclubAccent = when (visibility) {
    PageReactionVisibility.AllClubs -> BookclubThemeValues.accents.moss
    PageReactionVisibility.Private -> BookclubThemeValues.accents.cobalt
    PageReactionVisibility.Club -> BookclubThemeValues.accents.amber
}

@Composable
private fun PageReactionContentView(
    content: com.bookclub.app.core.product.PageReactionContent?,
    restricted: Boolean,
    mediaSource: PageReactionMediaSource?,
    copy: ProductCopy,
    language: ProductLanguage,
    owned: Boolean,
) {
    if (restricted || content == null) {
        Text(
            copy.text("reactionsContentRestricted", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
        )
        return
    }
    when (content) {
        is com.bookclub.app.core.product.PageReactionContent.Text -> {
            Text(
                content.value,
                style = BookclubThemeValues.type.bodyLarge,
                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
            )
        }
        is com.bookclub.app.core.product.PageReactionContent.Emoji -> {
            Text(
                content.value,
                style = BookclubThemeValues.type.headlineLarge,
                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
            )
        }
        is com.bookclub.app.core.product.PageReactionContent.Media -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                horizontalAlignment = if (owned) Alignment.End else Alignment.Start,
            ) {
                if (mediaSource != null) {
                    PageReactionMediaView(
                        source = mediaSource,
                        altText = content.altText,
                        loadingCopy = copy.text("reactionsMediaLoading", language),
                        errorCopy = copy.text("reactionsMediaLoadFailed", language),
                        retryCopy = copy.text("retryAction", language),
                        modifier = Modifier.fillMaxWidth(),
                        maxPreviewHeight = BookclubSpace.s6 * 6,
                    )
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BookclubSpace.s6 * 3),
                        shape = RoundedCornerShape(BookclubRadius.small),
                        color = BookclubThemeValues.colors.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(BookclubSpace.s2),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        ) {
                            Icon(
                                if (content.kind == com.bookclub.app.core.product.PageReactionContent.Media.Kind.Gif) {
                                    Icons.Outlined.MovieIcon
                                } else {
                                    Icons.Outlined.ImageIcon
                                },
                                contentDescription = null,
                                modifier = Modifier.size(BookclubIconSize.large),
                                tint = BookclubThemeValues.colors.primary,
                            )
                            Text(
                                content.altText,
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                            )
                        }
                    }
                }
                content.text?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        style = BookclubThemeValues.type.bodyMedium,
                        textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                    )
                }
            }
        }
    }
}

@Composable
private fun PageReactionAudienceDialog(
    row: PageReactionRow,
    options: List<ClubBookAudienceOption>,
    allClubs: List<ClubSummary>,
    isLoading: Boolean,
    isSaving: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onApply: (PageReactionVisibility, List<String>) -> Unit,
) {
    var visibility by remember(row.reactionId) { mutableStateOf(row.visibility) }
    var selectedIDs by remember(row.reactionId) { mutableStateOf(row.clubBookIds.toSet()) }
    val personalizedAvailable = options.isNotEmpty()
    val audienceRows = pageReactionAudienceRows(allClubs, options)
    val valid = visibility != PageReactionVisibility.Club || selectedIDs.isNotEmpty()
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = BookclubThemeValues.colors.surfaceContainerLowest,
        titleContentColor = BookclubThemeValues.colors.onSurface,
        textContentColor = BookclubThemeValues.colors.onSurface,
        title = { Text(copy.text("reactionsAudienceStep", language)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = BookclubSpace.s6 * 10)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                PageReactionAudienceChoice(
                    label = copy.text("reactionsAudienceOnlyYou", language),
                    body = copy.text("reactionsAudienceOnlyYouBody", language),
                    icon = Icons.Outlined.Lock,
                    selected = visibility == PageReactionVisibility.Private,
                    enabled = !isSaving,
                    onClick = { visibility = PageReactionVisibility.Private; selectedIDs = emptySet() },
                )
                PageReactionAudienceChoice(
                    label = copy.text("reactionsAudienceEveryone", language),
                    body = copy.text("reactionsAudienceEveryoneBody", language),
                    icon = Icons.Outlined.Public,
                    selected = visibility == PageReactionVisibility.AllClubs,
                    enabled = !isSaving,
                    onClick = { visibility = PageReactionVisibility.AllClubs; selectedIDs = emptySet() },
                )
                if (personalizedAvailable) {
                    PageReactionAudienceChoice(
                        label = copy.text("reactionsAudiencePersonalized", language),
                        body = copy.text("reactionsAudiencePersonalizedBody", language),
                        icon = Icons.Outlined.Groups,
                        selected = visibility == PageReactionVisibility.Club,
                        enabled = !isSaving,
                        onClick = { visibility = PageReactionVisibility.Club },
                    )
                    if (visibility == PageReactionVisibility.Club) {
                        audienceRows.forEach { audienceRow ->
                            val option = audienceRow.option
                            if (option != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                                        .clickable(enabled = !isSaving) {
                                            selectedIDs = if (option.clubBookId in selectedIDs) {
                                                selectedIDs - option.clubBookId
                                            } else {
                                                selectedIDs + option.clubBookId
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(option.clubName, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.bodyMedium)
                                    Checkbox(
                                        checked = option.clubBookId in selectedIDs,
                                        onCheckedChange = if (isSaving) null else { checked ->
                                            selectedIDs = if (checked) selectedIDs + option.clubBookId
                                            else selectedIDs - option.clubBookId
                                        },
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                                        .padding(vertical = BookclubSpace.micro),
                                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                                ) {
                                    Text(
                                        if (audienceRow.isRestricted) copy.text("clubRestrictedFallback", language)
                                        else audienceRow.name,
                                        style = BookclubThemeValues.type.bodyMedium,
                                    )
                                    Text(
                                        copy.text("reactionsAudienceUnavailable", language),
                                        style = BookclubThemeValues.type.labelSmall,
                                        color = BookclubThemeValues.colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                if (isLoading) {
                    Text(copy.text("bookNoteAudienceLoading", language), style = BookclubThemeValues.type.bodyMedium)
                } else if (!personalizedAvailable) {
                    Text(copy.text("reactionsAudienceNoEligibleClubs", language), style = BookclubThemeValues.type.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLoading && !isSaving && valid,
                onClick = { onApply(visibility, if (visibility == PageReactionVisibility.Club) selectedIDs.sorted() else emptyList()) },
            ) { Text(copy.text("bookNoteAudienceDone", language)) }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) { Text(copy.text("bookCancel", language)) }
        },
    )

}

@Composable
private fun PageReactionAudienceChoice(
    label: String,
    body: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubSelectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = if (selected) BookclubThemeValues.colors.surfaceContainer else BookclubThemeValues.colors.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BookclubSpace.s2),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(BookclubIconSize.medium))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(label, style = BookclubThemeValues.type.bodyMedium, fontWeight = FontWeight.Medium)
                Text(body, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            RadioButton(selected = selected, onClick = null, enabled = enabled)
        }
    }
}

internal enum class PageReactionComposerStep { Audience, Pages, Compose, Review }
internal enum class PageReactionComposerAudience { OnlyYou, Everyone, Personalized }
private enum class PageReactionMediaKind { Image, Gif }

/**
 * Stable preview and test seed for the production composer surface. Activity-result launchers are
 * disabled by screenshot previews, while the runtime uses the same surface with real pickers.
 */
internal data class PageReactionComposerSeed(
    val step: PageReactionComposerStep = PageReactionComposerStep.Audience,
    val audience: PageReactionComposerAudience = PageReactionComposerAudience.OnlyYou,
    val startPage: String = "",
    val text: String = "",
    val altText: String = "",
    val mediaBytes: ByteArray? = null,
    val mediaMimeType: String = "image/jpeg",
    val mediaIsGif: Boolean = false,
)

private data class PickedPageReactionMedia(
    val kind: PageReactionMediaKind,
    val mimeType: String,
    val bytes: ByteArray,
    val preview: Bitmap?,
)

private class PageReactionMediaTooLargeException : IllegalArgumentException()

@Composable
internal fun PageReactionComposerDialog(
    pageCount: Int,
    audienceOptions: List<ClubBookAudienceOption>,
    audienceOptionsLoading: Boolean,
    audienceOptionsLoaded: Boolean,
    audienceOptionsError: String?,
    onRetryAudience: () -> Unit,
    errorMessage: String?,
    isSaving: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onPublish: (Int, PageReactionContentInput, PageReactionVisibility, List<String>) -> Unit,
    seed: PageReactionComposerSeed = PageReactionComposerSeed(),
    enableMediaPickers: Boolean = true,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val textFocusRequester = remember { FocusRequester() }
    val pageFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    var step by remember(seed) { mutableStateOf(seed.step) }
    var audience by remember(seed) { mutableStateOf(seed.audience) }
    var selectedClubBookIDs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var startPage by remember(seed) {
        mutableStateOf(
            seed.startPage.ifEmpty {
                if (seed.step == PageReactionComposerStep.Pages) "1" else ""
            },
        )
    }
    var text by remember(seed) { mutableStateOf(seed.text) }
    var altText by remember(seed) { mutableStateOf(seed.altText) }
    var media by remember(seed) {
        mutableStateOf(
            seed.mediaBytes?.let { bytes ->
                PickedPageReactionMedia(
                    kind = if (seed.mediaIsGif) PageReactionMediaKind.Gif else PageReactionMediaKind.Image,
                    mimeType = seed.mediaMimeType,
                    bytes = bytes,
                    preview = null,
                )
            }
        )
    }
    var mediaError by remember { mutableStateOf<String?>(null) }
    var isImportingMedia by remember { mutableStateOf(false) }
    var importGeneration by remember { mutableIntStateOf(0) }
    var importJob by remember { mutableStateOf<Job?>(null) }
    var didSubmit by remember { mutableStateOf(false) }
    var personalizedPickerOpen by remember { mutableStateOf(false) }
    var personalizedDraft by remember { mutableStateOf<Set<String>>(emptySet()) }
    val composerScrollState = rememberScrollState()

    val imagePicker = if (enableMediaPickers) {
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { beginPageReactionMediaImport(
                context = context,
                uri = it,
                requestedKind = PageReactionMediaKind.Image,
                copy = copy,
                language = language,
                generation = importGeneration + 1,
                currentGeneration = { importGeneration },
                setGeneration = { importGeneration = it },
                currentJob = { importJob },
                setJob = { importJob = it },
                scope = coroutineScope,
                setMedia = { media = it },
                setError = { mediaError = it },
                setLoading = { isImportingMedia = it },
                clearText = {},
            ) }
        }
    } else {
        null
    }
    val gifPicker = if (enableMediaPickers) {
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { beginPageReactionMediaImport(
                context = context,
                uri = it,
                requestedKind = PageReactionMediaKind.Gif,
                copy = copy,
                language = language,
                generation = importGeneration + 1,
                currentGeneration = { importGeneration },
                setGeneration = { importGeneration = it },
                currentJob = { importJob },
                setJob = { importJob = it },
                scope = coroutineScope,
                setMedia = { media = it },
                setError = { mediaError = it },
                setLoading = { isImportingMedia = it },
                clearText = {},
            ) }
        }
    } else {
        null
    }

    fun invalidateMediaImport() {
        importGeneration += 1
        importJob?.cancel()
        importJob = null
        isImportingMedia = false
        media = null
        mediaError = null
    }

    fun dismissComposer() {
        if (!isSaving) {
            invalidateMediaImport()
            onDismiss()
        }
    }

    val parsedStart = startPage.toIntOrNull()
    val pagesValid = parsedStart != null && parsedStart > 0 && parsedStart <= pageCount
    // A failed audience load keeps Personalized visible so the user can retry and still choose
    // the private path. Hide that branch only after a successful empty result.
    val personalizedAvailable = !audienceOptionsLoaded || audienceOptions.isNotEmpty() || audienceOptionsError != null
    val eligibleClubBookIDs = audienceOptions.map { it.clubBookId }.toSet()
    val validSelectedClubBookIDs = selectedClubBookIDs.intersect(eligibleClubBookIDs)
    val audienceIsValid = audience != PageReactionComposerAudience.Personalized ||
        (audienceOptionsLoaded && !audienceOptionsLoading && audienceOptionsError == null && validSelectedClubBookIDs.isNotEmpty())
    val content = pageReactionDraftContent(media, text, altText)
    val contentValid = content != null && !isImportingMedia
    val canContinue = when (step) {
        PageReactionComposerStep.Audience -> audienceIsValid
        PageReactionComposerStep.Pages -> pagesValid
        PageReactionComposerStep.Compose -> contentValid
        PageReactionComposerStep.Review -> audienceIsValid && pagesValid && contentValid && !isSaving && !didSubmit
    }
    val visibility = when (audience) {
        PageReactionComposerAudience.OnlyYou -> PageReactionVisibility.Private
        PageReactionComposerAudience.Everyone -> PageReactionVisibility.AllClubs
        PageReactionComposerAudience.Personalized -> PageReactionVisibility.Club
    }
    val clubBookIDs = if (audience == PageReactionComposerAudience.Personalized) {
        validSelectedClubBookIDs.sorted()
    } else {
        emptyList()
    }

    LaunchedEffect(isSaving) {
        if (!isSaving) didSubmit = false
    }
    LaunchedEffect(audienceOptionsLoaded, audienceOptions) {
        if (audienceOptionsLoaded && audienceOptions.isEmpty() &&
            audience == PageReactionComposerAudience.Personalized
        ) {
            audience = PageReactionComposerAudience.OnlyYou
            selectedClubBookIDs = emptySet()
        }
        selectedClubBookIDs = selectedClubBookIDs.intersect(audienceOptions.map { it.clubBookId }.toSet())
        personalizedDraft = personalizedDraft.intersect(audienceOptions.map { it.clubBookId }.toSet())
    }
    LaunchedEffect(step) {
        composerScrollState.scrollTo(0)
        if (step == PageReactionComposerStep.Pages) {
            if (startPage.isEmpty()) startPage = "1"
            pageFocusRequester.requestFocus()
        }
    }

    Dialog(
        onDismissRequest = ::dismissComposer,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = BookclubThemeValues.colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding(),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = BookclubSpace.pageHorizontalInset)
                        .padding(top = BookclubSpace.s1),
                ) {
                    val stackHeader = maxWidth < BookclubSpace.s6 * 8 ||
                        LocalDensity.current.fontScale > 1f
                    if (stackHeader) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (step != PageReactionComposerStep.Audience) {
                                    IconButton(
                                        enabled = !isSaving,
                                        onClick = { step = PageReactionComposerStep.entries[step.ordinal - 1] },
                                        modifier = Modifier.semantics {
                                            contentDescription = copy.text("reactionsBack", language)
                                        },
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "${step.ordinal + 1} / ${PageReactionComposerStep.entries.size}",
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = BookclubThemeValues.colors.onSurfaceVariant,
                                )
                                IconButton(
                                    enabled = !isSaving,
                                    onClick = ::dismissComposer,
                                    modifier = Modifier.semantics {
                                        contentDescription = copy.text("bookCancel", language)
                                    },
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = null)
                                }
                            }
                            Text(
                                copy.text("reactionsComposerTitle", language),
                                modifier = Modifier.fillMaxWidth(),
                                style = BookclubThemeValues.type.headlineMedium,
                                color = BookclubThemeValues.colors.onSurface,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (step != PageReactionComposerStep.Audience) {
                                IconButton(
                                    enabled = !isSaving,
                                    onClick = { step = PageReactionComposerStep.entries[step.ordinal - 1] },
                                    modifier = Modifier.semantics {
                                        contentDescription = copy.text("reactionsBack", language)
                                    },
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                                }
                            }
                            Text(
                                copy.text("reactionsComposerTitle", language),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = BookclubSpace.s1),
                                style = BookclubThemeValues.type.headlineMedium,
                                color = BookclubThemeValues.colors.onSurface,
                            )
                            Text(
                                "${step.ordinal + 1} / ${PageReactionComposerStep.entries.size}",
                                style = BookclubThemeValues.type.labelSmall,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                            IconButton(
                                enabled = !isSaving,
                                onClick = ::dismissComposer,
                                modifier = Modifier.semantics {
                                    contentDescription = copy.text("bookCancel", language)
                                },
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = null)
                            }
                        }
                    }
                }
                if (LocalDensity.current.fontScale <= 1f) {
                    PageReactionComposerArtwork(
                        modifier = Modifier
                            .padding(horizontal = BookclubSpace.pageHorizontalInset)
                            .padding(top = BookclubSpace.s1)
                            .clearAndSetSemantics { },
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(composerScrollState)
                        .padding(horizontal = BookclubSpace.pageHorizontalInset)
                        .padding(top = BookclubSpace.stackLg, bottom = BookclubSpace.stackSm),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                errorMessage?.let { BookclubNotice(text = it, isError = true) }
                mediaError?.let { BookclubNotice(text = it, isError = true) }
                when (step) {
                    PageReactionComposerStep.Audience -> {
                        Text(copy.text("reactionsAudienceStep", language), style = BookclubThemeValues.type.headlineSmall)
                        PageReactionComposerAudienceChoice(
                            label = copy.text("reactionsAudienceOnlyYou", language),
                            body = copy.text("reactionsAudienceOnlyYouBody", language),
                            icon = Icons.Outlined.Lock,
                            selected = audience == PageReactionComposerAudience.OnlyYou,
                            enabled = !isSaving,
                            accent = BookclubThemeValues.accents.clay,
                            onClick = {
                                audience = PageReactionComposerAudience.OnlyYou
                                selectedClubBookIDs = emptySet()
                            },
                        )
                        PageReactionComposerAudienceChoice(
                            label = copy.text("reactionsAudienceEveryone", language),
                            body = copy.text("reactionsAudienceEveryoneBody", language),
                            icon = Icons.Outlined.Public,
                            selected = audience == PageReactionComposerAudience.Everyone,
                            enabled = !isSaving,
                            accent = BookclubThemeValues.accents.moss,
                            onClick = {
                                audience = PageReactionComposerAudience.Everyone
                                selectedClubBookIDs = emptySet()
                            },
                        )
                        if (personalizedAvailable) {
                            PageReactionComposerAudienceChoice(
                                label = copy.text("reactionsAudiencePersonalized", language),
                                body = copy.text("reactionsAudiencePersonalizedBody", language),
                                icon = Icons.Outlined.Groups,
                                selected = audience == PageReactionComposerAudience.Personalized,
                                enabled = !isSaving,
                                accent = BookclubThemeValues.accents.amber,
                                onClick = {
                                    personalizedDraft = validSelectedClubBookIDs
                                    personalizedPickerOpen = true
                                },
                            )
                        }
                        when {
                            audienceOptionsLoading -> Text(
                                copy.text("bookNoteAudienceLoading", language),
                                style = BookclubThemeValues.type.bodyMedium,
                            )
                            audienceOptionsError != null -> {
                                BookclubNotice(text = audienceOptionsError, isError = true)
                                BookclubTextButton(
                                    label = copy.text("reactionsAudienceRetry", language),
                                    onClick = onRetryAudience,
                                )
                            }
                            audienceOptionsLoaded && audienceOptions.isEmpty() -> BookclubNotice(
                                text = copy.text("reactionsAudienceNoEligibleClubs", language),
                                isError = false,
                            )
                        }
                        if (audience == PageReactionComposerAudience.Personalized && validSelectedClubBookIDs.isNotEmpty()) {
                            Text(
                                audienceOptions.filter { it.clubBookId in validSelectedClubBookIDs }
                                    .joinToString { it.clubName },
                                style = BookclubThemeValues.type.labelSmall,
                                color = BookclubThemeValues.accents.amber.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    PageReactionComposerStep.Pages -> {
                        Text(copy.text("reactionsPagesStep", language), style = BookclubThemeValues.type.headlineSmall)
                        Text(
                            copy.text(
                                "reactionsPageBounds",
                                language,
                                parameters = mapOf("count" to pageCount.toString()),
                            ),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        PageReactionNumberField(
                            label = copy.text("reactionsPagePlaceholder", language),
                            value = startPage,
                            onValueChange = { startPage = it.filter(Char::isDigit).take(8) },
                            isError = startPage.isNotBlank() && (parsedStart == null || parsedStart !in 1..pageCount),
                            enabled = !isSaving,
                            accent = BookclubThemeValues.accents.amber,
                            prominent = true,
                            focusRequester = pageFocusRequester,
                        )
                        if (startPage.isNotBlank() && !pagesValid) {
                            Text(copy.text("reactionsPageInvalid", language), color = BookclubThemeValues.colors.error)
                        }
                    }
                    PageReactionComposerStep.Compose -> {
                        Text(copy.text("reactionsComposeStep", language), style = BookclubThemeValues.type.headlineSmall)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(BookclubRadius.small),
                            color = BookclubThemeValues.colors.surfaceContainerLowest,
                            border = BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant),
                        ) {
                            Column {
                                BasicTextField(
                                    value = text,
                                    onValueChange = { text = it.takeCodePoints(280) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(textFocusRequester),
                                    textStyle = BookclubThemeValues.type.bodyLarge.copy(
                                        color = BookclubThemeValues.colors.onSurface,
                                    ),
                                    enabled = !isSaving && !isImportingMedia,
                                    minLines = 3,
                                    maxLines = 8,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.s2),
                                        ) {
                                            if (text.isEmpty()) {
                                                Text(
                                                    if (media != null) copy.text("reactionsMediaCaption", language)
                                                    else copy.text("reactionsComposePlaceholder", language),
                                                    style = BookclubThemeValues.type.bodyLarge,
                                                    color = BookclubThemeValues.colors.outline,
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                )
                                HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = BookclubSpace.s1, vertical = BookclubSpace.micro),
                                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = BookclubSpace.minimumTouchTarget)
                                            .clickable(
                                                enabled = !isSaving && !isImportingMedia,
                                                role = Role.Button,
                                                onClick = { imagePicker?.launch("image/*") },
                                            )
                                            .semantics {
                                                contentDescription = copy.text("reactionsAddImage", language)
                                            },
                                        shape = RoundedCornerShape(BookclubRadius.pill),
                                        color = BookclubThemeValues.accents.lagoon.fill,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = BookclubSpace.s1),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.ImageIcon,
                                                contentDescription = null,
                                                tint = BookclubThemeValues.accents.lagoon.ink,
                                            )
                                            Text(
                                                copy.text("reactionsAddImage", language),
                                                modifier = Modifier.padding(start = BookclubSpace.micro),
                                                style = BookclubThemeValues.type.labelSmall,
                                                color = BookclubThemeValues.accents.lagoon.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = BookclubSpace.minimumTouchTarget)
                                            .clickable(
                                                enabled = !isSaving && !isImportingMedia,
                                                role = Role.Button,
                                                onClick = { gifPicker?.launch("image/gif") },
                                            )
                                            .semantics {
                                                contentDescription = copy.text("reactionsAddGIF", language)
                                            },
                                        shape = RoundedCornerShape(BookclubRadius.pill),
                                        color = BookclubThemeValues.accents.sunset.fill,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = BookclubSpace.s1),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.MovieIcon,
                                                contentDescription = null,
                                                tint = BookclubThemeValues.accents.sunset.ink,
                                            )
                                            Text(
                                                copy.text("reactionsAddGIF", language),
                                                modifier = Modifier.padding(start = BookclubSpace.micro),
                                                style = BookclubThemeValues.type.labelSmall,
                                                color = BookclubThemeValues.accents.sunset.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (isImportingMedia) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(BookclubIconSize.medium))
                                Text(copy.text("reactionsMediaLoading", language), style = BookclubThemeValues.type.bodyMedium)
                            }
                        }
                        media?.let { selectedMedia ->
                            PageReactionPickedMediaPreview(
                                media = selectedMedia,
                                altText = altText,
                                copy = copy,
                                language = language,
                                onRemove = {
                                    invalidateMediaImport()
                                    altText = ""
                                },
                            )
                            OutlinedTextField(
                                value = altText,
                                onValueChange = { altText = it.takeCodePoints(300) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(copy.text("reactionsMediaAltText", language)) },
                                enabled = !isSaving && !isImportingMedia,
                                singleLine = true,
                                isError = altText.isNotBlank() && altText.trim().codePointCount(0, altText.trim().length) > 300,
                            )
                        }
                    }
                    PageReactionComposerStep.Review -> {
                        Text(copy.text("reactionsReviewStep", language), style = BookclubThemeValues.type.headlineSmall)
                        PageReactionReviewCard(
                            label = copy.text("reactionsAudienceStep", language),
                            editLabel = copy.text("reactionsEdit", language),
                            enabled = !isSaving,
                            centerEditWithSummary = true,
                            onEdit = { step = PageReactionComposerStep.Audience },
                        ) {
                            Text(
                                pageReactionAudienceSummary(audience, selectedClubBookIDs, audienceOptions, copy, language),
                                style = BookclubThemeValues.type.bodyLarge,
                            )
                        }
                        PageReactionReviewCard(
                            label = copy.text("reactionsPagesStep", language),
                            editLabel = copy.text("reactionsEdit", language),
                            enabled = !isSaving,
                            centerEditWithSummary = true,
                            onEdit = { step = PageReactionComposerStep.Pages },
                        ) {
                            parsedStart?.let { start ->
                                Text(
                                    copy.text("reactionsPage", language, parameters = mapOf("page" to start.toString())),
                                    style = BookclubThemeValues.type.bodyLarge,
                                )
                            }
                        }
                        PageReactionReviewCard(
                            label = copy.text("reactionsComposeStep", language),
                            editLabel = copy.text("reactionsEdit", language),
                            enabled = !isSaving,
                            onEdit = { step = PageReactionComposerStep.Compose },
                        ) {
                            content?.let { draft ->
                                PageReactionDraftSummary(
                                    content = draft,
                                    media = media,
                                    copy = copy,
                                    language = language,
                                )
                            }
                        }
                    }
                }
                }
                HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                BookclubButton(
                    label = copy.text(
                        if (step == PageReactionComposerStep.Review) "reactionsReviewPublish" else "reactionsContinue",
                        language,
                    ),
                    onClick = {
                        if (step == PageReactionComposerStep.Review) {
                            val start = parsedStart
                            val draft = content
                            if (canContinue && start != null && draft != null && !didSubmit) {
                                didSubmit = true
                                onPublish(start, draft, visibility, clubBookIDs)
                            }
                        } else {
                            step = PageReactionComposerStep.entries[step.ordinal + 1]
                        }
                    },
                    modifier = Modifier.padding(
                        horizontal = BookclubSpace.pageHorizontalInset,
                        vertical = BookclubSpace.s1,
                    ),
                    variant = BookclubButtonVariant.Solid,
                    size = BookclubButtonSize.Large,
                    fullWidth = true,
                    enabled = canContinue,
                    isLoading = isSaving,
                )
        }
    }
    }

    if (personalizedPickerOpen) {
        PageReactionPersonalizedClubPickerDialog(
            options = audienceOptions,
            initialSelection = personalizedDraft,
            isLoading = audienceOptionsLoading,
            loaded = audienceOptionsLoaded,
            errorMessage = audienceOptionsError,
            onRetry = onRetryAudience,
            copy = copy,
            language = language,
            onDismiss = { personalizedPickerOpen = false },
            onDone = { selected ->
                selectedClubBookIDs = selected.intersect(audienceOptions.map { it.clubBookId }.toSet())
                audience = PageReactionComposerAudience.Personalized
                personalizedPickerOpen = false
            },
        )
    }
}

@Composable
private fun PageReactionComposerArtwork(modifier: Modifier = Modifier) {
    val accents = BookclubThemeValues.accents
    // Purely decorative masthead. The marks are scattered like a printed motif —
    // varied in size, tilt and weight of colour, and never boxed — so the band
    // reads as artwork, not as a row of tappable reactions.
    data class ArtworkMark(
        val icon: ImageVector,
        val tint: Color,
        val x: Float,
        val y: Float,
        val size: Dp,
        val angle: Float,
        val alpha: Float,
    )
    val marks = listOf(
        ArtworkMark(Icons.Outlined.AutoAwesome, accents.amber.ink, 0.15f, 0.34f, BookclubIconSize.extraLarge, -14f, 0.95f),
        ArtworkMark(Icons.Outlined.VolunteerActivism, accents.clay.ink, 0.41f, 0.70f, BookclubIconSize.large, 10f, 0.75f),
        ArtworkMark(Icons.Outlined.PriorityHigh, accents.sunset.ink, 0.66f, 0.27f, BookclubIconSize.medium, -6f, 0.65f),
        ArtworkMark(Icons.Outlined.QuestionMark, accents.lagoon.ink, 0.87f, 0.58f, BookclubIconSize.large, 15f, 0.90f),
    )
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.s6 * 2, max = BookclubSpace.s6 * 2)
            .clip(RoundedCornerShape(BookclubRadius.card))
            .background(
                Brush.linearGradient(
                    listOf(accents.amber.fill, accents.sunset.fill, accents.moss.fill),
                ),
            ),
    ) {
        val bandWidth = maxWidth
        val bandHeight = maxHeight
        Box(
            Modifier
                .size(BookclubSpace.s6 * 2)
                .offset(x = -BookclubSpace.s6, y = -BookclubSpace.s3)
                .blur(BookclubSpace.s2)
                .background(accents.amber.fill, CircleShape),
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(BookclubSpace.s6 * 2)
                .offset(x = BookclubSpace.s6, y = BookclubSpace.s3)
                .blur(BookclubSpace.s2)
                .background(accents.moss.fill, CircleShape),
        )
        marks.forEach { mark ->
            Icon(
                mark.icon,
                contentDescription = null,
                tint = mark.tint,
                modifier = Modifier
                    .offset(
                        x = bandWidth * mark.x - mark.size / 2,
                        y = bandHeight * mark.y - mark.size / 2,
                    )
                    .size(mark.size)
                    .graphicsLayer {
                        rotationZ = mark.angle
                        alpha = mark.alpha
                    },
            )
        }
    }
}

@Composable
private fun PageReactionPersonalizedClubPickerDialog(
    options: List<ClubBookAudienceOption>,
    initialSelection: Set<String>,
    isLoading: Boolean,
    loaded: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onDone: (Set<String>) -> Unit,
) {
    var selection by remember(initialSelection) {
        mutableStateOf(initialSelection.intersect(options.map { it.clubBookId }.toSet()))
    }
    val validSelection = selection.intersect(options.map { it.clubBookId }.toSet())
    val canApply = loaded && !isLoading && errorMessage == null && validSelection.isNotEmpty()

    LaunchedEffect(options) {
        selection = selection.intersect(options.map { it.clubBookId }.toSet())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.s6 * 8, max = BookclubSpace.s6 * 14)
                    .imePadding(),
                shape = RoundedCornerShape(topStart = BookclubRadius.card, topEnd = BookclubRadius.card),
                color = BookclubThemeValues.colors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = BookclubSpace.pageHorizontalInset, vertical = BookclubSpace.stackMd),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                            Text(
                                copy.text("reactionsAudiencePersonalized", language),
                                style = BookclubThemeValues.type.headlineMedium,
                            )
                            Text(
                                copy.text("reactionsAudiencePersonalizedBody", language),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = copy.text("bookCancel", language))
                        }
                    }
                    when {
                        isLoading -> Text(
                            copy.text("bookNoteAudienceLoading", language),
                            style = BookclubThemeValues.type.bodyMedium,
                        )
                        errorMessage != null -> {
                            BookclubNotice(text = errorMessage, isError = true)
                            BookclubTextButton(
                                label = copy.text("reactionsAudienceRetry", language),
                                onClick = onRetry,
                            )
                        }
                        loaded && options.isEmpty() -> BookclubNotice(
                            text = copy.text("reactionsAudienceNoEligibleClubs", language),
                        )
                        else -> options.sortedBy { it.clubName.lowercase() }.forEach { option ->
                            val isSelected = option.clubBookId in validSelection
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                                    .bookclubSelectable(
                                        selected = isSelected,
                                        enabled = true,
                                        role = Role.Checkbox,
                                        onClick = {
                                            selection = if (isSelected) validSelection - option.clubBookId
                                            else validSelection + option.clubBookId
                                        },
                                    ),
                                shape = RoundedCornerShape(BookclubRadius.small),
                                color = if (isSelected) BookclubThemeValues.accents.amber.fill else BookclubThemeValues.colors.surfaceContainerLowest,
                                border = BorderStroke(
                                    BookclubRadius.hairline,
                                    if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(BookclubSpace.s2),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                                ) {
                                    Icon(
                                        Icons.Outlined.Groups,
                                        contentDescription = null,
                                        tint = if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.onSurfaceVariant,
                                        modifier = Modifier.size(BookclubIconSize.medium),
                                    )
                                    Text(
                                        option.clubName,
                                        modifier = Modifier.weight(1f),
                                        style = BookclubThemeValues.type.bodyMedium,
                                    )
                                    Icon(
                                        if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.outline,
                                        modifier = Modifier.size(BookclubIconSize.medium),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        BookclubButton(
                            label = copy.text("bookCancel", language),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                        )
                        BookclubButton(
                            label = copy.text("bookNoteAudienceDone", language),
                            onClick = { if (canApply) onDone(validSelection) },
                            modifier = Modifier.weight(1f),
                            variant = BookclubButtonVariant.Solid,
                            size = BookclubButtonSize.Medium,
                            enabled = canApply,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PageReactionComposerAudienceChoice(
    label: String,
    body: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    accent: BookclubAccent,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubSelectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = if (selected) accent.fill else BookclubThemeValues.colors.surfaceContainerLowest,
        contentColor = BookclubThemeValues.colors.onSurface,
        border = BorderStroke(
            BookclubRadius.hairline,
            if (selected) accent.ink else BookclubThemeValues.colors.outlineVariant,
        ),
        tonalElevation = if (selected) BookclubSpace.micro else BookclubSpace.zero,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BookclubSpace.s2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) accent.ink else BookclubThemeValues.colors.onSurfaceVariant,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(label, style = BookclubThemeValues.type.bodyMedium, fontWeight = FontWeight.Medium)
                Text(body, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Icon(
                if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) accent.ink else BookclubThemeValues.colors.outline,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        }
    }
}

@Composable
private fun PageReactionNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    enabled: Boolean,
    accent: BookclubAccent,
    prominent: Boolean = false,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = BookclubThemeValues.colors
    val cardShape = RoundedCornerShape(BookclubRadius.card)
    val cardShadow = BookclubShadows.clubReactionCard()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                shadowElevation = cardShadow.elevation.toPx()
                ambientShadowColor = cardShadow.color
                spotShadowColor = cardShadow.color
                shape = cardShape
            }
            .clip(cardShape)
            .background(accent.fill)
            .padding(BookclubSpace.s2),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = accent.ink,
            )
            Text(label, style = BookclubThemeValues.type.labelBold, color = accent.ink)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = (if (prominent) BookclubThemeValues.type.displayLarge else BookclubThemeValues.type.headlineLarge)
                .copy(color = colors.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (prominent) BookclubSpace.s6 * 2 else BookclubSpace.s6 + BookclubSpace.s2)
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .padding(horizontal = BookclubSpace.s3, vertical = BookclubSpace.s2)
                .semantics { contentDescription = label },
        )
    }
}

@Composable
private fun PageReactionReviewCard(
    label: String,
    editLabel: String,
    enabled: Boolean,
    centerEditWithSummary: Boolean = false,
    onEdit: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = BookclubThemeValues.colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(BookclubSpace.s2),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            if (centerEditWithSummary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Text(
                            label,
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        content()
                    }
                    TextButton(
                        enabled = enabled,
                        onClick = onEdit,
                        modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                        contentPadding = PaddingValues(horizontal = BookclubSpace.stackSm),
                    ) {
                        Text(editLabel)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    TextButton(
                        enabled = enabled,
                        onClick = onEdit,
                        modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                        contentPadding = PaddingValues(horizontal = BookclubSpace.stackSm),
                    ) {
                        Text(editLabel)
                    }
                }
                content()
            }
        }
    }
}

private data class PageReactionAudienceClubRow(
    val id: String,
    val name: String,
    val isRestricted: Boolean,
    val option: ClubBookAudienceOption?,
)

private fun pageReactionAudienceRows(
    allClubs: List<ClubSummary>,
    options: List<ClubBookAudienceOption>,
): List<PageReactionAudienceClubRow> {
    val optionByClub = options.associateBy { it.clubId }
    val summaryRows = allClubs.map { summary ->
        PageReactionAudienceClubRow(
            id = summary.club.id,
            name = summary.club.visibleName ?: summary.club.name,
            isRestricted = summary.club.isRestricted,
            option = optionByClub[summary.club.id],
        )
    }
    val knownIDs = summaryRows.mapTo(mutableSetOf(), PageReactionAudienceClubRow::id)
    val optionRows = options.filterNot { it.clubId in knownIDs }.map { option ->
        PageReactionAudienceClubRow(
            id = option.clubId,
            name = option.clubName,
            isRestricted = false,
            option = option,
        )
    }
    return (summaryRows + optionRows).sortedBy { it.name.lowercase() }
}

@Composable
private fun PageReactionPickedMediaPreview(
    media: PickedPageReactionMedia,
    altText: String,
    copy: ProductCopy,
    language: ProductLanguage,
    onRemove: () -> Unit,
    showRemoveAction: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = BookclubSpace.s6 * 3),
            shape = RoundedCornerShape(BookclubRadius.small),
            color = BookclubThemeValues.colors.surfaceContainer,
        ) {
            PageReactionMediaView(
                source = PageReactionMediaSource.Picked(
                    bytes = media.bytes,
                    isGif = media.kind == PageReactionMediaKind.Gif,
                ),
                altText = altText.ifBlank { copy.text("reactionsMediaAltText", language) },
                loadingCopy = copy.text("reactionsMediaLoading", language),
                errorCopy = copy.text("reactionsMediaLoadFailed", language),
                retryCopy = copy.text("retryAction", language),
                modifier = Modifier.fillMaxWidth(),
                maxPreviewHeight = BookclubSpace.s6 * 5,
            )
        }
        if (showRemoveAction) {
            ReactionActionButton(
                icon = Icons.Outlined.Delete,
                contentDescription = copy.text("reactionsRemoveMedia", language),
                onClick = onRemove,
                background = BookclubThemeValues.colors.surfaceContainer,
                tint = BookclubThemeValues.colors.error,
            )
        }
    }
}

@Composable
private fun PageReactionDraftSummary(
    content: PageReactionContentInput,
    media: PickedPageReactionMedia?,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    when (content) {
        is PageReactionContentInput.Text -> Text(content.value, style = BookclubThemeValues.type.bodyLarge)
        is PageReactionContentInput.Emoji -> Text(content.value, style = BookclubThemeValues.type.headlineLarge)
        is PageReactionContentInput.Image -> PageReactionDraftMediaSummary(
            altText = content.altText,
            caption = content.caption,
            media = media,
            copy = copy,
            language = language,
        )
        is PageReactionContentInput.Gif -> PageReactionDraftMediaSummary(
            altText = content.altText,
            caption = content.caption,
            media = media,
            copy = copy,
            language = language,
        )
    }
}

@Composable
private fun PageReactionDraftMediaSummary(
    altText: String,
    caption: String?,
    media: PickedPageReactionMedia?,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        media?.let {
            PageReactionPickedMediaPreview(
                media = it,
                altText = altText,
                copy = copy,
                language = language,
                onRemove = {},
                showRemoveAction = false,
            )
        }
        caption?.takeIf(String::isNotBlank)?.let {
            Text(it, style = BookclubThemeValues.type.bodyMedium)
        }
        Text(
            copy.text("reactionsMediaAltText", language),
            style = BookclubThemeValues.type.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(altText, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
}

private fun pageReactionAudienceSummary(
    audience: PageReactionComposerAudience,
    selectedIDs: Set<String>,
    options: List<ClubBookAudienceOption>,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (audience) {
    PageReactionComposerAudience.OnlyYou -> copy.text("reactionsAudienceOnlyYou", language)
    PageReactionComposerAudience.Everyone -> copy.text("reactionsAudienceEveryone", language)
    PageReactionComposerAudience.Personalized -> {
        val names = options.filter { it.clubBookId in selectedIDs }.map { it.clubName }
        if (names.isEmpty()) copy.text("reactionsAudiencePersonalized", language)
        else "${copy.text("reactionsAudiencePersonalized", language)}: ${names.joinToString(", ")}"
    }
}

private fun pageReactionDraftContent(
    media: PickedPageReactionMedia?,
    text: String,
    altText: String,
): PageReactionContentInput? {
    if (media != null) {
        val trimmedAlt = altText.trim()
        if (trimmedAlt.isEmpty() || trimmedAlt.codePointCount(0, trimmedAlt.length) > 300) return null
        val trimmedCaption = text.trim().takeIf(String::isNotEmpty)
        if (trimmedCaption != null && trimmedCaption.codePointCount(0, trimmedCaption.length) > 280) return null
        val dataUrl = "data:${media.mimeType};base64,${Base64.encodeToString(media.bytes, Base64.NO_WRAP)}"
        return when (media.kind) {
            PageReactionMediaKind.Image -> PageReactionContentInput.Image(dataUrl, trimmedAlt, trimmedCaption)
            PageReactionMediaKind.Gif -> PageReactionContentInput.Gif(dataUrl, trimmedAlt, trimmedCaption)
        }
    }
    val value = text.trim()
    if (value.isEmpty() || value.codePointCount(0, value.length) > 280) return null
    return if (isSingleRGIEmoji(value)) PageReactionContentInput.Emoji(value)
    else PageReactionContentInput.Text(value)
}

private fun isSingleRGIEmoji(value: String): Boolean {
    if (value.codePointCount(0, value.length) != 1) return false
    val codePoint = value.codePointAt(0)
    return android.icu.lang.UCharacter.hasBinaryProperty(
        codePoint,
        android.icu.lang.UProperty.EMOJI_PRESENTATION,
    )
}

private fun beginPageReactionMediaImport(
    context: Context,
    uri: Uri,
    requestedKind: PageReactionMediaKind,
    copy: ProductCopy,
    language: ProductLanguage,
    generation: Int,
    currentGeneration: () -> Int,
    setGeneration: (Int) -> Unit,
    currentJob: () -> Job?,
    setJob: (Job?) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    setMedia: (PickedPageReactionMedia?) -> Unit,
    setError: (String?) -> Unit,
    setLoading: (Boolean) -> Unit,
    clearText: () -> Unit,
) {
    currentJob()?.cancel()
    setGeneration(generation)
    setMedia(null)
    setError(null)
    setLoading(true)
    clearText()
    val job = scope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching { loadPageReactionMedia(context, uri, requestedKind) }
        }
        if (currentGeneration() != generation) return@launch
        setLoading(false)
        setJob(null)
        result.onSuccess {
            setMedia(it)
        }.onFailure { error ->
            setError(
                if (error is PageReactionMediaTooLargeException) {
                    copy.text("reactionsMediaTooLarge", language)
                } else {
                    copy.text("reactionsMediaLoadFailed", language)
                },
            )
        }
    }
    setJob(job)
}

private fun loadPageReactionMedia(
    context: Context,
    uri: Uri,
    requestedKind: PageReactionMediaKind,
): PickedPageReactionMedia {
    val resolver = context.contentResolver
    val detectedMime = resolver.getType(uri)?.lowercase()
    val declaredGif = detectedMime == "image/gif" ||
        uri.toString().substringBefore('?').lowercase().endsWith(".gif")
    // Inspect a small prefix first so a GIF is always read with the strict upload bound. Static
    // photos get a larger, still bounded source allowance because HEIC/camera images commonly
    // need normalization before the final 1 MB payload guard.
    val prefix = resolver.openInputStream(uri)?.use { it.readPrefix(PAGE_REACTION_GIF_SIGNATURE_SIZE) }
        ?: error("media stream unavailable")
    val isGif = declaredGif || hasGifSignature(prefix)
    if (requestedKind == PageReactionMediaKind.Gif && !isGif) {
        error("selected GIF is not a GIF")
    }
    val rawLimit = if (isGif) {
        PAGE_REACTION_MAX_MEDIA_BYTES
    } else {
        PAGE_REACTION_MAX_SOURCE_BYTES
    }
    val raw = resolver.openInputStream(uri)?.use { it.readAtMost(rawLimit) }
        ?: error("media stream unavailable")
    if (isGif) {
        if (raw.size > PAGE_REACTION_MAX_MEDIA_BYTES || !hasGifSignature(raw)) {
            if (raw.size > PAGE_REACTION_MAX_MEDIA_BYTES) throw PageReactionMediaTooLargeException()
            error("GIF signature unavailable")
        }
        val preview = decodePageReactionBitmap(raw)
            ?: error("gif preview unavailable")
        return PickedPageReactionMedia(
            kind = PageReactionMediaKind.Gif,
            mimeType = "image/gif",
            bytes = raw,
            preview = preview,
        )
    }

    val preview = decodePageReactionBitmap(raw) ?: error("image preview unavailable")
    val supportedMime = detectedMime in setOf("image/jpeg", "image/png", "image/webp")
    if (supportedMime && raw.size <= PAGE_REACTION_MAX_MEDIA_BYTES) {
        return PickedPageReactionMedia(
            kind = PageReactionMediaKind.Image,
            mimeType = detectedMime!!,
            bytes = raw,
            preview = preview,
        )
    }

    val normalized = boundedPageReactionJpeg(preview) ?: throw PageReactionMediaTooLargeException()
    if (normalized.size > PAGE_REACTION_MAX_MEDIA_BYTES) throw PageReactionMediaTooLargeException()
    return PickedPageReactionMedia(
        kind = PageReactionMediaKind.Image,
        mimeType = "image/jpeg",
        bytes = normalized,
        preview = preview,
    )
}

private fun decodePageReactionBitmap(raw: ByteArray): Bitmap? = if (Build.VERSION.SDK_INT >= 28) {
    runCatching {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(raw))) { decoder, info, _ ->
            val largestSide = maxOf(info.size.width, info.size.height)
            if (largestSide > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
                val scale = PAGE_REACTION_MAX_PREVIEW_DIMENSION.toFloat() / largestSide
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }.getOrNull()
} else {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
            sample *= 2
        }
        BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }.let { options -> BitmapFactory.decodeByteArray(raw, 0, raw.size, options) }
    }.getOrNull()
}

private fun InputStream.readPrefix(limit: Int): ByteArray {
    val output = ByteArrayOutputStream(limit)
    val buffer = ByteArray(limit)
    val read = read(buffer, 0, limit)
    if (read > 0) output.write(buffer, 0, read)
    return output.toByteArray()
}

/** Reads at most [limit] bytes and includes one extra byte to make overflow observable. */
private fun InputStream.readAtMost(limit: Int): ByteArray {
    val output = ByteArrayOutputStream(minOf(limit, 64 * 1024))
    val buffer = ByteArray(16 * 1024)
    var total = 0
    while (total <= limit) {
        val requested = minOf(buffer.size, limit + 1 - total)
        if (requested <= 0) break
        val count = read(buffer, 0, requested)
        if (count < 0) break
        if (count == 0) continue
        output.write(buffer, 0, count)
        total += count
    }
    return output.toByteArray()
}

private fun hasGifSignature(bytes: ByteArray): Boolean =
    bytes.size >= PAGE_REACTION_GIF_SIGNATURE_SIZE &&
        ((bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()) &&
            ((bytes[3] == '8'.code.toByte() && bytes[4] == '7'.code.toByte() && bytes[5] == 'a'.code.toByte()) ||
                (bytes[3] == '8'.code.toByte() && bytes[4] == '9'.code.toByte() && bytes[5] == 'a'.code.toByte())))

private fun boundedPageReactionJpeg(bitmap: Bitmap): ByteArray? {
    val largestSide = maxOf(bitmap.width, bitmap.height)
    val candidate = if (largestSide > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
        val scale = PAGE_REACTION_MAX_PREVIEW_DIMENSION.toFloat() / largestSide
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        bitmap
    }
    val output = ByteArrayOutputStream()
    var quality = 88
    while (quality >= 30) {
        output.reset()
        candidate.compress(Bitmap.CompressFormat.JPEG, quality, output)
        if (output.size() <= PAGE_REACTION_MAX_MEDIA_BYTES) {
            if (candidate !== bitmap) candidate.recycle()
            return output.toByteArray()
        }
        quality -= 8
    }
    if (candidate !== bitmap) candidate.recycle()
    return null
}

private const val PAGE_REACTION_MAX_MEDIA_BYTES = 1_000_000
private const val PAGE_REACTION_MAX_SOURCE_BYTES = 32_000_000
private const val PAGE_REACTION_GIF_SIGNATURE_SIZE = 6
private const val PAGE_REACTION_MAX_PREVIEW_DIMENSION = 2_048
