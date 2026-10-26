package com.bookclub.app.feature.clubs.lifecycle

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.feature.clubs.lifecycle.state.ClubLifecycleCoordinator
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.ClubAction
import java.io.IOException
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class ClubLifecycleCoordinatorTests {
    @Test fun confirmationAndManualCancellationDoNotAllocateOrSendIntent() = runBlocking {
        var allocations = 0; var posts = 0
        val model = ClubLifecycleCoordinator(club(), close = { posts++; club(ClubState.Closed) }, reopen = { club() }, idProvider = { allocations++; "id" })
        model.requestCloseConfirmation()
        assertEquals(ClubLifecyclePhase.ConfirmingClose, model.phase)
        assertNull(model.pendingMutationID)
        model.cancelCloseConfirmation()
        assertEquals(0, allocations); assertEquals(0, posts)
        assertEquals(ClubLifecyclePhase.Idle, model.phase)
    }

    @Test fun acceptedClubSurvivesStaleSnapshotAndRefreshRetriesNeverRepost() = runBlocking {
        val returned = club(ClubState.Closed)
        var posts = 0; var reads = 0; var libraries = 0; var projections = 0
        var installed = club(); val events = mutableListOf<ClubLifecycleEvent>()
        val model = ClubLifecycleCoordinator(club(), close = { posts++; returned }, reopen = { club() },
            refreshProjection = { reads++; snapshot(if (reads == 1) club() else returned) },
            reloadLibrary = { libraries++; if (libraries == 1) throw IOException("fixture library unavailable") },
            installReturnedClub = { installed = it }, installRefreshedSnapshot = { projections++; installed = it.club },
            announce = events::add, idProvider = { "one-close-intent" })
        model.requestCloseConfirmation(); model.confirmClose()
        assertEquals(ClubState.Closed, installed.state)
        assertEquals(0, libraries); assertEquals(0, projections)
        assertEquals(ClubLifecycleRetryTarget.FullRefresh, model.retryTarget)
        model.retry()
        assertEquals(ClubState.Closed, installed.state)
        assertEquals(0, projections); assertTrue(events.isEmpty())
        model.retry()
        assertEquals(1, posts); assertEquals(3, reads); assertEquals(2, libraries); assertEquals(1, projections)
        assertEquals(listOf(ClubLifecycleEvent.MutationSucceeded(ClubLifecycleOperation.Close)), events)
        assertEquals(ClubLifecyclePhase.Idle, model.phase)
    }

    @Test fun connectivityRetryReusesIDAndCanceledLateMutationCannotPublish() = runBlocking {
        val ids = mutableListOf<String>()
        val returned = club(ClubState.Closed)
        val held = CompletableDeferred<APIClub>()
        var installs = 0; var allocations = 0
        val model = ClubLifecycleCoordinator(club(), close = { id ->
            ids += id
            if (ids.size == 1) throw IOException("fixture lost response")
            withContext(NonCancellable) { held.await() }
        }, reopen = { club() }, refresh = { returned }, installReturnedClub = { installs++ }, idProvider = { "same-id-${++allocations}" })
        model.requestCloseConfirmation(); model.confirmClose()
        assertEquals(ClubLifecycleRetryTarget.Mutation, model.retryTarget)
        val pending = launch(start = CoroutineStart.UNDISPATCHED) { model.retry() }
        model.cancel()
        held.complete(returned); pending.join()
        assertEquals(listOf("same-id-1", "same-id-1"), ids)
        assertEquals(0, installs); assertEquals(ClubState.Open, model.club?.state)
        assertEquals(ClubLifecyclePhase.Idle, model.phase)
    }

    @Test fun confirmedNotFoundRequiresFetchAndItsRetryNeverRepeatsPost() = runBlocking {
        var posts = 0; var reads = 0; var forgotten = 0
        val events = mutableListOf<ClubLifecycleEvent>()
        val model = ClubLifecycleCoordinator(club(), close = { posts++; throw api("NOT_FOUND", 404) }, reopen = { club() },
            fetch = { reads++; if (reads == 1) throw IOException("fixture offline") else throw api("NOT_FOUND", 404) },
            forgetAndDismiss = { forgotten++ }, announce = events::add)
        model.requestCloseConfirmation(); model.confirmClose()
        assertEquals(0, forgotten); assertEquals(ClubState.Open, model.club?.state)
        assertEquals(ClubLifecycleRetryTarget.AuthoritativeFetch, model.retryTarget)
        model.retry()
        assertEquals(1, posts); assertEquals(2, reads); assertEquals(1, forgotten)
        assertEquals(listOf(ClubLifecycleEvent.NotFound), events)
    }

    @Test fun idempotencyFailureBlocksNewIntentUntilAnAuthoritativeFullRefresh() = runBlocking {
        var posts = 0; var reads = 0; var allocations = 0
        val model = ClubLifecycleCoordinator(club(), close = { posts++; throw api("IDEMPOTENCY_KEY_REUSED") }, reopen = { posts++; club() },
            refresh = { reads++; if (reads == 1) throw IOException("fixture refresh unavailable") else club() },
            idProvider = { allocations++; "original-intent" })
        model.requestCloseConfirmation(); model.confirmClose()
        assertEquals(ClubLifecycleFailure.IdempotencyKeyReused, model.failure)
        assertEquals(ClubLifecycleRetryTarget.FullRefresh, model.retryTarget)
        model.requestCloseConfirmation(); model.reopen(); model.retryMutation()
        assertEquals(1, posts); assertEquals(1, allocations); assertEquals(0, reads)
        model.retry()
        assertEquals(ClubLifecycleRetryTarget.FullRefresh, model.retryTarget)
        model.requestCloseConfirmation()
        assertEquals(1, allocations)
        model.retry()
        assertEquals(2, reads); assertEquals(1, posts)
        assertEquals(ClubLifecyclePhase.Idle, model.phase)
        assertTrue(model.canStartLifecycleMutation)
    }

    private fun club(state: ClubState = ClubState.Open): APIClub {
        val member = APIClubMembership("viewer", "owner", "active", null, null, "created", "updated", null, emptyList())
        return APIClub("club", "Readers", null, null, state, viewerMembership = member,
            availableActions = listOf(if (state == ClubState.Open) ClubAction.Close else ClubAction.Reopen))
    }
    private fun snapshot(club: APIClub) = ClubSnapshot(club, listOfNotNull(club.viewerMembership), null, books = emptyList(), readings = emptyList())
    private fun api(code: String, status: Int = 409) = ApiCallException(ApiFailure.UnexpectedStatus(status, ApiErrorCode(code), null))
}
