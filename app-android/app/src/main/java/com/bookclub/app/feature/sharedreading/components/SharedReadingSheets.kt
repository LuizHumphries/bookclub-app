package com.bookclub.app.feature.sharedreading.components

import androidx.compose.runtime.*
import com.bookclub.app.feature.sharedreading.state.*
import com.bookclub.app.ui.LocalDismiss

@Composable
internal fun SharedReadingSheets(model: SharedReadingModel, content: @Composable () -> Unit) {
    content()
    if (model.showingSetup) CompositionLocalProvider(LocalDismiss provides { model.showingSetup = false }) {
        SharedReadingSetupSheet(model.eligibleBooks, model.club?.sharedReadingDurationDays ?: 30, isSubmitting = model.isSubmitting,
            onConfirm = model::createRound)
    }
    model.editingRound?.let { round -> CompositionLocalProvider(LocalDismiss provides { model.editingRound = null }) {
        SharedReadingScheduleSheet(round, model.isSubmitting) { date, duration -> model.updateSchedule(round, date, duration) }
    } }
    model.participantSelectionRound?.let { round ->
        val reading = round.readings.firstOrNull { it.clubMembershipId == model.club?.viewerMembership?.id && it.lifecycle == "pending" && it.outcome == null }
        if (model.canSelectPendingParticipant && reading != null) {
            val passed = model.hasDeadlinePassed(round)
            CompositionLocalProvider(LocalDismiss provides { model.participantSelectionRound = null }) {
                SharedReadingParticipantSelectionSheet(model.displayedBooks.firstOrNull { it.id == round.clubBookId },
                    model.eligibleImportRecords(round, passed), model.preferredImportRecordID(round), passed, model.isSubmitting, model.errorMessage,
                    { selection, id -> model.select(reading, selection, id) }, { model.participantSelectionRound = null })
            }
        }
    }
}
