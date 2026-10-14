package com.bookclub.app.ui
import com.bookclub.app.feature.sharedreading.*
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
import com.bookclub.app.app.isClubCreationLimitReachedForFreeTier
import com.bookclub.app.app.isClubMembershipLimitReachedForFreeTier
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

/** The Clubs-tab create action is gated from the complete list already loaded: open owned Clubs and total Memberships. */
internal fun isClubCreationBlockedByFreeLimit(clubs: List<Club>): Boolean =
    isClubCreationLimitReachedForFreeTier(clubs)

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
                if (isClubMembershipLimitReachedForFreeTier(library.clubs)) {
                    actions.showSheet(ProductSheet.ClubLimit)
                } else {
                    actions.showSheet(ProductSheet.EnterClub)
                }
            },
            onCreateClub = {
                if (isClubCreationBlockedByFreeLimit(library.clubs)) {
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

private const val CREATE_IMAGE_KEY = "__create__"
