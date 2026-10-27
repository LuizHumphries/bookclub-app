package com.bookclub.app.feature.userbook

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import com.bookclub.app.ui.components.BookclubZoomScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.plannedYearPickerTitle
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.connectedClub
import com.bookclub.app.feature.library.store.hasPendingCompletionCorrection
import com.bookclub.app.feature.library.store.loadIfNeeded
import com.bookclub.app.feature.library.store.progressHistory
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.feature.userbook.components.BookPageSheet
import com.bookclub.app.feature.userbook.components.PersonalBookCorrectCompletionDialog
import com.bookclub.app.feature.userbook.components.PersonalBookDeleteReviewDialog
import com.bookclub.app.feature.userbook.components.PersonalBookFinishedCard
import com.bookclub.app.feature.userbook.components.PersonalBookHeader
import com.bookclub.app.feature.userbook.components.PersonalBookHistorySection
import com.bookclub.app.feature.userbook.components.PersonalBookMissing
import com.bookclub.app.feature.userbook.components.PersonalBookPendingImport
import com.bookclub.app.feature.userbook.components.PersonalBookPlannedYearSection
import com.bookclub.app.feature.userbook.components.PersonalBookProgressCard
import com.bookclub.app.feature.userbook.components.PersonalBookRatingSection
import com.bookclub.app.feature.userbook.components.PersonalBookReactionsLink
import com.bookclub.app.feature.userbook.components.PersonalBookReviewSection
import com.bookclub.app.feature.userbook.components.PersonalBookReviewSheet
import com.bookclub.app.feature.userbook.components.PersonalBookSheetFrame
import com.bookclub.app.feature.userbook.components.ReviewEditorSheet
import com.bookclub.app.feature.userbook.models.ReviewEditorTarget
import com.bookclub.app.feature.userbook.state.UserBookModel
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalBookclubToasts
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.ProgressHistorySection
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubFinishCelebration
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.rememberBookclubRouteState
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.launch
import java.time.LocalDate

/** A reader-owned book route. Session state and mutations live in [LibraryStore] and [UserBookModel]. */
@Composable
internal fun UserBookView(
    bookID: String,
    store: LibraryStore,
    goal: ReadingGoalStore,
    plannedYearBase: Int = LocalDate.now().year,
    namespace: BookclubZoomScope? = null,
) {
    val copy: ProductCopy = LocalProductCopy.current
    val language: ProductLanguage = LocalProductLanguage.current
    val featureCopy = copy.bookclubCopy(language)
    val dismiss = LocalDismiss.current
    val toasts = LocalBookclubToasts.current
    val libraryState by store.state.collectAsState()
    val goalState by goal.uiState.collectAsState()
    val entry = libraryState.books.firstOrNull { it.id == bookID }
    val scope = rememberCoroutineScope()
    val taskScope = LocalBookclubTaskScope.current
    val model = rememberBookclubRouteState("personal-book.$bookID") {
        UserBookModel(bookID = bookID, store = store)
    }
    model.bind(copy.bookclubCopy(language), toasts, dismiss)

    LaunchedEffect(bookID, model, entry?.userBook?.updatedAt) {
        if (entry?.userBook?.annotations == null) model.loadNotes()
    }
    LaunchedEffect(store) { store.loadIfNeeded() }
    LaunchedEffect(goal) { goal.clearSaveFailure(); goal.loadIfNeeded() }

    if (entry == null) {
        PersonalBookMissing(
            isInitialLoad = libraryState.isInitialLoad,
            copy = copy,
            language = language,
            onBack = dismiss,
        )
        return
    }

    val connectedClub = store.connectedClub(entry)
    val pendingImported = (entry.record?.let(::listOf).orEmpty() + entry.history)
        .distinctBy { it.id }
        .filter { it.confirmationPending }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
    ) {
        PersonalBookHeader(
            entry = entry,
            namespace = namespace,
            clubName = connectedClub?.visibleName(featureCopy.text("clubRestrictedFallback")),
            hasPendingCompletionCorrection = store.hasPendingCompletionCorrection(bookID),
            copy = featureCopy,
            language = language,
            model = model,
        )

        pendingImported.forEach { record ->
            PersonalBookPendingImport(
                title = copy.text("bookImportedReadingPendingTitle", language),
                message = copy.text("bookImportedReadingPendingBody", language),
                confirmLabel = copy.text("bookConfirmImportedReading", language),
                rejectLabel = copy.text("bookRejectImportedReading", language),
                isWorking = model.isWorking,
                onConfirm = { taskScope.launch { model.confirmImportedReading(record) } },
                onReject = { model.askToDelete(record) },
            )
        }

        goalState.viewsByYear[goal.currentYear]?.let { snapshot ->
            val selected = snapshot.goalBooks.orEmpty().any { it.userBookId == entry.id }
            BookclubButton(
                label = copy.text(if (selected) "readingGoalAddedToGoal" else "readingGoalAddToGoal", language),
                onClick = { taskScope.launch { goal.addBook(entry.id, goal.currentYear) } },
                enabled = !selected && !goalState.isSaving,
                variant = BookclubButtonVariant.Tonal,
                modifier = Modifier.testTag("reading-goal.book.add-current"),
            )
            if (goalState.saveFailed) BookclubNotice(copy.text(if (goalState.saveAtLimit) "readingGoalSelectionLimit" else "readingGoalSaveFailed", language), true)
        } ?: if (goal.hasHomeLoadFailure) {
            BookclubNotice(copy.text("readingGoalFailedBody", language), true)
            BookclubButton(copy.text("retryAction", language), { taskScope.launch { goal.load(goal.currentYear) } },
                variant = BookclubButtonVariant.Ghost)
        } else Unit

        if (entry.isFinished) {
            PersonalBookFinishedCard(
                entry = entry,
                copy = copy,
                language = language,
                isWorking = model.isWorking,
                onReadAgain = { taskScope.launch { model.readAgain() } },
                onCorrect = { model.isConfirmingDidNotFinish = true },
            )
        } else {
            PersonalBookProgressCard(
                entry = entry,
                isWorking = model.isWorking,
                copy = copy,
                language = language,
                onOpen = { model.isEditingPage = true },
            )
        }

        if (entry.previousReadings.isNotEmpty()) {
            PersonalBookHistorySection(
                entry = entry,
                copy = copy,
                language = language,
                onDelete = { id ->
                    (entry.history.firstOrNull { it.id == id } ?: entry.record?.takeIf { it.id == id })
                        ?.let(model::askToDelete)
                },
            )
        }

        if (entry.isWantToRead) {
            PersonalBookPlannedYearSection(
                title = copy.plannedYearPickerTitle(language),
                plannedYear = entry.userBook.plannedYear,
                copy = copy,
                currentYear = plannedYearBase,
                onChange = if (model.isWorking) null else { year -> taskScope.launch { model.setPlannedYear(year) } },
            )
        }

        PersonalBookRatingSection(
            entry = entry,
            isWorking = model.isWorking,
            copy = copy,
            language = language,
            onChange = { rating -> taskScope.launch { model.setRating(rating) } },
        )

        entry.book.communityRating?.let { BookclubCommunityRating(it, copy, language) }

        PersonalBookReviewSection(
            entry = entry,
            notesLoadFailed = model.notesLoadFailed,
            isWorking = model.isWorking,
            copy = copy,
            language = language,
            onEdit = { model.presentComposer(ReviewEditorTarget(it)) },
            onCreate = { model.presentComposer(ReviewEditorTarget(null)) },
            onDelete = { model.askToDelete(it) },
            onViewMore = { model.isShowingReview = true },
            onRetry = { scope.launch { model.loadNotes() } },
        )

        PersonalBookReactionsLink(
            userBookID = entry.id,
            title = copy.text("reactionsTitle", language),
            seeAllLabel = copy.text("reactionsSeeAll", language),
        )

        entry.record?.let { record ->
            ProgressHistorySection(
                recordId = record.id,
                refreshToken = record.updatedAt,
                store = store,
                copy = copy,
                language = language,
            )
        }

        model.errorMessage?.let { BookclubNotice(it, true) }
    }

    if (model.isEditingPage) {
        PersonalBookSheetFrame(
            onDismiss = { model.isEditingPage = false },
            tag = "reading.progress.sheet",
            verticalSpacing = BookclubSpace.stackSm,
            fillMaxHeight = true,
            imePadding = true,
            dismissLocked = model.isWorking,
        ) {
            BookPageSheet(entry, copy.bookclubCopy(language)) { page, finish, readAt ->
                val saved = model.save(page, readAt, finishing = finish)
                if (saved) model.isEditingPage = false
                saved
            }
        }
    }

    if (model.isShowingReview) {
        PersonalBookReviewSheet(
            title = copy.text("bookReviewTitle", language),
            text = entry.reviewAnnotation?.text.orEmpty(),
            editLabel = copy.text("bookEditReviewShort", language),
            doneLabel = copy.text("bookReviewDone", language),
            onEdit = {
                entry.reviewAnnotation?.let { model.presentComposer(ReviewEditorTarget(it)) }
            },
            onDone = { model.isShowingReview = false },
        )
    }

    model.composerTarget?.let { target ->
        key(target.annotation?.annotationId) {
            ReviewEditorSheet(
                copy = copy,
                language = language,
                bookTitle = entry.book.title,
                editing = target.annotation,
                onSave = { text, sharesAnonymously, onResult ->
                    taskScope.launch { onResult(model.saveReview(text, sharesAnonymously, target.annotation)) }
                },
                onEditExistingReview = {
                    entry.reviewAnnotation?.let { model.composerTarget = ReviewEditorTarget(it) }
                },
                onDismiss = { model.composerTarget = null },
            )
        }
    }

    if (model.isConfirmingReviewDelete || model.isConfirmingDidNotFinish ||
        model.isConfirmingReadingDelete || model.isConfirmingRemove) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()
    }

    if (model.isConfirmingReviewDelete) {
        PersonalBookDeleteReviewDialog(
            isWorking = model.isWorking,
            copy = copy,
            language = language,
            onDismiss = { model.isConfirmingReviewDelete = false; model.reviewToDelete = null },
            onConfirm = { taskScope.launch { model.confirmReviewDelete() } },
        )
    }

    if (model.isConfirmingDidNotFinish) {
        PersonalBookCorrectCompletionDialog(
            copy = copy,
            language = language,
            onDismiss = { model.isConfirmingDidNotFinish = false },
            onConfirm = {
                model.isConfirmingDidNotFinish = false
                taskScope.launch { model.confirmCompletionCorrection() }
            },
        )
    }

    if (model.isConfirmingReadingDelete) {
        AlertDialog(
            onDismissRequest = { if (!model.isWorking) model.isConfirmingReadingDelete = false },
            title = {
                Text(copy.text(
                    "bookDeleteReadingTitle",
                    language,
                    parameters = mapOf("period" to model.pendingReadingPeriod),
                ))
            },
            text = { Text(copy.text("bookDeleteReadingBody", language)) },
            confirmButton = {
                BookclubTextButton(
                    label = copy.text("bookDeleteReadingConfirm", language),
                    onClick = { taskScope.launch { model.confirmReadingDelete() } },
                    enabled = !model.isWorking && model.readingRecordToDelete != null,
                    color = BookclubThemeValues.colors.error,
                )
            },
            dismissButton = {
                BookclubTextButton(
                    label = copy.text("bookCancel", language),
                    onClick = { if (!model.isWorking) model.isConfirmingReadingDelete = false },
                )
            },
        )
    }

    if (model.isConfirmingRemove) {
        AlertDialog(
            onDismissRequest = { if (!model.isWorking) model.isConfirmingRemove = false },
            title = { Text(copy.text("bookRemoveTitle", language)) },
            text = { Text(copy.text("bookRemoveBody", language)) },
            confirmButton = {
                BookclubTextButton(
                    label = copy.text("bookRemoveConfirm", language),
                    onClick = { taskScope.launch { model.confirmRemove() } },
                    enabled = !model.isWorking,
                    color = BookclubThemeValues.colors.error,
                )
            },
            dismissButton = {
                BookclubTextButton(
                    label = copy.text("bookCancel", language),
                    onClick = { if (!model.isWorking) model.isConfirmingRemove = false },
                )
            },
        )
    }

    if (model.isShowingFinishCelebration) {
        BookclubFinishCelebration(
            title = copy.text("bookCelebrationTitle", language),
            body = copy.text("bookCelebrationBody", language),
            doneLabel = copy.text("bookCelebrationDone", language),
            onDismiss = model::dismissFinishCelebration,
            stats = model.finishStats,
            pagesLabel = copy.text("bookCompletionPages", language),
            daysLabel = copy.text("bookCompletionDays", language),
            streakLabel = copy.text("bookCompletionStreak", language),
        )
    }
}
