package com.bookclub.app.feature.userbook.models

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.StopCircle
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.userbook.models.ReadingTransition
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.ReadingStatus

internal sealed interface BookMenuAction {
    data class Move(val transition: ReadingTransition) : BookMenuAction
    data object ReadAgain : BookMenuAction
    data object DidNotFinish : BookMenuAction
    data object StartAgain : BookMenuAction
}

internal data class PersonalBookMenuItem(
    val action: BookMenuAction,
    val label: String,
    val symbol: String,
) {
    val id: BookMenuAction get() = action
}

internal val bookPageJumpOffsets = listOf(-10, -5, -1, 1, 5, 10)

internal fun pageAfterJump(page: Long, jump: Int, maximum: Long): Long {
    val bound = maximum.coerceAtLeast(0L)
    val delta = jump.toLong()
    return when {
        delta > 0 && page > bound - delta -> bound
        delta < 0 && page < -delta -> 0L
        else -> (page + delta).coerceIn(0L, bound)
    }
}

internal fun bookMenuActions(
    entry: LibraryBook,
    hasPendingCompletionCorrection: Boolean = false,
): List<BookMenuAction> = when (entry.status) {
    ReadingStatus.reading -> listOf(
        BookMenuAction.Move(ReadingTransition.pause),
        BookMenuAction.Move(ReadingTransition.complete),
        BookMenuAction.Move(ReadingTransition.abandon),
    )
    ReadingStatus.paused -> listOf(
        BookMenuAction.Move(ReadingTransition.resume),
        BookMenuAction.Move(ReadingTransition.complete),
        BookMenuAction.Move(ReadingTransition.abandon),
    )
    ReadingStatus.completed -> listOf(BookMenuAction.ReadAgain, BookMenuAction.DidNotFinish)
    ReadingStatus.abandoned -> listOf(BookMenuAction.StartAgain)
    null, ReadingStatus.unknown -> if (hasPendingCompletionCorrection) {
        listOf(BookMenuAction.DidNotFinish)
    } else {
        emptyList()
    }
}

internal fun bookMenuLabel(action: BookMenuAction, copy: BookclubCopy): String = copy.text(
    when (action) {
        is BookMenuAction.Move -> when (action.transition) {
            ReadingTransition.complete -> "bookFinishAction"
            ReadingTransition.pause -> "bookPause"
            ReadingTransition.resume -> "bookResume"
            ReadingTransition.abandon -> "bookAbandon"
            ReadingTransition.reset -> "bookRestart"
        }
        BookMenuAction.ReadAgain -> "bookReadAgain"
        BookMenuAction.DidNotFinish -> "bookDidNotFinish"
        BookMenuAction.StartAgain -> "bookStartAgain"
    },
)

internal fun bookMenuSymbol(action: BookMenuAction): String = when (action) {
    is BookMenuAction.Move -> when (action.transition) {
        ReadingTransition.complete -> "checkmark"
        ReadingTransition.pause -> "pause"
        ReadingTransition.resume -> "play"
        ReadingTransition.abandon -> "xmark"
        ReadingTransition.reset -> "arrow.counterclockwise"
    }
    BookMenuAction.ReadAgain,
    BookMenuAction.StartAgain -> "book.closed"
    BookMenuAction.DidNotFinish -> "arrow.counterclockwise"
}

internal fun bookMenuIcon(action: BookMenuAction) = when (action) {
    is BookMenuAction.Move -> when (action.transition) {
        ReadingTransition.complete -> Icons.Outlined.CheckCircle
        ReadingTransition.pause -> Icons.Outlined.Pause
        ReadingTransition.resume -> Icons.Outlined.PlayArrow
        ReadingTransition.abandon -> Icons.Outlined.StopCircle
        ReadingTransition.reset -> Icons.Outlined.Replay
    }
    BookMenuAction.ReadAgain,
    BookMenuAction.DidNotFinish,
    BookMenuAction.StartAgain -> Icons.Outlined.Replay
}
