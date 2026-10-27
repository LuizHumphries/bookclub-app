package com.bookclub.app.feature.sharedreading.components

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.sharedreading.models.*
import com.bookclub.app.feature.sharedreading.state.*
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.components.BookclubNotice
import kotlinx.coroutines.launch

@Composable
internal fun SharedReadingCurrentRound(model: SharedReadingModel, round: APISharedReadingRound, copy: BookclubCopy) {
    val scope = LocalBookclubTaskScope.current
    val book = model.displayedBooks.firstOrNull { it.id == round.clubBookId }
    val viewerReading = round.readings.firstOrNull { it.clubMembershipId == model.club?.viewerMembership?.id && it.outcome == null }
    SharedReadingRoundCard(round.state, book?.book?.title ?: copy.text("sharedReadingBookFallback"),
        copy.text("sharedReadingDeadline", parameters = mapOf("date" to model.formattedDate(round.deadlineAt))), copy) {
        if (model.canManage) SharedReadingRoundActions(round.state, sharedReadingRoundCanStart(round), model.isSubmitting, copy,
            { model.editingRound = round }, { scope.launch { model.perform(SharedReadingModel.RoundCommand.Start, round) } },
            { scope.launch { model.cancel(round) } }, { days -> scope.launch { model.extend(round, days) } },
            { scope.launch { model.perform(SharedReadingModel.RoundCommand.Finalize, round) } })
        if (model.canSelectPendingParticipant && round.state == SharedReadingRoundState.Active && viewerReading != null) when (viewerReading.lifecycle) {
            "pending" -> {
                val passed = model.hasDeadlinePassed(round)
                SharedReadingParticipantSelectionOptions(model.eligibleImportRecords(round, passed), model.preferredImportRecordID(round), passed,
                    model.isSubmitting, model.errorMessage, copy, { selection, id -> model.select(viewerReading, selection, id) })
            }
            "suspended" -> BookclubNotice(copy.text("sharedReadingSuspended"))
        }
    }
}
