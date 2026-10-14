package com.bookclub.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.feature.account.AccountScreen
import com.bookclub.app.feature.account.AccountSheet
import com.bookclub.app.feature.badges.BadgeAwardDialog
import com.bookclub.app.feature.badges.BadgesScreen
import com.bookclub.app.feature.clubs.create.CreateClubScreen
import com.bookclub.app.feature.clubs.create.EnterClubScreen
import com.bookclub.app.feature.clubs.detail.ClubDetailScreen
import com.bookclub.app.feature.clubs.detail.ClubMembersScreen
import com.bookclub.app.feature.clubs.invitations.ClubInvitationsScreen
import com.bookclub.app.feature.clubs.list.ClubsScreen
import com.bookclub.app.feature.clubs.overview.ClubConfirmationDialog
import com.bookclub.app.feature.clubs.overview.ClubSheet
import com.bookclub.app.feature.clubs.ownership.OwnershipTransferScreen
import com.bookclub.app.feature.clubs.vault.ClubVaultScreen
import com.bookclub.app.feature.home.HomeScreen
import com.bookclub.app.feature.library.LibraryScreen
import com.bookclub.app.feature.reactions.ReactionsScreen
import com.bookclub.app.feature.search.AuthorBooksSheet
import com.bookclub.app.feature.search.SearchScreen
import com.bookclub.app.feature.sharedreading.SharedReadingScreen
import com.bookclub.app.feature.userbook.BookSheet
import com.bookclub.app.feature.userbook.LibraryBookDetailScreen
import com.bookclub.app.feature.userbook.PersonalBookScreen
import com.bookclub.app.feature.userbook.SearchBookDetailScreen
import com.bookclub.app.feature.userbook.finishStatsFor
import com.bookclub.app.ui.components.BookclubFinishCelebration
import com.bookclub.app.ui.components.BookclubTabBar
import com.bookclub.app.ui.components.BookclubTabItem
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubThemeValues

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignedInApp(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
) {
    val language = state.language
    val finishStats = state.product.finishCelebrationBookId
        ?.let { bookId -> state.product.library.entries.firstOrNull { it.id == bookId } }
        ?.let(::finishStatsFor)
    val snackbar = remember { SnackbarHostState() }
    val tabs = listOf(
        BookclubTabItem(AppTab.Home, copy.text("tabHome", language), Icons.Outlined.Home, Icons.Filled.Home),
        BookclubTabItem(
            AppTab.Library,
            copy.text("tabLibrary", language),
            Icons.AutoMirrored.Outlined.MenuBook,
            Icons.AutoMirrored.Filled.MenuBook,
        ),
        BookclubTabItem(AppTab.Clubs, copy.text("tabClubs", language), Icons.Outlined.Groups, Icons.Filled.Groups),
        BookclubTabItem(AppTab.Search, copy.text("tabSearch", language), Icons.Outlined.Search, Icons.Filled.Search),
        BookclubTabItem(
            AppTab.Account,
            copy.text("tabAccount", language),
            Icons.Outlined.AccountCircle,
            Icons.Filled.AccountCircle,
        ),
    )

    LaunchedEffect(Unit) { actions.loadProduct(false) }
    LaunchedEffect(state.product.toast) {
        state.product.toast?.let {
            snackbar.showSnackbar(it)
            actions.clearToast()
        }
    }
    BackHandler(enabled = state.product.finishCelebrationBookId != null) {
        actions.dismissFinishCelebration()
    }
    BackHandler(
        enabled = state.detailRoute != null && state.product.finishCelebrationBookId == null,
    ) { actions.closeDetail() }

    Scaffold(
        modifier = Modifier.testTag("shell"),
        containerColor = BookclubThemeValues.colors.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { BookclubTabBar(tabs, state.selectedTab, actions.selectTab) },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            when (val route = state.detailRoute) {
                null -> when (state.selectedTab) {
                    AppTab.Home -> HomeScreen(state, user, copy, actions)
                    AppTab.Library -> LibraryScreen(state, copy, actions)
                    AppTab.Clubs -> ClubsScreen(state, copy, actions)
                    AppTab.Search -> SearchScreen(state, copy, actions)
                    AppTab.Account -> AccountScreen(state, user, copy, actions, legalAccess)
                }
                is AppRoute.PersonalBook -> PersonalBookScreen(route.userBookId, state, copy, actions)
                is AppRoute.Reactions -> ReactionsScreen(route.route, state, copy, actions)
                is AppRoute.SearchBookDetail -> SearchBookDetailScreen(route.searchBookId, state, copy, actions)
                is AppRoute.BookDetails -> LibraryBookDetailScreen(route.userBookId, state, copy, actions)
                AppRoute.CreateClub -> CreateClubScreen(state, copy, actions)
                is AppRoute.Club -> ClubDetailScreen(route.clubId, state, copy, actions)
                is AppRoute.SharedReading -> SharedReadingScreen(route.clubId, state, copy, actions)
                is AppRoute.ClubBook -> ClubVaultScreen(route.clubId, route.clubBookId, state, copy, actions)
                is AppRoute.ClubMembers -> ClubMembersScreen(route.clubId, state, copy, actions)
                is AppRoute.ClubInvitations -> ClubInvitationsScreen(route.clubId, state, copy, actions)
                is AppRoute.ClubOwnershipTransfer -> OwnershipTransferScreen(route.clubId, state, copy, actions)
                is AppRoute.EnterClub -> EnterClubScreen(route.invitationToken, state, copy, actions)
                is AppRoute.Badges -> BadgesScreen(state, copy, actions)
                else -> HomeScreen(state, user, copy, actions)
            }
            if (state.product.finishCelebrationBookId != null) {
                BookclubFinishCelebration(
                    title = copy.text("bookCelebrationTitle", language),
                    body = copy.text("bookCelebrationBody", language),
                    doneLabel = copy.text("bookCelebrationDone", language),
                    onDismiss = actions.dismissFinishCelebration,
                    stats = finishStats,
                    pagesLabel = copy.text("bookCompletionPages", language),
                    daysLabel = copy.text("bookCompletionDays", language),
                    streakLabel = copy.text("bookCompletionStreak", language),
                )
            }
        }
    }

    state.product.sheet?.let { sheet ->
        val isClubConfirmation = sheet is ProductSheet.ClubDelete ||
            sheet is ProductSheet.ClubMemberConfirm ||
            sheet is ProductSheet.InvitationRevoke
        if (isClubConfirmation) {
            ClubConfirmationDialog(sheet, state, copy, actions)
        } else {
            // ProductSheet is the presentation identity. Recreating this subtree when it
            // changes prevents a replacement sheet from inheriting the previous sheet's
            // expanded/partial state and stale skipPartiallyExpanded policy.
            val issuedInvite = (sheet as? ProductSheet.ClubInvite)?.let {
                state.product.clubs.issuedInvitations[it.clubId]
            }
            val blocksDismissal = when (sheet) {
                ProductSheet.EditName -> state.product.account.isUpdatingProfile
                ProductSheet.ChangePassword -> state.product.account.isSendingResetLink
                ProductSheet.DeleteAccount -> state.product.account.isDeleting
                is ProductSheet.Page,
                is ProductSheet.NoteEditor,
                is ProductSheet.DeleteReading,
                is ProductSheet.RemoveBook -> state.product.library.mutatingIds.isNotEmpty() ||
                    (sheet is ProductSheet.NoteEditor && state.product.noteEditorDraftDirty)
                ProductSheet.EnterClub -> state.product.clubs.isAcceptingInvitation
                is ProductSheet.SafetyReport -> state.product.clubs.safetyReportIsSubmitting
                else -> state.product.clubs.isMutating || state.product.clubs.isCreating ||
                    state.product.clubs.bookPickerAddingId != null
            }
            ProductSheetHost(
                sheet = sheet,
                blocksDismissal = blocksDismissal,
                issuedInviteId = issuedInvite?.invitation?.id,
                showsDragHandle = !(sheet is ProductSheet.NoteEditor &&
                    sheet.kind == com.bookclub.app.core.product.AnnotationKind.REVIEW),
                onDismissRequest = {
                    if (!blocksDismissal) {
                        if (sheet == ProductSheet.EnterClub) {
                            actions.dismissInvitationSheet(state.product.clubs.invitationIntentId)
                        } else {
                            actions.dismissSheet()
                        }
                    }
                },
            ) {
                when (sheet) {
                    ProductSheet.EditName,
                    ProductSheet.ChangePassword,
                    ProductSheet.DeleteAccount -> AccountSheet(sheet, state, user, copy, actions)
                    is ProductSheet.Page,
                    is ProductSheet.NoteEditor,
                    is ProductSheet.DeleteReading,
                    is ProductSheet.RemoveBook -> BookSheet(sheet, state, copy, actions)
                    is ProductSheet.AuthorBooks -> AuthorBooksSheet(sheet, state, copy, actions)
                    else -> ClubSheet(sheet, state, copy, actions)
                }
            }
        }
    }

    val awards = state.product.badges.awardQueue
    val canPresentAward = state.product.sheet == null &&
        state.product.finishCelebrationBookId == null &&
        state.product.badges.selectedId == null

    // Dismissal is a two-phase state transition: the award worker acknowledges the
    // complete visible batch, then the UI advances it only after the native Dialog has
    // finished its independent card/scrim exit. Keeping this gate local prevents a
    // blocked sheet or finish celebration from consuming queued awards.
    var dismissalRequested by remember { mutableStateOf(false) }
    var viewAllAfterDismiss by remember { mutableStateOf(false) }
    var dismissalBatchIDs by remember { mutableStateOf<List<String>>(emptyList()) }
    var changelogStep by remember { mutableStateOf(0) }
    LaunchedEffect(user.id) { changelogStep = 0 }
    val changelog = state.product.account
    val canPresentChangelog = changelog.isChangelogDialogPresented &&
        state.product.sheet == null &&
        state.product.mutationReconciliation == null &&
        state.product.finishCelebrationBookId == null &&
        !state.product.badges.isAwardPresented
    BackHandler(enabled = canPresentChangelog) { }

    if (canPresentChangelog) {
        Dialog(
            onDismissRequest = { },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect { window?.setDimAmount(0f) }
            // The scrim is the first beat of the modal's staged arrival, so the modal paints it
            // rather than the shell: it darkens while the card is still rising underneath.
            Box(modifier = Modifier.fillMaxSize()) {
                WhatIsNewModal(
                    copy = copy,
                    language = language,
                    step = changelogStep,
                    isAcknowledging = changelog.isChangelogAcknowledging,
                    errorMessage = changelog.changelogAcknowledgementError,
                    onStepChanged = { next -> changelogStep = next.coerceIn(0, 5) },
                    onAcknowledge = actions.acknowledgeChangelog,
                )
            }
        }
    }
    LaunchedEffect(
        state.product.badges.isAwardPresented,
        canPresentAward,
        dismissalRequested,
        dismissalBatchIDs,
    ) {
        if (
            dismissalRequested &&
            dismissalBatchIDs.isNotEmpty() &&
            !state.product.badges.isAwardPresented &&
            canPresentAward
        ) {
            actions.advanceBadgeAward()
            dismissalRequested = false
            dismissalBatchIDs = emptyList()
            if (viewAllAfterDismiss) {
                viewAllAfterDismiss = false
                actions.openDetail(AppRoute.Badges())
            }
        }
    }

    if (canPresentAward && awards.isNotEmpty() && state.product.badges.isAwardPresented) {
        BadgeAwardDialog(
            items = awards,
            familyProgress = { item ->
                state.product.badges.families.firstOrNull { it.family == item.family }
            },
            copy = copy,
            language = language,
            onPageShown = actions.badgeAwardDidAppear,
            onDone = { batchIDs ->
                dismissalBatchIDs = batchIDs
                dismissalRequested = true
                actions.dismissBadgeAwardBatch(batchIDs)
            },
            onViewAll = { batchIDs ->
                dismissalBatchIDs = batchIDs
                viewAllAfterDismiss = true
                dismissalRequested = true
                actions.dismissBadgeAwardBatch(batchIDs)
            },
        )
    }
}

/**
 * Shared Material sheet host used by the signed-in shell and interaction regression tests.
 * Material can settle a sheet to Hidden before onDismissRequest runs, so the dismissal policy
 * must be enforced by confirmValueChange as well as by the callback that handles clean dismissals.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun ProductSheetHost(
    sheet: ProductSheet,
    blocksDismissal: Boolean,
    issuedInviteId: String? = null,
    /** False when the sheet draws its own handle over full-bleed art. */
    showsDragHandle: Boolean = true,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    key(sheet) {
        val opensExpanded = sheet.opensExpanded
        val latestBlocksDismissal by rememberUpdatedState(blocksDismissal)
        val modalSheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = opensExpanded,
            confirmValueChange = { targetValue ->
                targetValue != SheetValue.Hidden || !latestBlocksDismissal
            },
        )
        LaunchedEffect(sheet, issuedInviteId) {
            if (issuedInviteId != null) modalSheetState.expand()
        }
        LaunchedEffect(blocksDismissal, modalSheetState.targetValue) {
            // A dismiss gesture can start while the sheet is clean and be interrupted by a
            // draft or save becoming active before its hide animation finishes. Reverse that
            // in-flight transition so onDismissRequest cannot leave a hidden modal in place.
            if (blocksDismissal && modalSheetState.targetValue == SheetValue.Hidden) {
                modalSheetState.show()
            }
        }
        ModalBottomSheet(
            sheetState = modalSheetState,
            onDismissRequest = {
                if (!latestBlocksDismissal) onDismissRequest()
            },
            dragHandle = if (showsDragHandle) {
                { androidx.compose.material3.BottomSheetDefaults.DragHandle() }
            } else {
                null
            },
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().semantics { testTagsAsResourceId = true }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(
                            max = if (opensExpanded) {
                                maxHeight * BookclubLayout.sheetMaxHeightFraction
                            } else {
                                maxHeight
                            },
                        ),
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * Long forms and collections must expose their primary and dismissal actions immediately.
 * Compact decisions retain Material's native partial opening, matching iOS medium sheets.
 */
private val ProductSheet.opensExpanded: Boolean
    get() = when (this) {
        ProductSheet.EditName,
        ProductSheet.ChangePassword,
        ProductSheet.ClubLimit,
        ProductSheet.EnterClub,
        is ProductSheet.ClubInvite,
        is ProductSheet.ClubMemberActions,
        is ProductSheet.ClubLifecycle,
        is ProductSheet.ClubLeave,
        is ProductSheet.ClubReadingWithdrawal,
        is ProductSheet.TransferConfirmation,
        is ProductSheet.DeleteReading,
        is ProductSheet.RemoveBook -> false

        ProductSheet.DeleteAccount,
        is ProductSheet.Page,
        is ProductSheet.NoteEditor,
        is ProductSheet.AuthorBooks,
        ProductSheet.ClubRulesInfo,
        is ProductSheet.ClubBooks,
        is ProductSheet.PastReadReviews,
        is ProductSheet.ClubReadingSetup,
        is ProductSheet.ClubSettings,
        is ProductSheet.ClubBookPicker,
        is ProductSheet.ClubBookManagement,
        is ProductSheet.SafetyReport -> true

        // These are rendered by ClubConfirmationDialog before this extension is used.
        is ProductSheet.ClubDelete,
        is ProductSheet.ClubMemberConfirm,
        is ProductSheet.InvitationRevoke -> false
    }
