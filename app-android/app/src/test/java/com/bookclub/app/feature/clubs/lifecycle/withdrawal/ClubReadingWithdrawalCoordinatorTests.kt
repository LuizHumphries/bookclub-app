package com.bookclub.app.feature.clubs.lifecycle.withdrawal

import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.models.*
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.state.ClubReadingWithdrawalCoordinator
import com.bookclub.app.feature.clubs.models.*
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ClubReadingWithdrawalCoordinatorTests {
    @Test fun cancelDoesNotPostAndAcceptedRetryPreservesOneIDAcrossRefreshFailure() = runBlocking {
        val initial = snapshot()
        val returned = reading("withdrawn")
        val ids = mutableListOf<String>(); val installed = mutableListOf<ClubSnapshot>()
        var reloads = 0; var allocations = 0
        val model = ClubReadingWithdrawalCoordinator(initial, "book", withdraw = { club, reading, id ->
            assertEquals("club", club); assertEquals("reading", reading); ids += id
            if (ids.size == 1) throw IOException("fixture lost response")
            returned
        }, refresh = { initial }, installSnapshot = installed::add,
            reloadLibrary = { ++reloads > 1 }, idProvider = { "one-withdrawal-${++allocations}" })
        assertTrue(model.requestConfirmation()); model.cancel()
        assertTrue(ids.isEmpty())
        assertTrue(model.requestConfirmation()); model.confirm()
        assertEquals(ClubReadingWithdrawalRetryTarget.Mutation, model.retryTarget)
        assertTrue(model.requiresExplicitResolution); assertFalse(model.canDismiss)
        model.retry()
        assertEquals(ClubReadingWithdrawalRetryTarget.Refresh, model.retryTarget)
        assertEquals("withdrawn", model.snapshot.readings.single().outcome)
        model.retryRefresh()
        assertEquals(listOf("one-withdrawal-1", "one-withdrawal-1"), ids)
        assertEquals(ClubReadingWithdrawalPhase.Succeeded, model.phase)
        assertTrue(installed.isNotEmpty())
        assertTrue(installed.all { it.readings.single().outcome == "withdrawn" })
        assertNull(initial.readings.single().outcome)
    }

    @Test fun staleActiveAndOmittedRowsKeepAcceptedOutcomeWhileNewTerminalRowWins() = runBlocking {
        for ((remote, expected) in listOf(reading(null) to "withdrawn", null to "withdrawn", reading("read") to "read")) {
            val initial = snapshot()
            val model = ClubReadingWithdrawalCoordinator(initial, "book", withdraw = { _, _, _ -> reading("withdrawn") },
                refresh = { initial.copy(readings = listOfNotNull(remote)) }, idProvider = { "withdraw" })
            assertTrue(model.requestConfirmation()); model.confirm()
            assertEquals(ClubReadingWithdrawalPhase.Succeeded, model.phase)
            assertEquals(expected, model.snapshot.readings.single().outcome)
            assertEquals("reading", model.snapshot.readings.single().id)
        }
    }

    @Test fun mismatchedReturnedIdentityCanOnlyRefreshAndNeverInstallsWrongReading() = runBlocking {
        val initial = snapshot(); var posts = 0; var reads = 0
        val installed = mutableListOf<ClubSnapshot>()
        val model = ClubReadingWithdrawalCoordinator(initial, "book", withdraw = { _, _, _ ->
            posts++; reading("withdrawn").copy(clubMembershipId = "another-member")
        }, refresh = { reads++; initial }, installSnapshot = installed::add)
        assertTrue(model.requestConfirmation()); model.confirm()
        assertEquals(1, posts); assertEquals(1, reads)
        assertEquals(ClubReadingWithdrawalPhase.DeterministicFailure, model.phase)
        assertEquals(ClubReadingWithdrawalRetryTarget.None, model.retryTarget)
        model.retryMutation()
        assertEquals(1, posts)
        assertTrue(installed.all { it.readings.single().clubMembershipId == "viewer" })
        assertNull(model.snapshot.readings.single().outcome)
    }

    private fun reading(outcome: String?) = APIClubReading("reading", "viewer", "book", 11, outcome, "started", if (outcome == null) null else "resolved")
    private fun snapshot(): ClubSnapshot {
        val viewer = APIClubMembership("viewer", "member", "active", null, null, "created", "updated", null, emptyList())
        val club = APIClub("club", "Readers", null, null, ClubState.Open, viewerMembership = viewer)
        return ClubSnapshot(club, listOf(viewer), null, books = emptyList(), readings = listOf(reading(null)))
    }
}
