package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable

@Composable
internal fun ClubVaultBookHeader(book: APIClubBook, copy: BookclubCopy, focus: MutableState<ClubVaultAccessibilityFocus?>) {
    val requester = remember { FocusRequester() }
    LaunchedEffect(focus.value) { if (focus.value == ClubVaultAccessibilityFocus.BookState) requester.requestFocus() }
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        BookclubCover(book.book.title, book.book.coverURL, width = BookclubCoverMetric.heroWidth)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(book.book.title, style = BookclubThemeValues.type.headlineMedium, modifier = Modifier.focusRequester(requester).focusable())
            Text(book.book.authorLine, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            when (book.state) {
                "archived" -> BookclubStatusBadge(copy.text("clubArchivedBook"), tone = BookclubStatusBadgeTone.Neutral)
                "past_read" -> BookclubStatusBadge(copy.text("clubReadingFinished"), tone = BookclubStatusBadgeTone.Progress)
                "available" -> Unit
                else -> BookclubStatusBadge(copy.text("clubBookStateUnavailable"), tone = BookclubStatusBadgeTone.Neutral)
            }
        }
    }
}
