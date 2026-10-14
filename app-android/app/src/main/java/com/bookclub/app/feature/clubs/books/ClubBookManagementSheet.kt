package com.bookclub.app.feature.clubs.books

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.item
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.SearchBook
import com.bookclub.app.feature.clubs.overview.CancelSheet
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.feature.userbook.BookDetailsBody
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.displayName
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookManagementSheet(
    sheet: ProductSheet.ClubBookManagement,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val book = snapshot.books.firstOrNull { it.id == sheet.clubBookId } ?: return
    val variant = when (sheet.intent) { "archive" -> 1; "delete" -> 2; "unarchive" -> 3; else -> 1 }
    val isInUse = state.product.clubs.mutationErrorCode == "CLUB_BOOK_IN_USE"
    val isPastReadDelete = sheet.intent == "delete" && book.state == "past_read"
    ClubSheetColumn {
        Text(
            if (isPastReadDelete) {
                copy.text("clubPastReadDeleteTitle", language, parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)))
            } else if (sheet.intent == "finish") {
                copy.text("clubBookFinishConfirm", language)
            } else if (sheet.intent == "grace") {
                copy.text("clubBookGraceAction", language)
            } else if (isInUse) {
                copy.text("clubBookInUseTitle", language, parameters = mapOf("bookTitle" to book.book.title))
            } else copy.text(
                    "clubBookManagementTitle",
                    language,
                    variant = variant,
                    parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
                ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            if (isPastReadDelete) {
                copy.text("clubPastReadDeleteBody", language, parameters = mapOf("clubName" to snapshot.club.displayName(copy, language)))
            } else if (sheet.intent == "finish") {
                copy.text("clubBookFinishBody", language)
            } else if (sheet.intent == "grace") {
                copy.text("clubBookGraceBody", language)
            } else if (isInUse) copy.text("clubBookInUseBody", language) else copy.text(
                "clubBookManagementBody",
                language,
                variant = variant,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (sheet.intent == "archive") {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                (1..2).forEach { fact ->
                    Text(
                        copy.text("clubBookManagementFacts", language, variant = fact, parameters = mapOf("clubName" to snapshot.club.displayName(copy, language))),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        } else if (sheet.intent == "delete" && !isPastReadDelete) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                (3..4).forEach { fact ->
                    Text(
                        copy.text("clubBookManagementFacts", language, variant = fact, parameters = mapOf("clubName" to snapshot.club.displayName(copy, language))),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        }
        snapshot.bookPolicy?.let { policy ->
            if (policy.availableClubBooks != null && policy.maxAvailableClubBooks != null) {
                Text(
                    copy.text(
                        "clubBookCapacity",
                        language,
                        parameters = mapOf(
                            "available" to policy.availableClubBooks.toString(),
                            "maximum" to policy.maxAvailableClubBooks.toString(),
                        ),
                    ),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        if (!isInUse) ClubMutationNotice(state, copy)
        if (isInUse) {
            BookclubButton(
                copy.text("clubBookArchiveAlternative", language),
                onClick = {
                    actions.showSheet(ProductSheet.ClubBookManagement(sheet.clubId, sheet.clubBookId, "archive"))
                },
            )
        } else {
            BookclubButton(
                copy.text(
                    when (sheet.intent) {
                        "archive" -> "clubBookArchiveConfirm"
                        "delete" -> "clubBookDeleteConfirm"
                        "finish" -> "clubBookFinishConfirm"
                        "grace" -> "clubBookGraceAction"
                        else -> "clubBookUnarchiveAction"
                    },
                    language,
                ),
                onClick = {
                    when (sheet.intent) {
                        "archive" -> actions.mutateClubBook(sheet.clubId, sheet.clubBookId, ClubBookMutation.Archive)
                        "unarchive" -> actions.mutateClubBook(sheet.clubId, sheet.clubBookId, ClubBookMutation.Unarchive)
                        "finish" -> actions.finishClubBook(sheet.clubId, sheet.clubBookId)
                        "grace" -> actions.extendClubBookGrace(sheet.clubId, sheet.clubBookId)
                        "delete" -> actions.deleteClubBook(sheet.clubId, sheet.clubBookId)
                    }
                },
                variant = if (sheet.intent == "delete") BookclubButtonVariant.Danger else BookclubButtonVariant.Solid,
                isLoading = state.product.clubs.isMutating,
            )
        }
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

/** Read-only details for a book in the club picker; adding stays on the picker card. */
@Composable
internal fun ClubBookDetailsPane(
    item: SearchBook,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    onBack: () -> Unit,
) {
    // Back returns to the result list instead of dismissing the whole picker sheet.
    BackHandler(onBack = onBack)
    ClubSheetColumn {
        BookDetailsBody(item, state, copy, actions, readOnly = true, onBack = onBack)
    }
}
