package com.bookclub.app.feature.clubs.list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.clubs.ClubSummary
import com.bookclub.app.core.product.clubs.ClubViewerReadingSummary
import com.bookclub.app.feature.clubs.models.clubNoBookCopyKey
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.invitations.models.memberCount
import com.bookclub.app.feature.clubs.detail.models.latestViewerReading
import com.bookclub.app.feature.clubs.models.shouldAnimateClubJoin
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubCoverPlaceholder
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubRow(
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
                com.bookclub.app.core.product.clubs.ClubViewerReadingSummary(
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
