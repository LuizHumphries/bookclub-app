package com.bookclub.app.ui

import com.bookclub.app.ui.components.BookclubSearchLoadingRows
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Image
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.Email
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.ArrowCircleUp
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.bookclub.app.R
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.PastReadReviewsLoadState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.PastReadImportDraft
import com.bookclub.app.ui.components.BookclubPartialDatePicker
import com.bookclub.app.core.product.PastReadReview
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SafetyReportDraft
import com.bookclub.app.core.product.SearchBook
import com.bookclub.app.core.product.SafetyReportReason
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubSearchField
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.components.BookclubViewModeToggle
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.app.AppRoute
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

@Composable
fun ClubSheet(
    sheet: ProductSheet,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    when (sheet) {
        ProductSheet.ClubLimit -> ClubCreationLimitSheet(state.language, copy, actions)
        ProductSheet.EnterClub -> ClubSheetColumn {
            EnterClubContent(state.product.clubs.invitationIsInbound, state, copy, actions)
            CancelSheet(
                state.language,
                copy,
                actions,
                enabled = !state.product.clubs.isAcceptingInvitation,
            )
        }
        ProductSheet.ClubRulesInfo -> ClubRulesInfoSheet(state.language, copy, actions)
        is ProductSheet.ClubBooks -> ClubBooksDrawer(sheet.clubId, state, copy, actions)
        is ProductSheet.PastReadReviews -> PastReadReviewsSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubReadingSetup -> ClubReadingSetupSheet(sheet, state, copy, actions)
        is ProductSheet.ClubSettings -> ClubSettingsSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubBookPicker -> ClubBookPickerSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubInvite -> ClubInviteSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubMemberActions -> ClubMemberActionsSheet(sheet, state, copy, actions)
        is ProductSheet.ClubLifecycle -> ClubLifecycleSheet(sheet, state, copy, actions)
        is ProductSheet.ClubLeave -> ClubLeaveSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubBookManagement -> ClubBookManagementSheet(sheet, state, copy, actions)
        is ProductSheet.ClubReadingWithdrawal -> ClubReadingWithdrawalSheet(sheet, state, copy, actions)
        is ProductSheet.TransferConfirmation -> TransferConfirmationSheet(sheet, state, copy, actions)
        is ProductSheet.SafetyReport -> SafetyReportSheet(sheet, state, copy, actions)
        else -> Unit
    }
}

/**
 * The Clubs-tab Free-tier explanation. The illustration is decorative and all copy/tag
 * content stays native for localization, font scaling, and TalkBack.
 */
@Composable
internal fun ClubCreationLimitSheet(
    language: ProductLanguage,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(
                horizontal = BookclubSpace.containerMargin,
                vertical = BookclubSpace.stackMd,
            ),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.5f),
        ) {
            Image(
                painter = painterResource(R.drawable.club_limit_coming_soon),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics { },
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(BookclubSpace.s1),
                color = BookclubThemeValues.colors.primaryFixed,
                shape = RoundedCornerShape(BookclubRadius.pill),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = BookclubSpace.s1,
                        vertical = BookclubSpace.tightGap,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(BookclubIconSize.extraSmall),
                        tint = BookclubThemeValues.colors.onPrimaryFixedVariant,
                    )
                    Text(
                        copy.text("clubLimitSheetTag", language),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onPrimaryFixedVariant,
                    )
                }
            }
        }
        Text(
            copy.text("clubLimitSheetTitle", language),
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            copy.text("clubLimitSheetBody", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            copy.text("clubLimitSheetTiming", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubButton(
            label = copy.text("clubLimitSheetCTA", language),
            onClick = actions.dismissSheet,
            variant = BookclubButtonVariant.Solid,
            size = BookclubButtonSize.Large,
        )
    }
}

/**
 * The Add to Club explanation shown when the available-book limit is reached.
 * The artwork is decorative; the localized tag and copy stay native for font scaling
 * and TalkBack.
 */
@Composable
private fun ClubBookLimitExplanation(
    language: ProductLanguage,
    copy: ProductCopy,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.5f),
        ) {
            Image(
                painter = painterResource(R.drawable.club_book_limit_coming_soon),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(BookclubRadius.cover))
                    .clearAndSetSemantics { },
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(BookclubSpace.s1)
                    .semantics(mergeDescendants = true) { },
                color = BookclubThemeValues.colors.primaryFixed,
                shape = RoundedCornerShape(BookclubRadius.pill),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = BookclubSpace.s1,
                        vertical = BookclubSpace.tightGap,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(BookclubIconSize.extraSmall),
                        tint = BookclubThemeValues.colors.onPrimaryFixedVariant,
                    )
                    Text(
                        copy.text("clubLimitSheetTag", language),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onPrimaryFixedVariant,
                    )
                }
            }
        }
        Text(
            copy.text("clubBookLimitTitle", language),
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            copy.text("clubBookLimitBody", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            copy.text("clubBookLimitTiming", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun SafetyReportSheet(
    sheet: ProductSheet.SafetyReport,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val reportState = state.product.clubs
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var draft by remember(sheet.presentationId) {
        mutableStateOf(
            SafetyReportDraft(
                target = sheet.target,
                reason = sheet.initialReason,
                explanation = sheet.initialExplanation,
            ),
        )
    }
    var didCopyReference by remember(sheet.presentationId) { mutableStateOf(false) }
    var supportError by remember(sheet.presentationId) { mutableStateOf<String?>(null) }
    val isSubmitting = reportState.safetyReportIsSubmitting
    val receipt = reportState.safetyReportReceipt

    LaunchedEffect(reportState.safetyReportError, receipt) {
        if (reportState.safetyReportError != null) {
            draft = draft.markFailed()
        } else if (receipt != null) {
            draft = draft.markSent()
        }
    }

    fun payloadChanged() {
        if (reportState.safetyReportError != null) actions.clearSafetyReportError()
    }

    ClubSheetColumn {
        Text(copy.text("safetyReportTitle", language), style = BookclubThemeValues.type.headlineMedium)
        Text(
            copy.text("safetyReportBody", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            safetyReportTargetLabel(sheet.target, copy, language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )

        if (receipt != null) {
            BookclubNotice(copy.text("safetyReportSent", language), false)
            Text(copy.text("safetyReportReference", language), style = BookclubThemeValues.type.labelBold)
            Text(receipt.reportId, style = BookclubThemeValues.type.bodyMedium)
            BookclubTextButton(
                label = if (didCopyReference) {
                    copy.text("safetyReportReferenceCopied", language)
                } else {
                    copy.text("safetyReportCopyReference", language)
                },
                onClick = {
                    clipboard.setText(AnnotatedString(receipt.reportId))
                    didCopyReference = true
                },
            )
            BookclubTextButton(
                label = copy.text("safetyReportSupport", language),
                onClick = {
                    val supportUri = LegalAccessConfiguration.fromBuildConfig.supportUri
                    supportError = when {
                        supportUri == null -> copy.text("supportUnavailable", language)
                        openExternalDestination(context, supportUri) -> null
                        else -> copy.text("legalLinkOpenFailed", language)
                    }
                },
            )
            supportError?.let { BookclubNotice(it, true) }
            BookclubButton(
                copy.text("doneAction", language),
                onClick = actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
                enabled = !isSubmitting,
            )
        } else {
            Text(
                copy.text("safetyReportReasonLabel", language),
                style = BookclubThemeValues.type.labelBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                SafetyReportReason.entries.forEach { value ->
                    BookclubChip(
                        label = safetyReportReasonLabel(value, copy, language),
                        selected = draft.reason == value,
                        onClick = {
                            draft = draft.setReason(value)
                            supportError = null
                            payloadChanged()
                        },
                        enabled = !isSubmitting,
                    )
                }
            }

            BookclubField(
                label = copy.text("safetyReportExplanationLabel", language),
                placeholder = copy.text("safetyReportExplanationPlaceholder", language),
                value = draft.explanation,
                onValueChange = { value ->
                    draft = draft.setExplanation(value)
                    payloadChanged()
                },
                minLines = 4,
                maxLines = 6,
                enabled = !isSubmitting,
            )

            reportState.safetyReportError?.let { BookclubNotice(it, true) }

            BookclubButton(
                copy.text(
                    if (reportState.safetyReportError != null) "safetyReportRetry" else "safetyReportSubmit",
                    language,
                ),
                onClick = {
                    val (updatedDraft, submission) = if (draft.phase == SafetyReportDraft.Phase.Failed) {
                        draft.retry()
                    } else {
                        draft.beginSubmission()
                    }
                    draft = updatedDraft
                    submission?.let {
                        actions.submitSafetyReport(
                            it.target,
                            sheet.presentationId,
                            it.reason,
                            it.explanation,
                            it.mutationId,
                        )
                    }
                },
                enabled = draft.reason != null && !isSubmitting,
                isLoading = isSubmitting,
            )
            CancelSheet(language, copy, actions, enabled = !isSubmitting)
        }
    }
}

private fun safetyReportTargetLabel(
    target: SafetyReportTarget,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (target) {
    is SafetyReportTarget.ClubDetails -> copy.text("safetyReportTargetClub", language)
    is SafetyReportTarget.MemberProfile -> copy.text("safetyReportTargetMember", language)
    is SafetyReportTarget.SharedNote -> copy.text("safetyReportTargetNote", language)
    is SafetyReportTarget.PageReaction -> copy.text("safetyReportTargetPageReaction", language)
    is SafetyReportTarget.CommunityNote -> copy.text("safetyReportTargetCommunityNote", language)
}

private fun safetyReportReasonLabel(
    reason: SafetyReportReason,
    copy: ProductCopy,
    language: ProductLanguage,
): String = copy.text(
    when (reason) {
        SafetyReportReason.Harassment -> "safetyReportHarassment"
        SafetyReportReason.Hate -> "safetyReportHate"
        SafetyReportReason.SexualContent -> "safetyReportSexualContent"
        SafetyReportReason.Threats -> "safetyReportThreats"
        SafetyReportReason.Privacy -> "safetyReportPrivacy"
        SafetyReportReason.Spam -> "safetyReportSpam"
        SafetyReportReason.Other -> "safetyReportOther"
    },
    language,
)

@Composable
private fun ClubBooksDrawer(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    var showsGrid by remember(clubId) { mutableStateOf(false) }
    var selectedTab by remember(clubId) { mutableStateOf(ClubBookCollectionTab.ToRead) }

    ClubSheetColumn {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.text("clubBooksTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineMedium,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = copy.text("closeAction", language),
                onClick = actions.dismissSheet,
            )
        }

        if (snapshot == null) {
            BookclubNotice(copy.text("clubLoadFailed", language), true)
        } else {
            val orderedBooks = snapshot.books.sortedBy {
                if (it.state == "available") 0 else if (it.state == "archived") 2 else if (it.state == "past_read") 3 else 1
            }
            val currentBooks = orderedBooks.filter { it.state != "past_read" }
            val pastBooks = orderedBooks.filter { it.state == "past_read" }
            val counts = latestOpenReadings(snapshot.readings)
                .values
                .groupingBy { it.clubBookId }
                .eachCount()
            val leaderId = counts.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .firstOrNull()
                ?.key
            val capabilities = clubCapabilities(snapshot)

            if (orderedBooks.isEmpty()) {
                // intentionally no CTA: this drawer only exposes the existing collection; Club detail owns Add book.
                BookclubEmptyState(
                    title = copy.text("clubNoBooksTitle", language),
                    body = copy.text("clubNoBooks", language),
                    icon = Icons.Outlined.AutoStories,
                    accent = BookclubThemeValues.accents.cobalt,
                )
            } else {
                val hasBothCategories = currentBooks.isNotEmpty() && pastBooks.isNotEmpty()
                val visibleTab = if (hasBothCategories) {
                    selectedTab
                } else if (currentBooks.isEmpty()) {
                    ClubBookCollectionTab.PastRead
                } else {
                    ClubBookCollectionTab.ToRead
                }
                val visibleBooks = if (visibleTab == ClubBookCollectionTab.PastRead) pastBooks else currentBooks

                if (hasBothCategories) {
                    ClubBookCollectionTabs(
                        selected = selectedTab,
                        copy = copy,
                        language = language,
                        onSelect = { selectedTab = it },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    BookclubViewModeToggle(
                        showsGrid = showsGrid,
                        gridLabel = copy.text("libraryGridView", language),
                        listLabel = copy.text("libraryListView", language),
                        onGridSelected = { showsGrid = true },
                        onListSelected = { showsGrid = false },
                    )
                }

                if (showsGrid) {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap)) {
                        visibleBooks.chunked(BookclubLibraryCardMetric.gridColumnCount).forEach { rowBooks ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap),
                                verticalAlignment = Alignment.Top,
                            ) {
                                rowBooks.forEach { book ->
                                    ClubBookRowCard(
                                        modifier = Modifier.weight(1f),
                                        isGrid = true,
                                        snapshot = snapshot, book = book, library = state.product.library.entries,
                                        capabilities = capabilities, isMutating = state.product.clubs.isMutating,
                                        counts = counts, leaderId = leaderId, copy = copy, language = language,
                                        actions = actions,
                                        onOpen = {
                                            actions.dismissSheet()
                                            actions.openDetail(com.bookclub.app.app.AppRoute.ClubBook(clubId, book.id))
                                        },
                                    )
                                }
                                repeat(BookclubLibraryCardMetric.gridColumnCount - rowBooks.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                        visibleBooks.forEach { book ->
                            ClubBookRowCard(
                                isGrid = false,
                                snapshot = snapshot, book = book, library = state.product.library.entries,
                                capabilities = capabilities, isMutating = state.product.clubs.isMutating,
                                counts = counts, leaderId = leaderId, copy = copy, language = language,
                                actions = actions,
                                onOpen = {
                                    actions.dismissSheet()
                                    actions.openDetail(com.bookclub.app.app.AppRoute.ClubBook(clubId, book.id))
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class ClubBookCollectionTab {
    ToRead,
    PastRead,
}

@Composable
private fun ClubBookCollectionTabs(
    selected: ClubBookCollectionTab,
    copy: ProductCopy,
    language: ProductLanguage,
    enabled: Boolean = true,
    onSelect: (ClubBookCollectionTab) -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val shape = RoundedCornerShape(BookclubRadius.pill)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BookclubRadius.hairline),
        ) {
            ClubBookCollectionTabButton(
                label = copy.text("clubAddBookMode", language),
                selected = selected == ClubBookCollectionTab.ToRead,
                selectedFill = colors.primaryFixed,
                selectedInk = colors.onPrimaryFixedVariant,
                shape = shape,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = { onSelect(ClubBookCollectionTab.ToRead) },
            )
            ClubBookCollectionTabButton(
                label = copy.text("clubPastReadsTitle", language),
                selected = selected == ClubBookCollectionTab.PastRead,
                selectedFill = colors.tertiary,
                selectedInk = colors.onTertiary,
                shape = shape,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = { onSelect(ClubBookCollectionTab.PastRead) },
            )
        }
    }
}

@Composable
private fun ClubBookCollectionTabButton(
    label: String,
    selected: Boolean,
    selectedFill: androidx.compose.ui.graphics.Color,
    selectedInk: androidx.compose.ui.graphics.Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .alpha(if (enabled) BookclubLayout.fullAlpha else BookclubLayout.disabledAlpha)
            .background(if (selected) selectedFill else androidx.compose.ui.graphics.Color.Transparent, shape)
            .bookclubSelectable(
                selected = selected,
                enabled = enabled,
                role = Role.Tab,
                shape = shape,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = BookclubSpace.stackSm),
            style = BookclubThemeValues.type.labelBold,
            color = if (selected) selectedInk else BookclubThemeValues.colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PastReadReviewsSheet(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val reviews = state.product.clubs.pastReadReviews[clubId].orEmpty()
        .filter(PastReadReview::pendingReview)
    val loadState = state.product.clubs.pastReadReviewStates[clubId] ?: PastReadReviewsLoadState.Idle
    val error = state.product.clubs.pastReadReviewErrors[clubId]
    val isMutating = state.product.clubs.isMutating
    LaunchedEffect(clubId) { actions.loadPastReadReviews(clubId, false) }

    ClubSheetColumn {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.text("clubPastReadReviewTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineMedium,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = copy.text("closeAction", language),
                onClick = actions.dismissSheet,
            )
        }
        Text(
            copy.text("clubPastReadReviewSubtitle", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (loadState == PastReadReviewsLoadState.Loading && reviews.isEmpty()) {
            CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
        } else if (error != null && reviews.isEmpty()) {
            BookclubNotice(error, true)
            BookclubButton(
                copy.text("clubRetry", language),
                onClick = { actions.loadPastReadReviews(clubId, true) },
                variant = BookclubButtonVariant.Text,
                enabled = loadState != PastReadReviewsLoadState.Loading,
                isLoading = loadState == PastReadReviewsLoadState.Loading,
            )
        } else if (loadState == PastReadReviewsLoadState.Loaded && reviews.isEmpty()) {
            // intentionally no CTA: an empty review queue has nothing to resolve; new imports appear after refresh.
            BookclubEmptyState(
                title = copy.text("clubPastReadReviewEmpty", language),
                body = copy.text("clubPastReadReviewSubtitle", language),
                icon = Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.cobalt,
            )
        } else {
            if (loadState == PastReadReviewsLoadState.Refreshing) {
                BookclubNotice(copy.text("clubLoading", language), leading = com.bookclub.app.ui.components.BookclubNoticeLeading.Progress)
            }
            reviews.forEach { review ->
                PastReadReviewCard(review, language, copy, actions, clubId, isMutating)
            }
            error?.let {
                BookclubNotice(it, true)
                BookclubButton(
                    copy.text("clubPastReadReviewRetry", language),
                    onClick = { actions.loadPastReadReviews(clubId, true) },
                    variant = BookclubButtonVariant.Text,
                    enabled = loadState != PastReadReviewsLoadState.Refreshing,
                    isLoading = loadState == PastReadReviewsLoadState.Refreshing,
                )
            }
        }
        CancelSheet(language, copy, actions, enabled = !isMutating)
    }
}

@Composable
private fun PastReadReviewCard(
    review: PastReadReview,
    language: ProductLanguage,
    copy: ProductCopy,
    actions: BookclubActions,
    clubId: String,
    isMutating: Boolean,
) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        ) {
            BookclubCover(
                review.book.title,
                review.book.normalizedCoverUrl,
                width = BookclubCoverMetric.smallWidth,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(review.book.title, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    review.book.authorLine,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (review.pendingReview) {
                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubButton(
                            copy.text("clubPastReadReviewRead", language),
                            onClick = { actions.resolvePastReadReview(clubId, review.clubBookId, "read") },
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Small,
                            fullWidth = false,
                            enabled = !isMutating,
                        )
                        BookclubButton(
                            copy.text("clubPastReadReviewNotRead", language),
                            onClick = { actions.resolvePastReadReview(clubId, review.clubBookId, "not_read") },
                            variant = BookclubButtonVariant.Text,
                            size = BookclubButtonSize.Small,
                            fullWidth = false,
                            enabled = !isMutating,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClubRulesInfoSheet(language: ProductLanguage, copy: ProductCopy, actions: BookclubActions) {
    ClubSheetColumn {
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            Text(copy.text("clubRulesInfoTitle", language), style = BookclubThemeValues.type.headlineMedium)
            Text(
                copy.text("clubRulesInfoIntro", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        RulesBlock(
            Icons.Outlined.AutoStories,
            copy.text("sharedReadingModeLabel", language),
            copy.text("clubRuleModeInfoBody", language),
            listOf(
                RuleFact(
                    copy.text("clubRuleModeFreeInfoLabel", language),
                    copy.text("clubRuleModeFreeInfoExplanation", language),
                ),
                RuleFact(
                    copy.text("clubRuleModeSharedInfoLabel", language),
                    copy.text("clubRuleModeSharedInfoExplanation", language),
                ),
            ),
        )
        RulesBlock(
            Icons.Outlined.CalendarMonth,
            copy.text("sharedReadingDurationLabel", language),
            copy.text("clubRuleDurationInfoBody", language),
            listOf(
                RuleFact(
                    copy.text("sharedReadingDurationLabel", language),
                    copy.text("clubRuleDurationInfoDetail", language),
                ),
            ),
        )
        RulesBlock(
            Icons.Outlined.Groups,
            copy.text("sharedReadingLateJoinLabel", language),
            copy.text("clubRuleLateJoinInfoBody", language),
            listOf(
                RuleFact(
                    copy.text("clubRuleLateJoinCurrentInfoLabel", language),
                    copy.text("clubRuleLateJoinCurrentInfoExplanation", language),
                ),
                RuleFact(
                    copy.text("clubRuleLateJoinNextInfoLabel", language),
                    copy.text("clubRuleLateJoinNextInfoExplanation", language),
                ),
            ),
        )
        RulesBlock(
            Icons.Outlined.FileDownload,
            copy.text("clubRuleImportInfoTitle", language),
            copy.text("clubRuleImportInfoBody", language),
            listOf(
                RuleFact(
                    copy.text("clubRuleImportAllowedInfoLabel", language),
                    copy.text("clubRuleImportAllowedInfoExplanation", language),
                ),
                RuleFact(
                    copy.text("clubRuleImportNotAllowedInfoLabel", language),
                    copy.text("clubRuleImportNotAllowedInfoExplanation", language),
                ),
            ),
        )
        BookclubButton(
            copy.text("closeAction", language),
            actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
            size = BookclubButtonSize.Medium,
        )
    }
}

@Composable
private fun RulesBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    facts: List<RuleFact>,
) {
    BookclubCard(
        contentPadding = BookclubSpace.cardPaddingLg,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(BookclubSpace.minimumTouchTarget)
                    .background(
                        BookclubThemeValues.colors.surfaceContainerHigh,
                        RoundedCornerShape(BookclubRadius.small),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Text(title, style = BookclubThemeValues.type.headlineSmall)
        }
        Text(body, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            facts.forEach { fact ->
                Text(
                    buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = BookclubThemeValues.type.bodyMediumStrong.fontFamily,
                                fontWeight = BookclubThemeValues.type.bodyMediumStrong.fontWeight,
                                color = BookclubThemeValues.colors.onSurface,
                            ),
                        ) {
                            append(fact.label)
                        }
                        append(": ")
                        withStyle(SpanStyle(color = BookclubThemeValues.colors.onSurfaceVariant)) {
                            append(fact.explanation)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = BookclubThemeValues.type.bodyMedium,
                )
            }
        }
    }
}

private data class RuleFact(
    val label: String,
    val explanation: String,
)

@Composable
private fun ClubReadingSetupSheet(
    sheet: ProductSheet.ClubReadingSetup,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val book = snapshot?.books?.firstOrNull { it.id == sheet.clubBookId }
    val local = book?.let { target -> state.product.library.entries.firstOrNull {
        it.book.source == target.book.source &&
            (it.book.id == target.book.id ||
                (!target.book.externalId.isNullOrBlank() && target.book.externalId == it.book.externalId))
    } }
    val importRecords = if (snapshot?.club?.allowsReadingImport == true) {
        local?.let { entry ->
            (listOfNotNull(entry.currentRecord) + entry.history)
                .distinctBy(ReadingRecord::id)
                .filter {
                    it.readingStatus in setOf(
                        ReadingStatus.Reading,
                        ReadingStatus.Paused,
                        ReadingStatus.Completed,
                    )
                }
                .sortedByDescending { runCatching { Instant.parse(it.updatedAt) }.getOrDefault(Instant.MIN) }
        }.orEmpty()
    } else emptyList()
    val canStart = snapshot?.let(::clubCapabilities)?.canStartReading == true
    ClubSheetColumn {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.text("clubReadingSetupTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineMedium,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                enabled = !state.product.clubs.isMutating,
            )
        }
        if (!canStart) BookclubNotice(copy.text("clubClosedNotice", language), false)
        if (book != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.largeWidth)
                Column(Modifier.weight(1f)) {
                    Text(book.book.title, style = BookclubThemeValues.type.headlineMedium)
                    Text(
                        book.book.authorLine,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            copy.text(
                if (importRecords.isEmpty()) "clubReadingSetupFreshSubtitle"
                else "clubReadingSetupImportSubtitle",
                language,
            ),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubMutationNotice(state, copy)
        if (canStart && book != null) {
            BookclubButton(
                copy.text("clubStartFresh", language),
                onClick = {
                    actions.createClubReading(
                        sheet.clubId,
                        sheet.clubBookId,
                        "start_new",
                        null,
                    )
                },
                isLoading = state.product.clubs.isMutating,
            )

            if (importRecords.isNotEmpty()) {
                Text(
                    copy.text("sharedReadingImportTitle", language),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                importRecords.forEach { record ->
                    BookclubButton(
                        copy.text(
                            "sharedReadingImportRecord",
                            language,
                            parameters = mapOf(
                                "status" to clubImportStatusLabel(record.readingStatus, copy, language),
                                "date" to formatSharedDate(record.updatedAt, language),
                            ),
                        ),
                        onClick = {
                            actions.createClubReading(
                                sheet.clubId,
                                sheet.clubBookId,
                                "import_existing",
                                record.id,
                            )
                        },
                        variant = BookclubButtonVariant.Ghost,
                        size = BookclubButtonSize.Medium,
                        isLoading = state.product.clubs.isMutating,
                    )
                }
            }
        }
    }
}

private fun clubImportStatusLabel(
    status: ReadingStatus,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (status) {
    ReadingStatus.Reading -> copy.text("bookStatusReading", language)
    ReadingStatus.Paused -> copy.text("bookStatusPaused", language)
    ReadingStatus.Completed -> copy.text("clubReadingFinished", language)
    ReadingStatus.Abandoned,
    ReadingStatus.Unknown -> copy.text("clubReadingUnavailable", language)
}

internal fun isClubSettingsSaveEnabled(
    canSettings: Boolean,
    isRestricted: Boolean,
    nameWasEdited: Boolean,
    name: String,
): Boolean = canSettings &&
    ((isRestricted && !nameWasEdited) || name.trim().isNotEmpty())

@Composable
private fun ClubSettingsSheet(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId] ?: return
    val club = snapshot.club
    val capabilities = clubCapabilities(snapshot)
    val draft = state.product.clubs.settingsDraft?.takeIf { it.clubId == clubId } ?: return
    val name = draft.name
    val nameWasEdited = draft.nameWasEdited
    val description = draft.description
    val descriptionWasEdited = draft.descriptionWasEdited
    val allowsReadingImport = draft.allowsReadingImport
    val readingMode = draft.readingMode
    val durationDays = draft.sharedReadingDurationDays
    val lateJoinPolicy = draft.lateJoinPolicy
    val staged = state.product.clubs.settingsImageReferences
    val imageWasEdited = staged.containsKey(clubId)
    val imageReference = if (imageWasEdited) staged[clubId] else club.visibleImage
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            bytes?.let { actions.selectClubSettingsImage(clubId, it) }
        }
    }
    ClubSheetColumn {
        Text(copy.text("clubSettingsTitle", language), style = BookclubThemeValues.type.headlineMedium)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            if (club.state != "open") {
                BookclubNotice(
                    copy.text(if (club.state == "closed") "clubClosedNotice" else "clubUnknownStateNotice", language),
                    false,
                )
            }
            ClubImagePicker(
                name.ifBlank { club.displayName(copy, language) },
                imageReference,
                state.product.clubs.imageErrors[clubId],
                copy,
                language,
                onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onRemove = { actions.removeClubSettingsImage(clubId) },
            )
            BookclubField(
                label = copy.text("clubSettingsNameLabel", language),
                placeholder = if (club.isRestricted && !nameWasEdited) {
                    copy.text("clubRestrictedFallback", language)
                } else copy.text("clubNamePlaceholder", language),
                value = name,
                modifier = Modifier.testTag("club.settings.name"),
                onValueChange = {
                    actions.updateClubSettingsDraft(
                        draft.copy(name = it, nameWasEdited = true),
                    )
                },
            )
            BookclubField(
                label = copy.text("clubSettingsDescriptionLabel", language),
                placeholder = if (club.isRestricted && !descriptionWasEdited) {
                    copy.text("clubRestrictedNotice", language)
                } else copy.text("clubSettingsDescriptionPlaceholder", language),
                value = description,
                onValueChange = {
                    actions.updateClubSettingsDraft(
                        draft.copy(description = it, descriptionWasEdited = true),
                    )
                },
                minLines = 4,
                maxLines = 6,
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        copy.text("clubRulesTitle", language),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.headlineSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                    BookclubIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = copy.text("clubRulesInfoTitle", language),
                        onClick = { actions.showSheet(ProductSheet.ClubRulesInfo) },
                        tint = BookclubThemeValues.colors.primary,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                    ClubPolicyPicker(
                        copy.text("sharedReadingModeLabel", language),
                        listOf(
                            "free_choice" to copy.text("sharedReadingModeFree", language),
                            "shared_reading" to copy.text("sharedReadingModeShared", language),
                        ),
                        readingMode,
                    ) {
                        actions.updateClubSettingsDraft(draft.copy(readingMode = it))
                    }
                    ClubRuleVisibility(visible = readingMode == "shared_reading") {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                            SharedReadingDurationControl(
                                value = durationDays,
                                copy = copy,
                                language = language,
                                onValueChange = {
                                    actions.updateClubSettingsDraft(
                                        draft.copy(sharedReadingDurationDays = it),
                                    )
                                },
                            )
                            ClubPolicyPicker(
                                copy.text("sharedReadingLateJoinLabel", language),
                                listOf(
                                    "wait_for_next" to copy.text("sharedReadingLateJoinNext", language),
                                    "join_current" to copy.text("sharedReadingLateJoinCurrent", language),
                                ),
                                lateJoinPolicy,
                            ) {
                                actions.updateClubSettingsDraft(draft.copy(lateJoinPolicy = it))
                            }
                        }
                    }
                    ClubPolicyPicker(
                        copy.text("clubRuleImportLabel", language),
                        listOf(
                            "yes" to copy.text("clubRuleImportAllowed", language),
                            "no" to copy.text("clubRuleImportNotAllowed", language),
                        ),
                        if (allowsReadingImport) "yes" else "no",
                    ) {
                        actions.updateClubSettingsDraft(
                            draft.copy(allowsReadingImport = it == "yes"),
                        )
                    }
                }
            }
            if (capabilities.canManageInvitations) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                        .testTag("club.settings.invitations")
                        .clickable(role = Role.Button) {
                            actions.dismissSheetKeepingSettingsDraft()
                            actions.openDetail(AppRoute.ClubInvitations(club.id))
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Icon(
                        Icons.Outlined.Email,
                        contentDescription = null,
                        tint = BookclubThemeValues.colors.primary,
                        modifier = Modifier.size(BookclubIconSize.medium),
                    )
                    Text(
                        copy.text("clubInvitationsAction", language),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.headlineSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = BookclubThemeValues.colors.onSurfaceVariant,
                        modifier = Modifier.size(BookclubIconSize.small),
                    )
                }
            }
            ClubMutationNotice(state, copy)
            BookclubButton(
                copy.text("clubSettingsSave", language),
                onClick = {
                    actions.updateClubSettings(
                        clubId,
                        name.trim().takeIf { !club.isRestricted || nameWasEdited },
                        description.trim().ifBlank { null },
                        imageReference,
                        allowsReadingImport,
                        readingMode,
                        durationDays,
                        lateJoinPolicy,
                        !club.isRestricted || nameWasEdited,
                        !club.isRestricted || descriptionWasEdited,
                        imageWasEdited,
                    )
                },
                enabled = isClubSettingsSaveEnabled(
                    canSettings = capabilities.canSettings,
                    isRestricted = club.isRestricted,
                    nameWasEdited = nameWasEdited,
                    name = name,
                ),
                isLoading = state.product.clubs.isMutating,
            )
            if (capabilities.canDelete) {
                BookclubButton(
                    copy.text("clubDeleteAction", language),
                    onClick = { actions.showSheet(ProductSheet.ClubDelete(clubId)) },
                    variant = BookclubButtonVariant.Danger,
                    size = BookclubButtonSize.Medium,
                )
            }
        }
        CancelSheet(language, copy, actions)
    }
}

@Composable
fun ClubConfirmationDialog(
    sheet: ProductSheet,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    when (sheet) {
        is ProductSheet.ClubDelete -> ClubDeleteDialog(sheet, state, copy, actions)
        is ProductSheet.ClubMemberConfirm -> ClubMemberConfirmDialog(sheet, state, copy, actions)
        is ProductSheet.InvitationRevoke -> InvitationRevokeDialog(sheet, state, copy, actions)
        else -> Unit
    }
}

@Composable
private fun ClubDialogAction(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    destructive: Boolean = false,
) {
    val foreground = if (destructive) {
        BookclubThemeValues.colors.error
    } else {
        BookclubThemeValues.colors.primary
    }
    BookclubTextButton(
        label = label,
        onClick = onClick,
        enabled = enabled,
        isLoading = isLoading,
        color = foreground,
    )
}

@Composable
private fun ClubDeleteDialog(
    sheet: ProductSheet.ClubDelete,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val canDelete = snapshot?.let(::clubCapabilities)?.canDelete == true
    val isMutating = state.product.clubs.isMutating
    AlertDialog(
        onDismissRequest = { if (!isMutating) actions.dismissSheet() },
        title = { Text(copy.text("clubDeleteTitle", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(snapshot?.club?.displayName(copy, language).orEmpty(), style = BookclubThemeValues.type.bodyLarge)
                Text(
                    copy.text("clubDeleteBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                if (!canDelete) BookclubNotice(copy.text("clubDeleteUnavailable", language), true)
                ClubMutationNotice(state, copy)
            }
        },
        confirmButton = {
            ClubDialogAction(
                label = copy.text("clubDeleteAction", language),
                onClick = { actions.deleteClub(sheet.clubId) },
                enabled = canDelete,
                isLoading = isMutating,
                destructive = true,
            )
        },
        dismissButton = {
            ClubDialogAction(
                copy.text("cancelAction", language),
                actions.dismissSheet,
                enabled = !isMutating,
            )
        },
    )
}

@Composable
private fun ClubBookPickerSheet(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val canAdd = snapshot?.let(::clubCapabilities)?.canAddBook == true
    val canAddPastRead = snapshot?.let(::clubCapabilities)?.canAddPastRead == true
    val isFull = snapshot?.bookPolicy?.isAtCapacity == true
    // Every Add Book entry point starts in Para ler; capacity does not apply to Lidos.
    var addingPastRead by remember(clubId) { mutableStateOf(false) }
    // Past reads pick the book first; the member/date setup opens only after a selection.
    var setupItem by remember(clubId) { mutableStateOf<SearchBook?>(null) }
    val clubs = state.product.clubs
    // Hoisted above the details early return so closing details lands on the same result.
    val pickerScroll = rememberScrollState()
    var detailItem by remember(clubId) { mutableStateOf<SearchBook?>(null) }
    detailItem?.let { picked ->
        ClubBookDetailsPane(picked, state, copy, actions) { detailItem = null }
        return
    }
    setupItem?.let { picked ->
        ClubPastReadSetupPane(clubId, picked, snapshot, state, copy, actions) { setupItem = null }
        return
    }
    ClubSheetColumn(scrollState = pickerScroll) {
        Text(
            copy.text(if (addingPastRead) "clubAddPastReadTitle" else "clubAddBookTitle", language),
            style = BookclubThemeValues.type.headlineMedium,
        )
        if (canAddPastRead) {
            ClubBookCollectionTabs(
                selected = if (addingPastRead) {
                    ClubBookCollectionTab.PastRead
                } else {
                    ClubBookCollectionTab.ToRead
                },
                copy = copy,
                language = language,
                enabled = clubs.bookPickerAddingId == null,
                onSelect = { addingPastRead = it == ClubBookCollectionTab.PastRead },
            )
        }
        // Capacity applies only to future books. Lidos stays available without the promo.
        if (isFull && !addingPastRead) {
            ClubBookLimitExplanation(language, copy)
        }
        if (!addingPastRead && isFull) {
            BookclubNotice(
                clubs.bookPickerError ?: copy.text("clubBookFull", language),
                true,
            )
        } else if (addingPastRead || canAdd) {
            BookclubSearchField(
                placeholder = copy.text(if (addingPastRead) "clubAddPastReadTitle" else "clubBookSearchPlaceholder", language),
                value = clubs.bookPickerTerm,
                onValueChange = actions.updateClubBookSearchTerm,
                clearLabel = copy.text("searchClear", language),
                onSubmit = actions.submitClubBookSearch,
            )
            clubs.bookPickerError?.let { BookclubNotice(it, true) }
            when {
                clubs.bookPickerError != null && clubs.bookPickerResults.isEmpty() && !clubs.bookPickerIsSearching -> Unit
                clubs.bookPickerIsSearching && clubs.bookPickerResults.isEmpty() -> BookclubSearchLoadingRows(copy.text("clubLoading", language), showsDetails = false)
                clubs.bookPickerResults.isEmpty() && !clubs.bookPickerHasSearched -> BookclubEmptyState(
                    // intentionally no CTA: the search field above is the resolving action.
                    title = copy.text("clubBooksTitle", language),
                    body = copy.text("clubBookSearchEmpty", language),
                    icon = Icons.Outlined.AutoStories,
                    accent = BookclubThemeValues.accents.amber,
                )
                clubs.bookPickerResults.isEmpty() -> Text(
                    copy.text("clubBookSearchNoResults", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    clubs.bookPickerResults.forEach { item ->
                        ClubBookSearchRow(
                            item,
                            snapshot,
                            true,
                            addingPastRead,
                            state,
                            copy,
                            language,
                            actions,
                            clubId,
                            onDetails = { detailItem = item },
                            onSelectPastRead = { setupItem = item },
                        )
                    }
                }
            }
        } else {
            BookclubNotice(copy.text("clubClosedNotice", language), false)
        }
        CancelSheet(language, copy, actions)
    }
}

@Composable
private fun ClubPastReadSetupPane(
    clubId: String,
    item: SearchBook,
    snapshot: ClubSnapshot?,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    onCancel: () -> Unit,
) {
    val language = state.language
    val clubs = state.product.clubs
    var memberCompletionSelection by remember(clubId, item.id) { mutableStateOf("all_read") }
    var notReadMembershipIds by remember(clubId, item.id) { mutableStateOf<Set<String>>(emptySet()) }
    // Starts on today; null is the explicit "club reading date unknown" choice. A known date is
    // calendar components, never an instant.
    var readOn by remember(clubId, item.id) { mutableStateOf<PartialDate?>(PartialDate.today()) }
    val isSubmitting = clubs.bookPickerAddingId != null
    // Back returns to the results (like Cancel) instead of dismissing the whole picker sheet.
    BackHandler(enabled = !isSubmitting, onBack = onCancel)
    // A successful import returns to the picker (kept open for consecutive additions), like
    // dismissing the iOS setup sheet; a failure stays here with the error.
    var wasSubmitting by remember(clubId, item.id) { mutableStateOf(false) }
    LaunchedEffect(isSubmitting, clubs.bookPickerError) {
        if (wasSubmitting && !isSubmitting && clubs.bookPickerError == null) onCancel()
        wasSubmitting = isSubmitting
    }
    ClubSheetColumn {
        Text(copy.text("clubAddPastReadTitle", language), style = BookclubThemeValues.type.headlineMedium)
        Text(item.title, style = BookclubThemeValues.type.headlineLarge)
        Text(
            item.authorLine,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        clubs.bookPickerError?.let { BookclubNotice(it, true) }
        if (snapshot != null) {
                Text(
                    copy.text("clubPastReadMemberCompletionLabel", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubChip(
                        label = copy.text("clubPastReadAllRead", language),
                        selected = memberCompletionSelection == "all_read",
                        onClick = {
                            memberCompletionSelection = "all_read"
                            notReadMembershipIds = emptySet()
                        },
                    )
                    BookclubChip(
                        label = copy.text("clubPastReadSomeNotRead", language),
                        selected = memberCompletionSelection == "some_not_read",
                        onClick = { memberCompletionSelection = "some_not_read" },
                    )
                }
                if (memberCompletionSelection == "some_not_read") {
                    Text(
                        copy.text("clubPastReadMemberSelectionLabel", language),
                        style = BookclubThemeValues.type.labelBold,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        snapshot.memberships
                            .filter { it.state == "active" }
                            .forEach { membership ->
                                val memberId = membership.id
                                BookclubChip(
                                    label = membership.user?.displayName(copy, language)
                                        ?: copy.text("clubMemberFallback", language),
                                    selected = memberId in notReadMembershipIds,
                                    onClick = {
                                        val wasSelected = memberId in notReadMembershipIds
                                        notReadMembershipIds = if (wasSelected) {
                                            notReadMembershipIds - memberId
                                        } else {
                                            notReadMembershipIds + memberId
                                        }
                                    },
                                )
                            }
                    }
                    if (notReadMembershipIds.isEmpty()) {
                        BookclubNotice(copy.text("clubRuleImportNotAllowedInfoExplanation", language), true)
                    }
                }
                BookclubPartialDatePicker(
                    title = copy.text("clubPastReadDateLabel", language),
                    unknownLabel = copy.text("clubPastReadDateUnknown", language),
                    copy = copy,
                    language = language,
                    identifier = "club.past-read.date",
                    unknownIdentifier = "club.past-read.date-unknown",
                    value = readOn,
                    onValueChange = { readOn = it },
                    enabled = clubs.bookPickerAddingId == null,
                )
            }
            BookclubButton(
                copy.text("clubPastReadSave", language),
                onClick = {
                    actions.addPastReadClubBookWithDraft(
                        clubId,
                        item.id,
                        PastReadImportDraft(
                            memberCompletionSelection = memberCompletionSelection,
                            notReadMembershipIds = notReadMembershipIds.toList(),
                            readOn = readOn,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("club.past-read.save"),
                isLoading = isSubmitting,
                enabled = !isSubmitting &&
                    !(memberCompletionSelection == "some_not_read" && notReadMembershipIds.isEmpty()),
            )
        ClubDialogAction(copy.text("cancelAction", language), onCancel, enabled = !isSubmitting)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClubBookSearchRow(
    item: SearchBook,
    snapshot: ClubSnapshot?,
    canAdd: Boolean,
    addingPastRead: Boolean,
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    clubId: String,
    onDetails: () -> Unit,
    onSelectPastRead: () -> Unit,
) {
    val existing = snapshot?.books?.any {
        it.book.source == item.source &&
            (it.book.id == item.bookId ||
                (!item.externalId.isNullOrBlank() && item.externalId == it.book.externalId))
    } == true
    val adding = state.product.clubs.bookPickerAddingId == item.id
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            BookclubCover(item.title, item.normalizedCoverUrl, width = BookclubCoverMetric.mediumWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(item.title, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    item.authorLine,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = 2,
                )
                item.communityRating?.let { BookclubCommunityRating(it, copy, language, inline = true) }
                // Details on the left, status/Add on the right; FlowRow wraps Add under Details at large font scales.
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.Center,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                Text(
                    copy.text("clubBookDetailsAction", language),
                    modifier = Modifier
                        .defaultMinSize(minWidth = BookclubSpace.minimumTouchTarget, minHeight = BookclubSpace.minimumTouchTarget)
                        .bookclubPress(role = Role.Button, onClick = onDetails)
                        .wrapContentHeight(Alignment.CenterVertically)
                        .testTag("club.book-picker.details.${item.id}"),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurface,
                )
                when {
                    existing -> Row(
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(BookclubIconSize.small),
                            tint = BookclubThemeValues.colors.primary,
                        )
                        Text(
                            copy.text("clubBookAlreadyAdded", language),
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.primary,
                        )
                    }
                    adding -> CircularProgressIndicator(
                        Modifier.padding(top = BookclubSpace.s1).size(BookclubIconSize.extraLarge),
                        color = BookclubThemeValues.colors.primary,
                    )
                    !item.isAddable -> Text(
                        copy.text("clubBookNotAddable", language),
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    else -> BookclubButton(
                        copy.text(if (addingPastRead) "clubAddToClubAction" else "clubAddBookAction", language),
                        onClick = {
                            if (addingPastRead) onSelectPastRead() else actions.addClubBook(clubId, item.id)
                        },
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        variant = BookclubButtonVariant.Tonal,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                        enabled = (addingPastRead || canAdd) &&
                            state.product.clubs.bookPickerAddingId == null,
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun ClubInviteSheet(clubId: String, state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val club = snapshot?.club
    val issued = state.product.clubs.issuedInvitations[clubId]
    val canIssue = snapshot?.let(::clubCapabilities)?.canInvite == true
    val context = LocalContext.current
    ClubSheetColumn {
        if (!canIssue) {
            BookclubNotice(copy.text("clubClosedNotice", language), false)
        }
        Text(copy.text("clubInviteTitle", language), style = BookclubThemeValues.type.headlineLarge)
        Text(
            copy.text("clubInviteSubtitle", language),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (canIssue && issued == null) {
            BookclubCard(
                contentPadding = BookclubSpace.cardPaddingLg,
                contentSpacing = BookclubSpace.stackMd,
            ) {
                Text(copy.text("clubInviteReady", language), style = BookclubThemeValues.type.headlineSmall)
                BookclubButton(
                    copy.text("clubInviteCreate", language),
                    onClick = { actions.issueInvitation(clubId) },
                    size = BookclubButtonSize.Medium,
                    isLoading = state.product.clubs.isMutating,
                )
            }
        } else if (canIssue && issued != null) {
            val shareValue = issued.shareUrl.takeIf(String::isNotBlank) ?: issued.token
            val hasShareUrl = issued.shareUrl.isNotBlank()
            BookclubCard(
                contentPadding = BookclubSpace.cardPaddingLg,
                contentSpacing = BookclubSpace.stackMd,
            ) {
                Text(copy.text("clubInviteReady", language), style = BookclubThemeValues.type.headlineSmall)
                InviteValue(
                    copy.text(if (hasShareUrl) "clubInviteLinkLabel" else "clubInviteTokenLabel", language),
                    shareValue,
                    copy.text(if (hasShareUrl) "clubInviteLinkBody" else "clubInviteTokenBody", language),
                )
                BookclubButton(
                    copy.text("clubInviteShare", language),
                    onClick = {
                        val displayName = club?.displayName(copy, language).orEmpty()
                        val message = "${copy.text("clubInviteShareMessage", language, parameters = mapOf("clubName" to displayName))}\n$shareValue"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, copy.text("clubInviteShareSubject", language, parameters = mapOf("clubName" to displayName)))
                            putExtra(Intent.EXTRA_TEXT, message)
                        }
                        context.startActivity(Intent.createChooser(intent, copy.text("clubInviteShare", language)))
                    },
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                    leadingIcon = Icons.Outlined.Share,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("cancelAction", language),
            onClick = actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
            size = BookclubButtonSize.Medium,
            enabled = !state.product.clubs.isMutating,
        )
    }
}

@Composable
private fun InviteValue(title: String, value: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Text(title, style = BookclubThemeValues.type.labelBold)
        Text(
            value,
            modifier = Modifier.clearAndSetSemantics { contentDescription = title },
            style = BookclubThemeValues.type.labelSmall,
        )
        Text(body, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
}

@Composable
private fun ClubMemberActionsSheet(
    sheet: ProductSheet.ClubMemberActions,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val membership = snapshot.memberships.firstOrNull { it.id == sheet.membershipId } ?: return
    val name = membership.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val isClubWritable = clubCapabilities(snapshot).canManageMembers
    val viewerUserId = (state.session as? com.bookclub.app.app.SessionState.Authenticated)?.user?.id
    val canReport = membership.id != snapshot.club.viewerMembership?.id &&
        (viewerUserId == null || membership.user?.id != viewerUserId)
    val memberActions = listOf("promote", "demote", "unblock", "block", "remove").filter {
        isClubWritable && it in membership.availableActions.orEmpty()
    }
    val pressInteractionSource = remember { MutableInteractionSource() }
    ClubSheetColumn(showOverscroll = false) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text("clubMemberActions", language), style = BookclubThemeValues.type.headlineMedium)
            Text(
                name,
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (membership.user?.isRestricted == true) {
                BookclubNotice(copy.text("clubMemberRestrictedNotice", language), false)
            }
            if (!isClubWritable) {
                BookclubNotice(copy.text("clubClosedNotice", language), false)
            }
            ClubMutationNotice(state, copy)
            if (memberActions.isNotEmpty()) {
                BookclubCard(
                    contentPadding = BookclubSpace.zero,
                    contentSpacing = BookclubSpace.zero,
                    pressInteractionSource = pressInteractionSource,
                ) {
                    memberActions.forEachIndexed { index, action ->
                        ClubMemberActionRow(
                            action = action,
                            language = language,
                            copy = copy,
                            enabled = !state.product.clubs.isMutating,
                            pressInteractionSource = pressInteractionSource,
                        ) {
                            if (action == "block" || action == "remove") {
                                actions.showSheet(ProductSheet.ClubMemberConfirm(sheet.clubId, sheet.membershipId, action))
                            } else {
                                val mutation = when (action) {
                                    "promote" -> MembershipMutation.Promote
                                    "demote" -> MembershipMutation.Demote
                                    else -> MembershipMutation.Unblock
                                }
                                actions.changeMembership(sheet.clubId, sheet.membershipId, mutation)
                            }
                        }
                        if (index != memberActions.lastIndex) BookclubDivider()
                    }
                }
            }
            if (canReport) {
                BookclubButton(
                    copy.text("safetyReportProfileAction", language),
                    onClick = {
                        actions.reportSafetyConcern(
                            SafetyReportTarget.MemberProfile(sheet.clubId, sheet.membershipId)
                        )
                    },
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                )
            }
            BookclubButton(
                copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
            )
        }
    }
}

@Composable
private fun ClubMemberActionRow(
    action: String,
    language: ProductLanguage,
    copy: ProductCopy,
    enabled: Boolean,
    pressInteractionSource: MutableInteractionSource,
    onClick: () -> Unit,
) {
    val titleKey = when (action) {
        "promote" -> "clubPromoteMember"
        "demote" -> "clubDemoteMember"
        "unblock" -> "clubUnblockMember"
        "block" -> "clubBlockMember"
        else -> "clubRemoveMember"
    }
    val icon = when (action) {
        "promote" -> Icons.Outlined.ArrowCircleUp
        "demote" -> Icons.Outlined.ArrowCircleDown
        "unblock" -> Icons.Outlined.LockOpen
        "block" -> Icons.Outlined.Block
        else -> Icons.Outlined.PersonRemove
    }
    val tint = when (action) {
        "promote", "unblock" -> BookclubThemeValues.colors.primary
        "block" -> BookclubThemeValues.colors.error
        "remove" -> BookclubThemeValues.colors.onErrorContainer
        else -> BookclubThemeValues.colors.onSurfaceVariant
    }
    Row(
        modifier = Modifier.fillMaxWidth()
            .bookclubPress(
                enabled = enabled,
                role = Role.Button,
                interactionSource = pressInteractionSource,
                showIndication = false,
                onClick = onClick,
            )
            .heightIn(min = BookclubSpace.controlHeight)
            .background(
                if (action == "remove") BookclubThemeValues.colors.errorContainer
                else androidx.compose.ui.graphics.Color.Transparent,
            )
            .padding(horizontal = BookclubSpace.cardPaddingLg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        Box(Modifier.size(BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint)
        }
        Text(
            copy.text(titleKey, language),
            modifier = Modifier.weight(1f),
            style = BookclubThemeValues.type.bodyMedium,
            color = when (action) {
                "block" -> BookclubThemeValues.colors.error
                "remove" -> BookclubThemeValues.colors.onErrorContainer
                else -> BookclubThemeValues.colors.onSurface
            }
        )
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.small),
            tint = BookclubThemeValues.colors.outline,
        )
    }
}

@Composable
private fun ClubMemberConfirmDialog(
    sheet: ProductSheet.ClubMemberConfirm,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val blocking = sheet.action == "block"
    val membership = state.product.clubs.snapshots[sheet.clubId]
        ?.memberships?.firstOrNull { it.id == sheet.membershipId }
    val memberName = membership?.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val isMutating = state.product.clubs.isMutating
    AlertDialog(
        onDismissRequest = { if (!isMutating) actions.dismissSheet() },
        title = {
            Text(copy.text(if (blocking) "clubBlockMemberTitle" else "clubRemoveMemberTitle", language))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(memberName, style = BookclubThemeValues.type.bodyLarge)
                Text(
                    copy.text(if (blocking) "clubBlockMemberBody" else "clubRemoveMemberBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                ClubMutationNotice(state, copy)
            }
        },
        confirmButton = {
            ClubDialogAction(
                label = copy.text(if (blocking) "clubBlockMember" else "clubRemoveMember", language),
                onClick = {
                    if (blocking) actions.changeMembership(sheet.clubId, sheet.membershipId, MembershipMutation.Block)
                    else actions.removeMembership(sheet.clubId, sheet.membershipId)
                },
                isLoading = isMutating,
                destructive = true,
            )
        },
        dismissButton = {
            ClubDialogAction(
                copy.text("cancelAction", language),
                actions.dismissSheet,
                enabled = !isMutating,
            )
        },
    )
}

@Composable
private fun ClubLifecycleSheet(
    sheet: ProductSheet.ClubLifecycle,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val isReopen = sheet.action == "reopen"
    val isClose = sheet.action == "close"
    if (!isReopen && !isClose) return
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val club = snapshot?.club ?: state.product.library.clubs.firstOrNull { it.id == sheet.clubId } ?: return
    val canConfirm = if (isReopen) {
        canReopenClub(club) && (snapshot == null || clubCapabilities(snapshot).canReopen)
    } else {
        snapshot?.let(::clubCapabilities)?.canClose == true
    }
    ClubSheetColumn {
        Text(
            copy.text(
                if (isReopen) "clubReopenTitle" else "clubCloseTitle",
                language,
                parameters = mapOf("name" to club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text(
                if (isReopen) "clubReopenBody" else "clubCloseBody",
                language,
                parameters = mapOf("name" to club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text(if (isReopen) "clubReopenAction" else "clubCloseAction", language),
            onClick = { actions.closeOrReopenClub(sheet.clubId, isReopen) },
            variant = if (isReopen) BookclubButtonVariant.Solid else BookclubButtonVariant.Danger,
            enabled = canConfirm,
            isLoading = state.product.clubs.isMutating,
            leadingIcon = if (isReopen) Icons.Outlined.LockOpen else null,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun ClubLeaveSheet(clubId: String, state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId] ?: return
    val canLeave = clubCapabilities(snapshot).canLeave && snapshot.club.viewerMembership?.role != "owner"
    ClubSheetColumn {
        Text(
            copy.text("clubLeaveTitle", language, parameters = mapOf("name" to snapshot.club.displayName(copy, language))),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text("clubLeaveBody", language, parameters = mapOf("name" to snapshot.club.displayName(copy, language))),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            (1..5).forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = BookclubThemeValues.colors.primary)
                    Text(
                        copy.text(
                            "clubLeaveFacts",
                            language,
                            variant = variant,
                            parameters = mapOf("name" to snapshot.club.displayName(copy, language)),
                        ),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubLeaveAction", language),
            onClick = { actions.leaveClub(clubId) },
            variant = BookclubButtonVariant.Danger,
            enabled = canLeave,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun ClubBookManagementSheet(
    sheet: ProductSheet.ClubBookManagement,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val book = snapshot.books.firstOrNull { it.id == sheet.clubBookId } ?: return
    val variant = when (sheet.intent) { "archive" -> 1; "delete" -> 2; "unarchive" -> 3; else -> 1 }
    val isInUse = state.product.clubs.mutationErrorCode == "CLUB_BOOK_IN_USE"
    val isPastReadDelete = sheet.intent == "delete" && book.state == "past_read"
    ClubSheetColumn {
        Text(
            if (isPastReadDelete) {
                copy.text("clubPastReadDeleteTitle", language, parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)))
            } else if (sheet.intent == "finish") {
                copy.text("clubBookFinishConfirm", language)
            } else if (sheet.intent == "grace") {
                copy.text("clubBookGraceAction", language)
            } else if (isInUse) {
                copy.text("clubBookInUseTitle", language, parameters = mapOf("bookTitle" to book.book.title))
            } else copy.text(
                    "clubBookManagementTitle",
                    language,
                    variant = variant,
                    parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
                ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            if (isPastReadDelete) {
                copy.text("clubPastReadDeleteBody", language, parameters = mapOf("clubName" to snapshot.club.displayName(copy, language)))
            } else if (sheet.intent == "finish") {
                copy.text("clubBookFinishBody", language)
            } else if (sheet.intent == "grace") {
                copy.text("clubBookGraceBody", language)
            } else if (isInUse) copy.text("clubBookInUseBody", language) else copy.text(
                "clubBookManagementBody",
                language,
                variant = variant,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (sheet.intent == "archive") {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                (1..2).forEach { fact ->
                    Text(
                        copy.text("clubBookManagementFacts", language, variant = fact, parameters = mapOf("clubName" to snapshot.club.displayName(copy, language))),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        } else if (sheet.intent == "delete" && !isPastReadDelete) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                (3..4).forEach { fact ->
                    Text(
                        copy.text("clubBookManagementFacts", language, variant = fact, parameters = mapOf("clubName" to snapshot.club.displayName(copy, language))),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        }
        snapshot.bookPolicy?.let { policy ->
            if (policy.availableClubBooks != null && policy.maxAvailableClubBooks != null) {
                Text(
                    copy.text(
                        "clubBookCapacity",
                        language,
                        parameters = mapOf(
                            "available" to policy.availableClubBooks.toString(),
                            "maximum" to policy.maxAvailableClubBooks.toString(),
                        ),
                    ),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        if (!isInUse) ClubMutationNotice(state, copy)
        if (isInUse) {
            BookclubButton(
                copy.text("clubBookArchiveAlternative", language),
                onClick = {
                    actions.showSheet(ProductSheet.ClubBookManagement(sheet.clubId, sheet.clubBookId, "archive"))
                },
            )
        } else {
            BookclubButton(
                copy.text(
                    when (sheet.intent) {
                        "archive" -> "clubBookArchiveConfirm"
                        "delete" -> "clubBookDeleteConfirm"
                        "finish" -> "clubBookFinishConfirm"
                        "grace" -> "clubBookGraceAction"
                        else -> "clubBookUnarchiveAction"
                    },
                    language,
                ),
                onClick = {
                    when (sheet.intent) {
                        "archive" -> actions.mutateClubBook(sheet.clubId, sheet.clubBookId, ClubBookMutation.Archive)
                        "unarchive" -> actions.mutateClubBook(sheet.clubId, sheet.clubBookId, ClubBookMutation.Unarchive)
                        "finish" -> actions.finishClubBook(sheet.clubId, sheet.clubBookId)
                        "grace" -> actions.extendClubBookGrace(sheet.clubId, sheet.clubBookId)
                        "delete" -> actions.deleteClubBook(sheet.clubId, sheet.clubBookId)
                    }
                },
                variant = if (sheet.intent == "delete") BookclubButtonVariant.Danger else BookclubButtonVariant.Solid,
                isLoading = state.product.clubs.isMutating,
            )
        }
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun ClubReadingWithdrawalSheet(
    sheet: ProductSheet.ClubReadingWithdrawal,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val reading = snapshot.readings.firstOrNull { it.id == sheet.readingId } ?: return
    val book = snapshot.books.firstOrNull { it.id == reading.clubBookId } ?: return
    ClubSheetColumn {
        Text(
            copy.text(
                "clubRemoveReadingTitle",
                language,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text(
                "clubRemoveReadingBody",
                language,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            (1..2).forEach { variant ->
                Text(
                    copy.text(
                        "clubRemoveReadingFacts",
                        language,
                        variant = variant,
                        parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
                    ),
                    style = BookclubThemeValues.type.bodyMedium,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubRemoveReadingConfirm", language),
            onClick = { actions.withdrawClubReading(sheet.clubId, sheet.readingId) },
            variant = BookclubButtonVariant.Danger,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun InvitationRevokeDialog(
    sheet: ProductSheet.InvitationRevoke,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val invitation = state.product.clubs.invitationRows[sheet.clubId]
        ?.firstOrNull { it.id == sheet.invitationId } ?: return
    val isMutating = state.product.clubs.isMutating
    AlertDialog(
        onDismissRequest = { if (!isMutating) actions.dismissSheet() },
        title = {
            Text(
                copy.text(
                    "clubInvitationRevokeTitle",
                    language,
                    parameters = mapOf("createdDate" to localizedDate(invitation.createdAt, language, copy)),
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    copy.text("clubInvitationRevokeBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                ClubMutationNotice(state, copy)
            }
        },
        confirmButton = {
            ClubDialogAction(
                label = copy.text("clubInvitationRevokeConfirm", language),
                onClick = { actions.revokeInvitation(sheet.clubId, sheet.invitationId) },
                enabled = invitation.isOpen,
                isLoading = isMutating,
                destructive = true,
            )
        },
        dismissButton = {
            ClubDialogAction(
                label = copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                enabled = !isMutating,
            )
        },
    )
}

@Composable
private fun TransferConfirmationSheet(
    sheet: ProductSheet.TransferConfirmation,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val candidate = snapshot.memberships.firstOrNull { it.id == sheet.candidateMembershipId } ?: return
    val name = candidate.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val preview = state.product.clubs.transferPreviews[sheet.clubId]
    ClubSheetColumn {
        Text(
            copy.text(
                "clubTransferConfirmationTitle",
                language,
                parameters = mapOf("candidateName" to name, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.headlineLarge,
        )
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            (1..4).forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = BookclubThemeValues.colors.primary)
                    Text(
                        copy.text(
                            "clubTransferConfirmationConsequences",
                            language,
                            variant = variant,
                            parameters = mapOf("candidateName" to name, "clubName" to snapshot.club.displayName(copy, language)),
                        ),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
            preview?.policy?.let { policy ->
                Text(
                    copy.text(
                        "clubTransferPolicy",
                        language,
                        parameters = mapOf(
                            "current" to policy.openOwnedClubs.toString(),
                            "after" to policy.openOwnedClubsAfterTransfer.toString(),
                            "max" to policy.maxOpenOwnedClubs.toString(),
                        ),
                    ),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubTransferConfirm", language),
            onClick = { actions.transferOwnership(sheet.clubId, sheet.candidateMembershipId) },
            variant = BookclubButtonVariant.Danger,
            enabled = preview?.eligible == true,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun ClubMutationNotice(state: BookclubUiState, copy: ProductCopy) {
    state.product.clubs.mutationMessage?.let { BookclubNotice(it, state.product.clubs.mutationFailed) }
}

@Composable
private fun CancelSheet(
    language: ProductLanguage,
    copy: ProductCopy,
    actions: BookclubActions,
    enabled: Boolean = true,
) {
    BookclubButton(
        copy.text("cancelAction", language),
        actions.dismissSheet,
        variant = BookclubButtonVariant.Text,
        size = BookclubButtonSize.Medium,
        enabled = enabled,
    )
}

@Composable
private fun ClubSheetColumn(
    showOverscroll: Boolean = true,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollModifier = if (showOverscroll) {
        Modifier.verticalScroll(scrollState)
    } else {
        Modifier.verticalScroll(scrollState, overscrollEffect = null)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(scrollModifier)
            .imePadding()
            .padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        content()
        Spacer(Modifier.height(BookclubSpace.s2))
    }
}

/** Read-only details for a book in the club picker; adding stays on the picker card. */
@Composable
private fun ClubBookDetailsPane(
    item: SearchBook,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    onBack: () -> Unit,
) {
    // Back returns to the result list instead of dismissing the whole picker sheet.
    BackHandler(onBack = onBack)
    ClubSheetColumn {
        BookDetailsBody(item, state, copy, actions, readOnly = true, onBack = onBack)
    }
}
