package com.bookclub.app.feature.home

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.ClubSummary
import com.bookclub.app.feature.userbook.clubSummary
import com.bookclub.app.feature.userbook.pageLine
import com.bookclub.app.ui.clubNoBookCopyKey
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubClubMark
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubProgressBar
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.displayName
import com.bookclub.app.ui.memberCount
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

internal data class HomeClubProjection(
    val club: Club,
    val summary: ClubSummary?,
    val snapshot: ClubSnapshot?,
    val viewerReading: ClubReading?,
    val viewerBook: ClubBook?,
    val viewerPage: Int,
    val readerCount: Int,
)

internal enum class HomeClubCardContent {
    Closed,
    Reading,
    NoBook,
}

internal data class HomeClubCardPresentation(
    val content: HomeClubCardContent,
    val canReopen: Boolean,
)

internal fun canReopenClub(club: Club): Boolean {
    val viewer = club.viewerMembership
    return club.state == "closed" && viewer?.role == "owner" && viewer.state == "active" &&
        "reopen_club" in club.availableActions
}

internal fun homeClubCardPresentation(club: Club, hasBook: Boolean): HomeClubCardPresentation {
    if (club.state == "closed") {
        return HomeClubCardPresentation(
            content = HomeClubCardContent.Closed,
            canReopen = canReopenClub(club),
        )
    }
    return HomeClubCardPresentation(
        content = if (hasBook) HomeClubCardContent.Reading else HomeClubCardContent.NoBook,
        canReopen = false,
    )
}

internal fun homeClubProjections(
    clubs: List<Club>,
    summaries: Map<String, ClubSummary>,
    snapshots: Map<String, ClubSnapshot>,
): List<HomeClubProjection> = clubs.map { club ->
    val summary = summaries[club.id]
    val snapshot = snapshots[club.id]
    val latestByMember = snapshot?.readings.orEmpty()
        .filter(ClubReading::isOpen)
        .groupBy(ClubReading::clubMembershipId)
        .mapValues { (_, rows) -> rows.maxByOrNull { it.startedAt.orEmpty() }!! }
    val snapshotViewerReading = club.viewerMembership?.id?.let(latestByMember::get)
    val viewerReading = snapshotViewerReading ?: summary?.viewerReading?.let { reading ->
        ClubReading(
            id = "summary:${club.id}:${reading.clubBookId}",
            clubMembershipId = club.viewerMembership?.id.orEmpty(),
            clubBookId = reading.clubBookId,
            trackedPages = reading.trackedPages,
            lifecycle = "active",
        )
    }
    val viewerBook = snapshotViewerReading?.let { reading ->
        snapshot?.books?.firstOrNull { it.id == reading.clubBookId }
    } ?: summary?.viewerReading?.let { reading ->
        ClubBook(
            id = reading.clubBookId,
            clubId = club.id,
            state = "available",
            book = reading.book,
        )
    }
    HomeClubProjection(
        club = club,
        summary = summary,
        snapshot = snapshot,
        viewerReading = viewerReading,
        viewerBook = viewerBook,
        viewerPage = viewerReading?.trackedPages ?: 0,
        readerCount = summary?.viewerReading?.readerCount?.coerceAtLeast(1)
            ?: viewerBook?.let { book -> latestByMember.values.count { it.clubBookId == book.id }.coerceAtLeast(1) }
            ?: 1,
    )
}

/** Keep the Club that is behind first, then preserve the loaded Club order. */
internal fun homeClubProjectionOrder(
    projections: List<HomeClubProjection>,
): List<HomeClubProjection> {
    val focus = projections.firstOrNull { projection ->
        projection.viewerReading != null &&
            projection.viewerBook?.let { book -> projection.viewerPage < book.book.pageCount } == true
    } ?: projections.firstOrNull()
    return focus?.let { selected -> listOf(selected) + projections.filter { it.club.id != selected.club.id } }
        .orEmpty()
}

@Composable
internal fun HomeClubCard(
    projection: HomeClubProjection,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
    onReopen: () -> Unit,
) {
    val memberCount = projection.summary?.memberCount
        ?: projection.snapshot?.memberships?.count { it.state == "active" }
        ?: 0
    val bookCount = projection.summary?.bookCount ?: projection.snapshot?.books?.size ?: 0
    val presentation = homeClubCardPresentation(projection.club, projection.viewerBook != null)
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        pressInteractionSource = pressInteractionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(
                        topStart = BookclubRadius.card,
                        topEnd = BookclubRadius.card,
                    ),
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                    onClick = onOpen,
                )
                .padding(BookclubSpace.cardPaddingLg),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            val displayName = projection.club.displayName(copy, language)
            BookclubClubMark(displayName, projection.club.visibleImage)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(displayName, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    clubSummary(copy, language, memberCount, bookCount),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                projection.club.visibleDescription?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = BookclubThemeValues.colors.outline,
            )
        }

        when (presentation.content) {
            HomeClubCardContent.Closed -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.cardPaddingLg)
                    .padding(bottom = BookclubSpace.cardPaddingLg),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(BookclubIconSize.medium),
                        tint = BookclubThemeValues.colors.primary,
                    )
                    Text(
                        copy.text("homeClubClosed", language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                if (presentation.canReopen) {
                    BookclubButton(
                        label = copy.text("clubReopenAction", language),
                        onClick = onReopen,
                        variant = BookclubButtonVariant.Solid,
                        size = BookclubButtonSize.Medium,
                        leadingIcon = Icons.Outlined.LockOpen,
                    )
                }
            }

            HomeClubCardContent.NoBook -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                    .bookclubPress(
                        role = Role.Button,
                        shape = RoundedCornerShape(
                            bottomStart = BookclubRadius.card,
                            bottomEnd = BookclubRadius.card,
                        ),
                        interactionSource = pressInteractionSource,
                        showIndication = false,
                        onClick = onOpen,
                    )
                    .padding(horizontal = BookclubSpace.cardPaddingLg)
                    .padding(bottom = BookclubSpace.cardPaddingLg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    copy.text(
                        clubNoBookCopyKey(bookCount),
                        language,
                    ),
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }

            HomeClubCardContent.Reading -> projection.viewerBook?.let { clubBook ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bookclubPress(
                            role = Role.Button,
                            shape = RoundedCornerShape(
                                bottomStart = BookclubRadius.card,
                                bottomEnd = BookclubRadius.card,
                            ),
                            interactionSource = pressInteractionSource,
                            showIndication = false,
                            onClick = onOpen,
                        )
                        .padding(horizontal = BookclubSpace.cardPaddingLg)
                        .padding(bottom = BookclubSpace.cardPaddingLg),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                    verticalAlignment = Alignment.Top,
                ) {
                    BookclubCover(
                        clubBook.book.title,
                        clubBook.book.normalizedCoverUrl,
                        width = BookclubCoverMetric.mediumWidth,
                    )
                    Column(
                        modifier = Modifier.weight(1f).heightIn(min = BookclubSpace.homeClubMinHeight),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Text(clubBook.book.title, style = BookclubThemeValues.type.bodyMedium, maxLines = 2)
                        Text(
                            clubBook.book.authorLine,
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (projection.readerCount == 1) copy.text("clubYouAreReading", language)
                            else copy.text(
                                "clubActiveReaderCount",
                                language,
                                variant = 2,
                                parameters = mapOf("count" to projection.readerCount.toString()),
                            ),
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        BookclubProgressBar(
                            fraction = if (clubBook.book.pageCount <= 0) 0f
                            else projection.viewerPage.toFloat() / clubBook.book.pageCount.toFloat(),
                            label = pageLine(copy, language, projection.viewerPage, clubBook.book.pageCount),
                        )
                    }
                }
            }
        }
    }
}
