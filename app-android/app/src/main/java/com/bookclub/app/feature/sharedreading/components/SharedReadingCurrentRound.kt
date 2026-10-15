package com.bookclub.app.feature.sharedreading.components

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.sharedreading.models.formatSharedDate
import com.bookclub.app.feature.sharedreading.models.parseInstant
import com.bookclub.app.ui.components.BookclubNotice
import java.time.Instant

@Composable
internal fun SharedReadingCurrentRound(
    round: SharedReadingRound,
    books: List<ClubBook>,
    library: List<LibraryEntry>,
    viewerMembershipId: String?,
    allowsReadingImport: Boolean,
    allowParticipantSelection: Boolean,
    canManage: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    clubId: String,
    onEdit: (SharedReadingRound) -> Unit,
) {
    val viewerReading = round.readings.firstOrNull {
        it.clubMembershipId == viewerMembershipId && it.outcome == null
    }
    val deadlinePassed = parseInstant(round.deadlineAt)?.isBefore(Instant.now()) == true

    SharedReadingRoundCard(
        state = round.state,
        title = books.firstOrNull { it.id == round.clubBookId }?.book?.title
            ?: copy.text("sharedReadingBookFallback", language),
        deadlineText = copy.text(
            "sharedReadingDeadline",
            language,
            parameters = mapOf("date" to formatSharedDate(round.deadlineAt, language)),
        ),
        copy = copy,
        language = language,
    ) {
        if (canManage) {
            SharedReadingRoundActions(
                round = round,
                isMutating = isMutating,
                copy = copy,
                language = language,
                onEdit = { onEdit(round) },
                onAction = { action, days ->
                    actions.sharedReadingRoundAction(clubId, round.id, action, days)
                },
            )
        }

        if (allowParticipantSelection && round.state == "active") {
            when (viewerReading?.lifecycle) {
                "pending" -> SharedReadingParticipantSelectionOptions(
                    round = round,
                    readingId = viewerReading.id,
                    books = books,
                    library = library,
                    allowsReadingImport = allowsReadingImport,
                    deadlinePassed = deadlinePassed,
                    isMutating = isMutating,
                    copy = copy,
                    language = language,
                    onSelect = { selection, recordId ->
                        actions.selectPendingClubReading(
                            clubId,
                            viewerReading.id,
                            selection,
                            recordId,
                        )
                    },
                )
                "suspended" -> BookclubNotice(
                    copy.text("sharedReadingSuspended", language),
                    false,
                )
                else -> Unit
            }
        }
    }
}
