package com.bookclub.app.feature.userbook.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.library.models.BookReviewError
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.addReview
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.library.store.confirmImportedReadingRecord
import com.bookclub.app.feature.library.store.correctMistakenCompletion
import com.bookclub.app.feature.library.store.deleteReadingRecord
import com.bookclub.app.feature.library.store.deleteReview
import com.bookclub.app.feature.library.store.loadBookDetails
import com.bookclub.app.feature.library.store.remove
import com.bookclub.app.feature.library.store.setPage
import com.bookclub.app.feature.library.store.setPlannedYear
import com.bookclub.app.feature.library.store.setRating
import com.bookclub.app.feature.library.store.startReading
import com.bookclub.app.feature.library.store.transition
import com.bookclub.app.feature.library.store.updateReview
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.feature.userbook.models.BookMenuAction
import com.bookclub.app.feature.userbook.models.ReadingTransition
import com.bookclub.app.feature.userbook.models.ReviewEditorTarget
import com.bookclub.app.feature.userbook.models.ReviewSaveResult
import com.bookclub.app.feature.userbook.models.finishStatsFor
import com.bookclub.app.feature.userbook.models.readingPeriod
import com.bookclub.app.ui.components.BookclubCompletionStats
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.CancellationException

/**
 * State and actions for one personal-book route, corresponding to iOS UserBookModel.
 *
 * Compose snapshot state is the native observation adapter. The model is created and retained by
 * the navigation entry, so a second book route gets a separate instance and returning from a child
 * route restores this instance without putting book-screen state in the app-wide session model.
 */
internal class UserBookModel(
    val bookID: String,
    private val store: LibraryStore,
) {
    var isEditingPage by mutableStateOf(false)
    var isConfirmingRemove by mutableStateOf(false)
    var isConfirmingReadingDelete by mutableStateOf(false)
    var isConfirmingDidNotFinish by mutableStateOf(false)
    var isConfirmingReviewDelete by mutableStateOf(false)
    var reviewToDelete by mutableStateOf<APIUserBookAnnotation?>(null)
    var readingRecordToDelete by mutableStateOf<APIReadingRecord?>(null)
    var composerTarget by mutableStateOf<ReviewEditorTarget?>(null)
    var isShowingReview by mutableStateOf(false)
    var reviewFullHeight by mutableStateOf(0f)
    var errorMessage by mutableStateOf<String?>(null)
    var isWorking by mutableStateOf(false)
    var notesLoadFailed by mutableStateOf(false)
    var isShowingFinishCelebration by mutableStateOf(false)
    var finishStats by mutableStateOf<BookclubCompletionStats?>(null)

    private var copy: BookclubCopy? = null
    private var toasts: BookclubToastCenter? = null
    private var dismissAction: () -> Unit = {}

    internal fun bind(
        copy: BookclubCopy,
        toasts: BookclubToastCenter,
        dismiss: () -> Unit,
    ) {
        this.copy = copy
        this.toasts = toasts
        this.dismissAction = dismiss
    }

    val entry: LibraryBook? get() = store.book(bookID)

    val pendingReadingPeriod: String
        get() = readingRecordToDelete?.let { readingPeriod(it, 1, requireCopy()) }
            ?: requireCopy().text("bookReadingHistoryTitle")

    fun leave() = dismissAction()

    suspend fun loadNotes() {
        val session = currentSession() ?: return
        notesLoadFailed = false
        try {
            store.loadBookDetails(bookID)
            if (!isCurrent(session)) return
            notesLoadFailed = false
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            if (isCurrent(session)) notesLoadFailed = true
        }
    }

    suspend fun save(page: Long, readAt: PartialDate?, finishing: Boolean): Boolean {
        errorMessage = null
        val session = currentSession() ?: return false
        return try {
            var updated = store.setPage(page, readAt, forID = bookID)
            if (!isCurrent(session)) return false
            if (finishing && updated?.isFinished != true) {
                updated = store.transition(bookID, ReadingTransition.complete)
            }
            if (!isCurrent(session)) return false
            if (updated?.isFinished == true) {
                finishStats = finishStatsFor(updated)
                isShowingFinishCelebration = true
            } else {
                toast("savedToast")
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (isCurrent(session)) errorMessage = errorMessage(error, "bookUpdateFailed")
            false
        }
    }

    suspend fun saveReview(
        text: String,
        sharesAnonymously: Boolean,
        editing: APIUserBookAnnotation?,
    ): ReviewSaveResult {
        if (isWorking) return ReviewSaveResult.Failed
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ReviewSaveResult.Failed
        val session = currentSession() ?: return ReviewSaveResult.Failed
        errorMessage = null
        isWorking = true
        try {
            if (editing == null) {
                store.addReview(trimmed, bookID, sharesAnonymously)
            } else {
                store.updateReview(trimmed, sharesAnonymously, editing.annotationId, bookID)
            }
            if (!isCurrent(session)) return ReviewSaveResult.Failed
            toast("savedToast")
            return ReviewSaveResult.Saved
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (!isCurrent(session)) return ReviewSaveResult.Failed
            if (isReviewAlreadyExists(error)) {
                loadNotes()
                return ReviewSaveResult.ReviewExists
            }
            toast("bookUpdateFailed")
            return ReviewSaveResult.Failed
        } finally {
            if (isCurrent(session)) isWorking = false
        }
    }

    /** Serializes route-owned mutations and keeps failures inline on the same book screen. */
    suspend fun run(
        confirming: Boolean = false,
        successMessage: String? = null,
        failureMessage: String? = null,
        showsFailureToast: Boolean = false,
        onSuccess: (() -> Unit)? = null,
        onFailure: (() -> Unit)? = null,
        work: suspend () -> Unit,
    ) {
        if (isWorking) return
        val session = currentSession() ?: return
        errorMessage = null
        isWorking = true
        try {
            work()
            if (!isCurrent(session)) return
            if (confirming) toast(successMessage ?: "savedToast")
            onSuccess?.invoke()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (!isCurrent(session)) return
            errorMessage = failureMessage ?: errorMessage(error, "bookUpdateFailed")
            if (showsFailureToast) toast(failureMessage ?: "bookUpdateFailed")
            onFailure?.invoke()
        } finally {
            if (isCurrent(session)) isWorking = false
        }
    }

    internal suspend fun performMenuAction(action: BookMenuAction) {
        if (action == BookMenuAction.DidNotFinish) {
            isConfirmingDidNotFinish = true
            return
        }
        run(confirming = action != BookMenuAction.Move(ReadingTransition.complete)) {
            when (action) {
                is BookMenuAction.Move -> {
                    val updated = store.transition(bookID, action.transition)
                    if (action.transition == ReadingTransition.complete && updated?.isFinished == true) {
                        finishStats = finishStatsFor(updated)
                        isShowingFinishCelebration = true
                    }
                }
                BookMenuAction.ReadAgain, BookMenuAction.StartAgain -> store.startReading(bookID)
                BookMenuAction.DidNotFinish -> Unit
            }
        }
    }

    suspend fun readAgain() = run(confirming = true) { store.startReading(bookID) }

    suspend fun confirmCompletionCorrection() = run(
        confirming = true,
        successMessage = "bookCompletionCorrected",
        failureMessage = "bookCompletionCorrectionFailed",
    ) { store.correctMistakenCompletion(bookID) }

    suspend fun confirmRemove() = run(onSuccess = ::leave) { store.remove(bookID) }

    suspend fun setRating(value: Double?) = run(confirming = true) { store.setRating(value, bookID) }

    suspend fun setPlannedYear(value: Int?) = run(
        confirming = true,
        failureMessage = requireCopy().text("plannedYearFailed"),
    ) { store.setPlannedYear(value, bookID) }

    suspend fun confirmImportedReading(record: APIReadingRecord) = run(
        confirming = true,
        successMessage = "bookImportedReadingConfirmed",
        failureMessage = "bookImportedReadingConfirmFailed",
        showsFailureToast = true,
    ) { store.confirmImportedReadingRecord(record.id) }

    fun askToDelete(record: APIReadingRecord) {
        readingRecordToDelete = record
        isConfirmingReadingDelete = true
    }

    suspend fun confirmReadingDelete() {
        val record = readingRecordToDelete ?: return
        run(
            confirming = true,
            successMessage = "bookReadingDeleted",
            failureMessage = "bookReadingDeleteFailed",
            onSuccess = {
                isConfirmingReadingDelete = false
                readingRecordToDelete = null
            },
        ) { store.deleteReadingRecord(record.id) }
    }

    fun askToDelete(review: APIUserBookAnnotation) {
        reviewToDelete = review
        isConfirmingReviewDelete = true
    }

    suspend fun confirmReviewDelete() {
        val review = reviewToDelete ?: return
        run(
            confirming = true,
            successMessage = "bookReviewDeleted",
            failureMessage = "bookReviewDeleteFailed",
            showsFailureToast = true,
            onSuccess = {
                isConfirmingReviewDelete = false
                reviewToDelete = null
            },
        ) { store.deleteReview(review.annotationId, bookID) }
    }

    fun presentComposer(target: ReviewEditorTarget) {
        if (!isShowingReview) {
            composerTarget = target
            return
        }
        isShowingReview = false
        composerTarget = target
    }

    fun dismissFinishCelebration() {
        isShowingFinishCelebration = false
        finishStats = null
    }

    private data class Session(val accountID: String, val generation: Long)

    private fun currentSession(): Session? = store.activeAccountID?.let {
        Session(it, store.sessionGeneration)
    }

    private fun isCurrent(session: Session): Boolean =
        store.isCurrentSession(session.generation, session.accountID)

    private fun isReviewAlreadyExists(error: Throwable): Boolean =
        error is BookReviewError.ReviewAlreadyExists ||
            ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                ?.code?.rawValue == "REVIEW_ALREADY_EXISTS"

    private fun errorMessage(error: Throwable, fallback: String): String =
        requireCopy().apiErrorMessage(
            code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                ?.code?.rawValue,
            fallback = requireCopy().text(fallback),
        )

    private fun toast(key: String) {
        toasts?.show(requireCopy().text(key))
    }

    private fun requireCopy(): BookclubCopy = checkNotNull(copy) { "UserBookModel.bind must run before an action" }
}
