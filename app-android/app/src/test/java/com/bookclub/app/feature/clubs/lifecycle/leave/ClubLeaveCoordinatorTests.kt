package com.bookclub.app.feature.clubs.lifecycle.leave

import com.bookclub.app.core.network.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.state.ClubLeaveCoordinator
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.MembershipAction
import java.io.IOException
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class ClubLeaveCoordinatorTests {
    @Test fun openingCancelAndMalformedOwnerActionCannotSendDeparture() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            var posts = 0; var allocations = 0
            val model = coordinator(scope, leave = { _, _ -> posts++ }, idProvider = { allocations++; "id" })
            assertTrue(model.requestConfirmation()); model.cancel()
            assertEquals(0, posts); assertEquals(0, allocations)
            val owner = member().copy(role = "owner")
            val forbidden = ClubLeaveCoordinator(club(owner), listOf(owner), leave = { _, _ -> posts++ }, scope = scope)
            assertFalse(forbidden.requestConfirmation()); forbidden.confirm()
            assertEquals(0, posts)
        } finally { scope.cancel() }
    }

    @Test fun oneConnectivityIntentCleansClubBeforeDismissAndReloadOutlivesCaller() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val events = mutableListOf<Any>(); val ids = mutableListOf<String>()
        val reload = CompletableDeferred<Boolean>()
        var allocations = 0
        try {
            val model = coordinator(scope, leave = { id, mutation ->
                assertEquals("club", id); ids += mutation
                if (ids.size == 1) throw IOException("fixture offline")
                events += "post"
            }, forgetSnapshot = { events += "forget" }, removeClub = { events += "remove" },
                clearClubPresentation = { events += "clear" }, dismissDetail = { events += "dismiss" },
                reloadClubs = { events += "reload"; reload.await() },
                announce = { events += it }, idProvider = { "one-id-${++allocations}" })
            assertTrue(model.requestConfirmation()); model.confirm()
            assertTrue(model.requiresExplicitResolution); assertFalse(model.canDismiss)
            val caller = launch(start = CoroutineStart.UNDISPATCHED) { model.retry() }
            withTimeout(5_000) { caller.join() }
            assertEquals(ClubLeavePhase.Succeeded, model.phase)
            assertEquals(listOf("one-id-1", "one-id-1"), ids)
            assertEquals(listOf("post", "forget", "remove", "clear", "dismiss", ClubLeaveEvent.Accepted, "reload"), events)
            caller.cancel(); reload.complete(false)
            yield()
            assertEquals(ClubLeaveEvent.RefreshFailed, events.last())
        } finally { reload.cancel(); scope.cancel() }
    }

    @Test fun listConvergenceRetriesOnlyGetAndKeepsClubUntilAbsenceIsProven() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            for (stillPresent in listOf(false, true)) {
                var posts = 0; var lists = 0; var removals = 0
                val model = coordinator(scope, leave = { _, _ -> posts++; throw api("MEMBERSHIP_NOT_FOUND") },
                    clubList = { lists++; if (lists == 1) throw IOException("fixture list unavailable") else if (stillPresent) listOf(club()) else emptyList() },
                    removeClub = { removals++ })
                assertTrue(model.requestConfirmation()); model.confirm()
                assertEquals(0, removals); assertEquals(ClubLeaveRetryTarget.ClubListConvergence, model.retryTarget)
                val id = model.pendingMutationID
                assertNotNull(id)
                model.retry()
                assertEquals(1, posts); assertEquals(2, lists)
                assertEquals(if (stillPresent) 0 else 1, removals)
                assertEquals(if (stillPresent) ClubLeavePhase.DeterministicFailure else ClubLeavePhase.Succeeded, model.phase)
            }
        } finally { scope.cancel() }
    }

    @Test fun terminalIdempotencyOutcomeSurvivesRefreshFailureWithoutAnotherPost() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            var posts = 0; var refreshes = 0
            val model = coordinator(scope, leave = { _, _ -> posts++; throw api("IDEMPOTENCY_KEY_REUSED") },
                fullRefresh = { refreshes++; if (refreshes == 1) throw IOException("fixture refresh unavailable") else snapshot() })
            assertTrue(model.requestConfirmation()); model.confirm()
            assertEquals(ClubLeaveRetryTarget.FullRefresh, model.retryTarget)
            model.retry()
            assertEquals(ClubLeaveFailure.IdempotencyKeyReused, model.failure)
            assertEquals(ClubLeavePhase.DeterministicFailure, model.phase)
            assertFalse(model.requestConfirmation())
            model.retryMutation()
            assertEquals(1, posts); assertEquals(2, refreshes)
        } finally { scope.cancel() }
    }

    private fun coordinator(scope: CoroutineScope, leave: suspend (String, String) -> Unit,
        clubList: suspend () -> List<APIClub> = { emptyList() }, fullRefresh: suspend () -> ClubSnapshot = { snapshot() },
        forgetSnapshot: () -> Unit = {}, removeClub: () -> Unit = {}, clearClubPresentation: () -> Unit = {}, dismissDetail: () -> Unit = {},
        reloadClubs: suspend () -> Boolean = { true }, announce: (ClubLeaveEvent) -> Unit = {}, idProvider: () -> String = { "leave-id" }) =
        ClubLeaveCoordinator(club(), listOf(member()), leave, clubList, fullRefresh, forgetSnapshot = forgetSnapshot,
            removeClub = removeClub, clearClubPresentation = clearClubPresentation, dismissDetail = dismissDetail,
            reloadClubs = reloadClubs, announce = announce, idProvider = idProvider, scope = scope)
    private fun member() = APIClubMembership("viewer", "member", "active", null, null, "created", "updated", null, listOf(MembershipAction.LeaveClub))
    private fun club(viewer: APIClubMembership = member()) = APIClub("club", "Readers", null, null, ClubState.Open, viewerMembership = viewer)
    private fun snapshot() = ClubSnapshot(club(), listOf(member()), null, books = emptyList(), readings = emptyList())
    private fun api(code: String) = ApiCallException(ApiFailure.UnexpectedStatus(409, ApiErrorCode(code), null))
}
