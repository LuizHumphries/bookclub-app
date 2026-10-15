package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookclub.app.core.product.sharedreading.SharedReadingPoll
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.sharedreading.models.sharedReadingRoundNeedsParticipantSelection

/** Transient Shared Reading setup state of one Club detail page (dialogs and the pending-selection sheet). */
@Stable
internal class ClubDetailSharedReadingSetup {
    var isRandom by mutableStateOf<Boolean?>(null)
    var isShowingPollSetup by mutableStateOf(false)
    var pendingBookId by mutableStateOf<String?>(null)
    var pendingPollBookIds by mutableStateOf<List<String>?>(null)
    var participantSelectionRound by mutableStateOf<SharedReadingRound?>(null)
}

@Composable
internal fun rememberClubDetailSharedReadingSetup(clubId: String): ClubDetailSharedReadingSetup =
    remember(clubId) { ClubDetailSharedReadingSetup() }

/** Closes each setup surface once the server projection shows the accepted result. */
@Composable
internal fun ClubDetailSharedReadingSetupEffects(
    setup: ClubDetailSharedReadingSetup,
    rounds: List<SharedReadingRound>,
    polls: List<SharedReadingPoll>,
    isMutating: Boolean,
    viewerMembershipId: String?,
) {
    LaunchedEffect(rounds, setup.pendingBookId) {
        if (setup.pendingBookId != null && rounds.any { it.clubBookId == setup.pendingBookId }) {
            setup.isRandom = null
            setup.pendingBookId = null
        }
    }
    LaunchedEffect(polls, setup.pendingPollBookIds) {
        if (setup.pendingPollBookIds != null && polls.any { poll ->
                poll.state == "open" &&
                    poll.options.map { it.clubBookId }.toSet() == setup.pendingPollBookIds?.toSet()
            }) {
            setup.isShowingPollSetup = false
            setup.pendingPollBookIds = null
        }
    }
    LaunchedEffect(rounds, setup.participantSelectionRound, isMutating) {
        val selectedRound = setup.participantSelectionRound ?: return@LaunchedEffect
        val current = rounds.firstOrNull { it.id == selectedRound.id }
            ?: return@LaunchedEffect
        if (!isMutating && !sharedReadingRoundNeedsParticipantSelection(current, viewerMembershipId)) {
            setup.participantSelectionRound = null
        }
    }
}
