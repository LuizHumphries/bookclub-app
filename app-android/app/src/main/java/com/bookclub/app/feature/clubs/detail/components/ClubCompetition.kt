package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.R
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.components.ClubDetailEmptyRow
import com.bookclub.app.feature.clubs.detail.models.ClubLeaderboardProjection
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.LaunchedEffect
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubCompetition(books: List<APIClubBook>, readings: List<APIClubReading>, memberships: List<APIClubMembership>, copy: BookclubCopy) {
    var scope by remember { mutableStateOf<String?>(null) }
    val projection = ClubLeaderboardProjection.resolve(books, readings, memberships, scope)
    val scopeIds = projection.scopes.map { it.id }
    LaunchedEffect(scopeIds) { if (scope != null && scope !in scopeIds) scope = null }
    val scopes = projection.scopes
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
    if (scopes.size > 1) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            BookclubChip(copy.text("clubLeaderboardAll"), scope == null, onClick = { scope = null })
            scopes.forEach { book ->
                BookclubChip(book.book.title, scope == book.id, onClick = { scope = book.id })
            }
        }
    }
    val pages = projection.rows
    if (scopes.isEmpty()) ClubDetailEmptyRow(Icons.Outlined.EmojiEvents, copy.text("clubCompetitionEmpty"))
    if (pages.isEmpty()) return@Column
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        if (scopes.size == 1) {
            Text(
                scopes.first().book.title,
                modifier = Modifier.fillMaxWidth().padding(BookclubSpace.cardPaddingLg),
                style = BookclubThemeValues.type.headlineSmall,
            )
        }
        pages.forEachIndexed { index, row ->
            val membership = row.membership
            ClubCompetitionRow(
                rank = projection.displayedRank(index),
                pages = row.pages,
                membership = membership,
                highlightsLeader = projection.hasActiveReaders,
                copy = copy,
            )
            if (index != pages.lastIndex) BookclubDivider()
        }
    }
    }
}
