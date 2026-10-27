package com.bookclub.app.feature.clubs.books.management

import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.books.management.state.ClubBookManagementCoordinator
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.library.models.BookSummary
import com.bookclub.app.feature.userbook.models.APIBook
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class ClubBookManagementCoordinatorTests {
    private fun snapshot(state: String = "available", epoch: Long? = null): ClubSnapshot {
        val viewer = APIClubMembership("owner", "owner", "active", null, null, "now", "now", null, null)
        val club = APIClub("club", "Reading room", null, null, ClubState.Open, viewerMembership = viewer)
        val book = APIClubBook("club-book", "club", state, book = APIBook(id = "book", source = "manual", title = "A book"))
        return ClubSnapshot(club, listOf(viewer), null, clubBookLoadEpoch = epoch, books = listOf(book), readings = emptyList())
    }
    @Test fun openingAConfirmationDoesNotReserveAMutationAndDoubleConfirmSendsOneRequest() = runBlocking {
        val entered = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>(); var requests = 0; var ids = 0
        val value = snapshot()
        val owner = ClubBookManagementCoordinator(value, "club-book", archive = { _, _, _ -> requests++; entered.complete(Unit); release.await(); value.books.single().copy(state = "archived") },
            unarchive = { _, _, _ -> error("unexpected") }, delete = { _, _, _ -> error("unexpected") }, refresh = { snapshot("archived", 1) }, idProvider = { "mutation-${++ids}" })
        assertTrue(owner.requestArchiveConfirmation()); assertNull(owner.pendingMutationID); assertEquals(0, ids)
        val first = launch { owner.confirm() }; entered.await(); owner.confirm()
        assertEquals(1, requests); assertEquals(1, ids)
        release.complete(Unit); first.join()
        assertEquals(ClubBookManagementEvent.Archived, owner.completionEvent)
    }
    @Test fun responseLessRetryKeepsTheOriginalMutationIdentity() = runBlocking {
        val sent = mutableListOf<String>(); val value = snapshot()
        val owner = ClubBookManagementCoordinator(value, "club-book", archive = { _, _, id -> sent += id; if (sent.size == 1) throw IOException("response lost"); value.books.single().copy(state = "archived") },
            unarchive = { _, _, _ -> error("unexpected") }, delete = { _, _, _ -> error("unexpected") }, refresh = { snapshot("archived", 1) }, idProvider = { "stable-intent" })
        owner.requestArchiveConfirmation(); owner.confirm()
        assertFalse(owner.canDismiss); assertEquals(ClubBookManagementRetryTarget.Mutation, owner.retryTarget)
        owner.retry()
        assertEquals(listOf("stable-intent", "stable-intent"), sent)
        assertEquals(ClubBookManagementPhase.Succeeded, owner.phase)
    }
    @Test fun acceptedDeleteKeepsTheRouteUntilClubAndLibraryReadsConvergeAndRetryNeverPostsAgain() = runBlocking {
        var deletes = 0; var refreshes = 0; var reloads = 0; var removed = 0; val installed = mutableListOf<ClubSnapshot>()
        val value = snapshot()
        val owner = ClubBookManagementCoordinator(value, "club-book", archive = { _, _, _ -> error("unexpected") }, unarchive = { _, _, _ -> error("unexpected") },
            delete = { _, _, _ -> deletes++ }, refresh = { refreshes++; value }, reloadLibrary = { ++reloads > 1 },
            installSnapshot = installed::add, removeBook = { removed++ })
        owner.requestDeleteConfirmation(); owner.confirm()
        assertEquals(1, deletes); assertEquals(0, removed); assertTrue(installed.isEmpty())
        assertEquals(ClubBookManagementRetryTarget.Refresh, owner.retryTarget); assertFalse(owner.canDismiss)
        owner.retry()
        assertEquals(1, deletes); assertEquals(2, refreshes); assertEquals(2, reloads); assertEquals(1, removed)
        assertTrue(installed.single().books.isEmpty()); assertEquals(ClubBookManagementEvent.Deleted, owner.completionEvent)
    }
    @Test fun aPostMutationAuthoritativeEpochMaySupersedeTheReturnedBookState() = runBlocking {
        val value = snapshot(); val installed = mutableListOf<ClubSnapshot>()
        val owner = ClubBookManagementCoordinator(value, "club-book", archive = { _, _, _ -> value.books.single().copy(state = "archived") },
            unarchive = { _, _, _ -> error("unexpected") }, delete = { _, _, _ -> error("unexpected") }, refresh = { snapshot("available", 2) }, installSnapshot = installed::add)
        owner.requestArchiveConfirmation(); owner.confirm()
        assertEquals("available", installed.single().books.single().state)
        assertEquals(ClubBookManagementPhase.Succeeded, owner.phase)
    }
}
