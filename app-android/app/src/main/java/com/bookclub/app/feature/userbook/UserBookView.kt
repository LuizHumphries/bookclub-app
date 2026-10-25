package com.bookclub.app.feature.userbook

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.plannedYearPickerTitle
import com.bookclub.app.feature.userbook.components.PersonalBookCorrectCompletionDialog
import com.bookclub.app.feature.userbook.components.PersonalBookFinishedCard
import com.bookclub.app.feature.userbook.components.PersonalBookHeader
import com.bookclub.app.feature.userbook.components.PersonalBookHistorySection
import com.bookclub.app.feature.userbook.components.PersonalBookMissing
import com.bookclub.app.feature.userbook.components.PersonalBookProgressCard
import com.bookclub.app.feature.userbook.components.PersonalBookPlannedYearSection
import com.bookclub.app.feature.userbook.components.PersonalBookRatingSection
import com.bookclub.app.feature.userbook.components.PersonalBookDeleteReviewDialog
import com.bookclub.app.feature.userbook.components.PersonalBookReactionsLink
import com.bookclub.app.feature.userbook.components.PersonalBookReviewSection
import com.bookclub.app.feature.userbook.components.PersonalBookReviewSheet
import com.bookclub.app.feature.userbook.components.ReviewEditorSheet
import com.bookclub.app.feature.userbook.models.ReviewEditorTarget
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.feature.userbook.models.bookMenuActions
import com.bookclub.app.feature.userbook.models.connectedClub
import com.bookclub.app.ui.ProgressHistorySection
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun UserBookView(
    userBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val entry = state.product.library.entries.firstOrNull { it.id == userBookId }
    if (entry == null) {
        PersonalBookMissing(state, copy, language, actions)
        return
    }
    val isWorking = userBookId in state.product.library.mutatingIds
    val hasPendingCompletionCorrection = userBookId in state.product.library.pendingCompletionCorrectionIds
    val menuActions = bookMenuActions(entry, hasPendingCompletionCorrection)
    var correctConfirmation by remember(userBookId) { mutableStateOf(false) }
    var composerTarget by remember(userBookId) { mutableStateOf<ReviewEditorTarget?>(null) }
    var reviewOpen by remember(userBookId) { mutableStateOf(false) }
    var reviewToDelete by remember(userBookId) { mutableStateOf<UserBookAnnotation?>(null) }
    val connectedClub = connectedClub(entry, state)

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
    ) {
        PersonalBookHeader(
            entry = entry,
            club = connectedClub,
            menuActions = menuActions,
            isWorking = isWorking,
            copy = copy,
            language = language,
            actions = actions,
            onCorrect = { correctConfirmation = true },
        )

        if (entry.isFinished) {
            PersonalBookFinishedCard(
                entry = entry,
                copy = copy,
                language = language,
                isWorking = isWorking,
                actions = actions,
                onCorrect = { correctConfirmation = true },
                onDeletePending = {
                    entry.record?.let { record ->
                        actions.showSheet(ProductSheet.DeleteReading(entry.id, record.id))
                    }
                },
            )
        } else {
            PersonalBookProgressCard(entry, isWorking, copy, language, actions)
        }

        if (entry.previousReadings.isNotEmpty()) {
            PersonalBookHistorySection(entry, copy, language, actions)
        }

        if (entry.isWantToRead) PersonalBookPlannedYearSection(
            title = copy.plannedYearPickerTitle(language),
            plannedYear = entry.userBook.plannedYear,
            copy = copy,
            currentYear = state.product.streak.today.year,
            onChange = if (isWorking) null else { year -> actions.setBookPlannedYear(entry.id, year) },
        )

        PersonalBookRatingSection(entry, isWorking, copy, language, actions)

        entry.book.communityRating?.let { BookclubCommunityRating(it, copy, language) }

        PersonalBookReviewSection(
            entry = entry,
            isWorking = isWorking,
            copy = copy,
            language = language,
            onEdit = { composerTarget = ReviewEditorTarget(it) },
            onCreate = { composerTarget = ReviewEditorTarget(null) },
            onDelete = { reviewToDelete = it },
            onViewMore = { reviewOpen = true },
            onRetry = { actions.openDetail(com.bookclub.app.app.AppRoute.PersonalBook(entry.id)) },
        )

        PersonalBookReactionsLink(entry.id, copy, language, actions)

        entry.record?.let { record ->
            ProgressHistorySection(
                recordId = record.id,
                refreshToken = record.updatedAt,
                copy = copy,
                language = language,
                actions = actions,
            )
        }

        state.product.library.operationErrors[entry.id]?.let { BookclubNotice(it, true) }
    }

    if (reviewOpen) {
        PersonalBookReviewSheet(
            title = copy.text("bookReviewTitle", language),
            text = entry.reviewAnnotation?.let { it.text.orEmpty() },
            editLabel = copy.text("bookEditReviewShort", language),
            doneLabel = copy.text("bookReviewDone", language),
            onEdit = {
                entry.reviewAnnotation?.let {
                    reviewOpen = false
                    composerTarget = ReviewEditorTarget(it)
                }
            },
            onDone = { reviewOpen = false },
        )
    }

    composerTarget?.let { target ->
        key(target.annotation?.annotationId) {
            ReviewEditorSheet(
                copy = copy,
                language = language,
                bookTitle = entry.book.title,
                editing = target.annotation,
                onSave = { text, sharesAnonymously, onResult ->
                    actions.saveBookReview(entry.id, target.annotation?.annotationId, text, sharesAnonymously, onResult)
                },
                onEditExistingReview = {
                    entry.reviewAnnotation?.let { composerTarget = ReviewEditorTarget(it) }
                },
                onDismiss = { composerTarget = null },
            )
        }
    }

    reviewToDelete?.let { review ->
        PersonalBookDeleteReviewDialog(
            isWorking = isWorking,
            copy = copy,
            language = language,
            onDismiss = { reviewToDelete = null },
            onConfirm = {
                reviewToDelete = null
                actions.deleteBookReview(entry.id, review.annotationId)
            },
        )
    }

    if (correctConfirmation) {
        PersonalBookCorrectCompletionDialog(
            copy = copy,
            language = language,
            onDismiss = { correctConfirmation = false },
            onConfirm = {
                correctConfirmation = false
                actions.correctCompletion(entry.id)
            },
        )
    }
}
