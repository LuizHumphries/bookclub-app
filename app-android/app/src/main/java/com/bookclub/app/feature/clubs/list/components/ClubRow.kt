package com.bookclub.app.feature.clubs.list.components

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
    club: com.bookclub.app.feature.clubs.models.ClubSummary,
    copy: com.bookclub.app.core.copy.BookclubCopy,
    joinFeedbackToken: java.util.UUID?,
    onJoinFeedbackConsumed: (java.util.UUID) -> Unit,
) {
    val animationsEnabled = shouldAnimateClubJoin()
    val joinScale = remember(joinFeedbackToken, animationsEnabled) {
        Animatable(
            if (joinFeedbackToken != null && animationsEnabled) {
                BookclubMotion.clubJoinInitialScale
            } else {
                1f
            },
        )
    }
    LaunchedEffect(joinFeedbackToken, animationsEnabled) {
        if (joinFeedbackToken == null) {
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
        joinFeedbackToken?.let(onJoinFeedbackConsumed)
    }
    val viewerBook = club.reading
    val members = club.memberCount
    val bookCount = club.bookCount
    val displayName = if (club.isRestricted) copy.text("clubRestrictedFallback") else club.name
    BookclubCard(
        modifier = Modifier.graphicsLayer {
            scaleX = joinScale.value
            scaleY = joinScale.value
        },
        contentPadding = BookclubSpace.cardPadding,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            if (viewerBook == null) BookclubCoverPlaceholder(width = BookclubCoverMetric.smallWidth)
            else BookclubCover(viewerBook.book.title, viewerBook.book.coverURL, width = BookclubCoverMetric.smallWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(displayName, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    when {
                        members > 0 && club.isOwner ->
                            "${copy.text("clubMemberCount", parameters = mapOf("count" to members.toString()))} · ${copy.text("clubOwnerBadge")}"
                        members > 0 -> copy.text("clubMemberCount", parameters = mapOf("count" to members.toString()))
                        club.state == com.bookclub.app.feature.clubs.models.ClubState.Open -> copy.text("clubOpen")
                        else -> copy.text("clubClosed")
                    },
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    viewerBook?.book?.title ?: copy.text(
                        if (bookCount == 0) "clubNoBooksYet" else "clubNoBookYet",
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
