package com.bookclub.app.ui

import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubStatStrip
import com.bookclub.app.ui.components.BookclubStatTileSpec
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.snap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import com.bookclub.app.R
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.InvitationTokenPolicy
import com.bookclub.app.app.PastReadReviewsLoadState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.isClubLimitReachedForFreeTier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.ClubInvitation
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.ClubSummary
import com.bookclub.app.core.product.ClubUser
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.PastReadReview
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SharedClubBookEntry
import com.bookclub.app.core.product.SharedReadingPoll
import com.bookclub.app.core.product.SharedReadingRound
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.core.product.UserBookAnnotationVisibility
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubClubMark
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubCoverPlaceholder
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubFlameMark
import com.bookclub.app.ui.components.BookclubFloatingActionButton
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.core.product.AnnotationKind
import com.bookclub.app.ui.theme.BookclubBookDeck
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubReviewMetric
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubSelectedBook
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal fun Club.displayName(copy: ProductCopy, language: ProductLanguage): String =
    visibleName ?: copy.text("clubRestrictedFallback", language)

internal fun clubNoBookCopyKey(bookCount: Int): String =
    if (bookCount == 0) "clubNoBooksYet" else "clubNoBookYet"

internal fun hasPendingPastReadReview(reviews: List<PastReadReview>): Boolean =
    reviews.any(PastReadReview::pendingReview)

internal fun isPastReadReviewsLoading(state: PastReadReviewsLoadState): Boolean =
    state == PastReadReviewsLoadState.Loading || state == PastReadReviewsLoadState.Refreshing

/** The Clubs-tab create and enter actions are gated from the complete list already loaded for the reader. */
internal fun isClubCreationBlockedByFreeLimit(clubCount: Int): Boolean =
    isClubLimitReachedForFreeTier(clubCount)

internal fun ClubUser.displayName(copy: ProductCopy, language: ProductLanguage): String =
    visibleName ?: copy.text(
        if (isRestricted) "clubMemberRestrictedFallback" else "clubMemberFallback",
        language,
    )

@Composable
fun ClubsScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val library = state.product.library
    val clubsState = state.product.clubs
    Box(Modifier.fillMaxSize()) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
        ) {
            Text(copy.text("clubsTitle", language), style = BookclubThemeValues.type.headlineLarge)
            clubsState.mutationMessage?.takeIf { !clubsState.mutationFailed }?.let { BookclubNotice(it, false) }
            when {
                library.clubs.isEmpty() && library.isInitialLoad ->
                    ClubsLoadingState(copy.text("clubsLoading", language))
                library.clubs.isEmpty() && clubsState.listError != null -> BookclubEmptyState(
                    title = copy.text("clubsLoadFailed", language),
                    body = copy.text("clubLoadFailed", language),
                    icon = Icons.Outlined.Groups,
                    accent = BookclubThemeValues.accents.sunset,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadProduct(true) },
                )
                library.clubs.isEmpty() -> BookclubEmptyState(
                    title = copy.text("noClubsTitle", language),
                    body = copy.text("noClubsBody", language),
                    icon = Icons.Outlined.Groups,
                    accent = BookclubThemeValues.accents.lagoon,
                    action = copy.text("clubsCreateAction", language),
                    onAction = { actions.openDetail(AppRoute.CreateClub) },
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    library.clubs.forEach { club ->
                        val joinAnimationToken = clubsState.acceptedFeedbackToken
                            .takeIf { it > 0L && clubsState.acceptedFeedbackClubId == club.id }
                        ClubListRow(
                            club,
                            clubsState.summaries[club.id],
                            clubsState.snapshots[club.id],
                            copy,
                            language,
                            joinAnimationToken,
                            actions.clearAcceptedClubFeedback,
                        ) { actions.openDetail(AppRoute.Club(club.id)) }
                    }
                }
            }
            Spacer(Modifier.height(BookclubSpace.bottomContentInset))
        }
        ClubsFloatingActions(
            modifier = Modifier.align(Alignment.BottomEnd).padding(BookclubSpace.containerMargin),
            copy = copy,
            language = language,
            onEnterClub = {
                if (isClubLimitReachedForFreeTier(library.clubs.size)) {
                    actions.showSheet(ProductSheet.ClubLimit)
                } else {
                    actions.showSheet(ProductSheet.EnterClub)
                }
            },
            onCreateClub = {
                if (isClubCreationBlockedByFreeLimit(library.clubs.size)) {
                    actions.showSheet(ProductSheet.ClubLimit)
                } else {
                    actions.openDetail(AppRoute.CreateClub)
                }
            },
        )
    }
}

/**
 * The two ways into a club, read as one lockup on a single baseline: the tonal pill for a link
 * someone sent you, then the prominent create action. The pill carries the resting floating
 * elevation so it separates from the scrolling list the way the squircle does instead of looking
 * pasted on. Accessibility font scales stack them, because by then the label needs more width
 * than the row can spare.
 */
@Composable
private fun ClubsFloatingActions(
    modifier: Modifier,
    copy: ProductCopy,
    language: ProductLanguage,
    onEnterClub: () -> Unit,
    onCreateClub: () -> Unit,
) {
    val stacked = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val enterClub = @Composable {
        BookclubButton(
            label = copy.text("clubEnterAction", language),
            onClick = onEnterClub,
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium,
            fullWidth = false,
            leadingIcon = Icons.Outlined.Link,
            isElevated = true,
        )
    }
    val createClub = @Composable {
        BookclubFloatingActionButton(
            onClick = onCreateClub,
            modifier = Modifier.testTag("club.create.open"),
            size = BookclubSpace.floatingActionProminent,
            containerColor = BookclubThemeValues.colors.primary,
            contentColor = BookclubThemeValues.colors.onPrimary,
        ) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = copy.text("clubsCreateAccessibility", language),
                modifier = Modifier.size(BookclubIconSize.floatingAction),
            )
        }
    }
    if (stacked) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            enterClub()
            createClub()
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            enterClub()
            createClub()
        }
    }
}

@Composable
private fun ClubListRow(
    club: Club,
    summary: ClubSummary?,
    snapshot: ClubSnapshot?,
    copy: ProductCopy,
    language: ProductLanguage,
    joinAnimationToken: Long?,
    onJoinFeedbackConsumed: () -> Unit,
    onOpen: () -> Unit,
) {
    val animationsEnabled = shouldAnimateClubJoin()
    val joinScale = remember(joinAnimationToken, animationsEnabled) {
        Animatable(
            if (joinAnimationToken != null && animationsEnabled) {
                BookclubMotion.clubJoinInitialScale
            } else {
                1f
            },
        )
    }
    LaunchedEffect(joinAnimationToken, animationsEnabled) {
        if (joinAnimationToken == null) {
            joinScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (animationsEnabled) {
            joinScale.snapTo(BookclubMotion.clubJoinInitialScale)
            joinScale.animateTo(
                1f,
                tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing),
            )
        } else {
            joinScale.snapTo(1f)
        }
        onJoinFeedbackConsumed()
    }
    val viewerBook = if (summary != null) {
        summary.viewerReading
    } else {
        latestViewerReading(snapshot)?.let { reading ->
            snapshot?.books?.firstOrNull { it.id == reading.clubBookId }?.let { book ->
                com.bookclub.app.core.product.ClubViewerReadingSummary(
                    clubBookId = book.id,
                    book = book.book,
                    trackedPages = reading.trackedPages ?: 0,
                    readerCount = 1,
                )
            }
        }
    }
    val members = summary?.memberCount
        ?: snapshot?.memberships?.count { it.state == "active" }
        ?: 0
    val bookCount = summary?.bookCount ?: snapshot?.books?.size ?: 0
    val displayName = club.displayName(copy, language)
    BookclubCard(
        modifier = Modifier.graphicsLayer {
            scaleX = joinScale.value
            scaleY = joinScale.value
        },
        onClick = onOpen,
        contentPadding = BookclubSpace.cardPadding,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            if (viewerBook == null) BookclubCoverPlaceholder(width = BookclubCoverMetric.smallWidth)
            else BookclubCover(viewerBook.book.title, viewerBook.book.normalizedCoverUrl, width = BookclubCoverMetric.smallWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(displayName, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    when {
                        members > 0 && club.viewerMembership?.role == "owner" ->
                            "${memberCount(copy, language, members)} · ${copy.text("clubOwnerBadge", language)}"
                        members > 0 -> memberCount(copy, language, members)
                        club.state == "open" -> copy.text("clubOpen", language)
                        else -> copy.text("clubClosed", language)
                    },
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    viewerBook?.book?.title ?: copy.text(
                        clubNoBookCopyKey(bookCount),
                        language,
                    ),
                    modifier = Modifier.padding(top = BookclubSpace.s1),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = if (viewerBook == null) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CreateClubScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val clubs = state.product.clubs
    val language = state.language
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            bytes?.let(actions.selectCreateClubImage)
        }
    }
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("clubCreateTitle", language), style = BookclubThemeValues.type.headlineLarge)
            Text(
                copy.text("clubCreateSubtitle", language),
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        ClubImagePicker(
            name = clubs.createName.ifBlank { copy.text("clubNamePlaceholder", language) },
            imageReference = clubs.createImageReference,
            error = clubs.imageErrors[CREATE_IMAGE_KEY],
            copy = copy,
            language = language,
            onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onRemove = actions.removeCreateClubImage,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            BookclubField(
                label = copy.text("clubNameLabel", language),
                placeholder = copy.text("clubNamePlaceholder", language),
                value = clubs.createName,
                onValueChange = actions.updateCreateClubName,
                errorMessage = clubs.createError?.takeIf { clubs.createName.isBlank() },
                modifier = Modifier.testTag("club.create.name"),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            BookclubField(
                label = copy.text("clubDescriptionLabel", language),
                placeholder = copy.text("clubDescriptionPlaceholder", language),
                value = clubs.createDescription,
                onValueChange = actions.updateCreateClubDescription,
                minLines = 4,
                maxLines = 6,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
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
                Text(
                    copy.text("clubRulesSubtitle", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                ClubPolicyPicker(
                    copy.text("sharedReadingModeLabel", language),
                    listOf(
                        "free_choice" to copy.text("sharedReadingModeFree", language),
                        "shared_reading" to copy.text("sharedReadingModeShared", language),
                    ),
                    clubs.createReadingMode,
                ) { actions.setCreateClubReadingRules(it, clubs.createSharedReadingDurationDays, clubs.createLateJoinPolicy) }
                ClubRuleVisibility(visible = clubs.createReadingMode == "shared_reading") {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                        SharedReadingDurationControl(
                            value = clubs.createSharedReadingDurationDays,
                            copy = copy,
                            language = language,
                            onValueChange = {
                                actions.setCreateClubReadingRules(
                                    clubs.createReadingMode,
                                    it,
                                    clubs.createLateJoinPolicy,
                                )
                            },
                        )
                        ClubPolicyPicker(
                            copy.text("sharedReadingLateJoinLabel", language),
                            listOf(
                                "wait_for_next" to copy.text("sharedReadingLateJoinNext", language),
                                "join_current" to copy.text("sharedReadingLateJoinCurrent", language),
                            ),
                            clubs.createLateJoinPolicy,
                        ) { actions.setCreateClubReadingRules(clubs.createReadingMode, clubs.createSharedReadingDurationDays, it) }
                    }
                }
                ClubPolicyPicker(
                    copy.text("clubRuleImportLabel", language),
                    listOf(
                        "yes" to copy.text("clubRuleImportAllowed", language),
                        "no" to copy.text("clubRuleImportNotAllowed", language),
                    ),
                    if (clubs.createAllowsReadingImport) "yes" else "no",
                ) { actions.setCreateClubAllowsReadingImport(it == "yes") }
            }
        }
        clubs.createError?.let { BookclubNotice(it, true) }
        BookclubButton(
            copy.text("clubCreateSubmit", language),
            actions.createClub,
            modifier = Modifier.testTag("club.create.submit"),
            isLoading = clubs.isCreating,
        )
    }
}

@Composable
internal fun ClubImagePicker(
    name: String,
    imageReference: String?,
    error: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            if (imageReference == null) {
                Box(
                    Modifier.size(BookclubSpace.controlHeight).background(
                        BookclubThemeValues.colors.primaryFixed,
                        RoundedCornerShape(BookclubRadius.small),
                    ),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = BookclubThemeValues.colors.primary) }
            } else {
                BookclubClubMark(name, imageReference, size = BookclubSpace.controlHeight)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    copy.text("clubImageLabel", language),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BookclubTextButton(
                        label = copy.text(if (imageReference == null) "clubImageAdd" else "clubImageChange", language),
                        onClick = onPick,
                    )
                    if (imageReference != null) {
                        BookclubTextButton(
                            label = copy.text("clubImageRemove", language),
                            onClick = onRemove,
                        )
                    }
                }
            }
        }
        error?.let { Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.error) }
    }
}

@Composable
internal fun ClubPolicyPicker(
    title: String,
    options: List<Pair<String, String>>,
    selection: String?,
    onSelect: (String) -> Unit,
) {
    ClubRuleChoiceGrid(
        title = title,
        options = options,
        selection = selection,
        onSelect = onSelect,
    )
}

/**
 * Rule choices stack one per row at full width, so a label reads on a single line at any type
 * scale instead of wrapping inside a half-width cell, and the two options of a rule are compared
 * down a column the way a list is read. The mark sits at the trailing edge on the row's centre
 * line — where a list confirms the chosen row — rather than beside the first line of a label
 * that may wrap. The selected choice reads in cobalt: `primary-fixed` behind
 * `on-primary-fixed-variant`, the same pair the view-mode toggle uses, because cobalt carries
 * every active state.
 */
@Composable
internal fun ClubRuleChoiceGrid(
    title: String,
    options: List<Pair<String, String>>,
    selection: String?,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            title,
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            options.forEach { (id, label) ->
                ClubRuleChoice(
                    label = label,
                    selected = selection == id,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelect(id) },
                )
            }
        }
    }
}

@Composable
private fun ClubRuleChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.small)
    val colors = BookclubThemeValues.colors
    val animate = shouldAnimateClubRuleChanges()
    val background by animateColorAsState(
        targetValue = if (selected) colors.primaryFixed else colors.surfaceContainerLowest,
        animationSpec = if (animate) tween(BookclubMotion.baseMillis) else snap(),
        label = "club-rule-background",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outlineVariant,
        animationSpec = if (animate) tween(BookclubMotion.baseMillis) else snap(),
        label = "club-rule-border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) BookclubRadius.avatarRing else BookclubRadius.hairline,
        animationSpec = if (animate) tween(BookclubMotion.baseMillis) else snap(),
        label = "club-rule-border-width",
    )
    Surface(
        modifier = modifier
            .heightIn(min = BookclubSpace.controlHeight)
            .bookclubSelectable(
                selected = selected,
                role = Role.RadioButton,
                shape = shape,
                onClick = onClick,
            ),
        shape = shape,
        color = background,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.labelBold,
                color = if (selected) colors.onPrimaryFixedVariant else colors.onSurface,
            )
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
                tint = if (selected) colors.onPrimaryFixedVariant else colors.outline,
            )
        }
    }
}

@Composable
private fun shouldAnimateClubRuleChanges(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(
            view.context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

@Composable
private fun shouldAnimateClubJoin(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(
            view.context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

@Composable
internal fun ClubRuleVisibility(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    if (shouldAnimateClubRuleChanges()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(BookclubMotion.baseMillis)) + expandVertically(tween(BookclubMotion.baseMillis)),
            exit = fadeOut(tween(BookclubMotion.baseMillis)) + shrinkVertically(tween(BookclubMotion.baseMillis)),
            content = { content() },
        )
    } else if (visible) {
        content()
    }
}

@Composable
fun EnterClubScreen(
    invitationToken: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    LaunchedEffect(invitationToken) {
        if (invitationToken.isNotBlank() && state.product.clubs.invitationToken != invitationToken) {
            actions.updateInvitationToken(invitationToken)
        }
    }
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
        BookclubBackHeader(copy.text("backAction", state.language), actions.closeDetail)
        EnterClubContent(invitationToken.isNotBlank(), state, copy, actions)
    }
}

@Composable
internal fun EnterClubContent(
    isInbound: Boolean,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubs = state.product.clubs
    Text(copy.text("clubEnterTitle", language), style = BookclubThemeValues.type.headlineLarge)
    Text(
        copy.text(if (isInbound) "clubInviteJoinBody" else "clubEnterSubtitle", language),
        style = BookclubThemeValues.type.bodyLarge,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
    BookclubField(
        label = copy.text("clubEnterTokenLabel", language),
        placeholder = copy.text("clubEnterTokenPlaceholder", language),
        value = clubs.invitationToken,
        onValueChange = actions.updateInvitationToken,
        errorMessage = clubs.invitationError,
        enabled = !isInbound && !clubs.isAcceptingInvitation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { actions.acceptInvitation(null) }),
    )
    BookclubButton(
        copy.text(if (isInbound) "clubInviteJoinAction" else "clubEnterAction", language),
        onClick = { actions.acceptInvitation(null) },
        enabled = InvitationTokenPolicy.isValid(clubs.invitationToken.trim()) && !clubs.isAcceptingInvitation,
        isLoading = clubs.isAcceptingInvitation,
    )
}

@Composable
fun ClubDetailScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubsState = state.product.clubs
    val snapshot = clubsState.snapshots[clubId]
    val isLoading = clubId in clubsState.loadingClubIds
    val pastReadReviewLoadState = clubsState.pastReadReviewStates[clubId]
        ?: PastReadReviewsLoadState.Idle
    val isPastReadReviewLoading = isPastReadReviewsLoading(pastReadReviewLoadState)
    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadPastReadReviews(clubId, false)
    }

    if (snapshot == null) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.ClubDetail,
            bottomPadding = BookclubSpace.s1,
        ) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            if (clubsState.detailErrors[clubId] == null) {
                ClubDetailLoadingState(copy.text("clubLoading", language))
            } else {
                BookclubEmptyState(
                    title = copy.text("clubLoadFailedTitle", language),
                    body = clubsState.detailErrors[clubId] ?: copy.text("clubLoadFailed", language),
                    icon = Icons.Outlined.Groups,
                    accent = BookclubThemeValues.accents.lagoon,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadClub(clubId, true) },
                    isLoading = isLoading,
                )
            }
        }
        return
    }

    val capabilities = clubCapabilities(snapshot)
    val sharedReadingRounds = clubsState.sharedReadingRounds[clubId].orEmpty()
    val sharedReadingPolls = clubsState.sharedReadingPolls[clubId].orEmpty()
    val retainedSharedBookIds = sharedReadingRounds.mapTo(mutableSetOf(), SharedReadingRound::clubBookId)
    val eligibleSharedBooks = snapshot.books.filter {
        it.state == "available" && it.id !in retainedSharedBookIds
    }
    var sharedReadingSetupIsRandom by remember(clubId) { mutableStateOf<Boolean?>(null) }
    var isShowingPollSetup by remember(clubId) { mutableStateOf(false) }
    var pendingSharedBookId by remember(clubId) { mutableStateOf<String?>(null) }
    var pendingPollBookIds by remember(clubId) { mutableStateOf<List<String>?>(null) }
    var participantSelectionRound by remember(clubId) { mutableStateOf<SharedReadingRound?>(null) }
    LaunchedEffect(sharedReadingRounds, pendingSharedBookId) {
        if (pendingSharedBookId != null && sharedReadingRounds.any { it.clubBookId == pendingSharedBookId }) {
            sharedReadingSetupIsRandom = null
            pendingSharedBookId = null
        }
    }
    LaunchedEffect(sharedReadingPolls, pendingPollBookIds) {
        if (pendingPollBookIds != null && sharedReadingPolls.any { poll ->
                poll.state == "open" && poll.options.map { it.clubBookId }.toSet() == pendingPollBookIds?.toSet()
            }) {
            isShowingPollSetup = false
            pendingPollBookIds = null
        }
    }
    LaunchedEffect(sharedReadingRounds, participantSelectionRound, clubsState.isMutating) {
        val selectedRound = participantSelectionRound ?: return@LaunchedEffect
        val current = sharedReadingRounds.firstOrNull { it.id == selectedRound.id }
            ?: return@LaunchedEffect
        if (!clubsState.isMutating && !sharedReadingRoundNeedsParticipantSelection(
                current,
                snapshot.club.viewerMembership?.id,
            )) {
            participantSelectionRound = null
        }
    }

    LaunchedEffect(clubId, snapshot.club.readingMode) {
        if (snapshot.club.readingMode == "shared_reading") {
            actions.loadSharedReadingRounds(clubId)
        }
    }

    Box(Modifier.fillMaxSize()) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.ClubDetail,
            isRefreshing = isLoading,
            onRefresh = {
                actions.loadClub(clubId, true)
                actions.loadPastReadReviews(clubId, true)
                if (snapshot.club.readingMode == "shared_reading") {
                    actions.loadSharedReadingRounds(clubId)
                }
            },
            bottomPadding = BookclubSpace.s1,
        ) {
            ClubDetailTopBar(
                snapshot, capabilities, state, copy, actions,
                showBookCollection = if (snapshot.club.readingMode == "shared_reading") {
                    currentSharedReadingRound(sharedReadingRounds) == null
                } else {
                    snapshot.books.count { it.state != "past_read" } <= 1
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                    ClubIdentity(snapshot, copy, language)
                    if (snapshot.club.state != "open") {
                        BookclubNotice(
                            copy.text(
                                if (snapshot.club.state == "closed") "clubClosedNotice" else "clubUnknownStateNotice",
                                language,
                            ),
                            false,
                        )
                    }
                    val acceptedRefresh = clubId in clubsState.acceptedMutationRefreshClubIds
                    if (isLoading && acceptedRefresh) {
                        BookclubNotice(
                            copy.text("clubLifecycleRefreshing", language),
                            leading = BookclubNoticeLeading.Progress,
                        )
                    }
                    clubsState.detailErrors[clubId]?.let { error ->
                        BookclubNotice(
                            if (acceptedRefresh) copy.text("clubLifecycleRefreshFailed", language) else error,
                            true,
                        )
                        BookclubButton(
                            copy.text(if (acceptedRefresh) "clubLifecycleRefresh" else "clubRetry", language),
                            onClick = { actions.loadClub(clubId, true) },
                            variant = BookclubButtonVariant.Text,
                            enabled = !isLoading,
                            isLoading = isLoading,
                        )
                    }
                    val pastReadReviews = clubsState.pastReadReviews[clubId].orEmpty()
                    val pastReadReviewError = clubsState.pastReadReviewErrors[clubId]
                    if (hasPendingPastReadReview(pastReadReviews)) {
                        BookclubNotice(copy.text("clubPastReadReviewNotice", language), false)
                        BookclubButton(
                            copy.text("clubPastReadReviewAction", language),
                            onClick = { actions.showSheet(ProductSheet.PastReadReviews(clubId)) },
                            variant = BookclubButtonVariant.Text,
                        )
                    }
                    if (pastReadReviewError != null) {
                        BookclubNotice(pastReadReviewError, true)
                        BookclubButton(
                            copy.text("clubRetry", language),
                            onClick = { actions.loadPastReadReviews(clubId, true) },
                            variant = BookclubButtonVariant.Text,
                            enabled = !isPastReadReviewLoading,
                            isLoading = isPastReadReviewLoading,
                        )
                    }
                    clubsState.mutationMessage?.let { BookclubNotice(it, clubsState.mutationFailed) }
                    ClubStats(
                        snapshot, copy, language,
                        onOpenMembers = { actions.openDetail(AppRoute.ClubMembers(clubId)) },
                        onOpenBooks = { actions.showSheet(ProductSheet.ClubBooks(clubId)) },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubBooksTitle", language))
                    if (snapshot.club.readingMode == "shared_reading") {
                        SharedReadingClubBooksSection(
                            snapshot = snapshot,
                            rounds = sharedReadingRounds,
                            polls = sharedReadingPolls,
                            hasLoaded = clubsState.sharedReadingRounds.containsKey(clubId) &&
                                clubsState.sharedReadingPolls.containsKey(clubId),
                            isLoading = clubId in clubsState.sharedReadingLoadingClubIds,
                            error = clubsState.sharedReadingErrors[clubId],
                            canManage = capabilities.canManageBooks && !isLoading,
                            canVote = capabilities.canStartReading && !isLoading,
                            isMutating = clubsState.isMutating,
                            copy = copy,
                            language = language,
                            actions = actions,
                            canAddBook = capabilities.canAddBook || capabilities.canAddPastRead,
                            onAddBook = { actions.showSheet(ProductSheet.ClubBookPicker(snapshot.club.id)) },
                            onChooseManual = { sharedReadingSetupIsRandom = false },
                            onChooseRandom = { sharedReadingSetupIsRandom = true },
                            onStartPoll = { isShowingPollSetup = true },
                            onOpenPendingParticipantSelection = { round ->
                                if (!isLoading && capabilities.canStartReading &&
                                    sharedReadingRoundNeedsParticipantSelection(
                                        round,
                                        snapshot.club.viewerMembership?.id,
                                    )
                                ) {
                                    participantSelectionRound = round
                                }
                            },
                        )
                    } else {
                        ClubBooksSection(
                            snapshot = snapshot,
                            library = state.product.library.entries,
                            capabilities = capabilities,
                            isMutating = clubsState.isMutating,
                            copy = copy,
                            language = language,
                            actions = actions,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubCompetitionTitle", language))
                    ClubLeaderboard(snapshot, copy, language)
                }

                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubMembersTitle", language))
                    ClubMembersSection(
                        snapshot,
                        capabilities,
                        copy,
                        language,
                        (state.session as? SessionState.Authenticated)?.user?.id,
                        actions,
                    )
                }

                if (snapshot.club.viewerMembership?.role in setOf("owner", "admin")) {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                        BookclubSectionTitle(
                            title = copy.text("clubReadingsTitle", language),
                            count = snapshot.readings.size,
                        )
                        ClubReadingsSection(snapshot, copy, language)
                    }
                }
            }
            Spacer(Modifier.height(BookclubSpace.bottomContentInset))
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(BookclubSpace.containerMargin),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            if (capabilities.canInvite) {
                BookclubFloatingActionButton(
                    onClick = { actions.showSheet(ProductSheet.ClubInvite(clubId)) },
                    modifier = Modifier.testTag("club.invite.open"),
                    size = BookclubSpace.floatingActionCompact,
                    containerColor = BookclubThemeValues.colors.primaryFixed,
                    contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
                ) {
                    Icon(
                        Icons.Outlined.PersonAdd,
                        contentDescription = copy.text("clubInviteAction", language),
                        modifier = Modifier.size(BookclubIconSize.large),
                    )
                }
            }
            if (capabilities.canAddBook || capabilities.canAddPastRead) {
                BookclubFloatingActionButton(
                    onClick = { actions.showSheet(ProductSheet.ClubBookPicker(clubId)) },
                    size = BookclubSpace.floatingActionProminent,
                    containerColor = BookclubThemeValues.colors.primary,
                    contentColor = BookclubThemeValues.colors.onPrimary,
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = copy.text("clubAddBookAction", language),
                        modifier = Modifier.size(BookclubIconSize.floatingAction),
                    )
                }
            }
        }
    }

    sharedReadingSetupIsRandom?.let { startsRandom ->
        SharedReadingSetupDialog(
            books = eligibleSharedBooks,
            defaultDuration = snapshot.club.sharedReadingDurationDays,
            isMutating = clubsState.isMutating,
            copy = copy,
            language = language,
            initialRandomSelection = startsRandom,
            error = clubsState.sharedReadingErrors[clubId],
            onConfirm = { book, startsAt, duration ->
                pendingSharedBookId = book.id
                actions.createSharedReadingRound(clubId, book.id, startsAt, duration)
            },
            onDismiss = { sharedReadingSetupIsRandom = null; pendingSharedBookId = null },
        )
    }

    if (isShowingPollSetup) {
        SharedReadingPollSetupDialog(
            books = eligibleSharedBooks,
            isMutating = clubsState.isMutating,
            copy = copy,
            language = language,
            error = clubsState.sharedReadingErrors[clubId],
            onConfirm = { bookIds ->
                pendingPollBookIds = bookIds
                actions.createSharedReadingPoll(clubId, bookIds)
            },
            onDismiss = { isShowingPollSetup = false; pendingPollBookIds = null },
        )
    }

    participantSelectionRound?.let { round ->
        val viewerMembershipId = snapshot.club.viewerMembership?.id
        val viewerReading = round.readings.firstOrNull {
            it.clubMembershipId == viewerMembershipId &&
                it.lifecycle == "pending" &&
                it.outcome == null
        }
        if (viewerReading != null && sharedReadingRoundNeedsParticipantSelection(round, viewerMembershipId)) {
            SharedReadingParticipantSelectionSheet(
                round = round,
                readingId = viewerReading.id,
                books = snapshot.books,
                library = state.product.library.entries,
                allowsReadingImport = snapshot.club.allowsReadingImport,
                deadlinePassed = runCatching { Instant.parse(round.deadlineAt) }
                    .getOrNull()
                    ?.isBefore(Instant.now()) == true,
                isMutating = clubsState.isMutating,
                error = clubsState.sharedReadingErrors[clubId],
                copy = copy,
                language = language,
                onSelect = { selection, recordId ->
                    actions.selectPendingClubReading(clubId, viewerReading.id, selection, recordId)
                },
                onDismiss = { if (!clubsState.isMutating) participantSelectionRound = null },
            )
        }
    }
}

@Composable
private fun ClubDetailTopBar(
    snapshot: ClubSnapshot,
    capabilities: ClubCapabilities,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    showBookCollection: Boolean,
) {
    val language = state.language
    var menuOpen by remember(snapshot.club.id) { mutableStateOf(false) }
    BookclubBackHeader(
        copy.text("backAction", language),
        actions.closeDetail,
        trailing = {
            if (snapshot.club.id.isNotEmpty()) {
                Box {
                    BookclubIconButton(
                        icon = Icons.Outlined.MoreHoriz,
                        contentDescription = copy.text("clubMoreActions", language),
                        onClick = { menuOpen = true },
                        enabled = !state.product.clubs.isMutating,
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        BookclubDropdownMenuItem(
                            label = copy.text("safetyReportClubAction", language),
                            onClick = {
                                menuOpen = false
                                actions.reportSafetyConcern(SafetyReportTarget.ClubDetails(snapshot.club.id))
                            },
                        )
                        if (showBookCollection) {
                            BookclubDropdownMenuItem(
                                label = copy.text("sharedReadingViewAllBooks", language),
                                icon = Icons.Outlined.AutoStories,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubBooks(snapshot.club.id))
                                },
                            )
                        }
                        if (snapshot.club.readingMode == "shared_reading" &&
                            capabilities.canViewSharedReadingDetails) {
                            BookclubDropdownMenuItem(
                                label = copy.text("sharedReadingDetails", language),
                                icon = Icons.Outlined.AutoStories,
                                onClick = {
                                    menuOpen = false
                                    actions.openDetail(AppRoute.SharedReading(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canInvite) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubInviteAction", language),
                                icon = Icons.Outlined.PersonAdd,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubInvite(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canManageInvitations) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubInvitationsAction", language),
                                icon = Icons.Outlined.Email,
                                onClick = {
                                    menuOpen = false
                                    actions.openDetail(AppRoute.ClubInvitations(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canAddBook || capabilities.canAddPastRead) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubAddBookAction", language),
                                icon = Icons.Outlined.Add,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubBookPicker(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canTransfer) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubTransferOwnershipAction", language),
                                icon = Icons.Outlined.SwapHoriz,
                                onClick = {
                                    menuOpen = false
                                    actions.openDetail(AppRoute.ClubOwnershipTransfer(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canLeave && snapshot.club.viewerMembership?.role != "owner") {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubLeaveAction", language),
                                destructive = true,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubLeave(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canSettings || capabilities.canDelete) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubSettingsAction", language),
                                icon = Icons.Outlined.Settings,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubSettings(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canReopen) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubReopenAction", language),
                                icon = Icons.Outlined.LockOpen,
                                onClick = {
                                    menuOpen = false
                                    actions.closeOrReopenClub(snapshot.club.id, true)
                                },
                            )
                        }
                        if (capabilities.canClose) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubCloseAction", language),
                                icon = Icons.Outlined.Lock,
                                destructive = true,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubLifecycle(snapshot.club.id, "close"))
                                },
                            )
                        }
                        if (capabilities.canDelete) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubDeleteAction", language),
                                icon = Icons.Outlined.Delete,
                                destructive = true,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubDelete(snapshot.club.id))
                                },
                            )
                        }
                    }
                }
            }
        },
    )
}

/** The Club's whole roster on its own route: the same rows and member actions as the detail section. */
@Composable
fun ClubMembersScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubsState = state.product.clubs
    val snapshot = clubsState.snapshots[clubId]
    val isLoading = clubId in clubsState.loadingClubIds
    val error = clubsState.detailErrors[clubId]
    // A Club that no longer exists is removed with this route by the load itself.
    LaunchedEffect(clubId) { actions.loadClub(clubId, true) }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.ClubDetail,
        isRefreshing = isLoading && snapshot != null,
        onRefresh = { actions.loadClub(clubId, true) },
        bottomPadding = BookclubSpace.s1,
        modifier = Modifier.testTag("club.members.screen"),
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Text(
            copy.text("clubMembersTitle", language),
            style = BookclubThemeValues.type.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        if (error != null) {
            BookclubNotice(error, true)
            BookclubButton(
                copy.text("clubRetry", language),
                onClick = { actions.loadClub(clubId, true) },
                variant = BookclubButtonVariant.Text,
                enabled = !isLoading,
                isLoading = isLoading,
            )
        }
        if (snapshot == null) {
            if (error == null) ClubDetailLoadingState(copy.text("clubLoading", language))
        } else {
            Box(Modifier.testTag("club.members.list")) {
                ClubMembersSection(
                    snapshot,
                    clubCapabilities(snapshot),
                    copy,
                    language,
                    (state.session as? SessionState.Authenticated)?.user?.id,
                    actions,
                )
            }
        }
    }
}

@Composable
private fun ClubIdentity(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    val club = snapshot.club
    val memberCount = snapshot.memberships.count { it.state == "active" }
    val displayName = club.displayName(copy, language)
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubClubMark(displayName, club.visibleImage, size = BookclubSpace.clubMarkLarge)
        Text(displayName, style = BookclubThemeValues.type.headlineLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Icon(
                if (club.state == "open") Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
            )
            if (club.state == "closed") BookclubStatusBadge(copy.text("clubClosed", language))
            else Text(
                copy.text(if (club.state == "open") "clubOpen" else "clubStateUnavailable", language),
                style = BookclubThemeValues.type.labelSmall,
            )
            Text("·", style = BookclubThemeValues.type.labelSmall)
            Text(memberCount(copy, language, memberCount), style = BookclubThemeValues.type.labelSmall)
        }
        if (club.isRestricted) {
            BookclubNotice(copy.text("clubRestrictedNotice", language), false)
        } else club.visibleDescription?.takeIf(String::isNotBlank)?.let {
            Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ClubStats(
    snapshot: ClubSnapshot,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpenMembers: () -> Unit,
    onOpenBooks: () -> Unit,
) {
    val pages = snapshot.readings.filter { it.outcome != "withdrawn" }.sumOf { it.trackedPages ?: 0 }
    val days = snapshot.club.createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
        ?.let { Duration.between(it.atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay(), LocalDate.now().atStartOfDay()).toDays().toInt() + 1 }
        ?.coerceAtLeast(1) ?: 1
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        BookclubStatStrip(
            listOf(
                BookclubStatTileSpec(
                    value = snapshot.memberships.count { it.state == "active" },
                    label = copy.text("clubStatsMembers", language),
                    testTag = "club.stat.members",
                    hint = copy.text("clubStatsOpensMembers", language),
                    onClick = onOpenMembers,
                ),
                BookclubStatTileSpec(
                    value = snapshot.books.size,
                    label = copy.text("clubStatsBooks", language),
                    testTag = "club.stat.books",
                    hint = copy.text("clubStatsOpensBooks", language),
                    onClick = onOpenBooks,
                ),
                BookclubStatTileSpec(
                    value = pages,
                    label = copy.text("clubStatsPages", language),
                    testTag = "club.stat.pages",
                    ink = BookclubThemeValues.colors.tertiary,
                ),
                BookclubStatTileSpec(
                    value = days,
                    label = copy.text("clubStatsDays", language),
                    testTag = "club.stat.days",
                ),
            ),
        )
    }
}

internal enum class ClubBookParticipationStatus {
    Archived,
    PastRead,
    Unavailable,
    Pending,
    NotStarted,
    Reading,
    Paused,
    Read,
    Abandoned,
    Withdrawn,
    UnknownOutcome,
}

internal enum class ClubBookParticipationAction { Start, Resume }

internal data class ClubBookParticipationPresentation(
    val status: ClubBookParticipationStatus,
    val action: ClubBookParticipationAction?,
)

internal enum class ClubBookCollectionPresentation { Empty, Single, Deck }

internal sealed interface SharedReadingClubBooksPresentation {
    data object Loading : SharedReadingClubBooksPresentation
    data class Selected(val roundId: String, val clubBookId: String) : SharedReadingClubBooksPresentation
    data class Voting(val pollId: String) : SharedReadingClubBooksPresentation
    data object ManagerSelection : SharedReadingClubBooksPresentation
    data object MemberWaiting : SharedReadingClubBooksPresentation
    data object Unavailable : SharedReadingClubBooksPresentation
}

internal fun currentSharedReadingRound(rounds: List<SharedReadingRound>): SharedReadingRound? =
    rounds.firstOrNull { it.state == "active" }
        ?: rounds.firstOrNull { it.state == "scheduled" }
        ?: rounds.firstOrNull { it.state !in setOf("active", "scheduled", "finalized") }

internal fun openSharedReadingPoll(polls: List<SharedReadingPoll>): SharedReadingPoll? =
    polls.firstOrNull { it.state == "open" }

internal fun sharedReadingClubBooksPresentation(
    rounds: List<SharedReadingRound>,
    polls: List<SharedReadingPoll>,
    canManage: Boolean,
    hasLoaded: Boolean,
    isLoading: Boolean,
    hasError: Boolean,
): SharedReadingClubBooksPresentation {
    currentSharedReadingRound(rounds)?.let {
        return SharedReadingClubBooksPresentation.Selected(it.id, it.clubBookId)
    }
    openSharedReadingPoll(polls)?.let {
        return SharedReadingClubBooksPresentation.Voting(it.id)
    }
    if (!hasLoaded && isLoading) return SharedReadingClubBooksPresentation.Loading
    if (!hasLoaded || hasError) return SharedReadingClubBooksPresentation.Unavailable
    return if (canManage) {
        SharedReadingClubBooksPresentation.ManagerSelection
    } else {
        SharedReadingClubBooksPresentation.MemberWaiting
    }
}

internal fun clubBookCollectionPresentation(bookCount: Int): ClubBookCollectionPresentation =
    when {
        bookCount < 1 -> ClubBookCollectionPresentation.Empty
        bookCount == 1 -> ClubBookCollectionPresentation.Single
        else -> ClubBookCollectionPresentation.Deck
    }

internal fun clubBookParticipationPresentation(
    bookState: String,
    activeReading: ClubReading?,
    latestReading: ClubReading?,
    personalStatus: ReadingStatus?,
): ClubBookParticipationPresentation {
    if (bookState == "archived") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.Archived, null)
    }
    if (bookState == "past_read") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.PastRead, null)
    }
    if (bookState != "available") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.Unavailable, null)
    }
    if (activeReading != null) {
        return ClubBookParticipationPresentation(
            if (personalStatus == ReadingStatus.Paused) {
                ClubBookParticipationStatus.Paused
            } else {
                ClubBookParticipationStatus.Reading
            },
            null,
        )
    }
    if (latestReading == null) {
        return ClubBookParticipationPresentation(
            ClubBookParticipationStatus.NotStarted,
            ClubBookParticipationAction.Start,
        )
    }
    val status = when (latestReading.outcome) {
        null -> when (latestReading.lifecycle) {
            "suspended" -> return ClubBookParticipationPresentation(
                ClubBookParticipationStatus.Paused,
                ClubBookParticipationAction.Resume,
            )
            "pending" -> return ClubBookParticipationPresentation(
                ClubBookParticipationStatus.Pending,
                null,
            )
            else -> if (personalStatus == ReadingStatus.Paused) {
                ClubBookParticipationStatus.Paused
            } else {
                ClubBookParticipationStatus.Reading
            }
        }
        "read" -> ClubBookParticipationStatus.Read
        "abandoned" -> ClubBookParticipationStatus.Abandoned
        "withdrawn" -> ClubBookParticipationStatus.Withdrawn
        else -> ClubBookParticipationStatus.UnknownOutcome
    }
    return ClubBookParticipationPresentation(status, null)
}

@Composable
private fun SharedReadingClubBooksSection(
    snapshot: ClubSnapshot,
    rounds: List<SharedReadingRound>,
    polls: List<SharedReadingPoll>,
    hasLoaded: Boolean,
    isLoading: Boolean,
    error: String?,
    canManage: Boolean,
    canVote: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    canAddBook: Boolean,
    onAddBook: () -> Unit,
    onChooseManual: () -> Unit,
    onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit,
    onOpenPendingParticipantSelection: (SharedReadingRound) -> Unit,
) {
    val currentRound = currentSharedReadingRound(rounds)
    val openPoll = openSharedReadingPoll(polls)
    val retainedBookIds = rounds.mapTo(mutableSetOf(), SharedReadingRound::clubBookId)
    val eligibleBookCount = snapshot.books.count {
        it.state == "available" && it.id !in retainedBookIds
    }
    val presentation = sharedReadingClubBooksPresentation(
        rounds = rounds,
        polls = polls,
        canManage = canManage,
        hasLoaded = hasLoaded,
        isLoading = isLoading,
        hasError = error != null,
    )

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        if (error != null && presentation != SharedReadingClubBooksPresentation.Unavailable) {
            BookclubNotice(error, true)
        }

        when (presentation) {
            SharedReadingClubBooksPresentation.Loading ->
                SharedReadingBooksLoadingCard(copy.text("sharedReadingLoading", language))

            is SharedReadingClubBooksPresentation.Selected -> {
                val round = currentRound?.takeIf { it.id == presentation.roundId }
                if (round == null) {
                    SharedReadingUnavailableState(error, copy, language) {
                        actions.loadSharedReadingRounds(snapshot.club.id)
                    }
                } else {
                    SharedReadingSelectedBookCard(
                        snapshot = snapshot,
                        round = round,
                        copy = copy,
                        language = language,
                        onOpenDetails = {
                            if (canVote &&
                                sharedReadingRoundNeedsParticipantSelection(
                                    round,
                                    snapshot.club.viewerMembership?.id,
                                )
                            ) {
                                onOpenPendingParticipantSelection(round)
                            } else {
                                actions.openDetail(AppRoute.ClubBook(snapshot.club.id, round.clubBookId))
                            }
                        },
                        onViewBooks = {
                            actions.showSheet(ProductSheet.ClubBooks(snapshot.club.id))
                        },
                    )
                    if (canManage && round.state in setOf("active", "scheduled")) {
                        BookclubButton(
                            label = copy.text("sharedReadingManage", language),
                            onClick = { actions.openDetail(AppRoute.SharedReading(snapshot.club.id)) },
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                            leadingIcon = Icons.Outlined.AutoStories,
                        )
                    }
                    openPoll?.let { poll ->
                        SharedReadingPollCard(
                            poll = poll,
                            books = snapshot.books,
                            canManage = canManage,
                            canVote = canVote,
                            isMutating = isMutating,
                            copy = copy,
                            language = language,
                            onChooseManual = onChooseManual,
                            onVote = { bookId ->
                                actions.castSharedReadingPollVote(snapshot.club.id, poll.id, bookId)
                            },
                            onCancel = {
                                actions.cancelSharedReadingPoll(snapshot.club.id, poll.id)
                            },
                        )
                    }
                }
            }

            is SharedReadingClubBooksPresentation.Voting -> {
                val poll = openPoll?.takeIf { it.id == presentation.pollId }
                if (poll == null) {
                    SharedReadingUnavailableState(error, copy, language) {
                        actions.loadSharedReadingRounds(snapshot.club.id)
                    }
                } else {
                    SharedReadingPollCard(
                        poll = poll,
                        books = snapshot.books,
                        canManage = canManage,
                        canVote = canVote,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onChooseManual = onChooseManual,
                        onVote = { bookId ->
                            actions.castSharedReadingPollVote(snapshot.club.id, poll.id, bookId)
                        },
                        onCancel = {
                            actions.cancelSharedReadingPoll(snapshot.club.id, poll.id)
                        },
                    )
                }
            }

            SharedReadingClubBooksPresentation.ManagerSelection ->
                if (eligibleBookCount == 0) {
                    SharedReadingSelectBookCard(
                        canAddBook = canAddBook,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onAddBook = onAddBook,
                    )
                } else {
                    SharedReadingManagerSelectionCard(
                        eligibleBookCount = eligibleBookCount,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onChooseManual = onChooseManual,
                        onChooseRandom = onChooseRandom,
                        onStartPoll = onStartPoll,
                    )
                }

            SharedReadingClubBooksPresentation.MemberWaiting ->
                SharedReadingWaitingCard(copy, language)

            SharedReadingClubBooksPresentation.Unavailable ->
                SharedReadingUnavailableState(error, copy, language) {
                    actions.loadSharedReadingRounds(snapshot.club.id)
                }
        }
    }
}

@Composable
private fun SharedReadingUnavailableState(
    error: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    onRetry: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubNotice(error ?: copy.text("sharedReadingStateUnavailable", language), true)
        BookclubButton(
            copy.text("clubRetry", language),
            onClick = onRetry,
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium,
        )
    }
}

@Composable
internal fun SharedReadingSelectBookCard(
    canAddBook: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onAddBook: () -> Unit,
) {
    SelectionSurface {
        Column(
            Modifier.padding(BookclubSpace.cardPaddingLg),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(
                    copy.text("sharedReadingSelectBook", language),
                    style = BookclubThemeValues.type.headlineMedium,
                )
                Text(
                    copy.text("sharedReadingNoEligibleBooks", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            if (canAddBook) {
                BookclubButton(
                    label = copy.text("clubAddBookAction", language),
                    onClick = onAddBook,
                    enabled = !isMutating,
                    isLoading = isMutating,
                    size = BookclubButtonSize.Medium,
                    leadingIcon = Icons.Outlined.Add,
                )
            }
        }
    }
}

@Composable
internal fun SharedReadingSelectedBookCard(
    snapshot: ClubSnapshot,
    round: SharedReadingRound,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpenDetails: () -> Unit,
    onViewBooks: () -> Unit,
) {
    val book = snapshot.books.firstOrNull { it.id == round.clubBookId }
    val title = book?.book?.title ?: copy.text("sharedReadingBookFallback", language)
    val accessibilityLayout = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val stateLabel: String?
    val timingLabel: String
    when (round.state) {
        "active" -> {
            stateLabel = null
            timingLabel = copy.text(
                "sharedReadingDeadline",
                language,
                parameters = mapOf("date" to formatSharedDate(round.deadlineAt, language)),
            )
        }
        "scheduled" -> {
            stateLabel = copy.text("sharedReadingScheduledBook", language)
            timingLabel = copy.text(
                "sharedReadingScheduledFor",
                language,
                parameters = mapOf("date" to formatSharedDate(round.startsAt, language)),
            )
        }
        else -> {
            stateLabel = copy.text("sharedReadingStateUnavailable", language)
            timingLabel = copy.text("sharedReadingStateUnavailable", language)
        }
    }
    val bookCountLabel = copy.text(
        "clubBookCount",
        language,
        variant = if (snapshot.books.size == 1) 1 else 2,
        parameters = mapOf("count" to snapshot.books.size.toString()),
    )
    val viewAllLabel = copy.text("sharedReadingViewAllBooks", language)
    val viewerHasPendingSelection = sharedReadingRoundNeedsParticipantSelection(
        round,
        snapshot.club.viewerMembership?.id,
    )
    val bodyLabel = copy.text(
        if (viewerHasPendingSelection) "sharedReadingPendingBodyLabel" else "sharedReadingClubBookBodyLabel",
        language,
        parameters = mapOf("title" to title),
    )
    val bodyHint = copy.text(
        if (viewerHasPendingSelection) "sharedReadingPendingBodyHint" else "sharedReadingClubBookBodyHint",
        language,
    )

    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        if (accessibilityLayout) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = bodyLabel
                    }
                    .bookclubPress(
                        onClickLabel = bodyHint,
                        onClick = onOpenDetails,
                    ),
            ) {
                SharedReadingSelectedBookDetails(
                    modifier = Modifier.fillMaxWidth().padding(
                        horizontal = BookclubSpace.cardPaddingLg,
                        vertical = BookclubSpace.cardPadding,
                    ),
                    title = title,
                    author = book?.book?.authorLine,
                    stateLabel = stateLabel,
                    timingLabel = timingLabel,
                    pendingHint = if (viewerHasPendingSelection) {
                        copy.text("sharedReadingPendingHint", language)
                    } else null,
                    titleMaxLines = Int.MAX_VALUE,
                )
                SharedReadingBlendedCover(
                    book = book,
                    modifier = Modifier.fillMaxWidth().height(BookclubSelectedBook.accessibleCoverHeight),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = bodyLabel
                    }
                    .bookclubPress(
                        onClickLabel = bodyHint,
                        onClick = onOpenDetails,
                    ),
            ) {
                SharedReadingBlendedCover(book, Modifier.matchParentSize())
                SharedReadingSelectedBookDetails(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.CenterStart)
                        .padding(
                            start = BookclubSpace.cardPaddingLg,
                            top = BookclubSpace.cardPadding,
                            end = BookclubSelectedBook.textTrailingInset,
                            bottom = BookclubSpace.cardPadding,
                        ),
                    title = title,
                    author = book?.book?.authorLine,
                    stateLabel = stateLabel,
                    timingLabel = timingLabel,
                    pendingHint = if (viewerHasPendingSelection) {
                        copy.text("sharedReadingPendingHint", language)
                    } else null,
                )
            }
        }

        BookclubDivider()
        val footerModifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubPress(onClick = onViewBooks)
            .semantics(mergeDescendants = true) {
                contentDescription = "$viewAllLabel, $bookCountLabel"
            }
        if (accessibilityLayout) {
            Column(
                modifier = footerModifier.padding(
                    horizontal = BookclubSpace.cardPaddingLg,
                    vertical = BookclubSpace.s1,
                ),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(
                    bookCountLabel,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    viewAllLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        } else {
            Row(
                modifier = footerModifier.padding(
                    horizontal = BookclubSpace.cardPaddingLg,
                    vertical = BookclubSpace.s1,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                Text(
                    bookCountLabel,
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    viewAllLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        }
    }
}

@Composable
private fun SharedReadingBlendedCover(book: ClubBook?, modifier: Modifier = Modifier) {
    val surface = BookclubThemeValues.colors.surfaceContainerLowest
    BoxWithConstraints(modifier.clipToBounds().clearAndSetSemantics {}) {
        val coverWidth = maxWidth * BookclubSelectedBook.coverWidthFraction
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .width(coverWidth)
                .fillMaxHeight()
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.horizontalGradient(
                            BookclubLayout.transparentAlpha to surface,
                            BookclubSelectedBook.leadingFadeSoftFraction to
                                surface.copy(alpha = BookclubSelectedBook.leadingFadeSoftAlpha),
                            BookclubSelectedBook.leadingFadeClearFraction to Color.Transparent,
                        )
                    )
                    drawRect(
                        Brush.verticalGradient(
                            BookclubSelectedBook.bottomFadeStartFraction to Color.Transparent,
                            BookclubLayout.fullAlpha to surface,
                        )
                    )
                },
        ) {
            if (book == null) {
                Box(Modifier.fillMaxSize().background(BookclubThemeValues.colors.surfaceContainerHigh))
            } else {
                BookclubCover(
                    title = book.book.title,
                    imageReference = book.book.normalizedCoverUrl,
                    modifier = Modifier.wrapContentHeight(Alignment.Top, unbounded = true),
                    width = coverWidth,
                    showsChrome = false,
                )
            }
        }
    }
}

@Composable
private fun SharedReadingSelectedBookDetails(
    modifier: Modifier,
    title: String,
    author: String?,
    stateLabel: String?,
    timingLabel: String,
    pendingHint: String? = null,
    titleMaxLines: Int = 3,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        stateLabel?.let {
            Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        Text(
            title,
            style = BookclubThemeValues.type.headlineLarge,
            color = BookclubThemeValues.colors.onSurface,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        author?.takeIf(String::isNotBlank)?.let {
            Text(
                it,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(timingLabel, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        pendingHint?.let {
            Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.primary)
        }
    }
}

@Composable
internal fun SharedReadingManagerSelectionCard(
    eligibleBookCount: Int,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onChooseManual: () -> Unit,
    onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit,
) {
    SelectionSurface {
        Column(Modifier.padding(BookclubSpace.cardPaddingLg), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(copy.text("sharedReadingManagerPrompt", language), style = BookclubThemeValues.type.headlineMedium)
                Text(copy.text("sharedReadingManagerBody", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            if (eligibleBookCount == 0) {
                Text(copy.text("sharedReadingNoEligibleBooks", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                SharedReadingManagerAction(copy.text("sharedReadingChooseManual", language), copy.text("sharedReadingManualHint", language), SelectionGlyph.Book, BookclubThemeValues.accents.cobalt, eligibleBookCount > 0 && !isMutating, onChooseManual)
                SharedReadingManagerAction(copy.text("sharedReadingChooseRandom", language), copy.text("sharedReadingRandomHint", language), SelectionGlyph.Shuffle, BookclubThemeValues.accents.amber, eligibleBookCount > 0 && !isMutating, onChooseRandom)
                SharedReadingManagerAction(copy.text("sharedReadingStartPoll", language), copy.text("sharedReadingPollHint", language), SelectionGlyph.Ballot, BookclubThemeValues.accents.moss, eligibleBookCount >= 2 && !isMutating, onStartPoll)
            }
        }
    }
}

@Composable
private fun SharedReadingManagerAction(title: String, detail: String, glyph: SelectionGlyph, accent: BookclubAccent, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    Row(
        Modifier.fillMaxWidth().heightIn(min = BookclubSelection.rowHeight)
            .background(BookclubThemeValues.colors.surfaceContainerLow, shape)
            .bookclubPress(enabled = enabled, shape = shape, onClick = onClick)
            .padding(BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(BookclubSpace.minimumTouchTarget).background(accent.fill, CircleShape), contentAlignment = Alignment.Center) {
            SelectionIcon(glyph, accent.ink)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Text(title, style = BookclubThemeValues.type.labelBold)
            Text(detail, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        Box(Modifier.size(BookclubSpace.s4).background(accent.fill, CircleShape), contentAlignment = Alignment.Center) {
            SelectionIcon(SelectionGlyph.Arrow, accent.ink, Modifier.size(BookclubIconSize.small))
        }
    }
}

@Composable
internal fun SharedReadingPollCard(
    poll: SharedReadingPoll,
    books: List<ClubBook>,
    canManage: Boolean,
    canVote: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onChooseManual: () -> Unit,
    onVote: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val booksById = books.associateBy(ClubBook::id)
    var menuOpen by remember(poll.id) { mutableStateOf(false) }
    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(copy.text("sharedReadingPollTitle", language), style = BookclubThemeValues.type.headlineSmall)
                Text(
                    copy.text("sharedReadingPollBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Text(
                sharedReadingVoteCount(copy, language, poll.totalVotes),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (canManage) {
                Box {
                    BookclubIconButton(icon = Icons.Outlined.MoreHoriz, contentDescription = copy.text("clubMoreActions", language), enabled = !isMutating, onClick = { menuOpen = true })
                    DropdownMenu(menuOpen, onDismissRequest = { menuOpen = false }) {
                        BookclubDropdownMenuItem(label = copy.text("sharedReadingChooseManual", language), onClick = { menuOpen = false; onChooseManual() })
                        BookclubDropdownMenuItem(label = copy.text("sharedReadingCancelPoll", language), destructive = true, onClick = { menuOpen = false; onCancel() })
                    }
                }
            }
        }

        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            poll.options.forEach { option ->
                val book = booksById[option.clubBookId]
                val isSelected = poll.viewerVoteClubBookId == option.clubBookId
                val foreground = if (isSelected) {
                    BookclubThemeValues.colors.onPrimaryFixedVariant
                } else {
                    BookclubThemeValues.colors.onSurface
                }
                val optionShape = RoundedCornerShape(BookclubRadius.input)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { selected = isSelected }
                        .bookclubSelectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            enabled = canVote && !isMutating && !isSelected,
                            shape = optionShape,
                            onClick = { onVote(option.clubBookId) },
                        ),
                    shape = optionShape,
                    color = if (isSelected) {
                        BookclubThemeValues.colors.primaryFixed
                    } else {
                        BookclubThemeValues.colors.surfaceContainerLow
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BookclubSpace.minimumTouchTarget)
                            .padding(BookclubSpace.stackSm),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (book == null) {
                            BookclubCoverPlaceholder(width = BookclubCoverMetric.smallWidth)
                        } else {
                            BookclubCover(
                                book.book.title,
                                book.book.normalizedCoverUrl,
                                width = BookclubCoverMetric.smallWidth,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        ) {
                            Text(
                                book?.book?.title ?: copy.text("sharedReadingBookFallback", language),
                                style = BookclubThemeValues.type.labelBold,
                                color = foreground,
                            )
                            Text(
                                sharedReadingVoteCount(copy, language, option.voteCount),
                                style = BookclubThemeValues.type.labelSmall,
                                color = foreground,
                            )
                        }
                        if (isSelected) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = foreground,
                                    modifier = Modifier.size(BookclubIconSize.medium),
                                )
                                Text(
                                    copy.text("sharedReadingPollYourVote", language),
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = foreground,
                                )
                            }
                        } else {
                            SelectionIcon(SelectionGlyph.Radio, BookclubThemeValues.colors.outlineVariant)
                        }
                    }
                }
            }
        }


    }
}

private fun sharedReadingVoteCount(
    copy: ProductCopy,
    language: ProductLanguage,
    count: Int,
): String = copy.text(
    "sharedReadingPollVoteCount",
    language,
    variant = if (count == 1) 1 else 2,
    parameters = mapOf("count" to count.toString()),
)

@Composable
internal fun SharedReadingWaitingCard(
    copy: ProductCopy,
    language: ProductLanguage,
    allowsMotion: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "shared-reading-waiting")
    val rotation by transition.animateFloat(
        initialValue = BookclubLayout.transparentAlpha,
        targetValue = BookclubMotion.waitingHalfTurn,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = BookclubMotion.waitingMillis,
                easing = BookclubMotion.pressEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shared-reading-hourglass",
    )
    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(BookclubSpace.controlHeightMd)
                    .background(BookclubThemeValues.colors.primaryTint10, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.HourglassBottom,
                    contentDescription = null,
                    modifier = Modifier
                        .size(BookclubIconSize.extraLarge)
                        .graphicsLayer { rotationZ = if (allowsMotion) rotation else 0f },
                    tint = BookclubThemeValues.colors.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(copy.text("sharedReadingWaitingTitle", language), style = BookclubThemeValues.type.headlineSmall)
                Text(
                    copy.text("sharedReadingWaitingBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun SharedReadingPollSetupDialog(
    books: List<ClubBook>, isMutating: Boolean, copy: ProductCopy, language: ProductLanguage,
    error: String? = null, onConfirm: (List<String>) -> Unit, onDismiss: () -> Unit,
) {
    val candidates = sharedReadingPollCandidates(books)
    SharedReadingSelectionSheet(
        copy, language, isMutating, onDismiss,
        footer = {
            BookclubButton(copy.text("sharedReadingPollOpenAction", language), enabled = candidates.size >= 2 && !isMutating, isLoading = isMutating, onClick = { onConfirm(candidates.map(ClubBook::id)) })
        },
    ) {
        SharedReadingPollSetupContent(candidates, copy, language, error)
    }
}

@Composable
internal fun SharedReadingPollSetupContent(candidates: List<ClubBook>, copy: ProductCopy, language: ProductLanguage, error: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("sharedReadingPollSetupTitle", language), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(copy.text("sharedReadingPollSetupBody", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (error != null) BookclubNotice(error, true)
        if (candidates.size < 2) BookclubNotice(copy.text("sharedReadingPollNeedsBooks", language), false)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            candidates.forEach { SharedReadingBookOption(it) }
        }
    }
}

@Composable
private fun ClubBooksSection(
    snapshot: ClubSnapshot,
    library: List<LibraryEntry>,
    capabilities: ClubCapabilities,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val orderedBooks = snapshot.books.sortedBy {
        if (it.state == "available") 0 else if (it.state == "archived") 2 else if (it.state == "past_read") 3 else 1
    }
    val currentBooks = orderedBooks.filter { it.state != "past_read" }
    val pastBooks = orderedBooks.filter { it.state == "past_read" }
    val presentation = clubBookCollectionPresentation(currentBooks.size)

    if (orderedBooks.isEmpty()) {
        if (capabilities.canAddBook || capabilities.canAddPastRead) {
            BookclubEmptyState(
                title = copy.text("clubNoBooksTitle", language),
                body = copy.text("clubNoBooks", language),
                icon = Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.cobalt,
                action = copy.text("clubAddBookAction", language),
                onAction = { actions.showSheet(ProductSheet.ClubBookPicker(snapshot.club.id)) },
            )
        } else {
            // intentionally no CTA: read-only Club members cannot add a book.
            BookclubEmptyState(
                title = copy.text("clubNoBooksTitle", language),
                body = copy.text("clubNoBooks", language),
                icon = Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.cobalt,
            )
        }
        return
    }

    val latestByMember = latestOpenReadings(snapshot.readings)
    val counts = latestByMember.values.groupingBy(ClubReading::clubBookId).eachCount()
    val leaderId = counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()?.key

    if (currentBooks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(copy.text("clubAddBookMode", language))
            when (presentation) {
                ClubBookCollectionPresentation.Empty -> Unit
                ClubBookCollectionPresentation.Single -> ClubBookRowCard(
                    snapshot = snapshot,
                    book = currentBooks.first(),
                    library = library,
                    capabilities = capabilities,
                    isMutating = isMutating,
                    counts = counts,
                    leaderId = leaderId,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
                ClubBookCollectionPresentation.Deck -> {
                    ClubBookDeckCard(
                        books = currentBooks,
                        totalBookCount = currentBooks.size,
                        copy = copy,
                        language = language,
                        onOpen = { actions.showSheet(ProductSheet.ClubBooks(snapshot.club.id)) },
                    )
                }
            }
        }
    }

    if (pastBooks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(
                title = copy.text("clubPastReadsTitle", language),
                count = pastBooks.size,
            )
            pastBooks.forEach { book ->
                ClubBookRowCard(
                    snapshot = snapshot,
                    book = book,
                    library = library,
                    capabilities = capabilities,
                    isMutating = isMutating,
                    counts = counts,
                    leaderId = leaderId,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
            }
        }
    }
}

@Composable
internal fun ClubBookDeckCard(
    books: List<ClubBook>,
    totalBookCount: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
) {
    val title = copy.text("clubBooksTitle", language)
    val countLabel = copy.text(
        "clubBookCount",
        language,
        variant = if (totalBookCount == 1) 1 else 2,
        parameters = mapOf("count" to totalBookCount.toString()),
    )
    val actionLabel = copy.text("clubBookDrawerOpenAction", language)

    BookclubCard(
        modifier = Modifier.semantics {
            contentDescription = "$title, $countLabel"
        },
        onClick = onOpen,
        onClickLabel = actionLabel,
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BookclubBookDeck.cardHeight)
                .clearAndSetSemantics {},
        ) {
            ClubBookDeckArtwork(books = books)

            ClubBookDeckArtwork(
                books = books,
                modifier = Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                BookclubBookDeck.blendMaskMidStop to
                                    Color.Black.copy(alpha = BookclubBookDeck.blendMaskMidAlpha),
                                1f to Color.Black,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .blur(BookclubBookDeck.blendBlurRadius),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(BookclubBookDeck.blendHeight)
                    .background(
                        Brush.verticalGradient(
                            0f to BookclubThemeValues.colors.surfaceContainerLowest.copy(alpha = 0f),
                            BookclubBookDeck.blendSurfaceSoftStop to
                                BookclubThemeValues.colors.surfaceContainerLowest.copy(
                                    alpha = BookclubBookDeck.blendSurfaceSoftAlpha
                                ),
                            BookclubBookDeck.blendSurfaceSolidStop to
                                BookclubThemeValues.colors.surfaceContainerLowest,
                            1f to BookclubThemeValues.colors.surfaceContainerLowest,
                        )
                    ),
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.cardPadding)
                    .padding(bottom = BookclubSpace.stackMd),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    countLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurface,
                )
                Text(
                    actionLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        }
    }
}

@Composable
private fun ClubBookDeckArtwork(
    books: List<ClubBook>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BookclubBookDeck.cardHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
        books.forEachIndexed { index, book ->
            BookclubCover(
                title = book.book.title,
                imageReference = book.book.normalizedCoverUrl,
                modifier = Modifier
                    .zIndex(BookclubBookDeck.zIndex(index, books.size))
                    .offset(x = BookclubBookDeck.horizontalOffset(index, books.size))
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleX = BookclubBookDeck.scale(index, books.size)
                        scaleY = BookclubBookDeck.scale(index, books.size)
                        rotationZ = BookclubBookDeck.rotation(index, books.size)
                    },
                width = BookclubCoverMetric.largeWidth,
            )
        }
    }
}

@Composable
internal fun ClubBookRowCard(
    snapshot: ClubSnapshot,
    book: ClubBook,
    library: List<LibraryEntry>,
    capabilities: ClubCapabilities,
    isMutating: Boolean,
    counts: Map<String, Int>,
    leaderId: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    modifier: Modifier = Modifier,
    isGrid: Boolean = false,
    onOpen: (() -> Unit)? = null,
) {
    val viewerRows = snapshot.readings.filter {
        it.clubMembershipId == snapshot.club.viewerMembership?.id && it.clubBookId == book.id
    }
    val active = viewerRows.firstOrNull(ClubReading::isOpen)
    val latest = viewerRows.maxByOrNull { it.startedAt.orEmpty() }
    val personalStatus = library.firstOrNull {
        it.book.source == book.book.source &&
            (it.book.id == book.book.id ||
                (!it.book.externalId.isNullOrBlank() && it.book.externalId == book.book.externalId))
    }?.status
    val participation = clubBookParticipationPresentation(book.state, active, latest, personalStatus)
    val badge = when (participation.status) {
        ClubBookParticipationStatus.Archived ->
            copy.text("clubArchivedBook", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.PastRead ->
            copy.text("clubReadingFinished", language) to BookclubStatusBadgeTone.Progress
        ClubBookParticipationStatus.Unavailable ->
            copy.text("clubBookStateUnavailable", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.Pending ->
            copy.text("sharedReadingPending", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.NotStarted ->
            copy.text("clubBookNotStarted", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.Reading ->
            copy.text("clubReadingNow", language) to BookclubStatusBadgeTone.Progress
        ClubBookParticipationStatus.Paused ->
            copy.text("clubReadingPaused", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.Read ->
            copy.text("clubReadingRead", language) to BookclubStatusBadgeTone.Primary
        ClubBookParticipationStatus.Abandoned ->
            copy.text("clubReadingAbandoned", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.Withdrawn ->
            copy.text("clubReadingWithdrawn", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.UnknownOutcome ->
            copy.text("clubReadingUnavailable", language) to BookclubStatusBadgeTone.Neutral
    }
    val readerCount = counts[book.id] ?: 0
    BookclubCard(
        modifier = modifier.then(if (leaderId == book.id) {
            Modifier.border(
                BookclubRadius.ghostBorder,
                BookclubThemeValues.colors.primary,
                RoundedCornerShape(BookclubRadius.card),
            )
        } else {
            Modifier
        }),
        onClick = onOpen ?: { actions.openDetail(AppRoute.ClubBook(snapshot.club.id, book.id)) },
        contentPadding = if (isGrid) BookclubLibraryCardMetric.cardInset else BookclubSpace.cardPadding,
        contentSpacing = if (isGrid) BookclubLibraryCardMetric.contentGap else BookclubSpace.stackMd,
    ) {
        if (isGrid) {
            BookclubCover(
                book.book.title,
                book.book.normalizedCoverUrl,
                modifier = Modifier.padding(horizontal = BookclubLibraryCardMetric.coverInlineInset),
                fillsWidth = true,
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.metadataGap)) {
                Text(
                    book.book.title,
                    style = BookclubThemeValues.type.labelBold,
                    maxLines = BookclubLibraryCardMetric.titleLineCount,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    book.book.authorLine,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = BookclubLibraryCardMetric.authorLineCount,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookclubStatusBadge(badge.first, tone = badge.second)
                if (readerCount > 0) {
                    Text(
                        copy.text(
                            "clubReadingNowCount",
                            language,
                            variant = if (readerCount == 1) 1 else 2,
                            parameters = mapOf("count" to readerCount.toString()),
                        ),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (leaderId == book.id) {
                BookclubFlameMark(copy.text("clubMostReaders", language))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.mediumWidth)
                Column(
                    Modifier.weight(1f).heightIn(min = BookclubCoverMetric.mediumWidth),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        Text(book.book.title, style = BookclubThemeValues.type.headlineSmall)
                        Text(
                            book.book.authorLine,
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = BookclubSpace.s1),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BookclubStatusBadge(badge.first, tone = badge.second)
                        if (readerCount > 0) {
                            Text(
                                copy.text(
                                    "clubReadingNowCount",
                                    language,
                                    variant = if (readerCount == 1) 1 else 2,
                                    parameters = mapOf("count" to readerCount.toString()),
                                ),
                                style = BookclubThemeValues.type.labelSmall,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (leaderId == book.id) {
                    BookclubFlameMark(copy.text("clubMostReaders", language))
                }
            }
        }
        if (
            capabilities.canStartReading &&
            snapshot.club.readingMode == "free_choice" &&
            !isMutating
        ) {
            when (participation.action) {
                ClubBookParticipationAction.Start -> BookclubButton(
                    copy.text("clubStartReading", language),
                    onClick = { actions.showSheet(ProductSheet.ClubReadingSetup(snapshot.club.id, book.id)) },
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Small,
                    fullWidth = false,
                )
                ClubBookParticipationAction.Resume -> if (latest != null) {
                    BookclubButton(
                        copy.text("clubResumeReading", language),
                        onClick = { actions.activateClubReading(snapshot.club.id, latest.id) },
                        variant = BookclubButtonVariant.Ghost,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                    )
                }
                null -> Unit
            }
        }
    }
}

internal data class ClubLeaderboardRow(
    val membershipId: String,
    val pages: Int,
)

internal data class ClubLeaderboardProjection(
    val scopes: List<ClubBook>,
    val rows: List<ClubLeaderboardRow>,
    val hasActiveReaders: Boolean,
) {
    fun displayedRank(index: Int): Int = if (hasActiveReaders) index + 1 else 0
}

internal fun clubLeaderboardProjection(
    books: List<ClubBook>,
    readings: List<ClubReading>,
    memberships: List<ClubMembership>,
    scope: String?,
): ClubLeaderboardProjection {
    val open = latestOpenReadings(readings).values.toList()
    val pagesByMember = open.filter { scope == null || it.clubBookId == scope }
        .groupBy(ClubReading::clubMembershipId)
        .mapValues { (_, values) -> values.sumOf { it.trackedPages ?: 0 } }
    val hasActiveReaders = pagesByMember.isNotEmpty()
    val rows = when {
        hasActiveReaders -> pagesByMember.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { ClubLeaderboardRow(membershipId = it.key, pages = it.value) }
        books.isEmpty() -> emptyList()
        else -> memberships
            .filter { it.state == "active" }
            .sortedBy(ClubMembership::id)
            .map { ClubLeaderboardRow(membershipId = it.id, pages = 0) }
    }
    return ClubLeaderboardProjection(
        scopes = books,
        rows = rows,
        hasActiveReaders = hasActiveReaders,
    )
}

@Composable
private fun ClubLeaderboard(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    val allBooksProjection = clubLeaderboardProjection(
        snapshot.books,
        snapshot.readings,
        snapshot.memberships,
        scope = null,
    )
    val scopeIds = allBooksProjection.scopes.mapTo(linkedSetOf(), ClubBook::id)
    var scope by remember(snapshot.club.id, scopeIds) { mutableStateOf<String?>(null) }
    if (scope != null && scope !in scopeIds) scope = null
    val projection = scope?.let {
        clubLeaderboardProjection(snapshot.books, snapshot.readings, snapshot.memberships, scope = it)
    } ?: allBooksProjection
    val scopes = projection.scopes
    if (scopes.size > 1) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            BookclubChip(copy.text("clubLeaderboardAll", language), scope == null, onClick = { scope = null })
            scopes.forEach { book ->
                BookclubChip(book.book.title, scope == book.id, onClick = { scope = book.id })
            }
        }
    }
    val pages = projection.rows
    if (scopes.isEmpty()) ClubEmptyRow(Icons.Outlined.EmojiEvents, copy.text("clubCompetitionEmpty", language))
    if (pages.isEmpty()) return
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        if (scopes.size == 1) {
            Text(
                scopes.first().book.title,
                modifier = Modifier.fillMaxWidth().padding(BookclubSpace.cardPaddingLg),
                style = BookclubThemeValues.type.headlineSmall,
            )
        }
        pages.forEachIndexed { index, row ->
            val membership = snapshot.memberships.firstOrNull { it.id == row.membershipId }
            val name = membership?.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
            val highlightsLeader = projection.hasActiveReaders && index == 0
            Box(modifier = Modifier.fillMaxWidth()) {
                if (highlightsLeader) {
                    Box(modifier = Modifier.matchParentSize()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(BookclubSpace.clubArtworkWidth)
                                .fillMaxHeight(),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.club_reading_book),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alpha = BookclubLayout.leaderboardFirstRankAlpha,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            0f to BookclubThemeValues.colors.surfaceContainerLowest,
                                            BookclubLayout.heroFadeStartFraction to Color.Transparent,
                                            1f to Color.Transparent,
                                        )
                                    )
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(
                        horizontal = BookclubSpace.cardPaddingLg,
                        vertical = BookclubSpace.stackSm,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                ) {
                    Box(modifier = Modifier.size(BookclubSpace.avatarDefault), contentAlignment = Alignment.CenterStart) {
                        Text(
                            "${projection.displayedRank(index)}",
                            modifier = Modifier.offset(x = -BookclubSpace.stackSm),
                            style = BookclubThemeValues.type.headlineMedium,
                            color = if (highlightsLeader) {
                                BookclubThemeValues.colors.primary.copy(alpha = BookclubLayout.leaderboardFirstRankAlpha)
                            } else {
                                BookclubThemeValues.colors.onSurfaceVariant.copy(alpha = BookclubLayout.leaderboardRankAlpha)
                            },
                        )
                        BookclubAvatar(name, null, membership?.user?.visibleImage, size = BookclubSpace.avatarDefault)
                    }
                    Text(
                        name,
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = if (highlightsLeader) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.onSurface,
                    )
                    Text(
                        copy.text("clubPages", language, parameters = mapOf("pages" to row.pages.toString())),
                        style = BookclubThemeValues.type.labelBold,
                        color = if (highlightsLeader) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.onSurface,
                    )
                }
            }
            if (index != pages.lastIndex) BookclubDivider()
        }
    }
}

@Composable
internal fun ClubMembersSection(
    snapshot: ClubSnapshot,
    capabilities: ClubCapabilities,
    copy: ProductCopy,
    language: ProductLanguage,
    viewerUserId: String?,
    actions: BookclubActions,
) {
    if (snapshot.memberships.isEmpty()) {
        ClubEmptyRow(Icons.Outlined.Groups, copy.text("clubNoMembers", language))
        return
    }
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        pressInteractionSource = pressInteractionSource,
    ) {
        snapshot.memberships.forEachIndexed { index, membership ->
            val name = membership.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
            val hasActions = capabilities.canManageMembers && membership.availableActions.orEmpty().any {
                it in setOf("promote", "demote", "block", "unblock", "remove")
            }
            val canReport = membership.id != snapshot.club.viewerMembership?.id &&
                (viewerUserId == null || membership.user?.id != viewerUserId)
            val isSelectable = hasActions || canReport
            Row(
                modifier = Modifier.fillMaxWidth().then(
                    if (isSelectable) {
                        Modifier.bookclubPress(
                            role = Role.Button,
                            interactionSource = pressInteractionSource,
                            showIndication = false,
                        ) {
                            actions.showSheet(ProductSheet.ClubMemberActions(snapshot.club.id, membership.id))
                        }
                    } else Modifier
                ).heightIn(min = BookclubSpace.s6 + BookclubSpace.stackSm).padding(
                    horizontal = BookclubSpace.cardPaddingLg,
                    vertical = BookclubSpace.stackSm,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            ) {
                BookclubAvatar(name, null, membership.user?.visibleImage, size = BookclubSpace.avatarDefault)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(
                        name,
                        style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                    if (membership.state != "active") {
                        Text(
                            copy.text("clubMemberBlocked", language),
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    }
                }
                BookclubStatusBadge(
                    membershipRole(copy, language, membership.role),
                    tone = BookclubStatusBadgeTone.Primary,
                )
                if (isSelectable) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(BookclubIconSize.medium),
                    )
                }
            }
            if (index != snapshot.memberships.lastIndex) BookclubDivider()
        }
    }
}

@Composable
private fun ClubReadingsSection(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    if (snapshot.readings.isEmpty()) {
        ClubEmptyRow(Icons.Outlined.AutoStories, copy.text("clubNoReadings", language))
        return
    }
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        snapshot.readings.forEachIndexed { index, reading ->
            val book = snapshot.books.firstOrNull { it.id == reading.clubBookId }
            val member = snapshot.memberships.firstOrNull { it.id == reading.clubMembershipId }
            Row(
                modifier = Modifier.fillMaxWidth().padding(BookclubSpace.cardPadding),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        book?.book?.title.orEmpty(),
                        style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                    Text(
                        listOfNotNull(
                            member?.user?.displayName(copy, language)?.takeIf(String::isNotBlank),
                            reading.trackedPages?.let {
                                copy.text("clubPages", language, parameters = mapOf("pages" to it.toString()))
                            },
                        ).joinToString(" · "),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                if (reading.outcome != null) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = clubReadingOutcome(copy, language, reading),
                        tint = BookclubThemeValues.colors.tertiary,
                        modifier = Modifier.size(BookclubIconSize.small),
                    )
                }
            }
            if (index != snapshot.readings.lastIndex) BookclubDivider()
        }
    }
}

@Composable
private fun ClubEmptyRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            Icon(icon, contentDescription = null, tint = BookclubThemeValues.colors.primary)
            Text(text, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}

internal data class ClubCapabilities(
    val canInvite: Boolean,
    val canManageInvitations: Boolean,
    val canManageBooks: Boolean,
    val canAddBook: Boolean,
    val canAddPastRead: Boolean,
    val canStartReading: Boolean,
    val canViewSharedReadingDetails: Boolean,
    val canSettings: Boolean,
    val canManageMembers: Boolean,
    val canDelete: Boolean,
    val canClose: Boolean,
    val canReopen: Boolean,
    val canLeave: Boolean,
    val canTransfer: Boolean,
) {
    val hasMenu: Boolean
        get() = canInvite || canManageInvitations || canAddBook || canAddPastRead || canSettings || canDelete ||
            canClose || canReopen || canLeave || canTransfer || canViewSharedReadingDetails
}

internal fun clubCapabilities(snapshot: ClubSnapshot): ClubCapabilities {
    val club = snapshot.club
    val viewer = club.viewerMembership
    val roster = viewer?.let { projection -> snapshot.memberships.filter { it.id == projection.id } }
    val coherent = roster?.singleOrNull()?.takeIf {
        it.role == viewer.role && it.state == viewer.state && viewer.role in setOf("owner", "admin", "member")
    }
    val active = coherent?.state == "active"
    val manager = coherent != null && active && coherent.role in setOf("owner", "admin")
    val open = club.state == "open"
    val candidates = if (viewer?.role == "owner" && viewer.state == "active") {
        snapshot.memberships.filter {
            it.id != viewer.id && it.availableActions?.contains("transfer_ownership") == true
        }
    } else emptyList()
    val canManageBooks = manager && open
    return ClubCapabilities(
        canInvite = active && manager && open,
        canManageInvitations = active && manager && open,
        canManageBooks = canManageBooks,
        canAddBook = canManageBooks && snapshot.bookPolicy?.isAtCapacity != true,
        canAddPastRead = canManageBooks,
        canStartReading = active && open,
        canViewSharedReadingDetails = active && club.state != "unknown" && coherent.role == "member",
        canSettings = active && open && "edit_club" in club.availableActions,
        canManageMembers = manager && open,
        canDelete = active && open && "delete_club" in club.availableActions,
        canClose = active && "close_club" in club.availableActions,
        canReopen = active && "reopen_club" in club.availableActions,
        canLeave = club.state != "unknown" && coherent?.state in setOf("active", "blocked") &&
            coherent?.availableActions?.contains("leave_club") == true,
        canTransfer = active && candidates.isNotEmpty(),
    )
}

internal fun latestOpenReadings(readings: List<ClubReading>): Map<String, ClubReading> = readings
    .filter(ClubReading::isOpen)
    .groupBy(ClubReading::clubMembershipId)
    .mapValues { (_, rows) ->
        rows.maxWithOrNull(compareBy<ClubReading>({ it.startedAt.orEmpty() }, { it.id }))!!
    }

private fun latestViewerReading(snapshot: ClubSnapshot?): ClubReading? {
    snapshot ?: return null
    val viewerId = snapshot.club.viewerMembership?.id ?: return null
    return latestOpenReadings(snapshot.readings)[viewerId]
}

/** ClubVault's contextual default is narrow only when this exact ClubBook is writable. */
internal fun defaultClubVaultNoteAudience(
    options: List<ClubBookAudienceOption>,
    currentClubBookId: String,
): UserBookAnnotationAudience = if (options.any { it.clubBookId == currentClubBookId }) {
    UserBookAnnotationAudience.selectedClubs(listOf(currentClubBookId))
} else {
    UserBookAnnotationAudience.AllClubs
}

private fun membershipRole(copy: ProductCopy, language: ProductLanguage, role: String): String = copy.text(
    "clubMemberRole",
    language,
    variant = when (role) { "owner" -> 1; "admin" -> 2; else -> 3 },
)

private fun clubReadingOutcome(copy: ProductCopy, language: ProductLanguage, reading: ClubReading): String = copy.text(
    when (reading.outcome) {
        null -> "clubReading"
        "read", "completed" -> "clubReadingRead"
        "abandoned" -> "clubReadingAbandoned"
        "withdrawn" -> "clubReadingWithdrawn"
        else -> "clubReadingUnavailable"
    },
    language,
)

@Composable
fun ClubVaultScreen(
    clubId: String,
    clubBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val book = snapshot?.books?.firstOrNull { it.id == clubBookId }
    val key = "$clubId:$clubBookId"
    val shared = state.product.clubs.sharedEntries[key]
    LaunchedEffect(clubId, clubBookId, snapshot?.club?.readingMode) {
        actions.loadClub(clubId, false)
        actions.loadSharedClubBook(clubId, clubBookId)
        if (snapshot?.club?.readingMode == "shared_reading") {
            actions.loadSharedReadingRounds(clubId)
        }
    }
    if (book == null) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
        ) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            if (clubId in state.product.clubs.loadingClubIds || (snapshot == null && state.product.clubs.detailErrors[clubId] == null)) {
                ClubVaultLoadingState(copy.text("clubVaultLoading", language))
            } else {
                BookclubEmptyState(
                    copy.text("clubLoadFailedTitle", language),
                    copy.text("clubLoadFailed", language),
                    Icons.Outlined.AutoStories,
                    accent = BookclubThemeValues.accents.lagoon,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadClub(clubId, true) },
                )
            }
        }
        return
    }
    val local = state.product.library.entries.firstOrNull {
        (it.book.source == book.book.source && it.book.id == book.book.id) ||
            (it.book.source == book.book.source &&
                !it.book.externalId.isNullOrBlank() &&
                it.book.externalId == book.book.externalId)
    }
    var noteEditorRequested by remember(clubId, clubBookId, local?.id) { mutableStateOf(false) }
    var vaultTab by remember(clubId, clubBookId) { mutableStateOf(AnnotationKind.NOTE) }
    var allEntriesOpen by remember(clubId, clubBookId) { mutableStateOf(false) }
    var requestedKind by remember(clubId, clubBookId, local?.id) { mutableStateOf(AnnotationKind.NOTE) }
    val audienceOptionsLoaded = local?.id?.let {
        state.product.library.annotationAudienceOptions.containsKey(it)
    } == true
    val audienceOptionsLoading = local?.id?.let {
        it in state.product.library.annotationAudienceLoadingIds
    } == true
    LaunchedEffect(
        noteEditorRequested,
        local?.id,
        local?.userBook?.annotations,
        audienceOptionsLoaded,
        audienceOptionsLoading,
        state.product.clubs.isLoadingList,
        state.product.clubs.summaries.size,
    ) {
        val entry = local ?: return@LaunchedEffect
        if (!noteEditorRequested || entry.userBook.annotations == null) return@LaunchedEffect
        if (!audienceOptionsLoaded && !audienceOptionsLoading &&
            !(state.product.clubs.isLoadingList && state.product.clubs.summaries.isEmpty())
        ) {
            actions.loadAnnotationAudienceOptions(entry.id, false)
            return@LaunchedEffect
        }
        if (audienceOptionsLoaded && !audienceOptionsLoading) {
            noteEditorRequested = false
            val existingReview = entry.reviewAnnotation
            actions.showSheet(
                if (requestedKind == AnnotationKind.REVIEW && existingReview != null) {
                    ProductSheet.NoteEditor(
                        entry.id, clubId, clubBookId,
                        kind = AnnotationKind.REVIEW,
                        editingAnnotationId = existingReview.annotationId,
                        initialText = existingReview.text.orEmpty(),
                    )
                } else {
                    ProductSheet.NoteEditor(entry.id, clubId, clubBookId, kind = requestedKind)
                },
            )
        }
    }
    val viewerReading = if (book.state == "past_read") {
        null
    } else {
        snapshot.readings.filter {
            it.clubMembershipId == snapshot.club.viewerMembership?.id && it.clubBookId == clubBookId && it.isOpen
        }.maxByOrNull { it.startedAt.orEmpty() }
    }
    val viewerPendingReading = if (book.state == "past_read") {
        null
    } else {
        snapshot.readings.firstOrNull {
            it.clubMembershipId == snapshot.club.viewerMembership?.id &&
                it.clubBookId == clubBookId &&
                it.isPending &&
                it.outcome == null
        }
    }
    val needsSharedReadingSelection = snapshot.club.readingMode == "shared_reading" &&
        snapshot.club.state == "open" &&
        snapshot.club.viewerMembership?.state == "active" &&
        viewerPendingReading != null
    // An accepted ClubReading is already linked to a server-side personal record.
    // Until that record is present in the local projection, page editing could
    // create a second unlinked reading from this vault.
    val needsLibraryHydration = viewerReading != null && local?.currentRecord == null
    val libraryProjectionUnavailable = local == null && (
        state.product.library.isInitialLoad ||
            state.product.library.isLoading ||
            state.product.library.libraryLoadFailed
        )
    val libraryAddKey = book.book.externalId
    val isAddingToLibrary = state.product.library.addingExternalBookId == libraryAddKey
    val canManage = clubCapabilities(snapshot).canManageBooks
    var menuOpen by remember(clubId, clubBookId) { mutableStateOf(false) }
    val viewerMembershipId = snapshot.club.viewerMembership?.id
    val viewerTrackedPages = viewerReading?.trackedPages

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        isRefreshing = (clubId in state.product.clubs.loadingClubIds ||
            key in state.product.clubs.sharedLoadingKeys) && shared != null,
        onRefresh = {
            actions.loadClub(clubId, true)
            actions.loadSharedClubBook(clubId, clubBookId)
        },
    ) {
        BookclubBackHeader(
            copy.text("backAction", language),
            actions.closeDetail,
            trailing = if (canManage && book.state in setOf("available", "archived", "past_read")) {
                {
                    Box {
                        BookclubIconButton(
                            icon = Icons.Outlined.MoreHoriz,
                            contentDescription = copy.text("clubMoreActions", language),
                            onClick = { menuOpen = true },
                            enabled = !state.product.clubs.isMutating,
                        )
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (book.state == "available") {
                                if (snapshot.club.readingMode != "shared_reading") {
                                    BookclubDropdownMenuItem(
                                        label = copy.text("clubBookFinishAction", language),
                                        onClick = {
                                            menuOpen = false
                                            actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "finish"))
                                        },
                                    )
                                    BookclubDropdownMenuItem(
                                        label = copy.text("clubBookGraceAction", language),
                                        onClick = {
                                            menuOpen = false
                                            actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "grace"))
                                        },
                                    )
                                }
                                BookclubDropdownMenuItem(
                                    label = copy.text("clubBookArchiveAction", language),
                                    onClick = {
                                        menuOpen = false
                                        actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "archive"))
                                    },
                                )
                            } else {
                                BookclubDropdownMenuItem(
                                    label = copy.text("clubBookUnarchiveAction", language),
                                    onClick = {
                                        menuOpen = false
                                        actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "unarchive"))
                                    },
                                )
                            }
                            BookclubDropdownMenuItem(
                                label = copy.text("clubBookDeleteAction", language),
                                icon = Icons.Outlined.Delete,
                                destructive = true,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "delete"))
                                },
                            )
                        }
                    }
                }
            } else null,
        )

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.heroWidth)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(book.book.title, style = BookclubThemeValues.type.headlineMedium)
                    Text(
                        book.book.authorLine,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    if (book.state == "archived") BookclubStatusBadge(copy.text("clubArchivedBook", language))
                    else if (book.state == "past_read") BookclubStatusBadge(
                        copy.text("clubReadingFinished", language),
                        tone = BookclubStatusBadgeTone.Progress,
                    )
                    else if (book.state != "available") BookclubStatusBadge(copy.text("clubBookStateUnavailable", language))
                }
            }

            // Everything the reader can do with this book is one group, so it stacks on
            // the component rhythm rather than the page-section rhythm that separates the
            // header, the verdict, and the vault. Hierarchy stays in the variants: at most
            // one solid action leads and its alternative sits directly beneath it.
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                if (needsSharedReadingSelection) {
                    BookclubButton(
                        copy.text("sharedReadingLinkProgress", language),
                        onClick = { actions.openDetail(AppRoute.SharedReading(clubId)) },
                        variant = BookclubButtonVariant.Solid,
                        size = BookclubButtonSize.Large,
                    )
                }

                if (libraryProjectionUnavailable) {
                    if (state.product.library.isInitialLoad || state.product.library.isLoading) {
                        Text(
                            copy.text("libraryLoading", language),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    } else {
                        BookclubNotice(copy.text("libraryLoadFailed", language), true)
                        BookclubButton(
                            copy.text("libraryRetry", language),
                            onClick = { actions.loadProduct(true) },
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                            enabled = !state.product.library.isLoading,
                        )
                    }
                } else if (needsLibraryHydration) {
                    // A confirmed Club reading already has a server-owned personal
                    // record. If the library refresh missed that row, never offer Add
                    // or a page action that could create a second unlinked record.
                    BookclubNotice(copy.text("libraryLoadFailed", language), true)
                    BookclubButton(
                        copy.text("libraryRetry", language),
                        onClick = { actions.loadProduct(true) },
                        variant = BookclubButtonVariant.Tonal,
                        size = BookclubButtonSize.Medium,
                        enabled = !state.product.library.isLoading,
                    )
                } else if (local == null) {
                    Text(
                        copy.text("clubVaultPersonalEditBody", language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    state.product.library.externalBookAddError?.let { BookclubNotice(it, true) }
                    BookclubButton(
                        copy.text(
                            if (isAddingToLibrary) "clubVaultAddingToLibrary" else "clubVaultAddToLibrary",
                            language,
                        ),
                        onClick = {
                            libraryAddKey?.let { externalId ->
                                actions.addClubBookToLibrary(book.book.source, externalId)
                            }
                        },
                        variant = if (needsSharedReadingSelection) {
                            BookclubButtonVariant.Tonal
                        } else {
                            BookclubButtonVariant.Solid
                        },
                        size = if (needsSharedReadingSelection) {
                            BookclubButtonSize.Medium
                        } else {
                            BookclubButtonSize.Large
                        },
                        isLoading = isAddingToLibrary,
                        enabled = !isAddingToLibrary && !libraryAddKey.isNullOrBlank(),
                    )
                }

                if (!needsSharedReadingSelection && !needsLibraryHydration) {
                    local?.let { entry ->
                        val isTerminal = entry.currentRecord?.readingStatus in setOf(
                            ReadingStatus.Completed,
                            ReadingStatus.Abandoned,
                        )
                        BookclubCard(
                            onClick = {
                                if (isTerminal) {
                                    actions.openDetail(AppRoute.PersonalBook(entry.id))
                                } else {
                                    actions.showSheet(ProductSheet.Page(entry.id))
                                }
                            },
                            containerColor = BookclubThemeValues.colors.tertiaryTint10,
                            contentPadding = BookclubSpace.cardPadding,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                                BookclubProgressDial(
                                    entry.fraction,
                                    entry.currentRecord?.let { "${(entry.fraction * 100).roundToInt()}%" },
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
                                    Text(
                                        copy.text(if (entry.currentRecord == null) "bookStartPrompt" else "bookUpdatePrompt", language),
                                        style = BookclubThemeValues.type.headlineSmall,
                                    )
                                    if (entry.currentRecord != null) {
                                        Text(
                                            copy.text(
                                                "homePageOf",
                                                language,
                                                parameters = mapOf("page" to entry.currentPage.toString(), "total" to entry.pageCount.toString()),
                                            ),
                                            style = BookclubThemeValues.type.bodyMedium,
                                            color = BookclubThemeValues.colors.onSurfaceVariant,
                                        )
                                    }
                                }
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(BookclubIconSize.small),
                                    tint = BookclubThemeValues.colors.tertiary,
                                )
                            }
                        }
                    }
                }

                // The page sheet opens from the progress card above, so its failure belongs
                // inside the same group instead of a page-section away from what failed.
                state.product.library.operationErrors[local?.id]?.let { BookclubNotice(it, true) }
            }

            if (viewerReading != null) {
                BookclubButton(
                    copy.text("clubRemoveReadingAction", language),
                    onClick = { actions.showSheet(ProductSheet.ClubReadingWithdrawal(clubId, viewerReading.id)) },
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Small,
                    fullWidth = false,
                    enabled = !state.product.clubs.isMutating,
                )
            }

            local?.let { entry ->
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubVaultPersonalRatingTitle", language))
                    BookclubRating(
                        value = entry.userBook.rating,
                        accessibilityValue = copy.text("clubVaultPersonalRatingTitle", language),
                        onChange = if (entry.id in state.product.library.mutatingIds) null else { rating ->
                            actions.setBookRating(entry.id, rating)
                        },
                    )
                }
            }

            if (shared != null || state.product.clubs.sharedErrors[key] == null) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubVaultVerdictTitle", language))
                    val ratings = shared.orEmpty().mapNotNull(SharedClubBookEntry::rating) +
                        listOfNotNull(local?.userBook?.rating)
                    if (shared == null && state.product.clubs.sharedErrors[key] == null) {
                        ClubVaultVerdictLoading()
                    } else {
                        ClubVerdict(ratings, copy, language)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                val hasOwnReview = local?.reviewAnnotation != null
                BookclubSectionTitle(
                    title = copy.text("bookNotesTitle", language),
                    leadingIcon = Icons.Outlined.FormatQuote,
                    leadingIconSize = BookclubIconSize.large,
                    leadingIconTint = BookclubThemeValues.grades.goldDeep,
                    actionLabel = local?.let {
                        copy.text(
                            when {
                                vaultTab == AnnotationKind.NOTE -> "clubVaultAddNote"
                                hasOwnReview -> "bookEditReviewShort"
                                else -> "clubVaultAddReview"
                            },
                            language,
                        )
                    },
                    onAction = local?.let { entry ->
                        {
                            requestedKind = vaultTab
                            noteEditorRequested = true
                            if (entry.userBook.annotations == null) {
                                actions.loadUserBookAnnotations(entry.id, entry.notesLoadFailed)
                            } else {
                                actions.loadAnnotationAudienceOptions(entry.id, false)
                            }
                        }
                    },
                )
                AnnotationKindTabs(
                    selected = vaultTab,
                    onSelect = { vaultTab = it },
                    noteLabel = copy.text("bookTabNotes", language),
                    reviewLabel = copy.text("bookTabReviews", language),
                    modifier = Modifier.testTag("club.annotations.tab"),
                )
                local?.let { entry ->
                    if (noteEditorRequested && entry.userBook.annotations == null) {
                        if (entry.notesLoadFailed) {
                            BookclubNotice(copy.text("bookLoadFailed", language), true)
                            BookclubButton(
                                copy.text("libraryRetry", language),
                                onClick = {
                                    noteEditorRequested = true
                                    actions.loadUserBookAnnotations(entry.id, true)
                                },
                                variant = BookclubButtonVariant.Text,
                                fullWidth = false,
                            )
                        } else {
                            Text(
                                copy.text("bookNotesLoading", language),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                val sharedError = state.product.clubs.sharedErrors[key]
                when {
                    shared == null && sharedError == null ->
                        ClubVaultLoadingRows(copy.text("clubVaultLoading", language))
                    sharedError != null && shared == null -> BookclubNotice(sharedError, true)
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                            sharedError?.let { BookclubNotice(it, true) }
                            val inTab = shared.orEmpty().filter { entry ->
                                if (vaultTab == AnnotationKind.REVIEW) {
                                    entry.visibleAnnotations.any { it.isReview }
                                } else {
                                    true
                                }
                            }
                            if (inTab.isEmpty()) {
                                val reviews = vaultTab == AnnotationKind.REVIEW
                                BookclubEmptyState(
                                    copy.text(if (reviews) "clubVaultReviewsEmptyTitle" else "clubVaultEmptyTitle", language),
                                    copy.text(if (reviews) "clubVaultReviewsEmptyBody" else "clubVaultEmptyBody", language),
                                    if (reviews) Icons.Outlined.StarOutline else Icons.Outlined.FormatQuote,
                                    accent = if (reviews) BookclubThemeValues.accents.lagoon else BookclubThemeValues.accents.amber,
                                    action = local?.let {
                                        copy.text(
                                            when {
                                                !reviews -> "clubVaultAddNote"
                                                hasOwnReview -> "bookEditReviewShort"
                                                else -> "clubVaultAddReview"
                                            },
                                            language,
                                        )
                                    },
                                    onAction = local?.let { entry ->
                                        {
                                            requestedKind = vaultTab
                                            noteEditorRequested = true
                                            if (entry.userBook.annotations == null) {
                                                actions.loadUserBookAnnotations(entry.id, entry.notesLoadFailed)
                                            } else {
                                                actions.loadAnnotationAudienceOptions(entry.id, false)
                                            }
                                        }
                                    },
                                    actionVariant = BookclubButtonVariant.Ghost,
                                )
                            } else {
                                inTab.take(1).forEach {
                                    SharedVaultCard(
                                        entry = it,
                                        clubId = clubId,
                                        clubBookId = clubBookId,
                                        copy = copy,
                                        language = language,
                                        actions = actions,
                                        isViewer = it.membershipId == viewerMembershipId,
                                        viewerRating = local?.userBook?.rating,
                                        viewerTrackedPages = viewerTrackedPages,
                                        tab = vaultTab,
                                    )
                                }
                                if (inTab.size > 1) {
                                    BookclubButton(
                                        label = copy.text("bookViewMore", language),
                                        onClick = { allEntriesOpen = true },
                                        modifier = Modifier.testTag("club.annotations.view-more"),
                                        variant = BookclubButtonVariant.Tonal,
                                        size = BookclubButtonSize.Medium,
                                    )
                                }
                                if (allEntriesOpen) {
                                    ClubEntriesSheet(
                                        entries = inTab,
                                        clubId = clubId,
                                        clubBookId = clubBookId,
                                        copy = copy,
                                        language = language,
                                        actions = actions,
                                        viewerMembershipId = viewerMembershipId,
                                        viewerRating = local?.userBook?.rating,
                                        viewerTrackedPages = viewerTrackedPages,
                                        tab = vaultTab,
                                        onDismiss = { allEntriesOpen = false },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubSectionTitle(copy.text("reactionsTitle", language))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bookclubPress {
                            actions.openDetail(
                                AppRoute.Reactions(
                                    com.bookclub.app.core.product.ReactionsRoute(
                                        userBookId = local?.id,
                                        clubId = clubId,
                                        clubBookId = clubBookId,
                                        initialScope = com.bookclub.app.core.product.ReactionsScope.Club,
                                    ),
                                ),
                            )
                        }
                        .semantics {
                            this.role = Role.Button
                            contentDescription = copy.text("reactionsSeeAll", language)
                        },
                ) {
                    ClubReactionsCard(label = copy.text("reactionsSeeAll", language))
                }
            }
        }
    }
}

@Composable
internal fun ClubVaultLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
            BookclubSkeletonCover(BookclubCoverMetric.heroWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.bodyMedium, width = BookclubSpace.s6 * 2)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            ClubVaultVerdictLoading()
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 4)
            ClubVaultLoadingRows(label)
        }
    }
}

@Composable
internal fun ClubVaultVerdictLoading() {
    val type = BookclubThemeValues.type
    BookclubCard(contentSpacing = BookclubSpace.stackMd) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Bottom) {
            BookclubSkeletonLine(type.displayLarge, width = BookclubSpace.s6)
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 2)
            }
        }
        BookclubSkeletonLine(type.headlineSmall)
    }
}

@Composable
internal fun ClubVaultLoadingRows(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(2) {
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically) {
                    BookclubSkeletonCircle()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.bodyMedium)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                    }
                    BookclubSkeletonLine(type.headlineSmall, width = BookclubSpace.stackMd)
                }
                Column(Modifier.padding(BookclubSpace.stackSm)) {
                    BookclubSkeletonLine(type.bodyLarge)
                    BookclubSkeletonLine(type.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun ClubVerdict(ratings: List<Double>, copy: ProductCopy, language: ProductLanguage) {
    val average = if (ratings.isEmpty()) 0.0 else ratings.average()
    val spread = if (ratings.isEmpty()) 0.0 else ratings.max() - ratings.min()
    val variant = when {
        ratings.isEmpty() -> 1
        ratings.size == 1 -> 2
        spread == 0.0 -> 3
        spread >= 2.5 -> 4
        average >= 4.5 -> 5
        average >= 3.5 -> 6
        average >= 2.5 -> 7
        else -> 8
    }
    BookclubCard(
        contentPadding = BookclubSpace.cardPaddingLg,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        if (ratings.isEmpty()) {
            Text(
                copy.text("clubVaultUnrated", language),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    formatClubRating(average),
                    style = BookclubThemeValues.type.displayLarge,
                    color = vaultGradeColor(average.roundToInt().coerceIn(1, 5)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(copy.text("clubVaultOutOfFive", language), style = BookclubThemeValues.type.labelSmall)
                    Text(
                        copy.text(
                            "clubVaultVerdicts",
                            language,
                            variant = if (ratings.size == 1) 1 else 2,
                            parameters = mapOf("count" to ratings.size.toString()),
                        ),
                        style = BookclubThemeValues.type.labelBold,
                    )
                }
            }
        }
        Text(copy.text("clubVaultMood", language, variant = variant), style = BookclubThemeValues.type.headlineSmall)
        if (ratings.size >= 2) {
            val histogram = (1..5).map { rung -> ratings.count { it.roundToInt().coerceIn(1, 5) == rung } }
            val tallest = histogram.maxOrNull()?.coerceAtLeast(1) ?: 1
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.Bottom) {
                histogram.forEachIndexed { index, count ->
                    Column(
                        Modifier.weight(1f).clearAndSetSemantics {
                            contentDescription = copy.text(
                                "clubVaultStarCount",
                                language,
                                variant = if (count == 1) 1 else 2,
                                parameters = mapOf(
                                    "star" to (index + 1).toString(),
                                    "count" to count.toString(),
                                ),
                            )
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.height(BookclubSpace.minimumTouchTarget).fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(
                                    if (count == 0) {
                                        BookclubSpace.tightGap
                                    } else {
                                        BookclubSpace.minimumTouchTarget * (count.toFloat() / tallest)
                                    },
                                )
                                    .background(
                                        if (count == 0) BookclubThemeValues.colors.surfaceContainerHigh
                                        else vaultGradeColor(index + 1),
                                        RoundedCornerShape(BookclubRadius.small),
                                    )
                            )
                        }
                        Text("${index + 1}", style = BookclubThemeValues.type.labelSmall)
                    }
                }
            }
        }
    }
}

private const val CLUB_ENTRIES_PAGE_SIZE = 5

/** Every member's entry for the selected tab, five per page; the club page itself shows one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClubEntriesSheet(
    entries: List<SharedClubBookEntry>,
    clubId: String,
    clubBookId: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    viewerMembershipId: String?,
    viewerRating: Double?,
    viewerTrackedPages: Int?,
    tab: String,
    onDismiss: () -> Unit,
) {
    var page by remember { mutableStateOf(1) }
    val pageCount = maxOf(1, (entries.size + CLUB_ENTRIES_PAGE_SIZE - 1) / CLUB_ENTRIES_PAGE_SIZE)
    val current = page.coerceIn(1, pageCount)
    val scroll = rememberScrollState()
    var opened by remember { mutableStateOf<Pair<SharedClubBookEntry, String>?>(null) }
    LaunchedEffect(current) { scroll.scrollTo(0) }
    opened?.let { (openedEntry, annotationId) ->
        ModalBottomSheet(
            onDismissRequest = { opened = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.testTag("club.review.sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = BookclubSpace.containerMargin)
                    .padding(bottom = BookclubSpace.containerMargin),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            ) {
                Text(
                    copy.text("bookTabReviews", language),
                    modifier = Modifier.semantics { heading() },
                    style = BookclubThemeValues.type.headlineSmall,
                    color = BookclubThemeValues.colors.onSurface,
                )
                SharedVaultCard(
                    entry = openedEntry,
                    clubId = clubId,
                    clubBookId = clubBookId,
                    copy = copy,
                    language = language,
                    actions = actions,
                    isViewer = openedEntry.membershipId == viewerMembershipId,
                    viewerRating = viewerRating,
                    viewerTrackedPages = viewerTrackedPages,
                    tab = AnnotationKind.REVIEW,
                    fullReviewId = annotationId,
                )
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("club.entries.sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        ) {
            Text(
                copy.text(if (tab == AnnotationKind.REVIEW) "bookTabReviews" else "bookTabNotes", language),
                modifier = Modifier.semantics { heading() },
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            entries.drop((current - 1) * CLUB_ENTRIES_PAGE_SIZE).take(CLUB_ENTRIES_PAGE_SIZE).forEach {
                SharedVaultCard(
                    entry = it,
                    clubId = clubId,
                    clubBookId = clubBookId,
                    copy = copy,
                    language = language,
                    actions = actions,
                    isViewer = it.membershipId == viewerMembershipId,
                    viewerRating = viewerRating,
                    viewerTrackedPages = viewerTrackedPages,
                    tab = tab,
                    onOpenReview = { id -> opened = it to id },
                )
            }
            if (pageCount > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    Text(
                        copy.text(
                            "homePageOf",
                            language,
                            parameters = mapOf("page" to current.toString(), "total" to pageCount.toString()),
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("club.entries.page"),
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                        BookclubButton(
                            label = copy.text("communityNotesPreviousPage", language),
                            onClick = { page = current - 1 },
                            modifier = Modifier.weight(1f).testTag("club.entries.previous"),
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                            enabled = current > 1,
                        )
                        BookclubButton(
                            label = copy.text("communityNotesNextPage", language),
                            onClick = { page = current + 1 },
                            modifier = Modifier.weight(1f).testTag("club.entries.next"),
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                            enabled = current < pageCount,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedVaultCard(
    entry: SharedClubBookEntry,
    clubId: String,
    clubBookId: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    isViewer: Boolean,
    viewerRating: Double?,
    viewerTrackedPages: Int?,
    tab: String = AnnotationKind.NOTE,
    onOpenReview: ((String) -> Unit)? = null,
    fullReviewId: String? = null,
) {
    val reviewsTab = tab == AnnotationKind.REVIEW
    val name = entry.user.displayName(copy, language)
    val accent = BookclubThemeValues.accents.forKey(name)
    val displayedRating = if (isViewer) viewerRating else entry.rating
    val displayedTrackedPages = if (isViewer) viewerTrackedPages else entry.trackedPages
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubAvatar(name, null, entry.user.visibleImage, size = BookclubSpace.avatarDefault)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(
                    name,
                    style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                displayedTrackedPages?.let { trackedPages ->
                    Text(
                        copy.text("clubPages", language, parameters = mapOf("pages" to trackedPages.toString())),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
            when {
                displayedRating != null -> {
                    val rating = displayedRating
                    RatingMark(
                        rating,
                        copy.text(
                            "clubVaultRatingValue",
                            language,
                            parameters = mapOf("name" to name, "rating.formatted()" to formatClubRating(rating)),
                        ),
                    )
                }
                entry.visibleNotes.isEmpty() -> BookclubStatusBadge(
                    copy.text("clubVaultStillReading", language),
                    tone = BookclubStatusBadgeTone.Progress,
                )
                else -> NotesOnlyMark(copy.text("clubVaultNotesOnly", language))
            }
        }
        if (entry.notesRestricted) {
            BookclubNotice(copy.text("clubVaultNotesRestrictedNotice", language), false)
        }
        if (entry.annotations.isEmpty()) {
            if (!reviewsTab) entry.visibleNotes.forEach { VaultNote(it, accent.messageFill to accent.ink) }
        } else {
            entry.visibleAnnotations
                .filter { it.isReview == reviewsTab && (fullReviewId == null || it.annotationId == fullReviewId) }
                .forEach { annotation ->
                VaultNote(
                    text = requireNotNull(annotation.text),
                    colors = accent.messageFill to accent.ink,
                    clamps = reviewsTab && fullReviewId == null,
                    expandLabel = copy.text("bookViewMore", language),
                    onOpen = onOpenReview?.takeIf { reviewsTab }?.let { open -> { open(annotation.annotationId) } },
                    reportKey = annotation.annotationId.takeUnless { isViewer || fullReviewId != null },
                    reportLabel = copy.text("safetyReportNotesAction", language).takeUnless { isViewer || fullReviewId != null },
                    onReport = if (isViewer || fullReviewId != null) {
                        null
                    } else {
                        {
                            actions.reportSafetyConcern(
                                SafetyReportTarget.SharedNote(
                                    clubId = clubId,
                                    clubBookId = clubBookId,
                                    membershipId = entry.membershipId,
                                    annotationId = annotation.annotationId,
                                )
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun NotesOnlyMark(accessibilityLabel: String) {
    val tint = BookclubThemeValues.colors.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(BookclubIconSize.medium)
            .clearAndSetSemantics { contentDescription = accessibilityLabel }
            .drawWithContent {
                drawContent()
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.15f, size.height * 0.85f),
                    end = Offset(size.width * 0.85f, size.height * 0.15f),
                    strokeWidth = BookclubRadius.ghostBorder.toPx(),
                    cap = StrokeCap.Round,
                )
            },
    ) {
        Icon(
            imageVector = Icons.Outlined.StarOutline,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            tint = tint,
        )
    }
}

@Composable
private fun VaultNote(
    text: String,
    colors: Pair<Color, Color>?,
    label: String? = null,
    reportKey: String? = null,
    reportLabel: String? = null,
    onReport: (() -> Unit)? = null,
    clamps: Boolean = false,
    expandLabel: String? = null,
    onOpen: (() -> Unit)? = null,
) {
    var menuOpen by remember(reportKey) { mutableStateOf(false) }
    var expanded by remember(text) { mutableStateOf(false) }
    val canClamp = clamps && text.length > BookclubReviewMetric.clubClampCharacters
    val previewing = onOpen != null
    val shownText = if (previewing && text.length > BookclubReviewMetric.clubPreviewCharacters) {
        text.take(BookclubReviewMetric.clubPreviewCharacters).trimEnd()
    } else {
        text
    }
    Row(
        modifier = Modifier.fillMaxWidth().background(
            colors?.first ?: BookclubThemeValues.colors.surfaceContainerHigh,
            RoundedCornerShape(BookclubRadius.small),
        ).padding(BookclubSpace.stackSm),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            label?.let {
                Text(
                    it,
                    style = BookclubThemeValues.type.labelSmall,
                    color = colors?.second ?: BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Text(
                shownText,
                modifier = when {
                    previewing -> Modifier
                        .then(if (text.length > BookclubReviewMetric.clubPreviewCharacters) Modifier.bottomFade(BookclubReviewMetric.previewFadeHeight) else Modifier)
                        .clickable { onOpen?.invoke() }
                    canClamp && !expanded -> Modifier.clickable { expanded = true }
                    else -> Modifier
                },
                style = BookclubThemeValues.type.bodyLarge,
                color = colors?.second ?: BookclubThemeValues.colors.onSurface,
                maxLines = when {
                    previewing -> Int.MAX_VALUE
                    canClamp && !expanded -> BookclubReviewMetric.clubClampLines
                    else -> Int.MAX_VALUE
                },
                overflow = TextOverflow.Ellipsis,
            )
            if (canClamp && (previewing || !expanded) && expandLabel != null) {
                BookclubButton(
                    label = expandLabel,
                    onClick = { if (previewing) onOpen?.invoke() else expanded = true },
                    modifier = Modifier.testTag("club.review.view-more"),
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                )
            }
        }
        if (onReport != null && reportLabel != null) {
            Box {
                BookclubIconButton(
                    icon = Icons.Outlined.MoreHoriz,
                    contentDescription = reportLabel,
                    onClick = { menuOpen = true },
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    BookclubDropdownMenuItem(
                        label = reportLabel,
                        onClick = {
                            menuOpen = false
                            onReport()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingMark(rating: Double, accessibilityLabel: String) {
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = accessibilityLabel },
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
    ) {
        (1..5).forEach { star ->
            val fill = (rating - (star - 1)).coerceIn(0.0, 1.0)
            Icon(
                when {
                    fill >= 1.0 -> Icons.Filled.Star
                    fill >= 0.5 -> Icons.AutoMirrored.Filled.StarHalf
                    else -> Icons.Outlined.StarOutline
                },
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = if (fill > 0.0) vaultGradeColor(star) else BookclubThemeValues.colors.outlineVariant,
            )
        }
    }
}

@Composable
private fun vaultGradeColor(star: Int): Color = when (star) {
    1 -> BookclubThemeValues.grades.one
    2 -> BookclubThemeValues.grades.two
    3 -> BookclubThemeValues.grades.three
    4 -> BookclubThemeValues.grades.four
    else -> BookclubThemeValues.grades.goldDeep
}

@Composable
fun ClubInvitationsScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val rows = state.product.clubs.invitationRows[clubId]
    val snapshot = state.product.clubs.snapshots[clubId]
    val canRevoke = snapshot?.let(::clubCapabilities)?.canManageInvitations == true
    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadInvitations(clubId)
    }
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        isRefreshing = clubId in state.product.clubs.invitationLoadingClubIds && rows != null,
        onRefresh = { actions.loadInvitations(clubId) },
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Text(copy.text("clubInvitationsTitle", language), style = BookclubThemeValues.type.headlineLarge)
        val isLoading = clubId in state.product.clubs.invitationLoadingClubIds
        val loadNotice = state.product.clubs.invitationNotices[clubId]
        if (!rows.isNullOrEmpty() && loadNotice != null) {
            BookclubNotice(loadNotice, true)
        }
        when {
            rows == null && isLoading -> ClubInvitationsLoadingState(copy.text("clubInvitationsLoading", language))
            rows == null && loadNotice != null -> BookclubEmptyState(
                copy.text("clubInvitationsInitialFailed", language),
                copy.text("clubInvitationsInitialFailureBody", language),
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadInvitations(clubId) },
            )
            rows == null -> ClubInvitationsLoadingState(copy.text("clubInvitationsLoading", language))
            rows.isEmpty() && loadNotice != null -> BookclubEmptyState(
                copy.text("clubInvitationsRefreshFailedTitle", language),
                loadNotice,
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadInvitations(clubId) },
            )
            rows.isEmpty() -> BookclubEmptyState(
                // intentionally no CTA: invitation creation stays in the Club detail Invite action; this screen only lists and revokes invitations.
                copy.text("clubInvitationsEmptyTitle", language),
                copy.text("clubInvitationsEmptyBody", language),
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
            )
            else -> BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                rows.forEachIndexed { index, invitation ->
                    ClubInvitationRow(invitation, canRevoke, copy, language) {
                        actions.showSheet(ProductSheet.InvitationRevoke(clubId, invitation.id))
                    }
                    if (index != rows.lastIndex) BookclubDivider()
                }
            }
        }
    }
}

@Composable
internal fun ClubInvitationsLoadingState(label: String) {
    val type = BookclubThemeValues.type
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        repeat(3) { index ->
            Column(Modifier.fillMaxWidth().padding(BookclubSpace.cardPadding), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Box(Modifier.size(width = BookclubSpace.s6 * 2, height = BookclubSpace.badgeHeight).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubSkeletonLine(type.bodyMedium)
                    BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
                }
                Box(Modifier.height(BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.CenterStart) {
                    BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 2)
                }
            }
            if (index < 2) BookclubDivider()
        }
    }
}

@Composable
private fun ClubInvitationRow(
    invitation: ClubInvitation,
    canRevoke: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onRevoke: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(BookclubSpace.cardPadding),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        BookclubStatusBadge(
            invitationStatusLabel(invitation.status, copy, language),
            tone = invitationStatusTone(invitation.status),
        )
        Text(
            copy.text(
                "clubInvitationCreated",
                language,
                parameters = mapOf("date" to localizedDate(invitation.createdAt, language, copy)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
        )
        if (invitation.status in setOf("open", "expired")) {
            Text(
                copy.text(
                    "clubInvitationExpires",
                    language,
                    parameters = mapOf("date" to localizedDate(invitation.expiresAt, language, copy)),
                ),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        invitationStatusExplanation(invitation.status)?.let { key ->
            Text(copy.text(key, language), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (canRevoke && invitation.isOpen) {
            BookclubButton(
                copy.text("clubInvitationRevokeAction", language),
                onClick = onRevoke,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
            )
        }
    }
}

@Composable
fun OwnershipTransferScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    LaunchedEffect(clubId) { actions.loadClub(clubId, false) }
    if (snapshot == null) {
        BookclubPage(
            flow = BookclubPageFlow.Form,
            backdrop = PageBackdrop.None,
        ) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(copy.text("clubTransferOwnershipTitle", language), style = BookclubThemeValues.type.headlineLarge)
                Text(copy.text("clubTransferOwnershipSubtitle", language), style = BookclubThemeValues.type.bodyLarge, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            val error = state.product.clubs.detailErrors[clubId]
            if (error != null && clubId !in state.product.clubs.loadingClubIds) {
                BookclubEmptyState(
                    copy.text("clubLoadFailedTitle", language), error, Icons.Outlined.Groups,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadClub(clubId, true) },
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubTransferCandidatesTitle", language))
                    OwnershipTransferLoadingState(copy.text("clubLoading", language))
                }
            }
        }
        return
    }
    val viewer = snapshot.club.viewerMembership
    val candidates = if (viewer?.role == "owner" && viewer.state == "active") snapshot.memberships.filter {
        it.id != viewer.id && it.availableActions?.contains("transfer_ownership") == true
    } else emptyList()
    val selected = state.product.clubs.selectedTransferCandidate
    val preview = state.product.clubs.transferPreviews[clubId]
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text("clubTransferOwnershipTitle", language), style = BookclubThemeValues.type.headlineLarge)
            Text(
                copy.text("clubTransferOwnershipSubtitle", language),
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(copy.text("clubTransferCandidatesTitle", language))
            if (candidates.isEmpty()) {
                BookclubNotice(copy.text("clubTransferNoCandidates", language), false)
            } else {
                BookclubCard(
                    contentPadding = BookclubSpace.zero,
                    contentSpacing = BookclubSpace.zero,
                    pressInteractionSource = pressInteractionSource,
                ) {
                    candidates.forEachIndexed { index, membership ->
                        OwnershipCandidateRow(
                            membership,
                            membership.id == selected,
                            selected == membership.id && preview == null && !state.product.clubs.mutationFailed,
                            copy,
                            language,
                            pressInteractionSource,
                        ) { actions.previewOwnershipTransfer(clubId, membership.id) }
                        if (index != candidates.lastIndex) BookclubDivider()
                    }
                }
            }
        }
        when {
            state.product.clubs.mutationMessage != null && state.product.clubs.mutationFailed -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubNotice(state.product.clubs.mutationMessage, true)
                    if (selected != null) {
                        BookclubButton(
                            copy.text("clubTransferRetry", language),
                            onClick = {
                                if (preview?.eligible == true) actions.transferOwnership(clubId, selected)
                                else actions.previewOwnershipTransfer(clubId, selected)
                            },
                            variant = if (preview?.eligible == true) {
                                BookclubButtonVariant.Solid
                            } else {
                                BookclubButtonVariant.Text
                            },
                            size = if (preview?.eligible == true) {
                                BookclubButtonSize.Medium
                            } else {
                                BookclubButtonSize.Small
                            },
                            fullWidth = preview?.eligible == true,
                        )
                    }
                }
            }
            selected == null -> BookclubNotice(copy.text("clubTransferSelectHint", language), false)
            preview == null -> BookclubNotice(
                copy.text("clubTransferPreviewing", language),
                leading = BookclubNoticeLeading.Progress,
            )
            !preview.eligible -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubNotice(
                        copy.text(
                            when (preview.rejectionReason) {
                                "MEMBERSHIP_NOT_FOUND" -> "clubTransferMembershipNotFound"
                                "MEMBERSHIP_NOT_ACTIVE" -> "clubTransferMembershipNotActive"
                                "MEMBERSHIP_ROLE_CONFLICT" -> "clubTransferMembershipRoleConflict"
                                "USER_CLUB_LIMIT_REACHED" -> "clubTransferRejection"
                                else -> "clubTransferUnknownReason"
                            },
                            language,
                        ),
                        true,
                    )
                    if (preview.rejectionReason == "USER_CLUB_LIMIT_REACHED") {
                        preview.policy?.let { OwnershipPolicyLine(it, copy, language) }
                    }
                    BookclubButton(
                        copy.text("clubTransferRefresh", language),
                        onClick = { actions.previewOwnershipTransfer(clubId, selected) },
                        variant = BookclubButtonVariant.Text,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                    )
                }
            }
            else -> {
                BookclubNotice(copy.text("clubTransferEligible", language), false)
                preview.policy?.let { OwnershipPolicyLine(it, copy, language) }
                BookclubButton(
                    copy.text("clubTransferConfirm", language),
                    onClick = { actions.showSheet(ProductSheet.TransferConfirmation(clubId, selected)) },
                )
            }
        }
    }
}

@Composable
private fun OwnershipCandidateRow(
    membership: ClubMembership,
    selected: Boolean,
    previewing: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    pressInteractionSource: MutableInteractionSource,
    onSelect: () -> Unit,
) {
    val name = membership.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    Row(
        modifier = Modifier.fillMaxWidth().bookclubPress(
            role = Role.Button,
            interactionSource = pressInteractionSource,
            showIndication = false,
            onClick = onSelect,
        )
            .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        BookclubAvatar(name, null, membership.user?.visibleImage, size = BookclubSpace.avatarDefault)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(name, style = BookclubThemeValues.type.bodyLarge)
            Text(
                "${transferRole(copy, language, membership.role)} · ${transferState(copy, language, membership.state)}",
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        if (previewing) CircularProgressIndicator(Modifier.size(BookclubIconSize.extraLarge), color = BookclubThemeValues.colors.primary)
        else Icon(
            if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun OwnershipPolicyLine(
    policy: com.bookclub.app.core.product.OwnershipTransferPolicy,
    copy: ProductCopy,
    language: ProductLanguage,
) {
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
        style = BookclubThemeValues.type.bodyMedium,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
}

private fun invitationStatusLabel(status: String, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (status) {
        "open" -> "clubInvitationStatusOpen"
        "accepted" -> "clubInvitationStatusAccepted"
        "revoked" -> "clubInvitationStatusRevoked"
        "capacity_rejected" -> "clubInvitationStatusCapacityRejected"
        "creator_blocked" -> "clubInvitationStatusCreatorBlocked"
        "expired" -> "clubInvitationStatusExpired"
        else -> "clubInvitationStatusUnavailable"
    },
    language,
)

private fun invitationStatusTone(status: String): BookclubStatusBadgeTone = when (status) {
    "open" -> BookclubStatusBadgeTone.Primary
    "revoked", "capacity_rejected", "creator_blocked", "expired" -> BookclubStatusBadgeTone.Error
    else -> BookclubStatusBadgeTone.Neutral
}

private fun invitationStatusExplanation(status: String): String? = when (status) {
    "accepted" -> "clubInvitationStatusAcceptedExplanation"
    "revoked" -> "clubInvitationStatusRevokedExplanation"
    "capacity_rejected" -> "clubInvitationStatusCapacityRejectedExplanation"
    "creator_blocked" -> "clubInvitationStatusCreatorBlockedExplanation"
    "expired" -> "clubInvitationStatusExpiredExplanation"
    else -> null
}

internal fun localizedDate(value: String, language: ProductLanguage, copy: ProductCopy): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull()
        ?: return copy.text("clubInvitationDateUnavailable", language)
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        .format(instant.atZone(ZoneId.systemDefault()))
}

private fun transferRole(copy: ProductCopy, language: ProductLanguage, role: String): String = copy.text(
    "clubTransferRole",
    language,
    variant = when (role) { "owner" -> 1; "admin" -> 2; "member" -> 3; else -> 4 },
)

private fun transferState(copy: ProductCopy, language: ProductLanguage, state: String): String = copy.text(
    "clubTransferState",
    language,
    variant = when (state) { "active" -> 1; "blocked" -> 2; else -> 3 },
)

private fun memberCount(copy: ProductCopy, language: ProductLanguage, count: Int): String = copy.text(
    "clubMemberCount",
    language,
    variant = if (count == 1) 1 else 2,
    parameters = mapOf("count" to count.toString()),
)

private fun formatClubRating(value: Double): String = if (value % 1.0 == 0.0) {
    value.toInt().toString()
} else String.format("%.1f", value)

private const val CREATE_IMAGE_KEY = "__create__"

@Composable
internal fun ClubsLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(3) {
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubSkeletonCover()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.headlineSmall)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                        BookclubSkeletonLine(type.bodyMedium, Modifier.padding(top = BookclubSpace.s1))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SharedReadingBooksLoadingCard(label: String) {
    val type = BookclubThemeValues.type
    val largeText = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        if (largeText) {
            SharedReadingLoadingDetails(
                Modifier.padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.cardPadding),
            )
            SharedReadingBlendedCover(null, Modifier.fillMaxWidth().height(BookclubSelectedBook.accessibleCoverHeight))
        } else {
            Box(Modifier.fillMaxWidth()) {
                SharedReadingBlendedCover(null, Modifier.matchParentSize())
                SharedReadingLoadingDetails(
                    Modifier.fillMaxWidth().padding(
                        start = BookclubSpace.cardPaddingLg,
                        end = BookclubSelectedBook.textTrailingInset,
                        top = BookclubSpace.cardPadding,
                        bottom = BookclubSpace.cardPadding,
                    ),
                )
            }
        }
        BookclubDivider()
        val footer = Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)
            .padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.s1)
        if (largeText) {
            Column(footer, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
            }
        } else {
            Row(footer, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
            }
        }
    }
}

@Composable
private fun SharedReadingLoadingDetails(modifier: Modifier) {
    val type = BookclubThemeValues.type
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Column {
            BookclubSkeletonLine(type.headlineLarge)
            BookclubSkeletonLine(type.headlineLarge)
        }
        BookclubSkeletonLine(type.bodyMedium, width = BookclubSpace.s6 * 2)
        BookclubSkeletonLine(type.labelSmall)
    }
}

@Composable
internal fun ClubDetailLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubSkeletonCircle(BookclubSpace.clubMarkLarge)
                BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 4)
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 3)
                BookclubSkeletonLine(type.bodyMedium, Modifier.padding(top = BookclubSpace.s1))
            }
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    repeat(4) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            BookclubSkeletonLine(type.headlineMedium, width = BookclubSpace.stackMd)
                            BookclubSkeletonLine(type.labelSmall)
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 2)
            SharedReadingBooksLoadingCard(label)
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 4)
            BookclubMemberLoadingRows()
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            BookclubMemberLoadingRows()
        }
    }
}

@Composable
internal fun BookclubMemberLoadingRows() {
    val type = BookclubThemeValues.type
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        repeat(3) { index ->
            Row(
                Modifier.padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookclubSkeletonCircle()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubSkeletonLine(type.bodyMedium)
                    BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                }
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.stackMd)
            }
            if (index < 2) BookclubDivider()
        }
    }
}

@Composable
internal fun OwnershipTransferLoadingState(label: String) {
    val type = BookclubThemeValues.type
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        repeat(3) { index ->
            Row(
                Modifier.padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookclubSkeletonCircle()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubSkeletonLine(type.bodyLarge)
                    BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                }
                BookclubSkeletonCircle(BookclubIconSize.medium)
            }
            if (index < 2) BookclubDivider()
        }
    }
}
