package com.bookclub.app.feature.sharedreading

import android.animation.ValueAnimator
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.clubDataRefreshRevision
import com.bookclub.app.feature.sharedreading.components.*
import com.bookclub.app.feature.sharedreading.state.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
internal fun SharedReadingView(clubID: String, club: APIClub?, books: List<APIClubBook>, store: LibraryStore, service: ClubService) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val scope = LocalBookclubTaskScope.current; val dismiss = LocalDismiss.current
    val model = rememberBookclubRouteState("shared-reading.$clubID") { SharedReadingModel(clubID, store, service) }
    model.bind(club, books, copy, Locale.forLanguageTag(copy.language.tag))
    val completion = remember(model) {
        object : MutableState<com.bookclub.app.feature.sharedreading.models.SharedReadingCompletion?> {
            override var value get() = model.sharedReadingCompletion; set(value) { model.sharedReadingCompletion = value }
            override fun component1() = value
            override fun component2(): (com.bookclub.app.feature.sharedreading.models.SharedReadingCompletion?) -> Unit = { value = it }
        }
    }
    LaunchedEffect(model) { model.load() }
    LaunchedEffect(model, store) {
        store.state.map { it.clubDataRevision }.distinctUntilChanged().drop(1).collect {
            val revision = store.clubDataRefreshRevision(clubID)
            if (revision != model.lastClubDataRefreshRevision) { model.lastClubDataRefreshRevision = revision; model.load() }
        }
    }
    LaunchedEffect(model.showingSetup) { if (!model.showingSetup) model.presentParticipantSelectionIfNeeded() }
    LaunchedEffect(model.rounds) { model.presentParticipantSelectionIfNeeded() }
    SharedReadingCompletionOverlay(completion, copy, !ValueAnimator.areAnimatorsEnabled()) {
        SharedReadingSheets(model) {
            Scaffold(topBar = { BookclubBackHeader(copy.text("backAction"), dismiss,
                trailing = { SharedReadingToolbar(model.linkedLibraryBookForCurrentRound?.id, copy) }) }) { insets ->
                Box(Modifier.padding(insets)) {
                    BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Literary,
                        topPadding = BookclubSpace.zero, bottomPadding = BookclubSpace.s1, onRefresh = { scope.launch { model.load() } }) {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
                            SharedReadingHeader(copy.text("sharedReadingTitle"), copy.text("sharedReadingSubtitle"))
                            if (!model.hasLoaded && model.rounds.isEmpty()) SharedReadingLoadingState(copy.text("sharedReadingLoading"), model.canManage)
                            else {
                                model.errorMessage?.let { BookclubNotice(it, true) }
                                model.currentRound?.let { SharedReadingCurrentRound(model, it, copy) }
                                    ?: if (model.errorMessage == null) SharedReadingNoRoundCard(copy.text("sharedReadingNoRound")) else Unit
                                if (model.canManage && model.currentRound == null) {
                                    if (model.eligibleBooks.isEmpty()) BookclubNotice(copy.text("sharedReadingNoEligibleBooks"))
                                    else SharedReadingChooseAction(copy.text("sharedReadingChoose"), model.isSubmitting) { model.showingSetup = true }
                                }
                                if (model.finalizedRounds.isNotEmpty()) {
                                    BookclubSectionTitle(copy.text("sharedReadingHistory"))
                                    model.finalizedRounds.forEach { round -> SharedReadingHistoryRow(
                                        model.displayedBooks.firstOrNull { it.id == round.clubBookId }?.book?.title ?: copy.text("sharedReadingBookFallback"),
                                        copy.text("sharedReadingFinished", parameters = mapOf("date" to model.formattedDate(round.finalizedAt ?: round.deadlineAt)))) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
