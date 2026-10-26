package com.bookclub.app.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.feature.account.AccountControllers
import com.bookclub.app.feature.badges.BadgesController
import com.bookclub.app.feature.clubs.state.ClubBooksControllers
import com.bookclub.app.feature.clubs.state.ClubsControllers
import com.bookclub.app.feature.clubs.state.InvitationsController
import com.bookclub.app.feature.reactions.state.ReactionsController
import com.bookclub.app.feature.search.SearchController
import com.bookclub.app.feature.sharedreading.state.SharedReadingController
import com.bookclub.app.feature.streak.StreakController
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.core.entitlements.store.EntitlementStore
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.feature.userbook.state.UserBookControllers
import kotlinx.coroutines.Job

/**
 * Cancels in-flight work and clears the per-session generations and caches of every feature
 * when the session ends. It is a composition-root collaborator, not a controller: it holds
 * the feature holders only so [AuthSessionLifecycle] does not have to.
 */
internal class SessionSignOutReset(
    private val account: AccountControllers,
    private val badges: BadgesController,
    private val productSync: ProductSyncController,
    private val search: SearchController,
    private val streak: StreakController,
    private val readingGoal: ReadingGoalStore,
    private val entitlements: EntitlementStore,
    private val readingInsights: ReadingInsightsStore,
    private val libraryImport: LibraryImportStore,
    private val reactions: ReactionsController,
    private val clubs: ClubsControllers,
    private val clubBooks: ClubBooksControllers,
    private val invitations: InvitationsController,
    private val sharedReading: SharedReadingController,
    private val userBookControllers: UserBookControllers,
) {
    private var resendCooldownJob: Job? by account::resendCooldownJob
    private var productLoadJob: Job? by productSync::productLoadJob
    private var productHasLoaded: Boolean by productSync::productHasLoaded
    private var productLoadGeneration: Long by productSync::productLoadGeneration
    private var searchGeneration: Long by search::searchGeneration
    private var authorSearchGeneration: Long by search::authorSearchGeneration
    private var clubBookSearchGeneration by clubBooks::clubBookSearchGeneration
    private val clubRemovalGenerations: MutableMap<String, Long> get() = clubs.projection.clubRemovalGenerations
    private val clubLoadGenerations get() = clubs.projection.clubLoadGenerations
    private val invitationLoadGenerations get() = invitations.invitationLoadGenerations
    private val sharedReadingLoadGenerations get() = sharedReading.sharedReadingLoadGenerations
    private val sharedClubBookLoadGenerations get() = clubs.loaders.sharedClubBookLoadGenerations
    private val userBookReactionLoadGenerations get() = reactions.userBookReactionLoadGenerations
    private val clubBookReactionLoadGenerations get() = reactions.clubBookReactionLoadGenerations
    private val pendingCompletionCorrections get() = userBookControllers.corrections.pendingCompletionCorrections
    private val streakLoadJob get() = streak.streakLoadJob
    private val searchJob get() = search.searchJob
    private val authorSearchJob: Job? get() = search.authorSearchJob
    private var clubBookSearchJob by clubBooks::clubBookSearchJob
    private val sharedReadingJobs get() = sharedReading.sharedReadingJobs
    private val sharedClubBookJobs get() = clubs.loaders.sharedClubBookJobs
    private val userBookReactionJobs get() = reactions.userBookReactionJobs
    private val clubBookReactionJobs get() = reactions.clubBookReactionJobs
    private val clubBookSearchGate get() = clubBooks.clubBookSearchGate

    fun reset() {
        resendCooldownJob?.cancel()
        resendCooldownJob = null
        badges.resetForSignOut()
        productHasLoaded = false
        productLoadGeneration += 1L
        searchGeneration += 1L
        authorSearchGeneration += 1L
        clubBookSearchGeneration += 1L
        clubRemovalGenerations.clear()
        clubLoadGenerations.clear()
        invitationLoadGenerations.clear()
        sharedReadingLoadGenerations.clear()
        sharedClubBookLoadGenerations.clear()
        userBookReactionLoadGenerations.clear()
        clubBookReactionLoadGenerations.clear()
        pendingCompletionCorrections.clear()
        productLoadJob?.cancel()
        streakLoadJob?.cancel()
        readingGoal.clearForSessionLoss()
        entitlements.clearForSessionLoss()
        readingInsights.clearForSessionLoss()
        libraryImport.clearForSessionLoss()
        searchJob?.cancel()
        authorSearchJob?.cancel()
        clubBookSearchJob?.cancel()
        sharedReadingJobs.values.toList().forEach(Job::cancel)
        sharedReadingJobs.clear()
        sharedClubBookJobs.values.toList().forEach(Job::cancel)
        sharedClubBookJobs.clear()
        userBookReactionJobs.values.toList().forEach(Job::cancel)
        userBookReactionJobs.clear()
        clubBookReactionJobs.values.toList().forEach(Job::cancel)
        clubBookReactionJobs.clear()
        clubBookSearchGate.cancel()
    }
}
