package com.bookclub.app.feature.clubs.lifecycle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.sheets.CancelSheet
import com.bookclub.app.feature.clubs.sheets.ClubMutationNotice
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubReadingWithdrawalSheet(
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
