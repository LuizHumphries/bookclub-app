package com.bookclub.app.feature.userbook

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.core.product.ReadingTransition

internal sealed interface BookMenuAction {
    data class Move(val transition: ReadingTransition) : BookMenuAction
    data object ReadAgain : BookMenuAction
    data object DidNotFinish : BookMenuAction
    data object StartAgain : BookMenuAction
}

internal val bookPageJumpOffsets = listOf(-10, -5, -1, 1, 5, 10)

internal fun pageAfterJump(page: Int, jump: Int, maximum: Int): Int =
    (page + jump).coerceIn(0, maximum.coerceAtLeast(0))

internal fun bookMenuActions(
    entry: LibraryEntry,
    hasPendingCompletionCorrection: Boolean = false,
): List<BookMenuAction> = when (entry.status) {
    ReadingStatus.Reading -> listOf(
        BookMenuAction.Move(ReadingTransition.Pause),
        BookMenuAction.Move(ReadingTransition.Complete),
        BookMenuAction.Move(ReadingTransition.Abandon),
    )
    ReadingStatus.Paused -> listOf(
        BookMenuAction.Move(ReadingTransition.Resume),
        BookMenuAction.Move(ReadingTransition.Complete),
        BookMenuAction.Move(ReadingTransition.Abandon),
    )
    ReadingStatus.Completed -> listOf(BookMenuAction.ReadAgain, BookMenuAction.DidNotFinish)
    ReadingStatus.Abandoned -> listOf(BookMenuAction.StartAgain)
    null, ReadingStatus.Unknown -> if (hasPendingCompletionCorrection) {
        listOf(BookMenuAction.DidNotFinish)
    } else {
        emptyList()
    }
}

internal fun bookMenuShowsRemoveSeparator(actions: List<BookMenuAction>): Boolean = actions.isNotEmpty()

internal fun bookMenuLabel(action: BookMenuAction, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (action) {
        is BookMenuAction.Move -> when (action.transition) {
            ReadingTransition.Complete -> "bookFinishAction"
            ReadingTransition.Pause -> "bookPause"
            ReadingTransition.Resume -> "bookResume"
            ReadingTransition.Abandon -> "bookAbandon"
            ReadingTransition.Reset -> "bookRestart"
        }
        BookMenuAction.ReadAgain -> "bookReadAgain"
        BookMenuAction.DidNotFinish -> "bookDidNotFinish"
        BookMenuAction.StartAgain -> "bookStartAgain"
    },
    language,
)

internal fun bookMenuIcon(action: BookMenuAction) = when (action) {
    is BookMenuAction.Move -> when (action.transition) {
        ReadingTransition.Complete -> Icons.Outlined.CheckCircle
        ReadingTransition.Pause -> Icons.Outlined.Pause
        ReadingTransition.Resume -> Icons.Outlined.PlayArrow
        ReadingTransition.Abandon -> Icons.Outlined.StopCircle
        ReadingTransition.Reset -> Icons.Outlined.Replay
    }
    BookMenuAction.ReadAgain,
    BookMenuAction.DidNotFinish,
    BookMenuAction.StartAgain -> Icons.Outlined.Replay
}
