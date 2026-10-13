package com.bookclub.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.R
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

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
internal fun ClubLeaderboard(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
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
internal fun ClubReadingsSection(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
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
internal fun ClubEmptyRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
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

internal fun latestViewerReading(snapshot: ClubSnapshot?): ClubReading? {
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

internal fun membershipRole(copy: ProductCopy, language: ProductLanguage, role: String): String = copy.text(
    "clubMemberRole",
    language,
    variant = when (role) { "owner" -> 1; "admin" -> 2; else -> 3 },
)

internal fun clubReadingOutcome(copy: ProductCopy, language: ProductLanguage, reading: ClubReading): String = copy.text(
    when (reading.outcome) {
        null -> "clubReading"
        "read", "completed" -> "clubReadingRead"
        "abandoned" -> "clubReadingAbandoned"
        "withdrawn" -> "clubReadingWithdrawn"
        else -> "clubReadingUnavailable"
    },
    language,
)
