package com.bookclub.app.feature.clubs.detail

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
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.detail.ClubDetailEmptyRow
import com.bookclub.app.feature.clubs.detail.models.clubLeaderboardProjection
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubCompetition(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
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
    if (scopes.isEmpty()) ClubDetailEmptyRow(Icons.Outlined.EmojiEvents, copy.text("clubCompetitionEmpty", language))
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
            ClubCompetitionRow(
                rank = projection.displayedRank(index),
                pages = row.pages,
                membership = membership,
                highlightsLeader = projection.hasActiveReaders && index == 0,
                copy = copy,
                language = language,
            )
            if (index != pages.lastIndex) BookclubDivider()
        }
    }
}
